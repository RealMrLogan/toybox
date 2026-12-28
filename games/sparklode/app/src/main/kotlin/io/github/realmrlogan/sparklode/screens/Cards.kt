package io.github.realmrlogan.sparklode.screens

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.CornerPathEffect
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import android.graphics.RectF
import android.graphics.Shader
import android.view.View
import android.view.ViewGroup
import io.github.realmrlogan.gamekit.dp
import io.github.realmrlogan.sparklode.CutDrawable
import io.github.realmrlogan.sparklode.Fonts
import io.github.realmrlogan.sparklode.Icon
import io.github.realmrlogan.sparklode.OneStar
import io.github.realmrlogan.sparklode.Palette
import io.github.realmrlogan.sparklode.StarsDrawable
import io.github.realmrlogan.sparklode.fade
import io.github.realmrlogan.sparklode.lift
import io.github.realmrlogan.sparklode.play.Cut
import io.github.realmrlogan.sparklode.play.Level
import io.github.realmrlogan.sparklode.play.PER_PLACE
import io.github.realmrlogan.sparklode.play.Place
import io.github.realmrlogan.sparklode.play.Treasure
import io.github.realmrlogan.sparklode.scene.Art
import io.github.realmrlogan.sparklode.scene.Mood
import io.github.realmrlogan.sparklode.scene.picture
import kotlin.math.cos
import kotlin.math.sin

/** The few pictures the cards show. Loaded when a card first needs them. */
class CardArt(private val c: Context) {
    private val kept = HashMap<String, Bitmap>()
    private fun small(path: String, smaller: Int) = kept.getOrPut(path) { c.assets.picture(path, smaller) }
    fun treasure(t: Treasure) = small("treasures/${t.name.lowercase()}", 1)
    fun place(p: Place) = small("places/${p.name.lowercase()}-wide", 2)
    fun mudge(m: Mood) = small("mudge/${m.name.lowercase()}", 1)
    /** Four of the stones, side by side, in one cut. */
    fun stones(cut: Cut): Bitmap = kept.getOrPut("cut${cut.name}") {
        val all = c.assets.picture("stones/${cut.name.lowercase()}"); val s = 144
        Bitmap.createBitmap(4 * s, s, Bitmap.Config.ARGB_8888).also { b -> val to = Canvas(b); for ((i, k) in intArrayOf(0, 3, 4, 2).withIndex()) to.drawBitmap(all, Art.stone(k), RectF(i * s.toFloat(), 0f, (i + 1) * s.toFloat(), s.toFloat()), null); all.recycle() }
    }
}

private fun words(centred: Boolean = true) = Paint(Paint.ANTI_ALIAS_FLAG).apply { typeface = Fonts.display; if (centred) textAlign = Paint.Align.CENTER; color = Palette.TEXT; setShadowLayer(4f, 0f, 2f, 0xC0100618.toInt()) }

/** One level on the map: a cut stone with its number, and its stars below. */
@SuppressLint("ViewConstructor")
class LevelCard(context: Context, val level: Level, private val bits: Int, open: Boolean, private val next: Boolean, onClick: () -> Unit) : View(context) {
    private val stone = CutDrawable(if (next) 0xFFF0962A.toInt() else if (open) lift(Palette.of(level.place), -0.35f) else 0xFF4A3F5C.toInt(), context.dp(6).toFloat())
    private val stars = StarsDrawable(context.dp(if (context.resources.configuration.smallestScreenWidthDp >= 600) 25 else 17), context.dp(1)).apply { bits = this@LevelCard.bits }
    private val lock = Icon.LOCK.drawable(0xFFB9A8D0.toInt(), context.dp(24))
    private val text = words(); private val number = "${level.number}"

    init {
        isEnabled = open; setOnClickListener { onClick() }
        contentDescription = if (open) "Level ${level.number}, ${Integer.bitCount(bits)} of 3 stars" else "Level ${level.number}, locked"
    }

    override fun drawableStateChanged() { super.drawableStateChanged(); val k = if (isPressed) 0.93f else 1f; scaleX = k; scaleY = k }

    override fun onDraw(c: Canvas) {
        val w = width; val s = (w * 0.86f).toInt(); val x = (w - s) / 2
        stone.setBounds(x, 0, x + s, s); stone.draw(c)
        if (isEnabled) { text.textSize = s * 0.46f; c.drawText(number, w / 2f, s * 0.66f, text) } else { c.save(); c.translate(w / 2f - lock.intrinsicWidth / 2f, s / 2f - lock.intrinsicHeight / 2f); lock.draw(c); c.restore() }
        if (isEnabled) { val sw = stars.intrinsicWidth; stars.setBounds((w - sw) / 2, s - context.dp(3), (w + sw) / 2, s - context.dp(3) + stars.intrinsicHeight); stars.draw(c) }
    }
}

