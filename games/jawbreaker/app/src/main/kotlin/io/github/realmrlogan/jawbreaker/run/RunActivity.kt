package io.github.realmrlogan.jawbreaker.run

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.WindowManager
import io.github.realmrlogan.jawbreaker.JawbreakerActivity
import io.github.realmrlogan.jawbreaker.Sounds
import io.github.realmrlogan.jawbreaker.garage.Career
import io.github.realmrlogan.jawbreaker.garage.Garage
import io.github.realmrlogan.jawbreaker.garage.PrefsGarageStore

/** Composition root for a run: the only place that knows the run, the garage and the sounds. */
class RunActivity : JawbreakerActivity() {
    private lateinit var view: RunView
    private lateinit var sounds: Sounds
    private var track = 0

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        val store = PrefsGarageStore(this)
        val garage = Garage(store)
        val career = Career(store, garage)
        track = (b ?: intent.extras)?.getInt(TRACK) ?: 0
        sounds = Sounds(this, store.muted)
        view = RunView(
            this, { career.newRun(track) }, garage.levels(), sounds,
            onBolts = garage::earn,
            onOver = { career.finished(track, it) },
            hasNext = { track + 1 < Scrapyard.size },
            onNext = { track++ },
            onSound = { store.muted = !store.muted; sounds.muted = store.muted },
            onGarage = ::finish,
        )
        setContentView(view)
    }

    override fun onSaveInstanceState(out: Bundle) {
        super.onSaveInstanceState(out)
        out.putInt(TRACK, track)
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
        fun intent(from: Context, track: Int) = Intent(from, RunActivity::class.java).putExtra(TRACK, track)
    }
}
