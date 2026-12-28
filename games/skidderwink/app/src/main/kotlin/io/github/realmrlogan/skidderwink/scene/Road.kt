package io.github.realmrlogan.skidderwink.scene

import io.github.realmrlogan.gamekit.gl.Model
import io.github.realmrlogan.skidderwink.play.BORDER
import io.github.realmrlogan.skidderwink.play.Thing
import io.github.realmrlogan.skidderwink.play.Track
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.math.sqrt

// Where things are on road.webp, from left to right. It repeats along the road.
private const val PIECE = 4f            // how long the picture is on the road
private val PLASTIC = floatArrayOf(0.01f, 0.49f)
private val SLOT = floatArrayOf(0.515f, 0.685f)
private val STRIPES = floatArrayOf(0.715f, 0.835f)
private val PLAIN = floatArrayOf(0.88f, 0.97f)

private const val THICK = 0.24f
private const val KERB = 0.08f
private const val SLOT_HALF = 0.2f
private const val WHITE = 0xFFFFFF
private const val EVERY = 2             // samples from one row of corners to the next

/** Builds the road of a [Track] as one mesh: its surface and slots, its sides, the start line, and milk where it was spilt. */
class Road(private val t: Track, look: Look) {
    private val points = ByteBuffer.allocateDirect(MOST * Model.TEXTURED_STRIDE).order(ByteOrder.nativeOrder())
    private val order = ByteBuffer.allocateDirect(MOST * 12).order(ByteOrder.nativeOrder())
    private var count = 0
    private val half = t.wide / 2
    private val rows = t.size / EVERY

    /** How much of the light gets to each row: less under a bridge. */
    private val shade = FloatArray(rows + 1) { r ->
        val i = r * EVERY % t.size
        var s = 1f
        for (j in 0 until t.size step 3) if (t.y[j] > t.y[i] + 1.5f) s = minOf(s, 0.55f + 0.45f * ((hypot(t.x[i] - t.x[j], t.z[i] - t.z[j]) - half * 0.7f) / 2f).coerceIn(0f, 1f))
        s
    }

    val model: Model

    init {
        strip(-half + BORDER, 0f, half - BORDER, 0f, PLASTIC, look.plastic)
        for (side in -1..1 step 2) {
            val outer = side * half; val inner = side * (half - BORDER)
            strip(minOf(outer, inner), if (side < 0) KERB else 0f, maxOf(outer, inner), if (side < 0) 0f else KERB, STRIPES, look.kerb, onlyBends = true)
            strip(minOf(outer, inner), if (side < 0) KERB else 0f, maxOf(outer, inner), if (side < 0) 0f else KERB, PLAIN, WHITE, onlyBends = false)
            wall(side)
        }
        strip(half, -THICK, -half, -THICK, PLAIN, darker(look.plastic), under = true)
        for (k in 0 until t.lanes) slot(k)
        line()
        for (p in t.spots) if (p.thing == Thing.MILK) milk(p.from, p.to)
        points.flip(); order.flip()
        model = Model(points, order, order.remaining() / 2, texture = true)
    }

    private fun darker(c: Int) = (c shr 1) and 0x7F7F7F

    /** A corner [side] to the right of sample [i] and [up] from the road, at [u] across the picture. */
    private fun corner(row: Int, side: Float, up: Float, u: Float, v: Float, color: Int, nSide: Float, nUp: Float, dim: Float = 1f): Int {
        val i = row % rows * EVERY
        points.putFloat(t.x[i] + t.rightX[i] * side + t.upX[i] * up)
        points.putFloat(t.y[i] + t.rightY[i] * side + t.upY[i] * up + LIFT)
        points.putFloat(t.z[i] + t.rightZ[i] * side + t.upZ[i] * up)
        points.put(((t.rightX[i] * nSide + t.upX[i] * nUp) * 126).toInt().toByte())
        points.put(((t.rightY[i] * nSide + t.upY[i] * nUp) * 126).toInt().toByte())
        points.put(((t.rightZ[i] * nSide + t.upZ[i] * nUp) * 126).toInt().toByte())
        points.put(0)
        for (shift in 16 downTo 0 step 8) points.put((color shr shift).toByte())
        points.put((255 * shade[row % rows] * dim).toInt().toByte())
        points.putFloat(u); points.putFloat(v)
        return count++
    }

    /** Sides [a], [b] on this row and [c], [d] on the next one, seen from above with the road going up. */
    private fun quad(a: Int, b: Int, c: Int, d: Int) {
        for (k in intArrayOf(a, b, d, a, d, c)) order.putShort(k.toShort())
    }

    private fun solid(row: Int): Boolean { for (k in 0..EVERY) if (!t.solid[(row % rows * EVERY + k) % t.size]) return false; return true }

