package io.github.realmrlogan.jawbreaker.run

import io.github.realmrlogan.jawbreaker.run.Kind.BUFFER
import io.github.realmrlogan.jawbreaker.run.Kind.HAULER
import io.github.realmrlogan.jawbreaker.run.Kind.MAGNET
import io.github.realmrlogan.jawbreaker.run.Kind.NIPPER
import io.github.realmrlogan.jawbreaker.run.Kind.RAM
import io.github.realmrlogan.jawbreaker.run.Kind.SAPPER
import io.github.realmrlogan.jawbreaker.run.Kind.TORCH

/** The last world, about turning the place against the hunters: drums to set off, steam to ride and oil to slide on. */
object Refinery : World {
    override val title = "Refinery"
    override val names = listOf("Fuel Dump", "Blow Off", "Sapper Run", "Oil Slick", "Chain Reaction", "Pressure Drop", "Flashpoint", "The Refiner")

    override fun track(index: Int): Track = when (index) {
        0 -> fuelDump(); 1 -> blowOff(); 2 -> sapperRun(); 3 -> oilSlick()
        4 -> chainReaction(); 5 -> pressureDrop(); 6 -> flashpoint(); 7 -> refiner()
        else -> error("no track $index")
    }

    private fun track(index: Int, eat: Int, toughness: Float, boss: BossKind? = null, build: Layout.() -> Unit) =
        Layout().apply(build).track(names[index], Theme.REFINERY, eat, toughness, boss)

    /** New: fuel drums, a trap for whoever is close behind. */
    private fun fuelDump() = track(0, eat = 7, toughness = 3.1f) {
        flat(40f); hint("Touch a drum, then get away from it fast"); flat(16f); drum(); flat(40f)
        wave(NIPPER, NIPPER); flat(30f); fork(6f) { flat(10f); drum(); flat(16f) }; flat(12f); drum(); flat(24f); hill(16f, 4f); hill(16f, 0f)
        wave(RAM, NIPPER); flat(36f); drum(); flat(30f); loop(); jump(4.4f); flat(30f); terraces(2, 3.4f)
        wave(NIPPER, NIPPER, NIPPER); flat(36f); drum(); flat(24f); drum(); flat(30f); canyon(8f); wave(HAULER, HAULER); flat(90f)
    }

    /** New: vents that throw machines into the air, for flips. */
    private fun blowOff() = track(1, eat = 6, toughness = 3.25f) {
        flat(40f); hint("Ride the steam up, then flip for boost"); flat(16f); vent(); flat(44f)
        wave(NIPPER, NIPPER); flat(30f); vent(); deck(26f, 4.4f, ahead = 6f); flat(46f); jump(4f); flat(30f)
        wave(MAGNET); flat(24f); canyon(8f) { flat(6f); vent(); flat(16f) }; vent(); flat(36f); drum(); flat(30f); loop(); vent(); flat(34f)
        wave(RAM, NIPPER); flat(30f); hill(18f, 5f); vent(); flat(20f); hill(20f, 0f); fork(6f, gap = 9f)
        wave(HAULER, HAULER); flat(40f); vent(); deck(26f, 4.4f, ahead = 6f); flat(84f)
    }

    /** New: sappers, which drop charges as they flee. */
    private fun sapperRun() = track(2, eat = 6, toughness = 3.4f) {
        flat(30f); wave(SAPPER); hint("Let its charges blow, then catch the Sapper")
        flat(56f); fork(6f); wave(NIPPER, NIPPER); flat(40f); drum(); flat(30f); terraces(2, 3.4f)
        wave(SAPPER, NIPPER); flat(50f); jump(4.4f); flat(40f); vent(); deck(24f, 4.4f, ahead = 6f); flat(44f); loop()
        wave(SAPPER, HAULER); flat(40f); bumps(4, 8f, 1.6f); flat(20f); canyon(8f); wave(BUFFER); flat(90f)
    }

