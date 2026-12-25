package io.github.realmrlogan.jawbreaker.art

import android.graphics.Canvas
import io.github.realmrlogan.jawbreaker.run.Deck
import io.github.realmrlogan.jawbreaker.run.Gate
import io.github.realmrlogan.jawbreaker.run.Run
import kotlin.math.floor
import kotlin.math.sin

/** Upper roads, springs, walls of scrap and the shredder. World metres. */
class TrackArt(/** See [Sprite]. */ scale: Float = 0f) {
    private val soot = solid(Metal.SOOT); private val steel = solid(Metal.STEEL); private val iron = solid(Metal.IRON); private val gun = solid(Metal.GUN); private val rust = solid(Metal.RUST)
    private val hot = solid(Metal.HOT); private val yellow = solid(Metal.YELLOW)
    private val shine = line(fade(Metal.STEEL_LIGHT, 0.7f), 0.05f)
    private val brace = line(Metal.GUN, 0.1f); private val post = line(Metal.IRON, 0.22f)
    private val coilDark = line(Metal.SOOT, 0.24f); private val coil = line(Metal.STEEL_LIGHT, 0.13f)
    private val chevron = polygon(-0.3f, 0.1f, 0f, -0.25f, 0.3f, 0.1f, 0.3f, 0.3f, 0f, -0.05f, -0.3f, 0.3f)
    private val pad = Plate(floatArrayOf(-1.2f, -0.16f, 1.2f, -0.16f, 1.05f, 0.08f, -1.05f, 0.08f), Metal.YELLOW, Metal.YELLOW_DARK, 0.07f, 0.4f)
    private val chunk = Plate(floatArrayOf(-0.62f, -0.42f, 0.55f, -0.5f, 0.7f, 0.3f, -0.1f, 0.48f, -0.7f, 0.34f), Metal.GUN_LIGHT, Metal.IRON, 0.07f, 0.35f)
    private val slab = Plate(floatArrayOf(-0.8f, -0.24f, 0.8f, -0.3f, 0.74f, 0.26f, -0.8f, 0.3f), Metal.RUST, Metal.RUST_DARK, 0.07f, 0.35f)
    private val scrap = cog(0.5f, 8, 0.14f)
    private val hull = Plate(floatArrayOf(-9f, -7.4f, -0.6f, -7.4f, -0.2f, -6.4f, -0.2f, 0.3f, -9f, 0.3f), 0xFF8E3A2A.toInt(), 0xFF2B1210.toInt(), 0.12f, 0.7f)
    private val roller = cog(1.55f, 11, 0.42f)
    private val glare = Glare()

    private val heap = Sprite(-1.3f, -4.4f, 1.3f, 0.3f, scale) { c ->
        for (i in 0 until 4) {
            c.save(); c.translate(if (i % 2 == 0) -0.15f else 0.2f, -0.45f - i * 0.82f); c.rotate(i * 11f - 14f)
            (if (i % 2 == 0) slab else chunk).draw(c)
            c.restore()
        }
        c.save(); c.translate(0.1f, -3.55f); c.rotate(20f); c.drawPath(scrap, soot); c.scale(0.8f, 0.8f); c.drawPath(scrap, rust); c.drawCircle(0f, 0f, 0.2f, soot); c.restore()
        c.save(); c.translate(-0.5f, -1.75f); c.rotate(-25f); c.scale(0.85f, 0.85f); c.drawPath(scrap, soot); c.scale(0.8f, 0.8f); c.drawPath(scrap, steel); c.drawCircle(0f, 0f, 0.2f, soot); c.restore()
    }
    private val roll = Sprite.round(1.75f, scale) { c ->
        c.drawCircle(0f, 0f, 1.7f, soot); c.drawPath(roller, steel); c.drawCircle(0f, 0f, 0.7f, gun); c.drawCircle(0f, 0f, 0.26f, soot)
        for (i in 0 until 3) { c.rotate(120f); c.drawCircle(0.48f, 0f, 0.1f, steel) }
    }
    private val wall = Sprite(-9.2f, -7.6f, 0f, 0.5f, scale) { hull.draw(it) }
    private val launchPad = Sprite(-1.3f, -0.25f, 1.3f, 0.2f, scale) { pad.draw(it) }

