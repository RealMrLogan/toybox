package io.github.realmrlogan.jawbreaker.garage

import io.github.realmrlogan.jawbreaker.run.Endless
import io.github.realmrlogan.jawbreaker.run.Gadget
import io.github.realmrlogan.jawbreaker.run.Kind
import io.github.realmrlogan.jawbreaker.run.Overdrive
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
enum class Ride(val kind: Kind, val title: String, val perk: String, val stars: Int, /** Tracks to finish in overdrive. */ val crowns: Int = 0) {
    BREAKER(Kind.BREAKER, "Breaker", "Good at everything", 0),
    HOPPER(Kind.HOPPER, "Hopper", "Light. Flips fill its boost", 12),
    DIGGER(Kind.DIGGER, "Digger", "Slow, grips, shrugs off heat", 27),
    SHUNTER(Kind.SHUNTER, "Shunter", "Heavy. Bites hardest on boost", 48),
    COMET(Kind.COMET, "Comet", "Fast and thin. Boost refills itself", 66),
    GOLIATH(Kind.GOLIATH, "Goliath", "Huge jaw, but slow to snap", 90),
    MAMMOTH(Kind.MAMMOTH, "Mammoth", "Grips on ice. Its hide bites back", 125),
    VOLT(Kind.VOLT, "Volt", "Every meal charges its boost", 0, crowns = 12),
}

/** The track number of the endless run, which isn't one of the worlds' tracks. */
const val ENDLESS = -1

/** Progress through the worlds: which tracks are open, the best stars on each, and which machine is out of the shed. */
class Career(private val store: GarageStore, private val garage: Garage, today: () -> Long = { java.time.LocalDate.now().toEpochDay() }) {
    fun stars(track: Int) = store.stars(track).coerceIn(0, 3)
    val totalStars get() = (0 until Worlds.size).sumOf(::stars)
    fun worldStars(world: Int) = (0 until Worlds.IN_WORLD).sumOf { stars(Worlds.number(world, it)) }

    /** The first track is always open; each finish opens the next. A boss opens the next world and the back half of its own. */
    fun isOpen(track: Int) = when {
        track == 0 -> true
        track >= Worlds.front && track % Worlds.TRACKS == 0 -> stars(track - Worlds.front + Worlds.TRACKS - 1) > 0
        else -> stars(track - 1) > 0
    }
    val newestOpen get() = (0 until Worlds.front).last(::isOpen)

    fun isOpen(ride: Ride) = totalStars >= ride.stars && totalCrowns >= ride.crowns
    val ride get() = Ride.entries.firstOrNull { it.name == store.ride && isOpen(it) } ?: Ride.BREAKER
    val nextRide get() = Ride.entries.firstOrNull { !isOpen(it) }
    fun choose(ride: Ride) { if (isOpen(ride)) store.ride = ride.name }

    fun gears(track: Int) = store.gears(track)
    val totalGears get() = (0 until Worlds.size).sumOf { Integer.bitCount(gears(it) and ALL_GEARS) }

    val gadgets get() = Gadget.entries.filter { it.gears <= totalGears }
    val gadget get() = gadgets.firstOrNull { it.name == store.gadget } ?: Gadget.MINES
    fun choose(gadget: Gadget) { if (gadget in gadgets) store.gadget = gadget.name }


    /** The endless run opens with the first boss. */
    val endlessOpen get() = isOpen(Worlds.TRACKS)
    val farthest get() = store.farthest

    /** Overdrive opens with the Refiner, on every track that has been finished. */
    val overdriveOpen get() = stars(OVERDRIVE_AFTER) > 0
    fun isOpenInOverdrive(track: Int) = overdriveOpen && stars(track) > 0
    fun crown(track: Int) = store.crown(track)
    val totalCrowns get() = (0 until Worlds.size).count(::crown)
    fun worldCrowns(world: Int) = (0 until Worlds.IN_WORLD).count { crown(Worlds.number(world, it)) }

    /** Whether the track after [track] can be driven in the same way. */
    fun hasNext(track: Int, overdrive: Boolean) = track != ENDLESS && next(track)?.let { !overdrive || isOpenInOverdrive(it) } ?: false

    /** Straight on through the world, and past a boss to the next world. The last boss leads to its back half instead. */
    fun next(track: Int): Int? = when {
        track == Worlds.front - 1 -> track + Worlds.front - Worlds.TRACKS + 1
        track >= Worlds.front && track % Worlds.TRACKS == Worlds.TRACKS - 1 -> null
        else -> track + 1
    }

    val jobs = Jobs(store)
    val rebuild = Rebuild(store, garage)
    val scrap = Scrapping(store, garage)
    val challenges = Challenges(store, garage, today)
    val wardrobe = Wardrobe(store, garage, this)

    /** How hard everything hits the player. It drops after every second loss in a row on a track, until the track is beaten. */
    fun enemyBite(track: Int) = EASING[(store.losses(track) / 2).coerceIn(EASING.indices)]

    /** Overdrive helps as well, but later and never as much. */
    private fun overdriveBite(track: Int) = maxOf(OVERDRIVE_LEAST, 1 - OVERDRIVE_STEP * (store.losses(track + OVERDRIVE_LOSSES) / 2))

    /** [seed] only matters to the endless run. */
    fun newRun(track: Int, seed: Int = 0, overdrive: Boolean = false): Run {
        look()
        return if (track == ENDLESS) build(Endless.track(seed), 1f) else if (overdrive) build(Overdrive.of(tougher(track)), overdriveBite(track)) else build(tougher(track), enemyBite(track))
    }
    private fun tougher(track: Int) = Worlds.track(track).let { if (rebuild.rank == 0) it else it.retuned(it.toughness * rebuild.tougher) }

