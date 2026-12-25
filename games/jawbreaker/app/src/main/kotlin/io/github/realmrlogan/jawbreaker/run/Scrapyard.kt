package io.github.realmrlogan.jawbreaker.run

import io.github.realmrlogan.jawbreaker.run.Kind.HAULER
import io.github.realmrlogan.jawbreaker.run.Kind.MAGNET
import io.github.realmrlogan.jawbreaker.run.Kind.NIPPER
import io.github.realmrlogan.jawbreaker.run.Kind.RAM

/**
 * The first world. Every track brings one new idea and then mixes it with what came before,
 * so its place in the list matters as much as its shape.
 */
object Scrapyard : World {
    override val title = "Scrapyard"
    override val names = listOf("First Bite", "Heaps", "Jump Start", "Ram Raid", "Washboard", "Magnet Alley", "Big Drop", "The Crusher")

    override fun track(index: Int): Track = when (index) {
        0 -> firstBite(); 1 -> heaps(); 2 -> jumpStart(); 3 -> ramRaid()
        4 -> washboard(); 5 -> magnetAlley(); 6 -> bigDrop(); 7 -> crusher()
        else -> error("no track $index")
    }

    private fun track(index: Int, eat: Int, toughness: Float, boss: BossKind? = null, build: Layout.() -> Unit) =
        Layout().apply(build).track(names[index], Theme.SCRAPYARD, eat, toughness, boss)

    /** New: gas, brake and biting. One chaser at a time, and a first bridge to see that there is more than one way. */
    private fun firstBite() = track(0, eat = 4, toughness = 0.4f) {
        flat(4f); hint("Hold Gas to drive"); flat(44f); hint("Behind you! Brake to let it pass"); flat(2f); wave(NIPPER)
        flat(24f); hint("Now drive into it to bite"); hill(16f, 1.4f); hill(16f, 0f); flat(26f); wave(NIPPER); flat(30f)
        hint("Fast goes over. Slow goes under"); flat(6f); fork(5f); flat(16f); wave(NIPPER); hint("Boost makes bites stronger"); flat(40f)
        hill(20f, 3f); flat(8f); hill(22f, 0f); wave(NIPPER, NIPPER); flat(90f)
    }

    /** New: hills, two chasers at once, and haulers to catch. */
    private fun heaps() = track(1, eat = 5, toughness = 0.52f) {
        flat(28f); hint("Haulers are slow and full of bolts"); wave(HAULER); hill(14f, 2f); hint("Green cans mend your armour"); hill(14f, 0.4f); hill(16f, 3.4f); hill(12f, 1.8f); hill(12f, 3.6f); hill(20f, 0f); flat(12f)
        wave(NIPPER, NIPPER); flat(30f); terraces(2, 3f); flat(12f); wave(HAULER, NIPPER); flat(34f); fork(5.6f) { flat(8f); hill(9f, -4.4f); hill(9f, -5.6f); flat(8f) }
        flat(16f); hill(16f, 3.2f); hill(10f, 2.2f); hill(14f, 5f); hill(24f, 0f); wave(NIPPER, NIPPER); flat(90f)
    }

    /** New: ramps, tipping in the air, flips, and a loop. */
    private fun jumpStart() = track(2, eat = 5, toughness = 0.6f) {
        flat(34f); hint("In the air, Gas tips back and Brake tips forward"); flat(6f); ramp(10f, 2.4f); hill(4f, 0f); flat(26f); wave(NIPPER); flat(14f)
        hint("A full flip refills your boost"); jump(4.2f); flat(36f); hint("Go fast and hold Gas to go round!"); flat(24f); loop(); flat(20f); wave(NIPPER, NIPPER); flat(34f)
        hill(20f, 5f); ramp(9f, 7.4f); hill(16f, 0f); flat(24f); wave(HAULER); flat(24f); jump(5.2f); hint("Eat three machines to go on a rampage!"); flat(40f); plunge(8f); wave(NIPPER, NIPPER); flat(26f); jump(4.6f); flat(60f)
    }

