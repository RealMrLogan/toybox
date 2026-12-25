package io.github.realmrlogan.wigglewatt.play

private const val CELL = 2f

/** Where every point of every body is, sorted into squares, so that only the near ones need looking at. */
class Grid(size: Float, wigglers: Int) {
    private val half = size + 2 * CELL
    private val across = (2 * half / CELL).toInt() + 1
    private val first = IntArray(across * across) { -1 }
    private val next = IntArray(wigglers * CAP); private val before = IntArray(wigglers * CAP); private val cell = IntArray(wigglers * CAP) { -1 }

    private fun line(v: Float) = ((v + half) / CELL).toInt().coerceIn(0, across - 1)

    fun add(node: Int, x: Float, y: Float) {
        val c = line(y) * across + line(x); val f = first[c]
        cell[node] = c; next[node] = f; before[node] = -1
        if (f >= 0) before[f] = node
        first[c] = node
    }

    fun remove(node: Int) {
        val c = cell[node]; if (c < 0) return
        val n = next[node]; val b = before[node]
        if (b >= 0) next[b] = n else first[c] = n
        if (n >= 0) before[n] = b
        cell[node] = -1
    }

    /** The first point that isn't [self]'s and is within reach of (x, y): [r] and half the thickness of its own body. Or -1. */
    fun touching(x: Float, y: Float, r: Float, self: Int, all: Array<Wiggler>): Int {
        val reach = r + 0.7f
        for (cy in line(y - reach)..line(y + reach)) for (cx in line(x - reach)..line(x + reach)) {
            var n = first[cy * across + cx]
            while (n >= 0) {
                val id = n / CAP
                if (id != self) { val w = all[id]; val s = n - id * CAP; val dx = w.nx[s] - x; val dy = w.ny[s] - y; val d = r + w.r * 0.85f; if (dx * dx + dy * dy < d * d) return n }
                n = next[n]
            }
        }
        return -1
    }
}
