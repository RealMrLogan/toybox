package io.github.realmrlogan.sparklode.screens

import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.ApplicationInfo
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.os.Handler
import android.os.Looper
import android.view.Choreographer
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.View
import io.github.realmrlogan.sparklode.Fonts
import io.github.realmrlogan.sparklode.Palette
import io.github.realmrlogan.sparklode.play.CELLS
import io.github.realmrlogan.sparklode.play.Cut
import io.github.realmrlogan.sparklode.play.Event
import io.github.realmrlogan.sparklode.play.Eye
import io.github.realmrlogan.sparklode.play.Level
import io.github.realmrlogan.sparklode.play.Run
import io.github.realmrlogan.sparklode.play.SIDE
import io.github.realmrlogan.sparklode.play.What
import io.github.realmrlogan.sparklode.scene.Art
import io.github.realmrlogan.sparklode.scene.Backdrop
import io.github.realmrlogan.sparklode.scene.Layout
import io.github.realmrlogan.sparklode.scene.Scene
import java.util.concurrent.Executors
import kotlin.math.abs
import kotlin.math.max

private const val MAX_FRAME_S = 1f / 20 // after a stall the game slows down rather than jumping ahead
private const val STEP_S = 1f / 120
private const val AFTER_WON_S = 0.9f    // the bare wall is seen before the card comes
private const val AFTER_LOST_S = 1.1f
private const val HINT_AFTER_S = 7f
private const val FIRST_HINT_S = 1.2f   // in the first level, straight away
private const val HURRY = 3             // times as fast, once the finale has been tapped

/** Runs the clock, turns fingers into swaps and draws the scene. Everything but loading is on the main thread. */
@SuppressLint("ViewConstructor")
class PlayView(context: Context, private val sounds: Sounds, private val onChange: (Run) -> Unit, private val onPlaced: (Layout) -> Unit, private val onOver: (Run) -> Unit) : View(context) {
    private val dp = resources.displayMetrics.density
    private val loader = Executors.newSingleThreadExecutor()
    private val main = Handler(Looper.getMainLooper())
    private var scene: Scene? = null
    @Volatile private var art: Art? = null
    private var loading = 0
    private val eye = Eye()

    var run: Run? = null; private set
    private var level: Level? = null
    private var cut = Cut.BRILLIANT
    /** Keeps the run where it is, under the pause card. */
    var held = false
    var safeLeft = 0f; private set
    var safeRight = 0f; private set
    /** The scene is loaded for what's on. */
    var ready = false; private set
    private var opened = false
    private var afterOver = -1f
    private var idle = 0f
    private var hurry = false
    private var lastNs = 0L
    private var owed = 0f
    private var awake = false
    private var finger = -1; private var downAt = -1; private var downX = 0f; private var downY = 0f; private var again = false
    private var cursor = 27
    private val seeEvent: (Event) -> Unit = { e -> run?.let { r -> scene?.see(e, r); sounds.play(e, r); if (e.what == What.OVER) afterOver = if (r.won) AFTER_WON_S else AFTER_LOST_S } }
    private val meter = if (context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0) FrameMeter() else null
    /** The mole is awake and waits for a place to come up. */
    val aiming get() = scene?.aiming == true

