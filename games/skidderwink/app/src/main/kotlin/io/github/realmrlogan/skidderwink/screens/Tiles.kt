package io.github.realmrlogan.skidderwink.screens

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.graphics.CornerPathEffect
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.view.View
import android.widget.Button
import io.github.realmrlogan.gamekit.IconDrawable
import io.github.realmrlogan.gamekit.Shapes
import io.github.realmrlogan.gamekit.starPath
import io.github.realmrlogan.skidderwink.Fonts
import io.github.realmrlogan.skidderwink.Palette
import io.github.realmrlogan.skidderwink.darker
import io.github.realmrlogan.skidderwink.play.Coat
import io.github.realmrlogan.skidderwink.play.Event
import io.github.realmrlogan.skidderwink.play.MOST_STARS
import io.github.realmrlogan.skidderwink.play.Place
import io.github.realmrlogan.skidderwink.play.Ride

private const val OPAQUE = 0xFF shl 24

/** The colour of each place on the map. */
private val GROUND = mapOf(
    Place.RUG to 0xFFE0A05A, Place.BREAKFAST to 0xFF8FC1D8, Place.RAILWAY to 0xFF8CBF63, Place.GARDEN to 0xFFC79ACB, Place.BEDTIME to 0xFF6F78C8, Place.BASKET to 0xFFE58A6B,
).mapValues { it.value.toInt() }

/** Something to press that draws itself. */
@SuppressLint("ViewConstructor") // only ever made in code
abstract class Tile(c: Context, onClick: () -> Unit) : View(c) {
    protected val d = resources.displayMetrics.density
    protected val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    protected val box = RectF()

    init { isFocusable = true; setOnClickListener { onClick() } }

    override fun getAccessibilityClassName(): CharSequence = Button::class.java.name
    override fun drawableStateChanged() { super.drawableStateChanged(); invalidate() }

    /** A board that goes down while it's pressed, and what's on it. */
    override fun onDraw(c: Canvas) {
        val lip = 4 * d; val drop = if (isPressed) lip else 0f; val r = 14 * d
        box.set(0f, lip, width.toFloat(), height.toFloat()); fill.color = darker(ground()); c.drawRoundRect(box, r, r, fill)
        box.set(0f, drop, width.toFloat(), height - lip + drop); fill.color = ground(); c.drawRoundRect(box, r, r, fill)
        face(c)
    }

    protected abstract fun ground(): Int
    /** Draws inside [box]. */
    protected abstract fun face(c: Canvas)
}

/** One race on the map: its track from above, and the stars won there. */
@SuppressLint("ViewConstructor")
class RaceTile(c: Context, val event: Event, onClick: () -> Unit) : Tile(c, onClick) {
    private val road = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeJoin = Paint.Join.ROUND }
    private val text = Paint(Paint.ANTI_ALIAS_FLAG).apply { typeface = Fonts.display; textAlign = Paint.Align.CENTER; color = Palette.CREAM }
    private val lock = IconDrawable(Shapes.LOCK, Palette.FADED_INK, (24 * d).toInt())
    private val path = Path()
    private val star = Path()
    private val corners = event.plan.corners.split(";").map { it.trim().split(" ").map(String::toFloat) }
    private var open = false
    private var now = false
    private var stars = 0
    private var crown = false

    /** With [now], this is the one to play next. */
    fun show(open: Boolean, now: Boolean, stars: Int, crown: Boolean) {
        this.open = open; this.now = now; this.stars = stars; this.crown = crown
        isEnabled = open
        contentDescription = "${event.place.title}, race ${event.number + 1}, ${event.plan.name}" + if (!open) ", locked" else if (stars > 0) ", $stars of $MOST_STARS stars" + (if (crown) " and a crown" else "") else ""
        invalidate()
    }

    override fun ground() = if (open) GROUND.getValue(event.place) else Palette.FADED

    override fun face(c: Canvas) {
        val low = 20 * d
        val s = minOf((box.width() - 18 * d) / 40f, (box.height() - low - 12 * d) / 25f)
        val x = box.centerX(); val y = box.top + 7 * d + (box.height() - low - 12 * d) / 2
        path.rewind()
        // Starts half way along a side, so that every corner gets round.
        val a = corners.last(); val b = corners[0]
        path.moveTo(x + (a[0] + b[0]) / 2 * s, y + (a[1] + b[1]) / 2 * s)
        for (p in corners) path.lineTo(x + p[0] * s, y + p[1] * s)
        path.close()
        road.pathEffect = CornerPathEffect(5 * s)
        road.color = if (open) 0x55242F4C else 0x33625F6A; road.strokeWidth = 5.4f * s; c.drawPath(path, road)
        road.color = if (open) Palette.CREAM else 0x99FFFFFF.toInt(); road.strokeWidth = 3.4f * s; c.drawPath(path, road)
        if (!open) { lock.setBounds((x - 12 * d).toInt(), (y - 13 * d).toInt(), (x + 12 * d).toInt(), (y + 11 * d).toInt()); lock.draw(c); return }
        for (k in 0 until MOST_STARS) {
            fill.color = if (k < stars) Palette.SUNNY else 0x55242F4C
            if (k < stars) { val r = 9.2f * d; val ink = fill.color; fill.color = Palette.INK; c.drawPath(starPath(star, x + (k - 1) * 19 * d, box.bottom - 13 * d, r + 1.6f * d), fill); fill.color = ink }
            c.drawPath(starPath(star, x + (k - 1) * 19 * d, box.bottom - 13 * d, 8 * d), fill)
        }
        if (crown) crown(c, fill, star, box.right - 16 * d, box.top + 14 * d, 9 * d)
        if (now) {
            road.pathEffect = null; road.color = Palette.INK; road.strokeWidth = 3.5f * d
            box.inset(2 * d, 2 * d); c.drawRoundRect(box, 12 * d, 12 * d, road)
        }
    }
}

