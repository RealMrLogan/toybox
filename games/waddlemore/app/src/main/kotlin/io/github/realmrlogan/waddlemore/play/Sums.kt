package io.github.realmrlogan.waddlemore.play

import kotlin.math.abs
import kotlin.math.max
import kotlin.random.Random

enum class Op(val mark: String) { PLUS("+"), MINUS("−"), TIMES("×"), DIVIDE("÷") }

/** What a sum practises. Saved by its place in the list, so only add at the end. */
enum class Skill(val title: String) {
    MORE("Which is more"), ADD("Adding"), TAKE("Taking away"), TENS("Tens and ones"), DOUBLE("Doubling"), TIMES("Times tables"), DIVIDE("Sharing out"), EXACT("Golden nests"),
}

/** How hard the sums are to begin with. The player picks one, and it can be changed at any time. Saved by its place in the list. */
enum class Stage(val title: String, val about: String, val example: String, val start: Int, val speed: Float) {
    COUNT("Count", "First sums, with dots to count", "1 + 2", 1, 2.6f),
    ADD("Add", "Adding and taking away", "4 + 3", 4, 2.8f),
    TENS("Tens", "Bigger numbers, and doubles", "20 + 7", 8, 3.0f),
    TIMES("Times", "Times tables, and sharing out", "5 × 4", 4, 3.0f),
    MASTER("Master", "Every table, all mixed up", "7 × 8", 6, 3.1f);

    val floor get() = ordinal * RUNGS
}

/** Steps inside each stage. The sums climb them as the player gets better. */
const val RUNGS = 6

/** One side of a gate. The flock changes by [op] and [value]; [body] is how the value is written, which may be a sum itself. */
class Sign(val op: Op, val value: Int, val skill: Skill, val body: String = "$value") {
    /** How many ducks there are after it, or -1 when [n] can't be shared out like that. */
    fun of(n: Int) = when (op) {
        Op.PLUS -> n + value; Op.MINUS -> max(0, n - value); Op.TIMES -> n * value
        Op.DIVIDE -> if (n % value == 0) n / value else -1
    }
    /** True when the value has to be worked out first. */
    val isSum get() = body != "$value"
    override fun toString() = "${op.mark}$body"
}

/** Two gates in a row, of which only one way through gives [target], or one gate when [second] is null. */
class Puzzle(val target: Int, val first: Array<Sign>, val second: Array<Sign>?)

/** Writes the sums: always possible, never two the same, and never more ducks than the road can hold. */
class Sums(private val random: Random) {
    private fun r(from: Int, to: Int) = if (to <= from) from else random.nextInt(from, to + 1)
    private fun <T> any(vararg of: T) = of[random.nextInt(of.size)]

    // ---- The kinds of sign

    private fun plus(v: Int) = Sign(Op.PLUS, v, if (v > 12) Skill.TENS else Skill.ADD)
    private fun minus(v: Int) = Sign(Op.MINUS, v, Skill.TAKE)
    private fun times(k: Int) = Sign(Op.TIMES, k, if (k == 2) Skill.DOUBLE else Skill.TIMES)
    private fun share(k: Int) = Sign(Op.DIVIDE, k, Skill.DIVIDE)
    /** a+b that comes to [v]. */
    private fun added(v: Int): Sign { val a = r(1, v - 1); return Sign(Op.PLUS, v, if (v > 20) Skill.TENS else Skill.ADD, "$a+${v - a}") }
    private fun left(v: Int, most: Int): Sign { val b = r(1, max(1, most - v)); return Sign(Op.PLUS, v, Skill.TAKE, "${v + b}−$b") }
    private fun product(a: Int, b: Int, op: Op = Op.PLUS) = Sign(op, a * b, Skill.TIMES, "$a×$b")
    private fun shared(a: Int, b: Int) = Sign(Op.PLUS, a, Skill.DIVIDE, "${a * b}÷$b")

    /** The most ducks at each step. */
    fun most(rung: Int) = MOST[rung.coerceIn(0, MOST.lastIndex)]

