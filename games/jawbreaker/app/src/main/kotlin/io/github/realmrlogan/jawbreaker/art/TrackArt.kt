package io.github.realmrlogan.jawbreaker.art

import android.graphics.Canvas
import io.github.realmrlogan.jawbreaker.run.Canister
import io.github.realmrlogan.jawbreaker.run.Deck
import io.github.realmrlogan.jawbreaker.run.Gate
import io.github.realmrlogan.jawbreaker.run.Loop
import io.github.realmrlogan.jawbreaker.run.Power
import io.github.realmrlogan.jawbreaker.run.Run
import kotlin.math.atan
import kotlin.math.floor
import kotlin.math.sin

private const val PLANKS = 8

/** Upper roads, loops, springs, canisters, walls of scrap and the shredder. World metres. */
class TrackArt(/** See [Sprite]. */ private val scale: Float = 0f) {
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
        for (at in run.track.loops.indices) { val l = run.track.loops[at]; if (l.x + l.r > left - 1 && l.x - l.r < right + 1) loop(c, l, run.track.groundY(l.x)) }
        for (at in run.track.decks.indices) { val d = run.track.decks[at]; if (d.to > left && d.from < right) if (d.weak) planks(c, d, time) else deck(c, run, d, left, right) }
        for (at in run.track.springs.indices) { val s = run.track.springs[at]; if (s.x > left - 2 && s.x < right + 2) spring(c, s.x, s.y(run.track), time) }
        for (at in run.gates.indices) { val g = run.gates[at]; if (g.x > left - 3 && g.x < right + 3) gate(c, g, run.track.groundY(g.x)) }
        for (i in run.canisterTaken.indices) {
            val k = run.track.canisters[i]
            if (!run.canisterTaken[i] && k.x > left - 1 && k.x < right + 1) canister(c, k, time, run.player.armour < run.player.spec.armour * 0.4f)
        }
    }

    private fun deck(c: Canvas, run: Run, d: Deck, left: Float, right: Float) {
        var x = d.from + 1.2f
        while (x < d.to) { // trestles, down to the ground
            if (x > left - 6 && x < right + 6) {
                val foot = run.track.groundY(x); val top = d.at(x)
                c.drawLine(x, top + 0.3f, x, foot, post)
                if (foot > top + 1.5f) { c.drawLine(x, top + 1.3f, x + 0.9f, top + 0.35f, brace); c.drawLine(x, top + 1.3f, x - 0.9f, top + 0.35f, brace) }
            }
            x += 7f
        }
        // Everything else lies along the road, so a sloping one is only turned.
        val long = d.to - d.from
        c.save(); c.translate(d.from, d.y); c.rotate(atan(d.slope) * 57.2958f)
        c.drawRect(-0.1f, -0.03f, long + 0.1f, 0.5f, soot)
        c.drawRect(0f, 0.04f, long, 0.38f, gun)
        c.drawLine(0f, 0.05f, long, 0.05f, shine)
        x = maxOf(0f, floor((left - d.from) / 1.2f) * 1.2f)
        while (x < minOf(long - 0.5f, right - d.from)) { c.drawRect(x + 0.2f, 0.14f, x + 0.7f, 0.29f, iron); x += 1.2f }
        c.drawRect(-0.1f, 0f, 0.35f, 0.42f, yellow); c.drawRect(long - 0.35f, 0f, long + 0.1f, 0.42f, yellow)
        c.restore()
    }

    /** Boards on two cables. They shake once somebody is on them, and then fall. */
    private fun planks(c: Canvas, d: Deck, time: Float) {
        val fallen = maxOf(0f, d.strain - Deck.HOLDS_S)
        if (fallen > 1.6f) return
        val long = d.to - d.from
        c.save(); c.translate(d.from, d.y + 9f * fallen * fallen + if (d.strain > 0f && fallen == 0f) 0.05f * sin(time * 70) else 0f)
        if (fallen > 0f) c.rotate(fallen * 16f)
        c.drawLine(0f, 0.32f, long, 0.32f, brace)
        for (i in 0 until PLANKS) {
            val x = long * i / PLANKS
            c.drawRect(x + 0.02f, -0.02f, x + long / PLANKS - 0.06f, 0.3f, soot)
            c.drawRect(x + 0.07f, 0.03f, x + long / PLANKS - 0.11f, 0.2f, if (i % 3 == 1) woodDark else wood)
        }
        c.drawRect(-0.06f, -0.3f, 0.1f, 0.4f, rust); c.drawRect(long - 0.1f, -0.3f, long + 0.06f, 0.4f, rust)
        c.restore()
    }
    private val wood = solid(0xFFB07B4B.toInt()); private val woodDark = solid(0xFF8A5A34.toInt())

    private fun loop(c: Canvas, l: Loop, y: Float) {
        for (side in floatArrayOf(-1f, 1f)) { c.drawLine(l.x + side * l.r * 0.75f, y - l.r * 1.5f, l.x + side * (l.r + 1.2f), y, post); c.drawLine(l.x + side * l.r, y - l.r * 0.9f, l.x + side * (l.r + 1.2f), y, brace) }
        c.save(); c.translate(l.x, y - l.r)
        rings.getOrPut(l.r) { Sprite.round(l.r + 0.6f, scale) { ring(it, l.r) } }.draw(c)
        c.restore()
    }
    private val rings = HashMap<Float, Sprite>()

    private fun ring(c: Canvas, r: Float) {
        ringDark.strokeWidth = 0.62f; ringFace.strokeWidth = 0.4f
        c.drawCircle(0f, 0f, r + 0.22f, ringDark); c.drawCircle(0f, 0f, r + 0.22f, ringFace)
        c.drawCircle(0f, 0f, r + 0.04f, shine)
        for (k in 0 until 24) { c.save(); c.rotate(k * 15f); if (k % 2 == 0) c.drawRect(r + 0.1f, -0.3f, r + 0.34f, 0.3f, iron) else c.drawRect(r + 0.06f, -0.34f, r + 0.38f, 0.34f, yellow); c.restore() }
    }
    private val ringDark = line(Metal.SOOT, 0.62f); private val ringFace = line(Metal.GUN_LIGHT, 0.4f)

    /** A repair is bigger than the rest and sends out rings, more of them to a player who is [hurt]. */
    private fun canister(c: Canvas, k: Canister, time: Float, hurt: Boolean) {
        c.save(); c.translate(k.x, k.y + 0.14f * sin(time * 3 + k.x)); c.rotate(6f * sin(time * 2 + k.x))
        if (k.power == Power.FIX) {
            for (i in 0 until if (hurt) 3 else 1) { val t = (time * 0.8f + i / 3f) % 1f; mending.alpha = (220 * (1 - t)).toInt(); c.drawCircle(0f, 0f, 1.2f + 1.3f * t, mending) }
            c.scale(1.25f, 1.25f)
        }
        canisters[k.power.ordinal].draw(c)
        c.restore()
    }

    private val mending = line(Metal.GREEN, 0.14f)

    /** A gas bottle with a sign on it, in a colour of its own. */
    private val canisters = Power.entries.map { power ->
        val color = Glyphs.colorOf(power); val body = Plate(floatArrayOf(-0.78f, -0.72f, 0.78f, -0.72f, 0.78f, 0.74f, -0.78f, 0.74f), color, mix(color, Metal.SOOT, 0.45f), 0.12f, 1f)
        Sprite.round(1.35f, scale) { c ->
            c.drawCircle(0f, 0f, 1.3f, solid(fade(color, 0.22f)))
            c.drawRoundRect(-0.36f, -1.08f, 0.36f, -0.6f, 0.12f, 0.12f, soot); c.drawRoundRect(-0.26f, -0.99f, 0.26f, -0.66f, 0.08f, 0.08f, steel)
            body.draw(c)
            c.drawCircle(0f, 0.02f, 0.6f, soot)
            Glyphs.of(power).draw(c, 0f, 0.02f, 0.86f, color)
        }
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
