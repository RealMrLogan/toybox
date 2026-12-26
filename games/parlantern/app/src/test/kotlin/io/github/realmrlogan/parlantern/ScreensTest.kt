package io.github.realmrlogan.parlantern

import android.content.pm.ApplicationInfo
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.os.SystemClock
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import io.github.realmrlogan.parlantern.play.Guide
import io.github.realmrlogan.parlantern.play.Kind
import io.github.realmrlogan.parlantern.play.Night
import io.github.realmrlogan.parlantern.play.Put
import io.github.realmrlogan.parlantern.play.Say
import io.github.realmrlogan.parlantern.play.Serve
import io.github.realmrlogan.parlantern.play.Town
import io.github.realmrlogan.parlantern.play.Ware
import io.github.realmrlogan.parlantern.screens.NightCard
import io.github.realmrlogan.parlantern.screens.PlayActivity
import io.github.realmrlogan.parlantern.screens.Sound
import io.github.realmrlogan.parlantern.screens.StallView
import io.github.realmrlogan.parlantern.screens.StallView.Id
import io.github.realmrlogan.parlantern.screens.StallView.Phase
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowChoreographer
import org.robolectric.shadows.ShadowLooper
import org.robolectric.shadows.ShadowMediaPlayer
import java.io.File
import java.time.Duration
import java.util.concurrent.TimeUnit

