package io.github.realmrlogan.pinchpot.play

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random

const val ROWS = 5
const val COLS = 9
const val STEP_S = 1f / 60
const val MAX_FOES = 96

// ---- Tuning. Distances are in tiles, times in seconds, health in seconds of nibbling.
private const val SKY_S = 7.5f; private const val DARK_SKY_S = 9.5f     // between lumps that fall by themselves
private const val LUMP_S = 6f                                          // a lump nobody picks up comes by itself
private const val DOLLOP_S = 20f; private const val HONEY_S = 7.6f; private const val FIRST_LUMP_S = 7f
private const val PELLET_S = 1.4f; private const val PELLET_SPEED = 6.5f; private const val BURST_S = 0.13f
private const val POP_S = 2.7f; private const val POP_HURT = 3.4f; private const val POP_WIDE = 0.95f
private const val PUNCH_S = 0.85f; private const val PUNCH_HURT = 3.4f; private const val PUNCH_REACH = 1.45f
private const val GOO_REACH = 3.2f; private const val GOO_HURT = 0.45f; private const val GOO_SLOW = 0.48f
private const val MEND = 0.4f; private const val MEND_MORE = 0.65f   // by one Cuddle, and by two: always slower than a nibble
private const val PUFF_S = 6.5f; private const val PUFF_REACH = 4.6f; private const val PUFF_PUSH = 1.5f
private const val LANTERN = 1.4f; private const val HOT = 1.6f
private const val ROLL_NEAR = 2.4f; private const val ROLL_SPEED = 5.5f; private const val MARBLE_HURT = 15f; private const val BOULDER_HURT = 40f; private const val BOULDER_SIDE = 16f
private const val MALLET_HURT = 26f; private const val MALLET_NEEDS = 24f; const val MALLET_WIDE = 1.5f
private const val PIN_SPEED = 7f; private const val PIN_BOSS = 70f
private const val PIN_AT = -0.55f; const val LOST_AT = -0.95f
private const val FIRST_WAVE_S = 20f; private const val WAVE_S = 25f; private const val SOONEST_S = 8f; private const val EARLY = 0.35f
private const val HURRY = 1.45f
private const val TIDE_S = 32f; private const val TIDE_IN_S = 13f; const val TIDE_COL = 5.5f; private const val SURF = 1.6f
private const val HOT_S = 38f; private const val HOT_TILES = 4
private const val WHEEL_S = 18f; private const val WHEEL_WARN_S = 2.5f; const val WHEEL_ROW = 1; const val WHEEL_COL = 3
private const val HARD_BUDGET = 1.3f; private const val HARD_TOUGH = 1.25f

enum class What { PLACE, MIX, PEEL, FLICK, LOB, SPLAT, HIT, CLINK, CRACK, PUNCH, PUFF, MEND, ROLL, LUMP, PICK, BEATEN, SPLIT, EATEN, MALLET, MALLET_READY, PIN, HOP, WAVE, BIG_WAVE, BOSS, CRUST, BLOB, WAKE, TIDE, HEAT, TURN, WON, LOST, NO }

/** Something that happened, for the sounds and the sparks. They are used again: read them, don't keep them. */
class Event { var what = What.NO; var x = 0f; var row = 0; var n = 0 }

/** Plays one level. No Android in here, and nothing is allocated while it runs. */
class Run(val level: Level, seed: Int, val tool: Tool = Tool.HANDS, tries: Int = 0, val hard: Boolean = false) {
    val random = Random(seed)
    private val help = min(tries, 8)
    val cells = arrayOfNulls<Piece>(ROWS * COLS)
    val foes = Array(MAX_FOES) { Foe() }
    val shots = Array(128) { Shot() }
    val lumps = Array(40) { Lump() }
    val softness = FloatArray(4) { 1f } // of each tub: 1 is ready
    var clay = level.start + help + if (tool == Tool.WARM) 4 else 0; private set
    var mallet = 0f; private set
    /** The rolling pin of each row: 0 waiting, 1 rolling, 2 gone. */
    val pins = IntArray(ROWS); val pinX = FloatArray(ROWS); private var spare = tool == Tool.PINS
    var boss: Boss? = null; private set
    var time = 0f; private set
    var wave = -1; private set
    var won = false; private set
    var lost = false; private set
    val over get() = won || lost
    var paid = false
    var piecesLost = 0; private set
    var pinsUsed = 0; private set
    val made = BooleanArray(Kind.ALL.size)
    val beaten = IntArray(FoeKind.ALL.size)
    /** Whole waves seen off, on the Long Table. */
    val wavesStood get() = max(0, wave)
    val stars get() = if (!won) 0 else 1 or (if (pinsUsed == 0) 2 else 0) or (if (piecesLost <= level.mayLose) 4 else 0)

