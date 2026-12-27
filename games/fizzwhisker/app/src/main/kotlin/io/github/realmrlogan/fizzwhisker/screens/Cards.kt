package io.github.realmrlogan.fizzwhisker.screens

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import android.graphics.RectF
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.view.View
import io.github.realmrlogan.fizzwhisker.Fonts
import io.github.realmrlogan.fizzwhisker.Icon
import io.github.realmrlogan.fizzwhisker.Palette
import io.github.realmrlogan.fizzwhisker.PanelDrawable
import io.github.realmrlogan.fizzwhisker.play.Gadget
import io.github.realmrlogan.fizzwhisker.play.Jet
import io.github.realmrlogan.fizzwhisker.play.Mission
import io.github.realmrlogan.fizzwhisker.play.Place
import io.github.realmrlogan.fizzwhisker.play.Ride
import io.github.realmrlogan.fizzwhisker.play.Suit
import io.github.realmrlogan.fizzwhisker.play.TUNING
import io.github.realmrlogan.fizzwhisker.play.Wear
import io.github.realmrlogan.fizzwhisker.scene.PIXELS
import io.github.realmrlogan.fizzwhisker.scene.PlaceArt
import io.github.realmrlogan.fizzwhisker.scene.Pose
import io.github.realmrlogan.fizzwhisker.scene.captain
import io.github.realmrlogan.fizzwhisker.scene.file
import io.github.realmrlogan.fizzwhisker.scene.picture
import io.github.realmrlogan.gamekit.dp

/** The few pictures the cards show. Each is loaded when a card first needs it. */
class CardArt(private val c: Context) {
    private val kept = HashMap<String, Bitmap>()
    private fun keep(name: String, make: () -> Bitmap) = kept.getOrPut(name) { make().apply { setHasMipMap(true) } }
    fun of(path: String) = keep(path) { c.assets.picture(path) }
    val cap get() = of("pick/cap0")
    fun captain(s: Suit, j: Jet, p: Pose) = keep("$s $j $p") { c.assets.captain(s, j, p) }
    fun boss(p: Place) = of("boss/${PlaceArt.BOSSES[p.ordinal]}-calm")
    fun jet(j: Jet) = keep("jet $j") { val b = c.assets.picture("jet/${j.file}"); val s = 116; Bitmap.createBitmap(b, 60, 135, s, s + 14) }
    /** Rides without anybody in them, put together from their parts: which, then how far right and down of the middle in units, and how big. */
    fun ride(r: Ride) = keep("ride $r") {
        val all = Bitmap.createBitmap(372, 372, Bitmap.Config.ARGB_8888); val to = Canvas(all); val p = Paint(Paint.FILTER_BITMAP_FLAG)
        fun put(name: String, x: Float, y: Float, k: Float = 1f) { val b = of("ride/$name"); val w = b.width * k; val h = b.height * k; val cx = 186 + x * PIXELS; val cy = 186 + y * PIXELS; to.drawBitmap(b, null, RectF(cx - w / 2, cy - h / 2, cx + w / 2, cy + h / 2), p) }
        when (r) {
            Ride.BALL -> { put("ball-back", 0f, 0f); put("ball", 0f, 0f); put("ball-shine", 0f, 0f) }
            Ride.STOMPER -> { put("leg0", 0.42f, 0.55f); put("stomp-back", 0f, -0.1f); put("stomp", 0f, -0.1f); put("leg1", -0.18f, 0.58f) }
            Ride.COPTER -> { put("copter-back", 0f, 0.1f, 0.95f); put("copter", 0f, 0.1f, 0.95f); put("blade0", -0.1f, -1.02f, 0.95f) }
            Ride.SCOOTER -> { put("wheel", -0.7f, 0.6f, 0.95f); put("wheel", 0.9f, 0.6f, 0.95f); put("scoot", 0f, 0.1f, 0.95f) }
            Ride.BOOTH -> { put("booth-back", 0f, 0f); put("booth", 0f, 0f) }
            Ride.WHALE -> { put("whale", 0f, 0.2f, 0.85f); put("basket", 0f, 1.12f, 0.75f) }
        }
        all
    }
}

