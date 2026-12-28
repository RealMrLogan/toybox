package io.github.realmrlogan.sparklode.play

import kotlin.math.abs
import kotlin.math.max
import kotlin.random.Random

const val SIDE = 8
const val CELLS = SIDE * SIDE

private const val BLAST_S = 0.032f  // for a blast to get one cell further
private const val PRISM_S = 0.045f  // between two stones that a prism takes
private const val HEAVY = 46f       // cells per second, each second
private const val FASTEST = 19f     // cells per second
private const val SHUFFLES = 60

/**
 * The wall of stones and what happens in it. It knows no moves, goals or stars: see [Run].
 *
 * Whatever is about to go has a fuse, and goes when the fuse has burnt down, which may light others. When nothing burns, what is loose falls.
 * With [refill] off nothing new comes in, which is how a move is tried out before it's made.
 */
class Board(seed: Int, var colours: Int = 6, private val refill: Boolean = true, val events: Events? = null) {
    val what = IntArray(CELLS) { NOTHING }
    val power = Array(CELLS) { Power.NONE }
    val ice = IntArray(CELLS)
    val earth = IntArray(CELLS)
    /** How many more knocks a rock takes. */
    val hard = IntArray(CELLS)
    /** Rocks with gold in them. */
    val loot = BooleanArray(CELLS)
    val hole = BooleanArray(CELLS)
    /** Seconds until it goes; below 0 when it's staying. */
    val fuse = FloatArray(CELLS) { -1f }
    /** Cells still to fall, against the way that [pull] points. */
    val away = FloatArray(CELLS)
    private val speed = FloatArray(CELLS)
    /** Seconds since it landed. */
    val landed = FloatArray(CELLS) { 9f }
    var pull = Pull.DOWN

    /** Counted since the run began. */
    val gathered = IntArray(Gem.ALL.size)
    var popped = 0
    var fired = 0
    var geodes = 0
    var gold = 0
    /** Embers put out since this was last set to 0. */
    var doused = 0

    private val random = Random(seed)
    private val across = IntArray(CELLS); private val down = IntArray(CELLS) // how long the line through a cell is
    private val group = IntArray(CELLS); private val stack = IntArray(CELLS); private val seen = BooleanArray(CELLS)
    private val line = IntArray(SIDE)

    fun copyFrom(b: Board) {
        b.what.copyInto(what); b.power.copyInto(power); b.ice.copyInto(ice); b.earth.copyInto(earth); b.hard.copyInto(hard); b.loot.copyInto(loot); b.hole.copyInto(hole)
        fuse.fill(-1f); away.fill(0f); pull = b.pull; colours = b.colours
        b.gathered.copyInto(gathered); popped = b.popped; fired = b.fired; geodes = b.geodes; gold = b.gold; doused = 0
    }

    fun isGem(i: Int) = what[i] in 0 until PRISM
    /** Stays where it is when others fall; they go behind it. */
    fun stuck(i: Int) = hole[i] || what[i] == ROCK || what[i] == EMBER || ice[i] > 0
    fun movable(i: Int) = !stuck(i) && what[i] != NOTHING
    fun adjacent(a: Int, b: Int) = abs(a % SIDE - b % SIDE) + abs(a / SIDE - b / SIDE) == 1
    fun count(kind: Int): Int { var n = 0; for (i in 0 until CELLS) if (!hole[i] && what[i] == kind) n++; return n }
    fun total(of: IntArray): Int { var n = 0; for (i in 0 until CELLS) n += of[i]; return n }

    // ---- Swapping

    private fun exchange(a: Int, b: Int) { val w = what[a]; what[a] = what[b]; what[b] = w; val p = power[a]; power[a] = power[b]; power[b] = p }

    private fun special(a: Int, b: Int): Boolean {
        val pa = what[a] == PRISM; val pb = what[b] == PRISM
        if (pa || pb) return (pa || isGem(a)) && (pb || isGem(b))
        return isGem(a) && isGem(b) && power[a] != Power.NONE && power[b] != Power.NONE
    }

