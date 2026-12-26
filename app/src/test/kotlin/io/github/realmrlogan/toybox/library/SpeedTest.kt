package io.github.realmrlogan.toybox.library

import io.github.realmrlogan.toybox.device.PlayReports
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class SpeedTest {
    @get:Rule val tmp = TemporaryFolder()

    private fun report(frames: Int, worst: Int = 60, longest: Int = 16, version: String = "1.3", turns: Int = 6000) =
        "version=$version\ndevice=Amazon KFTUWI\nandroid=11\nhz=60\nframes=$frames\nturns=$turns\nslow=0\nworstSecond=$worst\nlongestMs=$longest\nnew=thing"
    private fun speed(vararg reports: String) = Speed(reports.map { PlayReport.from(it)!! })

    @Test fun `says in words how smooth it was`() {
        assertEquals(Verdict.SMOOTH, speed(report(5900, 50, 66)).verdict)
        assertEquals(Verdict.HICCUPS, speed(report(5900, 50, 133)).verdict)
        assertEquals(Verdict.HICCUPS, speed(report(5300, 40, 66)).verdict)
        assertEquals(Verdict.STUTTERS, speed(report(5990, 20, 66)).verdict)
        assertEquals(Verdict.STUTTERS, speed(report(3000, 30, 33)).verdict)
    }

    @Test fun `adds up plays, but only of the newest version`() {
        val s = speed(report(100, 5, 900, version = "1.2"), report(6000), report(5400, 45, 50))
        assertEquals(57, s.fps); assertEquals(45, s.worstSecond); assertEquals(50, s.longestMs)
        assertEquals("57 of 60 pictures a second, 45 in the slowest second. Longest pause: 0.05 s.", s.details)
    }

    @Test fun `what isn't a report is left out`() {
        for (bad in listOf("", "hello", "hz=60\nturns=0\nframes=0", report(7000), report(10).replace("hz=60", "hz=0"))) assertNull(PlayReport.from(bad))
        val kept = PlayReports(tmp.root)
        kept.add("a.game", "hello"); assertTrue(kept.all().isEmpty())
    }

    @Test fun `keeps the last five plays of each game`() {
        val kept = PlayReports(tmp.root)
        kept.add("a.game", report(1000, 10))
        repeat(5) { kept.add("a.game", report(6000)) }
        kept.add("b.game", report(3000, 20))
        val all = PlayReports(tmp.root).all()
        assertEquals(setOf("a.game", "b.game"), all.keys)
        assertEquals(60, all.getValue("a.game").worstSecond)
        val board = scoreboard(byNeed(all.toList()))
        assertTrue(board, board.startsWith("How smoothly the Toybox games run\nAmazon KFTUWI, Android 11, 60 Hz\n\nb.game 1.3: Stutters\n30 of 60"))
    }
}
