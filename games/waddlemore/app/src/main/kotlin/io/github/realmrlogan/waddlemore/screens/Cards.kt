package io.github.realmrlogan.waddlemore.screens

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
import io.github.realmrlogan.waddlemore.BoardDrawable
import io.github.realmrlogan.waddlemore.Fonts
import io.github.realmrlogan.waddlemore.Icon
import io.github.realmrlogan.waddlemore.OneStar
import io.github.realmrlogan.waddlemore.Palette
import io.github.realmrlogan.waddlemore.StarsDrawable
import io.github.realmrlogan.waddlemore.lift
import io.github.realmrlogan.waddlemore.play.BossKind
import io.github.realmrlogan.waddlemore.play.Flock
import io.github.realmrlogan.waddlemore.play.Player
import io.github.realmrlogan.waddlemore.play.Road
import io.github.realmrlogan.waddlemore.play.Skill
import io.github.realmrlogan.waddlemore.play.Stage
import io.github.realmrlogan.waddlemore.scene.file
import io.github.realmrlogan.waddlemore.scene.picture

/** The few pictures the cards show. Each is loaded when a card first needs it. */
class CardArt(private val c: Context) {
    private val kept = HashMap<String, Bitmap>()
    private fun of(path: String) = kept.getOrPut(path) { c.assets.picture(path).apply { setHasMipMap(true) } }
    fun flock(f: Flock, paint: Int = 3) = of("flock/${f.file}-$paint")
    fun boss(k: BossKind, mood: Int = 0) = of("boss/${k.file}-$mood")
}

private fun Drawable.drawAt(c: Canvas, x: Float, y: Float) { setBounds((x - intrinsicWidth / 2f).toInt(), (y - intrinsicHeight / 2f).toInt(), (x + intrinsicWidth / 2f).toInt(), (y + intrinsicHeight / 2f).toInt()); draw(c) }

/** A painted board that a list is made of. */
abstract class Tile(context: Context, colour: Int) : View(context) {
    private val back = BoardDrawable(colour, context.dp(5).toFloat(), round = 0.16f)
    protected val pic = Paint(Paint.FILTER_BITMAP_FLAG)
    protected val unseen = Paint(Paint.FILTER_BITMAP_FLAG).apply { colorFilter = PorterDuffColorFilter(0xFFBDAFA4.toInt(), PorterDuff.Mode.SRC_IN) }
    protected val text = Paint(Paint.ANTI_ALIAS_FLAG).apply { typeface = Fonts.display; textAlign = Paint.Align.CENTER; color = Palette.INK }
    protected val flat = Paint(Paint.ANTI_ALIAS_FLAG)
    protected val at = RectF()

    protected fun put(c: Canvas, b: Bitmap, x: Float, y: Float, w: Float, p: Paint = pic) { val h = w * b.height / b.width; at.set(x - w / 2, y - h / 2, x + w / 2, y + h / 2); c.drawBitmap(b, null, at, p) }
    protected fun write(c: Canvas, s: String, x: Float, y: Float, size: Float, most: Float, colour: Int) { text.color = colour; text.textSize = size; val w = text.measureText(s); if (w > most) text.textSize = size * most / w; c.drawText(s, x, y, text) }
    override fun onSizeChanged(w: Int, h: Int, ow: Int, oh: Int) = back.setBounds(0, 0, w, h)
    override fun drawableStateChanged() { super.drawableStateChanged(); val k = if (isPressed) 0.95f else 1f; scaleX = k; scaleY = k }
    override fun onDraw(c: Canvas) = back.draw(c)
}

/** One road in the list: its number and its stars, and who waits at its end. */
@SuppressLint("ViewConstructor")
class RoadCard(context: Context, val road: Road, private val art: CardArt, colour: Int, bits: Int, private val open: Boolean, next: Boolean, onClick: () -> Unit) : Tile(context, if (!open) Palette.GREY else if (next) Palette.RED else colour) {
    private val stars = StarsDrawable(context.dp(18), context.dp(2), off = 0x44000000).also { it.bits = bits }
    private val lock = Icon.LOCK.drawable(Palette.SOFT, context.dp(24)); private val number = "${road.index + 1}"

