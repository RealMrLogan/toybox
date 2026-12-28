package io.github.realmrlogan.jitterbox.screens

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.view.Gravity
import android.view.View
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.widget.Button
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.ScrollView
import io.github.realmrlogan.gamekit.dp
import io.github.realmrlogan.jitterbox.ButtonStyle
import io.github.realmrlogan.jitterbox.Fonts
import io.github.realmrlogan.jitterbox.Icon
import io.github.realmrlogan.jitterbox.Inks
import io.github.realmrlogan.jitterbox.Palette
import io.github.realmrlogan.jitterbox.play.Chart
import io.github.realmrlogan.jitterbox.play.Kind
import io.github.realmrlogan.jitterbox.play.Line
import io.github.realmrlogan.jitterbox.play.MOST_LINES
import io.github.realmrlogan.jitterbox.play.Mode
import io.github.realmrlogan.jitterbox.play.OWN_SONGS
import io.github.realmrlogan.jitterbox.play.Own
import io.github.realmrlogan.jitterbox.play.PER_BEAT
import io.github.realmrlogan.jitterbox.play.Place
import io.github.realmrlogan.jitterbox.play.Riff
import io.github.realmrlogan.jitterbox.scene.Course
import io.github.realmrlogan.jitterbox.scene.PartArt
import io.github.realmrlogan.jitterbox.scene.View as Eye

private const val LINE_BLOCKS = 64f // 16 beats
private const val UNDER = .8f       // blocks of floor under a small course

/** How many blocks high a small course has to be to show all there is on it. */
private fun Chart.room(): Float {
    val top = maxOf(solids.maxOfOrNull { if (it.y1 > 7f) 0f else it.y1 } ?: 0f, things.maxOfOrNull { it.y } ?: 0f)
    return UNDER + if (sections.any { it.mode != Mode.HOP } || things.any { it.kind == Kind.TURN }) (if (sections[0].mode.air) 8.6f else 7.8f) else maxOf(3.6f, top + 1.6f)
}

/** What each way of getting about is called here, and the picture for it. */
val Mode.title get() = when (this) { Mode.HOP -> "On foot"; Mode.SPIN -> "Record"; Mode.FLAP -> "Cymbals"; Mode.FLY -> "Trumpet"; Mode.ZIG -> "Paper dart" }
private val Mode.picture get() = when (this) { Mode.HOP -> "drum"; Mode.SPIN -> "record"; Mode.FLAP -> "cymbal"; Mode.FLY -> "trumpet"; Mode.ZIG -> "dart" }

/** Where songs are made. A song is up to six lines, and a line is riffs in a row: tap a riff to put it at the end. Whatever is made can be played to its end. */
@SuppressLint("ViewConstructor")
class Studio(context: Context, private val art: CardArt, private val roomy: Boolean, private val button: (String, ButtonStyle, Icon?, String, () -> Unit) -> Button, private val songs: Array<Own>, first: Int, private val keep: (Int, Own) -> Unit, private val onBack: () -> Unit, private val onPlay: (Int) -> Unit) : LinearLayout(context) {
    var slot = first; private set
    private var chosen = songs[slot].lines.size - 1
    private val own get() = songs[slot]
    private val touch = context.dp(if (roomy) 68 else 54)
    private val top = LinearLayout(context); private val list = LinearLayout(context).apply { orientation = VERTICAL }; private val scroll = ScrollView(context); private val bottom = LinearLayout(context)
    private var parts: PartArt? = null

    init {
        orientation = VERTICAL; isClickable = true
        top.gravity = Gravity.CENTER_VERTICAL; top.setPadding(context.dp(12), context.dp(10), context.dp(12), context.dp(4)); addView(top)
        scroll.isVerticalScrollBarEnabled = false; list.setPadding(context.dp(12), 0, context.dp(12), context.dp(6)); scroll.addView(list); addView(scroll, LayoutParams(MATCH_PARENT, 0, 1f))
        bottom.setBackgroundColor(Palette.INK); bottom.gravity = Gravity.CENTER_VERTICAL; bottom.setPadding(context.dp(12), context.dp(6), context.dp(8), context.dp(6)); addView(bottom, LayoutParams(MATCH_PARENT, WRAP_CONTENT))
        show()
    }

    private fun change(lines: List<Line>, place: Place = own.place) { songs[slot] = Own(place, lines); keep(slot, own); show() }

