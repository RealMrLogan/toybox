package io.github.realmrlogan.jawbreaker.run

import io.github.realmrlogan.jawbreaker.run.Kind.HAULER
import io.github.realmrlogan.jawbreaker.run.Kind.MAGNET
import io.github.realmrlogan.jawbreaker.run.Kind.NIPPER
import io.github.realmrlogan.jawbreaker.run.Kind.RAM
import io.github.realmrlogan.jawbreaker.run.Kind.TORCH

/** The second world, about heat: molten metal to jump, ladles to wait for and torches to shake off. */
object Foundry : World {
    override val title = "Foundry"
    override val names = listOf("Hot Metal", "Ladle Row", "Leap of Fire", "Torch Song", "Rolling Mill", "Casting Floor", "White Heat", "The Smelter")

    override fun track(index: Int): Track = when (index) {
        0 -> hotMetal(); 1 -> ladleRow(); 2 -> leapOfFire(); 3 -> torchSong()
        4 -> rollingMill(); 5 -> castingFloor(); 6 -> whiteHeat(); 7 -> smelter()
        else -> error("no track $index")
    }

    private fun track(index: Int, eat: Int, toughness: Float, boss: BossKind? = null, build: Layout.() -> Unit) =
        Layout().apply(build).track(names[index], Theme.FOUNDRY, eat, toughness, boss)

    /** New: molten metal. Easier than the boss before it, so there is room to learn. */
    private fun hotMetal() = track(0, eat = 5, toughness = 1.7f) {
        flat(40f); hint("Molten metal burns. Jump over it")
        flat(10f); jump(3f, slag = 5f); flat(30f)
        wave(NIPPER, NIPPER); flat(44f); hill(16f, 2f); hill(16f, 0f)
        jump(3.6f, slag = 7f); flat(30f)
        wave(RAM); flat(40f); hint("Boost carries you further")
        jump(4f, slag = 9f); flat(34f)
        wave(HAULER, NIPPER); flat(40f); slag(6f); flat(24f); wave(NIPPER, NIPPER); flat(80f)
    }

    /** New: ladles that pour on a clock. */
    private fun ladleRow() = track(1, eat = 5, toughness = 1.85f) {
        flat(44f); hint("A tipping ladle is about to pour. Wait!")
        flat(18f); ladle(); flat(36f); wave(NIPPER, NIPPER)
        flat(30f); ladle(); flat(36f); hill(16f, 2.4f); hill(16f, 0f); wave(RAM)
        flat(36f); ladle(); flat(24f); ladle(); flat(36f); jump(3.4f, slag = 6f); flat(26f)
        wave(HAULER, HAULER); flat(40f); ladle(); flat(40f); wave(NIPPER, RAM); flat(80f)
    }

    /** New: one pit after another, taken in a rhythm. */
    private fun leapOfFire() = track(2, eat = 6, toughness = 2f) {
        flat(34f); wave(NIPPER, NIPPER); flat(40f); hint("Land level to keep your speed")
        jump(4f, slag = 8f); flat(22f); jump(4f, slag = 8f); flat(30f)
        wave(RAM); flat(30f); hill(18f, 4f); jump(3f, slag = 6f); hill(18f, 0f); flat(24f)
        wave(NIPPER, NIPPER); jump(4.6f, slag = 10f); flat(26f); jump(4.6f, slag = 10f); flat(30f)
        wave(HAULER, MAGNET); flat(40f); jump(3.6f, slag = 6f); flat(70f)
    }

    /** New: torches, which hang back and blow flame. */
    private fun torchSong() = track(3, eat = 5, toughness = 2.05f) {
        flat(40f); wave(TORCH); hint("A Torch blows flame forwards. Mine it!")
        flat(50f); hill(16f, 2.4f); hill(16f, 0f); jump(3.6f, slag = 7f); flat(30f)
        wave(TORCH, NIPPER); flat(50f); ladle(); flat(40f); hill(18f, 3.6f); hill(18f, 0f)
        wave(RAM); flat(30f); jump(4.4f, slag = 8f); flat(36f)
        wave(TORCH, NIPPER); flat(50f); bumps(3, 8f, 1.4f); flat(66f)
    }

    /** Haulers over rolling ground, with metal lying in the dips. */
    private fun rollingMill() = track(4, eat = 6, toughness = 2.1f) {
        flat(30f); wave(HAULER, HAULER); flat(20f); bumps(4, 8f, 1.4f); slag(5f); bumps(3, 9f, 1.8f); flat(26f)
        wave(NIPPER, NIPPER, NIPPER); flat(40f); hill(16f, 3f); slag(5f); hill(16f, 0f); flat(24f)
        wave(HAULER, TORCH); flat(30f); bumps(5, 7f, 1.3f); jump(4f, slag = 8f); flat(30f)
        wave(RAM, NIPPER); flat(30f); bumps(3, 9f, 2f); flat(66f)
    }

    /** Ladles in pairs, with magnets and rams pushing the timing. */
    private fun castingFloor() = track(5, eat = 6, toughness = 2.35f) {
        flat(40f); wave(MAGNET); flat(36f); ladle(); flat(18f); ladle(); flat(40f)
        wave(RAM, NIPPER); flat(30f); jump(4f, slag = 8f); flat(34f); ladle(); flat(30f)
        hill(18f, 4f); flat(16f); ladle(); flat(16f); hill(18f, 0f)
        wave(MAGNET, NIPPER); flat(40f); ladle(); flat(18f); ladle(); flat(30f)
        wave(HAULER, RAM); flat(40f); jump(4.4f, slag = 9f); flat(66f)
    }

    /** Everything hot at once, on big ground. */
    private fun whiteHeat() = track(6, eat = 9, toughness = 2.5f) {
        flat(30f); wave(NIPPER, NIPPER); hill(24f, 5f); jump(3f, slag = 8f); hill(26f, -1f); flat(24f)
        wave(RAM, TORCH); flat(30f); ladle(); flat(30f); jump(4.6f, slag = 10f); flat(30f)
        wave(HAULER, MAGNET); flat(24f); hill(24f, 5f); flat(10f); ladle(); flat(14f); hill(24f, 0f)
        wave(NIPPER, NIPPER, NIPPER); flat(30f); jump(4.6f, slag = 9f); flat(24f); slag(6f); flat(30f)
        wave(TORCH, RAM); flat(36f); ladle(); flat(20f); hill(20f, 4f); hill(20f, 0f); jump(5f, slag = 10f); flat(66f)
    }

    private fun smelter() = track(7, eat = 3, toughness = 2.05f, boss = BossKind.SMELTER) {
        flat(6f); hint("Change speed to dodge the molten metal"); flat(30f); hint("When its door opens, bite!")
        flat(30f)
        wave(NIPPER, NIPPER); wave(TORCH, NIPPER)
        repeat(22) { hill(22f, 1.6f); hill(22f, 0f); flat(34f) }
    }
}
