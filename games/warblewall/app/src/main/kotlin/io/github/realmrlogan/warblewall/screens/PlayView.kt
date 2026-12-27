package io.github.realmrlogan.warblewall.screens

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
import io.github.realmrlogan.warblewall.Fonts
import io.github.realmrlogan.warblewall.Palette
import io.github.realmrlogan.warblewall.play.Bird
import io.github.realmrlogan.warblewall.play.Event
import io.github.realmrlogan.warblewall.play.Glaze
import io.github.realmrlogan.warblewall.play.Hall
import io.github.realmrlogan.warblewall.play.Kind
import io.github.realmrlogan.warblewall.play.LANES
import io.github.realmrlogan.warblewall.play.Row
import io.github.realmrlogan.warblewall.play.Run
import io.github.realmrlogan.warblewall.play.Sound
import io.github.realmrlogan.warblewall.play.State
import io.github.realmrlogan.warblewall.play.What
import io.github.realmrlogan.warblewall.scene.Layout
import io.github.realmrlogan.warblewall.scene.Scene
import io.github.realmrlogan.warblewall.scene.SongArt
import io.github.realmrlogan.warblewall.scene.TitleArt
import io.github.realmrlogan.warblewall.scene.WallArt
import java.util.concurrent.Executors
import kotlin.math.max

private const val MAX_FRAME_S = 1f / 20 // after a stall the song slows down rather than jumping ahead
private const val AFTER_WON_S = 2.2f    // the finished wall is seen before the card comes
private const val AFTER_LOST_S = 1.3f
private const val OUTSIDE = 0.35f       // a finger may land this far beside the wall, in lanes
private const val FINGERS = 10

/** Runs the clock, passes fingers on to the song and draws the wall. Everything but loading is on the main thread. */
@SuppressLint("ViewConstructor")
class PlayView(context: Context, private val sounds: Sounds, private val onOver: (Run) -> Unit) : View(context) {
    private val dp = resources.displayMetrics.density
    private val loader = Executors.newSingleThreadExecutor()
    private val main = Handler(Looper.getMainLooper())
    private val scene = Scene(dp).apply { onSwat = sounds::swat }
    private var wall: WallArt? = null
    private var titleArt: TitleArt? = null
    private var songArt: SongArt? = null
    private var loading = 0

    var run: Run? = null; private set
    private var hall = Hall.FOUNTAIN
    private var glaze = Glaze.COBALT
    private var choir = emptyList<Bird>()
    /** How much of the wall is painted on the first screen, and how many of its birds are up. */
    private var share = 0f; private var up = 0
    /** Keeps the song where it is, under the pause card. */
    var held = false
    var safeLeft = 0f; private set
    var safeRight = 0f; private set
    private var ready = false
    private var afterOver = -1f
    private var lastNs = 0L
    private var awake = false
    private val fingers = FloatArray(FINGERS) { Float.NaN } // where each one is, in lanes
    private var titleHint: String? = null; private var teach = -1; private var brings = ""
    private val hearNote: (Sound) -> Unit = { s -> sounds.note(s); scene.hear(s) }
    private val seeEvent: (Event) -> Unit = { e ->
        run?.let { r -> songArt?.let { scene.see(e, r, it) } }; sounds.play(e)
        if (e.what == What.WON) afterOver = AFTER_WON_S; if (e.what == What.LOST) afterOver = AFTER_LOST_S
    }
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

    /** The first screen, with the first [up] of [birds] awake. */
    fun rest(at: Hall, share: Float, birds: List<Bird>, up: Int) {
        run = null; held = false; afterOver = -1f; hall = at; this.share = share; choir = birds; this.up = up
        scene.reset(); load(); nudge()
    }

    /** [teach] is the row that shows something new, or -1. */
    fun start(r: Run, at: Hall, glaze: Glaze, choir: List<Bird>, title: String, teach: Int) {
        run = r; held = false; afterOver = -1f; hall = at; this.glaze = glaze; this.choir = choir; titleHint = title; this.teach = teach; brings = at.brings
        fingers.fill(Float.NaN); scene.reset(); load(); nudge()
    }

    /** Whether the new kind of tile has been played. */
    val taught get() = teach >= 0 && (run?.next ?: 0) > teach

