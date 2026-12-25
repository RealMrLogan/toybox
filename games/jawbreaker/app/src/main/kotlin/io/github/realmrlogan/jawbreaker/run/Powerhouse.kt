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

/** The last world: a power station in a thunderstorm. Everything here gives boost or takes it. */
object Powerhouse : World {
    override val title = "Powerhouse"
    override val names = listOf("Live Rail", "Coil Row", "Static", "Lights Out", "High Voltage", "Blackout", "Overload", "The Dynamo")

    override fun track(index: Int): Track = when (index) {
        0 -> liveRail(); 1 -> coilRow(); 2 -> static(); 3 -> lightsOut()
        4 -> highVoltage(); 5 -> blackout(); 6 -> overload(); 7 -> dynamo()
        else -> error("no track $index")
    }

    private fun track(index: Int, eat: Int, toughness: Float, boss: BossKind? = null, build: Layout.() -> Unit) =
        Layout().apply(build).track(names[index], Theme.POWER, eat, toughness, boss)

    /** New: live rails, which fill the boost. */
    private fun liveRail() = track(0, eat = 8, toughness = 6.7f) {
        flat(34f); hint("Live rails fill your boost. Use it!"); flat(14f); rail(30f); jump(5f, slag = 14f); flat(40f)
        wave(NIPPER, NIPPER, LEAPER); flat(34f); fork(6.6f) { rail(28f) }; rail(26f); flat(20f); wave(PLOUGH, NIPPER); flat(40f); hill(24f, 8f); rail(20f); hill(28f, 0f); flat(20f); loop(5.4f)
        wave(RAM, RAM); flat(34f); tower { rail(24f); flat(20f) }; rail(30f); jump(5.4f, slag = 18f); flat(40f); canyon(9f) { rail(18f) }; wave(HAULER, PLOUGH); flat(96f)
    }

    /** New: coils, with an arc across the road. */
    private fun coilRow() = track(1, eat = 7, toughness = 6.8f) {
        flat(40f); hint("Coils hum, then spark. Wait for the gap"); flat(18f); coil(); flat(40f); wave(NIPPER, BUFFER); flat(34f); fork(7f, gap = 9f) { flat(13f); coil(); flat(17f) }; rail(20f); flat(14f); coil(); flat(34f)
        jump(4.8f); flat(46f); wave(LEAPER, SAPPER); flat(40f); coil(); flat(26f); coil(); flat(34f); tower()
        wave(PLOUGH, TORCH); flat(40f); gate(); flat(30f); terraces(2, 3.8f); coil(); flat(30f); loop(); wave(RAM, NIPPER); flat(96f)
    }

    /** New: the zapper, which steals boost. */
    private fun static() = track(2, eat = 7, toughness = 6.9f) {
        flat(30f); wave(ZAPPER); hint("Zappers steal boost. Brake, then bite!"); flat(64f); rail(24f); flat(20f); jump(4.6f); flat(40f); canyon(8f)
        wave(ZAPPER, NIPPER); flat(46f); coil(); flat(36f); wave(LEAPER, PLOUGH); flat(40f); tower(); loop(5f)
        wave(ZAPPER, HAULER); flat(40f); fork(6.6f) { rail(28f) }; rail(24f); flat(10f); jump(5f, slag = 12f); flat(46f); plunge(10f); wave(ZAPPER, ZAPPER); flat(96f)
    }

    /** New: no light but the machine's own. */
    private fun lightsOut() = track(3, eat = 7, toughness = 6.9f) {
        dark = true
        flat(34f); hint("The power is out. Watch for the lamps"); flat(24f); wave(NIPPER, NIPPER); flat(40f); fork(6f, gap = 9f); coil(); flat(40f); jump(4.4f); flat(50f)
        wave(ZAPPER, NIPPER); flat(44f); drum(); flat(4f); drum(); flat(34f); hill(24f, 8f); hill(28f, 0f); flat(24f); wave(TORCH, HAULER); flat(40f); loop()
        gate(); flat(30f); tower(); wave(PLOUGH, LEAPER); flat(40f); canyon(7f); rail(24f); flat(10f); jump(4.8f); flat(90f)
    }

    /** Roads over live ground. */
    private fun highVoltage() = track(4, eat = 8, toughness = 7.0f) {
        flat(26f); spring(); deck(30f, 4.4f, ahead = 4f); flat(16f); coil(); flat(26f); wave(LEAPER, LEAPER); flat(38f); tower { flat(18f); coil(); flat(30f) }
        wave(DRONE, ZAPPER); flat(40f); fork(7f) { rail(28f) }; rail(26f); jump(5.4f, slag = 18f); flat(44f); wave(SAPPER, PLOUGH); flat(40f); canyon(10f) { rail(18f) }
        tower(); tower { flat(18f); coil(); flat(30f) }; wave(BUFFER, RAM, NIPPER); flat(40f); loop(5.4f); jump(5f); flat(90f)
    }

    /** The shredder in the dark, with live rails to keep ahead of it. */
    private fun blackout() = track(5, eat = 6, toughness = 6.9f) {
        shredder = 0.62f; dark = true
        flat(46f); hint("It's back! Follow the live rails!"); rail(24f); wave(HAULER, NIPPER); flat(40f); jump(4.8f); flat(50f); gate(); flat(30f); loop()
        wave(PLOUGH, NIPPER); flat(40f); rail(24f); hill(24f, 7f); hill(28f, 0f); flat(24f); tower(); wave(HAULER, ZAPPER); flat(40f); gate(); flat(16f); rail(24f); canyon(8f) { rail(18f) }
        jump(5.2f); flat(54f); wave(LEAPER, HAULER); flat(96f)
    }

    /** The longest track: something from every world. */
    private fun overload() = track(6, eat = 11, toughness = 7.1f) {
        flat(30f); wave(NIPPER, NIPPER, ZAPPER); flat(36f); rail(24f); jump(5.2f, slag = 16f); flat(40f); loop(5.4f); wave(PLOUGH, BUFFER); flat(38f); ladle(); flat(30f); ice(24f); flat(12f); icicle(); flat(34f); fork(7f, gap = 9f) { ice(26f) }
        wave(DRONE, SAPPER); flat(40f); rocket(); flat(34f); tower { water(24f); flat(24f) }; wave(RAM, LEAPER); flat(38f); anchor(); flat(34f); coil(); flat(34f); plunge(11f)
        wave(TORCH, HAULER); flat(38f); flatcars(34f, 6f); flat(20f); gate(); flat(30f); crossing(); flat(34f); wave(MAGNET, PLOUGH); flat(40f); oil(20f); flat(16f); vent(); deck(26f, 4.4f, ahead = 6f); flat(44f); canyon(10f) { slag(8f); flat(12f) }
        wave(ZAPPER, NIPPER, NIPPER); flat(40f); rail(26f); jump(5.6f, slag = 20f); flat(96f)
    }

    private fun dynamo() = track(7, eat = 3, toughness = 7.2f, boss = BossKind.DYNAMO) {
        flat(6f); hint("Its shield is live. Ram it on boost!"); flat(34f); hint("Keep off the marks: lightning strikes there"); flat(20f)
        wave(ZAPPER, NIPPER); wave(PLOUGH, LEAPER, ZAPPER)
        repeat(34) { rail(20f); flat(26f); hill(18f, 4f); hill(18f, 0f); flat(20f); jump(2.8f); flat(16f); hill(16f, -1.6f); flat(12f); hill(16f, 0f) }
    }
}
