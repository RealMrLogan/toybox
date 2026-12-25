package io.github.realmrlogan.scamper.play

import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.random.Random

/** What to run past. The shape alone tells you what to do. */
enum class Kind { LOW, HIGH, TALL, BOULDER, PENGUIN }

/** What a lane is made of, tile by tile. */
enum class Floor { PATH, GAP, RAMP, WALL }

const val BOULDER_NEAR = 30f       // it starts to roll when the runner is this close
private const val BOULDER_PACE = 0.4f // metres it rolls for each one the runner covers
private const val BOULDER_CLEAR = 14f // so its lane has to be empty this far behind it

private const val SLIDES_FROM = 36f // a penguin changes lane while the runner is this far off
private const val SLIDES_TO = 19f   // and has settled by here, over a second before they meet

const val BOUNCE_BEFORE = 6f       // a bounce pad lies this far in front of what it throws the runner over
const val BOUNCE_H = 3.6f

/** [wide] ones cross all three lanes. [at] is where the runner meets it, in metres from the start. A penguin comes [from] another lane. */
class Obstacle(val kind: Kind, val lane: Int, val at: Float, val wide: Boolean = false, val from: Int = lane) {
    var smashed = false
    var hit = false

    /** Where it is now, with the runner at [runner]. Only boulders move, and they always meet the runner at [at]. */
    fun place(runner: Float) = if (kind == Kind.BOULDER) at + BOULDER_PACE * (at - runner).coerceAtMost(BOULDER_NEAR) else at

    /** How far a penguin has slid from [from] to [lane], from 0 to 1, with the runner at [runner]. */
    fun slid(runner: Float) = ((at - runner - SLIDES_FROM) / (SLIDES_TO - SLIDES_FROM)).coerceIn(0f, 1f).let { it * it * (3 - 2 * it) }

    /** Its middle, from the middle of the path. */
    fun x(runner: Float) = if (from == lane) laneX(lane) else laneX(from) + (laneX(lane) - laneX(from)) * slid(runner)
}

/** Throws up whoever runs onto it, high enough to clear anything. */
class Pad(val lane: Int, val at: Float) { var used = false }

/** [y] is its middle, in metres above the path. */
class Coin(val lane: Int, val at: Float, val y: Float) {
    var taken = false
    /** From 0 to 1 while a magnet pulls it in. */
    var pull = 0f
}

class Pickup(val power: Power, val lane: Int, val at: Float, val y: Float) { var taken = false }

/** One moment of choice: what is in each lane, and the lane the coins lead to. */
class Row(val at: Float, val cells: String, val guide: Int)

/** How a course goes: a [trail] to its flag, or, without one, a Wild Run through every zone. */
class Route(val trail: Trail?) {
    /** Metres to the flag. */
    val length: Float = trail?.let { t -> floor((44 + 4 * t.step) * (speed(0f) + 0.1f) / TILE) * TILE } ?: Float.POSITIVE_INFINITY

    fun zone(d: Float): Zone = trail?.zone ?: Zone.entries[(maxOf(0f, d) / WILD_ZONE).toInt() % Zone.entries.size]

    /** How far through its zone the player is, from 0 to 1. */
    private fun depth(d: Float) = trail?.let { (it.step + (d / LEARNT).coerceIn(0f, 1f)) / TRAILS_PER_ZONE } ?: (d / WILD_FULL).coerceIn(0f, 1f)

    fun speed(d: Float): Float =
        if (trail != null) mix(trail.zone.slow, trail.zone.fast, depth(d)) else mix(Zone.JUNGLE.slow, WILD_FAST, depth(d))

    /** The least time between two moves here. */
    fun gap(d: Float): Float =
        if (trail != null) trail.zone.minGap * mix(1.3f, 1.05f, depth(d)) else mix(Zone.JUNGLE.minGap, Zone.ISLES.minGap, depth(d))

    /** How involved the pieces may be, from 1 to 3. */
    fun tier(d: Float) = trail?.let { minOf(3, 1 + it.step) } ?: minOf(3, 1 + (d / 400f).toInt())

    companion object {
        const val WILD_ZONE = 320f
        private const val WILD_FULL = 3000f // metres until a Wild Run is at its fastest
        const val WILD_FAST = 16f
        private const val LEARNT = 500f
        private fun mix(a: Float, b: Float, t: Float) = a + (b - a) * t
    }
}

/**
 * A few rows that belong together, made by hand. Left to right, a lane holds: `.` nothing, `l` low, `h` high, `t` tall, `g` a gap,
 * `b` a boulder, `^` a ramp up, `#` the wall it leads to, `p` a penguin that slides in from an empty lane beside it, `s` a bounce pad
 * and something tall behind it. `LLL` and `HHH` are one wide obstacle.
 */
