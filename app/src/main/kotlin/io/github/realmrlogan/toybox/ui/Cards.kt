package io.github.realmrlogan.toybox.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.drawable.GradientDrawable
import android.text.TextUtils
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.LinearLayout
import io.github.realmrlogan.toybox.R
import io.github.realmrlogan.toybox.Toybox
import io.github.realmrlogan.toybox.library.Game
import io.github.realmrlogan.toybox.store.Store

private const val DOTS_ROOM_DP = 20

/**
 * One game in the library: its icon and name. Tapping it plays the game, or brings a removed one back; the dots, or a
 * long press, open its page. A game being updated or brought back is grey and can't be tapped.
 */
fun Context.gameTile(game: Game, away: Boolean, store: Store, sizeDp: Int, enabled: Boolean, veils: Veils,
                     onClick: () -> Unit, onMore: () -> Unit): View {
    val face = column(8).apply {
        isFocusable = true
        setOnClickListener { onClick() }
        setOnLongClickListener { onMore(); true }
        if (!enabled) alpha = 0.6f
    }
    face.addView(liveIcon(game, store, sizeDp, veils, away) { busy ->
        face.isEnabled = !busy
        face.contentDescription = when {
            away -> if (busy) "Bringing back ${game.name}" else "Bring back ${game.name}"
            else -> if (busy) "Updating ${game.name}" else "Play ${game.name}"
        }
    })
    face.addView(text(game.name, 15, Fonts.medium, if (away) Palette.TEXT_SOFT else Palette.TEXT).apply {
        // A long word gets smaller letters rather than a break in the middle.
        val longest = game.name.split(' ').maxOf { paint.measureText(it) }
        val room = dp(sizeDp) - dp(2) - dp(DOTS_ROOM_DP) - 2f
        if (longest > room) setTextSize(TypedValue.COMPLEX_UNIT_PX, textSize * room / longest)
        maxLines = 2
        minHeight = dp(40)
        ellipsize = TextUtils.TruncateAt.END
        importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
        setPadding(dp(2), dp(4), dp(DOTS_ROOM_DP), 0)
    })
    val more = FrameLayout(this).apply {
        addView(icon(R.drawable.ic_more, 20, Palette.TEXT_SOFT), FrameLayout.LayoutParams(dp(20), dp(20), Gravity.END or Gravity.TOP)
            .apply { topMargin = dp(10) })
        contentDescription = "More about ${game.name}"
        setOnClickListener { onMore() }
    }
    return FrameLayout(this).apply {
        addView(face, FrameLayout.LayoutParams(dp(sizeDp), FrameLayout.LayoutParams.WRAP_CONTENT))
        addView(more, FrameLayout.LayoutParams(dp(40), dp(48), Gravity.TOP or Gravity.END).apply { topMargin = dp(sizeDp) })
        lp(dp(sizeDp), LinearLayout.LayoutParams.WRAP_CONTENT)
    }
}

/** A card at least [heightDp] tall with [front] at its bottom, over whatever [backdrop] draws. */
private fun Context.pictureCard(heightDp: Int, backdrop: RoundedPicture, scrim: IntArray, scrimAt: FloatArray, front: View) =
    FrameLayout(this).apply {
        backdrop.foreground = GradientDrawable().apply {
            cornerRadius = dp(CARD_CORNER_DP).toFloat()
            setColors(scrim, scrimAt)
        }
        backdrop.importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
        addView(backdrop, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT))
        addView(front, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM))
        minimumHeight = dp(heightDp)
    }

const val CARD_CORNER_DP = 24

/** A card showing [game]'s first screenshot, darkened at the bottom so that words there can be read. */
fun Context.sceneCard(game: Game, heightDp: Int, front: View): FrameLayout {
    val scene = RoundedPicture(this, dp(CARD_CORNER_DP).toFloat())
    game.listing?.screenshotUrls?.firstOrNull()?.let { url ->
        Toybox.of(this).images.show(url, dp(600), fetch = true) { scene.bitmap = it }
    }
    return pictureCard(heightDp, scene, intArrayOf(0x0017131F, 0x3317131F, 0xE617131F.toInt(), 0xF717131F.toInt()),
        floatArrayOf(0f, 0.35f, 0.65f, 1f), front)
}

/** A card in the colours of [game]'s icon: the icon itself, blown up until only its colours are left. */
fun Context.glowCard(game: Game, heightDp: Int, front: View): FrameLayout {
    val glow = RoundedPicture(this, dp(CARD_CORNER_DP).toFloat())
    game.listing?.iconUrl?.let { url ->
        Toybox.of(this).images.show(url, dp(64)) { icon ->
            glow.bitmap = icon?.scale(6)?.scale(24)?.scale(96) // in steps, so that no edges show
        }
    }
    return pictureCard(heightDp, glow, intArrayOf(0x6617131F, 0x9917131F.toInt()), floatArrayOf(0f, 1f), front)
}

private fun Bitmap.scale(size: Int) = Bitmap.createScaledBitmap(this, size, size, true)

/** A small label, such as "New". */
fun Context.tag(label: String, fill: Int = Palette.ACCENT, ink: Int = Palette.ON_ACCENT) = text(label, 12, Fonts.bold, ink).apply {
    background = surface(fill, 8)
    setPadding(dp(8), dp(4), dp(8), dp(4))
    lp(LinearLayout.LayoutParams.WRAP_CONTENT)
}
