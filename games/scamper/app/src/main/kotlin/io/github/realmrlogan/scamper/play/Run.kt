package io.github.realmrlogan.scamper.play

import kotlin.math.abs
import kotlin.math.roundToInt

enum class Phase { RUNNING, FINISHED, OUT }

/** Things worth a sound or a splash. */
enum class Event { LANE, BUMP, JUMP, BOUNCE, LAND, SLIDE, COIN, PICKUP, POP, HIT, FALL, SMASH, FINISH, OUT }

/** A trail's three stars, as bits. */
object Star {
    const val FLAG = 1
    const val COINS = 2
    const val CLEAN = 4
}

const val HEARTS = 3
const val SAFE_S = 1.5f           // blinking after a hit
const val SLIDE_S = 0.6f
const val MAGNET_S = 8f
const val COIN_SHARE = 0.8f       // of a trail's coins, for the star
const val GENTLE_PACE = 0.75f
private const val BUFFER_S = 0.2f // a swipe this early still counts
private const val EDGE_S = 0.08f  // running on over the edge of a gap
private const val SLOWED = 0.7f
private const val RECOVER_S = 2f
private const val STEP_S = 1 / 100f
private const val STEP_UP = 0.6f  // low enough on a ramp to join it from the side
private const val STANDING = 1.3f
private const val SLIDING = 0.7f
private const val LEAST_JUMP = 5.4f // metres: a slowed runner still clears a gap
private const val GLIDE = 2.2f      // metres a second
private const val DIVE = 20f
private const val PAD_REACH = 2f    // a jump onto a pad counts too

/** One run along a [course]. Plain rules with no drawing, so tests can play whole trails. With [helped] it starts in a bubble. */
class Run(val route: Route, val runner: Runner, val gentle: Boolean = false, seed: Int = route.trail?.seed ?: 0, helped: Boolean = false) {
    val course = Course(route, seed)

    var phase = Phase.RUNNING; private set
    /** Metres from the start. */
    var distance = 0f; private set
    /** From the middle of the path, and above it. */
    var x = 0f; private set
    var y = 0f; private set
    var lane = 1; private set
    var speed = route.speed(0f); private set
    var hearts = HEARTS; private set
    var hits = 0; private set
    var coins = 0; private set
    var safe = 0f; private set
    var magnet = 0f; private set
    var stampede = 0f; private set
    var shield = runner.shielded || helped; private set
    var slide = 0f; private set
    var airborne = false; private set
    /** Seconds since the flag or the last heart. */
    var sinceEnd = 0f; private set

    /** What has happened and not yet been heard. Whoever listens empties it. */
    val events = ArrayList<Event>()

    /** For [Runner.glides]: whether the finger is still down. */
    var holding = false

    private var fromX = 0f
    private var turning = 1f          // 0 to 1 through a change of lane
    private var climb = 0f            // vertical speed
    private var gravity = 0f
    private var slowed = 0f
    private var overEdge = 0f
    private var wantJump = 0f
    private var wantSlide = 0f
    private var firstObstacle = 0
    private var firstCoin = 0
    private var firstPickup = 0
    private var firstPad = 0
    private var bounced = false       // thrown up by a pad: no diving until landing
    private var rest = 0f

    val coinsOnTrail get() = course.coins.size
    val zone get() = route.zone(distance)
    val leaning get() = if (turning < 1f) laneX(lane) - fromX else 0f
    val rising get() = climb

    val stars: Int get() {
        if (route.trail == null || phase != Phase.FINISHED) return 0
        var won = Star.FLAG
        if (coins >= coinsForStar) won = won or Star.COINS
        if (hits == 0) won = won or Star.CLEAN
        return won
    }
    val coinsForStar get() = (coinsOnTrail * COIN_SHARE).roundToInt()

    // ---- Swipes

    fun turn(way: Int) {
        if (phase != Phase.RUNNING) return
        val to = lane + way
        if (to !in 0 until LANES || blocked(to)) { events += Event.BUMP; return }
        lane = to
        fromX = x
        turning = 0f
        events += Event.LANE
    }

    fun jump() { if (phase == Phase.RUNNING) { wantJump = BUFFER_S; wantSlide = 0f } }

