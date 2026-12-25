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

    /** New: gas, brake and biting. One chaser at a time on nearly flat ground. */
    private fun firstBite() = Track.of(
        listOf(
            flat(60f), hill(16f, 1f), hill(16f, 0f), flat(40f), hill(18f, 1.6f), hill(18f, 0.2f), flat(50f, 0.2f),
            hill(20f, 2.4f), hill(24f, 0f), flat(50f), hill(16f, 1.4f), hill(16f, 0f), flat(50f),
        ),
        listOf(Wave(50f, NIPPER), Wave(135f, NIPPER), Wave(215f, NIPPER), Wave(290f, NIPPER, NIPPER)),
        names[0],
        listOf(
            Hint(4f, "Hold Gas to drive"),
            Hint(48f, "Behind you! Brake to let it pass"),
            Hint(74f, "Now drive into it to bite"),
            Hint(215f, "Boost makes bites stronger"),
        ),
        eatTarget = 4, toughness = 0.6f,
    )

    /** New: hills, two chasers at once, and haulers to catch. */
    private fun heaps() = Track.of(
        listOf(
            flat(30f), hill(14f, 2f), hill(14f, 0.4f), hill(16f, 3f), hill(12f, 1.8f), hill(12f, 3.2f), hill(20f, 0f), flat(30f),
            hill(18f, 4f), flat(10f, 4f), hill(18f, 0.8f), hill(14f, 2.6f), hill(16f, 0f), flat(24f),
            hill(16f, 3.2f), hill(10f, 2.2f), hill(14f, 4.6f), hill(24f, 0f), flat(60f),
        ),
        listOf(Wave(30f, HAULER), Wave(105f, NIPPER, NIPPER), Wave(190f, HAULER, NIPPER), Wave(275f, NIPPER, NIPPER)),
        names[1],
        listOf(Hint(28f, "Haulers are slow and full of bolts")),
        eatTarget = 5, toughness = 0.8f,
    )

    /** New: ramps, tipping in the air, and flips. */
    private fun jumpStart() = Track.of(
        listOf(
            flat(40f), ramp(10f, 2.4f), hill(4f, 0f), flat(36f), ramp(12f, 4.2f), hill(4f, 0f), flat(34f),
            hill(16f, 2.4f), hill(14f, 0.4f), ramp(12f, 5.2f), hill(5f, 0.4f), flat(36f, 0.4f),
            hill(20f, 5f), ramp(9f, 7f), hill(16f, 0f), flat(40f), ramp(12f, 4.6f), hill(4f, 0f), flat(56f),
        ),
        listOf(Wave(70f, NIPPER), Wave(150f, NIPPER, NIPPER), Wave(225f, HAULER), Wave(290f, NIPPER, NIPPER)),
        names[2],
        listOf(
            Hint(34f, "In the air, Gas tips back and Brake tips forward"),
            Hint(88f, "A full flip refills your boost"),
        ),
        eatTarget = 5, toughness = 0.9f,
    )

    /** New: rams, and the mines that deal with them. */
    private fun ramRaid() = Track.of(
        listOf(
            flat(50f), hill(16f, 2f), hill(16f, 0f), flat(30f), ramp(10f, 2.8f), hill(4f, 0.4f), flat(40f, 0.4f),
            hill(18f, 3.6f), hill(12f, 2.2f), hill(18f, 0f), flat(40f), ramp(12f, 4.4f), hill(4f, 0f), flat(34f),
            hill(14f, 2f), hill(14f, 0f), flat(60f),
        ),
        listOf(Wave(40f, RAM), Wave(135f, RAM), Wave(210f, NIPPER, NIPPER), Wave(285f, RAM, NIPPER)),
        names[3],
        listOf(Hint(42f, "A Ram! Drop a mine behind you")),
        eatTarget = 4, toughness = 1.1f,
    )

    /** New: ground that never settles, with loads to catch on it. */
    private fun washboard() = Track.of(
        listOf(flat(30f)) + bumps(6, 7f, 1.1f) + flat(24f) + bumps(5, 9f, 1.9f) + listOf(flat(26f), ramp(11f, 3.6f), hill(4f, 0f), flat(26f)) +
            bumps(7, 7f, 1.4f) + listOf(flat(20f), hill(18f, 4.4f), hill(18f, 0f), flat(56f)),
        listOf(Wave(24f, HAULER), Wave(100f, NIPPER, NIPPER), Wave(180f, HAULER, HAULER), Wave(255f, RAM, NIPPER), Wave(345f, NIPPER, NIPPER)),
        names[4],
        listOf(Hint(28f, "Ease off on the bumps to stay level")),
        eatTarget = 6, toughness = 1.25f,
    )

    /** New: magnets, which drag the player back towards everything else. */
    private fun magnetAlley() = Track.of(
        listOf(
            flat(50f), hill(18f, 2.6f), hill(18f, 0f), flat(34f), hill(14f, 1.8f), hill(14f, 0f), ramp(12f, 4.4f), hill(4f, 0f), flat(40f),
            hill(20f, 5f), flat(12f, 5f), hill(20f, 0.6f), flat(30f, 0.6f), ramp(11f, 3.8f), hill(4f, 0f), flat(30f),
        ) + bumps(4, 8f, 1.5f) + flat(56f),
        listOf(Wave(40f, MAGNET), Wave(125f, MAGNET, NIPPER), Wave(210f, RAM), Wave(285f, MAGNET, NIPPER), Wave(370f, HAULER, MAGNET)),
        names[5],
        listOf(Hint(42f, "A magnet pulls you back. Mine it, or bite it")),
        eatTarget = 6, toughness = 1.6f,
    )

    /** Everything so far, on the biggest hills and jumps. */
    private fun bigDrop() = Track.of(
        listOf(
            flat(30f), hill(26f, 6f), flat(10f, 6f), hill(26f, -2f), flat(26f, -2f), ramp(13f, 3.4f), hill(6f, -2f), flat(34f, -2f),
            hill(30f, 7f), ramp(8f, 9f), hill(24f, -1f), flat(36f, -1f), hill(16f, 2f), hill(16f, -1f), ramp(13f, 5f), hill(5f, -1f), flat(36f, -1f),
            hill(26f, 6f), flat(8f, 6f), hill(30f, 0f), ramp(12f, 5.4f), hill(5f, 0f), flat(60f),
        ),
        listOf(
            Wave(30f, NIPPER, NIPPER), Wave(115f, RAM, NIPPER), Wave(200f, HAULER, MAGNET),
            Wave(300f, RAM, NIPPER), Wave(370f, MAGNET, NIPPER, NIPPER), Wave(430f, HAULER, RAM),
        ),
        names[6],
        eatTarget = 9, toughness = 1.9f,
    )

    /** The boss. Its helpers arrive each time it loses a piston. */
    private fun crusher() = Track.of(
        listOf(flat(60f)) + List(20) { listOf(hill(24f, 1.6f), hill(24f, 0f), flat(30f)) }.flatten(),
        listOf(Wave(0f, NIPPER, NIPPER), Wave(0f, NIPPER, RAM)),
        names[7],
        listOf(Hint(6f, "Stay back when the press goes up"), Hint(30f, "When it sticks, bite the glowing pistons")),
        eatTarget = 3, toughness = 2f,
        boss = BossKind.CRUSHER,
    )

    private fun bumps(count: Int, length: Float, height: Float) =
        List(count) { listOf(hill(length, height), hill(length, 0f)) }.flatten()
}
