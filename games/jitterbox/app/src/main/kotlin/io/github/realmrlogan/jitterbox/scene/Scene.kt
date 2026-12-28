package io.github.realmrlogan.jitterbox.scene

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import io.github.realmrlogan.jitterbox.Fonts
import io.github.realmrlogan.jitterbox.Inks
import io.github.realmrlogan.jitterbox.Palette
import io.github.realmrlogan.jitterbox.fade
import io.github.realmrlogan.jitterbox.play.Mode
import io.github.realmrlogan.jitterbox.play.PER_BEAT
import io.github.realmrlogan.jitterbox.play.Run
import io.github.realmrlogan.jitterbox.play.State
import io.github.realmrlogan.jitterbox.play.What
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

private const val TRAIL = 40          // places the ribbon remembers
private const val TRAIL_GAP = .14f    // blocks between two of them
private const val HEADROOM = 5.4f     // the view follows a climb above this
private const val SHAKE_S = .28f

/** What the course looks like while a run is on: Skip, the ribbon, the bits, the numbers. It only looks at the run, and never changes it. */
class Scene(private val dp: Float) {
    private val v = View(); private val bits = Bits(); private val pic = Paint(Paint.FILTER_BITMAP_FLAG); private val flat = Paint(); private val at = RectF(); private val from = Rect()
    private val pen = Paint(Paint.ANTI_ALIAS_FLAG).apply { strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND; style = Paint.Style.STROKE }
    private val text = Paint(Paint.ANTI_ALIAS_FLAG).apply { typeface = Fonts.display; textAlign = Paint.Align.CENTER }

    // ---- What moves by itself
    private var angle = 0f; private var aim = 0f; private var speed = 0f   // of the somersault, in degrees
    private var squash = 0f; private var turned = 1f; private var tilt = 0f // turned goes from 1 to -1 on the way upside down
    private var spin = 0f; private var clap = 0f; private var shake = 0f; private var camera = 0f; private var pulse = 0f; private var clock = 0f
    private val tx = FloatArray(TRAIL); private val ty = FloatArray(TRAIL); private var tn = 0; private var newest = 0; private val lines = FloatArray(TRAIL * 4)
    private var takeText = ""; private var takeX = 0f; private var takeNo = 0
    private var barText = ""; private var barNo = -1
    private var noteAge = FloatArray(3) { 9f }; private var noteBits = 0

    fun reset() {
        angle = 0f; aim = 0f; squash = 0f; turned = 1f; tilt = 0f; shake = 0f; camera = 0f; tn = 0; takeNo = 0; takeText = ""; barNo = -1; noteBits = 0; noteAge.fill(9f); bits.clear()
    }

    private fun roll(beats: Float) { aim += 360f; speed = (aim - angle) / beats }

    fun see(w: What, r: Run, s: Stage) {
        val x = r.x; val y = r.y; val ink = inks(r, s, r.section); val foot = if (r.over) y + 1 else y; val up = if (r.over) -1f else 1f
        when (w) {
            What.HOP -> { roll(1f); squash = -.22f; dust(x, foot, up, 3) }
            What.BELL -> { roll(1f); squash = -.2f; for (i in 0..2) bits.add(Bit.NOTE, Palette.CREAM, x + (i - 1) * .5f, y + .6f, (i - 1) * 2.2f + 3f, 4.5f + (i % 2), .7f); bits.add(Bit.RAY, Palette.GOLD, x, y + .5f, 0f, 0f, .22f) }
            What.DRUM -> { roll(1.4f); squash = -.34f; bits.add(Bit.RAY, Palette.CREAM, x, foot, 0f, 0f, .2f); dust(x, foot, up, 5) }
            What.LAND -> { aim = kotlin.math.round(aim / 360) * 360; squash = .24f; dust(x, foot, up, 2) }
            What.FLIP, What.TURN -> { squash = -.2f; bits.burst(Bit.SQUARE, ink.glow, 5, x, y + .5f, 3f, .35f) }
            What.FLAP -> { clap = 1f; bits.add(Bit.RAY, Palette.CREAM, x, y, 0f, 0f, .12f, .6f) }
            What.MODE -> { bits.burst(Bit.TRIANGLE, ink.glow, 10, x, y + .5f, 6f, .5f); bits.add(Bit.RAY, ink.glow, x, y + .5f, 0f, 0f, .28f, 1.4f); aim = kotlin.math.round(aim / 360) * 360; angle = aim; tilt = 0f }
            What.FLAG -> { val fx = r.chart.sections[r.section].from * PER_BEAT; bits.burst(Bit.TRIANGLE, Palette.GOLD, 7, fx + .5f, 2.6f, 5f, .6f); bits.burst(Bit.SQUARE, ink.hot, 5, fx + .5f, 2.6f, 5f, .6f) }
            What.NOTE -> { bits.burst(Bit.NOTE, Palette.GOLD, 6, x + .5f, y + .6f, 5f, .7f); bits.add(Bit.RAY, Palette.GOLD, x + .5f, y + .6f, 0f, 0f, .3f, 1.3f) }
            What.CRASH -> { shake = SHAKE_S; bits.add(Bit.RAY, Palette.CREAM, x, y + .5f, 0f, 0f, .26f, 2.2f); bits.burst(Bit.SQUARE, s.skip.colour, 14, x, y + .5f, 9f, .7f); bits.burst(Bit.TRIANGLE, Palette.CREAM, 8, x, y + .5f, 8f, .6f); bits.burst(Bit.NOTE, ink.glow, 3, x, y + .5f, 6f, .7f) }
            What.AGAIN -> { val left = camera; val no = r.take; val b = bits; reset(); camera = min(left, 0f); b.clear(); takeNo = no; takeText = if (r.takes == Int.MAX_VALUE) "Take $no!" else if (r.takes == no) "Last take!" else "Take $no!"; takeX = r.x + PER_BEAT; noteBits = r.notes }
            What.WON -> { for (i in 0..2) bits.burst(Bit.entries[i], if (i == 1) ink.hot else Palette.GOLD, 14, x + 2f + i, y + 2f + i, 9f, 1.4f) }
        }
    }
    private fun dust(x: Float, foot: Float, up: Float, n: Int) { for (i in 0 until n) bits.add(Bit.SQUARE, Palette.CREAM, x - .3f, foot + .12f * up, -1f - i * .9f, (1.8f + i % 2) * up, .3f, .6f) }

