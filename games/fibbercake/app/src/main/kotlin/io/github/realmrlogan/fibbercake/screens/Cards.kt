package io.github.realmrlogan.fibbercake.screens

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.drawable.Drawable
import android.os.Handler
import android.os.Looper
import android.view.View
import io.github.realmrlogan.fibbercake.BiscuitDrawable
import io.github.realmrlogan.fibbercake.Fonts
import io.github.realmrlogan.fibbercake.Icon
import io.github.realmrlogan.fibbercake.OneStar
import io.github.realmrlogan.fibbercake.Palette
import io.github.realmrlogan.fibbercake.StarsDrawable
import io.github.realmrlogan.fibbercake.play.Cake
import io.github.realmrlogan.fibbercake.play.Filling
import io.github.realmrlogan.fibbercake.play.Knife
import io.github.realmrlogan.fibbercake.play.Level
import io.github.realmrlogan.fibbercake.play.Line
import io.github.realmrlogan.fibbercake.play.Outlines
import io.github.realmrlogan.fibbercake.scene.CakeArt
import io.github.realmrlogan.fibbercake.scene.Slab
import io.github.realmrlogan.fibbercake.scene.fit
import io.github.realmrlogan.fibbercake.scene.low
import io.github.realmrlogan.fibbercake.scene.picture
import io.github.realmrlogan.gamekit.dp
import java.util.concurrent.Executors
import kotlin.math.min

/** The pictures the cards show, small. They're made in the background, one after the other, and stay. */
class CardArt(private val c: Context, private val outlines: () -> Outlines) {
    private val kept = HashMap<String, Bitmap>(); private val asked = HashMap<String, ArrayList<View>>()
    private val maker = Executors.newSingleThreadExecutor { Thread(it).apply { priority = Thread.MIN_PRIORITY } }; private val main = Handler(Looper.getMainLooper())
    /** The picture, or null while it isn't ready: then [v] is drawn again once it is. */
    private fun get(name: String, v: View?, make: () -> Bitmap): Bitmap? {
        kept[name]?.let { return it }
        asked[name]?.let { if (v != null && v !in it) it += v; return null }
        asked[name] = listOfNotNull(v).toCollection(ArrayList())
        if (!maker.isShutdown) maker.execute { val b = make(); main.post { kept[name] = b; asked.remove(name)?.forEach(View::invalidate) } }
        return null
    }
    fun cake(k: Cake, v: View? = null) = get("cake ${k.file}", v) { c.assets.picture("cake/${k.file}").fit(c.dp(96).coerceAtMost(180)) }
    fun knife(k: Knife, v: View) = get("knife ${k.low()}", v) { c.assets.picture("knife/${k.low()}").fit(c.dp(110).coerceAtMost(220)) }
    /** The top of a tall cake, cut open to show the filling. */
    fun slice(f: Filling, v: View) = get("slice ${f.low()}", v) {
        val s = c.dp(150).coerceAtMost(300); val b = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888); val u = s / 860f; val high = 300f
        val top = outlines()[Cake.BURGER].split(Line(0f, 540f, 1000f, 470f)).toList().flatten().minBy { it.cy }
        Slab(top, CakeArt(bun, f)).apply { pose(0f, high); draw(Canvas(b), s / 2f - high * .17f * u, s / 2f - high * .47f * u, u, shadow = false) }
        b
    }
    private val bun by lazy { c.assets.picture("cake/${Cake.BURGER.file}") }
    /** Makes all the small cakes before anyone looks for them. */
    fun warm() { for (k in Cake.entries) cake(k) }
    fun release() = maker.shutdownNow()
}

