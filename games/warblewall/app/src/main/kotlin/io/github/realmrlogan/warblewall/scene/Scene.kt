package io.github.realmrlogan.warblewall.scene

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import io.github.realmrlogan.warblewall.Fonts
import io.github.realmrlogan.warblewall.Palette
import io.github.realmrlogan.warblewall.play.BUD_OPENS
import io.github.realmrlogan.warblewall.play.Event
import io.github.realmrlogan.warblewall.play.GOLD_SHARE
import io.github.realmrlogan.warblewall.play.Kind
import io.github.realmrlogan.warblewall.play.LANES
import io.github.realmrlogan.warblewall.play.LINE
import io.github.realmrlogan.warblewall.play.Row
import io.github.realmrlogan.warblewall.play.Run
import io.github.realmrlogan.warblewall.play.Sound
import io.github.realmrlogan.warblewall.play.State
import io.github.realmrlogan.warblewall.play.What
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

private const val ACROSS = 16; private const val DOWN = 10 // tiles in a picture of a hall
private const val FLIP_S = .22f  // how long a tile takes to turn over
private const val BEAK_S = .24f  // how long a beak stays open for a note
private const val CAT_S = 1.6f   // how long the cat glares

/** Draws a song, and the wall behind the first screen. Nothing is made while it draws. */
class Scene(private val dp: Float) {
    private val pic = Paint(Paint.FILTER_BITMAP_FLAG)
    private val flat = Paint(Paint.ANTI_ALIAS_FLAG)
    private val cord = Paint(Paint.ANTI_ALIAS_FLAG).apply { strokeCap = Paint.Cap.ROUND; style = Paint.Style.STROKE }
    private val text = Paint(Paint.ANTI_ALIAS_FLAG).apply { typeface = Fonts.display; textAlign = Paint.Align.CENTER; color = Palette.INK }
    private val src = Rect(); private val dst = RectF(); private val box = RectF()
    private val digits = CharArray(6)
    private val bits = Bits()

    private var clock = 0f
    private val beak = FloatArray(3)          // how much longer each bird's beak is open
    private val woke = FloatArray(3)          // time since each bird of the choir woke up
    private var shake = 0f; private var flash = 0f; private var glare = 0f; private var rung = 9f
    private var painted = 0f                  // how much of the wall is painted, catching up with the song
    private var seen = 0                      // rows before this one have rolled off the wall
    private var swatted = -1
    /** Told when the cat hits a tile. */
    var onSwat: () -> Unit = {}

    fun reset() { bits.clear(); beak.fill(0f); woke.fill(9f); shake = 0f; flash = 0f; glare = 0f; painted = 0f; seen = 0; swatted = -1; rung = 9f }

    // ---- The hall's picture

    /** The wall from [left] to [right], painted from its foot up to [share] of its tiles. */
    private fun wall(c: Canvas, w: WallArt, width: Int, height: Int, left: Float, right: Float, share: Float, bottom: Float = height.toFloat()) {
        if (right <= left) return
        val b = w.painted; val k = max(width / b.width.toFloat(), height / b.height.toFloat()); val x = (width - b.width * k) / 2; val y = height - b.height * k
        val cell = b.width / ACROSS; val n = (share * ACROSS * DOWN + .5f).toInt().coerceIn(0, ACROSS * DOWN); val full = n / ACROSS; val rest = n % ACROSS
        fun part(from: Bitmap, l: Int, t: Int, r: Int, bt: Int) {
            // Only what can be seen.
            val sl = max(l.toFloat(), (left - x) / k); val sr = min(r.toFloat(), (right - x) / k); val st = max(t.toFloat(), -y / k); val sb = min(bt.toFloat(), (bottom - y) / k)
            if (sr - sl < 1f || sb - st < 1f) return
            src.set(sl.toInt(), st.toInt(), kotlin.math.ceil(sr).toInt().coerceAtMost(b.width), kotlin.math.ceil(sb).toInt().coerceAtMost(b.height)); dst.set(x + src.left * k, y + src.top * k, x + src.right * k, y + src.bottom * k); c.drawBitmap(from, src, dst, pic)
        }
        val row = DOWN - full
        if (full > 0) part(w.painted, 0, row * cell, b.width, b.height)
        if (row > 0) {
            part(w.bare, 0, 0, b.width, (row - 1) * cell)
            if (rest > 0) part(w.painted, 0, (row - 1) * cell, rest * cell, row * cell)
            part(w.bare, rest * cell, (row - 1) * cell, b.width, row * cell)
        }
    }

