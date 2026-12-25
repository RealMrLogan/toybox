package io.github.realmrlogan.tanglewick.scene

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import io.github.realmrlogan.tanglewick.play.CLOAK_S
import io.github.realmrlogan.tanglewick.play.COMPASS_S
import io.github.realmrlogan.tanglewick.play.FEATHER_S
import io.github.realmrlogan.tanglewick.play.HEARTS
import io.github.realmrlogan.tanglewick.play.MAGNET_S
import io.github.realmrlogan.tanglewick.play.Run

/** Hearts, runes and coins along the top, and what is running out under them. [k] is how big its pixels are. */
class Hud(private val atlas: Atlas, private val scene: Scene, font: Typeface) {
    var k = 2f
    val tall get() = 26 * k
    private val back = atlas["frame/dark"]; private val full = atlas["h_full"]; private val empty = atlas["h_empty"]
    private val runes = atlas.row("rune", 5); private val off = atlas["rune_off"]; private val coin = atlas["coin0"]
    private val text = Paint(Paint.ANTI_ALIAS_FLAG).apply { typeface = font; color = 0xFFFFF3C8.toInt() }
    private val bar = Paint().apply { color = 0xFFFFD24A.toInt() }; private val bed = Paint().apply { color = 0xFF2A1A4A.toInt() }
    private var coins = -1; private var shown = ""; private var wide = 0f

    fun draw(c: Canvas, r: Run, left: Float, top: Float) {
        text.textSize = 16 * k
        if (coins != r.coins) { coins = r.coins; shown = coins.toString(); wide = text.measureText(shown) }
        val hearts = maxOf(HEARTS, r.hearts); val n = r.got.size
        val w1 = (hearts * 12 + 13) * k; val w2 = (n * 14 + 13) * k; val w3 = wide + 30 * k; val h = tall
        var x = left
        atlas.frame(c, back, x, top, x + w1, top + h, k)
        for (i in 0 until hearts) atlas.put(c, if (i < r.hearts) full else empty, x + (7 + i * 12) * k, top + 8 * k, k)
        x += w1 + 3 * k
        atlas.frame(c, back, x, top, x + w2, top + h, k)
        for (i in 0 until n) atlas.put(c, if (r.got[i]) runes[i % 5] else off, x + (7 + i * 14) * k, top + 6 * k, k)
        x += w2 + 3 * k
        atlas.frame(c, back, x, top, x + w3, top + h, k)
        atlas.put(c, coin, x + 8 * k, top + 8 * k, k); c.drawText(shown, x + 21 * k, top + 17.5f * k, text)
        x = left
        x = timer(c, scene.boosts[0], r.feather / FEATHER_S, x, top + h + 3 * k)
        x = timer(c, scene.boosts[2], r.magnet / MAGNET_S, x, top + h + 3 * k)
        x = timer(c, scene.boosts[3], r.compass / COMPASS_S, x, top + h + 3 * k)
        timer(c, scene.specials[1], r.cloak / CLOAK_S, x, top + h + 3 * k)
    }

    private fun timer(c: Canvas, s: Sprite, part: Float, x: Float, y: Float): Float {
        if (part <= 0) return x
        atlas.frame(c, back, x, y, x + 24 * k, y + 26 * k, k)
        atlas.middle(c, s, x + 12 * k, y + 11 * k, k)
        c.drawRect(x + 5 * k, y + 19 * k, x + 19 * k, y + 21 * k, bed); c.drawRect(x + 5 * k, y + 19 * k, x + (5 + 14 * part) * k, y + 21 * k, bar)
        return x + 26 * k
    }
}
