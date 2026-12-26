package io.github.realmrlogan.jawbreaker.run

import kotlin.math.abs
import kotlin.math.atan
import kotlin.math.hypot
import kotlin.math.min

private const val MINE_DAMAGE = 45f
private const val MINE_RADIUS = 2.4f
private const val MINE_FUSE_S = 0.25f
private const val BOOST_TRICKLE = 0.035f // of a tank per second
private const val EAT_BOOST = 0.2f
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
private const val HOP_KICK = 10.5f
private const val SPRING_KICK = 13.5f
private const val SHOCK_REACH = 9f
private const val SHOCK_DAMAGE = 38f
private const val SHOCK_S = 1.6f         // how long shocked hunters can't bite
private const val SHIELD_S = 3f
private const val REVERSE_AFTER_S = 0.45f // the brake only backs up after a stop, so braking for a chaser never does
private const val GATE_ARMOUR = 60f
private const val GATE_BOLTS = 12
private const val RAM_SPEED = 14f        // fast enough to burst through scrap
private const val WATER_DRAG = 0.9f
private const val ANCHOR_DAMAGE = 22f
private const val ROCKET_DAMAGE = 24f
private const val ROCK_DAMAGE = 16f
private const val METEOR_EVERY_S = 2.6f
private const val SHRED_DAMAGE = 24f
private const val SHRED_START = -26f
private const val SHRED_GAP = 8.5f       // it catches up fast until it is this near
private const val LEAP_EVERY_S = 3.2f
private const val DRONE_CYCLE_S = 5f     // follows overhead, then swoops in front
private const val DRONE_LOW_S = 2.2f
private const val ICICLE_DAMAGE = 16f
private const val CHILL_S = 2f
private const val COIL_DAMAGE = 20f
private const val BOLT_DAMAGE = 32f
private const val SNOW_DAMAGE = 18f
private const val RAIL_FILLS = 0.55f     // of a tank per second
private const val WIND_PUSH = 5f
private const val ZAP_CYCLE_S = 4.6f     // rests, crackles, then zaps once
private const val ZAP_WARN_S = 1f
private const val ZAP_SHOWS_S = 0.25f
private const val ZAP_REACH = 6.5f
private const val ZAP_DAMAGE = 7f
private const val ZAP_STEALS = 0.35f
private const val SAW_SPEED = 13f        // faster than the player by this much
private const val SAW_DAMAGE = 42f
private const val SAW_S = 1.5f
private const val FIX_SHARE = 0.3f
private const val CRASH_SHARE = 0.22f    // of all its armour, each time the player's machine comes down on its roof
private const val POWER_BITE = 2f
private const val MAGNET_SCOOP = 9f
private const val CANISTER_FIXES = 0.35f
private const val HUNTER_STING = 0.75f    // turned down as players lost too much armour to other machines
private const val LATE_STING = 0.45f      // how much of the toughness past 2 goes into bites; the rest is only armour
private const val SOFT_ARMOUR = 0.8f      // of what ordinary hunters used to have, so that most are gone in a few bites
private const val RAMPAGE_MEALS = 3
private const val RAMPAGE_S = 6f
private const val RAMPAGE_BITE = 2.5f
private const val RAMPAGE_HIDE = 0.5f      // of what hunters do to a player on a rampage
private const val RIVAL = 1.4f
private const val RIVAL_ARMOUR = 2.5f
private const val RIVAL_BITE = 1.3f
private const val RIVAL_WORLD = 1          // the first world they turn up in
private const val HAZARD_STING = 1.5f     // hazards can be seen coming, so not looking costs more than meeting a hunter does
private const val LOOP_BOLTS = 10
private const val SPARE_SHIELD_S = 2.5f
private const val GIANT = 1.75f
private const val GIANT_ARMOUR = 420f
private const val GOLD_ARMOUR = 130f
private const val GOLD_SPEED = 0.88f     // of the player's own top speed
private const val SLAG_BELOW = 8f
private const val SLAG_RISE = 0.92f      // metres a second
private const val SLAG_FAR = 11f
private const val SLAG_HURRY = 3.2f
private const val LEFT_BEHIND = 26f      // an enemy further back than this catches up off screen

enum class Phase { READY, PLAYING, PAUSED, WAITING, WON, LOST }

/** Something the screen should show; the rules don't depend on them. */
enum class Effect { BITE, HURT, EATEN, BOOM, BOLT, FLIP, WRECKED, CHASER, MINE, CLANG, RAISE, SLAM, PART, BOSS_DOWN, /** Too late, or not enough of what was asked for. */ MISSED, FINISH, GEAR, SHOCK, SHIELD, SPRING, GATE, SHRED, BURN, SPLASH, LOB, STEAM, HORN, CLANG_BACK, PLATED, CHILL, ZAP, SAW, FIX, SNOW, THORNS, CRASH, POWER, LOOP, CREAK, REVIVE, RAMPAGE, RIVAL }
class Event(val effect: Effect, val x: Float, val y: Float, val amount: Int = 0, val kind: Kind = Kind.BREAKER)

class Mine(val x: Float, var y: Float) { var age = 0f; var vy = 0f }

/** A heap of scrap in the way. */
class Gate(val x: Float, var armour: Float)

/** What the player is pressing right now. */
class Controls { var gas = false; var brake = false; var boost = false }

/**
 * One attempt at a track: pure rules, no Android types. Call [step] with a small fixed time step.
 * [enemyBite] scales what enemies do to the player, to help one who keeps losing.
 */