    init { isEnabled = open; setOnClickListener { onClick() }; contentDescription = if (open) "${road.title}, ${Integer.bitCount(bits)} of 3 stars" else "${road.title}, locked" }

    override fun onDraw(c: Canvas) {
        super.onDraw(c)
        val w = width.toFloat(); val h = height.toFloat(); val boss = road.boss
        if (!open) { lock.drawAt(c, w / 2, h * 0.45f); return }
        text.color = Palette.CREAM; text.textSize = if (boss == null) h * 0.42f else minOf(h * 0.42f, w * 0.32f)
        if (boss == null) c.drawText(number, w / 2, h * 0.53f, text)
        else { val s = minOf(h * 0.60f, w * 0.46f); val half = text.measureText(number) / 2; c.drawText(number, w / 2 - s * 0.46f, h * 0.53f, text); put(c, art.boss(boss), w / 2 + half, h * 0.33f, s) }
        stars.drawAt(c, w / 2, h * 0.74f)
    }
}

/** A kind of toy for the flock. */
@SuppressLint("ViewConstructor")
class FlockCard(context: Context, private val flock: Flock, private val owned: Boolean, on: Boolean, private val art: CardArt) : Tile(context, if (on) Palette.YELLOW else Palette.CREAM) {
    private val star = OneStar(context.dp(20)); private val needs = "${flock.stars}"
    init { contentDescription = when { !owned -> "${flock.title}, needs ${flock.stars} stars"; on -> "${flock.title}, in use"; else -> flock.title } }

    override fun onDraw(c: Canvas) {
        super.onDraw(c)
        val w = width.toFloat(); val h = height.toFloat(); val s = minOf(w * 0.46f, h * 0.62f); val p = if (owned) pic else unseen
        put(c, art.flock(flock, 1), w / 2 - s * 0.48f, h * 0.36f, s, p); put(c, art.flock(flock, 2), w / 2 + s * 0.48f, h * 0.36f, s, p); put(c, art.flock(flock), w / 2, h * 0.41f, s * 1.15f, p)
        if (owned) write(c, flock.title, w / 2, h * 0.86f, h * 0.13f, w * 0.88f, Palette.INK)
        else { text.color = Palette.INK; text.textSize = h * 0.14f; val half = text.measureText(needs) / 2; c.drawText(needs, w / 2 + star.intrinsicWidth * 0.6f, h * 0.86f, text); star.drawAt(c, w / 2 - half, h * 0.81f) }
    }
}

/** How hard the sums are: what one looks like, and how far the player has got with them. */
@SuppressLint("ViewConstructor")
class StageCard(context: Context, private val stage: Stage, on: Boolean, private val points: Float) : Tile(context, if (on) lift(Palette.of(stage), 0.1f) else Palette.CREAM) {
    private val ink = if (on) Palette.CREAM else Palette.INK
    init { contentDescription = "${stage.title}. ${stage.about}" + if (on) ", in use" else "" }

    override fun onDraw(c: Canvas) {
        super.onDraw(c)
        val w = width.toFloat(); val h = height.toFloat(); val lip = h * 0.03f
        write(c, stage.title, w / 2, h * 0.24f, h * 0.18f, w * 0.88f, ink)
        flat.color = Palette.of(stage); at.set(w * 0.10f, h * 0.32f, w * 0.90f, h * 0.62f); c.drawRoundRect(at, h * 0.05f, h * 0.05f, flat); flat.color = Palette.WHITE; at.inset(h * 0.025f, h * 0.025f); c.drawRoundRect(at, h * 0.035f, h * 0.035f, flat)
        write(c, stage.example, w / 2, h * 0.525f, h * 0.17f, w * 0.70f, Palette.INK)
        val words = stage.about.split(' '); var cut = 1; while (cut < words.size && words.take(cut).sumOf { it.length + 1 } < stage.about.length / 2) cut++
        write(c, words.take(cut).joinToString(" "), w / 2, h * 0.735f, h * 0.085f, w * 0.90f, ink); write(c, words.drop(cut).joinToString(" "), w / 2, h * 0.825f, h * 0.085f, w * 0.90f, ink)
        flat.color = 0x33000000; at.set(w * 0.12f, h * 0.875f, w * 0.88f, h * 0.915f); c.drawRoundRect(at, lip, lip, flat); if (points > 0f) { flat.color = Palette.YELLOW; at.right = at.left + at.width() * points; c.drawRoundRect(at, lip, lip, flat) }
    }
}

