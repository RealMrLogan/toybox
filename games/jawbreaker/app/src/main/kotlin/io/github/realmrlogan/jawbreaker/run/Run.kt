package io.github.realmrlogan.jawbreaker.run

import kotlin.math.abs
import kotlin.math.atan
import kotlin.math.hypot
import kotlin.math.min

private const val MAX_MINES = 3
private const val MINE_REFILL_S = 9f
private const val MINE_DAMAGE = 45f
private const val MINE_RADIUS = 2.4f
private const val MINE_FUSE_S = 0.25f
private const val BOOST_BITE = 1.6f
private const val BOOST_TRICKLE = 0.035f // of a tank per second
private const val FLIP_BOOST = 0.5f
private const val EAT_BOOST = 0.2f
private const val EAT_REPAIR = 8f
private const val AIM_S = 0.4f           // an enemy must hold its jaw on the player this long, so braking hard dodges the bite
private const val MERCY_S = 0.5f         // after a bite, nobody else can bite the player for this long
private const val MAGNET_REACH = 9f
private const val MAGNET_PULL = 6f
private const val MAGNET_CYCLE_S = 4f    // pulls for the first part of each cycle, then rests
private const val MAGNET_ON_S = 2.2f
private const val CHASER_EDGE = 1.5f     // chasers are always this much faster than the player's machine
private const val BOSS_AT = 40f
private const val LEFT_BEHIND = 26f      // an enemy further back than this catches up off screen

enum class Phase { READY, PLAYING, PAUSED, WON, LOST }

/** Something the screen should show; the rules don't depend on them. */
enum class Effect { BITE, HURT, EATEN, BOOM, BOLT, FLIP, WRECKED, CHASER, MINE, CLANG, RAISE, SLAM, PISTON, BOSS_DOWN, FINISH }
class Event(val effect: Effect, val x: Float, val y: Float, val amount: Int = 0, val kind: Kind = Kind.BREAKER)

class Mine(val x: Float, var y: Float) { var age = 0f; var vy = 0f }

/** What the player is pressing right now. */
class Controls { var gas = false; var brake = false; var boost = false }

/**
 * One attempt at a track: pure rules, no Android types. Call [step] with a small fixed time step.
 * [enemyBite] scales what enemies do to the player, to help one who keeps losing.
 */
class Run(val track: Track, playerSpec: Spec, playerKind: Kind = Kind.BREAKER, private val enemyBite: Float = 1f) {
    val controls = Controls()
    val player = Machine(playerKind, playerSpec, 0f, track)
    val boss = if (track.hasBoss) Crusher(BOSS_AT, track) else null
    val enemies = ArrayList<Machine>()
    val mines = ArrayList<Mine>()
    val events = ArrayList<Event>() // the reader clears it
    val boltTaken = BooleanArray(track.boltX.size)

    var phase = Phase.READY; private set
    var bolts = 0; private set
    var eaten = 0; private set
    var boost = 1f; private set
    var boosting = false; private set
    var minesLeft = MAX_MINES; private set
    var mineRefill = 0f; private set
    var time = 0f; private set
    private var paid = 0
    private var mercy = 0f
    private var nextWave = 0
    private var flipsSeen = 0

    /** How far along the track, or how much of the boss is gone. */
    val progress get() = if (boss != null) 1 - boss.health else (player.x / track.finishX).coerceIn(0f, 1f)
    val over get() = phase == Phase.WON || phase == Phase.LOST

    /** Finish, eat enough, and finish with more than half the armour. */
    val stars get() = if (phase != Phase.WON) 0 else
        1 + (if (eaten >= track.eatTarget) 1 else 0) + (if (player.armour > player.spec.armour / 2) 1 else 0)

    fun start() { if (phase == Phase.READY || phase == Phase.PAUSED) phase = Phase.PLAYING }
    fun pause() { if (!over) phase = Phase.PAUSED }

    /** Bolts earned since the last call, so leaving mid-run keeps them and nothing is paid twice. */
    fun takeUnpaid() = (bolts - paid).also { paid = bolts }

    fun dropMine() {
        if (phase != Phase.PLAYING || minesLeft == 0) return
        minesLeft--
        mines += Mine(player.worldX(player.spec.tailX - 0.3f, 0f), player.worldY(player.spec.tailX - 0.3f, 0f))
        events += Event(Effect.MINE, player.x, player.y)
    }