    /** The first screen: the hall that's being painted. */
    fun drawTitle(c: Canvas, w: WallArt, t: TitleArt, share: Float, awake: Int) {
        wall(c, w, t.w, t.h, 0f, t.w.toFloat(), share)
        c.drawBitmap(t.perch, t.x - t.perch.width / 2f, t.y - t.perch.height * .42f, pic)
        for (i in t.birds.indices) {
            val b = t.birds[i]; val sings = i < awake && sin(clock * 5.2f + i * 2.4f) > .1f && sin(clock * .9f + i * 1.9f) > -.2f; val p = if (i >= awake) b.asleep else if (sings) b.sing else b.calm
            val wide = p.width.toFloat(); val hop = if (sings) .04f * wide * abs(sin(clock * 5.2f + i * 2.4f)) else 0f; val x = t.x + (i - (t.birds.size - 1) / 2f) * t.step; val y = t.y + wide * .08f - hop
            dst.set(x - wide / 2, y - wide * (1f + .012f * sin(clock * 2.4f + i)), x + wide / 2, y); c.drawBitmap(p, null, dst, pic)
        }
        t.cat?.let { val tall = it.height * (1f + .015f * sin(clock * 1.7f)); dst.set(t.x - it.width / 2f, t.h * .955f - tall, t.x + it.width / 2f, t.h * .955f); c.drawBitmap(it, null, dst, pic) }
    }

    // ---- What happened

    fun hear(s: Sound) { beak[s.layer.coerceAtMost(2)] = BEAK_S; if (s.layer == 0) beak[0] = BEAK_S }

    fun see(e: Event, run: Run, a: SongArt) {
        val l = a.layout; val x = l.x0 + (e.lane + .5f) * l.lane; val y = LINE * l.h
        when (e.what) {
            What.HIT -> bits.burst(Bit.DROP, 4, x, tileY(e.row, run, a), a.wide.toFloat())
            What.GOLD -> { bits.burst(Bit.LEAF, 5, x, y, a.wide.toFloat()); bits.add(Bit.NOTE, x, y - a.tall / 2, (if (e.lane < 2) -.5f else .5f) * l.lane, -l.h * .55f, .8f); flash = 1f }
            What.RUNG -> { rung = 0f; bits.burst(Bit.DROP, 3, x, tileY(e.row, run, a), a.wide.toFloat()) }
            What.HELD -> bits.burst(Bit.LEAF, 6, x, y, a.wide.toFloat())
            What.WRONG -> { shake = 1f; bits.burst(Bit.CHIP, 7, x, y, a.wide.toFloat()) }
            What.CAT -> { shake = 1f; glare = CAT_S; bits.burst(Bit.CHIP, 5, x, y, a.wide.toFloat()) }
            What.MISSED -> { shake = 1f; bits.burst(Bit.CHIP, 10, x, l.h - a.tall * .3f, a.wide.toFloat()) }
            What.CHOIR -> { if (e.n in 2..3) { woke[e.n - 1] = 0f; for (i in 0 until 8) bits.add(Bit.LEAF, birdX(e.n - 1, a) + (i - 4) * l.small * .1f, birdY(e.n - 1, a) - l.small * .4f, (i - 3.5f) * l.small * .5f, -l.small * 1.2f, .8f) } }
            What.BLOOM -> for (i in 0 until 18) bits.add(if (i % 3 == 0) Bit.NOTE else Bit.LEAF, l.x0 + l.lane * LANES * (i + .5f) / 18, y, (i - 8.5f) * l.lane * .12f, -l.h * (.5f + (i * 7 % 5) * .08f), 1.1f)
            What.WON -> for (i in 0 until 40) bits.add(if (i % 4 == 0) Bit.NOTE else if (i % 4 == 1) Bit.DROP else Bit.LEAF, l.w * (i + .5f) / 40, l.h * .9f, (i * 13 % 9 - 4) * l.lane * .12f, -l.h * (.7f + (i * 7 % 11) * .06f), 1.6f)
            What.LOST -> Unit
        }
    }
    private fun tileY(r: Row?, run: Run, a: SongArt) = if (r == null) LINE * a.layout.h else LINE * a.layout.h - (r.at - run.at) * a.perSecond - a.tall / 2f

