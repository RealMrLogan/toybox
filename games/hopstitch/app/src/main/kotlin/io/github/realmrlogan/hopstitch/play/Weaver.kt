package io.github.realmrlogan.hopstitch.play

import kotlin.math.abs

const val START_ROW = 1
private const val NEST_EVERY = 13
const val LONG_ZONE = 36        // rows before the Long Blanket changes to another
private const val LONG_HARD = 260f      // rows until it's as hard as it gets
private const val LONG_KNITS = 6        // rows between its Knits, at least

/** Which blanket row [row] of the Long Blanket was cut from. */
fun longBlanketAt(row: Int) = Blanket.entries[row / LONG_ZONE % Blanket.entries.size]

/** Where a Knit waits to be found. */
class Lost(val row: Int, val col: Int)

/** Makes the rows: a whole journey at once, or the Long Blanket bit by bit. The same [seed] always makes the same ones. */
class Weaver(private val journey: Journey?, seed: Int) {
    val rows = ArrayList<Row>()
    val lost = ArrayList<Lost>()

    private var state = seed * 7919L + 104729
    private var sinceNest = 0
    private var sinceKnit = LONG_KNITS // the first one waits early on, to keep a beginner safe
    private var lastKind = Ground.GRASS
    private var flow = 1f

    init {
        repeat(3) { grass(if (it == 0) 0f else 0.1f) }
        if (journey != null) weave(journey)
    }

    private fun next(): Float { // a small generator of our own, so that no library update can change the journeys
        state = (state * 25214903917L + 11) and ((1L shl 48) - 1)
        return (state ushr 24).toFloat() / (1 shl 24)
    }
    private fun pick(n: Int) = (next() * n).toInt().coerceAtMost(n - 1)
    private fun between(a: Float, b: Float) = a + (b - a) * next()

    // ---- Journeys

    private fun weave(j: Journey) {
        val length = 22 + j.step * 4 + j.blanket.ordinal * 4
        while (rows.size < length) {
            if (sinceNest >= NEST_EVERY && length - rows.size > 7) nest()
            band(kindFor(j.blanket, j.step), j.hard, j.blanket)
            repeat(1 + pick(2)) { grass(0.2f) }
        }
        rows += Row(Ground.HOME, j.blanket)
        repeat(8) { grass(0.3f) }
        for (r in rows.size - 8..rows.size - 6) for (c in -2..2) rows[r].props[c + EDGE] = Prop.NONE // for the basket
        hide()
        scatterButtons(10 + j.step)
    }

    /** What a new blanket brings comes often on it, and what was there before keeps turning up. */
    private fun kindFor(b: Blanket, step: Int): Ground {
        if (b == Blanket.MEADOW && step == 0 && rows.size < 12) return Ground.ROAD
        val r = next()
        val kind = when {
            r < 0.36f -> b.brings
            r < 0.62f -> Ground.ROAD
            r < 0.80f -> Ground.STREAM
            else -> Blanket.entries[pick(b.ordinal + 1)].brings
        }
        // The first band of a new blanket always shows what's new.
        val shown = if (rows.size == 3 && b != Blanket.MEADOW) b.brings else kind
        return if (shown == lastKind && next() < 0.7f) Ground.ROAD else shown
    }

    private fun hide() {
        val home = rows.indexOfFirst { it.ground == Ground.HOME }
        for (k in 0 until KNITS) {
            val from = 4 + (home - 4) * k / KNITS
            val to = 4 + (home - 4) * (k + 1) / KNITS
            val row = (from until to).filter { rows[it].ground == Ground.GRASS }.let { it[pick(it.size)] }
            val free = (-EDGE..EDGE).filter { !rows[row].blocked(it) && abs(it) >= if (k == 0) 1 else 2 }
            lost += Lost(row, free[pick(free.size)])
        }
    }

    private fun scatterButtons(count: Int) {
        val home = rows.indexOfFirst { it.ground == Ground.HOME }
        val fit = (3 until home).filterTo(ArrayList()) { r -> rows[r].ground.let { it != Ground.STREAM && it != Ground.NEST && it != Ground.CUSHION } && lost.none { it.row == r } }
        repeat(count) { if (fit.isNotEmpty()) button(rows[fit.removeAt(pick(fit.size))]) }
    }

    private fun button(r: Row) {
        val free = (-EDGE + 1..EDGE - 1).filter { !r.blocked(it) }
        r.button = free[pick(free.size)]
    }

    // ---- The Long Blanket

