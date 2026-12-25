package io.github.realmrlogan.jawbreaker.run

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.view.Choreographer
import android.view.MotionEvent
import android.view.View
import io.github.realmrlogan.jawbreaker.Sounds
import io.github.realmrlogan.jawbreaker.garage.Outcome
import io.github.realmrlogan.jawbreaker.garage.Part

private const val STEP_S = 1f / 120
private const val MAX_FRAME_S = 0.05f // after a hitch the game slows down rather than jumping ahead

/** Runs the clock, forwards thumbs to the pedals and draws the scene. */
@SuppressLint("ViewConstructor")
class RunView(
    context: Context,
    private val newRun: () -> Run,
    private val levels: Map<Part, Int>,
    private val sounds: Sounds,
    private val onBolts: (Int) -> Unit,
    /** Records a finished run and says what it earned. */
    private val onOver: (Run) -> Outcome,
    private val hasNext: () -> Boolean,
    private val onNext: () -> Unit,
    private val onSound: () -> Unit,
    private val onGarage: () -> Unit,
) : View(context) {
    private var run = newRun()
    private var scene: RunScene? = null
    private var lastNs = 0L
    private var owed = 0f
    private var frameNs = 0L
    private val nextFrame = Choreographer.FrameCallback { frameNs = it; invalidate() }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        if (w > 0 && h > 0) newScene()
    }

    private fun newScene() { scene = RunScene(run, levels, width, height, resources.displayMetrics.density, hasNext(), { !sounds.muted }, sounds::play) }

    override fun onDraw(canvas: Canvas) {
        val scene = scene ?: return
        val dt = if (lastNs == 0L || frameNs == 0L) 0f else ((frameNs - lastNs) / 1e9f).coerceIn(0f, MAX_FRAME_S)
        lastNs = frameNs
        owed += dt
        val wasOver = run.over
        while (owed >= STEP_S) { run.step(STEP_S); owed -= STEP_S }
        if (run.over && !wasOver) { bank(); scene.outcome = onOver(run) }
        if (run.phase == Phase.PLAYING || run.over) scene.advance(dt)
        sounds.engine(run.phase, run.player.speed, run.controls.gas, run.boosting)
        scene.draw(canvas)
        Choreographer.getInstance().postFrameCallback(nextFrame)
    }

    @SuppressLint("ClickableViewAccessibility") // several thumbs at once, so there is no single click to report
    override fun onTouchEvent(e: MotionEvent): Boolean {
        val scene = scene ?: return false
        val lifted = if (e.actionMasked == MotionEvent.ACTION_POINTER_UP) e.actionIndex else -1
        val pressed = if (e.actionMasked == MotionEvent.ACTION_DOWN || e.actionMasked == MotionEvent.ACTION_POINTER_DOWN)
            scene.buttonAt(e.getX(e.actionIndex), e.getY(e.actionIndex)) else null

        val c = run.controls
        c.gas = false; c.brake = false; c.boost = false
        if (e.actionMasked != MotionEvent.ACTION_UP && e.actionMasked != MotionEvent.ACTION_CANCEL) for (i in 0 until e.pointerCount) {
            if (i == lifted) continue
            when (scene.buttonAt(e.getX(i), e.getY(i))) {
                Button.GAS -> c.gas = true
                Button.BRAKE -> c.brake = true
                Button.BOOST -> c.boost = true
                else -> {}
            }
        }
        when (pressed) {
            Button.GARAGE -> onGarage()
            Button.AGAIN -> restart()
            Button.NEXT -> { onNext(); restart() }
            Button.SOUND -> onSound()
            Button.PAUSE -> pause()
            Button.RESUME -> run.start()
            Button.MINE -> { run.start(); run.dropMine() }
            Button.GAS, Button.BRAKE, Button.BOOST -> run.start()
            null -> {}
        }
        return true
    }

    private fun restart() { run = newRun(); newScene() }

    /** Freezes a live run and keeps what it earned. Safe to call at any time. */
    fun pause() {
        run.pause()
        run.controls.apply { gas = false; brake = false; boost = false }
        sounds.engine(run.phase, 0f, gas = false, boosting = false)
        bank()
    }

    private fun bank() { run.takeUnpaid().let { if (it > 0) onBolts(it) } }

    override fun onDetachedFromWindow() {
        Choreographer.getInstance().removeFrameCallback(nextFrame)
        super.onDetachedFromWindow()
    }
}
