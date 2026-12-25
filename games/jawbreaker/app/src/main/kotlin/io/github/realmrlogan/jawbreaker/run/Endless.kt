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
import io.github.realmrlogan.jawbreaker.run.Kind.ZAPPER
import kotlin.random.Random

/** One road without an end, put together from pieces of every world. It gets harder with every stretch. */
object Endless {
    const val TITLE = "Endless run"
    private const val STRETCHES = 90 // more than anyone will drive
    private const val START_TOUGHNESS = 0.7f
    private const val TOUGHER = 0.2f

    /** Not on the moon: jumps go too far there. */
    private val places = Theme.entries - Theme.MOON

    /** Hunters in the order they join in, and the stretch that each needs. */
    private val crew = listOf(
        0 to listOf(NIPPER), 1 to listOf(HAULER), 2 to listOf(NIPPER, NIPPER), 4 to listOf(RAM), 6 to listOf(MAGNET, NIPPER), 8 to listOf(LEAPER),
        10 to listOf(TORCH, NIPPER), 12 to listOf(BUFFER, HAULER), 14 to listOf(SAPPER, NIPPER), 16 to listOf(DRONE, NIPPER),
        18 to listOf(LEAPER, LEAPER), 19 to listOf(PLOUGH, NIPPER), 20 to listOf(RAM, RAM), 22 to listOf(ZAPPER, NIPPER), 24 to listOf(NIPPER, NIPPER, NIPPER),
    )

    private val pieces: List<Pair<Int, Layout.() -> Unit>> = listOf(
        0 to { hill(16f, 2.6f); hill(16f, 0f); flat(14f) },
        0 to { bumps(3, 9f, 1.7f); flat(16f) },
        1 to { jump(4.4f); flat(34f) },
        2 to { spring(); deck(32f, 3.2f, ahead = 3f); flat(48f) },
        3 to { gate(); flat(30f) },
        3 to { hill(22f, 5f); flat(8f); hill(24f, 0f); flat(14f) },
        4 to { drum(); flat(4f); drum(); flat(34f) },
        5 to { vent(); flat(36f) },
        6 to { spring(); deck(34f, 3.2f, ahead = 3f); flat(10f); water(24f); flat(24f) },
        7 to { jump(4.6f, slag = 9f); flat(30f) },
        8 to { oil(20f); flat(20f) },
        9 to { flatcars(30f, 6f); flat(20f) },
        10 to { anchor(); flat(36f) },
        12 to { crossing(); flat(36f) },
        14 to { rocket(); flat(36f) },
        3 to { rail(24f); jump(4.8f); flat(34f) },
        9 to { ice(28f); flat(24f) },
        11 to { icicle(); flat(14f); icicle(); flat(34f) },
        15 to { coil(); flat(36f) },
        1 to { fork(5.6f); flat(14f) },
        2 to { loop(); flat(14f) },
        3 to { canyon(7f); flat(14f) },
        4 to { terraces(2, 3.2f); flat(14f) },
        5 to { tower(); flat(10f) },
        6 to { plunge(8f); flat(14f) },
        8 to { fork(6.4f) { flat(10f); slag(6f); flat(14f) }; flat(14f) },
    )

    /** The same [seed] always builds the same road. */
    fun track(seed: Int): Track {
        val random = Random(seed)
        return Layout().apply {
            flat(44f)
            for (s in 0 until STRETCHES) {
                val some = crew.filter { it.first <= s }.takeLast(7)
                wave(*some[random.nextInt(some.size)].second.toTypedArray(), toughness = START_TOUGHNESS + s * TOUGHER)
                flat(30f)
                val open = pieces.filter { it.first <= s }
                repeat(2) { open[random.nextInt(open.size)].second(this) }
            }
            flat(80f)
        }.track(TITLE, places[Math.floorMod(seed, places.size)], eat = 0, toughness = 1.6f, endless = true)
    }
}
