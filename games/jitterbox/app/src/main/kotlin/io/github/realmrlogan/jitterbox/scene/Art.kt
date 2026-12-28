package io.github.realmrlogan.jitterbox.scene

import android.content.res.AssetManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import io.github.realmrlogan.jitterbox.Inks
import io.github.realmrlogan.jitterbox.Palette
import io.github.realmrlogan.jitterbox.play.Look
import io.github.realmrlogan.jitterbox.play.Place
import kotlin.math.max
import kotlin.math.roundToInt

fun AssetManager.picture(path: String): Bitmap = open("art/$path.webp").use(BitmapFactory::decodeStream)
fun Enum<*>.low() = name.lowercase()

/** Scaled once to the size it's shown at, so that it isn't on every frame. */
fun Bitmap.fit(w: Int, h: Int = (w * height / width.toFloat()).roundToInt()): Bitmap = if (w == width && h == height) this else Bitmap.createScaledBitmap(this, max(1, w), max(1, h), true)

/** A plate has no colour of its own: it is printed in whatever the paint has. It also takes a quarter of the memory. */
private fun AssetManager.plate(path: String, w: Int = 0): Bitmap { val p = picture(path); val b = if (w > 0) p.fit(w) else p; return b.extractAlpha().also { p.recycle(); if (b !== p) b.recycle() } }

private const val STRIP_H = 800f // the height of screen that the places are drawn for

/** One place: three rows of plates that go by at their own speed, and what hangs behind them. */
class PlaceArt(private val assets: AssetManager, val place: Place, w: Int, h: Int) {
    private fun of(what: String) = assets.plate("place/${place.low()}-$what")
    val far = of("far"); val mid = of("mid"); val near = of("near"); val glow = of("glow")
    val inks: List<Inks> = Palette.of(place)
    /** From the pictures' size to the screen's. */
    val scale = h / STRIP_H
    /** The sky with its shape, already printed in each set of inks: it is as big as the screen, so it's painted only once. */
    val skies: List<Bitmap>

    init {
        val shape = of("sky"); val sw = w * 2 / 3; val sh = h * 2 / 3; val p = Paint(Paint.FILTER_BITMAP_FLAG); val k = max(sw / shape.width.toFloat(), sh * .83f / shape.height)
        skies = inks.map { i ->
            Bitmap.createBitmap(sw, sh, Bitmap.Config.RGB_565).also { b -> val c = Canvas(b); c.drawColor(i.sky); p.color = i.shape; c.drawBitmap(shape, null, RectF(sw - shape.width * k, 0f, sw.toFloat(), shape.height * k), p) }
        }
        shape.recycle()
    }
}

/** Everything that stands on a course, for one size of block. */
class PartArt(private val assets: AssetManager, val place: Place, /** A block, in pixels. */ val unit: Float) {
    private fun plate(name: String, blocks: Float) = assets.plate("part/$name", (unit * blocks).roundToInt())
    private fun part(name: String, blocks: Float) = assets.picture("part/$name").fit((unit * blocks).roundToInt())
    val spike = plate("spike", 1f); val spikeLit = plate("spike-lit", 1f); val small = plate("small", 1f); val smallLit = plate("small-lit", 1f)
    val motif = plate("motif-${place.low()}", 1f)
    val drum = part("drum", 1.25f); val bell = part("bell", 1.2f); val note = part("note", 1.15f); val turn = part("turn", 1.3f)
    val flag = part("flag", 1.05f); val flagDown = part("flagdown", 1.05f)
}

/** Skip, or whoever hops, and what they ride on. */
class SkipArt(private val assets: AssetManager, val look: Look, private val unit: Float) {
    private fun part(name: String, blocks: Float) = assets.picture("part/$name").fit((unit * blocks).roundToInt())
    /** The box fills two thirds of its picture. */
    val box = assets.picture("skip/${look.low()}").fit((unit * 1.5f).roundToInt()); val rider = box.fit((unit * 1.12f).roundToInt())
    val record = part("record", 1.32f); val cymbal = part("cymbal", 1.75f); val trumpet = part("trumpet", 2.3f); val dart = part("dart", 2.1f)
    /** What flies off in a crash. */
    val colour = box.getPixel(box.width * 3 / 10, box.height * 82 / 100) or (0xFF shl 24)
    val bits = arrayOf(assets.plate("part/bit-square", (unit * .30f).roundToInt()), assets.plate("part/bit-tri", (unit * .30f).roundToInt()), assets.plate("part/bit-note", (unit * .55f).roundToInt()), assets.plate("part/ray", (unit * 1.5f).roundToInt()))
    val got = part("note", .62f); val missing = part("nonote", .62f); val again = assets.picture("skip/${look.low()}").fit((unit * .8f).roundToInt())
}