/** A panel that a list is made of. */
abstract class Tile(context: Context, colour: Int) : View(context) {
    private val back = PanelDrawable(colour, context.dp(4).toFloat(), round = 0.08f)
    protected val pic = Paint(Paint.FILTER_BITMAP_FLAG)
    protected val unseen = Paint(Paint.FILTER_BITMAP_FLAG).apply { colorFilter = PorterDuffColorFilter(0xFFB4ABC2.toInt(), PorterDuff.Mode.SRC_IN) }
    protected val title = Paint(Paint.ANTI_ALIAS_FLAG).apply { typeface = Fonts.display; textAlign = Paint.Align.CENTER; color = Palette.INK }
    protected val small = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { typeface = Fonts.text; color = Palette.INK }
    protected val flat = Paint(Paint.ANTI_ALIAS_FLAG)
    private val at = RectF()

    protected fun put(c: Canvas, b: Bitmap, x: Float, y: Float, w: Float, h: Float, p: Paint = pic) { val k = minOf(w / b.width, h / b.height); at.set(x - b.width * k / 2, y - b.height * k / 2, x + b.width * k / 2, y + b.height * k / 2); c.drawBitmap(b, null, at, p) }
    protected fun fit(c: Canvas, s: String, x: Float, y: Float, size: Float, most: Float, p: Paint = title) { p.textSize = size; val w = p.measureText(s); if (w > most) p.textSize = size * most / w; c.drawText(s, x, y, p) }
    /** Words over as many lines as it takes, as large as [size] or smaller if they don't fit in [h]. */
    protected fun block(c: Canvas, s: String, x: Float, y: Float, w: Float, h: Float, size: Float, align: Layout.Alignment = Layout.Alignment.ALIGN_CENTER, middle: Boolean = false) {
        var z = size; var l: StaticLayout
        while (true) { small.textSize = z; l = StaticLayout.Builder.obtain(s, 0, s.length, small, w.toInt()).setAlignment(align).setIncludePad(false).build(); if (l.height <= h || z < 8) break; z *= 0.94f }
        c.save(); c.translate(x, y + if (middle) (h - l.height) / 2 else 0f); l.draw(c); c.restore()
    }
    protected fun price(c: Canvas, cap: Bitmap, n: String, x: Float, y: Float, size: Float) { title.textSize = size; val w = title.measureText(n); put(c, cap, x - w / 2 - size * 0.12f, y - size * 0.36f, size * 1.1f, size * 1.1f); c.drawText(n, x + size * 0.55f, y, title) }
    override fun onSizeChanged(w: Int, h: Int, ow: Int, oh: Int) = back.setBounds(0, 0, w, h)
    override fun drawableStateChanged() { super.drawableStateChanged(); val k = if (isPressed) 0.95f else 1f; scaleX = k; scaleY = k }
    override fun onDraw(c: Canvas) = back.draw(c)
}

private fun shade(owned: Boolean, on: Boolean) = if (on) Palette.YELLOW else if (owned) Palette.WHITE else 0xFFEFE8F3.toInt()

