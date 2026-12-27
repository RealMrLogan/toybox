package io.github.realmrlogan.warblewall.screens

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.view.View
import io.github.realmrlogan.gamekit.dp
import io.github.realmrlogan.warblewall.Fonts
import io.github.realmrlogan.warblewall.Icon
import io.github.realmrlogan.warblewall.OneStar
import io.github.realmrlogan.warblewall.Palette
import io.github.realmrlogan.warblewall.StarsDrawable
import io.github.realmrlogan.warblewall.TileDrawable
import io.github.realmrlogan.warblewall.play.Bird
import io.github.realmrlogan.warblewall.play.Glaze
import io.github.realmrlogan.warblewall.play.Song
import io.github.realmrlogan.warblewall.scene.fit
import io.github.realmrlogan.warblewall.scene.picture
import kotlin.math.min

/** The pictures the cards show, small. Loaded when a card first needs them. */
class CardArt(private val c: Context) {
    private val kept = HashMap<String, Bitmap>()
    private fun small(path: String, size: Int) = kept.getOrPut("$path $size") { c.assets.picture(path).fit(size) }
    fun bird(b: Bird, how: String, size: Int = c.dp(120).coerceAtMost(200)) = small("bird/${b.name.lowercase()}-$how", size)
    fun plate(g: Glaze, on: Boolean) = small("tile/${g.name.lowercase()}-${if (on) "on" else "off"}", c.dp(64).coerceAtMost(160))
    fun motif(g: Glaze, n: Int, on: Boolean) = small("tile/${g.name.lowercase()}-$n${if (on) "-on" else ""}", c.dp(54).coerceAtMost(130))
}

/** What all cards share: a glazed tile that gives a little when it's pressed. */
abstract class Tiled(context: Context, colour: Int) : View(context) {
    protected val back = TileDrawable(colour, context.dp(16).toFloat(), lip = context.dp(4).toFloat())
    protected val pic = Paint(Paint.FILTER_BITMAP_FLAG)
    protected val text = Paint(Paint.ANTI_ALIAS_FLAG).apply { typeface = Fonts.display; textAlign = Paint.Align.CENTER; color = Palette.CREAM }
    protected val at = RectF()
    init { isSoundEffectsEnabled = false }
    override fun onSizeChanged(w: Int, h: Int, ow: Int, oh: Int) = back.setBounds(0, 0, w, h)
    override fun drawableStateChanged() { super.drawableStateChanged(); val k = if (isPressed) 0.95f else 1f; scaleX = k; scaleY = k }
    protected fun put(c: Canvas, b: Bitmap, x: Float, y: Float, size: Float) { at.set(x - size / 2, y - size / 2, x + size / 2, y + size / 2); c.drawBitmap(b, null, at, pic) }
    /** Words as big as [size], or smaller if there isn't room. */
    protected fun words(c: Canvas, s: String, x: Float, y: Float, size: Float, room: Float) { text.textSize = size; val w = text.measureText(s); if (w > room) text.textSize = size * room / w; c.drawText(s, x, y, text) }
    protected fun put(c: Canvas, d: android.graphics.drawable.Drawable, x: Float, y: Float) { val w = d.intrinsicWidth; val h = d.intrinsicHeight; c.save(); c.translate(x - w / 2f, y - h / 2f); d.setBounds(0, 0, w, h); d.draw(c); c.restore() }
}

/** One song: its bird, its name and its stars. As wide as the screen on an upright phone, else a square. */
@SuppressLint("ViewConstructor")
class SongCard(context: Context, val song: Song, private val art: CardArt, private val awake: Boolean, private val open: Boolean, next: Boolean, bits: Int, encore: Boolean, onClick: () -> Unit) :
    Tiled(context, if (!open) 0xFF8C7A72.toInt() else if (next) Palette.POPPY else Palette.of(song.hall)) {
    private val stars = StarsDrawable(context.dp(18), context.dp(2), 0x6610183A).apply { this.bits = bits }
    private val lock = Icon.LOCK.drawable(Palette.CREAM, context.dp(26))
    private val lines = song.title.split(' ').let { w -> if (w.size < 2 || song.title.length < 13) listOf(song.title) else (1 until w.size).map { listOf(w.take(it).joinToString(" "), w.drop(it).joinToString(" ")) }.minBy { l -> l.maxOf(String::length) } }

    init {
        isEnabled = open; setOnClickListener { onClick() }
        contentDescription = "Song ${song.index + 1}, ${song.title}" + (if (encore) ", encore" else "") + if (open) ", ${Integer.bitCount(bits)} of 3 stars" else ", locked"
    }

    override fun onDraw(c: Canvas) {
        back.draw(c)
        val w = width.toFloat(); val h = height * .95f; val bird = art.bird(song.bird, if (awake) "calm" else "asleep")
        if (w > h * 2) {
            put(c, bird, h * .62f, h * .5f, h * .78f); if (!open) put(c, lock, h * .62f, h * .55f)
            text.textAlign = Paint.Align.LEFT; val room = w - h * 1.4f
            words(c, song.title, h * 1.2f, h * .47f, h * .27f, room); put(c, stars, h * 1.2f + stars.intrinsicWidth / 2f, h * .70f)
        } else {
            val size = min(w * .62f, h * .50f)
            put(c, bird, w / 2, h * .33f, size); if (!open) put(c, lock, w / 2, h * .36f)
            val tall = h * .112f; val y = h * .69f
            if (lines.size == 1) words(c, lines[0], w / 2, y + tall * .3f, tall * 1.1f, w * .81f) else { words(c, lines[0], w / 2, y - tall * .05f, tall, w * .81f); words(c, lines[1], w / 2, y + tall * .95f, tall, w * .81f) }
            put(c, stars, w / 2, h * .885f)
        }
    }
}

