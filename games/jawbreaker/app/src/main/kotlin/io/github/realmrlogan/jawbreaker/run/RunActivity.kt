package io.github.realmrlogan.jawbreaker.run

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.WindowManager
import io.github.realmrlogan.gamekit.BackListener
import io.github.realmrlogan.gamekit.paintsEverything
import io.github.realmrlogan.jawbreaker.JawbreakerActivity
import io.github.realmrlogan.jawbreaker.Sounds
import io.github.realmrlogan.jawbreaker.garage.Career
import io.github.realmrlogan.jawbreaker.garage.Challenge
import io.github.realmrlogan.jawbreaker.garage.ENDLESS
import io.github.realmrlogan.jawbreaker.garage.Garage
import io.github.realmrlogan.jawbreaker.garage.PrefsGarageStore
import io.github.realmrlogan.jawbreaker.garage.ScrapRun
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
        paintsEverything()
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        val store = PrefsGarageStore(this)
        val garage = Garage(store)
        val career = Career(store, garage)
        val asked = b ?: intent.extras ?: Bundle()
        track = asked.getInt(TRACK)
        overdrive = asked.getBoolean(OVERDRIVE)
        sounds = Sounds(this, store.muted)
        val scrap = if (asked.getBoolean(SCRAP)) career.scrap.run?.takeIf { it.stage == ScrapRun.Stage.DRIVE } else null
        val challenge = if (asked.containsKey(CHALLENGE)) Challenge(asked.getBoolean(WEEKLY), asked.getLong(CHALLENGE)) else null
        val soundButton = { store.muted = !store.muted; sounds.muted = store.muted }
        view = if (asked.getBoolean(SCRAP)) {
            // Its last stop was finished before the app was put away: the menu knows how to go on.
            if (scrap == null) { finish(); return }
            // One go at each stop: win or lose, the menu says what comes next.
            RunView(this, career::newScrapRun, scrap.levels, sounds, { garage.earn(it.takeUnpaid()) }, career::finishedScrap, look = career.wardrobe.look, retry = false, onNext = ::finish, onSound = soundButton, onGarage = ::finish)
        } else if (challenge != null) {
            RunView(this, { career.newChallenge(challenge) }, challenge.levels, sounds, { garage.earn(it.takeUnpaid()) }, { career.finishedChallenge(challenge, it) }, look = career.wardrobe.look, onSound = soundButton, onGarage = ::finish)
        } else RunView(
            this, { career.newRun(track, Random.nextInt(), overdrive) }, garage.levels(), sounds,
            onBank = { garage.earn(it.takeUnpaid()); career.keep(track, it) },
            onOver = { career.finished(track, it) },
            hasNext = { career.hasNext(track, overdrive) },
            look = career.wardrobe.look,
            kept = { if (track == ENDLESS) 0 else career.gears(track) },
            farthest = { if (track == ENDLESS) career.farthest else null },
            onNext = { career.next(track)?.let { track = it } },
            coming = { if (career.hasNext(track, overdrive)) career.next(track)?.let { career.newRun(it, overdrive = overdrive) } else null },
            onSound = soundButton,
            onGarage = ::finish,
        )
        setContentView(view)
        back.listen(true)
    }

    override fun onSaveInstanceState(out: Bundle) {
        super.onSaveInstanceState(out)
        intent.extras?.let(out::putAll)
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
        if (::sounds.isInitialized) sounds.release()
        super.onDestroy()
    }

    companion object {
        private const val TRACK = "track"
        private const val OVERDRIVE = "overdrive"
        private const val SCRAP = "scrap"
        private const val CHALLENGE = "challenge"
        private const val WEEKLY = "weekly"
        fun intent(from: Context, track: Int, overdrive: Boolean = false): Intent =
            Intent(from, RunActivity::class.java).putExtra(TRACK, track).putExtra(OVERDRIVE, overdrive)
        /** The next stop of the scrap run that is saved. */
        fun scrap(from: Context): Intent = Intent(from, RunActivity::class.java).putExtra(SCRAP, true)
        fun challenge(from: Context, it: Challenge): Intent = Intent(from, RunActivity::class.java).putExtra(CHALLENGE, it.number).putExtra(WEEKLY, it.weekly)
    }
}