    fun step(dt: Float, r: Run) {
        clock += dt; bits.step(dt); shake = max(0f, shake - dt); squash *= exp(-dt * 11f); clap *= exp(-dt * 9f)
        if (r.state == State.CRASHED) return
        val beats = dt * r.bpm / 60
        if (angle < aim) angle = min(aim, angle + max(speed, if (r.grounded) 1400f else 0f) * beats)
        val to = if (r.over) -1f else 1f; turned += (to - turned) * (1 - exp(-dt * 26f))
        val up = if (r.over) -r.v else r.v
        val lean = when (r.mode) { Mode.ZIG -> if (r.grounded || abs(r.v) < 1f || r.p >= r.mode.roof - 1.01f) 0f else if (up > 0) -36f else 36f; Mode.FLY -> -up * 6f; Mode.FLAP -> -up * 2.6f; else -> 0f }
        tilt += (lean - tilt) * (1 - exp(-dt * (if (r.mode == Mode.ZIG) 30f else 12f)))
        spin += beats * 360 * (if (r.over) -1 else 1)
        val high = if (r.mode == Mode.HOP && !r.over) max(0f, r.y - HEADROOM) else 0f
        camera += (high - camera) * (1 - exp(-dt * 7f))
        pulse = 1f - r.beat % 1f; pulse *= pulse
        // The ribbon
        val x = r.x - .42f; val y = r.y + .5f
        if (tn == 0 || x - tx[newest] >= TRAIL_GAP) { newest = (newest + 1) % TRAIL; tx[newest] = x; ty[newest] = y; tn = min(TRAIL, tn + 1) }
        val fresh = r.notes and noteBits.inv(); for (i in 0..2) { if (fresh shr i and 1 == 1) noteAge[i] = 0f; noteAge[i] += dt }; noteBits = r.notes
    }

    private fun inks(r: Run, s: Stage, k: Int): Inks = s.place.inks[k % 3]

    // ---- Drawing

    /** The place and the course. A part of the song is printed in its own inks, and the next one starts at its flag. */
    fun world(c: Canvas, s: Stage, r: Run, cues: Boolean) {
        val l = s.layout; val chart = r.chart; val u = l.unit; val sections = chart.sections
        v.unit = u; v.left = l.skipX - r.x * u; v.floor = l.floor + camera * u
        val left = -v.left / u; val right = left + l.w / u; var k = chart.sectionAt(max(0f, left / PER_BEAT))
        while (k < sections.size) {
            val x0 = if (k == 0) left else max(left, sections[k].from * PER_BEAT); val x1 = if (k == sections.size - 1) right else min(right, sections[k].to * PER_BEAT)
            if (x0 >= right) break
            val whole = x0 == left && x1 == right; val p0 = if (x0 == left) 0 else (v.x(x0) + .5f).toInt(); val p1 = if (x1 == right) l.w else (v.x(x1) + .5f).toInt()
            if (p1 > p0) {
                val ink = inks(r, s, k)
                if (!whole) { c.save(); c.clipRect(p0, 0, p1, l.h) }
                backdrop(c, s, k, r.x * u, p0.toFloat(), p1.toFloat())
                s.course.floor(c, v, ink, x0, x1, l.h.toFloat())
                s.course.draw(c, chart, v, ink, x0, x1, r.beat, r.notes)
                if (!whole) c.restore()
            }
            k++
        }
        for (i in 1 until sections.size) { val x = sections[i].from * PER_BEAT; if (x > left - 2 && x < right + 1) s.course.flag(c, v, x, r.section >= i) }
        if (cues) s.course.cues(c, chart, v, r.x + .1f, right, r.beat)
    }

