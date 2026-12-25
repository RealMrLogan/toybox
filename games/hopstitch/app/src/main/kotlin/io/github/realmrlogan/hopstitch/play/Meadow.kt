package io.github.realmrlogan.hopstitch.play

import kotlin.math.abs

private const val MOST_SHOWN = 28
private const val SIDE = 4.2f

/** The meadow at home, for the first screen: Purl, and the Knits brought home so far hopping about. */
class Meadow {
    val purl = Hopper()
    val knits = ArrayList<Knit>()
    val rows = List(20) { r ->
        Row(Ground.GRASS, Blanket.MEADOW).also { row ->
            for (c in row.props.indices) if (r > 9 && scatter(r * 40 + c) % 100 < 34) row.props[c] = Prop.entries[1 + scatter(r * 91 + c) % 3]
        }
    }
    private var turn = 0
    private var wait = 0f

    init { stand(false) }

    /** Shows the Knits with these [numbers], or as many as there's room for. */
    fun fill(numbers: List<Int>) {
        knits.clear()
        for ((i, n) in numbers.takeLast(MOST_SHOWN).withIndex()) {
            knits += Knit(n, 0, 2 + i * 5 % 7, 0).apply { spot.at = place(i * 17 + n, spot.row); stand(spot.at); facing = 0.5f + (scatter(n) % 100 - 50) / 250f }
        }
    }

    /** Puts Purl in the middle, looking at the player; [near] for trying on jumpers. */
    fun stand(near: Boolean) {
        purl.spot.set(if (near) 0 else 1, -1, 0f)
        purl.stand(0f)
        purl.facing = 0.5f
    }

    private fun place(n: Int, row: Int): Float {
        val x = (scatter(n) % 1000 / 500f - 1f) * SIDE
        return if (row < 4 && abs(x) < 1.1f) (if (x < 0) -1.4f else 1.4f) + x else x
    }

    fun step(dt: Float) {
        wait -= dt
        if (wait <= 0f && knits.isNotEmpty()) {
            wait = 0.9f / minOf(6, knits.size)
            val k = knits[scatter(++turn) % knits.size]
            if (k.resting) {
                val row = (k.spot.row + scatter(turn * 3) % 3 - 1).coerceIn(2, 8)
                val to = (k.x + (scatter(turn * 5) % 100 - 50) / 45f).coerceIn(-SIDE, SIDE)
                if (row >= 4 || abs(to) > 1.1f) {
                    k.spot.set(row, -1, to)
                    k.facing = 0.5f + (scatter(turn * 7) % 100 - 50) / 200f
                    k.leap(0.32f, 0.5f)
                }
            }
        }
        for (i in knits.indices) knits[i].run { move(dt, spot.at) }
        purl.move(dt, 0f)
        if (purl.hop > 14f) purl.leap(0.36f, 0.4f)
    }
}
