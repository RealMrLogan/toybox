package io.github.realmrlogan.sparklode.scene

import android.content.res.AssetManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.CornerPathEffect
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import io.github.realmrlogan.sparklode.Palette
import io.github.realmrlogan.sparklode.fade
import io.github.realmrlogan.sparklode.lift
import io.github.realmrlogan.sparklode.play.CELLS
import io.github.realmrlogan.sparklode.play.Kind
import io.github.realmrlogan.sparklode.play.Level
import io.github.realmrlogan.sparklode.play.Place
import io.github.realmrlogan.sparklode.play.Pull
import io.github.realmrlogan.sparklode.play.SIDE

/** All that stands still, painted once for a screen of this size: the place, the bed the stones lie in and the panel beside it. With no [level] it's the first screen. */
class Backdrop(assets: AssetManager, val level: Level?, val layout: Layout, wall: Bitmap) {
    val picture: Bitmap = Bitmap.createBitmap(layout.w, layout.h, Bitmap.Config.ARGB_8888)

    init {
        val c = Canvas(picture); val w = layout.w.toFloat(); val h = layout.h.toFloat()
        val place = assets.picture("places/${if (level == null) "home" else level.place.name.lowercase()}-${if (layout.upright) "tall" else "wide"}")
        // Fills the screen, whatever its shape.
        val k = maxOf(w / place.width, h / place.height); val pw = place.width * k; val ph = place.height * k
        c.drawBitmap(place, null, RectF((w - pw) / 2, (h - ph) / 2, (w + pw) / 2, (h + ph) / 2), Paint(Paint.FILTER_BITMAP_FLAG))
        place.recycle()
        if (level != null) { bed(c, level, wall); panel(c, layout.panel, Palette.of(level.place)) }
        picture.setHasAlpha(false); picture.prepareToDraw()
    }

    private fun bed(c: Canvas, level: Level, wall: Bitmap) {
        val l = layout; val s = l.cell; val light = Palette.of(level.place); val p = Paint(Paint.ANTI_ALIAS_FLAG)
        val rows = level.wall.split('/'); fun open(x: Int, y: Int) = x in 0 until SIDE && y in 0 until SIDE && rows[y][x] != '_'
        p.shader = RadialGradient(l.x + 4 * s, l.y + 4 * s, 7f * s, intArrayOf(0xB0080312.toInt(), 0x90080312.toInt(), 0), floatArrayOf(0f, 0.6f, 1f), Shader.TileMode.CLAMP); c.drawRect(0f, 0f, l.w.toFloat(), l.h.toFloat(), p); p.shader = null
        val outline = Path()
        for (i in 0 until CELLS) if (open(i % SIDE, i / SIDE)) Path().apply { addRect(l.x + i % SIDE * s, l.y + i / SIDE * s, l.x + (i % SIDE + 1) * s, l.y + (i / SIDE + 1) * s, Path.Direction.CW); outline.op(this, Path.Op.UNION) }
        val round = CornerPathEffect(s * 0.2f); p.pathEffect = round; p.strokeJoin = Paint.Join.ROUND
        p.style = Paint.Style.FILL_AND_STROKE; p.strokeWidth = s * 0.2f; p.color = 0xE8120820.toInt(); c.drawPath(outline, p)
        p.pathEffect = null; p.style = Paint.Style.FILL
        for (i in 0 until CELLS) if (open(i % SIDE, i / SIDE)) {
            val x = l.x + i % SIDE * s; val y = l.y + i / SIDE * s; val e = s * 0.035f; val even = (i % SIDE + i / SIDE) % 2 == 0
            p.shader = LinearGradient(x, y, x, y + s, lift(light, -0.80f).fade(if (even) 235 else 170), lift(light, if (even) -0.72f else -0.82f).fade(if (even) 235 else 170), Shader.TileMode.CLAMP)
            c.drawRoundRect(x + e, y + e, x + s - e, y + s - e, s * 0.14f, s * 0.14f, p)
        }
        // A frame of old metal, light from above.
        p.shader = LinearGradient(0f, l.y, 0f, l.foot, intArrayOf(lift(light, 0.35f), lift(light, -0.35f), lift(light, -0.6f)), null, Shader.TileMode.CLAMP)
        p.pathEffect = round; p.style = Paint.Style.STROKE; p.strokeWidth = s * 0.13f; c.drawPath(outline, p)
        p.shader = null; p.strokeWidth = s * 0.03f; p.color = 0xB0FFFFFF.toInt(); c.drawPath(outline, p)
        p.pathEffect = null
        if (level.goals.any { it.kind == Kind.GEODE }) cart(c, level.cart, wall, p)
    }

    /** The edge that geodes have to get to, lit up, and the cart that waits there. */
    private fun cart(c: Canvas, side: Pull, wall: Bitmap, p: Paint) {
        val l = layout; val s = l.cell; val ax = if (side.dx < 0) l.x else if (side.dx > 0) l.right0 else l.x + 4 * s; val ay = if (side.dy < 0) l.y else if (side.dy > 0) l.foot else l.y + 6 * s // clear of the panel
        p.style = Paint.Style.STROKE; p.strokeCap = Paint.Cap.ROUND
        for ((wide, colour) in listOf(0.5f to 0x30FFD75A, 0.3f to 0x60FFD75A, 0.12f to 0xFFFFE9A0.toInt())) {
            p.strokeWidth = s * wide; p.color = colour
            if (side.dx != 0) c.drawLine(ax, l.y + s * 0.3f, ax, l.foot - s * 0.3f, p) else c.drawLine(l.x + s * 0.3f, ay, l.right0 - s * 0.3f, ay, p)
        }
        val r = s * 0.62f; val cx = ax + side.dx * s * 0.42f; val cy = (ay + side.dy * s * 0.2f).coerceIn(r, l.h - r)
        c.drawBitmap(wall, Bit.CART.from, RectF(cx - r, cy - r, cx + r, cy + r), Paint(Paint.FILTER_BITMAP_FLAG))
    }

    companion object {
        /** Dark glass with corners cut off and a lit edge. */
        fun panel(c: Canvas, r: RectF, light: Int) {
            val cut = minOf(r.width(), r.height()) * 0.12f; val p = Paint(Paint.ANTI_ALIAS_FLAG)
            val path = Path().apply { moveTo(r.left + cut, r.top); lineTo(r.right - cut, r.top); lineTo(r.right, r.top + cut); lineTo(r.right, r.bottom - cut); lineTo(r.right - cut, r.bottom); lineTo(r.left + cut, r.bottom); lineTo(r.left, r.bottom - cut); lineTo(r.left, r.top + cut); close() }
            p.color = Palette.PANEL; c.drawPath(path, p)
            p.style = Paint.Style.STROKE; p.strokeWidth = cut * 0.13f; p.shader = LinearGradient(r.left, r.top, r.right, r.bottom, intArrayOf(lift(light, 0.5f), lift(light, -0.4f), lift(light, 0.1f)), null, Shader.TileMode.CLAMP); c.drawPath(path, p)
        }
    }
}
