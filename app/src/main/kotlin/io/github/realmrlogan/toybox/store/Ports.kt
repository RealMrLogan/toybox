package io.github.realmrlogan.toybox.store

import io.github.realmrlogan.toybox.catalog.Catalog
import io.github.realmrlogan.toybox.library.InstalledApp
import java.io.File

// What the store needs from the device. The device/ package implements these and Toybox.kt wires them,
// so the store's use cases run (and are tested) without Android.

/** The catalog, with the last good copy kept for offline use. */
interface CatalogFeed {
    /** The last catalog that downloaded and parsed, or null before the first one. */
    fun cached(): Catalog?
    /** Downloads a fresh catalog; throws when offline or when it's bad. */
    fun refresh(): Catalog
}

/** Icons and screenshots kept on the device. */
interface Artwork {
    /** Downloads [url] if missing. Network errors propagate. */
    fun fetch(url: String)
    fun keepOnly(urls: Collection<String>)
}

fun interface Downloader {
    /** Downloads exactly [size] bytes hashing to [sha256], or throws. */
    fun download(url: String, dest: File, size: Long, sha256: String, onProgress: (Long) -> Unit)
}

/** The games on the device. */
interface Apps {
    fun list(catalogPackages: Set<String>): List<InstalledApp>
    /** Opens the game; false if it can't be opened. */
    fun launch(pkg: String): Boolean
    fun canInstall(): Boolean
    fun hasUsageAccess(): Boolean
}

/** Android's package installer. Every request answers later through [Store.onStatus]. */
interface Packages {
    /** Android 15+: put-away games are archived (data kept) instead of removed. */
    val canArchive: Boolean
    fun install(pkg: String, apk: File, unarchiveId: Int?)
    fun uninstall(pkg: String)
    fun archive(pkg: String)
    fun requestUnarchive(pkg: String)
    fun reportUnarchival(unarchiveId: Int, result: Unarchival)
}

/** The games' saves: copies the store keeps, and what installed games can do with theirs. All blocking. */
interface Saves {
    /** Whether the store holds a copy of [pkg]'s save. */
    fun kept(pkg: String): Boolean
    /** Deletes the store's copy. */
    fun forget(pkg: String)
    /** Whether the installed [pkg] can hand over and clear its save; games from before this existed can't. */
    fun handsOver(pkg: String): Boolean
    /** Makes the store's copy match the game's save. False if that didn't work, so the game's save is the only one. */
    fun collect(pkg: String): Boolean
    /** Has the installed game forget its save and close. False if it didn't. */
    fun clearInGame(pkg: String): Boolean
}

enum class Operation { INSTALL, UNINSTALL, ARCHIVE, UNARCHIVE }

enum class InstallStatus { SUCCESS, NEEDS_USER, ABORTED, FAILED }

enum class Unarchival { OK, NO_CONNECTIVITY, FAILED }

/** Android's own confirm screen for one pending request. */
interface Prompt {
    fun show()
    /** Shows it from a notification instead, when none of our screens is open. */
    fun notify(name: String)
}

/** What the store remembers between runs. */
interface Memory {
    var seen: Set<String>
    /** Packages already announced in a "new game" notification. */
    var announced: Set<String>
    fun keptAt(pkg: String): Long
    fun recordKept(pkg: String, at: Long)
    fun lastTidyNudge(pkg: String): Long
    fun recordTidyNudge(pkg: String, at: Long)
}

interface Notifications {
    fun newGames(names: List<String>)
    fun tidy(pkg: String, name: String)
    fun clearConfirm(pkg: String)
}

fun interface Logger {
    fun log(message: String, error: Throwable?)
}
