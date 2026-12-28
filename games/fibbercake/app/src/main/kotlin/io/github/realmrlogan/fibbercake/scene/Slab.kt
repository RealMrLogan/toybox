package io.github.realmrlogan.fibbercake.scene

import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Shader
import io.github.realmrlogan.fibbercake.play.Filling
import io.github.realmrlogan.fibbercake.play.SIDE
import io.github.realmrlogan.fibbercake.play.Shape
import kotlin.math.hypot
import kotlin.math.max
import kotlin.random.Random

/** Everything is seen from straight above, but its sides show as if it leaned: they go this way for each unit of height. */
const val LEAN_X = .34f; const val LEAN_Y = .94f
/** How high a cake stands, in units. */
const val HIGH = 84f

/** The picture of a cake, and what it's like inside, ready to be put on pieces of any shape. */
class CakeArt(val picture: Bitmap, filling: Filling) {
    private val k = picture.width / SIDE
    val top = Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG).apply { shader = BitmapShader(picture, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP).apply { setLocalMatrix(Matrix().apply { setScale(1 / k, 1 / k) }) } }
    /** Layers of sponge from the top down, and one white column beside them for sides that have a colour of their own. */
    val sides = Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG).apply { shader = BitmapShader(crumb(filling), Shader.TileMode.CLAMP, Shader.TileMode.CLAMP) }

    /** The colour just inside the edge, for the side below it. */
    fun edge(x: Float, y: Float): Int {
        val c = picture.getPixel((x * k).toInt().coerceIn(0, picture.width - 1), (y * k).toInt().coerceIn(0, picture.height - 1))
        return if (c ushr 24 < 200) 0xFF9A8070.toInt() else c
    }

    companion object {
        const val WIDE = 256; const val TALL = 64; const val WHITE = WIDE + 8f
        /** Sponge with its holes and crumbs, and smooth cream between. */
        fun crumb(f: Filling): Bitmap {
            val b = Bitmap.createBitmap(WIDE + 16, TALL, Bitmap.Config.ARGB_8888); val luck = Random(4); val n = f.layers.size; val row = FloatArray(WIDE)
            for (x in 0 until WIDE) row[x] = 1.6f * kotlin.math.sin(x * .098f) + 1.1f * kotlin.math.sin(x * .27f + 2)
            for (y in 0 until TALL) for (x in 0 until WIDE + 16) {
                if (x >= WIDE) { b.setPixel(x, y, -1); continue }
                val at = ((y - 6 + row[x]) / (TALL - 6f) * n)
                val i = at.toInt().coerceIn(0, n - 1); var c = f.layers[if (f == Filling.CHECKERS && x / 32 % 2 == 1) (i + 1) % n else i]
                var k = if (i % 2 == 0 || f.layers.size > 5) .93f + luck.nextFloat() * .12f - (if (luck.nextInt(14) == 0) .16f else 0f) else .98f + luck.nextFloat() * .03f
                if (y < 6) { c = 0xFFF6EA; k = 1f } // the sugar paste it is wrapped in
                if (y > TALL - 5) k *= .8f
                fun part(s: Int) = ((c shr s and 255) * k).toInt().coerceIn(0, 255) shl s
                b.setPixel(x, y, part(16) or part(8) or part(0) or (0xFF shl 24))
            }
            return b
        }
    }
}

