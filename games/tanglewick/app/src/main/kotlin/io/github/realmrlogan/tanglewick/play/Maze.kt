package io.github.realmrlogan.tanglewick.play

import kotlin.random.Random

/** Up, right, down, left. */
val DX = intArrayOf(0, 1, 0, -1)
val DY = intArrayOf(-1, 0, 1, 0)
fun back(d: Int) = (d + 2) % 4

const val FAR = 9999

/** How far every tile is from somewhere, walking. Reused, so a run makes none. */
class Field(size: Int) {
    val dist = IntArray(size)
    private val queue = IntArray(size)
    private var tail = 0

    fun clear() { dist.fill(FAR); tail = 0 }
    fun from(i: Int, d: Int = 0) { if (dist[i] > d) { dist[i] = d; queue[tail++] = i } }

    /** Walks out from the tiles given to [from], over those that [can] be entered. */
    inline fun spread(maze: Maze, can: (Int) -> Boolean) {
        var head = 0
        while (head < count()) {
            val i = at(head++)
            for (d in 0..3) { val n = i + maze.step[d]; if (dist[n] == FAR && maze.open[n] && can(n)) from(n, dist[i] + 1) }
        }
    }
    fun count() = tail
    fun at(k: Int) = queue[k]
}

/**
 * One maze, as tiles. Tiles with two odd coordinates are its cells, and the ones between two cells are open or walled.
 * There is a wall all the way round, so a step from an open tile never leaves the grid.
 */
class Maze(val w: Int, val h: Int) {
    val size = w * h
    val open = BooleanArray(size)
    val ground = Array(size) { Ground.PLAIN }
    val step = intArrayOf(-w, 1, w, -1)
    var start = 0; var gate = 0; var chest = -1
    var runes = IntArray(0); var orcs = IntArray(0)
    /** What lies on the ground: coins, and what to pick up. */
    val coin = BooleanArray(size)
    val specials = HashMap<Int, Special>(); val boosts = HashMap<Int, Boost>()
    val crystals = ArrayList<Int>() // on walls
    /** The other end of each whirlwind. */
    val twin = IntArray(size) { -1 }

    fun x(i: Int) = i % w
    fun y(i: Int) = i / w
    fun at(x: Int, y: Int) = y * w + x
    fun inner(i: Int) = x(i) in 1 until w - 1 && y(i) in 1 until h - 1
    fun ways(i: Int): Int { var n = 0; for (d in 0..3) if (open[i + step[d]]) n++; return n }
    fun firstCoins() = coin.count { it }
}

/** Makes the maze a level asks for. The same level always gives the same maze. */
fun makeMaze(level: Level): Maze {
    val rng = Random(level.seed)
    val cw = level.across; val ch = level.down
    val m = Maze(cw * 2 + 1, ch * 2 + 1)
    carve(m, cw, ch, rng)
    twoWaysEverywhere(m, cw, ch, rng)
    // More openings, so there's a choice at most corners, and a few clearings.
    val walls = between(m).filter { !m.open[it] }.shuffled(rng)
    walls.take((walls.size * 0.10f).toInt()).forEach { m.open[it] = true }
    repeat(1 + cw * ch / 28) {
        val x = 2 * rng.nextInt(1, cw); val y = 2 * rng.nextInt(1, ch); val i = m.at(x, y)
        m.open[i] = true; for (d in 0..3) m.open[i + m.step[d]] = true
    }
    place(m, level, rng)
    return m
}

/** The tiles between two cells. */
private fun between(m: Maze) = (0 until m.size).filter { m.inner(it) && m.x(it) % 2 != m.y(it) % 2 }
private fun sides(m: Maze, i: Int) = if (m.x(i) % 2 == 0) i - 1 to i + 1 else i - m.w to i + m.w

private fun carve(m: Maze, cw: Int, ch: Int, rng: Random) {
    val stack = ArrayList<Int>(); val first = m.at(1 + 2 * rng.nextInt(cw), 1 + 2 * rng.nextInt(ch))
    m.open[first] = true; stack += first
    var last = -1
    while (stack.isNotEmpty()) {
        // Mostly on from the newest cell, which makes long lanes; now and then from any, which makes branches.
        val k = if (rng.nextFloat() < 0.75f) stack.lastIndex else rng.nextInt(stack.size)
        val i = stack[k]
        val free = (0..3).filter { d -> val n = i + 2 * m.step[d]; m.x(i) + 2 * DX[d] in 1 until m.w && m.y(i) + 2 * DY[d] in 1 until m.h && !m.open[n] }
        if (free.isEmpty()) { stack.removeAt(k); last = -1; continue }
        val d = if (last in free && rng.nextFloat() < 0.4f) last else free.random(rng)
        m.open[i + m.step[d]] = true; m.open[i + 2 * m.step[d]] = true; stack += i + 2 * m.step[d]; last = d
    }
}

