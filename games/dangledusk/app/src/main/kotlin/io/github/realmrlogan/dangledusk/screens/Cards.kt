package io.github.realmrlogan.dangledusk.screens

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
import io.github.realmrlogan.dangledusk.PaneDrawable
import io.github.realmrlogan.dangledusk.Fonts
import io.github.realmrlogan.dangledusk.Icon
import io.github.realmrlogan.dangledusk.OneStar
import io.github.realmrlogan.dangledusk.Palette
import io.github.realmrlogan.dangledusk.StarsDrawable
import io.github.realmrlogan.dangledusk.play.BossKind
import io.github.realmrlogan.dangledusk.play.Friend
import io.github.realmrlogan.dangledusk.play.Level
import io.github.realmrlogan.dangledusk.scene.FriendArt
import io.github.realmrlogan.dangledusk.scene.file
import io.github.realmrlogan.dangledusk.scene.picture

/** The few pictures the cards show. Each is loaded when a card first needs it. */
class CardArt(private val c: Context) {
    private val kept = HashMap<String, Bitmap>()
    private fun of(path: String) = kept.getOrPut(path) { c.assets.picture(path).apply { setHasMipMap(true) } }
    fun boss(k: BossKind) = of("boss/${k.file}-0")
    /** All four sheets of a friend put together, with its mouth a little open. */
    fun friend(f: Friend) = kept.getOrPut(f.file) {
        val parts = listOf("tail", "body", "jaw", "head").map { c.assets.picture("friend/${f.file}-$it") }; val b = Bitmap.createBitmap(parts[0].width, parts[0].height, Bitmap.Config.ARGB_8888); val to = Canvas(b)
        for ((i, p) in parts.withIndex()) { to.save(); if (i == 2) to.rotate(6f, (FriendArt.JAW_X + 2.35f) * 120, (FriendArt.JAW_Y + 1.55f) * 120); to.drawBitmap(p, 0f, 0f, null); to.restore() }
        b.apply { setHasMipMap(true) }
    }
}

private fun Drawable.drawAt(c: Canvas, x: Float, y: Float) { setBounds((x - intrinsicWidth / 2f).toInt(), (y - intrinsicHeight / 2f).toInt(), (x + intrinsicWidth / 2f).toInt(), (y + intrinsicHeight / 2f).toInt()); draw(c) }

/** A lit pane that a list is made of. */
abstract class Tile(context: Context, colour: Int) : View(context) {
    private val back = PaneDrawable(colour, context.dp(5).toFloat(), round = 0.2f)
    protected val pic = Paint(Paint.FILTER_BITMAP_FLAG)
    protected val unseen = Paint(Paint.FILTER_BITMAP_FLAG).apply { colorFilter = PorterDuffColorFilter(0xFFB49A86.toInt(), PorterDuff.Mode.SRC_IN) }
    protected val text = Paint(Paint.ANTI_ALIAS_FLAG).apply { typeface = Fonts.display; textAlign = Paint.Align.CENTER; color = Palette.INK }
    protected val flat = Paint(Paint.ANTI_ALIAS_FLAG)
    protected val at = RectF()

    protected fun put(c: Canvas, b: Bitmap, x: Float, y: Float, w: Float, p: Paint = pic) { val h = w * b.height / b.width; at.set(x - w / 2, y - h / 2, x + w / 2, y + h / 2); c.drawBitmap(b, null, at, p) }
    protected fun write(c: Canvas, s: String, x: Float, y: Float, size: Float, most: Float, colour: Int) { text.color = colour; text.textSize = size; val w = text.measureText(s); if (w > most) text.textSize = size * most / w; c.drawText(s, x, y, text) }
    override fun onSizeChanged(w: Int, h: Int, ow: Int, oh: Int) = back.setBounds(0, 0, w, h)
    override fun drawableStateChanged() { super.drawableStateChanged(); val k = if (isPressed) 0.95f else 1f; scaleX = k; scaleY = k }
    override fun onDraw(c: Canvas) = back.draw(c)
}

/** One scene in the list: its number and its stars, and who comes on in it. */
@SuppressLint("ViewConstructor")
class SceneCard(context: Context, val level: Level, private val art: CardArt, colour: Int, bits: Int, private val open: Boolean, next: Boolean, onClick: () -> Unit) : Tile(context, if (!open) 0xFF8C7468.toInt() else if (next) Palette.RED else colour) {
    private val stars = StarsDrawable(context.dp(18), context.dp(2), off = 0x55000000).also { it.bits = bits }
    private val lock = Icon.LOCK.drawable(Palette.INK, context.dp(24)); private val number = "${level.index + 1}"

    init { isEnabled = open; setOnClickListener { onClick() }; contentDescription = if (open) "${level.title}, ${Integer.bitCount(bits)} of 3 stars" else "${level.title}, locked" }

    override fun onDraw(c: Canvas) {
        super.onDraw(c)
        val w = width.toFloat(); val h = height.toFloat(); val boss = level.boss
        if (!open) { lock.drawAt(c, w / 2, h * 0.45f); return }
        text.color = Palette.CREAM; text.textSize = h * 0.46f
        if (boss == null) c.drawText(number, w / 2, h * 0.54f, text)
        else { val s = minOf(h * 0.74f, w * 0.52f); val half = text.measureText(number) / 2; c.drawText(number, w / 2 - s * 0.46f, h * 0.54f, text); put(c, art.boss(boss), w / 2 + half, h * 0.34f, s) }
        stars.drawAt(c, w / 2, h * 0.73f)
    }
}

/** Someone who could wait for the spark. */
@SuppressLint("ViewConstructor")
class FriendCard(context: Context, private val friend: Friend, private val owned: Boolean, on: Boolean, private val art: CardArt) : Tile(context, if (on) Palette.AMBER else Palette.CARD) {
    private val star = OneStar(context.dp(20)); private val needs = "${friend.stars}"
    init { contentDescription = when { !owned -> "Needs ${friend.stars} stars"; on -> "${friend.title}, in use"; else -> friend.title } }

    override fun onDraw(c: Canvas) {
        super.onDraw(c)
        val w = width.toFloat(); val h = height.toFloat()
        put(c, art.friend(friend), w / 2, h * 0.41f, minOf(w * 0.8f, h * 0.72f), if (owned) pic else unseen)
        if (owned) write(c, friend.title, w / 2, h * 0.88f, h * 0.16f, w * 0.8f, Palette.INK)
        else { text.color = Palette.INK; text.textSize = h * 0.15f; val half = text.measureText(needs) / 2; c.drawText(needs, w / 2 + star.intrinsicWidth * 0.6f, h * 0.88f, text); star.drawAt(c, w / 2 - half, h * 0.825f) }
    }
}
