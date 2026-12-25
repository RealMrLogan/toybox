package io.github.realmrlogan.moonmelt.screens

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.view.View
import io.github.realmrlogan.gamekit.dp
import io.github.realmrlogan.moonmelt.Fonts
import io.github.realmrlogan.moonmelt.GlassDrawable
import io.github.realmrlogan.moonmelt.Icon
import io.github.realmrlogan.moonmelt.OneStar
import io.github.realmrlogan.moonmelt.Palette
import io.github.realmrlogan.moonmelt.StarsDrawable
import io.github.realmrlogan.moonmelt.play.Glim
import io.github.realmrlogan.moonmelt.play.Jar
import io.github.realmrlogan.moonmelt.play.Night
import io.github.realmrlogan.moonmelt.play.RIM
import io.github.realmrlogan.moonmelt.play.Tint
import io.github.realmrlogan.moonmelt.scene.JarArt
import io.github.realmrlogan.moonmelt.scene.MoonPhase
import io.github.realmrlogan.moonmelt.scene.Mood
import io.github.realmrlogan.moonmelt.scene.ROOM
import io.github.realmrlogan.moonmelt.scene.picture

/** The few pictures the cards show, small. Loaded when a card first needs them. */
class CardArt(private val c: Context) {
    val moon: Bitmap by lazy { small("glims/moon-calm", 200) }
    private val animals = arrayOfNulls<Bitmap>(Glim.ALL.size)
    fun animal(g: Glim): Bitmap = animals[g.ordinal] ?: small("glims/${g.name.lowercase()}-${Mood.CALM.name.lowercase()}", 220).also { b ->
        Canvas(b).drawBitmap(small("glims/${g.name.lowercase()}-marble", 220), 0f, 0f, null); animals[g.ordinal] = b
    }
    private fun small(path: String, size: Int) = Bitmap.createScaledBitmap(c.assets.picture(path), size, size, true).copy(Bitmap.Config.ARGB_8888, true)
}

/** One night in the calendar: the Moon as full as it is that night, its number and its stars. */
@SuppressLint("ViewConstructor")
class NightCard(context: Context, val night: Night, private val art: CardArt, colour: Int, onClick: () -> Unit) : View(context) {
    private var open = false; private var next = false
    private val stars = StarsDrawable(context.dp(17), context.dp(1))
    private val plain = GlassDrawable(colour, context.dp(18).toFloat(), clear = true); private val lit = GlassDrawable(0xFFFF6FA0.toInt(), context.dp(18).toFloat())
    private val phase = MoonPhase(); private val lock = Icon.LOCK.drawable(Palette.TEXT, context.dp(26))
    private val text = Paint(Paint.ANTI_ALIAS_FLAG).apply { typeface = Fonts.display; textAlign = Paint.Align.CENTER; color = Palette.TEXT }
    private val edge = Paint(text).apply { style = Paint.Style.STROKE; strokeJoin = Paint.Join.ROUND; color = 0xE0201650.toInt() }
    private val number = "${night.index + 1}"

    init { setOnClickListener { onClick() } }

    fun show(bits: Int, open: Boolean, next: Boolean) {
        stars.bits = bits; this.open = open; this.next = next; isEnabled = open
        contentDescription = if (open) "${night.title}, ${Integer.bitCount(bits)} of 3 stars" else "${night.title}, locked"
        invalidate()
    }

    override fun drawableStateChanged() { super.drawableStateChanged(); val k = if (isPressed) 0.95f else 1f; scaleX = k; scaleY = k }

    override fun onDraw(c: Canvas) {
        val w = width.toFloat(); val h = height.toFloat()
        (if (next) lit else plain).run { setBounds(0, 0, width, height); draw(c) }
        val r = minOf(w * 0.3f, h * 0.29f); val y = h * 0.40f
        phase.draw(c, art.moon, w / 2, y, r, if (open) (night.index + 1) / Night.ALL.size.toFloat() else 0f)
        text.textSize = r * 0.95f
        if (open) { edge.textSize = text.textSize; edge.strokeWidth = r * 0.26f; c.drawText(number, w / 2, y + r * 0.34f, edge); c.drawText(number, w / 2, y + r * 0.34f, text) }
        else { c.save(); c.translate(w / 2 - lock.intrinsicWidth / 2f, y - lock.intrinsicHeight / 2f); lock.draw(c); c.restore() }
        val s = stars.intrinsicWidth; stars.setBounds(((w - s) / 2).toInt(), (h * 0.77f).toInt(), ((w + s) / 2).toInt(), (h * 0.77f).toInt() + stars.intrinsicHeight); stars.draw(c)
    }
}

