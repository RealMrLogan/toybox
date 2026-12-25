package io.github.realmrlogan.jawbreaker.run

import io.github.realmrlogan.jawbreaker.run.Kind.BUFFER
import io.github.realmrlogan.jawbreaker.run.Kind.DRONE
import io.github.realmrlogan.jawbreaker.run.Kind.HAULER
import io.github.realmrlogan.jawbreaker.run.Kind.LEAPER
import io.github.realmrlogan.jawbreaker.run.Kind.MAGNET
import io.github.realmrlogan.jawbreaker.run.Kind.NIPPER
import io.github.realmrlogan.jawbreaker.run.Kind.PLOUGH
import io.github.realmrlogan.jawbreaker.run.Kind.RAM
import io.github.realmrlogan.jawbreaker.run.Kind.SAPPER
import io.github.realmrlogan.jawbreaker.run.Kind.TORCH

/** The seventh world: an ice factory in the far north, where tyres slip and the wind pushes. */
object DeepFreeze : World {
    override val title = "Deep Freeze"
    override val names = listOf("Black Ice", "Icicle Alley", "Snowed In", "Gale Force", "Cold Store", "Whiteout", "Thin Air", "The Avalanche")

    override fun track(index: Int): Track = when (index) {
        0 -> blackIce(); 1 -> icicleAlley(); 2 -> snowedIn(); 3 -> galeForce()
        4 -> coldStore(); 5 -> whiteout(); 6 -> thinAir(); 7 -> avalanche()
        else -> error("no track $index")
    }

    private fun track(index: Int, eat: Int, toughness: Float, boss: BossKind? = null, build: Layout.() -> Unit) =
        Layout().apply(build).track(names[index], Theme.ICE, eat, toughness, boss)

    /** New: ice, where the wheels spin but boost still pushes. */
    private fun blackIce() = track(0, eat = 7, toughness = 6.0f) {
        flat(36f); hint("Ice! Wheels slip, but boost still pushes"); flat(14f); ice(34f); flat(24f)
        wave(NIPPER, NIPPER); flat(30f); fork(6f) { ice(28f) }; flat(12f); hill(20f, 4.5f); ice(18f); hill(24f, 0f); flat(26f); loop()
        wave(HAULER, LEAPER); flat(40f); jump(4.6f); flat(16f); ice(40f); flat(20f); tower { ice(26f); flat(20f) }
        wave(RAM, NIPPER); flat(40f); ice(24f); bumps(3, 11f, 2f); flat(24f); canyon(8f); wave(BUFFER, NIPPER); flat(90f)
    }

    /** New: icicles, which slow down whatever they hit. */
    private fun icicleAlley() = track(1, eat = 7, toughness = 6.1f) {
        flat(40f); hint("Icicles shake before they drop. Wait!"); flat(18f); icicle(); flat(40f)
        wave(NIPPER, LEAPER); flat(38f); icicle(); flat(14f); icicle(); flat(34f); jump(4.6f); flat(34f); fork(7f, gap = 9f) { ice(26f) }
        wave(SAPPER, NIPPER); flat(36f); ice(22f); flat(12f); icicle(); flat(34f); terraces(2, 3.6f); icicle(); flat(30f); tower()
        wave(RAM, TORCH); flat(40f); gate(); flat(30f); icicle(); flat(12f); icicle(); flat(12f); icicle(); flat(30f); loop(); wave(HAULER, NIPPER); flat(90f)
    }

    /** New: the plough, plated from behind. */
    private fun snowedIn() = track(2, eat = 7, toughness = 6.2f) {
        flat(30f); wave(PLOUGH); hint("Ploughs are plated. Boost to bite them!"); flat(70f); jump(4.4f); flat(40f); canyon(8f) { ice(18f) }
        wave(PLOUGH, NIPPER); flat(40f); tower(); gate(); flat(16f); gate(); flat(30f); wave(LEAPER, NIPPER); flat(40f); ice(30f); flat(20f); loop(5f)
        wave(PLOUGH, RAM); flat(40f); plunge(10f); fork(6.4f) { ice(28f) }; wave(MAGNET, PLOUGH); flat(96f)
    }

