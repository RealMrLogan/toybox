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
        wave(NIPPER, NIPPER); flat(40f); flatcars(44f, 6f); jump(4.4f); flat(30f)
        wave(HAULER, HAULER); flat(30f); hill(18f, 3f); flatcars(40f, 5f); hill(18f, 0f); flat(20f)
        wave(RAM, NIPPER); flat(36f); flatcars(40f, 7f); jump(5f); flat(70f)
    }

    /** New: flatcars going the other way. */
    private fun wrongWay() = track(1, eat = 6, toughness = 2.55f) {
        flat(40f); hint("These run backwards. Boost across!"); flatcars(30f, -5f); flat(34f)
        wave(NIPPER, NIPPER); flat(30f); flatcars(34f, -6f); flat(30f); jump(3.6f); flat(24f)
        wave(MAGNET); flat(20f); flatcars(40f, 6f); jump(4.4f); flat(30f); flatcars(34f, -6f); flat(20f)
        wave(RAM, NIPPER); flat(40f); bumps(3, 8f, 1.5f); wave(HAULER, HAULER); flat(30f); flatcars(36f, -5f); flat(66f)
    }

    /** New: trains that cross the track. */
    private fun levelCrossing() = track(2, eat = 6, toughness = 2.7f) {
        flat(40f); hint("Lights flashing? Stop for the train!"); flat(20f); crossing(); flat(40f)
        wave(NIPPER, NIPPER); flat(40f); crossing(); flat(36f); hill(16f, 2.6f); hill(16f, 0f)
        wave(RAM); flat(36f); crossing(); flat(30f); flatcars(36f, 5f); jump(4f); flat(34f)
        wave(HAULER, NIPPER); flat(40f); crossing(); flat(30f); crossing(); flat(26f); wave(NIPPER, RAM); flat(80f)
    }

    /** New: buffers, which shove the player on into whatever comes next. */
    private fun bufferStop() = track(3, eat = 6, toughness = 2.85f) {
        flat(40f); wave(BUFFER); hint("A Buffer shoves you. Brake to let it pass")
        flat(60f); hill(16f, 2.6f); hill(16f, 0f); jump(3.8f); flat(30f)
        wave(BUFFER, NIPPER); flat(50f); crossing(); flat(36f); flatcars(34f, -5f); flat(20f)
        wave(HAULER, MAGNET); flat(40f); bumps(3, 8f, 1.6f); crossing(); flat(36f)
        wave(BUFFER, NIPPER); flat(40f); jump(4.6f); flat(70f)
    }

    /** Flatcars both ways with crossings between them. */
    private fun marshallingYard() = track(4, eat = 7, toughness = 3f) {
        flat(30f); wave(HAULER, HAULER); flatcars(36f, 6f); flat(30f); crossing(); flat(26f); flatcars(30f, -5f); flat(20f)
        wave(BUFFER, NIPPER); flat(36f); jump(4f); flat(26f); crossing(); flat(24f); flatcars(40f, 7f); jump(4.8f); flat(34f)
        wave(RAM, NIPPER); flat(36f); hill(18f, 4f); flatcars(30f, -5f); hill(18f, 0f); flat(24f); crossing(); flat(24f)
        wave(MAGNET, HAULER); flat(40f); flatcars(40f, 6f); flat(66f)
    }

    /** Hunters in packs, over the roofs of a goods train. */
    private fun nightFreight() = track(5, eat = 8, toughness = 3.2f) {
        flat(36f); wave(MAGNET, NIPPER); flat(30f); hill(14f, 3f); flatcars(24f, 4f); jump(2.6f); flatcars(24f, 4f); hill(14f, 0f); flat(24f)
        wave(BUFFER, RAM); flat(40f); crossing(); flat(30f); jump(4.6f); flat(30f)
        wave(NIPPER, NIPPER, NIPPER); flat(30f); hill(16f, 4f); flatcars(24f, -4f); jump(2.6f); flatcars(24f, 5f); hill(18f, 0f); flat(20f)
        wave(TORCH, BUFFER); flat(40f); crossing(); flat(20f); crossing(); flat(70f)
    }

    /** Everything the depot has, at speed. */
    private fun fullSteam() = track(6, eat = 10, toughness = 3.25f) {
        flat(24f); wave(NIPPER, NIPPER); flatcars(40f, 8f); jump(5f); flat(34f)
        wave(BUFFER, MAGNET); flat(24f); crossing(); flat(24f); flatcars(30f, -6f); flat(20f); jump(4.4f); flat(24f)
        wave(HAULER, RAM); hill(24f, 6f); flatcars(30f, 7f); jump(3f); hill(26f, 0f); flat(24f)
        wave(TORCH, NIPPER, NIPPER); flat(24f); crossing(); flat(20f); crossing(); flat(24f); flatcars(40f, 8f); jump(5.4f); flat(30f)
        wave(BUFFER, RAM); bumps(4, 8f, 1.8f); flat(24f); crossing(); flat(70f)
    }

    private fun express() = track(7, eat = 3, toughness = 3.1f, boss = BossKind.EXPRESS) {
        flat(6f); hint("Catch it when it runs out of steam"); flat(34f); hint("Drive under the barrels as they hop")
        flat(30f)
        wave(NIPPER, NIPPER); wave(BUFFER, NIPPER)
        repeat(34) { hill(26f, 2f); hill(26f, 0f); flat(36f) }
    }
}
