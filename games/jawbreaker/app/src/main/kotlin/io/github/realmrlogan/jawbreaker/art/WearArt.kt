package io.github.realmrlogan.jawbreaker.art

import android.graphics.Canvas
import android.graphics.Path
import io.github.realmrlogan.jawbreaker.garage.Coat
import io.github.realmrlogan.jawbreaker.garage.Flame
import io.github.realmrlogan.jawbreaker.garage.Hat
import io.github.realmrlogan.jawbreaker.garage.Mark
import io.github.realmrlogan.jawbreaker.garage.Teeth
import io.github.realmrlogan.jawbreaker.garage.Wear
import io.github.realmrlogan.jawbreaker.garage.Wheels
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/** Paints what the player's machines wear. Everything but the flame is painted once into a machine's sprites; see [Sprite]. */
internal class WearArt {
    private val soot = solid(Metal.SOOT); private val iron = solid(Metal.IRON); private val gun = solid(Metal.GUN); private val steel = solid(Metal.STEEL); private val pale = solid(Metal.STEEL_LIGHT)
    private val edge = line(Metal.SOOT, 0.06f)
    private val ink = solid(0)
    private val pen = line(0, 0.1f)
    private fun of(color: Int) = ink.apply { this.color = color }
    private fun pen(color: Int, wide: Float) = pen.apply { this.color = color; strokeWidth = wide }
    private val star = starShape()

    private fun Canvas.at(x: Float, y: Float, size: Float = 1f, turn: Float = 0f, paint: Canvas.() -> Unit) { save(); translate(x, y); scale(size, size); rotate(turn); paint(); restore() }
    private fun Canvas.shape(color: Int, vararg p: Float) { val path = polygon(*p); drawPath(path, of(color)); drawPath(path, edge) }

