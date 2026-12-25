package io.github.realmrlogan.toybox.ui

import android.text.TextUtils
import android.view.View
import android.view.ViewGroup
import io.github.realmrlogan.toybox.R
import io.github.realmrlogan.toybox.library.Game
import io.github.realmrlogan.toybox.library.Shelf

// The "My games" tab: the launcher for games on the device.

/** With only a few games, the list itself is quick enough to scan. */
private const val SHOW_LATEST_FROM = 4

internal fun StoreActivity.renderMine(shelf: Shelf) {
    content.addView(header("My games", if (store.reachable == false) offlineTag() else null))
    if (!store.canInstall()) content.addView(setupCard())
    if (store.online && shelf.newCount > 0 && shelf.myGames.isNotEmpty()) content.addView(newGamesRow(shelf.newCount))

    if (shelf.myGames.isEmpty()) {
        val known = store.catalog != null
        content.addView(messageCard("No games yet", if (known) "Pick one to start." else "Connect to the internet to find games.",
            if (known) "Get games" else null) { switchTo(StoreActivity.Tab.GET) })
    } else {
        if (shelf.myGames.size >= SHOW_LATEST_FROM) content.addView(latestCard(shelf.myGames.first()))
        val tidy = if (shelf.tidy.isEmpty()) null else button("Clean up", R.drawable.ic_trash) { askRemove(shelf.tidy) }
        content.addView(sectionHeader("All games", "${shelf.myGames.size}", tidy))
        content.addView(grid(shelf.myGames.byName(), away = false))
    }

    if (shelf.putAway.isNotEmpty()) {
        content.addView(column(4,
            sectionHeader("Removed games", "${shelf.putAway.size}", null),
            prose(if (store.online) "Your progress is saved. Tap a game to bring it back." else
                "Your progress is saved. Connect to the internet to bring a game back.", 15)))
        content.addView(grid(shelf.putAway.byName(), away = true))
    }
}

/** A to Z, so that a game is always in the same place. */
private fun List<Game>.byName() = sortedBy { it.name.lowercase() }

private fun StoreActivity.offlineTag() = row(6, icon(R.drawable.ic_offline, 16, Palette.TEXT_SOFT),
    text("Offline", 14, Fonts.medium, Palette.TEXT_SOFT)).apply {
    background = surface(Palette.SURFACE, 12)
    setPadding(dp(12), dp(8), dp(12), dp(8))
}

/** The game used last, big and at the top. */
private fun StoreActivity.latestCard(game: Game): View {
    val says = "Play ${game.name}"
    val play = if (wide) button("Play", R.drawable.ic_play, ButtonStyle.MAIN, 56, says) { play(game) }
        else iconButton(R.drawable.ic_play, says, Palette.ON_ACCENT, Palette.ACCENT) { play(game) }
    val front = row(16).apply {
        setPadding(dp(20), dp(20), dp(20), dp(20))
        addView(liveIcon(game, store, if (wide) 88 else 76, veils) { busy ->
            play.isEnabled = !busy
            play.alpha = if (busy) 0.4f else 1f
        })
        addView(column(6, text("Latest", 14, Fonts.medium), title(game.name, if (wide) 26 else 21).apply {
            maxLines = 2
            ellipsize = TextUtils.TruncateAt.END
        }).lp(0, weight = 1f))
        addView(play)
    }
    return glowCard(game, 128, front)
}

private fun StoreActivity.setupCard() = column(14).apply {
    background = surface(Palette.SURFACE, 20)
    setPadding(dp(18), dp(18), dp(18), dp(18))
    addView(title("Finish setting up", 20))
    addView(prose("Let Toybox install games on this device. You only need to do this once."))
    addView(button("Allow", style = ButtonStyle.MAIN) { openInstallSetting() }.lp(ViewGroup.LayoutParams.WRAP_CONTENT))
}

private fun StoreActivity.newGamesRow(count: Int) = actionRow(R.drawable.ic_get, if (count == 1) "1 new game" else "$count new games",
    "See what's been added", ink = Palette.ACCENT) { switchTo(StoreActivity.Tab.GET) }
