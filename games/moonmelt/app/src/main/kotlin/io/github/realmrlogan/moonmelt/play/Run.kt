package io.github.realmrlogan.moonmelt.play

import kotlin.math.PI
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

const val STEP_S = 1f / 120
/** Where Luna holds the next piece. */
const val HELD_Y = 13f

private const val HOT_S = 1.5f       // how long melted glass stays hot, and a streak can go on
private const val WAIT_S = 0.42f     // between drops
private const val OVER_S = 3f        // over the line for this long ends the night
private const val LANDING_S = 1f     // falling past the line doesn't count
private const val BREATH = 11        // melts that fill a breath
private const val BREATHS = 2        // most kept
private const val PRISM_FROM = 4     // a streak this long earns a prism
private const val LUCK = 0.14f       // for each lost try
private const val MOST_LUCK = 0.55f

enum class What { DROP, LAND, MELT, THAW, BURN, STREAK, PRISM, BREATH_FULL, BLOW, MOONBURST, WARNING, GOAL, OVER }

/** Something that just happened, for the drawing and the sounds. [n] and [size] mean different things for each [what]. */
class Event { var what = What.DROP; var x = 0f; var y = 0f; var n = 0; var size = 0f; var glim = Glim.SPARK; var id = 0 }

/** Plays one night. [night] of [Night.LONG] never ends by itself. [tries] lost before make the drops luckier. */
class Run(val night: Night, seed: Int, tries: Int = 0) {
    private val random = Random(seed)
    val place = night.place
    val pile = Pile(night.jar, night.pegs, place.pull, place.drag)
    private val luck = min(MOST_LUCK, tries * LUCK)

    var time = 0f; private set
    var drops = 0; private set
    var score = 0; private set
    /** How much of the goal is done, up to its n. */
    var done = 0; private set
    /** The longest streak. */
    var best = 0; private set
    var won = false; private set
    var over = false; private set
    var biggest = Glim.SPARK; private set
    /** How many of each animal were made or handed out. */
    val met = IntArray(Glim.ALL.size)
    /** [Progress] has counted how it ended. */
    internal var paid = false
    var breaths = if (tries >= 2) 2 else 1; private set
    private var melts = 0
    val breath get() = if (breaths == BREATHS) 1f else melts / BREATH.toFloat()
    /** 0 is fine, 1 is over. */
    var danger = 0f; private set
    private var warned = false

    /** Where Luna is. She holds the next piece, once she's ready. */
    var aim = 0f; private set
    private var want = 0f
    var heldStuff = Stuff.GLASS; private set
    var held = Glim.SPARK; private set
    var nextStuff = Stuff.GLASS; private set
    var next = Glim.SPARK; private set
    private var wait = 0f
    val ready get() = wait <= 0f && !over
    private var queued = false
    private val reach get() = night.jar.mouth - (if (heldStuff == Stuff.PRISM) PRISM_R else held.r) - 0.05f

    private val events = Array(64) { Event() }
    private var waiting = 0

    init {
        pile.touched = ::touch
        pile.knocked = { p, speed -> if (speed > 2.5f) tell(What.LAND, p.x, p.y, size = speed, glim = p.glim, id = p.id) }
        layOut()
        next = pick(); take(); take()
    }

    val goalMet get() = done >= night.goal.n
    val stars get() = if (!won) 0 else 1 + (if (drops <= night.par) 2 else 0) + (if (best >= night.streak) 4 else 0)

    /** What lies in the jar at the start, dropped in and left to settle. */
    private fun layOut() {
        val lots = buildList {
            for (g in night.start) add(Stuff.GLASS to g)
            repeat(night.frost) { add(Stuff.GLASS to Glim.ALL[1 + (it * 2 + it / 4) % min(4, night.biggest)]) }
            repeat(night.soot) { add(Stuff.SOOT to Glim.SPARK) }
        }
        if (lots.isEmpty()) return
        val quiet = pile.touched; pile.touched = { _, _ -> }
        lots.forEachIndexed { i, (stuff, glim) ->
            val w = night.jar.mouth - 1.6f
            val p = pile.add(stuff, glim, -w + 2 * w * ((i * 0.618f + 0.21f) % 1f), 9f)!!
            p.frosted = stuff == Stuff.GLASS && i >= night.start.size
            repeat(50) { pile.step(STEP_S) }
        }
        repeat(180) { pile.step(STEP_S) }
        for (p in pile.pieces) p.knock = 0f
        pile.touched = quiet
        waiting = 0
    }