    /** A pattern over the box from [left] to [right] and [top] to [bottom], cut to [body]. */
    fun mark(c: Canvas, mark: Mark, body: Path, left: Float, top: Float, right: Float, bottom: Float) {
        if (mark == Mark.NONE) return
        c.save(); c.clipPath(body)
        val mid = (top + bottom) / 2; val wide = right - left; val tall = bottom - top
        when (mark) {
            Mark.NONE -> {}
            Mark.STRIPE -> { c.drawRect(left, mid - 0.13f, right, mid + 0.02f, of(0xE6FFFFFF.toInt())); c.drawRect(left, mid + 0.07f, right, mid + 0.12f, of(0xE6FFFFFF.toInt())) }
            Mark.FIRE -> for (k in 0..1) {
                val s = 1f - 0.4f * k
                c.drawPath(Path().apply {
                    moveTo(right, top); lineTo(right, bottom)
                    var x = right - 0.2f
                    for (i in 0 until 4) { val y = bottom - tall * i / 4; quadTo(x, y - tall * 0.04f, right - wide * (0.42f + 0.16f * (i % 2)) * s, y - tall * 0.1f); quadTo(x, y - tall * 0.13f, right - wide * 0.24f * s, y - tall * 0.25f); x -= 0.02f }
                    close()
                }, of(if (k == 0) 0xFFFF5A1F.toInt() else 0xFFFFD04A.toInt()))
            }
            Mark.CHECKS -> { val s = 0.17f; var i = 0; var x = left; while (x < right) { for (j in 0..1) c.drawRect(x, mid - s + j * s, x + s, mid + j * s, of(if ((i + j) % 2 == 0) 0xF0FFFFFF.toInt() else 0xF014161A.toInt())); x += s; i++ } }
            Mark.BOLT -> c.at(left + wide * 0.52f, mid, tall * 0.62f) { shape(0xFFFFF3A0.toInt(), 0.2f, -0.9f, -0.75f, 0.15f, -0.1f, 0.15f, -0.3f, 0.9f, 0.75f, -0.2f, 0.1f, -0.2f) }
            Mark.STARS -> for (i in 0 until 7) c.at(left + wide * (i + 0.5f) / 7, mid + tall * 0.2f * if (i % 2 == 0) 1 else -1, 0.11f + 0.04f * (i % 3), i * 19f) { drawPath(star, of(0xFFFFF6D8.toInt())) }
            Mark.RUST -> for (i in 0 until 9) { val x = left + wide * ((i * 0.29f) % 1f); val y = top + tall * ((i * 0.618f) % 1f); c.drawCircle(x, y, 0.1f + 0.05f * (i % 3), of(0xB38A3E1C.toInt())); c.drawCircle(x + 0.06f, y + 0.03f, 0.06f, of(0xCC552A18.toInt())) }
            Mark.SKULL -> c.at(left + wide * 0.55f, mid - tall * 0.03f, tall * 0.36f) {
                drawCircle(0f, -0.15f, 0.72f, of(0xFFF4F0E2.toInt())); drawRoundRect(-0.42f, 0.2f, 0.42f, 0.88f, 0.12f, 0.12f, of(0xFFF4F0E2.toInt()))
                drawCircle(-0.3f, -0.1f, 0.2f, soot); drawCircle(0.3f, -0.1f, 0.2f, soot)
                for (k in -1..1) drawRect(k * 0.24f - 0.03f, 0.52f, k * 0.24f + 0.03f, 0.88f, soot)
            }
            Mark.WAVES -> for (k in 0..1) c.drawPath(Path().apply {
                val y = mid + 0.02f + k * tall * 0.22f
                moveTo(left, bottom); lineTo(left, y); var x = left
                while (x < right) { quadTo(x + 0.12f, y - 0.2f, x + 0.26f, y); quadTo(x + 0.33f, y + 0.07f, x + 0.4f, y); x += 0.4f }
                lineTo(right, bottom); close()
            }, of(if (k == 0) 0xE6BFE9FF.toInt() else 0xF02C7FC0.toInt()))
            Mark.SNOW -> for (i in 0 until 6) c.at(left + wide * (i + 0.5f) / 6, mid + tall * 0.19f * if (i % 2 == 0) -1 else 1, 0.14f + 0.04f * (i % 2)) { for (k in 0..2) { rotate(60f); drawLine(0f, -1f, 0f, 1f, pen(0xF2FFFFFF.toInt(), 0.24f)) } }
            Mark.HAZARD -> { c.drawRect(left, mid - 0.02f, right, bottom, of(0xF0F7C11E.toInt())); var x = left - 0.3f; while (x < right) { c.drawPath(polygon(x, bottom, x + 0.3f, mid - 0.02f, x + 0.5f, mid - 0.02f, x + 0.2f, bottom), soot); x += 0.4f } }
            Mark.TALLY -> for (g in 0..2) { val x = left + wide * (0.2f + 0.27f * g); for (k in 0..3) c.drawLine(x + k * 0.1f, mid - 0.17f, x + k * 0.1f, mid + 0.17f, pen(0xF2FFFFFF.toInt(), 0.045f)); c.drawLine(x - 0.07f, mid + 0.1f, x + 0.37f, mid - 0.1f, pen(0xF2FFFFFF.toInt(), 0.045f)) }
            Mark.SUNBURST -> { val x = left + wide * 0.5f; for (k in 0 until 12) c.at(x, bottom, 1f, -90f + k * 16.4f) { drawPath(polygon(0f, 0f, wide, -wide * 0.075f, wide, wide * 0.075f), of(if (k % 2 == 0) 0xD9FFD04A.toInt() else 0xD9FF7A2E.toInt())) }; c.drawCircle(x, bottom, tall * 0.42f, of(0xFFFFF0B0.toInt())) }
            Mark.COGS -> for (k in 0..3) c.at(left + wide * (0.16f + 0.23f * k), mid + tall * 0.12f * if (k % 2 == 0) 1 else -1, 1f, k * 20f) { val r = 0.2f - 0.03f * (k % 2); drawPath(cog(r, 9, r * 0.28f), of(0xF2FFCB3D.toInt())); drawCircle(0f, 0f, r * 0.4f, soot) }
            Mark.PATCHES -> {
                val cloth = intArrayOf(0xFFE2503A.toInt(), 0xFF4FA3E0.toInt(), 0xFF7CC24F.toInt(), 0xFFF2E6C8.toInt(), 0xFFB98CFF.toInt())
                for (i in 0 until 5) c.at(left + wide * (i + 0.5f) / 5, mid + tall * 0.12f * if (i % 2 == 0) 1 else -1, 1f, (i * 47 % 30 - 15).toFloat()) {
                    drawRect(-0.2f, -0.17f, 0.2f, 0.17f, of(cloth[i])); for (k in 0..3) { val a = -0.15f + k * 0.1f; drawLine(a, -0.21f, a, -0.13f, pen(0xFF14161A.toInt(), 0.03f)); drawLine(a, 0.13f, a, 0.21f, pen(0xFF14161A.toInt(), 0.03f)) }
                }
            }
        }
        c.restore()
    }

