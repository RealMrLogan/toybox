package io.github.realmrlogan.flapjack.cosmetics

import io.github.realmrlogan.flapjack.Slot

/** What the wardrobe offers for an item: drives the big action button and the tile badges. */
enum class WardrobeAction { WEARING, WEAR, BUY, LOCKED }

fun wardrobeAction(equipped: Boolean, owned: Boolean, coins: Int, price: Int) = when {
    equipped -> WardrobeAction.WEARING
    owned -> WardrobeAction.WEAR
    coins >= price -> WardrobeAction.BUY
    else -> WardrobeAction.LOCKED
}

/** Grid columns for a grid [widthDp] wide: as many [cellDp] cells (tile + its gap) as fit, at least 3. */
fun tileColumns(widthDp: Int, cellDp: Int = 120) = maxOf(3, widthDp / cellDp)

/**
 * Grid columns for a short landscape screen: the fewest that fit [rows] rows of square tiles in [heightDp],
 * but never so many that tiles shrink below [minTileDp] (then fewer rows show), and at least 3.
 */
fun compactColumns(widthDp: Int, heightDp: Int, rows: Int = 3, minTileDp: Int = 96): Int {
    val fit = (widthDp * rows + heightDp - 1) / maxOf(1, heightDp) // ceil(width / (height / rows))
    return fit.coerceIn(3, maxOf(3, widthDp / minTileDp))
}

const val TAB_GAP_DP = 8

/** Slot tabs per row in a [widthDp]-wide tab area: all in one row if each gets [minTabDp], else two rows. */
fun tabsPerRow(widthDp: Int, minTabDp: Int = 56, count: Int = Slot.entries.size) =
    if (widthDp - (count - 1) * TAB_GAP_DP >= count * minTabDp) count else (count + 1) / 2