    /** New: wind, which helps one way and hinders the other. */
    private fun galeForce() = track(3, eat = 7, toughness = 6.3f) {
        wind = true
        flat(34f); hint("Gusts of wind! Jump when it blows your way"); flat(26f); wave(NIPPER, NIPPER); flat(40f); jump(4.8f); flat(44f); fork(6.4f, gap = 9f); wave(BUFFER, LEAPER); flat(40f); icicle(); flat(34f); jump(4.6f, slag = 8f); flat(46f)
        wave(PLOUGH, DRONE); flat(40f); tower(); ice(26f); flat(18f); loop(); wave(RAM, NIPPER, NIPPER); flat(34f); canyon(9f); jump(5f); flat(90f)
    }

    /** High shelves over an icy floor. */
    private fun coldStore() = track(4, eat = 7, toughness = 6.4f) {
        flat(26f); spring(); deck(36f, 4f, ahead = 4f); flat(8f); ice(34f); flat(26f); wave(LEAPER, NIPPER); flat(36f); drum(); flat(4f); drum(); flat(24f)
        tower { ice(26f); flat(18f) }; flat(8f); tower { ice(26f); flat(18f) }; wave(SAPPER, PLOUGH); flat(44f); icicle(); flat(12f); icicle(); flat(34f); fork(6.4f) { ice(26f) }
        wave(DRONE, NIPPER); flat(40f); gate(); flat(30f); terraces(3, 3f); tower(); wave(TORCH, HAULER); flat(90f)
    }

    /** The shredder comes too, now as a snow blower. */
    private fun whiteout() = track(5, eat = 6, toughness = 6.4f) {
        shredder = 0.62f; wind = true
        flat(46f); hint("Snow blower behind you! Don't stop!"); flat(20f); wave(HAULER, NIPPER); flat(36f); ice(22f); flat(20f); jump(4.8f); flat(44f); loop()
        wave(PLOUGH, NIPPER); flat(40f); gate(); flat(34f); hill(24f, 7f); hill(28f, 0f); flat(24f); tower(); wave(LEAPER, HAULER); flat(40f); ice(26f); flat(20f); gate(); flat(30f); canyon(8f)
        jump(5f); flat(54f); wave(PLOUGH, DRONE); flat(96f)
    }

    /** Everything cold at once. */
    private fun thinAir() = track(6, eat = 9, toughness = 6.5f) {
        wind = true
        flat(30f); wave(NIPPER, NIPPER, LEAPER); flat(36f); hill(28f, 10f); ice(20f); icicle(); flat(20f); fork(7f, gap = 9f) { ice(26f) }; jump(4.8f); flat(40f)
        wave(PLOUGH, RAM); flat(40f); ice(24f); flat(10f); icicle(); flat(14f); icicle(); flat(34f); tower(); hill(26f, 3f); flat(20f)
        wave(DRONE, SAPPER); flat(40f); loop(5.4f); spring(); deck(30f, 4.2f, ahead = 4f); flat(10f); drum(); flat(40f); wave(BUFFER, TORCH); flat(34f); canyon(10f) { ice(18f) }; gate(); flat(30f)
        jump(5.2f, slag = 12f); flat(50f); hill(24f, 0f); wave(PLOUGH, MAGNET, NIPPER); flat(96f)
    }

    private fun avalanche() = track(7, eat = 3, toughness = 6.3f, boss = BossKind.AVALANCHE) {
        flat(6f); hint("Boost to smash its snowballs"); flat(34f); hint("Bite it while its engine is frozen"); flat(20f)
        wave(NIPPER, PLOUGH); wave(LEAPER, RAM, NIPPER)
        repeat(34) { flat(24f); hill(18f, 4f); hill(20f, 0f); ice(16f); flat(18f); jump(2.8f); flat(12f); hill(16f, -1.6f); flat(12f); hill(16f, 0f) }
    }
}
