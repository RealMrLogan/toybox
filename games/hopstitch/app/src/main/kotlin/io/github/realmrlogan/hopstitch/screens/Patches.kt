package io.github.realmrlogan.hopstitch.screens

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.DashPathEffect
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.view.View
import io.github.realmrlogan.gamekit.dp
import io.github.realmrlogan.hopstitch.Fonts
import io.github.realmrlogan.hopstitch.Icon
import io.github.realmrlogan.hopstitch.Palette
import io.github.realmrlogan.hopstitch.play.Blanket
import io.github.realmrlogan.hopstitch.play.CHART_HIGH
import io.github.realmrlogan.hopstitch.play.Journey
import io.github.realmrlogan.hopstitch.play.KNITS
import io.github.realmrlogan.hopstitch.play.LONG_ZONE
import io.github.realmrlogan.hopstitch.play.Pattern
import io.github.realmrlogan.hopstitch.play.Yarn
import io.github.realmrlogan.hopstitch.play.longBlanketAt
import io.github.realmrlogan.hopstitch.scene.woolOf
import kotlin.math.min

private const val STRIPS = 8            // in a ground picture, from the top
private const val OPAQUE = 0xFF000000.toInt()

/** The first grass of a blanket, for its patches: a piece of the picture that the 3D uses. */
fun patchOf(c: Context, b: Blanket): Bitmap {
    val half = BitmapFactory.Options().apply { inSampleSize = 2 }
    val all = c.assets.open("art/ground-${b.name.lowercase()}.webp").use { BitmapFactory.decodeStream(it, null, half)!! }
    return Bitmap.createBitmap(all, 0, 0, all.width / 2, all.height / STRIPS).also { if (it !== all) all.recycle() }
}

/** One journey on the quilt: a knitted patch with its number and its three Knits. A gold edge says it was done without a bump. */
@SuppressLint("ViewConstructor") // only ever made in code
class PatchView(c: Context, val journey: Journey, wool: Bitmap, onClick: () -> Unit) : View(c) {
    private val d = resources.displayMetrics.density
    private val sketch = Sketch(d)
    private val knitted = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
        shader = BitmapShader(wool, Shader.TileMode.REPEAT, Shader.TileMode.REPEAT).apply { setLocalMatrix(Matrix().apply { setScale(d * 0.75f, d * 0.75f) }) }
    }
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    private val edge = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND }
    private val dashes = DashPathEffect(floatArrayOf(6 * d, 5.5f * d), 0f)
    private val text = Paint(Paint.ANTI_ALIAS_FLAG).apply { typeface = Fonts.display; textAlign = Paint.Align.CENTER; textSize = 24 * d }
    private val lock = Icon.LOCK.drawable(Palette.FADED_INK, c.dp(26))
    private val box = RectF()

    private var open = false
    private var next = false
    private var gold = false
    private var home = 0

    init { setOnClickListener { onClick() } }

    fun show(open: Boolean, next: Boolean, gold: Boolean, home: Int) {
        this.open = open; this.next = next; this.gold = gold; this.home = home
        isEnabled = open
        contentDescription = if (open) "${journey.title}, ${Integer.bitCount(home)} of $KNITS Knits home${if (gold) ", gold edge" else ""}" else "${journey.title}, locked"
        invalidate()
    }

    override fun setPressed(on: Boolean) { super.setPressed(on); scaleX = if (on) 0.94f else 1f; scaleY = scaleX }

    override fun onDraw(c: Canvas) {
        val w = width.toFloat(); val h = height.toFloat()
        box.set(1.5f * d, 1.5f * d, w - 1.5f * d, h - 1.5f * d)
        val round = 10 * d
        c.drawRoundRect(box, round, round, knitted)
        if (!open) { fill.color = 0xB3E9E0D6.toInt(); c.drawRoundRect(box, round, round, fill) }
        edge.pathEffect = null
        edge.strokeWidth = (if (gold) 5 else 3) * d
        edge.color = if (gold) Palette.SUNNY else if (open) Palette.CREAM else 0x66FFF6E4
        box.inset(edge.strokeWidth / 2 - 1.5f * d, edge.strokeWidth / 2 - 1.5f * d)
        c.drawRoundRect(box, round, round, edge)
        if (next) { // the one to play now
            edge.strokeWidth = 3 * d; edge.color = Palette.CHERRY; edge.pathEffect = dashes
            c.drawRoundRect(box, round, round, edge)
        }
        if (!open) {
            c.save(); c.translate((w - lock.intrinsicWidth) / 2, (h - lock.intrinsicHeight) / 2); lock.draw(c); c.restore()
            return
        }
        val across = min(w / 4f, 24 * d)
        val faces = h - across * 0.62f - 3 * d
        val y = faces - across * 0.95f
        text.textSize = min(26 * d, (y - 2 * d) * 1.05f)
        val r = text.textSize * 0.62f
        fill.color = Palette.CREAM
        c.drawCircle(w / 2, y / 2 + 3 * d, r, fill)
        text.color = Palette.INK
        c.drawText(NUMBERS[journey.step], w / 2, y / 2 + 3 * d - (text.ascent() + text.descent()) / 2, text)
        for (i in 0 until KNITS) sketch.knit(c, w / 2 + (i - 1) * across * 1.12f, faces, across * 0.42f, woolOf(journey.index * KNITS + i), home shr i and 1 == 0)
    }

    private companion object { val NUMBERS = Array(9) { "${it + 1}" } }
}

