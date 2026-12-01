package io.github.realmrlogan.toybox.library

import io.github.realmrlogan.toybox.catalog.CatalogApp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SyncPlanTest {
    private val day = 86_400_000L
    private val now = 100 * day

    private fun listing(pkg: String) =
        CatalogApp(pkg, pkg, 2, "", "", "", null, emptyList(), "https://x/$pkg.apk", "0".repeat(64), 1, "2026-01-01")

    private fun game(pkg: String, isNew: Boolean = false) = Game(pkg, pkg, listing(pkg), null, isNew, false)

    private fun shelf(updates: List<String> = emptyList(), toGet: List<Game> = emptyList(), tidy: List<Game> = emptyList()) =
        Shelf(emptyList(), emptyList(), toGet, tidy, updates.map { listing(it) })

    @Test fun `the store updates itself last`() {
        val plan = planSync(shelf(updates = listOf("store.self", "a.game", "b.game")), "store.self", emptySet(), { 0 }, now, 30 * day)
        assertEquals(listOf("a.game", "b.game", "store.self"), plan.updates.map { it.packageName })
    }

    @Test fun `announces only new games not announced before`() {
        val plan = planSync(shelf(toGet = listOf(game("seen.a"), game("new.b", isNew = true), game("told.c", isNew = true))),
            "store.self", setOf("told.c"), { 0 }, now, 30 * day)
        assertEquals(listOf("new.b"), plan.announce.map { it.packageName })
    }

    @Test fun `nudges once per period, skipping recently nudged games`() {
        val tidy = listOf(game("recent.a"), game("due.b"))
        val lastNudge = mapOf("recent.a" to now - day)
        val plan = planSync(shelf(tidy = tidy), "store.self", emptySet(), { lastNudge[it] ?: 0 }, now, 30 * day)
        assertEquals("due.b", plan.nudge?.packageName)
        assertNull(planSync(shelf(tidy = listOf(game("recent.a"))), "store.self", emptySet(), { lastNudge[it] ?: 0 }, now, 30 * day).nudge)
    }
}
