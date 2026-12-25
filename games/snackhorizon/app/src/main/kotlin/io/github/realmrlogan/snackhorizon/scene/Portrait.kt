package io.github.realmrlogan.snackhorizon.scene

import io.github.realmrlogan.gamekit.gl.Model
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

private const val YAW = 0.5
private const val PITCH = 0.5
private const val FINE = 2 // each pixel is the average of this many across and down
private const val MARGIN = 0.04f

/**
 * A still picture of [model], [size] pixels square, as ARGB pixels: clear where there is no model.
 * Drawn without OpenGL, so the collection book can make its pictures from the same models as the game.
 */
fun portrait(model: Model, size: Int): IntArray {
    val n = size * FINE
    val v = model.vertices
    val count = v.limit() / Model.STRIDE
    val x = FloatArray(count); val y = FloatArray(count); val depth = FloatArray(count)
    val r = FloatArray(count); val g = FloatArray(count); val b = FloatArray(count)
    val cy = cos(YAW).toFloat(); val sy = sin(YAW).toFloat()
    val cp = cos(PITCH).toFloat(); val sp = sin(PITCH).toFloat()
    for (i in 0 until count) {
        val at = i * Model.STRIDE
        val px = v.getFloat(at); val py = v.getFloat(at + 4); val pz = v.getFloat(at + 8)
        val tz = cy * pz - sy * px
        x[i] = cy * px + sy * pz
        y[i] = tz * sp - py * cp // down the picture
        depth[i] = py * sp + tz * cp
        // The same sun as the stage has, over the viewer's left shoulder.
        val nx = v.get(at + 12) / 127f; val ny = v.get(at + 13) / 127f; val nz = v.get(at + 14) / 127f
        val sun = max(0f, (-0.45f * (cy * nx + sy * nz) + ny + 0.55f * (cy * nz - sy * nx)) / SUN_LENGTH)
        val glow = (v.get(at + 19).toInt() and 255) / 255f
        val light = 0.42f + 0.7f * sun
        val shade = light + (1 - light) * glow
        r[i] = (v.get(at + 16).toInt() and 255) * shade
        g[i] = (v.get(at + 17).toInt() and 255) * shade
        b[i] = (v.get(at + 18).toInt() and 255) * shade
    }
    val left = x.min(); val top = y.min()
    val wide = x.max() - left; val high = y.max() - top
    val scale = n * (1 - 2 * MARGIN) / max(wide, high)
    for (i in 0 until count) {
        x[i] = (x[i] - left - wide / 2) * scale + n / 2f
        y[i] = (y[i] - top - high / 2) * scale + n / 2f
    }

    val fine = IntArray(n * n)
    val near = FloatArray(n * n) { Float.NEGATIVE_INFINITY }
    for (t in 0 until model.indexCount step 3) {
        val i = model.indices.getShort(2 * t).toInt() and 0xFFFF
        val j = model.indices.getShort(2 * t + 2).toInt() and 0xFFFF
        val k = model.indices.getShort(2 * t + 4).toInt() and 0xFFFF
        val area = (x[j] - x[i]) * (y[k] - y[i]) - (x[k] - x[i]) * (y[j] - y[i])
        if (area >= 0f) continue // facing away, or edge on
        for (row in max(0, floor(min(y[i], min(y[j], y[k]))).toInt())..min(n - 1, ceil(max(y[i], max(y[j], y[k]))).toInt())) {
            for (col in max(0, floor(min(x[i], min(x[j], x[k]))).toInt())..min(n - 1, ceil(max(x[i], max(x[j], x[k]))).toInt())) {
                val u = col + 0.5f; val w = row + 0.5f
                val a = ((x[j] - u) * (y[k] - w) - (x[k] - u) * (y[j] - w)) / area
                val c = ((x[k] - u) * (y[i] - w) - (x[i] - u) * (y[k] - w)) / area
                val e = 1 - a - c
                if (a < 0f || c < 0f || e < 0f) continue
                val at = row * n + col
                val d = a * depth[i] + c * depth[j] + e * depth[k]
                if (d <= near[at]) continue
                near[at] = d
                fine[at] = OPAQUE or
                    (channel(a * r[i] + c * r[j] + e * r[k]) shl 16) or
                    (channel(a * g[i] + c * g[j] + e * g[k]) shl 8) or
                    channel(a * b[i] + c * b[j] + e * b[k])
            }
        }
    }
    return IntArray(size * size) { average(fine, n, it % size * FINE, it / size * FINE) }
}

private val SUN_LENGTH = sqrt(0.45f * 0.45f + 1f + 0.55f * 0.55f)
private const val OPAQUE = 0xFF shl 24

private fun channel(v: Float) = v.toInt().coerceIn(0, 255)

private fun average(fine: IntArray, n: Int, x: Int, y: Int): Int {
    var hit = 0; var r = 0; var g = 0; var b = 0
    for (j in 0 until FINE) for (i in 0 until FINE) {
        val c = fine[(y + j) * n + x + i]
        if (c == 0) continue
        hit++
        r += c shr 16 and 255; g += c shr 8 and 255; b += c and 255
    }
    if (hit == 0) return 0
    return (255 * hit / (FINE * FINE) shl 24) or (r / hit shl 16) or (g / hit shl 8) or (b / hit)
}