    /** Two signs of the kind that belongs to [rung], for a flock of [n]. They may turn out unfit: [pair] tries again. */
    private fun draw(rung: Int, n: Int): List<Sign> = when (rung) {
        0 -> { val a = r(1, 4); listOf(plus(a), plus(a + r(2, 3))) }
        1 -> { val a = r(1, 4); listOf(plus(a), plus(a + r(1, 2))) }
        2 -> { val a = r(1, 6); listOf(plus(a), plus(a + r(2, 3))) }
        3 -> { val a = r(2, 9); listOf(plus(a), plus(a + 1)) }
        4 -> if (random.nextBoolean()) listOf(plus(r(1, 6)), minus(r(1, 3))) else { val a = r(3, 9); listOf(plus(a), plus(a + r(1, 2))) }
        5 -> if (n > 6) { val a = r(1, 4); listOf(minus(a), minus(a + r(1, 3))) } else { val a = r(4, 9); listOf(plus(a), plus(a + 1)) }
        6 -> { val v = r(3, 8); listOf(added(v), plus(near(v, 2))) }
        7 -> { val v = r(4, 9); listOf(added(v), added(near(v, 2))) }
        8 -> if (n > 12) { val a = r(3, 8); listOf(minus(a), minus(near(a, 2))) } else { val v = r(6, 13); listOf(added(v), plus(near(v, 2))) }
        9 -> { val v = r(9, 17); listOf(added(v), added(near(v, 3))) }
        10 -> { val v = r(3, 9); listOf(left(v, 14), plus(near(v, 2))) }
        11 -> if (n <= 15 && random.nextBoolean()) listOf(times(2), plus(near(n, 2))) else { val v = r(5, 12); listOf(left(v, 20), added(near(v, 2))) }
        12 -> { val v = r(11, 29); listOf(plus(v), plus(any(v / 10 + v % 10 * 10, near(v, 6)))) }
        13 -> if (n in 6..34) listOf(times(2), plus(near(n, 4))) else { val v = r(10, 25); listOf(plus(v), added(near(v, 4))) }
        14 -> { val v = r(16, 34); listOf(added(v), plus(near(v, 4))) }
        15 -> if (n > 34) { val v = r(11, 24); listOf(minus(v), minus(near(v, 6))) } else { val v = r(15, 35); listOf(added(v), added(near(v, 5))) }
        16 -> { val v = r(24, 45); listOf(added(v), added(near(v, 5))) }
        17 -> { val v = r(12, 30); listOf(left(v, 50), added(near(v, 4))) }
        18 -> { val k = any(2, 3); listOf(times(k), plus(near(n * (k - 1), 4))) }
        19 -> { val v = any(2, 5, 10) to r(2, 6); listOf(product(v.first, v.second), plus(near(v.first * v.second, 4))) }
        20 -> if (random.nextBoolean()) { val k = r(2, 4); listOf(times(k), plus(near(n * (k - 1), 5))) } else { val a = r(3, 4); val b = r(3, 8); listOf(product(a, b), plus(near(a * b, 4))) }
        21 -> if (n > 24 && n % 2 == 0) listOf(share(2), minus(near(n / 2, 4))) else listOf(product(r(2, 5), r(3, 7)), product(r(2, 5), r(3, 7)))
        22 -> { val k = any(5, 2, 10, 3); if (n > 24 && n % k == 0) listOf(share(k), minus(near(n - n / k, 4))) else listOf(product(any(3, 4, 5), r(4, 9)), product(any(3, 4, 5), r(4, 9))) }
        23 -> { val k = r(2, 5); val a = r(3, 6); listOf(times(k), product(a, (Math.round(n * (k - 1) / a.toFloat()) + r(-1, 1)).coerceIn(2, 10))) }
        24 -> listOf(product(r(6, 9), r(3, 9)), product(r(4, 9), r(4, 9)))
        25 -> { val k = r(3, 6); if (n > 24 && n % k == 0) { val a = r(3, 9); listOf(share(k), product(a, ((n - n / k) / a).coerceIn(1, 12), Op.MINUS)) } else { val a = r(4, 9); val b = r(6, 9); listOf(product(a, b), added(near(a * b, 4))) } }
        26 -> { val a = r(3, 9); val b = r(4, 8); val c = r(1, 9); val v = a * b + c; listOf(Sign(Op.PLUS, v, Skill.TIMES, "$a×$b+$c"), any(product(r(5, 9), r(5, 9)), added(near(v, 5)))) }
        27 -> { val k = r(3, 6); val a = r(6, 9); listOf(times(k), product(a, (Math.round(n * (k - 1) / a.toFloat()) + r(-1, 1)).coerceIn(2, 12))) }
        28 -> { val v = r(4, 9); listOf(shared(v, r(4, 9)), any(shared(near(v, 2), r(3, 9)), left(near(v, 2), 60))) }
        else -> draw(r(20, 28), n)
    }

