package io.github.realmrlogan.jawbreaker.garage

import android.graphics.Canvas
import android.graphics.RectF
import io.github.realmrlogan.jawbreaker.art.GearIcon
import io.github.realmrlogan.jawbreaker.art.Glyphs
import io.github.realmrlogan.jawbreaker.art.Metal
import io.github.realmrlogan.jawbreaker.art.Panel
import io.github.realmrlogan.jawbreaker.art.Scenery
import io.github.realmrlogan.jawbreaker.art.fade
import io.github.realmrlogan.jawbreaker.art.label
import io.github.realmrlogan.jawbreaker.art.line
import io.github.realmrlogan.jawbreaker.art.polygon
import io.github.realmrlogan.jawbreaker.art.solid
import io.github.realmrlogan.jawbreaker.art.starShape
import io.github.realmrlogan.jawbreaker.art.text
import io.github.realmrlogan.jawbreaker.run.Theme
import io.github.realmrlogan.jawbreaker.run.Track
import io.github.realmrlogan.jawbreaker.run.Worlds

private const val COLUMNS = 4

/** One world of the map: eight plates along one pipe, which snakes back along the second row. Arrows turn to the other worlds. */
class MapScene(private val career: Career, private val w: Int, private val h: Int, val world: Int = career.newestOpen / Worlds.TRACKS,
    /** Shows the second go at each track instead of the first. */
    wantsOverdrive: Boolean = false,
) {
    val overdrive = wantsOverdrive && career.overdriveOpen
    private val u = minOf(h / 380f, w / 720f)
    private val scenery = Scenery(w, h, Theme.entries[world])
    private val back = RectF(20 * u, 14 * u, 116 * u, 60 * u)
    private val tougher = RectF(124 * u, 14 * u, 182 * u, 60 * u)
    private val before = RectF(w / 2f - 168 * u, 14 * u, w / 2f - 120 * u, 60 * u)
    private val after = RectF(w / 2f + 122 * u, 14 * u, w / 2f + 170 * u, 60 * u)
    private val endless = RectF(w / 2f + 180 * u, 14 * u, w / 2f + 232 * u, 60 * u)
    private val first = world * Worlds.TRACKS
    private val plates = List(Worlds.TRACKS) { i ->
        val row = i / COLUMNS
        val column = if (row % 2 == 0) i % COLUMNS else COLUMNS - 1 - i % COLUMNS
        val stepX = (w - 48 * u) / COLUMNS; val stepY = (h - 92 * u) / 2
        val x = 24 * u + column * stepX; val y = 82 * u + row * stepY
        RectF(x + 8 * u, y, x + stepX - 8 * u, y + stepY - 26 * u)
    }

    private val open = Panel(Metal.GUN_LIGHT, Metal.GUN)
    private val current = Panel(Metal.YELLOW, Metal.YELLOW_DARK)
    private val fierce = Panel(Metal.HOT, 0xFF8E2C08.toInt()); private val fierceOpen = Panel(0xFF8A4A34.toInt(), 0xFF3E1A12.toInt())
    private val shut = Panel(Metal.IRON, Metal.SOOT)
    private val shade = solid(fade(Metal.SOOT, 0.45f))
    private val pipeDark = line(Metal.SOOT, 18 * u); private val pipe = line(Metal.STEEL, 10 * u); private val pipeShut = line(Metal.GUN, 10 * u)
    private val white = text(Metal.STEEL_LIGHT); private val grey = text(0xFF8E99A3.toInt()); private val ink = text(Metal.SOOT); private val title = text(Metal.YELLOW)
    private val star = starShape()
    private val gold = solid(Metal.YELLOW); private val hollow = solid(fade(Metal.SOOT, 0.55f)); private val starEdge = line(Metal.SOOT, 0.16f)
    private val lockBody = solid(Metal.STEEL); private val lockBow = line(Metal.STEEL, 3.5f * u); private val keyhole = solid(Metal.SOOT)
    private val arrow = polygon(-0.5f, -0.8f, 0.6f, 0f, -0.5f, 0.8f); private val arrowPaint = solid(Metal.STEEL_LIGHT)

    /** Shown until the next touch, for something that is still locked. */
    var note = ""
    private val noteAt = RectF()
    private val gear = GearIcon()

    fun lockedAt(x: Float, y: Float) = plates.any { it.contains(x, y) } && trackAt(x, y) == null

    /** The open track under a finger, numbered through all worlds. */
    fun trackAt(x: Float, y: Float) = plates.indexOfFirst { it.contains(x, y) }.takeIf { it >= 0 && isOpen(first + it) }?.let { first + it }
    private fun isOpen(track: Int) = if (overdrive) career.isOpenInOverdrive(track) else career.isOpen(track)
    fun overdriveAt(x: Float, y: Float) = tougher.contains(x, y)
    fun endlessAt(x: Float, y: Float) = endless.contains(x, y)
    fun backAt(x: Float, y: Float) = back.contains(x, y)

    /** The world that an arrow under a finger turns to. */
    fun worldAt(x: Float, y: Float) = when {
        before.contains(x, y) -> world - 1
        after.contains(x, y) -> world + 1
        else -> null
    }?.takeIf { it in Worlds.all.indices }

    fun draw(c: Canvas) {
        scenery.drawBackdrop(c, 0f, h / 11.5f)
        c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), shade)
        open.draw(c, back, u, bolts = false)
        Glyphs.HOME.draw(c, back.left + 17 * u, back.centerY(), 20 * u, Metal.STEEL_LIGHT)
        c.label("Garage", back.centerX() + 12 * u, back.centerY(), 17 * u, white)
        (if (overdrive) fierce else if (career.overdriveOpen) open else shut).draw(c, tougher, u, bolts = false)
        Glyphs.CROWN.draw(c, tougher.centerX(), tougher.top + 18 * u, 26 * u, if (career.overdriveOpen) Metal.STEEL_LIGHT else 0xFF8E99A3.toInt())
        c.label("Overdrive", tougher.centerX(), tougher.bottom - 8 * u, 10.5f * u, if (career.overdriveOpen) white else grey)
        (if (career.endlessOpen) current else shut).draw(c, endless, u, bolts = false)
        Glyphs.LOOP.draw(c, endless.centerX(), endless.top + 19 * u, 34 * u, if (career.endlessOpen) Metal.SOOT else 0xFF8E99A3.toInt())
        c.label(if (career.farthest > 0) "${career.farthest} m" else "Endless", endless.centerX(), endless.bottom - 8 * u, 11 * u, if (career.endlessOpen) ink else grey)
        c.label(Worlds.all[world].title, w / 2f, 30 * u, 34 * u, title)
        for (i in Worlds.all.indices) c.drawCircle(w / 2f + (i - (Worlds.all.size - 1) / 2f) * 16 * u, 58 * u, (if (i == world) 5 else 3.5f).toFloat() * u, if (i == world) gold else arrowPaint)
        if (world > 0) turner(c, before, -1f)
        if (world < Worlds.all.size - 1) turner(c, after, 1f)
        if (overdrive) Glyphs.CROWN.draw(c, w - 104 * u, 37 * u, 28 * u, Metal.HOT) else drawStar(c, w - 104 * u, 37 * u, 13 * u, true)
        c.label(if (overdrive) "${career.worldCrowns(world)}/${Worlds.TRACKS}" else "${career.worldStars(world)}/${Worlds.TRACKS * 3}", w - 56 * u, 37 * u, 22 * u, white)

        for (i in 1 until plates.size) {
            val a = plates[i - 1]; val b = plates[i]
            c.drawLine(a.centerX(), a.centerY(), b.centerX(), b.centerY(), pipeDark)
            c.drawLine(a.centerX(), a.centerY(), b.centerX(), b.centerY(), if (isOpen(first + i)) pipe else pipeShut)
        }
        for (i in plates.indices) plate(c, i)
        if (note.isEmpty()) return
        white.textSize = 17 * u
        val half = white.measureText(note) / 2 + 18 * u
        noteAt.set(w / 2f - half, 66 * u, w / 2f + half, 100 * u)
        shut.draw(c, noteAt, u, bolts = false)
        c.label(note, noteAt.centerX(), noteAt.centerY(), 17 * u, white)
    }

    private fun turner(c: Canvas, at: RectF, side: Float) {
        open.draw(c, at, u, bolts = false)
        c.save(); c.translate(at.centerX(), at.centerY()); c.scale(side * 13 * u, 13 * u); c.drawPath(arrow, arrowPaint); c.restore()
    }

    private fun plate(c: Canvas, i: Int) {
        val r = plates[i]; val track = first + i
        val isOpen = isOpen(track); val isCurrent = !overdrive && track == career.newestOpen && career.stars(track) == 0
        (if (isCurrent) current else if (isOpen && overdrive) fierceOpen else if (isOpen) open else shut).draw(c, r, u)
        val paint = if (isCurrent) ink else if (isOpen) white else grey
        c.label(if (i == Worlds.TRACKS - 1) "Boss" else "${i + 1}", r.centerX(), r.top + r.height() * 0.26f, 30 * u, paint)
        c.label(Worlds.name(track), r.centerX(), r.top + r.height() * 0.54f, 16 * u, paint)
        val y = r.top + r.height() * 0.79f
        if (isOpen && overdrive) Glyphs.CROWN.draw(c, r.centerX(), y, 30 * u, if (career.crown(track)) Metal.HOT else Metal.GUN)
        else if (isOpen) for (k in 0 until 3) drawStar(c, r.centerX() + (k - 1) * 28 * u, y, 11 * u, k < career.stars(track))
        if (isOpen) for (k in 0 until Track.GEARS) gear.draw(c, r.right - 13 * u, r.top + (15 + k * 17) * u, 6.5f * u, 0f, career.gears(track) shr k and 1 == 1)
        if (!isOpen) {
            c.drawCircle(r.centerX(), y - 5 * u, 6 * u, lockBow)
            c.drawRoundRect(r.centerX() - 10 * u, y - 4 * u, r.centerX() + 10 * u, y + 11 * u, 3 * u, 3 * u, lockBody)
            c.drawCircle(r.centerX(), y + 3 * u, 2.5f * u, keyhole)
        }
    }

    private fun drawStar(c: Canvas, x: Float, y: Float, size: Float, lit: Boolean) {
        c.save(); c.translate(x, y); c.scale(size, size)
        c.drawPath(star, starEdge); c.drawPath(star, if (lit) gold else hollow)
        c.restore()
    }
}