    /** New: oil, where neither gas nor brakes do much. */
    private fun oilSlick() = track(3, eat = 6, toughness = 3.6f) {
        flat(36f); hint("Oil! Use boost, your wheels just spin"); oil(26f); flat(24f)
        wave(NIPPER, NIPPER); flat(30f); fork(6f, gap = 9f) { oil(28f) }; flat(12f); hill(18f, 4.4f); oil(16f); hill(18f, 0f); flat(24f)
        wave(BUFFER, NIPPER); flat(40f); oil(24f); flat(16f); drum(); flat(30f); jump(4.4f); flat(30f); loop(); wave(SAPPER); flat(30f); oil(34f); flat(24f); plunge(8f)
        wave(RAM, MAGNET); flat(24f); canyon(7f) { oil(20f) }; bumps(3, 9f, 1.8f); oil(20f); flat(76f)
    }

    /** Drums close enough together to set each other off. */
    private fun chainReaction() = track(4, eat = 8, toughness = 3.8f) {
        flat(36f); wave(NIPPER, NIPPER); flat(30f); hint("One drum sets off the next")
        repeat(3) { drum(); flat(4f) }; flat(36f); fork(6f) { flat(8f); repeat(3) { drum(); flat(4f) }; flat(8f) }; flat(14f); vent(); flat(34f)
        wave(RAM, BUFFER); flat(34f); repeat(3) { drum(); flat(4f) }; flat(30f); terraces(2, 3.4f); oil(14f); flat(20f)
        wave(SAPPER, NIPPER); flat(40f); jump(4.6f); flat(30f); repeat(4) { drum(); flat(4f) }; flat(30f); loop(); canyon(8f)
        wave(TORCH, NIPPER, NIPPER); flat(30f); vent(); flat(24f); drum(); flat(4f); drum(); flat(82f)
    }

    /** Steam under big drops, with magnets and torches in between. */
    private fun pressureDrop() = track(5, eat = 7, toughness = 4f) {
        flat(24f); hill(26f, 8f); vent(); flat(20f); hill(28f, 0f); wave(MAGNET, NIPPER); flat(40f); oil(20f); flat(20f); drum(); flat(24f); fork(7f, gap = 9f) { flat(8f); vent(); flat(20f) }
        wave(TORCH, BUFFER); flat(30f); hill(26f, 8f); flat(12f); vent(); flat(16f); hill(28f, 0f); flat(24f); canyon(9f)
        wave(SAPPER, HAULER); flat(30f); jump(5f); flat(30f); vent(); flat(24f); vent(); deck(26f, 4.6f, ahead = 6f); flat(44f); loop(5.4f)
        wave(RAM, NIPPER); flat(30f); drum(); flat(4f); drum(); flat(30f); plunge(10f); flat(66f)
    }

    /** Something from every world before the end. */
    private fun flashpoint() = track(6, eat = 10, toughness = 4.2f) {
        flat(30f); wave(NIPPER, NIPPER, NIPPER); flat(24f); jump(4.6f, slag = 9f); flat(24f); drum(); flat(4f); drum(); flat(24f); fork(6.6f) { flat(8f); slag(6f); flat(14f) }
        wave(BUFFER, TORCH); flat(24f); ladle(); flat(24f); flatcars(36f, 7f); jump(5f); flat(30f); loop(5f)
        wave(SAPPER, MAGNET); flat(30f); vent(); deck(26f, 4.4f, ahead = 6f); flat(40f); oil(24f); flat(16f); crossing(); flat(30f); canyon(9f) { oil(20f) }
        wave(RAM, RAM); flat(24f); hill(24f, 7f); flatcars(30f, -5f); hill(26f, 0f); flat(20f); repeat(3) { drum(); flat(4f) }; flat(24f); terraces(3, 2.8f)
        wave(HAULER, BUFFER, NIPPER); flat(30f); ladle(); flat(20f); vent(); flat(24f); jump(5.4f, slag = 10f); flat(80f)
    }

    private fun refiner() = track(7, eat = 3, toughness = 4.4f, boss = BossKind.REFINER) {
        flat(6f); hint("Reach the keg in time to knock it back"); flat(34f); hint("While its tanks glow, bite!")
        flat(30f)
        wave(NIPPER, TORCH); wave(BUFFER, NIPPER, RAM)
        repeat(26) { hill(24f, 3f); hill(24f, 0f); flat(28f); hill(16f, -1.6f); flat(12f); hill(16f, 0f) }
    }
}
