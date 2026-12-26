package io.github.realmrlogan.sandyclaws.play

import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.sqrt
import org.dyn4j.dynamics.Body
import org.dyn4j.dynamics.contact.Contact
import org.dyn4j.dynamics.contact.ContactConstraint
import org.dyn4j.dynamics.contact.SolvedContact
import org.dyn4j.dynamics.joint.RevoluteJoint
import org.dyn4j.geometry.Geometry
import org.dyn4j.geometry.MassType
import org.dyn4j.geometry.Vector2
import org.dyn4j.world.ContactCollisionData
import org.dyn4j.world.World
import org.dyn4j.world.listener.ContactListenerAdapter

// All tuning is in metres and seconds, so it plays the same on every screen.
const val VIEW_W = 16.0       // the part of the beach every screen shows
const val VIEW_H = 10.0
const val SLING_X = 2.8       // where the shell rests in the slingshot
const val SLING_Y = 2.15
const val SHELL_R = 0.4
const val SMALL_SHELL_R = 0.26
const val PULL_MAX = 1.7      // how far back the shell can be pulled
private const val PULL_MIN = 0.3 // letting go closer than this cancels the throw
const val THROW_SPEED = 15.0  // m/s at a full pull
const val GRAVITY = 11.0
const val STEP = 1 / 60.0

private const val SHELL_DENSITY = 3.0
private const val BALLOON_DENSITY = 1.0
private const val COCONUT_DENSITY = 4.5
private const val SOFT_DENSITY = 0.6 // crabs and starfish
private const val BALL_DENSITY = 0.35
const val CRAB_W = 1.0
const val CRAB_H = 0.72

// Powers.
private const val POWER_FROM_S = 0.12f   // a tap this soon after letting go is an accident
private const val SPLIT_RAD = 0.2        // angle between a scallop's three small shells
private const val DASH_SPEED = 19.0
private const val DASH_S = 0.7f          // how long a drill whelk ignores gravity
private const val DRILL_VS_WOOD = 4.0
const val SPLASH_R = 1.7
private const val DROP_SPEED = 14.0
private const val COCONUT_VS_STONE = 4.0 // when dropped
const val GUST_R = 3.0
private const val GUST = 10.0            // N·s or so on something right beside the conch

/**
 * How things break. Knocks are contact impulses in N·s: what goes over [floor] wears a piece down, and [toughness] of
 * it in total breaks it. Resting weight stays under the floor, so a standing castle never wears down by itself.
 */
private enum class Strength(val floor: Double, val toughness: Double) {
    SAND(2.5, 3.5),
    SOGGY(0.32, 1.1), // low enough that the weight of about two blocks crushes it
    WOOD(3.5, 9.0),
    GLASS(1.6, 0.8),
    STONE(6.0, 40.0),
}

private const val CRAB_BUMP = 1.4        // a knock that shakes a crab loose
private const val BUMP_REST_S = 0.35f    // one crash can't use up both of a bucket crab's bumps

private const val SETTLE_MAX_S = 6f      // the next shell loads by now, even if something still wobbles
private const val SETTLE_MIN_S = 0.6f
private const val WIN_LINGER_S = 1.5f    // after the last crab: time to see the crash, and for the starfish to fall
private const val SIGN_SWING = 1.4       // radians each way: up to the arm it hangs from, not over it
private const val SIGN_DAMPING = 1.6
private const val STILL_SPEED = 0.08
private const val CALM_S = 0.1f          // something about to fall stands still for a moment too
const val HELP_AFTER = 3                 // failed tries before the aiming dots show the whole flight

enum class Phase { AIMING, FLYING, WON, LOST }

/** Something that moves. The view draws it between its last two poses. */
class Thing internal constructor(val kind: Kind, internal val body: Body) {
    /** Blocks only: 1 whole, 0 broken. */
    var health = 1.0; internal set
    /** Sand only: soaked by a water balloon. */
    var soggy = false; internal set
    /** Crabs only: knocks left before it runs off. */
    var bumps = (kind as? Critter)?.crab?.bumps ?: 0; internal set

    internal var knock = 0.0        // hardest knock this step
    internal var byShell = false    // a shell touched it this step
    internal var by: Ammo? = null   // the hardest knock came from this, using its power
    internal var powered = false    // shells only: its power is at work, until it touches something
    internal var touched = false    // shells only: has hit something, so the wind has let go of it
    internal var bumpRest = 0f
    private var baseY = body.worldCenter.y
    private var x0 = 0.0
    private var y0 = 0.0
    private var a0 = 0.0

