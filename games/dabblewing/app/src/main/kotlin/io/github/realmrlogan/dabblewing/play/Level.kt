package io.github.realmrlogan.dabblewing.play

/** A picture that the hills belong to. Saved by its place in the list, so only add at the end. */
enum class Place(val title: String) { POPPIES("Poppy Downs"), LAKES("Lily Lakes"), WOOD("Toadstool Wood"), MILLS("Windmill Coast"), SNOW("Frosty Fells"), CANYON("Ember Canyon") }

const val PER_PLACE = 9

/** What can be in the way, or a help. */
enum class Cut { BLOTS, PUFFS, PUDDLES, ZAPS, PONDS, SHROOMS, DRAFTS, SNOW, GAPS, KITES, BEAMS }

/** One run of hills. The same level always has the same hills. A [calm] one is behind the first screen: no rain, no Smudges and no end. */
class Level(val place: Place, val index: Int, val moon: Boolean = false, val endless: Boolean = false, val calm: Boolean = false) {
    /** Its place among the nine of its picture. */
    val step = index % PER_PLACE
    val boss: BossKind? = if (!endless && !calm && step == PER_PLACE - 1) BossKind.entries[place.ordinal] else null
    /** From 0 for the first level to 1 for the last, and on to 1.36 by moonlight. */
    val hard = if (endless) 0.45f else index / 53f + if (moon) 0.36f else 0f
    val cuts: Set<Cut> = if (endless) Cut.entries.toSet() - Cut.SNOW else buildSet {
        addAll(OWN[place.ordinal]); for (k in 0..step) addAll(ADDS[place.ordinal][k])
        if (calm) removeAll(setOf(Cut.BLOTS, Cut.PUFFS, Cut.PUDDLES, Cut.ZAPS, Cut.GAPS))
        if (moon && !calm) { add(Cut.BLOTS); if (step > 1) add(Cut.PUFFS); if (step > 3) add(Cut.ZAPS) }
        if (boss != null) removeAll(setOf(Cut.KITES, Cut.BEAMS, Cut.BLOTS, Cut.PUFFS, Cut.ZAPS, Cut.PUDDLES)) // it brings its own trouble
    }
    /** How far it is home. */
    val long = if (endless || calm || boss != null) 1e9f else 820f + 60f * step + 45f * place.ordinal + if (moon) 120f else 0f
    /** How fast the rain comes, and the furthest it ever falls behind. */
    val rain = when { endless -> 10f; index == 0 && !moon -> 6.5f; else -> 7.4f + 3.6f * hard + 0.09f * step }
    val lead = if (endless) 110f else 135f - 50f * hard
    /** This much of the hills has to be painted for a star. */
    val paint = PAINT[place.ordinal]
    val title = if (endless) "The Long Way" else "Hill ${index + 1}"

    companion object {
        /** Some places lift Dab off the ground more than others. */
        private val PAINT = intArrayOf(70, 75, 65, 50, 70, 62)
        private val OWN = listOf(emptySet(), setOf(Cut.PONDS), setOf(Cut.SHROOMS), setOf(Cut.DRAFTS), setOf(Cut.SNOW), setOf(Cut.GAPS))
        /** What each step of a picture adds to the one before. */
        private val ADDS: List<List<Set<Cut>>> = listOf(
            listOf(emptySet(), emptySet(), setOf(Cut.BLOTS), emptySet(), setOf(Cut.KITES), setOf(Cut.BEAMS), setOf(Cut.PUFFS), emptySet(), emptySet()),
            listOf(emptySet(), setOf(Cut.BLOTS), setOf(Cut.PUDDLES), setOf(Cut.KITES), emptySet(), setOf(Cut.PUFFS), setOf(Cut.BEAMS), emptySet(), emptySet()),
            listOf(emptySet(), setOf(Cut.PUFFS), setOf(Cut.BLOTS), setOf(Cut.BEAMS), setOf(Cut.PUDDLES), emptySet(), setOf(Cut.PONDS), setOf(Cut.KITES), emptySet()),
            listOf(emptySet(), setOf(Cut.PUFFS), setOf(Cut.ZAPS), setOf(Cut.KITES), setOf(Cut.BLOTS), setOf(Cut.BEAMS), setOf(Cut.PONDS), setOf(Cut.PUDDLES), emptySet()),
            listOf(emptySet(), setOf(Cut.BLOTS), setOf(Cut.PUDDLES), setOf(Cut.KITES), setOf(Cut.ZAPS), setOf(Cut.BEAMS), setOf(Cut.PUFFS), setOf(Cut.PONDS), emptySet()),
            listOf(emptySet(), setOf(Cut.PUFFS), setOf(Cut.ZAPS), setOf(Cut.KITES), setOf(Cut.BLOTS), setOf(Cut.SHROOMS), setOf(Cut.BEAMS), setOf(Cut.DRAFTS, Cut.PUDDLES), emptySet()),
        )
        val ALL = List(Place.entries.size * PER_PLACE) { Level(Place.entries[it / PER_PLACE], it) }
        /** The same six pictures by moonlight, on other and steeper hills. */
        val MOON = List(ALL.size) { Level(Place.entries[it / PER_PLACE], it, moon = true) }
        val ENDLESS = Level(Place.POPPIES, -1, endless = true)
    }
}
