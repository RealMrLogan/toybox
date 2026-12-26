package io.github.realmrlogan.toybox.store

import io.github.realmrlogan.toybox.catalog.Catalog
import io.github.realmrlogan.toybox.catalog.CatalogApp
import io.github.realmrlogan.toybox.library.InstalledApp
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.io.IOException
import java.nio.file.Files
import java.util.concurrent.AbstractExecutorService
import java.util.concurrent.CountDownLatch
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

class StoreTest {
    private val day = 86_400_000L
    private val now = 100 * day
    private val self = "store.self"
    private val dir: File = Files.createTempDirectory("store-test").toFile()

    /** Everything the fakes did, in order. */
    private val log = mutableListOf<String>()

    private fun app(pkg: String, version: Long = 2) =
        CatalogApp(pkg, "Game $pkg", version, "", "", "", null, emptyList(), "https://x/$pkg.apk", "0".repeat(64), 10, "2026-01-01")

    private fun installed(pkg: String, version: Long = 1) = InstalledApp(pkg, pkg, version, false, now)

    private var catalog = Catalog(emptyList())
    private var online = true
    private var server = {}
    private var newExecutor: () -> ExecutorService = ::DirectExecutor
    private var downloadFails = false
    private var onDevice = listOf<InstalledApp>()
    private var archives = true
    private val saves = FakeSaves()
    private val memory = FakeMemory()
    private val events = StoreEvents { it.run() }

    private val store by lazy {
        Store(
            self = self,
            catalogFeed = object : CatalogFeed {
                override fun cached() = null
                override fun refresh() = server().let { if (online) catalog else throw IOException("offline") }
            },
            artwork = object : Artwork {
                override fun fetch(url: String) {}
                override fun keepOnly(urls: Collection<String>) {}
            },
            apps = object : Apps {
                override fun list(catalogPackages: Set<String>) = onDevice
                override fun launch(pkg: String) = true.also { log += "launch $pkg" }
                override fun canInstall() = true
                override fun hasUsageAccess() = false
            },
            packages = object : Packages {
                override val canArchive get() = archives
                override fun install(pkg: String, apk: File, unarchiveId: Int?) { log += "install $pkg" + (unarchiveId?.let { " #$it" } ?: "") }
                override fun uninstall(pkg: String) { log += "uninstall $pkg" }
                override fun archive(pkg: String) { log += "archive $pkg" }
                override fun requestUnarchive(pkg: String) { log += "unarchive $pkg" }
                override fun reportUnarchival(unarchiveId: Int, result: Unarchival) { log += "report #$unarchiveId $result" }
            },
            saves = saves,
            memory = memory,
            notifications = object : Notifications {
                override fun newGames(names: List<String>) { log += "notify new $names" }
                override fun tidy(pkg: String, name: String) { log += "notify tidy $pkg" }
                override fun clearConfirm(pkg: String) { log += "clear $pkg" }
            },
            downloader = Downloader { url, dest, _, _, _ ->
                if (downloadFails) throw IOException("dropped")
                log += "download $url"; dest.writeText("apk")
            },
            downloads = dir,
            events = events,
            logger = Logger { _, _ -> },
            now = { now },
            newExecutor = newExecutor,
        )
    }

    @After fun cleanUp() { dir.deleteRecursively() }

    @Test fun `background sync notifies before updating, and updates the store last`() {
        catalog = Catalog(listOf(app(self), app("a.game"), app("new.game")))
        onDevice = listOf(installed(self), installed("a.game"))
        store.backgroundSync()
        assertEquals(listOf("notify new [Game new.game]", "download https://x/a.game.apk", "install a.game",
            "download https://x/store.self.apk", "install store.self"), log)
        assertEquals(setOf("new.game"), memory.announced)
    }

    @Test fun `background sync does nothing offline`() {
        online = false
        store.backgroundSync()
        assertEquals(emptyList<String>(), log)
    }

    @Test fun `games still show and open while the server doesn't answer`() {
        val asked = CountDownLatch(1)
        val answer = CountDownLatch(1)
        server = { asked.countDown(); answer.await() }
        newExecutor = Executors::newSingleThreadExecutor
        onDevice = listOf(installed("a.game"))
        try {
            store.checkForUpdates()
            assertTrue(asked.await(10, TimeUnit.SECONDS))
            assertEquals(listOf("a.game"), store.io.submit<List<String>> { store.shelf().myGames.map { it.packageName } }.get(10, TimeUnit.SECONDS))
            assertTrue(store.launch("a.game"))
        } finally {
            answer.countDown()
        }
    }

    @Test fun `a confirm opens straight away on screen, otherwise as a notification`() {
        val prompt = FakePrompt()
        events.visibleScreens = 1
        store.onStatus(Operation.INSTALL, "a.game", InstallStatus.NEEDS_USER, null, prompt)
        events.visibleScreens = 0
        store.onStatus(Operation.INSTALL, "a.game", InstallStatus.NEEDS_USER, null, prompt)
        assertEquals(listOf("show", "notify a.game"), prompt.calls)
    }

