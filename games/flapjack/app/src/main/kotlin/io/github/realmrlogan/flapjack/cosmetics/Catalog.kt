package io.github.realmrlogan.flapjack.cosmetics

import io.github.realmrlogan.flapjack.BodyPattern
import io.github.realmrlogan.flapjack.CoinShape
import io.github.realmrlogan.flapjack.Cosmetic
import io.github.realmrlogan.flapjack.Hat
import io.github.realmrlogan.flapjack.PillarPattern
import io.github.realmrlogan.flapjack.Scenery
import io.github.realmrlogan.flapjack.Slot
import io.github.realmrlogan.flapjack.EyeStyle
import io.github.realmrlogan.flapjack.WingShape
import io.github.realmrlogan.flapjack.BeakShape

/**
 * Every cosmetic, one list per slot (CatalogBodies.kt, CatalogHats.kt, ...). In each list the first item is
 * free and is the default. Every list has the same prices, item by item, rising from a few minutes' play for the
 * first to about half an hour of good flying for the last (a good player collects roughly 25 coins a minute). Ids are saved in players' profiles: never change or reuse one.
 */
object Catalog {
    val all: List<Cosmetic> = BODIES + EYES + BEAKS + WINGS + HATS + BACKGROUNDS + COINS + OBSTACLES
}

/** Catalog entry helper: colours as 0xAARRGGBB longs. */
internal fun c(
    id: String, slot: Slot, name: String, price: Int, color: Long, accent: Long, extra: Long = 0,
    hat: Hat = Hat.NONE, pattern: BodyPattern = BodyPattern.PLAIN, scenery: Scenery = Scenery.MOON,
    coinShape: CoinShape = CoinShape.ROUND, pillar: PillarPattern = PillarPattern.PLAIN,
    eye: EyeStyle = EyeStyle.CLASSIC, wing: WingShape = WingShape.CLASSIC, beak: BeakShape = BeakShape.CLASSIC,
) = Cosmetic(id, slot, name, price, color.toInt(), accent.toInt(), extra.toInt(), hat, pattern, scenery, coinShape, pillar, eye, wing, beak)
