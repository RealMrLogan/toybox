package io.github.realmrlogan.jitterbox.screens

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
import io.github.realmrlogan.jitterbox.Fonts
import io.github.realmrlogan.jitterbox.Palette
import io.github.realmrlogan.jitterbox.play.AFTER_WON
import io.github.realmrlogan.jitterbox.play.Autopilot
import io.github.realmrlogan.jitterbox.play.Lesson
import io.github.realmrlogan.jitterbox.play.Look
import io.github.realmrlogan.jitterbox.play.Place
import io.github.realmrlogan.jitterbox.play.Run
import io.github.realmrlogan.jitterbox.play.State
import io.github.realmrlogan.jitterbox.play.What
import io.github.realmrlogan.jitterbox.scene.Layout
import io.github.realmrlogan.jitterbox.scene.Scene
import io.github.realmrlogan.jitterbox.scene.Stage
import java.util.concurrent.Executors
import kotlin.math.max

private const val MAX_FRAME_S = 1f / 20 // after a stall the game slows down rather than jumping ahead
private const val AFTER_LOST_S = 1f
private const val HELP_AFTER = 4        // crashes at one flag, before the taps are shown
const val SKIP_AFTER = 8                // and before the rest of the part can be skipped
private const val LESSON = 10f          // beats that it stays

/** What is played, and how. */
class Setup(val run: Run, val place: Place, val look: Look, val title: String?, /** The file in assets/music. */ val music: String?, val loops: Boolean = false, val jam: Boolean = false, /** Shows every tap. */ val guide: Boolean = false, /** The notes found before. */ val found: Int = 0)

/** Runs the clock, passes taps on to the run and draws it. Everything but loading is on the main thread. */
@SuppressLint("ViewConstructor")
class PlayView(context: Context, private val sounds: Sounds, private val track: Track, private val knows: (Lesson) -> Boolean, private val learn: (Lesson) -> Unit, private val onStuck: (Boolean) -> Unit, private val onOver: (Run) -> Unit) : View(context) {
    private val dp = resources.displayMetrics.density
    private val loader = Executors.newSingleThreadExecutor()
    private val main = Handler(Looper.getMainLooper())
    private val scene = Scene(dp)
    private var stage: Stage? = null
    private var loading = 0
    private var setup: Setup? = null
    /** What is being played, or null on the first screen. */
    val run: Run? get() = setup?.run?.takeIf { pilot == null }
    private var pilot: Autopilot? = null
    /** Keeps everything where it is, under the pause card. */
    var held = false
    var safeLeft = 0f; private set
    var safeRight = 0f; private set
    private var ready = false
    private var begun = false
    private var over = false; private var afterLost = 0f
    private var lesson: Lesson? = null; private var lessonFrom = 0f
    private var lastNs = 0L
    private var awake = false
    private val meter = if (context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0) FrameMeter() else null

    init { isFocusable = true }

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

    /** The first screen: a course that plays itself. */
    fun rest(s: Setup) { begin(s, Autopilot(s.run)) }
    fun start(s: Setup) { s.music?.let { track.open(it, s.loops) }; begin(s, null) }

    private fun begin(s: Setup, auto: Autopilot?) {
        setup = s; pilot = auto; held = false; over = false; begun = false; afterLost = 0f
        scene.reset(); teach(); onStuck(false); load(); nudge()
    }

    /** Makes the pictures for what's on now at the size it has now; until they're there, the clock waits. */
    private fun load() {
        ready = false
        val s = setup ?: return; if (width == 0) return
        val turn = ++loading; val l = Layout(width, height, dp, safeLeft, safeRight, pilot != null); val had = stage; val assets = context.assets
        loader.execute { val made = Stage(assets, l, s.place, s.look, had); main.post { if (turn == loading) { stage = made; ready = true; nudge(); invalidate() } } }
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) = load()

    // ---- Time

    private fun ms(r: Run) = r.beat * 60_000 / r.bpm