    // The places' own tricks
    private val twist get() = if (level.index < 0) Place.entries[max(0, wave) / 10 % Place.entries.size] else level.place
    /** Which place's trick is on now: on the Long Table it changes every ten waves. */
    val place get() = twist
    var tide = false; private set
    val hot = BooleanArray(ROWS * COLS)
    var wheelIn = WHEEL_S; private set
    val wheelSoon get() = place == Place.WHEEL && wheelIn < WHEEL_WARN_S
    /** How far the wheel still has to go in this quarter turn, from 1 to 0. */
    var turning = 0f; private set
    private var trick = 12f; private var heated = false

    /** Cells a boss is about to hit, and in how many seconds; 0 when it isn't. */
    val marks = FloatArray(ROWS * COLS)

    private var sky = 5f
    private var nextWave = FIRST_WAVE_S
    private var waveHealth = 0f
    private val queueKind = IntArray(160); private val queueAt = FloatArray(160); private var queued = 0; private var sent = 0; private var waveTime = 0f
    private val rowLoad = FloatArray(ROWS)
    private var lastRow = -1
    private val tough get() = if (hard) HARD_TOUGH else if (level.index < 0) 1f + max(0, wave - 15) * 0.02f else 1f - 0.045f * help

    private val events = Array(96) { Event() }; private var told = 0
    /** When there is too much to tell, only the end still gets through. */
    fun tell(what: What, x: Float, row: Int, n: Int = 0) { if (told == events.size && (what == What.WON || what == What.LOST)) told--; if (told < events.size) events[told++].let { it.what = what; it.x = x; it.row = row; it.n = n } }
    fun eachEvent(see: (Event) -> Unit) { for (i in 0 until told) see(events[i]); told = 0 }

    init { if (level.place == Place.KILN) heat() }

    // ---- What the player does

    fun at(row: Int, col: Int): Piece? = if (row in 0 until ROWS && col in 0 until COLS) cells[row * COLS + col] else null
    fun has(c: Clay) = c.ordinal in OPEN[level.clays - 2]
    fun ready(c: Clay) = has(c) && softness[c.ordinal] >= 1f && clay >= c.cost

    /** What pressing [c] onto this tile would make, or null when it can't go there. */
    fun would(c: Clay, row: Int, col: Int): Kind? {
        if (row !in 0 until ROWS || col !in 0 until COLS || turning > 0f && onWheel(row, col)) return null
        val p = at(row, col) ?: return Kind.of(c)
        return Kind.mix(p.kind, c)
    }

    fun press(c: Clay, row: Int, col: Int): Boolean {
        val k = would(c, row, col)
        if (over || k == null || !ready(c)) { tell(What.NO, col.toFloat(), row); return false }
        clay -= c.cost; softness[c.ordinal] = 0f; made[k.ordinal] = true
        val old = at(row, col)
        val p = old ?: Piece(k, row, col).also { cells[row * COLS + col] = it }
        val more = if (tool == Tool.GLAZE) 1.33f else 1f
        // Pressing in fresh clay mends what was nibbled.
        p.kind = k; p.hp = k.hp * more; p.age = 0f; p.acted = 9f; p.burst = 0; p.asleep = 0f
        p.wait = when (k) { Kind.DOLLOP -> FIRST_LUMP_S; Kind.HONEYPOT -> HONEY_S * 0.6f; Kind.PUFF -> 1f; else -> 0.4f }
        tell(if (old == null) What.PLACE else What.MIX, col.toFloat(), row, k.ordinal)
        return true
    }

