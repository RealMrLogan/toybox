package io.github.realmrlogan.fibbercake.play

import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.sqrt
import kotlin.random.Random

/** What a level should be like. */
class Wish(val cuts: Int, val guests: Int = 1, /** Holes are turned by up to this many degrees either way. */ val turn: Float = 0f, val pebbles: Int = 0, val spin: Float = 0f, val shy: Boolean = false, val big: Boolean = false)

/** Makes up levels: it cuts a cake at random, many times over, and keeps the way that gives the nicest pieces. */
object Maker {
    fun make(index: Int, cake: Cake, outline: Shape, wish: Wish, luck: Random, tries: Int = 400): Level {
        var best: Level? = null; var bestScore = -1e9f; var n = 0
        while (n < tries || best == null) {
            n++; check(n < 40000) { "nothing fits $cake" }
            val (level, score) = attempt(index, cake, outline, wish, luck, n > tries) ?: continue
            if (score > bestScore) { best = level; bestScore = score }
        }
        return checkNotNull(best)
    }

    private fun attempt(index: Int, cake: Cake, outline: Shape, w: Wish, luck: Random, easy: Boolean): Pair<Level, Float>? {
        val lines = ArrayList<Line>(); var pieces = listOf(outline)
        repeat(w.cuts) {
            val x = outline.left + luck.nextFloat() * (outline.right - outline.left); val y = outline.top + luck.nextFloat() * (outline.bottom - outline.top); val a = luck.nextFloat() * 180f
            if (!outline.has(x, y)) return null
            val dx = Shape.cos(a); val dy = Shape.sin(a); val l = Line((x - dx * 700).toInt().toFloat(), (y - dy * 700).toInt().toFloat(), (x + dx * 700).toInt().toFloat(), (y + dy * 700).toInt().toFloat())
            lines += l; pieces = pieces.flatMap { val (r, s) = it.split(l); r + s }
        }
        val whole = outline.area
        val low = (if (w.guests > 1 || w.big) .07f else if (w.cuts == 1) .14f else .09f) * if (easy) .7f else 1f; val high = if (w.guests > 1) .34f else .52f
        // The guests have to fit on the screen beside the cake.
        val far = (when { w.guests >= 3 && !w.big -> 190f; w.guests == 2 && !w.big -> 240f; else -> 335f }) * if (easy) 1.1f else 1f
        val good = pieces.filter { it.area / whole in low..high && plump(it) > .34f && reach(it) < far && clearSpot(it) != null }
        if (good.size < w.guests) return null
        val chosen = good.sortedByDescending { interest(it, outline) + luck.nextFloat() * .15f }.take(w.guests)
        // Every stroke has to be the edge of something that is wanted, for most of a hand's width.
        for (l in lines) if (chosen.sumOf { edgeOn(it, l).toDouble() } < 130) return null
        // Two guests with nearly the same mouth would be told apart by nobody.
        for (i in chosen.indices) for (j in 0 until i) if (abs(chosen[i].area - chosen[j].area) < whole * .02f && Hole(chosen[i]).best(chosen[j]).share > .72f) return null
        val pebbles = ArrayList<Spot>(); var k = 0
        while (pebbles.size < w.pebbles && k++ < 300) {
            val x = outline.left + luck.nextFloat() * (outline.right - outline.left); val y = outline.top + luck.nextFloat() * (outline.bottom - outline.top)
            // Close to a stroke, so that it's in the way of careless ones, but with room to pass.
            val near = lines.minOf { abs(it.side(x, y)) }
            if (outline.has(x, y) && outline.gap(x, y) > PEBBLE * 1.5f && near in 64f..125f && pebbles.all { hypot(it.x - x, it.y - y) > 130 }) pebbles += Spot(x.toInt().toFloat(), y.toInt().toFloat())
        }
        if (pebbles.size < w.pebbles) return null
        val targets = chosen.map { p -> val s = clearSpot(p)!!; Spot(s.x.toInt().toFloat(), s.y.toInt().toFloat(), if (w.turn == 0f) 0f else ((.35f + .65f * luck.nextFloat()) * w.turn * if (luck.nextBoolean()) 1 else -1).toInt().toFloat()) }
        val score = chosen.map { interest(it, outline) * 2 + plump(it) }.average().toFloat() - (chosen.maxOf { it.area } - chosen.minOf { it.area }) / whole
        val level = Level(index, cake, lines.map(::Stroke), targets, pebbles, w.spin, w.shy, w.big)
        return level to score
    }

    /** 1 for a circle, less for slivers and spidery shapes. */
    fun plump(s: Shape): Float { var round = 0f; for (i in 0 until s.n) { val j = (i + 1) % s.n; round += hypot(s.x[j] - s.x[i], s.y[j] - s.y[i]) }; return (4 * Math.PI.toFloat() * s.area / (round * round)) }

    /** From its middle to its furthest corner. */
    private fun reach(s: Shape): Float { var r = 0f; for (i in 0 until s.n) r = maxOf(r, hypot(s.x[i] - s.cx, s.y[i] - s.cy)); return r }

    /** How much there is to recognise: an edge of the cake itself that bends, and is a good part of the way round. */
    private fun interest(s: Shape, outline: Shape): Float {
        var bend = 0f; var own = 0f; var all = 0f
        for (i in 0 until s.n) {
            val j = (i + 1) % s.n; val k = (i + 2) % s.n; val a = hypot(s.x[j] - s.x[i], s.y[j] - s.y[i]); all += a
            if (s.cut[i]) continue; own += a
            if (!s.cut[j]) { val b = hypot(s.x[k] - s.x[j], s.y[k] - s.y[j]); if (a > 0 && b > 0) bend += abs((s.x[j] - s.x[i]) * (s.y[k] - s.y[j]) - (s.y[j] - s.y[i]) * (s.x[k] - s.x[j])) / (a * b) }
        }
        val share = own / all
        return (bend / 6f).coerceAtMost(1f) * .6f + (1 - abs(share - .55f) * 1.6f).coerceAtLeast(0f) * .5f
    }

    private fun edgeOn(s: Shape, l: Line): Float { var sum = 0f; for (i in 0 until s.n) if (s.cut[i]) { val j = (i + 1) % s.n; if (abs(l.side(s.x[i], s.y[i])) < 1f && abs(l.side(s.x[j], s.y[j])) < 1f) sum += hypot(s.x[j] - s.x[i], s.y[j] - s.y[i]) }; return sum }

    /** A point well inside the shape. */
    fun clearSpot(s: Shape): Spot? {
        var best: Spot? = null; var gap = 12f; val step = sqrt(s.area) / 9
        var y = s.top + step / 2; while (y < s.bottom) { var x = s.left + step / 2; while (x < s.right) { if (s.has(x, y)) { val g = s.gap(x, y); if (g > gap) { gap = g; best = Spot(x, y) } }; x += step }; y += step }
        return best
    }
}
