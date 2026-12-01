package io.github.realmrlogan.toybox.ui

import android.content.Intent
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.LinearLayout
import io.github.realmrlogan.toybox.R
import io.github.realmrlogan.toybox.library.Shelf

// The "My games" tab: the launcher for games on the device.

internal fun StoreActivity.renderMine(shelf: Shelf) {
    content.addView(header(if (tablet) 52 else 40, "Let's play!", onlineSticker() ?: View(this)).apply {
        // Admin corner: long-press the title for the settings the store needs.
        getChildAt(0).setOnLongClickListener { showAdmin(); true }
    })
    if (!store.canInstall()) content.addView(setupCard())

    if (store.online && shelf.newCount > 0) content.addView(newGamesStrip(shelf.newCount))

    if (shelf.myGames.isEmpty()) {
        content.addView(messageCard("No games yet!", if (store.catalog != null) "Pick one to start." else
            "Connect to the internet to find games.", if (store.catalog != null) "Get games" else null) { switchTo(StoreActivity.Tab.GET) })
    } else {
        val tidy = if (shelf.tidy.isEmpty()) null else pill("Tidy up", R.drawable.ic_put_away, Palette.WHITE,
            heightDp = 48, sizeSp = 17) { askPutAway(shelf.tidy, fromTidy = true) }
        content.addView(sectionHeader("All my games", tidy))
        content.addView(grid(shelf.myGames, TileKind.PLAY))
    }

    if (shelf.putAway.isNotEmpty()) {
        content.addView(column(14).apply {
            background = chunky(0x73FFFFFF, 26, shadowDp = 0, dashed = true, pressable = false)
            setPadding(dp(16), dp(16), dp(16), dp(20))
            addView(column(2).apply {
                addView(title("Put away", 22))
                addView(text(if (store.online) "Tap one to bring it back" else "Needs internet to bring back", 14,
                    color = Palette.TEXT_SOFT))
            })
            addView(grid(shelf.putAway, TileKind.AWAY, inset = 32))
        })
    }
}

/** Online/Offline, or nothing until the first catalog check finishes. */
private fun StoreActivity.onlineSticker(): View? {
    val online = store.reachable ?: return null
    return row(6).apply {
        background = chunky(if (online) Palette.WHITE else Palette.GREY, 99, shadowDp = 3, pressable = false)
        setPadding(dp(12), dp(6), dp(12) + dp(3), dp(6) + dp(3))
        if (online) addView(View(context).apply {
            background = GradientDrawable().apply { shape = GradientDrawable.OVAL; setColor(Palette.GREEN) }
        }, LinearLayout.LayoutParams(dp(10), dp(10)))
        else addView(icon(R.drawable.ic_offline, 16))
        addView(text(if (online) "Online" else "Offline", 14, Fonts.heavy))
        rotation = 4f
    }
}

private fun StoreActivity.setupCard() = column(12).apply {
    background = chunky(Palette.WHITE, 24, pressable = false)
    setPadding(dp(18), dp(16), dp(18) + dp(SHADOW_DP), dp(18) + dp(SHADOW_DP))
    addView(title("For admins", 22))
    addView(text("Let Toybox install games on this device. You only need to do this once.", 16))
    addView(pill("Allow", null, Palette.YELLOW, heightDp = 52, sizeSp = 19) {
        startActivity(Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:$packageName")))
    }.lp(LinearLayout.LayoutParams.WRAP_CONTENT))
}

private fun StoreActivity.newGamesStrip(count: Int) = row(14).apply {
    background = chunky(Palette.PURPLE, 24)
    setPadding(dp(16), dp(14), dp(16) + dp(SHADOW_DP), dp(14) + dp(SHADOW_DP))
    val stack = FrameLayout(context)
    Palette.TILES.take(3).forEachIndexed { i, color ->
        stack.addView(View(context).apply {
            background = chunky(color, 12, shadowDp = 0, pressable = false)
            rotation = floatArrayOf(-8f, 4f, -3f)[i]
        }, FrameLayout.LayoutParams(dp(38), dp(38)).apply { leftMargin = dp(26) * i })
    }
    addView(stack, LinearLayout.LayoutParams(dp(38 + 26 * 2), dp(40)))
    addView(title(if (count == 1) "1 new game!" else "$count new games!", 23, Palette.WHITE).lp(0, weight = 1f))
    addView(FrameLayout(context).apply {
        background = GradientDrawable().apply { shape = GradientDrawable.OVAL; setColor(Palette.WHITE); setStroke(dp(3), Palette.INK) }
        addView(icon(R.drawable.ic_next, 20), FrameLayout.LayoutParams(dp(20), dp(20), Gravity.CENTER))
    }, LinearLayout.LayoutParams(dp(40), dp(40)))
    contentDescription = "$count new games. Open Get games."
    setOnClickListener { switchTo(StoreActivity.Tab.GET) }
}
