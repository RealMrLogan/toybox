package io.github.realmrlogan.wigglewatt.scene

private const val MOST_CORNERS = 24000
private const val MOST_RUNS = 8

/**
 * Everything flat that one picture is made of, in the order it's painted. All of it goes to the graphics chip at once.
 * A corner is four numbers: x, y, its place on the sheet, and its colour. Knows nothing of OpenGL, so tests can look at it.
 */
class Batch {
    val corners = IntArray(MOST_CORNERS * 4); val order = ShortArray(MOST_CORNERS * 6 / 4)
    var cornerCount = 0; private set
    var orderCount = 0; private set
    /** Which sheet is used up to where in [order]. */
    val runSheet = IntArray(MOST_RUNS); val runEnd = IntArray(MOST_RUNS); var runs = 0; private set

    fun clear() { cornerCount = 0; orderCount = 0; runs = 0 }

    /** What comes next is on [sheet]. */
    fun use(sheet: Int) { finish(); if (runs < MOST_RUNS) { runSheet[runs] = sheet; runs++ } }
    fun finish() { if (runs > 0) runEnd[runs - 1] = orderCount }

    private fun corner(x: Float, y: Float, u: Float, v: Float, colour: Int) {
        val i = cornerCount++ * 4
        corners[i] = x.toRawBits(); corners[i + 1] = y.toRawBits(); corners[i + 2] = (u * 65535f).toInt() or ((v * 65535f).toInt() shl 16); corners[i + 3] = colour
    }
    private fun square() {
        val n = cornerCount; val i = orderCount
        order[i] = n.toShort(); order[i + 1] = (n + 1).toShort(); order[i + 2] = (n + 2).toShort(); order[i + 3] = (n + 2).toShort(); order[i + 4] = (n + 1).toShort(); order[i + 5] = (n + 3).toShort()
        orderCount = i + 6
    }
    private val full get() = cornerCount + 4 > MOST_CORNERS

    /** [s] with its middle at (x, y). (ax, ay) goes from there to its right side. [tall] stretches it. */
    fun put(s: Sprite, x: Float, y: Float, ax: Float, ay: Float, colour: Int, tall: Float = s.tall) {
        if (full) return
        square(); val bx = -ay * tall; val by = ax * tall
        corner(x - ax - bx, y - ay - by, s.u0, s.v0, colour); corner(x + ax - bx, y + ay - by, s.u1, s.v0, colour)
        corner(x - ax + bx, y - ay + by, s.u0, s.v1, colour); corner(x + ax + bx, y + ay + by, s.u1, s.v1, colour)
    }

    /** A piece of tube from (x0, y0) to (x1, y1). The n's go from its middle to its edge at either end, and [from] and [to] are how far along the picture. */
    fun piece(s: Sprite, x0: Float, y0: Float, nx0: Float, ny0: Float, c0: Int, x1: Float, y1: Float, nx1: Float, ny1: Float, c1: Int, from: Float = 0f, to: Float = 1f) {
        if (full) return
        square(); val a = s.u0 + (s.u1 - s.u0) * from; val b = s.u0 + (s.u1 - s.u0) * to
        corner(x0 - nx0, y0 - ny0, a, s.v0, c0); corner(x1 - nx1, y1 - ny1, b, s.v0, c1)
        corner(x0 + nx0, y0 + ny0, a, s.v1, c0); corner(x1 + nx1, y1 + ny1, b, s.v1, c1)
    }

    /** A straight tube. */
    fun line(s: Sprite, x0: Float, y0: Float, x1: Float, y1: Float, half: Float, c: Int) {
        val d = kotlin.math.hypot(x1 - x0, y1 - y0); if (d < 0.001f) return
        val nx = -(y1 - y0) / d * half; val ny = (x1 - x0) / d * half
        piece(s, x0, y0, nx, ny, c, x1, y1, nx, ny, c)
    }

    /** A flat three-cornered patch. */
    fun patch(s: Sprite, x0: Float, y0: Float, c0: Int, x1: Float, y1: Float, x2: Float, y2: Float, c: Int) {
        if (full) return
        square(); val u = (s.u0 + s.u1) / 2; val v = (s.v0 + s.v1) / 2
        corner(x0, y0, u, v, c0); corner(x1, y1, u, v, c); corner(x2, y2, u, v, c); corner(x2, y2, u, v, c)
    }

    companion object {
        /** [rgb] at [alpha], ready for the graphics chip: red first, already dimmed. [add] adds light and hides nothing. */
        fun tint(rgb: Int, alpha: Float = 1f, add: Boolean = false): Int {
            val a = if (alpha < 0f) 0f else if (alpha > 1f) 1f else alpha
            val r = ((rgb shr 16 and 255) * a).toInt(); val g = ((rgb shr 8 and 255) * a).toInt(); val b = ((rgb and 255) * a).toInt()
            return r or (g shl 8) or (b shl 16) or ((if (add) 0 else (255 * a).toInt()) shl 24)
        }
        fun mix(a: Int, b: Int, k: Float): Int {
            val r = (a shr 16 and 255) + ((b shr 16 and 255) - (a shr 16 and 255)) * k; val g = (a shr 8 and 255) + ((b shr 8 and 255) - (a shr 8 and 255)) * k; val l = (a and 255) + ((b and 255) - (a and 255)) * k
            return (r.toInt() shl 16) or (g.toInt() shl 8) or l.toInt()
        }
    }
}