    /** Peels a piece off the table for half its clay back. */
    fun peel(row: Int, col: Int): Boolean {
        val p = at(row, col) ?: return false
        if (over || turning > 0f && onWheel(row, col)) return false
        cells[row * COLS + col] = null
        clay += if (tool == Tool.SPONGE) p.kind.cost else p.kind.cost / 2
        tell(What.PEEL, col.toFloat(), row, p.kind.ordinal); return true
    }

    /** The mallet: squashes everything round this spot. Also wakes what a boss sent to sleep. */
    fun squash(row: Int, x: Float): Boolean {
        if (over || mallet < 1f) return false
        mallet = 0f
        tell(What.MALLET, x, row)
        for (f in foes) if (f.live && abs(f.row - row) <= 1 && abs(f.x - x) <= MALLET_WIDE) hurt(f, MALLET_HURT, through = true)
        boss?.let { b -> if (abs(b.row - row) <= 2 && abs(b.x - x) <= MALLET_WIDE + 1f) hurt(b, MALLET_HURT * 1.6f, heavy = true) }
        return true
    }

    fun wakeUp(row: Int, col: Int): Boolean { val p = at(row, col) ?: return false; if (p.asleep <= 0f) return false; p.asleep = 0f; tell(What.WAKE, col.toFloat(), row); return true }

    /** Picks up the lumps near this spot. */
    fun pick(x: Float, y: Float, reach: Float = 0.6f): Boolean {
        var any = false
        for (l in lumps) if (l.live && abs(l.x - x) < reach && abs(l.y - y) < reach) { take(l); any = true }
        return any
    }
    private fun take(l: Lump) { l.live = false; clay = min(clay + l.worth, 99); tell(What.PICK, l.x, 0, (l.y * 100).toInt()) }

    // ---- One step of the clock

    fun step() {
        if (over) return
        time += STEP_S
        for (i in 0..3) softness[i] = min(1f, softness[i] + STEP_S / Clay.entries[i].wait * if (tool == Tool.PADDLE) 1.3f else 1f)
        rain(); tricks(); waves()
        for (p in cells) if (p != null) work(p)
        for (s in shots) if (s.live) fly(s)
        for (i in foes.indices) if (foes[i].live) walk(foes[i])
        if (lost) return
        for (r in 0 until ROWS) if (pins[r] == 1) rollPin(r)
        boss?.step(this)
        if (lost) return
        for (i in marks.indices) if (marks[i] > 0f) { marks[i] -= STEP_S; if (marks[i] <= 0f) { marks[i] = 0f; blob(i / COLS, i % COLS) } }
        val b = boss
        if (b != null && b.hp <= 0f) { for (f in foes) if (f.live) beat(f); win() }
        else if (level.boss == null && level.index >= 0 && wave == level.waves - 1 && sent == queued && foes.none { it.live }) win()
    }

    private fun win() { won = true; tell(What.WON, 4f, 2) }
    fun lose() { if (!over) { lost = true; tell(What.LOST, 0f, 2) } }

    private fun rain() {
        sky -= STEP_S
        if (sky <= 0f) { sky = (if (place == Place.ATTIC) DARK_SKY_S else SKY_S) * (1f - 0.03f * help); lump(random.nextFloat() * 7f + 0.5f, random.nextFloat() * 3.4f + 0.3f) }
        for (l in lumps) if (l.live) { l.age += STEP_S; if (l.age > LUMP_S) take(l) }
    }

    private fun lump(x: Float, y: Float) { val l = lumps.firstOrNull { !it.live } ?: run { clay = min(99, clay + 1); return }; l.live = true; l.x = x; l.y = y; l.age = 0f; tell(What.LUMP, x, y.toInt()) }

    private fun tricks() {
        val p = place
        if (p != Place.ROCKPOOLS) tide = false
        if (p != Place.KILN && heated) { hot.fill(false); heated = false }
        if (p == Place.ROCKPOOLS || p == Place.KILN) {
            trick -= STEP_S
            if (trick <= 0f) {
                if (p == Place.ROCKPOOLS) { tide = !tide; trick = if (tide) TIDE_IN_S else TIDE_S - TIDE_IN_S; tell(What.TIDE, 7f, 2, if (tide) 1 else 0) }
                else heat()
            }
        }
        if (p == Place.WHEEL) {
            wheelIn -= STEP_S
            if (turning > 0f) { turning = max(0f, turning - STEP_S / 1.1f); for (r in 0..2) for (c in 0..2) at(WHEEL_ROW + r, WHEEL_COL + c)?.turn = turning }
            if (wheelIn <= 0f) turnWheel()
        } else turning = 0f
    }

