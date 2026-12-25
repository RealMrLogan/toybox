package io.github.realmrlogan.jawbreaker.garage

import io.github.realmrlogan.jawbreaker.run.BossKind
import io.github.realmrlogan.jawbreaker.run.Gadget
import io.github.realmrlogan.jawbreaker.run.Goal
import io.github.realmrlogan.jawbreaker.run.Phase
import io.github.realmrlogan.jawbreaker.run.Run
import io.github.realmrlogan.jawbreaker.run.Spec
import io.github.realmrlogan.jawbreaker.run.Theme
import io.github.realmrlogan.jawbreaker.run.Track
import io.github.realmrlogan.jawbreaker.run.Trail
import io.github.realmrlogan.jawbreaker.run.Worlds
import io.github.realmrlogan.jawbreaker.run.specOf
import kotlin.random.Random

/** How seldom a [Find] turns up. */
enum class Rarity(val title: String) { COMMON("Common"), RARE("Rare"), EPIC("Epic") }

/** A part found on a scrap run. It is bolted on for the rest of that run, and [fit] once for each time it was picked. Saved by name. */
enum class Find(val title: String, val about: String, val rarity: Rarity, /** The part of the machine that it shows on. */ val part: Part, /** How many of it a machine can take. */ val most: Int, internal val fit: (Spec) -> Spec) {
    BIGGER_JAW("Bigger jaw", "Bites a quarter harder", Rarity.COMMON, Part.JAW, 4, { it.copy(bite = it.bite * 1.25f) }),
    THICK_PLATE("Thick plate", "A third more armour", Rarity.COMMON, Part.ARMOUR, 4, { it.copy(armour = it.armour * 1.33f) }),
    BIG_ENGINE("Big engine", "Goes faster and climbs better", Rarity.COMMON, Part.ENGINE, 3, { it.copy(topSpeed = it.topSpeed + 1.2f, pull = it.pull + 1.8f) }),
    LONG_TANK("Long tank", "Boost lasts half as long again", Rarity.COMMON, Part.BOOST, 3, { it.copy(boostSeconds = it.boostSeconds * 1.5f, boost = it.boost + 1f) }),
    FIRST_AID("First aid", "Every meal mends 12 more armour", Rarity.COMMON, Part.WELDER, 3, { it.copy(repair = it.repair + 12f) }),
    KNOBBLES("Knobbly tyres", "More grip, and quicker flips", Rarity.COMMON, Part.TYRES, 2, { it.copy(grip = it.grip * 1.6f, airSpin = it.airSpin * 1.15f) }),
    SCOOP("Wide scoop", "Pulls bolts in from further away", Rarity.COMMON, Part.SCOOP, 2, { it.copy(scoop = it.scoop + 2.5f, rich = it.rich * 1.2f) }),
    CUSHIONS("Cushions", "Crashes and hazards hurt a quarter less", Rarity.COMMON, Part.PADDING, 2, { it.copy(padding = it.padding + 0.25f) }),
    HEAT_SHIELD("Heat shield", "Slag and fire do half the harm", Rarity.COMMON, Part.ARMOUR, 1, { it.copy(heat = it.heat * 0.5f) }),
    QUICK_JAW("Quick jaw", "Snaps a fifth faster", Rarity.RARE, Part.JAW, 2, { it.copy(biteEvery = it.biteEvery * 0.8f) }),
    SPIKES("Porcupine", "Hunters hurt themselves on you", Rarity.RARE, Part.SPIKES, 3, { it.copy(spikes = it.spikes + 20f) }),
    GENERATOR("Generator", "Boost fills up by itself, fast", Rarity.RARE, Part.BOOST, 2, { it.copy(boostRefill = it.boostRefill + 2.5f) }),
    ROLL_CAGE("Roll cage", "Landing on the roof hardly hurts", Rarity.RARE, Part.PADDING, 1, { it.copy(roof = it.roof * 0.2f) }),
    BIG_CANS("Big cans", "Power-ups last twice as long", Rarity.RARE, Part.GADGET, 1, { it.copy(longer = it.longer * 2f) }),
    STUNT_KIT("Stunt kit", "Flips and loops mend your armour", Rarity.RARE, Part.TYRES, 2, { it.copy(flipFix = it.flipFix + 0.12f) }),
    BATTERING_RAM("Battering ram", "Bites much harder on boost", Rarity.RARE, Part.BOOST, 2, { it.copy(boostBite = it.boostBite + 0.8f) }),
    WRECKING_BALL("Wrecking ball", "Half as much harm again to bosses", Rarity.RARE, Part.JAW, 2, { it.copy(bossBite = it.bossBite * 1.5f) }),
    GADGET_BELT("Gadget belt", "Two more goes with your gadget", Rarity.RARE, Part.GADGET, 2, { it.copy(charges = it.charges + 2) }),
    THUNDER_JAW("Thunder jaw", "Every meal zaps the hunters near you", Rarity.EPIC, Part.JAW, 2, { it.copy(thunder = it.thunder + 30f) }),
    SPARE_ENGINE("Spare engine", "Get back up once with half your armour", Rarity.EPIC, Part.ENGINE, 2, { it.copy(spare = it.spare + 1) }),
    FRENZY("Frenzy", "Double bite for a while after every meal", Rarity.EPIC, Part.JAW, 1, { it.copy(frenzy = 5f) }),
    GOLD_TEETH("Gold teeth", "Twice the bolts, and a harder bite", Rarity.EPIC, Part.SCOOP, 1, { it.copy(rich = it.rich * 2f, bite = it.bite * 1.2f) }),
    TITAN("Titan heart", "Two thirds more armour, and it mends more", Rarity.EPIC, Part.ARMOUR, 1, { it.copy(armour = it.armour * 1.66f, repair = it.repair + 10f) }),
    ROCKET("Rocket", "Boost pushes twice as hard", Rarity.EPIC, Part.BOOST, 1, { it.copy(boost = it.boost * 1.7f, topSpeed = it.topSpeed + 2f) });
}