/** Something to choose for a jumper: a [pattern], or a ball of [yarn]. */
@SuppressLint("ViewConstructor") // only ever made in code
class SwatchView private constructor(c: Context, val pattern: Pattern?, val yarn: Yarn?, onClick: () -> Unit) : View(c) {
    constructor(c: Context, p: Pattern, onClick: () -> Unit) : this(c, p, null, onClick)
    constructor(c: Context, y: Yarn, onClick: () -> Unit) : this(c, null, y, onClick)

    private val d = resources.displayMetrics.density
    private val sketch = Sketch(d)
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    private val line = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND }
    private val lock = Icon.LOCK.drawable(Palette.INK, c.dp(14))
    private val main = Path()
    private val second = Path()
    private val box = RectF()
    private var chosen = false
    private var owned = true
    private var mainColor = 0
    private var secondColor = 0

    init { setOnClickListener { onClick() } }

    fun show(chosen: Boolean, owned: Boolean, main: Yarn, second: Yarn) {
        this.chosen = chosen; this.owned = owned; mainColor = main.color or OPAQUE; secondColor = second.color or OPAQUE
        isSelected = chosen
        contentDescription = (pattern?.title ?: "${yarn!!.title} yarn") + if (owned) "" else ", ${pattern?.price ?: yarn!!.price} buttons"
        invalidate()
    }

    override fun onSizeChanged(w: Int, h: Int, ow: Int, oh: Int) {
        val p = pattern ?: return
        main.rewind(); second.rewind()
        val s = (min(w, h) - 14 * d) / 8
        val x0 = (w - 8 * s) / 2; val y0 = (h - CHART_HIGH * s) / 2
        for (y in 0 until CHART_HIGH) for (x in 0 until 8) sketch.stitch(if (p.second(x, y)) second else main, x0 + x * s, y0 + y * s, s)
    }

    override fun onDraw(c: Canvas) {
        val x = width / 2f; val y = height / 2f; val r = min(x, y)
        box.set(x - r + 2 * d, y - r + 2 * d, x + r - 2 * d, y + r - 2 * d)
        fill.color = if (chosen) Palette.SUNNY else 0x143A2A45
        c.drawRoundRect(box, 12 * d, 12 * d, fill)
        if (chosen) { line.color = Palette.INK; line.strokeWidth = 3 * d; c.drawRoundRect(box, 12 * d, 12 * d, line) }
        if (pattern != null) {
            fill.color = mainColor; c.drawPath(main, fill)
            fill.color = secondColor; c.drawPath(second, fill)
        } else { // a ball of wool
            val b = r - 9 * d
            fill.color = yarn!!.color or OPAQUE
            c.drawCircle(x, y, b, fill)
            line.color = 0x40000000; line.strokeWidth = b * 0.09f
            for (i in -1..1) {
                box.set(x - b * 1.5f + i * b * 0.4f, y - b * 1.1f, x + b * 0.5f + i * b * 0.4f, y + b * 1.1f)
                c.drawArc(box, -50f, 100f, false, line)
            }
            c.drawCircle(x, y, b, line)
        }
        if (owned) return
        fill.color = Palette.CREAM
        c.drawCircle(x + r - 11 * d, y + r - 11 * d, 10 * d, fill)
        c.save(); c.translate(x + r - 18 * d, y + r - 18.5f * d); lock.draw(c); c.restore()
    }
}

