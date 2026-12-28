package io.github.realmrlogan.fizzwhisker.play

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.min
import kotlin.random.Random

/** What a day's run does differently. */
enum class Twist(val title: String, val line: String) {
    FLOATY("Floaty Day", "Everything falls slowly."),
    CORKS("Cork Storm", "Corks, corks and more corks."),
    RIDES("Ride Parade", "Crates all over the place."),
    RICH("Payday", "Every cap counts double."),
    WHISKERS("Whisker Day", "Every close shave pays 10 caps."),
}

/** Lays out what's on the way, bit by bit. There is always a way through: it follows a line that can be flown, and puts the traps around it. */
class Course(seed: Int, private val run: Run) {
    private val random = Random(seed)
    /** How far it has laid things out, and how high the way through is there. */
    var x = 0f; private set
    private var way = 3f
    private var last = -1; private var sinceGift = 0f; private var sinceCrate = 90f; private var laid = 0

    fun from(x: Float) { this.x = x; way = 3f; laid = 0; last = -1 }

    private fun between(a: Float, b: Float) = a + (b - a) * random.nextFloat()
    /** From 0 for a beginner to 1, and a little more for those who go round again. */
    private val hard get() = min(1.25f, run.x / 3000f + run.place.ordinal * 0.08f + run.lap * 0.25f)

    /** Moves on by [d], and the way through goes up or down by no more than can be flown in that time. */
    private fun on(d: Float) { x += d; val most = min(4.2f, d / run.pace * (3.1f + hard)); way = (way + between(-most, most)).coerceIn(1.5f, CEILING - 1.5f) }

    fun more() {
        val from = x
        if (laid == 0) { on(4f); caps() }
        else {
            val p = run.place.ordinal + run.lap * 6; val storm = run.twist == Twist.CORKS
            // Each kind of stretch, and from which place on it comes.
            var k: Int
            do k = random.nextInt(9) while (k == last || k == 3 && p < 1 && laid < 5 && !storm || k == 4 && p < 1 || k == 5 && p < 2 || k == 6 && p < 3 || k == 7 && p < 1 || k == 8 && p < 4)
            if (storm && random.nextInt(3) == 0) k = 3
            last = k
            when (k) { 0 -> caps(); 1 -> sparkers(3 + (hard * 4).toInt()); 2 -> gates(2 + (hard * 3).toInt()); 3 -> corks(2 + (hard * 3).toInt()); 4 -> beams(); 5 -> presses(3 + (hard * 2).toInt()); 6 -> heavies(4 + (hard * 3).toInt()); 7 -> spinners(3 + (hard * 2).toInt()); 8 -> medley() }
        }
        laid++
        sinceGift += x - from; sinceCrate += x - from
        gifts()
        bots(from)
    }

    private fun gifts() {
        val lucky = (if (run.wears(Gadget.LUCKY)) 2 else 1) * (if (run.twist == Twist.RIDES) 3 else 1)
        if (sinceCrate > 190f / lucky && random.nextInt(2) == 0) { on(5f); run.put(Kind.CRATE, x, way); sinceCrate = 0f; on(6f); return }
        if (sinceGift < 50f) return
        sinceGift = 0f; on(5f)
        run.put(when (random.nextInt(12)) { in 0..3 -> Kind.SHAKEN; in 4..6 -> Kind.BUBBLE; in 7..9 -> Kind.MAGNET; else -> Kind.MINT }, x, way)
        on(4f)
    }

    private fun bots(from: Float) { var at = from + between(0f, 6f); while (at < x) { if (random.nextInt(3) > 0) run.put(Kind.BOT, at, 0f)?.run { look = random.nextInt(2); vx = between(-1.2f, 0.8f) }; at += between(5f, 14f) } }

    /** A sparker beside the way through, with [half] units of room from the middle of it. */
    private fun sparker(above: Boolean, half: Float, slant: Boolean) {
        val room = if (above) CEILING - way - half else way - half
        if (room < 0.5f) return
        val a = if (!slant) PI.toFloat() / 2 else if (room < 1.1f || random.nextInt(4) == 0) 0f else between(0.5f, 2.6f)
        val tall = abs(kotlin.math.sin(a)); val long = min(between(1.0f, 1.9f), if (tall < 0.1f) 1.9f else (room - 0.1f) / 2 / tall)
        if (long < 0.35f) return
        val y = if (above) way + half + tall * long + between(0f, (room - 2 * tall * long).coerceAtLeast(0f)) * 0.5f else way - half - tall * long - between(0f, (room - 2 * tall * long).coerceAtLeast(0f)) * 0.5f
        run.put(Kind.SPARKER, x, y)?.run { size = long; turn = a }
    }

    /** Room to each side of the way through, and how much longer than need be it is to the next trap. Both get less in the first two places. */
    private val half get() = 1.95f - 0.75f * min(1f, hard * 1.2f)
    private val rest get() = 1.45f - 0.45f * min(1f, hard * 2.2f)

