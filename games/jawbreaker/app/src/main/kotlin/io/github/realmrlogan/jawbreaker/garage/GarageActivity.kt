package io.github.realmrlogan.jawbreaker.garage

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.os.Bundle
import android.os.SystemClock
import android.view.MotionEvent
import android.view.View
import io.github.realmrlogan.gamekit.exitToToybox
import io.github.realmrlogan.jawbreaker.JawbreakerActivity
import io.github.realmrlogan.jawbreaker.Sounds

/** The first screen: spend bolts, then drive. */
class GarageActivity : JawbreakerActivity() {
    private lateinit var view: GarageView
    private lateinit var sounds: Sounds
    private var leaving = false // a double tap would open the map twice

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        val store = PrefsGarageStore(this)
        val garage = Garage(store)
        sounds = Sounds(this, store.muted)
        view = GarageView(this, garage, Career(store, garage), store, sounds, ::exitToToybox) {
            if (!leaving) { leaving = true; startActivity(Intent(this, MapActivity::class.java)) }
        }
        setContentView(view)
    }

    override fun onResume() {
        super.onResume()
        leaving = false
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
    private val onExit: () -> Unit,
    private val onDrive: () -> Unit,
) : View(context) {
    private var scene: GarageScene? = null
    private var lastMs = 0L
    var running = false
        set(value) { field = value; lastMs = 0L; invalidate() }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        if (w > 0 && h > 0) scene = GarageScene(garage, career, w, h) { !store.muted }
    }

    private fun changed(scene: GarageScene, note: String?) { scene.changed(); note?.let(scene::say) }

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
            scene.showsJobs -> scene.showsJobs = false
            scene.boardAt(e.x, e.y) -> scene.showsJobs = true
            scene.driveAt(e.x, e.y) -> onDrive()
            scene.exitAt(e.x, e.y) -> onExit()
            scene.soundAt(e.x, e.y) -> { store.muted = !store.muted; sounds.muted = store.muted }
            scene.swapAt(e.x, e.y) -> { career.swap(); changed(scene, career.nextRide?.let { if (it.crowns > 0) "${it.title}: ${it.crowns} Overdrive crowns, you have ${career.totalCrowns}" else "${it.title}: ${it.stars} stars, you have ${career.totalStars}" }) }
            scene.gadgetAt(e.x, e.y) -> { career.swapGadget(); changed(scene, career.nextGadget?.let { "${it.title}: ${it.gears} golden gears, you have ${career.totalGears}" } ?: career.gadget.hint) }
            scene.paintAt(e.x, e.y) -> { career.swapCoat(); changed(scene, career.nextCoat?.let { "Next paint: ${it.gears} golden gears, you have ${career.totalGears}" }) }
            else -> scene.partAt(e.x, e.y)?.let { if (garage.buy(it)) { sounds.bought(); scene.changed() } }
        }
        return true
    }
}