    private fun strip(from: Float, fromUp: Float, to: Float, toUp: Float, u: FloatArray, color: Int, onlyBends: Boolean? = null, under: Boolean = false) {
        for (row in 0 until rows) {
            if (!solid(row)) continue
            if (onlyBends != null && onlyBends != (t.bend[row % rows * EVERY] != 0f)) continue
            val v = row * EVERY * (t.whole / t.size) / PIECE; val v2 = (row + 1) * EVERY * (t.whole / t.size) / PIECE
            val n = if (under) -1f else 1f
            quad(corner(row, from, fromUp, u[0], v, color, 0f, n), corner(row, to, toUp, u[1], v, color, 0f, n), corner(row + 1, from, fromUp, u[0], v2, color, 0f, n), corner(row + 1, to, toUp, u[1], v2, color, 0f, n))
        }
    }

    private fun wall(side: Int) {
        for (row in 0 until rows) {
            if (!solid(row)) continue
            val s = side * half; val n = side.toFloat()
            val a = corner(row, s, KERB, PLAIN[0], 0f, 0xE8E2D6, n, 0f); val b = corner(row, s, -THICK, PLAIN[1], 0f, 0xE8E2D6, n, 0f, 0.7f)
            val c = corner(row + 1, s, KERB, PLAIN[0], 0f, 0xE8E2D6, n, 0f); val d = corner(row + 1, s, -THICK, PLAIN[1], 0f, 0xE8E2D6, n, 0f, 0.7f)
            if (side > 0) quad(a, b, c, d) else quad(b, a, d, c)
        }
    }

    private fun slot(k: Int) {
        for (row in 0 until rows) {
            if (!solid(row)) continue
            val s = row * EVERY * (t.whole / t.size); val s2 = (row + 1) * EVERY * (t.whole / t.size)
            // A lane that ended on the other side of a swap goes on where its mirror image began.
            val o = t.offset(k, s); val o2 = t.swaps.firstOrNull { s > it.from && s < it.to && s2 >= it.to }?.let { -t.side(k) } ?: t.offset(k, s2)
            val v = s / PIECE; val v2 = s2 / PIECE; val up = (if (t.milky(s) || t.milky(s2)) 0.125f else if (t.upY[row * EVERY] < 0.999f) 0.075f else 0.03f) + 0.004f * k // over milk, and over slopes, which are twisted a little
            quad(corner(row, o - SLOT_HALF, up, SLOT[0], v, WHITE, 0f, 1f), corner(row, o + SLOT_HALF, up, SLOT[1], v, WHITE, 0f, 1f), corner(row + 1, o2 - SLOT_HALF, up, SLOT[0], v2, WHITE, 0f, 1f), corner(row + 1, o2 + SLOT_HALF, up, SLOT[1], v2, WHITE, 0f, 1f))
        }
    }

    /** Two rows of squares where the race starts. */
    private fun line() {
        val at = t.index(t.line) / EVERY; val across = t.lanes * 3; val w = (t.wide - 2 * BORDER) / across
        for (r in 0..1) for (k in 0 until across) {
            val a = -half + BORDER + k * w; val c = if ((r + k) % 2 == 0) 0xFFFFFF else 0x20242E; val up = 0.055f
            quad(corner(at + r, a, up, PLAIN[0], 0f, c, 0f, 1f), corner(at + r, a + w, up, PLAIN[1], 0f, c, 0f, 1f), corner(at + r + 1, a, up, PLAIN[0], 0f, c, 0f, 1f), corner(at + r + 1, a + w, up, PLAIN[1], 0f, c, 0f, 1f))
        }
    }

    /** A puddle with a wavy edge, over both borders: a darker one below, so that it has a rim. */
    private fun milk(from: Float, to: Float) {
        val ds = EVERY * (t.whole / t.size); val n = ((to - from) / ds).toInt() + 1; val first = Math.floorMod((from / ds).toInt(), rows)
        for (layer in 0..1) {
            val up = 0.095f + 0.012f * layer; val color = if (layer == 0) 0xC9D6E6 else 0xFFFDF6
            fun reach(k: Int, side: Int): Float {
                val e = ((minOf(k, n - k) - layer * 0.35f) / 3.5f).coerceIn(0f, 1f) // round at both ends
                return side * (half + 0.22f * sin(k * 0.55f + 2 * side) + 0.12f - 0.16f * layer) * sqrt(1 - (1 - e) * (1 - e))
            }
            for (k in 0 until n) {
                val row = first + k
                quad(corner(row, reach(k, -1), up, PLAIN[0], 0f, color, 0f, 1f), corner(row, reach(k, 1), up, PLAIN[1], 0f, color, 0f, 1f),
                    corner(row + 1, reach(k + 1, -1), up, PLAIN[0], 0f, color, 0f, 1f), corner(row + 1, reach(k + 1, 1), up, PLAIN[1], 0f, color, 0f, 1f))
            }
        }
    }

    private companion object { const val MOST = 40_000 }
}