    /** Something close to [v], but not [v]. */
    private fun near(v: Int, by: Int): Int { val d = r(1, by); return if (random.nextBoolean() || v - d < 1) v + d else v - d }

    /** The signs for a gate of [lanes], when [n] ducks come to it. No two make the same. */
    fun gate(n: Int, rung: Int, lanes: Int = 2): Array<Sign> {
        val floor = rung / RUNGS * RUNGS; val most = most(rung)
        if (n > most * 0.62f && rung >= 4) shrink(n, rung)?.let { return filled(it, n, lanes) }
        for (go in 0 until 60) {
            val step = max(floor, rung - when (random.nextInt(10)) { 0 -> 2; 1, 2, 3 -> 1; else -> 0 })
            val out = ArrayList(draw(if (go < 40) step else floor, n))
            if (lanes == 3) out += draw(step, n).random(random)
            if (fits(out, n, most)) { out.shuffle(random); return out.toTypedArray() }
        }
        val v = r(1, 4); return filled(if (n + v + 2 <= HARD_MOST) shuffled(plus(v), plus(v + 2)) else shuffled(minus(v), minus(v + 2)), n, lanes) // always fits
    }

    /** A sign for every lane: a third small one when there are only two. */
    private fun filled(two: Array<Sign>, n: Int, lanes: Int): Array<Sign> {
        if (two.size >= lanes) return two
        for (v in 1..9) for (s in arrayOf(minus(v), plus(v))) if (s.of(n) in 1..HARD_MOST && two.none { it.of(n) == s.of(n) }) return (two.toList() + s).shuffled(random).toTypedArray()
        error("no third sign for $n")
    }

    /** A gate and the number to bring through it, which only one of its signs makes. That isn't always the biggest. */
    fun test(n: Int, rung: Int, lanes: Int = 2): Puzzle {
        val signs = gate(n, rung, lanes); val ends = signs.map { it.of(n) }
        return Puzzle(if (random.nextInt(10) < 5) ends.max() else ends.random(random), signs, null)
    }

    private fun shuffled(a: Sign, b: Sign) = if (random.nextBoolean()) arrayOf(a, b) else arrayOf(b, a)

    private fun fits(signs: List<Sign>, n: Int, most: Int): Boolean {
        for ((i, s) in signs.withIndex()) {
            val v = s.of(n); if (v < 1 || v > most || s.value < 1) return false
            for (j in 0 until i) if (signs[j].of(n) == v || signs[j].toString() == s.toString()) return false
        }
        return true
    }

    /** When the road is full: which way loses fewer? */
    private fun shrink(n: Int, rung: Int): Array<Sign>? {
        repeat(30) {
            val v = when { rung < 6 -> r(1, 5); rung < 12 -> r(3, 9); rung < 18 -> r(11, 30); else -> r(n / 3, n * 3 / 4) }
            val a = when {
                rung >= 18 && random.nextInt(3) > 0 -> { val k = if (rung >= 24) r(2, 6) else any(2, 2, 5, 10, 3); if (n % k == 0) share(k) else minus(v) }
                rung >= 24 -> { val k = r(6, 9); product(k, (v / k).coerceIn(2, 12), Op.MINUS) }
                else -> minus(v)
            }
            val lose = n - a.of(n); val b = if (rung >= 18 && a.op == Op.DIVIDE && random.nextBoolean() && rung >= 24) { val k = r(6, 9); product(k, Math.round(lose / k.toFloat()).coerceIn(2, 12), Op.MINUS) } else minus(near(lose, max(2, lose / 6)))
            if (a.of(n) >= 2 && b.of(n) >= 2 && a.of(n) != b.of(n)) return shuffled(a, b)
        }
        return null
    }

