package io.github.realmrlogan.sandyclaws.play

// Everything in a level is in metres: x runs right, y runs up from the sand. The slingshot stands near x = 2.8.

enum class Material { SAND, WOOD, GLASS, STONE }

/** Building shapes. Sizes match the drawn sprites. */
enum class Shape(val w: Double, val h: Double) {
    BLOCK(1.1, 0.96),
    PILLAR(0.4, 1.3),
    SLAB(2.4, 0.34),
    TURRET(1.1, 0.8),
    SIGN(1.2, 0.8),
}

/** Things to throw. Each but the cockle has a power, used by tapping while it flies. */
enum class Ammo { COCKLE, SCALLOP, BALLOON, WHELK, COCONUT, CONCH }

/** [bumps] is how many knocks it takes to send one off to the sea. A hermit sits in its shell through any knock: it only leaves when it falls. */
enum class Crab(val bumps: Int) { PLAIN(1), BUCKET(2), KING(2), HERMIT(1) }

/** What a thing on the beach is. */
sealed interface Kind {
    val w: Double
    val h: Double
}

data class Block(val material: Material, val shape: Shape) : Kind {
    override val w get() = shape.w
    override val h get() = shape.h
}

data class Critter(val crab: Crab) : Kind {
    override val w get() = CRAB_W
    override val h get() = CRAB_H
}

/** A beach ball: never breaks, and bounces what hits it. */
data object Ball : Kind {
    override val w get() = 1.0
    override val h get() = 1.0
}

/** The golden starfish: optional, one per level. */
data object Star : Kind {
    override val w get() = 0.6
    override val h get() = 0.6
}

data class Shell(val ammo: Ammo, val small: Boolean = false) : Kind {
    override val w get() = 2 * radius
    override val h get() = 2 * radius
    val radius get() = if (small) SMALL_SHELL_R else SHELL_R
}

/** Where something starts: [x] is its centre, [y] its underside. */
class Spot(val kind: Kind, val x: Double, val y: Double) {
    val isSign get() = (kind as? Block)?.shape == Shape.SIGN
}

/**
 * [wind] pushes flying shells, in m/s²: away from the slingshot, or back towards it if negative.
 * [tide] is how far the sea comes in after every throw, in metres; it soaks the sand it reaches.
 */
class Level(val throws: List<Ammo>, val spots: List<Spot>, val wind: Double = 0.0, val tide: Double = 0.0) {
    val crabs get() = spots.count { it.kind is Critter }
}

class LevelFormatException(line: Int, why: String) : Exception("line $line: $why")

/**
 * Reads the levels of one beach. Each starts with a `level` line; then one thing per line, bottom to top:
 *
 *     level
 *     throws cockle scallop
 *     sand pillar 10.2
 *     sand pillar 11.8
 *     crab 11
 *     wood slab 11
 *
 * The number is the thing's centre. It rests on whatever is already listed below it; `@1.3` sets its height instead.
 * A `sign` hangs from a post, so it needs a height. `wind -2` and `tide 0.4` go beside `throws`; see [Level].
 * `#` starts a comment.
 */
fun parseLevels(text: String): List<Level> {
    val levels = mutableListOf<Level>()
    var throws: List<Ammo>? = null
    var spots = mutableListOf<Spot>()
    var wind = 0.0
    var tide = 0.0
    var started = 0 // line of the open level's header

    fun finish() {
        if (started == 0) return
        val t = throws ?: throw LevelFormatException(started, "level has no throws")
        val level = Level(t, spots, wind, tide)
        if (level.crabs == 0) throw LevelFormatException(started, "level has no crabs")
        if (spots.count { it.kind == Star } != 1) throw LevelFormatException(started, "level needs exactly one star")
        levels += level
        throws = null; spots = mutableListOf(); wind = 0.0; tide = 0.0
    }

    text.lines().forEachIndexed { i, raw ->
        val n = i + 1
        val words = raw.substringBefore('#').trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
        if (words.isEmpty()) return@forEachIndexed
        fun bad(why: String): Nothing = throw LevelFormatException(n, why)
        fun <T : Enum<T>> pick(all: List<T>, word: String) = all.firstOrNull { it.name.equals(word, ignoreCase = true) } ?: bad("unknown word '$word'")

        if (words[0] == "level") { finish(); started = n; return@forEachIndexed }
        if (started == 0) bad("starts before the first level")
        if (words[0] == "throws") {
            if (words.size < 2) bad("no throws listed")
            throws = words.drop(1).map { pick(Ammo.entries, it) }
            return@forEachIndexed
        }
        fun amount(range: ClosedRange<Double>) =
            words.getOrNull(1)?.toDoubleOrNull()?.takeIf { it in range && words.size == 2 } ?: bad("${words[0]} takes a number from ${range.start} to ${range.endInclusive}")
        if (words[0] == "wind") { wind = amount(-WIND_MAX..WIND_MAX); return@forEachIndexed }
        if (words[0] == "tide") { tide = amount(0.0..TIDE_MAX); return@forEachIndexed }
        var rest = words.drop(1)
        val kind: Kind = when (words[0]) {
            "crab" -> Critter(Crab.PLAIN)
            "bucket" -> Critter(Crab.BUCKET)
            "king" -> Critter(Crab.KING)
            "hermit" -> Critter(Crab.HERMIT)
            "star" -> Star
            "ball" -> Ball
            "sign" -> Block(Material.WOOD, Shape.SIGN)
            else -> {
                val material = pick(Material.entries, words[0])
                val shape = pick(Shape.entries, rest.firstOrNull() ?: bad("no shape"))
                if (shape == Shape.TURRET && material != Material.SAND) bad("only sand comes in turrets")
                if (shape == Shape.SIGN) bad("a sign is just 'sign'")
                rest = rest.drop(1)
                Block(material, shape)
            }
        }
        val x = rest.getOrNull(0)?.toDoubleOrNull() ?: bad("no position")
        val y = when {
            rest.size == 1 -> restingHeight(spots, kind, x)
            rest.size == 2 && rest[1].startsWith("@") -> rest[1].drop(1).toDoubleOrNull() ?: bad("bad height '${rest[1]}'")
            else -> bad("too many words")
        }
        if (kind == Critter(Crab.HERMIT) && y <= CRAB_H) bad("a hermit crab has to sit high enough to fall")
        if (kind is Block && kind.shape == Shape.SIGN && (rest.size == 1 || y + kind.h >= SIGN_POST_H)) bad("a sign needs a height under its post")
        spots += Spot(kind, x, y)
    }
    finish()
    return levels
}

const val WIND_MAX = 4.0
const val TIDE_MAX = 0.8
const val SIGN_POST_H = 3.6 // the arm a sign hangs from

/** The top of the highest block under something [kind]-wide at [x], or the sand. */
private fun restingHeight(spots: List<Spot>, kind: Kind, x: Double) =
    spots.filter { it.kind is Block && !it.isSign && kotlin.math.abs(it.x - x) < (it.kind.w + kind.w) / 2 - 0.01 }
        .maxOfOrNull { it.y + it.kind.h } ?: 0.0