    private fun heat() {
        hot.fill(false); heated = true; trick = HOT_S
        var n = 0
        while (n < HOT_TILES) { val i = random.nextInt(ROWS) * COLS + 1 + random.nextInt(5); if (!hot[i]) { hot[i] = true; n++ } }
        if (time > 0f) tell(What.HEAT, 3f, 2)
    }

    private val lifted = arrayOfNulls<Piece>(9)
    /** A quarter turn clockwise: the top row goes down the right side. */
    private fun turnWheel() {
        wheelIn = WHEEL_S; turning = 1f
        for (r in 0..2) for (c in 0..2) { val i = (WHEEL_ROW + r) * COLS + WHEEL_COL + c; lifted[c * 3 + (2 - r)] = cells[i]; cells[i] = null }
        for (r in 0..2) for (c in 0..2) { val p = lifted[r * 3 + c] ?: continue; p.row = WHEEL_ROW + r; p.col = WHEEL_COL + c; p.turn = 1f; cells[p.row * COLS + p.col] = p }
        tell(What.TURN, 4f, 2)
    }

    // ---- The Crumbles

    private fun waves() {
        waveTime += STEP_S
        while (sent < queued && queueAt[sent] <= waveTime) { arrive(FoeKind.ALL[queueKind[sent]]); sent++ }
        if (wave >= level.waves - 1) {
            if (level.boss != null && boss == null && sent == queued && (waveTime > WAVE_S || health() <= 0f)) { boss = Boss(level.boss, tough); tell(What.BOSS, 9f, 2, 0) }
            return
        }
        nextWave -= STEP_S
        if (nextWave <= 0f || wave >= 0 && waveTime > SOONEST_S && sent == queued && health() < waveHealth * EARLY) sendWave()
    }

    private fun health(): Float { var h = 0f; for (f in foes) if (f.live) h += f.health; return h }

    private fun sendWave() {
        wave++; nextWave = WAVE_S; waveTime = 0f; sent = 0; queued = 0
        var left = level.budget(wave) * if (hard) HARD_BUDGET else 1f
        val big = level.big(wave); val known = if (level.index < 0) min(level.foes.size, 1 + wave / 2) else level.foes.size
        waveHealth = 0f
        var guard = 0
        while (left >= 1f && queued < queueKind.size && guard++ < 300) {
            // Now and then a cheap one, or a wave late on would be Bricks only.
            val k = level.foes[random.nextInt(known)].let { if (it.cost > left || it.cost > 1.5f + wave * 0.9f) level.foes[0] else it }
            left -= k.cost; queueKind[queued] = k.ordinal
            queueAt[queued] = queued * min(1.5f, (if (big) 11f else 13f) / max(4f, left / 2 + queued)) + random.nextFloat() * 0.6f
            waveHealth += (k.hp + k.armour) * tough; queued++
        }
        for (i in 1 until queued) if (queueAt[i] < queueAt[i - 1]) queueAt[i] = queueAt[i - 1]
        tell(if (big) What.BIG_WAVE else What.WAVE, 8f, 2, wave)
    }

    /** A boss calls for [n] more. */
    fun call(n: Int) { repeat(n) { val k = level.foes[random.nextInt(level.foes.size)].let { if (it.cost > 4f && random.nextInt(3) > 0) level.foes[0] else it }; arrive(k, it * 0.5f) } }

    private fun arrive(k: FoeKind, behind: Float = 0f) {
        // Rows that have had less get more, so that no row stays safe and none is swamped.
        var row = 0; var least = Float.MAX_VALUE
        for (r in 0 until ROWS) { val v = rowLoad[r] + random.nextFloat() * 7f + if (r == lastRow) 2f else 0f; if (v < least) { least = v; row = r } }
        rowLoad[row] += k.cost; lastRow = row
        spawn(k, row, COLS + 0.3f + behind)
    }

