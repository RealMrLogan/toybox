package io.github.realmrlogan.wigglewatt.screens

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import android.graphics.drawable.Drawable
import android.view.View
import io.github.realmrlogan.gamekit.dp
import io.github.realmrlogan.wigglewatt.Fonts
import io.github.realmrlogan.wigglewatt.Icon
import io.github.realmrlogan.wigglewatt.OneStar
import io.github.realmrlogan.wigglewatt.Palette
import io.github.realmrlogan.wigglewatt.StarsDrawable
import io.github.realmrlogan.wigglewatt.TubeDrawable
import io.github.realmrlogan.wigglewatt.play.Goal
import io.github.realmrlogan.wigglewatt.play.Level
import io.github.realmrlogan.wigglewatt.play.Skin
import io.github.realmrlogan.wigglewatt.play.Tube
import io.github.realmrlogan.wigglewatt.to

private fun Drawable.drawAt(c: Canvas, x: Float, y: Float) { setBounds((x - intrinsicWidth / 2f).toInt(), (y - intrinsicHeight / 2f).toInt(), (x + intrinsicWidth / 2f).toInt(), (y + intrinsicHeight / 2f).toInt()); draw(c) }

/** What a list is made of: dark glass with a tube round it. */
abstract class Tile(context: Context, colour: Int, fill: Int = Palette.GLASS) : View(context) {
    private val back = TubeDrawable(colour, context.dp(3).toFloat(), fill, round = 0.2f)
    protected val pic = Paint(Paint.FILTER_BITMAP_FLAG)
    protected val text = Paint(Paint.ANTI_ALIAS_FLAG).apply { typeface = Fonts.display; textAlign = Paint.Align.CENTER; color = Palette.WHITE }

    protected fun write(c: Canvas, s: String, x: Float, y: Float, size: Float, most: Float = Float.MAX_VALUE) { text.textSize = size; val w = text.measureText(s); if (w > most) text.textSize = size * most / w; c.drawText(s, x, y, text) }
    override fun onSizeChanged(w: Int, h: Int, ow: Int, oh: Int) = back.setBounds(0, 0, w, h)
    override fun drawableStateChanged() { super.drawableStateChanged(); val k = if (isPressed) 0.95f else 1f; scaleX = k; scaleY = k }
    override fun onDraw(c: Canvas) = back.draw(c)
}

/** One round in the list: its number, what it asks for, and its stars. */
@SuppressLint("ViewConstructor")
class RoundCard(context: Context, val level: Level, private val art: Pictures, colour: Int, bits: Int, private val open: Boolean, next: Boolean, onClick: () -> Unit) :
    Tile(context, if (!open) Palette.OFF else colour, if (next) Palette.GLASS.to(colour, 0.38f) else Palette.GLASS) {
    private val stars = StarsDrawable(context.dp(17), context.dp(2)).also { it.bits = bits }
    private val lock = Icon.LOCK.drawable(Palette.SOFT, context.dp(24)); private val bolt = Icon.BOLT.drawable(Palette.YELLOW, context.dp(28)); private val number = "${level.number}"

    init { isEnabled = open; setOnClickListener { onClick() }; contentDescription = if (open) "${level.title}, ${Integer.bitCount(bits)} of 3 stars" else "${level.title}, locked" }

    override fun onDraw(c: Canvas) {
        super.onDraw(c)
        val w = width.toFloat(); val h = height.toFloat()
        if (!open) { lock.drawAt(c, w / 2, h / 2); return }
        write(c, number, w * 0.30f, h * 0.53f, h * 0.34f, w * 0.38f)
        val x = w * 0.71f; val y = h * 0.40f; val s = minOf(h * 0.19f, w * 0.17f)
        when (level.goal) {
            Goal.SIGNS -> art.of(level.district).draw(c, "sign-${level.index % 4}-on", x, y, s, pic); Goal.BOSS -> art.of(level.district).draw(c, "boss", x, y, s * 0.95f, pic)
            Goal.MOTHS -> art.common.draw(c, "moth-0", x, y, s, pic); Goal.CROWN -> art.common.draw(c, "crown", x, y, s, pic)
            Goal.CATCH -> art.common.draw(c, Skin.entries[level.index % Skin.entries.size].head, x, y, s * 0.8f, pic, -90f); else -> bolt.drawAt(c, x, y)
        }
        stars.drawAt(c, w / 2, h * 0.76f)
    }
}