/** Plays the real screens with Android's own drawing code, to catch what the pure tests can't. Pictures go to build/screens. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w1280dp-h800dp-land-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ScreensTest {
    private val controller by lazy { Robolectric.buildActivity(PlayActivity::class.java).setup() }
    private val root by lazy { controller.get().findViewById<ViewGroup>(android.R.id.content) }
    private val game by lazy { all(root).filterIsInstance<StallView>().first() }
    private val saved get() = RuntimeEnvironment.getApplication().getSharedPreferences("progress", 0)
    private val shop get() = game.shift!!.shop
    private val book get() = game.shift!!.book

    @Before fun clock() {
        RuntimeEnvironment.getApplication().applicationInfo.run { flags = flags and ApplicationInfo.FLAG_DEBUGGABLE.inv() } // no frame rate in the pictures
        ShadowChoreographer.setPaused(true); ShadowChoreographer.setFrameDelay(Duration.ofMillis(16)) // frames come as the test moves the clock
        ShadowMediaPlayer.setMediaInfoProvider { ShadowMediaPlayer.MediaInfo(if (Thread.currentThread().stackTrace.any { it.className.endsWith(".Voice") }) 900 else 60_000, 0) } // a clip, or the music
    }

    private fun all(v: View): List<View> = listOf(v) + if (v is ViewGroup) (0 until v.childCount).flatMap { all(v.getChildAt(it)) } else emptyList()
    private fun shown() = all(root).filter { it.isShown }
    private fun press(says: String) { val b = shown().firstOrNull { it.isClickable && it.contentDescription?.startsWith(says) == true } ?: error("no $says among ${shown().filter { it.isClickable }.map { it.contentDescription }}"); b.performClick(); settle() }
    private fun frames(n: Int) = repeat(n) { ShadowLooper.idleMainLooper(16, TimeUnit.MILLISECONDS) }
    private fun settle() { repeat(12) { Thread.sleep(15); frames(1) } }
    private fun until(most: Int = 1500, what: () -> Boolean) { repeat(most) { if (what()) return; if (it % 20 == 0) Thread.sleep(4); frames(1) }; assertTrue("never came: ${game.phase}", what()) }

    /** A player who has done [nights] nights. */
    private fun save(nights: Int, base: String = "EN", learns: String = "ES", stars: Int = 3, vararg more: Pair<String, Any>) = saved.edit().run {
        val l = learns.lowercase(); putString("p0base", base); putString("p0learns", learns); putInt("p0coins", 640); for (i in 0 until nights) putInt("p0.$l.stars$i", if (i % 5 == 3) 2 else stars)
        putString("p0.$l.words", Night.taughtBy(nights - 1).withIndex().joinToString(";") { (i, w) -> "$w:${2 + i % 5}:${nights + i % 4 - 1}:3" }); putInt("p0.$l.nights", nights); for (i in 0..11) putInt("p0friend$i", i * 6)
        for ((k, v) in more) if (v is Int) putInt(k, v) else putString(k, v as String); apply()
    }

    private fun picture(name: String) {
        val b = Bitmap.createBitmap(root.width, root.height, Bitmap.Config.ARGB_8888); root.draw(Canvas(b)); File("build/screens").mkdirs()
        File("build/screens/$name.png").outputStream().use { b.compress(Bitmap.CompressFormat.PNG, 100, it) }
        for (x in 0 until b.width step 40) for (y in 0 until b.height step 40) assertEquals("$name has a hole at $x,$y", 255, Color.alpha(b.getPixel(x, y)))
    }

    private var down = 0L
    private fun touch(action: Int, x: Float, y: Float) { val now = SystemClock.uptimeMillis(); if (action == MotionEvent.ACTION_DOWN) down = now; MotionEvent.obtain(down, now, action, x, y, 0).let { game.dispatchTouchEvent(it); it.recycle() } }
    private fun tap(id: Id, n: Int = 0) { val r = game.hit(id, n); assertNotNull("no $id $n", r); touch(MotionEvent.ACTION_DOWN, r!!.centerX(), r.centerY()); touch(MotionEvent.ACTION_UP, r.centerX(), r.centerY()); frames(2) }

    private fun asked() = until { game.phase == Phase.ASK }
    private fun tile(text: String) { val v = shop.visit; val bank = if (v is Say) v.bank else (v as Guide).bank; val n = bank.indices.first { bank[it] == text && game.hit(Id.BANK, it) != null }; tap(Id.BANK, n) }
    /** Puts the right answer together with taps, without giving it. */
    private fun prepare() {
        when (val v = shop.visit) {
            is Serve -> for (w in v.wants) repeat(w.count) { tap(Id.WARE, v.shelf.indexOf(Ware(w.good, w.paint))) }
            is Put -> tap(Id.THING, v.things.indexOf(v.thing))
            is Say -> for (t in book.tiles(v.answers[0]).drop(v.given.size)) tile(t)
            is Guide -> for (s in v.steps) for (t in if (v.whole) listOf(book.text(s.file)) else book.tiles(s.file)) tile(t)
        }
    }
    private fun give() { val v = shop.visit; if (v is Put) tap(Id.SPOT, StallView.SPOTS.indexOf(v.spot)) else tap(Id.GIVE) }
    private fun serve() { asked(); prepare(); give(); until { game.phase == Phase.GLAD } }
    private fun skip() { frames(40); touch(MotionEvent.ACTION_DOWN, 5f, 5f); touch(MotionEvent.ACTION_UP, 5f, 5f); until { game.phase == Phase.ASK || game.phase == Phase.OVER } }
    private fun wholeNight(each: () -> Unit = {}) { var n = 0; while (game.phase != Phase.OVER) { serve(); each(); skip(); assertTrue(n++ < 40) }; settle(); frames(100) }
    private fun night(town: String, n: Int) { press("Towns"); press("$town, Night $n,"); press("Open the stall") }

    @Test fun `every sound and piece of music is there`() {
        val assets = RuntimeEnvironment.getApplication().assets
        assertEquals(Town.entries.map { "${it.name.lowercase()}.ogg" }.toSet() + "title.ogg", assets.list("music")!!.toSet())
        assertEquals(Sound.entries.map { "${it.name.lowercase()}.wav" }.toSet(), assets.list("sounds")!!.toSet())
    }

    @Test fun `a new player picks two languages and opens the stall`() {
        controller; settle(); frames(60); picture("title-new")
        press("Play"); press("Dansk"); press("English"); picture("languages") // base Dansk, then the first English is base again
        press("Let's go!"); picture("eve-first"); press("Open the stall")
        until { game.isReady }; asked(); frames(60); picture("first-how"); val v = shop.visit; assertSame(Kind.HOW, v.kind)
        prepare(); frames(10); picture("first-how-said"); give(); until { game.phase == Phase.GLAD }; frames(20); picture("first-glad"); skip()
        asked(); frames(400); picture("first-serve"); prepare(); frames(12); picture("first-serve-tray")
        press("Pause"); picture("paused"); press("Carry on"); frames(5); give(); until { game.phase == Phase.GLAD }
        controller.pause(); assertTrue(shown().any { it is Button && it.text == "Carry on" }); controller.resume(); press("Carry on")
        skip(); wholeNight(); picture("end"); assertEquals(3, saved.getInt("p0.es.stars0", 0)); assertTrue(saved.getInt("p0coins", 0) > 10)
        press("Next night"); picture("eve-second"); press("Open the stall"); asked(); press("Pause"); press("Home"); assertNull(game.shift); press("Exit to"); assertTrue(controller.get().isFinishing)
    }

    /** Every kind of customer, answered with taps. */
    @Test fun `every kind of customer in Spanish`() = everyKind("ES", "")
    @Test fun `every kind of customer in Danish`() = everyKind("DA", "da-")
    @Test fun `every kind of customer in German`() = everyKind("DE", "de-")
    private fun everyKind(learns: String, name: String) {
        save(48, learns = learns); controller; settle(); val seen = HashSet<Kind>()
        for ((town, n) in listOf("Baker Street" to 8, "Harbour Town" to 1, "Harbour Town" to 8, "Snowy Peak" to 8, "City of Lanterns" to 8, "Baker Street" to 4, "Orchard Hill" to 8)) {
            night(town, n); until { game.isReady }
            while (game.phase != Phase.OVER) { asked(); val k = shop.visit.kind; prepare(); frames(12); if (seen.add(k)) picture("${name}kind-${k.name.lowercase()}"); give(); if (k == Kind.GUIDE) { frames(70); picture("${name}walk") }; until { game.phase == Phase.GLAD }; skip() }
            settle(); press("Home")
        }
        assertTrue("$seen", seen.size >= 13)
    }

    @Test fun `wrong answers`() {
        save(20); controller; settle(); night("Harbour Town", 4); until { game.isReady }; val done = HashSet<Kind>()
        while (game.phase != Phase.OVER) {
            asked(); val v = shop.visit
            if (done.add(v.kind)) {
                when (v) {
                    is Serve -> { tap(Id.WARE, v.shelf.indexOfFirst { w -> v.wants.none { it.good == w.good } }); tap(Id.GIVE) }
                    is Say -> { v.bank.indices.filter { i -> v.bank[i] !in book.tiles(v.answers[0]) }.take(1).forEach { tap(Id.BANK, it) }; tap(Id.GIVE) }
                    is Guide -> { tap(Id.BANK, v.bank.indices.first { v.bank[it] != book.text(v.steps[0].file) }); tap(Id.GIVE) }
                    is Put -> Unit
                }
                until { game.phase == Phase.HUH }; frames(30); picture("wrong-${v.kind.name.lowercase()}"); until { game.phase == Phase.ASK }; assertEquals(1, shop.slips)
                tap(Id.HINT); frames(20); picture("hint-${v.kind.name.lowercase()}")
            }
            while (game.sentence.size > ((v as? Say)?.given?.size ?: 0)) tap(Id.STRIP, game.sentence.size - 1)
            serve(); skip()
        }
        settle(); frames(80); picture("end-slips"); assertTrue(done.size >= 3)
    }

    @Test fun `a thing can be dragged to its place`() {
        save(48); controller; settle(); night("Snowy Peak", 4); until { game.isReady }
        while (shop.visit !is Put) { serve(); skip() }; asked(); val v = shop.visit as Put
        val a = game.hit(Id.THING, v.things.indexOf(v.thing))!!; touch(MotionEvent.ACTION_DOWN, a.centerX(), a.centerY()); val b = game.touchable.first { it.id == Id.SPOT && it.n == StallView.SPOTS.indexOf(v.spot) }.at
        touch(MotionEvent.ACTION_MOVE, a.centerX() + 50, a.centerY() - 40); frames(2); picture("drag"); touch(MotionEvent.ACTION_MOVE, b.centerX(), b.centerY()); touch(MotionEvent.ACTION_UP, b.centerX(), b.centerY()); assertSame(Phase.GLAD, game.phase); frames(20); picture("put")
    }

    @Test fun `the other cards`() {
        save(21, more = arrayOf("p1base" to "FR", "p1learns" to "DE", "p1.de.stars0" to 3, "p0hasWAVES" to 1, "p0hasFISH" to 1, "p0hasFROG" to 1, "p0wearsAWNING" to "WAVES", "p0wearsLANTERN" to "FISH", "p0wearsPET" to "FROG", "p0toolTEA" to 2, "p0.es.ear0" to 3, "p0.es.long" to 17)); controller; settle(); frames(30); picture("title")
        press("Towns"); picture("towns"); press("Harbour Town, Night 1,"); picture("eve"); press("Back"); press("Back")
        press("My stall"); picture("stall"); press("Tip bowl"); assertEquals(580, saved.getInt("p0coins", 0)); press("awning dots"); press("pet moth"); assertEquals("DOTS", saved.getString("p0wearsAWNING", "")); picture("stall-later"); press("Back"); picture("title-worn")
        press("My words"); picture("words"); shown().first { it.contentDescription?.contains(", ") == true && it.isClickable }.performClick(); press("Back"); press("Regulars"); picture("friends"); press("Back")
        press("Languages"); picture("languages-chosen"); press("Back"); press("Player 1"); picture("players"); press("Joueur 2".replace("Joueur", "Player")); picture("title-french"); press("Joueur 2"); press("Joueur 1"); settle()
        press("Towns"); press("The Long Night"); picture("eve-long"); press("Open the stall"); until { game.isReady }; assertNull(shop.night); serve(); skip(); asked(); frames(20); picture("long")
        while (!shop.over) { asked(); val v = shop.visit; when (v) { is Serve -> { tap(Id.WARE, v.shelf.indexOfFirst { w -> v.wants.none { it.good == w.good } }); tap(Id.GIVE) }; is Put -> { tap(Id.THING, v.things.indexOfFirst { it != v.thing }); tap(Id.SPOT, StallView.SPOTS.indexOf(v.spot)) }; else -> { tap(Id.BANK, 0); tap(Id.GIVE) } }; until { game.phase == Phase.HUH || game.phase == Phase.GLAD || game.phase == Phase.OVER } }
        until { game.phase == Phase.OVER }; settle(); picture("long-end")
    }

    /** The garbage collector must have nothing to do in the middle of play. */
    @Test fun `frames make next to no garbage`() {
        save(48); controller; settle(); val bean = java.lang.management.ManagementFactory.getThreadMXBean() as com.sun.management.ThreadMXBean; val me = Thread.currentThread().threadId(); val seen = HashSet<Kind>(); val worst = StringBuilder()
        val b = Bitmap.createBitmap(root.width, root.height, Bitmap.Config.ARGB_8888); val c = Canvas(b)
        for ((town, n) in listOf("Baker Street" to 8, "Harbour Town" to 8, "City of Lanterns" to 8)) {
            night(town, n); until { game.isReady }
            while (game.phase != Phase.OVER) { asked(); val k = shop.visit.kind; prepare(); if (seen.add(k)) { repeat(300) { game.draw(c) }; val from = bean.getThreadAllocatedBytes(me); repeat(200) { game.draw(c) }; val each = (bean.getThreadAllocatedBytes(me) - from) / 200; worst.append(" $k $each"); assertTrue("$k makes $each bytes a frame", each < 400) }; give(); until { game.phase == Phase.GLAD }; skip() }
            settle(); press("Home")
        }
        println("bytes a frame:$worst")
    }

    @Test fun `by ear nothing is written`() {
        save(8); controller; settle(); press("Towns"); press("Orchard Hill, Night 5,"); press("By ear"); until { game.isReady }; asked(); assertTrue(shop.visit.byEar); frames(20); picture("by-ear"); wholeNight(); assertEquals(3, saved.getInt("p0.es.ear4", 0))
    }

    @Test @Config(qualifiers = "w960dp-h600dp-land-xhdpi") fun `the Fire HD 10`() = small("fire", 80)
    @Test @Config(qualifiers = "w640dp-h360dp-land-xhdpi") fun `a small phone`() = small("small", 96)
    @Test @Config(qualifiers = "w800dp-h360dp-land-xhdpi") fun `a long phone`() = small("long", 96)

    private fun small(name: String, least: Int) {
        save(48, base = "DE", learns = "FR"); controller; settle(); frames(30); picture("$name-title")
        for ((press, file) in listOf("Orte" to "towns", "Mein Stand" to "stall", "Meine Wörter" to "words", "Stammgäste" to "friends", "Sprachen" to "languages", "Spieler 1" to "players")) { press(press); picture("$name-$file"); if (file == "towns") assertTrue(shown().filterIsInstance<NightCard>().all { it.width >= least && it.height >= least }); press("Zurück") }
        val seen = HashSet<Kind>()
        for ((town, n) in listOf("Bäckergasse" to 8, "Hafenstadt" to 8, "Laternenstadt" to 8)) {
            press("Orte"); press("$town, Nacht $n,"); if (n == 8 && town == "Hafenstadt") picture("$name-eve"); press("Stand öffnen"); until { game.isReady }
            while (game.phase != Phase.OVER) { asked(); val k = shop.visit.kind; prepare(); frames(12); if (seen.add(k)) picture("$name-${k.name.lowercase()}"); for (h in game.touchable) if (h.id != Id.PLACE) assertTrue("${h.id} ${h.at}", h.at.width() >= least * 0.95f && h.at.height() >= least * 0.95f); give(); until { game.phase == Phase.GLAD }; skip() }
            settle(); picture("$name-end"); for (b in shown().filterIsInstance<Button>()) assertTrue("${b.text} is ${b.width}x${b.height}", b.width >= least && b.height >= least); press("Startseite")
        }
    }
}
