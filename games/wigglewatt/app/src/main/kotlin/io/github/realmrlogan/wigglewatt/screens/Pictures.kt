package io.github.realmrlogan.wigglewatt.screens

import android.content.res.AssetManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import io.github.realmrlogan.wigglewatt.play.District
import io.github.realmrlogan.wigglewatt.scene.Picture
import io.github.realmrlogan.wigglewatt.scene.Sheet
import java.nio.ByteBuffer
import java.nio.ByteOrder

val District.file get() = name.lowercase()

/** A sheet of pictures, as a bitmap and as a list of where they are. */
class Drawn(assets: AssetManager, name: String) {
    val bitmap: Bitmap = assets.open("art/$name.webp").use(BitmapFactory::decodeStream)
    val sheet = Sheet(assets.open("art/$name.txt").use { it.readBytes().decodeToString() }, bitmap.width, bitmap.height)
    private val from = Rect(); private val to = RectF()

    /** Draws [name] onto a flat screen, with its middle at (x, y) and [half] as big as one of its own units. */
    fun draw(c: Canvas, name: String, x: Float, y: Float, half: Float, p: Paint, turn: Float = 0f) {
        val s = sheet[name]; val w = half * s.reach; val h = w * s.tall
        from.set(s.x, s.y, s.x + s.w, s.y + s.h); to.set(x - w, y - h, x + w, y + h)
        if (turn == 0f) { c.drawBitmap(bitmap, from, to, p); return }
        c.save(); c.rotate(turn, x, y); c.drawBitmap(bitmap, from, to, p); c.restore()
    }
}

/** The sheets, each loaded when it's first needed. For any thread. */
class Pictures(private val assets: AssetManager) {
    val common by lazy { Drawn(assets, "common") }
    private val districts = District.entries.map { d -> lazy { Drawn(assets, d.file) } }
    fun of(d: District) = districts[d.ordinal].value
    /** The ground of [d]. How wet it is stays apart from its colour. */
    fun ground(d: District): Picture = assets.open("art/ground-${d.file}.webp").use { BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inPremultiplied = false }) }!!.let { b -> bytes(b).also { b.recycle() } }

    companion object {
        fun bytes(b: Bitmap): Picture { val to = ByteBuffer.allocateDirect(b.width * b.height * 4).order(ByteOrder.nativeOrder()); b.copyPixelsToBuffer(to); to.flip(); return Picture(b.width, b.height, to) }
    }
}
