package io.github.realmrlogan.toybox.store

import io.github.realmrlogan.toybox.catalog.Catalog
import io.github.realmrlogan.toybox.catalog.CatalogApp
import io.github.realmrlogan.toybox.library.Shelf
import io.github.realmrlogan.toybox.library.arrangeShelf
import io.github.realmrlogan.toybox.library.planSync
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

/** How long a game sits unplayed before the store offers to put it away. */
const val TIDY_AFTER_MILLIS = 30L * 86_400_000L

/** How long a screen of ours is back on top before an unanswered confirm counts as walked away from. */
const val UNANSWERED_MILLIS = 15_000L

/**
 * The store's use cases: refresh the catalog, get, update, put away and restore games.
 * Blocking work runs on [io] (what screens load), [background] (the periodic job, restores)
 * or [installs] (one download at a time), so a long job never stalls a screen.
 */
class Store(
    /** The store's own package name. */
    private val self: String,
    private val catalogFeed: CatalogFeed,
    private val artwork: Artwork,
    private val apps: Apps,
    private val packages: Packages,
    private val memory: Memory,
    private val notifications: Notifications,
    private val downloader: Downloader,
    private val downloads: File,
    val events: StoreEvents,
    private val logger: Logger,
    private val now: () -> Long = System::currentTimeMillis,
    newExecutor: () -> ExecutorService = Executors::newSingleThreadExecutor,
) {
    val io = newExecutor()
    val background = newExecutor()
    private val installs = newExecutor()

    @Volatile var catalog: Catalog? = catalogFeed.cached()
        private set

    /** Whether the last catalog refresh reached the server; null until the first one finishes. */
    @Volatile var reachable: Boolean? = null
        private set

    /** Treat "not checked yet" as online: a failed download says so, and screens don't flash "Offline" on launch. */
    val online get() = reachable != false

    val canArchive get() = packages.canArchive

    /** Games whose confirm is on screen, waiting for the user. */
    private val unanswered: MutableSet<String> = ConcurrentHashMap.newKeySet()

    /** Games whose install the user said no to since the store started; asking again on every visit would nag. */
    private val declined: MutableSet<String> = ConcurrentHashMap.newKeySet()

    init { downloads.mkdirs() }

    fun canInstall() = apps.canInstall()
    fun hasUsageAccess() = apps.hasUsageAccess()

    /** Opens [pkg]; false if it can't be opened, or is being updated: Android would close it mid-play to install. */
    fun launch(pkg: String) = !events.progress.containsKey(pkg) && apps.launch(pkg)

    /** Blocking. Sorts the catalog and the device into shelves. */
    fun shelf(): Shelf {
        val now = now()
        val installed = apps.list(catalog?.apps.orEmpty().map { it.packageName }.toSet())
        val kept = installed.map { it.packageName }.filter { now - memory.keptAt(it) < TIDY_AFTER_MILLIS }.toSet()
        return arrangeShelf(catalog?.apps.orEmpty(), installed, memory.seen, kept, now, TIDY_AFTER_MILLIS, self)
    }

    /** The user chose to keep [pkg]; tidy stops offering it for a while. */
    fun keep(pkg: String) {
        memory.recordKept(pkg, now())
        events.changed()
    }

    fun listing(pkg: String) = catalog?.apps?.firstOrNull { it.packageName == pkg }

    /** Blocking. Fetches the catalog and its icons; returns whether the server answered. */
    fun refresh(): Boolean {
        val ok = try {
            catalog = catalogFeed.refresh()
            true
        } catch (e: Exception) {
            logger.log("catalog refresh failed: $e", null)
            false
        }
        reachable = ok
        val current = catalog
        if (ok && current != null) {
            current.apps.mapNotNull { it.iconUrl }.forEach { runCatching { artwork.fetch(it) } }
            artwork.keepOnly(current.apps.flatMap { listOfNotNull(it.iconUrl) + it.screenshotUrls })
        }
        events.changed()
        return ok
    }

    fun markSeen(pkgs: Collection<String>) {
        if (!memory.seen.containsAll(pkgs)) memory.seen = memory.seen + pkgs
    }

    /** Downloads and installs [app] in the background. A first install asks the user to confirm. */
    fun get(app: CatalogApp) {
        if (events.progress.containsKey(app.packageName)) return
        events.setProgress(app.packageName, 0f)
        installs.execute { getNow(app, null) }
    }

    /** Blocking download + verify + install. Progress stays until Android reports the result. */
    private fun getNow(app: CatalogApp, unarchiveId: Int?) {
        val pkg = app.packageName
        val apk = File(downloads, "$pkg.apk")
        try {
            events.setProgress(pkg, 0f)
            downloader.download(app.apkUrl, apk, app.size, app.sha256) { events.setProgress(pkg, it.toFloat() / app.size) }
            packages.install(pkg, apk, unarchiveId)
        } catch (e: Exception) {
            logger.log("getting $pkg failed", e)
            events.clearProgress(pkg)
            events.say("Couldn't get ${app.name}. Try again later.")
        } finally {
            apk.delete() // the install session holds its own copy
        }
    }

    /** Puts a game away: archived where Android supports it (data kept), otherwise removed. */
    fun putAway(pkg: String) {
        try {
            if (packages.canArchive) packages.archive(pkg) else packages.uninstall(pkg)
        } catch (e: Exception) {
            logger.log("putting $pkg away failed", e)
            events.say("Couldn't put that game away.")
        }
    }

    /** Brings an archived game back; Android calls [restore] once it agrees. */
    fun bringBack(pkg: String) {
        if (!online) return events.say("Needs internet to bring it back.")
        try {
            packages.requestUnarchive(pkg)
        } catch (e: Exception) {
            logger.log("unarchiving $pkg failed", e)
            events.say("Couldn't bring that game back.")
        }
    }

    /**
     * Called for Android's unarchive request (from our button or the home-screen icon). Blocking only while
     * it looks the game up, so the broadcast that calls it finishes quickly; the download carries on in [installs].
     */
    fun restore(pkg: String, unarchiveId: Int) {
        logger.log("unarchive request $unarchiveId for $pkg", null)
        val app = listing(pkg) ?: run { refresh(); listing(pkg) }
        if (app == null) {
            return packages.reportUnarchival(unarchiveId, if (online) Unarchival.FAILED else Unarchival.NO_CONNECTIVITY)
        }
        packages.reportUnarchival(unarchiveId, Unarchival.OK)
        events.setProgress(pkg, 0f)
        installs.execute { getNow(app, unarchiveId) }
    }

    /** Android's answer to an install, removal or archive. */
    fun onStatus(operation: Operation, pkg: String, status: InstallStatus, message: String?, prompt: Prompt?) {
        val name = listing(pkg)?.name ?: pkg
        unanswered -= pkg
        if (status != InstallStatus.SUCCESS) logger.log("$operation $pkg: $status $message", null)
        when (status) {
            InstallStatus.NEEDS_USER -> if (prompt != null) {
                if (events.visibleScreens > 0) {
                    unanswered += pkg
                    prompt.show()
                } else {
                    // Nothing happens until the notification is tapped, maybe never, so leave the game playable.
                    events.clearProgress(pkg)
                    prompt.notify(name)
                }
            }
            InstallStatus.SUCCESS -> {
                declined -= pkg
                notifications.clearConfirm(pkg)
                events.clearProgress(pkg)
            }
            InstallStatus.ABORTED -> { // the user said no
                if (operation == Operation.INSTALL) declined += pkg
                events.clearProgress(pkg)
            }
            InstallStatus.FAILED -> {
                events.clearProgress(pkg)
                if (operation == Operation.INSTALL) events.say("Couldn't get $name. Try again later.")
            }
        }
        events.changed()
    }

    /** Frees games whose confirm the user left without answering, so they don't stay busy for good. */
    fun releaseUnanswered() = unanswered.toList().forEach {
        unanswered -= it
        events.clearProgress(it)
    }

    /**
     * Starts updating games that have a newer version, but only while a screen of ours is open: once the user has
     * gone off to play, an update could close their game. Skips the store itself, and updates the user said no to.
     */
    fun updateGames(shelf: Shelf) {
        if (events.visibleScreens == 0) return
        shelf.updates.filter { it.packageName != self && it.packageName !in declined }.forEach { get(it) }
    }

    /**
     * The periodic job, run while the device sits idle so no game is killed mid-play by its own update:
     * refresh, nudge about new or unused games, then update installed games (the store last). Blocking.
     */
    fun backgroundSync() {
        if (!refresh()) return
        val plan = planSync(shelf(), self, memory.announced, memory::lastTidyNudge, now(), TIDY_AFTER_MILLIS)
        if (plan.announce.isNotEmpty()) {
            notifications.newGames(plan.announce.map { it.name })
            memory.announced = memory.announced + plan.announce.map { it.packageName }
        }
        plan.nudge?.let {
            notifications.tidy(it.packageName, it.name)
            memory.recordTidyNudge(it.packageName, now())
        }
        // Last: updating the store itself ends this process.
        plan.updates.forEach { app -> installs.submit { getNow(app, null) }.get() }
    }
}
