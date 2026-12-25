package io.github.realmrlogan.toybox.ui

import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.LinearLayout
import io.github.realmrlogan.toybox.R
import io.github.realmrlogan.toybox.library.Game
import io.github.realmrlogan.toybox.library.Shelf

// The "Get games" tab: the catalog's games not on the device yet.

internal fun StoreActivity.renderGet(shelf: Shelf) {
    content.addView(header(if (tablet) 52 else 40, "Get games", sticker("All free · no ads", Palette.WHITE, -4f).apply {
        textSize = 14f
        setPadding(dp(12), dp(6), dp(12), dp(6))
    }))
    if (!store.online) content.addView(messageCard("You're offline", "Connect to the internet to get new games.", null) {})
    if (store.catalog != null && shelf.toGet.isEmpty()) {
        content.addView(messageCard("You have every game!", "New ones will show up here.", null) {})
    }
    val featured = shelf.toGet.firstOrNull() ?: return
    content.addView(featuredCard(featured))
    val rest = shelf.toGet.drop(1)
    if (rest.isNotEmpty()) {
        content.addView(sectionHeader("More to try", null))
        content.addView(grid(rest, TileKind.GET))
    }
}

private fun StoreActivity.featuredCard(game: Game) = column().apply {
    background = chunky(Palette.WHITE, 28)
    setPadding(dp(3), dp(3), dp(3) + dp(SHADOW_DP), dp(3) + dp(SHADOW_DP)) // inside the 3dp outline
    val heroHeight = dp(if (tablet) 190 else 150)
    addView(FrameLayout(context).apply {
        background = GradientDrawable().apply {
            val r = dp(25).toFloat()
            cornerRadii = floatArrayOf(r, r, r, r, 0f, 0f, 0f, 0f)
            setColor(Palette.tileFor(game.packageName))
        }
        val size = dp(if (tablet) 120 else 96)
        addView(SquareFrame(context).apply {
            background = chunky(Palette.WHITE, 24, pressable = false)
            setPadding(0, 0, dp(SHADOW_DP), dp(SHADOW_DP))
            rotation = -5f
            fillIcon(this, game, store, size - dp(SHADOW_DP))
        }, FrameLayout.LayoutParams(size, size, Gravity.CENTER))
        if (game.isNew) addView(sticker("Just added!", Palette.PINK, -6f).apply { textSize = 15f },
            FrameLayout.LayoutParams(FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT).apply {
                leftMargin = dp(14); topMargin = dp(14)
            })
        addView(progressVeil(game.packageName, veils).apply { show(store.events.progress[game.packageName]) })
    }, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, heroHeight))
    addView(View(context).apply { setBackgroundColor(Palette.INK) }, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(3)))
    addView(row(12).apply {
        setPadding(dp(16), dp(14), dp(16), dp(16))
        addView(column(2).apply {
            addView(title(game.name, 26))
            game.listing?.summary?.takeIf { it.isNotBlank() }?.let { addView(text(it, 15, color = Palette.TEXT_SOFT)) }
        }.lp(0, weight = 1f))
        addView(getButton(game))
    })
    contentDescription = game.name
    setOnClickListener { openGame(game) }
}

private fun StoreActivity.getButton(game: Game): View {
    val busy = store.events.progress.containsKey(game.packageName)
    return when {
        busy -> pill("Getting…", null, null, heightDp = 56, onClick = null)
        store.online -> pill("Get", R.drawable.ic_get, Palette.INK, Palette.WHITE, heightDp = 56) { store.get(game.listing!!) }
        else -> pill("Get", R.drawable.ic_get, null, heightDp = 56, onClick = null)
    }
}
