package io.github.realmrlogan.hopstitch.play

/** What a row is made of, and so what it does. */
enum class Ground { GRASS, ROAD, STREAM, ZIP, NEEDLES, CUSHION, LOOSE, NEST, HOME }

/**
 * The five blankets. Each brings in [brings] and opens once [needs] Knits are home. [small] and [big] are how many squares
 * long its cars are. Saved by place, so only add at the end.
 */
enum class Blanket(val title: String, val needs: Int, val brings: Ground, val small: Float, val big: Float) {
    MEADOW("Meadow", 0, Ground.STREAM, 1.5f, 2.5f),
    HARVEST("Harvest", 10, Ground.ZIP, 1.6f, 2.7f),
    SNOWDRIFT("Snowdrift", 24, Ground.NEEDLES, 1.6f, 1.9f),
    MOONLIGHT("Moonlight", 40, Ground.CUSHION, 1.4f, 2.5f),
    CLOUDS("Clouds", 58, Ground.LOOSE, 1.6f, 2.6f),
}

const val STEPS = 6            // journeys on each blanket
const val KNITS = 3            // to bring home on each journey

/** One patch of the quilt. */
data class Journey(val blanket: Blanket, val step: Int) {
    val index get() = blanket.ordinal * STEPS + step
    val title get() = "${blanket.title} ${step + 1}"
    val next get() = ALL.getOrNull(index + 1)
    /** Picks the layout. */
    val seed get() = SEEDS[index]
    /** From 0 for the first journey to 1 for the last. */
    val hard get() = index / (ALL.size - 1f)

    companion object {
        /** Picked from hundreds of layouts for being fair and varied. A change in [Weaver] changes them all: pick again then. */
        private val SEEDS = intArrayOf(
            20, 1001, 2001, 3001, 4003, 5001,
            6001, 7004, 8002, 9001, 10001, 11001,
            12003, 13006, 14007, 15003, 16004, 17006,
            18002, 19002, 20001, 21003, 22008, 23009,
            24004, 25005, 26004, 27001, 28008, 29037,
        )

        val ALL = Blanket.entries.flatMap { b -> (0 until STEPS).map { Journey(b, it) } }
    }
}