    private fun backdrop(c: Canvas, s: Stage, k: Int, gone: Float, x0: Float, x1: Float) {
        val a = s.place; val ink = a.inks[k % 3]; val l = s.layout; val sky = a.skies[k % 3]
        val end = min(l.h.toFloat(), v.floor + 2); from.set(0, 0, sky.width, (sky.height * end / l.h).toInt()); at.set(0f, 0f, l.w.toFloat(), end); pic.color = -1; c.drawBitmap(sky, from, at, pic) // the floor covers the rest
        strip(c, a.far, ink.far, gone * .06f, a.scale, 0f, x0, x1)
        strip(c, a.mid, ink.mid, gone * .15f, a.scale, 5f * pulse, x0, x1)
        strip(c, a.near, ink.near, gone * .32f, a.scale, 0f, x0, x1)
        strip(c, a.glow, ink.glow.fade(170 + (85 * pulse).toInt()), gone * .32f, a.scale, 0f, x0, x1)
        pic.color = -1
    }
    /** A row of the place, that goes round and stands just under the floor's edge. */
    private fun strip(c: Canvas, b: Bitmap, colour: Int, gone: Float, scale: Float, up: Float, x0: Float, x1: Float) {
        val w = b.width * scale; val h = b.height * scale; var x = -(gone % w); val bottom = v.floor + (6f - up) * scale; pic.color = colour
        while (x < x1) { if (x + w > x0) { at.set(x, bottom - h, x + w, bottom); c.drawBitmap(b, null, at, pic) }; x += w }
    }

    /** Skip and all that is near them. */
    fun skip(c: Canvas, s: Stage, r: Run) {
        val u = s.layout.unit; val ink = inks(r, s, r.section)
        if (r.state != State.CRASHED) { ribbon(c, ink, u); hero(c, s, r, u) }
        bits.draw(c, s.skip.bits, v)
        if (takeNo > 1 && r.x < takeX + 14) { text.textSize = u * .95f; text.color = ink.ground; val x = v.x(takeX); val y = v.y(6.1f); c.drawText(takeText, x + u * .06f, y + u * .06f, text); text.color = Palette.CREAM; c.drawText(takeText, x, y, text) }
    }

    private fun ribbon(c: Canvas, ink: Inks, u: Float) {
        if (tn < 3) return
        var n = 0; var i = newest
        for (k in 1 until tn) { val j = (i + TRAIL - 1) % TRAIL; lines[n++] = v.x(tx[i]); lines[n++] = v.y(ty[i]); lines[n++] = v.x(tx[j]); lines[n++] = v.y(ty[j]); i = j }
        // Thinner and thinner towards its end.
        pen.color = ink.glow; val part = n / 20 * 4; for (k in 0..4) { val from = k * part; pen.strokeWidth = u * (.32f - k * .06f); c.drawLines(lines, from, if (k == 4) n - from else part, pen) }
        pen.color = ink.hot; pen.strokeWidth = u * .1f; c.drawLines(lines, 0, part * 3, pen)
    }

