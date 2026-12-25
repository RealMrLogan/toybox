package io.github.realmrlogan.jawbreaker.garage

import io.github.realmrlogan.jawbreaker.run.Endless
import io.github.realmrlogan.jawbreaker.run.Gadget
import io.github.realmrlogan.jawbreaker.run.Kind
import io.github.realmrlogan.jawbreaker.run.Phase
import io.github.realmrlogan.jawbreaker.run.Run
import io.github.realmrlogan.jawbreaker.run.Track
import io.github.realmrlogan.jawbreaker.run.Worlds

/** What finishing a run changed, for the result screen. */
class Outcome(
    val stars: Int, val bonus: Int, val unlockedRide: Ride? = null, val unlockedWorld: String? = null,
    /** Other things that are new, ready to show. */
    val news: List<String> = emptyList(),
)

/** One of the player's machines, opened by a number of stars. Each is better at something and worse at something else. */
enum class Ride(val kind: Kind, val title: String, val perk: String, val stars: Int) {
    BREAKER(Kind.BREAKER, "Breaker", "Good at everything", 0),
    HOPPER(Kind.HOPPER, "Hopper", "Light. Flips fill its boost", 12),
    DIGGER(Kind.DIGGER, "Digger", "Slow, grips, shrugs off heat", 27),
    SHUNTER(Kind.SHUNTER, "Shunter", "Heavy. Bites hardest on boost", 48),
    COMET(Kind.COMET, "Comet", "Fast and thin. Boost refills itself", 66),
    GOLIATH(Kind.GOLIATH, "Goliath", "Huge jaw, but slow to snap", 90),
}

/** Paint for the player's machines, opened by golden gears. Drawn by [light] and [dark]. */
enum class Coat(val light: Int, val dark: Int, val gears: Int) {
    YELLOW(0xFFF7C11E.toInt(), 0xFFB4760A.toInt(), 0),
    RED(0xFFE2503A.toInt(), 0xFF7A1C14.toInt(), 3),
    BLUE(0xFF4FA3E0.toInt(), 0xFF1C4A78.toInt(), 10),
    GREEN(0xFF7CC24F.toInt(), 0xFF2F6426.toInt(), 20),
    PINK(0xFFF07FB4.toInt(), 0xFF8E2C60.toInt(), 34),
    CHROME(0xFFEAF1F6.toInt(), 0xFF7C8B98.toInt(), 50),
    GOLD(0xFFFFE27A.toInt(), 0xFFC07A12.toInt(), 80),
}

/** The track number of the endless run, which isn't one of the worlds' tracks. */
const val ENDLESS = -1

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
    fun swap() { choose(Ride.entries.filter(::isOpen).after(ride)) }

    fun gears(track: Int) = store.gears(track)
    val totalGears get() = (0 until Worlds.size).sumOf { Integer.bitCount(gears(it) and ALL_GEARS) }

    val gadgets get() = Gadget.entries.filter { it.gears <= totalGears }
    val gadget get() = gadgets.firstOrNull { it.name == store.gadget } ?: Gadget.MINES
    val nextGadget get() = Gadget.entries.firstOrNull { it.gears > totalGears }
    fun swapGadget() { store.gadget = gadgets.after(gadget).name }

    val coats get() = Coat.entries.filter { it.gears <= totalGears }
    val coat get() = coats.firstOrNull { it.name == store.coat } ?: Coat.YELLOW
    val nextCoat get() = Coat.entries.firstOrNull { it.gears > totalGears }
    fun swapCoat() { store.coat = coats.after(coat).name }
    private fun <T> List<T>.after(it: T) = this[(indexOf(it) + 1) % size]

    /** The endless run opens with the first boss. */
    val endlessOpen get() = isOpen(Worlds.TRACKS)
    val farthest get() = store.farthest

    /** How hard everything hits the player. It drops after every second loss in a row on a track, until the track is beaten. */
    fun enemyBite(track: Int) = EASING[(store.losses(track) / 2).coerceIn(EASING.indices)]

    /** [seed] only matters to the endless run. */
    fun newRun(track: Int, seed: Int = 0): Run {
        gearsBefore = totalGears; farthestBefore = farthest
        return if (track == ENDLESS) build(Endless.track(seed), 1f) else build(Worlds.track(track), enemyBite(track))
    }
    private fun build(track: Track, bite: Float) = Run(track, garage.playerSpec(ride.kind), ride.kind, bite, gadget, garage.level(Part.GADGET))

    // What there was when the run began, to tell what is news at its end.
    private var gearsBefore = totalGears
    private var farthestBefore = farthest

    /** Saves what counts even when [run] is left half way: golden gears, and how far an endless one got. */
    fun keep(track: Int, run: Run) {
        if (track == ENDLESS) { store.farthest = maxOf(farthest, run.distance); return }
        var found = gears(track)
        for (i in run.gears.indices) if (run.gears[i]) found = found or (1 shl i)
        store.setGears(track, found)
    }

    /** Records a finished [run]. Bolts picked up on the way are banked separately, as they are earned. */
    fun finished(track: Int, run: Run): Outcome {
        keep(track, run)
        if (track == ENDLESS) return Outcome(0, 0, news = if (farthest > farthestBefore) listOf("Your longest run ever!") else emptyList())
        val news = gearNews()
        if (run.phase != Phase.WON) {
            store.setLosses(track, store.losses(track) + 1)
            return Outcome(0, 0, news = news)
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
        return Outcome(run.stars, bonus, waiting?.takeIf(::isOpen), if (opensWorld) Worlds.all[nextWorld].title else null,
            news + if (before == 0 && track == Worlds.TRACKS - 1) listOf("Endless run is open!") else emptyList())
    }

    private fun gearNews(): List<String> {
        val now = gearsBefore + 1..totalGears
        return Gadget.entries.filter { it.gears in now }.map { "New gadget: ${it.title}!" } +
            if (Coat.entries.any { it.gears in now }) listOf("New paint in the garage!") else emptyList()
    }

    companion object {
        private const val ALL_GEARS = (1 shl Track.GEARS) - 1
        // Paid once per world number, as later worlds ask for dearer parts.
        const val STAR_BONUS = 25
        const val FIRST_FINISH_BONUS = 40
        private val EASING = floatArrayOf(1f, 0.65f, 0.45f, 0.3f, 0.2f, 0.1f)
    }
}
