package io.github.realmrlogan.skiddlefrost.screens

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
import io.github.realmrlogan.skiddlefrost.Fonts
import io.github.realmrlogan.skiddlefrost.Palette
import io.github.realmrlogan.skiddlefrost.play.Event
import io.github.realmrlogan.skiddlefrost.play.Hat
import io.github.realmrlogan.skiddlefrost.play.Ink
import io.github.realmrlogan.skiddlefrost.play.Level
import io.github.realmrlogan.skiddlefrost.play.MOST_THINGS
import io.github.realmrlogan.skiddlefrost.play.Place
import io.github.realmrlogan.skiddlefrost.play.Ride
import io.github.realmrlogan.skiddlefrost.play.Run
import io.github.realmrlogan.skiddlefrost.play.STEP_S
import io.github.realmrlogan.skiddlefrost.play.Thing
import io.github.realmrlogan.skiddlefrost.play.ThingKind
import io.github.realmrlogan.skiddlefrost.play.What
import io.github.realmrlogan.skiddlefrost.scene.Art
import io.github.realmrlogan.skiddlefrost.scene.Frame
import io.github.realmrlogan.skiddlefrost.scene.Outfit
import io.github.realmrlogan.skiddlefrost.scene.PlaceArt
import io.github.realmrlogan.skiddlefrost.scene.Scene
import java.util.concurrent.Executors
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min

private const val MAX_FRAME_S = 1f / 20 // after a stall the game slows down rather than jumping ahead
private const val AFTER_WON_S = 1.7f    // the party is seen before the card comes
private const val AFTER_LOST_S = 0.9f   // and the sled goes back for another try
private const val SHOW_SPEED = 13f      // how fast the lines behind the first screen draw themselves
private const val RUB_REACH = 1.2f

/** What a finger on the glass does. */
enum class Tool(val ink: Ink? = null, val kind: ThingKind? = null) { SLIDE(Ink.SLIDE), ZIP(Ink.ZIP), BOUNCE(Ink.BOUNCE), RUB, TEASEL, MALLOW(kind = ThingKind.MALLOW), CUP(kind = ThingKind.CUP), MUG(kind = ThingKind.MUG) }

/** Runs the clock, turns fingers and keys into lines, and draws the scene. Everything but loading is on the main thread. */
@SuppressLint("ViewConstructor")
class PlayView(context: Context, private val sounds: Sounds, private val onChange: () -> Unit, private val onMissed: (Run) -> Unit, private val onOver: (Run) -> Unit) : View(context) {
    private val dp = resources.displayMetrics.density
    private val loader = Executors.newSingleThreadExecutor()
    private val main = Handler(Looper.getMainLooper())
    internal var scene: Scene? = null; private set
    private var loading = 0

    var run: Run? = null; private set
    /** The one behind the first screen: its lines draw themselves. */
    private var show: Run? = null
    var place = Place.COTTAGE; private set
    private var hat = Hat.BERRY; private var ride = Ride.SPOON
    private var best = 0
    private var frame = Frame(0, 0, 0, 0)
    /** Keeps the run where it is, under the pause card. */
    var held = false
    private var ready = false
    /** Seconds till something follows the end of a ride, once it has [ended]. */
    private var afterOver = -1f; private var ended = false
    private var lastNs = 0L
    private var owed = 0f
    private var awake = false
    var tool = Tool.SLIDE; set(v) { field = v; v.ink?.let { run?.pen?.ink = it } }

    private val seeEvent: (Event) -> Unit = { e -> scene?.see(e); if (run != null) { sounds.play(e); if (e.what == What.TUMBLE || e.what == What.WON) performHapticFeedback(HapticFeedbackConstants.LONG_PRESS) } }
    private val meter = if (context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0) FrameMeter() else null

    init {
        isFocusable = true; contentDescription = "The window"
        loader.execute { val a = Art(context.assets); main.post { scene = Scene(a, dp).also { it.reset(run ?: show) }; hint?.let { h -> scene?.say(h) }; scene?.guide = guide; load() } }
    }

