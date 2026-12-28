package io.github.realmrlogan.sparklode.scene

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import io.github.realmrlogan.sparklode.Fonts
import io.github.realmrlogan.sparklode.Palette
import io.github.realmrlogan.sparklode.fade
import io.github.realmrlogan.sparklode.play.Event
import io.github.realmrlogan.sparklode.play.FULL_CHARGE
import io.github.realmrlogan.sparklode.play.Goal
import io.github.realmrlogan.sparklode.play.Kind
import io.github.realmrlogan.sparklode.play.Pull
import io.github.realmrlogan.sparklode.play.Run
import io.github.realmrlogan.sparklode.play.What
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/** A number as text, made again only when it changes. */
private class Count(private val before: String = "", private val after: String = "") {
    var text = ""; private set
    private var n = Int.MIN_VALUE
    fun of(v: Int): String { if (v != n) { n = v; text = "$before$v$after" }; return text }
}

/** What's asked for, the moves that are left, the stars, Mudge's gauge, and the words that go across the wall. */
class Hud(private val art: Art) {
    private val pic = Paint(Paint.FILTER_BITMAP_FLAG)
    private val word = Paint(Paint.ANTI_ALIAS_FLAG).apply { typeface = Fonts.display; textAlign = Paint.Align.CENTER }
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    private val at = RectF(); private val arrow = Path().apply { moveTo(-0.5f, -0.22f); lineTo(0.05f, -0.22f); lineTo(0.05f, -0.5f); lineTo(0.55f, 0f); lineTo(0.05f, 0.5f); lineTo(0.05f, 0.22f); lineTo(-0.5f, 0.22f); close() }
    private val moves = Count(); private val goals = Array(3) { Count() }; private val sparks = Count(); private val spare = Count(); private val score = Count(); private val depth = Count(after = " m"); private val sparksOf = Count("/")
    private var shown = 0f // the score that's shown, on its way to the real one
    private var bump = 9f; private var lastMoves = -1
    private var praise = ""; private var praiseAt = 9f
    private val pulse = FloatArray(3) { 9f }; private val was = IntArray(3)
    private var turn = 90f

    fun reset(run: Run?) { shown = 0f; bump = 9f; lastMoves = run?.moves ?: 0; praiseAt = 9f; pulse.fill(9f); turn = 90f; if (run != null) for ((i, g) in run.level.goals.withIndex()) was[i] = run.left(g) }

    fun see(e: Event, run: Run) {
        when (e.what) {
            What.MATCH -> if (run.combo >= 3 && !run.won) say(PRAISE[min(PRAISE.size - 1, run.combo - 3)])
            What.GOAL -> say(DONE)
            What.SHUFFLE -> say(MIXED)
            What.TREASURE -> say(run.level.treasure!!.title)
            else -> Unit
        }
    }
    private fun say(s: String) { praise = s; praiseAt = 0f }

    fun step(dt: Float) { bump += dt; praiseAt += dt; for (i in 0..2) pulse[i] += dt; ease = dt }
    private var ease = 0f

    private fun text(c: Canvas, s: String, x: Float, y: Float, size: Float, colour: Int, side: Paint.Align = Paint.Align.CENTER) {
        word.textSize = size; word.textAlign = side
        word.color = 0xC0100618.toInt(); c.drawText(s, x + size * 0.03f, y + size * 0.07f, word)
        word.color = colour; c.drawText(s, x, y, word)
    }

    fun draw(c: Canvas, l: Layout, run: Run, time: Float) {
        shown += (run.score - shown) * min(1f, ease * 9f)
        if (run.moves != lastMoves) { lastMoves = run.moves; bump = 0f }
        val u = l.unit; val p = l.panel
        if (l.upright) {
            val third = p.width() / 3
            counter(c, run, p.left + third * 0.46f, p.top + u * 0.5f, u, time)
            if (run.level.endless) endless(c, run, p.left + third * 1.9f, p.top + u * 1.7f, u) else {
                asked(c, run, p.left + third * 0.95f, p.top + u * 1.75f, third * 1.95f, u * 1.2f, across = true)
                stars(c, run, p.left + third * 1.25f, p.top + u * 3.75f, u * 0.92f, third * 1.0f)
            }
        } else {
            counter(c, run, p.centerX(), p.top + u * 0.35f, u * 1.15f, time)
            if (run.level.endless) endless(c, run, p.centerX(), p.top + u * 6.0f, u) else {
                asked(c, run, p.left + p.width() * 0.10f, p.top + u * 4.9f, p.width(), u * 1.2f, across = false)
                stars(c, run, p.left + p.width() * 0.13f, p.bottom - u * 0.95f, u * 0.88f, p.width() * 0.37f)
            }
        }
        if (run.level.place.turns) pull(c, run, l)
        gauge(c, l, run, time)
        words(c, l)
    }

