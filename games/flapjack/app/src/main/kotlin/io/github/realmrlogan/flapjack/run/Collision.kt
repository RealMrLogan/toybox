package io.github.realmrlogan.flapjack.run

/** Circle vs the two pipe rectangles (above gapTop, below gapBot). */
fun hits(cx: Float, cy: Float, r: Float, px: Float, pw: Float, gapTop: Float, gapBot: Float): Boolean {
    val dx = cx - cx.coerceIn(px, px + pw)
    val dyTop = maxOf(0f, cy - gapTop)
    val dyBot = maxOf(0f, gapBot - cy)
    val r2 = r * r - dx * dx
    return dyTop * dyTop < r2 || dyBot * dyBot < r2
}

/** Point on the pipe closest to the ball centre: where the hit happened. Writes into out[0..1]. */
fun contact(cx: Float, cy: Float, px: Float, pw: Float, gapTop: Float, gapBot: Float, out: FloatArray) {
    out[0] = cx.coerceIn(px, px + pw)
    out[1] = if (cy < (gapTop + gapBot) / 2) minOf(cy, gapTop) else maxOf(cy, gapBot)
}

/** Circle vs circle. */
fun overlaps(ax: Float, ay: Float, ar: Float, bx: Float, by: Float, br: Float): Boolean {
    val dx = ax - bx
    val dy = ay - by
    val r = ar + br
    return dx * dx + dy * dy < r * r
}