    // ---- The player

    /** Moves Luna towards [x]. */
    fun aim(x: Float) { want = x }

    /** Lets go, as soon as Luna is there with something to drop. */
    fun drop() { if (!over) queued = true }

    /** Blows into the jar: everything is thrown up and lands somewhere new. */
    fun blow(): Boolean {
        if (breaths == 0 || over) return false
        if (breaths == BREATHS) melts = 0
        breaths--
        for (p in pile.pieces) if (p.live) {
            val k = if (place.pull < 20f) 0.55f else 1f
            p.vy += (7f + 6f * random.nextFloat() - p.y * 0.35f) * k
            p.vx += (random.nextFloat() - 0.5f) * 13f * k - p.x * 0.4f
            p.spin += (random.nextFloat() - 0.5f) * 8f
            p.above = 0f; p.age = 0f
        }
        tell(What.BLOW, 0f, 2f)
        return true
    }

    // ---- Time

    fun step() {
        val dt = STEP_S
        time += dt
        pile.lean = place.sway * sin(time * SWAY_SPEED)
        if (!over) {
            wait = max(0f, wait - dt)
            val to = want.coerceIn(-reach, reach)
            aim += (to - aim).coerceIn(-LUNA_SPEED * dt, LUNA_SPEED * dt)
            if (queued && ready && kotlin.math.abs(aim - to) < 0.02f) letGo()
        }
        for (p in pile.pieces) if (p.live && p.hot > 0f) { p.hot -= dt; if (p.hot <= 0f) { p.hot = 0f; p.chain = 0 } }
        pile.step(dt)
        if (!over) watchTheLine(dt)
    }

    private fun letGo() {
        val p = pile.add(heldStuff, held, aim, HELD_Y) ?: return // no room: wait for some
        p.vy = -4f
        queued = false
        drops++; wait = WAIT_S
        if (heldStuff == Stuff.GLASS) meet(held)
        tell(What.DROP, aim, HELD_Y, glim = held, id = p.id)
        take()
        if (night.sootEvery > 0 && drops % night.sootEvery == 0) {
            val w = night.jar.mouth - SOOT_R - 0.1f
            pile.add(Stuff.SOOT, Glim.SPARK, w * (2 * random.nextFloat() - 1), HELD_Y + 2.2f)
        }
    }

    private fun take() {
        held = next; heldStuff = nextStuff
        next = pick(); nextStuff = Stuff.GLASS
    }

    /** Smaller ones are a little likelier. With luck, one that matches something lying on top. */
    private fun pick(): Glim {
        if (random.nextFloat() < luck) {
            var top: Piece? = null
            for (p in pile.pieces) if (p.live && p.stuff == Stuff.GLASS && !p.frosted && p.glim.ordinal < night.biggest && p.y > (top?.y ?: -1f)) top = p
            if (top != null) return top.glim
        }
        val n = night.biggest
        val a = random.nextInt(n); val b = random.nextInt(n + 1)
        return Glim.ALL[min(a, b)]
    }

    private fun watchTheLine(dt: Float) {
        var worst = 0f
        for (p in pile.pieces) if (p.live) {
            if (p.landed && p.age > LANDING_S && p.y + p.r > LINE) p.above += dt else p.above = max(0f, p.above - 2 * dt)
            worst = max(worst, p.above)
        }
        danger = min(1f, worst / OVER_S)
        if (danger > 0.25f && !warned) { warned = true; tell(What.WARNING, 0f, LINE) }
        if (danger == 0f) warned = false
        if (worst >= OVER_S) { over = true; tell(What.OVER, 0f, LINE) }
    }

    /** How high something would land if Luna let go at [x] now. */
    fun landing(x: Float): Float {
        val r = if (heldStuff == Stuff.PRISM) PRISM_R else held.r
        var y = r
        for (p in pile.pieces) if (p.live && p.landed) y = max(y, onTopOf(p.x, p.y, p.r + r, x))
        for (g in night.pegs) y = max(y, onTopOf(g.x, g.y, g.r + r, x))
        return y
    }

    private fun onTopOf(px: Float, py: Float, s: Float, x: Float): Float { val dx = x - px; return if (dx * dx < s * s) py + sqrt(s * s - dx * dx) else 0f }

    // ---- Glass meets glass