    private fun counter(c: Canvas, run: Run, x: Float, y: Float, u: Float, time: Float) {
        if (run.quiet) { text(c, "∞", x, y + u * 2.6f, u * 2.6f, Palette.TEXT); return }
        val low = run.moves <= 3 && !run.won; val k = if (bump < 0.22f) 1.22f - bump else if (low) 1f + 0.05f * sin(time * 7f) else 1f
        text(c, if (run.deep) "OIL" else "MOVES", x, y + u * 0.75f, u * 0.72f, Palette.SOFT)
        text(c, moves.of(run.moves), x, y + u * (2.85f + 0.75f * (k - 1)), u * 2.3f * k, if (low) Palette.ALARM else Palette.TEXT)
    }

    private fun endless(c: Canvas, run: Run, x: Float, y: Float, u: Float) {
        if (run.deep) { text(c, depth.of(run.depth), x, y + u * 0.6f, u * 1.7f, Palette.GOLD); text(c, score.of(shown.toInt()), x, y + u * 2.1f, u * 0.95f, Palette.SOFT) }
        else text(c, score.of(shown.toInt()), x, y + u * 1.2f, u * 1.25f, Palette.GOLD)
    }

    private fun bit(g: Goal) = when (g.kind) { Kind.EARTH -> Bit.EARTH1; Kind.ICE -> Bit.ICE1; Kind.ROCK -> Bit.ROCK1; Kind.EMBER -> Bit.EMBER; Kind.GEODE -> Bit.GEODE; else -> Bit.STAR }

    /** One picture and number for each goal, below each other or side by side. */
    private fun asked(c: Canvas, run: Run, x: Float, y: Float, wide: Float, u: Float, across: Boolean) {
        val g = run.level.goals; val tight = if (g.size == 3 && !across) 0.72f else 1f
        for (i in g.indices) {
            val left = run.left(g[i]); if (left != was[i]) { was[i] = left; pulse[i] = 0f }
            val big = 1f + 0.3f * max(0f, 1 - pulse[i] / 0.25f); val r = u * (if (g[i].kind == Kind.EARTH || g[i].kind == Kind.ICE) 0.52f else 0.62f) * tight * big
            val cx = if (across) x + wide / g.size * (i + 0.25f) else x + u * 0.85f; val cy = if (across) y else y + (if (g.size == 1) 0.75f else if (g.size == 2) i * 1.35f else i * 1.04f - 0.05f) * u
            at.set(cx - r, cy - r, cx + r, cy + r)
            when (g[i].kind) { Kind.GEM -> c.drawBitmap(art.stones, Art.stone(g[i].gem.ordinal), at, pic); Kind.TREASURE -> chest(c, cx, cy, r); else -> c.drawBitmap(art.wall, bit(g[i]).from, at, pic) }
            val tx = cx + u * 0.85f * (if (across) 1f else 1.2f)
            if (left == 0) tick(c, tx + u * 0.3f, cy, u * 0.42f) else text(c, goals[i].of(left), tx, cy + u * 0.36f * tight, u * 1.02f * tight, Palette.TEXT, Paint.Align.LEFT)
        }
    }

    /** A little chest: something is hidden here. */
    private fun chest(c: Canvas, x: Float, y: Float, r: Float) {
        fill.style = Paint.Style.FILL; fill.color = 0xFFB06A2C.toInt(); c.drawRoundRect(x - r * 0.9f, y - r * 0.65f, x + r * 0.9f, y + r * 0.7f, r * 0.3f, r * 0.3f, fill)
        fill.color = Palette.GOLD; c.drawRect(x - r * 0.9f, y - r * 0.12f, x + r * 0.9f, y + r * 0.06f, fill); c.drawRoundRect(x - r * 0.22f, y - r * 0.2f, x + r * 0.22f, y + r * 0.3f, r * 0.1f, r * 0.1f, fill)
    }

    private val ticks = FloatArray(8)
    private fun tick(c: Canvas, x: Float, y: Float, r: Float) {
        ticks[0] = x - r * 0.8f; ticks[1] = y; ticks[2] = x - r * 0.2f; ticks[3] = y + r * 0.6f; ticks[4] = ticks[2]; ticks[5] = ticks[3]; ticks[6] = x + r * 0.9f; ticks[7] = y - r * 0.7f
        fill.strokeWidth = r * 0.42f; fill.strokeCap = Paint.Cap.ROUND; fill.color = Palette.GOOD; c.drawLines(ticks, fill)
    }

