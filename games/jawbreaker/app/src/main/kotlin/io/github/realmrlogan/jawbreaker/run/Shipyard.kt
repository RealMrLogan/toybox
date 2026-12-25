package io.github.realmrlogan.jawbreaker.run

import io.github.realmrlogan.jawbreaker.run.Kind.BUFFER
import io.github.realmrlogan.jawbreaker.run.Kind.HAULER
import io.github.realmrlogan.jawbreaker.run.Kind.LEAPER
import io.github.realmrlogan.jawbreaker.run.Kind.MAGNET
import io.github.realmrlogan.jawbreaker.run.Kind.NIPPER
import io.github.realmrlogan.jawbreaker.run.Kind.RAM
import io.github.realmrlogan.jawbreaker.run.Kind.SAPPER
import io.github.realmrlogan.jawbreaker.run.Kind.TORCH

/** The fifth world, about going over things: springs, upper roads, and walls to smash through. */
object Shipyard : World {
    override val title = "Shipyard"
    override val names = listOf("Low Tide", "Spring Dock", "Leap Frogs", "Scrap Walls", "Anchors Away", "High Road", "Shredder Run", "The Claw")

    override fun track(index: Int): Track = when (index) {
        0 -> lowTide(); 1 -> springDock(); 2 -> leapFrogs(); 3 -> scrapWalls()
        4 -> anchorsAway(); 5 -> highRoad(); 6 -> shredderRun(); 7 -> claw()
        else -> error("no track $index")
    }

    private fun track(index: Int, eat: Int, toughness: Float, boss: BossKind? = null, build: Layout.() -> Unit) =
        Layout().apply(build).track(names[index], Theme.SHIPYARD, eat, toughness, boss)

    /** New: water, which slows everything that drives through it. The way over it is a jump. */
    private fun lowTide() = track(0, eat = 7, toughness = 4.3f) {
        flat(36f); hint("Water slows you down. Jump over it!"); ramp(11f, 2.6f); hill(4f, -0.6f); water(16f); hill(8f, 0f); flat(24f)
        wave(NIPPER, NIPPER); flat(34f); fork(5.6f) { water(26f) }; flat(10f); ramp(12f, 4.4f); hill(5f, -0.8f); water(26f); hill(8f, 0f); flat(20f)
        wave(RAM, NIPPER); flat(30f); loop(); bumps(3, 9f, 1.8f); water(18f); flat(20f); canyon(8f) { water(20f) }
        wave(BUFFER, HAULER); flat(40f); ramp(13f, 4.8f); hill(5f, -0.8f); water(30f); hill(8f, 0f); flat(20f); terraces(2, 3.4f)
        wave(NIPPER, NIPPER, MAGNET); flat(90f)
    }

    /** New: springs, and the roads that they lead up to. */
    private fun springDock() = track(1, eat = 7, toughness = 4.4f) {
        flat(40f); hint("A spring! It throws you up to the high road"); flat(14f); spring(); deck(34f, 3f, ahead = 3f); flat(50f)
        wave(NIPPER, NIPPER); flat(30f); hint("Two springs, three roads. How high can you go?"); flat(12f); tower { water(26f); flat(20f) }
        wave(HAULER, RAM); flat(34f); hill(16f, 3.4f); hill(16f, 0f); spring(); deck(30f, 3f, ahead = 3f); flat(14f); drum(); flat(4f); drum(); flat(30f); fork(5.6f, gap = 9f)
        wave(SAPPER, NIPPER); flat(30f); tower(); wave(TORCH, NIPPER); flat(90f)
    }

    /** New: leapers, which jump over the player's roof and land in front. */
    private fun leapFrogs() = track(2, eat = 7, toughness = 4.5f) {
        flat(30f); wave(LEAPER); hint("It jumps right over you. Bite when it lands!")
        flat(50f); fork(6f) { water(24f) }; wave(LEAPER, NIPPER); flat(44f); tower(); wave(LEAPER, LEAPER); flat(40f); jump(4.6f); flat(40f); drum(); flat(24f); loop()
        wave(RAM, LEAPER); flat(30f); canyon(8f); spring(); deck(34f, 3.2f, ahead = 3f); flat(46f); wave(LEAPER, HAULER, NIPPER); flat(90f)
    }

