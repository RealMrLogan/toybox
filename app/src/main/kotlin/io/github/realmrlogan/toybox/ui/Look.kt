package io.github.realmrlogan.toybox.ui

import android.app.Activity
import android.content.Context
import android.content.res.AssetManager
import android.graphics.Canvas
import android.graphics.ColorFilter
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.LayerDrawable
import android.graphics.drawable.StateListDrawable
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView

/** "Toy box" palette from the design canvas: ink outlines, hard shadows, one ground colour per tab. */
object Palette {
    const val INK = 0xFF17121F.toInt()
    const val INK_SOFT = 0xFF2E2640.toInt()     // inactive tab, dark panels
    const val TEXT_SOFT = 0xFF3D3350.toInt()    // secondary text on light fills (8:1 on yellow)
    const val LABEL = 0xFF5A4E6E.toInt()        // small caps labels (5:1+ on white)
    const val ON_DARK_SOFT = 0xFFC9C2D9.toInt() // secondary text on INK
    const val WHITE = 0xFFFFFFFF.toInt()
    const val YELLOW = 0xFFFFE45C.toInt()       // My games ground
    const val MINT = 0xFF8BE8C8.toInt()         // Get games ground
    const val PINK = 0xFFFF5C8A.toInt()         // play, badges
    const val PURPLE = 0xFF6B3FD8.toInt()       // "new games" strip, put away
    const val GREEN = 0xFF1E9E5A.toInt()        // online dot
    const val PALE = 0xFFF4EFFF.toInt()         // put-away tile fill
    const val GREY = 0xFFE4DEEF.toInt()         // offline sticker, disabled
    const val GREY_INK = 0xFF8E83A3.toInt()     // dashed outlines on pale fills

    /** Tile colours a game without its own icon gets, picked by package name. */
    val TILES = intArrayOf(0xFF8FD3FF.toInt(), 0xFFFF9EBB.toInt(), 0xFFB9A4FF.toInt(), 0xFFFFB86B.toInt(),
        WHITE, 0xFFFFD166.toInt()) // no mint: it would vanish on the Get games ground

    fun tileFor(pkg: String) = TILES[Math.floorMod(pkg.hashCode(), TILES.size)]
}

/** Lilita One for display; Nunito (variable) for everything else. Bundled under assets/fonts. */
object Fonts {
    lateinit var display: Typeface
    lateinit var body: Typeface     // Nunito 800
    lateinit var heavy: Typeface    // Nunito 900

    fun load(assets: AssetManager) {
        if (::display.isInitialized) return
        display = Typeface.createFromAsset(assets, "fonts/LilitaOne.ttf")
        fun nunito(weight: Int) = Typeface.Builder(assets, "fonts/Nunito.ttf").setFontVariationSettings("'wght' $weight").build()
        body = nunito(800)
        heavy = nunito(900)
    }
}

/** Draws behind the system bars on every version; Android 15 does this by default, 13–14 need asking. */
@Suppress("DEPRECATION")
fun Activity.drawEdgeToEdge() = window.setDecorFitsSystemWindows(false)

fun Context.dp(value: Number) = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, value.toFloat(), resources.displayMetrics).toInt()

val SHADOW_DP = 4

/**
 * The house shape: a fill with a thick ink outline and a hard ink shadow down-right.
 * When pressed, the face drops onto its shadow. Views using it need [SHADOW_DP] extra padding right and bottom.
 */
fun Context.chunky(fill: Int, radiusDp: Int, shadowDp: Int = SHADOW_DP, dashed: Boolean = false,
                   outline: Int = Palette.INK, pressable: Boolean = true): Drawable {
    val r = dp(radiusDp).toFloat()
    val s = dp(shadowDp)
    fun face() = GradientDrawable().apply {
        cornerRadius = r
        setColor(fill)
        if (dashed) setStroke(dp(3), outline, dp(9).toFloat(), dp(6).toFloat()) else setStroke(dp(3), outline)
    }
    fun layered(pressed: Boolean): Drawable {
        if (s == 0) return face()
        val shadow = GradientDrawable().apply { cornerRadius = r; setColor(Palette.INK) }
        return LayerDrawable(arrayOf(shadow, face())).apply {
            setLayerInset(0, s, s, 0, 0)
            if (pressed) setLayerInset(1, s, s, 0, 0) else setLayerInset(1, 0, 0, s, s)
        }
    }
    if (!pressable) return layered(false)
    return StateListDrawable().apply {
        addState(intArrayOf(android.R.attr.state_pressed), layered(true))
        addState(intArrayOf(), layered(false))
    }
}

