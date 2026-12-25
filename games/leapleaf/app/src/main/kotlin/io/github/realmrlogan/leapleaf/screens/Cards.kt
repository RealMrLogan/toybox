package io.github.realmrlogan.leapleaf.screens

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import android.graphics.RectF
import android.graphics.drawable.Drawable
import android.view.View
import io.github.realmrlogan.gamekit.dp
import io.github.realmrlogan.leapleaf.CardDrawable
import io.github.realmrlogan.leapleaf.Fonts
import io.github.realmrlogan.leapleaf.Icon
import io.github.realmrlogan.leapleaf.OneStar
import io.github.realmrlogan.leapleaf.Palette
import io.github.realmrlogan.leapleaf.StarsDrawable
import io.github.realmrlogan.leapleaf.play.BossKind
import io.github.realmrlogan.leapleaf.play.FoeKind
import io.github.realmrlogan.leapleaf.play.Page
import io.github.realmrlogan.leapleaf.play.Paper
import io.github.realmrlogan.leapleaf.scene.picture

/** The few pictures the cards show. Each is loaded when a card first needs it. */
class CardArt(private val c: Context) {
    private val kept = HashMap<String, Bitmap>()
    private fun of(path: String) = kept.getOrPut(path) { c.assets.picture(path).apply { setHasMipMap(true) } }
    fun foe(k: FoeKind) = of("foe/${k.name.lowercase()}-both-0")
    fun boss(k: BossKind) = of("boss/${k.name.lowercase()}-day-0")
    fun tuck(p: Paper, night: Boolean, up: Boolean = false) = of("tuck/${p.name.lowercase()}-${if (night) "night" else "day"}-${if (up) "up" else "down"}")
}

private fun Drawable.drawAt(c: Canvas, x: Float, y: Float) { setBounds((x - intrinsicWidth / 2f).toInt(), (y - intrinsicHeight / 2f).toInt(), (x + intrinsicWidth / 2f).toInt(), (y + intrinsicHeight / 2f).toInt()); draw(c) }

/** A card with a snipped edge that a list is made of. */
abstract class Tile(context: Context, colour: Int, seed: Int) : View(context) {
    private val back = CardDrawable(colour, context.dp(5).toFloat(), seed = seed)
    protected val pic = Paint(Paint.FILTER_BITMAP_FLAG)
    protected val unseen = Paint(Paint.FILTER_BITMAP_FLAG).apply { colorFilter = PorterDuffColorFilter(0xFFCDBFD0.toInt(), PorterDuff.Mode.SRC_IN) }
    protected val text = Paint(Paint.ANTI_ALIAS_FLAG).apply { typeface = Fonts.display; textAlign = Paint.Align.CENTER; color = Palette.INK }
    private val at = RectF()

    protected fun put(c: Canvas, b: Bitmap, x: Float, y: Float, w: Float, p: Paint = pic) { val h = w * b.height / b.width; at.set(x - w / 2, y - h / 2, x + w / 2, y + h / 2); c.drawBitmap(b, null, at, p) }
    override fun onSizeChanged(w: Int, h: Int, ow: Int, oh: Int) = back.setBounds(0, 0, w, h)
    override fun drawableStateChanged() { super.drawableStateChanged(); val k = if (isPressed) 0.95f else 1f; scaleX = k; scaleY = k }
    override fun onDraw(c: Canvas) = back.draw(c)
}

/** One page in the list: its number and its stars, and who waits at the top. */
@SuppressLint("ViewConstructor")
class PageCard(context: Context, val page: Page, private val art: CardArt, colour: Int, bits: Int, private val open: Boolean, next: Boolean, onClick: () -> Unit) :
    Tile(context, if (!open) 0xFFDCD0DC.toInt() else if (next) 0xFFF2603A.toInt() else colour, page.index) {
    private val stars = StarsDrawable(context.dp(17), context.dp(2), off = 0x55FFFFFF).also { it.bits = bits }
    private val lock = Icon.LOCK.drawable(Palette.SOFT, context.dp(24))
    private val number = "${page.index + 1}"

    init {
        isEnabled = open; setOnClickListener { onClick() }
        val name = if (page.back) "Back of ${page.title.lowercase()}" else page.title
        contentDescription = if (open) "$name, ${Integer.bitCount(bits)} of 3 stars" else "$name, locked"
    }

    override fun onDraw(c: Canvas) {
        super.onDraw(c)
        val w = width.toFloat(); val h = height.toFloat(); val boss = page.boss
        if (!open) { lock.drawAt(c, w / 2, h * 0.45f); return }
        text.color = Palette.CREAM; text.textSize = h * 0.42f
        if (boss == null) c.drawText(number, w / 2, h * 0.53f, text)
        else { val s = minOf(h * 0.66f, w * 0.5f); val half = text.measureText(number) / 2; c.drawText(number, w / 2 - s * 0.5f, h * 0.53f, text); put(c, art.boss(boss), w / 2 + half + dpf(2), h * 0.38f, s) }
        stars.drawAt(c, w / 2, h * 0.73f)
    }
    private fun dpf(n: Int) = context.dp(n).toFloat()
}

/** One of the Drawer Gang, a blank shape until it has been jumped on. */
@SuppressLint("ViewConstructor")
class FoeCard(context: Context, private val title: String, private val line: String, private val picture: Bitmap, private val known: Boolean, seed: Int, private val big: Boolean = false) : Tile(context, Palette.CREAM, seed) {
    init { contentDescription = if (known) "$title. $line" else "Not met yet" }

    override fun onDraw(c: Canvas) {
        super.onDraw(c)
        val w = width.toFloat(); val h = height.toFloat()
        put(c, picture, w / 2, h * 0.36f, minOf(w * 0.7f, h * (if (big) 0.62f else 0.56f)), if (known) pic else unseen)
        text.color = Palette.INK; fit(if (known) title else "?", h * 0.125f, w * 0.88f); c.drawText(if (known) title else "?", w / 2, h * 0.76f, text)
        if (known) { text.color = Palette.SOFT; fit(line, h * 0.092f, w * 0.88f); c.drawText(line, w / 2, h * 0.875f, text) }
    }
    private fun fit(s: String, size: Float, most: Float) { text.textSize = size; val w = text.measureText(s); if (w > most) text.textSize = size * most / w }
}

/** Something for Tuck to be cut from. */
@SuppressLint("ViewConstructor")
class PaperCard(context: Context, private val paper: Paper, private val owned: Boolean, on: Boolean, private val art: CardArt) : Tile(context, if (on) 0xFFFFD766.toInt() else Palette.CREAM, paper.ordinal) {
    private val star = OneStar(context.dp(20)); private val needs = "${paper.stars}"
    init { contentDescription = when { !owned -> "${paper.title}, needs ${paper.stars} stars"; on -> "${paper.title}, in use"; else -> paper.title } }

    override fun onDraw(c: Canvas) {
        super.onDraw(c)
        val w = width.toFloat(); val h = height.toFloat(); val s = minOf(w * 0.52f, h * 0.72f)
        put(c, art.tuck(paper, night = true), w / 2 + s * 0.44f, h * 0.36f, s, if (owned) pic else unseen); put(c, art.tuck(paper, night = false), w / 2 - s * 0.38f, h * 0.40f, s, if (owned) pic else unseen)
        text.textSize = h * 0.125f
        if (owned) c.drawText(paper.title, w / 2, h * 0.84f, text)
        else { val half = text.measureText(needs) / 2; c.drawText(needs, w / 2 + star.intrinsicWidth * 0.6f, h * 0.84f, text); star.drawAt(c, w / 2 - half, h * 0.80f) }
    }
}
