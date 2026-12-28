package io.github.realmrlogan.fibbercake.scene

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RectF
import io.github.realmrlogan.fibbercake.Fonts
import io.github.realmrlogan.fibbercake.Palette
import io.github.realmrlogan.fibbercake.fade
import io.github.realmrlogan.fibbercake.play.Event
import io.github.realmrlogan.fibbercake.play.Fit
import io.github.realmrlogan.fibbercake.play.Guest
import io.github.realmrlogan.fibbercake.play.Line
import io.github.realmrlogan.fibbercake.play.PEBBLE
import io.github.realmrlogan.fibbercake.play.Piece
import io.github.realmrlogan.fibbercake.play.SIDE
import io.github.realmrlogan.fibbercake.play.SNUG
import io.github.realmrlogan.fibbercake.play.Shape
import io.github.realmrlogan.fibbercake.play.Stage
import io.github.realmrlogan.fibbercake.play.What
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

private const val SLICE_S = .17f  // the knife's way through the cake
private const val FLY_S = .38f
private const val SEE_S = .55f    // a fit is seen before the mouth closes
private const val CHEW_S = 1.0f
private const val NOPE_S = .75f

/** What a guest's face is doing. */
class Face {
    /** 1 wide open, near 0 shut. */
    var open = 1f; var at = 0; var chew = 0f; var happy = false; var blink = 2f; var hop = 0f; var no = 0f; var lookX = 0f; var lookY = 0f
}

/** A piece on its way to a mouth. */
private class Flight(val piece: Piece, val guest: Int, val hole: Int, val fit: Fit, val eaten: Boolean, val x0: Float, val y0: Float, val a0: Float) { var t = 0f; var landed = false; val a1: Float = a0 + ((fit.turn - a0) % 360 + 540) % 360 - 180 }