private class Piece(val tier: Int, vararg val rows: String) {
    val zone = when {
        rows.any { 's' in it } -> Zone.ISLES
        rows.any { 'p' in it } -> Zone.PEAKS
        rows.any { 'b' in it } -> Zone.CANYON
        rows.any { '^' in it } -> Zone.RUINS
        rows.any { 'g' in it } -> Zone.RIVER
        else -> Zone.JUNGLE
    }
}

private val PIECES = listOf(
    Piece(1, ".t."), Piece(1, "t.t"), Piece(1, "tt."), Piece(1, "LLL"), Piece(1, "HHH"), Piece(1, "tl."), Piece(1, "th."),
    Piece(2, "tlt"), Piece(2, "tht"), Piece(2, "tlh"), Piece(2, "ltt"), Piece(2, "htt"), Piece(2, "LLL", "HHH"), Piece(2, "tt.", ".tt"),
    Piece(1, "l.t"), Piece(1, "h.t"), Piece(1, "lth"), Piece(2, ".tt", "LLL"), Piece(2, "HHH", "t.t"), Piece(2, "lhl"), Piece(2, "hlh"),
    Piece(3, "t.t", "LLL", ".t."), Piece(3, "HHH", "LLL", "tht"), Piece(3, "tlt", "t.t", "htt"), Piece(3, "ltt", "tth"),

    Piece(1, ".g."), Piece(1, "g.g"), Piece(1, "ggg"), Piece(1, "gg."),
    Piece(2, "gtg"), Piece(2, "gg.", ".gg"), Piece(2, "ggl"), Piece(2, "ggg", "t.t"), Piece(2, "tgh"),
    Piece(3, "ggg", "HHH"), Piece(3, "ggg", "LLL", "ggg"), Piece(3, "g.g", "tgt", "HHH"), Piece(3, "tgt", "ggh"),

    Piece(1, "^..", "#t."), Piece(1, "^t.", "#..", "#.t"), Piece(1, ".^.", "l#h"),
    Piece(2, "^.t", "#ht", "#tl"), Piece(2, "^.^", "#l#", "#h#"), Piece(2, "t^t", ".#.", "h#l"),
    Piece(3, "^tt", "#lt", "#th", "#.t"), Piece(3, "^g.", "#tg", "#gt"), Piece(3, "g^g", "l#l", "h#h", ".#."),

    Piece(1, "b.."), Piece(1, ".b."), Piece(1, "b.b"),
    Piece(2, "bb."), Piece(2, "b.t"), Piece(2, "blb"), Piece(2, ".b.", "b.b"),
    Piece(3, "bgb"), Piece(3, "bhb", "LLL"), Piece(3, "bb.", ".bb"), Piece(3, "bt.", "ggg"),

    Piece(1, ".p."), Piece(1, "p.."), Piece(1, "p.t"),
    Piece(2, ".pl"), Piece(2, ".ph"), Piece(2, "p.g"), Piece(2, ".p.", "t.t"), Piece(2, "p.t", "LLL"),
    Piece(3, ".pt", "tp."), Piece(3, "p.t", "tlt"), Piece(3, "HHH", ".pg"), Piece(3, "p.b", "LLL"),

    Piece(1, "tst"), Piece(1, ".s."), Piece(1, "s.t"),
    Piece(2, "gsg"), Piece(2, "sts"), Piece(2, "tsg"), Piece(2, "tst", "HHH"), Piece(2, "stt"),
    Piece(3, "stt", "tts"), Piece(3, "gsg", "LLL"), Piece(3, "tst", "p.t"), Piece(3, "sgg", "ggs"),
)

/** Shows a zone's new idea alone, at the start of its first trail. */
private val LESSONS = mapOf(
    Zone.JUNGLE to listOf(".t.", "t.t", "LLL", "HHH", "LLL", "HHH"),
    Zone.RIVER to listOf("ggg", ".g.", "ggg"),
    Zone.RUINS to listOf("^..", "#..", "...", "..^", "..#"),
    Zone.CANYON to listOf(".b.", "b.b", ".b."),
    Zone.CAVES to listOf("t.t", "ggg"),
    Zone.PEAKS to listOf(".p.", "p..", ".p."),
    Zone.ISLES to listOf("tst", ".s.", "tst"),
)

/**
 * Everything on the way, laid out from [PIECES]. The same route and seed always give the same course.
 * A Wild Run has no end, so it is laid as the runner gets there: see [reach].
 */
