package io.github.realmrlogan.parlantern.scene

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import io.github.realmrlogan.gamekit.starPath
import io.github.realmrlogan.parlantern.Palette
import io.github.realmrlogan.parlantern.fade
import io.github.realmrlogan.parlantern.lift
import io.github.realmrlogan.parlantern.play.Extra
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/** Paints the parts of the stall that can be bought. The awning is painted once into a picture; the lanterns every frame. */
class Stall {
    private val p = Paint(Paint.ANTI_ALIAS_FLAG); private val path = Path(); private val r = RectF(); private val cut = Path()

    /** An awning with a scalloped edge, from the top left corner. */
    fun awning(c: Canvas, look: Extra, x: Float, y: Float, w: Float, h: Float) {
        val n = (w / (h * 0.62f)).toInt().coerceAtLeast(4) or 1; val s = w / n; val drop = h * 0.76f
        val (a, b) = when (look) {
            Extra.WAVES -> 0xFF2B8A83.toInt() to 0xFFBFE3DA.toInt(); Extra.DOTS -> 0xFFEC8F8A.toInt() to Palette.PAPER; Extra.CHECKS -> 0xFF2F76B8.toInt() to Palette.PAPER; Extra.SUNRAYS -> Palette.ORANGE to 0xFFFFD98A.toInt()
            Extra.SCALES -> 0xFF3E8F6B.toInt() to 0xFF8CC9A0.toInt(); Extra.LEAVES -> 0xFF3F7D2C.toInt() to 0xFFA9C95B.toInt(); Extra.STARRY -> 0xFF2A2F66.toInt() to 0xFFFFD75E.toInt(); Extra.GOLDEN -> 0xFFD9951E.toInt() to 0xFFFFE08A.toInt()
            else -> 0xFFD8412F.toInt() to Palette.PAPER
        }
        fun edge(d: Float) { cut.rewind(); cut.moveTo(x, y); cut.lineTo(x + w, y); cut.lineTo(x + w, y + drop + d); for (i in n - 1 downTo 0) cut.arcTo(x + i * s, y + drop + d - s / 2, x + (i + 1) * s, y + drop + d + s / 2, 0f, 180f, false); cut.close() }
        p.style = Paint.Style.FILL; edge(h * 0.07f); p.color = 0x59101630; c.drawPath(cut, p); edge(0f)
        c.save(); c.clipPath(cut); p.color = a; c.drawRect(x, y, x + w, y + h, p); p.color = b
        when (look) {
            Extra.WAVES -> { p.style = Paint.Style.STROKE; p.strokeWidth = h * 0.085f; for (k in 0..4) { path.rewind(); val yy = y + h * (0.1f + k * 0.21f); path.moveTo(x - s, yy); var q = x - s; while (q < x + w + s) { path.rQuadTo(s / 4, -h * 0.13f, s / 2, 0f); path.rQuadTo(s / 4, h * 0.13f, s / 2, 0f); q += s }; c.drawPath(path, p) }; p.style = Paint.Style.FILL }
            Extra.DOTS -> for (i in 0..n * 2) for (k in 0..3) c.drawCircle(x + (i + (k and 1) * 0.5f) * s / 2, y + h * (0.12f + k * 0.26f), h * 0.075f, p)
            Extra.CHECKS -> { val q = h / 4; for (i in 0..(w / q).toInt()) for (k in 0..3) if ((i + k) % 2 == 0) c.drawRect(x + i * q, y + k * q, x + (i + 1) * q, y + (k + 1) * q, p) }
            Extra.SUNRAYS -> { val cx = x + w / 2; val m = 28; for (i in 0 until m) { val t0 = PI * i / m; val t1 = PI * (i + 0.5) / m; path.rewind(); path.moveTo(cx, y - h * 0.5f); path.lineTo(cx + (cos(t0) * w).toFloat(), y - h * 0.5f + (sin(t0) * w).toFloat()); path.lineTo(cx + (cos(t1) * w).toFloat(), y - h * 0.5f + (sin(t1) * w).toFloat()); path.close(); c.drawPath(path, p) } }
            Extra.SCALES -> { val q = h * 0.32f; p.style = Paint.Style.STROKE; p.strokeWidth = h * 0.035f; for (k in 5 downTo 0) for (i in -1..(w / q).toInt() + 1) c.drawCircle(x + (i + (k and 1) * 0.5f) * q, y + k * q * 0.62f - q * 0.3f, q * 0.5f, p); p.style = Paint.Style.FILL }
            Extra.LEAVES -> { val dice = Random(3); for (i in 0..n * 3) { c.save(); c.translate(x + (i + dice.nextFloat() * 0.6f) * s / 3, y + h * (0.1f + (i * 0.37f) % 0.8f)); c.rotate(dice.nextFloat() * 360); val q = h * 0.13f; path.rewind(); path.moveTo(-q, 0f); path.quadTo(0f, -q * 0.9f, q, 0f); path.quadTo(0f, q * 0.9f, -q, 0f); c.drawPath(path, p); c.restore() } }
            Extra.STARRY -> { val dice = Random(5); for (i in 0..n * 3) c.drawPath(starPath(path, x + (i + dice.nextFloat() * 0.5f) * s / 3, y + h * (0.12f + (i * 0.41f) % 0.78f), h * (0.05f + dice.nextFloat() * 0.06f)), p) }
            else -> for (i in 0 until n step 2) c.drawRect(x + i * s, y, x + (i + 1) * s, y + h, p)
        }
        if (look == Extra.GOLDEN) { p.color = Palette.RED; for (i in 1 until n step 2) c.drawPath(starPath(path, x + (i + 0.5f) * s, y + h * 0.55f, h * 0.13f), p) }
        p.color = 0x2E101630; c.drawRect(x, y, x + w, y + h * 0.1f, p); p.color = 0x1F101630; for (i in 0 until n) { r.set(x + (i + 0.72f) * s, y, x + (i + 1) * s, y + h); c.drawRect(r, p) }
        grain(c, x, y, w, h); c.restore()
    }