    /** New: walls of scrap. Eat through them, or hit them at full speed. */
    private fun scrapWalls() = track(3, eat = 7, toughness = 4.6f) {
        flat(40f); hint("Smash through scrap with Boost, or eat it"); flat(20f); gate(); flat(40f)
        wave(NIPPER, NIPPER); flat(30f); fork(5.6f, gap = 9f) { flat(12f); gate(); flat(16f) }; flat(14f); gate(); flat(24f); jump(4.6f); flat(30f)
        wave(BUFFER, NIPPER); flat(40f); gate(); flat(20f); drum(); flat(3f); gate(); flat(24f); tower { flat(24f); gate(); flat(24f) }
        wave(LEAPER, RAM); flat(30f); terraces(2, 3.4f); gate(); flat(20f); water(16f); flat(20f); canyon(8f)
        wave(SAPPER, HAULER); flat(40f); gate(); flat(16f); gate(); flat(16f); gate(); flat(70f)
    }

    /** New: anchors that swing through on their chains. */
    private fun anchorsAway() = track(4, eat = 7, toughness = 4.7f) {
        flat(40f); hint("Wait until the anchor has swung past"); flat(18f); anchor(); flat(40f)
        wave(NIPPER, LEAPER); flat(30f); fork(7f) { flat(13f); anchor(); flat(17f) }; flat(14f); jump(4.8f); flat(34f)
        wave(TORCH, NIPPER); flat(34f); spring(); deck(26f, 3.4f, ahead = 3f); flat(40f); anchor(); flat(30f); loop(5f)
        wave(MAGNET, RAM); flat(30f); tower(); gate(); flat(24f); anchor(); flat(30f); water(20f); flat(24f)
        wave(LEAPER, NIPPER, BUFFER); flat(30f); plunge(9f); anchor(); flat(80f)
    }

    /** Roads over roads over water: who stays up gets the most. */
    private fun highRoad() = track(5, eat = 8, toughness = 4.85f) {
        flat(24f); spring(); deck(44f, 3.2f, ahead = 3f); flat(12f); water(34f); flat(20f); wave(NIPPER, NIPPER); flat(30f)
        hint("Stay up high for more bolts"); tower { water(30f); flat(18f) }; wave(LEAPER, LEAPER); flat(34f); hill(22f, 7f); flat(8f); tower(); hill(28f, 0f); anchor(); flat(30f)
        wave(HAULER, SAPPER); flat(30f); fork(6f, gap = 9f) { water(26f) }; spring(); deck(28f, 3.2f, ahead = 3f); flat(20f); water(16f); tower { water(24f); flat(24f) }
        wave(BUFFER, RAM); flat(34f); jump(5.2f); flat(34f); canyon(9f) { water(20f) }; wave(NIPPER, NIPPER, NIPPER); flat(90f)
    }

    /** New: the shredder, which rolls after the player from start to finish. No time to let anyone pass for long. */
    private fun shredderRun() = track(6, eat = 6, toughness = 4.8f) {
        shredder = 0.6f
        flat(10f); hint("The Shredder is behind you. Keep moving!"); flat(50f); wave(HAULER); flat(30f); jump(4.4f); flat(34f)
        wave(NIPPER, HAULER); flat(34f); gate(); flat(30f); hill(20f, 6f); hill(22f, 0f); flat(20f); tower { water(20f); flat(28f) }
        wave(SAPPER, LEAPER); flat(40f); bumps(4, 9f, 1.8f); flat(20f); canyon(7f); gate(); flat(30f); jump(5f); flat(34f)
        wave(HAULER, HAULER, NIPPER); flat(40f); loop(); spring(); deck(30f, 3.2f, ahead = 3f); flat(90f)
    }

    private fun claw() = track(7, eat = 3, toughness = 4.9f, boss = BossKind.CLAW) {
        flat(6f); hint("Brake, so the claw drops in front of you"); flat(34f); hint("When it's stuck in the ground, bite!"); flat(30f)
        wave(NIPPER, LEAPER); wave(LEAPER, NIPPER, BUFFER)
        repeat(26) { hill(24f, 2.6f); hill(24f, 0f); flat(30f); hill(16f, -1.6f); flat(14f); hill(16f, 0f) }
    }
}
