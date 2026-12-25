package io.github.realmrlogan.flapjack.cosmetics

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.TextView
import io.github.realmrlogan.flapjack.Cosmetic
import io.github.realmrlogan.flapjack.Fonts
import io.github.realmrlogan.flapjack.Palette
import io.github.realmrlogan.flapjack.dp
import io.github.realmrlogan.flapjack.GOLD_COIN
import io.github.realmrlogan.flapjack.drawCoin
import android.view.View

/** Decorative view that draws sprites with [draw]; the lambda must not allocate. [rect] is scratch space for it. */
class SpriteView(c: Context, private val draw: SpriteView.(Canvas, Paint) -> Unit) : View(c) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    val rect = RectF()

    init { importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO }

    override fun onDraw(c: Canvas) = draw(c, paint)
}

/** Coin balance pill: the player's own coin and their total on an ink pill. */
class CoinBalance(c: Context) : LinearLayout(c) {
    private var coin = GOLD_COIN
    private val icon = SpriteView(c) { cv, p -> drawCoin(cv, width / 2f, height / 2f, width / 2f, coin, p) }
    private val count = TextView(c).apply { typeface = Fonts.display; textSize = 26f; setTextColor(Palette.WHITE); includeFontPadding = false }

    init {
        gravity = Gravity.CENTER_VERTICAL
        background = GradientDrawable().apply { cornerRadius = c.dp(999).toFloat(); setColor(Palette.INK); setStroke(c.dp(2), Palette.LINE) }
        setPadding(c.dp(12), c.dp(10), c.dp(20), c.dp(10))
        addView(icon, LayoutParams(c.dp(32), c.dp(32)).apply { marginEnd = c.dp(10) })
        addView(count)
    }

    /** Shows [n] coins, drawn as the equipped coin [look]. */
    fun show(n: Int, look: Cosmetic) {
        if (look !== coin) { coin = look; icon.invalidate() }
        count.text = "$n"
        count.contentDescription = "$n coins"
    }
}