/** A suit or a jet, and what it takes to get it. */
@SuppressLint("ViewConstructor")
class WearCard(context: Context, val wear: Wear, private val owned: Boolean, private val on: Boolean, private val art: CardArt, private val picture: Bitmap) : Tile(context, shade(owned, on)) {
    init { contentDescription = when { on -> "${wear.title}, in use"; owned -> wear.title; wear.won != null -> "${wear.title}. ${wear.won!!.line}"; else -> "${wear.title}, ${wear.price} caps" } }
    override fun onDraw(c: Canvas) {
        super.onDraw(c)
        val w = width.toFloat() - context.dp(4); val h = height.toFloat() - context.dp(4)
        put(c, picture, w / 2, h * 0.36f, w * 0.94f, h * 0.68f, if (owned || wear.won == null) pic else unseen)
        fit(c, wear.title, w / 2, h * 0.80f, h * 0.125f, w * 0.88f)
        val won = wear.won
        if (on) { small.textAlign = Paint.Align.CENTER; fit(c, "Wearing it", w / 2, h * 0.93f, h * 0.10f, w * 0.88f, small) }
        else if (!owned && won != null) { small.textAlign = Paint.Align.CENTER; fit(c, won.line, w / 2, h * 0.93f, h * 0.10f, w * 0.88f, small) }
        else if (owned) { small.textAlign = Paint.Align.CENTER; fit(c, "Tap to wear", w / 2, h * 0.93f, h * 0.10f, w * 0.88f, small) }
        else price(c, art.cap, "${wear.price}", w / 2, h * 0.94f, h * 0.12f)
    }
}

/** A ride and how far it is tuned. */
@SuppressLint("ViewConstructor")
class RideCard(context: Context, val ride: Ride, private val level: Int, private val next: Int?, private val art: CardArt) : Tile(context, if (next == null) Palette.YELLOW else Palette.WHITE) {
    init { contentDescription = "${ride.title}. ${ride.how} Tuned $level of ${TUNING.size}." + if (next != null) " Next, for $next caps: ${TUNING[level]}" else "" }
    override fun onDraw(c: Canvas) {
        super.onDraw(c)
        val w = width.toFloat() - context.dp(4); val h = height.toFloat() - context.dp(4); val s = minOf(h * 0.8f, w * 0.34f); val x = s + h * 0.10f; val wide = w - x - h * 0.08f
        put(c, art.ride(ride), s / 2 + h * 0.05f, h * 0.46f, s, s)
        title.textAlign = Paint.Align.LEFT; fit(c, ride.title, x, h * 0.21f, h * 0.17f, wide)
        block(c, ride.how, x, h * 0.26f, wide, h * 0.22f, h * 0.105f, Layout.Alignment.ALIGN_NORMAL)
        val q = h * 0.085f; for (i in TUNING.indices) { flat.color = Palette.INK; c.drawRect(x + i * q * 2.6f, h * 0.52f, x + i * q * 2.6f + q * 2.2f, h * 0.52f + q, flat); flat.color = if (i < level) Palette.TEAL else Palette.LOCKED; val e = q * 0.2f; c.drawRect(x + i * q * 2.6f + e, h * 0.52f + e, x + i * q * 2.6f + q * 2.2f - e, h * 0.52f + q - e, flat) }
        if (next == null) { block(c, "All tuned up!", x, h * 0.66f, wide, h * 0.24f, h * 0.12f, Layout.Alignment.ALIGN_NORMAL) } else {
            block(c, TUNING[level], x, h * 0.64f, wide, h * 0.16f, h * 0.105f, Layout.Alignment.ALIGN_NORMAL)
            title.textAlign = Paint.Align.CENTER; price(c, art.cap, "$next", x + h * 0.26f, h * 0.94f, h * 0.13f); title.textAlign = Paint.Align.LEFT
        }
        title.textAlign = Paint.Align.CENTER
    }
}