/**
 * Opens walls until no single tile between two cells is the only way anywhere: wherever Wick is, there are two ways out.
 * Such a tile is found by closing it and seeing what can no longer be reached.
 */
private fun twoWaysEverywhere(m: Maze, cw: Int, ch: Int, rng: Random) {
    val field = Field(m.size); val tiles = between(m).shuffled(rng)
    for (i in tiles) {
        if (!m.open[i]) continue
        val (a, _) = sides(m, i)
        m.open[i] = false
        field.clear(); field.from(a); field.spread(m) { true }
        val cut = field.count() < m.open.count { it }
        m.open[i] = true
        if (!cut) continue
        val here = BooleanArray(m.size) { field.dist[it] < FAR }
        tiles.filter { it != i && !m.open[it] }.filter { val (p, q) = sides(m, it); here[p] != here[q] }.randomOrNull(rng)?.let { m.open[it] = true }
    }
}

private fun place(m: Maze, level: Level, rng: Random) {
    val field = Field(m.size); val free = (0 until m.size).filter { m.open[it] && m.x(it) % 2 == 1 && m.y(it) % 2 == 1 }.toMutableList()
    fun away(vararg from: Int): IntArray { field.clear(); for (f in from) field.from(f); field.spread(m) { true }; return field.dist }
    fun take(i: Int): Int { free.remove(i); return i }
    /** One of the few cells farthest from all of [from]. */
    fun lonely(from: IntArray, pick: Int = 3): Int { val d = away(*from); return take(free.sortedByDescending { d[it] }.take(pick).random(rng)) }

    m.start = take(listOf(m.at(1, 1), m.at(m.w - 2, 1), m.at(1, m.h - 2), m.at(m.w - 2, m.h - 2)).random(rng))
    m.gate = lonely(intArrayOf(m.start), 2)
    val far = ArrayList(listOf(m.start, m.gate))
    m.runes = IntArray(level.runes) { lonely(far.toIntArray()).also { far += it } }
    m.chest = lonely(far.toIntArray(), 2); far += m.chest
    val near = away(m.start).copyOf()
    val spots = free.filter { near[it] >= minOf(9, near.max() / 2) }.toMutableList()
    val camps = ArrayList<Int>()
    repeat(level.orcs + if (level.warden) 1 else 0) { k ->
        if (spots.isEmpty()) return@repeat
        val i = if (k == 0) spots.maxBy { near[it] } else { val d = away(*camps.toIntArray()); spots.sortedByDescending { d[it] }.take(4).random(rng) }
        camps += i; spots.remove(i)
    }
    m.orcs = camps.toIntArray()
    // Specials and boosts, spread about.
    val found = ArrayList<Int>().apply { add(m.start); add(m.chest) }
    val specials = Special.entries.shuffled(rng); val boosts = listOf(Boost.FEATHER, Boost.BUBBLE, Boost.MAGNET, Boost.COMPASS).shuffled(rng)
    repeat(level.specials) { k -> if (free.isNotEmpty()) m.specials[lonely(found.toIntArray(), 6).also { found += it }] = specials[k % 4] }
    repeat(level.boosts) { k -> if (free.isNotEmpty()) m.boosts[lonely(found.toIntArray(), 8).also { found += it }] = boosts[k % 4] }
    repeat(level.hearts) { if (free.isNotEmpty()) m.boosts[lonely(found.toIntArray(), 5)] = Boost.HEART }

    lay(m, level, rng)

    // Coins in runs along the paths, clear of everything else.
    val taken = m.runes.toHashSet().apply { add(m.start); add(m.gate); add(m.chest); addAll(m.specials.keys); addAll(m.boosts.keys) }
    val floor = m.open.count { it }
    var left = (floor * if (level.twist == Twist.TREASURE) 0.75f else 0.24f).toInt()
    var tries = 0
    while (left > 0 && tries++ < 400) {
        var i = (0 until m.size).filter { m.open[it] }.random(rng); var d = rng.nextInt(4)
        repeat(rng.nextInt(4, 9)) {
            if (!m.open[i + m.step[d]]) d = (0..3).filter { m.open[i + m.step[it]] }.random(rng)
            i += m.step[d]
            if (i !in taken && !m.coin[i] && m.ground[i] != Ground.VENT && m.ground[i] != Ground.WHIRL && left > 0) { m.coin[i] = true; left-- }
        }
    }
    if (level.world.dark) for (i in (0 until m.size).shuffled(rng)) {
        if (!m.open[i] && m.inner(i) && m.open[i + m.w] && m.crystals.none { Math.abs(m.x(it) - m.x(i)) + Math.abs(m.y(it) - m.y(i)) < 5 }) m.crystals += i
    }
}

