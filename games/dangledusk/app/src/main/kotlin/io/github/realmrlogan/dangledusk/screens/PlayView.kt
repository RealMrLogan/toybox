package io.github.realmrlogan.dangledusk.screens

import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.ApplicationInfo
import android.graphics.Canvas
import android.graphics.Paint
import android.os.Handler
import android.os.Looper
import android.view.Choreographer
import android.view.HapticFeedbackConstants
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.View
import io.github.realmrlogan.dangledusk.Fonts
import io.github.realmrlogan.dangledusk.Palette
import io.github.realmrlogan.dangledusk.play.*
import io.github.realmrlogan.dangledusk.scene.Art
import io.github.realmrlogan.dangledusk.scene.FriendArt
import io.github.realmrlogan.dangledusk.scene.LAMP_LONG
import io.github.realmrlogan.dangledusk.scene.LAMP_Y
import io.github.realmrlogan.dangledusk.scene.Painter
import io.github.realmrlogan.dangledusk.scene.SceneArt
import java.util.concurrent.Executors
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max

private const val MAX_FRAME_S = 1f / 20 // after a stall the game slows down rather than jumping ahead
private const val AFTER_FED_S = 1.7f    // time to chew before the card comes
private const val AFTER_LOST_S = 1.0f
private const val NEAR_DP = 30f         // a finger this near to a thing has touched it
private const val TRAIL = 14

/** Runs the clock, turns fingers into snips, taps and slides, and draws the scene. Everything but loading is on the main thread. */
@SuppressLint("ViewConstructor")
class PlayView(context: Context, private val sounds: Sounds, private val onOver: (Stage) -> Unit) : View(context) {
    private val dp = resources.displayMetrics.density
    private val loader = Executors.newSingleThreadExecutor()
    private val main = Handler(Looper.getMainLooper())
    private var painter: Painter? = null
    private var loading = 0

    var stage: Stage? = null; private set
    /** What swings behind the first screen, which nobody touches. */
    private var show: Stage? = null
    var act = Act.LANTERNS; private set
    private var friend = Friend.DRAGON
    private var best = 0
    /** Keeps the scene where it is, under the pause card. */
    var held = false
    var safe = 0f; private set
    private var ready = false
    /** Shows every touch, and waits for it. */
    private var helping = false
    /** Shows only the first touch, where something is new. */
    private var teaching = false
    private var done = 0
    /** Seconds till the card after a scene, once it has [ended]. */
    private var afterOver = -1f
    private var ended = false
    private var lastNs = 0L
    private var owed = 0f
    private var awake = false

    /** What the finger has hold of: a part's place, [LAMP], or one of these. */
    private var grip = NOTHING
    private var lastX = 0f; private var lastY = 0f; private var snipped = false; private var offset = 0f
    private val trailX = FloatArray(TRAIL); private val trailY = FloatArray(TRAIL); private var trail = 0; private var trailLeft = 0f

    private val seeEvent: (Event) -> Unit = { e -> (stage ?: show)?.let { painter?.see(e, it) }; if (stage != null) sounds.play(e) }
    private val meter = if (context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0) FrameMeter() else null

    init {
        isFocusable = true
        loader.execute { val a = Art(context.assets); main.post { painter = Painter(a, dp).also { it.reset(stage ?: show, best) }; load() } }
    }

    private val frame = object : Choreographer.FrameCallback {
        override fun doFrame(ns: Long) {
            if (!awake) return
            val dt = if (lastNs == 0L) 0f else (ns - lastNs) / 1e9f
            lastNs = ns
            meter?.frame(dt)
            advance(dt.coerceIn(0f, MAX_FRAME_S))
            invalidate()
            if (!held) Choreographer.getInstance().postFrameCallback(this) // nothing moves under the pause card
        }
    }

    fun wake() { if (awake) return; awake = true; lastNs = 0L; Choreographer.getInstance().postFrameCallback(frame) }
    fun sleep() { awake = false; Choreographer.getInstance().removeFrameCallback(frame) }
    private fun nudge() { if (awake) { lastNs = 0L; Choreographer.getInstance().run { removeFrameCallback(frame); postFrameCallback(frame) } } }

    fun clearOfCamera(side: Float) { if (side == safe) return; safe = side; load() }

    // ---- What is on the stage

    /** The first screen: a spark swings over someone who would like it. */
    fun rest(at: Act, who: Friend) {
        stage = null; held = false; afterOver = -1f; owed = 0f; act = at; friend = who; helping = false; teaching = false
        Stage(TITLE, live = true).let { s -> s.bodies[0].vx = 5f; show = s; painter?.reset(s, 0) }
        load(); nudge()
    }

    fun start(s: Stage, who: Friend, best: Int, help: Boolean, teach: Boolean) {
        stage = s; show = null; held = false; afterOver = -1f; ended = false; owed = 0f; letGo(); this.best = best; friend = who; act = s.level.act; helping = help; teaching = teach; done = 0; s.helped = help; trailLeft = 0f
        painter?.reset(s, best)
        load(); nudge()
    }