/** Somebody who plays on this tablet: their toy, their stars and their sums. */
@SuppressLint("ViewConstructor")
class PlayerCard(context: Context, private val p: Player, on: Boolean, private val art: CardArt) : Tile(context, if (on) Palette.YELLOW else Palette.CREAM) {
    private val star = OneStar(context.dp(22)); private val tally = "${p.allStars}"
    init { contentDescription = "Player ${p.id + 1}" + if (p.begun) ", ${p.stage.title}, ${p.allStars} stars" else ", new" }

    override fun onDraw(c: Canvas) {
        super.onDraw(c)
        val w = width.toFloat(); val h = height.toFloat(); val s = minOf(w * 0.72f, h * 0.60f)
        put(c, art.flock(p.flock), w / 2, h * 0.32f, s, if (p.begun) pic else unseen); write(c, "Player ${p.id + 1}", w / 2, h * 0.70f, h * 0.12f, w * 0.88f, Palette.INK)
        if (!p.begun) { write(c, "New", w / 2, h * 0.85f, h * 0.11f, w * 0.8f, Palette.SOFT); return }
        val all = "${p.stage.title}  "; val gold = star.intrinsicWidth * 1.1f; text.textSize = h * 0.11f; val full = text.measureText(all) + text.measureText(tally); if (full > w * 0.9f - gold) text.textSize *= (w * 0.9f - gold) / full; val wide = text.measureText(all) + gold + text.measureText(tally); text.textAlign = Paint.Align.LEFT; text.color = Palette.of(p.stage); var x = w / 2 - wide / 2
        c.drawText(all, x, h * 0.85f, text); x += text.measureText(all); star.drawAt(c, x + star.intrinsicWidth / 2f, h * 0.815f); text.color = Palette.INK; c.drawText(tally, x + star.intrinsicWidth * 1.1f, h * 0.85f, text); text.textAlign = Paint.Align.CENTER
    }
}

/** What has been practised, and how much of it was right: for whoever sits beside the player. */
@SuppressLint("ViewConstructor")
class SkillRow(context: Context, private val p: Player, private val skill: Skill) : View(context) {
    private val text = Paint(Paint.ANTI_ALIAS_FLAG).apply { typeface = Fonts.display; color = Palette.INK }; private val flat = Paint(Paint.ANTI_ALIAS_FLAG); private val at = RectF()
    private val asked = p.asked(skill); private val right = p.right(skill)
    init { contentDescription = "${skill.title}: $right of $asked" }

    override fun onDraw(c: Canvas) {
        val w = width.toFloat(); val h = height.toFloat(); text.textSize = h * 0.46f; text.textAlign = Paint.Align.LEFT; c.drawText(skill.title, h * 0.2f, h * 0.66f, text)
        val x0 = w * 0.42f; val x1 = w * 0.80f; flat.color = 0x33000000; at.set(x0, h * 0.34f, x1, h * 0.66f); c.drawRoundRect(at, h, h, flat)
        if (right > 0) { flat.color = Palette.GREEN; at.right = x0 + (x1 - x0) * right / asked; c.drawRoundRect(at, h, h, flat) }
        c.drawText("$right of $asked", x1 + h * 0.3f, h * 0.66f, text)
    }
}