    private fun touch(p: Piece, q: Piece) {
        if (over && !won) return
        if (p.hot > 0f) warm(q, p)
        if (q.hot > 0f) warm(p, q)
        if (!p.live || !q.live || p.frosted || q.frosted) return
        val a = p.stuff; val b = q.stuff
        if (a == Stuff.GLASS && b == Stuff.GLASS) { if (p.glim == q.glim) melt(p, q, p.glim) }
        else if (a == Stuff.PRISM && b == Stuff.GLASS) melt(q, p, q.glim)
        else if (a == Stuff.GLASS && b == Stuff.PRISM) melt(p, q, p.glim)
        else if (a == Stuff.PRISM && b == Stuff.PRISM) melt(p, q, Glim.SPARK)
    }

    /** [hot] glass thaws frost and burns soot. */
    private fun warm(p: Piece, hot: Piece) {
        if (p.frosted) {
            p.frosted = false
            score += 5
            meet(p.glim)
            tell(What.THAW, p.x, p.y, glim = p.glim, id = p.id, size = p.r)
            if (night.goal is Thaw) further()
        } else if (p.stuff == Stuff.SOOT) {
            p.live = false
            score += 5
            tell(What.BURN, p.x, p.y, size = p.r)
            if (night.goal is Burn) further()
        } else return
        hot.hot = max(hot.hot, 0.4f)
    }

    private fun melt(p: Piece, q: Piece, glim: Glim) {
        val chain = max(p.chain, q.chain) + 1
        val k = q.mass / (p.mass + q.mass)
        val x = p.x + (q.x - p.x) * k; val y = p.y + (q.y - p.y) * k
        val vx = p.vx + (q.vx - p.vx) * k; val vy = p.vy + (q.vy - p.vy) * k
        val big = max(p.r, q.r); val turn = if (p.r >= q.r) p.turn else q.turn
        p.live = false; q.live = false
        best = max(best, chain)
        if (melts < BREATH || breaths < BREATHS) breathe()
        if (glim == Glim.MOON) { moonburst(x, y); return }
        val to = Glim.ALL[glim.ordinal + 1]
        val made = pile.add(Stuff.GLASS, to, x, y)!!
        made.r = max(big, to.r * 0.7f); made.vx = vx; made.vy = vy; made.turn = turn
        made.hot = HOT_S; made.chain = chain; made.landed = true; made.knock = 1f
        score += to.points * chain
        meet(to)
        tell(What.MELT, x, y, n = chain, glim = to, id = made.id, size = to.r)
        if (chain >= 2) tell(What.STREAK, x, y + to.r, n = chain, glim = to, id = made.id)
        if (chain == PRISM_FROM) { nextStuff = Stuff.PRISM; tell(What.PRISM, x, y) }
        val goal = night.goal
        if (goal is Make && goal.glim == to) further()
    }

    private fun breathe() {
        if (breaths == BREATHS) return
        if (++melts >= BREATH) { melts = 0; breaths++; tell(What.BREATH_FULL, 0f, 0f, n = breaths) }
    }

    /** Two Moons go up in light, and everything near them warms up. */
    private fun moonburst(x: Float, y: Float) {
        score += 200
        tell(What.MOONBURST, x, y, size = 6f)
        for (p in pile.pieces) if (p.live && (p.x - x) * (p.x - x) + (p.y - y) * (p.y - y) < 36f) p.hot = HOT_S
    }

    private fun meet(g: Glim) { met[g.ordinal]++; if (g > biggest) biggest = g }

    private fun further() {
        if (over || goalMet) return
        done++
        if (goalMet) { won = true; over = true; tell(What.GOAL, 0f, LINE / 2) }
    }

    // ---- Events

    private fun tell(what: What, x: Float, y: Float, n: Int = 0, size: Float = 0f, glim: Glim = Glim.SPARK, id: Int = 0) {
        if (waiting == events.size) { if (what == What.GOAL || what == What.OVER) waiting-- else return } // those must get through
        events[waiting++].let { it.what = what; it.x = x; it.y = y; it.n = n; it.size = size; it.glim = glim; it.id = id }
    }

    /** Hands over what happened since the last call. The events are used again, so don't keep them. */
    fun eachEvent(see: (Event) -> Unit) { for (i in 0 until waiting) see(events[i]); waiting = 0 }

    companion object {
        const val SWAY_SPEED = (2 * PI / 7.5).toFloat()
        private const val LUNA_SPEED = 42f
    }
}
