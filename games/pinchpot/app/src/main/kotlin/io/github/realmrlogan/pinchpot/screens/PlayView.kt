package io.github.realmrlogan.pinchpot.screens

import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.ApplicationInfo
import android.graphics.Canvas
import android.graphics.Paint
import android.os.Handler
import android.os.Looper
import android.view.Choreographer
import android.view.MotionEvent
import android.view.View
import io.github.realmrlogan.pinchpot.Fonts
import io.github.realmrlogan.pinchpot.play.COLS
import io.github.realmrlogan.pinchpot.play.Event
import io.github.realmrlogan.pinchpot.play.Place
import io.github.realmrlogan.pinchpot.play.ROWS
import io.github.realmrlogan.pinchpot.play.Run
import io.github.realmrlogan.pinchpot.play.STEP_S
import io.github.realmrlogan.pinchpot.play.What
import io.github.realmrlogan.pinchpot.scene.Art
import io.github.realmrlogan.pinchpot.scene.Board
import io.github.realmrlogan.pinchpot.scene.Held
import io.github.realmrlogan.pinchpot.scene.Hud
import io.github.realmrlogan.pinchpot.scene.Layout
import io.github.realmrlogan.pinchpot.scene.EDGE
import io.github.realmrlogan.pinchpot.scene.Scene
import java.util.concurrent.Executors
import kotlin.math.max
import kotlin.math.roundToInt

private const val MAX_FRAME_S = 1f / 20 // after a stall the game slows down rather than jumping ahead
private const val AFTER_WON_S = 2.0f; private const val AFTER_LOST_S = 1.6f

/** Runs the clock, turns fingers into clay and draws the scene. Everything but loading is on the main thread. */
@SuppressLint("ViewConstructor")
class PlayView(context: Context, private val sounds: Sounds, private val buttons: Float, private val onOver: (Run) -> Unit) : View(context) {
    private val dp = resources.displayMetrics.density
    private val loader = Executors.newSingleThreadExecutor()
    private val main = Handler(Looper.getMainLooper())
    var art: Art? = null; private set
    private var scene: Scene? = null; private var hud: Hud? = null
    private var loading = 0

    var run: Run? = null; private set
    private var place = Place.GARDEN
    /** Keeps the run where it is, under a card. */
    var held = false
    var fast = false
    var safeLeft = 0f; private set
    var safeRight = 0f; private set
    private var ready = false
    private var afterOver = -1f
    private var lastNs = 0L; private var owed = 0f
    private var awake = false
    val layout get() = scene?.l

    // The finger, and what it holds
    var inHand: Held? = null; private set
    private var finger = -1; private var fromShelf = false

    private val seeEvent: (Event) -> Unit = { e ->
        scene?.see(e); sounds.play(e)
        when (e.what) {
            What.WON -> afterOver = AFTER_WON_S; What.LOST -> afterOver = AFTER_LOST_S
            What.BIG_WAVE -> hud?.say(if (e.n == run!!.level.waves - 1) "Last wave!" else "Big wave!")
            What.TURN -> if (e.n == 0) hoverOff()
            What.NO -> hud?.refuse()
            else -> Unit
        }
    }
    private val meter = if (context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0) FrameMeter() else null

    init {
        isFocusable = true; contentDescription = "The table"
        loader.execute { val a = Art(context.assets); main.post { art = a; load() } }
    }

    private val frame = object : Choreographer.FrameCallback {
        override fun doFrame(ns: Long) {
            if (!awake) return
            val dt = if (lastNs == 0L) 0f else (ns - lastNs) / 1e9f
            lastNs = ns
            meter?.frame(dt)
            advance(dt.coerceIn(0f, MAX_FRAME_S))
            invalidate()
            if (!held) Choreographer.getInstance().postFrameCallback(this) // nothing moves under a card
        }
    }

    fun wake() { if (awake) return; awake = true; lastNs = 0L; Choreographer.getInstance().postFrameCallback(frame) }
    fun sleep() { awake = false; Choreographer.getInstance().removeFrameCallback(frame) }
    private fun nudge() { if (awake) { lastNs = 0L; Choreographer.getInstance().run { removeFrameCallback(frame); postFrameCallback(frame) } } }

    fun clearOfCamera(left: Float, right: Float) { if (left == safeLeft && right == safeRight) return; safeLeft = left; safeRight = right; load() }

    // ---- What is on the screen

    /** The first screen. */
    fun rest(at: Place) { run = null; held = false; afterOver = -1f; letGo(); place = at; scene?.reset(); load(); nudge() }

    fun start(r: Run) { run = r; held = true; afterOver = -1f; owed = 0f; letGo(); place = r.level.place; scene?.reset(); hud?.quiet(); load(); nudge() }

    /** Makes the pictures for what's on now at the size it has now; until they're there, the clock waits. */
    private fun load() {
        val a = art ?: return
        if (width == 0) return
        val turn = ++loading; val l = Layout(width, height, dp, safeLeft, safeRight, buttons); val boss = run?.level?.boss
        val old = scene?.board?.takeIf { it.place == place && it.l.w == l.w && it.l.h == l.h && it.l.x == l.x && it.shelf == (run != null) }; val shelf = run != null
        ready = false
        loader.execute {
            val board = old ?: Board(context.assets, place, l, shelf); a.loadBoss(boss)
            main.post { if (turn == loading) { scene = Scene(a, board); hud = Hud(a, board.l); ready = true; nudge(); invalidate() } }
        }
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) = load()

