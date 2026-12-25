package io.github.realmrlogan.jawbreaker.garage

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.os.Bundle
import android.os.SystemClock
import android.view.MotionEvent
import android.view.View
import io.github.realmrlogan.jawbreaker.JawbreakerActivity
import io.github.realmrlogan.jawbreaker.Sounds
import io.github.realmrlogan.jawbreaker.run.Kind

/** The first screen: spend bolts, then drive. */
class GarageActivity : JawbreakerActivity() {
    private lateinit var view: GarageView
    private lateinit var sounds: Sounds

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        val store = PrefsGarageStore(this)
        val garage = Garage(store)
        sounds = Sounds(this, store.muted)
        view = GarageView(this, garage, Career(store, garage), store, sounds) { startActivity(Intent(this, MapActivity::class.java)) }
        setContentView(view)
    }

    override fun onResume() {
        super.onResume()
        sounds.muted = PrefsGarageStore(this).muted // it can change during a run
        view.refresh()
        view.running = true
    }
    override fun onPause() { view.running = false; super.onPause() }
    override fun onDestroy() { sounds.release(); super.onDestroy() }
}

@SuppressLint("ViewConstructor")
private class GarageView(
    context: Context,
    private val garage: Garage,
    private val career: Career,
    private val store: GarageStore,
    private val sounds: Sounds,
    private val onDrive: () -> Unit,
) : View(context) {
    private var scene: GarageScene? = null
    private var lastMs = 0L
    var running = false
        set(value) { field = value; lastMs = 0L; invalidate() }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        if (w > 0 && h > 0) scene = GarageScene(garage, career, w, h) { !store.muted }
    }

    fun refresh() { scene?.changed() }

    override fun onDraw(canvas: Canvas) {
        val now = SystemClock.uptimeMillis()
        scene?.draw(canvas, if (lastMs == 0L) 0f else ((now - lastMs) / 1000f).coerceAtMost(0.05f))
        lastMs = now
        if (running) postInvalidateOnAnimation()
    }

    @SuppressLint("ClickableViewAccessibility") // the buttons are painted, so where the finger lands matters
    override fun onTouchEvent(e: MotionEvent): Boolean {
        val scene = scene ?: return false
        if (e.actionMasked != MotionEvent.ACTION_DOWN) return true
        when {
            scene.driveAt(e.x, e.y) -> onDrive()
            scene.soundAt(e.x, e.y) -> { store.muted = !store.muted; sounds.muted = store.muted }
            scene.swapAt(e.x, e.y) -> if (career.hopperOpen) {
                career.choose(if (career.ride == Kind.HOPPER) Kind.BREAKER else Kind.HOPPER)
                scene.changed()
            }
            else -> scene.partAt(e.x, e.y)?.let { if (garage.buy(it)) { sounds.bought(); scene.changed() } }
        }
        return true
    }
}