class Run(
    val track: Track, playerSpec: Spec, playerKind: Kind = Kind.BREAKER, private val enemyBite: Float = 1f,
    val gadget: Gadget = Gadget.MINES, /** How well the gadget is built, from 0 to 5. */ private val gadgetLevel: Int = 0,
) {
    val controls = Controls()
    /** How many goes the gadget holds. */
    val slots = gadget.charges + playerSpec.charges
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
    var charges = slots; private set
    var refill = 0f; private set
    /** Seconds that nothing can hurt the player. */
    var shield = 0f; private set
    val gates = ArrayList<Gate>().apply { for (x in track.gates) add(Gate(x, GATE_ARMOUR * (0.5f + track.toughness / 2))) }
    /** Which golden gears have been picked up in this run. */
    val gears = BooleanArray(track.gearX.size)
    /** Metres driven so far. */
    val distance get() = player.x.toInt().coerceAtLeast(0)
    /** The front of the shredder. */
    var shredX = SHRED_START; private set
    private var stopped = 0f
    private var meteorWait = 4f
    var time = 0f; private set
    private var paid = 0
    private var lastBurn = 0f
    /** Counted for the jobs board. */
    var smashed = 0; private set
    var gadgetsUsed = 0; private set
    /** The wind right now, from -1 (in the face) to 1. */
    var gust = 0f; private set
    private val aim = track.aim
    private val stages = Array(track.fixtures.size) { track.fixtures[it].stage(0f) }
    /** Hazards keep pace with the armour that upgrades add, but more slowly than enemies do. */
    private val harsh = (0.6f + 0.4f * track.toughness) * if (track.boss == null) HAZARD_STING else 1f
    /** Mines can't be upgraded, so they grow with the enemies instead, past the first world. */
    private val mineScale = maxOf(1f, track.toughness * 0.6f)
    /** Overdrive is for players who want all of it. */
    private val sting = if (track.overdrive) 1f else HUNTER_STING
    /** What everything a hunter does to the player is multiplied with. */
    private fun biteScale(toughness: Float) = (minOf(toughness, 2f) + maxOf(0f, toughness - 2f) * LATE_STING) * sting
    private var mercy = 0f
    private var nextWave = 0
    private var flipsSeen = 0
    private var crashesSeen = 0
    private var loopsSeen = 0
    /** Seconds left of each [Power], by its place in the list. */
    val powers = FloatArray(Power.entries.size)
    val canisterTaken = BooleanArray(track.canisters.size)
    private fun has(power: Power) = powers[power.ordinal] > 0f
    /** What the player's jaw does right now, next to its plain bite. */
    private var spares = playerSpec.spare
    private val strength get() = (if (boosting) player.spec.boostBite else 1f) * if (has(Power.BITE)) POWER_BITE else 1f

    /** Every hunter eaten builds up to a rampage, which tears through hunters but does nothing extra to a boss. From 0 to 1. */
    var rage = 0f; private set
    /** Whether the player is on a rampage now; [rage] then runs down. */
    var rampaging = false; private set
    /** One big hunter late on a track that is worth going after. */
    var rival: Machine? = null; private set
    val rivalX = if (track.boss != null || aim.goal.roams || aim.goal.hasPrize || track.theme.ordinal < RIVAL_WORLD) Float.MAX_VALUE else track.finishX * 0.6f

    val jawTip get() = player.worldX(player.spec.jawX, 0f)

    /** How far along the track, or how much of the boss is gone. */
    val progress get() = when {
        boss != null -> 1 - boss.health
        prize != null -> 1 - (prize!!.armour / prize!!.spec.armour).coerceIn(0f, 1f)
        aim.goal == Goal.HUNT -> eaten / aim.need.toFloat()
        aim.goal == Goal.SURVIVE -> time / aim.clock
        else -> player.x / track.finishX
    }.coerceIn(0f, 1f)
    val over get() = phase == Phase.WON || phase == Phase.LOST

    /** The gold hauler to catch or the giant to beat, once it is there. */
    var prize: Machine? = null; private set
    /** Bolts picked up off the road, which is what a bolt rush counts. */
    var picked = 0; private set
    val tricks get() = player.flips + player.loops
    /** Seconds left on the clock; only for a goal that has one. */
    val clockLeft get() = maxOf(0f, aim.clock - time)
    /** What the goal counts, and how many of them earn the second star. */
    val count get() = when (aim.goal) { Goal.STUNT -> tricks; Goal.COLLECT -> picked; else -> eaten }
    val countTarget get() = if (aim.goal == Goal.FINISH) track.eatTarget else aim.need
    /** The surface of the rising slag on a climb. */
    var slagY = Float.MAX_VALUE; private set

    /** Earns the second star; see [Goal.star]. */
    val mastered get() = when (aim.goal) {
        Goal.RACE -> clockLeft > aim.clock * 0.2f
        Goal.HUNT -> clockLeft > aim.clock * 0.25f
        Goal.CHASE -> clockLeft > aim.clock * 0.5f
        Goal.DUEL -> clockLeft > 0f
        Goal.COLLECT -> picked >= aim.need * 4 / 3
        else -> count >= countTarget
    }

    /** One for the goal, one for doing it well, and one for finishing with more than half the armour. */
    val stars get() = if (phase != Phase.WON) 0 else 1 + (if (mastered) 1 else 0) + (if (player.armour > player.spec.armour / 2) 1 else 0)

    /** Whether the goal is met, or missed for good. */
    private fun verdict(): Phase? {
        if (!player.alive) return Phase.LOST
        if (boss != null) return if (boss.beaten) Phase.WON else null
        val there = player.x >= track.finishX
        val late = aim.clock > 0f && time >= aim.clock
        return when (aim.goal) {
            Goal.FINISH, Goal.CLIMB, Goal.STUNT -> if (there) Phase.WON else null
            Goal.RACE -> if (there) Phase.WON else if (late) Phase.LOST else null
            Goal.HUNT -> if (eaten >= aim.need) Phase.WON else if (late || there) Phase.LOST else null
            Goal.COLLECT -> if (there) (if (picked >= aim.need) Phase.WON else Phase.LOST) else null
            Goal.SURVIVE -> if (late || there) Phase.WON else null
            Goal.CHASE -> if (prize?.alive == false) Phase.WON else if (late || there) Phase.LOST else null
            Goal.DUEL -> if (prize?.alive == false) Phase.WON else if (there) Phase.LOST else null
        }
    }

    fun start() { if (phase == Phase.READY || phase == Phase.PAUSED || phase == Phase.WAITING) phase = Phase.PLAYING }
    /** Leaves the pause card, but waits for a pedal, so that nobody is caught with their thumbs in the air. */
    fun resume() { if (phase == Phase.PAUSED) phase = if (time == 0f) Phase.READY else Phase.WAITING }
    fun pause() { if (!over) phase = Phase.PAUSED }

    /** Bolts earned since the last call, so leaving mid-run keeps them and nothing is paid twice. */
    fun takeUnpaid() = (bolts - paid).also { paid = bolts }

    /** Uses the gadget, whatever it is. */
    fun useGadget() {
        if (phase != Phase.PLAYING || charges == 0) return
        when (gadget) {
            Gadget.MINES -> dropMine()
            Gadget.SPRINGS -> {
                if (player.airborne) return // keeps its charge
                player.vy = minOf(player.vy, 0f) - HOP_KICK
                events += Event(Effect.SPRING, player.x, player.y + 1)
            }
            Gadget.SHOCK -> {
                for (at in enemies.indices) { val e = enemies[at]; if (hypot(e.x - player.x, e.y - player.y) >= SHOCK_REACH) continue
                    hurtEnemy(e, SHOCK_DAMAGE * mineScale * (1 + 0.1f * gadgetLevel))
                    e.biteWait = SHOCK_S; e.aim = 0f; e.vx -= 4f; e.vy -= 3f
                }
                events += Event(Effect.SHOCK, player.x, player.y)
            }
            Gadget.SHIELD -> { shield = SHIELD_S; events += Event(Effect.SHIELD, player.x, player.y) }
            Gadget.SAW -> {
                shots += Shot(Shot.Load.SAW, jawTip + 0.4f, player.y, maxOf(player.vx, 0f) + SAW_SPEED, 0f)
                events += Event(Effect.SAW, jawTip, player.y)
            }
            Gadget.FIX -> {
                if (player.armour > player.spec.armour * 0.98f) return // keeps its charge
                player.armour = minOf(player.spec.armour, player.armour + player.spec.armour * (FIX_SHARE + 0.04f * gadgetLevel))
                events += Event(Effect.FIX, player.x, player.y)
            }
        }
        gadgetsUsed++
        charges--
    }

    /** What the pedals ask of the wheels. Boost drives on its own on the ground, so one thumb can do both. */
    private fun throttle(dt: Float): Float {
        stopped = if (controls.brake && player.vx < 0.5f && !player.airborne) stopped + dt else 0f
        return when {
            controls.brake && player.airborne -> -1f
            controls.brake -> if (player.vx > 0.5f || stopped > REVERSE_AFTER_S) -1f else 0f
            controls.gas -> 1f
            controls.boost && !player.airborne -> 1f
            else -> 0f
        }
    }

    private fun dropMine() {
        mines += Mine(player.worldX(player.spec.tailX - 0.3f, 0f), player.worldY(player.spec.tailX - 0.3f, 0f))
        events += Event(Effect.MINE, player.x, player.y)
    }

    fun step(dt: Float) {
        if (phase != Phase.PLAYING) return
        time += dt
        mercy = maxOf(0f, mercy - dt)
        sendWaves(dt)

        shield = maxOf(0f, shield - dt)
        for (i in powers.indices) powers[i] = maxOf(0f, powers[i] - dt)
        if (rampaging) { rage -= dt / RAMPAGE_S; if (rage <= 0f) { rage = 0f; rampaging = false } }
        if (has(Power.TURBO)) boost = 1f
        boosting = controls.boost && boost > 0f
        boost = if (boosting) maxOf(0f, boost - dt / player.spec.boostSeconds) else minOf(1f, boost + BOOST_TRICKLE * player.spec.boostRefill * dt)
        gust = track.gust(time)
        if (gust != 0f) player.vx += gust * WIND_PUSH * (if (player.airborne) 1.3f else 1f) * dt
        player.step(dt, throttle(dt), boosting, track)
        if (player.x < -10f) { player.x = -10f; player.vx = maxOf(0f, player.vx) }
        if (player.flips > flipsSeen) {
            flipsSeen = player.flips
            boost = minOf(1f, boost + player.spec.flipBoost)
            mend(player.spec.armour * player.spec.flipFix)
            events += Event(Effect.FLIP, player.x, player.y)
        }
        if (player.loops > loopsSeen) {
            loopsSeen = player.loops
            boost = minOf(1f, boost + player.spec.flipBoost)
            mend(player.spec.armour * player.spec.flipFix)
            earn(LOOP_BOLTS)
            events += Event(Effect.LOOP, player.x, player.y, LOOP_BOLTS)
        }
        if (player.crashes > crashesSeen) {
            crashesSeen = player.crashes
            crash()
        }
        for (at in track.decks.indices) { val d = track.decks[at]; if (d.weak) strain(d, dt) }

        var near = false
        for (at in enemies.indices) { val e = enemies[at]
            drive(e, dt)
            e.aim = if (e.reaches(player)) e.aim + dt else 0f
            if (player.reaches(e) && player.biteWait == 0f) {
                if (e.kind == Kind.PLOUGH && !boosting && !rampaging && !player.airborne) {
                    player.biteWait = player.spec.biteEvery; player.snap = 1f
                    events += Event(Effect.PLATED, jawTip, player.y)
                    continue
                }
                bite(player, e, if (rampaging) strength * RAMPAGE_BITE else strength)
                if (!e.alive) eat(e)
            } else if (e.aim > AIM_S && e.biteWait == 0f && mercy == 0f) {
                bite(e, player, if (rampaging) enemyBite * RAMPAGE_HIDE else enemyBite)
                if (player.spec.spikes > 0f && e.alive) { hurtEnemy(e, player.spec.spikes * mineScale); events += Event(Effect.THORNS, e.x, e.y) }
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
        if (track.shredder > 0f) shred(dt)

        if (aim.goal == Goal.CLIMB) riseSlag(dt)

        if (!player.alive && spares > 0) { // a spare engine coughs into life
            spares--
            player.armour = player.spec.armour / 2; shield = SPARE_SHIELD_S
            events += Event(Effect.REVIVE, player.x, player.y)
        }

        phase = verdict() ?: return
        events += Event(if (phase == Phase.WON) Effect.FINISH else if (player.alive) Effect.MISSED else Effect.WRECKED, player.x, player.y)
    }

    /** Hunters wait at their places along the road. On a road that only goes on until the goal is met, they keep coming instead. */
    private fun sendWaves(dt: Float) {
        if (boss != null) return
        if (aim.goal.hasPrize && prize == null) prize = prizeOf(aim.goal).also(enemies::add)
        if (rival == null && player.x >= rivalX) rival = bigOne().also { enemies += it; events += Event(Effect.RIVAL, it.x, it.y) }
        if (!aim.goal.roams) {
            while (nextWave < track.waves.size && player.x >= track.waves[nextWave].x) spawn(track.waves[nextWave++])
            return
        }
        lull += dt
        val crowd = if (aim.goal.hasPrize) 2 else 3
        if (lull < (if (aim.goal.hasPrize) 14f else 7f) && (aim.goal.hasPrize || enemies.isNotEmpty()) || enemies.size > crowd) return
        lull = 0f
        spawn(track.waves[nextWave++ % track.waves.size])
    }
    private var lull = 3f

    private fun prizeOf(goal: Goal): Machine {
        val tough = track.toughness
        val duel = goal == Goal.DUEL
        val kind = if (duel) Trail.giant(track.theme) else Kind.HAULER
        val base = specOf(kind)
        val spec = if (duel) base.grown(GIANT).copy(armour = GIANT_ARMOUR * tough * (if (kind == Kind.RAM || kind == Kind.LEAPER || kind == Kind.NIPPER) 1.7f else 1f), bite = base.bite * biteScale(tough) * 1.3f, topSpeed = if (kind.leads) player.spec.topSpeed * 0.65f else player.spec.topSpeed + CHASER_EDGE)
            else base.copy(armour = GOLD_ARMOUR * tough, bite = base.bite * biteScale(tough), topSpeed = player.spec.topSpeed * GOLD_SPEED, pull = base.pull + 6f, bolts = 80)
        return Machine(kind, spec.copy(bolts = if (duel) 120 else 80), if (kind.leads) player.x + 26f else player.x - 16f, track)
    }

    private fun bigOne(): Machine {
        val kind = Trail.giant(track.theme); val base = specOf(kind); val tough = track.toughness
        return Machine(kind, base.grown(RIVAL).copy(
            armour = base.armour * tough * RIVAL_ARMOUR, bite = base.bite * biteScale(tough) * RIVAL_BITE, bolts = base.bolts * 3,
            topSpeed = if (kind.leads) player.spec.topSpeed * 0.65f else maxOf(base.topSpeed, player.spec.topSpeed + CHASER_EDGE),
        ), if (kind.leads || track.shredder > 0f) player.x + 26f else player.x - 16f, track).apply { vx = if (kind.leads || track.shredder > 0f) 7f else player.vx }
    }

    /** Molten metal fills the shaft from below, and hurries when it has fallen far behind. */
    private fun riseSlag(dt: Float) {
        if (slagY == Float.MAX_VALUE) slagY = track.groundY(0f) + SLAG_BELOW
        val behind = slagY - player.y
        slagY -= (if (behind > SLAG_FAR) SLAG_HURRY else SLAG_RISE) * dt
        for (at in enemies.indices) { val e = enemies[at]; if (e.y > slagY) hurtEnemy(e, 999f) }
        if (player.y + 0.6f > slagY) { burn(player, dt * 1.6f); player.vx -= player.vx * SLAG_DRAG * dt }
    }

    /** The boss blocks the way, and only gives when it is bitten while it is open. */
    private fun fight(boss: Boss, dt: Float) {
        boss.step(dt, this)
        val over = jawTip - boss.wallX
        if (over > 0f) { player.x -= over; player.vx = min(player.vx, boss.speed) }
        player.jawOpen = maxOf(player.jawOpen, if (boss.open && over > -4f) 0.9f else 0f)
        if (!boss.touchedBy(this) || player.biteWait > 0f) return
        player.biteWait = player.spec.biteEvery
        player.snap = 1f
        if (!boss.open) { events += Event(Effect.CLANG, jawTip, player.y); return }
        land(boss, player.spec.bite * strength * player.spec.bossBite)
    }

    private fun land(boss: Boss, damage: Float) {
        events += Event(Effect.BITE, jawTip, player.y, damage.toInt())
        if (boss.bitten(damage)) {
            events += Event(Effect.PART, jawTip + 1, boss.y - 2)
            boost = minOf(1f, boost + EAT_BOOST)
            if (boss.beaten) { earn(boss.bolts); shots.clear(); events += Event(Effect.BOSS_DOWN, boss.x, boss.y, boss.bolts) }
            else track.waves.getOrNull(nextWave++)?.let(::spawn) // it calls for help each time it loses a part
        }
    }

    /** Landing on the roof costs a share of the armour. Padding softens it. */
    private fun crash() {
        val shielded = shield > 0f
        harm(player.spec.armour * CRASH_SHARE * player.spec.roof * (1 - player.spec.padding))
        if (!shielded) events += Event(Effect.CRASH, player.x, player.y)
    }

    /** A weak road gives way a moment after the first machine drives onto it. */
    private fun strain(d: Deck, dt: Float) {
        if (d.strain == 0f && player.deck !== d || d.strain > 3f) return
        if (d.strain == 0f) events += Event(Effect.CREAK, player.x, d.at(player.x))
        d.strain += dt
    }

    private var crumbs = 0f // what is left of a bolt when a share is added
    private fun earn(amount: Int) {
        crumbs += (if (has(Power.BOLTS)) amount * 2 else amount) * player.spec.rich
        bolts += crumbs.toInt(); crumbs -= crumbs.toInt()
    }
    private fun mend(amount: Float) { player.armour = minOf(player.spec.armour, player.armour + amount) }

    /** Hurts the player by [damage], eased for one who keeps losing. */
    fun harm(damage: Float) {
        if (shield > 0f) { events += Event(Effect.CLANG_BACK, jawTip, player.y); return }
        val harm = damage * enemyBite
        player.armour -= harm
        player.hurt = 1f
        events += Event(Effect.HURT, jawTip, player.y, harm.toInt())
    }

    /** A pour, a blast or a train hits [m]. It is then spared for a moment, so one hit can't land twice. */
    private fun strike(m: Machine, damage: Float) {
        if (m.spared > 0f || !m.alive) return
        m.spared = SPARED_S
        if (m === player) harm(damage * harsh * (1 - m.spec.padding)) else hurtEnemy(m, damage * HAZARD_VS_ENEMY)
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
        if (shield > 0f) return
        player.armour -= BURN_PER_S * player.spec.heat * harsh * (1 - player.spec.padding) * enemyBite * dt
        if (time - lastBurn > 0.25f) { lastBurn = time; events += Event(Effect.BURN, player.x, track.groundY(player.x)) }
    }

    private fun stepHazards(dt: Float) {
        for (i in 0..enemies.size) {
            val m = if (i == enemies.size) player else enemies[i]
            if (m.airborne || m.deck != null) continue
            when (track.patchAt(m.x)?.footing) {
                Footing.SLAG -> { m.vx -= m.vx * SLAG_DRAG * dt; burn(m, dt) }
                Footing.RAIL -> if (m === player) boost = minOf(1f, boost + RAIL_FILLS * dt)
                Footing.WATER -> m.vx -= m.vx * WATER_DRAG * dt
                else -> {}
            }
        }
        for (i in track.fixtures.indices) stepFixture(i, track.fixtures[i])
        for (at in track.springs.indices) for (i in 0..enemies.size) {
            val s = track.springs[at]; val m = if (i == enemies.size) player else enemies[i]
            if (abs(m.x - s.x) > 1.3f || m.airborne || m.deck !== s.deck || m.kind == Kind.DRONE) continue
            m.vy = -SPRING_KICK
            if (m === player) events += Event(Effect.SPRING, s.x, s.y(track))
        }
        for (i in gates.indices.reversed()) stepGate(gates[i])
        if (track.meteors) {
            meteorWait -= dt
            if (meteorWait <= 0f && player.x < track.finishX - 20f) {
                meteorWait = METEOR_EVERY_S
                val toX = player.x + player.vx * 1.3f
                shots += Shot.lob(Shot.Load.ROCK, toX + 9f, track.groundY(toX) - 13f, toX, 1.3f, track)
            }
        }
        stepDrums(dt)
        stepShots(dt)
    }

    /** Scrap stops the player until it is eaten away, or bursts when it is rammed at speed. */
    private fun stepGate(g: Gate) {
        val over = jawTip - (g.x - 0.9f)
        if (g.armour > 0f) { // a saw may have cut it already
            if (over < 0f || player.x > g.x + 1.5f || player.y < track.groundY(g.x) - 3.6f) return
            if (player.vx > RAM_SPEED || boosting) g.armour = 0f
            else {
                player.x -= over; player.vx = min(player.vx, 0f)
                if (player.biteWait == 0f) {
                    g.armour -= player.spec.bite
                    player.biteWait = player.spec.biteEvery; player.snap = 1f
                    events += Event(Effect.BITE, jawTip, player.y)
                }
            }
        }
        if (g.armour > 0f) return
        gates.remove(g)
        smashed++
        earn(GATE_BOLTS)
        events += Event(Effect.GATE, g.x, track.groundY(g.x) - 1.2f, GATE_BOLTS)
    }

    /** The shredder rolls after the player, and closes in on one who is ahead so that it stays in sight. */
    private fun shred(dt: Float) {
        val gap = player.x - shredX
        shredX += player.spec.topSpeed * track.shredder * (if (gap > SHRED_GAP) 1.7f else 1f) * dt
        for (at in enemies.indices) { val e = enemies[at]; if (e.x < shredX + 1.5f) hurtEnemy(e, 999f) }
        if (player.x + player.spec.tailX > shredX) return
        if (player.spared == 0f) { player.spared = SPARED_S; harm(SHRED_DAMAGE * harsh); events += Event(Effect.SHRED, shredX, player.y) }
        player.x = maxOf(player.x, shredX - player.spec.tailX)
        player.vx = maxOf(player.vx, player.spec.topSpeed * 1.25f); player.vy = -4f
    }

    private fun stepFixture(i: Int, f: Fixture) {
        val stage = f.stage(time)
        val began = stage != stages[i]
        stages[i] = stage
        if (abs(f.x - player.x) > FIXTURE_REACH) return
        val ground = track.groundY(f.x)
        if (began) when {
            stage == Fixture.Stage.WARN -> events += Event(if (f.rig == Rig.CROSSING) Effect.HORN else Effect.RAISE, f.x, ground)
            stage == Fixture.Stage.ACT -> events += Event(when (f.rig) { Rig.VENT, Rig.ROCKET -> Effect.STEAM; Rig.ICICLE -> Effect.CHILL; Rig.COIL -> Effect.ZAP; Rig.LADLE, Rig.ANCHOR -> Effect.LOB; Rig.CROSSING -> Effect.SLAM }, f.x, ground)
        }
        if (stage != Fixture.Stage.ACT) return
        for (k in 0..enemies.size) {
            val m = if (k == enemies.size) player else enemies[k]
            if (m.x + m.spec.jawX * 0.8f < f.x - f.rig.half || m.x + m.spec.tailX * 0.8f > f.x + f.rig.half) continue
            when (f.rig) {
                Rig.ANCHOR -> if (m.y > ground - 3.6f && m.spared == 0f) { strike(m, ANCHOR_DAMAGE); m.vx = -6f; m.vy = -6f }
                Rig.ROCKET -> if (m.y > ground - 6f && m.spared == 0f) { strike(m, ROCKET_DAMAGE * m.spec.heat); m.vy = -VENT_KICK }
                Rig.LADLE -> strike(m, POUR_DAMAGE * m.spec.heat)
                Rig.CROSSING -> if (m.y > ground - TRAIN_TALL && m.spared == 0f) {
                    strike(m, TRAIN_DAMAGE)
                    val back = m.x < f.x
                    m.vx = if (back) -7f else 9f; m.vy = -5f
                }
                Rig.ICICLE -> if (m.deck == null && m.spared == 0f) { strike(m, ICICLE_DAMAGE); chill(m, CHILL_S) }
                Rig.COIL -> if (m.y > ground - 4f && m.spared == 0f) { strike(m, COIL_DAMAGE); if (m === player) drain() }
                Rig.VENT -> if (m.y > ground - 2.5f && m.vy > -6f) m.vy = -VENT_KICK
            }
        }
    }

    private fun chill(m: Machine, seconds: Float) { if (m !== player || shield == 0f) m.chill = seconds }

    /** Electricity takes boost as well, unless the shield is up. */
    private fun drain() { if (shield == 0f) boost = maxOf(0f, boost - ZAP_STEALS) }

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
        for (at in enemies.indices) { val e = enemies[at]; if (hypot(e.x - x, e.y - y) < radius) { strike(e, damage * 1.6f); e.vy -= 5f; e.spin -= 2f } }
        if (hypot(player.x - x, player.y - y) < radius) { strike(player, damage); player.vy -= 3f }
        for (at in drums.indices) { val d = drums[at]; if (d.fuse == null && abs(d.x - x) < radius + 1f) d.fuse = 0.2f }
    }

    private fun stepShots(dt: Float) {
        for (i in shots.indices.reversed()) {
            val s = shots.getOrNull(i) ?: continue // a beaten boss clears them all
            s.age += dt
            val ground = track.groundY(s.x)
            val near = abs(s.x - player.x) < 1.9f && abs(s.y - player.y) < 1.7f
            if (s.load.flies && !s.landed) {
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
                Shot.Load.ROCK -> {
                    if (lands) {
                        events += Event(Effect.SPLASH, s.x, ground)
                        if (near) strike(player, ROCK_DAMAGE)
                        for (at in enemies.indices) { val e = enemies[at]; if (abs(e.x - s.x) < 1.9f) strike(e, ROCK_DAMAGE) }
                    }
                    lands
                }
                Shot.Load.KEG -> stepKeg(s, lands, ground)
                Shot.Load.SNOWBALL, Shot.Load.SPARK -> stepRolling(s, ground, dt)
                Shot.Load.BOLT -> stepBolt(s, near)
                Shot.Load.SAW -> stepSaw(s, ground, dt)
            }
            if (spent && i < shots.size) shots.removeAt(i)
        }
    }

    /** Rolls along the ground and grows. */
    private fun stepRolling(s: Shot, ground: Float, dt: Float): Boolean {
        val radius = Shot.snowRadius(s.age)
        s.x += s.vx * dt; s.y = track.groundY(s.x) - radius
        if (jawTip < s.x - radius || player.x + player.spec.tailX > s.x + radius || player.y < ground - 2 * radius - 0.6f) return s.x < player.x - 25f
        val live = s.load == Shot.Load.SPARK
        events += Event(if (live) Effect.ZAP else Effect.SNOW, s.x, s.y)
        if (boosting) smashed++ else {
            strike(player, if (live) BOLT_DAMAGE else SNOW_DAMAGE)
            if (live) drain() else chill(player, CHILL_S / 2)
        }
        player.snap = 1f
        return true
    }

    private fun stepBolt(s: Shot, near: Boolean): Boolean {
        if (!s.landed && s.age >= Shot.BOLT_S) {
            s.landed = true
            events += Event(Effect.ZAP, s.x, s.y)
            if (near || abs(s.x - player.x) < 1.9f && player.y > s.y - 4f) { strike(player, BOLT_DAMAGE); drain() }
        }
        return s.age > Shot.BOLT_S + Shot.BOLT_FADES_S
    }

    /** Skims the road, cutting each hunter and heap of scrap once, until it hits a boss. */
    private fun stepSaw(s: Shot, ground: Float, dt: Float): Boolean {
        s.x += s.vx * dt
        s.y += (minOf(ground, track.floorY(s.x, s.y)) - 0.9f - s.y) * 0.15f
        val damage = SAW_DAMAGE * mineScale * (1 + 0.1f * gadgetLevel)
        for (at in enemies.indices) { val e = enemies[at]; if (e.sawn !== s && hypot(e.x - s.x, e.y - s.y) < 2f) { e.sawn = s; hurtEnemy(e, damage); events += Event(Effect.BITE, s.x, s.y) } }
        for (at in gates.indices) { val g = gates[at]; if (abs(g.x - s.x) < 0.8f) g.armour = 0f }
        if (boss != null && s.x > boss.wallX) {
            if (boss.open) land(boss, damage) else events += Event(Effect.CLANG, s.x, s.y)
            return true
        }
        return s.age > SAW_S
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
            // Nobody can come from behind when the shredder is there: they wait ahead and fall back.
            val x = if (kind.leads || track.shredder > 0f) player.x + 24f + 4f * i * track.shredder else player.x - 15f - 5f * i
            val base = specOf(kind)
            val tough = if (wave.toughness > 0f) wave.toughness else track.toughness
            val spec = base.copy(
                armour = base.armour * tough * if (track.overdrive) 1f else SOFT_ARMOUR,
                bite = base.bite * biteScale(tough),
                topSpeed = if (kind.leads) player.spec.topSpeed * 0.65f else maxOf(base.topSpeed, player.spec.topSpeed + CHASER_EDGE),
            )
            enemies += Machine(kind, spec, x, track).apply { vx = if (kind.leads || track.shredder > 0f) 7f else player.vx }
        }
    }

    /** Chasers aim to sit just behind the player; one that shot past eases off to drop back in. */
    private fun drive(e: Machine, dt: Float) {
        if (e.kind == Kind.DRONE) { fly(e, dt); return }
        val lead = e.x - player.x
        if (!e.kind.leads && lead < -LEFT_BEHIND) {
            e.x = player.x - LEFT_BEHIND + 2f
            e.y = track.floorY(e.x, player.y - 1f) - e.spec.wheelR - e.spec.axle
            e.vx = player.vx; e.vy = 0f; e.angle = 0f; e.spin = 0f
        }
        val want = when {
            e.kind.leads -> e.spec.topSpeed
            (e.kind == Kind.MAGNET || e.kind == Kind.TORCH || e.kind == Kind.ZAPPER) && lead in -6f..-3.5f -> player.vx // hangs back to do its work
            lead > 5f -> player.vx - 3.5f
            lead < -9f -> maxOf(e.spec.topSpeed, player.vx + 5f)
            else -> e.spec.topSpeed
        }
        if (gust != 0f) e.vx += gust * WIND_PUSH * 0.5f * dt
        val throttle = if (e.airborne) {
            // Lean to match the slope below. Positive throttle lifts the nose, which lowers the angle.
            ((e.angle - atan(track.slope(e.x))) * 1.5f + e.spin * 0.6f).coerceIn(-1f, 1f)
        } else ((want - e.vx) * 0.6f).coerceIn(-0.7f, 1f)
        e.step(dt, throttle, false, track)
        if (!e.airborne && lead < -9f && e.vx < want) e.vx += 7f * dt // catch-up help, so nobody is simply outrun
        e.pulling = e.kind == Kind.MAGNET && -lead in 1.5f..MAGNET_REACH && !player.airborne && time % MAGNET_CYCLE_S < MAGNET_ON_S
        if (e.pulling) player.vx -= MAGNET_PULL * dt
        if (e.kind == Kind.LEAPER) {
            e.trickWait -= dt
            if (e.trickWait <= 0f && lead in -9f..-3f && !e.airborne) { // over the player's roof, to land in front
                e.trickWait = LEAP_EVERY_S
                e.vy = -9.5f; e.vx = player.vx + 7f
                events += Event(Effect.SPRING, e.x, e.y)
            }
        }
        if (e.kind == Kind.TORCH) torch(e, -lead, dt)
        if (e.kind == Kind.ZAPPER) zapper(e, -lead)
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

    /** A drone keeps overhead, then swoops down in front of the player, where it can be bitten. */
    private fun fly(e: Machine, dt: Float) {
        val low = (time + e.trickWait) % DRONE_CYCLE_S < DRONE_LOW_S
        val toX = player.x + if (low) player.spec.jawX + 1.6f else -1f
        val floor = track.groundY(e.x)
        val toY = if (low) minOf(player.y - 0.2f, floor - 1f) else floor - 5.2f
        e.vx += (player.vx + (toX - e.x) * 2.2f - e.vx) * minOf(1f, 5 * dt)
        e.vy += ((toY - e.y) * 3.2f - e.vy) * minOf(1f, 5 * dt)
        e.x += e.vx * dt; e.y += e.vy * dt
        if (e.x < player.x - LEFT_BEHIND) e.x = player.x - LEFT_BEHIND
        e.angle = ((e.vx - player.vx) * 0.04f).coerceIn(-0.4f, 0.4f)
        e.hover(dt)
        // Drops a rock from up there now and then.
        e.loadWait -= dt
        if (!low && e.loadWait <= 0f && abs(e.x - player.x) < 3f) {
            e.loadWait = 3.5f
            shots += Shot(Shot.Load.ROCK, e.x, e.y + 0.8f, player.vx, 0f).apply { mark = e.x + player.vx * 0.75f }
        }
    }

    private fun torch(e: Machine, gap: Float, dt: Float) {
        val t = time % TORCH_CYCLE_S
        val close = gap in 1f..TORCH_REACH && abs(e.y - player.y) < 2.2f
        e.lighting = t in TORCH_REST_S..TORCH_REST_S + TORCH_GLOW_S
        val fires = t > TORCH_REST_S + TORCH_GLOW_S
        if (fires && !e.firing && close) events += Event(Effect.STEAM, e.x, e.y)
        e.firing = fires
        if (!fires || !close || shield > 0f) return
        player.armour -= TORCH_PER_S * player.spec.heat * biteScale(track.toughness) * enemyBite * dt
        if (time - lastBurn > 0.25f) { lastBurn = time; events += Event(Effect.BURN, player.x - 1, player.y) }
    }

    /** Crackles for a moment, then steals boost from a player who is still near. */
    private fun zapper(e: Machine, gap: Float) {
        val t = time % ZAP_CYCLE_S - (ZAP_CYCLE_S - ZAP_WARN_S - ZAP_SHOWS_S)
        e.lighting = t in 0f..ZAP_WARN_S
        val fires = t > ZAP_WARN_S
        if (fires && !e.firing && gap in -3f..ZAP_REACH && abs(e.y - player.y) < 2.6f && e.biteWait < 1f) {
            strike(player, ZAP_DAMAGE * sting); drain()
            events += Event(Effect.ZAP, player.x - 1, player.y)
            e.firing = true
        }
        if (!fires) e.firing = false
    }

    private fun bite(by: Machine, prey: Machine, strength: Float) {
        if (prey === player && shield > 0f) { by.biteWait = by.spec.biteEvery; events += Event(Effect.CLANG_BACK, by.x, by.y); return }
        prey.armour -= by.spec.bite * strength
        prey.hurt = 1f
        by.biteWait = by.spec.biteEvery
        by.snap = 1f
        val hx = by.worldX(by.spec.jawX, 0f); val hy = by.worldY(by.spec.jawX, 0f)
        prey.vx += 1.2f + by.spec.shove; prey.vy -= 1.2f + by.spec.shove * 0.2f
        events += Event(if (prey === player) Effect.HURT else Effect.BITE, hx, hy, (by.spec.bite * strength).toInt())
    }

    private fun eat(e: Machine) {
        boost = minOf(1f, boost + player.spec.mealBoost)
        mend(player.spec.repair)
        if (player.spec.frenzy > 0f) powers[Power.BITE.ordinal] = maxOf(powers[Power.BITE.ordinal], player.spec.frenzy)
        scrap(e)
        if (player.spec.thunder > 0f && nearEnemy(player.x, player.y, SHOCK_REACH)) {
            for (at in enemies.indices) { val o = enemies[at]; if (o.alive && hypot(o.x - player.x, o.y - player.y) < SHOCK_REACH) { hurtEnemy(o, player.spec.thunder * mineScale); o.biteWait = 1f } }
            events += Event(Effect.SHOCK, player.x, player.y)
        }
    }

    private fun scrap(e: Machine) {
        eaten++
        earn(e.spec.bolts)
        events += Event(Effect.EATEN, e.x, e.y, e.spec.bolts, e.kind)
        if (rampaging) return
        rage += if (e === rival) 1f else 1f / RAMPAGE_MEALS
        if (rage > 0.99f) { rage = 1f; rampaging = true; boost = 1f; events += Event(Effect.RAMPAGE, player.x, player.y) }
    }

    private fun nearEnemy(x: Float, y: Float, reach: Float): Boolean {
        for (at in enemies.indices) { val e = enemies[at]; if (e.alive && hypot(e.x - x, e.y - y) < reach) return true }
        return false
    }

    private fun stepMines(dt: Float) {
        if (charges < slots) {
            refill += dt / gadget.refillS * (1 + 0.15f * gadgetLevel)
            if (refill >= 1f) { refill = 0f; charges++ }
        }
        var i = 0
        while (i < mines.size) {
            val m = mines[i++]
            m.age += dt
            m.vy += 16f * dt
            m.y = minOf(track.floorY(m.x, m.y) - 0.2f, m.y + m.vy * dt)
            if (m.age < MINE_FUSE_S || !nearEnemy(m.x, m.y, MINE_RADIUS)) continue
            for (at in enemies.indices) { val e = enemies[at]; if (!e.alive || hypot(e.x - m.x, e.y - m.y) >= MINE_RADIUS * 1.4f) continue
                hurtEnemy(e, MINE_DAMAGE * mineScale * (1 + 0.1f * gadgetLevel))
                e.vy -= 7f; e.vx -= 5f; e.spin -= 2.5f
            }
            events += Event(Effect.BOOM, m.x, m.y)
            mines.removeAt(--i)
        }
    }

    private fun pickUp() {
        for (i in gears.indices) {
            if (gears[i] || abs(track.gearX[i] - player.x) > 2.4f || abs(track.gearY[i] - player.y) > 2f) continue
            gears[i] = true
            events += Event(Effect.GEAR, track.gearX[i], track.gearY[i], i)
        }
        for (i in canisterTaken.indices) {
            val c = track.canisters[i]
            if (canisterTaken[i] || abs(c.x - player.x) > 2.2f || abs(c.y - player.y) > 1.9f) continue
            canisterTaken[i] = true
            use(c)
        }
        val reach = if (has(Power.MAGNET)) maxOf(MAGNET_SCOOP, player.spec.scoop) else player.spec.scoop
        for (i in boltTaken.indices) {
            if (boltTaken[i] || abs(track.boltX[i] - player.x) > reach || abs(track.boltY[i] - player.y) > reach - 0.7f) continue
            boltTaken[i] = true
            picked++
            earn(1)
            events += Event(Effect.BOLT, track.boltX[i], track.boltY[i], 1)
        }
    }

    private fun use(c: Canister) {
        powers[c.power.ordinal] = c.power.seconds * player.spec.longer
        when (c.power) {
            Power.FIX -> player.armour = minOf(player.spec.armour, player.armour + player.spec.armour * CANISTER_FIXES)
            Power.SHIELD -> shield = maxOf(shield, c.power.seconds * player.spec.longer)
            Power.TURBO -> boost = 1f
            else -> {}
        }
        events += Event(Effect.POWER, c.x, c.y, c.power.ordinal)
    }
}
