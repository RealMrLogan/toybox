package io.github.realmrlogan.toybox.library

import io.github.realmrlogan.toybox.catalog.CatalogApp

/**
 * A game on the device that the store cares about: one from the catalog, or one the store
 * installed that has since left the catalog. [lastUsed] is the newest of real usage, a launch
 * from the store, and install time, so a fresh install never looks stale.
 */
data class InstalledApp(
    val packageName: String,
    val label: String,
    val versionCode: Long,
    val archived: Boolean,
    val lastUsed: Long,
    /** Whether it can give its save to the store; games from before that existed can't. */
    val handsOverSave: Boolean = false,
)

/** What the UI shows for one game. [listing] is null for a game that left the catalog. */
data class Game(
    val packageName: String,
    val name: String,
    val listing: CatalogApp?,
    val installed: InstalledApp?,
    val isNew: Boolean,
    val hasUpdate: Boolean,
    /** The store holds a copy of its save, which comes back when the game is installed again. */
    val keptSave: Boolean = false,
)

data class Shelf(
    /** Playable games, most recently used first. */
    val myGames: List<Game>,
    /** Archived games, most recently used first. */
    val putAway: List<Game>,
    /** Catalog games not on the device, newest first. */
    val toGet: List<Game>,
    /** Games worth offering to put away: unused for a while, or no longer in the catalog. */
    val tidy: List<Game>,
    /** Installed games, the store included, whose catalog version is newer. */
    val updates: List<CatalogApp>,
) {
    val newCount get() = toGet.count { it.isNew }
}

/**
 * The store's one piece of policy: sorts the catalog and the device into shelves.
 * [selfPackage] is the store itself: it can update itself but never shows as a game.
 * [seen] holds packages the user has already been shown in Get games;
 * [keptSave] says whether the store holds a copy of a game's save;
 * [kept] holds games the user recently chose to keep, which tidy leaves alone for now.
 */
fun arrangeShelf(
    catalog: List<CatalogApp>,
    installed: List<InstalledApp>,
    seen: Set<String>,
    kept: Set<String>,
    now: Long,
    tidyAfterMillis: Long,
    selfPackage: String,
    keptSave: (String) -> Boolean = { false },
): Shelf {
    val listings = catalog.associateBy { it.packageName }
    val onDevice = installed.associateBy { it.packageName }

    val updates = installed.filter { !it.archived }.mapNotNull { app ->
        listings[app.packageName]?.takeIf { it.versionCode > app.versionCode }
    }

    val games = installed.filter { it.packageName != selfPackage }.map { app ->
        val listing = listings[app.packageName]
        Game(app.packageName, listing?.name ?: app.label, listing, app, isNew = false,
            hasUpdate = !app.archived && listing != null && listing.versionCode > app.versionCode,
            keptSave = keptSave(app.packageName))
    }
    val byRecent = compareByDescending<Game> { it.installed!!.lastUsed }.thenBy { it.name.lowercase() }
    val myGames = games.filter { !it.installed!!.archived }.sortedWith(byRecent)
    val putAway = games.filter { it.installed!!.archived }.sortedWith(byRecent)

    val toGet = catalog
        .filter { it.packageName != selfPackage && it.packageName !in onDevice }
        .map { Game(it.packageName, it.name, it, null, isNew = it.packageName !in seen, hasUpdate = false,
            keptSave = keptSave(it.packageName)) }
        .sortedWith(compareByDescending<Game> { it.listing!!.added }.thenBy { it.name.lowercase() })

    val tidy = myGames
        .filter { it.packageName !in kept }
        .filter { it.listing == null || now - it.installed!!.lastUsed > tidyAfterMillis }
        .sortedBy { it.installed!!.lastUsed }

    return Shelf(myGames, putAway, toGet, tidy, updates)
}
