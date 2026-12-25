package io.github.realmrlogan.scamper.screens

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.view.View
import io.github.realmrlogan.scamper.Fonts
import io.github.realmrlogan.scamper.Palette

/** The game's name, in orange with a thick ink edge and a drop of shadow. */
@SuppressLint("ViewConstructor") // only ever made in code
class OutlinedText(c: Context, private val words: String, sizeDp: Float) : View(c) {
    private val d = resources.displayMetrics.density
    private val text = Paint(Paint.ANTI_ALIAS_FLAG).apply { typeface = Fonts.display; textSize = sizeDp * d; color = Palette.ORANGE; textAlign = Paint.Align.CENTER }
    private val edge = Paint(text).apply { style = Paint.Style.STROKE; strokeWidth = sizeDp * d * 0.11f; strokeJoin = Paint.Join.ROUND; color = Palette.INK }

    init { contentDescription = words; rotation = -3f }

    override fun onMeasure(w: Int, h: Int) =
        setMeasuredDimension((text.measureText(words) + edge.strokeWidth * 2).toInt(), (text.fontSpacing + edge.strokeWidth).toInt())

    override fun onDraw(c: Canvas) {
        val y = edge.strokeWidth / 2 - text.ascent()
        c.drawText(words, width / 2f, y + text.textSize * 0.07f, edge)
        c.drawText(words, width / 2f, y, edge)
        c.drawText(words, width / 2f, y, text)
    }
}
