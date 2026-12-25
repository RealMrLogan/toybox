package io.github.realmrlogan.swishtail.screens

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.os.Handler
import android.os.Looper
import android.view.Choreographer
import android.view.MotionEvent
import android.view.View
import io.github.realmrlogan.swishtail.Fonts
import io.github.realmrlogan.swishtail.Palette
import io.github.realmrlogan.swishtail.play.Brush
import io.github.realmrlogan.swishtail.play.Event
import io.github.realmrlogan.swishtail.play.Kind
import io.github.realmrlogan.swishtail.play.Picture
import io.github.realmrlogan.swishtail.play.Run
import io.github.realmrlogan.swishtail.play.TALL
import io.github.realmrlogan.swishtail.play.What
import io.github.realmrlogan.swishtail.scene.Art
import io.github.realmrlogan.swishtail.scene.Painting
import io.github.realmrlogan.swishtail.scene.Scene
import io.github.realmrlogan.swishtail.scene.Trails
import io.github.realmrlogan.swishtail.scene.lookOf
import java.util.concurrent.Executors
import kotlin.math.hypot
import kotlin.math.max

private const val STEP_S = 1f / 120
private const val MAX_FRAME_S = 1f / 20 // after a stall the game slows down rather than jumping ahead
private const val AFTER_S = 1.3f        // the finished picture is seen before the card comes

/** Runs the clock, turns fingers into strokes and draws the scene. Everything but loading is on the main thread. */
@SuppressLint("ViewConstructor")
class PlayView(context: Context, private val sounds: Sounds, private val onOver: (Run) -> Unit) : View(context) {
    private val art = Art(context.assets)
    private val scene = Scene(art, Trails(art.trail))
    private val loader = Executors.newSingleThreadExecutor()
    private val main = Handler(Looper.getMainLooper())
    private var painting: Painting? = null
    private var shown = Picture.ALL[0]
    private var coloured = false
    private var loading = 0

    var safeLeft by scene::safeLeft
    var run: Run? = null; private set
    /** Holds the run where it is, under the pause card. */
    var held = false
    private var ready = false // the picture is loaded and the run can start
    private var afterOver = -1f
    private var lastNs = 0L
    private var owed = 0f
    private var awake = false
    private val travelled = FloatArray(4); private val swished = BooleanArray(4)
    private val fingers = IntArray(4) { -1 }
    private val seeEvent: (Event) -> Unit = { e -> run?.let { scene.see(e, it) }; sounds.play(e); if (e.what == What.OVER) over() }
    private val meter = if (context.applicationInfo.flags and android.content.pm.ApplicationInfo.FLAG_DEBUGGABLE != 0) FrameMeter() else null

