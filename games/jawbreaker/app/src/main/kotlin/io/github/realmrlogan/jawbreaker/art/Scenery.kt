package io.github.realmrlogan.jawbreaker.art

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.Shader
import io.github.realmrlogan.jawbreaker.run.Theme
import io.github.realmrlogan.jawbreaker.run.Track
import kotlin.math.floor
import kotlin.random.Random

private const val FAR_SPEED = 0.08f
private const val NEAR_SPEED = 0.3f

/** The colours of one world. The far skyline takes [far]; what stands closer takes the three [near] shades. */
private class Look(
    val sky: IntArray, val sun: IntArray, val sunX: Float, val sunY: Float,
    val far: Int, val lamp: Int, val near: IntArray,
    val dirt: Int, val buried: IntArray, val rail: Int,
)

private fun lookOf(theme: Theme) = when (theme) {
    Theme.SCRAPYARD -> Look( // dusk
        colors(0xFF2B2A33, 0xFF7A4632, 0xFFE08A45), colors(0xFFFFE2A6, 0x88FFB45E, 0x00FF9040), 0.68f, 0.5f,
        0xFF5E3B34.toInt(), 0xFFFFC070.toInt(), colors(0xFF38292A, 0xFF433030, 0xFF302426),
        Metal.IRON, colors(0xFF2E343B, 0xFF3A2A22, 0xFF1B1E22), Metal.GUN_LIGHT,
    )
    Theme.FOUNDRY -> Look( // inside, lit from below by the furnaces
        colors(0xFF15100F, 0xFF3A1614, 0xFF8E2C14), colors(0xFFFF9A3C, 0x66FF5A1E, 0x00FF4010), 0.4f, 0.78f,
        0xFF4A1D18.toInt(), 0xFFFFB03C.toInt(), colors(0xFF241415, 0xFF321B1A, 0xFF1C0F10),
        0xFF1D1819.toInt(), colors(0xFF33282A, 0xFF4A231A, 0xFF141011), 0xFF7A6A66.toInt(),
    )
    Theme.DEPOT -> Look( // a clear cold night
        colors(0xFF0E1626, 0xFF22384F, 0xFF55778C), colors(0xFFF2F6E8, 0x44C8DCE8, 0x00A0C0D8), 0.78f, 0.24f,
        0xFF2C4557.toInt(), 0xFFFFD98A.toInt(), colors(0xFF1B2A36, 0xFF243745, 0xFF15212B),
        0xFF20262D.toInt(), colors(0xFF323C46, 0xFF3D3328, 0xFF171B20), 0xFF7F8D99.toInt(),
    )
    Theme.REFINERY -> Look( // a sour green dawn
        colors(0xFF1C2B2B, 0xFF4E6B52, 0xFFC9BE6A), colors(0xFFFFF6C0, 0x77E6D878, 0x00D0C860), 0.55f, 0.56f,
        0xFF3D5647.toInt(), 0xFFFFE08A.toInt(), colors(0xFF22332C, 0xFF2C4138, 0xFF1A2822),
        0xFF20282A.toInt(), colors(0xFF33403F, 0xFF3F3A24, 0xFF161C1D), 0xFF74857C.toInt(),
    )
    Theme.SHIPYARD -> Look( // a bright cold morning by the sea
        colors(0xFF3F6E8C, 0xFF86B4C0, 0xFFF0DDB4), colors(0xFFFFFBEA, 0x88FFF0C8, 0x00FFE8B8), 0.3f, 0.42f,
        0xFF557F92.toInt(), 0xFFFFE9B0.toInt(), colors(0xFF2C4B5C, 0xFF8A4438, 0xFF23404F),
        0xFF232C33.toInt(), colors(0xFF374650, 0xFF5A3426, 0xFF192026), 0xFF8CA0AB.toInt(),
    )
    Theme.MOON -> Look( // black sky, and the Earth where the sun would be
        colors(0xFF07070F, 0xFF12122A, 0xFF2A2748), colors(0xFF7CC4EE, 0x334E8FD0, 0x003A6CB0), 0.74f, 0.26f,
        0xFF45425F.toInt(), 0xFF8FF0E0.toInt(), colors(0xFF33304A, 0xFF434060, 0xFF282540),
        0xFF2A2836.toInt(), colors(0xFF3D3A4E, 0xFF4B4562, 0xFF1D1B28), 0xFF9C98B4.toInt(),
    )
    Theme.ICE -> Look( // a pale polar evening
        colors(0xFF35557A, 0xFF7FA8C4, 0xFFF3D3D0), colors(0xFFFFF4E6, 0x88FFD9C8, 0x00FFC8B8), 0.62f, 0.6f,
        0xFF6F93AE.toInt(), 0xFFFFE6B0.toInt(), colors(0xFF3F6480, 0xFF527A96, 0xFF335468),
        0xFF2C3E4C.toInt(), colors(0xFF486274, 0xFF3A5262, 0xFF1F2E3A), 0xFFB9D2DE.toInt(),
    )
    Theme.POWER -> Look( // a violet thunderstorm
        colors(0xFF120F24, 0xFF33285A, 0xFF7A5590), colors(0xFFC9B6FF, 0x446A4FB0, 0x00503890), 0.32f, 0.3f,
        0xFF463A70.toInt(), 0xFF8FD8FF.toInt(), colors(0xFF1E1834, 0xFF2B2348, 0xFF171228),
        0xFF1C1A28.toInt(), colors(0xFF332F48, 0xFF4A3322, 0xFF12101C), 0xFF8780A8.toInt(),
    )
}

