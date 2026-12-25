package io.github.realmrlogan.jawbreaker.art

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import kotlin.math.ceil

private const val FINEST = 120f // pixels per metre: past this the extra memory buys nothing the eye can see

/**
 * A picture that is painted once and then stamped, for shapes that turn or move on every frame. A device has to work out
 * the edges of a turning path all over again each time, and a crowd of machines has hundreds of them; a stamp is almost free.
 *
 * [scale] is pixels per metre. With 0 nothing is kept and [paint] runs every time, for screens that show one large machine.
 */
class Sprite(left: Float, top: Float, right: Float, bottom: Float, scale: Float, private val paint: (Canvas) -> Unit) {
    private val picture: Bitmap?
    private val box = RectF(left, top, right, bottom)

    init {
        val s = minOf(scale, FINEST)
        picture = if (s <= 0f) null else Bitmap.createBitmap(ceil((right - left) * s).toInt() + 1, ceil((bottom - top) * s).toInt() + 1, Bitmap.Config.ARGB_8888).also {
            val c = Canvas(it)
            c.scale(s, s); c.translate(-left, -top)
            paint(c)
            box.set(left, top, left + it.width / s, top + it.height / s)
            it.prepareToDraw()
        }
    }

    fun draw(c: Canvas, alpha: Int = 255) {
        if (picture == null) { paint(c); return }
        smooth.alpha = alpha
        c.drawBitmap(picture, null, box, smooth)
    }

    private val smooth = Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG)

    companion object {
        /** A square one, [reach] metres to each side of its middle. */
        fun round(reach: Float, scale: Float, paint: (Canvas) -> Unit) = Sprite(-reach, -reach, reach, reach, scale, paint)
    }
}