    @Test fun `a failed install says so, a cancelled one doesn't`() {
        events.setProgress("a.game", 0.5f)
        store.onStatus(Operation.INSTALL, "a.game", InstallStatus.ABORTED, null, null)
        assertNull(events.message)
        assertFalse(events.progress.containsKey("a.game"))

        store.onStatus(Operation.INSTALL, "a.game", InstallStatus.FAILED, null, null)
        assertEquals("Couldn't get a.game. Try again later.", events.message)
        events.message = null
        store.onStatus(Operation.ARCHIVE, "a.game", InstallStatus.FAILED, null, null)
        assertNull(events.message)
    }

    @Test fun `success clears the progress and any confirm notification`() {
        events.setProgress("a.game", 1f)
        store.onStatus(Operation.INSTALL, "a.game", InstallStatus.SUCCESS, null, null)
        assertFalse(events.progress.containsKey("a.game"))
        assertEquals(listOf("clear a.game"), log)
    }

    @Test fun `restoring a game the catalog lacks reports why`() {
        online = false
        store.restore("gone.game", 7)
        assertEquals(listOf("report #7 NO_CONNECTIVITY"), log)
        log.clear()
        online = true
        store.restore("gone.game", 8)
        assertEquals(listOf("report #8 FAILED"), log)
    }

    @Test fun `restoring a listed game reinstalls it under the unarchive id`() {
        catalog = Catalog(listOf(app("a.game")))
        store.refresh()
        store.restore("a.game", 9)
        assertEquals(listOf("report #9 OK", "download https://x/a.game.apk", "install a.game #9"), log)
    }

    @Test fun `getting a game that is already downloading does nothing`() {
        events.setProgress("a.game", 0.3f)
        store.get(app("a.game"))
        assertEquals(emptyList<String>(), log)
        events.progress.clear()
        store.get(app("a.game"))
        assertEquals(listOf("download https://x/a.game.apk", "install a.game"), log)
        assertTrue(events.progress.containsKey("a.game")) // until Android reports back
    }

    @Test fun `a game can't be opened until its update is installed`() {
        store.get(app("a.game"))
        log.clear()
        assertFalse(store.launch("a.game"))
        assertTrue(store.launch("b.game"))
        store.onStatus(Operation.INSTALL, "a.game", InstallStatus.SUCCESS, null, null)
        assertTrue(store.launch("a.game"))
        assertEquals(listOf("launch b.game", "clear a.game", "launch a.game"), log)
    }

    @Test fun `a game can be opened again after its download fails`() {
        downloadFails = true
        store.get(app("a.game"))
        assertTrue(store.launch("a.game"))
    }

    @Test fun `an update waiting on a notification or an abandoned confirm leaves the game playable`() {
        store.get(app("a.game"))
        store.onStatus(Operation.INSTALL, "a.game", InstallStatus.NEEDS_USER, null, FakePrompt())
        assertTrue(store.launch("a.game"))

        events.visibleScreens = 1
        store.get(app("a.game"))
        store.get(app("b.game"))
        store.onStatus(Operation.INSTALL, "a.game", InstallStatus.NEEDS_USER, null, FakePrompt())
        assertFalse(store.launch("a.game"))
        store.releaseUnanswered()
        assertTrue(store.launch("a.game"))
        assertFalse(store.launch("b.game")) // still installing, no confirm involved
    }

    @Test fun `updates start only while the store is on screen, and not after a no`() {
        catalog = Catalog(listOf(app(self), app("a.game")))
        onDevice = listOf(installed(self), installed("a.game"))
        store.refresh()
        store.updateGames(store.shelf())
        assertEquals(emptyList<String>(), log)

        events.visibleScreens = 1
        store.updateGames(store.shelf())
        assertEquals(listOf("download https://x/a.game.apk", "install a.game"), log)
        store.onStatus(Operation.INSTALL, "a.game", InstallStatus.ABORTED, null, null)
        log.clear()
        store.updateGames(store.shelf())
        assertEquals(emptyList<String>(), log)
    }

    @Test fun `putting away archives where Android can`() {
        store.putAway("a.game")
        assertEquals(listOf("archive a.game"), log)
    }

    private fun removed(pkg: String, status: InstallStatus) = store.onStatus(Operation.UNINSTALL, pkg, status, null, null)

    @Test fun `without archiving, a game goes only once its save is kept`() {
        archives = false
        saves.inGame["a.game"] = "level 9"
        store.putAway("a.game")
        removed("a.game", InstallStatus.SUCCESS)
        assertEquals("level 9", saves.copies["a.game"])
        assertEquals("uninstall a.game", log.first())
    }

    @Test fun `a game whose save can't be kept stays`() {
        archives = false
        saves.inGame["a.game"] = "level 9"
        saves.broken = true
        store.putAway("a.game")
        assertEquals(emptyList<String>(), log)
        assertEquals("Couldn't keep its progress, so a.game is still here. Try again.", events.message)
    }

