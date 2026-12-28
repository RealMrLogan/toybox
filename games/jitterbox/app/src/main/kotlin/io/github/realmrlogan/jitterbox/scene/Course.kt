package io.github.realmrlogan.jitterbox.scene

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import io.github.realmrlogan.jitterbox.Inks
import io.github.realmrlogan.jitterbox.Palette
import io.github.realmrlogan.jitterbox.fade
import io.github.realmrlogan.jitterbox.play.Chart
import io.github.realmrlogan.jitterbox.play.Kind
import io.github.realmrlogan.jitterbox.play.Mode
import io.github.realmrlogan.jitterbox.play.PER_BEAT
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/** From blocks to pixels. */
class View {
    var unit = 72f; var left = 0f; var floor = 0f
    fun x(blocks: Float) = blocks * unit + left
    fun y(blocks: Float) = floor - blocks * unit
}

private const val EDGE = .07f     // the light line round what can be stood on
private const val CEILING = 1.0f  // how thick a ceiling is

/** Draws a course: the same for a run and for the studio's small pictures. */
class Course(private val art: PartArt) {
    private val p = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG); private val flat = Paint()
    private val edge = Paint().apply { color = Palette.CREAM; style = Paint.Style.STROKE }
    private var i0 = 0; private var i1 = 0

    /** The first and last of a sorted list that can be seen, without making anything. */
    private inline fun range(n: Int, from: Float, to: Float, at: (Int) -> Float) {
        var lo = 0; var hi = n; while (lo < hi) { val m = (lo + hi) / 2; if (at(m) < from) lo = m + 1 else hi = m }; i0 = lo
        hi = n; while (lo < hi) { val m = (lo + hi) / 2; if (at(m) <= to) lo = m + 1 else hi = m }; i1 = lo
    }

    /** The floor, from [x0] to [x1] in blocks, down to [bottom] in pixels. */
    fun floor(c: Canvas, v: View, inks: Inks, x0: Float, x1: Float, bottom: Float) {
        val l = v.x(x0); val r = v.x(x1); val u = v.unit
        flat.color = inks.ground; c.drawRect(l, v.floor, r, bottom, flat)
        flat.color = Palette.CREAM; c.drawRect(l, v.floor, r, v.floor + u * EDGE, flat)
        p.color = inks.line; for (i in kotlin.math.floor(x0).toInt()..ceil(x1).toInt()) { c.drawBitmap(art.motif, v.x(i.toFloat()), v.floor + u * .20f, p); if (v.floor + u * 1.2f < bottom) c.drawBitmap(art.motif, v.x(i.toFloat()), v.floor + u * 1.18f, p) }
    }

    /** Draws what stands between [x0] and [x1], in blocks. [taken] are the notes that have been picked up. */
    fun draw(c: Canvas, chart: Chart, v: View, inks: Inks, x0: Float, x1: Float, beat: Float, taken: Int) {
        val u = v.unit; val e = u * EDGE
        // ---- Ceilings
        for (i in chart.sections.indices) {
            val s = chart.sections[i]; if (s.mode == Mode.HOP || s.to * PER_BEAT < x0 || s.from * PER_BEAT > x1) continue
            val l = v.x(maxOf(x0, s.from * PER_BEAT)); val r = v.x(minOf(x1, s.to * PER_BEAT)); val y = v.y(s.mode.roof)
            slab(c, v, inks, l, r, y, maxOf(x0, s.from * PER_BEAT), minOf(x1, s.to * PER_BEAT))
        }
        // ---- What there is to stand on: a dark card with a light edge, which goes on last
        range(chart.solids.size, x0 - 44f, x1) { chart.solids[it].x0 }; val s0 = i0; val s1 = i1
        for (i in s0 until s1) { val s = chart.solids[i]; if (s.x1 < x0) continue; flat.color = inks.ground; c.drawRect(v.x(s.x0), v.y(s.y1), v.x(s.x1), v.y(s.y0), flat) }
        p.color = inks.line
        for (i in s0 until s1) {
            val s = chart.solids[i]; if (s.x1 < x0) continue
            val n = (s.x1 - s.x0 + .05f).toInt(); val m = (s.y1 - s.y0 + .05f).toInt(); val dx = (s.x1 - s.x0 - n) / 2
            for (a in 0 until n) { val x = s.x0 + dx + a; if (x > x0 - 1 && x < x1) for (b in 0 until min(m, 8)) c.drawBitmap(art.motif, v.x(x), v.y(if (s.y0 > 0f) s.y0 + b + 1 else s.y1 - b), p) }
        }
        edge.strokeWidth = e
        for (i in s0 until s1) { val s = chart.solids[i]; if (s.x1 >= x0) c.drawRect(v.x(s.x0) + e / 2, v.y(s.y1) + if (s.y1 < 8f) e / 2 else -e / 2, v.x(s.x1) - e / 2, v.y(s.y0) - if (s.y0 > 0f) e / 2 else -e / 2, edge) }
        // ---- Spikes: dark round the edge, light, and hot inside
        range(chart.spikes.size, x0 - 1f, x1 + 1f) { chart.spikes[it].x }
        for (layer in 0..2) for (size in 0..1) for (i in i0 until i1) {
            val s = chart.spikes[i]; if (s.small != (size == 1)) continue
            val b = if (layer == 2) (if (s.small) art.smallLit else art.spikeLit) else if (s.small) art.small else art.spike
            p.color = when (layer) { 0 -> inks.ground; 1 -> Palette.CREAM; else -> inks.hot }
            val k = if (layer == 0) 1.16f else 1f
            c.save(); c.translate(v.x(s.x), v.y(s.y)); c.scale(k, if (s.down) -k else k); c.drawBitmap(b, -b.width / 2f, -b.height + (if (layer == 0) 0f else e), p); c.restore()
        }
        p.color = -1
        // ---- Things
        range(chart.things.size, x0 - 2f, x1 + 2f) { chart.things[it].x }
        val bop = 1f + .10f * (1f - beat % 1f) * (1f - beat % 1f)
        for (i in i0 until i1) {
            val t = chart.things[i]
            when (t.kind) {
                Kind.NOTE -> if (taken shr t.index and 1 == 0) put(c, art.note, v.x(t.x), v.y(t.y) + sin(beat * 1.57f) * u * .1f, cos(beat * 1.57f + t.x).let { if (abs(it) < .15f) .15f else it }, 1f)
                Kind.DRUM -> { val b = art.drum; c.save(); c.translate(v.x(t.x), v.y(t.y)); if (t.down) c.scale(1f, -1f); c.scale(2f - bop, bop); c.drawBitmap(b, -b.width / 2f, -b.height * .82f, p); c.restore() }
                Kind.BELL -> { p.color = Palette.CREAM; p.style = Paint.Style.STROKE; p.strokeWidth = u * .06f; p.alpha = 190; c.drawCircle(v.x(t.x), v.y(t.y), u * (.72f + .22f * (bop - 1f) * 10f), p); p.style = Paint.Style.FILL; p.alpha = 255; c.save(); c.translate(v.x(t.x), v.y(t.y)); c.rotate(sin(beat * 3.1416f) * 13f + if (t.down) 180f else 0f); c.scale(bop, bop); c.drawBitmap(art.bell, -art.bell.width / 2f, -art.bell.height / 2f, p); c.restore() }
                Kind.TURN -> put(c, art.turn, v.x(t.x), v.y(t.y), 1f, if (t.down) 1f else -1f)
            }
        }
    }

    private fun slab(c: Canvas, v: View, inks: Inks, l: Float, r: Float, y: Float, x0: Float, x1: Float) {
        val u = v.unit; val high = y < u * 2f // nothing of the sky is left over it
        flat.color = inks.ground; c.drawRect(l, y - u * if (high) 2f else CEILING, r, y, flat); flat.color = Palette.CREAM; c.drawRect(l, y - u * EDGE, r, y, flat); if (!high) c.drawRect(l, y - u * CEILING, r, y - u * (CEILING - EDGE), flat)
        c.save(); c.clipRect(l, y - u * CEILING, r, y); p.color = inks.line; for (i in kotlin.math.floor(x0).toInt()..ceil(x1).toInt()) c.drawBitmap(art.motif, v.x(i.toFloat()), y - u * (CEILING - .02f), p); c.restore()
    }
    private fun put(c: Canvas, b: Bitmap, x: Float, y: Float, sx: Float, sy: Float) { c.save(); c.translate(x, y); c.scale(sx, sy); c.drawBitmap(b, -b.width / 2f, -b.height / 2f, p); c.restore() }

    /** The flag at the start of a section, up once Skip has got there. */
    fun flag(c: Canvas, v: View, x: Float, up: Boolean) { val b = if (up) art.flag else art.flagDown; c.drawBitmap(b, v.x(x) - b.width * .15f, v.floor - b.height, p) }

    /** Rings where to tap, for whoever needs them. They close in on the beat. */
    fun cues(c: Canvas, chart: Chart, v: View, x0: Float, x1: Float, beat: Float) {
        range(chart.cues.size, x0, x1) { chart.cues[it].x }
        p.style = Paint.Style.STROKE; p.strokeWidth = v.unit * .09f
        for (i in i0 until i1) { val q = chart.cues[i]; val to = q.beat - beat; if (q.extra || to < -.15f) continue; p.color = Palette.GOLD.fade((255 * min(1f, (4.5f - to))).toInt()); c.drawCircle(v.x(q.x), v.y(q.y) + if (q.y > 6.5f) -v.unit * .4f else v.unit * .45f, v.unit * (.24f + .16f * to.coerceIn(0f, 3f)), p) }
        // In the air, the way through the gates.
        p.color = Palette.GOLD; val way = chart.way; var i = 0
        while (i + 1 < way.size) { if (way[i] in x0..x1 && chart.sections[chart.sectionAt(way[i] / PER_BEAT)].mode.air) c.drawCircle(v.x(way[i]), v.y(way[i + 1]), v.unit * .16f, p); i += 2 }
        p.style = Paint.Style.FILL
    }
}
