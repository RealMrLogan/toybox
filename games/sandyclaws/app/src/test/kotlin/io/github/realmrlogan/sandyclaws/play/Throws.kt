package io.github.realmrlogan.sandyclaws.play

import kotlin.math.cos
import kotlin.math.sin
import org.junit.Assert.assertTrue

/** One throw: angle above the sea, how far back (0..1), and when to tap for the power (never, if 0). */
class Throw(val degrees: Double, val power: Double = 1.0, val tapAt: Double = 0.0)

val MISS = Throw(170.0) // away from the castle

fun Play.aim(t: Throw) {
    val a = Math.toRadians(t.degrees)
    pullTo(-cos(a) * t.power * PULL_MAX, -sin(a) * t.power * PULL_MAX)
}

/** Throws, and steps until the next shell is ready or the try is over. */
fun Play.make(t: Throw) {
    aim(t)
    assertTrue(release())
    var toTap = t.tapAt > 0
    while (phase == Phase.FLYING) {
        if (toTap && sinceThrow >= t.tapAt) { toTap = false; usePower() }
        step(1 / 60f)
    }
}
