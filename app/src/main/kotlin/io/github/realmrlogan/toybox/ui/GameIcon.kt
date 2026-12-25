package io.github.realmrlogan.toybox.ui

import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.drawable.AdaptiveIconDrawable
import android.view.View
import android.widget.FrameLayout
import io.github.realmrlogan.toybox.Toybox
import io.github.realmrlogan.toybox.library.Game
import io.github.realmrlogan.toybox.store.Store

/** How round an icon's corners are, as a part of its width. */
const val ICON_CORNER = 0.22f

private val GREY = ColorMatrixColorFilter(ColorMatrix().apply { setSaturation(0f) })

/** A picture that fills its view, cropped to fit, with round corners. Takes no room of its own. */
open class RoundedPicture(context: Context, var corner: Float) : View(context) {
    /** Drawn without colour: a game that can't be played right now. */
    var grey = false
        set(value) { field = value; paint.colorFilter = if (value) GREY else null; invalidate() }

    var bitmap: Bitmap? = null
        set(value) {
            field = value
            paint.shader = value?.let { BitmapShader(it, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP) }
            fitShader()
            invalidate()
        }

    protected val box = RectF()
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val empty = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Palette.SURFACE }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        fun given(spec: Int) = if (MeasureSpec.getMode(spec) == MeasureSpec.EXACTLY) MeasureSpec.getSize(spec) else 0
        setMeasuredDimension(given(widthMeasureSpec), given(heightMeasureSpec))
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        box.set(0f, 0f, w.toFloat(), h.toFloat())
        fitShader()
    }

    private fun fitShader() {
        val b = bitmap ?: return
        val scale = maxOf(box.width() / b.width, box.height() / b.height)
        paint.shader.setLocalMatrix(Matrix().apply {
            setScale(scale, scale)
            postTranslate((box.width() - b.width * scale) / 2, (box.height() - b.height * scale) / 2)
        })
    }

    override fun onDraw(canvas: Canvas) = canvas.drawRoundRect(box, corner, corner, if (bitmap == null) empty else paint)
}

/** A game's picture as a rounded square: its store icon, else its launcher icon, else its first letter. */
class GameIcon(context: Context, private val game: Game, private val sizePx: Int) : RoundedPicture(context, sizePx * ICON_CORNER) {
    private var letter = false
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    private val edge = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = context.dp(1).toFloat()
        color = 0x2EFFFFFF // so that a dark icon doesn't melt into the ground
    }

    init {
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
        val url = game.listing?.iconUrl
        if (url == null) useOwn()
        else Toybox.of(context).images.show(url, sizePx) { if (it != null) bitmap = it else useOwn() }
    }

    private fun useOwn() {
        bitmap = if (game.installed?.archived == false) context.launcherIcon(game.packageName, sizePx) else null
        letter = bitmap == null
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) = setMeasuredDimension(sizePx, sizePx)

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (letter) {
            fill.color = if (grey) Palette.SURFACE else Palette.tileFor(game.packageName)
            canvas.drawRoundRect(box, corner, corner, fill)
            fill.color = Palette.TEXT
            fill.typeface = Fonts.bold
            fill.textAlign = Paint.Align.CENTER
            fill.textSize = box.width() * 0.45f
            canvas.drawText(game.name.take(1).uppercase(), box.centerX(), box.centerY() - (fill.ascent() + fill.descent()) / 2, fill)
        }
        val half = edge.strokeWidth / 2
        canvas.drawRoundRect(half, half, box.right - half, box.bottom - half, corner - half, corner - half, edge)
    }
}

/** The game's own launcher icon as a full square, or null when it has none. */
private fun Context.launcherIcon(pkg: String, sizePx: Int): Bitmap? {
    val drawable = try {
        @Suppress("DEPRECATION") val app = packageManager.getApplicationInfo(pkg, 0)
        if (app.icon == 0) return null
        packageManager.getApplicationIcon(app)
    } catch (e: PackageManager.NameNotFoundException) {
        return null
    }
    val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    if (drawable is AdaptiveIconDrawable) {
        // Its layers are half as big again as what shows; draw them without the launcher's own mask.
        val extra = (sizePx * AdaptiveIconDrawable.getExtraInsetFraction()).toInt()
        listOfNotNull(drawable.background, drawable.foreground).forEach {
            it.setBounds(-extra, -extra, sizePx + extra, sizePx + extra)
            it.draw(canvas)
        }
    } else {
        canvas.drawColor(Palette.tileFor(pkg))
        drawable.setBounds(0, 0, sizePx, sizePx)
        drawable.draw(canvas)
    }
    return bitmap
}

/** The game's icon under its progress veil. While the game is busy it's grey; [onBusy] hears about it too. */
fun Context.liveIcon(game: Game, store: Store, sizeDp: Int, veils: Veils, away: Boolean = false, onBusy: (Boolean) -> Unit = {}) =
    FrameLayout(this).apply {
        val size = dp(sizeDp)
        val picture = GameIcon(context, game, size)
        if (away) picture.alpha = 0.6f
        val veil = ProgressVeil(context)
        veil.onBusy = { busy ->
            picture.grey = busy || away
            onBusy(busy)
        }
        addView(picture, FrameLayout.LayoutParams(size, size))
        addView(veil, FrameLayout.LayoutParams(size, size))
        veils.add(game.packageName, veil)
        veil.show(store.events.progress[game.packageName])
        lp(size, size)
    }
