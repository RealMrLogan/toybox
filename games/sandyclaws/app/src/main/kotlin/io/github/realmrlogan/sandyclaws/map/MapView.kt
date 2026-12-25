package io.github.realmrlogan.sandyclaws.map

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import android.view.View
import android.view.ViewGroup
import io.github.realmrlogan.sandyclaws.Beach
import io.github.realmrlogan.sandyclaws.Fonts
import io.github.realmrlogan.sandyclaws.Palette
import io.github.realmrlogan.sandyclaws.R
import io.github.realmrlogan.sandyclaws.picture
import io.github.realmrlogan.sandyclaws.progress.Feat
import io.github.realmrlogan.sandyclaws.progress.LEVELS_PER_BEACH
import io.github.realmrlogan.sandyclaws.progress.LevelId
import io.github.realmrlogan.sandyclaws.progress.Progress
import kotlin.math.max
import kotlin.math.roundToInt

// The map picture is 1600×1000 units.
private const val MAP_W = 1600f
private const val MAP_H = 1000f
private const val STONE = 124f             // touch size: neighbouring stones are at least 120 apart
private const val MARGIN = 70f             // units each side that may be cropped without touching a stone

/** One beach's map: the picture, with a button on each stepping stone. */
class MapView(c: Context, private val onPick: (LevelId) -> Unit) : ViewGroup(c) {
    private val pics = Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG)
    private val m = Matrix()
    private val starfish = resources.picture(R.drawable.starfish)
    private val here = resources.picture(R.drawable.cockle)
    private val stones = List(LEVELS_PER_BEACH) { StoneView(c, starfish, here).also(::addView) }
    private var beach = Beach.SANDY_SHORE
    private var pic: Bitmap? = null
    private var k = 1f // px per unit
    private var ox = 0f
    private var oy = 0f

    init {
        setWillNotDraw(false)
        clipChildren = false // the shell on the next stone sticks out above it
    }

    fun show(b: Beach, progress: Progress) {
        if (pic == null || b != beach) pic = resources.picture(b.map)
        beach = b
        val current = progress.current(b.ordinal)
        stones.forEachIndexed { n, stone ->
            val id = LevelId(b.ordinal, n)
            stone.show(n + 1, progress.isOpen(id), id == current, progress.feats(id))
            stone.setOnClickListener { if (progress.isOpen(id)) onPick(id) }
        }
        requestLayout()
        invalidate()
    }

    override fun onMeasure(ws: Int, hs: Int) {
        setMeasuredDimension(MeasureSpec.getSize(ws), MeasureSpec.getSize(hs))
    }

    override fun onLayout(changed: Boolean, l: Int, t: Int, r: Int, b: Int) {
        val w = (r - l).toFloat()
        val h = (b - t).toFloat()
        // Fill the screen, but never crop a stone: on squarer screens the sea and sand colours fill the rest.
        k = minOf(max(w / MAP_W, h / MAP_H), w / (MAP_W - 2 * MARGIN))
        ox = (w - MAP_W * k) / 2
        oy = (h - MAP_H * k) / 2
        val size = (STONE * k).roundToInt()
        val spec = MeasureSpec.makeMeasureSpec(size, MeasureSpec.EXACTLY)
        beach.stones.forEachIndexed { n, (x, y) ->
            val left = (ox + x * k).roundToInt() - size / 2
            val top = (oy + y * k).roundToInt() - size / 2
            stones[n].measure(spec, spec)
            stones[n].layout(left, top, left + size, top + size)
        }
    }

    override fun onDraw(c: Canvas) {
        val pic = pic ?: return
        if (oy > 0) {
            c.drawColor(pic.getPixel(pic.width / 2, pic.height - 4))
            c.save()
            c.clipRect(0f, 0f, width.toFloat(), height / 2f)
            c.drawColor(pic.getPixel(pic.width / 2, 3))
            c.restore()
        }
        val fit = MAP_W * k / pic.width
        m.setScale(fit, fit)
        m.postTranslate(ox, oy)
        c.drawBitmap(pic, m, pics)
    }
}

/** A stepping stone: its number, the starfish earned there, and a shell on the one to play next. The stone itself is in the map. */
class StoneView(c: Context, private val starfish: Bitmap, private val here: Bitmap) : View(c) {
    private val pics = Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG)
    private val text = Paint(Paint.ANTI_ALIAS_FLAG).apply { typeface = Fonts.display; textAlign = Paint.Align.CENTER }
    private val m = Matrix()
    private var number = 0
    private var open = false
    private var current = false
    private var feats = emptySet<Feat>()

    fun show(number: Int, open: Boolean, current: Boolean, feats: Set<Feat>) {
        this.number = number; this.open = open; this.current = current; this.feats = feats
        isClickable = open
        isFocusable = open
        contentDescription = when {
            !open -> "Level $number, locked"
            feats.isEmpty() -> "Level $number"
            else -> "Level $number, ${feats.size} of 3 starfish"
        }
        invalidate()
    }

    override fun onDraw(c: Canvas) {
        val u = width / STONE
        text.textSize = 52 * u
        text.color = Palette.INK
        text.alpha = if (open) 255 else 70 // locked: a faint number and no starfish
        c.drawText("$number", width / 2f, height / 2f + if (feats.isEmpty()) 17 * u else 8 * u, text)
        if (Feat.CLEAR in feats) Feat.entries.forEachIndexed { i, f ->
            pics.alpha = if (f in feats) 255 else 60
            sprite(c, starfish, width / 2f + (i - 1) * 32 * u, height / 2f + if (i == 1) 34 * u else 29 * u, 36 * u)
        }
        pics.alpha = 255
        if (current) sprite(c, here, width / 2f, 6 * u, 60 * u)
    }

    private fun sprite(c: Canvas, pic: Bitmap, x: Float, y: Float, size: Float) {
        m.setTranslate(-pic.width / 2f, -pic.height / 2f)
        m.postScale(size / pic.width, size / pic.width)
        m.postTranslate(x, y)
        c.drawBitmap(pic, m, pics)
    }
}