/** What all cards share: an iced biscuit that gives a little when it's pressed. */
abstract class Biscuit(context: Context, colour: Int) : View(context) {
    protected val back = BiscuitDrawable(colour, context.dp(18).toFloat(), lip = context.dp(4).toFloat())
    protected val pic = Paint(Paint.FILTER_BITMAP_FLAG)
    protected val text = Paint(Paint.ANTI_ALIAS_FLAG).apply { typeface = Fonts.display; textAlign = Paint.Align.CENTER; color = Palette.CREAM }
    private val at = RectF()
    init { isSoundEffectsEnabled = false }
    override fun onSizeChanged(w: Int, h: Int, ow: Int, oh: Int) = back.setBounds(0, 0, w, h)
    override fun drawableStateChanged() { super.drawableStateChanged(); val k = if (isPressed) .95f else 1f; scaleX = k; scaleY = k }
    protected fun put(c: Canvas, b: Bitmap, x: Float, y: Float, size: Float) { at.set(x - size / 2, y - size / 2, x + size / 2, y + size / 2); c.drawBitmap(b, null, at, pic) }
    /** Words as big as [size], or smaller if there isn't room. */
    protected fun words(c: Canvas, s: String, x: Float, y: Float, size: Float, room: Float) { text.textSize = size; val w = text.measureText(s); if (w > room) text.textSize = size * room / w; c.drawText(s, x, y, text) }
    protected fun put(c: Canvas, d: Drawable, x: Float, y: Float) { val w = d.intrinsicWidth; val h = d.intrinsicHeight; c.save(); c.translate(x - w / 2f, y - h / 2f); d.setBounds(0, 0, w, h); d.draw(c); c.restore() }
}

/** One level: its cake, its number and its stars. */
@SuppressLint("ViewConstructor")
class LevelCard(context: Context, val level: Level, private val art: CardArt, private val open: Boolean, next: Boolean, bits: Int, onClick: () -> Unit) :
    Biscuit(context, if (!open) Palette.STALE else if (next) Palette.PINK else Palette.of(level.world)) {
    private val stars = StarsDrawable(context.dp(17), context.dp(2), 0x554B2A24).apply { this.bits = bits }
    private val lock = Icon.LOCK.drawable(Palette.CREAM, context.dp(26)); private val number = "${level.inWorld + 1}"
    private val sort = if (level.isSpot) "?" else if (level.big) "!" else ""
    init { isEnabled = open; setOnClickListener { onClick() }; contentDescription = "Level ${level.index + 1}, ${level.cake.title}" + if (open) ", ${Integer.bitCount(bits)} of 3 stars" else ", locked" }
    override fun onDraw(c: Canvas) {
        back.draw(c); val w = width.toFloat(); val h = height * .95f
        pic.alpha = if (open) 255 else 90; art.cake(level.cake, this)?.let { put(c, it, w * .5f, h * .42f, min(w * .78f, h * .66f)) }; pic.alpha = 255
        if (!open) put(c, lock, w / 2, h * .42f)
        text.textAlign = Paint.Align.LEFT; text.textSize = h * .20f; text.color = Palette.CREAM; c.drawText(number, w * .10f, h * .25f, text); text.textAlign = Paint.Align.RIGHT; c.drawText(sort, w * .90f, h * .25f, text)
        put(c, stars, w / 2, h * .86f)
    }
}

/** One filling or knife to choose. */
@SuppressLint("ViewConstructor")
class TreatCard(context: Context, private val title: String, private val needs: Int, private val owned: Boolean, on: Boolean, private val round: Boolean, private val picture: (View) -> Bitmap?, onClick: () -> Unit) : Biscuit(context, if (on) Palette.PINK else if (owned) Palette.MINT else Palette.STALE) {
    private val star = OneStar(context.dp(20)); private val lock = Icon.LOCK.drawable(Palette.CREAM, context.dp(28)); private val number = "$needs"
    init { isEnabled = owned; setOnClickListener { onClick() }; contentDescription = if (!owned) "$title, needs $needs stars" else if (on) "$title, in use" else title }
    override fun onDraw(c: Canvas) {
        back.draw(c); val w = width.toFloat(); val h = height * .95f; pic.alpha = if (owned) 255 else 110
        picture(this)?.let { put(c, it, w / 2, h * .42f, min(w * if (round) .82f else .80f, h * .74f)) }; pic.alpha = 255
        if (owned) words(c, title, w / 2, h * .90f, h * .13f, w * .76f)
        else { put(c, lock, w / 2, h * .42f); text.textSize = h * .14f; val half = text.measureText(number) / 2; c.drawText(number, w / 2 + star.intrinsicWidth * .6f, h * .90f, text); put(c, star, w / 2 - half - star.intrinsicWidth * .1f, h * .855f) }
    }
}
