package io.github.realmrlogan.flapjack.menu

import android.content.Intent
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.FrameLayout
import android.widget.LinearLayout
import io.github.realmrlogan.flapjack.ButtonStyle
import io.github.realmrlogan.flapjack.Fonts
import io.github.realmrlogan.flapjack.FlapjackActivity
import io.github.realmrlogan.flapjack.Icon
import io.github.realmrlogan.flapjack.leadingIcon
import io.github.realmrlogan.flapjack.Palette
import io.github.realmrlogan.flapjack.cosmetics.CoinBalance
import io.github.realmrlogan.flapjack.cosmetics.CosmeticsActivity
import io.github.realmrlogan.flapjack.cosmetics.PrefsProfileStore
import io.github.realmrlogan.flapjack.cosmetics.Shop
import io.github.realmrlogan.flapjack.Slot
import io.github.realmrlogan.flapjack.cosmetics.SpriteView
import io.github.realmrlogan.gamekit.dp
import io.github.realmrlogan.gamekit.exitToToybox
import io.github.realmrlogan.flapjack.Outfit
import io.github.realmrlogan.flapjack.drawFlapjack
import io.github.realmrlogan.flapjack.pill
import io.github.realmrlogan.flapjack.run.GameActivity
import kotlin.math.roundToInt

// Menu design sizes in dp (1280×800 tablet).
private const val BUTTONS_W = 360f
private const val BUTTONS_H = 84f + 16f + 68f + 16f + 60f
private const val GAP = 40f                   // tagline → buttons (one column) or head → buttons (two columns)
private const val MIN_BUTTON_K = 56f / 60f    // keeps the smallest button (Exit, 60) at 56 dp
private const val MIN_ONE_COLUMN_K = 0.6f     // below this the head is too small; go side by side
private const val MIN_K = 0.1f                 // tiny windows: shrink, never negative (negative sizes break layout)

/** [k] scales the head (character, title, tagline); [buttonK] the buttons. */
class MenuFit(val k: Float, val buttonK: Float, val twoColumns: Boolean)

/**
 * Fits the menu into [availW]×[availH] dp (above the ground). [reserve] dp at the top is kept clear for the coin
 * balance wherever it could collide: both ends of a portrait column (so it stays centred), the button column in
 * two-column mode. [headW]×[headH] is the head at design size.
 */
fun fitMenu(availW: Float, availH: Float, reserve: Float, portrait: Boolean, headW: Float, headH: Float): MenuFit {
    val h1 = availH - if (portrait) 2 * reserve else 0f
    var k1 = h1 / (headH + GAP + BUTTONS_H)
    if (k1 < MIN_BUTTON_K) k1 = (h1 - BUTTONS_H * MIN_BUTTON_K) / (headH + GAP)
    k1 = minOf(k1, availW / headW, 1f).coerceAtLeast(MIN_K)
    if (portrait || k1 >= MIN_ONE_COLUMN_K) return MenuFit(k1, maxOf(k1, MIN_BUTTON_K), false)
    val k2 = minOf(availH / headH, (availW - BUTTONS_W * MIN_BUTTON_K) / (headW + GAP), 1f).coerceAtLeast(MIN_K)
    return if (k2 > k1) MenuFit(k2, MIN_BUTTON_K, true) else MenuFit(k1, MIN_BUTTON_K, false)
}

