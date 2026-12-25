package io.github.realmrlogan.swishtail.play

import kotlin.math.max
import kotlin.math.min

const val COLUMNS = 16
const val ROWS = 8
private const val CELLS = COLUMNS * ROWS

/** Which parts of the picture have their colour. Always exactly as much as was earned, spreading from where the cuts are. */
class Cover {
    val painted = BooleanArray(CELLS)
    private var count = 0

    /** Cells that changed and haven't been drawn yet, oldest first. One that changes twice is drawn as it is by then. */
    private val waiting = IntArray(CELLS)
    private val queued = BooleanArray(CELLS)
    private var head = 0
    private var size = 0

    /** Paints or washes the cells nearest to (x, y) until [share] of the picture has colour. */
    fun paint(share: Float, x: Float, y: Float, halfWidth: Float) {
        val want = (share * CELLS).toInt().coerceIn(0, CELLS)
        val cx = (x + halfWidth) / (2 * halfWidth) * COLUMNS - 0.5f
        val cy = y / TALL * ROWS - 0.5f
        val washed = count > want
        while (count != want) {
            val adding = count < want
            var best = -1; var near = Float.MAX_VALUE
            for (i in 0 until CELLS) if (painted[i] != adding) {
                val dx = i % COLUMNS - cx; val dy = i / COLUMNS - cy
                val d = dx * dx + dy * dy
                if (d < near) { near = d; best = i }
            }
            painted[best] = adding
            count += if (adding) 1 else -1
            queue(best)
        }
        if (washed) for (i in 0 until CELLS) if (painted[i] && besideBare(i)) queue(i) // washing smudges the neighbours, so paint them again
    }

    private fun queue(i: Int) { if (!queued[i]) { queued[i] = true; waiting[(head + size++) % CELLS] = i } }

    private fun besideBare(i: Int): Boolean {
        for (y in max(0, i / COLUMNS - 1)..min(ROWS - 1, i / COLUMNS + 1)) for (x in max(0, i % COLUMNS - 1)..min(COLUMNS - 1, i % COLUMNS + 1)) if (!painted[y * COLUMNS + x]) return true
        return false
    }

    /** Asks for every painted cell to be drawn once more, on a new picture. */
    fun again() { for (i in 0 until CELLS) if (painted[i]) queue(i) }

    /** The next cell to draw again, or -1. */
    fun nextChange(): Int {
        if (size == 0) return -1
        val i = waiting[head]
        head = (head + 1) % CELLS; size--; queued[i] = false
        return i
    }
}
