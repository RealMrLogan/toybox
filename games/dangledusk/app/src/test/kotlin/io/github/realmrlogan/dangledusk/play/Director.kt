package io.github.realmrlogan.dangledusk.play

import java.io.File
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.ln
import kotlin.random.Random

/** Turns tools/scenes.txt into Scenes.kt: see the top of that file. Run it with the names of both, and the numbers of the scenes to do again, or none for all. */
object Director {
    private const val VERSIONS = 500; private const val ENOUGH = 40; private const val FIRST = 400; private const val DEEP = 4000

    @JvmStatic fun main(a: Array<String>) {
        val plans = File(a[0]).readLines().filter { it.isNotBlank() && !it.startsWith("#") }; val out = File(a[1])
        val old = if (out.exists()) out.readText().substringAfter("\"\"\"").substringBefore("\"\"\"").trim().lines() else emptyList()
        val which = a.drop(2).map { it.toInt() - 1 }.ifEmpty { plans.indices.toList() }
        val made = which.parallelStream().map { i -> i to if (" boss " in plans[i]) plans[i] else make(i, plans[i], old.getOrNull(i)) }.toList().toMap()
        val all = plans.indices.map { made[it] ?: old.getOrNull(it) ?: plans[it] }
        out.writeText("package io.github.realmrlogan.dangledusk.play\n\n/** Every scene in turn, one to a line. Written by Director in the tests from tools/scenes.txt; what the words mean is in [Level]. */\ninternal const val SCENES = \"\"\"\n" + all.joinToString("\n") + "\n\"\"\"\n")
    }

    private val loose = Regex("(-?[0-9.]+)~([0-9.]+)")
    private fun Random.near(d: Float) = (nextFloat() * 2 - 1) * d
    private fun tidy(v: Float) = "${Math.round(v * 20) / 20f}"
    /** The plan with everything that has a ~ moved. When that doesn't work out, [wild] goes up from 0, and everything moves. */
    private fun vary(plan: String, dice: Random, wild: Float) = plan.split(';').joinToString("; ") { line ->
        val w = line.trim().split(' ').toMutableList(); val what = w[0]
        for (i in 1 until w.size) { if (what == "tip") break; val m = loose.matchEntire(w[i])
            if (m != null) w[i] = tidy(m.groupValues[1].toFloat() + dice.near(m.groupValues[2].toFloat() * (1 + wild)))
            val place = what !in listOf("pin", "rail", "spark", "draught", "reel") && (i <= 2 || what == "door" && i in 4..5)
            if (place && wild > 0f) w[i] = tidy((w[i].toFloat() + dice.near(wild * 0.8f)).coerceIn(1.2f, if (i % 3 == 1) 14.8f else 8f)) }
        w.joinToString(" ")
    }
    private fun Float.short() = "%.2f".format(this).trimEnd('0').trimEnd('.')

    /** Nothing lies on the friend, the spark, or another thing. */
    private fun clear(l: Level): Boolean {
        fun gap(p: Part, x: Float, y: Float): Float = when (p) {
            is Board -> { var g = 99f; for (lamp in if (p.deep == 0f) listOf(0f) else listOf(-1f, -0.5f, 0f, 0.5f, 1f)) for (k in -4..4) for (turn in if (p.turn == 0f) listOf(p.angle) else (0..11).map { it * 15f }) { val r = Math.toRadians(turn.toDouble()); g = minOf(g, hypot(p.x + p.deep * lamp + kotlin.math.cos(r).toFloat() * k / 8f * p.long - x, p.y + kotlin.math.sin(r).toFloat() * k / 8f * p.long - y)) }; g }
            is Thorn -> listOf(-1f, 0f, 1f).minOf { hypot(p.x + p.deep * it - x, p.y - y) } - p.r
            else -> 9f
        }
        for ((i, p) in l.parts.withIndex()) { if (gap(p, l.friendX, l.friendY) < 1.15f || p.deep == 0f && gap(p, l.rest[0], l.rest[1]) < 0.7f) return false
            if (p is Board || p is Thorn) for ((j, q) in l.parts.withIndex()) if (i != j && q !is Draught && q !is Moth && gap(p, q.x, q.y) < 0.75f) return false }
        return true
    }