    /** The second star shows the moves to keep, the third the powers to set off. */
    private fun stars(c: Canvas, run: Run, x: Float, y: Float, u: Float, step: Float) {
        val kept = if (run.won) run.spared >= run.level.spare else run.moves >= run.level.spare; val n = min(run.sparks, run.level.sparks); val enough = n >= run.level.sparks
        star(c, x, y, u * 0.5f, kept, if (kept) 0xFFFFC83A.toInt() else 0xFFFFFFFF.toInt()); text(c, spare.of(run.level.spare), x + u * 0.68f, y + u * 0.32f, u * 0.88f, if (kept) Palette.TEXT else Palette.SOFT.fade(130), Paint.Align.LEFT)
        star(c, x + step, y, u * 0.5f, enough, if (enough) 0xFFFFC83A.toInt() else 0xFFFFFFFF.toInt())
        at.set(x + step + u * 0.55f, y - u * 0.5f, x + step + u * 1.55f, y + u * 0.5f); c.drawBitmap(art.wall, Bit.FLARE.from, at, pic)
        text(c, sparks.of(n), x + step + u * 1.62f, y + u * 0.32f, u * 0.88f, Palette.TEXT, Paint.Align.LEFT); word.textSize = u * 0.88f; val w = word.measureText(sparks.text); text(c, sparksOf.of(run.level.sparks), x + step + u * 1.66f + w, y + u * 0.32f, u * 0.7f, Palette.SOFT, Paint.Align.LEFT)
    }

    private fun star(c: Canvas, x: Float, y: Float, r: Float, lit: Boolean, colour: Int) { gold.alpha = if (lit) 255 else 90; at.set(x - r, y - r, x + r, y + r); c.drawBitmap(art.wall, Bit.STAR.from, at, if (lit) gold else pale) }
    private val gold = Paint(Paint.FILTER_BITMAP_FLAG).apply { colorFilter = android.graphics.PorterDuffColorFilter(Palette.GOLD, android.graphics.PorterDuff.Mode.MULTIPLY) }
    private val pale = Paint(Paint.FILTER_BITMAP_FLAG).apply { alpha = 80 }

    /** Which way stones fall, where that can change. */
    private fun pull(c: Canvas, run: Run, l: Layout) {
        val to = when (run.board.pull) { Pull.RIGHT -> 0f; Pull.DOWN -> 90f; Pull.LEFT -> 180f; Pull.UP -> 270f }
        var d = (to - turn) % 360f; if (d > 180f) d -= 360f; if (d < -180f) d += 360f; turn += d * min(1f, ease * 10f)
        val u = l.unit; val x = if (l.upright) l.panel.left + u * 0.9f else l.panel.centerX(); val y = if (l.upright) l.foot + u * 2.1f else l.panel.bottom + u * 1.9f; val r = u * 1.05f
        fill.color = Palette.PANEL; c.drawCircle(x, y, r * 1.2f, fill)
        c.save(); c.translate(x, y); c.rotate(turn); c.scale(r * 1.15f, r * 1.15f); fill.color = 0xFF5CF0E0.toInt(); c.drawPath(arrow, fill); c.restore()
    }

    /** Fills as stones go; when it's full, Mudge wakes up. */
    private fun gauge(c: Canvas, l: Layout, run: Run, time: Float) {
        val g = l.gauge; val r = g.height() / 2; val k = run.charge / FULL_CHARGE.toFloat()
        fill.color = 0xE0140A22.toInt(); c.drawRoundRect(g.left - r * 0.3f, g.top - r * 0.3f, g.right + r * 0.3f, g.bottom + r * 0.3f, r * 1.3f, r * 1.3f, fill)
        if (k > 0f) { fill.color = if (run.awake) (if (sin(time * 8f) > 0) 0xFFFFF0B0.toInt() else Palette.GOLD) else 0xFFF0962A.toInt(); c.drawRoundRect(g.left, g.top, g.left + max(2 * r, g.width() * k), g.bottom, r, r, fill); fill.color = 0x70FFFFFF; c.drawRoundRect(g.left + r, g.top + r * 0.3f, g.left + max(2 * r, g.width() * k) - r * 0.6f, g.top + r * 0.7f, r * 0.2f, r * 0.2f, fill) }
    }

    private fun words(c: Canvas, l: Layout) {
        if (praiseAt >= 1.3f) return
        val k = praiseAt / 1.3f; val big = if (k < 0.12f) 0.5f + 5f * k else 1.1f - 0.1f * min(1f, (k - 0.12f) * 8); val a = (255 * min(1f, (1 - k) * 4)).toInt(); var size = l.cell * 1.15f * big
        word.textSize = size; val w = word.measureText(praise); if (w > l.cell * 7.8f) size *= l.cell * 7.8f / w
        val x = l.x + l.cell * 4; val y = l.y + l.cell * (3.7f - 0.5f * k); word.textSize = size; word.textAlign = Paint.Align.CENTER
        word.color = 0xFF2A0F45.toInt().fade(a); for (i in 0 until 8) c.drawText(praise, x + size * 0.055f * DX[i], y + size * (0.055f * DX[(i + 2) % 8] + 0.02f), word)
        word.color = Palette.GOLD.fade(a); c.drawText(praise, x, y, word)
    }

    private companion object {
        val PRAISE = arrayOf("Sparkling!", "Dazzling!", "Brilliant!", "Gemtastic!", "Sparklode!")
        const val DONE = "You did it!"; const val MIXED = "All mixed up!"
        val DX = floatArrayOf(1f, 0.7f, 0f, -0.7f, -1f, -0.7f, 0f, 0.7f)
    }
}
