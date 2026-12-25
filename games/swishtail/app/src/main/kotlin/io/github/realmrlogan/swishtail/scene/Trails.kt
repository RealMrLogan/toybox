package io.github.realmrlogan.swishtail.scene

import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Shader
import io.github.realmrlogan.swishtail.play.Brush
import kotlin.math.PI
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/** The colours of a brush from its old end to its wet end. One colour means the same all along. */
class Look(vararg val colours: Int, val onNight: Int = colours[0], val sparks: IntArray = IntArray(0))

fun lookOf(b: Brush) = when (b) {
    Brush.INK -> Look(0xFF15131A.toInt(), onNight = 0xFFF3F0FF.toInt())
    Brush.INDIGO -> Look(0xFF2F4AA8.toInt(), onNight = 0xFF8FA6FF.toInt())
    Brush.LEAF -> Look(0xFF4C9A3A.toInt())
    Brush.RED -> Look(0xFFD6301F.toInt())
    Brush.PLUM -> Look(0xFF7D3FA8.toInt(), onNight = 0xFFC08AF0.toInt())
    Brush.GOLD -> Look(0xFFE0A021.toInt(), 0xFFFFD84F.toInt(), sparks = intArrayOf(0xFFFFE27A.toInt()))
    Brush.SEA -> Look(0xFF3FD0C0.toInt(), 0xFF2F8FD8.toInt(), 0xFF2A5AC0.toInt())
    Brush.PETAL -> Look(0xFFFFC4DC.toInt(), 0xFFF27BA4.toInt(), sparks = intArrayOf(0xFFF7A8C0.toInt(), 0xFFFFD6E4.toInt()))
    Brush.FIREFLY -> Look(0xFFF7A823.toInt(), 0xFFFFF08A.toInt(), sparks = intArrayOf(0xFFFFF6B0.toInt(), 0xFFFFD34A.toInt()))
    Brush.RAINBOW -> Look(0xFF8A5AF0.toInt(), 0xFF3F9FE8.toInt(), 0xFF4CB84A.toInt(), 0xFFFFD23E.toInt(), 0xFFF7832A.toInt(), 0xFFE8402C.toInt())
    Brush.MOONLIGHT -> Look(0xFF7D8CF0.toInt(), 0xFFC9D8FF.toInt(), 0xFFFFFFFF.toInt(), sparks = intArrayOf(0xFFFFFFFF.toInt(), 0xFFBFD0FF.toInt()))
}

private const val POINTS = 40
private const val LASTS = 0.24f // seconds each bit of a stroke stays wet
private const val WIDE = 0.34f  // half the width of a stroke

/** The brush strokes that follow the fingers. Drawn as one textured strip each, so they cost next to nothing. */
class Trails(texture: Bitmap) {
    private class Trail { val x = FloatArray(POINTS); val y = FloatArray(POINTS); val age = FloatArray(POINTS); var head = 0; var size = 0; var wet = 1f }
    private val trails = Array(8) { Trail() }
    private val ofFinger = IntArray(4)
    private var next = 0
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply { shader = BitmapShader(texture, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP) }
    private val long = texture.width.toFloat(); private val tall = texture.height.toFloat()
    private val corners = FloatArray(POINTS * 4); private val places = FloatArray(POINTS * 4); private val colours = IntArray(POINTS * 2)
    var look = lookOf(Brush.INK)
    var night = false

    fun clear() { for (t in trails) t.size = 0 }

    fun start(finger: Int, x: Float, y: Float) {
        next = (next + 1) % trails.size
        ofFinger[finger] = next
        trails[next].run { size = 0; head = 0; wet = 1f }
        add(finger, x, y, 1f)
    }

    /** [ink] is how much the stroke has left, 0 to 1. */
    fun add(finger: Int, x: Float, y: Float, ink: Float) {
        val t = trails[ofFinger[finger]]
        t.wet = ink
        if (t.size > 0) { val l = (t.head + t.size - 1) % POINTS; if (hypot(x - t.x[l], y - t.y[l]) < 0.12f) return }
        if (t.size == POINTS) { t.head = (t.head + 1) % POINTS; t.size-- }
        val i = (t.head + t.size++) % POINTS
        t.x[i] = x; t.y[i] = y; t.age[i] = 0f
    }

    fun step(dt: Float) {
        for (t in trails) {
            for (i in 0 until t.size) t.age[(t.head + i) % POINTS] += dt
            while (t.size > 0 && t.age[t.head] > LASTS) { t.head = (t.head + 1) % POINTS; t.size-- }
        }
    }

    /** The canvas is in game units, with 0, 0 at the top in the middle. */
    fun draw(c: Canvas) { for (t in trails) if (t.size > 2) draw(c, t) }

    private fun draw(c: Canvas, t: Trail) {
        val n = t.size
        val dry = min(1f, t.wet * 2.5f) // it breaks up over the last part
        for (i in 0 until n) {
            val p = (t.head + i) % POINTS; val a = (t.head + max(0, i - 1)) % POINTS; val b = (t.head + min(n - 1, i + 1)) % POINTS
            val dx = t.x[b] - t.x[a]; val dy = t.y[b] - t.y[a]; val l = max(0.001f, hypot(dx, dy))
            val along = i / (n - 1f)
            val half = WIDE * sin(PI.toFloat() * (0.06f + 0.86f * along * along)) * (0.45f + 0.55f * dry)
            val nx = -dy / l * half; val ny = dx / l * half
            val k = i * 4
            corners[k] = t.x[p] + nx; corners[k + 1] = t.y[p] + ny; corners[k + 2] = t.x[p] - nx; corners[k + 3] = t.y[p] - ny
            val u = long * (0.12f + 0.86f * along) * (0.5f + 0.5f * dry)
            places[k] = u; places[k + 1] = 1f; places[k + 2] = u; places[k + 3] = tall - 1f
            val colour = colourAt(along)
            colours[i * 2] = colour; colours[i * 2 + 1] = colour
        }
        c.drawVertices(Canvas.VertexMode.TRIANGLE_STRIP, n * 4, corners, 0, places, 0, colours, 0, null, 0, 0, paint)
    }

    private fun colourAt(along: Float): Int {
        val s = look.colours
        if (s.size == 1) return if (night) look.onNight else s[0]
        val f = along * (s.size - 1); val i = min(s.size - 2, f.toInt()); val k = f - i
        fun part(shift: Int) = ((s[i] shr shift and 255) * (1 - k) + (s[i + 1] shr shift and 255) * k).toInt() shl shift
        return (255 shl 24) or part(16) or part(8) or part(0)
    }
}