    /** Stands on 0,0, a metre or so tall. */
    fun hat(c: Canvas, hat: Hat) = with(c) {
        when (hat) {
            Hat.NONE -> {}
            Hat.SIREN -> { drawRoundRect(-0.28f, -0.12f, 0.28f, 0.04f, 0.05f, 0.05f, soot); drawArc(-0.2f, -0.42f, 0.2f, 0.14f, 180f, 180f, true, of(0xFF3F8FE0.toInt())); drawArc(-0.2f, -0.42f, 0.2f, 0.14f, 180f, 180f, true, edge); drawCircle(-0.07f, -0.26f, 0.06f, pale) }
            Hat.CONE -> { shape(0xFFFF7A2E.toInt(), -0.26f, 0f, -0.07f, -0.72f, 0.07f, -0.72f, 0.26f, 0f); drawPath(polygon(-0.17f, -0.32f, -0.12f, -0.5f, 0.12f, -0.5f, 0.17f, -0.32f), pale); drawRoundRect(-0.36f, -0.08f, 0.36f, 0.05f, 0.04f, 0.04f, soot); drawRoundRect(-0.32f, -0.05f, 0.32f, 0.02f, 0.03f, 0.03f, of(0xFFD85A14.toInt())) }
            Hat.PROPELLER -> {
                drawArc(-0.34f, -0.34f, 0.34f, 0.32f, 180f, 180f, true, of(0xFFE2503A.toInt())); drawArc(-0.14f, -0.34f, 0.14f, 0.32f, 180f, 180f, true, of(0xFFF7C11E.toInt())); drawArc(-0.34f, -0.34f, 0.34f, 0.32f, 180f, 180f, true, edge)
                drawLine(0f, -0.34f, 0f, -0.56f, edge); drawOval(-0.55f, -0.66f, 0f, -0.52f, of(0xFF4FA3E0.toInt())); drawOval(0f, -0.66f, 0.55f, -0.52f, of(0xFF7CC24F.toInt())); drawOval(-0.55f, -0.66f, 0f, -0.52f, edge); drawOval(0f, -0.66f, 0.55f, -0.52f, edge); drawCircle(0f, -0.59f, 0.08f, soot)
            }
            Hat.TOP_HAT -> { drawRoundRect(-0.3f, -0.72f, 0.3f, 0f, 0.06f, 0.06f, soot); drawRect(-0.24f, -0.67f, 0.24f, -0.05f, gun); drawRect(-0.27f, -0.26f, 0.27f, -0.1f, of(0xFFE2503A.toInt())); drawRoundRect(-0.5f, -0.08f, 0.5f, 0.05f, 0.06f, 0.06f, soot); drawRect(-0.42f, -0.05f, 0.42f, 0f, gun) }
            Hat.HORNS -> { for (s in intArrayOf(-1, 1)) at(0f, 0f) { scale(s.toFloat(), 1f); val horn = Path().apply { moveTo(0.1f, 0f); quadTo(0.75f, 0.02f, 0.66f, -0.72f); quadTo(0.5f, -0.24f, 0.1f, -0.24f); close() }; drawPath(horn, of(0xFFF1E4C4.toInt())); drawPath(horn, edge) }; drawRoundRect(-0.2f, -0.28f, 0.2f, 0.04f, 0.06f, 0.06f, soot); drawRect(-0.14f, -0.23f, 0.14f, 0f, steel) }
            Hat.SPOTLIGHTS -> { drawRoundRect(-0.5f, -0.1f, 0.5f, 0.02f, 0.04f, 0.04f, soot); for (k in -1..1) { drawCircle(k * 0.33f, -0.24f, 0.17f, soot); drawCircle(k * 0.33f, -0.24f, 0.12f, of(Metal.GLOW)); drawCircle(k * 0.33f - 0.03f, -0.27f, 0.05f, pale) } }
            Hat.ANCHOR -> for (k in 0..1) { val p = if (k == 0) pen(Metal.SOOT, 0.2f) else pen(Metal.STEEL, 0.1f); drawLine(0f, 0f, 0f, -0.66f, p); drawLine(-0.2f, -0.52f, 0.2f, -0.52f, p); drawArc(-0.36f, -0.52f, 0.36f, 0.04f, 10f, 160f, false, p); drawCircle(0f, -0.76f, 0.1f, p) }
            Hat.CRYSTAL -> { shape(0xFF9BE8FF.toInt(), -0.34f, 0f, -0.42f, -0.36f, -0.24f, -0.5f, -0.1f, 0f); shape(0xFFC9F2FF.toInt(), 0.34f, 0f, 0.44f, -0.42f, 0.28f, -0.56f, 0.08f, 0f); shape(0xFFE4F9FF.toInt(), -0.17f, 0f, -0.2f, -0.6f, 0f, -0.86f, 0.18f, -0.6f, 0.15f, 0f); drawLine(-0.05f, -0.1f, -0.05f, -0.6f, pen(0xCCFFFFFF.toInt(), 0.05f)) }
            Hat.CROWN -> { shape(0xFFFFCB3D.toInt(), -0.38f, 0f, -0.46f, -0.5f, -0.2f, -0.28f, 0f, -0.62f, 0.2f, -0.28f, 0.46f, -0.5f, 0.38f, 0f); for (k in -1..1) drawCircle(k * 0.22f, -0.11f, 0.06f, of(if (k == 0) 0xFFE2503A.toInt() else 0xFF4FA3E0.toInt())) }
            Hat.CHIMNEY -> { drawRect(-0.24f, -0.8f, 0.24f, 0.02f, soot); for (j in 0..3) for (i in 0..1) drawRect(-0.2f + i * 0.21f - if (j % 2 == 0) 0f else 0.03f, -0.74f + j * 0.19f, -0.02f + i * 0.21f, -0.59f + j * 0.19f, of(0xFFB4553A.toInt())); drawRoundRect(-0.32f, -0.94f, 0.32f, -0.76f, 0.04f, 0.04f, soot); drawRect(-0.27f, -0.9f, 0.27f, -0.81f, of(0xFFD9825F.toInt())) }
            Hat.MAGNET -> { for (k in 0..1) { val p = if (k == 0) pen(Metal.SOOT, 0.32f) else pen(0xFFD8402A.toInt(), 0.2f); p.strokeCap = android.graphics.Paint.Cap.BUTT; drawArc(-0.26f, -0.5f, 0.26f, 0.02f, 0f, 180f, false, p); drawLine(-0.26f, -0.24f, -0.26f, -0.64f, p); drawLine(0.26f, -0.24f, 0.26f, -0.64f, p) }; drawRect(-0.36f, -0.78f, -0.16f, -0.62f, pale); drawRect(0.16f, -0.78f, 0.36f, -0.62f, pale); pen.strokeCap = android.graphics.Paint.Cap.ROUND }
            Hat.HALO -> { drawOval(-0.4f, -0.72f, 0.4f, -0.46f, pen(Metal.SOOT, 0.18f)); drawOval(-0.4f, -0.72f, 0.4f, -0.46f, pen(0xFFFFE27A.toInt(), 0.1f)); drawLine(-0.24f, -0.68f, 0.05f, -0.71f, pen(0xFFFFFFFF.toInt(), 0.04f)) }
            Hat.SKULL -> { drawRoundRect(-0.2f, -0.24f, 0.2f, 0.03f, 0.06f, 0.06f, of(0xFFF4F0E2.toInt())); drawRoundRect(-0.2f, -0.24f, 0.2f, 0.03f, 0.06f, 0.06f, edge); drawCircle(0f, -0.44f, 0.33f, of(0xFFF4F0E2.toInt())); drawCircle(0f, -0.44f, 0.33f, edge); drawCircle(-0.12f, -0.4f, 0.09f, soot); drawCircle(0.15f, -0.4f, 0.09f, soot); for (k in -1..1) drawLine(k * 0.1f, -0.13f, k * 0.1f, 0.01f, pen(Metal.SOOT, 0.035f)) }
            Hat.DISH -> { drawLine(0f, 0f, 0f, -0.3f, pen(Metal.SOOT, 0.14f)); at(0f, -0.42f, 1f, 35f) { drawArc(-0.44f, -0.44f, 0.44f, 0.44f, 0f, 180f, true, pale); drawArc(-0.44f, -0.44f, 0.44f, 0.44f, 0f, 180f, true, edge); drawLine(0f, 0f, 0f, -0.32f, pen(Metal.SOOT, 0.07f)); drawCircle(0f, -0.34f, 0.09f, of(Metal.HOT)) } }
        }
    }