    fun step(dt: Float) {
        if (phase != Phase.PLAYING) return
        time += dt
        mercy = maxOf(0f, mercy - dt)
        while (boss == null && nextWave < track.waves.size && player.x >= track.waves[nextWave].x) spawn(track.waves[nextWave++])

        boosting = controls.boost && boost > 0f
        boost = if (boosting) maxOf(0f, boost - dt / player.spec.boostSeconds) else minOf(1f, boost + BOOST_TRICKLE * dt)
        player.step(dt, if (controls.brake) -1f else if (controls.gas) 1f else 0f, boosting, track)
        if (player.x < -10f) { player.x = -10f; player.vx = maxOf(0f, player.vx) }
        if (player.flips > flipsSeen) {
            flipsSeen = player.flips
            boost = minOf(1f, boost + FLIP_BOOST)
            events += Event(Effect.FLIP, player.x, player.y)
        }

        var near = false
        for (e in enemies) {
            drive(e, dt)
            e.aim = if (e.reaches(player)) e.aim + dt else 0f
            if (player.reaches(e) && player.biteWait == 0f) {
                bite(player, e, if (boosting) BOOST_BITE else 1f)
                if (!e.alive) eat(e)
            } else if (e.aim > AIM_S && e.biteWait == 0f && mercy == 0f) {
                bite(e, player, enemyBite)
                mercy = MERCY_S
            }
            if (abs(e.x - player.x - player.spec.jawX) < 4f && e.x > player.x) near = true
        }
        player.jawOpen += ((if (near) 1f else 0.25f) - player.jawOpen) * minOf(1f, 9 * dt)

        boss?.let { fight(it, dt) }
        stepMines(dt)
        enemies.removeAll { !it.alive }
        pickUp()

        if (!player.alive) {
            phase = Phase.LOST
            events += Event(Effect.WRECKED, player.x, player.y)
        } else if (boss == null && player.x >= track.finishX || boss?.beaten == true) {
            phase = Phase.WON
            events += Event(Effect.FINISH, player.x, player.y)
        }
    }

    /** The boss blocks the way. Its press hurts when it falls and can only be bitten while it is stuck in the ground. */
    private fun fight(boss: Crusher, dt: Float) {
        val tip = { player.worldX(player.spec.jawX, 0f) }
        val before = boss.state
        boss.step(dt, tip(), track)
        if (boss.state != before) when (boss.state) {
            Crusher.State.RAISE -> events += Event(Effect.RAISE, boss.pressX, boss.pressY)
            Crusher.State.STUCK -> {
                events += Event(Effect.SLAM, boss.pressX, track.groundY(boss.pressX))
                if (tip() > boss.pressX - Crusher.PRESS_HALF) {
                    val harm = Crusher.SLAM_DAMAGE * enemyBite
                    player.armour -= harm
                    player.hurt = 1f; player.vx = -7f; player.vy = -4f
                    events += Event(Effect.HURT, tip(), player.y, harm.toInt())
                }
            }
            Crusher.State.MARCH -> {}
        }
        val over = tip() - boss.wallX
        if (over > 0f) { player.x -= over; player.vx = min(player.vx, boss.speed) }
        player.jawOpen = maxOf(player.jawOpen, if (boss.state == Crusher.State.STUCK && over > -4f) 0.9f else 0f)
        if (over < -0.4f || player.biteWait > 0f) return
        player.biteWait = player.spec.biteEvery
        player.snap = 1f
        if (boss.state != Crusher.State.STUCK) { events += Event(Effect.CLANG, tip(), player.y); return }
        val damage = player.spec.bite * if (boosting) BOOST_BITE else 1f
        events += Event(Effect.BITE, tip(), player.y, damage.toInt())
        if (boss.bitten(damage)) {
            events += Event(Effect.PISTON, boss.pressX, boss.pressY)
            boost = minOf(1f, boost + EAT_BOOST)
            if (boss.beaten) { bolts += Crusher.BOLTS; events += Event(Effect.BOSS_DOWN, boss.x, boss.y, Crusher.BOLTS) }
            else track.waves.getOrNull(nextWave++)?.let(::spawn) // it calls for help each time it loses a piston
        }
    }

    private fun spawn(wave: Wave) {
        if (wave.kinds.any { it != Kind.HAULER }) events += Event(Effect.CHASER, player.x, player.y)
        wave.kinds.forEachIndexed { i, kind ->
            // Haulers trundle along in front; everything else comes from behind.
            val x = if (kind == Kind.HAULER) player.x + 24f else player.x - 15f - 5f * i
            val base = specOf(kind)
            val spec = base.copy(
                armour = base.armour * track.toughness,
                bite = base.bite * track.toughness,
                topSpeed = if (kind == Kind.HAULER) base.topSpeed else maxOf(base.topSpeed, player.spec.topSpeed + CHASER_EDGE),
            )
            enemies += Machine(kind, spec, x, track).apply { vx = if (kind == Kind.HAULER) 7f else player.vx }
        }
    }