private fun colors(vararg argb: Long) = IntArray(argb.size) { argb[it].toInt() }

/** What is behind and under the machines. The skyline is painted once into tiles that slide at two speeds. */
class Scenery(private val w: Int, private val h: Int, private val theme: Theme = Theme.SCRAPYARD, /** See [Sprite]. */ scale: Float = 0f) {
    private val look = lookOf(theme)
    private val sky = shaded().apply {
        shader = LinearGradient(0f, 0f, 0f, h * 0.85f, look.sky, floatArrayOf(0f, 0.55f, 1f), Shader.TileMode.CLAMP)
    }
    private val sun = shaded().apply {
        shader = RadialGradient(w * look.sunX, h * look.sunY, h * if (theme == Theme.DEPOT || theme == Theme.MOON) 0.24f else 0.42f, look.sun, floatArrayOf(0.22f, 0.3f, 1f), Shader.TileMode.CLAMP)
    }
    private val tileW = h * 2 // at least one more tile than the screen is wide is drawn
    private val far = Skyline(when (theme) { Theme.FOUNDRY -> ::paintFurnaces; Theme.MOON -> ::paintCraters; Theme.POWER -> ::paintTowers; else -> ::paintWorks })
    private val near = Skyline(when (theme) {
        Theme.SCRAPYARD -> ::paintHeaps
        Theme.FOUNDRY -> ::paintMoulds
        Theme.DEPOT -> ::paintWagons
        Theme.REFINERY -> ::paintPipes
        Theme.SHIPYARD -> ::paintHulls
        Theme.MOON -> ::paintDomes
        Theme.ICE -> ::paintIcehouses
        Theme.POWER -> ::paintPylons
    })
    private val bitmapPaint = Paint(Paint.FILTER_BITMAP_FLAG)

    private val soil = FloatArray(4 * (MOST_STEPS + 1))
    private val crusts = FloatArray(4 * MOST_STEPS); private val rails = FloatArray(4 * MOST_STEPS); private val shines = FloatArray(4 * MOST_STEPS)
    private val dirt = solid(look.dirt)
    private val crust = line(Metal.SOOT, 0.42f).apply { strokeCap = Paint.Cap.BUTT }
    private val rail = line(look.rail, 0.2f).apply { strokeCap = Paint.Cap.BUTT }
    private val shine = line(fade(Metal.STEEL_LIGHT, 0.6f), 0.05f).apply { strokeCap = Paint.Cap.BUTT }
    private val buried = look.buried.map(::solid)
    private val rivet = line(Metal.STEEL, 0.11f); private val rivets = FloatArray(2 * MOST_STEPS)
    private val cogs = cog(0.8f, 10, 0.2f)
    private val oldCogs = buried.map { p -> Sprite.round(0.85f, scale) { it.drawPath(cogs, p); it.drawCircle(0f, 0f, 0.3f, dirt) } }
    private val pole = line(Metal.IRON, 0.16f)
    private val flagA = solid(Metal.YELLOW); private val flagB = solid(Metal.SOOT)

    /** One tile, without the empty air above it. Below [solid] nothing shows through, so whatever is behind needn't be drawn there. */
    private inner class Skyline(paint: (Canvas, Float, Float) -> Unit) {
        val top: Int; val solid: Int; private val tile: Bitmap
        init {
            val all = Bitmap.createBitmap(tileW, h, Bitmap.Config.ARGB_8888); paint(Canvas(all), tileW.toFloat(), h.toFloat())
            val row = IntArray(tileW)
            fun row(y: Int) = row.also { all.getPixels(it, 0, tileW, 0, y, tileW, 1) }
            var y = 0
            while (y < h - 1 && row(y).all { it == 0 }) y++
            top = y; y = h
            while (y > top + 1 && row(y - 1).all { it ushr 24 == 255 }) y--
            solid = y
            tile = if (top == 0) all else Bitmap.createBitmap(all, 0, top, tileW, h - top).also { all.recycle() }
            tile.prepareToDraw()
        }

        fun draw(c: Canvas, offset: Float, until: Int) {
            if (until <= top) return
            c.save(); c.clipRect(0, top, w, until)
            var x = -(offset - floor(offset / tileW) * tileW)
            while (x < w) { c.drawBitmap(tile, x, top.toFloat(), bitmapPaint); x += tileW }
            c.restore()
        }
    }