    @Test fun `a game too old to hand over its save can still be removed`() {
        archives = false
        store.putAway("old.game")
        assertEquals(listOf("uninstall old.game"), log)
    }

    @Test fun `removing a game with its save forgets the save only when the game is gone`() {
        saves.copies["a.game"] = "level 9"
        store.putAway("a.game", keepSave = false)
        assertEquals(listOf("uninstall a.game"), log)
        removed("a.game", InstallStatus.ABORTED)
        assertEquals("level 9", saves.copies["a.game"])
        removed("a.game", InstallStatus.SUCCESS) // a later removal, that didn't ask for the save to go
        assertEquals("level 9", saves.copies["a.game"])

        store.putAway("a.game", keepSave = false)
        removed("a.game", InstallStatus.SUCCESS)
        assertNull(saves.copies["a.game"])
    }

    @Test fun `clearing forgets the save in the game and the store's copy, and touches no other game`() {
        onDevice = listOf(installed("a.game"), installed("b.game"))
        listOf(saves.inGame, saves.copies).forEach { it["a.game"] = "level 9"; it["b.game"] = "level 3" }
        store.clearSave("a.game")
        assertEquals(mapOf("b.game" to "level 3"), saves.inGame)
        assertEquals(mapOf("b.game" to "level 3"), saves.copies)
        assertEquals("Save data cleared for a.game.", events.message)
    }

    @Test fun `when the game can't clear its save, nothing is cleared and it says so`() {
        onDevice = listOf(installed("a.game"))
        saves.inGame["a.game"] = "level 9"
        saves.copies["a.game"] = "level 9"
        saves.broken = true
        store.clearSave("a.game")
        assertEquals("level 9", saves.copies["a.game"])
        assertEquals("Couldn't clear the save data. Update a.game and try again.", events.message)
    }

    @Test fun `clearing the save of a game that isn't installed forgets the copy`() {
        saves.copies["a.game"] = "level 9"
        store.clearSave("a.game")
        assertNull(saves.copies["a.game"])
    }

    @Test fun `clearing the save of an archived game removes the game, once Android has asked`() {
        onDevice = listOf(installed("a.game").copy(archived = true))
        saves.copies["a.game"] = "level 9"
        store.clearSave("a.game")
        assertEquals(listOf("uninstall a.game"), log)
        assertEquals("level 9", saves.copies["a.game"])
        removed("a.game", InstallStatus.SUCCESS)
        assertNull(saves.copies["a.game"])
    }

    @Test fun `background sync keeps the saves it has no copy of, even offline`() {
        online = false
        onDevice = listOf("a.game", "b.game").map { installed(it).copy(handsOverSave = true) } + installed("old.game")
        saves.inGame["a.game"] = "level 9"
        saves.inGame["b.game"] = "level 3"
        saves.copies["b.game"] = "level 2" // b.game hands its own over when it's left
        store.backgroundSync()
        assertEquals(mapOf("a.game" to "level 9", "b.game" to "level 2"), saves.copies)
    }

    /** Games hand over what is in [inGame]; one that isn't there is too old to. */
    private class FakeSaves : Saves {
        val inGame = mutableMapOf<String, String>()
        val copies = mutableMapOf<String, String>()
        var broken = false
        override fun kept(pkg: String) = pkg in copies
        override fun forget(pkg: String) { copies -= pkg }
        override fun handsOver(pkg: String) = pkg in inGame
        override fun collect(pkg: String) = (!broken && pkg in inGame).also { if (it) copies[pkg] = inGame.getValue(pkg) }
        override fun clearInGame(pkg: String) = !broken && inGame.remove(pkg) != null
    }

    private class FakePrompt : Prompt {
        val calls = mutableListOf<String>()
        override fun show() { calls += "show" }
        override fun notify(name: String) { calls += "notify $name" }
    }

    private class FakeMemory : Memory {
        override var seen = emptySet<String>()
        override var announced = emptySet<String>()
        private val kept = mutableMapOf<String, Long>()
        private val nudged = mutableMapOf<String, Long>()
        override fun keptAt(pkg: String) = kept[pkg] ?: 0
        override fun recordKept(pkg: String, at: Long) { kept[pkg] = at }
        override fun lastTidyNudge(pkg: String) = nudged[pkg] ?: 0
        override fun recordTidyNudge(pkg: String, at: Long) { nudged[pkg] = at }
    }

    /** Runs every task on the calling thread, so tests see its effects straight away. */
    private class DirectExecutor : AbstractExecutorService() {
        override fun execute(command: Runnable) = command.run()
        override fun shutdown() {}
        override fun shutdownNow() = mutableListOf<Runnable>()
        override fun isShutdown() = false
        override fun isTerminated() = false
        override fun awaitTermination(timeout: Long, unit: TimeUnit) = true
    }
}
