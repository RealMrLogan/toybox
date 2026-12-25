package io.github.realmrlogan.pinchpot.play

import io.github.realmrlogan.pinchpot.play.FoeKind.*

const val PER_PLACE = 8

/** Where the table is laid. [twist] is told the first time. */
enum class Place(val title: String, val twist: String) {
    GARDEN("Thumbprint Garden", "Keep the Crumbles out of the pot!"),
    ROCKPOOLS("Rockpools", "When the tide is in, wet clay can't work and the Crumbles surf."),
    KILN("The Kiln", "Clay on a hot tile works faster. The heat moves about."),
    ATTIC("Midnight Attic", "Yellow clay and Lanterns light up the dark."),
    WHEEL("The Potter's Wheel", "The wheel turns, and takes your clay with it."),
}

enum class BossKind(val title: String, val hp: Float) {
    CRUST("Old Crust", 330f), BARNACLE("Barnacle Bob", 480f), CINDER("Cinder", 720f), HUSH("Hushwing", 900f), GREAT("The Great Crumble", 980f)
}

/** One level: which Crumbles come, in how many waves, and what each wave may spend on them, from the first to the last. */
class Level(val index: Int, val place: Place, val foes: List<FoeKind>, val waves: Int, val from: Float, val to: Float, val start: Int, val clays: Int, val tip: Kind? = null, val fresh: FoeKind? = null, val boss: BossKind? = null) {
    val number = index % PER_PLACE + 1
    val title get() = if (index < 0) "The Long Table" else "${place.title} $number"
    /** Every third wave or so is a big one, and so is the last. */
    fun big(wave: Int) = if (index < 0) wave % 5 == 4 else wave == waves - 1 || wave > 2 && wave % 5 == 4
    /** What wave number [wave] may spend. */
    fun budget(wave: Int): Float {
        val k = if (index < 0) wave / 15f else wave / (waves - 1f)
        return (from + (to - from) * (if (index < 0) k * 0.7f + k * k * 0.5f else k * k * 0.6f + k * 0.4f)) * if (big(wave)) 1.7f else 1f
    }
    /** How many pieces may be lost and still earn the third star. */
    val mayLose get() = if (boss != null) 10 else 3

