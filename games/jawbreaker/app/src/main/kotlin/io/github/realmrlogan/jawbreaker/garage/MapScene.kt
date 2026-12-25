package io.github.realmrlogan.jawbreaker.garage

import android.graphics.Canvas
import android.graphics.RectF
import io.github.realmrlogan.jawbreaker.art.Metal
import io.github.realmrlogan.jawbreaker.art.Panel
import io.github.realmrlogan.jawbreaker.art.Scenery
import io.github.realmrlogan.jawbreaker.art.fade
import io.github.realmrlogan.jawbreaker.art.label
import io.github.realmrlogan.jawbreaker.art.line
import io.github.realmrlogan.jawbreaker.art.solid
import io.github.realmrlogan.jawbreaker.art.starShape
import io.github.realmrlogan.jawbreaker.art.text
import io.github.realmrlogan.jawbreaker.run.Scrapyard

private const val COLUMNS = 4

/** The world map: eight plates along one pipe, which snakes back along the second row. */
class MapScene(private val career: Career, private val w: Int, private val h: Int) {
    private val u = minOf(h / 380f, w / 720f)
    private val scenery = Scenery(w, h)
    private val back = RectF(24 * u, 18 * u, 124 * u, 56 * u)
    private val plates = List(Scrapyard.size) { i ->
        val row = i / COLUMNS
        val column = if (row % 2 == 0) i % COLUMNS else COLUMNS - 1 - i % COLUMNS
        val stepX = (w - 48 * u) / COLUMNS; val stepY = (h - 92 * u) / 2
        val x = 24 * u + column * stepX; val y = 82 * u + row * stepY
        RectF(x + 8 * u, y, x + stepX - 8 * u, y + stepY - 26 * u)
    }

    private val open = Panel(Metal.GUN_LIGHT, Metal.GUN)
    private val current = Panel(Metal.YELLOW, Metal.YELLOW_DARK)
    private val shut = Panel(Metal.IRON, Metal.SOOT)
    private val shade = solid(fade(Metal.SOOT, 0.45f))
    private val pipeDark = line(Metal.SOOT, 18 * u); private val pipe = line(Metal.STEEL, 10 * u); private val pipeShut = line(Metal.GUN, 10 * u)
    private val white = text(Metal.STEEL_LIGHT); private val grey = text(0xFF8E99A3.toInt()); private val ink = text(Metal.SOOT); private val title = text(Metal.YELLOW)
    private val star = starShape()
    private val gold = solid(Metal.YELLOW); private val hollow = solid(fade(Metal.SOOT, 0.55f)); private val starEdge = line(Metal.SOOT, 0.16f)
    private val lockBody = solid(Metal.STEEL); private val lockBow = line(Metal.STEEL, 3.5f * u); private val keyhole = solid(Metal.SOOT)

    fun trackAt(x: Float, y: Float) = plates.indexOfFirst { it.contains(x, y) }.takeIf { it >= 0 && career.isOpen(it) }
    fun backAt(x: Float, y: Float) = back.contains(x, y)

    fun draw(c: Canvas) {
        scenery.drawBackdrop(c, 0f, h / 11.5f)
        c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), shade)
        open.draw(c, back, u, bolts = false)
        c.label("Garage", back.centerX(), back.centerY(), 20 * u, white)
        c.label("Scrapyard", w / 2f, 37 * u, 38 * u, title)
        drawStar(c, w - 104 * u, 37 * u, 13 * u, true)
        c.label("${career.totalStars}/${Scrapyard.size * 3}", w - 56 * u, 37 * u, 22 * u, white)

        for (i in 1 until plates.size) {
            val a = plates[i - 1]; val b = plates[i]
            c.drawLine(a.centerX(), a.centerY(), b.centerX(), b.centerY(), pipeDark)
            c.drawLine(a.centerX(), a.centerY(), b.centerX(), b.centerY(), if (career.isOpen(i)) pipe else pipeShut)
        }
        for (i in plates.indices) plate(c, i)
    }

    private fun plate(c: Canvas, i: Int) {
        val r = plates[i]
        val isOpen = career.isOpen(i); val isCurrent = i == career.newestOpen && career.stars(i) == 0
        (if (isCurrent) current else if (isOpen) open else shut).draw(c, r, u)
        val paint = if (isCurrent) ink else if (isOpen) white else grey
        c.label("${i + 1}", r.centerX(), r.top + r.height() * 0.26f, 30 * u, paint)
        c.label(Scrapyard.names[i], r.centerX(), r.top + r.height() * 0.54f, 17 * u, paint)
        val y = r.top + r.height() * 0.79f
        if (isOpen) for (k in 0 until 3) drawStar(c, r.centerX() + (k - 1) * 28 * u, y, 11 * u, k < career.stars(i))
        else {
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