/** One place on the way down the mountain: its picture, a rail winding through it, and its eight levels on the rail. */
@SuppressLint("ViewConstructor")
class PlaceMap(context: Context, private val place: Place, private val art: CardArt, private val cards: List<LevelCard>, private val across: Int, private val at: LevelCard?) : ViewGroup(context) {
    private val pic = Paint(Paint.FILTER_BITMAP_FLAG); private val p = Paint(Paint.ANTI_ALIAS_FLAG); private val rail = Path(); private val text = words(centred = false)
    private var shade: Shader? = null; private val box = RectF()

    init { setWillNotDraw(false); clipChildren = false; for (c in cards) addView(c) }

    private val size get() = (width / (across + 1.2f)).coerceAtMost(context.dp(132).toFloat())
    private fun tall(w: Int) = if (across == 4) (w * 1.02f).toInt() else (w * 0.40f).toInt().coerceAtLeast(context.dp(230))

    override fun onMeasure(ws: Int, hs: Int) { val w = MeasureSpec.getSize(ws); setMeasuredDimension(w, tall(w)); val s = MeasureSpec.makeMeasureSpec((w / (across + 1.2f)).coerceAtMost(context.dp(132).toFloat()).toInt(), MeasureSpec.EXACTLY); for (c in cards) c.measure(s, MeasureSpec.makeMeasureSpec(MeasureSpec.getSize(s) + context.dp(14), MeasureSpec.EXACTLY)) }

    /** Along the rail: one wave across, or two rows that wind back. */
    private fun x(i: Int): Float { val row = i / across; val k = i % across; val along = if (row % 2 == 0) k else across - 1 - k; return width * (0.09f + 0.82f * along / (across - 1)) }
    private fun y(i: Int): Float { val rows = PER_PLACE / across; val row = i / across; return height * (0.24f + 0.70f * (row + 0.5f) / rows) + (if (i % 2 == 0) 1 else -1) * height * (if (across == 4) 0.055f else 0.085f) }

    override fun onLayout(changed: Boolean, l: Int, t: Int, r: Int, b: Int) {
        rail.rewind(); rail.moveTo(x(0), y(0)); for (i in 1 until PER_PLACE) rail.lineTo(x(i), y(i))
        for ((i, c) in cards.withIndex()) { val cx = x(i).toInt() - c.measuredWidth / 2; val cy = y(i).toInt() - c.measuredWidth / 2; c.layout(cx, cy, cx + c.measuredWidth, cy + c.measuredHeight) }
        shade = LinearGradient(0f, 0f, 0f, height.toFloat(), intArrayOf(Palette.PAGE, 0x30100618, 0x30100618, Palette.PAGE), floatArrayOf(0f, 0.16f, 0.84f, 1f), Shader.TileMode.CLAMP)
    }

    override fun onDraw(c: Canvas) {
        val b = art.place(place); val w = width.toFloat(); val h = height.toFloat(); val k = maxOf(w / b.width, h / b.height); val y = (h - b.height * k) / 2; val x = (w - b.width * k) / 2
        c.save(); c.clipRect(0f, 0f, w, h); box.set(x, y, x + b.width * k, y + b.height * k); c.drawBitmap(b, null, box, pic); p.shader = shade; p.style = Paint.Style.FILL; c.drawRect(0f, 0f, w, h, p); p.shader = null; c.restore()
        p.style = Paint.Style.STROKE; p.pathEffect = CornerPathEffect(size); p.strokeCap = Paint.Cap.ROUND
        p.strokeWidth = size * 0.20f; p.color = 0xC0100618.toInt(); c.drawPath(rail, p); p.strokeWidth = size * 0.09f; p.color = lift(Palette.of(place), -0.1f); c.drawPath(rail, p); p.pathEffect = null
        text.textSize = minOf(h * 0.13f, context.dp(34).toFloat()); text.color = lift(Palette.of(place), 0.45f); c.drawText(place.title, context.dp(18).toFloat(), h * 0.17f, text)
    }

    override fun dispatchDraw(c: Canvas) {
        super.dispatchDraw(c)
        val card = at ?: return // Mudge stands by the level that's next
        val m = art.mudge(Mood.IDLE); val t = size * 0.92f; val x = card.left + card.width * 0.92f; val y = card.top - t * 0.22f; box.set(x - t * 0.44f, y - t * 0.5f, x + t * 0.44f, y + t * 0.5f); c.drawBitmap(m, null, box, pic)
    }
}