    fun step(dt: Float, run: Run?, unit: Float) {
        clock += dt; rung += dt; for (i in 0..2) { beak[i] = max(0f, beak[i] - dt); woke[i] += dt }
        shake = max(0f, shake - dt * 3f); flash = max(0f, flash - dt * 4f); glare = max(0f, glare - dt); bits.step(dt, unit)
        if (run != null) painted += (run.through - painted) * min(1f, dt * 5)
    }

    // ---- A song

    fun draw(c: Canvas, w: WallArt, a: SongArt, run: Run, hint: String?) {
        val l = a.layout; val h = l.h.toFloat()
        if (l.upright) { wall(c, w, l.w, l.h, 0f, l.w.toFloat(), painted, l.top); wall(c, w, l.w, l.h, 0f, l.x0.toFloat(), painted); wall(c, w, l.w, l.h, l.x1.toFloat(), l.w.toFloat(), painted) }
        else { wall(c, w, l.w, l.h, 0f, l.x0.toFloat(), painted); wall(c, w, l.w, l.h, l.x1.toFloat(), l.w.toFloat(), painted) }
        c.save()
        c.clipRect(0f, l.top, l.w.toFloat(), h)
        song(c, a, run)
        c.restore()
        rails(c, a)
        birds(c, a, run); tally(c, a, run)
        bits.draw(c, a.bits)
        if (glare > 0f) { val k = min(1f, min(glare, CAT_S - glare) * 6); val b = a.cross; pic.alpha = 255; c.drawBitmap(b, (l.x0 + l.x1 - b.width) / 2f, h + 4 - b.height * k * 1.02f, pic) }
        if (hint != null) say(c, a, hint)
    }

    private fun song(c: Canvas, a: SongArt, run: Run) {
        val l = a.layout; val h = l.h.toFloat(); val line = LINE * h; val rows = run.chart.rows; val at = run.at
        val sway = if (shake > 0f) sin(shake * 26f) * shake * 7f * dp else 0f
        c.translate(sway, 0f)
        val f = a.field; val roll = ((at * a.perSecond) % l.lane + l.lane) % l.lane
        c.drawBitmap(f, l.x0.toFloat(), roll - l.lane, null)
        // The gold line shines for a moment after a tap on it.
        c.drawBitmap(a.cord, l.x0 - (a.cord.width - LANES * l.lane) / 2f, line - a.cord.height / 2f, pic)
        if (flash > 0f) { flat.color = 0xFFD34D or ((flash * 120).toInt() shl 24); c.drawRect(l.x0.toFloat(), line - a.cord.height * (.4f + flash * .3f), l.x1.toFloat(), line + a.cord.height * (.4f + flash * .3f), flat) }

        while (seen < rows.size && seen < run.next && rows[seen].at + rows[seen].long + run.chart.tall < at - run.below) seen++
        var end = max(seen, run.next); while (end < rows.size && rows[end].at < at + run.above * (1 - l.top / line) + .01f) end++
        // What lies under the tiles: ribbons between slides, and the bar between a pair.
        for (i in seen until end) {
            val r = rows[i]
            if (r.kind == Kind.GLIDE && i + 1 < rows.size && rows[i + 1].kind == Kind.GLIDE) ribbon(c, l.x0 + (r.lane + .5f) * l.lane, y(r, run, a), l.x0 + (rows[i + 1].lane + .5f) * l.lane, y(rows[i + 1], run, a), a.wide * .36f)
            if (r.kind == Kind.PAIR) ribbon(c, l.x0 + (r.lane + .5f) * l.lane, y(r, run, a), l.x0 + (r.other + .5f) * l.lane, y(r, run, a), a.tall * .22f)
        }
        for (i in end - 1 downTo seen) row(c, a, run, rows[i], i)
        naps(c, a, run)
        for (i in seen until end) if (rows[i].swat) paw(c, a, run, rows[i], i)
        c.translate(-sway, 0f)
    }

