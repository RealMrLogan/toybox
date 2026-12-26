package io.github.realmrlogan.toybox.ui

import android.app.Activity
import android.app.Dialog
import android.content.ComponentName
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageInfo
import android.content.pm.ProviderInfo
import android.content.pm.Signature
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.view.View
import android.view.ViewGroup
import android.widget.ScrollView
import android.widget.TextView
import io.github.realmrlogan.toybox.Toybox
import io.github.realmrlogan.toybox.device.KeptSaves
import io.github.realmrlogan.toybox.device.sha256Hex
import io.github.realmrlogan.toybox.store.Store
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowDialog
import org.robolectric.shadows.ShadowLooper
import org.robolectric.shadows.ShadowToast
import java.io.File
import java.util.concurrent.TimeUnit

/** Opens the real screens on a device with games installed, and updates one. Pictures are kept in build/screens. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h800dp-port-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ScreensTest {
    private val app get() = RuntimeEnvironment.getApplication() as Toybox
    private val pkg = "io.github.realmrlogan"
    private val updating = "$pkg.flapjack"
    /** The last two are in the store but not on the device. */
    private val games = File("../catalog").list()!!.map { it.removeSuffix(".json") }.filter { it != "toybox" }.sorted()
    private val notInstalled = listOf("waddlemore", "wigglewatt")

    private fun listingOf(game: String) = File("../games/$game/fastlane/metadata/android/en-US")
    private fun iconUrl(game: String) = "https://example.com/$game/icon.png"

    /** The real store listings, with their pictures as if the store had downloaded them already. */
    @Before fun installGames() {
        val images = File(app.filesDir, "images").apply { mkdirs() }
        val listings = JSONArray(games.map { game ->
            val listing = listingOf(game)
            val shots = File(listing, "images/phoneScreenshots").list().orEmpty().sorted()
            File(listing, "images/icon.png").copyTo(File(images, sha256Hex(iconUrl(game))))
            shots.forEach { File(listing, "images/phoneScreenshots/$it").copyTo(File(images, sha256Hex("https://example.com/$game/$it"))) }
            JSONObject().put("packageName", "$pkg.$game").put("name", File(listing, "title.txt").readText().trim())
                .put("versionCode", 1).put("versionName", "1.4").put("size", 12_300_000).put("apk", "$game.apk").put("sha256", "0".repeat(64))
                .put("added", "2026-01-01").put("summary", File(listing, "short_description.txt").readText().trim())
                .put("description", File(listing, "full_description.txt").readText().trim())
                .put("icon", iconUrl(game)).put("screenshots", JSONArray(shots.map { "https://example.com/$game/$it" }))
        })
        File(app.filesDir, "catalog.json").writeText(JSONObject().put("format", 1).put("apps", listings).toString())
        shadowOf(app.packageManager).setCanRequestPackageInstalls(true)
        (games - notInstalled.toSet()).forEach { game ->
            val main = ComponentName("$pkg.$game", "$pkg.$game.Main")
            shadowOf(app.packageManager).run {
                installPackage(PackageInfo().apply { packageName = "$pkg.$game"; longVersionCode = 1 })
                addActivityIfNotPresent(main)
                addIntentFilterForActivity(main, IntentFilter(Intent.ACTION_MAIN).apply { addCategory(Intent.CATEGORY_LAUNCHER) })
            }
        }
    }

    /** Lets the store's own threads finish, then whatever they posted to the screen. */
    private fun settle() = repeat(3) {
        app.store.checking.submit {}.get(60, TimeUnit.SECONDS)
        app.store.io.submit {}.get(60, TimeUnit.SECONDS)
        ShadowLooper.idleMainLooper() // builds the views, which ask for their pictures
        app.images.decoding.submit {}.get(60, TimeUnit.SECONDS)
        ShadowLooper.idleMainLooper()
    }

    private fun Activity.find(description: String): View? {
        fun View.search(): View? = if (contentDescription == description) this
            else (this as? ViewGroup)?.let { g -> (0 until g.childCount).firstNotNullOfOrNull { g.getChildAt(it).search() } }
        return window.decorView.search()
    }

    private fun View.all(): List<View> = listOf(this) + ((this as? ViewGroup)?.let { g -> (0 until g.childCount).flatMap { g.getChildAt(it).all() } }.orEmpty())

    /** With [whole], all of a scrolling screen rather than what fits. */
    private fun Activity.picture(name: String, whole: Boolean = false) {
        val scroll = window.decorView.all().filterIsInstance<ScrollView>().first()
        val view = if (whole) scroll.getChildAt(0) else window.decorView
        val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        bitmap.eraseColor(Palette.GROUND)
        view.draw(Canvas(bitmap))
        File("build/screens").mkdirs()
        File("build/screens/$name.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Test fun `a game's icon is off while it updates and back on afterwards`() {
        val store = Robolectric.buildActivity(StoreActivity::class.java).setup().get()
        settle()
        val events = app.store.events
        assertTrue(store.find("Play Flapjack")!!.isEnabled)

        events.setProgress(updating, 0f)
        ShadowLooper.idleMainLooper() // without waiting for the shelf to reload
        assertNull(store.find("Play Flapjack"))
        assertFalse(store.find("Updating Flapjack")!!.isEnabled)
        settle()
        store.picture("updating-waiting")

        events.setProgress(updating, 0.42f)
        settle()
        store.picture("updating-42")
        shadowOf(store).clearNextStartedActivities()
        store.find("Updating Flapjack")!!.performClick()
        assertFalse(app.store.launch(updating))
        assertNull(shadowOf(app).nextStartedActivity)
        assertTrue(store.find("Play Scamper")!!.isEnabled)

        events.clearProgress(updating)
        ShadowLooper.idleMainLooper()
        store.find("Play Flapjack")!!.let { assertTrue(it.isEnabled); it.performClick() }
        assertEquals(updating, shadowOf(app).nextStartedActivity.component!!.packageName)
    }

    @Test fun `a game's page can't play it while it updates`() {
        val page = Robolectric.buildActivity(GameActivity::class.java, GameActivity.intent(app, updating)).setup().get()
        settle()
        assertNotNull(page.find("Play"))
        app.store.events.setProgress(updating, 0.42f)
        ShadowLooper.idleMainLooper()
        assertNull(page.find("Play"))
        assertFalse(page.find("Updating…")!!.isEnabled)
        page.picture("page-updating")
        app.store.events.clearProgress(updating)
        ShadowLooper.idleMainLooper()
        assertTrue(page.find("Play")!!.isEnabled)
    }

    private fun openTab(name: String): StoreActivity {
        val store = Robolectric.buildActivity(StoreActivity::class.java).setup().get()
        settle()
        goOnline()
        store.window.decorView.all().first { it.contentDescription?.startsWith(name) == true }.performClick()
        settle()
        return store
    }

    /** As if the catalog's server had answered; there is none here. */
    private fun goOnline() {
        Store::class.java.getDeclaredField("reachable").apply { isAccessible = true }.set(app.store, true)
        app.store.events.changed()
        settle()
    }

    private fun picturesOf(size: String) {
        openTab("My games").apply { picture("$size-mine"); picture("$size-mine-whole", whole = true) }
        openTab("Get games").picture("$size-get")
        openTab("Settings").picture("$size-settings")
        val report = "device=Amazon KFTUWI\nandroid=11\nhz=60\nversion=1.4\nturns=9000\n"
        app.playReports.add("$pkg.flapjack", report + "frames=8990\nworstSecond=58\nlongestMs=33")
        app.playReports.add("$pkg.jawbreaker", report + "frames=7100\nworstSecond=24\nlongestMs=316")
        app.playReports.add("$pkg.scamper", report + "frames=8600\nworstSecond=41\nlongestMs=116")
        openTab("Settings").picture("$size-settings-speeds", whole = true)
        Robolectric.buildActivity(GameActivity::class.java, GameActivity.intent(app, "$pkg.jawbreaker")).setup().get().let {
            settle()
            it.picture("$size-page")
            it.picture("$size-page-whole", whole = true)
        }
    }

    @Test fun `phone upright`() = picturesOf("phone")

    @Test @Config(qualifiers = "w360dp-h640dp-port-xhdpi") fun `small phone`() = picturesOf("small")

    @Test @Config(qualifiers = "w800dp-h360dp-land-xhdpi") fun `phone on its side`() = picturesOf("side")

    @Test @Config(qualifiers = "sw800dp-w1280dp-h800dp-land-mdpi") fun `tablet on its side`() = picturesOf("tablet")

    @Test @Config(qualifiers = "sw600dp-w600dp-h960dp-port-hdpi") fun `small tablet upright`() = picturesOf("tablet-upright")

    @Test fun `phone with large letters`() {
        RuntimeEnvironment.setFontScale(1.3f)
        picturesOf("large-letters")
    }

    private fun everyGameToGet(size: String) {
        games.forEach { shadowOf(app.packageManager).deletePackage("$pkg.$it") }
        val store = openTab("Get games")
        store.picture("$size-get-all", whole = true)
        games.forEach { game ->
            val get = store.find("Get " + File(listingOf(game), "title.txt").readText().trim())
            assertTrue("$game can be got", get != null && get.height > 0 && get.width > 0)
        }
        openTab("My games").picture("$size-mine-empty")
    }

    @Test fun `a new phone offers every game`() = everyGameToGet("phone")

    @Test @Config(qualifiers = "sw800dp-w1280dp-h800dp-land-mdpi") fun `a new tablet offers every game`() = everyGameToGet("tablet")

    @Test @Config(sdk = [30]) fun `the oldest Android`() = picturesOf("android11")

    @Test fun `every game's store icon is a full square and is what the library shows`() {
        val store = openTab("My games")
        games.forEach { game ->
            val icon = BitmapFactory.decodeFile(File(listingOf(game), "images/icon.png").path)
            assertEquals("$game's icon is 512 wide", 512, icon.width)
            assertEquals("$game's icon is square", icon.width, icon.height)
            val pixels = IntArray(512 * 512).also { icon.getPixels(it, 0, 512, 0, 0, 512, 512) }
            assertTrue("$game's icon has no see-through parts", pixels.all { it ushr 24 == 255 })
        }
        val expected = (games - notInstalled.toSet()).map { "Play " + File(listingOf(it), "title.txt").readText().trim() }
        expected.forEach { says ->
            val icons = store.window.decorView.all().filter { it.contentDescription == says }.flatMap { it.all() }.filterIsInstance<GameIcon>()
            assertTrue(says, icons.isNotEmpty() && icons.all { it.bitmap != null })
        }
    }

    @Test fun `a game without a store icon shows its launcher icon or its initial`() {
        val catalog = File(app.filesDir, "catalog.json")
        catalog.writeText(catalog.readText().replace(iconUrl("scamper").replace("/", "\\/"), "https:\\/\\/example.com\\/missing.png")
            .replace(iconUrl("scamper"), "https://example.com/missing.png"))
        val store = openTab("My games")
        val icons = store.find("Play Scamper")!!.all().filterIsInstance<GameIcon>()
        assertTrue(icons.isNotEmpty() && icons.all { it.bitmap == null })
        store.picture("missing-icon", whole = true)
    }

    /** As if the installed Flapjack is new enough to hand over its save. */
    private fun handsOverItsSave() {
        val provider = ComponentName(updating, "SaveProvider")
        shadowOf(app.packageManager).addOrUpdateProvider(ProviderInfo().apply {
            packageName = updating; name = provider.className; authority = "$updating.saves"
        })
        for (signed in listOf(updating, app.packageName)) {
            @Suppress("DEPRECATION")
            shadowOf(app.packageManager).getInternalMutablePackageInfo(signed).signatures = arrayOf(Signature("abcd"))
        }
    }

    private fun openPage(game: String): GameActivity =
        Robolectric.buildActivity(GameActivity::class.java, GameActivity.intent(app, "$pkg.$game")).setup().get().also { settle() }

    private fun Activity.row(label: String) = window.decorView.all().firstOrNull { it.contentDescription?.startsWith(label) == true }

    /** The dialog that pressing the row opens, with its picture kept. */
    private fun Activity.press(label: String): Dialog {
        row(label)!!.performClick()
        ShadowLooper.idleMainLooper()
        return ShadowDialog.getLatestDialog()
    }

    private fun Dialog.view(says: String) = window!!.decorView.all().first { it.contentDescription == says }
    private fun Dialog.has(words: String) = window!!.decorView.all().filterIsInstance<TextView>().any { it.text.contains(words) }
    private fun Dialog.picture(name: String) {
        val view = window!!.decorView
        val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        view.draw(Canvas(bitmap))
        File("build/screens").mkdirs()
        File("build/screens/$name.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Test fun `a game that can't hand over its save says that its progress goes`() {
        val page = openPage("flapjack")
        assertNull(page.row("Clear save data"))
        val dialog = page.press("Remove game")
        assertTrue(dialog.has("will be deleted"))
        dialog.picture("remove-old-game")
    }

    @Test fun `removing a game keeps its save unless the switch is turned off`() {
        handsOverItsSave()
        val page = openPage("flapjack")
        page.picture("page-manage", whole = true)
        val dialog = page.press("Remove game")
        assertTrue(dialog.has("comes back"))
        dialog.picture("remove-keep")
        dialog.view("Keep save data").performClick()
        ShadowLooper.idleMainLooper()
        assertTrue(dialog.has("deleted for good"))
        dialog.picture("remove-delete")
    }

    @Test fun `clearing asks first, and saying no keeps the save`() {
        handsOverItsSave()
        app.keptSaves.write(updating, KeptSaves.Copy("level 9", 1))
        val dialog = openPage("flapjack").press("Clear save data")
        assertTrue(dialog.has("deleted for good"))
        dialog.picture("clear")
        dialog.view("Keep it").performClick()
        settle()
        assertTrue(app.keptSaves.has(updating))
    }

    @Test fun `a game that isn't here says its progress will come back, until that is cleared`() {
        app.keptSaves.write("$pkg.waddlemore", KeptSaves.Copy("level 9", 1))
        val page = openPage("waddlemore")
        goOnline()
        page.picture("page-kept", whole = true)
        assertTrue(page.window.decorView.all().filterIsInstance<TextView>().any { it.text == "Your progress will come back." })
        page.press("Clear save data").view("Clear save data").performClick()
        val deadline = System.currentTimeMillis() + 20_000
        while (app.keptSaves.has("$pkg.waddlemore") && System.currentTimeMillis() < deadline) Thread.sleep(20)
        settle()
        assertFalse(app.keptSaves.has("$pkg.waddlemore"))
        assertEquals("Save data cleared for Waddlemore.", ShadowToast.getTextOfLatestToast())
        assertNull(page.row("Clear save data"))
    }

    @Test @Config(sdk = [35]) fun `removed games keep their place in the library`() {
        listOf("scamper", "moonmelt").forEach { game ->
            shadowOf(app.packageManager).getInternalMutablePackageInfo("$pkg.$game").applicationInfo!!.isArchived = true
        }
        val store = openTab("My games")
        assertNotNull(store.find("Bring back Scamper"))
        assertNull(store.find("Play Scamper"))
        store.picture("removed-whole", whole = true)
    }
}