    private val tick = object : Choreographer.FrameCallback {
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

    fun wake() { if (awake) return; awake = true; lastNs = 0L; Choreographer.getInstance().postFrameCallback(tick) }
    fun sleep() { awake = false; Choreographer.getInstance().removeFrameCallback(tick) }
    private fun nudge() { if (awake) { lastNs = 0L; Choreographer.getInstance().run { removeFrameCallback(tick); postFrameCallback(tick) } } }

    // ---- What is on the screen

    /** The first screen. */
    fun rest(at: Place, hat: Hat, ride: Ride, frame: Frame) {
        letGo(); run = null; held = false; afterOver = -1f; owed = 0f; place = at; this.hat = hat; this.ride = ride; this.frame = frame; hint = null; guide = null
        newShow(); load(); nudge()
    }
    private fun newShow() { val upright = height > width; Run(Level.show(place, upright)).let { show = it; scene?.reset(it) }; shownPart = 0; shownAt = 0; shownOwed = 0f; ended = false }

    fun start(r: Run, at: Place, hat: Hat, ride: Ride, best: Int, frame: Frame) {
        letGo(); run = r; show = null; held = false; afterOver = -1f; ended = false; owed = 0f; this.hat = hat; this.ride = ride; this.best = best; place = at; this.frame = frame; tool = Tool.SLIDE; hint = null; guide = null
        scene?.reset(r); load(); nudge()
    }

    /** The screen was turned, or the player looks out of another house. */
    fun fit(frame: Frame, at: Place = place) { this.frame = frame; place = at; if (show != null) newShow(); load(); nudge() }

    private var hint: String? = null; private var guide: List<io.github.realmrlogan.skiddlefrost.play.Guide>? = null
    fun say(s: String) { hint = s; scene?.say(s) }
    /** Dots along the way that is sure to work. */
    fun showWay() { guide = run?.level?.way; scene?.guide = guide; run?.pen?.dots = guide }

    /** For the loader only. */
    private var lastSet: PlaceArt? = null; private var lastOutfit: Outfit? = null

    /** Makes the pictures for what's on now at the size it has now; until they're there, the clock waits. */
    private fun load() {
        val s = scene ?: return
        ready = false
        if (width == 0) return
        val turn = ++loading; val w = width; val h = height; val p = place; val f = frame; val a = hat; val b = ride
        loader.execute {
            if (turn != loading) return@execute // something newer is on its way
            // What the last window had is used again, so the next one in the same house is there at once.
            val set = lastSet?.takeIf { it.place == p && it.w == w && it.h == h && it.frame == f } ?: PlaceArt(context.assets, p, w, h, f).also { lastSet = it }
            val outfit = lastOutfit?.takeIf { it.hat == a && it.ride == b } ?: Outfit(context.assets, a, b).also { lastOutfit = it }
            main.post { if (turn == loading) { s.use(set, outfit); ready = true; nudge(); invalidate() } }
        }
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) { if (show != null) newShow(); load() }

    // ---- Time

    private fun advance(dt: Float) {
        val r = run ?: show
        if (held || !ready || r == null) return
        if (r === show) draw(r, dt)
        owed += dt * r.pace
        while (owed >= STEP_S) { r.step(); owed -= STEP_S }
        r.eachEvent(seeEvent)
        if (r.over && !ended) { ended = true; if (!r.free) letGo(); afterOver = if (r.won) AFTER_WON_S else if (r.endless) 1.3f else AFTER_LOST_S }
        if (afterOver >= 0f) { afterOver -= dt; if (afterOver < 0f) follow(r) }
        val s = scene ?: return
        s.step(dt, r)
        moved = max(0f, moved - dt * 5)
        if (hand == Hand.DRAW) { if (r.riding) draw(fx, fy); s.drew(s.wx(fx), s.wy(fy), dt * moved) } // the window moves under a finger that rests
        val b = if (r.tumbled) r.ball else r.sled; val on = r === run && r.riding && !r.over
        sounds.step(dt, if (hand == Hand.DRAW && !r.pen.cold || hand == Hand.RUB) min(0.7f, moved) else 0f, if (on && b.touching) min(0.6f, b.speed * 0.035f) else 0f, if (on && b.speed > 7f) min(0.6f, (b.speed - 7f) * 0.05f) else 0f)
    }

    /** What comes after a ride. */
    private fun follow(r: Run) {
        ended = false
        when {
            r === show -> newShow()
            r.endless || r.won && !r.free -> onOver(r)
            else -> { r.halt(); if (!r.free) onMissed(r); onChange() }
        }
    }

    // The lines behind the first screen
    private var shownPart = 0; private var shownAt = 0; private var shownOwed = 0f
    private fun draw(r: Run, dt: Float) {
        if (r.riding) return
        shownOwed += dt * SHOW_SPEED
        while (shownOwed > 0f) {
            val g = r.level.way.getOrNull(shownPart)
            if (g == null) { if (shownOwed > SHOW_SPEED * 0.03f) r.ride(); return }
            val p = g.points; val i = shownAt; if (i + 3 >= p.size) { shownPart++; shownAt = 0; continue }
            r.pane.add(p[i], p[i + 1], p[i + 2], p[i + 3], g.ink, 1); shownOwed -= hypot(p[i + 2] - p[i], p[i + 3] - p[i + 1]); shownAt += 2
        }
    }

    override fun onDraw(c: Canvas) {
        val from = System.nanoTime()
        val s = scene
        val r = run ?: show
        if (s != null && s.ready && (ready || run == null) && r != null) { s.draw(c, r); if (r === run) s.hud(c, r, best) } else c.drawColor(Palette.PALE)
        meter?.run { work(System.nanoTime() - from); draw(c, height) }
    }

    // ---- The player

    private enum class Hand { NONE, DRAW, RUB, PUT, PINCH }
    private var hand = Hand.NONE; private var id = 0
    private var fx = 0f; private var fy = 0f; private var moved = 0f
    private var spread = 0f; private var midX = 0f; private var midY = 0f
    private var putting = -1

    fun go() { val r = run ?: return; if (held || r.riding) return; letGo(); ended = false; afterOver = -1f; r.ride(); onChange() }
    fun halt() { val r = run ?: return; if (!r.riding || r.endless || r.won && !r.free) return; ended = false; afterOver = -1f; r.halt(); onChange() }
    fun undo() { val r = run ?: return; if (!r.free) halt(); letGo(); if (r.pen.undo()) sounds.undo(); onChange() }
    fun wipe() { val r = run ?: return; if (!r.free) halt(); letGo(); r.pen.wipe(); sounds.undo(); onChange() }

    /** One finger does what the tool does; two move the window about. */
    @SuppressLint("ClickableViewAccessibility") // it isn't a click: where it goes is the point
    override fun onTouchEvent(e: MotionEvent): Boolean {
        val r = run ?: return false; val s = scene ?: return true
        if (held || !ready) { letGo(); return true }
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN -> { id = e.getPointerId(0); touch(r, s, e.x, e.y) }
            MotionEvent.ACTION_POINTER_DOWN -> if (!r.endless && e.pointerCount == 2) { if (hand == Hand.DRAW) r.pen.cancel() else letGo(); hand = Hand.PINCH; pinch(e); onChange() }
            MotionEvent.ACTION_MOVE -> if (hand == Hand.PINCH) {
                if (e.pointerCount < 2) return true
                val was = spread; val x = midX; val y = midY; pinch(e); s.pinch(r, midX - x, midY - y, if (was > 1f) spread / was else 1f, x, y)
            } else {
                val i = e.findPointerIndex(id); if (i < 0) return true
                for (h in 0 until e.historySize) drag(r, s, e.getHistoricalX(i, h), e.getHistoricalY(i, h))
                drag(r, s, e.getX(i), e.getY(i))
            }
            MotionEvent.ACTION_POINTER_UP -> if (hand != Hand.PINCH && e.getPointerId(e.actionIndex) == id) letGo()
            MotionEvent.ACTION_UP -> letGo()
            MotionEvent.ACTION_CANCEL -> { if (hand == Hand.DRAW) { r.pen.cancel(); hand = Hand.NONE }; letGo() }
        }
        return true
    }
    private fun pinch(e: MotionEvent) { midX = (e.getX(0) + e.getX(1)) / 2; midY = (e.getY(0) + e.getY(1)) / 2; spread = hypot(e.getX(0) - e.getX(1), e.getY(0) - e.getY(1)) }

