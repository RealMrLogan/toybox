package io.github.realmrlogan.scamper.play

const val LANES = 3
const val LANE_W = 2.2f     // metres between lane centres
const val TILE = 4f         // the path is laid in tiles this long, one per lane
const val WALL_H = 1.6f     // walls to run along the top of

/** Where a lane's middle is, from the middle of the path. */
fun laneX(lane: Int) = (lane - 1) * LANE_W

/**
 * A part of the jungle. Each one adds an idea to those before it.
 * [slow] to [fast] is the running speed in metres a second, and [minGap] the least time between two moves, in seconds.
 * [needs] is how many stars open it.
 */
enum class Zone(val title: String, val slow: Float, val fast: Float, val minGap: Float, val needs: Int) {
    JUNGLE("Jungle", 9f, 10f, 1.5f, 0),
    RIVER("River", 10f, 11f, 1.3f, 6),
    RUINS("Ruins", 11f, 12f, 1.15f, 14),
    CANYON("Canyon", 12f, 13f, 1.1f, 23),
    CAVES("Glow Caves", 13f, 14f, 1.05f, 32),
    PEAKS("Peaks", 14f, 14.5f, 1f, 40),
    ISLES("Isles", 14.5f, 15f, 1f, 48),
}

const val TRAILS_PER_ZONE = 4

/** One of the trails with a flag at the end. */
data class Trail(val zone: Zone, val step: Int) {
    val index get() = zone.ordinal * TRAILS_PER_ZONE + step
    val title get() = "${zone.title} ${step + 1}"
    /** Which layout it has. Each was picked from hundreds for being varied, and just as hard as its place in the game asks. */
    val seed get() = SEEDS[index]
    val next get() = ALL.getOrNull(index + 1)

    companion object {
        val ALL = Zone.entries.flatMap { z -> (0 until TRAILS_PER_ZONE).map { Trail(z, it) } }
        private val SEEDS = intArrayOf(
            4, 212, 60, 227,
            290, 35, 80, 80,
            20, 133, 199, 15,
            253, 67, 52, 40,
            126, 108, 69, 224,
            142, 28, 68, 274,
            124, 104, 175, 90,
        )
    }
}

/** The animals, and what each does a little better. None of it is needed to finish a trail. */
enum class Runner(
    val title: String,
    val perk: String,
    val price: Int = 0,           // coins, or 0 if it can't be bought
    val stars: Int = 0,           // stars that unlock it, or 0
    val reach: Float = 0.9f,      // how far away it picks up coins, in metres
    val jumpS: Float = 0.65f,     // time in the air
    val jumpH: Float = 1.5f,
    val laneS: Float = 0.18f,     // time to change lane
    val glides: Boolean = false,  // falls slowly while the finger stays down
    val shielded: Boolean = false,
    val stampedeS: Float = 5f,
) {
    FOX("Fox", "Reaches further for coins", reach = 1.5f),
    FROG("Frog", "Jumps higher and longer", jumpS = 0.78f, jumpH = 1.95f),
    MONKEY("Monkey", "Changes lane faster", price = 300, laneS = 0.11f),
    ARMADILLO("Armadillo", "Starts in a bubble", price = 900, shielded = true),
    TOUCAN("Toucan", "Hold after a jump to glide", price = 2000, glides = true),
    JAGUAR("Jaguar", "Stampedes twice as long", stars = 45, stampedeS = 10f),
}

/** Hats are only for looks, and fit every animal. */
enum class Hat(val title: String, val price: Int = 0, val stars: Int = 0) {
    PARTY("Party", price = 100),
    STRAW("Straw", price = 200),
    BOBBLE("Bobble", price = 300),
    COWBOY("Cowboy", price = 400),
    PIRATE("Pirate", price = 550),
    WIZARD("Wizard", price = 700),
    VIKING("Viking", price = 900),
    CROWN("Crown", stars = 60),
}

enum class Power { MAGNET, SHIELD, STAMPEDE, HEART }