    init {
        isFocusable = true
        loader.execute { val a = Art(context.assets); art = a; main.post { scene = Scene(a, dp); load() } }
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
    fun rest(cut: Cut) { run = null; level = null; this.cut = cut; change() }

    fun start(r: Run, cut: Cut) { run = r; level = r.level; this.cut = cut; opened = false; sounds.begin(); change() }

    private fun change() { held = false; afterOver = -1f; owed = 0f; finger = -1; idle = 0f; hurry = false; scene?.reset(run); load(); nudge() }

    /** Makes the pictures for what's on now at the size it has now; until they're there, the clock waits. */
    private fun load() {
        val s = scene ?: return; val a = art ?: return
        if (width == 0) return
        val was = s.backdrop
        if (was != null && was.level === level && was.layout.w == width && was.layout.h == height && ready && level == null) { val c = cut; loader.execute { a.use(c) }; return } // home again: it's still there
        ready = false
        val turn = ++loading; val l = level; val c = cut; val layout = Layout(width, height, dp, safeLeft, safeRight)
        loader.execute {
            if (turn != loading) return@execute
            a.use(c); val back = Backdrop(context.assets, l, layout, a.wall); val found: Bitmap? = l?.treasure?.let(a::treasure)
            main.post { if (turn == loading) { s.use(back, found); ready = true; onPlaced(layout); if (!opened) { opened = true; run?.open() }; nudge(); invalidate() } else back.picture.recycle() }
        }
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) = load()

    // ---- Time

    private fun advance(dt: Float) {
        val r = run
        if (held || !ready) return
        if (r != null) {
            owed += dt * if (hurry) HURRY else 1
            while (owed >= STEP_S) { r.step(STEP_S); owed -= STEP_S }
            r.events.each(seeEvent)
            onChange(r)
            scene?.run {
                if (r.ready && !aiming && finger < 0 && picked < 0) { idle += dt; if (!hinting && idle > (if (r.level.index == 0) FIRST_HINT_S else HINT_AFTER_S) && eye.look(r)) hint(eye.from, eye.to, r.level.index == 0) } else if (!r.ready) stir()
            }
            if (afterOver >= 0f) { afterOver -= dt; if (afterOver < 0f) onOver(r) }
        }
        sounds.step(dt)
        scene?.step(dt, r)
    }

    private fun stir() { idle = 0f; scene?.noHint() }

    override fun onDraw(c: Canvas) {
        val from = System.nanoTime()
        val s = scene; val r = run
        if (s?.backdrop == null || !ready) c.drawColor(Palette.DARK) else if (r == null) s.drawTitle(c) else s.draw(c, r)
        meter?.run { work(System.nanoTime() - from); draw(c, height) }
    }

    // ---- The player

    /** Wakes the mole up, or sends him back to bed. He comes up where the wall is touched next. */
    fun callMole() { val s = scene ?: return; val r = run ?: return; if (held || r.over || r.won || !r.awake) return; stir(); s.picked = -1; s.aiming = !s.aiming; s.aim = -1 }

    @SuppressLint("ClickableViewAccessibility") // where it's touched is the point
    override fun onTouchEvent(e: MotionEvent): Boolean {
        val r = run ?: return false; val s = scene ?: return true; val l = s.layout ?: return true
        if (held || r.over || !ready) { finger = -1; return true }
        if (r.won) { if (e.actionMasked == MotionEvent.ACTION_DOWN) hurry = true; return true }
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                finger = e.getPointerId(0); stir(); val i = l.cellAt(e.x, e.y)
                if (s.aiming) { s.aim = i; return true }
                again = false; downAt = -1
                if (i < 0 || !r.board.movable(i)) { s.picked = -1; return true }
                val was = s.picked
                if (was >= 0 && r.board.adjacent(was, i)) { s.picked = -1; r.swap(was, i); return true }
                again = was == i; downAt = i; downX = e.x; downY = e.y; s.picked = i; sounds.tap()
            }
            MotionEvent.ACTION_MOVE -> e.findPointerIndex(finger).let { k ->
                if (k < 0) return true
                if (s.aiming) { s.aim = l.cellAt(e.getX(k), e.getY(k)); return true }
                if (downAt < 0) return true
                val dx = e.getX(k) - downX; val dy = e.getY(k) - downY
                if (max(abs(dx), abs(dy)) > l.cell * 0.42f) { val a = downAt; downAt = -1; s.picked = -1; val b = beside(a, dx, dy); if (b >= 0) r.swap(a, b) }
            }
            MotionEvent.ACTION_UP -> {
                if (s.aiming) { if (s.aim >= 0 && r.thump(s.aim)) s.aiming = false else if (s.aim < 0) s.aiming = false }
                else if (downAt >= 0 && again) s.picked = -1
                finger = -1; downAt = -1
            }
            MotionEvent.ACTION_CANCEL -> { finger = -1; downAt = -1 }
        }
        return true
    }

    private fun beside(i: Int, dx: Float, dy: Float): Int = if (abs(dx) > abs(dy)) { if (dx > 0) { if (i % SIDE < SIDE - 1) i + 1 else -1 } else if (i % SIDE > 0) i - 1 else -1 } else if (dy > 0) { if (i < CELLS - SIDE) i + SIDE else -1 } else if (i >= SIDE) i - SIDE else -1

    override fun onKeyDown(code: Int, e: KeyEvent): Boolean {
        val r = run ?: return super.onKeyDown(code, e); val s = scene ?: return super.onKeyDown(code, e)
        if (held || r.over || r.won) return super.onKeyDown(code, e)
        val to = when (code) {
            KeyEvent.KEYCODE_DPAD_LEFT -> beside(cursor, -1f, 0f); KeyEvent.KEYCODE_DPAD_RIGHT -> beside(cursor, 1f, 0f); KeyEvent.KEYCODE_DPAD_UP -> beside(cursor, 0f, -1f); KeyEvent.KEYCODE_DPAD_DOWN -> beside(cursor, 0f, 1f)
            KeyEvent.KEYCODE_SPACE, KeyEvent.KEYCODE_ENTER, KeyEvent.KEYCODE_DPAD_CENTER -> { if (s.aiming) { if (r.thump(cursor)) s.aiming = false } else gripped = !gripped; cursor }
            KeyEvent.KEYCODE_M -> { callMole(); cursor }
            else -> return super.onKeyDown(code, e)
        }
        stir()
        if (to >= 0 && to != cursor) { if (gripped) { r.swap(cursor, to); gripped = false }; cursor = to }
        if (s.aiming) s.aim = cursor else s.picked = cursor
        return true
    }
    private var gripped = false

    fun letGo() { finger = -1; downAt = -1; scene?.run { picked = -1; aiming = false } }
    fun carryOn() { held = false; nudge() }
    fun release() { sleep(); loader.shutdown() }

    /** Frames a second, and the most work any one of them took. Debug builds only. */
    private class FrameMeter {
        private val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Palette.SOFT; typeface = Fonts.display; textSize = 22f; textAlign = Paint.Align.CENTER }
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