    fun spawn(k: FoeKind, row: Int, x: Float): Foe? { val f = foes.firstOrNull { !it.live } ?: return null; f.set(k, row, x, tough); return f }

    private fun walk(f: Foe) {
        f.age += STEP_S; f.hurt += STEP_S; f.slow = max(0f, f.slow - STEP_S); f.hurry = max(0f, f.hurry - STEP_S)
        if (f.pushed > 0f) { val d = min(f.pushed, 7f * STEP_S); f.pushed -= d; f.x = min(COLS + 0.4f, f.x + d); f.biting = false; return }
        if (f.hop > 0f) { f.hop -= STEP_S / 0.7f; f.x = f.hopTo + (f.hopFrom - f.hopTo) * max(0f, f.hop); if (f.hop <= 0f) f.hop = -1f; return }
        val pace = (if (f.slow > 0f) GOO_SLOW else 1f) * (if (f.hurry > 0f) HURRY else 1f)
        if (f.kind == FoeKind.DRUMMER) for (o in foes) if (o.live && o.kind != FoeKind.DRUMMER && abs(o.row - f.row) <= 1 && abs(o.x - f.x) < 3.5f) o.hurry = 0.3f
        val p = if (f.flies) null else ahead(f)
        f.biting = p != null
        if (p == null) f.x -= f.kind.speed * pace * (if (tide && f.x > TIDE_COL && !f.flies) SURF else 1f) * STEP_S
        else if (f.kind == FoeKind.SPRING && f.hop == 0f && p.kind != Kind.CASTLE) { f.hop = 1f; f.hopFrom = f.x; f.hopTo = max(-0.4f, p.col - 0.8f); f.biting = false; tell(What.HOP, f.x, f.row) }
        else if (f.kind == FoeKind.BRICK) { f.bite += STEP_S * pace; if (f.bite >= 1.5f) { f.bite = 0f; nibble(p, 24f) } }
        else { f.bite += STEP_S * pace; if (f.bite >= 0.5f) { f.bite = 0f; nibble(p, 0.5f) } }
        if (f.x < PIN_AT) {
            if (pins[f.row] == 0) { pins[f.row] = 1; pinX[f.row] = -0.7f; pinsUsed++; tell(What.PIN, -0.6f, f.row) }
            else if (pins[f.row] == 2 && f.x < LOST_AT) lose()
        }
    }

    /** What [f] is about to bump into. */
    private fun ahead(f: Foe): Piece? {
        for (c in min(COLS - 1, (f.x + 0.5f).toInt()) downTo max(0, (f.x - 1.4f).toInt())) { val p = at(f.row, c) ?: continue; if (f.x - c in -0.35f..0.62f && p.turn == 0f) return p }
        return null
    }

    private fun nibble(p: Piece, much: Float) {
        p.hp -= much; p.hurt = 0f; p.asleep = 0f
        if (p.hp <= 0f && at(p.row, p.col) === p) { cells[p.row * COLS + p.col] = null; piecesLost++; tell(What.EATEN, p.col.toFloat(), p.row, p.kind.ordinal) }
    }

    private fun hurt(f: Foe, much: Float, through: Boolean = false, over: Boolean = false) {
        if (!f.live) return
        f.hurt = 0f
        var m = much
        if (f.armour > 0f && !(over && f.kind == FoeKind.BUTTON)) {
            val a = min(f.armour, m); f.armour -= a; m -= a
            tell(if (f.armour <= 0f) What.CRACK else What.CLINK, f.x, f.row, f.kind.ordinal)
            if (!through && m > 0f && much < 2f) m = 0f
        } else tell(What.HIT, f.x, f.row, f.kind.ordinal)
        f.hp -= m
        if (f.hp <= 0f) beat(f)
    }

