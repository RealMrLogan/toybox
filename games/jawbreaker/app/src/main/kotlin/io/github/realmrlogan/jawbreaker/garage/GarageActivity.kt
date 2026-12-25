package io.github.realmrlogan.jawbreaker.garage

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.os.Bundle
import android.os.SystemClock
import android.view.MotionEvent
import android.view.View
import io.github.realmrlogan.gamekit.BackListener
import io.github.realmrlogan.gamekit.exitToToybox
import io.github.realmrlogan.jawbreaker.JawbreakerActivity
import io.github.realmrlogan.jawbreaker.Sounds
import io.github.realmrlogan.jawbreaker.menu.Menu
import io.github.realmrlogan.jawbreaker.menu.MenuHost
import io.github.realmrlogan.jawbreaker.menu.MenuState
import io.github.realmrlogan.jawbreaker.run.RunActivity

/** All the menu screens. It is named after the first of them, which is what the launcher and Toybox know it by. */
class GarageActivity : JawbreakerActivity(), MenuHost {
    private lateinit var view: MenuView
    private lateinit var sounds: Sounds
    private lateinit var store: GarageStore
    private var leaving = false // a double tap would start two runs
    private val back = BackListener(this, ::goBack)

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        store = PrefsGarageStore(this)
        val garage = Garage(store)
        sounds = Sounds(this, store.muted)
        view = MenuView(this, garage, Career(store, garage), this)
        setContentView(view)
        back.listen(true)
    }

    override fun drive(track: Int, overdrive: Boolean) {
        if (leaving) return
        leaving = true
        startActivity(RunActivity.intent(this, track, overdrive))
    }
    override fun driveScrap() { if (!leaving) { leaving = true; startActivity(RunActivity.scrap(this)) } }
    override fun drive(challenge: Challenge) { if (!leaving) { leaving = true; startActivity(RunActivity.challenge(this, challenge)) } }
    override fun exit() = exitToToybox()
    override fun soundOn() = !store.muted
    override fun toggleSound() { store.muted = !store.muted; sounds.muted = store.muted }
    override fun clank() = sounds.bought()

    private fun goBack() { if (!view.back()) exit() }

    @SuppressLint("GestureBackNavigation") // Android 12 and below only; back does the job after that
    @Deprecated("Android 13 and up use back instead")
    override fun onBackPressed() = goBack()

    override fun onResume() {
        super.onResume()
        leaving = false
        sounds.muted = store.muted // it can change during a run
        view.running = true
    }
    override fun onPause() { view.running = false; super.onPause() }
    override fun onDestroy() { sounds.release(); super.onDestroy() }
}

@SuppressLint("ViewConstructor")
class MenuView(context: Context, private val garage: Garage, private val career: Career, private val host: MenuHost) : View(context) {
    private val state = MenuState()
    var menu: Menu? = null; private set
    private var lastMs = 0L
    var running = false
        set(value) { if (value) career.scrap.reload(); field = value; lastMs = 0L; invalidate() }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) { if (w > 0 && h > 0) menu = Menu(garage, career, w, h, state, host) }

    fun back() = menu?.back() ?: false

    override fun onDraw(canvas: Canvas) {
        val now = SystemClock.uptimeMillis()
        menu?.draw(canvas, if (lastMs == 0L) 0f else ((now - lastMs) / 1000f).coerceAtMost(0.05f))
        lastMs = now
        if (running) postInvalidateOnAnimation()
    }

    @SuppressLint("ClickableViewAccessibility") // the buttons are painted, so where the finger lands matters
    override fun onTouchEvent(e: MotionEvent): Boolean {
        if (e.actionMasked == MotionEvent.ACTION_DOWN && menu?.touch(e.x, e.y) == true) invalidate()
        return true
    }
}
