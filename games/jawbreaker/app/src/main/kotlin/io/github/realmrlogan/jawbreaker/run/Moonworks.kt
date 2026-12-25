package io.github.realmrlogan.jawbreaker.run

import io.github.realmrlogan.jawbreaker.run.Kind.BUFFER
import io.github.realmrlogan.jawbreaker.run.Kind.DRONE
import io.github.realmrlogan.jawbreaker.run.Kind.HAULER
import io.github.realmrlogan.jawbreaker.run.Kind.LEAPER
import io.github.realmrlogan.jawbreaker.run.Kind.MAGNET
import io.github.realmrlogan.jawbreaker.run.Kind.NIPPER
import io.github.realmrlogan.jawbreaker.run.Kind.RAM
import io.github.realmrlogan.jawbreaker.run.Kind.SAPPER
import io.github.realmrlogan.jawbreaker.run.Kind.TORCH

/** The sixth world: a mine on the moon, where everything falls slowly and jumps go on for ever. */
object Moonworks : World {
    override val title = "Moonworks"
    override val names = listOf("Small Step", "Countdown", "Drone Zone", "Meteor Shower", "Moon Hop", "Dark Side", "Last Orbit", "The Overlord")

    override fun track(index: Int): Track = when (index) {
        0 -> smallStep(); 1 -> countdown(); 2 -> droneZone(); 3 -> meteorShower()
        4 -> moonHop(); 5 -> darkSide(); 6 -> lastOrbit(); 7 -> overlord()
        else -> error("no track $index")
    }

    private fun track(index: Int, eat: Int, toughness: Float, boss: BossKind? = null, build: Layout.() -> Unit) =
        Layout().apply(build).track(names[index], Theme.MOON, eat, toughness, boss)

    /** New: less gravity, so there is time for two flips. */
    private fun smallStep() = track(0, eat = 7, toughness = 5f) {
        flat(40f); hint("You're lighter here. Try a double flip!"); jump(4.4f); flat(50f)
        wave(NIPPER, NIPPER); flat(40f); hill(22f, 6f); hill(26f, 0f); flat(24f); jump(4.8f); flat(44f)
        wave(LEAPER, RAM); flat(40f); bumps(3, 12f, 2.4f); flat(24f); wave(HAULER, NIPPER); flat(40f)
        ramp(14f, 5.6f); hill(6f, 0f); flat(60f); wave(MAGNET, NIPPER, NIPPER); flat(80f)
    }

    /** New: rockets, which take off from under the road. */
    private fun countdown() = track(1, eat = 7, toughness = 5.1f) {
        flat(40f); hint("Lift-off! Wait, or race past before it blows"); flat(18f); rocket(); flat(46f)
        wave(NIPPER, LEAPER); flat(40f); rocket(); flat(36f); jump(4.6f); flat(50f)
        wave(BUFFER, NIPPER); flat(40f); hill(20f, 5f); rocket(); flat(24f); hill(24f, 0f); flat(20f)
        wave(SAPPER, TORCH); flat(40f); rocket(); flat(34f); rocket(); flat(34f); wave(RAM, RAM); flat(80f)
    }

    /** New: drones, out of reach until they swoop. */
    private fun droneZone() = track(2, eat = 7, toughness = 5.2f) {
        flat(30f); wave(DRONE); hint("Drones swoop down in front. Bite them then!")
        flat(70f); jump(4.4f); flat(44f); wave(DRONE, NIPPER); flat(50f); spring(); deck(34f, 4f, ahead = 5f); flat(50f)
        wave(LEAPER, HAULER); flat(40f); rocket(); flat(40f); wave(DRONE, DRONE); flat(50f); hill(20f, 5f); hill(24f, 0f); flat(20f)
        wave(DRONE, RAM); flat(90f)
    }

