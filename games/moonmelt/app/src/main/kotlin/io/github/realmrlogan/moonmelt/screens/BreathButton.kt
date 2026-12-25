package io.github.realmrlogan.moonmelt.screens

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.view.View
import io.github.realmrlogan.gamekit.dp
import io.github.realmrlogan.moonmelt.GlassDrawable
import io.github.realmrlogan.moonmelt.Icon
import io.github.realmrlogan.moonmelt.Palette
import io.github.realmrlogan.moonmelt.play.Run

/** Blows into the jar. A ring round it fills with every melt, and a dot shows for each breath that's ready. */
@SuppressLint("ViewConstructor")
class BreathButton(context: Context, onClick: () -> Unit) : View(context) {
    private var breaths = -1; private var part = -1
    private val on = GlassDrawable(0xFF2FA8E8.toInt(), 999f); private val off = GlassDrawable(0xFF4A4670.toInt(), 999f, clear = true)
    private val icon = Icon.BREATH.drawable(Palette.TEXT, context.dp(40))
    private val ring = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND }
    private val dot = Paint(Paint.ANTI_ALIAS_FLAG)
    private val at = RectF()

    init { isClickable = true; isSoundEffectsEnabled = false; setOnClickListener { onClick() } }

    fun show(r: Run) {
        val p = (r.breath * 60).toInt()
        if (r.breaths == breaths && p == part) return
        if (r.breaths != breaths) contentDescription = "Blow, ${r.breaths} ready"
        breaths = r.breaths; part = p; invalidate()
    }

    override fun onSizeChanged(w: Int, h: Int, ow: Int, oh: Int) { val m = (w * 0.12f).toInt(); on.setBounds(m, m, w - m, h - m); off.setBounds(m, m, w - m, h - m); (w * 0.24f).toInt().let { icon.setBounds(it, it, w - it, h - it) } }
    override fun drawableStateChanged() { super.drawableStateChanged(); val k = if (isPressed) 0.92f else 1f; scaleX = k; scaleY = k }

    override fun onDraw(c: Canvas) {
        val w = width.toFloat(); val s = w * 0.07f
        (if (breaths > 0) on else off).draw(c)
        icon.alpha = if (breaths > 0) 255 else 110; icon.draw(c)
        at.set(s, s, w - s, w - s); ring.strokeWidth = s; ring.color = 0x40FFFFFF; c.drawArc(at, 0f, 360f, false, ring)
        ring.color = 0xFF8FE3FF.toInt(); if (part > 0) c.drawArc(at, -90f, part * 6f, false, ring)
        for (i in 0 until breaths) { val x = w / 2 + (i - (breaths - 1) / 2f) * s * 2.6f; dot.color = Palette.NIGHT; c.drawCircle(x, w - s * 2.6f, s * 1.15f, dot); dot.color = Palette.GOLD; c.drawCircle(x, w - s * 2.6f, s * 0.85f, dot) }
    }
}
