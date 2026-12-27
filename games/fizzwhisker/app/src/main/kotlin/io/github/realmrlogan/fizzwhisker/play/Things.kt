package io.github.realmrlogan.fizzwhisker.play

import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/** Seconds that the rules move on at a time. */
const val STEP_S = 1f / 120
/** The floor is at 0 and the ceiling here. One unit is one metre. */
const val CEILING = 8.1f
const val FAR = 99f

/** The six lairs, in the order that they're flown through. Each is run by one of Doctor Flatt's friends, and the last by the Doctor. */
enum class Place(val title: String, val boss: String, val threat: String, val whole: Int) {
    WORKS("The Fizz Works", "The Crimper", "Your cap is toast!", 3),
    KITCHEN("The Pancake Kitchens", "Madame Waffler", "I like heroes flat and golden!", 4),
    LAUNDRY("The Ironing Works", "Sir Steamer", "Nobody leaves with a crease!", 4),
    GARDEN("The Pressed Garden", "The Bookworm", "You will make a fine bookmark!", 4),
    PRESS("The Printing House", "The Roller", "Read all about it: hero flattened!", 5),
    MOON("The Flat Moon", "Doctor Flatt", "I will flatten the moon itself!", 6),
}

/** All that can be met on the way. What comes before [SPARKER] is good for you. */
enum class Kind { CAP, BUBBLE, MAGNET, MINT, SHAKEN, CRATE, BOT, SPARKER, CORK, BEAM, PRESS, HEAVY, SHOT, BLOT }

const val CORK_WARN_S = 1.35f
const val CORK_LOCK_S = 0.5f
const val BEAM_AIM_S = 1.25f
const val BEAM_ON_S = 1.15f
/** How far a press reaches to each side, and how high a beam is, both from the middle. */
const val PRESS_HALF = 1.0f
const val BEAM_HALF = 0.30f
private const val BOLT_R = 0.17f

/** One thing on the way. All are made before the run and used again. What the numbers mean depends on its [kind]. */
class Thing {
    var kind = Kind.CAP
    var x = 0f; var y = 0f
    /** Half the length of a sparker, half the gap of a press, how far a heavy bobs. */
    var size = 0f
    /** Which way a sparker points, or where something that goes to and fro has got to. */
    var turn = 0f
    /** How fast [turn] changes. */
    var spin = 0f
    var vx = 0f; var vy = 0f
    /** Pulls a blot down. */
    var weight = 0f
    /** Seconds since a cork or a beam gave its warning; below 0 while it hasn't yet. For a flatbot, since it was foamed. */
    var age = -1f
    /** Which picture it has. */
    var look = 0
    /** The nearest it came to the captain, and whether that was told. */
    var nearest = FAR; var passed = false

    fun set(kind: Kind, x: Float, y: Float): Thing {
        this.kind = kind; this.x = x; this.y = y; size = 0f; turn = 0f; spin = 0f; vx = 0f; vy = 0f; weight = 0f; age = -1f; look = 0; nearest = FAR; passed = false
        return this
    }

    /** Where the middle of the gap of a press is, or a heavy, [later] seconds from now. */
    fun bob(later: Float = 0f) = y + weight * sin(turn + spin * later)

    /** How far [px], [py] is from being hit, [later] seconds from now. Below the captain's radius it hurts. */
    fun gap(px: Float, py: Float, later: Float = 0f): Float = when (kind) {
        Kind.SPARKER -> {
            val a = turn + spin * later; val ux = cos(a); val uy = sin(a); val dx = px - x; val dy = py - y; val t = (dx * ux + dy * uy).coerceIn(-size, size)
            hypot(dx - t * ux, dy - t * uy) - BOLT_R
        }
        Kind.CORK -> { val t = age + later - CORK_WARN_S; if (t < 0f || age < 0f) FAR else hypot(max(0f, abs(px - (x + vx * (if (age > CORK_WARN_S) later else t))) - 0.45f), py - y) - 0.24f }
        Kind.BEAM -> { val t = age + later; if (age < 0f || t < BEAM_AIM_S || t > BEAM_AIM_S + BEAM_ON_S) FAR else abs(py - y) - BEAM_HALF }
        Kind.PRESS -> { val dx = max(0f, abs(px - x) - PRESS_HALF); val dy = max(0f, size - abs(py - bob(later))); hypot(dx, dy) }
        Kind.HEAVY -> hypot(px - (x + vx * later), py - bob(later)) - 0.58f
        Kind.SHOT, Kind.BLOT -> hypot(px - (x + vx * later), py - (y + vy * later - weight * later * later / 2)) - 0.36f
        else -> FAR
    }