    /** A wheel of radius [r] around 0,0, on its [tyre]. */
    fun wheel(c: Canvas, wheels: Wheels, r: Float, tyre: Path) = with(c) {
        if (wheels == Wheels.MONSTER) { for (i in 0 until 10) at(0f, 0f, 1f, i * 36f) { drawRoundRect(-r * 0.17f, -r * 1.12f, r * 0.17f, -r * 0.8f, 0.03f, 0.03f, soot) } }
        drawPath(tyre, soot)
        when (wheels) {
            Wheels.WHITE -> { drawCircle(0f, 0f, r * 0.8f, of(0xFFF4F0E2.toInt())); drawCircle(0f, 0f, r * 0.6f, soot) }
            Wheels.NEON -> { drawCircle(0f, 0f, r * 0.8f, of(0xFF3CF0C0.toInt())); drawCircle(0f, 0f, r * 0.68f, soot) }
            else -> { drawCircle(0f, 0f, r * 0.8f, iron); drawCircle(0f, 0f, r * 0.6f, soot) }
        }
        val rim = r * 0.54f
        when (wheels) {
            Wheels.SPOKES -> { drawCircle(0f, 0f, rim, iron); for (i in 0 until 8) at(0f, 0f, 1f, i * 22.5f) { drawLine(0f, -rim, 0f, rim, pen(Metal.STEEL_LIGHT, r * 0.07f)) }; drawCircle(0f, 0f, r * 0.17f, steel) }
            Wheels.SUNS -> { drawCircle(0f, 0f, rim, of(0xFFE05A1E.toInt())); drawPath(cog(rim * 0.95f, 10, rim * 0.35f), of(Metal.YELLOW)); drawCircle(0f, 0f, r * 0.22f, of(Metal.GLOW)) }
            Wheels.COGS -> { drawPath(cog(rim * 1.1f, 9, rim * 0.28f), steel); drawCircle(0f, 0f, r * 0.24f, soot); drawCircle(0f, 0f, r * 0.13f, pale) }
            Wheels.GOLD, Wheels.WHITE -> { val gold = wheels == Wheels.GOLD; drawCircle(0f, 0f, rim, if (gold) of(0xFFFFCB3D.toInt()) else steel); drawCircle(0f, 0f, r * 0.43f, if (gold) of(0xFFB4760A.toInt()) else gun); for (i in 0 until 5) at(0f, 0f, 1f, i * 72f) { drawRect(-r * 0.07f, -r * 0.46f, r * 0.07f, 0f, if (gold) of(0xFFFFE27A.toInt()) else pale) }; drawCircle(0f, 0f, r * 0.14f, soot) }
            Wheels.SAWS -> { drawPath(cog(r * 0.92f, 12, r * 0.2f), pale); drawCircle(0f, 0f, r * 0.6f, steel); drawCircle(0f, 0f, r * 0.3f, gun); drawCircle(0f, 0f, r * 0.12f, soot); for (i in 0 until 3) at(0f, 0f, 1f, i * 120f) { drawCircle(0f, r * 0.45f, r * 0.07f, soot) } }
            Wheels.MOONS -> { drawCircle(0f, 0f, rim, of(0xFFD9D4EC.toInt())); drawCircle(r * 0.2f, r * 0.08f, r * 0.13f, of(0xFFA39DC4.toInt())); drawCircle(-r * 0.2f, r * 0.2f, r * 0.09f, of(0xFFA39DC4.toInt())); drawCircle(-r * 0.12f, -r * 0.22f, r * 0.16f, of(0xFFA39DC4.toInt())) }
            Wheels.NEON -> { for (i in 0 until 3) at(0f, 0f, 1f, i * 60f) { drawLine(0f, -rim, 0f, rim, pen(0xFF3CF0C0.toInt(), r * 0.08f)) } }
            Wheels.CHECKS -> { for (i in 0 until 8) drawArc(-rim, -rim, rim, rim, i * 45f, 45f, true, if (i % 2 == 0) pale else iron); drawCircle(0f, 0f, r * 0.17f, of(Metal.YELLOW)) }
            Wheels.SPIKED -> { drawCircle(0f, 0f, rim, gun); for (i in 0 until 6) at(0f, 0f, 1f, i * 60f) { drawPath(polygon(-r * 0.13f, -r * 0.24f, 0f, -r * 0.72f, r * 0.13f, -r * 0.24f), pale) }; drawCircle(0f, 0f, r * 0.24f, steel) }
            Wheels.MONSTER -> { drawCircle(0f, 0f, rim, of(Metal.YELLOW_DARK)); drawCircle(0f, 0f, r * 0.42f, iron); for (i in 0 until 6) at(0f, 0f, 1f, i * 60f) { drawCircle(0f, r * 0.3f, r * 0.09f, of(Metal.YELLOW)) } }
            Wheels.RAINBOW -> for (i in RAINBOW.indices) drawCircle(0f, 0f, rim * (1 - i * 0.19f), of(RAINBOW[i]))
            Wheels.RUBY -> { drawCircle(0f, 0f, rim, of(0xFF5E1020.toInt())); for (i in 0 until 6) at(0f, 0f, 1f, i * 60f) { drawPath(polygon(0f, -r * 0.14f, r * 0.13f, -r * 0.32f, 0f, -r * 0.5f, -r * 0.13f, -r * 0.32f), of(if (i % 2 == 0) 0xFFFF3B57.toInt() else 0xFFFF8094.toInt())) }; drawCircle(0f, 0f, r * 0.12f, of(0xFFFFCB3D.toInt())) }
            Wheels.ROYAL -> { drawCircle(0f, 0f, rim, of(0xFF4A2590.toInt())); at(0f, 0f, rim * 0.92f) { drawPath(star, of(0xFFFFCB3D.toInt())) }; drawCircle(0f, 0f, r * 0.13f, of(0xFFFFF3D0.toInt())) }
            Wheels.STEEL -> {}
        }
    }

