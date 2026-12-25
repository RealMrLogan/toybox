package io.github.realmrlogan.gamekit.saves

import android.content.Context
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.io.File
import java.io.IOException

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class SaveKeeperTest {
    private val context: Context = RuntimeEnvironment.getApplication()
    private val toybox = FakeToybox()

    private fun prefs(name: String = "progress") = context.getSharedPreferences(name, Context.MODE_PRIVATE)
    private fun play(level: Int) { prefs().edit().putInt("level", level).commit() }
    private val level get() = prefs().getInt("level", 0)

    /** The game's process starting, in the install made at [installedAt]. */
    private fun open(installedAt: Long = 1) = SaveKeeper(context, installedAt, toybox).apply { start() }

    private fun uninstall() {
        SaveText.clear(context)
        File(context.dataDir, "shared_prefs").deleteRecursively()
        context.noBackupFilesDir.deleteRecursively()
    }

    @Test fun `a save survives deleting the game and installing it again`() {
        open(1).run { play(9); handOver() }
        uninstall()
        open(2).run { assertEquals(9, level); play(10); handOver() }
        uninstall()
        open(3)
        assertEquals(10, level)
    }

    @Test fun `progress from before the game could hand it over stays as it is`() {
        play(9)
        open().handOver()
        assertEquals(9, level)
        assertTrue("9" in toybox.copy!!.save)
    }

    @Test fun `an old copy never replaces progress made since`() {
        open(1).run { play(5); handOver() }
        uninstall()
        open(2)
        play(9) // killed before it could hand this over
        open(2)
        assertEquals(9, level)
    }

    @Test fun `a copy from this same install is never put back`() {
        open(1).run { play(9); handOver() }
        uninstall() // here: "Clear storage" in Android's settings, which keeps the install time
        open(1)
        assertEquals(0, level)
    }

    @Test fun `without Toybox the game just plays, and catches up when Toybox is there`() {
        toybox.away = true
        play(3)
        open().handOver()
        open().run { toybox.away = false; handOver() }
        assertTrue("3" in toybox.copy!!.save)
    }

    @Test fun `a new install that couldn't ask for its copy doesn't overwrite it, and takes it at the next start`() {
        open(1).run { play(9); handOver() }
        uninstall()
        toybox.away = true
        val game = open(2)
        toybox.away = false
        play(1)
        game.handOver()
        assertNull(game.current())
        open(2)
        assertEquals(9, level)
    }

    @Test fun `a cleared save is gone, and what the closing game still saves isn't handed over`() {
        val game = open().apply { play(9); handOver() }
        toybox.copy = null
        assertTrue(game.clear())
        assertEquals(0, level)
        play(9)
        game.handOver()
        assertNull(toybox.copy)
    }

    @Test fun `every kind of value comes back as itself, from every file`() {
        prefs().edit().putInt("i", -1).putLong("l", Long.MAX_VALUE).putFloat("f", 0.1f).putBoolean("b", true)
            .putString("s", "a \"b\"\né").putStringSet("set", setOf("x", "y")).putStringSet("none", emptySet()).commit()
        prefs("scores").edit().putInt("best", 7).commit()
        val before = listOf("progress", "scores").map { prefs(it).all.toMap() }
        val text = SaveText.read(context)
        SaveText.clear(context)
        SaveText.write(context, text)
        assertEquals(before, listOf("progress", "scores").map { prefs(it).all })
    }

    @Test fun `a copy that can't be read changes nothing and doesn't stop the game`() {
        play(4)
        for (bad in listOf("", "{}", """{"format":1,"files":{"progress":{"level":["int","9"],"x":["what","1"]}}}""")) {
            toybox.copy = Copy(bad, 7)
            open()
            assertEquals(4, level)
        }
    }

    private class FakeToybox : Keep {
        var copy: Copy? = null
        var away = false
        override fun fetch() = if (away) throw IOException("away") else copy
        override fun store(copy: Copy) = if (away) throw IOException("away") else this.copy = copy
    }
}
