package io.github.realmrlogan.waddlemore.screens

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
import io.github.realmrlogan.waddlemore.Fonts
import io.github.realmrlogan.waddlemore.Palette
import io.github.realmrlogan.waddlemore.play.Event
import io.github.realmrlogan.waddlemore.play.Flock
import io.github.realmrlogan.waddlemore.play.Learner
import io.github.realmrlogan.waddlemore.play.Place
import io.github.realmrlogan.waddlemore.play.Road
import io.github.realmrlogan.waddlemore.play.Run
import io.github.realmrlogan.waddlemore.play.STEP_S
import io.github.realmrlogan.waddlemore.play.Stage
import io.github.realmrlogan.waddlemore.play.What
import io.github.realmrlogan.waddlemore.scene.Art
import io.github.realmrlogan.waddlemore.scene.PlaceArt
import io.github.realmrlogan.waddlemore.scene.SQUASH
import io.github.realmrlogan.waddlemore.scene.Scene
import java.util.concurrent.Executors
import kotlin.math.abs
import kotlin.math.max

private const val MAX_FRAME_S = 1f / 20 // after a stall the game slows down rather than jumping ahead
private const val AFTER_WON_S = 1.2f    // the rows of ten are seen before the card comes
private const val AFTER_LOST_S = 1.3f
private const val SLOP_DP = 12f         // a finger that moves less than this has tapped

/** Runs the clock, turns fingers and keys into where the flock goes, and draws the scene. Everything but loading is on the main thread. */
@SuppressLint("ViewConstructor")
class PlayView(context: Context, private val sounds: Sounds, private val onBoss: () -> Unit, private val onOver: (Run) -> Unit) : View(context) {
    private val dp = resources.displayMetrics.density
    private val loader = Executors.newSingleThreadExecutor()
    private val main = Handler(Looper.getMainLooper())
    private var scene: Scene? = null
    private var loading = 0

    var run: Run? = null; private set
    /** The parade behind the first screen, which nobody steers. */
    private var show: Run? = null
    var place = Place.POND; private set
    private var flock = Flock.DUCK
    private var best = 0
    /** Keeps the run where it is, under the pause card. */
    var held = false
    var safeLeft = 0f; private set
    var safeRight = 0f; private set
    private var ready = false
    /** Seconds till the card after a run, once it has [ended]. */
    private var afterOver = -1f
    private var ended = false
    private var lastNs = 0L
    private var owed = 0f
    private var awake = false

    private var downX = 0f; private var downY = 0f; private var fromAim = 0f; private var dragging = false; private var touching = false

    private val seeEvent: (Event) -> Unit = { e ->
        (run ?: show)?.let { scene?.see(e, it) }; if (run != null) sounds.play(e)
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
    fun rest(at: Place, flock: Flock) {
        run = null; held = false; afterOver = -1f; owed = 0f; place = at; this.flock = flock
        Run(Road(at, 0, calm = true), Learner(Stage.COUNT, 0)).let { show = it; scene?.reset(it, 0) }
        load(); nudge()
    }

    fun start(r: Run, best: Int) {
        run = r; show = null; held = false; afterOver = -1f; ended = false; owed = 0f; letGo(); this.best = best; flock = r.flock; place = r.road.place
        scene?.reset(r, best)
        load(); nudge()
    }

    /** Fetches the pictures for what's on now; until they're there, the clock waits. */
    private fun load() {
        val s = scene ?: return
        ready = false
        if (width == 0) return
        val turn = ++loading; val w = width; val h = height; val p = place; val b = run?.road?.boss; val k = flock
        loader.execute {
            if (turn != loading) return@execute // something newer is on its way
            val set = PlaceArt(context.assets, p, b, k)
            main.post { if (turn == loading) { s.use(set, w, h, safeLeft, safeRight); ready = true; nudge(); invalidate() } }
        }
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) = load()

    // ---- Time

    private fun advance(dt: Float) {
        val r = run ?: show
        if (held || !ready || r == null) return
        owed += dt
        while (owed >= STEP_S) { r.step(); owed -= STEP_S }
        r.eachEvent(seeEvent)
        if (r !== show) {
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
        if (s != null && s.ready && (ready || run == null) && r != null) s.draw(c, r) else c.drawColor(Palette.CREAM)
        meter?.run { work(System.nanoTime() - from); draw(c, height) }
    }

    // ---- The player

    /** Slide to steer, from wherever the finger is. A tap sends the flock there, and on a sign it goes there in a hurry. */
    @SuppressLint("ClickableViewAccessibility") // where it is touched is the point; the keys do the same
    override fun onTouchEvent(e: MotionEvent): Boolean {
        val r = run ?: return false; val s = scene ?: return true
        if (held || r.over || !ready) { touching = false; return true }
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN -> { downX = e.x; downY = e.y; fromAim = r.aim; dragging = false; touching = true }
            MotionEvent.ACTION_MOVE -> if (touching) {
                if (!dragging && abs(e.y - downY) > SLOP_DP * dp) { dragging = true; downY = e.y }
                if (dragging) r.aim = fromAim + (e.y - downY) / (s.unit * SQUASH) * 1.15f
            }
            MotionEvent.ACTION_UP -> { if (touching && !dragging && abs(e.x - downX) < SLOP_DP * 2 * dp) tapped(r, (e.y - s.sy(0f)) / (s.unit * SQUASH)); touching = false }
            MotionEvent.ACTION_CANCEL -> touching = false
        }
        return true
    }

    private fun tapped(r: Run, y: Float) {
        val g = r.gate
        performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
        if (g == null) r.aim = y else { r.aim = g.middle(g.lane(y)); r.go() }
    }

    override fun onKeyDown(code: Int, e: KeyEvent): Boolean {
        val r = run ?: return super.onKeyDown(code, e)
        if (held || r.over) return super.onKeyDown(code, e)
        when (code) {
            KeyEvent.KEYCODE_DPAD_UP, KeyEvent.KEYCODE_W -> steer(r, -1)
            KeyEvent.KEYCODE_DPAD_DOWN, KeyEvent.KEYCODE_S -> steer(r, 1)
            KeyEvent.KEYCODE_DPAD_RIGHT, KeyEvent.KEYCODE_D, KeyEvent.KEYCODE_SPACE, KeyEvent.KEYCODE_ENTER, KeyEvent.KEYCODE_DPAD_CENTER -> r.go()
            else -> return super.onKeyDown(code, e)
        }
        return true
    }
    private fun steer(r: Run, way: Int) { val g = r.gate; r.aim = if (g != null) g.middle((g.lane(r.aim) + way).coerceIn(0, g.lanes - 1)) else r.aim + way * 0.8f }

    fun letGo() { touching = false }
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
