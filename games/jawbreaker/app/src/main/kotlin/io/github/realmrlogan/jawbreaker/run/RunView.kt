package io.github.realmrlogan.jawbreaker.run

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.view.Choreographer
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import io.github.realmrlogan.jawbreaker.Sounds
import io.github.realmrlogan.jawbreaker.garage.Look
import io.github.realmrlogan.jawbreaker.garage.Outcome
import io.github.realmrlogan.jawbreaker.garage.Part
import java.util.concurrent.Executors

private const val STEP_S = 1f / 120
private const val MAX_FRAME_S = 0.05f // after a hitch the game slows down rather than jumping ahead

/** Runs the clock, forwards thumbs to the pedals and draws the scene. */
@SuppressLint("ViewConstructor")
class RunView(
    context: Context,
    private val newRun: () -> Run,
    private val levels: Map<Part, Int>,
    private val sounds: Sounds,
    /** Saves what a run has earned so far. */
    private val onBank: (Run) -> Unit,
    /** Records a finished run and says what it earned. */
    private val onOver: (Run) -> Outcome,
    private val hasNext: () -> Boolean = { false },
    private val look: Look,
    private val kept: () -> Int = { 0 },
    private val farthest: () -> Int? = { null },
    /** Whether the same run can be driven again. If not, winning it leads on to [onNext] and nowhere else. */
    private val retry: Boolean = true,
    private val onNext: () -> Unit = {},
    /** What [onNext] will lead to, to get its pictures ready. */
    private val coming: () -> Run? = { null },
    private val onSound: () -> Unit,
    private val onGarage: () -> Unit,
) : View(context) {
    private var run = newRun()
    private var scene: RunScene? = null
    /** The pictures so far, or already those of what comes next. */
    private var art: SceneArt? = null
    private val painter = Executors.newSingleThreadExecutor()
    private val thumbs = Thumbs()
    private var lastNs = 0L
    private var owed = 0f
    private var frameNs = 0L
    private val nextFrame = Choreographer.FrameCallback { frameNs = it; invalidate() }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        if (w > 0 && h > 0) newScene(scene?.outcome)
    }

    private fun newScene(outcome: Outcome? = null) {
        val art = SceneArt(run, levels, look, width, height, art).also { art = it }
        scene = RunScene(run, levels, width, height, resources.displayMetrics.density, hasNext(), look, kept(), farthest(), retry, { !sounds.muted }, sounds::play, art)
        scene?.outcome = outcome
    }

    /** Paints what the next run needs while the result is on the screen, so that it can start at once. */
    private fun prepare() {
        val next = coming() ?: return; val from = art ?: return
        painter.execute { val ready = SceneArt(next, levels, look, from.w, from.h, from); post { if (art === from) art = ready } }
    }

    override fun onDraw(canvas: Canvas) {
        val scene = scene ?: return
        val dt = if (lastNs == 0L || frameNs == 0L) 0f else ((frameNs - lastNs) / 1e9f).coerceIn(0f, MAX_FRAME_S)
        lastNs = frameNs
        owed += dt
        val wasOver = run.over
        while (owed >= STEP_S) { run.step(STEP_S); owed -= STEP_S }
        if (run.over && !wasOver) { onBank(run); scene.outcome = onOver(run); if (run.phase == Phase.WON) prepare() }
        if (run.phase == Phase.PLAYING || run.over) scene.advance(dt)
        sounds.engine(run.phase, run.player.speed, run.controls.gas || run.boosting, run.boosting)
        scene.draw(canvas)
        Choreographer.getInstance().postFrameCallback(nextFrame)
    }

    @SuppressLint("ClickableViewAccessibility") // several thumbs at once, so there is no single click to report
    override fun onTouchEvent(e: MotionEvent): Boolean {
        val scene = scene ?: return false
        val i = e.actionIndex
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN, MotionEvent.ACTION_POINTER_DOWN -> {
                if (e.actionMasked == MotionEvent.ACTION_DOWN) thumbs.clear()
                val button = scene.buttonAt(e.getX(i), e.getY(i))
                thumbs.down(e.getPointerId(i), button)
                button?.let(::press)
            }
            MotionEvent.ACTION_MOVE -> for (k in 0 until e.pointerCount) thumbs.move(e.getPointerId(k), scene.buttonAt(e.getX(k), e.getY(k)))
            MotionEvent.ACTION_POINTER_UP -> thumbs.up(e.getPointerId(i))
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> thumbs.clear()
        }
        run.controls.gas = thumbs.holds(Button.GAS)
        run.controls.brake = thumbs.holds(Button.BRAKE)
        run.controls.boost = thumbs.holds(Button.BOOST)
        return true
    }

    private fun press(button: Button) {
        performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
        when (button) {
            Button.GARAGE -> onGarage()
            Button.AGAIN -> restart()
            Button.NEXT -> { onNext(); if (retry) restart() }
            Button.SOUND -> onSound()
            Button.PAUSE -> pause()
            Button.RESUME -> run.resume()
            Button.GADGET -> { run.start(); run.useGadget() }
            Button.GAS, Button.BRAKE, Button.BOOST -> run.start()
        }
    }

    /** One step back: a live run pauses. Returns false when there is nothing left to do but leave. */
    fun back(): Boolean {
        if (run.phase != Phase.PLAYING && run.phase != Phase.WAITING) return false
        pause()
        return true
    }

    private fun restart() { thumbs.clear(); run = newRun(); newScene() }

    /** Freezes a live run and keeps what it earned. Safe to call at any time. */
    fun pause() {
        run.pause()
        thumbs.clear()
        run.controls.apply { gas = false; brake = false; boost = false }
        sounds.engine(run.phase, 0f, gas = false, boosting = false)
        onBank(run)
    }

    override fun onDetachedFromWindow() {
        Choreographer.getInstance().removeFrameCallback(nextFrame)
        painter.shutdown()
        super.onDetachedFromWindow()
    }
}
