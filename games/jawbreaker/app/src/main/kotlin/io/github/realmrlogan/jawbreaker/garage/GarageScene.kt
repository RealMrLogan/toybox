package io.github.realmrlogan.jawbreaker.garage

import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.RectF
import android.graphics.Shader
import io.github.realmrlogan.jawbreaker.art.BoltIcon
import io.github.realmrlogan.jawbreaker.art.MachineArt
import io.github.realmrlogan.jawbreaker.art.Metal
import io.github.realmrlogan.jawbreaker.art.Panel
import io.github.realmrlogan.jawbreaker.art.cog
import io.github.realmrlogan.jawbreaker.art.fade
import io.github.realmrlogan.jawbreaker.art.label
import io.github.realmrlogan.jawbreaker.art.line
import io.github.realmrlogan.jawbreaker.art.shaded
import io.github.realmrlogan.jawbreaker.art.solid
import io.github.realmrlogan.jawbreaker.art.starShape
import io.github.realmrlogan.jawbreaker.art.text
import kotlin.math.sin

/** Paints the workshop: the machine on its lift, four upgrades and the way out to the track. */
class GarageScene(
    private val garage: Garage,
    private val career: Career,
    private val w: Int,
    private val h: Int,
    private val soundOn: () -> Boolean = { true },
) {
    private val u = minOf(h / 380f, w / 720f)
    private var art = machine()
    private fun machine() = MachineArt(career.ride.kind, garage.playerSpec(career.ride.kind), garage.levels())
    private var time = 0f
    private var chomp = 0f

    private val split = w * 0.45f
    private val cards = Part.entries.associateWith { p ->
        val i = p.ordinal
        val top = 74 * u + i * ((h - 74 * u - 20 * u) / 4)
        RectF(split, top, w - 24 * u, top + (h - 94 * u) / 4 - 13 * u)
    }
    private val buys = cards.mapValues { (_, r) -> RectF(r.right - 100 * u, r.top + 8 * u, r.right - 8 * u, r.bottom - 8 * u) }
    private val drive = RectF(24 * u, h - 78 * u, split - 126 * u, h - 22 * u)
    private val swap = RectF(split - 112 * u, h - 78 * u, split - 28 * u, h - 22 * u)
    private val sound = RectF(split, 18 * u, split + 118 * u, 56 * u)
    private val exit = RectF(split + 128 * u, 18 * u, split + 212 * u, 56 * u)

    private val wall = shaded().apply { shader = LinearGradient(0f, 0f, 0f, h.toFloat(), 0xFF3A4048.toInt(), 0xFF1A1D21.toInt(), Shader.TileMode.CLAMP) }
    private val seam = line(fade(Metal.SOOT, 0.7f), 2 * u)
    private val rivet = solid(fade(Metal.STEEL, 0.55f))
    private val bigCog = cog(1f, 14, 0.16f)
    private val cogPaint = solid(fade(Metal.SOOT, 0.45f)); private val cogHole = solid(0xFF2A2F35.toInt())
    private val lift = Panel(Metal.STEEL, Metal.GUN)
    private val post = solid(Metal.SOOT); private val postFace = solid(Metal.GUN_LIGHT)
    private val card = Panel(Metal.GUN, Metal.IRON)
    private val yellow = Panel(Metal.YELLOW, Metal.YELLOW_DARK)
    private val dull = Panel(Metal.GUN, Metal.GUN)
    private val steel = Panel(Metal.STEEL_LIGHT, Metal.STEEL)
    private val star = starShape(); private val starPaint = solid(Metal.YELLOW); private val starEdge = line(Metal.SOOT, 0.3f)
    private val dark = Panel(Metal.IRON, Metal.SOOT)
    private val lampOn = solid(Metal.GLOW); private val lampOff = solid(Metal.SOOT)
    private val title = text(Metal.YELLOW); private val white = text(Metal.STEEL_LIGHT)
    private val name = text(Metal.STEEL_LIGHT, android.graphics.Paint.Align.LEFT)
    private val hint = text(0xFFB9C2CA.toInt(), android.graphics.Paint.Align.LEFT)
    private val perk = text(0xFFB9C2CA.toInt())
    private val ink = text(Metal.SOOT)
    private val bolt = BoltIcon()
    private val lamp = solid(fade(Metal.GLOW, 0.1f))
    private val r = RectF()

    fun partAt(x: Float, y: Float) = cards.entries.firstOrNull { it.value.contains(x, y) }?.key
    fun swapAt(x: Float, y: Float) = swap.contains(x, y)
    fun soundAt(x: Float, y: Float) = topButton(sound, x, y)
    fun exitAt(x: Float, y: Float) = topButton(exit, x, y)
    /** The top row is thin on a phone, so a finger may land a little above or below it. */
    private fun topButton(at: RectF, x: Float, y: Float) = x in at.left..at.right && y < at.bottom + 10 * u
    fun driveAt(x: Float, y: Float) = drive.contains(x, y)

    /** Refreshes the machine after a purchase or a swap, with a snap of the jaw to celebrate. */
    fun changed() { art = machine(); chomp = 1f }

    fun draw(c: Canvas, dt: Float) {
        time += dt
        chomp = maxOf(0f, chomp - dt * 1.6f)
        c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), wall)
        val panel = 118 * u
        var x = panel
        while (x < w) {
            c.drawLine(x, 0f, x, h.toFloat(), seam)
            var y = 16 * u
            while (y < h) { c.drawCircle(x - 7 * u, y, 2 * u, rivet); c.drawCircle(x + 7 * u, y, 2 * u, rivet); y += 40 * u }
            x += panel
        }
        wallCog(c, split * 0.78f, h * 0.3f, 62 * u, time * 14)
        wallCog(c, split * 0.78f - 88 * u, h * 0.3f + 34 * u, 36 * u, -time * 24 + 9)

        c.label("Jawbreaker", split * 0.5f, 40 * u, 44 * u, title)
        c.label(career.ride.title, split * 0.5f, 78 * u, 22 * u, white)
        c.label(career.ride.perk, split * 0.5f, 99 * u, 15 * u, perk)

        // The machine on its lift, idling, under a work lamp.
        val s = minOf(split / 5.4f, h / 6.4f); val floor = h - 118 * u
        c.drawCircle(split * 0.48f, floor - s, s * 2.3f, lamp)
        for (dx in floatArrayOf(-1.5f, 1.3f)) {
            c.drawRect(split * 0.48f + dx * s - 9 * u, floor, split * 0.48f + dx * s + 9 * u, h.toFloat(), post)
            c.drawRect(split * 0.48f + dx * s - 5 * u, floor, split * 0.48f + dx * s, h.toFloat(), postFace)
        }
        r.set(split * 0.48f - 2.2f * s, floor, split * 0.48f + 2.2f * s, floor + 13 * u)
        lift.draw(c, r, u, bolts = false)
        c.save()
        val fit = minOf(1f, 4.3f / art.length) // the longest machine still fits the lift
        c.translate(split * 0.47f, floor - 1.05f * s * fit); c.scale(s * fit, s * fit)
        val yawn = maxOf(0f, sin(time * 1.3f)) * 0.6f + 0.15f
        art.draw(c, if (chomp > 0f) kotlin.math.abs(sin(chomp * 9)) else yawn, 0f, 0f, 0f, 1f, 0f, time, false, false)
        c.restore()

        yellow.draw(c, drive, u)
        c.label("Drive", drive.centerX(), drive.centerY(), 32 * u, ink)

        // Swap to the next machine, and see how many stars the one after needs.
        val next = career.nextRide
        val paint = if (career.canSwap) ink else white
        (if (career.canSwap) steel else dull).draw(c, swap, u, bolts = false)
        c.label(if (career.canSwap) "Swap" else next!!.title, swap.centerX(), if (next == null) swap.centerY() else swap.top + 18 * u, (if (next == null) 22 else 18) * u, paint)
        if (next != null) {
            c.save(); c.translate(swap.left + 18 * u, swap.top + 39 * u); c.scale(9 * u, 9 * u); c.drawPath(star, starEdge); c.drawPath(star, starPaint); c.restore()
            c.label("${career.totalStars}/${next.stars}", swap.centerX() + 12 * u, swap.top + 39 * u, 17 * u, paint)
        }
        dark.draw(c, sound, u, bolts = false)
        c.label(if (soundOn()) "Sound on" else "Sound off", sound.centerX(), sound.centerY(), 19 * u, white)
        dark.draw(c, exit, u, bolts = false)
        c.label("Exit", exit.centerX(), exit.centerY(), 19 * u, white)

        r.set(w - 24 * u - 130 * u, 18 * u, w - 24 * u, 56 * u)
        dark.draw(c, r, u, bolts = false)
        bolt.draw(c, r.left + 23 * u, r.centerY(), 13 * u)
        c.label("${garage.bolts}", r.left + 80 * u, r.centerY(), 25 * u, white)

        for (p in Part.entries) part(c, p)
    }

    private fun wallCog(c: Canvas, x: Float, y: Float, size: Float, deg: Float) {
        c.save(); c.translate(x, y); c.scale(size, size); c.rotate(deg)
        c.drawPath(bigCog, cogPaint); c.drawCircle(0f, 0f, 0.4f, cogHole)
        c.restore()
    }

    private fun part(c: Canvas, p: Part) {
        val at = cards.getValue(p); val buy = buys.getValue(p); val level = garage.level(p)
        card.draw(c, at, u)
        c.label(p.title, at.left + 24 * u, at.top + at.height() * 0.32f, 23 * u, name)
        c.label(p.hint, at.left + 24 * u, at.top + at.height() * 0.7f, 15 * u, hint)
        for (i in 0 until Garage.MAX_LEVEL) { // a lamp for each level fitted
            val x = buy.left - 16 * u - (Garage.MAX_LEVEL - 1 - i) * 12.5f * u
            c.drawCircle(x, at.top + at.height() * 0.32f, 5.5f * u, lampOff)
            if (i < level) c.drawCircle(x, at.top + at.height() * 0.32f, 4 * u, lampOn)
        }
        val price = garage.price(p)
        val can = garage.canBuy(p)
        (if (can) yellow else dull).draw(c, buy, u, bolts = false)
        if (price == null) c.label("Max", buy.centerX(), buy.centerY(), 20 * u, white) else {
            bolt.draw(c, buy.left + 24 * u, buy.centerY(), 10 * u)
            c.label("$price", buy.left + 60 * u, buy.centerY(), 22 * u, if (can) ink else white)
        }
    }
}