    val hurts get() = kind >= Kind.SPARKER
    /** How far to its right something is still in the way. */
    val reach get() = if (kind == Kind.SPARKER) size else if (kind == Kind.PRESS) PRESS_HALF else 0.7f
}

/** What happened, for the picture and the sound. */
enum class What {
    CAP, WHISKER, FOAM, BUBBLE, MAGNET, MINT, SHAKEN, CRATE, SMASH, POP, WRECK, HOP, FLAP, FLIP, BLINK, SINK, LAND, WARN, CORK, AIM, BEAM,
    BOSS_COMES, THROW, FIRE, BOSS_HIT, BOSS_GONE, PLACE, MISSION, OUCH, GASP, PERFECT, GOOD, MISS, WIND,
}
class Event { var what = What.CAP; var x = 0f; var y = 0f; var n = 0 }

/** Rides. [suit] comes with a ride that is fully tuned. */
enum class Ride(val title: String, val how: String, val radius: Float) {
    BALL("Hamster Ball", "Tap to roll on the ceiling, tap again to come down.", 0.72f),
    STOMPER("Stomper", "Tap to hop. Hold to float.", 0.80f),
    COPTER("Pedal Copter", "Tap, tap, tap to climb.", 0.70f),
    SCOOTER("Turbo Scooter", "Tap to jump, and once more in the air.", 0.66f),
    BOOTH("Zip Booth", "Tap to zip to the arrow.", 0.72f),
    WHALE("Whale Balloon", "It floats up. Hold to dive.", 0.74f),
}
const val HERO_R = 0.40f

/** How the captain moves, on foot or in a ride. The scripted players try moves out on a copy. */
class Body {
    var y = 0f; var vy = 0f; var ride: Ride? = null
    /** On the ceiling in the ball. */
    var up = false
    /** Where the booth goes next, and how far along its way that is. */
    var mark = 4f; private var sway = 0f
    var jumps = 0
    private var was = false
    var onFloor = false; private set
    /** What the last step did, if there is something to hear. */
    var did: What? = null

    fun copy(b: Body) { y = b.y; vy = b.vy; ride = b.ride; up = b.up; mark = b.mark; sway = b.sway; jumps = b.jumps; was = b.was; onFloor = b.onFloor; did = null }
    val radius get() = ride?.radius ?: HERO_R
    val low get() = if (ride == null) 0.62f else ride!!.radius + 0.12f
    val high get() = CEILING - (if (ride == null) 0.60f else ride!!.radius + 0.12f)

    fun mount(r: Ride?) { ride = r; up = false; jumps = 0; was = true; vy = if (r == null) 5f else vy * 0.3f; sway = 0f }

    fun step(held: Boolean, d: Float, pull: Float = 1f) {
        val tap = held && !was; was = held; did = null
        when (ride) {
            null -> vy = (vy + (if (held) LIFT else -FALL * pull) * d).coerceIn(-10.5f, 9.5f)
            Ride.BALL -> { if (tap) { up = !up; did = What.FLIP }; vy = (vy + (if (up) 46f else -46f) * d).coerceIn(-14f, 14f) }
            Ride.STOMPER -> { if (tap && onFloor) { vy = 13.5f; did = What.HOP }; vy = max(vy - 27f * pull * d, if (held) -2.6f else -12f) }
            Ride.COPTER -> { if (tap) { vy = 7.4f; did = What.FLAP }; vy = max(vy - 21f * pull * d, -9.5f) }
            Ride.SCOOTER -> { if (onFloor) jumps = 0; if (tap && jumps < 2) { vy = 12.4f; jumps++; did = What.HOP }; vy = max(vy - (if (held && vy > 0) 25f else 38f) * pull * d, -14f) }
            Ride.BOOTH -> { sway += d * 2.7f; mark = CEILING / 2 - (CEILING / 2 - 1f) * cos(sway); vy = 0f; if (tap) { y = mark; did = What.BLINK } }
            Ride.WHALE -> { if (tap) did = What.SINK; vy = (vy + (if (held) -26f else 20f) * d).coerceIn(-8.5f, 7f) }
        }
        y += vy * d
        val before = onFloor; onFloor = false
        if (y <= low) { y = low; if (vy < -4f && !before && did == null) did = What.LAND; vy = max(vy, 0f); onFloor = true }
        if (y >= high) { y = high; vy = min(vy, 0f) }
    }

    companion object { const val LIFT = 30f; const val FALL = 25f }
}
