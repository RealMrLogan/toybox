package io.github.realmrlogan.jitterbox.screens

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
import io.github.realmrlogan.gamekit.dp
import io.github.realmrlogan.jitterbox.CardDrawable
import io.github.realmrlogan.jitterbox.Fonts
import io.github.realmrlogan.jitterbox.Icon
import io.github.realmrlogan.jitterbox.OneStar
import io.github.realmrlogan.jitterbox.Palette
import io.github.realmrlogan.jitterbox.StarsDrawable
import io.github.realmrlogan.jitterbox.play.Look
import io.github.realmrlogan.jitterbox.play.Place
import io.github.realmrlogan.jitterbox.play.Song
import io.github.realmrlogan.jitterbox.scene.PartArt
import io.github.realmrlogan.jitterbox.scene.fit
import io.github.realmrlogan.jitterbox.scene.low
import io.github.realmrlogan.jitterbox.scene.picture
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors
import kotlin.math.min

/** The pictures the cards show, small. [load] makes them in the background while the first screen is on; one that isn't there yet when it's needed is made on the spot. */
class CardArt(private val c: Context) {
    private val kept = ConcurrentHashMap<String, Bitmap>()
    private val main = Handler(Looper.getMainLooper())
    private val loader = Executors.newSingleThreadExecutor()
    private fun small(path: String, size: Int) = kept.getOrPut("$path $size") { c.assets.picture(path).fit(size) }
    val logo by lazy { c.assets.picture("logo") }
    fun paper(size: Int) = small("part/paper", size)
    fun load(paper: Int) = loader.execute { logo; paper(paper); for (n in Song.NAMES) sleeve(n); sleeve("jam"); for (l in Look.entries) skip(l) }
    /** What a course is made of, small. */
    fun parts(p: Place, unit: Float, then: (PartArt) -> Unit) = loader.execute { val made = PartArt(c.assets, p, unit); main.post { then(made) } }
    fun release() { loader.shutdownNow() }
    fun sleeve(name: String) = small("sleeve/$name", c.dp(150).coerceAtMost(360))
    fun skip(l: Look, size: Int = c.dp(130).coerceAtMost(260)) = small("skip/${l.low()}", size)
    fun ride(name: String, size: Int) = small("part/$name", size)
}

/** What all cards share: a piece of coloured card that gives a little when it's pressed. */
abstract class Carded(context: Context, colour: Int) : View(context) {
    protected val back = CardDrawable(colour, context.dp(5).toFloat())
    protected val pic = Paint(Paint.FILTER_BITMAP_FLAG); protected val flat = Paint()
    protected val text = Paint(Paint.ANTI_ALIAS_FLAG).apply { typeface = Fonts.display; textAlign = Paint.Align.CENTER; color = Palette.CREAM }
    protected val at = RectF()
    init { isSoundEffectsEnabled = false }
    override fun onSizeChanged(w: Int, h: Int, ow: Int, oh: Int) = back.setBounds(0, 0, w, h)
    override fun drawableStateChanged() { super.drawableStateChanged(); val k = if (isPressed) 0.95f else 1f; scaleX = k; scaleY = k }
    protected fun put(c: Canvas, b: Bitmap, x: Float, y: Float, size: Float) { at.set(x - size / 2, y - size / 2, x + size / 2, y + size / 2); c.drawBitmap(b, null, at, pic) }
    /** Words as big as [size], or smaller if there isn't room. */
    protected fun words(c: Canvas, s: String, x: Float, y: Float, size: Float, room: Float) { text.textSize = size; val w = text.measureText(s); if (w > room) text.textSize = size * room / w; c.drawText(s, x, y, text) }
    protected fun put(c: Canvas, d: Drawable, x: Float, y: Float) { val w = d.intrinsicWidth; val h = d.intrinsicHeight; c.save(); c.translate(x - w / 2f, y - h / 2f); d.setBounds(0, 0, w, h); d.draw(c); c.restore() }
}

/** One record in the jukebox: its sleeve, its name and its stars. Without a [song] it is the jam session. */
@SuppressLint("ViewConstructor")
class SleeveCard(context: Context, val song: Song?, private val title: String, private val under: String, says: String, private val art: CardArt, private val open: Boolean, next: Boolean, bits: Int, onClick: () -> Unit) :
    Carded(context, if (!open) Palette.GREY else if (next) Palette.RED else Palette.INK) {
    private val stars = StarsDrawable(context.dp(20), context.dp(3)).apply { this.bits = bits }
    private val lock = Icon.LOCK.drawable(Palette.CREAM, context.dp(38))
    private val sleeve = art.sleeve(song?.name ?: "jam")
    init { isEnabled = open; setOnClickListener { onClick() }; contentDescription = says }

    override fun onDraw(c: Canvas) {
        back.draw(c); val w = width - context.dp(5).toFloat(); val h = height - context.dp(5).toFloat(); val m = h * .045f; val low = h * .30f
        val size = min(w - 2 * m, h - low - m); at.set((w - size) / 2, m, (w + size) / 2, m + size)
        if (w - size > 4 * m) at.set(m, m, w - m, m + size)
        c.save(); c.clipRect(at); val k = maxOf(at.width(), at.height()); val x = at.centerX(); val y = at.centerY(); at.set(x - k / 2, y - k / 2, x + k / 2, y + k / 2); c.drawBitmap(sleeve, null, at, pic)
        if (!open) c.drawColor(0xA01F1A33.toInt()); c.restore()
        if (!open) put(c, lock, x, y)
        words(c, title, w / 2, h * .81f, h * .125f, w * .92f)
        if (song != null) put(c, stars, w / 2, h * .905f) else words(c, under, w / 2, h * .935f, h * .095f, w * .92f)
    }
}

/** Somebody to hop as. */
@SuppressLint("ViewConstructor")
class LookCard(context: Context, private val look: Look, private val art: CardArt, private val owned: Boolean, on: Boolean, onClick: () -> Unit) : Carded(context, if (on) Palette.RED else if (owned) Palette.INK else 0xFF3C3550.toInt()) {
    private val star = OneStar(context.dp(20)); private val needs = "${look.stars}"
    init { isEnabled = owned; setOnClickListener { onClick() }; contentDescription = when { !owned -> "${look.title}, needs ${look.stars} stars"; on -> "${look.title}, hopping now"; else -> look.title } }
    override fun onDraw(c: Canvas) {
        back.draw(c); val w = width - context.dp(5).toFloat(); val h = height - context.dp(5).toFloat()
        if (owned) { pic.alpha = 255; put(c, art.skip(look), w / 2, h * .41f, min(w * .95f, h * .82f)); words(c, look.title, w / 2, h * .925f, h * .14f, w * .9f) }
        else { pic.alpha = 70; put(c, art.skip(look), w / 2, h * .41f, min(w * .95f, h * .82f)); text.textSize = h * .15f; val half = text.measureText(needs) / 2; c.drawText(needs, w / 2 + star.intrinsicWidth * .6f, h * .925f, text); put(c, star, w / 2 - half - star.intrinsicWidth * .1f, h * .875f) }
    }
}

/** Whoever hopped, on the card after a song. */
@SuppressLint("ViewConstructor")
class LookView(context: Context, look: Look, art: CardArt, size: Int) : View(context) {
    private val picture = art.skip(look, size); private val pic = Paint(Paint.FILTER_BITMAP_FLAG)
    override fun onDraw(c: Canvas) = c.drawBitmap(picture, (width - picture.width) / 2f, (height - picture.height) / 2f, pic)
}
