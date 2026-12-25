package io.github.realmrlogan.tanglewick.screens

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import io.github.realmrlogan.gamekit.dp
import io.github.realmrlogan.tanglewick.play.OPENS_AT
import io.github.realmrlogan.tanglewick.play.Progress
import io.github.realmrlogan.tanglewick.play.World
import io.github.realmrlogan.tanglewick.scene.picture

private const val W = 400; private const val H = 225
/** The middle of each world on the map: tools/art/worldmap.py has the same list. */
private val SPOTS = arrayOf(62 to 158, 138 to 178, 217 to 185, 296 to 163, 326 to 88, 241 to 101, 160 to 92, 212 to 36)
private const val SHARP = 3 // enlarged in whole pixels first, then smoothly to fit, so that no pixel is wider than its neighbour

/** The whole land. Brambles cover it, and each world clears from its middle outwards as its mazes are finished. */
@SuppressLint("ViewConstructor")
class MapView(context: Context, private val onPick: (World) -> Unit) : ViewGroup(context) {
    private var picture: Bitmap? = null
    private val to = RectF(); private val paint = Paint(Paint.FILTER_BITMAP_FLAG)
    private val markers = World.entries.map { w -> pixelButton(context, "", Look.PLUM, sp = if (Ui.roomy) 19f else 13f) { onPick(w) }.apply { maxLines = 2; setLineSpacing(0f, 0.95f) }.also(::addView) }
    init { setWillNotDraw(false); setBackgroundColor(0xFF4AA3D1.toInt()) }

    fun show(p: Progress) {
        val clear = IntArray(W * H); val wild = IntArray(W * H); val who = IntArray(W * H)
        context.assets.run { picture("map").getPixels(clear, 0, W, 0, 0, W, H); picture("map-tangled").getPixels(wild, 0, W, 0, 0, W, H); picture("map-who").getPixels(who, 0, W, 0, 0, W, H) }
        val done = IntArray(9) { if (it < 8) p.percent(World.entries[it]) else 100 }
        for (i in clear.indices) if ((who[i] shr 8 and 255) > done[(who[i] shr 16 and 255).coerceAtMost(8)]) clear[i] = wild[i]
        picture = Bitmap.createScaledBitmap(Bitmap.createBitmap(clear, W, H, Bitmap.Config.ARGB_8888), W * SHARP, H * SHARP, false)
        val now = p.world
        for ((k, b) in markers.withIndex()) {
            val w = World.entries[k]; val open = p.open(w); val percent = p.percent(w)
            b.text = if (open) "${w.title}\n$percent%" else w.title
            b.dress(if (!open) Look.GREY else if (w == now) Look.GOLD else if (percent >= 100) Look.GREEN else Look.PLUM, if (!open) "lock" else if (percent >= 100) "crown" else null)
            b.setPadding(context.dp(if (Ui.roomy) 12 else 8), 0, context.dp(if (Ui.roomy) 12 else 8), Ui.k * 3); b.gravity = Gravity.CENTER; b.compoundDrawablePadding = context.dp(5)
            b.contentDescription = if (open) "${w.title}, $percent percent" else "${w.title}, locked. ${why(w)}"
        }
        requestLayout(); invalidate()
    }

    fun why(w: World) = "Clear $OPENS_AT% of ${World.entries[w.ordinal - 1].title} first."

    fun leave() { picture = null }

    override fun onMeasure(ws: Int, hs: Int) {
        setMeasuredDimension(MeasureSpec.getSize(ws), MeasureSpec.getSize(hs))
        for (b in markers) b.measure(MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED), MeasureSpec.makeMeasureSpec(context.dp(if (Ui.roomy) 66 else 50), MeasureSpec.EXACTLY))
    }

    override fun onLayout(changed: Boolean, l: Int, t: Int, r: Int, b: Int) {
        val w = r - l; val h = b - t; val s = minOf(w / W.toFloat(), h / H.toFloat())
        to.set((w - W * s) / 2, (h - H * s) / 2, (w + W * s) / 2, (h + H * s) / 2)
        markers.forEachIndexed { k, v ->
            val x = (to.left + SPOTS[k].first * s - v.measuredWidth / 2f).toInt().coerceIn(0, maxOf(0, w - v.measuredWidth)); val y = (to.top + SPOTS[k].second * s - v.measuredHeight / 2f).toInt()
            v.layout(x, y, x + v.measuredWidth, y + v.measuredHeight)
        }
    }

    override fun onDraw(c: Canvas) { picture?.let { c.drawBitmap(it, null, to, paint) } }
}