    private fun beat(f: Foe) {
        f.live = false; beaten[f.kind.ordinal]++
        val was = mallet
        mallet = min(1f, mallet + f.kind.cost / MALLET_NEEDS * if (tool == Tool.MALLET) 1.35f else 1f)
        if (was < 1f && mallet >= 1f) tell(What.MALLET_READY, f.x, f.row)
        tell(What.BEATEN, f.x, f.row, f.kind.ordinal)
        if (f.kind == FoeKind.TWOLUMP && boss?.let { it.hp <= 0f } != true) { val r = f.row; val x = f.x; spawn(FoeKind.CRUMB, r, x - 0.15f); spawn(FoeKind.CRUMB, if (r == 0) 1 else if (r == ROWS - 1) r - 1 else r + if (random.nextBoolean()) 1 else -1, x + 0.3f); tell(What.SPLIT, x, r) }
        if (random.nextInt(9) == 0) lump(f.x.coerceIn(0f, 8f), f.row.toFloat())
    }

    /** [heavy] things break the last boss's crust; pellets only scratch it. */
    private fun hurt(b: Boss, much: Float, heavy: Boolean = false) {
        b.hurt = 0f
        if (b.crust > 0f) { b.crust -= if (heavy) much else much * 0.25f; tell(if (b.crust <= 0f) What.CRACK else What.CLINK, b.x - 0.8f, b.row, -1); return }
        b.hp -= much; mallet = min(1f, mallet + much / 420f)
        tell(What.HIT, b.x - 0.8f, b.row, -1)
    }

    // ---- The clay

    private fun onWheel(row: Int, col: Int) = place == Place.WHEEL && row in WHEEL_ROW..WHEEL_ROW + 2 && col in WHEEL_COL..WHEEL_COL + 2

    /** How fast this piece works: hot tiles and Lanterns hurry it. */
    fun pace(p: Piece): Float {
        var k = if (hot[p.row * COLS + p.col]) HOT else 1f
        if (p.kind != Kind.LANTERN && near(p, Kind.LANTERN) > 0) k *= LANTERN
        return k
    }
    private fun near(p: Piece, k: Kind): Int { var n = 0; for (r in p.row - 1..p.row + 1) for (c in p.col - 1..p.col + 1) { val q = at(r, c); if (q != null && q !== p && q.kind == k && q.asleep <= 0f) n++ }; return n }
    fun soaked(p: Piece) = tide && p.col > TIDE_COL

    /** The nearest one in this row between [from] and [to]. */
    private fun nearest(row: Int, from: Float, to: Float, ground: Boolean = false): Foe? {
        var best: Foe? = null
        for (f in foes) if (f.live && f.row == row && f.x >= from && f.x <= to && !(ground && f.flies) && (best == null || f.x < best.x)) best = f
        return best
    }
    private fun bossIn(row: Int, from: Float, to: Float) = boss?.takeIf { it.covers(row) && it.x - 0.8f in from..to }

