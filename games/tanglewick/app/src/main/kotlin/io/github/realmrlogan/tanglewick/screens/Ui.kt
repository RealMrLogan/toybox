package io.github.realmrlogan.tanglewick.screens

import android.content.Context
import android.graphics.Canvas
import android.graphics.ColorFilter
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import android.graphics.drawable.StateListDrawable
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.TextView
import io.github.realmrlogan.gamekit.dp
import io.github.realmrlogan.gamekit.gameButton
import io.github.realmrlogan.tanglewick.scene.Atlas
import io.github.realmrlogan.tanglewick.scene.Sprite

const val INK = 0xFF2A1A3A.toInt(); const val CREAM = 0xFFFFF6DC.toInt()

/** The font is small for its size. */
const val TALLER = 1.2f

/** The look of everything that isn't the maze: frames and icons off the same sheet, in the same big pixels. */
object Ui {
    lateinit var atlas: Atlas; private set
    lateinit var font: Typeface; private set
    /** Screen pixels to one of the art's. */
    var k = 2; private set
    var roomy = false; private set // a tablet
    /** For icons that stand alone, which a tablet has room to draw bigger. */
    val big get() = if (roomy) k * 3 / 2 else k

    fun load(c: Context) {
        roomy = c.resources.configuration.smallestScreenWidthDp >= 600
        k = Math.round(2 * c.resources.displayMetrics.density).coerceAtLeast(1)
        if (::atlas.isInitialized) return
        atlas = Atlas(c.assets)
        font = Typeface.createFromAsset(c.assets, "fonts/Jersey15.ttf")
    }
}

enum class Look(val frame: String, val text: Int) { GOLD("gold", INK), GREEN("green", CREAM), PLUM("plum", CREAM), GREY("grey", INK) }

/** A frame off the sheet, stretched between its corners. */
class FrameDrawable(name: String, private val k: Int = Ui.k) : Drawable() {
    private val s = Ui.atlas["frame/$name"]; private val p = Paint().apply { isFilterBitmap = false }
    override fun draw(c: Canvas) = bounds.run { Ui.atlas.frame(c, s, left.toFloat(), top.toFloat(), right.toFloat(), bottom.toFloat(), k.toFloat(), p) }
    override fun setAlpha(a: Int) { p.alpha = a }
    override fun setColorFilter(f: ColorFilter?) { p.colorFilter = f }
    @Deprecated("Deprecated in Java") override fun getOpacity() = PixelFormat.TRANSLUCENT
}

class SpriteDrawable(private val s: Sprite, private val k: Int = Ui.k) : Drawable() {
    private val p = Paint().apply { isFilterBitmap = false }
    init { setBounds(0, 0, intrinsicWidth, intrinsicHeight) }
    override fun getIntrinsicWidth() = s.w * k
    override fun getIntrinsicHeight() = s.h * k
    override fun draw(c: Canvas) = Ui.atlas.middle(c, s, bounds.exactCenterX(), bounds.exactCenterY(), k.toFloat(), p)
    override fun setAlpha(a: Int) { p.alpha = a }
    override fun setColorFilter(f: ColorFilter?) { p.colorFilter = f }
    @Deprecated("Deprecated in Java") override fun getOpacity() = PixelFormat.TRANSLUCENT
}

fun label(c: Context, s: String, sp: Float, color: Int = INK) = TextView(c).apply {
    text = s; textSize = sp * TALLER; typeface = Ui.font; setTextColor(color); gravity = Gravity.CENTER; includeFontPadding = false
}

/** A button with an [icon] off the sheet. With no [label], [says] names it for screen readers. */
fun pixelButton(c: Context, label: String, look: Look, icon: String? = null, says: String = label, sp: Float = if (Ui.roomy) 26f else 20f, iconK: Int = if (label.isEmpty()) Ui.big else Ui.k, onClick: () -> Unit): Button =
    gameButton(c, label, Ui.font, says, sp * TALLER, onClick).apply { dress(look, icon, iconK) }

fun Button.dress(look: Look, icon: String? = null, iconK: Int = if (text.isEmpty()) Ui.big else Ui.k) {
    val down = Ui.atlas.find("frame/${look.frame}_down")
    background = StateListDrawable().apply { if (down != null) addState(intArrayOf(android.R.attr.state_pressed), FrameDrawable("${look.frame}_down")); addState(intArrayOf(), FrameDrawable(look.frame)) }
    setTextColor(look.text)
    val d = icon?.let { SpriteDrawable(Ui.atlas[it], iconK) }
    setCompoundDrawables(d, null, null, null)
    compoundDrawablePadding = if (text.isEmpty()) 0 else context.dp(8)
    gravity = Gravity.CENTER
    if (text.isEmpty()) { onlyIcon(d?.intrinsicWidth ?: 0, width); removeOnLayoutChangeListener(middle); addOnLayoutChangeListener(middle) } else setPadding(context.dp(14), 0, context.dp(14), Ui.k * 3)
}

/** Keeps the icon of a button without words in its middle: Android would leave it at the left. */
private val middle = View.OnLayoutChangeListener { v, l, _, r, _, _, _, _, _ -> if ((v as Button).text.isEmpty()) v.onlyIcon(v.compoundDrawables[0]?.bounds?.width() ?: 0, r - l) }
private fun Button.onlyIcon(icon: Int, wide: Int) { val side = ((wide - icon) / 2).coerceAtLeast(0); if (paddingLeft != side || paddingRight != 0) setPadding(side, 0, 0, Ui.k * 3) }