    /** Sky and sun don't move, so they are one picture without any see-through parts, which is the cheapest thing to fill a screen with. */
    private val heaven: Bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).also {
        val c = Canvas(it)
        c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), sky)
        c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), sun)
        it.setHasAlpha(false)
        it.prepareToDraw()
    }

    /** Each layer stops where the one in front hides it, and all of them at [until], because painting what nobody sees is what slows a tablet down most. */
    fun drawBackdrop(c: Canvas, cameraX: Float, metre: Float, until: Int = h) {
        c.save(); c.clipRect(0, 0, w, minOf(until, far.solid)); c.drawBitmap(heaven, 0f, 0f, null); c.restore()
        far.draw(c, cameraX * metre * FAR_SPEED, minOf(until, near.solid))
        near.draw(c, cameraX * metre * NEAR_SPEED, until)
    }

    /** The pixel row from which the ground covers the whole width, when [top] is the world height at the top of the screen. */
    fun hiddenBelow(track: Track, left: Float, right: Float, top: Float, metre: Float): Int {
        var lowest = -Float.MAX_VALUE; var x = left
        while (x < right + STEP) { lowest = maxOf(lowest, track.groundY(x)); x += STEP }
        return ((lowest + 0.3f - top) * metre).toInt().coerceIn(0, h)
    }

    /** In world metres, covering [left]..[right] down to [bottom]. */
    fun drawGround(c: Canvas, track: Track, left: Float, right: Float, bottom: Float) {
        // A strip of triangles and batches of lines: a device draws those much faster than one path this wide that changes every frame.
        val first = floor(left / STEP) * STEP
        val n = minOf(MOST_STEPS, ((right - first) / STEP).toInt() + 2)
        for (i in 0..n) {
            val at = first + i * STEP; val y = track.groundY(at)
            soil[4 * i] = at; soil[4 * i + 1] = y + 0.2f; soil[4 * i + 2] = at; soil[4 * i + 3] = bottom
            if (i > 0) { segment(crusts, i - 1, at, y + 0.2f); segment(rails, i - 1, at, y + 0.12f); segment(shines, i - 1, at, y + 0.03f) }
            if (i < n) { begin(crusts, i, at, y + 0.2f); begin(rails, i, at, y + 0.12f); begin(shines, i, at, y + 0.03f) }
        }
        c.drawLines(crusts, 0, 4 * n, crust)
        c.drawVertices(Canvas.VertexMode.TRIANGLE_STRIP, 4 * (n + 1), soil, 0, null, 0, null, 0, null, 0, 0, dirt)

        // Scrap pressed into the ground, always the same piece at the same place.
        var i = floor(left / 2.2f).toInt() - 1
        while (i * 2.2f < right + 2) {
            val seed = (i * 7919) and 0x7FFFFFFF
            val px = i * 2.2f + (seed % 13) * 0.1f
            val py = track.groundY(px) + 1.9f + (seed % 7) * 0.55f
            val paint = buried[seed % 3]
            c.save(); c.translate(px, py); c.rotate((seed % 360).toFloat())
            when (seed % 4) {
                0 -> oldCogs[seed % 3].draw(c)
                1 -> c.drawRect(-1.1f, -0.16f, 1.1f, 0.16f, paint)
                2 -> { c.drawCircle(0f, 0f, 0.62f, paint); c.drawCircle(0f, 0f, 0.32f, dirt) }
                else -> c.drawRect(-0.6f, -0.5f, 0.6f, 0.5f, paint)
            }
            c.restore()
            i++
        }

        // Steel plating along the top, riveted every couple of metres.
        c.drawLines(rails, 0, 4 * n, rail)
        c.drawLines(shines, 0, 4 * n, shine)
        var x = floor(left / 1.5f) * 1.5f
        var many = 0
        while (x < right && many < rivets.size) { rivets[many++] = x; rivets[many++] = track.groundY(x) + 0.13f; x += 1.5f }
        c.drawPoints(rivets, 0, many, rivet)
    }

    private fun begin(lines: FloatArray, i: Int, x: Float, y: Float) { lines[4 * i] = x; lines[4 * i + 1] = y }
    /** Ends a little further on, so that there is no gap where two meet. */
    private fun segment(lines: FloatArray, i: Int, x: Float, y: Float) { lines[4 * i + 2] = x + 0.02f; lines[4 * i + 3] = y }

    /** The finish: a gantry with a chequered sign. */
    fun drawFinish(c: Canvas, track: Track) {
        val x = track.finishX; val y = track.groundY(x)
        for (k in 0..1) c.drawLine(x + k * 0.8f, y, x + k * 0.8f, y - 5.4f, pole)
        for (k in 0 until 6) c.drawLine(x, y - k * 0.9f, x + 0.8f, y - (k + 1) * 0.9f, pole)
        for (row in 0 until 3) for (col in 0 until 7) {
            val fx = x - 1.7f + col * 0.6f; val fy = y - 6.6f + row * 0.5f
            c.drawRect(fx, fy, fx + 0.6f, fy + 0.5f, if ((row + col) % 2 == 0) flagA else flagB)
        }
    }

    /** Chimneys, tanks, cranes and sheds. The refinery gets more tanks, the depot more cranes. */
    private fun paintWorks(c: Canvas, w: Float, h: Float) {
        val rnd = Random(4)
        val p = solid(look.far); val thin = line(look.far, h * 0.006f)
        val lamp = solid(look.lamp)
        val picks = when (theme) { Theme.REFINERY -> intArrayOf(0, 1, 1, 0); Theme.DEPOT -> intArrayOf(2, 3, 2, 1); Theme.SHIPYARD -> intArrayOf(2, 2, 3, 2); else -> intArrayOf(0, 1, 2, 3) }
        val base = h * 0.74f
        c.drawRect(0f, base, w, h, p)
        var x = h * 0.02f
        while (x < w - h * 0.2f) {
            val tall = h * (0.16f + rnd.nextFloat() * 0.24f)
            when (picks[rnd.nextInt(4)]) {
                0 -> { // chimney
                    c.drawPath(polygon(x, base, x + h * 0.015f, base - tall * 1.25f, x + h * 0.045f, base - tall * 1.25f, x + h * 0.06f, base), p)
                    c.drawCircle(x + h * 0.03f, base - tall * 1.25f, h * 0.005f, lamp)
                    x += h * 0.09f
                }
                1 -> { // storage tank
                    c.drawRoundRect(x, base - tall * 0.6f, x + h * 0.17f, base + 9, h * 0.03f, h * 0.03f, p)
                    c.drawLine(x, base - tall * 0.7f, x + h * 0.17f, base - tall * 0.7f, thin)
                    c.drawLine(x + h * 0.02f, base - tall * 0.7f, x + h * 0.02f, base - tall * 0.5f, thin)
                    c.drawLine(x + h * 0.15f, base - tall * 0.7f, x + h * 0.15f, base - tall * 0.5f, thin)
                    x += h * 0.2f
                }
                2 -> { // crane
                    val top = base - tall * 1.3f
                    c.drawLine(x + h * 0.06f, base, x + h * 0.06f, top, thin); c.drawLine(x + h * 0.09f, base, x + h * 0.09f, top, thin)
                    var y = base
                    while (y > top) { c.drawLine(x + h * 0.06f, y, x + h * 0.09f, y - h * 0.03f, thin); y -= h * 0.03f }
                    c.drawRect(x - h * 0.06f, top - h * 0.012f, x + h * 0.22f, top + h * 0.004f, p)
                    c.drawLine(x + h * 0.19f, top, x + h * 0.19f, top + tall * 0.4f, thin)
                    c.drawCircle(x + h * 0.075f, top - h * 0.018f, h * 0.005f, lamp)
                    x += h * 0.25f
                }
                else -> { // works with a saw-tooth roof
                    for (k in 0 until 3) {
                        val sx = x + k * h * 0.07f
                        c.drawPath(polygon(sx, base, sx, base - tall * 0.65f, sx + h * 0.07f, base - tall * 0.45f, sx + h * 0.07f, base), p)
                        c.drawRect(sx + h * 0.02f, base - tall * 0.3f, sx + h * 0.045f, base - tall * 0.22f, lamp)
                    }
                    x += h * 0.24f
                }
            }
        }
    }

    /** The foundry hall: a row of blast furnaces under a trussed roof, each with a glowing mouth. */
    private fun paintFurnaces(c: Canvas, w: Float, h: Float) {
        val p = solid(look.far); val thin = line(look.far, h * 0.008f); val lamp = solid(look.lamp); val halo = solid(fade(look.lamp, 0.15f))
        val base = h * 0.78f
        c.drawRect(0f, base, w, h, p)
        c.drawRect(0f, h * 0.1f, w, h * 0.125f, p); c.drawRect(0f, h * 0.2f, w, h * 0.21f, p)
        val bay = w / 16
        for (i in 0 until 16) { c.drawLine(i * bay, h * 0.12f, (i + 0.5f) * bay, h * 0.2f, thin); c.drawLine((i + 0.5f) * bay, h * 0.2f, (i + 1) * bay, h * 0.12f, thin) }
        for (i in 0 until 4) {
            val x = w * (i + 0.5f) / 4; val s = h * (0.9f + 0.18f * (i % 3))
            c.drawRect(x - w / 8 - h * 0.012f, h * 0.12f, x - w / 8 + h * 0.012f, base, p)
            c.drawPath(polygon(x - s * 0.11f, base, x - s * 0.14f, base - s * 0.16f, x - s * 0.06f, base - s * 0.34f, x + s * 0.06f, base - s * 0.34f, x + s * 0.14f, base - s * 0.16f, x + s * 0.11f, base), p)
            c.drawRect(x - s * 0.02f, h * 0.2f, x + s * 0.02f, base - s * 0.3f, p)
            c.drawLine(x + s * 0.05f, base - s * 0.3f, x + s * 0.2f, base - s * 0.3f, thin); c.drawLine(x + s * 0.2f, base - s * 0.3f, x + s * 0.2f, base, thin)
            c.drawCircle(x, base - s * 0.07f, s * 0.11f, halo); c.drawCircle(x, base - s * 0.07f, s * 0.035f, lamp); c.drawRect(x - s * 0.035f, base - s * 0.07f, x + s * 0.035f, base, lamp)
        }
    }

    /** Stacked ingots, casting moulds and chains with hooks. */
    private fun paintMoulds(c: Canvas, w: Float, h: Float) {
        val shades = look.near.map(::solid); val chain = line(look.near[1], h * 0.008f); val warm = solid(0xFF7A2A14.toInt())
        val base = h * 0.86f
        c.drawRect(0f, base, w, h, shades[0])
        val s = h * 0.05f
        for (k in 0 until 4) {
            val x = w * (0.06f + k * 0.25f)
            if (k % 2 == 0) for (row in 0 until 4) for (i in 0 until 4 - row) {
                val ix = x + (i + row * 0.5f) * s * 1.9f; val iy = base - (row + 1) * s * 0.8f
                c.drawPath(polygon(ix, iy + s * 0.8f, ix + s * 0.2f, iy, ix + s * 1.6f, iy, ix + s * 1.8f, iy + s * 0.8f), if (row == 3) warm else shades[(i + row) % 3])
            } else {
                c.drawPath(polygon(x, base, x - s * 0.3f, base - s * 2, x + s * 4.3f, base - s * 2, x + s * 4, base), shades[1])
                c.drawRect(x + s * 0.1f, base - s * 2f, x + s * 3.9f, base - s * 1.75f, warm)
            }
            val cx = x + w * 0.17f; val long = h * (0.24f + 0.1f * (k % 3))
            c.drawLine(cx, 0f, cx, long, chain); c.drawCircle(cx, long + h * 0.02f, h * 0.02f, line(look.near[1], h * 0.012f))
        }
    }

    /** Goods wagons standing on a siding, and signals. */
    private fun paintWagons(c: Canvas, w: Float, h: Float) {
        val shades = look.near.map(::solid); val post = line(look.near[0], h * 0.01f)
        val base = h * 0.85f; val wagon = w / 5
        c.drawRect(0f, base, w, h, shades[0])
        for (i in 0 until 5) {
            val x = i * wagon; val p = shades[1 + i % 2]
            for (k in 0..3) c.drawCircle(x + wagon * (0.16f + 0.1f * (k % 2) + 0.55f * (k / 2)), base - h * 0.012f, h * 0.02f, shades[0])
            c.drawRect(x, base - h * 0.045f, x + wagon, base - h * 0.03f, shades[0])
            when (i % 3) {
                0 -> { c.drawRect(x + wagon * 0.06f, base - h * 0.17f, x + wagon * 0.94f, base - h * 0.04f, p); for (k in 1 until 8) c.drawRect(x + wagon * (0.06f + 0.11f * k), base - h * 0.16f, x + wagon * (0.07f + 0.11f * k), base - h * 0.05f, shades[0]) }
                1 -> { c.drawRoundRect(x + wagon * 0.08f, base - h * 0.15f, x + wagon * 0.92f, base - h * 0.035f, h * 0.05f, h * 0.05f, p); c.drawRect(x + wagon * 0.46f, base - h * 0.175f, x + wagon * 0.54f, base - h * 0.14f, p) }
                else -> { c.drawPath(polygon(x + wagon * 0.05f, base - h * 0.12f, x + wagon * 0.95f, base - h * 0.12f, x + wagon * 0.88f, base - h * 0.04f, x + wagon * 0.12f, base - h * 0.04f), p); for (k in 0 until 6) c.drawCircle(x + wagon * (0.18f + 0.13f * k), base - h * 0.12f, h * 0.025f, p) }
            }
            if (i % 2 == 0) { // signal
                c.drawLine(x, base, x, base - h * 0.34f, post); c.drawRect(x, base - h * 0.34f, x + h * 0.09f, base - h * 0.32f, shades[1])
                c.drawCircle(x, base - h * 0.3f, h * 0.013f, solid(if (i == 0) Metal.HOT else Metal.GREEN))
            }
        }
    }

    /** Racks of pipes with valves, and round tanks behind them. */
    private fun paintPipes(c: Canvas, w: Float, h: Float) {
        val shades = look.near.map(::solid); val pipe = line(look.near[1], h * 0.022f); val thin = line(look.near[2], h * 0.012f)
        val base = h * 0.86f
        c.drawRect(0f, base, w, h, shades[0])
        for (k in 0 until 4) { val x = w * (k + 0.5f) / 4; val r = h * (0.07f + 0.02f * (k % 2)); c.drawCircle(x, base - r * 1.25f, r, shades[0]); c.drawLine(x - r * 0.7f, base, x - r * 0.7f, base - r, thin); c.drawLine(x + r * 0.7f, base, x + r * 0.7f, base - r, thin) }
        for (row in 0 until 3) c.drawLine(0f, base - h * (0.03f + 0.04f * row), w, base - h * (0.03f + 0.04f * row), pipe)
        for (k in 0 until 8) {
            val x = w * k / 8
            c.drawLine(x, base, x, base - h * 0.15f, thin)
            if (k % 2 == 1) { val v = x + w / 16; c.drawLine(v, base - h * 0.11f, v, base - h * 0.16f, thin); c.drawPath(Path().apply { addPath(cog(h * 0.026f, 8, h * 0.006f), v, base - h * 0.17f) }, solid(0xFF7A3427.toInt())) }
        }
    }

    /** Ships on their slips, held up by props, one of them still only ribs. */
    private fun paintHulls(c: Canvas, w: Float, h: Float) {
        val shades = look.near.map(::solid); val prop = line(look.near[2], h * 0.012f); val rib = line(look.near[0], h * 0.014f)
        val base = h * 0.86f
        c.drawRect(0f, base, w, h, shades[0])
        for (k in 0 until 3) {
            val x = w * (0.02f + k / 3f); val long = w * 0.27f; val tall = h * 0.24f
            for (i in 0..3) c.drawLine(x + long * (0.2f + 0.2f * i), base, x + long * (0.2f + 0.2f * i), base - h * 0.06f, prop)
            if (k == 1) {
                c.drawLine(x + long * 0.1f, base - h * 0.05f, x + long * 0.9f, base - h * 0.05f, rib)
                for (i in 0 until 9) { val rx = x + long * (0.12f + 0.095f * i); c.drawLine(rx, base - h * 0.05f, rx - h * 0.012f, base - tall, rib) }
                c.drawLine(x + long * 0.08f, base - tall * 0.8f, x + long * 0.92f, base - tall * 0.8f, rib)
                continue
            }
            c.drawPath(polygon(x, base - tall, x + long, base - tall, x + long * 0.9f, base - h * 0.05f, x + long * 0.12f, base - h * 0.05f), shades[2])
            c.drawPath(polygon(x + long * 0.06f, base - tall * 0.5f, x + long * 0.945f, base - tall * 0.5f, x + long * 0.9f, base - h * 0.05f, x + long * 0.12f, base - h * 0.05f), shades[1])
            c.drawRect(x + long * 0.12f, base - tall - h * 0.07f, x + long * 0.38f, base - tall, shades[0]); c.drawRect(x + long * 0.2f, base - tall - h * 0.14f, x + long * 0.27f, base - tall, shades[1])
            for (i in 0 until 6) c.drawCircle(x + long * (0.2f + 0.12f * i), base - tall * 0.75f, h * 0.009f, solid(look.lamp))
        }
    }

    /** Stars over a rim of low mountains. */
    private fun paintCraters(c: Canvas, w: Float, h: Float) {
        val rnd = Random(9); val p = solid(look.far); val star = solid(0xFFE8ECFF.toInt()); val dark = solid(0xFF35324C.toInt())
        repeat(120) { star.alpha = 90 + rnd.nextInt(160); c.drawCircle(rnd.nextFloat() * w, rnd.nextFloat() * h * 0.62f, h * (0.0012f + rnd.nextFloat() * 0.0022f), star) }
        val base = h * 0.78f
        c.drawRect(0f, base, w, h, p)
        for (k in 0 until 7) {
            val x = w * k / 7; val s = w / 7; val tall = h * (0.05f + rnd.nextFloat() * 0.12f)
            c.drawPath(polygon(x, base + 2, x + s * 0.3f, base - tall, x + s * 0.42f, base - tall * 0.85f, x + s * 0.62f, base - tall * 1.05f, x + s, base + 2), p)
            c.drawOval(x + s * 0.2f, base + h * 0.02f, x + s * 0.7f, base + h * 0.04f, dark)
        }
    }

    /** Mining domes with lit windows, dishes, and boulders. */
    private fun paintDomes(c: Canvas, w: Float, h: Float) {
        val rnd = Random(5); val shades = look.near.map(::solid); val lamp = solid(look.lamp); val pole = line(look.near[1], h * 0.01f)
        val base = h * 0.86f
        c.drawRect(0f, base, w, h, shades[0])
        for (k in 0 until 4) {
            val x = w * (k + 0.4f) / 4; val r = h * (0.1f + 0.03f * (k % 2))
            if (k % 2 == 0) {
                c.drawArc(x - r, base - r, x + r, base + r, 180f, 180f, true, shades[1]); c.drawRect(x - r * 1.1f, base - r * 0.12f, x + r * 1.1f, base, shades[2])
                for (i in 0 until 4) c.drawRect(x - r * 0.6f + i * r * 0.32f, base - r * 0.42f, x - r * 0.42f + i * r * 0.32f, base - r * 0.24f, lamp)
                c.drawRect(x + r, base - r * 0.35f, x + r * 2f, base - r * 0.12f, shades[1])
            } else {
                c.drawLine(x, base, x, base - r * 1.3f, pole)
                c.save(); c.translate(x, base - r * 1.4f); c.rotate(-35f); c.drawArc(-r * 0.7f, -r * 0.5f, r * 0.7f, r * 0.5f, 0f, 180f, true, shades[1]); c.drawLine(0f, 0f, 0f, -r * 0.45f, pole); c.restore()
                c.drawCircle(x, base - r * 1.95f, h * 0.006f, lamp)
            }
            repeat(4) { val bx = x + r * (1.2f + rnd.nextFloat() * 2); val s = h * (0.01f + rnd.nextFloat() * 0.025f); c.drawPath(polygon(bx - s, base + 2, bx - s * 0.6f, base - s, bx + s * 0.4f, base - s * 1.2f, bx + s, base + 2), shades[1 + it % 2]) }
        }
    }

    /** Sheds under thick snow, ice blocks on sledges, and firs. */
    private fun paintIcehouses(c: Canvas, w: Float, h: Float) {
        val shades = look.near.map(::solid); val snow = solid(0xFFD5E6EE.toInt()); val ice = solid(0xFF8FC4D8.toInt()); val iceLight = solid(0xFFB9E2EE.toInt()); val lamp = solid(look.lamp)
        val base = h * 0.86f
        c.drawRect(0f, base, w, h, shades[0]); c.drawRect(0f, base - h * 0.008f, w, base + h * 0.012f, snow)
        for (k in 0 until 4) {
            val x = w * (0.03f + k * 0.25f); val s = h * 0.05f
            if (k % 2 == 0) {
                c.drawRect(x, base - s * 3.4f, x + s * 6.4f, base, shades[1])
                c.drawPath(polygon(x - s * 0.5f, base - s * 3.3f, x + s * 0.6f, base - s * 4.7f, x + s * 5.8f, base - s * 4.7f, x + s * 6.9f, base - s * 3.3f), snow)
                for (i in 0 until 7) c.drawPath(polygon(x + s * (0.1f + i * 0.92f), base - s * 3.35f, x + s * (0.5f + i * 0.92f), base - s * 3.35f, x + s * (0.3f + i * 0.92f), base - s * (2.5f + 0.4f * (i % 2))), iceLight)
                c.drawRect(x + s * 4f, base - s * 2f, x + s * 5.4f, base, shades[2]); for (i in 0 until 2) c.drawRect(x + s * (0.8f + i * 1.4f), base - s * 2.1f, x + s * (1.6f + i * 1.4f), base - s * 1.3f, lamp)
            } else for (row in 0 until 3) for (i in 0 until 3 - row) {
                val ix = x + (i + row * 0.5f) * s * 1.7f; val iy = base - (row + 1) * s * 1.35f
                c.drawRect(ix, iy, ix + s * 1.6f, iy + s * 1.27f, ice); c.drawRect(ix + s * 0.12f, iy + s * 0.12f, ix + s * 0.4f, iy + s * 1.1f, iceLight)
            }
            for (i in 0 until 2) {
                val fx = x + w * (0.165f + 0.045f * i); val tall = h * (0.17f - 0.04f * i)
                for (t in 0 until 3) { val y = base - tall * t * 0.28f; val r = tall * (0.3f - 0.07f * t); c.drawPath(polygon(fx - r, y, fx, y - tall * 0.45f, fx + r, y), shades[2]); c.drawPath(polygon(fx - r * 0.45f, y - tall * 0.25f, fx, y - tall * 0.45f, fx + r * 0.45f, y - tall * 0.25f), snow) }
            }
        }
    }

    /** Cooling towers, with steam lit from the city below. */
    private fun paintTowers(c: Canvas, w: Float, h: Float) {
        val p = solid(look.far); val steam = solid(fade(0xFF9C86C8.toInt(), 0.05f)); val lamp = solid(look.lamp); val cloud = solid(fade(0xFF0C0A1A.toInt(), 0.35f))
        val base = h * 0.78f
        for (side in 0..1) for (k in 0 until 9) { val x = w * k / 9 - w * side; c.drawOval(x - h * 0.12f, h * (0.02f + 0.05f * (k % 3)), x + h * 0.34f, h * (0.16f + 0.05f * (k % 3)), cloud) } // twice, so the tile has no seam
        c.drawRect(0f, base, w, h, p)
        for (k in 0 until 5) {
            val x = w * (k + 0.5f) / 5; val s = h * (0.26f + 0.07f * (k % 2)); val r = s * 0.36f
            for (i in 0 until 4) c.drawCircle(x + (i - 1.2f) * r * 0.5f, base - s - r * (0.3f + 0.45f * i), r * (0.6f + 0.16f * i), steam)
            c.drawPath(Path().apply {
                moveTo(x - r, base); quadTo(x - r * 0.45f, base - s * 0.62f, x - r * 0.68f, base - s)
                lineTo(x + r * 0.68f, base - s); quadTo(x + r * 0.45f, base - s * 0.62f, x + r, base); close()
            }, p)
            c.drawCircle(x - r * 0.62f, base - s, h * 0.005f, lamp); c.drawCircle(x + r * 0.62f, base - s, h * 0.005f, lamp)
        }
    }

    /** Pylons with their cables, and transformers behind a fence. */
    private fun paintPylons(c: Canvas, w: Float, h: Float) {
        val shades = look.near.map(::solid); val steel = line(look.near[1], h * 0.009f); val cable = line(look.near[1], h * 0.004f); val lamp = solid(look.lamp)
        val base = h * 0.86f; val gap = w / 3; val top = base - h * 0.5f
        c.drawRect(0f, base, w, h, shades[0])
        for (k in 0 until 3) {
            val x = gap * (k + 0.5f)
            for (side in floatArrayOf(-1f, 1f)) c.drawLine(x + side * h * 0.055f, base, x + side * h * 0.012f, top, steel)
            for (i in 0 until 7) { val a = i / 7f; val b = (i + 1) / 7f; val ra = h * (0.055f - 0.043f * a); val rb = h * (0.055f - 0.043f * b); val s = if (i % 2 == 0) 1 else -1; c.drawLine(x - s * ra, base - h * 0.5f * a, x + s * rb, base - h * 0.5f * b, cable) }
            for (arm in 0 until 2) {
                val y = top + h * (0.03f + 0.09f * arm); val r = h * (0.1f + 0.02f * arm)
                c.drawLine(x - r, y, x + r, y, steel)
                for (side in floatArrayOf(-1f, 1f)) c.drawPath(Path().apply { moveTo(x + side * r, y + h * 0.02f); quadTo(x + side * r + gap / 2, y + h * 0.13f, x + side * r + gap, y + h * 0.02f); moveTo(x + side * r - gap, y + h * 0.02f); quadTo(x + side * r - gap / 2, y + h * 0.13f, x + side * r, y + h * 0.02f) }, cable)
            }
            c.drawCircle(x, top - h * 0.005f, h * 0.006f, lamp)
            for (i in 0 until 3) { // transformers
                val tx = x + gap * (0.24f + 0.14f * i); val s = h * 0.055f
                c.drawRect(tx, base - s * 1.7f, tx + s * 1.5f, base, shades[2]); for (f in 0 until 4) c.drawRect(tx + s * (0.12f + 0.36f * f), base - s * 1.5f, tx + s * (0.3f + 0.36f * f), base - s * 0.2f, shades[1])
                for (f in 0..1) { c.drawLine(tx + s * (0.4f + 0.7f * f), base - s * 1.7f, tx + s * (0.4f + 0.7f * f), base - s * 2.4f, steel); c.drawCircle(tx + s * (0.4f + 0.7f * f), base - s * 2.45f, h * 0.007f, lamp) }
            }
        }
        for (i in 0 until 60) c.drawLine(w * i / 60, base, w * i / 60, base - h * 0.035f, cable)
        c.drawLine(0f, base - h * 0.03f, w, base - h * 0.03f, cable)
    }

    private fun paintHeaps(c: Canvas, w: Float, h: Float) {
        val rnd = Random(11)
        val shades = look.near.map(::solid)
        val base = h * 0.84f
        c.drawRect(0f, base, w, h, shades[0])
        for (heap in 0 until 4) {
            val cx = w * (0.13f + heap * 0.25f); val wide = h * (0.18f + rnd.nextFloat() * 0.05f); val tall = h * (0.12f + rnd.nextFloat() * 0.1f)
            c.drawPath(polygon(cx - wide, base + 2, cx - wide * 0.3f, base - tall, cx + wide * 0.25f, base - tall * 0.92f, cx + wide, base + 2), shades[0])
            repeat(26) {
                val t = rnd.nextFloat() * 2 - 1
                val y = base - rnd.nextFloat() * tall * (1 - kotlin.math.abs(t))
                val s = h * (0.012f + rnd.nextFloat() * 0.022f)
                c.save(); c.translate(cx + t * wide, y); c.rotate(rnd.nextFloat() * 180)
                val p = shades[rnd.nextInt(3)]
                when (rnd.nextInt(3)) {
                    0 -> c.drawPath(cog(s, 8, s * 0.25f), p)
                    1 -> c.drawRect(-s * 1.8f, -s * 0.25f, s * 1.8f, s * 0.25f, p)
                    else -> c.drawRect(-s, -s * 0.6f, s, s * 0.6f, p)
                }
                c.restore()
            }
        }
    }

    private companion object { const val STEP = 0.5f; const val MOST_STEPS = 160 }
}
