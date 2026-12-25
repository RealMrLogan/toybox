package io.github.realmrlogan.jawbreaker.run

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.WindowManager
import io.github.realmrlogan.gamekit.BackListener
import io.github.realmrlogan.jawbreaker.JawbreakerActivity
import io.github.realmrlogan.jawbreaker.Sounds
import io.github.realmrlogan.jawbreaker.garage.Career
import io.github.realmrlogan.jawbreaker.garage.ENDLESS
import io.github.realmrlogan.jawbreaker.garage.Garage
import io.github.realmrlogan.jawbreaker.garage.PrefsGarageStore
import kotlin.random.Random

/** Composition root for a run: the only place that knows the run, the garage and the sounds. */
class RunActivity : JawbreakerActivity() {
    private lateinit var view: RunView
    private lateinit var sounds: Sounds
    private var track = 0
    private var overdrive = false
    private val back = BackListener(this, ::goBack)

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        val store = PrefsGarageStore(this)
        val garage = Garage(store)
        val career = Career(store, garage)
        track = (b ?: intent.extras)?.getInt(TRACK) ?: 0
        overdrive = (b ?: intent.extras)?.getBoolean(OVERDRIVE) ?: false
        sounds = Sounds(this, store.muted)
        view = RunView(
            this, { career.newRun(track, Random.nextInt(), overdrive) }, garage.levels(), sounds,
            onBank = { garage.earn(it.takeUnpaid()); career.keep(track, it) },
            onOver = { career.finished(track, it) },
            hasNext = { career.hasNext(track, overdrive) },
            look = career.wardrobe.look,
            kept = { if (track == ENDLESS) 0 else career.gears(track) },
            farthest = { if (track == ENDLESS) career.farthest else null },
            onNext = { career.next(track)?.let { track = it } },
            onSound = { store.muted = !store.muted; sounds.muted = store.muted },
            onGarage = ::finish,
        )
        setContentView(view)
        back.listen(true)
    }

    override fun onSaveInstanceState(out: Bundle) {
        super.onSaveInstanceState(out)
        out.putInt(TRACK, track)
        out.putBoolean(OVERDRIVE, overdrive)
    }

    private fun goBack() { if (!view.back()) finish() }

    @SuppressLint("GestureBackNavigation") // Android 12 and below only; back does the job after that
    @Deprecated("Android 13 and up use back instead")
    override fun onBackPressed() = goBack()

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (!hasFocus) view.pause() // the notification shade doesn't pause the activity
    }

    override fun onPause() {
        view.pause()
        super.onPause()
    }

    override fun onDestroy() {
        sounds.release()
        super.onDestroy()
    }

    companion object {
        private const val TRACK = "track"
        private const val OVERDRIVE = "overdrive"
        fun intent(from: Context, track: Int, overdrive: Boolean = false): Intent =
            Intent(from, RunActivity::class.java).putExtra(TRACK, track).putExtra(OVERDRIVE, overdrive)
    }
}