/** One bird of the collection, bare clay until its song has been played to the end. Sings when it's tapped. */
@SuppressLint("ViewConstructor")
class BirdCard(context: Context, val bird: Bird, private val art: CardArt, private val awake: Boolean, colour: Int, private val from: String, onClick: (BirdCard) -> Unit) : Tiled(context, if (awake) colour else 0xFFA58C7E.toInt()) {
    private var sings = false
    private val shut = Runnable { sings = false; invalidate() }
    init { isEnabled = awake; setOnClickListener { onClick(this) }; contentDescription = if (awake) "${bird.title}, from $from" else "Still asleep" }
    fun sing() { sings = true; invalidate(); removeCallbacks(shut); postDelayed(shut, 170) }
    override fun onDraw(c: Canvas) {
        back.draw(c); val w = width.toFloat(); val h = height * .95f
        put(c, art.bird(bird, if (!awake) "asleep" else if (sings) "sing" else "calm"), w / 2, h * .41f, min(w * .8f, h * .66f))
        words(c, if (awake) bird.title else "?", w / 2, h * .87f, h * .13f, w * .81f)
    }
}

/** One set of tiles to choose, with the name of its instrument. */
@SuppressLint("ViewConstructor")
class GlazeCard(context: Context, private val glaze: Glaze, private val art: CardArt, private val owned: Boolean, on: Boolean) : Tiled(context, if (on) Palette.POPPY else if (owned) Palette.COBALT else 0xFF8C7A72.toInt()) {
    private val star = OneStar(context.dp(20)); private val lock = Icon.LOCK.drawable(Palette.CREAM, context.dp(30)); private val needs = "${glaze.stars}"
    init { isEnabled = owned; contentDescription = when { !owned -> "${glaze.title}, needs ${glaze.stars} stars"; on -> "${glaze.title}, ${glaze.voice}, in use"; else -> "${glaze.title}, ${glaze.voice}" } }
    override fun onDraw(c: Canvas) {
        back.draw(c); val w = width.toFloat(); val h = height * .95f; val s = min(w * .36f, h * .29f)
        for (i in 0..3) { val x = w / 2 + (if (i % 2 == 0) -.52f else .52f) * s; val y = h * .37f + (if (i < 2) -.52f else .52f) * s; val lit = owned && (i == 0 || i == 3); pic.alpha = if (owned) 255 else 120; put(c, art.plate(glaze, lit), x, y, s); put(c, art.motif(glaze, i, lit), x, y, s * .76f) }
        pic.alpha = 255
        if (owned) { words(c, glaze.title, w / 2, h * .81f, h * .115f, w * .81f); words(c, glaze.voice, w / 2, h * .915f, h * .08f, w * .81f) }
        else { put(c, lock, w / 2, h * .37f); text.textSize = h * .13f; val half = text.measureText(needs) / 2; c.drawText(needs, w / 2 + star.intrinsicWidth * .6f, h * .87f, text); put(c, star, w / 2 - half - star.intrinsicWidth * .1f, h * .825f) }
    }
}

/** The song's bird on the card after a song. */
@SuppressLint("ViewConstructor")
class BirdView(context: Context, bird: Bird, art: CardArt, size: Int) : View(context) {
    private val pictures = arrayOf("asleep", "calm", "sing").map { art.bird(bird, it, size) }
    private val pic = Paint(Paint.FILTER_BITMAP_FLAG)
    var how = 0; set(v) { field = v; invalidate() }
    override fun onDraw(c: Canvas) { val b = pictures[how]; c.drawBitmap(b, (width - b.width) / 2f, (height - b.height) / 2f, pic) }
}