    // The middle, without making a Vector2 for it as body.worldCenter does: these are asked for all the time.
    internal val midX get() = body.transform.getTransformedX(body.localCenter)
    internal val midY get() = body.transform.getTransformedY(body.localCenter)

    init { remember() }

    internal fun remember() { x0 = midX; y0 = midY; a0 = body.transform.rotationAngle }

    /** Landed on something, more than its own height below where it began. */
    internal val fell get() = knock > 0 && baseY - midY > kind.h
    internal fun restFrom() { baseY = body.worldCenter.y }

    /** Centre and turn, [t] of the way (0..1) from the previous step to the current one. */
    fun x(t: Double) = x0 + (midX - x0) * t
    fun y(t: Double) = y0 + (midY - y0) * t
    fun angle(t: Double): Double {
        var turn = body.transform.rotationAngle - a0
        if (turn > Math.PI) turn -= 2 * Math.PI else if (turn < -Math.PI) turn += 2 * Math.PI
        return a0 + turn * t
    }
}

/** What the view and the sounds show but the rules don't care about. */
interface PlayEvents {
    fun thrown(ammo: Ammo) {}
    fun power(shell: Thing) {}
    fun splash(x: Double, y: Double) {}
    fun gust(x: Double, y: Double) {}
    fun tideCameIn() {}
    fun boing(ball: Thing) {}
    fun thud(strength: Double) {}
    fun cracked(block: Thing) {}
    fun broke(block: Thing) {}
    fun lostHat(crab: Thing) {}
    fun popped(crab: Thing) {}
    fun gotStar(star: Thing) {}
    fun shellGone(shell: Thing) {}
}

private object Nobody : PlayEvents

/**
 * One try at a level: pure simulation, no Android types, the same result for the same throws.
 * The castle only moves while a shell is flying, so it can't wobble or fall before the first throw.
 */
class Play(val level: Level, private val failedTries: Int = 0, private val events: PlayEvents = Nobody) {
    private val world = World<Body>().apply { setGravity(0.0, -GRAVITY) }
    private val live = mutableListOf<Thing>()
    /** Everything on the beach now, shells in flight included. */
    val things: List<Thing> get() = live

    var phase = Phase.AIMING; private set
    var thrown = 0; private set
    val throwsLeft get() = level.throws.size - thrown
    /** What sits in the slingshot, or null when there is nothing left to throw. */
    val loaded get() = level.throws.getOrNull(thrown)
    var crabsLeft = level.crabs; private set
    var gotStar = false; private set

    var pullX = 0.0; private set
    var pullY = 0.0; private set
    val pull get() = hypot(pullX, pullY)
    val willThrow get() = phase == Phase.AIMING && pull >= PULL_MIN

    private var spare = 0.0 // time not yet simulated
    var sinceThrow = 0f; private set
    private var sinceClear = 0f
    private var calm = 0f // how long nothing has moved
    private var flying: Thing? = null // the thrown shell, until it touches something or uses its power
    private var dash = 0f
    /** How deep the sea stands over the sand, in metres. */
    var water = 0.0; private set
    private var tideIn = false // it comes in once after every throw
    /** How far between the last two steps the picture is, 0..1. */
    val blend get() = spare / STEP

    init {
        val sand = Body()
        sand.addFixture(Geometry.createRectangle(60.0, 2.0), 1.0, 0.8, 0.0)
        sand.translate(VIEW_W / 2, -1.0)
        sand.setMass(MassType.INFINITE)
        world.addBody(sand)
        for (s in level.spots) {
            val t = Thing(s.kind, body(s.kind, s.x, s.y + s.kind.h / 2))
            add(t)
            // A sign swings from the arm of its post as if on a stiff rope. The post is only drawn.
            if (s.isSign) world.addJoint(RevoluteJoint(sand, t.body, Vector2(s.x, SIGN_POST_H)).apply { setLimitsEnabled(-SIGN_SWING, SIGN_SWING) })
        }
        for (t in live) t.body.isAtRest = true
        world.addContactListener(Knocks())
    }

    // ---- The player's moves ----

    /** Moves the shell in the slingshot to ([dx], [dy]) from its rest, no further than the elastic goes. */
    fun pullTo(dx: Double, dy: Double) {
        if (phase != Phase.AIMING) return
        val d = hypot(dx, dy)
        val k = if (d > PULL_MAX) PULL_MAX / d else 1.0
        pullX = dx * k; pullY = dy * k
    }