/** A gadget: its icon, what it does and what it costs. */
@SuppressLint("ViewConstructor")
class GadgetCard(context: Context, val gadget: Gadget, private val owned: Boolean, private val on: Boolean, private val art: CardArt) : Tile(context, shade(owned, on)) {
    init { contentDescription = "${gadget.title}. ${gadget.line}" + if (on) " In use" else if (owned) "" else " ${gadget.price} caps" }
    override fun onDraw(c: Canvas) {
        super.onDraw(c)
        val w = width.toFloat() - context.dp(4); val h = height.toFloat() - context.dp(4); val s = h * 0.60f; val x = s + h * 0.16f; val wide = w - x - h * 0.08f
        put(c, art.of(PICTURES[gadget.ordinal]), s / 2 + h * 0.08f, h * 0.46f, s, s, pic)
        title.textAlign = Paint.Align.LEFT; fit(c, gadget.title, x, h * 0.27f, h * 0.20f, wide); title.textAlign = Paint.Align.CENTER
        block(c, gadget.line, x, h * 0.34f, wide, h * 0.34f, h * 0.14f, Layout.Alignment.ALIGN_NORMAL)
        if (!owned) price(c, art.cap, "${gadget.price}", x + h * 0.30f, h * 0.91f, h * 0.17f)
        else { small.textAlign = Paint.Align.LEFT; small.textSize = h * 0.14f; c.drawText(if (on) "Wearing it" else "Tap to wear", x, h * 0.89f, small) }
    }
    private companion object { val PICTURES = arrayOf("pick/magnet", "pick/bubble", "trap/cork", "pick/crate", "bot/0-foam", "pick/shaken", "bit/blast", "pick/mint", "word/whisker", "word/boom") }
}

/** One mission, with a tick or how far it is. */
@SuppressLint("ViewConstructor")
class MissionRow(context: Context, m: Mission, private val done: Boolean, private val soFar: Int) : Tile(context, if (done) Palette.YELLOW else Palette.WHITE) {
    private val line = m.text; private val n = m.n; private val once = m.once
    private val tick = Icon.TICK.drawable(Palette.GREEN, context.dp(30))
    init { contentDescription = line + if (done) ", done" else if (!once) ", $soFar of $n" else "" }
    override fun onDraw(c: Canvas) {
        super.onDraw(c)
        val w = width.toFloat() - context.dp(4); val h = height.toFloat() - context.dp(4); val s = h * 0.5f; val count = !done && !once && n > 1
        flat.color = Palette.INK; c.drawCircle(h * 0.5f, h / 2, s * 0.62f, flat); flat.color = Palette.PAPER; c.drawCircle(h * 0.5f, h / 2, s * 0.52f, flat)
        if (done) { val k = (s * 0.8f).toInt(); val x = (h * 0.5f).toInt() - k / 2; val y = (h / 2).toInt() - k / 2; tick.setBounds(x, y, x + k, y + k); tick.draw(c) }
        val side = if (count) h * 1.35f else h * 0.2f
        block(c, line, h * 1.0f, h * 0.12f, w - h * 1.0f - side, h * 0.76f, h * 0.32f, Layout.Alignment.ALIGN_NORMAL, middle = true)
        if (count) fit(c, "$soFar/$n", w - h * 0.72f, h * 0.60f, h * 0.30f, h * 1.15f)
    }
}

/** A place that a run can begin from. */
@SuppressLint("ViewConstructor")
class PlaceCard(context: Context, val place: Place, private val open: Boolean, on: Boolean, private val beaten: Boolean, private val art: CardArt) : Tile(context, if (on) Palette.YELLOW else if (open) Palette.WHITE else 0xFFEFE8F3.toInt()) {
    private val line = if (open) place.title else "Beat ${Place.entries[place.ordinal - 1].boss}"
    init { contentDescription = if (open) place.title else "${place.title}, locked. $line" }
    override fun onDraw(c: Canvas) {
        super.onDraw(c)
        val w = width.toFloat() - context.dp(4); val h = height.toFloat() - context.dp(4)
        put(c, art.boss(place), w / 2, h * 0.38f, w * 0.80f, h * 0.62f, if (open) pic else unseen)
        fit(c, line, w / 2, h * 0.84f, h * 0.125f, w * 0.90f)
        if (beaten) { small.textAlign = Paint.Align.CENTER; fit(c, "${place.boss} is beaten", w / 2, h * 0.95f, h * 0.085f, w * 0.88f, small) }
    }
}
