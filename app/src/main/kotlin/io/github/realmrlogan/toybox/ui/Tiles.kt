package io.github.realmrlogan.toybox.ui

import android.content.Context
import android.content.pm.PackageManager
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.text.TextUtils
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import io.github.realmrlogan.toybox.R
import io.github.realmrlogan.toybox.Toybox
import io.github.realmrlogan.toybox.library.Game
import io.github.realmrlogan.toybox.store.Store

/** A FrameLayout as tall as it is wide. */
class SquareFrame(context: Context) : FrameLayout(context) {
    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) = super.onMeasure(widthMeasureSpec, widthMeasureSpec)
}

private val TILTS = floatArrayOf(-2f, 1.5f, -1f, 2f, 0f, -1.5f)

fun tiltFor(pkg: String) = TILTS[Math.floorMod(pkg.hashCode() / 7, TILTS.size)]

/** Draws the game's picture into [box]: its catalog icon, else its own launcher icon, else its first letter. */
fun Context.fillIcon(box: FrameLayout, game: Game, store: Store, sizePx: Int, greyed: Boolean = false) {
    val url = game.listing?.iconUrl
    val image = ImageView(this).apply {
        scaleType = ImageView.ScaleType.FIT_CENTER
        importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
        if (greyed) alpha = 0.45f
    }
    val inset = sizePx / 8
    val fit = FrameLayout.LayoutParams(sizePx - 2 * inset, sizePx - 2 * inset, Gravity.CENTER)
    val images = Toybox.of(this).images
    val cached = url?.let { images.inMemory(it, sizePx) }
    val own = if (url == null && game.installed != null && !game.installed.archived) launcherIcon(game.packageName) else null
    when {
        cached != null -> image.setImageBitmap(cached)
        url != null && images.has(url) -> store.io.execute {
            val bitmap = images.load(url, sizePx)
            box.post { if (bitmap != null) image.setImageBitmap(bitmap) }
        }
        own != null -> image.setImageDrawable(own)
        else -> {
            val initial = TextView(this).apply {
                text = game.name.take(1).uppercase()
                typeface = Fonts.display
                setTextColor(if (greyed) Palette.GREY_INK else Palette.INK)
                setTextSize(TypedValue.COMPLEX_UNIT_PX, sizePx * 0.42f)
                gravity = Gravity.CENTER
                importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
            }
            box.addView(initial, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT))
            return
        }
    }
    box.addView(image, fit)
}

/** The game's own launcher icon, or null when it has none. */
private fun Context.launcherIcon(pkg: String): Drawable? = try {
    @Suppress("DEPRECATION") val app = packageManager.getApplicationInfo(pkg, 0)
    if (app.icon == 0) null else packageManager.getApplicationIcon(app)
} catch (e: PackageManager.NameNotFoundException) {
    null
}

private val GREYSCALE = Paint().apply { colorFilter = ColorMatrixColorFilter(ColorMatrix().apply { setSaturation(0f) }) }

enum class TileKind { PLAY, AWAY, GET }

/**
 * One game in a grid: a tilted chunky square with its picture, a name under it, and stickers for
 * "New", download/restore, and progress. A game being updated or brought back is greyed and can't be tapped.
 * [veils] collects the progress veil so a screen can update the tile in place without rebuilding.
 */
fun Context.gameTile(
    game: Game, kind: TileKind, store: Store, sizePx: Int, enabled: Boolean,
    veils: MutableMap<String, ProgressVeil>,
    onClick: () -> Unit, onLongClick: () -> Unit,
): View {
    val away = kind == TileKind.AWAY
    val box = SquareFrame(this).apply {
        background = if (away) chunky(Palette.PALE, 24, shadowDp = 0, dashed = true, outline = Palette.GREY_INK, pressable = false)
            else chunky(Palette.tileFor(game.packageName), 24)
        if (!away) setPadding(0, 0, dp(SHADOW_DP), dp(SHADOW_DP))
        rotation = tiltFor(game.packageName)
    }
    val inner = FrameLayout(this)
    box.addView(inner, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT))
    fillIcon(inner, game, store, sizePx - dp(SHADOW_DP), greyed = away)

    if (game.isNew) box.addView(sticker("New", Palette.PINK, -8f),
        FrameLayout.LayoutParams(FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.TOP or Gravity.START))
    if (kind != TileKind.PLAY) {
        val badge = FrameLayout(this).apply {
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(if (enabled && kind == TileKind.GET) Palette.INK else Palette.WHITE)
                setStroke(dp(3), Palette.INK)
            }
            addView(icon(R.drawable.ic_get, 18,
                if (enabled && kind == TileKind.GET) Palette.WHITE else Palette.INK),
                FrameLayout.LayoutParams(dp(18), dp(18), Gravity.CENTER))
        }
        box.addView(badge, FrameLayout.LayoutParams(dp(36), dp(36), Gravity.BOTTOM or Gravity.END).apply {
            setMargins(0, 0, dp(2), dp(2))
        })
    }
    val veil = progressVeil(game.packageName, veils)
    box.addView(veil, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT))

    val name = text(game.name, 15, Fonts.heavy, if (away) Palette.TEXT_SOFT else Palette.INK).apply {
        gravity = Gravity.CENTER
        maxLines = 2
        ellipsize = TextUtils.TruncateAt.END
        importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
    }
    return column(8).apply {
        addView(box, LinearLayout.LayoutParams(sizePx, sizePx))
        addView(name, LinearLayout.LayoutParams(sizePx, LinearLayout.LayoutParams.WRAP_CONTENT))
        isFocusable = true
        setOnClickListener { onClick() }
        setOnLongClickListener { onLongClick(); true }
        if (!enabled) alpha = 0.8f
        veil.onBusy = { busy ->
            // A Get tile only opens the game's page, which is fine while it downloads.
            isEnabled = !busy || kind == TileKind.GET
            inner.setLayerType(if (busy) View.LAYER_TYPE_SOFTWARE else View.LAYER_TYPE_NONE, if (busy) GREYSCALE else null)
            contentDescription = when (kind) {
                TileKind.PLAY -> if (busy) "Updating ${game.name}" else "Play ${game.name}"
                TileKind.AWAY -> if (busy) "Bringing back ${game.name}" else "Bring back ${game.name}"
                TileKind.GET -> if (busy) "Getting ${game.name}" else "${game.name}${if (game.isNew) ", new" else ""}"
            }
        }
        veil.show(store.events.progress[game.packageName])
    }
}

/** A tilted pill label with an ink outline. */
fun Context.sticker(label: String, fill: Int, tilt: Float) = text(label, 13, Fonts.heavy).apply {
    background = GradientDrawable().apply { cornerRadius = dp(99).toFloat(); setColor(fill); setStroke(dp(3), Palette.INK) }
    setPadding(dp(10), dp(4), dp(10), dp(4))
    rotation = tilt
    importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
}
