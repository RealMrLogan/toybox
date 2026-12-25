package io.github.realmrlogan.tanglewick.play

/** What a stretch of ground does. Each world has its own; Cloudcrown borrows a little of everything that floats. */
enum class Ground { PLAIN, GRASS, QUICK, TIDE, PAD, ICE, VENT, WHIRL }

enum class Kind { GRUNT, RAMMER, TOOTER, SNIFFER, CHUCKER, LURKER, SMASHER, GLIDER }

/** The eight worlds, in the order they open. Progress is saved by place in this list: only add at the end. */
enum class World(val title: String, val ground: Ground, val kind: Kind, val hint: String, val dark: Boolean = false) {
    GREENHOLLOW("Greenhollow", Ground.GRASS, Kind.GRUNT, "Hide in the tall grass!"),
    AMBER_DUNES("Amber Dunes", Ground.QUICK, Kind.RAMMER, "Rammers charge. Step round a corner!"),
    CORAL_COAST("Coral Coast", Ground.TIDE, Kind.TOOTER, "Orcs won't go in the water!"),
    MISTMARSH("Mistmarsh", Ground.PAD, Kind.SNIFFER, "Lily pads sink behind you!"),
    FROSTFALL("Frostfall", Ground.ICE, Kind.CHUCKER, "Ice is slippery!"),
    GLIMMER_CAVES("Glimmer Caves", Ground.PLAIN, Kind.LURKER, "Crystals light up as you pass!", dark = true),
    EMBERPEAK("Emberpeak", Ground.VENT, Kind.SMASHER, "Watch for the glow!"),
    CLOUDCROWN("Cloudcrown", Ground.WHIRL, Kind.GLIDER, "Ride the whirlwinds!"),
}

/** What makes one maze in a few different. */
enum class Twist(val title: String) { NONE(""), NIGHT("Night maze"), TREASURE("Treasure maze"), CROWD("Orc party"), WARDEN("The warden's maze") }

/** Specials go in the satchel. Saved by name: never rename one. */
enum class Special(val title: String) { BOOTS("Spring boots"), CLOAK("Mist cloak"), PIE("Pie"), BELL("Sleepy bell") }

/** Boosts start when they're picked up. */
enum class Boost(val title: String) { FEATHER("Swift feather"), BUBBLE("Bubble"), MAGNET("Coin magnet"), COMPASS("Rune compass"), HEART("Heart") }

/** Everything that decides how a maze is made and how hard it is. */
class Level(
    val world: World, val twist: Twist, val seed: Long,
    /** 0 is the first maze of all and 1 the hardest on the map; the Everwild goes past 1. */
    val hard: Float,
    /** Losing slows the orcs a little: 0 to [HELP_MOST]. */
    val help: Float = 0f,
    val deep: Int = 0,
) {
    val across: Int; val down: Int; val runes: Int; val orcs: Int; val specials: Int; val boosts: Int; val hearts: Int
    val dark = world.dark || twist == Twist.NIGHT
    val warden = twist == Twist.WARDEN

    init {
        val z = hard.coerceAtMost(1f)
        across = 6 + Math.round(z * 8); down = 4 + Math.round(z * 4.6f)
        runes = if (warden) 4 + Math.round(z * 1.4f) else (2.3f + z * 3f).toInt()
        val n = 1.4f + z * 5.4f + (hard - z) * 4
        orcs = when (twist) { Twist.CROWD -> (n * 1.6f + 1).toInt(); Twist.WARDEN -> (n * 0.62f).toInt(); Twist.TREASURE -> (n * 0.8f).toInt().coerceAtLeast(1); else -> n.toInt() }
        specials = 1 + (z * 2.2f).toInt() + if (warden) 1 else 0
        boosts = 1 + (z * 2.6f).toInt()
        hearts = if (z > 0.3f && (seed and 3) != 0L) 1 else 0
    }

    private val pace = (1 - help) * if (twist == Twist.CROWD) 0.86f else 1f
    /** Speeds, in tiles a second. Wick does [WICK]. */
    val stroll = WICK * (0.42f + 0.16f * hard.coerceAtMost(1.4f)) * pace
    val chase = WICK * (0.66f + 0.27f * hard.coerceAtMost(1.15f)) * pace
    fun hunt(found: Float) = WICK * (0.66f + 0.13f * hard.coerceAtMost(1.2f) + 0.17f * found) * pace
    val sight = 5 + Math.round(hard.coerceAtMost(1.4f) * 5)
    /** How often a wandering orc happens to turn towards Wick. */
    val nose = 0.12f + 0.4f * hard.coerceAtMost(1.2f)
}

const val WICK = 4.5f
const val HELP_MOST = 0.35f
const val STEP_CLEAR = 4; const val STEP_CHEST = 1; const val WARDEN_AT = 95; const val OPENS_AT = 75

/** How hard a world is when [percent] of it is done. Every world starts easier than the last one ended. */
fun hardness(world: Int, percent: Int) = world * 0.092f + percent / 100f * 0.36f

/** The next maze of a world that is [percent] done, with [cleared] mazes behind it. After [losses] in a row it's a little kinder. */
fun levelFor(world: World, percent: Int, cleared: Int, losses: Int = 0): Level {
    val twist = when {
        percent in WARDEN_AT..99 -> Twist.WARDEN
        percent >= 100 && cleared % 5 == 0 -> Twist.WARDEN
        cleared % 4 != 3 -> Twist.NONE
        else -> listOf(Twist.TREASURE, if (world.dark) Twist.CROWD else Twist.NIGHT, Twist.CROWD)[(cleared / 4 + world.ordinal) % 3]
    }
    val swaps = losses / NEW_MAZE_AFTER
    return Level(world, twist, seedOf(world.ordinal, cleared + swaps * 1000), (hardness(world.ordinal, percent.coerceAtMost(100)) - swaps.coerceAtMost(4) * 0.07f).coerceAtLeast(0f), helpAfter(losses))
}

/** The Everwild: any world the player has opened, harder by the maze. */
fun wildLevel(seed: Long, deep: Int, open: Int): Level {
    val mix = seedOf((seed and 0xffff).toInt(), deep)
    val world = World.entries[((mix ushr 9) % open).toInt()]
    val twist = when { deep % 7 == 6 -> Twist.WARDEN; deep % 4 == 3 -> if ((mix and 1) == 0L || world.dark) Twist.CROWD else Twist.NIGHT; deep % 5 == 2 -> Twist.TREASURE; else -> Twist.NONE }
    return Level(world, twist, mix, 0.16f + deep * 0.05f, deep = deep)
}

/** After three losses on one maze Wick starts it with an extra heart too, and after six with another. */
fun heartsAfter(losses: Int) = HEARTS + (losses / 3).coerceAtMost(2)

/** A maze lost this many times is swapped for a new and slightly smaller one. */
const val NEW_MAZE_AFTER = 5

fun helpAfter(losses: Int) = ((losses - 1) * 0.05f).coerceIn(0f, HELP_MOST)

/** Spreads neighbouring numbers far apart, and is never negative. */
fun seedOf(a: Int, b: Int): Long {
    var x = a * 7_919L + b * 104_729L + 77_003L
    x = (x xor (x ushr 30)) * -0x40a7b892e31b1a47L; x = (x xor (x ushr 27)) * -0x6b2fb644ecceee15L
    return (x xor (x ushr 31)) and Long.MAX_VALUE
}