    private fun advance(dt: Float) {
        val s = setup; if (held || !ready || s == null || pilot == null && !track.ready) return
        val r = s.run
        if (!begun) { begun = true; if (pilot == null) track.go(ms(r)) }
        pilot?.step()
        r.step(if (pilot == null && r.state != State.CRASHED) dt * track.pace(ms(r)) else dt); heard()
        scene.step(dt, r)
        if (pilot != null) { if (r.through >= .97f || r.state != State.PLAYING) over = true; return }
        if (over) return
        if (r.lost) { afterLost += dt; if (afterLost > AFTER_LOST_S) { over = true; onOver(r) } }
        if (r.state == State.WON && r.beat >= r.chart.beats + AFTER_WON) { over = true; track.hold(); onOver(r) }
    }
    /** The first screen's course has come to its end and has to be started again. */
    val spent get() = pilot != null && over

    private val see: (What) -> Unit = { w ->
        val s = setup; val t = stage
        if (s != null && t != null) {
            scene.see(w, s.run, t)
            if (pilot == null) {
                sounds.play(w)
                when (w) {
                    What.CRASH -> track.wait(s.run.let { it.chart.sections[it.section].from * 60_000f / it.bpm })
                    What.AGAIN -> { track.go(ms(s.run)); teach(); onStuck(!s.jam && s.run.stuck >= SKIP_AFTER) }
                    What.FLAG -> { learned(); teach(); onStuck(false) }
                    What.WON -> { learned(); onStuck(false) }
                    else -> Unit
                }
            }
        }
    }
    private fun heard() = setup!!.run.each(see)

    private fun teach() { val r = run; lesson = if (r == null) null else Lesson.of(r.chart, r.section).takeUnless(knows); lessonFrom = r?.beat ?: 0f }
    private fun learned() { lesson?.let(learn); lesson = null }

    /** On to the next flag. */
    fun skipAhead() { run?.let { it.skip(); heard() } }

    override fun onDraw(c: Canvas) {
        val from = System.nanoTime(); val s = setup; val t = stage
        if (!ready || s == null || t == null) { c.drawColor(Palette.INK); return }
        val r = s.run
        c.save(); scene.shaken(c, width, height)
        scene.world(c, t, r, pilot == null && r.state == State.PLAYING && (s.guide || r.stuck >= HELP_AFTER))
        scene.skip(c, t, r); c.restore()
        if (pilot == null) {
            val says = lesson?.takeIf { r.state != State.WON && (it == Lesson.BELL || r.beat - lessonFrom < LESSON) }?.says
            scene.numbers(c, t, r, s.title.takeIf { says == null }, s.jam, r.chart.notes > 0, s.found)
            if (says != null) scene.lesson(c, t.layout, says)
        }
        meter?.run { work(System.nanoTime() - from); draw(c, height) }
    }

    // ---- The player

    private fun press() { val r = run ?: return; if (held || !ready || !begun) return; r.press(); heard() } // heard now, not at the next frame

    @SuppressLint("ClickableViewAccessibility") // it can be tapped anywhere, and when is the point
    override fun onTouchEvent(e: MotionEvent): Boolean {
        run ?: return false
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN, MotionEvent.ACTION_POINTER_DOWN -> press()
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> letGo()
        }
        return true
    }

    private fun hops(code: Int) = code == KeyEvent.KEYCODE_SPACE || code == KeyEvent.KEYCODE_DPAD_UP || code == KeyEvent.KEYCODE_DPAD_CENTER || code == KeyEvent.KEYCODE_ENTER || code == KeyEvent.KEYCODE_W || code == KeyEvent.KEYCODE_BUTTON_A
    override fun onKeyDown(code: Int, e: KeyEvent): Boolean { if (run == null || held || !hops(code)) return super.onKeyDown(code, e); if (e.repeatCount == 0) press(); return true }
    override fun onKeyUp(code: Int, e: KeyEvent): Boolean { if (run == null || !hops(code)) return super.onKeyUp(code, e); letGo(); return true }

    fun letGo() { run?.lift() }
    fun hold() { held = true; letGo(); track.hold() }
    fun carryOn() { held = false; setup?.run?.let { if (begun && it.state != State.CRASHED) track.go(ms(it)) }; nudge() }
    fun release() { sleep(); loader.shutdown() }

    /** Frames a second, and the most work any one of them took. Debug builds only. */
    private class FrameMeter {
        private val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Palette.CREAM; typeface = Fonts.display; textSize = 22f; textAlign = Paint.Align.CENTER }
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
