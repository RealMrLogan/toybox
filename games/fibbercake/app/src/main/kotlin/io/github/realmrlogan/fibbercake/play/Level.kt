package io.github.realmrlogan.fibbercake.play

/** What a cake pretends to be. Its name is in the file with the outlines, so only add at the end. */
enum class Cake(val title: String) {
    BURGER("Burger"), MELON("Melon"), TEAPOT("Teapot"), PINEAPPLE("Pineapple"), LOLLY("Lolly"), TOASTER("Toaster"),
    DUCK("Rubber duck"), ROBOT("Robot"), CAR("Car"), TEDDY("Teddy"), DINO("Dinosaur"), SNEAKER("Sneaker"),
    CACTUS("Cactus"), MUSHROOM("Toadstool"), WATERINGCAN("Watering can"), SNAIL("Snail"), SUNFLOWER("Sunflower"), BOOT("Welly"),
    FISH("Fish"), WHALE("Whale"), ANCHOR("Anchor"), CRAB("Crab"), BOAT("Boat"), OCTOPUS("Octopus"),
    GUITAR("Guitar"), CLOCK("Alarm clock"), CAMERA("Camera"), TELEPHONE("Telephone"), CROWN("Crown"), KEY("Old key"),
    MOON("Moon"), UFO("Flying saucer"), ROCKET("Rocket"), PLANET("Planet"), OWL("Night owl"), SCOPE("Telescope");
    val file = name.lowercase()
}

const val PER_WORLD = 12

/** Six tables, each with six cakes and something new. */
enum class World(val title: String, val brings: String) {
    CAFE("Corner Café", "Draw a line to cut. Then give the guest the piece that fits its mouth."),
    TOYS("Toy Shelf", "Two guests, one cake! Think before you cut."),
    SHED("Potting Shed", "Gobstoppers! A knife can't go through those."),
    BEACH("Beach Hut", "Clams are shy. Remember their mouths, or tap for another look."),
    ATTIC("Clockwork Attic", "The cake turns. Wait for the right moment."),
    CAMP("Moonlight Camp", "The whole gang is hungry tonight!");
    val cakes get() = Cake.entries.subList(ordinal * 6, ordinal * 6 + 6)
    val levels get() = Level.ALL.subList(ordinal * PER_WORLD, (ordinal + 1) * PER_WORLD)
}

class Spot(val x: Float, val y: Float, val turn: Float = 0f)
/** A stroke that a cake was made for. */
class Stroke(val line: Line) { var made = false }

/**
 * One cake and who wants to eat it. A hole is the shape of the piece that lies at a [targets] point once [cuts] have been made, turned.
 * With no targets it's a round of Spot the Fibber: which of these things is the cake?
 */
class Level(
    val index: Int, val cake: Cake, val cuts: List<Stroke>, val targets: List<Spot>, val pebbles: List<Spot> = emptyList(),
    /** Degrees a second. */ val spin: Float = 0f, val shy: Boolean = false, val big: Boolean = false,
) {
    val world get() = World.entries[(index / PER_WORLD).coerceIn(0, World.entries.size - 1)]
    val inWorld get() = index % PER_WORLD
    val isSpot get() = targets.isEmpty()
    val next get() = ALL.getOrNull(index + 1)

    fun holes(outline: Shape): List<Shape> {
        var all = listOf(outline)
        for (c in cuts) all = all.flatMap { val (a, b) = it.split(c.line); a + b }
        return targets.map { t -> all.first { it.has(t.x, t.y) }.turned(t.turn, SIDE / 2, SIDE / 2).let { s -> Shape(s.x, s.y) } }
    }

    /** The same level, with nothing cut yet. */
    fun fresh() = Level(index, cake, cuts.map { Stroke(it.line) }, targets, pebbles, spin, shy, big)

    override fun toString() = buildString {
        fun n(f: Float) = f.toInt()
        append(cake.name)
        if (cuts.isNotEmpty()) append(" cuts=" + cuts.joinToString(";") { it.line.run { "${n(x0)},${n(y0)},${n(x1)},${n(y1)}" } })
        if (targets.isNotEmpty()) append(" for=" + targets.joinToString(";") { "${n(it.x)},${n(it.y)},${n(it.turn)}" })
        if (pebbles.isNotEmpty()) append(" pebbles=" + pebbles.joinToString(";") { "${n(it.x)},${n(it.y)}" })
        if (spin != 0f) append(" spin=${n(spin)}"); if (shy) append(" shy"); if (big) append(" big")
    }

    companion object {
        val ALL: List<Level> by lazy { LEVELS.trim().lines().mapIndexed { i, s -> read(i, s) } }

        fun read(index: Int, s: String): Level {
            val words = s.trim().split(' '); val named = words.drop(1).filter { '=' in it }.associate { it.substringBefore('=') to it.substringAfter('=') }
            fun many(name: String) = named[name]?.split(';')?.map { q -> q.split(',').map(String::toFloat) } ?: emptyList()
            return Level(index, Cake.valueOf(words[0]), many("cuts").map { Stroke(Line(it[0], it[1], it[2], it[3])) }, many("for").map { Spot(it[0], it[1], it[2]) }, many("pebbles").map { Spot(it[0], it[1]) }, named["spin"]?.toFloat() ?: 0f, "shy" in words, "big" in words)
        }
    }
}

/** The outlines of all cakes, from the file that tools/art/cakes.py writes: a name and its corners on each line. */
class Outlines(text: String) {
    private val all = text.trim().lines().associate { it.substringBefore(' ') to Shape.read(it.substringAfter(' ')) }
    operator fun get(c: Cake) = all.getValue(c.file)
}