/** Someone to be. */
@SuppressLint("ViewConstructor")
class SkinCard(context: Context, private val skin: Skin, private val owned: Boolean, on: Boolean, private val art: Pictures) :
    Tile(context, if (on) Palette.YELLOW else if (owned) Palette.CYAN else Palette.OFF, if (on) 0xF0443A14.toInt() else Palette.GLASS) {
    private val star = OneStar(context.dp(20)); private val needs = "${skin.stars}"
    private val line = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND }; private val path = Path()
    init { contentDescription = when { !owned -> "Needs ${skin.stars} stars"; on -> "${skin.title}, in use"; else -> skin.title }; if (!owned) pic.colorFilter = PorterDuffColorFilter(Palette.OFF, PorterDuff.Mode.SRC_IN) }

    override fun onDraw(c: Canvas) {
        super.onDraw(c)
        val w = width.toFloat(); val h = height.toFloat(); val s = minOf(w * 0.19f, h * 0.19f); val x = w / 2; val y = h * 0.38f
        // A bend of its tube, up to its head.
        path.rewind(); path.moveTo(x - s * 1.75f, y + s * 0.75f); path.cubicTo(x - s * 1.4f, y + s * 1.9f, x - s * 0.3f, y + s * 1.8f, x + s * 0.1f, y + s * 1.2f); path.quadTo(x + s * 0.35f, y + s * 0.8f, x + s * 0.3f, y)
        val main = if (owned) skin.main or (0xFF shl 24) else Palette.OFF; val second = if (owned) skin.second or (0xFF shl 24) else Palette.OFF
        line.pathEffect = null; line.strokeWidth = s * 0.72f; line.color = main.to(Palette.NIGHT, 0.55f); c.drawPath(path, line); line.strokeWidth = s * 0.5f; line.color = main; c.drawPath(path, line)
        if (skin.tube != Tube.PLAIN) { line.strokeWidth = s * if (skin.tube == Tube.DASH || skin.tube == Tube.BEADS) 0.3f else 0.5f; line.strokeCap = if (skin.tube == Tube.STRIPE || skin.tube == Tube.TWIST) Paint.Cap.BUTT else Paint.Cap.ROUND; line.pathEffect = android.graphics.DashPathEffect(floatArrayOf(if (skin.tube == Tube.BEADS) 1f else s * 0.4f, s * 0.62f), 0f); line.color = second; c.drawPath(path, line); line.pathEffect = null; line.strokeCap = Paint.Cap.ROUND }
        line.strokeWidth = s * 0.12f; line.color = main.to(-1, 0.85f); c.drawPath(path, line)
        art.common.draw(c, skin.head, x + s * 0.3f, y, s, pic, -90f)
        if (owned) { pupil(c, x + s * 0.3f, y, s); write(c, skin.title, x, h * 0.91f, h * 0.14f, w * 0.8f) }
        else { text.textSize = h * 0.14f; val half = text.measureText(needs) / 2; write(c, needs, x + star.intrinsicWidth * 0.6f, h * 0.91f, h * 0.14f); star.drawAt(c, x - half, h * 0.86f) }
    }
    private fun pupil(c: Canvas, x: Float, y: Float, s: Float) { for (k in -1..1 step 2) art.common.draw(c, "pupil", x + 0.44f * s * k, y - 0.36f * s, 0.2f * s, pic) }
}