    private fun y(r: Row, run: Run, a: SongArt) = LINE * a.layout.h - (r.at - run.at) * a.perSecond - a.tall / 2f

    private fun ribbon(c: Canvas, x0: Float, y0: Float, x1: Float, y1: Float, wide: Float) {
        cord.color = 0xFF8A5A10.toInt(); cord.strokeWidth = wide; c.drawLine(x0, y0, x1, y1, cord); cord.color = Palette.GOLD; cord.strokeWidth = wide * .76f; c.drawLine(x0, y0, x1, y1, cord)
    }

    /** A tile at the middle of [x], [y], turning over if it was played [ago] seconds ago. */
    private fun tile(c: Canvas, before: Bitmap, after: Bitmap, x: Float, y: Float, ago: Float, grow: Float = 1f) {
        val k = if (ago < FLIP_S) ago / FLIP_S else 1f; val b = if (k < .5f) before else after; pic.alpha = 255
        if (k >= 1f && grow == 1f) { c.drawBitmap(b, x - b.width / 2f, y - b.height / 2f, pic); return }
        val pop = grow * (1f + .16f * sin(k * PI.toFloat())); val sx = max(.06f, abs(cos(k * PI.toFloat()))) * pop
        dst.set(x - b.width / 2f * sx, y - b.height / 2f * pop, x + b.width / 2f * sx, y + b.height / 2f * pop); c.drawBitmap(b, null, dst, pic)
    }

    private fun row(c: Canvas, a: SongArt, run: Run, r: Row, i: Int) {
        val l = a.layout; val done = run.done[i].toInt(); val ago = if (done == 0) -1f else run.clock - run.when_[i]; val y = y(r, run, a); val v = r.n and 3
        val first = i == run.next && run.state == State.WAITING
        val grow = if (first) 1f + .05f * sin(clock * 7f) else 1f
        fun x(lane: Float) = l.x0 + (lane + .5f) * l.lane
        val after = if (done == 2) a.golds[v] else a.ons[v]
        val shut = r.bud && done == 0 && run.down(r) < BUD_OPENS; val before = if (shut) a.bud!! else a.offs[v]
        if (r.cat >= 0) a.cat?.let { c.drawBitmap(it, x(r.cat.toFloat()) - it.width / 2f, y - it.height / 2f + (if (done == 0) sin(clock * 2.2f + i) * 1.5f * dp else 0f), pic) }
        when (r.kind) {
            Kind.HOLD -> long(c, a, run, r, i, x(r.lane.toFloat()), y, v)
            Kind.RING -> {
                val plate = if (done == 2) a.gold else if (done == 1) a.on else a.off; tile(c, if (shut) a.bud!! else a.off, plate, x(r.lane.toFloat()), y, if (done == 0) 0f else ago, grow)
                if (!shut) {
                    val b = a.bell!!; val here = i == run.next && run.rings > 0; val swing = if (here || done != 0 && ago < .6f) sin(rung * 24f) * 22f * max(0f, 1f - rung * 2f) else 0f
                    c.save(); c.translate(x(r.lane.toFloat()), y - b.height * .45f); c.rotate(swing); c.drawBitmap(b, -b.width / 2f, 0f, pic); c.restore()
                    if (done == 0) { text.textSize = b.height * .5f; text.color = Palette.INK; digits[0] = '0' + (r.taps - if (i == run.next) run.rings else 0); c.drawText(digits, 0, 1, x(r.lane.toFloat()), y + b.height * .17f, text) }
                }
            }
            Kind.PAIR -> {
                val half = i == run.next && run.part != 0
                tile(c, if (half && run.part and 1 != 0) a.ons[v] else before, after, x(r.lane.toFloat()), y, max(ago, 0f), grow); tile(c, if (half && run.part and 2 != 0) a.ons[v] else before, after, x(r.other.toFloat()), y, max(ago, 0f), grow)
            }
            else -> {
                val k = if (done != 0 && r.floats) 1f else run.across(r); val lane = if (r.floats) r.lane + (r.other - r.lane) * k else r.lane.toFloat()
                val was = if (r.kind == Kind.GLIDE) { val to = run.chart.rows.getOrNull(i + 1)?.takeIf { it.kind == Kind.GLIDE }; if (to == null) before else a.slides!![if (to.lane > r.lane) 1 else 0] } else before
                val tilt = if (r.floats && done == 0) (if (r.swat) sin(k * PI.toFloat()) * 14f * (r.other - r.lane) else sin(clock * 3f + i) * 3f) else 0f
                if (tilt != 0f) { c.save(); c.rotate(tilt, x(lane), y) }
                tile(c, was, after, x(lane), y, max(ago, 0f), grow)
                if (r.floats && !r.swat && done == 0) a.float?.let { c.drawBitmap(it, x(lane) - it.width / 2f + sin(clock * 4f + i) * 3f * dp, y + a.tall * .5f - it.height * .72f, pic) }
                if (tilt != 0f) c.restore()
            }
        }
    }