/** The Knits of the journey that just ended, big and happy, or still only shapes. */
@SuppressLint("ViewConstructor") // only ever made in code
class FamilyView(c: Context) : View(c) {
    private val d = resources.displayMetrics.density
    private val sketch = Sketch(d)
    private var journey = Journey.ALL[0]
    private var home = 0

    fun show(j: Journey, home: Int) {
        journey = j; this.home = home
        contentDescription = "${Integer.bitCount(home)} of $KNITS Knits home"
        invalidate()
    }

    override fun onDraw(c: Canvas) {
        val r = min(height / 3.2f, width / 9f)
        for (i in 0 until KNITS) sketch.knit(c, width / 2f + (i - 1) * r * 2.7f, height - r * 1.2f, r, woolOf(journey.index * KNITS + i), home shr i and 1 == 0)
    }
}

/** How far she got on the Long Blanket: a scarf with a stripe for each blanket crossed, over the longest one so far. */
@SuppressLint("ViewConstructor") // only ever made in code
class ScarfView(c: Context) : View(c) {
    private val d = resources.displayMetrics.density
    private val sketch = Sketch(d)
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    private val line = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 3 * d; strokeCap = Paint.Cap.ROUND; color = Palette.INK }
    private val shade = Path()
    private var now = 0
    private var longest = 0

    fun show(now: Int, longest: Int) {
        this.now = now; this.longest = maxOf(now, longest, 1)
        contentDescription = "$now long, and the longest is ${this.longest}"
        invalidate()
    }

    override fun onDraw(c: Canvas) {
        val high = height * 0.36f
        scarf(c, high * 0.15f, high, now)
        scarf(c, height - high * 1.15f, high, longest)
    }

    /** A scarf of [rows], as long as the longest would be from edge to edge. */
    private fun scarf(c: Canvas, y: Float, high: Float, rows: Int) {
        val fringe = 9 * d
        val s = high / 4                                    // a stitch
        val wide = (width - 2 * fringe - 4 * d) * rows / longest
        line.color = Palette.CHERRY
        for (k in 0..3) for (side in 0..1) {
            val x = fringe + 2 * d + side * wide
            c.drawLine(x, y + (k + 0.5f) * s, x + (if (side == 0) -fringe else fringe), y + (k + 0.6f) * s, line)
        }
        c.save()
        c.clipRect(fringe + 2 * d, y, fringe + 2 * d + wide, y + high)
        var row = 0
        while (row < rows) { // the same colours as the blankets she crossed
            fill.color = SCARF[longBlanketAt(row).ordinal]
            c.drawRect(fringe + 2 * d + wide * row / rows, y, fringe + 2 * d + wide, y + high, fill)
            row += LONG_ZONE
        }
        shade.rewind()
        var x = fringe + 2 * d
        while (x < fringe + 2 * d + wide) { for (k in 0..3) sketch.stitch(shade, x, y + k * s, s); x += s }
        fill.color = 0x2EFFFFFF
        c.drawPath(shade, fill)
        c.restore()
    }

    private companion object {
        /** One for each blanket. */
        val SCARF = intArrayOf(0xFF7DB95A.toInt(), 0xFFE0A83E.toInt(), 0xFF8FB4DE.toInt(), 0xFF4C5FA0.toInt(), 0xFFF2A9C2.toInt())
    }
}