    private fun hero(c: Canvas, s: Stage, r: Run, u: Float) {
        val a = s.skip; val x = v.x(r.x); val y = v.y(r.y + .5f); pic.color = -1; val sq = squash + if (r.mode == Mode.HOP && r.grounded) .07f * pulse else 0f
        c.save(); c.translate(x, y)
        when (r.mode) {
            Mode.HOP -> {
                c.scale(1f, turned); c.translate(0f, u * .5f); c.scale(1 + sq * .8f, 1 - sq); c.translate(0f, -u * .5f); c.rotate(angle)
                body(c, a.box)
            }
            Mode.SPIN -> { c.save(); c.rotate(spin); put(c, a.record); c.restore(); c.scale(1f, turned); c.scale(1 + sq * .5f, 1 - sq * .5f); body(c, a.rider) }
            Mode.FLAP -> { c.rotate(tilt); c.save(); c.translate(0f, u * .30f); c.save(); c.translate(0f, u * .12f); put(c, a.cymbal); c.restore(); c.translate(0f, -u * .30f * (1 - clap)); c.rotate(-7f * (1 - clap)); put(c, a.cymbal); c.restore(); c.translate(0f, -u * (.12f + .22f * (1 - clap))); body(c, a.rider) }
            Mode.FLY -> { c.rotate(tilt); c.translate(-u * .15f, -u * .34f); body(c, a.rider); c.translate(u * .3f, u * .50f); put(c, a.trumpet) }
            Mode.ZIG -> { c.rotate(tilt); c.translate(-u * .22f, -u * .26f); body(c, a.rider); c.translate(u * .1f, u * .32f); put(c, a.dart) }
        }
        c.restore()
    }
    private fun put(c: Canvas, b: Bitmap) = c.drawBitmap(b, -b.width / 2f, -b.height / 2f, pic)
    /** The box is a little under the middle of its picture, to leave room for hats and ears. */
    private fun body(c: Canvas, b: Bitmap) = c.drawBitmap(b, -b.width / 2f, -b.height * .5333f, pic)

    /** A knock: a little closer, so that nothing beyond the edges shows. */
    fun shaken(c: Canvas, w: Int, h: Int) { if (shake > 0f) { val k = shake / SHAKE_S * dp * 7; val big = 1f + shake / SHAKE_S * .045f; c.scale(big, big, w / 2f, h / 2f); c.translate(sin(clock * 90) * k, sin(clock * 71 + 1) * k) } }

    /** The notes, how far along the song is, and in a jam the takes that are left and the bars. */
    fun numbers(c: Canvas, s: Stage, r: Run, title: String?, jam: Boolean, hasNotes: Boolean, kept: Int) {
        val l = s.layout; val y = 14 * dp; pic.color = -1; var x = l.safeLeft + 16 * dp
        if (jam) {
            for (i in 0 until r.takes) { pic.alpha = if (i <= r.takes - r.take - (if (r.state == State.CRASHED) 1 else 0)) 255 else 70; c.drawBitmap(s.skip.again, x, y - 4 * dp, pic); x += s.skip.again.width * .82f }
            pic.alpha = 255
            if (r.bars != barNo) { barNo = r.bars; barText = if (barNo == 1) "1 bar" else "$barNo bars" }
            say(c, barText, l.w / 2f, y + 26 * dp, 30 * dp)
            return
        }
        if (hasNotes) for (i in 0..2) {
            val on = (r.notes or r.kept) shr i and 1 == 1; val b = if (on || kept shr i and 1 == 1) s.skip.got else s.skip.missing; val pop = if (noteAge[i] < .35f) 1f + sin(noteAge[i] / .35f * 3.14f) * .7f else 1f
            pic.alpha = if (on) 255 else if (kept shr i and 1 == 1) 120 else 200; c.save(); c.translate(x + b.width / 2f, y + b.height / 2f); c.scale(pop, pop); put(c, b); c.restore(); x += b.width * 1.05f
        }
        pic.alpha = 255
        val w = l.w * .34f; val x0 = (l.w - w) / 2; val h = 8 * dp; val top = y + 4 * dp; val e = 3 * dp; val n = r.chart.beats
        flat.color = Palette.INK; c.drawRect(x0 - e, top - e, x0 + w + e, top + h + e, flat); flat.color = Palette.CREAM.fade(90); c.drawRect(x0, top, x0 + w, top + h, flat)
        flat.color = Palette.GOLD; c.drawRect(x0, top, x0 + w * r.through, top + h, flat); flat.color = Palette.INK
        for (i in 1 until r.chart.sections.size) { val q = x0 + w * r.chart.sections[i].from / n; c.drawRect(q - dp, top, q + dp, top + h, flat) }
        if (title != null && r.beat < 7f && r.section == 0 && r.take == 1) say(c, title, l.w / 2f, y + 58 * dp, 30 * dp)
    }

    /** What to do, over the course. */
    fun lesson(c: Canvas, l: Layout, says: String) = say(c, says, l.w / 2f, 100 * dp, min(34 * dp, l.w / 24f))

    private fun say(c: Canvas, s: String, x: Float, y: Float, size: Float) {
        text.textSize = size; val w = text.measureText(s) / 2 + size * .5f; flat.color = Palette.INK
        c.drawRect(x - w, y - size * .95f, x + w, y + size * .38f, flat); text.color = Palette.CREAM; c.drawText(s, x, y, text)
    }
}
