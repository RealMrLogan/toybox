package io.github.realmrlogan.leapleaf.screens

import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.ApplicationInfo
import android.graphics.Canvas
import android.graphics.Paint
import android.os.Handler
import android.os.Looper
import android.view.Choreographer
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.View
import io.github.realmrlogan.leapleaf.Fonts
import io.github.realmrlogan.leapleaf.Palette
import io.github.realmrlogan.leapleaf.play.Chapter
import io.github.realmrlogan.leapleaf.play.Event
import io.github.realmrlogan.leapleaf.play.Paper
import io.github.realmrlogan.leapleaf.play.Run
import io.github.realmrlogan.leapleaf.play.STEP_S
import io.github.realmrlogan.leapleaf.play.What
import io.github.realmrlogan.leapleaf.scene.Art
import io.github.realmrlogan.leapleaf.scene.Layout
import io.github.realmrlogan.leapleaf.scene.PageArt
import io.github.realmrlogan.leapleaf.scene.Scene
import java.util.concurrent.Executors
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max

private const val MAX_FRAME_S = 1f / 20 // after a stall the game slows down rather than jumping ahead
private const val AFTER_WON_S = 1.7f    // the party is seen before the card comes
private const val AFTER_LOST_S = 1.2f
private const val GAIN = 1.35f          // Tuck goes this much further than the finger
private const val TAP_MS = 230
private const val TAP_DP = 11f

/** Runs the clock, turns fingers and keys into what Tuck does, and draws the scene. Everything but loading is on the main thread. */
@SuppressLint("ViewConstructor")
class PlayView(context: Context, private val sounds: Sounds, private val onBoss: () -> Unit, private val onOver: (Run) -> Unit) : View(context) {
    private val dp = resources.displayMetrics.density
    private val loader = Executors.newSingleThreadExecutor()
    private val main = Handler(Looper.getMainLooper())
    private var scene: Scene? = null
    private var loading = 0

    var run: Run? = null; private set
    /** The one behind the page. The endless scroll goes through any of them. */
    var chapter = Chapter.MEADOW; private set
    private var paper = Paper.LEAF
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

    private var finger = -1
    private var lastX = 0f; private var downX = 0f; private var downY = 0f; private var downAt = 0L; private var strayed = false
    private var left = false; private var right = false

    private val seeEvent: (Event) -> Unit = { e ->
        scene?.see(e); sounds.play(e)
        if (e.what == What.BOSS_COMES) onBoss()
    }
    private val meter = if (context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0) FrameMeter() else null

    init {
        isFocusable = true
        loader.execute { val a = Art(context.assets); main.post { scene = Scene(a, dp).also { it.reset(run, best) }; load() } }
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
    fun rest(at: Chapter, paper: Paper) {
        run = null; held = false; afterOver = -1f; chapter = at; this.paper = paper
        scene?.reset(null, 0)
        load(); nudge()
    }

    fun start(r: Run, paper: Paper, best: Int) {
        run = r; held = false; afterOver = -1f; ended = false; owed = 0f; letGo(); chapter = if (r.page.endless) Chapter.entries.random() else r.page.chapter; this.paper = paper; this.best = best
        scene?.reset(r, best)
        load(); nudge()
    }

    /** Makes the pictures for what's on now at the size it has now; until they're there, the clock waits. */
    private fun load() {
        val s = scene ?: return
        ready = false
        if (width == 0) return
        val turn = ++loading; val l = Layout(width, height, dp, safeLeft, safeRight); val p = run?.page; val c = chapter; val t = paper
        loader.execute {
            if (turn != loading) return@execute // something newer is on its way
            val set = PageArt(context.assets, c, p?.boss, p != null && (p.rise > 0f || p.endless), t, l)
            main.post { if (turn == loading) { s.use(set); ready = true; nudge(); invalidate() } }
        }
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) = load()

    // ---- Time

    private fun advance(dt: Float) {
        val r = run
        if (held || !ready) return
        if (r != null) {
            owed += dt
            while (owed >= STEP_S) { r.step(); owed -= STEP_S }
            r.eachEvent(seeEvent)
            if (r.over && !ended) { ended = true; afterOver = if (r.won) AFTER_WON_S else AFTER_LOST_S }
            if (afterOver >= 0f) { afterOver -= dt; if (afterOver < 0f) onOver(r) }
        }
        sounds.step(dt)
        scene?.step(dt)
    }

    override fun onDraw(c: Canvas) {
        val from = System.nanoTime()
        val s = scene
        val r = run
        if (s == null || !s.ready || r != null && !ready) c.drawColor(Palette.CREAM) else if (r == null) s.drawTitle(c) else s.draw(c, r)
        meter?.run { work(System.nanoTime() - from); draw(c, height) }
    }

    // ---- The player

    private fun flip(r: Run) { r.flip(); performHapticFeedback(android.view.HapticFeedbackConstants.KEYBOARD_TAP) }

    /** A finger drags Tuck along from wherever it is. A quick tap, the corner, or any second finger turns the page. */
    @SuppressLint("ClickableViewAccessibility") // where it's touched is the point
    override fun onTouchEvent(e: MotionEvent): Boolean {
        val r = run ?: return false; val l = scene?.takeIf { it.ready }?.layout
        if (held || r.over || !ready || l == null) { finger = -1; return true }
        val i = e.actionIndex
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN, MotionEvent.ACTION_POINTER_DOWN ->
                if (hypot(e.getX(i) - l.cornerX, e.getY(i) - l.cornerY) < l.cornerR * 1.25f || finger >= 0) flip(r)
                else { finger = e.getPointerId(i); lastX = e.getX(i); downX = lastX; downY = e.getY(i); downAt = e.eventTime; strayed = false }
            MotionEvent.ACTION_MOVE -> e.findPointerIndex(finger).let { if (it >= 0) drag(r, l, e.getX(it), e.getY(it)) }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_POINTER_UP -> if (e.getPointerId(i) == finger) { if (!strayed && e.eventTime - downAt < TAP_MS) flip(r); finger = -1 }
            MotionEvent.ACTION_CANCEL -> finger = -1
        }
        return true
    }

    private fun drag(r: Run, l: Layout, x: Float, y: Float) {
        if (abs(x - downX) > TAP_DP * dp || abs(y - downY) > TAP_DP * dp) strayed = true
        r.steer((x - lastX) / l.unit * GAIN); lastX = x
    }

    override fun onKeyDown(code: Int, e: KeyEvent): Boolean = key(code, true, e) || super.onKeyDown(code, e)
    override fun onKeyUp(code: Int, e: KeyEvent): Boolean = key(code, false, e) || super.onKeyUp(code, e)

    private fun key(code: Int, down: Boolean, e: KeyEvent): Boolean {
        val r = run ?: return false
        if (held || r.over) return false
        when (code) {
            KeyEvent.KEYCODE_DPAD_LEFT, KeyEvent.KEYCODE_A -> left = down
            KeyEvent.KEYCODE_DPAD_RIGHT, KeyEvent.KEYCODE_D -> right = down
            KeyEvent.KEYCODE_SPACE, KeyEvent.KEYCODE_DPAD_UP, KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER -> if (down && e.repeatCount == 0) flip(r)
            else -> return false
        }
        r.hold((if (right) 1f else 0f) - (if (left) 1f else 0f))
        return true
    }

    fun letGo() { finger = -1; left = false; right = false; run?.run { hold(0f); letGo() } }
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