    /** Makes the pictures for what's on now at the size it has now; until they're there, the clock waits. */
    private fun load() {
        ready = false
        if (width == 0 || choir.isEmpty()) return
        val turn = ++loading; val w = width; val h = height; val r = run; val at = hall; val g = glaze; val birds = choir; val had = wall; val l = safeLeft; val rt = safeRight; val assets = context.assets
        loader.execute {
            val hallArt = had?.takeIf { it.hall == at } ?: WallArt(assets, at)
            val song = r?.let { SongArt(assets, Layout(w, h, dp, l, rt), it, g, birds) }; val title = if (r == null) TitleArt(assets, w, h, birds) else null
            main.post { if (turn == loading) { wall = hallArt; songArt = song; titleArt = title; ready = true; nudge(); invalidate() } }
        }
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) = load()

    // ---- Time

    private fun advance(dt: Float) {
        if (held || !ready) return
        val r = run
        if (r != null) {
            r.step(dt); r.eachSound(hearNote); r.eachEvent(seeEvent)
            if (afterOver >= 0f) { afterOver -= dt; if (afterOver < 0f) onOver(r) }
        }
        scene.step(dt, r, songArt?.layout?.lane?.toFloat() ?: 100f)
    }

    private fun hint(r: Run): String? = when {
        r.over -> null
        teach == 0 && r.next == 0 -> if (r.state == State.WAITING) brings else null
        teach > 0 && r.next in teach - 2..teach -> brings
        r.state != State.WAITING -> null
        r.next == 0 -> titleHint
        else -> "Tap the tile to go on"
    }

    override fun onDraw(c: Canvas) {
        val from = System.nanoTime()
        val r = run; val w = wall; val s = songArt; val t = titleArt
        if (!ready || w == null) c.drawColor(Palette.INK) else if (r != null && s != null) scene.draw(c, w, s, r, hint(r)) else if (t != null) scene.drawTitle(c, w, t, share, up) else c.drawColor(Palette.INK)
        meter?.run { work(System.nanoTime() - from); draw(c, height) }
    }

    // ---- The player

    private fun touched(r: Run) { r.eachSound(hearNote); r.eachEvent(seeEvent) } // heard now, not at the next frame

    @SuppressLint("ClickableViewAccessibility") // where it's touched is the point
    override fun onTouchEvent(e: MotionEvent): Boolean {
        val r = run ?: return false
        val l = songArt?.layout
        if (held || r.over || !ready || l == null) return true
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN, MotionEvent.ACTION_POINTER_DOWN -> {
                val i = e.actionIndex; val id = e.getPointerId(i); val x = (e.getX(i) - l.x0) / l.lane
                if (id < FINGERS && x > -OUTSIDE && x < LANES + OUTSIDE) { fingers[id] = x; r.touch(x); touched(r) }
            }
            MotionEvent.ACTION_MOVE -> for (i in 0 until e.pointerCount) {
                val id = e.getPointerId(i); if (id >= FINGERS || fingers[id].isNaN()) continue
                val x = (e.getX(i) - l.x0) / l.lane; r.move(fingers[id], x); fingers[id] = x
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_POINTER_UP -> { val id = e.getPointerId(e.actionIndex); if (id < FINGERS && !fingers[id].isNaN()) { r.lift(fingers[id]); fingers[id] = Float.NaN } }
            MotionEvent.ACTION_CANCEL -> letGo()
        }
        return true
    }

    private fun laneOf(code: Int) = when (code) {
        KeyEvent.KEYCODE_D, KeyEvent.KEYCODE_1 -> 0; KeyEvent.KEYCODE_F, KeyEvent.KEYCODE_2 -> 1; KeyEvent.KEYCODE_J, KeyEvent.KEYCODE_3 -> 2; KeyEvent.KEYCODE_K, KeyEvent.KEYCODE_4 -> 3; else -> -1
    }

    override fun onKeyDown(code: Int, e: KeyEvent): Boolean {
        val r = run; val lane = laneOf(code)
        if (r == null || held || r.over || !ready || lane < 0) return super.onKeyDown(code, e)
        if (e.repeatCount == 0) { r.touch(lane + .5f); touched(r) }
        return true
    }

    override fun onKeyUp(code: Int, e: KeyEvent): Boolean {
        val r = run; val lane = laneOf(code)
        if (r == null || lane < 0) return super.onKeyUp(code, e)
        r.lift(lane + .5f); return true
    }

    fun letGo() { fingers.fill(Float.NaN); run?.handsOff() }
    fun carryOn() { held = false; nudge() }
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

/** Whether this row has what [hall] brings to the game. */
fun Row.isNewIn(hall: Hall) = when (hall) {
    Hall.FOUNTAIN -> kind == Kind.HOLD; Hall.MARKET -> kind == Kind.PAIR; Hall.HARBOUR -> floats && !swat; Hall.GARDEN -> bud; Hall.TOWER -> kind == Kind.RING; Hall.PALACE -> kind == Kind.GLIDE
}