    /** New: rocks from the sky, which hit hunters just as hard. */
    private fun meteorShower() = track(3, eat = 7, toughness = 5.3f) {
        meteors = true
        flat(34f); hint("Watch the ground: red marks where rocks fall"); flat(30f); wave(NIPPER, NIPPER); flat(44f); jump(4.6f); flat(50f)
        wave(LEAPER, NIPPER); flat(40f); gate(); flat(30f); hill(22f, 5f); hill(26f, 0f); flat(24f)
        wave(HAULER, SAPPER); flat(40f); spring(); deck(36f, 4f, ahead = 5f); flat(60f); wave(BUFFER, DRONE); flat(40f); jump(5f); flat(60f)
        wave(RAM, NIPPER); flat(80f)
    }

    /** Springs from one high road to the next. */
    private fun moonHop() = track(4, eat = 7, toughness = 5.4f) {
        flat(24f); spring(); deck(26f, 4.4f, ahead = 5f); flat(40f); spring(); deck(26f, 4.4f, ahead = 5f); flat(24f); drum(); flat(20f)
        wave(LEAPER, LEAPER); flat(40f); rocket(); flat(30f); hint("Hop from road to road"); spring(); deck(24f, 4.4f, ahead = 5f); flat(36f)
        spring(); deck(24f, 4.4f, ahead = 5f); flat(36f); spring(); deck(24f, 4.4f, ahead = 5f); flat(40f)
        wave(DRONE, NIPPER, NIPPER); flat(50f); jump(5.2f); flat(60f); wave(TORCH, HAULER); flat(40f); gate(); flat(30f); spring(); deck(30f, 4.4f, ahead = 5f); flat(40f)
        wave(LEAPER, BUFFER); flat(80f)
    }

    /** The shredder again, with the lights off and oil on the road. */
    private fun darkSide() = track(5, eat = 6, toughness = 5.4f) {
        shredder = 0.64f
        flat(44f); hint("It followed you here! Go, go, go!"); flat(20f); wave(HAULER, NIPPER); flat(34f); oil(22f); flat(24f); jump(4.6f); flat(54f)
        wave(DRONE, HAULER); flat(40f); gate(); flat(30f); hill(22f, 5f); hill(26f, 0f); flat(24f); spring(); deck(34f, 4.2f, ahead = 5f); flat(50f)
        wave(SAPPER, NIPPER); flat(34f); oil(26f); flat(20f); gate(); flat(34f); jump(5f); flat(54f)
        wave(HAULER, LEAPER); flat(40f); spring(); deck(30f, 4.2f, ahead = 5f); flat(80f)
    }

    /** Something from every world, on the way to the end. */
    private fun lastOrbit() = track(6, eat = 10, toughness = 5.6f) {
        flat(30f); wave(NIPPER, NIPPER, LEAPER); flat(34f); jump(4.8f, slag = 12f); flat(40f); drum(); flat(4f); drum(); flat(24f)
        wave(BUFFER, TORCH); flat(34f); ladle(); flat(30f); spring(); deck(36f, 4.2f, ahead = 5f); flat(12f); water(24f); flat(24f)
        wave(DRONE, SAPPER); flat(36f); rocket(); flat(30f); flatcars(34f, 6f); flat(20f); gate(); flat(30f)
        wave(RAM, RAM); flat(34f); hill(22f, 5f); vent(); flat(20f); hill(26f, 0f); anchor(); flat(34f)
        wave(LEAPER, DRONE); flat(40f); oil(20f); flat(16f); crossing(); flat(34f); wave(HAULER, MAGNET, NIPPER); flat(40f); jump(5.4f, slag = 14f); flat(80f)
    }

    private fun overlord() = track(7, eat = 3, toughness = 5.8f, boss = BossKind.OVERLORD) {
        flat(6f); hint("It flies! Use the springs to reach it"); flat(34f); hint("Jump, and bite it from below"); flat(20f)
        wave(NIPPER, DRONE); wave(LEAPER, NIPPER)
        repeat(34) { spring(); flat(30f); jump(3f); flat(20f); hill(14f, 2.4f); hill(14f, 0f); flat(6f) }
    }
}
