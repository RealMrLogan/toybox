package io.github.realmrlogan.jawbreaker.menu

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import io.github.realmrlogan.jawbreaker.art.BoltIcon
import io.github.realmrlogan.jawbreaker.art.GearIcon
import io.github.realmrlogan.jawbreaker.art.Glyph
import io.github.realmrlogan.jawbreaker.art.Glyphs
import io.github.realmrlogan.jawbreaker.art.Metal
import io.github.realmrlogan.jawbreaker.art.Panel
import io.github.realmrlogan.jawbreaker.art.fade
import io.github.realmrlogan.jawbreaker.art.label
import io.github.realmrlogan.jawbreaker.art.line
import io.github.realmrlogan.jawbreaker.art.solid
import io.github.realmrlogan.jawbreaker.art.starShape
import io.github.realmrlogan.jawbreaker.art.text
import kotlin.math.hypot

/** A place on a screen, in units; see [Ui]. */
class Box(val l: Float, val t: Float, val r: Float, val b: Float) {
    val w get() = r - l; val h get() = b - t
    val cx get() = (l + r) / 2; val cy get() = (t + b) / 2
    fun inset(by: Float) = Box(l + by, t + by, r - by, b - by)

    /** The box in [row] and [column] when this one is cut into [rows] by [columns], with a gap between them. */
    fun cell(column: Int, columns: Int, row: Int = 0, rows: Int = 1, gap: Float = 8f): Box {
        val wide = (w - gap * (columns - 1)) / columns; val tall = (h - gap * (rows - 1)) / rows
        return Box(l + column * (wide + gap), t + row * (tall + gap), l + column * (wide + gap) + wide, t + row * (tall + gap) + tall)
    }
}

/** The faces that every plate and button on the menu screens has. The same look always means the same thing. */
enum class Face(val light: Int, val dark: Int) {
    /** Holds other things. */
    CARD(Metal.GUN, Metal.IRON),
    /** Sunk into a card: a value, or something that can't be used yet. */
    WELL(Metal.IRON, Metal.SOOT),
    /** Can be pressed. */
    KEY(Metal.GUN_LIGHT, Metal.GUN),
    /** The one thing to press next. */
    MAIN(Metal.YELLOW, Metal.YELLOW_DARK),
    /** Danger, or here for a short time. */
    HOT(Metal.HOT, 0xFFB23A08.toInt()),
}

/** Colours for words. */
object Ink { const val WHITE = Metal.STEEL_LIGHT; const val SOFT = 0xFFB9C2CA.toInt(); const val DIM = 0xFF8E99A3.toInt(); const val GOLD = Metal.GLOW; const val TITLE = Metal.YELLOW; const val DARK = Metal.SOOT }

/**
 * What every menu screen is made of. A screen draws itself with these and says in the same breath what a touch does, so the two
 * can't drift apart. Lengths are in units: a screen is always at least 720 units wide and 380 high, whatever the device.
 */
class Ui(w: Int, h: Int) {
    val scale = minOf(h / 380f, w / 720f)
    val w = w / scale; val h = h / scale
    lateinit var c: Canvas private set