    fun cancelPull() { pullX = 0.0; pullY = 0.0 }

    /** Throws the shell, or puts it back if it was hardly pulled. True if it flew. */
    fun release(): Boolean {
        val ammo = loaded
        if (!willThrow || ammo == null) { cancelPull(); return false }
        flying = launch(Shell(ammo), SLING_X + pullX, SLING_Y + pullY, throwX(), throwY())
        thrown++
        phase = Phase.FLYING
        sinceThrow = 0f; sinceClear = 0f
        tideIn = false
        spare = 0.0
        cancelPull()
        events.thrown(ammo)
        return true
    }

    /** True while a tap would do something. */
    val hasPower get() = flying.let { it != null && it.ammo != Ammo.COCKLE && sinceThrow >= POWER_FROM_S }

    /** Uses the flying shell's power, once and only before it touches anything. */
    fun usePower(): Boolean {
        val shell = flying
        if (!hasPower || shell == null) return false
        flying = null
        val v = shell.body.linearVelocity
        val at = shell.body.worldCenter
        events.power(shell)
        when (shell.ammo) {
            Ammo.COCKLE, null -> return false
            Ammo.BALLOON -> burst(shell)
            Ammo.WHELK -> {
                shell.body.linearVelocity = v.normalized.multiply(DASH_SPEED)
                shell.body.gravityScale = 0.0
                shell.powered = true
                dash = DASH_S
            }
            Ammo.COCONUT -> { shell.body.linearVelocity = Vector2(0.0, -DROP_SPEED); shell.powered = true }
            Ammo.CONCH -> toot(at.x, at.y)
            Ammo.SCALLOP -> {
                for (i in -1..1) {
                    val u = v.copy().rotate(i * SPLIT_RAD)
                    val side = v.normalized.rotate(Math.PI / 2).multiply(i * 2.1 * SMALL_SHELL_R) // clear of each other
                    launch(Shell(Ammo.SCALLOP, small = true), at.x + side.x, at.y + side.y, u.x, u.y)
                }
                remove(live.indexOf(shell))
            }
        }
        return true
    }

    private fun throwX() = -pullX / PULL_MAX * THROW_SPEED
    private fun throwY() = -pullY / PULL_MAX * THROW_SPEED

    // The aiming dots: the flight the current pull would give, from 0 to [aimSeconds].
    fun aimX(t: Double) = SLING_X + pullX + throwX() * t + level.wind * t * t / 2
    fun aimY(t: Double) = SLING_Y + pullY + throwY() * t - GRAVITY * t * t / 2
    val aimSeconds: Double get() {
        val drop = SLING_Y + pullY - SHELL_R
        val flight = (throwY() + sqrt(throwY() * throwY() + 2 * GRAVITY * maxOf(0.0, drop))) / GRAVITY
        return if (failedTries >= HELP_AFTER) flight else flight / 3
    }

    // ---- Time ----

    /** Still something to simulate: false once the beach has gone quiet. */
    val moving get() = phase == Phase.FLYING

    fun step(dt: Float) {
        if (!moving) return
        spare += dt
        while (spare >= STEP && moving) { spare -= STEP; tick() }
        if (!moving) spare = 0.0
    }

    private fun tick() {
        val dt = STEP.toFloat()
        sinceThrow += dt
        for (t in live) { t.remember(); t.knock = 0.0; t.byShell = false; t.by = null; if (t.bumpRest > 0) t.bumpRest -= dt }
        blow()
        world.step(1)
        dashOn(dt)
        for (i in live.indices.reversed()) {
            val t = live.getOrNull(i) ?: continue // a burst balloon takes one out of the list
            if (t.knock > THUD_FROM) events.thud(t.knock)
            if (t.midX !in -2.0..VIEW_W + 6) { leave(i, t); continue } // off either end of the beach
            when (val k = t.kind) {
                is Critter -> bump(i, t)
                is Star -> if (t.byShell || t.knock > CRAB_BUMP || t.fell) collect(i, t)
                is Block -> wear(i, t)
                is Ball -> if (t.knock > THUD_FROM) events.boing(t)
                is Shell -> if (t.knock > 0) {
                    t.touched = true
                    if (t === flying) {
                        flying = null // too late for its power
                        if (k.ammo == Ammo.BALLOON) burst(t)
                    }
                    if (k.ammo == Ammo.COCONUT) t.powered = false
                }
            }
        }
        if (crabsLeft == 0) sinceClear += dt
        calm = if (still()) calm + dt else 0f
        when {
            crabsLeft == 0 -> if (sinceClear >= WIN_LINGER_S && (calm >= CALM_S || sinceClear >= 2 * WIN_LINGER_S)) end(Phase.WON)
            sinceThrow >= SETTLE_MAX_S || (sinceThrow >= SETTLE_MIN_S && calm >= CALM_S) ->
                if (level.tide > 0 && !tideIn) comeIn() else end(if (throwsLeft > 0) Phase.AIMING else Phase.LOST)
        }
    }