    private fun touch(r: Run, s: Scene, px: Float, py: Float) {
        fx = px; fy = py
        if (px < s.glassLeft || px > s.glassRight || py < s.glassTop || py > s.glassBottom) return
        if (r.over) { if (!r.won && !r.endless) halt(); return }
        if (r.riding && !r.free && !r.endless) { if (r.tumbled) halt(); return }
        val x = s.wx(px); val y = s.wy(py); val t = tool
        if (r.endless && !r.riding) { r.ride(); onChange() }
        when {
            t.ink != null -> { hand = Hand.DRAW; r.pen.ink = t.ink; r.pen.start(x, y); if (r.warmAt(x, y) && !r.endless) s.say("No frost there! Start where it's frosty.") }
            t == Tool.RUB -> { hand = Hand.RUB; r.pen.rubStart(x, y); peel(r, x, y) }
            t == Tool.TEASEL -> if (!r.riding) { hand = Hand.PUT; putting = -1; r.moveStart(x, y); sounds.stick() }
            t.kind != null -> {
                val at = r.things.indexOfFirst { it.kind == t.kind && hypot(it.x - x, it.y - y) < 1.3f } // picked up again
                if (at >= 0) putting = at else if (r.things.size < MOST_THINGS) { r.things += Thing(t.kind, x, y); putting = r.things.lastIndex } else { s.say("That's all the stickers that fit!"); return }
                hand = Hand.PUT; sounds.stick()
            }
        }
    }

