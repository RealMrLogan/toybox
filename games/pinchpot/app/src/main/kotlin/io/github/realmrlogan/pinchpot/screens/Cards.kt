package io.github.realmrlogan.pinchpot.screens

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import android.graphics.RectF
import android.view.View
import io.github.realmrlogan.gamekit.dp
import io.github.realmrlogan.pinchpot.ButtonStyle
import io.github.realmrlogan.pinchpot.ClayDrawable
import io.github.realmrlogan.pinchpot.Fonts
import io.github.realmrlogan.pinchpot.Icon
import io.github.realmrlogan.pinchpot.OneStar
import io.github.realmrlogan.pinchpot.Palette
import io.github.realmrlogan.pinchpot.StarsDrawable
import io.github.realmrlogan.pinchpot.lift
import io.github.realmrlogan.pinchpot.play.Clay
import io.github.realmrlogan.pinchpot.play.FoeKind
import io.github.realmrlogan.pinchpot.play.Kind
import io.github.realmrlogan.pinchpot.play.Level
import io.github.realmrlogan.pinchpot.play.Tool
import io.github.realmrlogan.pinchpot.scene.Art
import io.github.realmrlogan.pinchpot.scene.picture

/** The few pictures the cards show. Loaded when a card first needs them. */
class CardArt(private val c: Context, private val art: () -> Art?) {
    private val kept = HashMap<String, Bitmap>()
    fun named(name: String) = art()?.named(name) ?: kept.getOrPut(name) { c.assets.picture("folk/$name") } // only when a card is opened before everything has loaded
    fun of(k: Kind) = named("${k.name.lowercase()}-0")
    fun of(k: FoeKind) = named("${k.name.lowercase()}-w0")
    fun of(l: Level) = when { l.boss != null -> named(Art.face(l.boss)); l.fresh != null -> of(l.fresh); l.tip != null -> of(l.tip); else -> of(l.foes.last()) }
    fun of(t: Tool) = when (t) { Tool.HANDS -> named("lump"); Tool.WARM -> of(Kind.HONEYPOT); Tool.SPONGE -> named("scraper"); Tool.GLAZE -> of(Kind.CASTLE); Tool.MALLET -> named("mallet"); Tool.PADDLE -> named("tub-red"); Tool.PINS -> named("pin-0") }
}

private fun words(size: Float = 0f) = Paint(Paint.ANTI_ALIAS_FLAG).apply { typeface = Fonts.display; textAlign = Paint.Align.CENTER; color = Palette.INK; textSize = size }
/** Writes [s] no wider than [wide]. */
private fun Canvas.fit(s: String, x: Float, y: Float, size: Float, wide: Float, p: Paint) { p.textSize = size; val w = p.measureText(s); if (w > wide) p.textSize = size * wide / w; drawText(s, x, y, p) }

/** Something on a slab of clay that gives when it's pressed. */
@SuppressLint("ViewConstructor")
abstract class SlabCard(context: Context, colour: Int) : View(context) {
    private val back = ClayDrawable(colour, context.dp(18).toFloat())
    protected val pic = Paint(Paint.FILTER_BITMAP_FLAG); protected val dark = Paint(Paint.FILTER_BITMAP_FLAG).apply { colorFilter = PorterDuffColorFilter(0xFFB08A68.toInt(), PorterDuff.Mode.SRC_ATOP) }
    protected val text = words(); private val box = RectF()
    override fun drawableStateChanged() { super.drawableStateChanged(); val k = if (isPressed) 0.95f else 1f; scaleX = k; scaleY = k }
    override fun onDraw(c: Canvas) { back.setBounds(0, 0, width, height); back.draw(c) }
    /** Keeps the picture's own shape. */
    protected fun picture(c: Canvas, b: Bitmap, x: Float, y: Float, r: Float, p: Paint = pic) { val w = r * b.width / maxOf(b.width, b.height); val h = r * b.height / maxOf(b.width, b.height); box.set(x - w, y - h, x + w, y + h); c.drawBitmap(b, null, box, p) }
}

