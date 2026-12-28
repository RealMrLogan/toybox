package io.github.realmrlogan.fibbercake.scene

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import io.github.realmrlogan.fibbercake.Palette
import io.github.realmrlogan.fibbercake.play.Hunt
import io.github.realmrlogan.fibbercake.play.Line
import io.github.realmrlogan.fibbercake.play.Tell
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/** Draws Spot the Fibber: things in rows, a tell on one of them, and what happens to the ones that are cut. */
class HuntScene(private val dp: Float, private val play: (String) -> Unit) {
    val bits = Bits(dp)
    private var clock = 0f; private var arrive = 0f; private var hit = -1; private var hitT = 9f; private var found = -1f
    private var left: Slab? = null; private var right: Slab? = null
    private val pic = Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG); private val box = RectF(); private val ink = Paint(Paint.ANTI_ALIAS_FLAG)
    private val spots = FloatArray(32)
    val round get() = shownRound
    private var shownRound = 0

    fun reset() { bits.clear(); arrive = 0f; hit = -1; hitT = 9f; found = -1f; shownRound = 0; clock = 0f }
    /** Seconds since this round's fibber was cut, or below 0. */
    val sinceFound get() = found
    fun nextRound(h: Hunt) { arrive = 0f; hit = -1; hitT = 9f; found = -1f; shownRound = h.round; play("whoosh") }

    fun ready(art: HuntArt) {
        val o = art.outline; val (a, b) = o.split(Line(o.cx + 40, 0f, o.cx - 40, 1000f)); val halves = listOfNotNull(a.maxByOrNull { it.area }, b.maxByOrNull { it.area }).sortedBy { it.cx }.map { Slab(it, art.cake) }; left = halves.first(); right = halves.last()
        bits.colours(art.filling)
    }

    fun tapped(art: HuntArt, i: Int, cake: Boolean) { hit = i; hitT = 0f; val p = art.place(shownRound, i); if (cake) { found = 0f; bits.crumb(p[0], p[1], 26, 260f); play("cut") } else play("clunk") }

    fun step(dt: Float) { clock += dt; arrive += dt; hitT += dt; val was = found; if (found >= 0) found += dt; if (was in 0f..0.35f && found > .35f) play("happy"); bits.step(dt) }

    fun draw(c: Canvas, h: Hunt, art: HuntArt) {
        c.drawBitmap(art.back, 0f, 0f, null)
        val size = art.size[shownRound]; val k = size / (1000f + HIGH * 1.4f)
        for (i in 0 until h.things) {
            val p = art.place(shownRound, i); val x = p[0]; var y = p[1]; val t = ((arrive - i * .05f) / .3f).coerceIn(0f, 1f); y -= (1 - t) * (1 - t) * art.h * .7f
            val land = if (t >= 1f) exp(-(arrive - i * .05f - .3f) * 9) * sin((arrive - i * .05f - .3f) * 30) * .05f else 0f
            val fibs = i == h.fibber; val isHit = i == hit
            if (fibs && found >= 0) {
                val gap = (1 - exp(-found * 9)) * 90; val lean = Math.sin(found.toDouble() * 3).toFloat() * 1.5f
                for (s in 0..1) { val slab = (if (s == 0) left else right) ?: continue; slab.pose(if (s == 0) -lean else lean); slab.draw(c, x + (slab.shape.cx - 500 + if (s == 0) -gap else gap) * k * .95f, y + (slab.shape.cy - 500) * k * .95f, k * .95f) }
                continue
            }
            c.save(); c.translate(x, y + size * .42f); c.scale(1 - land, 1 + land)
            if (fibs) when (h.tell) {
                Tell.WOBBLE -> { val w = (clock % 2.2f).let { if (it < .9f) sin(it * 26) * .075f * (1 - it / .9f) else 0f }; c.skew(w, 0f); c.scale(1 + abs(w) * .4f, 1 - abs(w) * .4f) }
                Tell.BACKWARDS -> c.scale(-1f, 1f)
                else -> Unit
            }
            if (isHit && !fibs && hitT < .4f) c.rotate(sin(hitT * 60) * 5 * (1 - hitT / .4f))
            pic.alpha = if (h.tapped shr i and 1 == 1) 120 else 255; box.set(-size / 2, -size * .92f, size / 2, size * .08f); c.drawBitmap(if (fibs && h.tell == Tell.PALE) art.pale else art.thing, null, box, pic); pic.alpha = 255
            if (fibs && t >= 1f) {
                if (h.tell == Tell.CRUMBS) { for (q in 0 until 9) { spots[q * 2] = (q - 4) * size * .062f + (q * 37 % 11 - 5) * size * .006f; spots[q * 2 + 1] = size * (.045f + (q * 53 % 9) * .008f) }; for (tone in 0..1) { ink.strokeCap = Paint.Cap.ROUND; ink.strokeWidth = size * (.020f - tone * .006f); ink.color = art.filling[tone * 2 % art.filling.size]; c.drawPoints(spots, tone * 8, 10, ink) } }
                if (h.tell == Tell.DRIP) { val d = (clock % 3f) / 3f; ink.color = Palette.CREAM; ink.strokeWidth = size * .032f; ink.strokeCap = Paint.Cap.ROUND; val at = -size * .5f + art.outline.cy * k * 0f; c.drawLine(0f, at, 0f, at + size * .09f + size * .20f * d, ink); c.drawCircle(0f, at + size * .09f + size * .20f * d, size * .026f, ink) }
            }
            c.restore()
        }
        bits.draw(c, null)
    }

    /** Which thing is at this point, or -1. */
    fun at(h: Hunt, art: HuntArt, x: Float, y: Float): Int { val s = art.size[shownRound]; for (i in 0 until h.things) { val p = art.place(shownRound, i); if (abs(x - p[0]) < s / 2 && abs(y - p[1]) < s / 2) return i }; return -1 }
    val settled get() = arrive > .7f
}

/** The first screen's cakes: each is cut a few times, lies open for a while, and makes way for the next. */
class TitleShow(private val dp: Float) {
    private var i = 0; private var t = 0f; private var cut = 0
    private val scene = Scene(dp) {}
    private var made = false
    fun reset() { i = 0; t = 0f; cut = 0; made = false; scene.reset() }

    fun step(dt: Float, art: TitleArt) {
        t += dt; val s = art.shows[i]
        if (!made) { made = true; scene.bits.colours(art.crumbs[i]) }
        s.step(dt); scene.tick(dt, s, art.layout)
        if (cut < s.level.cuts.size && t > 1.5f + cut * 1.1f) { s.aiming = true; s.cut(s.level.cuts[cut].line); s.eachEvent { scene.slicing(it) }; cut++ }
        if (t > 1.5f + s.level.cuts.size * 1.1f + 3.2f) { t = 0f; cut = 0; made = false; i = (i + 1) % art.shows.size; art.shows[i].again() }
    }

    fun draw(c: Canvas, art: TitleArt) {
        c.drawBitmap(art.back, 0f, 0f, null)
        val s = art.shows[i]; val total = 1.5f + s.level.cuts.size * 1.1f + 3.2f; val size = min(1f, max(.01f, if (t < .3f) t / .3f * 1.06f else min(1.06f - (t - .3f) * .4f, (total - t) / .2f)).coerceAtLeast(.01f)).let { if (t in .3f..total - .2f) 1f else it }
        c.save(); c.scale(size, size, art.layout.x, art.layout.y); scene.cakeOnly(c, s, art.layout, art.cakes[i], art.parts); c.restore()
        scene.bits.draw(c, null)
    }
}
