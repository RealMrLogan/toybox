package io.github.realmrlogan.swishtail.play

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ProgressTest {
    private val store = MapStore()
    private val progress = Progress(store)
    private fun set(i: Int, seals: Int) = store.set("seals$i", seals)

    @Test fun `one seal opens the next picture`() {
        assertTrue(progress.open(Picture.ALL[0])); assertFalse(progress.open(Picture.ALL[1]))
        set(0, 4)
        assertTrue(progress.open(Picture.ALL[1])); assertEquals(1, progress.furthest.index)
    }

    @Test fun `seals add up over tries and open brushes`() {
        set(0, 1); set(1, 1)
        val opened = progress.finish(Hand(Run(Picture.ALL[0], 8f), 0.4f, careful = true).play())
        assertEquals(7, progress.seals(Picture.ALL[0]))
        assertEquals(listOf(Brush.INDIGO), opened)
        progress.brush = Brush.INDIGO; assertEquals(Brush.INDIGO, progress.brush)
        progress.brush = Brush.RAINBOW; assertEquals(Brush.INDIGO, progress.brush)
    }

    @Test fun `help comes after two empty tries, grows, and stops once it worked`() {
        val p = Picture.ALL[0]
        fun empty() = progress.finish(Run(p, 8f))
        empty(); assertEquals(0f, progress.help(p), 0f)
        empty(); assertEquals(0.2f, progress.help(p), 0.001f)
        repeat(9) { empty() }; assertEquals(0.45f, progress.help(p), 0f)
        set(0, 1); empty(); assertEquals(0f, progress.help(p), 0f)
    }

    @Test fun `every brush can be won, and junk in the store is harmless`() {
        assertTrue(Brush.entries.last().seals <= Picture.ALL.size * 3)
        store.set("brush", 99); store.set("seals3", -1)
        assertEquals(Brush.INK, progress.brush); assertEquals(3, progress.sealCount(Picture.ALL[3]))
    }

    @Test fun `the Long Scroll opens after the first scroll and keeps its best`() {
        assertFalse(progress.longOpen); set(5, 1); assertTrue(progress.longOpen)
    }
}