    /** Chasers aim to sit just behind the player; one that shot past eases off to drop back in. */
    private fun drive(e: Machine, dt: Float) {
        val lead = e.x - player.x
        if (e.kind != Kind.HAULER && lead < -LEFT_BEHIND) {
            e.x = player.x - LEFT_BEHIND + 2f
            e.y = track.groundY(e.x) - e.spec.wheelR - AXLE_Y
            e.vx = player.vx; e.vy = 0f; e.angle = atan(track.slope(e.x)); e.spin = 0f
        }
        val want = when {
            e.kind == Kind.HAULER -> e.spec.topSpeed
            e.kind == Kind.MAGNET && lead in -6f..-3.5f -> player.vx // hangs back and pulls
            lead > 5f -> player.vx - 3.5f
            lead < -9f -> maxOf(e.spec.topSpeed, player.vx + 5f)
            else -> e.spec.topSpeed
        }
        val throttle = if (e.airborne) {
            // Lean to match the slope below. Positive throttle lifts the nose, which lowers the angle.
            ((e.angle - atan(track.slope(e.x))) * 1.5f + e.spin * 0.6f).coerceIn(-1f, 1f)
        } else ((want - e.vx) * 0.6f).coerceIn(-0.7f, 1f)
        e.step(dt, throttle, false, track)
        if (!e.airborne && lead < -9f && e.vx < want) e.vx += 7f * dt // catch-up help, so nobody is simply outrun
        e.pulling = e.kind == Kind.MAGNET && -lead in 1.5f..MAGNET_REACH && !player.airborne && time % MAGNET_CYCLE_S < MAGNET_ON_S
        if (e.pulling) player.vx -= MAGNET_PULL * dt
        val near = -lead in 0f..7f
        e.jawOpen += ((if (near) 1f else 0.2f) - e.jawOpen) * minOf(1f, 9 * dt)
    }

    private fun bite(by: Machine, prey: Machine, strength: Float) {
        prey.armour -= by.spec.bite * strength
        prey.hurt = 1f
        by.biteWait = by.spec.biteEvery
        by.snap = 1f
        val hx = by.worldX(by.spec.jawX, 0f); val hy = by.worldY(by.spec.jawX, 0f)
        prey.vx += 1.2f; prey.vy -= 1.2f
        events += Event(if (prey === player) Effect.HURT else Effect.BITE, hx, hy, (by.spec.bite * strength).toInt())
    }

    private fun eat(e: Machine) {
        boost = minOf(1f, boost + EAT_BOOST)
        player.armour = minOf(player.spec.armour, player.armour + EAT_REPAIR)
        scrap(e)
    }

    private fun scrap(e: Machine) {
        eaten++
        bolts += e.spec.bolts
        events += Event(Effect.EATEN, e.x, e.y, e.spec.bolts, e.kind)
    }

    private fun stepMines(dt: Float) {
        if (minesLeft < MAX_MINES) {
            mineRefill += dt / MINE_REFILL_S
            if (mineRefill >= 1f) { mineRefill = 0f; minesLeft++ }
        }
        val it = mines.iterator()
        while (it.hasNext()) {
            val m = it.next()
            m.age += dt
            m.vy += 16f * dt
            m.y = minOf(track.groundY(m.x) - 0.2f, m.y + m.vy * dt)
            if (m.age < MINE_FUSE_S || enemies.none { e -> e.alive && hypot(e.x - m.x, e.y - m.y) < MINE_RADIUS }) continue
            for (e in enemies) if (e.alive && hypot(e.x - m.x, e.y - m.y) < MINE_RADIUS * 1.4f) {
                e.armour -= MINE_DAMAGE
                e.hurt = 1f
                e.vy -= 7f; e.vx -= 5f; e.spin -= 2.5f
                if (!e.alive) scrap(e)
            }
            events += Event(Effect.BOOM, m.x, m.y)
            it.remove()
        }
    }

    private fun pickUp() {
        for (i in boltTaken.indices) {
            if (boltTaken[i] || abs(track.boltX[i] - player.x) > 2.6f || abs(track.boltY[i] - player.y) > 1.9f) continue
            boltTaken[i] = true
            bolts++
            events += Event(Effect.BOLT, track.boltX[i], track.boltY[i], 1)
        }
    }
}