    private val frame = object : Choreographer.FrameCallback {
        override fun doFrame(ns: Long) {
            if (!awake) return
            val dt = if (lastNs == 0L) 0f else ((ns - lastNs) / 1e9f)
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

    fun brush(b: Brush) { scene.trails.look = lookOf(b) }

    // ---- What is on the screen

    /** The first screen: a picture on its own, painted if it has been won. */
    fun rest(p: Picture, painted: Boolean) {
        run = null; pending = null; held = false; afterOver = -1f
        scene.reset(null)
        show(p, painted, emptySet())
        nudge()
    }

    fun start(p: Picture?, on: Picture, newRun: (halfWidth: Float) -> Run) {
        run = null; held = false; afterOver = -1f; owed = 0f
        val kinds = if (p == null) Kind.entries.toSet() - Kind.MELON - Kind.PUMPKIN - Kind.CHESTNUT else
            p.throws.mapTo(HashSet()) { it.kind }.apply { add(Kind.BLOT); p.hint?.let { add(it.kind) }; if (Kind.PEAPOD in this) add(Kind.PEA) }
        pending = newRun
        show(on, false, kinds)
        nudge()
    }

    private var pending: ((Float) -> Run)? = null
    private var needs: Set<Kind> = emptySet()

    private fun show(p: Picture, painted: Boolean, kinds: Set<Kind>) {
        shown = p; coloured = painted; ready = false; needs = kinds
        if (width == 0) return
        val turn = ++loading
        val old = painting?.takeIf { it.picture == p && it.fits(width, height) }
        if (old != null && kinds.isEmpty()) { old.clear(); if (painted) old.fillNow(); begin(); return }
        val w = width; val h = height
        loader.execute {
            art.need(kinds)
            if (p.strokes.isNotEmpty()) art.bigBlot
            val next = old ?: Painting(context.assets, p, w, h).also { if (painted) it.fillNow() }
            main.post { if (turn == loading) { if (old != null) { old.clear(); if (painted) old.fillNow() }; painting = next; begin() } }
        }
    }

    private fun begin() {
        ready = true
        pending?.let { make -> pending = null; run = make(width / 2f / (height / TALL)); scene.reset(run); for (i in fingers.indices) fingers[i] = -1 }
        invalidate()
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        if (w == 0 || h == 0) return
        val r = run
        if (r == null) { show(shown, coloured, needs); return }
        r.resize(w / 2f / (h / TALL))
        val turn = ++loading
        loader.execute { val p = Painting(context.assets, shown, w, h); main.post { if (turn == loading) { painting = p; r.cover.again(); invalidate() } } }
    }

    // ---- Time

    private fun advance(dt: Float) {
        val r = run
        if (held || !ready) return
        if (r != null) {
            owed += dt
            while (owed >= STEP_S) { r.step(STEP_S); owed -= STEP_S }
            r.eachEvent(seeEvent)
            if (r.colour >= 1f) painting?.fill()
            painting?.follow(r.cover)
            if (afterOver >= 0f) { afterOver -= dt; if (afterOver < 0f) onOver(r) }
        }
        scene.step(dt, r)
    }

    private fun over() { afterOver = AFTER_S }

    override fun onDraw(c: Canvas) {
        val from = System.nanoTime()
        c.drawColor(if (shown.night) 0xFF1D2550.toInt() else 0xFFF7F0DF.toInt())
        scene.draw(c, painting, run, width, height, shown.scroll, held)
        meter?.run { work(System.nanoTime() - from); draw(c, height) }
    }

    // ---- Fingers

    private fun x(px: Float) = (px - width / 2f) / (height / TALL)
    private fun y(py: Float) = py / (height / TALL)

    @SuppressLint("ClickableViewAccessibility") // a stroke has no single click to report
    override fun onTouchEvent(e: MotionEvent): Boolean {
        val r = run ?: return false
        if (held || r.over) return true
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN, MotionEvent.ACTION_POINTER_DOWN -> {
                val f = fingers.indexOf(-1); val i = e.actionIndex
                if (f < 0) return true
                fingers[f] = e.getPointerId(i); travelled[f] = 0f; swished[f] = false
                r.touch(f, x(e.getX(i)), y(e.getY(i)), e.eventTime / 1000.0)
                scene.trails.start(f, x(e.getX(i)), y(e.getY(i)))
            }
            MotionEvent.ACTION_MOVE -> for (i in 0 until e.pointerCount) {
                val f = fingers.indexOf(e.getPointerId(i))
                if (f < 0) continue
                for (k in 0 until e.historySize) move(r, f, e.getHistoricalX(i, k), e.getHistoricalY(i, k), e.getHistoricalEventTime(k))
                move(r, f, e.getX(i), e.getY(i), e.eventTime)
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_POINTER_UP -> { val f = fingers.indexOf(e.getPointerId(e.actionIndex)); if (f >= 0) { r.lift(f); fingers[f] = -1 } }
            MotionEvent.ACTION_CANCEL -> letGo()
        }
        return true
    }

    private fun move(r: Run, f: Int, px: Float, py: Float, ms: Long) {
        val s = r.strokes[f]
        if (!s.down) return
        val x = x(px); val y = y(py)
        val d = hypot(x - s.x, y - s.y)
        travelled[f] += d
        r.move(f, x, y, ms / 1000.0)
        scene.trails.add(f, x, y, max(0f, s.ink / s.full))
        if (d > 0.15f) scene.shed(x, y)
        if (!swished[f] && travelled[f] > 1.2f && s.speed > 6f) { swished[f] = true; sounds.swish() }
    }

    /** Ends every stroke, as when the game is paused under a finger. */
    fun letGo() { for (f in fingers.indices) if (fingers[f] >= 0) { run?.lift(f); fingers[f] = -1 } }

    fun carryOn() { held = false; nudge() }

    fun release() { sleep(); loader.shutdown() }

    /** Frames a second, and the most work any one of them took. Debug builds only. */
    private class FrameMeter {
        private val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Palette.RED; typeface = Fonts.display; textSize = 26f }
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