class Course(val route: Route, seed: Int) {
    val obstacles = ArrayList<Obstacle>()
    val coins = ArrayList<Coin>()
    val pickups = ArrayList<Pickup>()
    val pads = ArrayList<Pad>()
    val rows = ArrayList<Row>()
    private val floors = Array(LANES) { ArrayList<Floor>() }

    private val random = Random(seed)
    private val waiting = ArrayDeque<String>()
    private val bag = ArrayList<Power>()
    private var piece: Piece? = null
    private var last = START_CLEAR
    private var walled = false        // whether the last row has a wall beside it
    private var guide = 1
    private var sincePickup = 0f      // seconds
    private var laid = 0f
    private var done = false
    private var zoneNow: Zone? = null

    init {
        val trail = route.trail
        if (trail == null || trail.step == 0) waiting += LESSONS.getValue(route.zone(0f))
        zoneNow = route.zone(0f)
        reach(if (trail != null) route.length else 200f)
    }

    /** Lays the course at least as far as [d]. */
    fun reach(d: Float) {
        while (laid < d && !done) layRow()
    }

    /** The floor under a place. Before the start and past the end it is plain path. */
    fun tile(lane: Int, d: Float): Floor = floors[lane].getOrElse(floor(d / TILE).toInt()) { Floor.PATH }

    /** How high the floor is there, or null over a gap. */
    fun height(lane: Int, d: Float): Float? = when (tile(lane, d)) {
        Floor.PATH -> 0f
        Floor.GAP -> null
        Floor.RAMP -> WALL_H * (d / TILE - floor(d / TILE))
        Floor.WALL -> WALL_H
    }

    // ---- Laying it

    private fun layRow() {
        val zone = route.zone(last)
        if (zone != zoneNow) { // a Wild Run moves on
            zoneNow = zone
            if (!walled) waiting.clear()
        }
        if (waiting.isEmpty()) waiting += choose(zone, route.tier(last))
        val cells = waiting.removeFirst()
        val speed = route.speed(last)
        var time = route.gap(last) * (1f + 0.3f * random.nextFloat())
        val before = rows.lastOrNull()
        var at = last + speed * time
        if (before != null && 'b' in before.cells) at = maxOf(at, before.at + BOULDER_CLEAR)
        for (lane in 0 until LANES) if (before != null && before.cells[lane] in "^#" && cells[lane] != '#') {
            at = maxOf(at, floors[lane].size * TILE + speed * LANDING_S) // time to land after the wall
        }
        if ('s' in cells) at += BOUNCE_BEFORE // the pad is what has to be reached in time
        if ('g' in cells || '^' in cells) at = ceil((at - TILE / 2) / TILE) * TILE + TILE / 2 // the middle of a tile
        if (at > route.length - FINISH_CLEAR) { finish(); return }
        time = (at - last) / speed

        val lane = lead(cells)
        for (l in 0 until LANES) if (cells[l] == '#') wallTo(l, at + TILE / 2)
        layCells(cells, at)
        layCoins(before, cells, at, lane, speed, time)
        rows += Row(at, cells, lane)
        guide = lane
        walled = cells.any { it in "^#" }
        last = at
        laid = at - TILE // the next row may still add to the tiles just before it
    }

    private fun finish() {
        val from = last + 14f
        var d = from
        while (d < route.length - 6f) { coins += Coin(guide, d, COIN_Y); d += COIN_GAP }
        done = true
        laid = route.length
    }

    private fun choose(zone: Zone, tier: Int): List<String> {
        val open = PIECES.filter { it.zone <= zone && it.tier <= tier && it !== piece } // never the same twice running
        // Mostly the zone's own idea and the hardest pieces allowed, so each trail feels like itself.
        val weights = open.map { (if (it.zone == zone) 3 else 1) * (if (it.tier == tier) 2 else 1) }
        var pick = random.nextInt(weights.sum())
        var i = 0
        while (pick >= weights[i]) pick -= weights[i++]
        piece = open[i]
        val rows = open[i].rows.toList()
        return if (random.nextBoolean()) rows.map { it.reversed() } else rows
    }

    /** Picks the lane the coins lead to: one that can be passed, and be reached without crossing a wall. */
    private fun lead(cells: String): Int {
        val open = (0 until LANES).filter { canReach(guide, it, cells) && cells[it] !in BLOCKED }
        check(open.isNotEmpty()) { "No way through $cells from lane $guide" }
        val weights = open.map { l ->
            var w = if (cells[l] in "^#") 5f else if (cells[l] == '.') 2f else 2.5f
            if (l == guide) w *= 0.6f // keep the runner moving
            if (abs(l - guide) == 2) w *= 0.5f
            w
        }
        var pick = random.nextFloat() * weights.sum()
        for (i in open.indices) { pick -= weights[i]; if (pick <= 0f) return open[i] }
        return open.last()
    }