/** A way to the next stop of a scrap run. */
class Road(val kind: Kind, val theme: Theme, val goal: Goal, val boss: BossKind? = null) {
    enum class Kind(val title: String, val gives: String) {
        PLAIN("Open road", "One part"), ROUGH("Rough road", "A rare part"), YARD("Repair yard", "Mends half your armour, no part"), BOSS("Boss", "A rare part and full armour")
    }
}

/**
 * A run through nine stops with a machine that starts bare. The garage's parts don't count: what is found on the way does. Every
 * third stop is a boss. Armour carries over, and losing ends it. Winning opens the next [tier], where everything is tougher.
 *
 * All that chance decides follows from [seed], so leaving and coming back never changes what is on offer.
 */
class ScrapRun(val tier: Int, val seed: Int, val ride: Ride, stop: Int = 0, share: Float = 1f, finds: List<Find> = emptyList(), stage: Stage = Stage.PICK, rare: Boolean = false, road: Int = 0, earned: Int = 0) {
    enum class Stage { PICK, ROAD, DRIVE }

    /** Stops behind the player, up to [STOPS]. */
    var stop = stop; private set
    /** How much of its armour the machine has left. */
    var share = share; private set
    var finds = finds; private set
    var stage = stage; private set
    var earned = earned; private set
    private var rare = rare
    private var road = road

    val done get() = stop >= STOPS
    val bossNext get() = isBoss(stop)
    val spec get() = finds.fold(specOf(ride.kind)) { spec, find -> find.fit(spec) }

    /** What the machine looks like by now, as levels of the parts in the garage. */
    val levels: Map<Part, Int> get() = Part.entries.associateWith { p -> minOf(p.levels, 2 * finds.count { it.part == p }) }

