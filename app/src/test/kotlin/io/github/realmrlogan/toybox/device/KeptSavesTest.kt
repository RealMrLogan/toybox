package io.github.realmrlogan.toybox.device

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class KeptSavesTest {
    @get:Rule val tmp = TemporaryFolder()
    private val kept by lazy { KeptSaves(File(tmp.root, "saves")) }

    @Test fun `gives back exactly what was kept, one copy for each game`() {
        assertNull(kept.read("a.game"))
        kept.write("a.game", KeptSaves.Copy("old", 1))
        kept.write("a.game", KeptSaves.Copy("line\nline é 🥞\n", 1_700_000_000_000))
        kept.write("b.game", KeptSaves.Copy("other", 2))
        assertEquals("line\nline é 🥞\n", kept.read("a.game")!!.save)
        assertEquals(1_700_000_000_000, kept.read("a.game")!!.installedAt)
        kept.delete("a.game")
        assertFalse(kept.has("a.game"))
        assertTrue(kept.has("b.game"))
    }

    @Test fun `a damaged copy counts as none`() {
        File(tmp.root, "saves").mkdirs()
        File(tmp.root, "saves/a.game").writeText("")
        assertNull(kept.read("a.game"))
    }
}