    private class Made(val script: String, val score: Float, val say: String)

    private fun make(index: Int, plan: String, old: String?): String {
        val dice = Random(index * 977 + 5); val want = Regex("want (\\d+)").find(plan)!!.groupValues[1].toInt(); val bare = plan.replace(Regex(";\\s*want \\d+"), "")
        val k = index % PER_ACT / 10f; val easy = listOf(0.35f, 0.16f, 0.12f, 0.10f, 0.08f, 0.05f)[index / PER_ACT]; val aim = easy * (1f - k) + easy * 0.12f * k
        val rough = ArrayList<Pair<String, Float>>(); var blocked = 0; var n = 0
        while (n < VERSIONS && rough.size < ENOUGH) {
            val script = vary(bare, dice, n++ / 150f); val l = Level(index, script); if (!clear(l)) { blocked++; continue }
            val tries = List(FIRST) { Solver.wander(l, dice) }; val won = tries.filter { it.fed }; if (won.isEmpty()) continue
            rough += script to -abs(ln(won.size / FIRST.toFloat() / aim)) - 2f * (want - won.minOf { it.n }).coerceAtLeast(0) - n / 200f
        }
        rough.sortByDescending { it.second }; while (rough.size > 7) rough.removeAt(rough.lastIndex)
        val best = rough.mapNotNull { finish(index, it.first, want, aim, dice) }.maxByOrNull { it.score }
        if (best == null) { println("${index + 1}: NOTHING of ${rough.size}, $blocked of $n in the way"); return old ?: bare }
        println("${index + 1}: ${best.say} ($n versions)"); return best.script
    }