    fun duck() { if (phase == Phase.RUNNING) { wantSlide = BUFFER_S; wantJump = 0f; if (airborne && !bounced) climb = -DIVE } }

    /** Whether a wall stands beside the runner on that side. Bumping into one costs nothing. */
    private fun blocked(to: Int) = (course.height(to, distance + speed * runner.laneS) ?: 0f) > y + STEP_UP

    // ---- Time

    fun step(dt: Float) {
        rest += dt * if (gentle) GENTLE_PACE else 1f
        while (rest >= STEP_S) { rest -= STEP_S; tick(STEP_S) }
    }

    private fun tick(dt: Float) {
        if (phase != Phase.RUNNING) { sinceEnd += dt; if (phase == Phase.FINISHED) jogOn(dt); return }
        course.reach(distance + VIEW)
        slowed = maxOf(0f, slowed - dt)
        safe = maxOf(0f, safe - dt)
        magnet = maxOf(0f, magnet - dt)
        slide = maxOf(0f, slide - dt)
        // A stampede never ends over a drop.
        if (stampede > 0f) stampede = maxOf(if (course.height(lane, distance) == null) dt else 0f, stampede - dt)
        speed = route.speed(distance) * (1f - (1f - SLOWED) * slowed / RECOVER_S)
        distance += speed * dt
        moveAcross(dt)
        moveUp(dt)
        bounce()
        collect(dt)
        meet()
        if (phase == Phase.RUNNING && distance >= route.length) { phase = Phase.FINISHED; slide = 0f; events += Event.FINISH }
    }

    /** Past the flag: slows to a stop. */
    private fun jogOn(dt: Float) {
        speed = maxOf(0f, speed - 6f * dt)
        distance += speed * dt
        moveAcross(dt)
        moveUp(dt)
    }

    private fun moveAcross(dt: Float) {
        if (turning >= 1f) return
        turning = minOf(1f, turning + dt / runner.laneS)
        val t = turning * (2 - turning)
        x = fromX + (laneX(lane) - fromX) * t
    }

    private fun moveUp(dt: Float) {
        wantJump -= dt
        wantSlide -= dt
        val floor = course.height(nearestLane(), distance) ?: if (stampede > 0f) 0f else null
        if (airborne) {
            climb -= gravity * dt
            if (runner.glides && holding && climb < -GLIDE && climb > -DIVE / 2) climb = -GLIDE
            y += climb * dt
            if (floor != null && y <= floor && climb <= 0f) land(floor)
            else if (floor == null && y <= 0f && climb <= 0f) fall()
        } else if (floor == null) {
            overEdge += dt
            if (overEdge > EDGE_S) fall()
        } else {
            overEdge = 0f
            if (floor < y - 0.05f) { airborne = true; climb = 0f; gravity = 8 * runner.jumpH / (runner.jumpS * runner.jumpS) } // off the end of a wall
            else y = floor
        }
        if (airborne) return
        if (wantJump > 0f) {
            wantJump = 0f; slide = 0f
            leap(runner.jumpH, maxOf(runner.jumpS, LEAST_JUMP / speed))
            events += Event.JUMP
        } else if (wantSlide > 0f) {
            wantSlide = 0f
            slide = SLIDE_S
            events += Event.SLIDE
        }
    }

    private fun bounce() {
        while (firstPad < course.pads.size && course.pads[firstPad].at < distance - 1f) firstPad++
        val pad = course.pads.getOrNull(firstPad)?.takeIf { it.at < distance + 0.5f } ?: return
        for (p in listOfNotNull(pad, course.pads.getOrNull(firstPad + 1)?.takeIf { it.at == pad.at })) {
            if (p.used || abs(laneX(p.lane) - x) > 1.1f || y > PAD_REACH) continue
            p.used = true
            bounced = true
            slide = 0f
            leap(BOUNCE_H, 2 * BOUNCE_BEFORE / speed)
            events += Event.BOUNCE
        }
    }

    private fun leap(height: Float, seconds: Float) {
        airborne = true
        overEdge = 0f
        climb = 4 * height / seconds
        gravity = 8 * height / (seconds * seconds)
    }