    /** The next drive of the scrap run that is going on. */
    fun newScrapRun(): Run { look(); return scrap.run!!.newRun(gadget) }
    fun newChallenge(challenge: Challenge): Run { look(); return challenge.newRun() }

    fun finishedScrap(run: Run): Outcome { val out = scrap.finished(run); return Outcome(out.stars, out.bonus, news = out.news + jobNews(run) + wearNews()) }
    fun finishedChallenge(challenge: Challenge, run: Run): Outcome {
        val won = run.phase == Phase.WON; val again = challenges.isWon(challenge)
        val bonus = if (won) challenges.win(challenge) else 0
        return Outcome(run.stars, bonus, news = (if (won && !again) listOf("${if (challenge.weekly) "Weekly" else "Daily"} runs won: ${challenges.won(challenge.weekly)}") else emptyList()) + jobNews(run) + wearNews())
    }
    private fun jobNews(run: Run): List<String> {
        jobs.count(run)
        val paid = jobs.collect()
        garage.earn(paid.sumOf { it.reward })
        return paid.map { "Job done! +${it.reward}" }
    }

    /** Remembers how things stand, to tell what is news at the end of a run. */
    private fun look() { gearsBefore = totalGears; farthestBefore = farthest; ownedBefore = wardrobe.owned }
    private fun build(track: Track, bite: Float) = Run(track, garage.playerSpec(ride.kind), ride.kind, bite, gadget, garage.level(Part.GADGET))

    // What there was when the run began, to tell what is news at its end.
    private var gearsBefore = totalGears
    private var farthestBefore = farthest
    private var ownedBefore = emptyList<Wear>()
    private fun wearNews() = (wardrobe.owned - ownedBefore.toSet()).map { "New ${it.slot.title.lowercase()}: ${it.title}!" }

    /** Saves what counts even when [run] is left half way: golden gears, and how far an endless one got. */
    fun keep(track: Int, run: Run) {
        jobs.count(run)
        if (track == ENDLESS) { store.farthest = maxOf(farthest, run.distance); return }
        var found = gears(track)
        for (i in run.gears.indices) if (run.gears[i]) found = found or (1 shl i)
        store.setGears(track, found)
    }

    /** Records a finished [run]. Bolts picked up on the way are banked separately, as they are earned. */
    fun finished(track: Int, run: Run): Outcome {
        keep(track, run)
        val jobNews = jobNews(run)
        if (track == ENDLESS) return Outcome(0, 0, news = (if (farthest > farthestBefore) listOf("Your longest run ever!") else emptyList()) + wearNews() + jobNews)
        val news = gearNews() + jobNews
        if (run.track.overdrive) return overdriven(track, run, news)
        if (run.phase != Phase.WON) {
            store.setLosses(track, store.losses(track) + 1)
            return Outcome(0, 0, news = news)
        }
        store.setLosses(track, 0)
        val before = stars(track)
        val waiting = nextRide
        val gained = maxOf(0, run.stars - before)
        val bonus = (gained * STAR_BONUS + if (before == 0) FIRST_FINISH_BONUS else 0) * (1 + Worlds.world(track)) +
            if (rebuild.pays(track)) RANK_BONUS * (1 + Worlds.world(track)) else 0
        rebuild.pay(track)
        if (gained > 0) store.setStars(track, run.stars)
        if (bonus > 0) garage.earn(bonus)
        val nextWorld = (track + 1) / Worlds.TRACKS
        val opensWorld = before == 0 && track < Worlds.front && (track + 1) % Worlds.TRACKS == 0 && nextWorld < Worlds.all.size
        return Outcome(run.stars, bonus, waiting?.takeIf(::isOpen), if (opensWorld) Worlds.all[nextWorld].title else null,
            (if (before == 0 && track < Worlds.front && track % Worlds.TRACKS == Worlds.TRACKS - 1) listOf("Eight new tracks behind the boss!") else emptyList()) + news + (if (before == 0 && track == Worlds.TRACKS - 1) listOf("Endless run is open!") else emptyList()) + wearNews())
    }

    private fun overdriven(track: Int, run: Run, news: List<String>): Outcome {
        val losses = track + OVERDRIVE_LOSSES
        store.setLosses(losses, if (run.phase == Phase.WON) 0 else store.losses(losses) + 1)
        if (run.phase != Phase.WON) return Outcome(0, 0, news = news)
        if (crown(track)) return Outcome(run.stars, 0, news = news)
        val waiting = Ride.entries.filterNot(::isOpen)
        store.setCrown(track)
        val bonus = CROWN_BONUS * (1 + Worlds.world(track))
        garage.earn(bonus)
        return Outcome(run.stars, bonus, waiting.firstOrNull(::isOpen), news = listOf("Crown $totalCrowns of ${Worlds.size}!") + news + wearNews())
    }

    private fun gearNews(): List<String> {
        val now = gearsBefore + 1..totalGears
        return Gadget.entries.filter { it.gears in now }.map { "New gadget: ${it.title}!" }
    }

    companion object {
        private const val ALL_GEARS = (1 shl Track.GEARS) - 1
        // Paid once per world number, as later worlds ask for dearer parts.
        const val STAR_BONUS = 25
        const val FIRST_FINISH_BONUS = 40
        const val CROWN_BONUS = 60
        /** For finishing a track once more after a rebuild. */
        const val RANK_BONUS = 70
        const val OVERDRIVE_AFTER = 4 * Worlds.TRACKS - 1
        private const val OVERDRIVE_LOSSES = 1000 // where its losses are saved, clear of the tracks' own
        private const val OVERDRIVE_STEP = 0.12f
        private const val OVERDRIVE_LEAST = 0.3f
        private val EASING = floatArrayOf(1f, 0.8f, 0.6f, 0.4f, 0.25f, 0.1f)
    }
}
