package io.github.realmrlogan.toybox.ui

import android.text.TextUtils
import android.view.View
import android.view.ViewGroup
import android.widget.Space
import io.github.realmrlogan.toybox.R
import io.github.realmrlogan.toybox.library.Game
import io.github.realmrlogan.toybox.library.Shelf

// The "Get games" tab: the catalog's games not on the device yet.

internal fun StoreActivity.renderGet(shelf: Shelf) {
    content.addView(header("Get games", null))
    if (!store.online) content.addView(messageCard("You're offline", "Connect to the internet to get new games.", null) {})
    if (store.catalog != null && shelf.toGet.isEmpty()) {
        content.addView(messageCard("You have every game", "New ones will show up here.", null) {})
    }
    val featured = shelf.toGet.firstOrNull() ?: return
    content.addView(featuredCard(featured))
    val rest = shelf.toGet.drop(1)
    if (rest.isEmpty()) return
    content.addView(sectionHeader("More games", "${rest.size}", null))
    val columns = if (resources.configuration.screenWidthDp >= 840) 2 else 1
    content.addView(column(12).apply {
        rest.chunked(columns).forEach { line ->
            addView(row(12).apply {
                line.forEach { addView(gameRow(it).lp(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f)) }
                repeat(columns - line.size) { addView(Space(context).lp(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f)) }
            })
        }
    })
}

private fun StoreActivity.featuredCard(game: Game): View {
    val front = column(16).apply {
        setPadding(dp(18), dp(18), dp(18), dp(18))
        if (game.isNew) addView(tag("New"))
        addView(row(14, liveIcon(game, store, 72, veils), words(game, 24, 2).lp(0, weight = 1f)))
        if (!wide) addView(getButton(game, 52))
        else (getChildAt(childCount - 1) as ViewGroup).addView(getButton(game, 52))
    }
    return sceneCard(game, if (wide) minOf(300, resources.configuration.screenHeightDp * 6 / 10) else 320, front).apply {
        foreground = pressable(0, 24)
        contentDescription = game.name
        setOnClickListener { openGame(game) }
    }
}

private fun StoreActivity.gameRow(game: Game) = row(14).apply {
    background = pressable(Palette.SURFACE, 20)
    setPadding(dp(12), dp(12), dp(14), dp(12))
    addView(liveIcon(game, store, 72, veils))
    addView(words(game, 17, 2).lp(0, weight = 1f))
    addView(getButton(game, 48))
    contentDescription = if (game.isNew) "${game.name}, new" else game.name
    setOnClickListener { openGame(game) }
}

private fun StoreActivity.words(game: Game, nameSp: Int, summaryLines: Int) = column(6).apply {
    addView(title(game.name, nameSp).apply { maxLines = 1; ellipsize = TextUtils.TruncateAt.END })
    game.listing?.summary?.takeIf { it.isNotBlank() }?.let {
        addView(prose(it, 14).apply { maxLines = summaryLines; ellipsize = TextUtils.TruncateAt.END })
    }
}

private fun StoreActivity.getButton(game: Game, heightDp: Int): View = when {
    store.events.progress.containsKey(game.packageName) -> button("Getting…", heightDp = heightDp, says = "Getting ${game.name}", onClick = null)
    store.online -> button("Get", R.drawable.ic_get, ButtonStyle.MAIN, heightDp, says = "Get ${game.name}") { store.get(game.listing!!) }
    else -> button("Get", R.drawable.ic_offline, heightDp = heightDp, says = "Get ${game.name}, needs internet", onClick = null)
}
