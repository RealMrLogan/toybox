package io.github.realmrlogan.jawbreaker.garage

import io.github.realmrlogan.jawbreaker.run.Kind
import io.github.realmrlogan.jawbreaker.run.Phase
import io.github.realmrlogan.jawbreaker.run.Run
import io.github.realmrlogan.jawbreaker.run.Worlds

/** What finishing a run changed, for the result screen. */
class Outcome(val stars: Int, val bonus: Int, val unlockedRide: Ride? = null, val unlockedWorld: String? = null)

/** One of the player's machines, opened by a number of stars. Each is better at something and worse at something else. */
enum class Ride(val kind: Kind, val title: String, val perk: String, val stars: Int) {
    BREAKER(Kind.BREAKER, "Breaker", "Good at everything", 0),
    HOPPER(Kind.HOPPER, "Hopper", "Light. Flips fill its boost", 12),
    DIGGER(Kind.DIGGER, "Digger", "Slow, grips, shrugs off heat", 27),
    SHUNTER(Kind.SHUNTER, "Shunter", "Heavy. Bites hardest on boost", 48),
}

/** Progress through the worlds: which tracks are open, the best stars on each, and which machine is out of the shed. */
class Career(private val store: GarageStore, private val garage: Garage) {
    fun stars(track: Int) = store.stars(track).coerceIn(0, 3)
    val totalStars get() = (0 until Worlds.size).sumOf(::stars)
    fun worldStars(world: Int) = (0 until Worlds.TRACKS).sumOf { stars(world * Worlds.TRACKS + it) }

    /** The first track is always open; each finish opens the next, and a boss opens the next world. */
    fun isOpen(track: Int) = track == 0 || stars(track - 1) > 0
    val newestOpen get() = (0 until Worlds.size).last(::isOpen)

    fun isOpen(ride: Ride) = totalStars >= ride.stars
    val ride get() = Ride.entries.firstOrNull { it.name == store.ride && isOpen(it) } ?: Ride.BREAKER
    val nextRide get() = Ride.entries.firstOrNull { !isOpen(it) }
    fun choose(ride: Ride) { if (isOpen(ride)) store.ride = ride.name }

    val canSwap get() = isOpen(Ride.entries[1])

    /** Takes the next machine out of the shed, going round. */
    fun swap() { val open = Ride.entries.filter(::isOpen); choose(open[(open.indexOf(ride) + 1) % open.size]) }

    /** How hard everything hits the player. It drops after every second loss in a row on a track, until the track is beaten. */
    fun enemyBite(track: Int) = EASING[(store.losses(track) / 2).coerceIn(EASING.indices)]

    fun newRun(track: Int) = Run(Worlds.track(track), garage.playerSpec(ride.kind), ride.kind, enemyBite(track))

    /** Records a finished [run]. Bolts picked up on the way are banked separately, as they are earned. */
    fun finished(track: Int, run: Run): Outcome {
        if (run.phase != Phase.WON) {
            store.setLosses(track, store.losses(track) + 1)
            return Outcome(0, 0)
        }
        store.setLosses(track, 0)
        val before = stars(track)
        val waiting = nextRide
        val gained = maxOf(0, run.stars - before)
        val bonus = (gained * STAR_BONUS + if (before == 0) FIRST_FINISH_BONUS else 0) * (1 + track / Worlds.TRACKS)
        if (gained > 0) store.setStars(track, run.stars)
        if (bonus > 0) garage.earn(bonus)
        val nextWorld = (track + 1) / Worlds.TRACKS
        val opensWorld = before == 0 && (track + 1) % Worlds.TRACKS == 0 && nextWorld < Worlds.all.size
        return Outcome(run.stars, bonus, waiting?.takeIf(::isOpen), if (opensWorld) Worlds.all[nextWorld].title else null)
    }

    companion object {
        // Paid once per world number, as later worlds ask for dearer parts.
        const val STAR_BONUS = 25
        const val FIRST_FINISH_BONUS = 40
        private val EASING = floatArrayOf(1f, 0.65f, 0.45f, 0.3f, 0.2f, 0.1f)
    }
}