/** One level on the map: who is new there, its number and its stars. */
@SuppressLint("ViewConstructor")
class LevelCard(context: Context, val level: Level, private val art: CardArt, private val open: Boolean, next: Boolean, bits: Int, colour: Int, onClick: () -> Unit) : SlabCard(context, if (next) ButtonStyle.PRIMARY.colour else if (open) lift(colour, 0.25f) else ButtonStyle.LOCKED.colour) {
    private val stars = StarsDrawable(context.dp(17), context.dp(1)).apply { this.bits = bits }
    private val lock by lazy { Icon.LOCK.drawable(Palette.INK, context.dp(24)) }; private val number = "${level.number}"
    init { isEnabled = open; setOnClickListener { onClick() }; contentDescription = if (open) "${level.title}, ${Integer.bitCount(bits)} of 3 stars" else "${level.title}, locked" }

    override fun onDraw(c: Canvas) {
        super.onDraw(c); val w = width.toFloat(); val h = height.toFloat()
        picture(c, art.of(level), w * 0.60f, h * 0.37f, minOf(w * 0.44f, h * 0.44f), if (open) pic else dark)
        text.color = if (open) 0xFFFFFFFF.toInt() else Palette.INK; text.setShadowLayer(if (open) 5f else 0f, 0f, 2f, 0xC04A2416.toInt()); c.fit(number, w * 0.2f, h * 0.4f, h * 0.34f, w * 0.3f, text)
        if (open) { val s = stars.intrinsicWidth; val x = ((w - s) / 2).toInt(); val y = (h * 0.70f).toInt(); stars.setBounds(x, y, x + s, y + stars.intrinsicHeight); stars.draw(c) }
        else { c.save(); c.translate(w / 2 - lock.intrinsicWidth / 2f, h * 0.64f); lock.draw(c); c.restore() }
    }
}

/** Two dabs of clay with a plus between them. */
private fun Canvas.recipe(k: Kind, x: Float, y: Float, r: Float, p: Paint) {
    fun dab(c: Clay, at: Float) { p.style = Paint.Style.FILL; p.color = lift(Palette.of(c), -0.3f); drawCircle(at, y + r * 0.12f, r, p); p.color = Palette.of(c); drawCircle(at, y, r, p); p.color = 0x70FFFFFF; drawCircle(at - r * 0.3f, y - r * 0.35f, r * 0.24f, p) }
    val b = k.b
    if (b == null) dab(k.a, x) else { dab(k.a, x - r * 1.7f); dab(b, x + r * 1.7f); p.color = Palette.INK; drawRect(x - r * 0.42f, y - r * 0.1f, x + r * 0.42f, y + r * 0.1f, p); drawRect(x - r * 0.1f, y - r * 0.42f, x + r * 0.1f, y + r * 0.42f, p) }
}

/** One page of the colour book: what goes in, and who comes out. In the dark until it's been made. */
@SuppressLint("ViewConstructor")
class KindCard(context: Context, private val kind: Kind, private val made: Boolean, private val art: CardArt) : SlabCard(context, if (made) 0xFFFFE9C4.toInt() else 0xFFDCC09A.toInt()) {
    private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    init { val how = if (kind.b == null) kind.a.title else "${kind.a.title} and ${kind.b.title.lowercase()}"; contentDescription = if (made) "${kind.title}, $how. ${kind.does}" else "$how, not made yet" }
    override fun onDraw(c: Canvas) {
        super.onDraw(c); val w = width.toFloat(); val h = height.toFloat()
        picture(c, art.of(kind), w / 2, h * 0.32f, minOf(w * 0.42f, h * 0.36f), if (made) pic else dark)
        c.recipe(kind, w / 2, h * 0.62f, h * 0.045f, p)
        c.fit(if (made) kind.title else "?", w / 2, h * 0.78f, h * 0.115f, w * 0.88f, text); if (made) c.fit(kind.does, w / 2, h * 0.88f, h * 0.075f, w * 0.88f, text)
    }
}

