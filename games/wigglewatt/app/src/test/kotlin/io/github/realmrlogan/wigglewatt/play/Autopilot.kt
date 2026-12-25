package io.github.realmrlogan.wigglewatt.play

import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

/** A scripted player. [skill] from 0 (a small child) to 1 (someone who has played it all) is how far it looks, how quickly it reacts and how straight it steers. */
class Autopilot(private val a: Arena, private val skill: Float, seed: Int = 1) {
    private val random = Random(seed); private val mind = Mind(a, random)
    private var wait = 0f; private var gx = 0f; private var gy = 0f; private var way = 1f; private var on = 0f; private var tired = 0f

    /** What put it out: each temper, then other things. */
    val by = IntArray(5)
    private var was = 0

    fun step() {
        if (a.lost > was) { was = a.lost; by[if (a.lostTo < 0) 4 else a.wigglers[a.lostTo].temper.ordinal]++ }
        val p = a.player; wait -= STEP_S; tired -= STEP_S
        if (!p.alive || wait > 0f) return
        wait = 0.40f - 0.28f * skill
        val need = goal(p)
        val room = (need + 0.9f + p.r + (1 - skill) * 0.7f) * 1.02f
        val x: Float; val y: Float
        if (need > 0f && p.long > 2 * PI.toFloat() * room * 1.12f && tired <= 0f) { // round it
            val d = hypot(gx - p.x, gy - p.y); val at = atan2(p.y - gy, p.x - gx)
            if (d > room + 5f) { x = gx; y = gy; way = if (wrap(p.heading - at) > 0) 1f else -1f; on = 0f } else { val k = at + way * (0.75f + if (d > room) 0f else 0.3f); x = gx + cos(k) * room; y = gy + sin(k) * room; on += wait }
            a.hurry(skill > 0.5f && p.watts > 30f && (a.boss != null || d > room + 6f))
            if (on > 9f) { on = 0f; tired = 3f }
        } else {
            var best = -1; var most = 0f
            for (i in 0 until SPARKS) if (a.sWorth[i] > 0f && a.sTo[i] < 0) { val d = hypot(a.sx[i] - p.x, a.sy[i] - p.y); if (d < 9f + 9f * skill) { val s = a.sWorth[i] / (1.2f + d) * (0.7f + 0.3f * random.nextFloat()); if (s > most) { most = s; best = i } } }
            x = if (best >= 0) a.sx[best] else 0f; y = if (best >= 0) a.sy[best] else 0f
            a.hurry(false)
        }
        mind.steer(p, x, y, 2.6f + 7f * skill, 0.8f - 0.75f * skill, skill > 0.4f); a.steer(p.want)
    }

    /** Finds what to draw a ring round, and says how big it is. 0 for nothing. */
    private fun goal(p: Wiggler): Float {
        var least = 99f; var r = 0f
        fun offer(x: Float, y: Float, size: Float) { val d = hypot(x - p.x, y - p.y); if (d < least) { least = d; gx = x; gy = y; r = size } }
        when (a.level.goal) {
            Goal.SIGNS -> for (s in a.signs) if (!s.lit && p.long > s.needs * 1.25f) offer(s.x, s.y, s.r)
            Goal.MOTHS -> for (m in a.moths) if (!m.caught) offer(m.x, m.y, 2.3f)
            Goal.BOSS -> a.boss!!.let { if (!it.guarded) { offer(it.x + cos(it.heading) * it.speed * 0.5f, it.y + sin(it.heading) * it.speed * 0.5f, it.r + 0.6f + if (it.arms > 0 && it.puff > 0.2f) it.armLong * 0.8f else 0f) } }
            Goal.CATCH -> for (w in a.wigglers) if (w.id != 0 && w.alive && w.insulated <= 0f) { if (hypot(w.x - p.x, w.y - p.y) < 13f) offer(w.ahead(0.8f), w.aheadY(0.8f), 1.9f) }
            else -> {}
        }
        return r
    }

    fun play(most: Float = 420f): Arena { while (a.phase == Phase.PLAYING && a.time < most) { step(); a.step(); a.events.clear() }; return a }
}
