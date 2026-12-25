package io.github.realmrlogan.jawbreaker.run

enum class BossKind { CRUSHER, SMELTER, EXPRESS, REFINER, CLAW, OVERLORD, AVALANCHE, DYNAMO }

/**
 * A machine that keeps ahead of the player and blocks the way. It has [HEARTS] parts to bite off, and only
 * while it is [open]. Each boss has its own way of getting there; [act] decides that.
 */
abstract class Boss(startX: Float, track: Track, heartArmour: Float, val bolts: Int) {
    private val heartArmour = track.heart ?: if (track.overdrive) Overdrive.heartArmour(track.boss!!, heartArmour) else heartArmour
    var x = startX; protected set
    var y = track.groundY(startX); private set
    var speed = 0f; protected set
    /** Metres walked, for its legs and wheels. */
    var stride = 0f; private set
    var hearts = HEARTS; private set
    var hurt = 0f; private set
    private var left = this.heartArmour

    val beaten get() = hearts == 0
    val health get() = if (beaten) 0f else (hearts - 1 + left / heartArmour) / HEARTS

    abstract val open: Boolean
    /** Nothing gets past here. */
    abstract val wallX: Float
    /** Can the player's jaw close on it now? */
    open fun touchedBy(run: Run) = run.jawTip - wallX > -0.4f
    /** What the player is told when a part breaks, and when the last one does. */
    abstract val broken: String
    abstract val downed: String

    /** Moves the boss on by [dt] and lets it do what it does to the player in [run]. */
    fun step(dt: Float, run: Run) {
        hurt = maxOf(0f, hurt - dt * 4)
        val from = x
        act(dt, run)
        if (hearts < HEARTS && !open) throwSecond(dt, run)
        stride += x - from
        y = run.track.groundY(x)
    }

    protected abstract fun act(dt: Float, run: Run)

    /** Called when a part breaks and others are left. */
    protected abstract fun shakenOff()

    /** What it throws on top of its own attack once it has lost a part; null for a boss that has other ideas by then. */
    protected open val second: Shot.Load? = null
    private var secondWait = 2.5f

    private fun throwSecond(dt: Float, run: Run) {
        val load = second ?: return
        secondWait -= dt
        if (secondWait > 0f) return
        secondWait = if (hearts == 1) 2f else 3.2f
        val p = run.player
        run.shots += if (load == Shot.Load.BARREL) Shot(load, x - 3.4f, y - 2.4f, speed * 0.35f, -4f)
            else Shot.lob(load, x, y - 5f, p.x + p.vx * SECOND_FLIES_S, SECOND_FLIES_S, run.track)
        run.events += Event(Effect.LOB, x, y - 4)
    }

    protected fun roll(dt: Float, want: Float) {
        speed += (want - speed) * minOf(1f, 5 * dt)
        x += speed * dt
    }

    /** Returns true when the bite breaks a part off. */
    fun bitten(damage: Float): Boolean {
        hurt = 1f
        left -= damage
        if (left > 0f) return false
        hearts--
        left = heartArmour
        shakenOff()
        return true
    }

    companion object {
        const val HEARTS = 3
        private const val SECOND_FLIES_S = 1.2f

        fun of(kind: BossKind, x: Float, track: Track): Boss = when (kind) {
            BossKind.CRUSHER -> Crusher(x, track)
            BossKind.SMELTER -> Smelter(x, track)
            BossKind.EXPRESS -> Express(x, track)
            BossKind.REFINER -> Refiner(x, track)
            BossKind.CLAW -> Claw(x, track)
            BossKind.OVERLORD -> Overlord(x, track)
            BossKind.AVALANCHE -> Avalanche(x, track)
            BossKind.DYNAMO -> Dynamo(x, track)
        }
    }
}
