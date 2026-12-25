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
private const val BOOST_TRICKLE = 0.035f // of a tank per second
private const val EAT_BOOST = 0.2f
private const val EAT_REPAIR = 8f
private const val AIM_S = 0.4f           // an enemy must hold its jaw on the player this long, so braking hard dodges the bite
private const val MERCY_S = 0.5f         // after a bite, nobody else can bite the player for this long
private const val MAGNET_REACH = 9f
private const val MAGNET_PULL = 6f
private const val MAGNET_CYCLE_S = 4f    // pulls for the first part of each cycle, then rests
private const val MAGNET_ON_S = 2.2f
private const val TORCH_REACH = 7f
private const val TORCH_PER_S = 14f
private const val TORCH_CYCLE_S = 4f     // rests, glows, then blows flame
private const val TORCH_REST_S = 2f
private const val TORCH_GLOW_S = 0.8f
private const val CHARGE_EVERY_S = 2.4f
private const val CHARGE_FUSE_S = 1.3f
private const val CHARGE_DAMAGE = 14f
private const val DRUM_FUSE_S = 0.5f     // driving on at speed leaves the blast behind for the chasers
private const val DRUM_DAMAGE = 22f
private const val DRUM_RADIUS = 3.6f
private const val BURN_PER_S = 16f
private const val SLAG_DRAG = 0.5f
private const val SLAG_DAMAGE = 14f
private const val PUDDLE_S = 2f
private const val BARREL_DAMAGE = 14f
private const val BARREL_HOP = 10.5f
private const val POUR_DAMAGE = 24f
private const val TRAIN_DAMAGE = 24f
private const val TRAIN_TALL = 3.8f
private const val VENT_KICK = 12.5f
private const val SPARED_S = 0.8f
private const val HAZARD_VS_ENEMY = 1.5f
private const val FIXTURE_REACH = 24f
private const val CHASER_EDGE = 1.5f     // chasers are always this much faster than the player's machine
private const val BOSS_AT = 40f
private const val LEFT_BEHIND = 26f      // an enemy further back than this catches up off screen

enum class Phase { READY, PLAYING, PAUSED, WON, LOST }

