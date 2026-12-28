package io.github.realmrlogan.sparklode.play

import kotlin.random.Random

const val SWAP_S = 0.17f
const val BACK_S = 0.3f
/** Stones for the mole to wake up. */
const val FULL_CHARGE = 36
private const val REST_S = 0.07f      // between a blast and the fall
private const val RISE_S = 0.24f
private const val FINALE_S = 0.11f    // between two moves that are cashed in
private const val MOST_CASHED = 14
private const val HELP = 3            // extra moves for each lost try
private const val MOST_HELPED = 6
private const val OIL = 2             // moves for each row deeper, in the Deep
private const val MOST_OIL = 30
private const val ROCK_ROWS = 2       // the wall moves up when only this many rows of rock are left

/** One go at a level, from the first swap to the card at the end. */
class Run(val level: Level, seed: Int, tries: Int = 0) {
    enum class Phase { READY, SWAP, BACK, BURN, REST, FALL, RISE, CASH, OVER }

    val events = Events()
    val board = Board(seed, level.colours, events = events)
    private val random = Random(seed + 1)
    var phase = Phase.READY; private set
    /** Seconds in this phase. */
    var clock = 0f; private set
    /** The two that are being swapped. */
    var from = -1; private set
    var to = -1; private set
    var moves = if (level.moves == Int.MAX_VALUE) level.moves else level.moves + HELP * minOf(tries, MOST_HELPED); private set
    var made = 0; private set
    var score = 0; private set
    /** Falls in a row that made a line, in this move. */
    var combo = 0; private set
    var charge = 0; private set
    val awake get() = charge >= FULL_CHARGE
    var won = false; private set
    /** Moves that were left when the goal was met. */
    var spared = 0; private set
    val over get() = phase == Phase.OVER
    val ready get() = phase == Phase.READY
    val deep get() = level === Level.DEEP
    val quiet get() = level === Level.QUIET
    /** Rows down, in the Deep. */
    var depth = 0; private set
    var found = false; private set
    private var paidFor = 0
    private var fired = 0
    private var left = 0
    private var next = -1L // a swap asked for while things were still falling
    private var swapped = false
    /** Set once [Progress] has kept this run. */
    var paid = false

    private val earthy: Int; private val icy: Int; private val rocky: Int; private val fiery: Int; private val geodes: Int
    /** How many powers the player has set off, not counting the finale. */
    val sparks get() = if (won || phase == Phase.CASH) fired else board.fired

    init {
        val rows = level.wall.split('/')
        for (i in 0 until CELLS) when (val c = rows[i / SIDE][i % SIDE]) {
            '.' -> Unit
            '_' -> board.hole[i] = true
            'e' -> board.earth[i] = 1; 'E' -> board.earth[i] = 2
            'i' -> board.ice[i] = 1; 'I' -> board.ice[i] = 2
            'x' -> { board.ice[i] = 1; board.earth[i] = 1 }
            '1', '2', '3' -> { board.what[i] = ROCK; board.hard[i] = c - '0'; if (deep) board.loot[i] = random.nextInt(8) == 0 }
            '*' -> board.what[i] = EMBER
            'o' -> board.what[i] = GEODE
            else -> error("$c in level ${level.number}")
        }
        earthy = board.total(board.earth); icy = board.total(board.ice); rocky = board.total(board.hard); fiery = board.count(EMBER); geodes = board.count(GEODE)
        board.fill()
    }

    // ---- Goals and stars

    fun whole(g: Goal) = when (g.kind) { Kind.GEM -> g.n; Kind.EARTH -> earthy; Kind.ICE -> icy; Kind.ROCK -> rocky; Kind.EMBER -> fiery; Kind.GEODE -> geodes; Kind.TREASURE -> 1 }
    fun left(g: Goal) = left(g, board)
    fun left(g: Goal, b: Board): Int = when (g.kind) {
        Kind.GEM -> (g.n - b.gathered[g.gem.ordinal]).coerceAtLeast(0)
        Kind.EARTH -> b.total(b.earth); Kind.ICE -> b.total(b.ice); Kind.ROCK -> b.total(b.hard); Kind.EMBER -> b.count(EMBER); Kind.GEODE -> geodes - b.geodes
        Kind.TREASURE -> if (covered(b) == 0) 0 else 1
    }

    /** Layers of earth that are still on the treasure. */
    fun covered(b: Board = board): Int { val t = level.treasure ?: return 0; var n = 0; for (y in 0 until t.tall) for (x in 0 until t.wide) n += b.earth[(level.ty + y) * SIDE + level.tx + x]; return n }

    private fun done(): Boolean { if (level.endless) return false; for (g in level.goals) if (left(g) > 0) return false; return true }

    /** Bits: 1 won, 2 with moves to spare, 4 enough powers set off. */
    var stars = 0; private set

    /** Lets the whole wall drop in from outside, to start with. */
    fun open() { board.dropIn(); enter(Phase.FALL) }

    // ---- The player

