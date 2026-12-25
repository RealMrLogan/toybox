package io.github.realmrlogan.snackhorizon.play

/**
 * The places the black hole outgrows, smallest first. [streets]: things keep off a road grid, and
 * traffic uses it. [turns]: the whole stage circles its middle, like a solar system.
 */
enum class Stage(val title: String, val streets: Boolean, val trafficSpeed: Float = 0f, val turns: Boolean = false) {
    TOWN("Town", true, trafficSpeed = 2.6f),
    CITY("City", true, trafficSpeed = 4.8f),
    WORLD("World", false),
    SOLAR("Solar system", false, turns = true),
    GALAXY("Galaxy", false);

    val next get() = entries.getOrNull(ordinal + 1)
    val kinds get() = KINDS.filter { it.stage == this }
}

/** How a thing gets about: along the pavement, along the road, by running from holes that could swallow it, or not at all. */
enum class Moves { NO, WALKS, DRIVES, FLEES }

/**
 * One sort of thing to swallow; [id] is also its model's file name. [size] is the first hole size (1..6) it fits,
 * [radius] its footprint, and [count] how many a stage has.
 */
class Kind(val stage: Stage, val id: String, val size: Int, val radius: Float, val height: Float, val count: Int, val moves: Moves = Moves.NO) {
    val mass = MASS[size - 1]

    /** Sends out waves that push away holes too small to swallow it. */
    val pushes get() = id == "quasar"
}

/** Mass of one thing, by size. */
private val MASS = intArrayOf(1, 3, 7, 16, 34, 70)

