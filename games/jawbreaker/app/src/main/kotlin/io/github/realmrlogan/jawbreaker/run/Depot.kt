package io.github.realmrlogan.jawbreaker.run

import io.github.realmrlogan.jawbreaker.run.Kind.BUFFER
import io.github.realmrlogan.jawbreaker.run.Kind.HAULER
import io.github.realmrlogan.jawbreaker.run.Kind.MAGNET
import io.github.realmrlogan.jawbreaker.run.Kind.NIPPER
import io.github.realmrlogan.jawbreaker.run.Kind.RAM
import io.github.realmrlogan.jawbreaker.run.Kind.TORCH

/** The third world, about moving ground: flatcars that carry the player, trains to wait for and buffers that shove. */
object Depot : World {
    override val title = "Rail Depot"
    override val names = listOf("All Aboard", "Wrong Way", "Level Crossing", "Buffer Stop", "Marshalling Yard", "Night Freight", "Full Steam", "The Express")

    override fun track(index: Int): Track = when (index) {
        0 -> allAboard(); 1 -> wrongWay(); 2 -> levelCrossing(); 3 -> bufferStop()
        4 -> marshallingYard(); 5 -> nightFreight(); 6 -> fullSteam(); 7 -> express()
        else -> error("no track $index")
    }

    private fun track(index: Int, eat: Int, toughness: Float, boss: BossKind? = null, build: Layout.() -> Unit) =
        Layout().apply(build).track(names[index], Theme.DEPOT, eat, toughness, boss)

    /** New: flatcars going the player's way, and the long jumps they make possible. */
    private fun allAboard() = track(0, eat = 5, toughness = 2.4f) {
        flat(40f); hint("Flatcars carry you along"); flatcars(40f, 5f); jump(3.4f); flat(34f)
        wave(NIPPER, NIPPER); flat(30f); fork(6f) { flatcars(28f, 6f) }; flat(12f); flatcars(36f, 6f); jump(4.4f); flat(30f)
        wave(HAULER, HAULER); flat(30f); hill(18f, 4f); flatcars(40f, 5f); hill(18f, 0f); flat(20f); loop(); wave(RAM, NIPPER); flat(30f); terraces(2, 3.4f); flatcars(40f, 7f); jump(5f); flat(76f)
    }

    /** New: flatcars going the other way. */
    private fun wrongWay() = track(1, eat = 6, toughness = 2.55f) {
        flat(40f); hint("These run backwards. Boost across!"); flatcars(30f, -5f); flat(34f)
        wave(NIPPER, NIPPER); flat(30f); fork(6f, gap = 9f) { flatcars(26f, -5f) }; flat(14f); jump(3.8f); flat(24f)
        wave(MAGNET); flat(20f); flatcars(40f, 6f); jump(4.4f); flat(30f); canyon(7f) { flatcars(18f, 6f) }; flat(12f); wave(RAM, NIPPER); flat(30f); plunge(8f); flatcars(30f, -6f); flat(20f)
        wave(HAULER, HAULER); flat(30f); loop(); flatcars(36f, -5f); flat(76f)
    }

    /** New: trains that cross the track. */
    private fun levelCrossing() = track(2, eat = 6, toughness = 2.7f) {
        flat(40f); hint("Lights flashing? Stop for the train!"); flat(20f); crossing(); flat(40f)
        wave(NIPPER, NIPPER); flat(30f); fork(7f) { flat(13f); crossing(); flat(18f) }; flat(20f); hill(16f, 4f); hill(16f, 0f)
        wave(RAM); flat(36f); crossing(); flat(30f); flatcars(36f, 5f); jump(4f); flat(34f); terraces(3, 2.8f); wave(HAULER, NIPPER); flat(40f); crossing(); flat(30f); crossing(); flat(26f)
        loop(); wave(NIPPER, RAM); flat(90f)
    }