    /** New: rams, and the mines that deal with them. */
    private fun ramRaid() = track(3, eat = 4, toughness = 0.75f) {
        flat(40f); hint("A Ram! Drop a mine behind you"); wave(RAM); flat(20f); hill(16f, 2f); hill(16f, 0f); flat(20f); fork(6f); flat(14f)
        wave(RAM); flat(36f); hill(18f, 4f); hill(12f, 2.2f); hill(18f, 0f); flat(20f); jump(4.4f); flat(34f)
        wave(NIPPER, NIPPER); flat(30f); loop(); flat(20f); terraces(3, 2.6f); wave(RAM, NIPPER); flat(90f)
    }

    /** New: planks that give way, and ground that never settles. */
    private fun washboard() = track(4, eat = 6, toughness = 0.9f) {
        flat(24f); wave(HAULER); hint("Ease off on the bumps to stay level"); bumps(5, 7f, 1.1f); flat(18f); hint("Loose planks! Keep moving"); flat(18f); canyon(6f); flat(12f)
        wave(NIPPER, NIPPER); flat(20f); bumps(5, 9f, 1.9f); flat(26f); wave(HAULER, HAULER); jump(3.6f); flat(24f); bumps(4, 7f, 1.4f)
        wave(RAM, NIPPER); flat(30f); canyon(8f) { flat(8f); hill(8f, -6.6f); hill(8f, -8f); flat(8f) }; flat(16f); hill(18f, 4.4f); hill(18f, 0f); wave(NIPPER, NIPPER); flat(90f)
    }

    /** New: magnets, which drag the player back towards everything else. */
    private fun magnetAlley() = track(5, eat = 6, toughness = 1.15f) {
        flat(40f); hint("A magnet pulls you back. Mine it, or bite it"); wave(MAGNET); flat(20f); hill(18f, 2.6f); hill(18f, 0f); flat(20f); fork(6f, gap = 9f); flat(14f)
        wave(MAGNET, NIPPER); flat(36f); jump(4.4f); flat(40f); loop(); flat(14f); wave(RAM); flat(30f)
        plunge(8f); fork(5.6f) { bumps(2, 7f, 1.4f) }; flat(12f); wave(MAGNET, NIPPER); flat(36f); jump(3.8f); flat(24f); canyon(7f); wave(HAULER, MAGNET); flat(90f)
    }

    /** Everything so far, on the biggest hills and jumps. */
    private fun bigDrop() = track(6, eat = 9, toughness = 1.4f) {
        flat(26f); wave(NIPPER, NIPPER); hill(28f, 9f); flat(10f); hill(24f, -2f); flat(22f); jump(5.4f); flat(30f)
        wave(RAM, NIPPER); flat(20f); hill(30f, 8f); canyon(9f); hill(20f, -2f); flat(16f); loop(5.4f); wave(HAULER, MAGNET); flat(30f)
        terraces(3, 3.2f); ramp(12f, 3f); hill(5f, -2f); flat(30f); wave(RAM, NIPPER); flat(26f); fork(6.4f, gap = 9f) { flat(8f); hill(9f, -6.8f); hill(9f, -8.4f) }; flat(14f)
        wave(MAGNET, NIPPER, NIPPER); flat(30f); hill(26f, 6f); ramp(9f, 9f); hill(26f, -2f); flat(26f); wave(HAULER, RAM); flat(96f)
    }

    /** The boss. Its helpers arrive each time it loses a piston. */
    private fun crusher() = track(7, eat = 3, toughness = 1.45f, boss = BossKind.CRUSHER) {
        flat(6f); hint("Stay back when the press goes up"); flat(24f); hint("When it sticks, bite the glowing pistons"); flat(30f)
        wave(NIPPER, NIPPER); wave(NIPPER, NIPPER, RAM)
        repeat(20) { hill(24f, 3f); hill(24f, 0f); flat(24f); hill(16f, -2f); flat(10f); hill(18f, 0f) }
    }
}
