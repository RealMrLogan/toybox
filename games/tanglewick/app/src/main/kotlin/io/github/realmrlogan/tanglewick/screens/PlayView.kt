package io.github.realmrlogan.tanglewick.screens

import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.ApplicationInfo
import android.graphics.Canvas
import android.graphics.Paint
import android.os.Build
import android.view.Choreographer
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.View
import io.github.realmrlogan.gamekit.dp
import io.github.realmrlogan.tanglewick.play.FAR
import io.github.realmrlogan.tanglewick.play.Field
import io.github.realmrlogan.tanglewick.play.Mood
import io.github.realmrlogan.tanglewick.play.Run
import io.github.realmrlogan.tanglewick.play.Special
import io.github.realmrlogan.tanglewick.scene.Atlas
import io.github.realmrlogan.tanglewick.scene.Dress
import io.github.realmrlogan.tanglewick.scene.Hud
import io.github.realmrlogan.tanglewick.scene.Scene
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max

private const val STEP_S = 1f / 120
private const val MAX_FRAME_S = 1f / 20 // after a stall the game slows down rather than jumping ahead
private const val AFTER_S = 1.25f       // the end is seen before its card comes
private const val FLICK_MS = 240L

/** Runs the clock, turns a finger into a way to go, and draws the maze. Everything is on the main thread. */
@SuppressLint("ViewConstructor")
class PlayView(context: Context, atlas: Atlas, private val sounds: Sounds, private val onChange: (Run) -> Unit, private val onOver: (Run) -> Unit) : View(context) {
    val scene = Scene(context.assets, atlas)
    private val hud = Hud(atlas, scene, Ui.font)
    var run: Run? = null; private set
    /** Holds the run where it is, under the pause card. */
    var held = false
    /** The maze behind the first screen, where Wick finds the way without help. */
    private var guide: Guide? = null
    private var remake: (() -> Run)? = null
    private var afterOver = -1f
    private var lastNs = 0L; private var owed = 0f; private var awake = false
    var leftPx = 0; var rightPx = 0; var hudLeft = 0; var hudTop = 0
    private val meter = if (context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0 && Build.FINGERPRINT != "robolectric") FrameMeter() else null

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

    init { hud.k = Ui.big.toFloat() }

    fun wake() { if (awake) return; awake = true; lastNs = 0L; Choreographer.getInstance().postFrameCallback(frame) }
    fun sleep() { awake = false; Choreographer.getInstance().removeFrameCallback(frame) }
    private fun nudge() { if (awake) { lastNs = 0L; Choreographer.getInstance().run { removeFrameCallback(frame); postFrameCallback(frame) } } }

    fun wear(d: Dress) = scene.wear(d)

    /** Plays [make]'s maze by itself, and another when it ends. */
    fun show(make: () -> Run) { remake = make; begin(make()); guide = Guide(run!!) }
    fun start(r: Run) { remake = null; guide = null; begin(r) }

    private fun begin(r: Run) {
        run = r; held = false; afterOver = -1f; owed = 0f; finger = -1; aim = -1
        open(); nudge(); invalidate()
    }

