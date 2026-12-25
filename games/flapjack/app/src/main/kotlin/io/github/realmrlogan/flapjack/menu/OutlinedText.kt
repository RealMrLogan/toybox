package io.github.realmrlogan.flapjack.menu

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.widget.TextView
import io.github.realmrlogan.flapjack.Palette
import io.github.realmrlogan.flapjack.TEXT_OUTLINE
import kotlin.math.ceil

/** Text with an ink outline, for words that sit straight on the player's background: it reads on any of them. */
class OutlinedText(c: Context) : TextView(c) {
    /** Sets the text size, with room round the text for its outline. */
    fun size(sp: Float) {
        textSize = sp
        val pad = ceil(TEXT_OUTLINE / 2 * paint.textSize).toInt()
        setPadding(pad, pad, pad, pad)
    }

    override fun onDraw(c: Canvas) {
        layout?.let {
            val save = c.save()
            c.translate(totalPaddingLeft.toFloat(), totalPaddingTop.toFloat())
            // TextView sets the paint's colour itself before drawing, so changing it here needs no undoing.
            paint.color = Palette.INK
            paint.style = Paint.Style.STROKE
            paint.strokeJoin = Paint.Join.ROUND
            paint.strokeWidth = TEXT_OUTLINE * paint.textSize
            it.draw(c)
            paint.style = Paint.Style.FILL
            c.restoreToCount(save)
        }
        super.onDraw(c)
    }
}