    /** A long tile turns bright from its foot up while it's held. */
    private fun long(c: Canvas, a: SongArt, run: Run, r: Row, i: Int, x: Float, y: Float, v: Int) {
        val done = run.done[i].toInt(); val tall = a.tall + r.long * a.perSecond; val foot = y + a.tall / 2f; val head = foot - tall
        val off = a.longOff!!; val lit = if (done == 2) a.longGold!! else a.longOn!!; val left = x - a.wide / 2f; val held = i == run.holding
        fun strip(b: Bitmap, from: Float, to: Float) {
            // Its top, then the foot of the longest tile: the join is in the plain middle.
            val rim = min(a.head, (tall * .7f).toInt()); val body = (tall - rim).toInt()
            c.save(); c.clipRect(left, max(from, 0f), left + a.wide, to)
            src.set(0, 0, a.wide, rim); dst.set(left, head, left + a.wide, head + rim); c.drawBitmap(b, src, dst, pic)
            src.set(0, b.height - body, a.wide, b.height); dst.set(left, head + rim, left + a.wide, foot); c.drawBitmap(b, src, dst, pic)
            c.restore()
        }
        pic.alpha = 255
        val line = LINE * a.layout.h
        if (done == 0) strip(off, head, foot) else if (held && head < line) { val edge = min(foot, line); strip(off, head, edge); strip(lit, edge - 1, foot) } else strip(lit, head, foot)
        val dot = if (done == 0) a.dims[v] else a.dots[v]; val k = if (i == run.next && run.state == State.WAITING) 1f + .08f * sin(clock * 7f) else 1f
        dst.set(x - dot.width / 2f * k, y - dot.height / 2f * k, x + dot.width / 2f * k, y + dot.height / 2f * k); c.drawBitmap(dot, null, dst, pic)
        if (held) { val s = dot.width * (.5f + .06f * sin(clock * 22f)); val n = a.bits[Bit.LEAF.ordinal]; dst.set(x - s / 2, line - s / 2, x + s / 2, line + s / 2); c.drawBitmap(n, null, dst, pic) }
    }

