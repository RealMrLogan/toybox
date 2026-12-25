package io.github.realmrlogan.dabblewing.scene

import android.graphics.Canvas
import android.graphics.Paint

/** A sheet of paint pulled into any shape: rows of points from the top down, column after column. Made once, and filled again every frame. */
class Mesh(private val rows: Int, columns: Int) {
    private val at = FloatArray(rows * columns * 2); private val tex = FloatArray(rows * columns * 2); private val tint = IntArray(rows * columns * 2)
    private val order = ShortArray(rows * columns * 6)
    private var n = 0; private var m = 0
    val columns get() = n / rows
    private val most = columns
    val full get() = this.columns >= most

    fun clear() { n = 0; m = 0 }
    /** Points of a column must come in order, [rows] of them. */
    fun point(x: Float, y: Float, u: Float, v: Float, colour: Int) { at[n * 2] = x; at[n * 2 + 1] = y; tex[n * 2] = u; tex[n * 2 + 1] = v; tint[n] = colour; n++ }
    /** Fills in between the last two columns. */
    fun join() {
        val b = n - rows; val a = b - rows
        for (r in 0 until rows - 1) { put(a + r); put(b + r); put(a + r + 1); put(b + r); put(b + r + 1); put(a + r + 1) }
    }
    private fun put(i: Int) { order[m++] = i.toShort() }
    fun draw(c: Canvas, p: Paint) { if (m > 0) c.drawVertices(Canvas.VertexMode.TRIANGLES, n * 2, at, 0, tex, 0, tint, 0, order, 0, m, p) }
}