    /** The spatter of the print. */
    fun grain(c: Canvas, x: Float, y: Float, w: Float, h: Float) {
        val dice = Random(8); val d = h * 0.007f + 0.5f; val n = (w * h / (d * d * 220)).toInt().coerceAtMost(9000)
        for (i in 0 until n) { val dark = dice.nextInt(3) > 0; p.color = if (dark) 0x26101630 else 0x33FFFFFF; val px = x + dice.nextFloat() * w; val t = dice.nextFloat(); c.drawCircle(px, y + h * (if (dark) 1 - t * t else t * t), d * (0.5f + dice.nextFloat()), p) }
    }

    /** Hangs from ([x], [y]) and is [h] tall. [lit] is how brightly it burns, and how much of it is still lit from the bottom when it [burns] down. */
    fun lantern(c: Canvas, look: Extra, x: Float, y: Float, h: Float, colour: Int, lit: Float, burns: Boolean = false) {
        val dark = lift(colour, -0.62f); val b = h * 0.68f; val top = y + h * 0.16f; val mid = top + b / 2; val w = b * 0.42f
        if (lit > 0f && !burns) { p.style = Paint.Style.FILL; p.color = lift(colour, 0.4f).fade((60 * lit).toInt()); c.drawCircle(x, mid, b * 0.82f, p) }
        p.style = Paint.Style.STROKE; p.strokeWidth = h * 0.045f; p.color = Palette.INK; c.drawLine(x, y, x, top, p); c.drawLine(x, top + b, x, y + h, p); p.style = Paint.Style.FILL
        shape(look, x, top, w, b)
        p.color = if (lit > 0f && !burns) mix(dark, colour, 0.35f + 0.65f * lit) else dark; c.drawPath(path, p)
        if (burns && lit > 0f) { c.save(); c.clipRect(x - b, top + b * (1 - lit), x + b, top + b); p.color = colour; c.drawPath(path, p); p.color = 0x59FFF3B0; c.drawCircle(x, top + b * 0.62f, w * 0.62f, p); c.restore() }
        else if (lit > 0f) { p.color = 0xFFF3B0.fade((150 * lit).toInt()); c.drawOval(x - w * 0.5f, mid - b * 0.26f, x + w * 0.5f, mid + b * 0.3f, p) }
        if (look == Extra.ROUND || look == Extra.TALL || look == Extra.DROP || look == Extra.FISH) { p.style = Paint.Style.STROKE; p.strokeWidth = h * 0.022f; p.color = 0x40101630; for (k in 1..3) { val yy = top + b * k / 4; val q = w * (if (k == 2) 0.98f else 0.86f); c.drawArc(x - q, yy - b * 0.06f, x + q, yy + b * 0.06f, 0f, 180f, false, p) }; p.style = Paint.Style.FILL }
        p.color = Palette.INK; val cap = w * 0.5f
        if (look != Extra.STAR && look != Extra.HEART && look != Extra.MOON) { c.drawRect(x - cap, top - b * 0.03f, x + cap, top + b * 0.07f, p); c.drawRect(x - cap, top + b * 0.93f, x + cap, top + b * 1.03f, p) }
    }