    /** The wind carries shells until they hit something. A dashing whelk flies straight through it. */
    private fun blow() {
        if (level.wind == 0.0) return
        for (t in live) if (t.kind is Shell && !t.touched && !(t.powered && t.ammo == Ammo.WHELK)) t.body.linearVelocity.x += level.wind * STEP
    }

    /** The sea rises over the bottom of the castle, and whatever that brings down falls before the next throw. */
    private fun comeIn() {
        tideIn = true
        sinceThrow = 0f
        clearShells()
        water += level.tide
        for (t in live) if (t.midY - t.kind.h / 2 < water - WADE) soak(t)
        events.tideCameIn()
    }

    private fun dashOn(dt: Float) {
        if (dash <= 0) return
        dash -= dt
        val whelk = live.firstOrNull { it.ammo == Ammo.WHELK } ?: return
        if (dash <= 0 || whelk.knock > 0) { dash = 0f; whelk.powered = false; whelk.body.gravityScale = 1.0 }
    }

    private fun leave(i: Int, t: Thing) {
        if (t.kind is Critter) pop(i, t) else remove(i)
    }

    private fun bump(i: Int, t: Thing) {
        val knocked = t.knock > CRAB_BUMP && (t.kind as Critter).crab != Crab.HERMIT
        if (t.bumpRest > 0 || !(knocked || t.fell)) return
        t.bumps--
        t.bumpRest = BUMP_REST_S
        t.restFrom()
        if (t.bumps <= 0) pop(i, t) else events.lostHat(t)
    }

    private fun pop(i: Int, t: Thing) { remove(i); crabsLeft--; events.popped(t) }

    private fun collect(i: Int, t: Thing) { remove(i); gotStar = true; events.gotStar(t) }

    private fun wear(i: Int, t: Thing) {
        val material = (t.kind as Block).material
        val strength = when {
            t.soggy -> Strength.SOGGY
            material == Material.SAND -> Strength.SAND
            material == Material.WOOD -> Strength.WOOD
            material == Material.STONE -> Strength.STONE
            else -> Strength.GLASS
        }
        var over = t.knock - strength.floor
        if (over <= 0) return
        if (t.by == Ammo.WHELK && material == Material.WOOD) over *= DRILL_VS_WOOD
        if (t.by == Ammo.COCONUT && material == Material.STONE) over *= COCONUT_VS_STONE
        t.health -= over / strength.toughness
        if (t.health <= 0) { remove(i); events.broke(t) } else events.cracked(t)
    }

    /** Pops the balloon and soaks every piece of sand its splash reaches. */
    private fun burst(balloon: Thing) {
        val at = balloon.body.worldCenter
        remove(live.indexOf(balloon))
        for (t in live) {
            // Distance from the splash to the nearest part of the piece, in the piece's own frame.
            val local = t.body.getLocalPoint(at)
            val dx = maxOf(0.0, abs(local.x) - t.kind.w / 2)
            val dy = maxOf(0.0, abs(local.y) - t.kind.h / 2)
            if (hypot(dx, dy) < SPLASH_R) soak(t)
        }
        events.splash(at.x, at.y)
    }

    private fun soak(t: Thing) {
        if ((t.kind as? Block)?.material != Material.SAND || t.soggy) return
        t.soggy = true
        wake() // sleeping pieces on top would weigh nothing
    }

    /** A gust all round the conch: light things fly, heavy ones barely shift. */
    private fun toot(x: Double, y: Double) {
        for (t in live) {
            if (t.kind is Shell) continue
            val away = Vector2(t.body.worldCenter.x - x, t.body.worldCenter.y - y)
            val near = 1 - away.magnitude / GUST_R
            if (near <= 0) continue
            t.body.isAtRest = false
            t.body.linearVelocity.add(away.normalized.multiply(near * GUST / (0.5 + t.body.mass.mass)))
        }
        events.gust(x, y)
    }