    // ---- Time

    private fun advance(dt: Float) {
        val r = run
        if (held || !ready) return
        if (r != null) {
            owed += dt * if (fast && !r.over) 2f else 1f
            while (owed >= STEP_S) { r.step(); owed -= STEP_S; if (r.over) owed = 0f }
            r.eachEvent(seeEvent)
            if (afterOver >= 0f) { afterOver -= dt; if (afterOver < 0f) onOver(r) }
        }
        sounds.step(dt); scene?.step(dt); hud?.step(dt)
    }

    override fun onDraw(c: Canvas) {
        val from = System.nanoTime()
        val s = scene; val r = run
        if (s == null || !ready) c.drawColor(EDGE) else { if (r == null) s.drawTitle(c) else { s.draw(c, r); hud?.draw(c, r, inHand) } }
        meter?.run { work(System.nanoTime() - from); draw(c, height) }
    }

    // ---- The player

    private fun hoverOff() { scene?.hoverRow = -1 }
    fun letGo() { inHand = null; finger = -1; scene?.held = null; hoverOff() }

    private fun take(h: Held) {
        val r = run ?: return; val k = h.clay
        if (inHand == h) { letGo(); return }
        if (k != null && !r.has(k)) return
        if (k != null && r.clay < k.cost) hud?.refuse()
        if (h == Held.MALLET && r.mallet < 1f) { letGo(); r.tell(What.NO, 0f, 0); return }
        inHand = h; scene?.held = h; sounds.tap()
    }

    private fun hover(px: Float, py: Float) {
        val s = scene ?: return; val row = s.l.row(py).roundToInt(); val col = s.l.col(px).roundToInt()
        val on = row in 0 until ROWS && col in 0 until COLS && px > s.l.shelfX + s.l.shelfW
        s.hoverRow = if (on) row else -1; s.hoverCol = col; s.hoverX = s.l.col(px).coerceIn(0f, COLS - 1f)
    }

    /** Uses what is in hand on the tile under the finger. Keeps hold of it if that didn't work. */
    private fun use() {
        val r = run ?: return; val s = scene ?: return; val h = inHand ?: return
        val row = s.hoverRow; val col = s.hoverCol
        if (row < 0) return
        val done = when (h) { Held.MALLET -> r.squash(row, s.hoverX); Held.SCRAPER -> r.peel(row, col); else -> r.press(h.clay!!, row, col) }
        if (done) letGo() else hoverOff()
    }

    private fun touchBoard(px: Float, py: Float, first: Boolean) {
        val r = run ?: return; val l = scene?.l ?: return
        r.pick(l.col(px), l.row(py), 0.62f)
        if (first) r.wakeUp(l.row(py).roundToInt(), l.col(px).roundToInt())
    }

    @SuppressLint("ClickableViewAccessibility") // where it's touched is the point
    override fun onTouchEvent(e: MotionEvent): Boolean {
        val r = run ?: return false; val u = hud ?: return true
        if (held || r.over || !ready) { finger = -1; return true }
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                finger = e.getPointerId(0); val on = u.at(e.x, e.y); fromShelf = on != null
                if (on != null) take(on) else if (inHand != null) hover(e.x, e.y) else touchBoard(e.x, e.y, true)
            }
            MotionEvent.ACTION_MOVE -> { val i = e.findPointerIndex(finger); if (i >= 0) { if (inHand != null) hover(e.getX(i), e.getY(i)) else if (!fromShelf) touchBoard(e.getX(i), e.getY(i), false) } }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_POINTER_UP -> if (e.getPointerId(e.actionIndex) == finger) {
                val x = e.getX(e.actionIndex); val y = e.getY(e.actionIndex)
                if (inHand != null) { hover(x, y); val lump = scene!!.hoverRow < 0 || inHand!!.clay?.let { r.would(it, scene!!.hoverRow, scene!!.hoverCol) == null } == true; if (lump && !fromShelf && r.pick(scene!!.l.col(x), scene!!.l.row(y))) hoverOff() else use(); hoverOff() }
                finger = -1
            }
            MotionEvent.ACTION_CANCEL -> letGo()
        }
        return true
    }

    fun carryOn() { held = false; nudge() }
    fun release() { sleep(); loader.shutdown() }

    /** Frames a second, and the most work any one of them took. Debug builds only. */
    private class FrameMeter {
        private val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFFFFFFF.toInt(); typeface = Fonts.display; textSize = 22f; textAlign = Paint.Align.RIGHT }
        private var frames = 0; private var time = 0f; private var worst = 0L; private var text = ""
        fun work(ns: Long) { worst = max(worst, ns) }
        fun frame(dt: Float) {
            frames++; time += dt
            if (time < 1f) return
            text = "${(frames / time + 0.5f).toInt()} fps, ${worst / 1_000_000} ms"; frames = 0; time = 0f; worst = 0L
        }
        fun draw(c: Canvas, h: Int) = c.drawText(text, c.width - 8f, h - 8f, p)
    }
}