    companion object {
        /** The number of levels in a place, and their order, are how progress is saved. */
        val ALL: List<Level> = buildList {
            fun add(place: Place, waves: Int, from: Float, to: Float, foes: List<FoeKind>, start: Int = 6, clays: Int = 4, tip: Kind? = null, fresh: FoeKind? = null, boss: BossKind? = null) =
                add(Level(size, place, foes, waves, from, to, start, clays, tip, fresh, boss))
            // Thumbprint Garden: one new thing at a time.
            add(Place.GARDEN, 6, 1f, 3f, listOf(CRUMB), clays = 2, tip = Kind.DOLLOP, fresh = CRUMB)
            add(Place.GARDEN, 8, 1f, 5f, listOf(CRUMB), clays = 3, tip = Kind.SLAB)
            add(Place.GARDEN, 9, 1f, 7f, listOf(CRUMB, THIMBLE), clays = 3, tip = Kind.TRIPLET, fresh = THIMBLE)
            add(Place.GARDEN, 10, 1f, 10f, listOf(CRUMB, THIMBLE), clays = 3, tip = Kind.HONEYPOT)
            add(Place.GARDEN, 11, 1.5f, 13f, listOf(CRUMB, THIMBLE, SCUTTLE), clays = 3, tip = Kind.POPPER, fresh = SCUTTLE)
            add(Place.GARDEN, 12, 1.5f, 16f, listOf(CRUMB, THIMBLE, SCUTTLE), clays = 3, tip = Kind.THUMPER)
            add(Place.GARDEN, 13, 2f, 18f, listOf(CRUMB, THIMBLE, SCUTTLE), clays = 3, tip = Kind.GLOOP)
            add(Place.GARDEN, 7, 2f, 11f, listOf(CRUMB, THIMBLE, SCUTTLE), start = 10, clays = 3, tip = Kind.CASTLE, boss = BossKind.CRUST)
            // Rockpools
            add(Place.ROCKPOOLS, 11, 1.5f, 13f, listOf(CRUMB, SCUTTLE, BUTTON), clays = 3, fresh = BUTTON)
            add(Place.ROCKPOOLS, 12, 1.5f, 14.5f, listOf(CRUMB, THIMBLE, BUTTON), tip = Kind.MARBLE)
            add(Place.ROCKPOOLS, 12, 1.5f, 16f, listOf(CRUMB, THIMBLE, SCUTTLE, BUTTON), tip = Kind.PUFF)
            add(Place.ROCKPOOLS, 13, 2f, 15.5f, listOf(CRUMB, SPRING, THIMBLE), fresh = SPRING)
            add(Place.ROCKPOOLS, 13, 2f, 19f, listOf(CRUMB, SPRING, BUTTON, SCUTTLE), tip = Kind.CUDDLE)
            add(Place.ROCKPOOLS, 14, 2f, 21f, listOf(CRUMB, THIMBLE, BUTTON, SPRING), tip = Kind.BOULDER)
            add(Place.ROCKPOOLS, 15, 2f, 23f, listOf(CRUMB, THIMBLE, SCUTTLE, BUTTON, SPRING), tip = Kind.LANTERN)
            add(Place.ROCKPOOLS, 8, 2f, 15f, listOf(CRUMB, THIMBLE, BUTTON, SPRING), start = 12, boss = BossKind.BARNACLE)
            // The Kiln
            add(Place.KILN, 12, 2f, 21f, listOf(CRUMB, THIMBLE, BRICK), fresh = BRICK)
            add(Place.KILN, 13, 2f, 23f, listOf(CRUMB, SCUTTLE, BUTTON, BRICK))
            add(Place.KILN, 13, 2f, 24f, listOf(CRUMB, THIMBLE, SPRING, BRICK))
            add(Place.KILN, 14, 2f, 22f, listOf(CRUMB, TWOLUMP, THIMBLE, SCUTTLE), fresh = TWOLUMP)
            add(Place.KILN, 14, 2f, 28f, listOf(CRUMB, TWOLUMP, BUTTON, BRICK))
            add(Place.KILN, 15, 2f, 31f, listOf(CRUMB, SPRING, TWOLUMP, BRICK, SCUTTLE))
            add(Place.KILN, 16, 2f, 34f, listOf(CRUMB, THIMBLE, SCUTTLE, BUTTON, SPRING, BRICK, TWOLUMP))
            add(Place.KILN, 9, 2f, 22f, listOf(CRUMB, THIMBLE, BRICK, TWOLUMP), start = 12, boss = BossKind.CINDER)
            // Midnight Attic: fewer lumps fall in the dark.
            add(Place.ATTIC, 13, 1.5f, 22f, listOf(CRUMB, FLUTTER, THIMBLE), fresh = FLUTTER)
            add(Place.ATTIC, 13, 1.5f, 25f, listOf(CRUMB, FLUTTER, BUTTON, SCUTTLE))
            add(Place.ATTIC, 14, 2f, 27f, listOf(CRUMB, FLUTTER, SPRING, BRICK))
            add(Place.ATTIC, 14, 2f, 21f, listOf(CRUMB, DRUMMER, THIMBLE, SCUTTLE), fresh = DRUMMER)
            add(Place.ATTIC, 15, 2f, 31f, listOf(CRUMB, DRUMMER, FLUTTER, BUTTON))
            add(Place.ATTIC, 15, 2f, 34f, listOf(CRUMB, DRUMMER, TWOLUMP, BRICK, SPRING))
            add(Place.ATTIC, 16, 2f, 37f, listOf(CRUMB, THIMBLE, FLUTTER, DRUMMER, BUTTON, BRICK, SCUTTLE))
            add(Place.ATTIC, 9, 2f, 25f, listOf(CRUMB, FLUTTER, DRUMMER, THIMBLE), start = 12, boss = BossKind.HUSH)
            // The Potter's Wheel
            add(Place.WHEEL, 14, 2f, 30f, listOf(CRUMB, THIMBLE, SPRING, BUTTON))
            add(Place.WHEEL, 14, 2f, 32f, listOf(CRUMB, TWOLUMP, SCUTTLE, FLUTTER))
            add(Place.WHEEL, 15, 2f, 34f, listOf(CRUMB, BRICK, DRUMMER, BUTTON))
            add(Place.WHEEL, 15, 2f, 34f, listOf(SCUTTLE, SPRING, FLUTTER, DRUMMER))
            add(Place.WHEEL, 16, 2.5f, 38f, listOf(CRUMB, THIMBLE, TWOLUMP, BRICK, BUTTON))
            add(Place.WHEEL, 17, 2.5f, 41f, listOf(CRUMB, SPRING, FLUTTER, DRUMMER, TWOLUMP, BRICK))
            add(Place.WHEEL, 18, 2.5f, 46f, FoeKind.ALL.toList())
            add(Place.WHEEL, 10, 3f, 26f, FoeKind.ALL.toList(), start = 14, boss = BossKind.GREAT)
        }
        /** Never ends: how many waves can you stand? */
        val LONG = Level(-1, Place.GARDEN, FoeKind.ALL.toList(), Int.MAX_VALUE, 1.5f, 20f, 8, 4)
    }
}
