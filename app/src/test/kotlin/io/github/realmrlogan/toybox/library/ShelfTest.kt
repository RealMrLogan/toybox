package io.github.realmrlogan.toybox.library

import io.github.realmrlogan.toybox.catalog.CatalogApp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ShelfTest {
    private val day = 86_400_000L
    private val now = 100 * day
    private val self = "io.toybox"

    private fun listing(pkg: String, version: Long = 1, added: String = "2026-01-01", name: String = pkg) =
        CatalogApp(pkg, name, version, "", "", "", null, emptyList(), "https://x/$pkg.apk", "0".repeat(64), 1, added)

    private fun device(pkg: String, version: Long = 1, archived: Boolean = false, lastUsed: Long = now) =
        InstalledApp(pkg, "label $pkg", version, archived, lastUsed)

    private fun arrange(catalog: List<CatalogApp>, installed: List<InstalledApp>, seen: Set<String> = emptySet(),
                        kept: Set<String> = emptySet()) =
        arrangeShelf(catalog, installed, seen, kept, now, tidyAfterMillis = 30 * day, selfPackage = self)

    @Test fun `splits device games into playable and put away, most recent first`() {
        val shelf = arrange(
            listOf(listing("a.a"), listing("b.b"), listing("c.c")),
            listOf(device("a.a", lastUsed = now - 5 * day), device("b.b", lastUsed = now - day), device("c.c", archived = true)),
        )
        assertEquals(listOf("b.b", "a.a"), shelf.myGames.map { it.packageName })
        assertEquals(listOf("c.c"), shelf.putAway.map { it.packageName })
        assertTrue(shelf.toGet.isEmpty())
    }

    @Test fun `games to get are newest first and new until seen`() {
        val shelf = arrange(
            listOf(listing("old.a", added = "2026-01-01"), listing("new.b", added = "2026-03-01"), listing("mid.c", added = "2026-02-01")),
            emptyList(), seen = setOf("mid.c"),
        )
        assertEquals(listOf("new.b", "mid.c", "old.a"), shelf.toGet.map { it.packageName })
        assertEquals(2, shelf.newCount)
    }

    @Test fun `updates include the store itself but the store never shows as a game`() {
        val shelf = arrange(
            listOf(listing(self, version = 2), listing("g.g", version = 3)),
            listOf(device(self, version = 1), device("g.g", version = 2)),
        )
        assertEquals(listOf(self, "g.g"), shelf.updates.map { it.packageName })
        assertEquals(listOf("g.g"), shelf.myGames.map { it.packageName })
        assertTrue(shelf.myGames.single().hasUpdate)
        assertTrue(shelf.toGet.none { it.packageName == self })
    }

    @Test fun `archived games are not offered updates`() {
        val shelf = arrange(listOf(listing("g.g", version = 2)), listOf(device("g.g", archived = true)))
        assertTrue(shelf.updates.isEmpty())
    }

    @Test fun `tidy offers stale games oldest first and games that left the catalog`() {
        val shelf = arrange(
            listOf(listing("fresh.a"), listing("stale.b"), listing("staler.c")),
            listOf(
                device("fresh.a", lastUsed = now - 2 * day),
                device("stale.b", lastUsed = now - 40 * day),
                device("staler.c", lastUsed = now - 60 * day),
                device("gone.d", lastUsed = now),
            ),
        )
        assertEquals(listOf("staler.c", "stale.b", "gone.d"), shelf.tidy.map { it.packageName })
        assertEquals("label gone.d", shelf.myGames.first { it.packageName == "gone.d" }.name)
    }

    @Test fun `games the user chose to keep are not offered for tidying`() {
        val shelf = arrange(listOf(listing("stale.b")), listOf(device("stale.b", lastUsed = now - 40 * day)), kept = setOf("stale.b"))
        assertTrue(shelf.tidy.isEmpty())
    }
}