    /** Whether swapping these would do something. */
    fun works(a: Int, b: Int): Boolean {
        if (!adjacent(a, b) || !movable(a) || !movable(b)) return false
        if (special(a, b)) return true
        if (what[a] == what[b]) return false
        exchange(a, b)
        val yes = inLine(a) || inLine(b)
        exchange(a, b)
        return yes
    }

    private fun inLine(i: Int): Boolean {
        val w = what[i]; if (w !in 0 until PRISM) return false
        return 1 + same(i, -1, 0, w) + same(i, 1, 0, w) >= 3 || 1 + same(i, 0, -1, w) + same(i, 0, 1, w) >= 3
    }

    private fun same(i: Int, dx: Int, dy: Int, w: Int): Int {
        var x = i % SIDE + dx; var y = i / SIDE + dy; var n = 0
        while (x in 0 until SIDE && y in 0 until SIDE && !hole[y * SIDE + x] && what[y * SIDE + x] == w) { n++; x += dx; y += dy }
        return n
    }

    /** Swaps [a] into [b], and lights what that sets off. */
    fun swap(a: Int, b: Int) {
        val both = special(a, b)
        exchange(a, b)
        if (both) combine(b, a) else matches(b, a)
    }

    /** Two powers meet at [at]; the one that was moved is there now, and the other came to [from]. */
    private fun combine(at: Int, from: Int) {
        val p = power[at]; val q = power[from]
        if (what[at] == PRISM || what[from] == PRISM) {
            fired++
            if (what[at] == PRISM && what[from] == PRISM) {
                what[at] = NOTHING; what[from] = NOTHING; uncover(at); uncover(from); popped += 2
                events?.add(What.FIRE, at, 2, PRISM)
                for (i in 0 until CELLS) light(i, 0.1f + BLAST_S * 1.6f * distance(at, i))
                return
            }
            val prism = if (what[at] == PRISM) at else from; val other = if (prism == at) from else at
            val colour = what[other]; val with = power[other]
            what[prism] = NOTHING; uncover(prism); popped++
            takeColour(prism, colour, with)
            return
        }
        // The two become one bigger blast.
        power[at] = Power.NONE; power[from] = Power.NONE; fired += 2
        light(at, 0f); light(from, 0f)
        val beams = (if (p != Power.BURST) 1 else 0) + if (q != Power.BURST) 1 else 0
        events?.add(What.FIRE, at, 2, what[at], if (beams == 0) Power.BURST else Power.ROW)
        if (beams == 0) { square(at, 2); return }
        if (beams == 1) events?.add(What.FIRE, at, 2, what[at], Power.BURST)
        events?.add(What.FIRE, at, 2, what[at], Power.COLUMN)
        val wide = if (beams == 1) 1 else 0
        for (i in 0 until CELLS) if (abs(i / SIDE - at / SIDE) <= wide || abs(i % SIDE - at % SIDE) <= wide) light(i, BLAST_S * distance(at, i))
    }

    private fun distance(a: Int, b: Int) = max(abs(a % SIDE - b % SIDE), abs(a / SIDE - b / SIDE)).toFloat()

    // ---- Matching

    /** Finds every line of three or more and lights it. A new power goes where the player's stone went, if it's part of the line. Returns how many were found. */
    fun matches(moved: Int = -1, other: Int = -1): Int {
        for (i in 0 until CELLS) {
            across[i] = 0; down[i] = 0; seen[i] = false
            if (hole[i] || !isGem(i)) continue
            across[i] = 1 + same(i, -1, 0, what[i]) + same(i, 1, 0, what[i]); down[i] = 1 + same(i, 0, -1, what[i]) + same(i, 0, 1, what[i])
        }
        var found = 0
        for (i in 0 until CELLS) if (!seen[i] && (across[i] >= 3 || down[i] >= 3)) { gather(i, moved, other); found++ }
        return found
    }

