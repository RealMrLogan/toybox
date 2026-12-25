package io.github.realmrlogan.swishtail.scene

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import android.graphics.RectF
import io.github.realmrlogan.swishtail.Fonts
import io.github.realmrlogan.swishtail.Palette
import io.github.realmrlogan.swishtail.play.Event
import io.github.realmrlogan.swishtail.play.Flyer
import io.github.realmrlogan.swishtail.play.Kind
import io.github.realmrlogan.swishtail.play.Motion
import io.github.realmrlogan.swishtail.play.Run
import io.github.realmrlogan.swishtail.play.Scroll
import io.github.realmrlogan.swishtail.play.TALL
import io.github.realmrlogan.swishtail.play.What
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

private const val HALVES = 28
private const val DROPS = 56
private const val SPLASHES = 10
private const val MOTES = 16
private const val DEGREES = (180 / PI).toFloat()

/** Draws a run in game units: 10 high, with x = 0 in the middle. Everything it needs is made once and used again. */
class Scene(private val art: Art, val trails: Trails) {
    private class Half { var live = false; var kind = Kind.APPLE; var x = 0f; var y = 0f; var vx = 0f; var vy = 0f; var angle = 0f; var turn = 0f; var roll = 0f; var spin = 0f; var side = 1 }
    private class Drop { var age = 9f; var lasts = 0f; var x = 0f; var y = 0f; var vx = 0f; var vy = 0f; var r = 0f; var colour = 0; var pull = 0f }
    private class Splash { var age = 9f; var x = 0f; var y = 0f; var size = 0f; var which = 0; var turn = 0f; var kind = Kind.APPLE }
    private class Mote { var x = 0f; var y = 0f; var speed = 0f; var phase = 0f; var r = 0f }

    private val halves = Array(HALVES) { Half() }; private var nextHalf = 0
    private val drops = Array(DROPS) { Drop() }; private var nextDrop = 0
    private val splashes = Array(SPLASHES) { Splash() }; private var nextSplash = 0
    private val motes = Array(MOTES) { Mote().apply { x = Random.nextFloat() * 24 - 12; y = Random.nextFloat() * TALL; speed = 0.5f + Random.nextFloat() * 0.6f; phase = Random.nextFloat() * 6; r = 0.05f + Random.nextFloat() * 0.06f } }