    private fun random(what: Int) = Random(seed * 7919 + stop * 101 + what)

    /** The three parts on offer now. */
    val offer: List<Find> get() {
        val random = random(1)
        val left = Find.entries.filter { f -> finds.count { it == f } < f.most }.toMutableList()
        return List(3) {
            val roll = random.nextFloat() - 0.02f * stop
            val want = if (rare) (if (roll < 0.3f) Rarity.EPIC else Rarity.RARE) else if (roll < 0.07f) Rarity.EPIC else if (roll < 0.32f) Rarity.RARE else Rarity.COMMON
            val of = left.filter { it.rarity == want }.ifEmpty { left }
            of[random.nextInt(of.size)].also(left::remove)
        }
    }

    /** The ways on from here. There is no way around a boss. */
    val roads: List<Road> get() {
        val random = random(2)
        if (bossNext) { val boss = BOSSES[stop / 3].let { it[random.nextInt(it.size)] }; return listOf(Road(Road.Kind.BOSS, Theme.entries[boss.ordinal], Goal.FINISH, boss)) }
        val places = Theme.entries.shuffled(random)
        val rough = listOf(Goal.HUNT, Goal.SURVIVE, Goal.RACE, Goal.DUEL)
        val out = mutableListOf(Road(Road.Kind.PLAIN, places[0], if (random.nextInt(4) == 0) Goal.STUNT else Goal.FINISH), Road(Road.Kind.ROUGH, places[1], rough[random.nextInt(if (stop < 3) 3 else 4)]))
        out += if (share < 0.75f) Road(Road.Kind.YARD, places[2], Goal.FINISH) else Road(Road.Kind.PLAIN, places[2], if (random.nextBoolean()) Goal.FINISH else Goal.RACE)
        return out
    }
    val taken get() = roads[road.coerceIn(roads.indices)]

    fun pick(find: Find) {
        if (stage != Stage.PICK || find !in offer) return
        val before = spec.armour
        finds = finds + find
        share = (share * before + maxOf(0f, spec.armour - before)) / spec.armour // new plating comes undamaged
        stage = Stage.ROAD
    }
    fun take(which: Int) { if (stage == Stage.ROAD && which in roads.indices) { road = which; stage = Stage.DRIVE } }

    /** Hunters get tougher with every stop, and by a third with every tier. */
    private val toughness get() = (0.9f + 0.34f * stop) * (1f + (tier - 1) / 3f)

    fun track(): Track {
        val r = taken
        if (r.boss != null) return Worlds.track(Worlds.number(r.boss.ordinal, Worlds.TRACKS - 1)).retuned(toughness * 0.6f, HEART * toughness * SOFTER.getOrDefault(r.boss, 1f), gearless = true)
        val hard = if (r.kind == Road.Kind.ROUGH) 1.4f else if (r.kind == Road.Kind.YARD) 0.8f else 1f
        val world = r.theme.ordinal
        // The hunters of the later worlds only join in further along.
        return Trail.lay(world, r.goal, random(3), toughness * hard * Trail.even(r.goal), "Stop ${stop + 1}", if (r.kind == Road.Kind.YARD) 3 else 5, Trail.crew(minOf(world, 1 + stop + 2 * (tier - 1))))
    }

    fun newRun(gadget: Gadget): Run {
        val spec = spec
        return Run(track(), spec, ride.kind, 1f, gadget, 0).apply { player.armour = spec.armour * share }
    }

    /** Takes in how [run] went. False when it was lost, which ends all of it. */
    fun finished(run: Run): Boolean {
        earned += run.bolts
        if (run.phase != Phase.WON) return false
        val kind = taken.kind
        val mend = when (kind) { Road.Kind.BOSS -> 1f; Road.Kind.YARD -> 0.5f; else -> 0.12f }
        share = minOf(1f, (run.player.armour / run.player.spec.armour).coerceIn(0.05f, 1f) + mend)
        stop++
        rare = kind == Road.Kind.ROUGH || kind == Road.Kind.BOSS
        road = 0
        stage = if (kind == Road.Kind.YARD) Stage.ROAD else Stage.PICK
        return true
    }