class MenuActivity : FlapjackActivity() {
    private lateinit var backdrop: MenuBackdrop
    private lateinit var flapjack: SpriteView
    private lateinit var coins: CoinBalance
    private lateinit var title: OutlinedText
    private lateinit var tagline: OutlinedText
    private lateinit var buttons: LinearLayout
    private lateinit var column: LinearLayout
    private var outfit: Outfit? = null
    private var headW = 0f
    private var headH = 0f
    private var fitW = -1
    private var fitH = -1
    private var leaving = false // a double tap on Play would otherwise open two games

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        backdrop = MenuBackdrop(this)
        coins = CoinBalance(this)
        // Drawn relative to the view height (176 dp at design size), so it scales with the column.
        flapjack = SpriteView(this) { c, p ->
            val u = height / 176f // px per design dp: the view is 176 dp tall at design size
            outfit?.let { drawFlapjack(c, width / 2f, height - 60 * u, 52 * u, -12f, it, false, p) }
        }
        title = OutlinedText(this).apply {
            text = "Flapjack"; typeface = Fonts.displayBold; size(128f); setTextColor(Palette.WHITE)
            letterSpacing = -0.016f; includeFontPadding = false
        }
        tagline = OutlinedText(this).apply { text = "Tap. Fly. Collect."; typeface = Fonts.bodyHeavy; size(22f); setTextColor(Palette.WHITE) }
        // Head size at design scale, measured once before any scaling.
        val d = resources.displayMetrics.density
        val any = View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED)
        title.measure(any, any); tagline.measure(any, any)
        headW = maxOf(136f, title.measuredWidth / d, tagline.measuredWidth / d)
        headH = 176f + 4f + title.measuredHeight / d + 12f + tagline.measuredHeight / d

        val head = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            // Tall enough for the highest hat, so the layout doesn't jump when a hat is equipped.
            addView(flapjack, LinearLayout.LayoutParams(dp(136), dp(176)).apply { bottomMargin = dp(4) })
            addView(title, LinearLayout.LayoutParams(-2, -2))
            addView(tagline, LinearLayout.LayoutParams(-2, -2).apply { topMargin = dp(12) })
        }
        buttons = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            addView(button("Play", ButtonStyle.PRIMARY, 34f) { open(GameActivity::class.java) }
                .apply { leadingIcon(Icon.PLAY, 32) })
            addView(button("Cosmetics", ButtonStyle.SECONDARY, 26f) { open(CosmeticsActivity::class.java) })
            addView(button("Exit", ButtonStyle.SECONDARY, 22f) { exitToToybox() })
        }
        column = LinearLayout(this).apply {
            gravity = Gravity.CENTER
            addView(head, LinearLayout.LayoutParams(-2, -2))
            addView(buttons, LinearLayout.LayoutParams(-2, -2))
        }
        setContentView(object : FrameLayout(this) {
            override fun onMeasure(ws: Int, hs: Int) {
                fit(MeasureSpec.getSize(ws), MeasureSpec.getSize(hs))
                super.onMeasure(ws, hs)
            }
        }.apply {
            addView(backdrop)
            addView(column, FrameLayout.LayoutParams(-1, -1))
            addView(coins, FrameLayout.LayoutParams(-2, -2, Gravity.TOP or Gravity.END).apply { topMargin = dp(28); marginEnd = dp(32) })
        })
    }

    /** Sizes the menu for a [wPx]×[hPx] screen; runs inside measure, only when the size changes. */
    private fun fit(wPx: Int, hPx: Int) {
        if (wPx == fitW && hPx == fitH) return
        fitW = wPx; fitH = hPx
        val d = resources.displayMetrics.density
        fun px(v: Float) = (v * d).roundToInt()
        val w = wPx / d
        val h = hPx / d
        val ground = minOf(96f, h * 0.12f) // the backdrop's ground band is 96/800 of the height
        val reserve = 88f                  // coin balance: 28 top + ~52 tall + 8
        val portrait = h > w
        val f = fitMenu(w - 48f, h - ground, reserve, portrait, headW, headH)
        val k = f.k
        val bk = f.buttonK

        (column.layoutParams as FrameLayout.LayoutParams).apply {
            topMargin = if (portrait) px(reserve) else 0
            bottomMargin = px(ground + if (portrait) reserve else 0f)
        }
        column.orientation = if (f.twoColumns) LinearLayout.HORIZONTAL else LinearLayout.VERTICAL
        (flapjack.layoutParams as LinearLayout.LayoutParams).apply { width = px(136 * k); height = px(176 * k); bottomMargin = px(4 * k) }
        title.size(128 * k)
        tagline.size(maxOf(22 * k, 16f)) // never too small to read
        (tagline.layoutParams as LinearLayout.LayoutParams).apply {
            topMargin = px(12 * k)
            bottomMargin = if (f.twoColumns) 0 else px(GAP * k)
        }
        (buttons.layoutParams as LinearLayout.LayoutParams).apply {
            marginStart = if (f.twoColumns) px(GAP * k) else 0
            topMargin = if (f.twoColumns) px(reserve / 2) else 0 // centred in the space below the coin balance
        }
        for (i in 0 until buttons.childCount) {
            val btn = buttons.getChildAt(i) as Button
            btn.textSize = (btn.tag as Float) * bk
            (btn.layoutParams as LinearLayout.LayoutParams).apply {
                width = px(BUTTONS_W * bk)
                height = px(BUTTON_H[i] * bk)
                topMargin = if (i == 0) 0 else px(16 * bk)
            }
        }
    }

    private fun open(screen: Class<*>) {
        if (leaving) return
        leaving = true
        startActivity(Intent(this, screen))
    }

    override fun onResume() {
        super.onResume()
        leaving = false
        // Re-read: a run or a purchase may have changed the profile.
        val shop = Shop(PrefsProfileStore(this))
        coins.show(shop.coins, shop.equipped(Slot.COIN))
        val bg = shop.equipped(Slot.BACKGROUND)
        val obs = shop.equipped(Slot.OBSTACLE)
        backdrop.setLooks(bg, obs)
        outfit = Outfit(shop::equipped)
        flapjack.invalidate()
    }

    private fun button(label: String, style: ButtonStyle, sp: Float, onClick: () -> Unit) = Button(this).apply {
        text = label
        tag = sp // design text size, rescaled in fit()
        pill(style, sp)
        setOnClickListener { onClick() }
        layoutParams = LinearLayout.LayoutParams(dp(360), dp(60))
    }

    private companion object {
        val BUTTON_H = floatArrayOf(84f, 68f, 60f)
    }
}