/** One piece of cake as a solid thing: its top, and the sides that can be seen from here. Nothing is made while it's drawn. */
class Slab(val shape: Shape, private val art: CakeArt) {
    private val n = shape.n
    /** The top, from the middle of the piece, a little wider than the shape where the picture itself fades out. */
    private val ox = FloatArray(n); private val oy = FloatArray(n); private val tex = FloatArray(n * 2); private val top = FloatArray(n * 2)
    private val sx = FloatArray(n); private val sy = FloatArray(n)
    private val index = shape.triangles
    private val tint = IntArray(n); private val run = FloatArray(n)
    private val wall = FloatArray(n * 8); private val wallTex = FloatArray(n * 8); private val wallTint = IntArray(n * 8); private val order = IntArray(n); private val key = FloatArray(n); private var walls = 0
    private val wallIndex = ShortArray(n * 6) { i -> (i / 6 * 4 + CORNERS[i % 6]).toShort() }
    private val edges = FloatArray(n * 4); private var edge = 0
    private var angle = Float.NaN; private var tall = Float.NaN
    private val seam = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xE0FFF9EE.toInt(); strokeWidth = 3.2f; strokeCap = Paint.Cap.ROUND }
    private val shade = Paint().apply { color = 0x1C180A10 }

    init {
        var along = 0f
        for (i in 0 until n) {
            val h = (i + n - 1) % n; val j = (i + 1) % n
            var nx = 0f; var ny = 0f
            if (!shape.cut[h]) { val l = max(.01f, hypot(shape.x[i] - shape.x[h], shape.y[i] - shape.y[h])); nx += (shape.y[i] - shape.y[h]) / l; ny -= (shape.x[i] - shape.x[h]) / l }
            if (!shape.cut[i]) { val l = max(.01f, hypot(shape.x[j] - shape.x[i], shape.y[j] - shape.y[i])); nx += (shape.y[j] - shape.y[i]) / l; ny -= (shape.x[j] - shape.x[i]) / l }
            val l = max(1f, hypot(nx, ny)); nx /= l; ny /= l
            ox[i] = shape.x[i] - shape.cx + nx * 2.5f; oy[i] = shape.y[i] - shape.cy + ny * 2.5f; tex[i * 2] = shape.x[i] + nx * 2.5f; tex[i * 2 + 1] = shape.y[i] + ny * 2.5f
            sx[i] = shape.x[i] - shape.cx; sy[i] = shape.y[i] - shape.cy
            tint[i] = art.edge(shape.x[i] - nx * 13, shape.y[i] - ny * 13)
            run[i] = along; along += hypot(shape.x[j] - shape.x[i], shape.y[j] - shape.y[i])
        }
    }

    /** Turns it by [degrees] and makes it [high] units high. */
    fun pose(degrees: Float, high: Float = HIGH) {
        if (degrees == angle && high == tall) return
        angle = degrees; tall = high; val c = Shape.cos(degrees); val s = Shape.sin(degrees); val dx = LEAN_X * high; val dy = LEAN_Y * high
        for (i in 0 until n) { top[i * 2] = ox[i] * c - oy[i] * s; top[i * 2 + 1] = ox[i] * s + oy[i] * c }
        walls = 0; edge = 0
        for (i in 0 until n) {
            val j = (i + 1) % n; val ax = sx[i] * c - sy[i] * s; val ay = sx[i] * s + sy[i] * c; val bx = sx[j] * c - sy[j] * s; val by = sx[j] * s + sy[j] * c
            if (shape.cut[i]) { edges[edge++] = ax; edges[edge++] = ay; edges[edge++] = bx; edges[edge++] = by }
            if ((by - ay) * dx - (bx - ax) * dy <= 0) continue // it faces away
            var k = walls++; val d = (ax + bx) * LEAN_X + (ay + by) * LEAN_Y
            while (k > 0 && key[k - 1] > d) { key[k] = key[k - 1]; order[k] = order[k - 1]; k-- }
            key[k] = d; order[k] = i
        }
        for (w in 0 until walls) {
            val i = order[w]; val j = (i + 1) % n; val ax = sx[i] * c - sy[i] * s; val ay = sx[i] * s + sy[i] * c; val bx = sx[j] * c - sy[j] * s; val by = sx[j] * s + sy[j] * c; val o = w * 8
            wall[o] = ax; wall[o + 1] = ay; wall[o + 2] = bx; wall[o + 3] = by; wall[o + 4] = bx + dx; wall[o + 5] = by + dy; wall[o + 6] = ax + dx; wall[o + 7] = ay + dy
            val l = max(.01f, hypot(bx - ax, by - ay)); val right = max(0f, (by - ay) / l); val lit = 1 - .30f * right
            if (shape.cut[i]) {
                // The crumb isn't stretched: it starts again where the picture of it ends.
                val from = run[i] * .5f % (CakeArt.WIDE * .4f); val to = (from + l * .5f).coerceAtMost(CakeArt.WIDE - 1f)
                wallTex[o] = from; wallTex[o + 1] = .5f; wallTex[o + 2] = to; wallTex[o + 3] = .5f; wallTex[o + 4] = to; wallTex[o + 5] = CakeArt.TALL - .5f; wallTex[o + 6] = from; wallTex[o + 7] = CakeArt.TALL - .5f
                val g = grey(lit); for (q in 0 until 4) wallTint[w * 4 + q] = g
            } else {
                for (q in 0 until 4) { wallTex[o + q * 2] = CakeArt.WHITE + if (q == 0 || q == 3) -5f else 5f; /* not one point: that isn't drawn */ wallTex[o + q * 2 + 1] = if (q < 2) 1f else CakeArt.TALL - 1f }
                wallTint[w * 4] = dark(tint[i], lit * .80f); wallTint[w * 4 + 1] = dark(tint[j], lit * .80f); wallTint[w * 4 + 2] = dark(tint[j], lit * .50f); wallTint[w * 4 + 3] = dark(tint[i], lit * .50f)
            }
        }
    }

    private fun grey(k: Float): Int { val v = (255 * k).toInt(); return 0xFF shl 24 or (v shl 16) or (v shl 8) or v }
    private fun dark(c: Int, k: Float): Int = 0xFF shl 24 or (((c shr 16 and 255) * k).toInt() shl 16) or (((c shr 8 and 255) * k).toInt() shl 8) or ((c and 255) * k).toInt()

    /** Draws it with the middle of its top at [x], [y], [scale] pixels to a unit. [lifted]: how far it is above the table. */
    fun draw(c: Canvas, x: Float, y: Float, scale: Float, lifted: Float = 0f, shadow: Boolean = true) {
        c.save(); c.translate(x, y); c.scale(scale, scale)
        if (shadow) for (i in 0..3) {
            val k = tall * (1.06f + i * .07f) + lifted * (1f + i * .16f); c.save(); c.translate(k * LEAN_X * 1.1f, k * LEAN_Y); c.drawVertices(Canvas.VertexMode.TRIANGLES, n * 2, top, 0, null, 0, null, 0, index, 0, index.size, shade); c.restore()
        }
        if (walls > 0 && tall > 1f) c.drawVertices(Canvas.VertexMode.TRIANGLES, walls * 8, wall, 0, wallTex, 0, wallTint, 0, wallIndex, 0, walls * 6, art.sides)
        c.drawVertices(Canvas.VertexMode.TRIANGLES, n * 2, top, 0, tex, 0, null, 0, index, 0, index.size, art.top)
        if (edge > 0) c.drawLines(edges, 0, edge, seam)
        c.restore()
    }

    private companion object { val CORNERS = intArrayOf(0, 1, 2, 0, 2, 3) }
}