    // The flame changes on every frame, so it keeps its own paints and path.
    private val outer = solid(0); private val inner = solid(0); private val fire = Path()
    private val zap = Path(); private val zapPen = line(0, 0.07f)
    fun flame(c: Canvas, flame: Flame, long: Float, time: Float) {
        outer.color = flame.outer; inner.color = flame.inner
        if (flame.bits == Flame.Bits.RAINBOW) for (i in RAINBOW.indices) { outer.color = RAINBOW[i]; tongue(c, long * (1.25f - 0.11f * i), 1.15f - 0.19f * i, time + i, outer) }
        else { tongue(c, long, 1f, time, outer); tongue(c, long * 0.55f, 0.55f, time, inner) }
        for (i in 0 until 5) {
            val t = (time * 2.6f + i / 5f) % 1f
            val x = -1.9f - t * (long + 0.9f); val y = sin(i * 2.3f + time * 5) * 0.3f * t
            when (flame.bits) {
                Flame.Bits.PUFFS -> { outer.alpha = (220 * (1 - t)).toInt(); c.drawCircle(x, y, 0.08f + 0.17f * t, outer) }
                Flame.Bits.STARS -> { inner.alpha = (255 * (1 - t)).toInt(); c.save(); c.translate(x, y); c.scale(0.17f, 0.17f); c.rotate(time * 300 + i * 50); c.drawPath(star, inner); c.restore() }
                Flame.Bits.ZAPS -> if (i < 3) {
                    zapPen.color = flame.inner
                    zap.rewind(); zap.moveTo(-1.9f, 0f)
                    for (k in 1..5) zap.lineTo(-1.9f - long * 1.25f * k / 5, 0.32f * sin(k * 2.1f + i * 2f + (time * 30).toInt() * 1.7f) * abs(cos(k + i.toFloat())))
                    c.drawPath(zap, zapPen)
                }
                else -> return
            }
        }
    }
    private fun tongue(c: Canvas, long: Float, wide: Float, time: Float, paint: android.graphics.Paint) {
        fire.rewind(); fire.moveTo(-1.9f, -0.2f * wide); fire.lineTo(-1.9f - long, 0.03f * sin(time * 90)); fire.lineTo(-1.9f, 0.2f * wide); fire.close()
        c.drawPath(fire, paint)
    }

