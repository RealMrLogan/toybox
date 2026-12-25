package io.github.realmrlogan.flapjack

import android.content.res.AssetManager
import android.graphics.Color
import android.content.Context
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.LayerDrawable
import android.graphics.drawable.StateListDrawable
import android.widget.Button

/** "Dusk Arcade" palette, from the design canvas. Cosmetic colours live in the catalog, not here. */
object Palette {
    const val SKY = 0xFF2B2360.toInt()
    const val HILL_FAR = 0xFF33296E.toInt()
    const val HILL_NEAR = 0xFF3B3080.toInt()
    const val INK = 0xFF1B1636.toInt()          // ground, darkest panels, text on light buttons
    const val LINE = 0xFF4A3F8F.toInt()         // borders, ground edge
    const val SCREEN = 0xFF1F1947.toInt()       // cosmetics screen background
    const val PANEL = 0xFF241D52.toInt()
    const val PANEL_SHADOW = 0xFF15112E.toInt()
    const val QUIET = 0xFF2E2766.toInt()        // disabled / quiet button fill
    const val CORAL = 0xFFFF8A5B.toInt()
    const val CORAL_SHADOW = 0xFFC9623A.toInt()
    const val SUN = 0xFFFFD166.toInt()
    const val SUN_DEEP = 0xFFF4B740.toInt()
    const val MINT = 0xFF6FD6A8.toInt()
    const val MUTED = 0xFFC9C3F0.toInt()        // secondary text; 4.5:1+ on every dark fill above
    const val MOON = 0xFFF6E7C1.toInt()
    const val WHITE = Color.WHITE
    const val DIM = 0x9E120E28.toInt()          // run-over overlay, rgba(18,14,40,.62)
}

/** Fredoka for display, Nunito for body. Variable fonts in assets/fonts, trimmed to Latin and the weights used. */
object Fonts {
    lateinit var display: Typeface      // Fredoka 600: buttons, numbers
    lateinit var displayBold: Typeface  // Fredoka 700: titles, score
    lateinit var body: Typeface         // Nunito 700
    lateinit var bodyHeavy: Typeface    // Nunito 800: small caps labels

    fun load(assets: AssetManager) {
        if (::display.isInitialized) return
        fun font(file: String, weight: Int) =
            Typeface.Builder(assets, "fonts/$file").setFontVariationSettings("'wght' $weight").build()
        display = font("Fredoka.ttf", 600)
        displayBold = font("Fredoka.ttf", 700)
        body = font("Nunito.ttf", 700)
        bodyHeavy = font("Nunito.ttf", 800)
    }
}

/** Width of the ink outline round text that sits straight on a background, as a fraction of the text size. */
const val TEXT_OUTLINE = 0.14f

/** Pill button looks from the design. [shadow] is the solid "lip" under the button; 0 = flat. */
enum class ButtonStyle(val fill: Int, val text: Int, val stroke: Int, val shadow: Int) {
    PRIMARY(Palette.CORAL, Palette.INK, 0, Palette.CORAL_SHADOW),
    SECONDARY(Palette.PANEL, Palette.WHITE, Palette.LINE, Palette.PANEL_SHADOW),
    TAB_ON(Palette.CORAL, Palette.INK, 0, 0),
    TAB_OFF(Color.TRANSPARENT, Palette.MUTED, Palette.LINE, 0),
    EQUIPPED(Color.TRANSPARENT, Palette.MINT, Palette.MINT, 0),
    LOCKED(Palette.QUIET, Palette.MUTED, 0, 0),
}

/** Height of the solid lip under a pill of this style, in px. */
fun Context.pillLip(style: ButtonStyle) = if (style.shadow != 0) dp(5) else 0

/** The pill background for [style]; works on any View (ImageButton tabs too). Pressed: the face drops onto its lip. */
fun Context.pillBackground(style: ButtonStyle): Drawable {
    val lip = pillLip(style)
    val radius = 999f * resources.displayMetrics.density // clamps to a full pill
    fun face() = GradientDrawable().apply {
        cornerRadius = radius
        setColor(style.fill)
        if (style.stroke != 0) setStroke(dp(2), style.stroke)
    }
    fun layered(pressed: Boolean): LayerDrawable {
        val shadow = GradientDrawable().apply { cornerRadius = radius; setColor(style.shadow) }
        return LayerDrawable(arrayOf(shadow, face())).apply {
            setLayerInset(0, 0, lip, 0, 0)
            if (pressed) setLayerInset(1, 0, lip, 0, 0) else setLayerInset(1, 0, 0, 0, lip)
        }
    }
    return if (lip == 0) face() else StateListDrawable().apply {
        addState(intArrayOf(android.R.attr.state_pressed), layered(pressed = true))
        addState(intArrayOf(), layered(pressed = false))
    }
}

/** Restyles a platform Button as a design pill. */
fun Button.pill(style: ButtonStyle, textSp: Float = 22f) {
    val lip = context.pillLip(style)
    background = context.pillBackground(style)
    stateListAnimator = null // drop Material's elevation shadow
    isAllCaps = false
    typeface = Fonts.display
    textSize = textSp
    setTextColor(style.text)
    setPadding(context.dp(24), 0, context.dp(24), lip)
}