    private fun show() {
        chosen = chosen.coerceIn(0, own.lines.size - 1)
        val place = own.place; if (parts?.place != place) { art.parts(place, context.dp(if (roomy) 18 else 10).toFloat()) { parts = it; show() }; return }
        fun wide(end: Int = 8) = LayoutParams(WRAP_CONTENT, touch).apply { marginEnd = context.dp(end) }
        fun square(end: Int = 8) = LayoutParams(touch, touch).apply { marginEnd = context.dp(end) }
        top.removeAllViews()
        top.addView(button("", ButtonStyle.SECONDARY, Icon.BACK, "Back", onBack), square(14))
        for (i in 0 until OWN_SONGS) top.addView(button("${i + 1}", if (i == slot) ButtonStyle.PRIMARY else ButtonStyle.SECONDARY, null, "My song ${i + 1}" + if (i == slot) ", chosen" else "") { slot = i; chosen = own.lines.size - 1; show() }.apply { setPadding(0, 0, context.dp(4), context.dp(5)) }, square(6))
        top.addView(View(context), LayoutParams(0, 1, 1f))
        top.addView(button(place.title, ButtonStyle.SECONDARY, null, "Place: ${place.title}") { change(own.lines, Place.entries[(place.ordinal + 1) % Place.entries.size]) }, wide())
        top.addView(button("Play", ButtonStyle.PRIMARY, Icon.PLAY, "Play my song ${slot + 1}") { onPlay(slot) }.apply { isEnabled = !own.empty; alpha = if (own.empty) .5f else 1f }, wide(0))
        list.removeAllViews()
        for ((i, l) in own.lines.withIndex()) list.addView(LineView(context, l, i, parts!!, Palette.of(place)[i % 3], i == chosen, art) { chosen = i; show() }, LayoutParams(MATCH_PARENT, WRAP_CONTENT).apply { topMargin = context.dp(6) })
        if (own.lines.size < MOST_LINES && own.lines.last().riffs.isNotEmpty()) list.addView(HorizontalScrollView(context).apply {
            isHorizontalScrollBarEnabled = false
            addView(LinearLayout(context).apply { for (m in Mode.entries) addView(ModeButton(context, m, art, if (roomy) 20f else 16f) { chosen = own.lines.size; change(own.lines + Line(m)); this@Studio.scroll.post { this@Studio.scroll.fullScroll(View.FOCUS_DOWN) } }, LayoutParams(context.dp(if (roomy) 190 else 116), touch).apply { marginEnd = context.dp(6) }) })
        }, LayoutParams(MATCH_PARENT, WRAP_CONTENT).apply { topMargin = context.dp(8) })
        val line = own.lines[chosen]; val tall = context.dp(if (roomy) 92 else 58)
        bottom.removeAllViews()
        bottom.addView(HorizontalScrollView(context).apply {
            isHorizontalScrollBarEnabled = false
            addView(LinearLayout(context).apply {
                for (r in Riff.entries) if (r.fits(line.mode) && r != Riff.EASY && r != Riff.HARD && r != Riff.CATCH) {
                    val t = RiffTile(context, line.mode, r, parts!!, Palette.of(place)[chosen % 3], line.with(r)) { l -> change(own.lines.mapIndexed { i, o -> if (i == chosen) l else o }) }
                    addView(t, LayoutParams(maxOf(context.dp(56), t.across(tall)), tall).apply { marginEnd = context.dp(6) })
                }
            })
        }, LayoutParams(0, tall, 1f))
        val last = line.riffs.isEmpty()
        bottom.addView(button("", ButtonStyle.PRIMARY, Icon.ERASE, if (last) "Take the line away" else "Take the last riff away") { if (!last) change(own.lines.mapIndexed { i, o -> if (i == chosen) o.less() else o }) else if (own.lines.size > 1) change(own.lines.filterIndexed { i, _ -> i != chosen }) else if (line.mode != Mode.HOP) change(listOf(Line(Mode.HOP))) }, LayoutParams(touch, touch).apply { marginStart = context.dp(8) })
    }
}

/** Draws a stretch of a course, small. */
private class Small(private val parts: PartArt, private val chart: Chart) {
    private val course = Course(parts); private val eye = Eye()
    val room = chart.room()
    fun draw(c: Canvas, inks: Inks, x0: Float, x1: Float, w: Float, h: Float) {
        val k = h / room / parts.unit // the pictures have one size, so the canvas is scaled
        c.save(); c.clipRect(0f, 0f, w, h); c.drawColor(inks.mid); c.scale(k, k)
        eye.unit = parts.unit; eye.left = -x0 * parts.unit; eye.floor = parts.unit * (room - UNDER)
        course.floor(c, eye, inks, x0, x1, h / k); course.draw(c, chart, eye, inks, x0, x1, 0f, 0); c.restore()
    }
}