val KINDS: List<Kind> = listOf(
    Kind(Stage.TOWN, "cone", 1, 0.36f, 0.7f, 60),
    Kind(Stage.TOWN, "person", 1, 0.52f, 1.4f, 90, Moves.WALKS),
    Kind(Stage.TOWN, "dog", 1, 0.48f, 0.6f, 40, Moves.FLEES),
    Kind(Stage.TOWN, "mailbox", 1, 0.42f, 1.3f, 50),
    Kind(Stage.TOWN, "bush", 2, 1.00f, 1.3f, 32),
    Kind(Stage.TOWN, "bench", 2, 1.10f, 1.2f, 32),
    Kind(Stage.TOWN, "tree", 2, 1.20f, 3.1f, 32),
    Kind(Stage.TOWN, "pine", 2, 1.05f, 3.1f, 32),
    Kind(Stage.TOWN, "car", 3, 1.75f, 1.4f, 34, Moves.DRIVES),
    Kind(Stage.TOWN, "tractor", 3, 1.85f, 2.4f, 22),
    Kind(Stage.TOWN, "shed", 3, 1.80f, 2.8f, 22),
    Kind(Stage.TOWN, "house", 4, 2.60f, 3.9f, 17),
    Kind(Stage.TOWN, "cottage", 4, 2.50f, 3.8f, 17),
    Kind(Stage.TOWN, "barn", 5, 3.60f, 5.0f, 8),
    Kind(Stage.TOWN, "windmill", 5, 3.50f, 7.6f, 8),
    Kind(Stage.TOWN, "church", 6, 4.80f, 11.1f, 4),
    Kind(Stage.TOWN, "water-tower", 6, 4.40f, 14.1f, 4),
    Kind(Stage.CITY, "hydrant", 1, 0.50f, 1.4f, 130),
    Kind(Stage.CITY, "traffic-light", 1, 0.60f, 2.1f, 110),
    Kind(Stage.CITY, "bus-stop", 2, 1.15f, 1.7f, 80),
    Kind(Stage.CITY, "taxi", 2, 1.30f, 1.2f, 50, Moves.DRIVES),
    Kind(Stage.CITY, "bus", 3, 1.90f, 1.6f, 25, Moves.DRIVES),
    Kind(Stage.CITY, "fire-engine", 3, 1.90f, 1.5f, 25, Moves.DRIVES),
    Kind(Stage.CITY, "shop", 4, 2.60f, 4.2f, 17),
    Kind(Stage.CITY, "apartments", 4, 2.70f, 7.0f, 17),
    Kind(Stage.CITY, "crane", 5, 3.70f, 10.5f, 8),
    Kind(Stage.CITY, "office", 5, 3.50f, 10.1f, 8),
    Kind(Stage.CITY, "stadium", 6, 4.90f, 3.8f, 4),
    Kind(Stage.CITY, "skyscraper", 6, 4.80f, 14.4f, 4),
    Kind(Stage.WORLD, "sailboat", 1, 0.65f, 1.4f, 120),
    Kind(Stage.WORLD, "whale", 1, 0.85f, 1.0f, 120, Moves.FLEES),
    Kind(Stage.WORLD, "forest", 2, 1.20f, 1.4f, 65),
    Kind(Stage.WORLD, "iceberg", 2, 1.30f, 1.2f, 65),
    Kind(Stage.WORLD, "village", 3, 1.90f, 0.9f, 33),
    Kind(Stage.WORLD, "volcano", 3, 1.90f, 3.6f, 33),
    Kind(Stage.WORLD, "mountain", 4, 2.60f, 2.9f, 17),
    Kind(Stage.WORLD, "island", 4, 2.70f, 1.3f, 17),
    Kind(Stage.WORLD, "metropolis", 5, 3.70f, 3.3f, 8),
    Kind(Stage.WORLD, "desert", 5, 3.70f, 1.7f, 8),
    Kind(Stage.WORLD, "polar-cap", 6, 4.80f, 2.4f, 4),
    Kind(Stage.WORLD, "continent", 6, 4.90f, 1.6f, 4),
    Kind(Stage.SOLAR, "satellite", 1, 0.75f, 0.5f, 120),
    Kind(Stage.SOLAR, "rocket", 1, 0.80f, 1.7f, 120),
    Kind(Stage.SOLAR, "asteroid", 2, 1.10f, 1.4f, 65),
    Kind(Stage.SOLAR, "comet", 2, 1.30f, 0.8f, 65),
    Kind(Stage.SOLAR, "space-station", 3, 1.90f, 1.8f, 33),
    Kind(Stage.SOLAR, "moon", 3, 1.70f, 3.4f, 33),
    Kind(Stage.SOLAR, "red-planet", 4, 2.30f, 4.5f, 11),
    Kind(Stage.SOLAR, "ice-planet", 4, 2.50f, 4.8f, 11),
    Kind(Stage.SOLAR, "home-planet", 4, 2.70f, 4.0f, 11),
    Kind(Stage.SOLAR, "ringed-planet", 5, 3.70f, 3.4f, 8),
    Kind(Stage.SOLAR, "gas-giant", 5, 3.40f, 6.7f, 8),
    Kind(Stage.SOLAR, "twin-suns", 6, 4.80f, 5.5f, 4),
    Kind(Stage.SOLAR, "sun", 6, 4.90f, 8.9f, 4),
    Kind(Stage.GALAXY, "red-dwarf", 1, 0.60f, 0.9f, 120),
    Kind(Stage.GALAXY, "blue-star", 1, 0.85f, 1.1f, 120),
    Kind(Stage.GALAXY, "pulsar", 2, 1.20f, 3.6f, 65),
    Kind(Stage.GALAXY, "planet-family", 2, 1.30f, 0.5f, 65),
    Kind(Stage.GALAXY, "star-cluster", 3, 1.80f, 2.1f, 33),
    Kind(Stage.GALAXY, "nebula", 3, 1.90f, 2.2f, 33),
    Kind(Stage.GALAXY, "dwarf-galaxy", 4, 2.50f, 0.6f, 17),
    Kind(Stage.GALAXY, "ring-galaxy", 4, 2.70f, 0.9f, 17),
    Kind(Stage.GALAXY, "spiral-galaxy", 5, 3.60f, 0.9f, 8),
    Kind(Stage.GALAXY, "quasar", 5, 3.70f, 9.3f, 8),
    Kind(Stage.GALAXY, "galaxy-crash", 6, 4.70f, 2.4f, 4),
    Kind(Stage.GALAXY, "universe", 6, 4.90f, 10.8f, 4),
)
