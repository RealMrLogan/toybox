package io.github.realmrlogan.jawbreaker.garage

import io.github.realmrlogan.jawbreaker.run.Kind
import io.github.realmrlogan.jawbreaker.run.Phase
import io.github.realmrlogan.jawbreaker.run.Run
import io.github.realmrlogan.jawbreaker.run.Scrapyard

/** What finishing a run changed, for the result screen. */
class Outcome(val stars: Int, val bonus: Int, val unlockedTrack: Boolean, val unlockedRide: Boolean)

/** Progress through the world: which tracks are open, the best stars on each, and which machine is out of the shed. */
class Career(private val store: GarageStore, private val garage: Garage) {
    fun stars(track: Int) = store.stars(track).coerceIn(0, 3)
    val totalStars get() = (0 until Scrapyard.size).sumOf(::stars)

    /** The first track is always open; each finish opens the next. */
    fun isOpen(track: Int) = track == 0 || stars(track - 1) > 0
    val newestOpen get() = (0 until Scrapyard.size).last(::isOpen)

    val hopperOpen get() = totalStars >= HOPPER_STARS
    val ride get() = if (hopperOpen && store.hopperChosen) Kind.HOPPER else Kind.BREAKER
    fun choose(ride: Kind) { store.hopperChosen = ride == Kind.HOPPER && hopperOpen }

    /** How hard enemies bite. It drops after every second loss in a row on a track, until the track is beaten. */
    fun enemyBite(track: Int) = EASING[(store.losses(track) / 2).coerceIn(EASING.indices)]

    fun newRun(track: Int) = Run(Scrapyard.track(track), garage.playerSpec(ride), ride, enemyBite(track))

    /** Records a finished [run]. Bolts picked up on the way are banked separately, as they are earned. */
    fun finished(track: Int, run: Run): Outcome {
        if (run.phase != Phase.WON) {
            store.setLosses(track, store.losses(track) + 1)
            return Outcome(0, 0, unlockedTrack = false, unlockedRide = false)
        }
        store.setLosses(track, 0)
        val before = stars(track)
        val hadHopper = hopperOpen
        val gained = maxOf(0, run.stars - before)
        val bonus = gained * STAR_BONUS + if (before == 0) FIRST_FINISH_BONUS else 0
        if (gained > 0) store.setStars(track, run.stars)
        if (bonus > 0) garage.earn(bonus)
        return Outcome(run.stars, bonus, before == 0 && track + 1 < Scrapyard.size, hopperOpen && !hadHopper)
    }

    companion object {
        const val HOPPER_STARS = 12
        const val STAR_BONUS = 25
        const val FIRST_FINISH_BONUS = 40
        private val EASING = floatArrayOf(1f, 0.65f, 0.45f, 0.3f)
    }
}