/** One treasure in the collection, a dark shape until it has been dug up. */
@SuppressLint("ViewConstructor")
class TreasureCard(context: Context, private val treasure: Treasure, private val found: Boolean, private val art: CardArt) : View(context) {
    private val back = CutDrawable(if (found) 0xFF6A3DA0.toInt() else 0xFF3A2C50.toInt(), context.dp(5).toFloat())
    private val pic = Paint(Paint.FILTER_BITMAP_FLAG).apply { if (!found) colorFilter = PorterDuffColorFilter(0xFF1A1028.toInt(), PorterDuff.Mode.SRC_ATOP) }
    private val text = words(); private val box = RectF()

    init { contentDescription = if (found) treasure.title else "Not found yet" }

    override fun onDraw(c: Canvas) {
        val w = width.toFloat(); val h = height.toFloat(); back.setBounds(0, 0, width, height); back.draw(c)
        val b = art.treasure(treasure); val k = minOf(w * 0.74f / b.width, h * 0.62f / b.height); val hw = b.width * k / 2; val hh = b.height * k / 2
        box.set(w / 2 - hw, h * 0.43f - hh, w / 2 + hw, h * 0.43f + hh); c.drawBitmap(b, null, box, pic)
        text.textSize = h * 0.12f; val s = if (found) treasure.title else "?"; val wide = text.measureText(s); if (wide > w * 0.86f) text.textSize *= w * 0.86f / wide
        c.drawText(s, w / 2, h * 0.89f, text)
    }
}

/** One way to cut the stones. */
@SuppressLint("ViewConstructor")
class CutCard(context: Context, private val cut: Cut, private val owned: Boolean, private val on: Boolean, private val art: CardArt) : View(context) {
    private val back = CutDrawable(if (on) 0xFFF0962A.toInt() else if (owned) 0xFF6A3DA0.toInt() else 0xFF3A2C50.toInt(), context.dp(7).toFloat())
    private val pic = Paint(Paint.FILTER_BITMAP_FLAG).apply { if (!owned) alpha = 110 }
    private val text = words(); private val star = OneStar(context.dp(22)); private val lock = Icon.LOCK.drawable(Palette.TEXT, context.dp(24)); private val box = RectF(); private val needs = "${cut.stars}"

    init { contentDescription = when { !owned -> "${cut.title}, needs ${cut.stars} stars"; on -> "${cut.title}, in use"; else -> cut.title } }

    override fun drawableStateChanged() { super.drawableStateChanged(); val k = if (isPressed) 0.97f else 1f; scaleX = k; scaleY = k }

    override fun onDraw(c: Canvas) {
        val w = width.toFloat(); val h = height.toFloat(); back.setBounds(0, 0, width, height); back.draw(c)
        val b = art.stones(cut); val k = minOf(w * 0.86f / b.width, h * 0.52f / b.height); val hw = b.width * k / 2; val hh = b.height * k / 2; box.set(w / 2 - hw, h * 0.38f - hh, w / 2 + hw, h * 0.38f + hh); c.drawBitmap(b, null, box, pic)
        text.textSize = minOf(h * 0.17f, context.dp(30).toFloat())
        if (owned) c.drawText(cut.title, w / 2, h * 0.84f, text)
        else {
            c.save(); c.translate(w / 2 - lock.intrinsicWidth * 2.2f, h * 0.78f - lock.intrinsicHeight / 2f); lock.draw(c); c.restore()
            val x = (w / 2 - star.intrinsicWidth * 0.5f).toInt(); val y = (h * 0.78f - star.intrinsicHeight / 2f).toInt(); star.setBounds(x, y, x + star.intrinsicWidth, y + star.intrinsicHeight); star.draw(c)
            c.drawText(needs, w / 2 + star.intrinsicWidth * 1.7f, h * 0.84f, text)
        }
    }
}

/** A treasure on the card after a level, in a burst of light. */
@SuppressLint("ViewConstructor")
class FoundView(context: Context, private val picture: Bitmap) : View(context) {
    private val pic = Paint(Paint.FILTER_BITMAP_FLAG); private val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Palette.GOLD.fade(60) }; private val rays = Path(); private val box = RectF()
    override fun onSizeChanged(w: Int, h: Int, ow: Int, oh: Int) { rays.rewind(); val r = minOf(w, h) / 2f; for (k in 0 until 12) { val a = k * 0.5236f; rays.moveTo(w / 2f, h / 2f); rays.lineTo(w / 2f + cos(a - 0.12f) * r, h / 2f + sin(a - 0.12f) * r); rays.lineTo(w / 2f + cos(a + 0.12f) * r, h / 2f + sin(a + 0.12f) * r); rays.close() } }
    override fun onDraw(c: Canvas) { c.drawPath(rays, p); val k = minOf(width * 0.82f / picture.width, height * 0.82f / picture.height); val hw = picture.width * k / 2; val hh = picture.height * k / 2; box.set(width / 2f - hw, height / 2f - hh, width / 2f + hw, height / 2f + hh); c.drawBitmap(picture, null, box, pic) }
}