/** One of the Crumbles, once it has been squashed. */
@SuppressLint("ViewConstructor")
class FoeCard(context: Context, private val kind: FoeKind, private val times: Int, private val art: CardArt) : SlabCard(context, if (times > 0) 0xFFE8D4F0.toInt() else 0xFFCDB8C8.toInt()) {
    private val count = "×$times"
    init { contentDescription = if (times > 0) "${kind.title}, $times squashed. ${kind.about}" else "Not met yet" }
    override fun onDraw(c: Canvas) {
        super.onDraw(c); val w = width.toFloat(); val h = height.toFloat()
        picture(c, art.of(kind), w / 2, h * 0.33f, minOf(w * 0.42f, h * 0.37f), if (times > 0) pic else dark)
        c.fit(if (times > 0) kind.title else "?", w / 2, h * 0.70f, h * 0.115f, w * 0.88f, text); if (times > 0) { c.fit(kind.about, w / 2, h * 0.80f, h * 0.075f, w * 0.88f, text); c.fit(count, w / 2, h * 0.89f, h * 0.075f, w * 0.8f, text) }
    }
}

/** One thing to bring from the workbench. */
@SuppressLint("ViewConstructor")
class ToolCard(context: Context, private val tool: Tool, private val owned: Boolean, on: Boolean, private val art: CardArt, onClick: () -> Unit) : SlabCard(context, if (on) 0xFFFF9A7A.toInt() else if (owned) 0xFFFFE9C4.toInt() else 0xFFDCC09A.toInt()) {
    private val star = OneStar(context.dp(20)); private val needs = "${tool.stars}"
    init { isEnabled = owned; setOnClickListener { onClick() }; contentDescription = when { !owned -> "${tool.title}, needs ${tool.stars} stars. ${tool.does}"; on -> "${tool.title}, in use. ${tool.does}"; else -> "${tool.title}. ${tool.does}" } }
    override fun onDraw(c: Canvas) {
        super.onDraw(c); val w = width.toFloat(); val h = height.toFloat()
        picture(c, art.of(tool), w / 2, h * 0.33f, minOf(w * 0.36f, h * 0.3f) * if (tool == Tool.HANDS) 0.7f else 1f, if (owned) pic else dark)
        c.fit(tool.title, w / 2, h * 0.70f, h * 0.115f, w * 0.88f, text)
        if (owned) c.fit(tool.does, w / 2, h * 0.82f, h * 0.08f, w * 0.88f, text)
        else { val s = star.intrinsicWidth; c.fit(needs, w / 2 + s * 0.6f, h * 0.87f, h * 0.12f, w * 0.4f, text); val x = (w / 2 - s * 0.9f).toInt(); val y = (h * 0.83f - s / 2f).toInt(); star.setBounds(x, y, x + s, y + s); star.draw(c) }
    }
}

/** What's new, before a level: a mix to try, or a Crumble to look out for. */
@SuppressLint("ViewConstructor")
class NewsView(context: Context, private val picture: Bitmap, private val title: String, private val line: String, private val mix: Kind?) : View(context) {
    private val p = Paint(Paint.ANTI_ALIAS_FLAG); private val pic = Paint(Paint.FILTER_BITMAP_FLAG); private val text = words().apply { textAlign = Paint.Align.LEFT }; private val box = RectF()
    init { contentDescription = "$title. $line" }
    override fun onDraw(c: Canvas) {
        val h = height.toFloat(); val w = width.toFloat(); p.color = 0x24A05A20; c.drawRoundRect(0f, 0f, w, h, h * 0.24f, h * 0.24f, p)
        box.set(h * 0.02f, h * 0.0f, h * 1.02f, h); c.drawBitmap(picture, null, box, pic)
        var x = h * 1.08f
        if (mix != null) { c.recipe(mix, x + h * (if (mix.b == null) 0.16f else 0.42f), h * 0.5f, h * 0.155f, p); x += h * if (mix.b == null) 0.42f else 0.92f }
        c.fit(title, x, h * 0.46f, h * 0.27f, w - x - h * 0.1f, text); c.fit(line, x, h * 0.76f, h * 0.2f, w - x - h * 0.1f, text)
    }
}