/** Draws one go at a cake and everything that moves in it. Knows nothing about the rules but what it reads from the stage. */
class Scene(private val dp: Float, private val play: (String) -> Unit) {
    val bits = Bits(dp)
    private val faces = Array(3) { Face() }
    private val flights = ArrayList<Flight>()
    private var clock = 0f
    /** Seconds since the cake was put on the table. */
    private var here = 9f
    // The knife
    var aim: Line? = null; var aimOk = true; var aimBad = false
    private var slice: Line? = null; private var sliceT = 0f; private var clunk = 0f
    // Words that pop up over a guest
    private var pop = ""; private var popT = 0f; private var popX = 0f; private var popY = 0f; private var popGood = true
    var fingerX = Float.NaN; var fingerY = Float.NaN
    private val m = Matrix(); private val box = RectF(); private val at = FloatArray(2)
    private val pic = Paint(Paint.FILTER_BITMAP_FLAG); private val fine = Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG)
    private val ink = Paint(Paint.ANTI_ALIAS_FLAG); private val line = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND }
    private val words = Paint(Paint.ANTI_ALIAS_FLAG).apply { typeface = Fonts.display; textAlign = Paint.Align.CENTER }
    private val dashes = FloatArray(4 * 40)
    private val order = arrayOfNulls<Piece>(64)

    val busy get() = flights.isNotEmpty() || faces.any { it.chew > 0 } || slice != null
    fun reset() { flights.clear(); here = 0f; bits.clear(); aim = null; slice = null; popT = 0f; clunk = 0f; fingerX = Float.NaN; for (f in faces) { f.open = .06f; f.at = 0; f.chew = 0f; f.happy = false; f.hop = 0f; f.no = 0f } }

    // ---- From the cake's square to the screen and back

    fun screen(l: Layout, s: Stage, x: Float, y: Float, out: FloatArray = at): FloatArray {
        val c = Shape.cos(s.turn); val n = Shape.sin(s.turn); val a = x - SIDE / 2; val b = y - SIDE / 2
        out[0] = l.x + (a * c - b * n) * l.unit; out[1] = l.y + (a * n + b * c) * l.unit; return out
    }
    fun square(l: Layout, s: Stage, x: Float, y: Float, out: FloatArray = at): FloatArray {
        val c = Shape.cos(s.turn); val n = Shape.sin(s.turn); val a = (x - l.x) / l.unit; val b = (y - l.y) / l.unit
        out[0] = a * c + b * n + SIDE / 2; out[1] = -a * n + b * c + SIDE / 2; return out
    }

    private fun slab(p: Piece, art: CakeArt) = p.look as? Slab ?: Slab(p.shape, art).also { p.look = it }

    // ---- What happens

    fun send(s: Stage, art: StageArt, p: Piece, guest: Int, hole: Int, fit: Fit, eaten: Boolean) {
        screen(art.layout, s, p.shape.cx + p.x, p.shape.cy + p.y)
        flights += Flight(p, guest, hole, fit, eaten, at[0], at[1], s.turn); play("whoosh")
    }

    fun see(e: Event, s: Stage, art: StageArt) {
        when (e.what) {
            What.CUT -> { slice = e.line; sliceT = 0f; play("cut"); bits.colours(art.filling); for (p in s.pieces) if (!p.eaten) slab(p, art.cake) }
            What.CLUNK -> { slice = null; clunk = .5f; play("clunk"); val q = s.level.pebbles.minBy { abs(e.line!!.side(it.x, it.y)) }; screen(art.layout, s, q.x, q.y); say("Clunk!", at[0], at[1] - 40 * dp, false) }
            What.MISSED -> play("swish")
            else -> Unit
        }
    }

    private fun say(what: String, x: Float, y: Float, good: Boolean) { pop = what; popX = x; popY = y; popT = 1.5f; popGood = good }

    fun step(dt: Float, s: Stage, art: StageArt) {
        clock += dt; here += dt; bits.step(dt); if (popT > 0) popT -= dt; if (clunk > 0) clunk -= dt
        cutting(dt, s, art.layout)
        var i = 0
        while (i < flights.size) {
            val f = flights[i]; f.t += dt; val g = art.guests[f.guest]; val face = faces[f.guest]
            if (!f.landed && f.t >= FLY_S) {
                f.landed = true; val x = g.x; val y = g.y - g.size * .42f
                if (f.eaten) { val snug = f.fit.share >= SNUG; val pct = (f.fit.share * 100 + .5f).toInt(); say(if (f.fit.share > .97f) "Perfect! $pct%" else if (snug) "Snug! $pct%" else "Yum! $pct%", x, y, true); play(if (snug) "snug" else "fit") }
                else { face.no = NOPE_S; say(if (f.fit.tooBig) "Too big!" else "Too small!", x, y, false); play("nope") }
            }
            if (f.landed && f.eaten && f.t >= FLY_S + SEE_S) { flights.removeAt(i); face.chew = CHEW_S; face.at = f.hole; play("munch"); continue }
            if (f.landed && !f.eaten && f.t >= FLY_S + NOPE_S) { back(s, art, f); flights.removeAt(i); play("whoosh"); continue }
            i++
        }
        for (k in art.guests.indices) face(dt, faces[k], s.guests[k], art.guests[k], s, k)
    }

    private fun cutting(dt: Float, s: Stage, layout: Layout) {
        val l = slice ?: return
        sliceT += dt / SLICE_S; val t = min(1f, sliceT); val x = l.x0 + (l.x1 - l.x0) * t; val y = l.y0 + (l.y1 - l.y0) * t
        if (s.outline.has(x, y)) { screen(layout, s, x, y); bits.crumb(at[0], at[1], 3, 150f) }
        if (sliceT >= 1f) { slice = null; s.aiming = false }
    }

    // For the first screen, where nobody eats.
    fun tick(dt: Float, s: Stage, layout: Layout) { clock += dt; bits.step(dt); cutting(dt, s, layout) }
    fun slicing(e: Event) { if (e.what == What.CUT) { slice = e.line; sliceT = 0f } }
    fun cakeOnly(c: Canvas, s: Stage, l: Layout, art: CakeArt, parts: Parts) { cake(c, s, l, art); slice?.let { blade(c, s, l, parts.knife, it, it.x0 + (it.x1 - it.x0) * min(1f, sliceT), it.y0 + (it.y1 - it.y0) * min(1f, sliceT)) } }

    /** The piece flies home by itself: it starts from the mouth, and the stage draws it to its place. */
    private fun back(s: Stage, art: StageArt, f: Flight) { spot(f, art); val x = at[0]; val y = at[1]; square(art.layout, s, x, y); f.piece.x = at[0] - f.piece.shape.cx; f.piece.y = at[1] - f.piece.shape.cy; f.piece.held = false }

    private fun face(dt: Float, f: Face, g: Guest, art: GuestArt, s: Stage, k: Int) {
        if (f.chew > 0) {
            f.chew -= dt; if ((f.chew * 10).toInt() != ((f.chew + dt) * 10).toInt()) bits.crumb(art.x + art.mouthX[f.at], art.y + art.mouthY[f.at], 3, 110f)
            if (f.chew <= 0) { f.chew = 0f; if (f.at + 1 < g.holes.size) f.at++ else { f.happy = true; for (i in 0..3) bits.heart(art.x + (i - 1.5f) * art.size * .22f, art.y - art.size * .2f - i % 2 * art.size * .1f); play("happy") } }
        }
        val fed = flights.any { it.guest == k && it.eaten }
        val want = if (f.happy) 0f else if (f.chew > 0) .10f + .16f * abs(sin(clock * 15)) else if (s.shows(g) || fed) 1f else .05f
        f.open += (want - f.open) * (1 - exp(-dt * if (f.chew > 0) 24f else 11f))
        if (f.no > 0) f.no -= dt; f.hop = if (f.happy) abs(sin(clock * 5.2f + k)) else 0f
        f.blink -= dt; if (f.blink < -.12f) f.blink = 1.6f + 2.6f * abs(sin(clock * 7.7f + k * 2))
        // Eyes follow what matters: the finger, or else a piece that comes, or else the cake.
        var tx = fingerX; var ty = fingerY; for (i in flights.indices) if (flights[i].guest == k) { spot(flights[i], null); tx = art.x; ty = art.y }
        if (tx.isNaN()) { tx = art.x - art.size + sin(clock * .7f + k) * art.size * .5f; ty = art.y + sin(clock * .43f) * art.size * .3f }
        val dx = tx - art.x; val dy = ty - (art.y + art.eyeY); val d = max(1f, hypot(dx, dy)); val e = 1 - exp(-dt * 10); val reach = min(1f, d / (art.size * .4f)); f.lookX += (dx / d * reach - f.lookX) * e; f.lookY += (dy / d * reach - f.lookY) * e
    }

    /** Where a flying piece is now. Returns how far along it is. */
    private fun spot(f: Flight, art: StageArt?): Float {
        var t = min(1f, f.t / FLY_S); t = t * t * (3 - 2 * t); if (art == null) return t
        val g = art.guests[f.guest]; val u = art.layout.unit; val x1 = g.x + g.mouthX[f.hole] + f.fit.dx * u; val y1 = g.y + g.mouthY[f.hole] + f.fit.dy * u - if (f.eaten) 0f else 26 * u
        at[0] = f.x0 + (x1 - f.x0) * t; at[1] = f.y0 + (y1 - f.y0) * t - sin(t * PI.toFloat()) * 60 * dp; return t
    }

    // ---- The picture

    fun draw(c: Canvas, s: Stage, art: StageArt) {
        c.drawBitmap(art.back, 0f, 0f, null)
        val l = art.layout; val u = l.unit
        art.turntable?.let { b -> m.setTranslate(-b.width / 2f, -b.height / 2f); m.postRotate(s.turn); m.postTranslate(l.x, l.y); c.drawBitmap(b, m, fine) }
        for (i in art.guests.indices) guest(c, art.guests[i], faces[i], s.guests[i], i)
        val size = if (here < .16f) .3f + here / .16f * .78f else 1 + .08f * exp(-(here - .16f) * 9) * cos((here - .16f) * 24)
        c.save(); if (here < 1f) c.scale(size, size, l.x, l.y)
        cake(c, s, l, art.cake)
        for (i in s.level.pebbles.indices) { val q = s.level.pebbles[i]; var ox = 0f; var oy = 0f; var there = false; for (k in s.pieces.indices) { val p = s.pieces[k]; if (!p.eaten && !p.held && p.shape.has(q.x, q.y)) { ox = p.x; oy = p.y; there = true } }; if (there) { screen(l, s, q.x + ox, q.y + oy); val shake = if (clunk > 0) sin(clunk * 70) * 5 * dp * clunk else 0f; c.drawBitmap(art.parts.pebble, at[0] - PEBBLE * u * 1.1f + shake, at[1] - PEBBLE * u * 1.1f, pic) } }
        c.restore()
        knife(c, s, art)
        for (i in s.pieces.indices) { val p = s.pieces[i]; if (p.held && !p.eaten && flights.none { it.piece === p }) { val a = slab(p, art.cake); a.pose(s.turn); screen(l, s, p.shape.cx + p.x, p.shape.cy + p.y); a.draw(c, at[0], at[1] - 22 * u, u * 1.04f, lifted = 60f) } }
        for (i in flights.indices) {
            val f = flights[i]; val t = spot(f, art); val a = slab(f.piece, art.cake); val sunk = if (f.eaten && f.landed) min(1f, (f.t - FLY_S) / .12f) else 0f
            val shake = if (f.landed && !f.eaten) sin(f.t * 45) * 5 * dp * max(0f, 1 - (f.t - FLY_S) / NOPE_S) else 0f
            val x = at[0] + shake; val y = at[1]; a.pose(f.a0 + (f.a1 - f.a0) * t, HIGH * (1 - sunk * .97f)); a.draw(c, x, y, u * (1 + .06f * sin(t * PI.toFloat())), lifted = (1 - t) * 60f, shadow = sunk == 0f)
            if (f.landed && !f.eaten) { val g = art.guests[f.guest]; val q = g.mouths[f.hole]; c.save(); c.translate(g.x + g.mouthX[f.hole] + q.x0, g.y + g.mouthY[f.hole] + q.y0); line.color = 0xF0FFFFFF.toInt(); line.strokeWidth = 5 * dp; c.drawPath(q.path, line); line.color = if (f.fit.tooBig) 0xFFE23A4A.toInt() else 0xFF2F86D8.toInt(); line.strokeWidth = 2.5f * dp; c.drawPath(q.path, line); c.restore() }
        }
        bits.draw(c, art.parts.heart)
        if (popT > 0) { val t = 1.5f - popT; val k = if (t < .16f) t / .16f * 1.15f else max(1f, 1.15f - (t - .16f)); shout(c, pop, popX, max(popY - t * 14 * dp, 60 * dp), (if (popGood) 40 else 34) * dp * k, if (popGood) Palette.PINK else 0xFF6A5A8E.toInt(), min(1f, popT * 4), l.w) }
    }

    private fun cake(c: Canvas, s: Stage, l: Layout, art: CakeArt) {
        val u = l.unit
        // The cake, from the back to the front.
        var n = 0
        for (i in s.pieces.indices) { val p = s.pieces[i]; if (p.eaten || p.held || n >= order.size) continue; var k = n++; val dx = LEAN_X * Shape.cos(s.turn) + LEAN_Y * Shape.sin(s.turn); val dy = -LEAN_X * Shape.sin(s.turn) + LEAN_Y * Shape.cos(s.turn); while (k > 0 && s.beyond(order[k - 1]!!, p, dx, dy)) { order[k] = order[k - 1]; k-- }; order[k] = p }
        for (i in 0 until n) { val p = order[i]!!; order[i] = null; val a = slab(p, art); a.pose(s.turn); screen(l, s, p.shape.cx + p.x, p.shape.cy + p.y); a.draw(c, at[0], at[1], u) }
    }

    /** Big letters with a white edge. */
    fun shout(c: Canvas, s: String, x: Float, y: Float, size: Float, colour: Int, alpha: Float, w: Int) {
        words.textSize = size; val half = words.measureText(s) / 2 + 8 * dp; val cx = x.coerceIn(min(half, w / 2f), max(w - half, w / 2f)); val a = (alpha * 255).toInt()
        words.style = Paint.Style.STROKE; words.strokeJoin = Paint.Join.ROUND; words.strokeWidth = size * .24f; words.color = Palette.CREAM.fade(a); c.drawText(s, cx, y, words)
        words.style = Paint.Style.FILL; words.color = colour.fade(a); c.drawText(s, cx, y, words)
    }

    private fun guest(c: Canvas, g: GuestArt, f: Face, guest: Guest, k: Int) {
        val breath = sin(clock * 2.1f + k * 1.7f) * .008f; val chew = if (f.chew > 0) sin(clock * 30) * .018f else 0f; val s = g.size.toFloat()
        val x = g.x + if (f.no > 0) sin(f.no * 26) * s * .025f else 0f; val y = g.y - f.hop * s * .035f
        c.save(); c.translate(x, y + s / 2); c.scale(1 + chew - breath, 1 - chew + breath); c.translate(0f, -s / 2)
        c.drawBitmap(g.body, -s / 2, -s / 2, pic)
        // The mouth closes to a line.
        if (!f.happy || f.open > .06f) { val q = g.mouths[f.at]; c.save(); c.translate(g.mouthX[f.at], g.mouthY[f.at]); val open = f.open.coerceIn(.03f, 1f); c.scale(.72f + .28f * open, open); c.drawBitmap(q.picture, q.x0, q.y0, pic); c.restore() }
        else { line.color = 0xFF5A1C2C.toInt(); line.strokeWidth = s * .022f; box.set(-s * .13f, s * -.04f, s * .13f, s * .14f); c.drawArc(box, 15f, 150f, false, line); ink.color = 0x60FF6A8A; c.drawOval(-s * .33f, -s * .02f, -s * .20f, s * .06f, ink); c.drawOval(s * .20f, -s * .02f, s * .33f, s * .06f, ink) }
        val e = g.eye
        for (side in -1..1 step 2) {
            val ex = side * e * 1.12f; val ey = g.eyeY
            if (f.happy) { line.color = 0xFF33202C.toInt(); line.strokeWidth = e * .26f; box.set(ex - e * .75f, ey - e * .5f, ex + e * .75f, ey + e * .9f); c.drawArc(box, 200f, 140f, false, line); continue }
            c.save(); c.translate(ex, ey); if (f.blink < 0) c.scale(1f, .12f); if (f.no > 0) c.scale(1.12f, 1.12f)
            ink.color = 0x38200C10; c.drawCircle(e * .06f, e * .14f, e * 1.06f, ink); box.set(-e, -e, e, e); c.drawBitmap(eyes!!, null, box, pic)
            val px = f.lookX * e * .40f; val py = f.lookY * e * .40f; ink.color = 0xFF2A1A26.toInt(); c.drawCircle(px, py, e * .54f, ink); ink.color = -1; c.drawCircle(px + e * .17f, py - e * .19f, e * .16f, ink); c.restore()
        }
        c.restore()
        // Thoughts of what comes after this.
        val rest = guest.holes.size - 1 - f.at
        if (rest > 0 && !f.happy) {
            val w = s * .17f; val left = g.x - s * .5f; val top = max(g.ceiling, g.y - s * .53f); ink.color = 0xF2FFFFFF.toInt(); c.drawRoundRect(left, top, left + w * rest + w * .1f, top + w, w * .4f, w * .4f, ink); c.drawCircle(left + w * .95f, top + w * 1.16f, w * .12f, ink)
            for (i in 0 until rest) { val b = g.next[f.at + 1 + i]; c.drawBitmap(b, left + w * (i + .55f) - b.width / 2f, top + (w - b.height) / 2f, pic) }
        }
    }
    var eyes: Bitmap? = null

    private fun knife(c: Canvas, s: Stage, art: StageArt) {
        val l = art.layout; val hint = if (guiding || s.helped) s.hint else null
        if (hint != null && slice == null && !s.over) dashed(c, s, l, hint, 0xFFFFC23A.toInt(), true)
        val a = aim
        if (a != null) { dashed(c, s, l, a, if (aimBad) 0xFFE23A4A.toInt() else if (aimOk) -1 else 0xB0FFFFFF.toInt(), false); blade(c, s, l, art.parts.knife, a, a.x1, a.y1) }
        slice?.let { blade(c, s, l, art.parts.knife, it, it.x0 + (it.x1 - it.x0) * min(1f, sliceT), it.y0 + (it.y1 - it.y0) * min(1f, sliceT)) }
    }
    /** Shows the first strokes of the very first cake. */
    var guiding = false

    private fun blade(c: Canvas, s: Stage, layout: Layout, b: Bitmap, l: Line, x: Float, y: Float) {
        screen(layout, s, x, y); val a = Math.toDegrees(atan2(l.dy, l.dx).toDouble()).toFloat() + s.turn
        c.save(); c.translate(at[0], at[1]); c.rotate(a + 180); if (Shape.cos(a) > 0) c.scale(1f, -1f); c.drawBitmap(b, -b.width * .10f, -b.height * .52f, fine); c.restore()
    }

    /** Along the whole stroke, right across the cake's square. */
    private fun dashed(c: Canvas, s: Stage, l: Layout, a: Line, colour: Int, running: Boolean) {
        val mid = a.along(SIDE / 2, SIDE / 2); val half = 560f; val step = 2 * half / 38; val on = step * .56f; val shift = if (running) clock * 60 % step else 0f; var n = 0; var d = mid - half + shift
        while (d < mid + half && n + 4 <= dashes.size) { screen(l, s, a.x0 + a.dx * d, a.y0 + a.dy * d); dashes[n++] = at[0]; dashes[n++] = at[1]; screen(l, s, a.x0 + a.dx * (d + on), a.y0 + a.dy * (d + on)); dashes[n++] = at[0]; dashes[n++] = at[1]; d += step }
        line.color = 0x704B2A24; line.strokeWidth = 7 * dp; c.drawLines(dashes, 0, n, line); line.color = colour; line.strokeWidth = 4 * dp; c.drawLines(dashes, 0, n, line)
    }

    /** Which guest a point on the screen belongs to, or -1. */
    fun guestAt(art: StageArt, x: Float, y: Float): Int { var best = -1; var d = 1f; for (i in art.guests.indices) { val g = art.guests[i]; val k = hypot(x - g.x, y - g.y) / (g.size * .56f); if (k < d) { d = k; best = i } }; return best }
}
