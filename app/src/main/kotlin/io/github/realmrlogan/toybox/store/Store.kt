package io.github.realmrlogan.toybox.store

import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.util.Log
import io.github.realmrlogan.toybox.catalog.Catalog
import io.github.realmrlogan.toybox.catalog.CatalogApp
import io.github.realmrlogan.toybox.device.CatalogSource
import io.github.realmrlogan.toybox.device.DeviceApps
import io.github.realmrlogan.toybox.device.ImageCache
import io.github.realmrlogan.toybox.device.Installer
import io.github.realmrlogan.toybox.device.Notifier
import io.github.realmrlogan.toybox.device.StorePrefs
import io.github.realmrlogan.toybox.device.download
import io.github.realmrlogan.toybox.library.Shelf
import io.github.realmrlogan.toybox.library.arrangeShelf
import java.io.File
import java.util.concurrent.Executors

/** How long a game sits unplayed before the store offers to put it away. */
const val TIDY_AFTER_MILLIS = 30L * 86_400_000L

private const val TAG = "Toybox"

/**
 * The store's use cases: refresh the catalog, get, update, put away and restore games.
 * Blocking work runs on [io] (what screens load), [background] (the periodic job, restores)
 * or [installs] (one download at a time), so a long job never stalls a screen.
 */