    private fun land(floor: Float) {
        y = floor
        airborne = false
        bounced = false
        overEdge = 0f
        events += Event.LAND
    }

    private fun fall() {
        y = 0f
        bounced = false
        leap(1.2f, maxOf(0.6f, (TILE + 1f) / speed)) // straight back out, and over the rest of the gap
        if (safe > 0f) return
        events += Event.FALL
        lose()
    }

    private fun nearestLane() = (x / LANE_W + 1).roundToInt().coerceIn(0, LANES - 1)

    private fun collect(dt: Float) {
        val reach = runner.reach
        while (firstCoin < course.coins.size && course.coins[firstCoin].at < distance - 3f) firstCoin++
        for (i in firstCoin until course.coins.size) {
            val c = course.coins[i]
            val ahead = c.at - distance
            if (ahead > MAGNET_REACH) break
            if (c.taken) continue
            val near = abs(ahead) < 0.8f && abs(laneX(c.lane) - x) < reach && abs(c.y - (y + 0.6f)) < 1.1f + (reach - 0.9f)
            if (c.pull > 0f || (magnet > 0f && ahead > -1f && ahead < MAGNET_PULL)) c.pull += dt / PULL_S
            if (near || c.pull >= 1f) { c.taken = true; coins++; events += Event.COIN }
        }
        while (firstPickup < course.pickups.size && course.pickups[firstPickup].at < distance - 3f) firstPickup++
        for (i in firstPickup until course.pickups.size) {
            val p = course.pickups[i]
            if (p.at - distance > 1f) break
            if (p.taken || abs(p.at - distance) > 0.9f || abs(laneX(p.lane) - x) > 1.1f || abs(p.y - (y + 0.6f)) > 1.4f) continue
            p.taken = true
            events += Event.PICKUP
            when (powerOf(p)) {
                Power.MAGNET -> magnet = MAGNET_S
                Power.SHIELD -> shield = true
                Power.STAMPEDE -> stampede = runner.stampedeS
                Power.HEART -> hearts++
            }
        }
    }

    /** What [p] gives: a heart is a magnet instead for anyone who has them all. */
    fun powerOf(p: Pickup) = if (p.power == Power.HEART && (hearts == HEARTS || gentle)) Power.MAGNET else p.power

    private fun meet() {
        while (firstObstacle < course.obstacles.size && course.obstacles[firstObstacle].at < distance - 4f) firstObstacle++
        for (i in firstObstacle until course.obstacles.size) {
            val o = course.obstacles[i]
            if (o.at - distance > 4f) break
            if (o.smashed || o.hit || !touches(o)) continue
            if (stampede > 0f) { o.smashed = true; events += Event.SMASH; continue }
            if (safe > 0f) continue
            o.hit = true
            if (o.kind == Kind.BOULDER) o.smashed = true
            if (shield) { shield = false; safe = SAFE_S; events += Event.POP; continue }
            events += Event.HIT
            lose()
            if (phase != Phase.RUNNING) return
        }
    }

    /** Kinder than it looks: every box is a little smaller than what is drawn. */
    private fun touches(o: Obstacle): Boolean {
        val deep = if (o.kind == Kind.BOULDER) 0.9f else 0.6f
        if (abs(o.place(distance) - distance) > deep) return false
        if (!o.wide && abs(o.x(distance) - x) > 0.95f) return false
        val tall = if (slide > 0f && !airborne) SLIDING else STANDING
        return when (o.kind) {
            Kind.LOW -> y < 0.6f
            Kind.HIGH -> y + tall > 1.05f && y < 2.4f
            Kind.TALL, Kind.PENGUIN -> y < 2.4f
            Kind.BOULDER -> y < 1.5f
        }
    }

    private fun lose() {
        hits++
        safe = SAFE_S
        slowed = RECOVER_S
        if (gentle) return
        hearts--
        if (hearts == 0) { phase = Phase.OUT; slide = 0f; events += Event.OUT }
    }

    companion object {
        const val VIEW = 100f          // how far ahead the course is laid
        private const val MAGNET_PULL = 7f
        private const val PULL_S = 0.25f
        private const val MAGNET_REACH = 8f
    }
}