    private fun still() = live.all {
        it.body.isAtRest || (it.body.linearVelocity.magnitude < STILL_SPEED && abs(it.body.angularVelocity) < STILL_SPEED)
    }

    private fun end(next: Phase) {
        clearShells()
        for (t in live) t.remember() // nothing slides between poses while aiming
        phase = next
    }

    private fun clearShells() {
        for (i in live.indices.reversed()) live[i].let { if (it.kind is Shell) { remove(i); events.shellGone(it) } }
        flying = null
        dash = 0f
    }

    // ---- Bodies ----

    private val Thing.ammo get() = (kind as? Shell)?.ammo

    private fun launch(shell: Shell, x: Double, y: Double, vx: Double, vy: Double): Thing {
        val body = body(shell, x, y)
        body.isBullet = true // fast enough to skip through a pillar otherwise
        body.angularDamping = 1.5 // comes to rest instead of rolling along the beach
        body.linearVelocity = Vector2(vx, vy)
        return Thing(shell, body).also(::add)
    }

    /** A body for [kind], centred on ([x], [y]). */
    private fun body(kind: Kind, x: Double, y: Double) = Body().apply {
        when (kind) {
            is Shell -> addFixture(Geometry.createCircle(kind.radius), when (kind.ammo) {
                Ammo.BALLOON -> BALLOON_DENSITY
                Ammo.COCONUT -> COCONUT_DENSITY
                else -> SHELL_DENSITY
            }, 0.5, 0.15)
            is Block -> when (kind.material) {
                Material.SAND -> addFixture(Geometry.createRectangle(kind.w, kind.h), 1.0, 0.7, 0.02)
                Material.WOOD -> addFixture(Geometry.createRectangle(kind.w, kind.h), 0.8, 0.6, 0.05)
                Material.GLASS -> addFixture(Geometry.createRectangle(kind.w, kind.h), 1.1, 0.35, 0.05)
                Material.STONE -> addFixture(Geometry.createRectangle(kind.w, kind.h), 2.2, 0.8, 0.02)
            }
            is Ball -> addFixture(Geometry.createCircle(kind.w / 2), BALL_DENSITY, 0.5, 0.8)
            is Critter, Star -> addFixture(Geometry.createRectangle(kind.w, kind.h), SOFT_DENSITY, 0.6, 0.1)
        }
        setMass(MassType.NORMAL)
        // Or they'd roll and swing on for ever. A sign has to hang still again before the next throw.
        if (kind is Ball) angularDamping = 1.0
        if ((kind as? Block)?.shape == Shape.SIGN) { angularDamping = SIGN_DAMPING; linearDamping = SIGN_DAMPING }
        translate(x, y)
    }

    private fun add(t: Thing) {
        t.body.userData = t
        world.addBody(t.body)
        live += t
    }

    private fun remove(i: Int) {
        val gone = live.removeAt(i)
        world.removeBody(gone.body)
        if (gone.kind is Block) wake() // what stood on it would sleep on in mid-air
    }

    private fun wake() { for (t in live) t.body.isAtRest = false }

    /** Notes each thing's hardest knock per step. The two corners of one touching pair count as one knock. */
    private inner class Knocks : ContactListenerAdapter<Body>() {
        private var pair: ContactConstraint<Body>? = null
        private var sum = 0.0

        override fun postSolve(collision: ContactCollisionData<Body>, contact: SolvedContact) {
            if (collision.contactConstraint !== pair) { pair = collision.contactConstraint; sum = 0.0 }
            sum += contact.normalImpulse
            val a = collision.body1.userData as? Thing
            val b = collision.body2.userData as? Thing
            note(a, b); note(b, a)
        }

        // A constraint lives as long as the pair touches; a new step starts its count again.
        override fun preSolve(collision: ContactCollisionData<Body>, contact: Contact) { pair = null }

        private fun note(t: Thing?, other: Thing?) {
            if (t == null) return
            val shell = other?.kind as? Shell
            if (shell != null) t.byShell = true
            if (sum > t.knock) { t.knock = sum; t.by = shell?.ammo?.takeIf { other.powered } }
        }
    }

    private companion object {
        const val THUD_FROM = 1.2
        const val WADE = 0.1 // the sea has to cover this much of a piece to soak it
    }
}
