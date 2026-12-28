package io.github.realmrlogan.jitterbox

import android.content.pm.ApplicationInfo
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.media.AudioManager
import android.media.MediaPlayer
import android.os.SystemClock
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import io.github.realmrlogan.jitterbox.play.Bot
import io.github.realmrlogan.jitterbox.play.Kind
import io.github.realmrlogan.jitterbox.play.Look
import io.github.realmrlogan.jitterbox.play.Mode
import io.github.realmrlogan.jitterbox.play.Own
import io.github.realmrlogan.jitterbox.play.PER_BEAT
import io.github.realmrlogan.jitterbox.play.Run
import io.github.realmrlogan.jitterbox.play.Song
import io.github.realmrlogan.jitterbox.play.State
import io.github.realmrlogan.jitterbox.play.songs
import io.github.realmrlogan.jitterbox.screens.PlayActivity
import io.github.realmrlogan.jitterbox.screens.PlayView
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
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
    private val game by lazy { all(root).filterIsInstance<PlayView>().first() }
    private val run get() = game.run!!
    private val saved get() = RuntimeEnvironment.getApplication().getSharedPreferences("progress", 0)

    @Before fun clock() {
        RuntimeEnvironment.getApplication().applicationInfo.run { flags = flags and ApplicationInfo.FLAG_DEBUGGABLE.inv() } // no frame rate in the pictures
        ShadowChoreographer.setPaused(true) // frames come as the test moves the clock, not as fast as they can
        ShadowChoreographer.setFrameDelay(Duration.ofMillis(16))
        ShadowMediaPlayer.setMediaInfoProvider { ShadowMediaPlayer.MediaInfo(200_000, 0) }
    }

    private fun all(v: View): List<View> = listOf(v) + if (v is ViewGroup) (0 until v.childCount).flatMap { all(v.getChildAt(it)) } else emptyList()
    private fun shown() = all(root).filter { it.isShown }
    private fun find(says: String) = shown().firstOrNull { it.isClickable && it.contentDescription?.startsWith(says) == true }
    private fun press(says: String) { (find(says) ?: error("No $says among " + shown().mapNotNull { it.contentDescription })).performClick(); settle() }
    private fun frames(n: Int) = repeat(n) { ShadowLooper.idleMainLooper(16, TimeUnit.MILLISECONDS) }
    /** Waits for what loads in the background. */
    private fun settle() { repeat(14) { Thread.sleep(30); frames(1) } }
    private fun save(songs: Int, stars: Int = 7) = saved.edit().run { for (i in 0 until songs) putInt("stars$i", stars); apply() }

    private fun picture(name: String) {
        val b = Bitmap.createBitmap(root.width, root.height, Bitmap.Config.ARGB_8888)
        root.draw(Canvas(b))
        File("build/screens").mkdirs()
        File("build/screens/$name.png").outputStream().use { b.compress(Bitmap.CompressFormat.PNG, 100, it) }
        for (x in 0 until b.width step 40) for (y in 0 until b.height step 40) assertEquals("$name has a hole at $x,$y", 255, Color.alpha(b.getPixel(x, y)))
    }
    private fun bigEnough(least: Int) { for (b in shown().filter { it.isClickable && it.contentDescription != null }) assertTrue("${b.contentDescription} is ${b.width}x${b.height}", b.width >= least && b.height >= least) }

    /** Plays until [until], or the song ends. */
    private fun play(until: (Run) -> Boolean = { false }) { val r = run; val bot = Bot(r, greedy = true); var n = 0; while (r.state != State.WON && !until(r) && n++ < 12000) { bot.step(.016f); frames(1) } }
    private fun win() { play(); assertEquals(State.WON, run.state); frames(200); settle(); frames(90) }
    /** Never taps. */
    private fun crash(times: Int = 1) { val r = run; val to = r.stuck + times; var n = 0; while (r.stuck < to && n++ < 9000) frames(1) }

    @Test fun `from the first screen through a song to the next`() {
        controller; settle(); frames(150); picture("title"); bigEnough(48)
        press("Play"); play { it.beat > 6 }; picture("start")
        play { it.beat > 9.4f }; picture("hop"); play { it.section == 2 && it.beat > it.chart.sections[2].from + 5.5f }; picture("later")
        press("Pause"); picture("paused"); val t = run.beat; frames(60); assertEquals(t, run.beat, 0f)
        press("Carry on"); frames(30); assertTrue(run.beat > t)
        win(); picture("end"); assertEquals(3, saved.getInt("stars0", 0) and 3); bigEnough(48)
        press("Next"); assertEquals(Song.NAMES[1], "uptown-hop"); play { it.beat > 8 }
        controller.pause(); assertTrue(find("Carry on") != null); controller.resume()
        press("Home"); assertNull(game.run); press("Exit"); assertTrue(controller.get().isFinishing)
    }

    @Test fun `crashing is kind`() {
        controller; settle(); press("Play"); crash(); frames(6); picture("crash")
        val r = run; frames(60); assertEquals(State.PLAYING, r.state); assertEquals(2, r.take); frames(50); picture("again")
        crash(6); assertNull(find("Skip ahead")); crash(); frames(60); picture("stuck")
        press("Skip ahead"); assertEquals(1, r.section); assertNull(find("Skip ahead")); play { it.beat > 20 }; press("Pause"); press("From the top"); assertEquals(1, run.take); assertFalse(run.helped)
    }

    /** On a tablet the game's own music counts as music that is on. It must not keep the next piece from starting. */
    @Test fun `the band plays in every song and at home`() {
        val audio = shadowOf(RuntimeEnvironment.getApplication().getSystemService(AudioManager::class.java)); val players = ArrayList<MediaPlayer>()
        ShadowMediaPlayer.setCreateListener { p, _ -> players += p }
        fun plays() = players.count { p -> !shadowOf(p).isReallyReleased() && p.isPlaying }
        fun wait() { repeat(4) { audio.setIsMusicActive(plays() > 0); frames(30) } } // Android notices a little later
        controller; settle(); wait(); assertEquals("at home", 1, plays())
        press("Play"); play { it.beat > 5 }; val song = players.last(); assertTrue("in a song", song.isPlaying && plays() == 1); assertEquals("on the beat", run.beat * 60_000 / run.bpm, song.currentPosition.toFloat(), 60f)
        crash(); assertFalse(song.isPlaying); frames(70); assertTrue("after a crash", song.isPlaying)
        press("Pause"); assertEquals("paused", 0, plays()); press("Carry on"); assertEquals("carried on", 1, plays())
        controller.pause(); assertEquals("away", 0, plays()); controller.resume(); press("Home"); wait(); assertEquals("home again", 1, plays()); val tune = players.last(); val at = tune.currentPosition; press("All songs"); press("Back"); assertTrue("goes on", tune.isPlaying && tune.currentPosition > at)
        press("Turn music off"); wait(); assertEquals("off", 0, plays()); press("Play"); play { it.beat > 5 }; assertEquals(0, plays())
    }

    @Test fun `it keeps quiet while the player's own music is on`() {
        val audio = shadowOf(RuntimeEnvironment.getApplication().getSystemService(AudioManager::class.java)); val players = ArrayList<MediaPlayer>(); ShadowMediaPlayer.setCreateListener { p, _ -> players += p }
        audio.setIsMusicActive(true); controller; settle(); press("Play"); play { it.beat > 6 }; assertTrue(players.none { !shadowOf(it).isReallyReleased() && it.isPlaying })
        audio.setIsMusicActive(false); play { it.beat > 14 }; val song = players.last(); assertTrue(song.isPlaying); assertEquals("on the beat", run.beat * 60_000 / run.bpm, song.currentPosition.toFloat(), 60f)
    }
    private fun ShadowMediaPlayer.isReallyReleased() = state == ShadowMediaPlayer.State.END

    @Test fun `every place and every ride`() {
        save(18, 1); saved.edit().putInt("lessons", 63).apply(); controller; settle()
        fun go(song: Int, mode: Mode, at: Float) {
            press("All songs"); press("Song ${song + 1},"); val r = run; val s = r.chart.sections.indexOfFirst { it.mode == mode }; check(s >= 0) { "No $mode in $song: ${r.chart.sections.map { it.mode }}" }
            repeat(s) { r.skip() }; play { it.beat > r.chart.sections[s].from + at }; picture("ride-${song + 1}-${mode.name.lowercase()}"); press("Pause"); press("Home")
        }
        val rides = Mode.entries.associateWith { m -> songs.indices.filter { i -> songs[i].chart.sections.any { it.mode == m } } }
        for ((i, song) in listOf(1, 4, 7, 10, 13, 16).withIndex()) { val m = Mode.entries.filter { song in rides.getValue(it) && it != Mode.HOP }; go(song, m.getOrElse(i % maxOf(1, m.size)) { Mode.HOP }, 7.3f) }
        for (k in Kind.entries) {
            val i = songs.indices.last { n -> songs[n].place.ordinal == k.ordinal + 1 && songs[n].chart.things.any { it.kind == k && !it.down } }; val t = songs[i].chart.things.last { it.kind == k && !it.down }
            press("All songs"); press("Song ${i + 1},"); repeat(run.chart.sectionAt(t.x / PER_BEAT)) { run.skip() }; play { it.x > t.x - 2.2f }; picture("thing-${k.name.lowercase()}"); press("Pause"); press("Home")
        }
        for (m in Mode.entries) go(rides.getValue(m).last(), m, 14.2f)
    }

    @Test fun `the other cards`() {
        save(12); controller; settle(); picture("title-later")
        press("All songs"); picture("songs"); bigEnough(48); press("Back")
        press("Boxes"); press("Ribbit"); picture("boxes"); assertEquals(Look.FROG.ordinal, saved.getInt("look", 0)); press("Back")
        press("All songs"); press("Jam Session"); val r = run; play { it.bars >= 5 }; picture("jam"); while (!r.lost) frames(1); frames(90); settle(); picture("jam-end")
        assertEquals(r.bars, saved.getInt("jam", 0)); press("Home")
    }

    @Test fun `making a song`() {
        controller; settle(); press("Studio"); picture("studio-new"); assertFalse(find("Play my song 1")!!.isEnabled)
        for (r in listOf("Spike", "Step up", "Two spikes", "Down to the floor", "Bell", "Drum over a wall")) press(r)
        press("Add a line: Paper dart"); for (r in listOf("Gate above the middle", "High gate", "Gate in the middle", "Low gate")) press(r)
        press("Add a line: Record"); press("Flip"); press("Flip past a wall"); press("Take the last riff away"); press("Long flip"); press("Place"); picture("studio"); bigEnough(48)
        assertEquals("BEACH HOP:^uMDoP ZIG:5642 SPIN:/=", saved.getString("own0", "")); assertFalse(Own.read(saved.getString("own0", "")!!).empty)
        press("Play my song 1"); play { it.beat > 9 }; picture("own"); win(); picture("own-end"); press("Studio"); press("My song 2"); press("Back"); assertNull(game.run)
    }

    private fun touch(action: Int) { val now = SystemClock.uptimeMillis(); MotionEvent.obtain(now, now, action, 200f, 200f, 0).let { game.dispatchTouchEvent(it); it.recycle() } }

    @Test fun `a finger and a keyboard`() {
        controller; settle(); press("Play"); play { it.beat > 1 }; val r = run; assertTrue(r.grounded)
        touch(MotionEvent.ACTION_DOWN); assertFalse(r.grounded); assertTrue(r.held); touch(MotionEvent.ACTION_UP); assertFalse(r.held)
        while (!r.grounded) frames(1)
        game.dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_SPACE)); assertTrue(r.held); assertFalse(r.grounded); game.dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_SPACE)); assertFalse(r.held)
    }

    /** Leaving while a song is still loading must not start it later. */
    @Test fun `home wins over a song that is still loading`() {
        controller; settle(); find("Play")!!.performClick(); find("Pause")!!.performClick(); press("Home"); frames(60); assertNull(game.run); assertTrue(find("Play") is Button)
    }

    @Test fun `another size of window keeps the run`() {
        controller; settle(); press("Play"); play { it.beat > 6 }; val r = run; val at = r.beat
        RuntimeEnvironment.setQualifiers("w900dp-h700dp-land-mdpi")
        controller.configurationChange(Configuration(RuntimeEnvironment.getApplication().resources.configuration)); settle(); frames(5)
        assertSame(r, game.run); assertTrue(r.beat >= at); picture("window")
    }

    @Test @Config(qualifiers = "w640dp-h360dp-land-xhdpi") fun `a small phone`() = small("small")
    @Test @Config(qualifiers = "w800dp-h360dp-land-xhdpi") fun `a long phone`() = small("long-phone")
    private fun small(name: String) {
        save(9); saved.edit().putString("own0", "FAIR HOP:^uMDoP ZIG:5642 SPIN:/=").apply()
        controller; settle(); picture("$name-title"); bigEnough(96)
        press("All songs"); picture("$name-songs"); press("Back"); press("Boxes"); picture("$name-boxes"); press("Back"); press("Studio"); picture("$name-studio"); bigEnough(96); press("Back")
        press("All songs"); press("Song 10,"); play { it.beat > 21 }; picture("$name-play"); press("Pause"); picture("$name-paused"); bigEnough(96); press("Carry on"); win(); picture("$name-end"); bigEnough(96)
    }
}