    /** The cat asleep in front of the tiles. */
    private fun naps(c: Canvas, a: SongArt, run: Run) {
        val b = a.loaf ?: return; val l = a.layout
        for (n in run.chart.naps) {
            if (run.at < n.from || run.at > n.to) continue
            val k = min(1f, min(run.at - n.from, n.to - run.at) * 2.2f); val s = k * k * (3 - 2 * k); val w = b.width
            val x = if (n.right) l.x1 - w * .97f * s + (w * .1f) * (1 - s) else l.x0 - w * 1.05f + w * 1.02f * s
            c.save(); c.clipRect(l.x0.toFloat(), 0f, l.x1.toFloat(), l.h.toFloat()); c.drawBitmap(b, x, l.h * .30f + sin(clock * 1.8f) * 2f * dp, pic); c.restore()
        }
    }

    /** The cat's paw, pushing a tile over. */
    private fun paw(c: Canvas, a: SongArt, run: Run, r: Row, i: Int) {
        if (run.done[i].toInt() != 0) return
        val k = run.across(r); val down = run.down(r); if (down < .16f || down > .80f) return
        if (k > 0f && swatted < i) { swatted = i; onSwat() }
        val l = a.layout; val right = r.other > r.lane; val b = if (right) a.paw!! else a.pawBack!!; val y = y(r, run, a) - b.height / 2f
        val reach = (if (k <= 0f) (down - .16f) / .14f else if (k >= 1f) 1f - (down - .58f) / .22f else 1f).coerceIn(0f, 1f); val edge = l.x0 + (r.lane + .5f + (r.other - r.lane) * k) * l.lane + (if (right) -a.wide * .42f else a.wide * .42f)
        val wall = if (right) l.x0.toFloat() else l.x1.toFloat(); val tip = wall + (edge - wall) * reach
        c.save(); c.clipRect(l.x0.toFloat(), 0f, l.x1.toFloat(), l.h.toFloat()); c.drawBitmap(b, if (right) tip - b.width else tip, y, pic)
        // An arm that has to reach further is more of the same arm.
        val more = min(b.width.toFloat(), if (right) tip - b.width - wall else wall - tip - b.width).toInt()
        if (more > 0) { if (right) { src.set(0, 0, more, b.height); dst.set(tip - b.width - more, y, tip - b.width, y + b.height) } else { src.set(b.width - more, 0, b.width, b.height); dst.set(tip + b.width, y, tip + b.width + more, y + b.height) }; c.drawBitmap(b, src, dst, pic) }
        c.restore()
    }

    private fun rails(c: Canvas, a: SongArt) {
        val l = a.layout; val w = 5 * dp
        for (i in 0..1) { val x = if (i == 0) l.x0 - w else l.x1.toFloat(); flat.color = 0xFF7A4226.toInt(); c.drawRect(x, l.top, x + w, l.h.toFloat(), flat); flat.color = Palette.GOLD; c.drawRect(x + w * .3f, l.top, x + w * .7f, l.h.toFloat(), flat) }
        if (l.upright) { flat.color = 0xFF7A4226.toInt(); c.drawRect(0f, l.top - w, l.w.toFloat(), l.top + w * .4f, flat); flat.color = Palette.GOLD; c.drawRect(0f, l.top - w * .55f, l.w.toFloat(), l.top - w * .05f, flat) }
    }

    // ---- The choir

    private fun birdX(i: Int, a: SongArt): Float {
        val l = a.layout
        if (l.upright) return l.w * share(i)
        return if (i == 0) l.x0 - l.side / 2 else l.x1 + l.side * (if (i == 1) .29f else .72f)
    }
    private fun share(i: Int) = when (i) { 0 -> .54f; 1 -> .36f; else -> .72f }
    /** Where a bird's feet are. */
    private fun birdY(i: Int, a: SongArt): Float { val l = a.layout; return if (l.upright) l.top - 3 * dp else l.h * .83f }

    private fun birds(c: Canvas, a: SongArt, run: Run) {
        val l = a.layout; pic.alpha = 255
        if (!l.upright) { c.drawBitmap(a.perch, l.x0 - l.side / 2 - a.perch.width / 2f, birdY(0, a) - a.perch.height * .42f, pic); c.drawBitmap(a.perch, l.x1 + l.side / 2 - a.perch.width / 2f, birdY(1, a) - a.perch.height * .42f, pic) }
        bird(c, a, a.lead, 0, true, run.won); bird(c, a, a.second, 1, run.choir >= 2, run.won); bird(c, a, a.third, 2, run.choir >= 3, run.won)
    }