    override fun toString() = listOf(tier, seed, ride.name, stop, share, finds.joinToString(",") { it.name }, stage.name, rare, road, earned).joinToString(";")

    companion object {
        const val STOPS = 9
        const val TIERS = 10
        private const val HEART = 170f
        /** These are slower to get at than the others, and hit harder meanwhile. */
        private val SOFTER = mapOf(BossKind.SMELTER to 0.5f, BossKind.CLAW to 0.55f, BossKind.OVERLORD to 0.4f, BossKind.DYNAMO to 0.7f)
        fun isBoss(stop: Int) = stop % 3 == 2
        private val BOSSES = listOf(listOf(BossKind.CRUSHER, BossKind.EXPRESS), listOf(BossKind.SMELTER, BossKind.CLAW, BossKind.REFINER), listOf(BossKind.OVERLORD, BossKind.AVALANCHE, BossKind.DYNAMO))

        /** Three machines to choose from, owned or not. */
        fun rides(seed: Int) = Ride.entries.shuffled(Random(seed)).take(3).sortedBy { it.ordinal }

        /** Reads what [toString] wrote; null when there is nothing to go on with. */
        fun of(saved: String?): ScrapRun? = try {
            saved?.split(";")?.let { s ->
                ScrapRun(s[0].toInt(), s[1].toInt(), Ride.valueOf(s[2]), s[3].toInt(), s[4].toFloat(), s[5].split(",").filter { it.isNotEmpty() }.map(Find::valueOf), Stage.valueOf(s[6]), s[7].toBoolean(), s[8].toInt(), s[9].toInt())
            }?.takeIf { !it.done }
        } catch (_: RuntimeException) { null } // written by some other version: start afresh
    }
}

/** Keeps the scrap run that is going on, and what earlier ones opened. */
class Scrapping(private val store: GarageStore, private val garage: Garage) {
    /** The highest tier ever won. */
    val won get() = store.scrapTier
    val open get() = minOf(won + 1, ScrapRun.TIERS)
    var run = ScrapRun.of(store.scrap); private set
    fun reload() { run = ScrapRun.of(store.scrap) }
    fun save() { store.scrap = run?.toString() }

    fun start(tier: Int, seed: Int, ride: Ride) { if (tier in 1..open) { run = ScrapRun(tier, seed, ride); save() } }
    fun giveUp() { run = null; save() }
    fun pick(find: Find) { run?.pick(find); save() }
    fun take(road: Int) { run?.take(road); save() }

    /** What winning [tier] pays. */
    fun prize(tier: Int) = 250 + 250 * tier

    /** Takes in a finished drive, and pays for what was reached. */
    fun finished(drive: Run): Outcome {
        val now = run ?: return Outcome(0, 0)
        if (!now.finished(drive)) {
            val bonus = PER_STOP * now.stop * now.tier
            garage.earn(bonus)
            giveUp()
            return Outcome(0, bonus, news = listOf(if (now.stop == 0) "The scrap run is over" else "The scrap run ends after ${now.stop} stops"))
        }
        if (!now.done) { save(); return Outcome(1, 0, news = listOf("Stop ${now.stop} of ${ScrapRun.STOPS}")) }
        val bonus = prize(now.tier)
        val first = now.tier > won
        if (first) store.scrapTier = now.tier
        garage.earn(bonus)
        giveUp()
        return Outcome(3, bonus, news = listOf("Tier ${now.tier} won!") + if (first && now.tier < ScrapRun.TIERS) listOf("Tier ${now.tier + 1} is open!") else emptyList())
    }

    private companion object { const val PER_STOP = 25 }
}