    /** Adds rows until there are [count]. */
    fun reach(count: Int) {
        while (journey == null && rows.size < count) {
            val hard = minOf(1f, rows.size / LONG_HARD)
            val at = blanketAt(rows.size)
            if (sinceNest >= NEST_EVERY * 2) nest()
            // Everything can turn up from the start, but the harder rows wait a while.
            val known = minOf(Blanket.entries.size, 2 + rows.size / 25)
            val kind = when (val r = next()) { in 0f..0.45f -> Ground.ROAD; in 0.45f..0.65f -> Ground.STREAM; else -> Blanket.entries[pick(known)].let { if (r > 0.85f) at.brings else it.brings } }
            band(kind, hard, at)
            val first = rows.size
            repeat(1 + pick(2)) { grass(0.2f) }
            sinceKnit += rows.size - first + 1
            if (sinceKnit >= LONG_KNITS) {
                sinceKnit = 0
                val free = (-EDGE + 1..EDGE - 1).filter { !rows[first].blocked(it) }
                lost += Lost(first, free[pick(free.size)])
            } else button(rows[first])
        }
    }

    private fun blanketAt(row: Int) = journey?.blanket ?: longBlanketAt(row)

    // ---- Rows

    /**
     * A tree never stands cornerwise from one in the row before, nor more than two in a line.
     * So trees can't make a wall, and there's always a way round.
     */
    private fun grass(trees: Float) {
        val r = Row(Ground.GRASS, blanketAt(rows.size))
        val before = rows.lastOrNull()?.takeIf { it.ground == Ground.GRASS }
        for (c in -EDGE..EDGE) {
            if (next() >= trees) continue
            if (before != null && (tree(before, c - 1) || tree(before, c + 1))) continue
            if (tree(r, c - 1) && tree(r, c - 2)) continue
            r.props[c + EDGE] = when (pick(5)) { 0, 1 -> Prop.TREE; 2, 3 -> Prop.BUSH; else -> Prop.BLOOM }
        }
        if (rows.size <= START_ROW + 1) r.props[EDGE] = Prop.NONE // Purl starts here
        sinceNest++
        rows += r
    }

    private fun tree(r: Row, c: Int) = c in -EDGE..EDGE && r.props[c + EDGE] != Prop.NONE

    private fun nest() {
        rows += Row(Ground.NEST, blanketAt(rows.size)).apply { basket = if (next() < 0.5f) -2 else 2 }
        sinceNest = 0
    }

    private fun band(kind: Ground, hard: Float, at: Blanket) {
        lastKind = kind
        val most = when (kind) { Ground.ROAD -> 1.6f + hard * 2.8f; Ground.STREAM -> 1.5f + hard * 2f; Ground.CUSHION, Ground.ZIP -> 1.3f + hard; else -> 1.4f + hard * 1.8f }
        repeat(1 + pick(most.toInt().coerceAtLeast(1)) + if (next() < most % 1f) 1 else 0) {
            val r = Row(kind, at)
            flow = if (next() < 0.72f) -flow else flow
            when (kind) {
                Ground.ROAD -> cars(r, hard)
                Ground.STREAM -> { flow = -(rows.last().takeIf { it.ground == Ground.STREAM }?.speed?.let { if (it > 0) 1f else -1f } ?: flow); rafts(r, hard) }
                Ground.ZIP -> { r.speed = flow; r.turn = between(6.4f, 8f) - hard * 1.6f; r.late = next() * r.turn }
                Ground.NEEDLES -> { r.turn = between(2.6f, 3f) - hard * 0.5f; r.late = next(); r.ripple = if (next() < 0.55f) 0.5f else 0.25f * flow }
                Ground.CUSHION -> { r.turn = between(2.9f, 3.3f) - hard * 0.6f; r.late = next() * r.turn; r.looks = intArrayOf(pick(1000)) }
                else -> {}
            }
            sinceNest++
            rows += r
        }
    }

    /** Fast roads have fewer cars, so that the gap in time stays fair. */
    private fun cars(r: Row, hard: Float) {
        val pace = between(1.3f, 2.1f) + hard * between(0.2f, 1.7f)
        r.speed = pace * flow
        val long = if (next() < 0.35f) r.blanket.big else r.blanket.small
        val gap = long + 2.0f + pace * between(0.95f, 1.6f) * (1.15f - hard * 0.25f)
        spread(r, minOf(6, (SPAN / gap).toInt()), 0.5f) { long }
    }

    private fun rafts(r: Row, hard: Float) {
        r.speed = (between(0.75f, 1.15f) + hard * between(0f, 0.6f)) * flow
        val small = next() < 0.12f + hard * 0.25f
        val count = if (small) 9 else if (hard < 0.4f) 7 else 6
        spread(r, count, 0.35f) { if (small) 1f else if (next() < 0.55f - hard * 0.2f) 3f else 2f }
    }

    private inline fun spread(r: Row, count: Int, loose: Float, long: () -> Float) {
        val first = next() * SPAN
        r.starts = FloatArray(count) { Row.wrap(first + SPAN / count * it + between(-loose, loose)) }
        r.longs = FloatArray(count) { long() }
        r.looks = IntArray(count) { pick(1000) }
    }
}
