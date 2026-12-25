package io.github.realmrlogan.dangledusk.play

import kotlin.math.hypot
import kotlin.math.max
import kotlin.random.Random

/** Seconds after which a go that isn't over counts as lost. */
const val LONGEST = 16f

/** Plays scenes: a given list of touches, or thousands of random ones to find some that work. */
object Solver {
    class Try(val touches: List<Touch>, val fed: Boolean, val flies: Int, val n: Int, /** Where the spark went, x and y in turn, twenty times a second. */ val way: FloatArray)

    fun play(l: Level, touches: List<Touch>, live: Boolean = false, see: (Event) -> Unit = {}): Stage {
        val s = Stage(l, live = live); var k = 0
        while (!s.over && s.time < LONGEST) { while (k < touches.size && touches[k].at <= s.time) s.touch(touches[k++]); s.step(); if (live) s.eachEvent(see) }
        return s
    }

    /** How often these touches still work when each comes up to [late] seconds early or late. */
    fun sure(l: Level, touches: List<Touch>, flies: Boolean = false, late: Float = 0.1f, n: Int = 24, seed: Int = 1): Float {
        val dice = Random(seed); var good = 0
        repeat(n) { val s = play(l, touches.map { Touch(max(0f, it.at + (dice.nextFloat() * 2 - 1) * late), it.what, it.on, it.to) }.sortedBy { it.at }); if (s.fed && (!flies || s.flies == 7)) good++ }
        return good / n.toFloat()
    }

    private val ENDS = floatArrayOf(-1f, -0.5f, 0f, 0.5f, 1f)
    private fun Random.wait(): Float { val r = nextFloat(); val w = if (r < 0.4f) 0.05f + nextFloat() * 0.6f else if (r < 0.8f) 0.3f + nextFloat() * 1.4f else 0.5f + nextFloat() * 3f; return (w * 20).toInt() / 20f }

    /** Does something at random now and then, but only what could make a difference. */
    fun wander(l: Level, dice: Random, most: Int = 8): Try {
        val s = Stage(l); val done = ArrayList<Touch>(); val way = FloatArray((LONGEST * 40).toInt() + 8); var w = 0; var next = dice.wait(); var step = 0; val may = ArrayList<Touch>()
        while (!s.over && s.time < LONGEST) {
            if (s.time >= next && done.size < most) {
                may.clear(); val at = Math.round(s.time * 1000 - 2) / 1000f; val b = s.bodies[0]
                for (t in s.threads) if (!t.cut) may += Touch(at, Touch.Kind.SNIP, t.part)
                for ((i, p) in l.parts.withIndex()) when (p) {
                    is Fan -> if (s.state[i] == 0f && (aimed(p, b.x, b.y) || l.parts.withIndex().any { (j, m) -> m is Moth && aimed(p, s.mothX[j], s.mothY[j]) })) may += Touch(at, Touch.Kind.TAP, i)
                    is Jelly -> if (b.jelly == i) { may += Touch(at, Touch.Kind.TAP, i) }
                    is Rail -> if (s.threads.any { it.part == i && !it.cut }) may += Touch(at, Touch.Kind.SLIDE, i, dice.nextInt(5) / 4f)
                    is Reel -> if (s.threads.any { it.part == i && !it.cut }) { may += if (done.lastOrNull { it.on == i }?.what == Touch.Kind.HOLD) Touch(at, Touch.Kind.LET_GO, i) else Touch(at, Touch.Kind.HOLD, i) }
                    else -> Unit
                }
                if (l.lamp) may += Touch(at, Touch.Kind.SLIDE, LAMP, ENDS[dice.nextInt(5)])
                if (may.isNotEmpty()) { val t = may[dice.nextInt(may.size)]; if (s.touch(t)) done += t }
                next = s.time + dice.wait()
            }
            if (step++ % 6 == 0) { val b = s.bodies[0]; if (w + 2 <= way.size) { way[w++] = b.x; way[w++] = b.y } }
            s.step()
        }
        return Try(done, s.fed, s.flies, s.touches, way.copyOf(w))
    }
    private fun aimed(p: Fan, x: Float, y: Float): Boolean { val far = (x - p.x) * p.dx + (y - p.y) * p.dy; return far in -0.2f..PUFF_LONG && kotlin.math.abs((x - p.x) * p.dy - (y - p.y) * p.dx) < 1.5f }
    fun count(l: Level, t: List<Touch>) = play(l, t).touches

    /** Drops touches that aren't needed, then moves the others about until they work as surely as they can. */
    fun polish(l: Level, from: List<Touch>, flies: Boolean, dice: Random, turns: Int = 40): Pair<List<Touch>, Float> {
        fun ok(t: List<Touch>) = play(l, t).let { it.fed && (!flies || it.flies == 7) }
        var best = from; var i = 0; while (i < best.size) { val less = best.filterIndexed { k, _ -> k != i }; if (ok(less)) best = less else i++ }
        var sure = if (ok(best)) sure(l, best, flies) else 0f
        repeat(turns) { if (sure < 0.97f) { val next = best.map { Touch(max(0.05f, ((it.at + (dice.nextFloat() - 0.5f) * 0.4f) * 50).toInt() / 50f), it.what, it.on, it.to) }.sortedBy { it.at }; val s = if (ok(next)) sure(l, next, flies) else 0f; if (s > sure) { best = next; sure = s } } }
        return best to sure
    }
}