    private fun open() {
        val r = run ?: return
        if (width > 0) if (remake != null) scene.open(r, width, height, 0, 0, 0) else scene.open(r, width, height, leftPx, rightPx, hudTop + (hud.tall * 0.8f).toInt())
    }
    /** Fits the maze to the screen again, after the edges changed. */
    fun again() { if (run != null) open() }
    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) = open()

    // ---- Time

    private fun advance(dt: Float) {
        val r = run ?: return
        if (held) return
        val had = r.satchel.contentHashCode()
        guide?.think(dt)
        owed += dt
        while (owed >= STEP_S) { r.step(STEP_S); owed -= STEP_S }
        val e = r.events
        for (k in 0 until e.size) { scene.see(e.what(k), e.where(k)); if (guide == null) sounds.play(e.what(k)) }
        e.clear()
        scene.step(dt)
        if (had != r.satchel.contentHashCode() && guide == null) onChange(r)
        if (r.over && afterOver < 0f) afterOver = AFTER_S
        if (afterOver > 0f) { afterOver -= dt; if (afterOver <= 0f) { afterOver = 0f; remake?.let { show(it) } ?: onOver(r) } }
    }

    fun use(s: Special): Boolean { val r = run ?: return false; if (held || guide != null || !r.use(s)) return false; onChange(r); return true }

    override fun onDraw(c: Canvas) {
        val from = System.nanoTime()
        val r = run
        if (r == null) { c.drawColor(0xFF2A1A4A.toInt()); return }
        scene.draw(c)
        if (guide == null) { hud.draw(c, r, hudLeft.toFloat(), hudTop.toFloat()); if (finger >= 0) { c.drawCircle(fromX, fromY, reach, ring); c.drawCircle(atX, atY, reach * 0.42f, knob) } }
        meter?.run { work(System.nanoTime() - from); draw(c, height) }
    }

    // ---- The finger. It steers from wherever it comes down.

    private var finger = -1; private var fromX = 0f; private var fromY = 0f; private var atX = 0f; private var atY = 0f; private var since = 0L; private var aim = -1
    private val reach = context.dp(38).toFloat(); private val least = context.dp(9).toFloat()
    private val ring = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = context.dp(3).toFloat(); color = 0x55FFFFFF }
    private val knob = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x55FFFFFF }

    @SuppressLint("ClickableViewAccessibility") // steering has no single click to report; arrow keys do the same
    override fun onTouchEvent(e: MotionEvent): Boolean {
        val r = run ?: return false
        if (guide != null) return false
        if (held || r.over) return true
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN, MotionEvent.ACTION_POINTER_DOWN -> { val i = e.actionIndex; finger = e.getPointerId(i); fromX = e.getX(i); fromY = e.getY(i); atX = fromX; atY = fromY; since = e.eventTime; aim = -1 }
            MotionEvent.ACTION_MOVE -> { val i = e.findPointerIndex(finger); if (i >= 0) move(r, e.getX(i), e.getY(i)) }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_POINTER_UP -> if (e.getPointerId(e.actionIndex) == finger) { finger = -1; if (aim >= 0 && e.eventTime - since < FLICK_MS) r.flick(aim) else r.steer(-1); aim = -1 }
            MotionEvent.ACTION_CANCEL -> letGo()
        }
        return true
    }

    private fun move(r: Run, x: Float, y: Float) {
        atX = x; atY = y
        val dx = x - fromX; val dy = y - fromY; val d = hypot(dx, dy)
        if (d < least) return
        val across = if (dx > 0) 1 else 3; val along = if (dy > 0) 2 else 0
        // Keeps to the way it was going until the finger is clearly nearer another.
        val lean = if (aim == 1 || aim == 3) 1.25f else if (aim >= 0) 0.8f else 1f
        val flat = abs(dx) * lean > abs(dy)
        aim = if (flat) across else along
        val less = if (flat) abs(dy) / abs(dx) else abs(dx) / abs(dy)
        r.steer(aim, if (less > 0.35f) (if (flat) along else across) else -1)
        if (d > reach) { fromX = x - dx / d * reach; fromY = y - dy / d * reach } // the middle follows, so turning back is quick
    }

    /** Lifts the finger, as when the game is paused under it. */
    fun letGo() { finger = -1; aim = -1; run?.steer(-1) }

    /** Arrow keys, WASD and a pad's cross. */
    fun key(code: Int, down: Boolean): Boolean {
        val d = when (code) { KeyEvent.KEYCODE_DPAD_UP, KeyEvent.KEYCODE_W -> 0; KeyEvent.KEYCODE_DPAD_RIGHT, KeyEvent.KEYCODE_D -> 1; KeyEvent.KEYCODE_DPAD_DOWN, KeyEvent.KEYCODE_S -> 2; KeyEvent.KEYCODE_DPAD_LEFT, KeyEvent.KEYCODE_A -> 3; else -> return false }
        val r = run ?: return false
        if (held || guide != null || r.over) return false
        if (down) { aim = d; r.steer(d) } else if (aim == d) { aim = -1; r.steer(-1) }
        return true
    }

    fun carryOn() { held = false; nudge() }

    /** Walks Wick to the next rune, round any orc it can. */
    private class Guide(val run: Run) {
        private val field = Field(run.maze.size); private var wait = 0f
        private fun safe(i: Int): Boolean {
            for (k in run.orcs.indices) { val o = run.orcs[k]; if (o.mood != Mood.SLEEP && abs(o.px - run.maze.x(i)) + abs(o.py - run.maze.y(i)) < 3.2f) return false }
            return run.canStand(i)
        }
        fun think(dt: Float) {
            wait -= dt
            if (wait > 0 || run.over) return
            wait = 0.07f
            val m = run.maze; val i = run.wick.tile
            field.clear(); field.from(run.nextGoal()); field.spread(m) { safe(it) || it == i }
            if (field.dist[i] == FAR) { field.clear(); field.from(run.nextGoal()); field.spread(m) { true } }
            var best = -1
            for (d in 0..3) { val n = i + m.step[d]; if (m.open[n] && field.dist[n] < FAR && (best < 0 || field.dist[n] < field.dist[i + m.step[best]])) best = d }
            run.steer(best)
        }
    }

    /** Frames a second, and the most work any one of them took. Debug builds only. */
    private class FrameMeter {
        private val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFFF6A5A.toInt(); textSize = 26f }
        private var frames = 0; private var time = 0f; private var worst = 0L; private var text = ""
        fun work(ns: Long) { worst = max(worst, ns) }
        fun frame(dt: Float) {
            frames++; time += dt
            if (time < 1f) return
            text = "${(frames / time + 0.5f).toInt()} fps, ${worst / 1_000_000} ms"
            frames = 0; time = 0f; worst = 0L
        }
        fun draw(c: Canvas, h: Int) = c.drawText(text, 12f, h - 12f, p)
    }
}