    private fun drag(r: Run, s: Scene, px: Float, py: Float) {
        moved = min(1f, moved + (abs(px - fx) + abs(py - fy)) / (60 * dp)); fx = px; fy = py; val x = s.wx(px); val y = s.wy(py)
        when (hand) {
            Hand.DRAW -> draw(px, py)
            Hand.RUB -> { r.pen.rubMove(x, y); peel(r, x, y) }
            Hand.PUT -> if (putting < 0) { if (!r.riding) r.moveStart(x, y) } else r.things.getOrNull(putting)?.let { r.things[putting] = Thing(it.kind, x.coerceIn(0f, r.level.w), y.coerceIn(0f, r.level.h)) }
            else -> Unit
        }
    }
    private fun draw(px: Float, py: Float) {
        val r = run ?: return; val s = scene ?: return; val was = r.pen.cold
        r.pen.move(s.wx(px.coerceIn(s.glassLeft, s.glassRight)), s.wy(py.coerceIn(s.glassTop, s.glassBottom)))
        if (r.pen.cold && !was) s.say(if (r.free) "The window is full! Rub something out." else if (r.endless) "Brr! Lift your finger to warm it up." else "Your finger is cold! Rub some lines out.")
    }
    private fun peel(r: Run, x: Float, y: Float) { if (!r.free) return; for (i in r.things.indices.reversed()) if (hypot(r.things[i].x - x, r.things[i].y - y) < RUB_REACH) { r.things.removeAt(i); sounds.undo() } }

    /** Whatever the finger was doing is done. */
    fun letGo() {
        val r = run; val was = hand; hand = Hand.NONE; putting = -1; if (r == null || was == Hand.NONE) return
        if (was == Hand.DRAW) r.pen.lift() else if (was == Hand.RUB) r.pen.rubEnd()
        onChange()
    }

    override fun onKeyDown(code: Int, e: KeyEvent): Boolean {
        val r = run; if (r == null || held || e.repeatCount > 0) return super.onKeyDown(code, e)
        when (code) { KeyEvent.KEYCODE_SPACE, KeyEvent.KEYCODE_ENTER, KeyEvent.KEYCODE_DPAD_CENTER -> if (r.riding) halt() else go(); KeyEvent.KEYCODE_DEL, KeyEvent.KEYCODE_Z -> undo(); else -> return super.onKeyDown(code, e) }
        return true
    }

    fun carryOn() { held = false; nudge() }
    fun release() { sleep(); loader.shutdown() }

    /** Frames a second, and the most work any one of them took. Debug builds only. */
    private class FrameMeter {
        private val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Palette.INK; typeface = Fonts.display; textSize = 22f; textAlign = Paint.Align.CENTER }
        private var frames = 0; private var time = 0f; private var worst = 0L; private var text = ""
        fun work(ns: Long) { worst = max(worst, ns) }
        fun frame(dt: Float) {
            frames++; time += dt
            if (time < 1f) return
            text = "${(frames / time + 0.5f).toInt()} fps, ${worst / 1_000_000} ms"
            frames = 0; time = 0f; worst = 0L
        }
        fun draw(c: Canvas, h: Int) = c.drawText(text, c.width / 2f, h - 8f, p)
    }
}