/** A tab's ground: flat colour with a faint ink dot grid. */
class DotsDrawable(private val ctx: Context, private val ground: Int) : Drawable() {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x1717121F }
    override fun draw(canvas: Canvas) {
        canvas.drawColor(ground)
        val step = ctx.dp(22).toFloat()
        val r = ctx.dp(2).toFloat()
        var y = step / 2
        while (y < bounds.height()) {
            var x = step / 2
            while (x < bounds.width()) { canvas.drawCircle(x, y, r, paint); x += step }
            y += step
        }
    }
    override fun setAlpha(alpha: Int) {}
    override fun setColorFilter(colorFilter: ColorFilter?) {}
    @Deprecated("Deprecated in Java")
    override fun getOpacity() = PixelFormat.OPAQUE
}

fun Context.text(value: CharSequence, sizeSp: Int, face: Typeface = Fonts.body, color: Int = Palette.INK) =
    TextView(this).apply {
        text = value
        setTextSize(TypedValue.COMPLEX_UNIT_SP, sizeSp.toFloat())
        typeface = face
        setTextColor(color)
        includeFontPadding = false
    }

fun Context.title(value: CharSequence, sizeSp: Int, color: Int = Palette.INK) =
    text(value, sizeSp, Fonts.display, color).apply { isFocusable = false; setAccessibilityHeading(true) }

fun Context.icon(res: Int, sizeDp: Int, tint: Int = Palette.INK) = ImageView(this).apply {
    setImageResource(res)
    setColorFilter(tint)
    importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
    layoutParams = LinearLayout.LayoutParams(dp(sizeDp), dp(sizeDp))
}

fun Context.row(gapDp: Int = 0, vararg children: View) = LinearLayout(this).apply {
    orientation = LinearLayout.HORIZONTAL
    gravity = Gravity.CENTER_VERTICAL
    if (gapDp > 0) {
        dividerDrawable = GradientDrawable().apply { setSize(dp(gapDp), 0) }
        showDividers = LinearLayout.SHOW_DIVIDER_MIDDLE
    }
    children.forEach { addView(it) }
}

fun Context.column(gapDp: Int = 0) = LinearLayout(this).apply {
    orientation = LinearLayout.VERTICAL
    if (gapDp > 0) {
        dividerDrawable = GradientDrawable().apply { setSize(0, dp(gapDp)) }
        showDividers = LinearLayout.SHOW_DIVIDER_MIDDLE
    }
}

/** A chunky pill button: icon + label, ≥56dp tall. [fill] null = disabled look. */
fun Context.pill(label: String, iconRes: Int?, fill: Int?, textColor: Int = Palette.INK, heightDp: Int = 64,
                 sizeSp: Int = 22, onClick: (() -> Unit)?): LinearLayout {
    val enabled = fill != null && onClick != null
    return row(8).apply {
        gravity = Gravity.CENTER
        background = if (fill != null) chunky(fill, 22) else chunky(Palette.GREY, 22, shadowDp = 0, dashed = true,
            outline = Palette.GREY_INK, pressable = false)
        val s = if (fill != null) dp(SHADOW_DP) else 0
        setPadding(dp(18), 0, dp(18) + s, s)
        minimumHeight = dp(heightDp)
        val color = if (enabled) textColor else Palette.TEXT_SOFT
        iconRes?.let { addView(icon(it, 24, color)) }
        addView(text(label, sizeSp, Fonts.display, color))
        contentDescription = label
        isClickable = enabled
        isFocusable = enabled
        isEnabled = enabled
        if (enabled) setOnClickListener { onClick!!() }
    }
}

fun View.lp(width: Int = ViewGroup.LayoutParams.MATCH_PARENT, height: Int = ViewGroup.LayoutParams.WRAP_CONTENT,
            weight: Float = 0f) = apply { layoutParams = LinearLayout.LayoutParams(width, height, weight) }