/** One animal on the shelf, dark until it has been met. */
@SuppressLint("ViewConstructor")
class AnimalCard(context: Context, private val glim: Glim, private val art: CardArt) : View(context) {
    private var times = 0
    private val back = GlassDrawable(0xFF5A4AA8.toInt(), context.dp(18).toFloat(), clear = true)
    private val at = RectF()
    private val pic = Paint(Paint.FILTER_BITMAP_FLAG)
    private val unseen = Paint(Paint.FILTER_BITMAP_FLAG).apply { colorFilter = android.graphics.PorterDuffColorFilter(0xFF2A2158.toInt(), android.graphics.PorterDuff.Mode.SRC_ATOP) }
    private val text = Paint(Paint.ANTI_ALIAS_FLAG).apply { typeface = Fonts.display; textAlign = Paint.Align.CENTER; color = Palette.TEXT }

    fun show(times: Int) { this.times = times; contentDescription = if (times > 0) "${glim.title}, $times" else "Not met yet"; invalidate() }

    override fun onDraw(c: Canvas) {
        val w = width.toFloat(); val h = height.toFloat()
        back.setBounds(0, 0, width, height); back.draw(c)
        val r = minOf(w * 0.40f, h * 0.31f) * (0.72f + 0.028f * glim.ordinal) * ROOM; val y = h * 0.38f
        at.set(w / 2 - r, y - r, w / 2 + r, y + r); c.drawBitmap(art.animal(glim), null, at, if (times > 0) pic else unseen)
        text.textSize = h * 0.125f; text.color = Palette.TEXT; c.drawText(if (times > 0) glim.title else "?", w / 2, h * 0.82f, text)
        if (times > 0) { text.textSize = h * 0.095f; text.color = Palette.SOFT; c.drawText("×$times", w / 2, h * 0.94f, text) }
    }
}

/** The Moon on the card after a night, filling up a little more. */
@SuppressLint("ViewConstructor")
class MoonView(context: Context, private val art: CardArt) : View(context) {
    var full = 0f; set(v) { field = v; invalidate() }
    private val phase = MoonPhase()
    override fun onDraw(c: Canvas) = phase.draw(c, art.moon, width / 2f, height / 2f, minOf(width, height) * 0.46f, full)
}

/** One jar to choose, in its own glass. */
@SuppressLint("ViewConstructor")
class JarCard(context: Context, private val tint: Tint, private val owned: Boolean, private val on: Boolean) : View(context) {
    private val back = GlassDrawable(if (on) 0xFFFF6FA0.toInt() else 0xFF5A4AA8.toInt(), context.dp(18).toFloat(), clear = !on)
    private var art: JarArt? = null
    private val pic = Paint(Paint.FILTER_BITMAP_FLAG).apply { if (!owned) alpha = 90 }
    private val lock = Icon.LOCK.drawable(Palette.TEXT, context.dp(26))
    private val star = OneStar(context.dp(18))
    private val text = Paint(Paint.ANTI_ALIAS_FLAG).apply { typeface = Fonts.display; textAlign = Paint.Align.CENTER; color = Palette.TEXT }

    private val needs = "${tint.stars}"

    init { contentDescription = when { !owned -> "${tint.title}, needs ${tint.stars} stars"; on -> "${tint.title}, in use"; else -> tint.title } }

    override fun onSizeChanged(w: Int, h: Int, ow: Int, oh: Int) { back.setBounds(0, 0, w, h); art = JarArt(Jar.BOWL, tint, minOf(h * 0.66f / RIM, w * 0.8f / 10.6f), afloat = false) }

    override fun onDraw(c: Canvas) {
        back.draw(c)
        val w = width.toFloat(); val h = height.toFloat(); val j = art ?: return
        c.drawBitmap(j.back, w / 2 + j.left, h * 0.75f + j.top, pic); c.drawBitmap(j.front, w / 2 + j.left, h * 0.75f + j.top, pic)
        text.textSize = h * 0.115f
        if (owned) c.drawText(tint.title, w / 2, h * 0.92f, text)
        else {
            c.save(); c.translate(w / 2 - lock.intrinsicWidth / 2f, h * 0.42f - lock.intrinsicHeight / 2f); lock.draw(c); c.restore()
            val half = text.measureText(needs) / 2
            c.drawText(needs, w / 2 + star.intrinsicWidth * 0.6f, h * 0.92f, text)
            val x = (w / 2 - half - star.intrinsicWidth * 0.55f).toInt(); val y = (h * 0.88f - star.intrinsicHeight / 2f).toInt(); star.setBounds(x, y, x + star.intrinsicWidth, y + star.intrinsicHeight); star.draw(c)
        }
    }
}