    /** A golden nest: exactly one way through [steps] gates brings the number it wants. */
    fun puzzle(n: Int, rung: Int, steps: Int): Puzzle {
        val most = most(rung); val round = if (rung < 6) listOf(5, 10) else if (rung < 12) listOf(10, 15, 20) else emptyList()
        if (steps == 2) repeat(120) {
            val a = simple(n, rung); val na = a.map { it.of(n) }; if (!fits(a, n, most)) return@repeat
            val b = simple(na[random.nextInt(2)], rung)
            val ends = na.flatMap { m -> b.map { it.of(m) } }
            if (ends.any { it < 1 || it > most } || ends.toSet().size != 4 || b[0].toString() == b[1].toString()) return@repeat
            return Puzzle(ends.random(random), arrayOf(a[0], a[1]), arrayOf(b[0], b[1]))
        }
        repeat(80) { go ->
            // Making five, ten or twenty comes first, where that's what there is to learn.
            val target = round.firstOrNull { it - n in 1..9 }?.takeIf { go < 30 && random.nextInt(3) > 0 }
            val a = if (target != null) (if (rung >= 7 && target - n > 1 && random.nextBoolean()) added(target - n) else plus(target - n)) else simple(n, rung)[0]
            val end = a.of(n); val b = if (a.op == Op.MINUS) minus(near(a.value, 2)) else if (a.op == Op.PLUS) (if (a.isSum) added(max(2, near(a.value, 2))) else plus(near(a.value, 2))) else plus(near(max(1, abs(end - n)), 4))
            if (end in 1..most && b.of(n) in 1..most && b.of(n) != end) return Puzzle(end, shuffled(a, b), null)
        }
        return if (n < HARD_MOST - 3) Puzzle(n + 2, shuffled(plus(2), plus(1)), null) else Puzzle(n - 2, shuffled(minus(2), minus(1)), null)
    }

    /** Easier signs than [gate] has, because a nest needs them put together. */
    private fun simple(n: Int, rung: Int): List<Sign> {
        val big = n > most(rung) / 2
        fun one(): Sign = when {
            rung < 6 -> if (rung >= 4 && n > 5 && r(0, 3) == 0) minus(r(1, 3)) else plus(r(1, 5))
            rung < 12 -> if (big || r(0, 2) == 0) minus(r(2, max(2, minOf(9, n - 2)))) else if (rung == 11 && n < 12 && r(0, 2) == 0) times(2) else plus(r(2, 9))
            rung < 18 -> if (big || r(0, 2) == 0) minus(any(10, r(5, 15), 20)) else if (n < 25 && r(0, 2) == 0) times(2) else plus(any(10, 20, r(8, 24)))
            else -> {
                val top = if (rung < 24) 5 else 9; val ks = (2..top).filter { n % it == 0 }
                if (big && ks.isNotEmpty() && r(0, 3) > 0) share(ks.random(random)) else if (big || r(0, 3) == 0) minus(r(3, max(4, n / 2))) else if (r(0, 2) > 0) times(r(2, top)) else plus(r(5, 25))
            }
        }
        return listOf(one(), one())
    }

    companion object {
        /** Never more ducks than this on a road, whatever the sums. */
        const val HARD_MOST = 200
        private val MOST = intArrayOf(14, 16, 18, 20, 20, 20, 28, 30, 32, 36, 38, 40, 60, 70, 80, 90, 99, 99, 100, 110, 120, 130, 140, 144, 160, 170, 180, 190, 200, 200)
        val TOP = MOST.lastIndex
    }
}
