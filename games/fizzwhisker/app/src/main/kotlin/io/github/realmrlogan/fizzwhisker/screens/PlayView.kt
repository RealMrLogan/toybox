package io.github.realmrlogan.fizzwhisker.screens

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
import io.github.realmrlogan.fizzwhisker.Fonts
import io.github.realmrlogan.fizzwhisker.Palette
import io.github.realmrlogan.fizzwhisker.play.Event
import io.github.realmrlogan.fizzwhisker.play.Jet
import io.github.realmrlogan.fizzwhisker.play.Place
import io.github.realmrlogan.fizzwhisker.play.Run
import io.github.realmrlogan.fizzwhisker.play.STEP_S
import io.github.realmrlogan.fizzwhisker.play.Suit
import io.github.realmrlogan.fizzwhisker.play.What
import io.github.realmrlogan.fizzwhisker.scene.Art
import io.github.realmrlogan.fizzwhisker.scene.HeroArt
import io.github.realmrlogan.fizzwhisker.scene.PlaceArt
import io.github.realmrlogan.fizzwhisker.scene.Scene
import java.util.concurrent.Executors
import kotlin.math.max
import kotlin.math.sin

private const val MAX_FRAME_S = 1f / 20 // after a stall the game slows down rather than jumping ahead
private const val AFTER_S = 0.9f
private const val REST_TILL = 4000f     // the flight behind the first screen begins again here

/** Runs the clock, turns fingers and keys into what the captain does, and draws the scene. Everything but loading is on the main thread. */
@SuppressLint("ViewConstructor")
class PlayView(context: Context, private val sounds: Sounds, private val onPlace: (Place, Boolean) -> Unit, private val onOver: (Run) -> Unit) : View(context) {
    private val dp = resources.displayMetrics.density
    private val loader = Executors.newSingleThreadExecutor()
    private val main = Handler(Looper.getMainLooper())
    private var scene: Scene? = null

    var run: Run? = null; private set
    /** The one behind the first screen, where the captain flies by themself. */
    private var show: Run? = null
    private var suit = Suit.CAPTAIN; private var jet = Jet.COLA
    private var best = 0; private var goals: List<String> = emptyList(); private var hint = ""; private var goal = 0
    /** Keeps the run where it is, under the pause card. */
    var held = false
    var safeLeft = 0f; private set
    var safeRight = 0f; private set
    /** Seconds till the card after a run, once it has [ended], and those that the picture stands still after a big knock. */
    private var afterOver = -1f; private var ended = false; private var still = 0f
    private var lastNs = 0L; private var owed = 0f; private var awake = false
    private var fingers = 0; private var key = false

    private val seeEvent: (Event) -> Unit = { e ->
        val r = run ?: show
        if (r != null) scene?.see(e, r)
        if (run != null) {
            sounds.play(e)
            when (e.what) {
                What.BOSS_COMES -> { onPlace(r!!.place, true); fetch(Place.entries[(e.n + 1) % Place.entries.size]) }
                What.BOSS_HIT -> still = 0.08f
                What.BOSS_GONE -> { still = 0.14f; onPlace(r!!.place, false) }
                What.PLACE -> onPlace(r!!.place, false)
                What.OUCH -> { still = 0.12f; performHapticFeedback(HapticFeedbackConstants.LONG_PRESS) }
                else -> {}
            }
        }
    }
    private val meter = if (context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0) FrameMeter() else null

