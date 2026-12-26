package io.github.realmrlogan.toybox.store

import io.github.realmrlogan.toybox.catalog.Catalog
import io.github.realmrlogan.toybox.catalog.CatalogApp
import io.github.realmrlogan.toybox.library.Game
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
 * Blocking work runs on [io] (what screens load; never the network), [checking] (asking the server what's new),
 * [background] (the periodic job, restores), [installs] (one download at a time) or [saving] (asking games for their
 * saves), so a long job never stalls a screen.
 */
class Store(
    /** The store's own package name. */
    private val self: String,
    private val catalogFeed: CatalogFeed,
    private val artwork: Artwork,
    private val apps: Apps,
    private val packages: Packages,
    private val saves: Saves,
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
    val checking = newExecutor()
    val background = newExecutor()
    private val installs = newExecutor()
    private val saving = newExecutor()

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

    /** Games being removed together with their save; it is forgotten once Android says the game is gone. */
    private val forgetting: MutableSet<String> = ConcurrentHashMap.newKeySet()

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
        return arrangeShelf(catalog?.apps.orEmpty(), installed, memory.seen, kept, now, TIDY_AFTER_MILLIS, self, saves::kept)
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

    /** Looks for new versions and starts updating. Not on [io]: on Wi-Fi without internet this can take a minute, and games must still open. */
    fun checkForUpdates() = checking.execute { if (refresh()) updateGames(shelf()) }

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

    /** Whether putting [game] away can keep its save: Android does that itself when archiving, otherwise the game must help. */
    fun canKeepSave(game: Game) = game.installed.let { it == null || packages.canArchive || it.handsOverSave }

    /** Whether there is a save of [game] that [clearSave] can reach. An installed game from before it could clear its own must be updated first. */
    fun canClearSave(game: Game) = game.installed.let { if (it == null) game.keptSave else it.archived || it.handsOverSave }

    /**
     * Puts a game away. With [keepSave] it is archived where Android supports it, otherwise removed once the store has
     * a copy of its save. Without, the game and its save both go.
     */
    fun putAway(pkg: String, keepSave: Boolean = true) = saving.execute {
        try {
            when {
                !keepSave -> removeWithSave(pkg)
                packages.canArchive -> {
                    forgetting -= pkg
                    if (saves.handsOver(pkg)) saves.collect(pkg) // spare: the archived game may be deleted from the home screen
                    packages.archive(pkg)
                }
                saves.handsOver(pkg) && !saves.collect(pkg) ->
                    events.say("Couldn't keep its progress, so ${nameOf(pkg)} is still here. Try again.")
                else -> {
                    forgetting -= pkg
                    packages.uninstall(pkg)
                }
            }
        } catch (e: Exception) {
            logger.log("putting $pkg away failed", e)
            events.say("Couldn't remove that game.")
        }
    }

    /** The save goes when Android reports the game gone, so saying no in Android's own dialog loses nothing. */
    private fun removeWithSave(pkg: String) {
        forgetting += pkg
        packages.uninstall(pkg)
    }

    /**
     * Deletes [pkg]'s save for good: the store's copy and the one in the game. An archived game can't be asked to
     * forget its save, so it is removed instead, and Android asks the user to confirm.
     */
    fun clearSave(pkg: String) = saving.execute {
        val name = nameOf(pkg)
        try {
            val installed = apps.list(setOf(pkg)).firstOrNull { it.packageName == pkg }
            when {
                installed?.archived == true -> return@execute removeWithSave(pkg)
                events.progress.containsKey(pkg) -> return@execute events.say("$name is updating. Try again in a moment.")
                installed != null && !saves.clearInGame(pkg) ->
                    return@execute events.say("Couldn't clear the save data. Update $name and try again.")
            }
            saves.forget(pkg) // last: until the game's own save is gone, this copy does no harm
            events.say("Save data cleared for $name.")
        } catch (e: Exception) {
            logger.log("clearing the save of $pkg failed", e)
            events.say("Couldn't clear the save data for $name.")
        }
    }

    private fun nameOf(pkg: String) = listing(pkg)?.name ?: pkg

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
        val name = nameOf(pkg)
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
                if (operation == Operation.UNINSTALL && forgetting.remove(pkg)) saves.forget(pkg)
                notifications.clearConfirm(pkg)
                events.clearProgress(pkg)
            }
            InstallStatus.ABORTED -> { // the user said no
                if (operation == Operation.INSTALL) declined += pkg
                forgetting -= pkg
                events.clearProgress(pkg)
            }
            InstallStatus.FAILED -> {
                forgetting -= pkg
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
     * keep saves the store has no copy of yet, refresh, nudge about new or unused games, then update installed games (the store last). Blocking.
     */
    fun backgroundSync() {
        // Games hand their saves over when they're left. This covers one that hasn't been opened since it learned to.
        shelf().myGames.filter { it.installed!!.handsOverSave && !it.keptSave && !events.progress.containsKey(it.packageName) }
            .forEach { saves.collect(it.packageName) }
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