    private val picture = Paint(Paint.FILTER_BITMAP_FLAG)
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    private val line = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND }
    private val words = Paint(Paint.ANTI_ALIAS_FLAG).apply { typeface = Fonts.display; textAlign = Paint.Align.CENTER }
    private val edge = Paint(words).apply { style = Paint.Style.STROKE; strokeJoin = Paint.Join.ROUND; color = Palette.PAPER }
    private val juices = Array(Kind.entries.size) { Paint(Paint.FILTER_BITMAP_FLAG).apply { colorFilter = PorterDuffColorFilter(Kind.entries[it].juice, PorterDuff.Mode.SRC_IN) } }
    private val backing = Paint(Paint.FILTER_BITMAP_FLAG).apply { colorFilter = PorterDuffColorFilter(Palette.PAPER, PorterDuff.Mode.SRC_IN) }
    private val box = RectF()
    private val counts = Array(40) { "$it!" }
    private val sealAges = FloatArray(3) { 9f }

    private var mood = Mood.CALM; private var moodLeft = 0f; private var hop = 0f
    private var shout = ""; private var shoutAge = 9f; private var shoutX = 0f; private var shoutY = 0f; private var shoutBig = false
    private var time = 0f
    private var scoreText = "0"; private var scoreShown = 0
    private var shownColour = 0f

    /** Text and small marks are laid out in pixels, because fonts don't scale down to a tenth of a screen. */
    private var unit = 80f
    /** How far in from the left the camera hole reaches, in pixels. */
    var safeLeft = 0f

    fun reset(run: Run?) {
        for (h in halves) h.live = false
        for (d in drops) d.age = 9f
        for (s in splashes) s.age = 9f
        for (i in 0..2) sealAges[i] = 9f
        trails.clear(); trails.night = run?.picture?.night ?: false
        mood = Mood.CALM; moodLeft = 0f; shoutAge = 9f; shownColour = run?.colour ?: 0f; scoreShown = 0; scoreText = "0"
    }

    // ---- What happened

    fun see(e: Event, run: Run) {
        when (e.what) {
            What.CUT -> { split(e); splash(e, 1f); feel(Mood.HAPPY, 0.7f) }
            What.POP -> { split(e); splash(e, 0.8f); feel(Mood.HAPPY, 0.8f) }
            What.NICK -> { splash(e, 0.7f); feel(Mood.HAPPY, 0.6f) }
            What.SKID -> for (i in 0 until 5) drop(e.x, e.y, 0xFFC8B98A.toInt(), 0.06f)
            What.BLOT -> { splash(e, 1.7f); for (i in 0 until 14) drop(e.x, e.y, Kind.BLOT.juice, 0.13f); feel(Mood.SHY, 1.3f) }
            What.GLOW -> for (i in 0 until 16) drop(e.x, e.y, 0xFFFFE27A.toInt(), 0.09f)
            What.FLOURISH -> { say(counts[min(e.n, counts.size - 1)], e.x, e.y - 1.2f, e.n >= 4); feel(Mood.WOW, 1.2f); if (run.picture != null && e.n == run.picture.flourish && sealAges[2] > 8f) sealAges[2] = 0f }
            What.HALF -> { sealAges[0] = 0f; feel(Mood.WOW, 1f) }
            What.WHOLE -> { sealAges[1] = 0f; feel(Mood.WOW, 2f); for (i in 0 until 30) drop(e.x, e.y, Palette.PARTY[i % Palette.PARTY.size], 0.14f) }
            What.BIG_COMES -> feel(Mood.SHY, 1.6f)
            What.BIG_HIT -> { splash(e, 2f); for (i in 0 until 10) drop(e.x, e.y, Kind.BLOT.juice, 0.12f); feel(Mood.WOW, 1f) }
            What.BIG_SKID -> feel(Mood.SHY, 0.6f)
            What.BIG_BURST -> { splash(e, 4f); for (i in 0 until 50) drop(e.x, e.y, Palette.PARTY[i % Palette.PARTY.size], 0.17f); feel(Mood.WOW, 2.5f) }
            What.SLIP -> if (e.n < 3) feel(Mood.SHY, 1f)
            What.DRY, What.OVER -> {}
        }
    }

    private fun feel(m: Mood, seconds: Float) { if (moodLeft > 0f && mood == Mood.WOW && m == Mood.HAPPY) return; mood = m; moodLeft = seconds; hop = 1f }
    private fun say(s: String, x: Float, y: Float, big: Boolean) { shout = s; shoutAge = 0f; shoutX = x; shoutY = y.coerceIn(2.2f, 8.5f); shoutBig = big }

    private fun split(e: Event) {
        for (side in SIDES) halves[nextHalf].run {
            nextHalf = (nextHalf + 1) % HALVES
            live = true; kind = e.kind; x = e.x; y = e.y; angle = e.angle; turn = e.turn; roll = 0f; this.side = side
            vx = e.vx * 0.6f - sin(e.angle) * side * 2.1f; vy = e.vy * 0.35f + cos(e.angle) * side * 2.1f - 1.4f
            spin = side * (1.2f + Random.nextFloat() * 1.6f)
        }
        for (i in 0 until 5) drop(e.x, e.y, e.kind.juice, 0.1f)
    }

    private fun splash(e: Event, size: Float) = splashes[nextSplash].run {
        nextSplash = (nextSplash + 1) % SPLASHES
        age = 0f; x = e.x; y = e.y; this.size = e.kind.size * 1.5f * size; which = Random.nextInt(3); turn = Random.nextFloat() * 360; kind = e.kind
    }

    private fun drop(x: Float, y: Float, colour: Int, r: Float) = drops[nextDrop].run {
        nextDrop = (nextDrop + 1) % DROPS
        val a = Random.nextFloat() * 6.28f; val v = 2f + Random.nextFloat() * 5f
        age = 0f; lasts = 0.5f + Random.nextFloat() * 0.5f; this.x = x; this.y = y; vx = cos(a) * v; vy = sin(a) * v - 1.5f; this.r = r * (0.6f + Random.nextFloat() * 0.8f); this.colour = colour; pull = 9f
    }

    /** Sparks that some brushes shed. */
    fun shed(x: Float, y: Float) {
        val s = trails.look.sparks
        if (s.isEmpty()) return
        drop(x, y, s[Random.nextInt(s.size)], 0.07f)
        drops[(nextDrop + DROPS - 1) % DROPS].run { vx *= 0.25f; vy *= 0.25f; pull = 1.5f }
    }

    fun step(dt: Float, run: Run?) {
        time += dt
        val slow = if (run != null && run.slow > 0f) dt * 0.5f else dt
        for (h in halves) if (h.live) { h.vy += 11f * slow; h.x += h.vx * slow; h.y += h.vy * slow; h.roll += h.spin * slow; if (h.y > TALL + 1.5f) h.live = false }
        for (d in drops) if (d.age < d.lasts) { d.age += dt; d.vy += d.pull * dt; d.x += d.vx * dt; d.y += d.vy * dt }
        for (s in splashes) s.age += dt
        for (i in 0..2) sealAges[i] += dt
        shoutAge += dt; hop = max(0f, hop - dt * 4)
        moodLeft -= dt; if (moodLeft <= 0f) mood = Mood.CALM
        if (run != null) {
            shownColour += (run.colour - shownColour) * min(1f, dt * 8)
            if (run.score != scoreShown) { scoreShown = run.score; scoreText = run.score.toString() }
        }
        trails.step(dt)
    }

    // ---- Drawing

    /** [w] and [h] are in pixels. Without a run it is the first screen: the picture, and Smudge sitting large. */
    fun draw(c: Canvas, painting: Painting?, run: Run?, w: Int, h: Int, scroll: Scroll, held: Boolean = false) {
        unit = h / TALL
        val half = w / 2f / unit
        painting?.draw(c)
        c.save()
        c.translate(w / 2f, 0f); c.scale(unit, unit)
        drawMotes(c, scroll, half)
        val tall = if (run == null) min(6.4f, half * 0.8f) else 2.7f
        sprite(c, art.smudge[mood.ordinal], half - tall * 0.5f - 0.15f, TALL - tall * 0.48f - sin(hop * PI.toFloat()) * 0.35f, tall * (1f + 0.01f * sin(time * 2.2f)), 0f, picture)
        if (run != null) {
            drawSplashes(c)
            for (x in halves) if (x.live) drawHalf(c, x)
            run.big?.let { if (it.here) drawBig(c, run) }
            for (f in run.air) if (f.live && f.kind != Kind.BLOT) drawFlyer(c, f)
            for (f in run.air) if (f.live && f.kind == Kind.BLOT) drawFlyer(c, f)
            for (d in drops) if (d.age < d.lasts) { fill.color = d.colour; c.drawCircle(d.x, d.y, d.r * (1f - d.age / d.lasts), fill) }
        }
        trails.draw(c)
        c.restore()
        if (run != null) {
            if (shoutAge < 0.9f) drawShout(c, w)
            if (run.time < run.leadIn && !held) drawHint(c, run, w)
            drawMeters(c, run)
        }
    }

    private fun sprite(c: Canvas, b: Bitmap, x: Float, y: Float, size: Float, degrees: Float, p: Paint) {
        c.save(); c.translate(x, y); if (degrees != 0f) c.rotate(degrees)
        box.set(-size / 2, -size / 2, size / 2, size / 2); c.drawBitmap(b, null, box, p)
        c.restore()
    }

    private fun drawMotes(c: Canvas, scroll: Scroll, half: Float) {
        for (m in motes) {
            val t = time * m.speed
            val up = scroll == Scroll.MOON_GARDEN || scroll == Scroll.LANTERN_MARKET
            val y = (m.y + if (up) 100 * TALL - t * 0.5f else t) % TALL
            val x = (m.x + sin(t + m.phase) * 0.8f) * half / 12f
            fill.color = when (scroll) { Scroll.BLOSSOM_HILL -> 0xCCF7A8C0; Scroll.BAMBOO_RIVER -> 0xB38FC24A; Scroll.LANTERN_MARKET -> 0xB3FFD34A; Scroll.SNOW_PEAKS -> 0xE6FFFFFF; Scroll.MOON_GARDEN -> 0xB3FFF0A0 }.toInt()
            if (scroll.ordinal < 2) { c.save(); c.translate(x, y); c.rotate((t * 60 + m.phase * 50) % 360); box.set(-m.r * 1.7f, -m.r, m.r * 1.7f, m.r); c.drawOval(box, fill); c.restore() } else c.drawCircle(x, y, m.r, fill)
        }
    }

    private fun drawSplashes(c: Canvas) {
        for (s in splashes) if (s.age < 0.7f) {
            val p = juices[s.kind.ordinal]
            val open = 1f - min(1f, s.age * 7f)
            p.alpha = (235 * (1f - s.age / 0.7f)).toInt()
            sprite(c, art.splashes[s.which], s.x, s.y, s.size * (1f - open * open * 0.8f), s.turn, p)
        }
    }

    private fun drawHalf(c: Canvas, h: Half) {
        val b = art.inside(h.kind) ?: return
        val r = h.kind.size / 2
        c.save()
        c.translate(h.x, h.y); c.rotate((h.roll + h.angle) * DEGREES)
        if (h.side > 0) c.clipRect(-r * 1.4f, 0f, r * 1.4f, r * 1.4f) else c.clipRect(-r * 1.4f, -r * 1.4f, r * 1.4f, 0f)
        c.rotate((h.turn - h.angle) * DEGREES)
        box.set(-r, -r, r, r); c.drawBitmap(b, null, box, picture)
        c.restore()
    }

    private fun drawFlyer(c: Canvas, f: Flyer) {
        val b = art.outside(f.kind) ?: return
        if (f.motion == Motion.HANG && f.around == null) { line.color = if (trails.night) Palette.PAPER else Palette.INK; line.strokeWidth = 0.05f; c.drawLine(f.x + (f.homeX - f.x) * 0.6f, -0.2f, f.x, f.y - f.kind.radius * 0.8f, line) }
        val wobble = if (f.kind == Kind.BLOT) 1f + 0.05f * sin(time * 9f + f.phase * 5) else if (f.cool > 0f) 1f + f.cool * 0.5f else 1f
        sprite(c, b, f.x, f.y, f.kind.size * wobble, f.turn * DEGREES, picture)
        for (i in 0 until f.kind.cuts - f.cuts) { // the cuts so far show what's inside
            val a = f.scars[i] + f.turn; val l = f.kind.radius * 0.92f
            line.strokeWidth = 0.24f; line.color = Palette.INK; c.drawLine(f.x - cos(a) * l, f.y - sin(a) * l, f.x + cos(a) * l, f.y + sin(a) * l, line)
            line.strokeWidth = 0.14f; line.color = f.kind.juice; c.drawLine(f.x - cos(a) * l, f.y - sin(a) * l, f.x + cos(a) * l, f.y + sin(a) * l, line)
        }
    }

    private fun drawBig(c: Canvas, run: Run) {
        val b = run.big!!
        val size = b.radius * 2.55f * (1f + 0.03f * sin(time * 6f))
        sprite(c, art.bigBlot, b.x + sin(b.flinch * 40f) * b.flinch * 0.2f, b.y, size, 0f, picture)
        if (b.age < 1.2f) return
        // The line to trace: dots right through it, with one running along to show how.
        val l = b.radius * 1.55f; val dx = cos(b.line); val dy = sin(b.line)
        val lead = (time * 0.9f) % 1f * 2f - 1f
        for (i in -6..6) {
            val k = i / 6f; val near = max(0f, 1f - abs(k - lead) * 4f)
            fill.color = Palette.PAPER; c.drawCircle(b.x + dx * k * l, b.y + dy * k * l, 0.17f + near * 0.08f, fill)
            fill.color = Palette.RED; c.drawCircle(b.x + dx * k * l, b.y + dy * k * l, 0.11f + near * 0.08f, fill)
        }
        for (i in b.strokes.indices) { // how many are left
            fill.color = if (i < b.done) Palette.RED else Palette.PAPER
            c.drawCircle(b.x + (i - (b.strokes.size - 1) / 2f) * 0.42f, b.y - size * 0.5f - 0.25f, 0.14f, fill)
            line.color = Palette.INK; line.strokeWidth = 0.05f; c.drawCircle(b.x + (i - (b.strokes.size - 1) / 2f) * 0.42f, b.y - size * 0.5f - 0.25f, 0.14f, line)
        }
    }

    private fun write(c: Canvas, s: String, x: Float, y: Float, size: Float, colour: Int) {
        edge.textSize = size; edge.strokeWidth = size * 0.2f; words.textSize = size; words.color = colour
        c.drawText(s, x, y, edge); c.drawText(s, x, y, words)
    }

    private fun drawShout(c: Canvas, w: Int) {
        val pop = if (shoutAge < 0.12f) 0.6f + shoutAge / 0.12f * 0.55f else max(1f, 1.15f - (shoutAge - 0.12f) * 1.5f)
        c.save(); c.translate(w / 2f + shoutX * unit, (shoutY - shoutAge * 0.8f) * unit); c.scale(pop, pop)
        write(c, shout, 0f, 0f, unit * if (shoutBig) 1.7f else 1.25f, Palette.RED)
        c.restore()
    }

    private fun drawHint(c: Canvas, run: Run, w: Int) {
        val p = run.picture ?: return
        val t = run.time; val left = run.leadIn - t
        val ease = min(1f, min(t * 5f, left * 5f))
        val hint = p.hint
        c.save(); c.translate(w / 2f, unit * (4.6f - (1f - ease) * 1.5f)); c.scale(unit, unit)
        backing.alpha = (225 * ease).toInt()
        val wide = if (hint == null) 7f else 9f; val tall = if (hint == null) 2.2f else 4.6f
        box.set(-wide / 2, -tall / 2, wide / 2, tall / 2); c.drawBitmap(art.dab, null, box, backing)
        if (hint != null && ease == 1f) {
            art.outside(hint.kind)?.let { sprite(c, it, 0f, -0.55f, 2.3f, 0f, picture) }
            if (hint.kind != Kind.BLOT) { // a stroke across it, over and over
                val k = (t * 1.1f) % 1f; val a = max(0f, k * 1.6f - 0.6f); val b = min(1f, k * 1.6f)
                line.color = Palette.RED; line.strokeWidth = 0.22f; c.drawLine(-2.4f + 4.8f * a, -0.35f - 0.3f * a, -2.4f + 4.8f * b, -0.35f - 0.3f * b, line)
            }
        }
        c.restore()
        if (ease == 1f) {
            words.textSize = unit * 0.72f; words.color = Palette.INK
            if (hint == null) c.drawText(p.title, w / 2f, unit * 4.85f, words) else c.drawText(hint.words, w / 2f, unit * 6.15f, words)
        }
    }

    /** Colour so far with its two seals, and the flourish still to do. Or, in the Long Scroll, the score and slips left. */
    private fun drawMeters(c: Canvas, run: Run) {
        c.save(); c.translate(safeLeft, 0f); c.scale(unit, unit)
        val p = run.picture
        if (p == null) {
            for (i in 0 until 3) { picture.alpha = if (i < run.slipsLeft) 255 else 60; art.outside(Kind.APPLE)?.let { sprite(c, it, 0.75f + i * 0.95f, 0.75f, 1.05f, 0f, picture) } }
            picture.alpha = 255
            c.restore()
            write(c, scoreText, safeLeft + unit * 4.4f, unit * 1.15f, unit * 1.15f, Palette.INK)
            return
        }
        val x0 = 0.45f; val x1 = 4.6f; val y = 0.8f
        line.strokeWidth = 0.52f; line.color = Palette.PAPER; c.drawLine(x0, y, x1, y, line)
        line.strokeWidth = 0.36f; line.color = 0x40151320; c.drawLine(x0, y, x1, y, line)
        if (shownColour > 0.01f) { line.color = Palette.GREEN; c.drawLine(x0, y, x0 + (x1 - x0) * shownColour, y, line) }
        sealMark(c, 0, (x0 + x1) / 2, y, run.colour >= 0.5f)
        sealMark(c, 1, x1, y, run.colour >= 1f)
        // As many fruit as the flourish needs, on one stroke.
        val from = 5.75f; val step = 0.42f; val end = from + step * (p.flourish - 1)
        val won = run.bestFlourish >= p.flourish
        line.color = Palette.PAPER; line.strokeWidth = 0.62f; c.drawLine(from, y, end, y, line)
        for (i in 0 until p.flourish) { fill.color = if (i < run.bestFlourish) Palette.GREEN else 0x59151320; c.drawCircle(from + i * step, y, 0.17f, fill) }
        line.color = Palette.RED; line.strokeWidth = 0.08f; c.drawLine(from - 0.3f, y + 0.12f, end + 0.3f, y - 0.12f, line)
        sealMark(c, 2, end + 0.85f, y, won)
        c.restore()
    }

    private fun sealMark(c: Canvas, i: Int, x: Float, y: Float, on: Boolean) {
        val age = sealAges[i]
        val size = if (on && age < 0.25f) 0.95f + (0.25f - age) * 6f else 0.95f
        sprite(c, if (on) art.sealOn else art.sealOff, x, y, size, -6f + i * 5f, picture)
    }

    private companion object { val SIDES = intArrayOf(-1, 1) }
}
