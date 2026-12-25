package io.github.realmrlogan.toybox.ui

import android.app.Activity
import android.content.Context
import android.content.res.AssetManager
import android.content.res.ColorStateList
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import io.github.realmrlogan.toybox.R

/** A dark, quiet ground that lets the games' own pictures bring the colour, with one accent for what to press. */
object Palette {
    const val GROUND = 0xFF17131F.toInt()       // also in themes.xml
    const val SURFACE = 0xFF241E30.toInt()      // cards, the navigation
    const val RAISED = 0xFF362D47.toInt()       // buttons and chips on a card
    const val LINE = 0xFF43394F.toInt()
    const val TEXT = 0xFFF7F4FB.toInt()
    const val TEXT_SOFT = 0xFFBDB3CC.toInt()    // 8:1 on SURFACE
    const val ACCENT = 0xFFFFD84D.toInt()       // the main action, what's selected, progress; also in themes.xml
    const val ON_ACCENT = GROUND
    const val DANGER = 0xFFFF8080.toInt()
    const val DANGER_FILL = 0xFF4A2430.toInt()
    const val GOOD = 0xFF6FDCA5.toInt()

    /** Colours a game without a picture gets behind its initial, picked by package name. */
    private val TILES = intArrayOf(0xFF3E6FB0.toInt(), 0xFFA8466B.toInt(), 0xFF6A54B8.toInt(), 0xFFB0632E.toInt(),
        0xFF2F8570.toInt(), 0xFF8A6A1F.toInt())

    fun tileFor(pkg: String) = TILES[Math.floorMod(pkg.hashCode(), TILES.size)]
}

/** Rubik (variable), bundled under assets/fonts. */
object Fonts {
    lateinit var regular: Typeface
    lateinit var medium: Typeface
    lateinit var bold: Typeface

    fun load(assets: AssetManager) {
        if (::regular.isInitialized) return
        fun rubik(weight: Int) = Typeface.Builder(assets, "fonts/Rubik.ttf").setFontVariationSettings("'wght' $weight").build()
        bold = rubik(700)
        medium = rubik(500)
        regular = rubik(400)
    }
}

/** Draws behind the system bars on every version; Android 15 does this by default, older ones need asking. */
@Suppress("DEPRECATION")
fun Activity.drawEdgeToEdge() = window.setDecorFitsSystemWindows(false)

fun Context.dp(value: Number) = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, value.toFloat(), resources.displayMetrics).toInt()

/** Room for the navigation at the side, and for cards in two columns. */
internal val Context.wide get() = resources.configuration.screenWidthDp >= 600

/** A rounded fill, with an outline if [line] is set. */
fun Context.surface(fill: Int, radiusDp: Int, line: Int? = null) = GradientDrawable().apply {
    cornerRadius = dp(radiusDp).toFloat()
    setColor(fill)
    line?.let { setStroke(dp(1), it) }
}

/** [surface] that lights up under a finger. */
fun Context.pressable(fill: Int, radiusDp: Int, line: Int? = null): Drawable =
    RippleDrawable(ColorStateList.valueOf(0x33FFFFFF), surface(fill, radiusDp, line), surface(Palette.TEXT, radiusDp))

fun Context.text(value: CharSequence, sizeSp: Int, face: Typeface = Fonts.regular, color: Int = Palette.TEXT) =
    TextView(this).apply {
        text = value
        setTextSize(TypedValue.COMPLEX_UNIT_SP, sizeSp.toFloat())
        typeface = face
        setTextColor(color)
        includeFontPadding = false
    }

fun Context.title(value: CharSequence, sizeSp: Int, color: Int = Palette.TEXT) =
    text(value, sizeSp, Fonts.bold, color).apply { setAccessibilityHeading(true) }

/** Longer reading text, with room between the lines. */
fun Context.prose(value: CharSequence, sizeSp: Int = 16, color: Int = Palette.TEXT_SOFT) =
    text(value, sizeSp, color = color).apply { setLineSpacing(0f, 1.35f) }

fun Context.icon(res: Int, sizeDp: Int, tint: Int = Palette.TEXT) = ImageView(this).apply {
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

fun Context.column(gapDp: Int = 0, vararg children: View) = LinearLayout(this).apply {
    orientation = LinearLayout.VERTICAL
    if (gapDp > 0) {
        dividerDrawable = GradientDrawable().apply { setSize(0, dp(gapDp)) }
        showDividers = LinearLayout.SHOW_DIVIDER_MIDDLE
    }
    children.forEach { addView(it) }
}

enum class ButtonStyle(val fill: Int, val ink: Int) {
    /** The one thing to do here. */
    MAIN(Palette.ACCENT, Palette.ON_ACCENT),
    PLAIN(Palette.RAISED, Palette.TEXT),
    /** Deletes something. */
    DANGER(Palette.DANGER_FILL, Palette.DANGER),
}

/** A button with a label. Without [onClick] it's switched off, and only says what is going on. */
fun Context.button(label: String, iconRes: Int? = null, style: ButtonStyle = ButtonStyle.PLAIN, heightDp: Int = 48,
                   says: String = label, onClick: (() -> Unit)?) = row(8).apply {
    gravity = Gravity.CENTER
    val ink = if (onClick != null) style.ink else Palette.TEXT_SOFT
    background = if (onClick != null) pressable(style.fill, 14) else surface(Palette.SURFACE, 14, Palette.LINE)
    setPadding(dp(18), 0, dp(20), 0)
    minimumHeight = dp(heightDp)
    iconRes?.let { addView(icon(it, 20, ink)) }
    addView(text(label, if (heightDp >= 56) 18 else 16, Fonts.medium, ink).apply { maxLines = 1 })
    contentDescription = says
    isEnabled = onClick != null
    isFocusable = isEnabled
    if (onClick != null) setOnClickListener { onClick() }
}

/** A round button with only an icon; [says] is what a screen reader calls it. */
fun Context.iconButton(iconRes: Int, says: String, tint: Int = Palette.TEXT, fill: Int = Palette.SURFACE, onClick: () -> Unit) =
    row(0, icon(iconRes, 22, tint)).apply {
        gravity = Gravity.CENTER
        background = pressable(fill, 24)
        minimumWidth = dp(48)
        minimumHeight = dp(48)
        contentDescription = says
        setOnClickListener { onClick() }
    }

/** A line in a list of settings or actions: icon, label, a note under it, and an arrow or [end]. */
fun Context.actionRow(iconRes: Int, label: String, note: String, ink: Int = Palette.TEXT,
                      end: View = icon(R.drawable.ic_next, 20, Palette.TEXT_SOFT), onClick: () -> Unit) = row(16).apply {
    background = pressable(Palette.SURFACE, 16)
    setPadding(dp(16), dp(14), dp(16), dp(14))
    minimumHeight = dp(64)
    addView(icon(iconRes, 24, ink))
    addView(column(5, text(label, 16, Fonts.medium, ink), prose(note, 14)).lp(0, weight = 1f))
    addView(end)
    contentDescription = "$label. $note"
    setOnClickListener { onClick() }
}

fun <T : View> T.lp(width: Int = ViewGroup.LayoutParams.MATCH_PARENT, height: Int = ViewGroup.LayoutParams.WRAP_CONTENT,
                    weight: Float = 0f) = apply { layoutParams = LinearLayout.LayoutParams(width, height, weight) }