    init {
        isFocusable = true
        loader.execute { val a = Art(context.assets); main.post { scene = Scene(a, dp).also { it.size(width, height, safeLeft, safeRight) }; begin(); dress(); (run ?: show)?.let { fetch(it.place) } } }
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
    fun sleep() { awake = false; Choreographer.getInstance().removeFrameCallback(frame); sounds.quiet() }
    private fun nudge() { if (awake) { lastNs = 0L; Choreographer.getInstance().run { removeFrameCallback(frame); postFrameCallback(frame) } } }

    fun clearOfCamera(left: Float, right: Float) { if (left == safeLeft && right == safeRight) return; safeLeft = left; safeRight = right; fit() }

    // ---- What is on the screen

    /** The first screen. */
    fun rest(at: Place, suit: Suit, jet: Jet) {
        run = null; held = false; afterOver = -1f; owed = 0f; this.suit = suit; this.jet = jet; goals = emptyList(); hint = ""; goal = 0; letGo()
        show = Run(at, 5, calm = true); begin(); dress(); fetch(at); nudge()
    }

    /** [goals] are what the missions say, and [goal] is how far to go for all of the day's stars. */
    fun start(r: Run, suit: Suit, jet: Jet, best: Int, goals: List<String>, hint: String, goal: Int = 0) {
        run = r; show = null; held = false; afterOver = -1f; ended = false; owed = 0f; still = 0f; this.suit = suit; this.jet = jet; this.best = best; this.goals = goals; this.hint = hint; this.goal = goal; letGo()
        begin(); dress(); fetch(r.place); nudge()
    }

    private fun begin() { val s = scene ?: return; val r = run ?: show; s.reset(r, best, goals, hint, goal); if (r != null && width > 0) r.ahead = s.ahead }

    /** Gets the pictures of a place ready. Until those of the first are there, the clock waits. */
    private fun fetch(p: Place) { val s = scene ?: return; if (s.has(p)) return; loader.execute { val a = PlaceArt(context.assets, p); main.post { val r = run ?: show; if (r != null && (r.place == p || r.place.ordinal == (p.ordinal + Place.entries.size - 1) % Place.entries.size)) s.use(a); nudge() } } }
    private fun dress() { val s = scene ?: return; val u = suit; val j = jet; if (s.wears(u, j)) return; loader.execute { val a = HeroArt(context.assets, u, j); main.post { if (u == suit && j == jet) s.wear(a); nudge() } } }

    private fun fit() { val s = scene ?: return; s.size(width, height, safeLeft, safeRight); (run ?: show)?.ahead = s.ahead; invalidate() }
    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) = fit()

    // ---- Time

    private fun advance(dt: Float) {
        val r = run ?: show; val s = scene
        if (held || r == null || s == null || !s.ready) return
        if (still > 0f) { still -= dt; return }
        owed += dt
        while (owed >= STEP_S) { if (r === show) r.held = r.body.y < 3.6f + 1.9f * sin(r.time * 0.8f); r.step(); owed -= STEP_S }
        r.eachEvent(seeEvent)
        if (r === show) { if (r.x > REST_TILL) { show = Run(r.place, 5, calm = true); begin() } }
        else {
            if (r.over && !ended) { ended = true; letGo(); afterOver = AFTER_S }
            if (afterOver >= 0f) { afterOver -= dt; if (afterOver < 0f) onOver(r) }
        }
        sounds.step(dt, r === run && r.phase == Run.Phase.FLY && (r.held && r.body.ride == null || r.fizz > 0f))
        s.step(dt, r)
    }

    override fun onDraw(c: Canvas) {
        val from = System.nanoTime(); val s = scene; val r = run ?: show
        if (s != null && s.shows && r != null) s.draw(c, r) else c.drawColor(Palette.YELLOW)
        meter?.run { work(System.nanoTime() - from); draw(c, height) }
    }

    // ---- The player

    private fun press() { run?.let { val on = fingers > 0 || key; if (it.phase == Run.Phase.GASP && on && !it.held) it.gasp(); it.held = on } }

    /** A finger anywhere, for as long as it stays. */
    @SuppressLint("ClickableViewAccessibility") // it isn't a click: how long it lasts is the point
    override fun onTouchEvent(e: MotionEvent): Boolean {
        val r = run ?: return false
        if (held || r.over || scene?.ready != true) { fingers = 0; return true }
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN -> fingers = 1
            // Another finger is another tap, for those who drum with two.
            MotionEvent.ACTION_POINTER_DOWN -> { r.held = false; if (r.phase == Run.Phase.FLY) r.step(); fingers = e.pointerCount }
            MotionEvent.ACTION_POINTER_UP -> fingers = e.pointerCount - 1
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> fingers = 0
        }
        press()
        return true
    }

    override fun onKeyDown(code: Int, e: KeyEvent): Boolean = key(code, true) || super.onKeyDown(code, e)
    override fun onKeyUp(code: Int, e: KeyEvent): Boolean = key(code, false) || super.onKeyUp(code, e)

    private fun key(code: Int, down: Boolean): Boolean {
        val r = run ?: return false
        if (held || r.over || code != KeyEvent.KEYCODE_SPACE && code != KeyEvent.KEYCODE_DPAD_UP && code != KeyEvent.KEYCODE_DPAD_CENTER && code != KeyEvent.KEYCODE_ENTER && code != KeyEvent.KEYCODE_W) return false
        key = down; press()
        return true
    }

    fun letGo() { fingers = 0; key = false; run?.held = false }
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