    private fun bird(c: Canvas, a: SongArt, b: BirdArt, i: Int, awake: Boolean, glad: Boolean) {
        val open = awake && (beak[i] > 0f || glad && sin(clock * 9f + i * 2f) > 0f); val pic1 = if (!awake) b.asleep else if (open) b.sing else b.calm
        val hop = if (glad) abs(sin(clock * 6f + i)) * .12f else if (woke[i] < .5f) sin(woke[i] * 2 * PI.toFloat()) * .22f else if (open) sin(beak[i] / BEAK_S * PI.toFloat()) * .05f else 0f
        val breathe = 1f + .012f * sin(clock * 2.4f + i); val w = pic1.width.toFloat(); val x = birdX(i, a); val y = birdY(i, a) + w * .08f - hop * w
        dst.set(x - w / 2, y - w * breathe, x + w / 2, y); c.drawBitmap(pic1, null, dst, pic)
    }

    // ---- Hearts, stars and how many

    private fun tally(c: Canvas, a: SongArt, run: Run) {
        val l = a.layout; val s = l.heart.toFloat(); val x = l.safeLeft + 12 * dp; val y = 12 * dp; pic.alpha = 255
        for (i in 0 until run.most) c.drawBitmap(if (i < run.hearts) a.heart else a.noHeart, x + (i % 4) * s * 1.08f, y, pic)
        val y2 = y + s * 1.2f
        if (run.long) count(c, run.played, x + s * .3f, y2 + s * .8f, s)
        else for (i in 0..2) c.drawBitmap(if (i == 0 && run.won || i == 1 && run.slips == 0 || i == 2 && run.played > 0 && run.share >= GOLD_SHARE) a.star else a.noStar, x + i * s * 1.08f, y2, pic)
        if (run.streak >= 5 && !l.upright) { val sx = x + s * .1f; count(c, run.streak, sx + s * .8f, y2 + s * 2.3f, s * .9f); c.drawBitmap(a.bits[Bit.NOTE.ordinal], sx, y2 + s * 1.42f, pic) }
    }

    /** A number on a cream tile, without making a string of it. */
    private fun count(c: Canvas, n: Int, x: Float, base: Float, size: Float) {
        var k = digits.size; var v = n; do { digits[--k] = '0' + v % 10; v /= 10 } while (v > 0 && k > 0)
        text.textAlign = Paint.Align.LEFT; text.textSize = size; text.color = Palette.INK; val w = text.measureText(digits, k, digits.size - k)
        box.set(x - size * .25f, base - size * .92f, x + w + size * .25f, base + size * .22f); flat.color = Palette.CREAM; c.drawRoundRect(box, size * .28f, size * .28f, flat)
        c.drawText(digits, k, digits.size - k, x, base, text); text.textAlign = Paint.Align.CENTER
    }

    /** A few words on a cream tile, at the top of the song. */
    private fun say(c: Canvas, a: SongArt, words: String) {
        val l = a.layout; var size = l.lane * .24f; text.textSize = size; text.color = Palette.INK; var w = text.measureText(words); val room = LANES * l.lane * .92f; if (w > room) { size *= room / w; text.textSize = size; w = room }
        val x = (l.x0 + l.x1) / 2f; val y = l.top + l.lane * .62f
        box.set(x - w / 2 - size * .7f, y - size * 1.25f, x + w / 2 + size * .7f, y + size * .7f); flat.color = Palette.COBALT; c.drawRoundRect(box, size * .6f, size * .6f, flat); box.inset(size * .13f, size * .13f); flat.color = Palette.CREAM; c.drawRoundRect(box, size * .5f, size * .5f, flat)
        c.drawText(words, x, y, text)
    }
}
