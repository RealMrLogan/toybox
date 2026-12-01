package io.github.realmrlogan.toybox.library

import io.github.realmrlogan.toybox.catalog.CatalogApp

/** What one background sync should do, decided without touching the device. */
data class SyncPlan(
    /** Updates to install in order; the store comes last because updating it ends the sync. */
    val updates: List<CatalogApp>,
    /** New games not yet announced in a notification. */
    val announce: List<Game>,
    /** At most one game to suggest putting away, skipping any suggested within [nudgeEveryMillis]. */
    val nudge: Game?,
)

fun planSync(
    shelf: Shelf,
    selfPackage: String,
    announced: Set<String>,
    lastNudge: (String) -> Long,
    now: Long,
    nudgeEveryMillis: Long,
) = SyncPlan(
    updates = shelf.updates.sortedBy { it.packageName == selfPackage },
    announce = shelf.toGet.filter { it.isNew && it.packageName !in announced },
    nudge = shelf.tidy.firstOrNull { now - lastNudge(it.packageName) > nudgeEveryMillis },
)