    private class Tap(val name: String, val at: Box, val act: () -> Unit)
    private val taps = ArrayList<Tap>()
    private val panels = HashMap<Int, Panel>()
    private val rect = RectF()
    private val stencil = text(Ink.WHITE)
    private val plain = solid(Ink.WHITE).apply { typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL) }
    private val ring = line(Metal.YELLOW, 3f)
    private val fill = solid(Metal.SOOT)
    private val bolt = BoltIcon(); private val gear = GearIcon()
    private val star = starShape(); private val starEdge = line(Metal.SOOT, 0.22f); private val lit = solid(Metal.YELLOW); private val unlit = solid(fade(Metal.SOOT, 0.55f))
    private val wraps = HashMap<String, List<String>>()

    /** Starts a new picture on [c]. Everything drawn until [end] is in units. */
    fun begin(c: Canvas) { this.c = c; taps.clear(); if (panels.size > 300) panels.clear(); c.save(); c.scale(scale, scale) }
    fun end() = c.restore()

    /** Does [act] when [at] is touched. [name] is for finding it again in a test. */
    fun tap(name: String, at: Box, act: () -> Unit) { taps += Tap(name, at, act) }

    /** Takes a touch in pixels. A finger may land a little beside a button, and then the nearest one counts. */
    fun touch(px: Float, py: Float): Boolean {
        val x = px / scale; val y = py / scale
        fun off(b: Box) = hypot(maxOf(b.l - x, 0f, x - b.r), maxOf(b.t - y, 0f, y - b.b))
        val hit = taps.lastOrNull { off(it.at) == 0f } ?: taps.minByOrNull { off(it.at) }?.takeIf { off(it.at) < 7f } ?: return false
        hit.act()
        return true
    }
    /** Where [name] is, in pixels; null if there is nothing to touch by that name. */
    fun find(name: String) = taps.lastOrNull { it.name == name }?.let { it.at.cx * scale to it.at.cy * scale }
    val names get() = taps.map { it.name }

    fun plate(at: Box, face: Face, picked: Boolean = false) {
        rect.set(at.l, at.t, at.r, at.b)
        val key = (at.t * 4).toInt() * 40009 + (at.h * 4).toInt() * 8 + face.ordinal
        panels.getOrPut(key) { Panel(face.light, face.dark) }.draw(c, rect, 1f, bolts = false)
        if (picked) c.drawRoundRect(rect, 6f, 6f, ring)
    }

    fun rect(at: Box, color: Int, round: Float = 0f) { fill.color = color; c.drawRoundRect(at.l, at.t, at.r, at.b, round, round, fill) }
    fun dot(x: Float, y: Float, r: Float, color: Int) { fill.color = color; c.drawCircle(x, y, r, fill) }
    fun icon(glyph: Glyph, x: Float, y: Float, size: Float, color: Int = Ink.WHITE) = glyph.draw(c, x, y, size, color)
    fun bolt(x: Float, y: Float, r: Float) = bolt.draw(c, x, y, r)
    fun gear(x: Float, y: Float, r: Float, found: Boolean = true) = gear.draw(c, x, y, r, 0f, found)
    fun star(x: Float, y: Float, r: Float, on: Boolean = true) {
        c.save(); c.translate(x, y); c.scale(r, r); c.drawPath(star, starEdge); c.drawPath(star, if (on) lit else unlit); c.restore()
    }

    /** One line of words with its middle at [y]; made smaller if it would be wider than [fit]. */
    fun say(s: String, x: Float, y: Float, size: Float, color: Int = Ink.WHITE, align: Paint.Align = Paint.Align.CENTER, fit: Float = 0f, soft: Boolean = false) {
        val p = if (soft) plain else stencil
        p.color = color; p.textAlign = align; p.textSize = size
        val wide = if (fit > 0f) p.measureText(s) else 0f
        c.label(s, x, y, if (wide > fit) size * fit / wide else size, p)
    }
    fun left(s: String, x: Float, y: Float, size: Float, color: Int = Ink.WHITE, fit: Float = 0f, soft: Boolean = false) = say(s, x, y, size, color, Paint.Align.LEFT, fit, soft)
    fun right(s: String, x: Float, y: Float, size: Float, color: Int = Ink.WHITE, fit: Float = 0f, soft: Boolean = false) = say(s, x, y, size, color, Paint.Align.RIGHT, fit, soft)
    fun wide(s: String, size: Float, soft: Boolean = false): Float { val p = if (soft) plain else stencil; p.textSize = size; return p.measureText(s) }

    /** Words over as many lines as they need, the first with its middle at [y]. Returns where the next line would go. */
    fun lines(s: String, x: Float, y: Float, wide: Float, size: Float, color: Int = Ink.SOFT, align: Paint.Align = Paint.Align.LEFT): Float {
        val made = wraps.getOrPut("$wide $size $s") {
            plain.textSize = size
            s.split(' ').fold(listOf("")) { got, word -> val longer = "${got.last()} $word".trim(); if (got.last().isEmpty() || plain.measureText(longer) <= wide) got.dropLast(1) + longer else got + word }
        }
        made.forEachIndexed { i, line -> say(line, x, y + i * size * 1.3f, size, color, align, soft = true) }
        return y + made.size * size * 1.3f
    }

    fun bar(l: Float, y: Float, wide: Float, part: Float, color: Int = Metal.GREEN) {
        rect(Box(l, y - 4, l + wide, y + 4), Metal.SOOT, 4f)
        if (part > 0f) rect(Box(l + 1.5f, y - 2.5f, l + 1.5f + (wide - 3) * part.coerceIn(0.03f, 1f), y + 2.5f), color, 2.5f)
    }

    /** A button with words, and an icon before them. */
    fun button(name: String, at: Box, face: Face = Face.KEY, glyph: Glyph? = null, label: String = name, size: Float = 17f, act: () -> Unit) {
        plate(at, face)
        val ink = if (face == Face.MAIN) Ink.DARK else if (face == Face.WELL) Ink.DIM else Ink.WHITE
        val space = if (glyph == null) 0f else size * 1.55f
        val fit = at.w - 14 - space
        val words = minOf(wide(label, size), fit)
        if (glyph != null) icon(glyph, at.cx - (words + space) / 2 + size * 0.55f, at.cy, size * 1.15f, ink)
        say(label, at.cx + space / 2, at.cy, size, ink, fit = fit)
        tap(name, at, act)
    }

    /** A square button with its icon above its name. */
    fun tile(name: String, at: Box, glyph: Glyph, face: Face = Face.KEY, picked: Boolean = false, label: String = name, color: Int? = null, act: () -> Unit) {
        plate(at, face, picked)
        val ink = if (face == Face.MAIN) Ink.DARK else if (face == Face.WELL) Ink.DIM else Ink.WHITE
        val size = minOf(at.h * 0.44f, 26f)
        icon(glyph, at.cx, at.t + at.h * 0.37f, size, color ?: ink)
        say(label, at.cx, at.b - at.h * 0.2f, minOf(13f, at.h * 0.26f), ink, fit = at.w - 8)
        tap(name, at, act)
    }

    /** An amount next to what it counts. Returns its left edge. */
    fun chip(r: Float, y: Float, amount: String, mark: (Float, Float) -> Unit): Float {
        val wide = maxOf(64f, wide(amount, 16f) + 40)
        plate(Box(r - wide, y - 14, r, y + 14), Face.WELL)
        mark(r - wide + 17, y)
        say(amount, r - wide + 30 + (wide - 36) / 2, y, 16f)
        return r - wide
    }
}

/** 4820 as 4,820, and a million as 1,000k. */
fun count(n: Int): String = if (n < 1_000_000) "%,d".format(java.util.Locale.ROOT, n) else "%,dk".format(java.util.Locale.ROOT, n / 1000)
