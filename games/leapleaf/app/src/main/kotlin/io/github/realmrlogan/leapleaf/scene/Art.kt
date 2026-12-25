package io.github.realmrlogan.leapleaf.scene

import android.content.res.AssetManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import io.github.realmrlogan.leapleaf.play.BossKind
import io.github.realmrlogan.leapleaf.play.Chapter
import io.github.realmrlogan.leapleaf.play.FoeKind
import io.github.realmrlogan.leapleaf.play.Paper
import io.github.realmrlogan.leapleaf.play.Side

/** Every small picture has this many pixels to a unit. Same as U in tools/art/paper.py. */
const val PIXELS = 96f

fun AssetManager.picture(path: String): Bitmap = open("art/$path.webp").use(BitmapFactory::decodeStream)
private fun AssetManager.small(path: String) = picture(path).apply { setHasMipMap(true); prepareToDraw() }
private val Enum<*>.file get() = name.lowercase()

/** The small pictures every page needs. Takes a moment to load, so make it away from the main thread. */
class Art(assets: AssetManager) {
    private val foes = Array(FoeKind.entries.size * 6) { assets.small("foe/${FoeKind.entries[it / 6].file}-${Side.entries[it % 6 / 2].file}-${it % 2}") }
    fun foe(k: FoeKind, s: Side, frame: Int) = foes[k.ordinal * 6 + s.ordinal * 2 + frame]
    val bits = Array(6) { assets.small("item/bit$it") }
    val sun = assets.small("item/sun"); val moon = assets.small("item/moon")
    val scrapDay = assets.small("item/scrap-day"); val scrapNight = assets.small("item/scrap-night")
    val plane = assets.small("item/plane"); val crane = assets.small("item/crane"); val bubble = assets.small("item/bubble")
    val heart = assets.small("item/heart"); val noHeart = assets.small("item/noheart")
    /** Swing, lift, tear and shutter. */
    val badges = Array(4) { assets.small("ledge/badge-${BADGES[it]}") }
    val spring = assets.small("ledge/spring"); val finish = assets.small("ledge/finish")
    val sided = Array(6) { assets.small("ledge/${SIDED[it / 3]}-${it % 3}") }
    val flat = Array(6) { assets.small("ledge/${SIDED[it / 3]}-flat-${it % 3}") }
    val edge = assets.small("page/edge")

    companion object {
        private val BADGES = arrayOf("swing", "lift", "tear", "shutter"); private val SIDED = arrayOf("day", "night")
        /** How wide the three sizes of ledge are drawn. */
        val WIDTHS = floatArrayOf(1.5f, 2.1f, 2.9f)
    }
}

/** What one page needs, at one size of screen: the place by day and by night, its ledges, its boss, and Tuck in his paper. */
class PageArt(assets: AssetManager, val chapter: Chapter, val boss: BossKind?, rises: Boolean, paper: Paper, val layout: Layout) {
    val day = place(assets, "place/${chapter.file}-day"); val night = place(assets, "place/${chapter.file}-night")
    val ground = Array(3) { assets.small("ledge/${chapter.file}-$it") }
    val drift = Array(3) { assets.small("drift/${chapter.file}-$it") }
    val bosses = Array(if (boss == null) 0 else 4) { assets.small("boss/${boss!!.file}-${if (it < 2) "day" else "night"}-${it % 2}") }
    val shots = Array(if (boss == null) 0 else 3) { assets.small("boss/${boss!!.file}-shot-${Side.entries[it].file}") }
    val flood = if (rises || boss?.teeth == true) assets.small("flood/${if (boss?.teeth == true) "teeth" else FLOODS[chapter.ordinal]}") else null
    /** By day up and down, then by night. */
    val tuck = Array(4) { assets.small("tuck/${paper.file}-${if (it < 2) "day" else "night"}-${if (it % 2 == 0) "up" else "down"}") }

    /** The part of the picture that this screen shows, at its size: the bottom, from the middle. */
    private fun place(assets: AssetManager, path: String): Bitmap {
        val whole = assets.picture(path); val w = layout.w; val h = layout.h; val k = maxOf(w / whole.width.toFloat(), h / whole.height.toFloat())
        val sw = (w / k).toInt().coerceAtMost(whole.width); val sh = (h / k).toInt().coerceAtMost(whole.height); val x = (whole.width - sw) / 2
        return Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).also { b ->
            b.setHasAlpha(false); Canvas(b).drawBitmap(whole, Rect(x, whole.height - sh, x + sw, whole.height), RectF(0f, 0f, w.toFloat(), h.toFloat()), Paint(Paint.FILTER_BITMAP_FLAG)); whole.recycle(); b.prepareToDraw()
        }
    }

    private companion object { val FLOODS = arrayOf("tide", "tide", "bramble", "ink", "snow", "teeth") }
}