/** Lays the world's own ground. The start, the gate and whatever there is to find stay plain where the ground could hurt or carry off. */
private fun lay(m: Maze, level: Level, rng: Random) {
    val floor = (0 until m.size).filter { m.open[it] }
    val keep = m.runes.toHashSet().apply { add(m.start); add(m.gate); add(m.chest); addAll(m.specials.keys); addAll(m.boosts.keys) }
    fun patches(g: Ground, share: Float, long: IntRange) {
        var left = (floor.size * share).toInt(); var tries = 0
        while (left > 0 && tries++ < 300) {
            var i = floor.random(rng); var d = rng.nextInt(4)
            repeat(rng.nextInt(long.first, long.last + 1)) {
                if (left > 0 && i !in keep && m.ground[i] == Ground.PLAIN) { m.ground[i] = g; left-- }
                if (!m.open[i + m.step[d]] || rng.nextFloat() < 0.2f) d = (0..3).filter { m.open[i + m.step[it]] }.random(rng)
                i += m.step[d]
            }
        }
    }
    fun singles(g: Ground, share: Float, apart: Int) {
        val used = ArrayList<Int>()
        for (i in floor.shuffled(rng)) {
            if (used.size >= floor.size * share) break
            // Only in a lane, so that there is something to be cut off by it.
            if (i in keep || m.ground[i] != Ground.PLAIN || m.ways(i) != 2 || Math.abs(m.x(i) - m.x(m.start)) + Math.abs(m.y(i) - m.y(m.start)) < 4) continue
            if (used.any { Math.abs(m.x(it) - m.x(i)) + Math.abs(m.y(it) - m.y(i)) < apart }) continue
            m.ground[i] = g; used += i
        }
    }
    when (level.world.ground) {
        Ground.PLAIN -> Unit
        Ground.GRASS -> patches(Ground.GRASS, 0.16f, 3..6)
        Ground.QUICK -> { patches(Ground.QUICK, 0.12f, 2..5); patches(Ground.GRASS, 0.03f, 2..3) }
        Ground.TIDE -> { // low ground: a few round pools, whatever lies in them
            repeat(2 + m.size / 180) {
                val c = floor.random(rng); val r = rng.nextInt(3, 5)
                if (Math.abs(m.x(c) - m.x(m.start)) + Math.abs(m.y(c) - m.y(m.start)) > r + 2) for (i in floor) if (Math.hypot((m.x(i) - m.x(c)).toDouble(), (m.y(i) - m.y(c)).toDouble()) <= r && i != m.gate) m.ground[i] = Ground.TIDE
            }
        }
        Ground.PAD -> { singles(Ground.PAD, 0.10f, 4); patches(Ground.GRASS, 0.08f, 2..4) }
        Ground.ICE -> patches(Ground.ICE, 0.16f, 3..7)
        Ground.VENT -> singles(Ground.VENT, 0.055f, 5)
        Ground.WHIRL -> {
            singles(Ground.PAD, 0.05f, 5)
            val ends = floor.filter { it !in keep && m.ground[it] == Ground.PLAIN && m.x(it) % 2 == 1 && m.y(it) % 2 == 1 }.shuffled(rng).toMutableList()
            repeat(1 + m.size / 260) {
                val a = ends.removeFirstOrNull() ?: return@repeat
                val b = ends.maxBy { Math.abs(m.x(it) - m.x(a)) + Math.abs(m.y(it) - m.y(a)) + rng.nextInt(6) }; ends.remove(b)
                m.ground[a] = Ground.WHIRL; m.ground[b] = Ground.WHIRL; m.twin[a] = b; m.twin[b] = a
            }
        }
    }
}