    /** One match: all the lines of one colour that hang together. */
    private fun gather(start: Int, moved: Int, other: Int) {
        val colour = what[start]; var n = 0; var top = 0
        stack[top++] = start; seen[start] = true
        while (top > 0) {
            val i = stack[--top]; group[n++] = i
            for (d in 0 until 4) {
                val x = i % SIDE + DX[d]; val y = i / SIDE + DY[d]; if (x !in 0 until SIDE || y !in 0 until SIDE) continue
                val j = y * SIDE + x
                if (seen[j] || hole[j] || what[j] != colour) continue
                // Only along a line that counts.
                if ((if (d < 2) across[i] else down[i]) >= 3) { seen[j] = true; stack[top++] = j }
            }
        }
        var longest = 0; var corner = -1; var middle = -1; var free = -1
        for (k in 0 until n) {
            val i = group[k]; longest = maxOf(longest, across[i], down[i])
            if (stuck(i) || power[i] != Power.NONE) continue // a power that's part of the line goes off, so the new one needs another place
            free = i
            if (across[i] >= 3 && down[i] >= 3) corner = i
            if (i == moved || i == other && middle != moved) middle = i
        }
        val cross = corner >= 0
        val at = when { middle >= 0 -> middle; corner >= 0 -> corner; else -> free }
        events?.add(What.MATCH, if (at >= 0) at else start, n, colour)
        for (k in 0 until n) for (d in 0 until 4) { // knocks on what's beside it
            val x = group[k] % SIDE + DX[d]; val y = group[k] / SIDE + DY[d]; if (x !in 0 until SIDE || y !in 0 until SIDE) continue
            val j = y * SIDE + x; if (!hole[j] && (what[j] == ROCK || what[j] == EMBER)) light(j, 0.05f)
        }
        val makes = at >= 0 && (longest >= 4 || cross)
        for (k in 0 until n) if (!makes || group[k] != at) light(group[k], 0.02f)
        if (!makes) return
        val level = across[at] >= down[at]
        tally(at); uncover(at)
        if (longest >= 5) { what[at] = PRISM; power[at] = Power.NONE } else power[at] = when { cross -> Power.BURST; level -> Power.COLUMN; else -> Power.ROW }
        events?.add(What.MADE, at, n, what[at], power[at])
    }

    // ---- Going

    fun light(i: Int, after: Float) {
        if (hole[i] || what[i] == NOTHING || what[i] == GEODE) return
        if (fuse[i] < 0f || after < fuse[i]) fuse[i] = after
    }

    /** Hits a square around [at], as the mole does. */
    fun square(at: Int, r: Int) { for (i in 0 until CELLS) if (distance(at, i) <= r) light(i, BLAST_S * 1.5f * distance(at, i)) }

    /** Lets the fuses burn. True while any still does. */
    fun burn(dt: Float): Boolean {
        var any = false
        for (i in 0 until CELLS) if (fuse[i] >= 0f) { fuse[i] -= dt; if (fuse[i] <= 0f) { fuse[i] = -1f; go(i) } }
        for (i in 0 until CELLS) if (fuse[i] >= 0f) any = true
        return any
    }

    private fun tally(i: Int) { popped++; if (isGem(i)) gathered[what[i]]++ }
    private fun uncover(i: Int) { if (earth[i] > 0) { earth[i]--; events?.add(What.DIG, i, earth[i]) } }

    private fun go(i: Int) {
        val w = what[i]
        if (ice[i] > 0) { ice[i]--; events?.add(What.CRACK, i, ice[i]); return }
        when (w) {
            NOTHING, GEODE -> return
            ROCK -> {
                if (--hard[i] > 0) { events?.add(What.CHIP, i, hard[i]); return }
                events?.add(What.BREAK, i); what[i] = NOTHING
                if (loot[i]) { loot[i] = false; gold++; events?.add(What.LOOT, i) }
            }
            EMBER -> { what[i] = NOTHING; doused++; events?.add(What.DOUSE, i) }
            else -> {
                val p = power[i]
                tally(i); what[i] = NOTHING; power[i] = Power.NONE
                events?.add(What.POP, i, 0, w, p)
                uncover(i)
                if (w == PRISM) { fired++; takeColour(i, commonest(), Power.NONE) } else if (p != Power.NONE) { fired++; fire(i, p, w) }
            }
        }
    }

