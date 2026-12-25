package io.github.realmrlogan.sandyclaws.progress

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ProgressTest {
    private class MemoryStore(var saved: Profile = Profile()) : ProfileStore {
        override fun load() = saved
        override fun save(p: Profile) { saved = p }
    }

    private val store = MemoryStore()
    private val progress = Progress(store, beaches = 2)
    private fun level(n: Int, beach: Int = 0) = LevelId(beach, n)
    private fun win(n: Int) = progress.win(level(n), spare = false, gold = false)

    @Test fun onlyTheFirstLevelIsOpenAtFirst() {
        assertTrue(progress.isOpen(level(0)))
        assertFalse(progress.isOpen(level(1)))
        assertFalse(progress.isOpen(level(0, beach = 1)))
        assertEquals(level(0), progress.current(0))
    }

    @Test fun winningOpensTheNextLevel() {
        win(0)
        assertTrue(progress.isOpen(level(1)))
        assertEquals(level(1), progress.next(level(0)))
        assertEquals(level(1), progress.current(0))
    }

    @Test fun starfishAddUpOverTries() {
        progress.win(level(0), spare = true, gold = false)
        progress.win(level(0), spare = false, gold = true)
        assertEquals(setOf(Feat.CLEAR, Feat.SPARE, Feat.GOLD), progress.feats(level(0)))
        assertEquals(3, progress.starfish)
    }

    @Test fun skippingIsOfferedAfterFiveFailures() {
        repeat(4) { progress.fail(level(0)) }
        assertFalse(progress.skip(level(0)))
        progress.fail(level(0))
        assertTrue(progress.skip(level(0)))
        assertTrue(progress.isOpen(level(1)))
        assertFalse(progress.won(level(0)))
        assertEquals(level(1), progress.current(0))
    }

    @Test fun aWinForgetsFailures() {
        repeat(5) { progress.fail(level(0)) }
        win(0)
        assertEquals(0, progress.failedTries(level(0)))
    }

    @Test fun nineWinsOpenTheNextBeach() {
        for (n in 0 until 8) win(n)
        repeat(5) { progress.fail(level(8)) }
        progress.skip(level(8))
        assertFalse(progress.isOpen(1))
        win(9)
        assertTrue(progress.isOpen(1))
        assertTrue(progress.isOpen(level(0, beach = 1)))
    }

    @Test fun nothingComesAfterTheLastLevel() {
        for (n in 0 until 12) win(n)
        assertEquals(level(0, beach = 1), progress.next(level(11)))
        for (n in 0 until 12) progress.win(level(n, beach = 1), spare = false, gold = false)
        assertNull(progress.next(level(11, beach = 1)))
        assertNull(progress.current(1))
    }

    @Test fun everyTenthStarfishUnlocksAReward() {
        for (n in 0 until 3) assertEquals(emptyList<Reward>(), progress.win(level(n), spare = true, gold = true))
        assertEquals(listOf(Reward.SLINGSHOT_1), progress.win(level(3), spare = true, gold = true))
        assertEquals("a repeat unlocks nothing", emptyList<Reward>(), progress.win(level(3), spare = true, gold = true))
    }

    @Test fun everyRewardCanBeEarnedInTwoBeaches() {
        assertEquals(Reward.entries.last().starfishNeeded, 5 * LEVELS_PER_BEACH * Feat.entries.size)
    }

    @Test fun rewardsAreWornOncePerSlotAndOnlyWhenEarned() {
        assertFalse(progress.toggle(Reward.SLINGSHOT_1))
        for (n in 0 until 10) progress.win(level(n), spare = true, gold = true)
        assertTrue(progress.toggle(Reward.SLINGSHOT_1))
        assertTrue(progress.toggle(Reward.HAT_1))
        assertTrue(progress.toggle(Reward.SLINGSHOT_2))
        assertEquals(Reward.SLINGSHOT_2, progress.worn(Reward.Slot.SLINGSHOT))
        assertEquals(Reward.HAT_1, progress.worn(Reward.Slot.HAT))
        progress.toggle(Reward.SLINGSHOT_2)
        assertNull(progress.worn(Reward.Slot.SLINGSHOT))
    }

    @Test fun everythingIsSaved() {
        progress.win(level(0), spare = true, gold = false)
        repeat(5) { progress.fail(level(1)) }
        progress.skip(level(1))
        progress.mute(true)
        assertEquals(progress.profile, store.saved)
        assertEquals(progress.profile, decodeProfile(encodeProfile(progress.profile)))
    }

    @Test fun aDamagedSaveStillOpens() {
        val p = decodeProfile(mapOf("feats_1_1" to "CLEAR,NONSENSE", "feats_x" to "CLEAR", "feats_1_99" to "CLEAR", "feats_1_2" to 7, "worn_HAT" to "SLINGSHOT_1", "muted" to "yes"))
        assertEquals(mapOf(level(0) to setOf(Feat.CLEAR)), p.feats)
        assertEquals(emptyMap<Reward.Slot, Reward>(), p.worn)
        assertFalse(p.muted)
    }
}