/** A little gold crown [r] wide to each side. */
fun crown(c: Canvas, p: Paint, path: Path, x: Float, y: Float, r: Float) {
    for (k in 0..1) {
        val g = if (k == 0) r * 0.24f else 0f
        path.rewind()
        path.moveTo(x - r - g, y - r * 0.55f - g); path.lineTo(x - r * 0.45f, y - g * 0.4f); path.lineTo(x, y - r * 0.85f - g * 1.6f); path.lineTo(x + r * 0.45f, y - g * 0.4f)
        path.lineTo(x + r + g, y - r * 0.55f - g); path.lineTo(x + r * 0.8f + g, y + r * 0.7f + g); path.lineTo(x - r * 0.8f - g, y + r * 0.7f + g); path.close()
        p.color = if (k == 0) Palette.INK else Palette.SUNNY
        c.drawPath(path, p)
    }
}

/** A tin of paint in the garage. */
@SuppressLint("ViewConstructor")
class CoatTile(c: Context, val coat: Coat, onClick: () -> Unit) : Tile(c, onClick) {
    private var on = false

    fun show(on: Boolean) { this.on = on; isSelected = on; contentDescription = "${coat.title} paint" + if (on) ", chosen" else ""; invalidate() }

    override fun ground() = if (on) Palette.INK else Palette.FADED

    override fun face(c: Canvas) {
        val r = minOf(box.width(), box.height()) / 2 - 7 * d; val x = box.centerX(); val y = box.centerY()
        fill.color = coat.first or OPAQUE; c.drawCircle(x, y, r, fill)
        box.set(x - r * 0.45f, y - r * 0.45f, x + r * 0.45f, y + r * 0.45f)
        fill.color = coat.second or OPAQUE; c.drawOval(box, fill)
    }
}

/** How a race ended: the cars on their steps, and for a single player the stars. */
class FinishView(c: Context) : View(c) {
    private val d = resources.displayMetrics.density
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    private val text = Paint(Paint.ANTI_ALIAS_FLAG).apply { typeface = Fonts.display; textAlign = Paint.Align.CENTER }
    private val box = RectF()
    private val path = Path()
    private var rides = emptyList<Ride>()   // by place
    private var mine = emptySet<Int>()      // the players' places, from 0
    private var stars = -1
    private var crown = false

    /** [rides] in the order they came in, with the players' places [mine] from 0. Less than 0 [stars] hides them. */
    fun show(rides: List<Ride>, mine: Set<Int>, stars: Int, crown: Boolean) {
        this.rides = rides; this.mine = mine; this.stars = stars; this.crown = crown
        contentDescription = mine.joinToString(" and ") { PLACES[it + 1] } + if (stars >= 0) ", $stars of $MOST_STARS stars" + (if (crown) " and a crown" else "") else ""
        invalidate()
    }

    override fun onDraw(c: Canvas) {
        val w = width.toFloat(); val h = height.toFloat()
        val top = if (stars >= 0) h * 0.36f else 0f
        if (stars >= 0) for (k in 0 until MOST_STARS) {
            val r = h * (if (k == 1) 0.185f else 0.15f); val x = w / 2 + (k - 1) * h * 0.38f; val y = h * (if (k == 1) 0.19f else 0.215f)
            fill.color = Palette.INK; c.drawPath(starPath(path, x, y, r), fill)
            fill.color = if (k < stars) Palette.SUNNY else 0xFFCFC6B4.toInt(); c.drawPath(starPath(path, x, y, r * 0.78f), fill)
        }
        val n = minOf(3, rides.size); val step = minOf(w / 3.2f, 84 * d, (h - top) * 0.62f); val floor = h
        for (k in 0 until n) {
            val x = w / 2 + STEP[k] * step; val high = (h - top) * TALL[k]
            box.set(x - step * 0.48f, floor - high, x + step * 0.48f, floor + 20 * d)
            fill.color = if (k in mine) Palette.TEAL else Palette.FADED
            c.save(); c.clipRect(0f, 0f, w, h); c.drawRoundRect(box, 8 * d, 8 * d, fill); c.restore()
            text.textSize = minOf(high * 0.7f, 26 * d); text.color = Palette.INK
            c.drawText(NUMBERS[k], x, floor - high / 2 - (text.ascent() + text.descent()) / 2, text)
            car(c, rides[k], x, floor - high, step * 0.36f)
            if (crown && k == 0) crown(c, fill, path, x, floor - high - step * 0.62f, step * 0.17f)
        }
    }

    /** A toy car from its side, standing on [y]. */
    private fun car(c: Canvas, r: Ride, x: Float, y: Float, s: Float) {
        fill.color = r.coat.first or OPAQUE
        box.set(x - s, y - s * 0.80f, x + s, y - s * 0.22f); c.drawRoundRect(box, s * 0.3f, s * 0.3f, fill)
        fill.color = r.coat.second or OPAQUE
        c.drawCircle(x - s * 0.1f, y - s * 0.95f, s * 0.30f, fill)
        fill.color = Palette.INK
        for (k in -1..1 step 2) c.drawCircle(x + k * s * 0.58f, y - s * 0.26f, s * 0.26f, fill)
        fill.color = Palette.CREAM
        for (k in -1..1 step 2) c.drawCircle(x + k * s * 0.58f, y - s * 0.26f, s * 0.11f, fill)
    }

    private companion object {
        val STEP = floatArrayOf(0f, -1f, 1f)
        val TALL = floatArrayOf(0.48f, 0.36f, 0.26f)
        val NUMBERS = arrayOf("1", "2", "3")
    }
}