    fun swap(a: Int, b: Int) {
        if (over || a !in 0 until CELLS || b !in 0 until CELLS || !board.adjacent(a, b)) return
        if (!ready) { if (phase != Phase.CASH) next = a.toLong() shl 32 or b.toLong(); return }
        from = a; to = b
        if (!board.works(a, b)) { if (board.movable(a) && board.movable(b)) { enter(Phase.BACK); events.add(What.NOPE, a) } else events.add(What.NOPE, a, 1); return }
        events.add(What.SWAP, a)
        enter(Phase.SWAP)
    }

    /** The mole comes up at [at] and knocks out all that's round it. That isn't a move. */
    fun thump(at: Int): Boolean {
        if (!ready || !awake || board.hole[at]) return false
        charge = 0; combo = 0; swapped = false; paidFor = board.popped
        events.add(What.THUMP, at)
        board.square(at, 1)
        enter(Phase.BURN)
        return true
    }

    // ---- Time

    private fun enter(p: Phase) { phase = p; clock = 0f }

    fun step(dt: Float) {
        clock += dt
        val falling = board.move(dt)
        when (phase) {
            Phase.READY, Phase.OVER -> Unit
            Phase.BACK -> if (clock >= BACK_S) ready()
            Phase.SWAP -> if (clock >= SWAP_S) {
                if (moves != Int.MAX_VALUE) moves--
                made++; combo = 1; swapped = true; board.doused = 0; paidFor = board.popped
                if (level.place.turns) board.pull = when (to - from) { 1 -> Pull.RIGHT; -1 -> Pull.LEFT; SIDE -> Pull.DOWN; else -> Pull.UP }
                board.swap(from, to)
                enter(Phase.BURN)
            }
            Phase.BURN -> if (!board.burn(dt)) { pay(); enter(Phase.REST) }
            Phase.REST -> if (clock >= REST_S) { board.fall(); enter(Phase.FALL) }
            Phase.FALL -> if (!falling) settle()
            Phase.RISE -> if (clock >= RISE_S) settle()
            Phase.CASH -> if (clock >= FINALE_S) {
                if (left > 0) { left--; if (moves > 0) moves--; score += 50; if (board.charge() < 0) left = 0; clock = 0f }
                else if (clock > FINALE_S * 3) { if (board.fireAll()) { combo++; enter(Phase.BURN) } else finish() }
            }
        }
    }

    /** Does everything that is still to come at once. For the test player, and for somebody who taps through the finale. */
    fun rush() { var n = 0; while (!ready && !over && n++ < 20_000) step(0.05f) }

    /** Points for what has gone, more for each fall in a row, and the mole wakes up a little. */
    private fun pay() {
        val n = board.popped - paidFor; paidFor = board.popped
        score += n * 10 * maxOf(1, combo)
        if (won || n == 0 || awake) return
        charge = minOf(FULL_CHARGE, charge + n)
        if (awake) events.add(What.CHARGED)
    }

    /** Nothing moves any more: what now? */
    private fun settle() {
        if (!found && level.treasure != null && covered() == 0) { found = true; events.add(What.TREASURE, (level.ty * SIDE) + level.tx) }
        if (geodes > 0 && board.deliver(level.cart)) { enter(Phase.REST); return }
        if (board.matches() > 0) { combo++; enter(Phase.BURN); return }
        if (won) { enter(Phase.CASH); left = 0; return }
        if (deep && dig()) return
        if (done()) {
            won = true; fired = board.fired; spared = moves
            stars = 1 or (if (moves >= level.spare) 2 else 0) or (if (fired >= level.sparks) 4 else 0)
            events.add(What.GOAL)
            left = minOf(moves, MOST_CASHED); if (left > 0) events.add(What.FINALE, 0, left)
            enter(Phase.CASH); return
        }
        if (swapped && board.doused == 0) board.spread()
        swapped = false
        if (moves <= 0) { finish(); return }
        if (!board.anyMove()) { board.shuffle(); events.add(What.SHUFFLE) }
        ready()
    }

    private fun ready() {
        enter(Phase.READY)
        if (next >= 0) { val a = (next shr 32).toInt(); val b = next.toInt(); next = -1; if (board.works(a, b)) swap(a, b) }
    }

    private fun finish() { enter(Phase.OVER); events.add(What.OVER, 0, if (won) 1 else 0) }

    // ---- The Deep

    private fun dig(): Boolean {
        if (paidGold < board.gold) { moves = minOf(maxOf(moves, MOST_OIL), moves + board.gold - paidGold); score += 100 * (board.gold - paidGold); paidGold = board.gold }
        for (i in 0 until CELLS - ROCK_ROWS * SIDE) if (board.what[i] == ROCK) return false
        depth++; moves = minOf(maxOf(moves, MOST_OIL), moves + if (depth <= 20) OIL else if (depth % 2 == 0) OIL else 1)
        val hardest = minOf(3, 1 + depth / 14)
        board.rise { i ->
            if (random.nextInt(100) < 18) return@rise
            board.what[i] = ROCK; board.hard[i] = 1 + random.nextInt(hardest); board.loot[i] = random.nextInt(8) == 0
        }
        board.fill()
        events.add(What.DEEPER, 0, depth)
        enter(Phase.RISE)
        return true
    }
    private var paidGold = 0
}