    /** New: buffers, which shove the player on into whatever comes next. */
    private fun bufferStop() = track(3, eat = 6, toughness = 2.85f) {
        flat(40f); wave(BUFFER); hint("A Buffer shoves you. Brake to let it pass")
        flat(50f); canyon(7f); jump(3.8f); flat(30f); wave(BUFFER, NIPPER); flat(44f); crossing(); flat(36f); fork(6f, gap = 9f) { flatcars(30f, -5f) }; flat(16f)
        wave(HAULER, MAGNET); flat(34f); plunge(9f); bumps(3, 8f, 1.6f); crossing(); flat(36f); wave(BUFFER, NIPPER); flat(30f); loop(); flat(10f); jump(4.6f); flat(76f)
    }

    /** Flatcars both ways with crossings between them. */
    private fun marshallingYard() = track(4, eat = 7, toughness = 3f) {
        flat(30f); wave(HAULER, HAULER); flatcars(36f, 6f); flat(30f); crossing(); flat(26f); fork(6.4f) { flatcars(30f, -5f) }; flat(16f)
        wave(BUFFER, NIPPER); flat(36f); jump(4f); flat(26f); crossing(); flat(24f); flatcars(40f, 7f); jump(4.8f); flat(34f); canyon(8f) { flatcars(22f, 6f) }
        wave(RAM, NIPPER); flat(30f); hill(20f, 6f); flatcars(30f, -5f); hill(22f, 0f); flat(24f); crossing(); flat(24f); loop(5f)
        wave(MAGNET, HAULER); flat(30f); terraces(2, 3.4f); flatcars(40f, 6f); flat(76f)
    }

    /** Hunters in packs, over the roofs of a goods train. */
    private fun nightFreight() = track(5, eat = 8, toughness = 3.2f) {
        flat(36f); wave(MAGNET, NIPPER); flat(30f); hill(14f, 4f); flatcars(24f, 4f); jump(2.6f); flatcars(24f, 4f); hill(16f, 0f); flat(20f); fork(7f, gap = 9f) { flat(13f); crossing(); flat(18f) }
        wave(BUFFER, RAM); flat(40f); crossing(); flat(30f); jump(4.6f); flat(30f); loop(5f)
        wave(NIPPER, NIPPER, NIPPER); flat(30f); hill(18f, 6f); flatcars(24f, -4f); jump(2.6f); flatcars(24f, 5f); hill(22f, 0f); flat(16f); canyon(8f)
        wave(TORCH, BUFFER); flat(34f); terraces(3, 2.8f); crossing(); flat(20f); crossing(); flat(76f)
    }

    /** Everything the depot has, at speed. */
    private fun fullSteam() = track(6, eat = 10, toughness = 3.25f) {
        flat(24f); wave(NIPPER, NIPPER); flatcars(40f, 8f); jump(5f); flat(34f); canyon(9f) { flatcars(22f, 7f) }
        wave(BUFFER, MAGNET); flat(24f); crossing(); flat(24f); flatcars(30f, -6f); flat(20f); jump(4.4f); flat(24f); loop(5.4f)
        wave(HAULER, RAM); hill(26f, 9f); flatcars(30f, 7f); jump(3f); hill(30f, 0f); flat(24f); fork(6.6f) { flatcars(30f, -6f) }
        wave(TORCH, NIPPER, NIPPER); flat(24f); crossing(); flat(20f); crossing(); flat(24f); flatcars(40f, 8f); jump(5.4f); flat(30f)
        wave(BUFFER, RAM); flat(20f); plunge(9f); bumps(3, 8f, 1.8f); flat(24f); crossing(); flat(76f)
    }

    private fun express() = track(7, eat = 3, toughness = 3.1f, boss = BossKind.EXPRESS) {
        flat(6f); hint("Catch it when it runs out of steam"); flat(34f); hint("Drive under the barrels as they hop")
        flat(30f)
        wave(NIPPER, NIPPER); wave(BUFFER, NIPPER)
        repeat(34) { hill(26f, 2f); hill(26f, 0f); flat(36f) }
    }
}