/** Something the screen should show; the rules don't depend on them. */
enum class Effect { BITE, HURT, EATEN, BOOM, BOLT, FLIP, WRECKED, CHASER, MINE, CLANG, RAISE, SLAM, PART, BOSS_DOWN, FINISH, BURN, SPLASH, LOB, STEAM, HORN, CLANG_BACK }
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
    val boss = track.boss?.let { Boss.of(it, BOSS_AT, track) }
    val enemies = ArrayList<Machine>()
    val mines = ArrayList<Mine>()
    val drums = ArrayList<Drum>().apply { for (x in track.drums) add(Drum(x, track.groundY(x) - 0.6f)) }
    val shots = ArrayList<Shot>()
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
    private var lastBurn = 0f
    private val stages = Array(track.fixtures.size) { track.fixtures[it].stage(0f) }
    /** Hazards keep pace with the armour that upgrades add, but more slowly than enemies do. */
    private val harsh = 0.6f + 0.4f * track.toughness
    /** Mines can't be upgraded, so they grow with the enemies instead, past the first world. */
    private val mineScale = maxOf(1f, track.toughness * 0.6f)
    private val biteScale = minOf(track.toughness, 2f) + maxOf(0f, track.toughness - 2f) * 0.5f
    private var mercy = 0f
    private var nextWave = 0
    private var flipsSeen = 0

    val jawTip get() = player.worldX(player.spec.jawX, 0f)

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
            boost = minOf(1f, boost + player.spec.flipBoost)
            events += Event(Effect.FLIP, player.x, player.y)
        }

        var near = false
        for (e in enemies) {
            drive(e, dt)
            e.aim = if (e.reaches(player)) e.aim + dt else 0f
            if (player.reaches(e) && player.biteWait == 0f) {
                bite(player, e, if (boosting) player.spec.boostBite else 1f)
                if (!e.alive) eat(e)
            } else if (e.aim > AIM_S && e.biteWait == 0f && mercy == 0f) {
                bite(e, player, enemyBite)
                mercy = MERCY_S
            }
            if (abs(e.x - player.x - player.spec.jawX) < 4f && e.x > player.x) near = true
        }
        player.jawOpen += ((if (near) 1f else 0.25f) - player.jawOpen) * minOf(1f, 9 * dt)

        boss?.let { fight(it, dt) }
        stepHazards(dt)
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

    /** The boss blocks the way, and only gives when it is bitten while it is open. */
    private fun fight(boss: Boss, dt: Float) {
        boss.step(dt, this)
        val over = jawTip - boss.wallX
        if (over > 0f) { player.x -= over; player.vx = min(player.vx, boss.speed) }
        player.jawOpen = maxOf(player.jawOpen, if (boss.open && over > -4f) 0.9f else 0f)
        if (over < -0.4f || player.biteWait > 0f) return
        player.biteWait = player.spec.biteEvery
        player.snap = 1f
        if (!boss.open) { events += Event(Effect.CLANG, jawTip, player.y); return }
        val damage = player.spec.bite * if (boosting) player.spec.boostBite else 1f
        events += Event(Effect.BITE, jawTip, player.y, damage.toInt())
        if (boss.bitten(damage)) {
            events += Event(Effect.PART, jawTip + 1, boss.y - 2)
            boost = minOf(1f, boost + EAT_BOOST)
            if (boss.beaten) { bolts += boss.bolts; shots.clear(); events += Event(Effect.BOSS_DOWN, boss.x, boss.y, boss.bolts) }
            else track.waves.getOrNull(nextWave++)?.let(::spawn) // it calls for help each time it loses a part
        }
    }

    /** Hurts the player by [damage], eased for one who keeps losing. */
    fun harm(damage: Float) {
        val harm = damage * enemyBite
        player.armour -= harm
        player.hurt = 1f
        events += Event(Effect.HURT, jawTip, player.y, harm.toInt())
    }

    /** A pour, a blast or a train hits [m]. It is then spared for a moment, so one hit can't land twice. */
    private fun strike(m: Machine, damage: Float) {
        if (m.spared > 0f || !m.alive) return
        m.spared = SPARED_S
        if (m === player) harm(damage * harsh) else hurtEnemy(m, damage * HAZARD_VS_ENEMY)
    }

    private fun hurtEnemy(e: Machine, damage: Float) {
        if (!e.alive) return
        e.armour -= damage
        e.hurt = 1f
        if (!e.alive) scrap(e)
    }

    /** Standing in fire: a little harm all the time instead of one hit. */
    private fun burn(m: Machine, dt: Float) {
        if (m !== player) { hurtEnemy(m, BURN_PER_S * m.spec.heat * dt); return }
        player.armour -= BURN_PER_S * player.spec.heat * harsh * enemyBite * dt
        if (time - lastBurn > 0.25f) { lastBurn = time; events += Event(Effect.BURN, player.x, track.groundY(player.x)) }
    }

    private fun stepHazards(dt: Float) {
        for (i in 0..enemies.size) {
            val m = if (i == enemies.size) player else enemies[i]
            if (!m.airborne && track.patchAt(m.x)?.footing == Footing.SLAG) { m.vx -= m.vx * SLAG_DRAG * dt; burn(m, dt) }
        }
        for (i in track.fixtures.indices) stepFixture(i, track.fixtures[i])
        stepDrums(dt)
        stepShots(dt)
    }

    private fun stepFixture(i: Int, f: Fixture) {
        val stage = f.stage(time)
        val began = stage != stages[i]
        stages[i] = stage
        if (abs(f.x - player.x) > FIXTURE_REACH) return
        val ground = track.groundY(f.x)
        if (began) when {
            stage == Fixture.Stage.WARN -> events += Event(if (f.rig == Rig.CROSSING) Effect.HORN else Effect.RAISE, f.x, ground)
            stage == Fixture.Stage.ACT -> events += Event(if (f.rig == Rig.VENT) Effect.STEAM else if (f.rig == Rig.LADLE) Effect.LOB else Effect.SLAM, f.x, ground)
        }
        if (stage != Fixture.Stage.ACT) return
        for (k in 0..enemies.size) {
            val m = if (k == enemies.size) player else enemies[k]
            if (m.x + m.spec.jawX * 0.8f < f.x - f.rig.half || m.x + m.spec.tailX * 0.8f > f.x + f.rig.half) continue
            when (f.rig) {
                Rig.LADLE -> strike(m, POUR_DAMAGE * m.spec.heat)
                Rig.CROSSING -> if (m.y > ground - TRAIN_TALL && m.spared == 0f) {
                    strike(m, TRAIN_DAMAGE)
                    val back = m.x < f.x
                    m.vx = if (back) -7f else 9f; m.vy = -5f
                }
                Rig.VENT -> if (m.y > ground - 2.5f && m.vy > -6f) m.vy = -VENT_KICK
            }
        }
    }

    private fun stepDrums(dt: Float) {
        for (i in drums.indices.reversed()) {
            val d = drums[i]
            val fuse = d.fuse
            if (fuse == null) {
                if (d.x > player.x + player.spec.tailX && d.x < jawTip && player.y > d.y - 2.2f) d.fuse = DRUM_FUSE_S
            } else if (fuse > dt) d.fuse = fuse - dt
            else { drums.removeAt(i); blast(d.x, d.y, if (d.charge) CHARGE_DAMAGE else DRUM_DAMAGE, DRUM_RADIUS) }
        }
    }

    /** Fire that hurts everyone near it, and lights other drums. */
    private fun blast(x: Float, y: Float, damage: Float, radius: Float) {
        events += Event(Effect.BOOM, x, y)
        for (e in enemies) if (hypot(e.x - x, e.y - y) < radius) { strike(e, damage * 1.6f); e.vy -= 5f; e.spin -= 2f }
        if (hypot(player.x - x, player.y - y) < radius) { strike(player, damage); player.vy -= 3f }
        for (d in drums) if (d.fuse == null && abs(d.x - x) < radius + 1f) d.fuse = 0.2f
    }

    private fun stepShots(dt: Float) {
        for (i in shots.indices.reversed()) {
            val s = shots[i]
            s.age += dt
            val ground = track.groundY(s.x)
            val near = abs(s.x - player.x) < 1.9f && abs(s.y - player.y) < 1.7f
            if (!s.landed) {
                s.vy += Shot.GRAVITY * dt; s.x += s.vx * dt; s.y += s.vy * dt
            }
            val lands = !s.landed && s.vy > 0f && s.y >= ground - 0.3f
            val spent = when (s.load) {
                Shot.Load.SLAG -> {
                    if (lands) {
                        s.landed = true; s.age = 0f; s.y = ground
                        events += Event(Effect.SPLASH, s.x, ground)
                        if (near) strike(player, SLAG_DAMAGE * player.spec.heat)
                    } else if (s.landed && !player.airborne && abs(s.x - player.x) < 1.6f) burn(player, dt)
                    s.landed && s.age > PUDDLE_S
                }
                Shot.Load.BARREL -> {
                    if (lands) { s.y = ground - 0.3f; s.vy = -BARREL_HOP; events += Event(Effect.MINE, s.x, ground) }
                    if (near) { strike(player, BARREL_DAMAGE); events += Event(Effect.BOOM, s.x, s.y) }
                    near || s.x < player.x - 25f || s.age > 8f
                }
                Shot.Load.KEG -> stepKeg(s, lands, ground)
            }
            if (spent) shots.removeAt(i)
        }
    }

    private fun stepKeg(s: Shot, lands: Boolean, ground: Float): Boolean {
        val target = boss ?: return true
        if (s.batted) {
            if (s.x < target.wallX) return false
            (target as? Refiner)?.stun()
            events += Event(Effect.BOOM, s.x, s.y); events += Event(Effect.SLAM, s.x, s.y)
            return true
        }
        if (lands) { s.landed = true; s.age = 0f; s.y = ground - 0.5f; events += Event(Effect.MINE, s.x, ground) }
        if (s.landed && s.x < jawTip + 0.4f && s.x > player.x + player.spec.tailX && player.y > ground - 3f) {
            s.batted = true; s.landed = false
            val seconds = 0.6f
            s.vx = (target.wallX + 1 + target.speed * seconds - s.x) / seconds
            s.vy = (target.y - 3f - s.y) / seconds - Shot.GRAVITY * seconds / 2
            player.snap = 1f
            events += Event(Effect.CLANG_BACK, s.x, s.y)
        } else if (s.landed && s.age > Shot.KEG_FUSE_S) { blast(s.x, s.y, DRUM_DAMAGE, DRUM_RADIUS); return true }
        return false
    }

    private fun spawn(wave: Wave) {
        if (wave.kinds.any { !it.leads }) events += Event(Effect.CHASER, player.x, player.y)
        wave.kinds.forEachIndexed { i, kind ->
            val x = if (kind.leads) player.x + 24f else player.x - 15f - 5f * i
            val base = specOf(kind)
            val spec = base.copy(
                armour = base.armour * track.toughness,
                bite = base.bite * biteScale,
                topSpeed = if (kind.leads) base.topSpeed else maxOf(base.topSpeed, player.spec.topSpeed + CHASER_EDGE),
            )
            enemies += Machine(kind, spec, x, track).apply { vx = if (kind.leads) 7f else player.vx }
        }
    }

    /** Chasers aim to sit just behind the player; one that shot past eases off to drop back in. */
    private fun drive(e: Machine, dt: Float) {
        val lead = e.x - player.x
        if (!e.kind.leads && lead < -LEFT_BEHIND) {
            e.x = player.x - LEFT_BEHIND + 2f
            e.y = track.groundY(e.x) - e.spec.wheelR - AXLE_Y
            e.vx = player.vx; e.vy = 0f; e.angle = atan(track.slope(e.x)); e.spin = 0f
        }
        val want = when {
            e.kind.leads -> e.spec.topSpeed
            (e.kind == Kind.MAGNET || e.kind == Kind.TORCH) && lead in -6f..-3.5f -> player.vx // hangs back to do its work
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
        if (e.kind == Kind.TORCH) torch(e, -lead, dt)
        if (e.kind == Kind.SAPPER) {
            e.loadWait -= dt
            if (e.loadWait <= 0f && !e.airborne && lead > 0f) {
                e.loadWait = CHARGE_EVERY_S
                val x = e.x + e.spec.tailX - 0.4f
                drums += Drum(x, track.groundY(x) - 0.4f, CHARGE_FUSE_S, charge = true)
            }
        }
        val near = -lead in 0f..7f
        e.jawOpen += ((if (near) 1f else 0.2f) - e.jawOpen) * minOf(1f, 9 * dt)
    }

    private fun torch(e: Machine, gap: Float, dt: Float) {
        val t = time % TORCH_CYCLE_S
        val close = gap in 1f..TORCH_REACH && abs(e.y - player.y) < 2.2f
        e.lighting = t in TORCH_REST_S..TORCH_REST_S + TORCH_GLOW_S
        val fires = t > TORCH_REST_S + TORCH_GLOW_S
        if (fires && !e.firing && close) events += Event(Effect.STEAM, e.x, e.y)
        e.firing = fires
        if (!fires || !close) return
        player.armour -= TORCH_PER_S * player.spec.heat * biteScale * enemyBite * dt
        if (time - lastBurn > 0.25f) { lastBurn = time; events += Event(Effect.BURN, player.x - 1, player.y) }
    }

    private fun bite(by: Machine, prey: Machine, strength: Float) {
        prey.armour -= by.spec.bite * strength
        prey.hurt = 1f
        by.biteWait = by.spec.biteEvery
        by.snap = 1f
        val hx = by.worldX(by.spec.jawX, 0f); val hy = by.worldY(by.spec.jawX, 0f)
        prey.vx += 1.2f + by.spec.shove; prey.vy -= 1.2f + by.spec.shove * 0.2f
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
                hurtEnemy(e, MINE_DAMAGE * mineScale)
                e.vy -= 7f; e.vx -= 5f; e.spin -= 2.5f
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