    private var loaded: SceneArt? = null
    /** Fetches the pictures for what's on now; until they're there, the clock waits. */
    private fun load() {
        val p = painter ?: return
        ready = false
        if (width == 0) return
        val turn = ++loading; val w = width; val h = height; val a = act; val b = stage?.level?.boss; val f = friend; val had = loaded
        if (had != null && had.act == a && had.boss == b && had.friend.friend == f) { p.use(had, w, h, safe); ready = true; return } // Again
        loader.execute {
            if (turn != loading) return@execute // something newer is on its way
            val set = SceneArt(context.assets, a, b, if (had?.friend?.friend == f) had.friend else FriendArt(context.assets, f))
            main.post { if (turn == loading) { loaded = set; p.use(set, w, h, safe); ready = true; nudge(); invalidate() } }
        }
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) = load()

    // ---- Time

    /** The next touch to show, if there is one. */
    private val next: Touch? get() = stage?.let { s -> val how = s.level.how; if (s.over) null else if (helping) how.getOrNull(done) else if (teaching && s.touches == 0) how.firstOrNull() else null }
    /** With help, time stands still until the right touch comes. */
    private val waiting: Boolean get() = helping && next.let { it != null && stage!!.time >= it.at }

    private fun advance(dt: Float) {
        val s = stage ?: show
        if (held || !ready || s == null) return
        next?.let { if (waiting && it.what == Touch.Kind.LET_GO && grip < 0) { s.touch(it); done++ } } // let go too soon
        owed += dt
        while (owed >= STEP_S) { owed -= STEP_S; if (!waiting) s.step() }
        s.eachEvent(seeEvent)
        if (s === show && s.time > 0f) s.bodies[0].run { vx += (if (vx > 0) 0.5f else -0.5f) * dt } // or it would come to rest
        if (s !== show) {
            if (s.over && !ended) { ended = true; letGo(); afterOver = if (s.fed) AFTER_FED_S else AFTER_LOST_S }
            if (afterOver >= 0f) { afterOver -= dt; if (afterOver < 0f) onOver(s) }
        }
        trailLeft = max(0f, trailLeft - dt * 4f)
        sounds.step(dt); painter?.step(dt, s)
    }

    override fun onDraw(c: Canvas) {
        val began = System.nanoTime(); val p = painter; val s = stage ?: show
        c.drawColor(Palette.INK)
        if (p != null && p.ready && ready && s != null) {
            p.draw(c, s)
            if (stage != null) { next?.let { p.show(c, s, it, if (helping) max(0f, it.at - s.time) else 0f) }; if (trailLeft > 0f) p.trail(c, trailX, trailY, trail, trailLeft) }
        }
        meter?.run { work(System.nanoTime() - began); draw(c, height) }
    }

    // ---- The player