    private fun finish(index: Int, script: String, want: Int, aim: Float, dice: Random): Made? {
        val l = Level(index, script); val tries = List(DEEP) { Solver.wander(l, dice) }; val won = tries.filter { it.fed }; if (won.isEmpty()) return null
        val p = won.size / DEEP.toFloat(); val few = won.groupBy { it.n }.toSortedMap().values.take(3).flatMap { it.take(14) }.map { Solver.polish(l, it.touches, false, dice) }
            .filter { it.second >= 0.6f }; if (few.isEmpty()) return null
        var par = few.minOf { Solver.count(l, it.first) }; var how = few.filter { Solver.count(l, it.first) == par }.maxBy { it.second }
        // The fireflies hang on the way of one win that few of the others would pass.
        var bestFlies: List<Float>? = null; var bestAll: List<Touch>? = null; var bestScore = -99f; var bestSure = 0f; var rare = 0f
        val parWay = way(l, how.first)
        for (t in won.shuffled(dice).take(70)) {
            val spots = (0 until t.way.size / 2).map { t.way[it * 2] to t.way[it * 2 + 1] }.filter { (x, y) -> free(l, x, y) }; if (spots.size < 6) continue
            repeat(14) {
                val three = List(3) { spots[dice.nextInt(spots.size)] }.sortedBy { it.first }; if (three.indices.any { a -> (a + 1..2).any { b -> hypot(three[a].first - three[b].first, three[a].second - three[b].second) < 1.15f } }) return@repeat
                val f = three.flatMap { listOf(Math.round(it.first * 20) / 20f, Math.round(it.second * 20) / 20f) }
                val share = won.count { passes(it.way, f) } / won.size.toFloat(); val guess = -share * 3f + (if (passes(parWay, f)) -0.8f else 0f) - (t.n - par).coerceAtLeast(0) * 0.12f + spread(three) * 0.06f
                if (guess + 1f <= bestScore) return@repeat
                val here = Level(index, script + "; fly ${f[0]} ${f[1]}; fly ${f[2]} ${f[3]}; fly ${f[4]} ${f[5]}"); if (Solver.play(here, t.touches).let { !it.fed || it.flies != 7 }) return@repeat
                val (all, sure) = Solver.polish(here, t.touches, true, dice, 10); if (sure < 0.4f) return@repeat
                val score = guess + sure; if (score > bestScore) { bestScore = score; bestFlies = f; bestAll = all; bestSure = sure; rare = share }
            }
        }
        val f = bestFlies ?: return null; val every = bestAll ?: return null
        if (Solver.count(l, every) < par) { par = Solver.count(l, every); how = every to bestSure }
        val used = HashSet<Int>(); for (t in listOf(how.first, every)) Solver.play(l, t, live = true) { if (it.what in listOf(What.DRUM, What.KNOCK, What.CATCH, What.PUFF)) used += it.n else if (it.what == What.DOOR) l.parts.forEachIndexed { i, q -> if (q is Door && hypot(q.x - it.x, q.y - it.y) < 0.1f) { used += i; used += q.pair } } else if (it.what == What.POP || it.what == What.FLOAT) l.parts.forEachIndexed { i, q -> if (q is Jelly) used += i } }
        val could = l.parts.indices.filter { l.parts[it].let { q -> q is Board && q.y > 1f && q.deep == 0f && q.turn == 0f || q is Spool || q is Fan || q is Door || q is Jelly } }; val share = if (could.isEmpty()) 1f else could.count { it in used } / could.size.toFloat()
        val made = script + "; fly ${f[0].short()} ${f[1].short()}; fly ${f[2].short()} ${f[3].short()}; fly ${f[4].short()} ${f[5].short()}; par $par" + how.first.joinToString("") { "; how ${it.tidy()}" } + every.joinToString("") { "; all ${it.tidy()}" }
        val whole = Level(index, made); if (!Solver.play(whole, whole.how).fed || Solver.play(whole, whole.all).let { !it.fed || it.flies != 7 }) return null
        return Made(made, -ln(p / aim).let { if (it > 0) it * 1.7f else it * -0.8f } - 1.2f * (want - par).coerceAtLeast(0) + share * 2.5f + how.second + bestScore, "won by chance ${(p * 100).short()}% (meant ${(aim * 100).short()}), par $par of $want, sure ${how.second.short()}, flies ${bestSure.short()} rare ${rare.short()} in ${Solver.count(l, every)}, uses ${(share * 100).toInt()}% of ${could.size}")
    }
    private fun Touch.tidy() = "${"%.3f".format(at).trimEnd('0').trimEnd('.')} ${"stphl"[what.ordinal]}$on" + if (what == Touch.Kind.SLIDE) " ${to.short()}" else ""
    private fun spread(p: List<Pair<Float, Float>>) = hypot(p[0].first - p[1].first, p[0].second - p[1].second) + hypot(p[1].first - p[2].first, p[1].second - p[2].second)
    private fun way(l: Level, t: List<Touch>): FloatArray { val s = Stage(l); var k = 0; val w = ArrayList<Float>(); var n = 0; while (!s.over && s.time < LONGEST) { while (k < t.size && t[k].at <= s.time) s.touch(t[k++]); if (n++ % 6 == 0) { w += s.bodies[0].x; w += s.bodies[0].y }; s.step() }; return w.toFloatArray() }
    private fun passes(w: FloatArray, f: List<Float>) = (0..2).all { i -> (0 until w.size / 2).any { hypot(w[it * 2] - f[i * 2], w[it * 2 + 1] - f[i * 2 + 1]) < 0.7f } }
    private fun free(l: Level, x: Float, y: Float) = x in 0.9f..15.1f && y in 0.9f..8f && !(y > 7.3f && (x < 3f || x > 12.6f)) && hypot(x - l.friendX, y - l.friendY) > 1.5f && hypot(x - l.rest[0], y - l.rest[1]) > 1f &&
        l.parts.all { p -> p is Draught || hypot(p.x - x, p.y - y) > (if (p is Thorn) p.r + 0.6f else 0.8f) && (p !is Board || p.deep != 0f || abs(-(x - p.x) * kotlin.math.sin(Math.toRadians(p.angle.toDouble())) + (y - p.y) * kotlin.math.cos(Math.toRadians(p.angle.toDouble()))) > 0.4f || hypot(p.x - x, p.y - y) > p.long / 2 + 0.4f) }
}
