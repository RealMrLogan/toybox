package io.github.realmrlogan.jawbreaker.garage

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.os.Bundle
import android.view.MotionEvent
import android.view.View
import io.github.realmrlogan.jawbreaker.JawbreakerActivity
import io.github.realmrlogan.jawbreaker.run.RunActivity
import io.github.realmrlogan.jawbreaker.run.Worlds

/** Pick a track. Closes once one is picked, so leaving a run goes back to the garage. */
class MapActivity : JawbreakerActivity() {
    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        val store = PrefsGarageStore(this)
        setContentView(MapView(this, Career(store, Garage(store)), onBack = ::finish) {
            if (!isFinishing) { startActivity(RunActivity.intent(this, it)); finish() }
        })
    }
}

@SuppressLint("ViewConstructor")
private class MapView(context: Context, private val career: Career, private val onBack: () -> Unit, private val onTrack: (Int) -> Unit) : View(context) {
    private var scene: MapScene? = null

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) { if (w > 0 && h > 0) scene = MapScene(career, w, h, scene?.world ?: (career.newestOpen / Worlds.TRACKS)) }
    private fun say(scene: MapScene, note: String) { scene.note = note; invalidate() }
    override fun onDraw(canvas: Canvas) { scene?.draw(canvas) }

    @SuppressLint("ClickableViewAccessibility") // the buttons are painted, so where the finger lands matters
    override fun onTouchEvent(e: MotionEvent): Boolean {
        val scene = scene ?: return false
        if (e.actionMasked != MotionEvent.ACTION_UP) return true
        val world = scene.worldAt(e.x, e.y)
        when {
            scene.backAt(e.x, e.y) -> onBack()
            world != null -> { this.scene = MapScene(career, width, height, world); invalidate() }
            scene.endlessAt(e.x, e.y) -> if (career.endlessOpen) onTrack(ENDLESS) else say(scene, "Beat The Crusher to open the endless run")
            scene.lockedAt(e.x, e.y) -> say(scene, "Finish the track before it first")
            else -> { say(scene, ""); scene.trackAt(e.x, e.y)?.let(onTrack) }
        }
        return true
    }
}