    private fun shape(look: Extra, x: Float, y: Float, w: Float, h: Float) {
        path.rewind()
        when (look) {
            Extra.TALL -> path.addRoundRect(x - w * 0.72f, y, x + w * 0.72f, y + h, w * 0.3f, w * 0.3f, Path.Direction.CW)
            Extra.DROP -> { path.moveTo(x, y); path.cubicTo(x + w * 0.4f, y + h * 0.3f, x + w, y + h * 0.45f, x + w, y + h * 0.66f); path.cubicTo(x + w, y + h * 1.11f, x - w, y + h * 1.11f, x - w, y + h * 0.66f); path.cubicTo(x - w, y + h * 0.45f, x - w * 0.4f, y + h * 0.3f, x, y) }
            Extra.DIAMOND -> { path.moveTo(x - w * 0.45f, y); path.lineTo(x + w * 0.45f, y); path.lineTo(x + w * 1.05f, y + h * 0.42f); path.lineTo(x + w * 0.45f, y + h); path.lineTo(x - w * 0.45f, y + h); path.lineTo(x - w * 1.05f, y + h * 0.42f); path.close() }
            Extra.FISH -> { path.moveTo(x - w * 0.4f, y); path.cubicTo(x + w * 1.3f, y + h * 0.05f, x + w * 1.2f, y + h * 0.62f, x + w * 0.15f, y + h * 0.78f); path.lineTo(x + w * 0.8f, y + h); path.lineTo(x - w * 0.8f, y + h); path.lineTo(x - w * 0.15f, y + h * 0.78f); path.cubicTo(x - w * 1.2f, y + h * 0.62f, x - w * 1.2f, y + h * 0.05f, x - w * 0.4f, y); path.close() }
            Extra.MOON -> { path.addCircle(x, y + h / 2, h * 0.5f, Path.Direction.CW); cut2.rewind(); cut2.addCircle(x + h * 0.24f, y + h * 0.4f, h * 0.38f, Path.Direction.CW); path.op(cut2, Path.Op.DIFFERENCE) }
            Extra.STAR -> starPath(path, x, y + h * 0.54f, h * 0.56f)
            Extra.HEART -> { path.moveTo(x, y + h); path.cubicTo(x - w * 2f, y + h * 0.45f, x - w * 1.1f, y - h * 0.18f, x, y + h * 0.22f); path.cubicTo(x + w * 1.1f, y - h * 0.18f, x + w * 2f, y + h * 0.45f, x, y + h); path.close() }
            Extra.CROWN -> { path.moveTo(x - w, y + h); path.lineTo(x - w * 1.15f, y + h * 0.2f); path.lineTo(x - w * 0.5f, y + h * 0.45f); path.lineTo(x, y); path.lineTo(x + w * 0.5f, y + h * 0.45f); path.lineTo(x + w * 1.15f, y + h * 0.2f); path.lineTo(x + w, y + h); path.close() }
            else -> { path.moveTo(x - w * 0.5f, y); path.lineTo(x + w * 0.5f, y); path.cubicTo(x + w * 1.2f, y + h * 0.16f, x + w * 1.2f, y + h * 0.84f, x + w * 0.5f, y + h); path.lineTo(x - w * 0.5f, y + h); path.cubicTo(x - w * 1.2f, y + h * 0.84f, x - w * 1.2f, y + h * 0.16f, x - w * 0.5f, y); path.close() }
        }
    }
    private val cut2 = Path()

    /** The boards of the counter. */
    fun counter(c: Canvas, w: Float, h: Float) {
        val lip = h * 0.055f; p.style = Paint.Style.FILL; p.color = 0xFFA9693E.toInt(); c.drawRect(0f, 0f, w, h, p)
        val n = 4; val dice = Random(4)
        for (i in 0 until n) { p.color = if (i % 2 == 0) 0xFF9C5E37.toInt() else 0xFFA8683F.toInt(); val y = lip + (h - lip) * i / n; c.drawRect(0f, y, w, y + (h - lip) / n, p); p.color = 0x40301408; c.drawRect(0f, y, w, y + h * 0.008f, p); for (k in 0..6) { val x = dice.nextFloat() * w; val yy = y + (0.2f + dice.nextFloat() * 0.6f) * (h - lip) / n; p.color = 0x1F301408; r.set(x, yy, x + w * (0.05f + dice.nextFloat() * 0.12f), yy + h * 0.008f); c.drawRoundRect(r, 9f, 9f, p) } }
        p.color = 0xFFC98A55.toInt(); c.drawRect(0f, 0f, w, lip, p); p.color = 0x33301408; c.drawRect(0f, lip, w, lip * 1.5f, p); grain(c, 0f, 0f, w, h)
    }
}

/** The lanterns of the stall as pictures: painting their curves anew in every frame would cost too much. Each hangs from the middle of the top edge. */
class Lamps(private val stall: Stall, private val look: Extra, small: Float, big: Float) {
    private fun one(h: Float, colour: Int, lit: Float, burns: Boolean = false): Bitmap { val n = (h * 1.3f).toInt() + 2; return Bitmap.createBitmap(n, n, Bitmap.Config.ARGB_8888).also { stall.lantern(Canvas(it), look, n / 2f, 0f, h, colour, lit, burns); it.prepareToDraw() } }
    val lit = Array(7) { one(small, Palette.LIGHTS[it], 1f) }; val dark = Array(7) { one(small, Palette.LIGHTS[it], 0f) }; val dim = one(small, 0xFFB9A27A.toInt(), 0.5f)
    /** The customer's own: all alight, and burnt down. */
    val full = one(big, Palette.GOLD, 1f, true); val spent = one(big, Palette.GOLD, 0f, true)
}

fun mix(a: Int, b: Int, k: Float): Int { fun part(s: Int): Int { val u = a shr s and 255; val v = b shr s and 255; return (u + (v - u) * k).toInt() shl s }; return part(16) or part(8) or part(0) or (0xFF shl 24) }
