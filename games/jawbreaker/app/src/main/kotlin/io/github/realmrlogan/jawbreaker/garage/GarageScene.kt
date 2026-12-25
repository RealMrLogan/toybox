package io.github.realmrlogan.jawbreaker.garage

import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.RectF
import android.graphics.Shader
import io.github.realmrlogan.jawbreaker.art.BoltIcon
import io.github.realmrlogan.jawbreaker.art.GearIcon
import io.github.realmrlogan.jawbreaker.art.Glyph
import io.github.realmrlogan.jawbreaker.art.Glyphs
import io.github.realmrlogan.jawbreaker.art.MachineArt
import io.github.realmrlogan.jawbreaker.art.Metal
import io.github.realmrlogan.jawbreaker.art.Panel
import io.github.realmrlogan.jawbreaker.art.cog
import io.github.realmrlogan.jawbreaker.art.fade
import io.github.realmrlogan.jawbreaker.art.label
import io.github.realmrlogan.jawbreaker.art.line
import io.github.realmrlogan.jawbreaker.art.shaded
import io.github.realmrlogan.jawbreaker.art.solid
import io.github.realmrlogan.jawbreaker.art.text
import kotlin.math.sin

/** Paints the workshop: the machine on its lift, its upgrades and the way out to the track. */
class GarageScene(
    private val garage: Garage,
    private val career: Career,
    private val w: Int,
    private val h: Int,
    private val soundOn: () -> Boolean = { true },
) {
    private val u = minOf(h / 380f, w / 720f)
    private var art = machine()
    private fun machine() = MachineArt(career.ride.kind, garage.playerSpec(career.ride.kind), garage.levels(), career.coat)
    private var time = 0f
    private var chomp = 0f

    private val split = w * 0.45f
    private val rows = (Part.entries.size + 1) / 2
    private val cards = Part.entries.associateWith { p ->
        val wide = (w - split - 24 * u - 10 * u) / 2; val tall = (h - 88 * u) / rows
        val left = split + p.ordinal / rows * (wide + 10 * u); val top = 70 * u + p.ordinal % rows * tall
        RectF(left, top, left + wide, top + tall - 12 * u)
    }
    private val buys = cards.mapValues { (_, r) -> RectF(r.right - 60 * u, r.top + 7 * u, r.right - 7 * u, r.bottom - 7 * u) }
    private val board = RectF(12 * u, 108 * u, 68 * u, 166 * u)
    private val jobsPlate = RectF(w / 2f - 210 * u, h / 2f - 132 * u, w / 2f + 210 * u, h / 2f + 132 * u)
    private val jobRow = RectF()
    private val shade = solid(fade(Metal.SOOT, 0.7f)); private val well = solid(Metal.SOOT); private val done = solid(Metal.GREEN)
    private val drive = RectF(24 * u, h - 78 * u, split - 192 * u, h - 22 * u)
    private val gadget = RectF(split - 184 * u, h - 78 * u, split - 132 * u, h - 22 * u)
    private val paint = RectF(split - 124 * u, h - 78 * u, split - 72 * u, h - 22 * u)
    private val swap = RectF(split - 64 * u, h - 78 * u, split - 12 * u, h - 22 * u)
    private val exit = RectF(split, 12 * u, split + 92 * u, 56 * u)
    private val sound = RectF(split + 102 * u, 12 * u, split + 152 * u, 56 * u)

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
    private val steelDark = Panel(Metal.GUN_LIGHT, Metal.GUN)
    private val dark = Panel(Metal.IRON, Metal.SOOT)
    private val lampOn = solid(Metal.GLOW); private val lampOff = solid(Metal.SOOT)
    private val title = text(Metal.YELLOW); private val white = text(Metal.STEEL_LIGHT)
    private val name = text(Metal.STEEL_LIGHT, android.graphics.Paint.Align.LEFT)
    private val hint = text(0xFFB9C2CA.toInt(), android.graphics.Paint.Align.LEFT)
    private val perk = text(0xFFB9C2CA.toInt())
    private val ink = text(Metal.SOOT)
    private val bolt = BoltIcon(); private val gear = GearIcon()
    private val lamp = solid(fade(Metal.GLOW, 0.1f))
    private val r = RectF()

    fun partAt(x: Float, y: Float) = cards.entries.firstOrNull { (_, r) -> x in r.left..r.right && y in r.top - 5 * u..r.bottom + 5 * u }?.key
    fun boardAt(x: Float, y: Float) = board.contains(x, y)
    /** The jobs are up, and the next touch takes them down. */
    var showsJobs = false
    fun swapAt(x: Float, y: Float) = bottomButton(swap, x, y)
    fun paintAt(x: Float, y: Float) = bottomButton(paint, x, y)
    fun gadgetAt(x: Float, y: Float) = bottomButton(gadget, x, y)
    fun driveAt(x: Float, y: Float) = bottomButton(drive, x, y)
    fun soundAt(x: Float, y: Float) = topButton(sound, x, y)
    fun exitAt(x: Float, y: Float) = topButton(exit, x, y)
    // These rows are thin on a phone, so a finger may land a little beside them.
    private fun topButton(at: RectF, x: Float, y: Float) = x in at.left - 4 * u..at.right + 4 * u && y < at.bottom + 8 * u
    private fun bottomButton(at: RectF, x: Float, y: Float) = x in at.left - 3 * u..at.right + 3 * u && y > at.top - 6 * u

    /** Refreshes the machine after a purchase or a swap, with a snap of the jaw to celebrate. */
    fun changed() { art = machine(); chomp = 1f }

    /** Shows [message] for a while, for a button that can't do anything yet. */
    fun say(message: String) { note = message; noteLeft = 3f }
    private var note = ""; private var noteLeft = 0f

    fun draw(c: Canvas, dt: Float) {
        time += dt
        chomp = maxOf(0f, chomp - dt * 1.6f)
        noteLeft = maxOf(0f, noteLeft - dt)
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
        val s = minOf(split / 5.6f, h / 6.8f); val floor = h - 118 * u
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
        val coat = career.coat
        square(c, gadget, Glyphs.of(career.gadget), career.gadget.title, career.gadgets.size > 1, Metal.STEEL_LIGHT)
        square(c, paint, Glyphs.DROP, "Paint", career.coats.size > 1, coat.light)
        square(c, swap, Glyphs.SWAP, "Swap", career.canSwap, Metal.STEEL_LIGHT)

        if (noteLeft > 0f) {
            white.textSize = 15 * u
            val half = white.measureText(note) / 2 + 14 * u; val y = h - 100 * u
            r.set(split * 0.5f - half, y - 15 * u, split * 0.5f + half, y + 15 * u)
            dark.draw(c, r, u, bolts = false)
            c.label(note, r.centerX(), r.centerY(), 15 * u, white)
        }

        dark.draw(c, exit, u, bolts = false)
        Glyphs.EXIT.draw(c, exit.left + 21 * u, exit.centerY(), 22 * u, Metal.STEEL_LIGHT)
        c.label("Exit", exit.left + 59 * u, exit.centerY(), 20 * u, white)
        dark.draw(c, sound, u, bolts = false)
        (if (soundOn()) Glyphs.SOUND else Glyphs.SILENT).draw(c, sound.centerX(), sound.centerY(), 26 * u, Metal.STEEL_LIGHT)

        r.set(w - 24 * u - 104 * u, 18 * u, w - 24 * u, 52 * u)
        dark.draw(c, r, u, bolts = false)
        bolt.draw(c, r.left + 20 * u, r.centerY(), 11 * u)
        c.label(if (garage.bolts < 100_000) "${garage.bolts}" else "${garage.bolts / 1000}k", r.left + 66 * u, r.centerY(), 20 * u, white)
        r.set(w - 24 * u - 192 * u, 18 * u, w - 24 * u - 112 * u, 52 * u)
        dark.draw(c, r, u, bolts = false)
        gear.draw(c, r.left + 20 * u, r.centerY(), 12 * u, time * 20)
        c.label("${career.totalGears}", r.left + 54 * u, r.centerY(), 21 * u, white)

        for (p in Part.entries) part(c, p)
        steelDark.draw(c, board, u, bolts = false)
        Glyphs.JOBS.draw(c, board.centerX(), board.top + 23 * u, 30 * u, Metal.GLOW)
        c.label("Jobs", board.centerX(), board.bottom - 12 * u, 14 * u, white)
        if (showsJobs) jobs(c)
    }

    private fun jobs(c: Canvas) {
        c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), shade)
        dark.draw(c, jobsPlate, u)
        c.label("Jobs", w / 2f, jobsPlate.top + 30 * u, 34 * u, title)
        for (i in 0 until Jobs.PLACES) {
            val job = career.jobs.at(i); val got = career.jobs.done(i)
            jobRow.set(jobsPlate.left + 18 * u, jobsPlate.top + (56 + i * 58) * u, jobsPlate.right - 18 * u, jobsPlate.top + (106 + i * 58) * u)
            card.draw(c, jobRow, u, bolts = false)
            c.label(job.text, jobRow.left + 14 * u, jobRow.top + 17 * u, 17 * u, name)
            val bar = 210 * u; val y = jobRow.bottom - 14 * u
            c.drawRoundRect(jobRow.left + 14 * u, y - 5 * u, jobRow.left + 14 * u + bar, y + 5 * u, 5 * u, 5 * u, well)
            if (got > 0) c.drawRoundRect(jobRow.left + 16 * u, y - 3 * u, jobRow.left + 16 * u + (bar - 4 * u) * got / job.target, y + 3 * u, 3 * u, 3 * u, done)
            c.label("$got of ${job.target}", jobRow.left + 24 * u + bar, y, 14 * u, hint)
            bolt.draw(c, jobRow.right - 66 * u, jobRow.centerY(), 10 * u)
            c.label("${job.reward}", jobRow.right - 32 * u, jobRow.centerY(), 20 * u, title)
        }
        c.label("Every track counts. Touch to close", w / 2f, jobsPlate.bottom - 17 * u, 15 * u, white)
    }

    private fun wallCog(c: Canvas, x: Float, y: Float, size: Float, deg: Float) {
        c.save(); c.translate(x, y); c.scale(size, size); c.rotate(deg)
        c.drawPath(bigCog, cogPaint); c.drawCircle(0f, 0f, 0.4f, cogHole)
        c.restore()
    }

    private fun square(c: Canvas, at: RectF, icon: Glyph, name: String, on: Boolean, color: Int) {
        (if (on) steelDark else dull).draw(c, at, u, bolts = false)
        icon.draw(c, at.centerX(), at.top + 21 * u, 26 * u, color)
        c.label(name, at.centerX(), at.bottom - 11 * u, 13 * u, white)
    }

    private fun part(c: Canvas, p: Part) {
        val at = cards.getValue(p); val buy = buys.getValue(p); val level = garage.level(p)
        card.draw(c, at, u, bolts = false)
        Glyphs.of(p).draw(c, at.left + 22 * u, at.centerY(), 28 * u, Metal.GLOW)
        val x = at.left + 43 * u
        c.label(p.title, x, at.top + at.height() * 0.25f, 18 * u, name)
        c.label(p.hint, x, at.top + at.height() * 0.53f, 11 * u, hint)
        val step = (buy.left - 6 * u - x) / 10
        for (i in 0 until p.levels) { // a lamp for each level fitted
            c.drawCircle(x + (i + 0.5f) * step, at.top + at.height() * 0.81f, step * 0.44f, lampOff)
            if (i < level) c.drawCircle(x + (i + 0.5f) * step, at.top + at.height() * 0.81f, step * 0.32f, lampOn)
        }
        val price = garage.price(p)
        val can = garage.canBuy(p)
        (if (can) yellow else dull).draw(c, buy, u, bolts = false)
        if (price == null) c.label("Max", buy.centerX(), buy.centerY(), 17 * u, white) else {
            bolt.draw(c, buy.centerX(), buy.top + buy.height() * 0.3f, 8 * u)
            c.label("$price", buy.centerX(), buy.top + buy.height() * 0.72f, 18 * u, if (can) ink else white)
        }
    }
}