    private companion object { val RAINBOW = intArrayOf(0xFFFF4F4F.toInt(), 0xFFFF9A3C.toInt(), 0xFFFFE14F.toInt(), 0xFF5FD35A.toInt(), 0xFF4FA3E0.toInt()) }
}

/** One thing to wear, on its own, about a metre high around 0,0. */
class Sample(wear: Wear, scale: Float) {
    private val art = WearArt()
    private val sprite = Sprite.round(0.9f, scale) { c ->
        val edge = line(Metal.SOOT, 0.08f)
        when (wear) {
            is Coat -> Plate(floatArrayOf(-0.75f, -0.4f, 0.75f, -0.4f, 0.75f, 0.45f, -0.75f, 0.45f), wear.light, wear.dark, 0.07f, 0.4f).draw(c)
            is Mark -> { val b = floatArrayOf(-0.8f, -0.4f, 0.8f, -0.4f, 0.8f, 0.45f, -0.8f, 0.45f); Plate(b, Metal.STEEL, Metal.GUN, 0.07f, 9f).draw(c); art.mark(c, wear, polygon(*b), -0.8f, -0.4f, 0.8f, 0.45f) }
            is Hat -> if (wear == Hat.NONE) c.drawLine(-0.4f, 0.3f, 0.4f, 0.3f, line(Metal.STEEL, 0.14f)) else { c.save(); c.translate(0f, 0.45f); c.scale(1.15f, 1.15f); art.hat(c, wear); c.restore() }
            is Wheels -> { val r = 0.6f; if (wear == Wheels.STEEL) { c.drawPath(cog(r, 14, r * 0.12f), solid(Metal.SOOT)); c.drawCircle(0f, 0f, r * 0.54f, solid(Metal.STEEL)); c.drawCircle(0f, 0f, r * 0.42f, solid(Metal.GUN)) } else art.wheel(c, wear, r, cog(r, 14, r * 0.12f)) }
            is Flame -> { c.save(); c.translate(1.75f, 0f); c.scale(0.6f, 1.05f); art.flame(c, wear, 1.3f, 0.35f); c.restore() }
            is Teeth -> for (i in 0 until 3) { val x = -0.75f + i * 0.5f; val p = polygon(x, -0.4f, x + 0.5f, -0.4f, x + 0.28f - wear.bent * 0.3f, 0.35f + wear.longer * 3); c.drawPath(p, solid(if (wear == Teeth.STEEL) Metal.STEEL_LIGHT else wear.color)); c.drawPath(p, edge) }
        }
    }
    fun draw(c: Canvas) = sprite.draw(c)
}