    private fun fire(at: Int, p: Power, colour: Int) {
        events?.add(What.FIRE, at, 1, colour, p)
        for (i in 0 until CELLS) {
            val dx = abs(i % SIDE - at % SIDE); val dy = abs(i / SIDE - at / SIDE)
            if (when (p) { Power.ROW -> dy == 0; Power.COLUMN -> dx == 0; else -> dx + dy <= 2 }) light(i, BLAST_S * maxOf(dx, dy, 1))
        }
    }

    /** A prism takes every stone of a colour, one after another. With a power, each of them gets that first. */
    private fun takeColour(at: Int, colour: Int, with: Power) {
        events?.add(What.FIRE, at, 1, PRISM)
        if (colour !in 0 until PRISM) return
        var k = 0
        for (i in 0 until CELLS) if (!hole[i] && what[i] == colour) {
            if (with != Power.NONE && power[i] == Power.NONE) power[i] = if (with == Power.BURST) with else if (k % 2 == 0) Power.ROW else Power.COLUMN
            light(i, 0.16f + PRISM_S * k++ + if (with != Power.NONE) 0.25f else 0f)
        }
    }

    private fun commonest(): Int { var best = 0; var most = -1; for (g in 0 until colours) { val n = count(g); if (n > most) { most = n; best = g } }; return best }

    // ---- Falling

    /** Closes the gaps, and lets new stones in from the far side. True if anything has to fall. */
    fun fall(): Boolean {
        var any = false
        val upright = pull.dx == 0; val sign = pull.dx + pull.dy
        for (k in 0 until SIDE) {
            var n = 0
            for (j in 0 until SIDE) { val along = if (sign > 0) SIDE - 1 - j else j; val i = if (upright) along * SIDE + k else k * SIDE + along; if (!stuck(i)) line[n++] = i }
            var to = 0
            for (from in 0 until n) {
                val i = line[from]; if (what[i] == NOTHING) continue
                val t = line[to++]; if (t == i) continue
                what[t] = what[i]; power[t] = power[i]; what[i] = NOTHING; power[i] = Power.NONE
                drop(t, gap(t, i)); any = true
            }
            if (!refill) continue
            val edge = if (sign > 0) -1 else SIDE
            for (fresh in 0 until n - to) {
                val t = line[to + fresh]; val along = if (upright) t / SIDE else t % SIDE
                what[t] = random.nextInt(colours); power[t] = Power.NONE
                drop(t, abs(along - (edge - sign * fresh)).toFloat()); any = true
            }
        }
        return any
    }

    private fun gap(a: Int, b: Int) = (abs(a % SIDE - b % SIDE) + abs(a / SIDE - b / SIDE)).toFloat()
    private fun drop(i: Int, far: Float) { away[i] = far; speed[i] = 0f }

    /** Everything loose comes in from above, column after column. */
    fun dropIn() { for (i in 0 until CELLS) if (movable(i)) drop(i, SIDE + 1f + (i % SIDE) * 0.55f + (SIDE - i / SIDE) * 0.35f) }

    /** Moves what's falling. True while anything still does. */
    fun move(dt: Float): Boolean {
        var any = false
        for (i in 0 until CELLS) {
            if (away[i] <= 0f) { landed[i] += dt; continue }
            speed[i] = minOf(FASTEST, speed[i] + HEAVY * dt); away[i] -= speed[i] * dt
            if (away[i] <= 0f) { away[i] = 0f; landed[i] = 0f; events?.add(What.LAND, i, speed[i].toInt()) } else any = true
        }
        return any
    }

    /** Takes in the geodes that have come to the edge where the [cart] stands. */
    fun deliver(cart: Pull): Boolean {
        var any = false
        for (i in 0 until CELLS) if (what[i] == GEODE && ice[i] == 0 && last(i, cart.dy * SIDE + cart.dx)) { what[i] = NOTHING; geodes++; events?.add(What.GEODE, i); any = true }
        return any
    }

    /** Whether there's nothing but holes from here on. */
    private fun last(i: Int, step: Int): Boolean {
        var j = i
        while (true) {
            if (step == 1 && j % SIDE == SIDE - 1 || step == -1 && j % SIDE == 0) return true
            j += step
            if (j !in 0 until CELLS) return true
            if (!hole[j]) return false
        }
    }

    // ---- Filling and mixing

