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
        wave(NIPPER, NIPPER, LEAPER); flat(40f); rail(26f); flat(20f); wave(PLOUGH, NIPPER); flat(44f); hill(20f, 5f); rail(20f); hill(26f, 0f); flat(20f)
        wave(RAM, RAM); flat(40f); rail(30f); jump(5.4f, slag = 18f); flat(44f); wave(HAULER, PLOUGH); flat(90f)
    }

    /** New: coils, with an arc across the road. */
    private fun coilRow() = track(1, eat = 7, toughness = 6.8f) {
        flat(40f); hint("Coils hum, then spark. Wait for the gap"); flat(18f); coil(); flat(40f); wave(NIPPER, BUFFER); flat(40f); rail(20f); flat(14f); coil(); flat(34f)
        jump(4.8f); flat(46f); wave(LEAPER, SAPPER); flat(40f); coil(); flat(26f); coil(); flat(34f); spring(); deck(34f, 4.2f, ahead = 4f); flat(54f)
        wave(PLOUGH, TORCH); flat(40f); gate(); flat(30f); hill(22f, 5f); coil(); flat(22f); hill(26f, 0f); flat(24f); wave(RAM, NIPPER); flat(90f)
    }

    /** New: the zapper, which steals boost. */
    private fun static() = track(2, eat = 7, toughness = 6.9f) {
        flat(30f); wave(ZAPPER); hint("Zappers steal boost. Brake, then bite!"); flat(70f); rail(24f); flat(20f); jump(4.6f); flat(46f)
        wave(ZAPPER, NIPPER); flat(46f); coil(); flat(36f); wave(LEAPER, PLOUGH); flat(44f); spring(); deck(34f, 4.2f, ahead = 4f); flat(54f)
        wave(ZAPPER, HAULER); flat(46f); rail(24f); flat(10f); jump(5f, slag = 12f); flat(46f); wave(ZAPPER, ZAPPER); flat(90f)
    }

    /** New: no light but the machine's own. */
    private fun lightsOut() = track(3, eat = 7, toughness = 6.9f) {
        dark = true
        flat(34f); hint("The power is out. Watch for the lamps"); flat(24f); wave(NIPPER, NIPPER); flat(44f); coil(); flat(40f); jump(4.4f); flat(50f)
        wave(ZAPPER, NIPPER); flat(44f); drum(); flat(4f); drum(); flat(34f); hill(22f, 5f); hill(26f, 0f); flat(24f); wave(TORCH, HAULER); flat(44f)
        gate(); flat(30f); spring(); deck(34f, 4.2f, ahead = 4f); flat(56f); wave(PLOUGH, LEAPER); flat(44f); rail(24f); flat(10f); jump(4.8f); flat(80f)
    }

    /** Roads over live ground. */
    private fun highVoltage() = track(4, eat = 8, toughness = 7.0f) {
        flat(26f); spring(); deck(30f, 4.4f, ahead = 4f); flat(16f); coil(); flat(26f); wave(LEAPER, LEAPER); flat(38f); spring(); deck(30f, 4.4f, ahead = 4f); flat(16f); coil(); flat(30f)
        wave(DRONE, ZAPPER); flat(44f); rail(26f); jump(5.4f, slag = 18f); flat(44f); wave(SAPPER, PLOUGH); flat(44f)
        spring(); deck(28f, 4.4f, ahead = 4f); flat(36f); spring(); deck(28f, 4.4f, ahead = 4f); flat(18f); coil(); flat(30f); wave(BUFFER, RAM, NIPPER); flat(44f); jump(5f); flat(80f)
    }

    /** The shredder in the dark, with live rails to keep ahead of it. */
    private fun blackout() = track(5, eat = 6, toughness = 6.9f) {
        shredder = 0.66f; dark = true
        flat(46f); hint("It's back! Follow the live rails!"); rail(24f); wave(HAULER, NIPPER); flat(40f); jump(4.8f); flat(50f); gate(); flat(30f)
        wave(PLOUGH, NIPPER); flat(40f); rail(24f); hill(22f, 5f); hill(26f, 0f); flat(24f); spring(); deck(34f, 4.2f, ahead = 4f); flat(54f)
        wave(HAULER, ZAPPER); flat(40f); gate(); flat(16f); rail(24f); jump(5.2f); flat(54f); wave(LEAPER, HAULER); flat(90f)
    }

    /** The longest track: something from every world. */
    private fun overload() = track(6, eat = 11, toughness = 7.1f) {
        flat(30f); wave(NIPPER, NIPPER, ZAPPER); flat(36f); rail(24f); jump(5.2f, slag = 16f); flat(40f); wave(PLOUGH, BUFFER); flat(38f); ladle(); flat(30f); ice(24f); flat(12f); icicle(); flat(34f)
        wave(DRONE, SAPPER); flat(40f); rocket(); flat(34f); spring(); deck(36f, 4.4f, ahead = 4f); flat(12f); water(24f); flat(24f); wave(RAM, LEAPER); flat(38f); anchor(); flat(34f); coil(); flat(34f)
        wave(TORCH, HAULER); flat(38f); flatcars(34f, 6f); flat(20f); gate(); flat(30f); crossing(); flat(34f); wave(MAGNET, PLOUGH); flat(40f); oil(20f); flat(16f); vent(); flat(34f)
        wave(ZAPPER, NIPPER, NIPPER); flat(40f); rail(26f); jump(5.6f, slag = 20f); flat(90f)
    }

    private fun dynamo() = track(7, eat = 3, toughness = 7.2f, boss = BossKind.DYNAMO) {
        flat(6f); hint("Its shield is live. Ram it on boost!"); flat(34f); hint("Keep off the marks: lightning strikes there"); flat(20f)
        wave(ZAPPER, NIPPER); wave(PLOUGH, LEAPER)
        repeat(34) { rail(20f); flat(26f); hill(16f, 2.4f); hill(16f, 0f); flat(20f); jump(2.8f); flat(16f) }
    }
}
