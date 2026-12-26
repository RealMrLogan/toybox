package io.github.realmrlogan.dabblewing.screens

import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.ApplicationInfo
import android.graphics.Canvas
import android.graphics.Paint
import android.os.Handler
import android.os.Looper
import android.view.Choreographer
import android.view.KeyEvent
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import io.github.realmrlogan.dabblewing.Fonts
import io.github.realmrlogan.dabblewing.Palette
import io.github.realmrlogan.dabblewing.play.Coat
import io.github.realmrlogan.dabblewing.play.Event
import io.github.realmrlogan.dabblewing.play.Level
import io.github.realmrlogan.dabblewing.play.Place
import io.github.realmrlogan.dabblewing.play.Run
import io.github.realmrlogan.dabblewing.play.STEP_S
import io.github.realmrlogan.dabblewing.play.What
import io.github.realmrlogan.dabblewing.scene.Art
import io.github.realmrlogan.dabblewing.scene.PlaceArt
import io.github.realmrlogan.dabblewing.scene.Scene
import java.util.concurrent.Executors
import kotlin.math.max

private const val MAX_FRAME_S = 1f / 20 // after a stall the game slows down rather than jumping ahead
private const val AFTER_WON_S = 2.1f    // the party is seen before the card comes
private const val AFTER_LOST_S = 1.2f
private const val REST_TILL = 9000f    // the hills behind the first screen begin again here

/** Runs the clock, turns fingers and keys into what Dab does, and draws the scene. Everything but loading is on the main thread. */
@SuppressLint("ViewConstructor")
class PlayView(context: Context, private val sounds: Sounds, private val onBoss: () -> Unit, private val onOver: (Run) -> Unit) : View(context) {
    private val dp = resources.displayMetrics.density
    private val loader = Executors.newSingleThreadExecutor()
    private val main = Handler(Looper.getMainLooper())
    private var scene: Scene? = null
    private var loading = 0

    var run: Run? = null; private set
    /** The one behind the first screen: Dab goes over its hills with nobody touching. */
    private var show: Run? = null
    /** Where it is. The Long Way goes through any of the places. */
    var place = Place.POPPIES; private set
    private var moon = false
    private var coat = Coat.ACORN
    private var best = 0
    /** Keeps the run where it is, under the pause card. */
    var held = false
    var safeLeft = 0f; private set
    var safeRight = 0f; private set
    private var ready = false
    /** Seconds till the card after a climb, once it has [ended]. */
    private var afterOver = -1f
    private var ended = false
    private var lastNs = 0L
    private var owed = 0f
    private var awake = false

    private var fingers = 0; private var key = false

    private val seeEvent: (Event) -> Unit = { e ->
        scene?.see(e); if (run != null) sounds.play(e)
        if (e.what == What.BOSS_COMES) onBoss()
    }
    private val meter = if (context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0) FrameMeter() else null

    init {
        isFocusable = true
        loader.execute { val a = Art(context.assets); main.post { scene = Scene(a, dp).also { it.reset(run ?: show, best) }; load() } }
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

    fun clearOfCamera(left: Float, right: Float) { if (left == safeLeft && right == safeRight) return; safeLeft = left; safeRight = right; load() }

    // ---- What is on the screen

    /** The first screen. */
    fun rest(at: Level, coat: Coat) {
        run = null; held = false; afterOver = -1f; owed = 0f; place = at.place; moon = at.moon; this.coat = coat
        Run(Level(at.place, at.index, moon = at.moon, calm = true)).let { show = it; scene?.reset(it, 0) }
        load(); nudge()
    }

    fun start(r: Run, coat: Coat, best: Int) {
        run = r; show = null; held = false; afterOver = -1f; ended = false; owed = 0f; letGo(); this.coat = coat; this.best = best
        place = if (r.level.endless) Place.entries.random() else r.level.place; moon = r.level.moon
        scene?.reset(r, best)
        load(); nudge()
    }

    /** Makes the pictures for what's on now at the size it has now; until they're there, the clock waits. */
    private fun load() {
        val s = scene ?: return
        ready = false
        if (width == 0) return
        val turn = ++loading; val w = width; val h = height; val p = place; val m = moon; val b = run?.level?.boss; val k = coat
        loader.execute {
            if (turn != loading) return@execute // something newer is on its way
            val set = PlaceArt(context.assets, p, m, b, k, w, h)
            main.post { if (turn == loading) { s.use(set, safeLeft, safeRight); ready = true; nudge(); invalidate() } }
        }
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) = load()

    // ---- Time

    private fun advance(dt: Float) {
        val r = run ?: show
        if (held || !ready || r == null) return
        owed += dt
        while (owed >= STEP_S) { if (r === show) r.tucked = r.hills.slope(r.x) < -0.15f; r.step(); owed -= STEP_S }
        r.eachEvent(seeEvent)
        if (r === show) { if (r.x > REST_TILL) Run(r.level).let { show = it; scene?.reset(it, 0) } }
        else {
            if (r.over && !ended) { ended = true; letGo(); afterOver = if (r.won) AFTER_WON_S else AFTER_LOST_S }
            if (afterOver >= 0f) { afterOver -= dt; if (afterOver < 0f) onOver(r) }
        }
        sounds.step(dt)
        scene?.step(dt, r)
    }

    override fun onDraw(c: Canvas) {
        val from = System.nanoTime()
        val s = scene
        val r = run ?: show
        if (s != null && s.ready && (ready || run == null) && r != null) s.draw(c, r) else c.drawColor(Palette.PAPER)
        meter?.run { work(System.nanoTime() - from); draw(c, height) }
    }

    // ---- The player

    private fun tuck() { run?.let { val on = (fingers > 0 || key) && !it.over; if (on && !it.tucked) performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP); it.tucked = on } }

    /** A finger anywhere curls Dab up, for as long as it stays. */
    @SuppressLint("ClickableViewAccessibility") // it isn't a click: how long it lasts is the point
    override fun onTouchEvent(e: MotionEvent): Boolean {
        val r = run ?: return false
        if (held || r.over || !ready) { fingers = 0; return true }
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN, MotionEvent.ACTION_POINTER_DOWN -> fingers = e.pointerCount
            MotionEvent.ACTION_POINTER_UP -> fingers = e.pointerCount - 1
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> fingers = 0
        }
        tuck()
        return true
    }

    override fun onKeyDown(code: Int, e: KeyEvent): Boolean = key(code, true) || super.onKeyDown(code, e)
    override fun onKeyUp(code: Int, e: KeyEvent): Boolean = key(code, false) || super.onKeyUp(code, e)

    private fun key(code: Int, down: Boolean): Boolean {
        val r = run ?: return false
        if (held || r.over || code != KeyEvent.KEYCODE_SPACE && code != KeyEvent.KEYCODE_DPAD_DOWN && code != KeyEvent.KEYCODE_DPAD_CENTER && code != KeyEvent.KEYCODE_ENTER && code != KeyEvent.KEYCODE_S) return false
        key = down; tuck()
        return true
    }

    fun letGo() { fingers = 0; key = false; run?.tucked = false }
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