    private fun work(p: Piece) {
        p.age += STEP_S; p.acted += STEP_S; p.hurt += STEP_S
        if (p.asleep > 0f) { p.asleep -= STEP_S; return }
        val n = near(p, Kind.CUDDLE); if (n > 0) { val most = p.kind.hp * if (tool == Tool.GLAZE) 1.33f else 1f; if (p.hp < most) p.hp = min(most, p.hp + (if (n > 1) MEND_MORE else MEND) * STEP_S) }
        if (p.turn > 0f || soaked(p)) return
        val x = p.col.toFloat(); val end = COLS + 0.1f
        if (p.burst > 0) { p.wait -= STEP_S; if (p.wait <= 0f) { p.burst--; pellet(p); p.wait = if (p.burst > 0) BURST_S else PELLET_S - 2 * BURST_S }; return }
        p.wait -= STEP_S * pace(p)
        when (p.kind) {
            Kind.GLOOP -> goo(p, x)
            Kind.SLAB, Kind.CASTLE, Kind.CUDDLE, Kind.LANTERN -> Unit
            else -> if (p.wait <= 0f) when (p.kind) {
                Kind.DOLLOP, Kind.HONEYPOT -> { p.wait = if (p.kind == Kind.DOLLOP) DOLLOP_S else HONEY_S; p.acted = 0f; lump(x + random.nextFloat() * 0.4f - 0.2f, p.row + 0.25f) }
                Kind.FLICK, Kind.TRIPLET -> if (nearest(p.row, x - 0.3f, end) != null || bossIn(p.row, x - 1f, end) != null) {
                    p.acted = 0f; pellet(p)
                    if (p.kind == Kind.TRIPLET) { p.burst = 2; p.wait = BURST_S } else p.wait = PELLET_S
                }
                Kind.POPPER -> { val to = nearest(p.row, x - 0.3f, end)?.let { it.x - it.kind.speed * 0.7f } ?: bossIn(p.row, x - 1f, end)?.let { it.x - 0.5f }
                    if (to != null) { p.acted = 0f; p.wait = POP_S; shoot(ShotKind.LOB, p.row, x)?.let { it.from = x; it.to = to; it.t = 0f }; tell(What.LOB, x, p.row) } }
                Kind.THUMPER -> { val b = bossIn(p.row, x - 1f, x + PUNCH_REACH)
                    if (b != null || nearest(p.row, x - 0.4f, x + PUNCH_REACH) != null) {
                        p.acted = 0f; p.wait = PUNCH_S; tell(What.PUNCH, x + 0.7f, p.row)
                        for (f in foes) if (f.live && f.row == p.row && f.x > x - 0.4f && f.x < x + PUNCH_REACH) hurt(f, PUNCH_HURT, through = true)
                        if (b != null) hurt(b, PUNCH_HURT, heavy = true)
                    } }
                Kind.PUFF -> if (nearest(p.row, x - 0.3f, x + PUFF_REACH) != null || bossIn(p.row, x - 1f, x + 2f) != null) {
                    p.acted = 0f; p.wait = PUFF_S; tell(What.PUFF, x, p.row)
                    for (f in foes) if (f.live && f.row == p.row && f.x > x - 0.3f && f.x < x + PUFF_REACH) f.pushed = PUFF_PUSH * when (f.kind) { FoeKind.BRICK -> 0.4f; FoeKind.FLUTTER -> 1.8f; else -> 1f }
                }
                Kind.MARBLE, Kind.BOULDER -> if (p.age > 0.8f && (nearest(p.row, x - 0.4f, x + ROLL_NEAR, ground = true) != null || bossIn(p.row, x - 1f, x + ROLL_NEAR) != null)) {
                    cells[p.row * COLS + p.col] = null
                    shoot(if (p.kind == Kind.MARBLE) ShotKind.MARBLE else ShotKind.BOULDER, p.row, x)?.let { it.hitA = 0; it.hitB = 0; it.hitBoss = false }
                    tell(What.ROLL, x, p.row)
                }
                else -> Unit
            }
        }
    }

    private fun goo(p: Piece, x: Float) {
        for (f in foes) if (f.live && !f.flies && f.row == p.row && f.x > x - 0.3f && f.x < x + GOO_REACH) {
            f.slow = 0.2f; f.hp -= GOO_HURT * STEP_S; if (p.acted > 0.6f) p.acted = 0f
            if (f.hp <= 0f) beat(f)
        }
    }

    private fun shoot(k: ShotKind, row: Int, x: Float): Shot? { val s = shots.firstOrNull { !it.live } ?: return null; s.live = true; s.kind = k; s.row = row; s.x = x; return s }
    private fun pellet(p: Piece) { p.acted = 0f; shoot(ShotKind.PELLET, p.row, p.col + 0.35f); tell(What.FLICK, p.col + 0.35f, p.row) }