    fun behind(c: Canvas, run: Run, left: Float, right: Float, time: Float) {
        for (d in run.track.decks) if (d.to > left && d.from < right) deck(c, run, d, left, right)
        for (x in run.track.springs) if (x > left - 2 && x < right + 2) spring(c, x, run.track.groundY(x), time)
        for (g in run.gates) if (g.x > left - 3 && g.x < right + 3) gate(c, g, run.track.groundY(g.x))
    }

    private fun deck(c: Canvas, run: Run, d: Deck, left: Float, right: Float) {
        var x = d.from + 1.2f
        while (x < d.to) { // trestles, down to the ground
            if (x > left - 6 && x < right + 6) {
                val foot = run.track.groundY(x)
                c.drawLine(x, d.y + 0.3f, x, foot, post)
                c.drawLine(x, d.y + 1.3f, x + 0.9f, d.y + 0.35f, brace); c.drawLine(x, d.y + 1.3f, x - 0.9f, d.y + 0.35f, brace)
            }
            x += 7f
        }
        c.drawRect(d.from - 0.1f, d.y - 0.03f, d.to + 0.1f, d.y + 0.5f, soot)
        c.drawRect(d.from, d.y + 0.04f, d.to, d.y + 0.38f, gun)
        c.drawLine(d.from, d.y + 0.05f, d.to, d.y + 0.05f, shine)
        x = maxOf(d.from, floor((left - d.from) / 1.2f) * 1.2f + d.from)
        while (x < minOf(d.to - 0.5f, right)) { c.drawRect(x + 0.2f, d.y + 0.14f, x + 0.7f, d.y + 0.29f, iron); x += 1.2f }
        c.drawRect(d.from - 0.1f, d.y, d.from + 0.35f, d.y + 0.42f, yellow); c.drawRect(d.to - 0.35f, d.y, d.to + 0.1f, d.y + 0.42f, yellow)
    }

    private fun spring(c: Canvas, x: Float, y: Float, time: Float) {
        c.save(); c.translate(x, y)
        c.drawRect(-1.1f, -0.05f, 1.1f, 0.2f, soot)
        for (p in 0..1) for (k in -1..1) for (i in 0 until 2) c.drawLine(k * 0.65f - 0.22f + 0.44f * (i % 2), -0.02f - i * 0.16f, k * 0.65f + 0.22f - 0.44f * (i % 2), -0.18f - i * 0.16f, if (p == 0) coilDark else coil)
        c.translate(0f, -0.4f); launchPad.draw(c)
        for (k in 0 until 3) { // arrows that climb out of the pad
            val t = (time * 0.9f + k / 3f) % 1f
            c.save(); c.translate(0f, -0.5f - 2.2f * t); c.scale(1.5f, 1.5f); yellow.alpha = (230 * (1 - t)).toInt(); c.drawPath(chevron, yellow); c.restore()
        }
        yellow.alpha = 255
        c.restore()
    }

    private fun gate(c: Canvas, g: Gate, y: Float) {
        val lean = if (g.armour < 40f) 5f else 0f
        c.save(); c.translate(g.x, y); c.rotate(lean)
        heap.draw(c)
        c.restore()
    }

    /** A wall on wheels with two toothed rollers that turn into each other. */
    fun shredder(c: Canvas, x: Float, y: Float, time: Float) {
        c.save(); c.translate(x, y + sin(time * 40) * 0.03f)
        wall.draw(c)
        for (k in 0 until 6) c.drawRect(-8.6f + k * 1.5f, -6.9f, -7.8f + k * 1.5f, -6.6f, if ((time * 4 + k).toInt() % 2 == 0) hot else iron)
        glare.draw(c, -1.9f, -5.7f)
        for (k in 0..1) {
            c.save(); c.translate(-0.55f, -3.6f + k * 2.5f); c.rotate(time * 260 * if (k == 0) 1 else -1)
            roll.draw(c)
            c.restore()
        }
        c.restore()
    }
}