    private fun floorTo(lane: Int, tiles: Int, what: Floor) { while (floors[lane].size < tiles) floors[lane] += what }
    private fun wallTo(lane: Int, d: Float) = floorTo(lane, ceil(d / TILE).toInt(), Floor.WALL)

    private fun layCells(cells: String, at: Float) {
        val index = floor(at / TILE).toInt()
        when (cells) {
            "LLL" -> obstacles += Obstacle(Kind.LOW, 1, at, wide = true)
            "HHH" -> obstacles += Obstacle(Kind.HIGH, 1, at, wide = true)
            else -> for (lane in 0 until LANES) when (cells[lane]) {
                'l' -> obstacles += Obstacle(Kind.LOW, lane, at)
                'h' -> obstacles += Obstacle(Kind.HIGH, lane, at)
                't' -> obstacles += Obstacle(Kind.TALL, lane, at)
                'b' -> obstacles += Obstacle(Kind.BOULDER, lane, at)
                'p' -> obstacles += Obstacle(Kind.PENGUIN, lane, at, from = listOf(lane - 1, lane + 1).filter { cells.getOrNull(it) == '.' }.random(random))
                's' -> { pads += Pad(lane, at - BOUNCE_BEFORE); obstacles += Obstacle(Kind.TALL, lane, at) }
                'g' -> { floorTo(lane, index, Floor.PATH); floors[lane] += Floor.GAP }
                '^' -> { floorTo(lane, index, Floor.PATH); floors[lane] += Floor.RAMP; floors[lane] += Floor.WALL }
            }
        }
    }

    private fun layCoins(before: Row?, cells: String, at: Float, lane: Int, speed: Float, time: Float) {
        val turning = if (lane != before?.guide) speed * 0.35f else 0f
        val from = (before?.at ?: 0f) + 3f + turning
        val jump = cells[lane] in "lLg"
        val takeOff = speed * JUMP_S / 2
        val bounce = cells[lane] == 's'
        val to = at - if (jump) takeOff + 0.4f else if (bounce) BOUNCE_BEFORE + 1.5f else 2f
        sincePickup += time
        val middle = (from + to) / 2
        if (sincePickup > PICKUP_S && to > from && tile(lane, middle) != Floor.GAP) {
            sincePickup = 0f
            pickups += Pickup(nextPower(), lane, middle, (height(lane, middle) ?: 0f) + 0.8f)
            return
        }
        if (random.nextFloat() < COIN_CHANCE) {
            val n = minOf(5, ((to - from) / COIN_GAP).toInt() + 1)
            for (i in n - 1 downTo 0) {
                val d = to - i * COIN_GAP
                if (d >= from) coins += Coin(lane, d, (height(lane, d) ?: 0f) + COIN_Y)
            }
        }
        // Over the top: the shape of the jump that clears it.
        if (bounce) for (i in -2..2) coins += Coin(lane, at + i * BOUNCE_BEFORE * 0.35f, BOUNCE_H * (1 - 0.35f * 0.35f * i * i) + COIN_Y)
        if (jump) for (i in -1..1) coins += Coin(lane, at + i * takeOff * 0.45f, JUMP_H * (1 - 0.45f * 0.45f * i * i) + COIN_Y)
    }

    /** Drawn from a shuffled bag, so a trail never gives the same thing over and over. */
    private fun nextPower(): Power {
        if (bag.isEmpty()) {
            val known = when (val t = route.trail) { null -> 4; else -> minOf(4, 2 + t.index) } // one more kind on each of the first trails
            bag += listOf(Power.MAGNET, Power.HEART, Power.SHIELD, Power.STAMPEDE).take(known).shuffled(random)
        }
        return bag.removeAt(bag.lastIndex)
    }

    companion object {
        private const val START_CLEAR = 14f
        private const val FINISH_CLEAR = 30f
        private const val LANDING_S = 0.7f
        private const val PICKUP_S = 11f
        private const val COIN_CHANCE = 0.5f
        private const val COIN_GAP = 1.7f
        const val COIN_Y = 0.6f
        const val BLOCKED = "tbp"       // no way through, whatever you do
        private const val JUMP_S = 0.65f
        private const val JUMP_H = 1.5f

        /** Whether a runner in lane [from] can be in lane [to] by the row [cells], given the walls that lead up to it. */
        fun canReach(from: Int, to: Int, cells: String): Boolean {
            if (from == to || cells[from] == '#') return true // from the top of a wall, any way is down
            val step = if (to > from) 1 else -1
            var l = from + step
            while (true) {
                if (cells[l] == '#') return false
                if (l == to) return true
                l += step
            }
        }
    }
}