/** One line of a song as the course it makes. */
@SuppressLint("ViewConstructor")
class LineView(context: Context, private val line: Line, index: Int, parts: PartArt, private val inks: Inks, private val on: Boolean, art: CardArt, onClick: () -> Unit) : Carded(context, if (on) Palette.GOLD else Palette.INK) {
    private val small = Small(parts, Own(Place.CITY, listOf(line)).chart()); private val side = context.dp(52).toFloat(); private val ride = art.ride(line.mode.picture, context.dp(40)); private val name = "${index + 1}"
    init { setOnClickListener { onClick() }; contentDescription = "Line ${index + 1}, ${line.mode.title}" + if (on) ", chosen" else "" }
    override fun onMeasure(w: Int, h: Int) { val wide = MeasureSpec.getSize(w); setMeasuredDimension(wide, ((wide - side - context.dp(13)) / LINE_BLOCKS * small.room.coerceAtLeast(5.2f)).toInt() + context.dp(13)) }
    override fun onDraw(c: Canvas) {
        back.draw(c); val m = context.dp(4).toFloat(); val w = width - side - 2 * m - context.dp(5); val h = height - 2 * m - context.dp(5)
        text.color = if (on) Palette.INK else Palette.CREAM; words(c, name, side / 2, h * .36f, h * .32f, side); c.drawBitmap(ride, side / 2 - ride.width / 2f, h * .68f - ride.height / 2f, pic)
        c.save(); c.translate(side, m); small.draw(c, inks, 0f, LINE_BLOCKS, w, h)
        if (line.full < 1f) { flat.color = Palette.CREAM; val x = w * line.full.coerceAtLeast(.03f); c.drawRect(x, 0f, x + context.dp(3), h, flat) } // where the next riff goes
        if (line.riffs.isEmpty()) { text.color = Palette.CREAM; words(c, "Tap a picture below to add it here", w * .56f, h * .52f, minOf(h * .30f, context.dp(28).toFloat()), w * .7f) }
        c.restore()
    }
}

/** A riff to put down, drawn as what it will look like. */
@SuppressLint("ViewConstructor")
class RiffTile(context: Context, mode: Mode, riff: Riff, parts: PartArt, private val inks: Inks, then: Line?, onClick: (Line) -> Unit) : View(context) {
    private val before = when (riff) { Riff.DOWN -> "u"; Riff.FLOOR -> "U"; else -> "" }
    private val small = Small(parts, Own(Place.CITY, listOf(Line(mode, before + riff.sign))).chart())
    private val from = (2 + before.length) * PER_BEAT; private val long = riff.beats(mode) * PER_BEAT
    /** What there is nothing to see of. */
    private val word = when (riff) { Riff.REST, Riff.OPEN -> "Rest"; Riff.HALF -> "½ rest"; else -> null }
    private val text = Paint(Paint.ANTI_ALIAS_FLAG).apply { typeface = Fonts.display; textAlign = Paint.Align.CENTER; color = Palette.CREAM; textSize = context.dp(18).toFloat() }
    init { isSoundEffectsEnabled = false; isEnabled = then != null; alpha = if (then != null) 1f else .3f; setOnClickListener { onClick(then!!) }; contentDescription = riff.says }
    override fun drawableStateChanged() { super.drawableStateChanged(); val k = if (isPressed) 0.93f else 1f; scaleX = k; scaleY = k }
    override fun onDraw(c: Canvas) { val across = width / (height / small.room); val x = from + long / 2 - across / 2; small.draw(c, inks, x, x + across, width.toFloat(), height.toFloat()); word?.let { c.drawText(it, width / 2f, height * .55f, text) } }
    /** How wide it is when it's [tall]. */
    fun across(tall: Int) = (tall / small.room * long).toInt()
}

/** Adds a line with its own way of getting about. */
@SuppressLint("ViewConstructor")
class ModeButton(context: Context, private val mode: Mode, art: CardArt, private val sp: Float, onClick: () -> Unit) : Carded(context, Palette.TEAL) {
    private val ride = art.ride(mode.picture, context.dp(36))
    init { setOnClickListener { onClick() }; contentDescription = "Add a line: ${mode.title}"; text.textAlign = Paint.Align.LEFT }
    override fun onDraw(c: Canvas) { back.draw(c); val h = height - context.dp(5).toFloat(); val x = context.dp(9).toFloat(); c.drawBitmap(ride, x, (h - ride.height) / 2, pic); val l = x + ride.width + context.dp(7); val s = sp * resources.displayMetrics.density; words(c, mode.title, l, h / 2 + s * .33f, s, width - l - context.dp(10)) }
}