class Store(
    private val context: Context,
    private val catalogSource: CatalogSource,
    val images: ImageCache,
    val apps: DeviceApps,
    private val installer: Installer,
    private val prefs: StorePrefs,
    private val notifier: Notifier,
    private val downloads: File,
) {
    private val self = context.packageName
    val io = Executors.newSingleThreadExecutor()
    val background = Executors.newSingleThreadExecutor()
    private val installs = Executors.newSingleThreadExecutor()

    @Volatile var catalog: Catalog? = catalogSource.cached()
        private set

    /** Whether the last catalog refresh reached the server; null until the first one finishes. */
    @Volatile var reachable: Boolean? = null
        private set

    /** Treat "not checked yet" as online: a failed download says so, and screens don't flash "Offline" on launch. */
    val online get() = reachable != false

    val canArchive get() = installer.canArchive

    init { downloads.mkdirs() }

    /** Blocking. Sorts the catalog and the device into shelves. */
    fun shelf(): Shelf {
        val now = System.currentTimeMillis()
        val installed = apps.list(catalog?.apps.orEmpty().map { it.packageName }.toSet())
        val kept = installed.map { it.packageName }.filter { now - prefs.keptAt(it) < TIDY_AFTER_MILLIS }.toSet()
        return arrangeShelf(catalog?.apps.orEmpty(), installed, prefs.seen, kept, now, TIDY_AFTER_MILLIS, self)
    }

    /** The user chose to keep [pkg]; tidy stops offering it for a while. */
    fun keep(pkg: String) {
        prefs.recordKept(pkg, System.currentTimeMillis())
        StoreEvents.changed()
    }

    fun listing(pkg: String) = catalog?.apps?.firstOrNull { it.packageName == pkg }

    /** Blocking. Fetches the catalog and its icons; returns whether the server answered. */
    fun refresh(): Boolean {
        val ok = try {
            catalog = catalogSource.refresh()
            true
        } catch (e: Exception) {
            Log.i(TAG, "catalog refresh failed: $e")
            false
        }
        reachable = ok
        val current = catalog
        if (ok && current != null) {
            current.apps.mapNotNull { it.iconUrl }.forEach { runCatching { images.fetch(it) } }
            images.keepOnly(current.apps.flatMap { listOfNotNull(it.iconUrl) + it.screenshotUrls })
        }
        StoreEvents.changed()
        return ok
    }

    fun markSeen(pkgs: Collection<String>) {
        if (!prefs.seen.containsAll(pkgs)) prefs.seen = prefs.seen + pkgs
    }

    /** Downloads and installs [app] in the background. A first install asks the user to confirm. */
    fun get(app: CatalogApp) {
        if (StoreEvents.progress.containsKey(app.packageName)) return
        StoreEvents.setProgress(app.packageName, 0f)
        installs.execute { getNow(app, null) }
    }

    /** Blocking download + verify + install. Progress stays until Android reports the result. */
    private fun getNow(app: CatalogApp, unarchiveId: Int?) {
        val pkg = app.packageName
        val apk = File(downloads, "$pkg.apk")
        try {
            StoreEvents.setProgress(pkg, 0f)
            download(app.apkUrl, apk, app.size, app.sha256) { StoreEvents.setProgress(pkg, it.toFloat() / app.size) }
            installer.install(pkg, apk, unarchiveId)
        } catch (e: Exception) {
            Log.w(TAG, "getting $pkg failed", e)
            StoreEvents.clearProgress(pkg)
            StoreEvents.say("Couldn't get ${app.name}. Try again later.")
        } finally {
            apk.delete() // the install session holds its own copy
        }
    }

    /** Puts a game away: archived where Android supports it (data kept), otherwise removed. */
    fun putAway(pkg: String) {
        try {
            if (installer.canArchive) installer.archive(pkg) else installer.uninstall(pkg)
        } catch (e: Exception) {
            Log.w(TAG, "putting $pkg away failed", e)
            StoreEvents.say("Couldn't put that game away.")
        }
    }

    /** Brings an archived game back; Android calls [restore] once it agrees. */
    fun bringBack(pkg: String) {
        if (!online) return StoreEvents.say("Needs internet to bring it back.")
        try {
            installer.requestUnarchive(pkg)
        } catch (e: Exception) {
            Log.w(TAG, "unarchiving $pkg failed", e)
            StoreEvents.say("Couldn't bring that game back.")
        }
    }

    /**
     * Called for Android's unarchive request (from our button or the home-screen icon). Blocking only while
     * it looks the game up, so the broadcast that calls it finishes quickly; the download carries on in [installs].
     */
    fun restore(pkg: String, unarchiveId: Int) {
        Log.i(TAG, "unarchive request $unarchiveId for $pkg")
        val app = listing(pkg) ?: run { refresh(); listing(pkg) }
        if (app == null) {
            val error = if (online) PackageInstaller.UNARCHIVAL_GENERIC_ERROR else PackageInstaller.UNARCHIVAL_ERROR_NO_CONNECTIVITY
            return installer.reportUnarchival(unarchiveId, error)
        }
        installer.reportUnarchival(unarchiveId, PackageInstaller.UNARCHIVAL_OK)
        StoreEvents.setProgress(pkg, 0f)
        installs.execute { getNow(app, unarchiveId) }
    }

    /** Android's answer to an install, removal or archive. */
    fun onStatus(action: String, pkg: String, status: Int, message: String?, confirm: Intent?) {
        val name = listing(pkg)?.name ?: pkg
        if (status != PackageInstaller.STATUS_SUCCESS) Log.i(TAG, "$action $pkg: status $status $message")
        when (status) {
            PackageInstaller.STATUS_PENDING_USER_ACTION -> if (confirm != null) {
                if (StoreEvents.visibleScreens > 0) context.startActivity(confirm.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                else notifier.confirm(pkg, name, confirm)
            }
            PackageInstaller.STATUS_SUCCESS -> {
                notifier.clearConfirm(pkg)
                StoreEvents.clearProgress(pkg)
            }
            PackageInstaller.STATUS_FAILURE_ABORTED -> StoreEvents.clearProgress(pkg) // the user said no
            else -> {
                StoreEvents.clearProgress(pkg)
                if (action == Installer.INSTALL) StoreEvents.say("Couldn't get $name. Try again later.")
            }
        }
        StoreEvents.changed()
    }

    /** Starts updating games that have a newer version. Skips the store itself while a screen of ours is open. */
    fun updateGames(shelf: Shelf) {
        shelf.updates.filter { it.packageName != self }.forEach { get(it) }
    }

    /**
     * The periodic job, run while the device sits idle so no game is killed mid-play by its own update:
     * refresh, update installed games (the store last), and nudge about new or unused games. Blocking.
     */
    fun backgroundSync() {
        if (!refresh()) return
        val shelf = shelf()
        shelf.updates.sortedBy { it.packageName == self }.forEach { app ->
            installs.submit { getNow(app, null) }.get()
        }

        val fresh = shelf.toGet.filter { it.isNew && it.packageName !in prefs.announced }
        if (fresh.isNotEmpty()) {
            notifier.newGames(fresh.map { it.name })
            prefs.announced = prefs.announced + fresh.map { it.packageName }
        }

        val now = System.currentTimeMillis()
        shelf.tidy.firstOrNull { now - prefs.lastTidyNudge(it.packageName) > TIDY_AFTER_MILLIS }?.let {
            notifier.tidy(it.packageName, it.name)
            prefs.recordTidyNudge(it.packageName, now)
        }
    }
}
