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
        wave(NIPPER, NIPPER); flat(30f); fork(6f) { flat(10f); slag(5f); flat(12f) }; flat(12f)
        jump(3.6f, slag = 7f); flat(30f); wave(RAM); flat(30f); terraces(2, 3.4f); hint("Boost carries you further")
        jump(4f, slag = 9f); flat(34f); wave(HAULER, NIPPER); flat(30f); loop(); flat(16f); slag(6f); flat(24f); wave(NIPPER, NIPPER); flat(90f)
    }

    /** New: ladles that pour on a clock. */
    private fun ladleRow() = track(1, eat = 5, toughness = 1.85f) {
        flat(44f); hint("A tipping ladle is about to pour. Wait!")
        flat(18f); ladle(); flat(36f); wave(NIPPER, NIPPER)
        flat(30f); hill(18f, 5f); ladle(); flat(20f); hill(20f, 0f); wave(RAM); flat(30f); fork(6f, gap = 9f) { flat(26f) }; flat(20f)
        ladle(); flat(24f); ladle(); flat(36f); jump(3.8f, slag = 6f); flat(26f); wave(HAULER, HAULER); flat(24f); canyon(8f) { slag(6f); flat(12f) }
        flat(20f); ladle(); flat(34f); wave(NIPPER, RAM); flat(90f)
    }

    /** New: one pit after another, taken in a rhythm. */
    private fun leapOfFire() = track(2, eat = 6, toughness = 2f) {
        flat(34f); wave(NIPPER, NIPPER); flat(40f); hint("Land level to keep your speed")
        jump(4f, slag = 8f); flat(22f); jump(4f, slag = 8f); flat(30f); wave(RAM); flat(24f); canyon(8f) { flat(4f); slag(8f); flat(8f) }
        hill(18f, 5f); jump(3f, slag = 6f); hill(22f, 0f); flat(24f); wave(NIPPER, NIPPER); jump(4.6f, slag = 10f); flat(26f); jump(4.6f, slag = 10f); flat(30f)
        loop(5f); flat(12f); wave(HAULER, MAGNET); flat(30f); plunge(9f); jump(4f, slag = 8f); flat(76f)
    }

    /** New: torches, which hang back and blow flame. */
    private fun torchSong() = track(3, eat = 5, toughness = 2.05f) {
        flat(40f); wave(TORCH); hint("A Torch blows flame forwards. Mine it!")
        flat(40f); fork(6f) { flat(12f); slag(5f); flat(12f) }; flat(10f); jump(3.6f, slag = 7f); flat(30f)
        wave(TORCH, NIPPER); flat(40f); ladle(); flat(34f); terraces(3, 2.8f); wave(RAM); flat(30f); jump(4.4f, slag = 8f); flat(36f)
        wave(TORCH, NIPPER); flat(40f); loop(); flat(12f); bumps(3, 8f, 1.6f); flat(72f)
    }

    /** Haulers over rolling ground, with metal lying in the dips. */
    private fun rollingMill() = track(4, eat = 6, toughness = 2.1f) {
        flat(30f); wave(HAULER, HAULER); flat(20f); bumps(4, 8f, 1.6f); slag(5f); bumps(3, 9f, 2f); flat(20f); fork(6f, gap = 9f) { bumps(2, 8f, 1.4f) }
        wave(NIPPER, NIPPER, NIPPER); flat(36f); hill(16f, 4f); slag(5f); hill(16f, 0f); flat(20f); canyon(8f) { bumps(2, 7f, 1.4f) }
        wave(HAULER, TORCH); flat(30f); bumps(4, 7f, 1.3f); jump(4f, slag = 8f); flat(30f)
        wave(RAM, NIPPER); flat(26f); plunge(8f); bumps(3, 9f, 2f); flat(76f)
    }

    /** Ladles in pairs, with magnets and rams pushing the timing. */
    private fun castingFloor() = track(5, eat = 6, toughness = 2.35f) {
        flat(40f); wave(MAGNET); flat(36f); ladle(); flat(18f); ladle(); flat(34f); fork(6.4f) { flat(10f); slag(6f); flat(14f) }
        wave(RAM, NIPPER); flat(30f); jump(4f, slag = 8f); flat(34f); loop(); flat(10f); ladle(); flat(30f)
        hill(20f, 7f); flat(16f); ladle(); flat(16f); hill(22f, 0f); wave(MAGNET, NIPPER); flat(34f); canyon(8f) { slag(7f); flat(12f) }; ladle(); flat(18f); ladle(); flat(30f)
        wave(HAULER, RAM); flat(40f); jump(4.4f, slag = 9f); flat(76f)
    }

    /** Everything hot at once, on big ground. */
    private fun whiteHeat() = track(6, eat = 9, toughness = 2.5f) {
        flat(30f); wave(NIPPER, NIPPER); hill(26f, 8f); jump(3f, slag = 8f); hill(28f, -1f); flat(24f)
        wave(RAM, TORCH); flat(30f); ladle(); flat(30f); jump(4.6f, slag = 10f); flat(30f); fork(7f, gap = 9f) { flat(8f); slag(6f); flat(8f); slag(6f); flat(6f) }
        wave(HAULER, MAGNET); flat(24f); terraces(3, 3f); ladle(); flat(20f); loop(5.4f); wave(NIPPER, NIPPER, NIPPER); flat(30f); jump(4.6f, slag = 9f); flat(24f); canyon(9f) { slag(10f); flat(10f) }
        wave(TORCH, RAM); flat(36f); ladle(); flat(20f); plunge(9f); jump(5f, slag = 10f); flat(76f)
    }

    private fun smelter() = track(7, eat = 3, toughness = 2.05f, boss = BossKind.SMELTER) {
        flat(6f); hint("Change speed to dodge the molten metal"); flat(30f); hint("When its door opens, bite!")
        flat(30f)
        wave(NIPPER, NIPPER); wave(TORCH, NIPPER, RAM)
        repeat(22) { hill(22f, 3f); hill(22f, 0f); flat(24f); hill(16f, -2f); flat(12f); hill(16f, 0f) }
    }
}