    private fun fly(s: Shot) {
        when (s.kind) {
            ShotKind.PELLET -> {
                s.x += PELLET_SPEED * STEP_S
                if (s.x > COLS + 0.6f) { s.live = false; return }
                for (f in foes) if (f.live && f.row == s.row && f.hop <= 0f && abs(f.x - s.x) < 0.3f) { s.live = false; hurt(f, 1f); return }
                boss?.let { if (it.covers(s.row) && s.x > it.x - 0.8f) { s.live = false; hurt(it, 1f) } }
            }
            ShotKind.LOB -> {
                s.t += STEP_S / 0.75f; s.x = s.from + (s.to - s.from) * s.t
                if (s.t < 1f) return
                s.live = false; tell(What.SPLAT, s.to, s.row)
                for (f in foes) if (f.live && abs(f.row - s.row) <= 1 && abs(f.x - s.to) < POP_WIDE) hurt(f, if (f.row == s.row) POP_HURT else POP_HURT * 0.45f, through = true, over = true)
                boss?.let { if (it.covers(s.row) && abs(it.x - s.to) < 1.4f) hurt(it, POP_HURT * 1.2f, heavy = true) }
            }
            ShotKind.MARBLE, ShotKind.BOULDER -> {
                val big = s.kind == ShotKind.BOULDER
                s.x += ROLL_SPEED * STEP_S
                if (s.x > COLS + 0.8f) { s.live = false; return }
                for (i in foes.indices) { val f = foes[i]
                    if (!f.live || f.flies || abs(f.x - s.x) > 0.4f || abs(f.row - s.row) > (if (big) 1 else 0) || (if (i < 64) s.hitA shr i else s.hitB shr (i - 64)) and 1L != 0L) continue
                    if (i < 64) s.hitA = s.hitA or (1L shl i) else s.hitB = s.hitB or (1L shl (i - 64))
                    hurt(f, if (!big) MARBLE_HURT else if (f.row == s.row) BOULDER_HURT else BOULDER_SIDE, through = true)
                }
                boss?.let { if (it.covers(s.row) && s.x > it.x - 0.8f) { s.live = false; hurt(it, if (big) BOULDER_HURT else MARBLE_HURT, heavy = true) } }
            }
        }
    }

    private fun rollPin(r: Int) {
        pinX[r] += PIN_SPEED * STEP_S
        for (f in foes) if (f.live && f.row == r && abs(f.x - pinX[r]) < 0.6f) { f.hp = 0f; beat(f) }
        val b = boss
        if (b != null && b.covers(r) && pinX[r] > b.x - 0.8f) { hurt(b, PIN_BOSS, heavy = true); pins[r] = 2 }
        if (pinX[r] > COLS + 1f) { pins[r] = if (spare) 0 else 2; spare = false }
    }

    // ---- What a boss does

    /** Everything under a boss is squashed flat. */
    fun flatten(b: Boss) { for (p in cells) if (p != null && b.covers(p.row) && p.col > b.x - 1f) nibble(p, 9999f) }

    /** Marks [n] tiles, mostly with clay on them, to be hit in [s] seconds. */
    fun mark(n: Int, s: Float) {
        repeat(n) { k ->
            var i = random.nextInt(ROWS * COLS); var guard = 0
            while ((cells[i] == null || marks[i] > 0f) && guard++ < 40) i = random.nextInt(ROWS * COLS)
            marks[i] = s + k * 0.25f
        }
    }
    private fun blob(row: Int, col: Int) { tell(What.BLOB, col.toFloat(), row); at(row, col)?.let { nibble(it, BLOB_HURT) } }

    /** Sends Scuttles tumbling out from under it. */
    fun bowl(b: Boss) { for (r in b.row - 1..b.row + 1) if (r != b.row || b.third > 0) { spawn(FoeKind.SCUTTLE, r, b.x - 0.9f); spawn(FoeKind.SCUTTLE, r, b.x - 0.5f) } }

    /** Sends the busiest clay to sleep. A tap wakes it. */
    fun lull(n: Int) { repeat(n) { var i = random.nextInt(ROWS * COLS); var guard = 0; while ((cells[i] == null || cells[i]!!.asleep > 0f) && guard++ < 40) i = random.nextInt(ROWS * COLS); cells[i]?.let { p -> p.asleep = 12f } } }

    /** Whether something here can be seen in the Attic: near the pot, or by the light of yellow clay. */
    fun lit(row: Int, x: Float): Boolean {
        if (place != Place.ATTIC || x < 3.4f) return true
        for (p in cells) if (p != null && (p.kind == Kind.DOLLOP || p.kind == Kind.HONEYPOT || p.kind == Kind.LANTERN)) { val d = if (p.kind == Kind.LANTERN) 3.2f else 1.9f; val dx = p.col - x; val dy = (p.row - row).toFloat(); if (dx * dx + dy * dy < d * d) return true }
        return false
    }

    private companion object { val OPEN = arrayOf(intArrayOf(0, 1), intArrayOf(0, 1, 2), intArrayOf(0, 1, 2, 3)) }
}
