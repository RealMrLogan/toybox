package io.github.realmrlogan.snackhorizon.play

import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

/** Power-ups. [seconds] is how long the effect lasts; 0 = it happens at once. */
enum class Power(val title: String, val seconds: Float) {
    BOOST("Zoom!", 5f),
    MAGNET("Magnet!", 6f),
    CLOCK("+10 seconds", 0f),
    STARDUST("Stardust!", 0f),
}

const val CLOCK_S = 10f
const val DUST_PER_PICKUP = 5
const val PICKUP_S = 14f          // how long one waits to be taken
private const val FIRST_S = 8f
private const val EVERY_S = 11f
private const val REACH = 1.2f

/** At most one power-up waits on the map at a time, near enough to tempt the player off a straight line. */
class Pickups internal constructor(private val rnd: Random, private val offered: List<Power>) {
    var power = Power.BOOST; private set
    var x = 0f; private set
    var z = 0f; private set
    var left = 0f; private set // seconds until it goes; 0 = none on the map
    private var next = FIRST_S

    internal fun step(player: Hole, dt: Float): Power? {
        if (left > 0f) {
            left -= dt
            if (player.inPlay && hypot(player.x - x, player.z - z) < player.radius + REACH) { left = 0f; return power }
            return null
        }
        next -= dt
        if (next <= 0f && player.inPlay) {
            next = EVERY_S
            place(offered.random(rnd), player)
        }
        return null
    }

    internal fun place(what: Power, player: Hole) {
        power = what
        left = PICKUP_S
        val away = 9f + player.radius * 2 + rnd.nextFloat() * 6f
        val edge = MAP_HALF - 4f
        // Off the map in one direction means well inside it in the opposite one.
        var angle = rnd.nextFloat() * 6.2832f
        if (kotlin.math.abs(player.x + cos(angle) * away) > edge || kotlin.math.abs(player.z + sin(angle) * away) > edge) angle += 3.1416f
        x = (player.x + cos(angle) * away).coerceIn(-edge, edge)
        z = (player.z + sin(angle) * away).coerceIn(-edge, edge)
    }
}
