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
        wave(NIPPER, NIPPER); flat(40f); ramp(12f, 4.4f); hill(5f, -0.8f); water(26f); hill(8f, 0f); flat(20f)
        wave(RAM, NIPPER); flat(36f); bumps(3, 9f, 1.8f); water(18f); flat(20f)
        wave(BUFFER, HAULER); flat(40f); ramp(13f, 4.8f); hill(5f, -0.8f); water(30f); hill(8f, 0f); flat(20f)
        wave(NIPPER, NIPPER, MAGNET); flat(80f)
    }

    /** New: springs, and the roads that they lead up to. */
    private fun springDock() = track(1, eat = 7, toughness = 4.4f) {
        flat(40f); hint("A spring! It throws you up to the high road"); flat(14f); spring(); deck(34f, 3f, ahead = 3f); flat(50f)
        wave(NIPPER, NIPPER); flat(34f); spring(); deck(40f, 3.2f, ahead = 3f); flat(8f); water(26f); flat(24f)
        wave(HAULER, RAM); flat(34f); hill(16f, 2.4f); hill(16f, 0f); spring(); deck(30f, 3f, ahead = 3f); flat(14f); drum(); flat(4f); drum(); flat(30f)
        wave(SAPPER, NIPPER); flat(36f); spring(); deck(26f, 3.2f, ahead = 3f); flat(34f); spring(); deck(26f, 3.2f, ahead = 3f); flat(34f)
        wave(TORCH, NIPPER); flat(80f)
    }

    /** New: leapers, which jump over the player's roof and land in front. */
    private fun leapFrogs() = track(2, eat = 7, toughness = 4.5f) {
        flat(30f); wave(LEAPER); hint("It jumps right over you. Bite when it lands!")
        flat(60f); hill(16f, 3f); hill(16f, 0f); wave(LEAPER, NIPPER); flat(44f); water(20f); flat(24f)
        wave(LEAPER, LEAPER); flat(44f); jump(4.6f); flat(40f); drum(); flat(30f)
        wave(RAM, LEAPER); flat(36f); spring(); deck(34f, 3.2f, ahead = 3f); flat(46f)
        wave(LEAPER, HAULER, NIPPER); flat(80f)
    }

    /** New: walls of scrap. Eat through them, or hit them at full speed. */
    private fun scrapWalls() = track(3, eat = 7, toughness = 4.6f) {
        flat(40f); hint("Smash through scrap with Boost, or eat it"); flat(20f); gate(); flat(40f)
        wave(NIPPER, NIPPER); flat(40f); gate(); flat(24f); gate(); flat(24f); jump(4.6f); flat(30f)
        wave(BUFFER, NIPPER); flat(40f); gate(); flat(20f); drum(); flat(3f); gate(); flat(30f)
        wave(LEAPER, RAM); flat(36f); hill(18f, 4f); flat(10f); gate(); flat(10f); hill(18f, 0f); water(16f); flat(24f)
        wave(SAPPER, HAULER); flat(40f); gate(); flat(16f); gate(); flat(16f); gate(); flat(60f)
    }

    /** New: anchors that swing through on their chains. */
    private fun anchorsAway() = track(4, eat = 7, toughness = 4.7f) {
        flat(40f); hint("Wait until the anchor has swung past"); flat(18f); anchor(); flat(40f)
        wave(NIPPER, LEAPER); flat(36f); anchor(); flat(30f); jump(4.8f); flat(34f)
        wave(TORCH, NIPPER); flat(34f); spring(); deck(40f, 3.4f, ahead = 3f); flat(24f); anchor(); flat(30f)
        wave(MAGNET, RAM); flat(36f); gate(); flat(24f); anchor(); flat(30f); water(20f); flat(24f)
        wave(LEAPER, NIPPER, BUFFER); flat(36f); anchor(); flat(70f)
    }

    /** Roads over roads over water: who stays up gets the most. */
    private fun highRoad() = track(5, eat = 8, toughness = 4.85f) {
        flat(24f); spring(); deck(44f, 3.2f, ahead = 3f); flat(12f); water(34f); flat(20f); wave(NIPPER, NIPPER); flat(30f)
        hint("Stay up high for more bolts"); ramp(12f, 4.6f); hill(5f, 0f); flat(16f); flat(20f)
        wave(LEAPER, LEAPER); flat(34f); hill(20f, 5f); flat(8f); spring(); deck(30f, 3.2f, ahead = 3f); flat(24f); hill(24f, 0f); anchor(); flat(30f)
        wave(HAULER, SAPPER); flat(34f); spring(); deck(28f, 3.2f, ahead = 3f); flat(20f); water(16f); spring(); deck(28f, 3.2f, ahead = 3f); flat(12f); water(24f); flat(24f)
        wave(BUFFER, RAM); flat(34f); jump(5.2f); flat(34f); wave(NIPPER, NIPPER, NIPPER); flat(80f)
    }

    /** New: the shredder, which rolls after the player from start to finish. No time to let anyone pass for long. */
    private fun shredderRun() = track(6, eat = 6, toughness = 4.8f) {
        shredder = 0.62f
        flat(10f); hint("The Shredder is behind you. Keep moving!"); flat(50f); wave(HAULER); flat(30f); jump(4.4f); flat(34f)
        wave(NIPPER, HAULER); flat(34f); gate(); flat(30f); hill(18f, 4f); hill(18f, 0f); flat(20f); spring(); deck(34f, 3.2f, ahead = 3f); flat(12f); water(20f); flat(24f)
        wave(SAPPER, LEAPER); flat(40f); bumps(4, 9f, 1.8f); flat(24f); gate(); flat(30f); jump(5f); flat(34f)
        wave(HAULER, HAULER, NIPPER); flat(40f); spring(); deck(30f, 3.2f, ahead = 3f); flat(80f)
    }

    private fun claw() = track(7, eat = 3, toughness = 4.9f, boss = BossKind.CLAW) {
        flat(6f); hint("Brake, so the claw drops in front of you"); flat(34f); hint("When it's stuck in the ground, bite!"); flat(30f)
        wave(NIPPER, LEAPER); wave(LEAPER, NIPPER)
        repeat(26) { hill(24f, 1.4f); hill(24f, 0f); flat(38f) }
    }
}