    private fun fits(i: Int, colour: Int): Boolean { val was = what[i]; what[i] = colour; val bad = inLine(i); what[i] = was; return !bad }

    /** Fills what's empty with nothing that matches yet. */
    fun fill() {
        for (i in 0 until CELLS) if (!hole[i] && what[i] == NOTHING) {
            var c = random.nextInt(colours); var tries = 0
            while (!fits(i, c) && tries++ < colours) c = (c + 1) % colours
            what[i] = c
        }
        if (!anyMove()) shuffle()
    }

    fun anyMove(): Boolean {
        for (i in 0 until CELLS) { if (i % SIDE < SIDE - 1 && works(i, i + 1)) return true; if (i < CELLS - SIDE && works(i, i + SIDE)) return true }
        return false
    }

    /** Mixes the loose stones until there's something to do and nothing goes by itself. */
    fun shuffle() {
        repeat(SHUFFLES) { round ->
            for (i in CELLS - 1 downTo 1) { val j = random.nextInt(i + 1); if (loose(i) && loose(j)) exchange(i, j) }
            if (round > SHUFFLES / 2) for (i in 0 until CELLS) if (loose(i) && power[i] == Power.NONE && isGem(i)) what[i] = random.nextInt(colours)
            // Break up what matches by itself.
            for (i in 0 until CELLS) if (loose(i) && isGem(i) && inLine(i)) for (c in 0 until colours) if (fits(i, c)) { what[i] = c; break }
            if (!anyLine() && anyMove()) return
        }
        for (i in 0 until CELLS) if (loose(i) && isGem(i)) { what[i] = PRISM; power[i] = Power.NONE; return }
    }

    private fun loose(i: Int) = movable(i) && what[i] != GEODE
    private fun anyLine(): Boolean { for (i in 0 until CELLS) if (!hole[i] && inLine(i)) return true; return false }

    /** Fire creeps to one stone beside it. */
    fun spread() {
        var n = 0
        for (i in 0 until CELLS) if (what[i] == EMBER && !hole[i]) for (d in 0 until 4) {
            val x = i % SIDE + DX[d]; val y = i / SIDE + DY[d]; if (x !in 0 until SIDE || y !in 0 until SIDE) continue
            val j = y * SIDE + x
            if (!hole[j] && isGem(j) && ice[j] == 0 && random.nextInt(++n) == 0) stack[0] = j // each is as likely
        }
        if (n > 0) { val j = stack[0]; what[j] = EMBER; power[j] = Power.NONE; events?.add(What.SPREAD, j) }
    }

    /** Turns a loose stone into one with a power, for the finale. Returns its cell, or -1. */
    fun charge(): Int {
        var pick = -1; var n = 0
        for (i in 0 until CELLS) if (loose(i) && isGem(i) && power[i] == Power.NONE && random.nextInt(++n) == 0) pick = i
        if (pick >= 0) { power[pick] = when (random.nextInt(5)) { 0 -> Power.BURST; 1, 2 -> Power.ROW; else -> Power.COLUMN }; events?.add(What.MADE, pick, 0, what[pick], power[pick]) }
        return pick
    }

    /** Sets off everything that has a power. True if there was any. */
    fun fireAll(): Boolean {
        var k = 0
        for (i in 0 until CELLS) if (!hole[i] && (what[i] == PRISM || isGem(i) && power[i] != Power.NONE)) light(i, 0.07f * k++)
        return k > 0
    }

    /** Everything moves up a row, and [below] fills the new one at the foot. */
    fun rise(below: (Int) -> Unit) {
        for (i in 0 until CELLS - SIDE) { val j = i + SIDE; what[i] = what[j]; power[i] = power[j]; hard[i] = hard[j]; loot[i] = loot[j]; ice[i] = ice[j]; earth[i] = earth[j]; landed[i] = 9f }
        for (i in CELLS - SIDE until CELLS) { what[i] = NOTHING; power[i] = Power.NONE; hard[i] = 0; loot[i] = false; ice[i] = 0; earth[i] = 0; below(i) }
    }

    private companion object { val DX = intArrayOf(-1, 1, 0, 0); val DY = intArrayOf(0, 0, -1, 1) }
}