    /** Some caps along the way through. */
    private fun trail(n: Int) { for (i in 0 until n) run.put(Kind.CAP, x + (i - (n - 1) / 2f) * GRID, way) }

    private fun sparkers(n: Int) = repeat(n) { on(run.pace * rest * between(0.62f, 0.85f)); val above = if (way > 5f) false else if (way < 3f) true else random.nextBoolean(); sparker(above, half, true); if (it % 2 == 0) trail(3) }
    private fun gates(n: Int) = repeat(n) { on(run.pace * rest * between(0.95f, 1.2f)); sparker(true, half + 0.1f, false); sparker(false, half + 0.1f, false); trail(4) }
    private fun spinners(n: Int) = repeat(n) {
        on(run.pace * rest * between(0.95f, 1.2f)); val above = way < CEILING / 2; val room = if (above) CEILING - way else way; val r = min(1.6f, (room - half) / 2)
        run.put(Kind.SPARKER, x, if (above) way + half + r else way - half - r)?.run { size = r; turn = between(0f, 3f); spin = between(1.6f, 2.8f) * if (random.nextBoolean()) 1 else -1 }; trail(3)
    }
    private fun corks(n: Int) { on(3f); repeat(n) { run.put(Kind.CORK, x, 4f); x += run.pace * between(0.55f, 1.0f) }; x += run.pace * 1.6f; way = 4f }

    /** Beams right across, with one lane left free. */
    private fun beams() = repeat(if (hard > 0.6f) 3 else 2) {
        on(3f); val free = random.nextInt(4); val count = if (hard > 0.5f) 3 else 2; var put = 0
        for (i in 0 until 4) { val lane = (free + 1 + i) % 4; if (lane != free && put < count) { run.put(Kind.BEAM, x, LANES[lane]); put++ } }
        x += run.pace * (BEAM_AIM_S + BEAM_ON_S + 0.2f); way = LANES[free].coerceIn(1.5f, CEILING - 1.5f)
    }

    private fun presses(n: Int) { on(4f); val beat = between(1.5f, 2.1f); repeat(n) { i -> on(run.pace * rest * between(0.85f, 1.05f)); run.put(Kind.PRESS, x, way.coerceIn(2.6f, CEILING - 2.6f))?.run { size = half + 0.25f; weight = between(0.3f, 0.95f); turn = i * 1.3f; spin = beat }; way = way.coerceIn(2.6f, CEILING - 2.6f); trail(3) } }
    private fun heavies(n: Int) = repeat(n) { on(run.pace * rest * between(0.6f, 0.85f)); val above = way < CEILING / 2; val off = half + 0.55f; val sway = between(0.2f, 0.7f); run.put(Kind.HEAVY, x, if (above) way + off + sway else way - off - sway)?.run { weight = sway; turn = between(0f, 6f); spin = between(1.2f, 2.4f); vx = 0f }; if (it % 2 == 1) trail(3) }
    private fun medley() { presses(1); sparkers(2); heavies(2); spinners(1) }

    private fun caps() {
        val s = SHAPES[random.nextInt(SHAPES.size)]; val wide = s[0].length; val tall = s.size * GRID; on(3f)
        val top = (way + tall / 2).coerceIn(tall + 0.5f, CEILING - 0.6f); val look = random.nextInt(6)
        for (r in s.indices) for (c in 0 until wide) if (s[r][c] == '#') run.put(Kind.CAP, x + c * GRID, top - r * GRID)?.look = look
        x += wide * GRID; way = (top - tall / 2).coerceIn(1.5f, CEILING - 1.5f); on(2f)
    }

    companion object {
        val LANES = floatArrayOf(1.0f, 3.05f, 5.05f, 7.1f)
        private const val GRID = 0.62f
        private val SHAPES = arrayOf(
            arrayOf(".##.##.", "#######", "#######", ".#####.", "..###..", "...#..."),
            arrayOf("###.###.###.###", "#....#....#...#.", "##...#...#...#.", "#....#..#...#..", "#...###.###.###").map { it.take(15) }.toTypedArray(),
            arrayOf("....#....", "....##...", "########.", "#########", "########.", "....##...", "....#...."),
            arrayOf("############", "############", "############"),
            arrayOf("##......##......", "..##..##..##..##", "....##......##.."),
            arrayOf("..####..", ".######.", "##.##.##", "########", "#.####.#", ".#....#.", "..####.."),
            arrayOf("...##...", "...##...", "..####..", ".######.", ".######.", ".######.", ".######."),
            arrayOf("#...#...#...#", ".#.#.#.#.#.#.", "..#...#...#.."),
            arrayOf("...#...", "..###..", "#######", ".#####.", ".##.##.", "#.....#"),
        )
    }
}