    /** A finger that comes down on a thing works it. Anywhere else, it cuts every thread that it crosses. */
    @SuppressLint("ClickableViewAccessibility") // where it is touched is the point
    override fun onTouchEvent(e: MotionEvent): Boolean {
        val s = stage ?: return false; val p = painter ?: return true
        if (held || s.over || !ready) { grip = NOTHING; return true }
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN -> { lastX = e.x; lastY = e.y; snipped = false; trail = 0; mark(e.x, e.y); grip = take(s, p, p.ux(e.x), p.uy(e.y)) }
            MotionEvent.ACTION_MOVE -> { for (i in 0 until e.historySize) go(s, p, e.getHistoricalX(i), e.getHistoricalY(i)); go(s, p, e.x, e.y) }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> { if (grip == BLADE && e.actionMasked == MotionEvent.ACTION_UP) go(s, p, e.x, e.y); letGo() }
        }
        return true
    }
    private fun mark(x: Float, y: Float) { if (trail == TRAIL) { for (i in 1 until TRAIL) { trailX[i - 1] = trailX[i]; trailY[i - 1] = trailY[i] }; trail-- }; trailX[trail] = x; trailY[trail] = y; trail++; trailLeft = 1f }

    /** Does what a finger at (x, y) does at once, and says what it holds on to. */
    private fun take(s: Stage, p: Painter, x: Float, y: Float): Int {
        if (s.endless) { for (i in s.threads.indices) if (!s.threads[i].cut) { s.cut(i); s.strands[i].snip(NODES / 2); feel() }; return NOTHING }
        val near = max(0.8f, NEAR_DP * dp / p.unit); var which = NOTHING; var least = near
        for (i in s.parts.indices) {
            val d = when (val q = s.parts[i]) {
                is Fan -> hypot(q.x - x, q.y - y); is Reel -> if (s.tied(i)) hypot(q.x - x, q.y - y) else 99f
                is Rail -> if (s.tied(i)) hypot(s.pinX(i) - x, s.pinY(i) - y) else 99f
                is Jelly -> s.spark?.let { if (it.jelly == i) hypot(it.x - x, it.y - y) else 99f } ?: 99f
                is Bag -> s.bodies.minOf { b -> if (b.live && b.bag && s.threads.any { it.part == i && !it.cut && s.bodies[it.body] === b }) hypot(b.x - x, b.y - y) else 99f }
                else -> 99f
            }
            if (d < least) { least = d; which = i }
        }
        if (s.level.lamp && abs(y - LAMP_Y) < near * 1.2f) { val d = abs(x - 8 - s.lamp * LAMP_LONG); if (d < near * 1.4f && d < least + 0.3f) which = LAMP }
        if (which == NOTHING) return BLADE
        if (helping) return if (waiting && next!!.on == which && next!!.what != Touch.Kind.SNIP) { if (next!!.what != Touch.Kind.SLIDE) { s.touch(next!!); done++; feel() } else offset = grabbed(s, which, x); which } else NOTHING
        if (which == LAMP) { offset = grabbed(s, which, x); s.slide(LAMP, s.lamp); feel(); return which }
        when (s.parts[which]) {
            is Fan, is Jelly -> { if (s.tap(which)) feel(); return NOTHING }
            is Reel -> { if (s.hold(which)) feel(); return which }
            is Rail -> { s.slide(which, s.state[which]); feel(); offset = 0f; return which }
            is Bag -> { val t = s.threads.indexOfFirst { it.part == which && !it.cut }; if (t >= 0 && s.cut(t)) { s.strands[t].snip(NODES / 2); feel() }; return NOTHING }
            else -> return NOTHING
        }
    }
    private fun grabbed(s: Stage, i: Int, x: Float) = if (i == LAMP) x - 8 - s.lamp * LAMP_LONG else 0f
    private fun feel() { performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP) }

    private fun go(s: Stage, p: Painter, px: Float, py: Float) {
        when {
            grip == BLADE -> {
                val ax = p.ux(lastX); val ay = p.uy(lastY); val bx = p.ux(px); val by = p.uy(py)
                if (helping) { val t = next; if (waiting && t!!.what == Touch.Kind.SNIP) { val i = s.threads.indexOfFirst { it.part == t.on && !it.cut }; if (i >= 0) { val at = s.strands[i].crossed(ax, ay, bx, by); if (at > 0) { s.touch(t); s.strands[i].snip(at); done++; feel() } } } }
                else if (s.swipe(ax, ay, bx, by, snipped)) { snipped = true; feel() }
                mark(px, py)
            }
            grip == LAMP || grip >= 0 && s.parts[grip] is Rail -> {
                val to = if (grip == LAMP) (p.ux(px) - offset - 8) / LAMP_LONG else (s.parts[grip] as Rail).let { r -> ((p.ux(px) - r.x) * (r.x2 - r.x) + (p.uy(py) - r.y) * (r.y2 - r.y)) / (r.long * r.long) }
                if (!helping) s.slide(grip, to, fresh = false)
                else { val t = next; if (waiting && t!!.what == Touch.Kind.SLIDE && t.on == grip && abs(to - t.to) < 0.14f) { s.touch(t); done++; feel(); grip = NOTHING } }
            }
        }
        lastX = px; lastY = py
    }

    /** Space or enter snips on the Long Swing. */
    override fun onKeyDown(code: Int, e: KeyEvent): Boolean {
        val s = stage; if (s == null || held || s.over || !s.endless || code != KeyEvent.KEYCODE_SPACE && code != KeyEvent.KEYCODE_ENTER && code != KeyEvent.KEYCODE_DPAD_CENTER) return super.onKeyDown(code, e)
        painter?.let { take(s, it, 0f, 0f) }; return true
    }

    fun letGo() { val s = stage; val g = grip; if (s != null && g >= 0 && g < s.parts.size && s.parts[g] is Reel) { if (!helping) s.letGo(g) else if (waiting && next!!.what == Touch.Kind.LET_GO) { s.touch(next!!); done++ } }; grip = NOTHING }
    fun carryOn() { held = false; nudge() }
    fun release() { sleep(); loader.shutdown() }

    /** Frames a second, and the most work any one of them took. Debug builds only. */
    private class FrameMeter {
        private val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Palette.CREAM; typeface = Fonts.display; textSize = 22f; textAlign = Paint.Align.CENTER }
        private var frames = 0; private var time = 0f; private var worst = 0L; private var text = ""
        fun work(ns: Long) { worst = max(worst, ns) }
        fun frame(dt: Float) { frames++; time += dt; if (time < 1f) return; text = "${(frames / time + 0.5f).toInt()} fps, ${worst / 1_000_000} ms"; frames = 0; time = 0f; worst = 0L }
        fun draw(c: Canvas, h: Int) = c.drawText(text, c.width / 2f, h - 8f, p)
    }

    private companion object {
        const val NOTHING = -1; const val BLADE = -2
        val TITLE = Level(0, "friend 3.4 2.6; spark 5.6 5.4; pin 6.4 9.4")
    }
}
