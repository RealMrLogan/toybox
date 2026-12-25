package io.github.realmrlogan.swishtail.screens

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.view.View
import io.github.realmrlogan.gamekit.dp
import io.github.realmrlogan.swishtail.Fonts
import io.github.realmrlogan.swishtail.Icon
import io.github.realmrlogan.swishtail.Palette
import io.github.realmrlogan.swishtail.play.Picture

/** One picture in the gallery: a hanging scroll with rollers, its seals underneath. */
@SuppressLint("ViewConstructor")
class ScrollCard(context: Context, val picture: Picture, private val sealOn: Bitmap, private val sealOff: Bitmap, onClick: () -> Unit) : View(context) {
    var thumb: Bitmap? = null; set(v) { field = v; invalidate() }
    private var seals = 0; private var open = false; private var next = false
    private val p = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val number = Paint(Paint.ANTI_ALIAS_FLAG).apply { typeface = Fonts.display; textAlign = Paint.Align.CENTER; color = Palette.INK }
    private val box = RectF()
    private val lock = Icon.LOCK.drawable(Palette.INK, context.dp(30))

    init { setOnClickListener { onClick() } }

    fun show(seals: Int, open: Boolean, next: Boolean) {
        this.seals = seals; this.open = open; this.next = next; isEnabled = open
        contentDescription = if (open) "${picture.title}, ${Integer.bitCount(seals)} of 3 seals" else "${picture.title}, locked"
        invalidate()
    }

    override fun drawableStateChanged() { super.drawableStateChanged(); val k = if (isPressed) 0.95f else 1f; scaleX = k; scaleY = k }

    override fun onDraw(c: Canvas) {
        val w = width.toFloat(); val h = height.toFloat()
        val roll = h * 0.055f; val low = h * 0.74f; val side = w * 0.06f
        p.color = if (next) Palette.RED else 0xFFEADFC4.toInt()
        c.drawRect(side, roll, w - side, low, p)
        val m = w * 0.045f
        box.set(side + m, roll * 2f, w - side - m, low - roll)
        thumb?.let { p.alpha = 255; c.drawBitmap(it, null, box, p) } ?: run { p.color = 0xFFF7F0DF.toInt(); c.drawRect(box, p) }
        if (!open) { p.color = 0xB3F7F0DF.toInt(); c.drawRect(box, p); c.save(); c.translate(w / 2 - lock.intrinsicWidth / 2f, box.centerY() - lock.intrinsicHeight / 2f); lock.draw(c); c.restore() }
        p.color = Palette.INK // the rollers
        c.drawRoundRect(0f, 0f, w, roll * 1.3f, roll, roll, p); c.drawRoundRect(0f, low - roll * 0.3f, w, low + roll, roll, roll, p)
        val s = h * 0.17f
        number.textSize = h * 0.17f; number.color = Palette.INK
        c.drawText(NUMBERS[picture.step], s * 0.8f, h * 0.965f, number)
        p.color = Palette.INK
        for (i in 0 until 3) { val x = w - s * 1.02f * (3 - i); box.set(x, h - s, x + s * 0.95f, h - s * 0.05f); c.drawBitmap(if (seals shr i and 1 == 1) sealOn else sealOff, null, box, p) }
    }

    private companion object { val NUMBERS = Array(6) { "${it + 1}" } }
}
