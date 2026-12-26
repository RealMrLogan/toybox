package io.github.realmrlogan.moonmelt.screens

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
import io.github.realmrlogan.moonmelt.Fonts
import io.github.realmrlogan.moonmelt.Palette
import io.github.realmrlogan.moonmelt.play.Event
import io.github.realmrlogan.moonmelt.play.Glim
import io.github.realmrlogan.moonmelt.play.Night
import io.github.realmrlogan.moonmelt.play.Place
import io.github.realmrlogan.moonmelt.play.Run
import io.github.realmrlogan.moonmelt.play.STEP_S
import io.github.realmrlogan.moonmelt.play.Tint
import io.github.realmrlogan.moonmelt.play.What
import io.github.realmrlogan.moonmelt.scene.Art
import io.github.realmrlogan.moonmelt.scene.Scene
import java.util.concurrent.Executors
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin

private const val MAX_FRAME_S = 1f / 20 // after a stall the game slows down rather than jumping ahead
private const val AFTER_WON_S = 1.9f    // the full jar is seen before the card comes
private const val AFTER_LOST_S = 1.4f

/** Runs the clock, turns a finger into Luna's aim and draws the scene. Everything but loading is on the main thread. */
@SuppressLint("ViewConstructor")
class PlayView(context: Context, private val sounds: Sounds, private val onChange: (Run) -> Unit, private val onOver: (Run) -> Unit) : View(context) {
    private val dp = resources.displayMetrics.density
    private val loader = Executors.newSingleThreadExecutor()
    private val main = Handler(Looper.getMainLooper())
    private var art: Art? = null
    private var scene: Scene? = null
    private var loading = 0

    var run: Run? = null; private set
    private var place = Place.ROOFTOPS
    private var tint = Tint.CLEAR
    /** How full the Moon is, on the first screen. */
    private var full = 0f
    private val met = BooleanArray(Glim.ALL.size)
    /** Keeps the run where it is, under the pause card. */
    var held = false
    var safeLeft = 0f; private set
    var safeRight = 0f; private set
    private var ready = false
    private var afterOver = -1f
    private var lastNs = 0L
    private var owed = 0f
    private var awake = false
    private var finger = -1
    private val seeEvent: (Event) -> Unit = { e -> scene?.see(e); sounds.play(e); if (e.what == What.GOAL) afterOver = AFTER_WON_S; if (e.what == What.OVER) afterOver = AFTER_LOST_S }
    private val meter = if (context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0) FrameMeter() else null

    init {
        isFocusable = true
        loader.execute { val a = Art(context.assets); main.post { art = a; scene = Scene(a, dp); load() } }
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
    fun rest(at: Place, full: Float, met: (Glim) -> Boolean) {
        run = null; held = false; afterOver = -1f; place = at; this.full = full
        for (g in Glim.ALL) this.met[g.ordinal] = met(g)
        scene?.reset(null)
        load(); nudge()
    }

    fun start(r: Run, tint: Tint) {
        run = r; held = false; afterOver = -1f; owed = 0f; finger = -1; place = r.place; this.tint = tint
        scene?.reset(r)
        load(); nudge()
    }

    /** Makes the pictures for what's on now at the size it has now; until they're there, the clock waits. */
    private fun load() {
        val s = scene ?: return
        ready = false
        if (width == 0) return
        val turn = ++loading; val w = width; val h = height; val night: Night? = run?.night
        loader.execute { val set = Scene.make(context.assets, place, night, tint, w, h, dp, safeLeft, safeRight); main.post { if (turn == loading) { s.use(set); ready = true; nudge(); invalidate() } } }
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
            onChange(r)
            if (afterOver >= 0f) { afterOver -= dt; if (afterOver < 0f) onOver(r) }
        }
        sounds.step(dt)
        scene?.step(dt)
    }

    override fun onDraw(c: Canvas) {
        val from = System.nanoTime()
        val s = scene
        val r = run
        if (s == null || !s.ready || r != null && !ready) c.drawColor(Palette.NIGHT) else if (r == null) s.drawTitle(c, full, met) else s.draw(c, r)
        meter?.run { work(System.nanoTime() - from); draw(c, height) }
    }

    // ---- The player

    /** Across the jar's mouth, whichever way the jar leans. */
    private fun aim(px: Float, py: Float) {
        val r = run ?: return; val l = scene?.layout ?: return
        val x = px - l.x; val y = py - l.y - 5f * l.unit * l.up; val a = r.pile.lean
        r.aim((x * cos(a) - y * sin(a)) / l.unit)
    }

    @SuppressLint("ClickableViewAccessibility") // where it's touched is the point
    override fun onTouchEvent(e: MotionEvent): Boolean {
        val r = run ?: return false
        if (held || r.over || !ready) { finger = -1; return true }
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN -> { finger = e.getPointerId(0); aim(e.x, e.y) }
            MotionEvent.ACTION_MOVE -> e.findPointerIndex(finger).let { if (it >= 0) aim(e.getX(it), e.getY(it)) }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_POINTER_UP -> if (e.getPointerId(e.actionIndex) == finger) { aim(e.getX(e.actionIndex), e.getY(e.actionIndex)); r.drop(); finger = -1 }
            MotionEvent.ACTION_CANCEL -> finger = -1
        }
        return true
    }

    override fun onKeyDown(code: Int, e: KeyEvent): Boolean {
        val r = run ?: return super.onKeyDown(code, e)
        if (held || r.over) return super.onKeyDown(code, e)
        when (code) {
            KeyEvent.KEYCODE_DPAD_LEFT -> r.aim(max(r.aim - 0.45f, -r.night.jar.mouth)); KeyEvent.KEYCODE_DPAD_RIGHT -> r.aim(r.aim + 0.45f)
            KeyEvent.KEYCODE_SPACE, KeyEvent.KEYCODE_DPAD_DOWN, KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER -> if (e.repeatCount == 0) r.drop()
            else -> return super.onKeyDown(code, e)
        }
        return true
    }

    fun letGo() { finger = -1 }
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
