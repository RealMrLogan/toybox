package io.github.realmrlogan.fizzwhisker.play

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

/** How far in front of the captain a boss flies. */
const val BOSS_AHEAD = 9.7f
const val BOSS_IN_S = 2.6f
const val BOSS_OUT_S = 2.4f

/** One of Doctor Flatt's friends, or the Doctor. Does one trick after another. After each, a shaken bottle comes by, and grabbing it fires it. */
class Boss(val place: Place, private val run: Run, private val random: Random) {
    private enum class Trick(val long: Float) { CORKS(3.4f), LANES(3.0f), FAN(3.4f), SNAKE(4.0f), WALLS(4.2f), HEAVIES(4.2f), LOBS(3.6f), CROSS(3.6f) }

    val whole = place.whole + run.lap
    var hits = 0; private set
    var y = 5f; private set
    var ahead = 22f; private set
    var time = 0f; private set
    /** Seconds since it threw something and since it was hit, and since it was beaten, or -1. */
    var sinceThrow = 9f; private set
    var sinceHit = 9f; private set
    var gone = -1f; private set
    val beaten get() = gone >= 0f
    private var trick = Trick.CORKS; private var last = -1; private var clock = -1f; private var count = 0; private var gift = false; private var free = 0
    private val anger get() = hits.toFloat() / whole

    fun step(d: Float) {
        time += d; sinceThrow += d; sinceHit += d
        if (beaten) { gone += d; ahead += d * d * 60 + d * 3; y -= d * (1 + gone * 5); return }
        ahead += (BOSS_AHEAD - ahead) * min(1f, d * 2.2f)
        val want = when (trick) { Trick.SNAKE -> CEILING / 2 + 2.6f * sin(time * 2.6f); else -> 4.3f + 1.7f * sin(time * 0.9f) }
        y += (want - y) * min(1f, d * 3f)
        if (time < BOSS_IN_S) return
        if (clock < 0f) begin()
        clock += d; act()
        if (!gift && clock > trick.long * 0.45f) { gift = true; val away = if (run.body.y > CEILING / 2) 1.6f + random.nextFloat() * 1.6f else CEILING - 1.6f - random.nextFloat() * 1.6f; run.put(Kind.SHAKEN, run.x + run.ahead + 2f, away) }
        if (clock > trick.long + 1.1f - 0.5f * anger) clock = -1f
    }

    private fun begin() {
        val own = TRICKS[place.ordinal]; var k: Int; do k = random.nextInt(own.size) while (k == last && own.size > 1)
        last = k; trick = own[k]; clock = 0f; count = 0; gift = false; free = random.nextInt(4)
    }

    /** True each time that [every] seconds have gone by, [most] times. */
    private fun beat(every: Float, most: Int): Boolean { if (count >= most || clock < count * every) return false; count++; return true }
    private fun throwing() { sinceThrow = 0f; run.tell(What.THROW, run.x + ahead, y) }
    private fun shot(kind: Kind, vx: Float, vy: Float, weight: Float = 0f) = run.put(kind, run.x + ahead - 1.4f, y)?.let { it.vx = vx; it.vy = vy; it.weight = weight }

    private fun act() {
        val more = if (anger >= 0.5f) 1 else 0; val x = run.x + ahead
        when (trick) {
            Trick.CORKS -> if (beat(0.75f, 3 + more)) { run.put(Kind.CORK, run.x, run.body.y); sinceThrow = 0f }
            Trick.LANES -> if (beat(99f, 1)) { sinceThrow = 0f; for (i in 0 until 4) if (i != free && (more == 1 || i != (free + 2) % 4)) run.put(Kind.BEAM, run.x, Course.LANES[i]) }
            Trick.FAN -> if (beat(1.1f, 3)) { throwing(); val n = 4 + more; val to = count % 2 * 0.5f; for (i in 0 until n) { val a = PI.toFloat() + (i + to - (n - 1) / 2f) * 0.42f; shot(Kind.SHOT, run.pace + 7.5f * cos(a), 7.5f * sin(a)) } }
            Trick.SNAKE -> if (beat(0.40f, 8 + more * 2)) { throwing(); shot(Kind.SHOT, run.pace - 6.5f, 0f) }
            Trick.WALLS -> if (beat(1.15f, 3)) {
                throwing(); val half = 1.45f; free = (free + 1 + random.nextInt(2)) % 3; val gap = 1.9f + free * 2.1f
                for (up in 0..1) { val room = if (up == 1) CEILING - gap - half else gap - half; if (room > 0.8f) run.put(Kind.SPARKER, x + 5f, if (up == 1) gap + half + room / 2 else room / 2)?.run { size = min(room / 2, 1.8f); turn = PI.toFloat() / 2 } }
            }
            Trick.HEAVIES -> if (beat(0.62f, 5 + more)) { run.put(Kind.HEAVY, x + 4f, 1.2f + random.nextFloat() * (CEILING - 2.4f))?.run { weight = 0.7f; turn = random.nextFloat() * 6; spin = 2f; vx = -1f }; if (count % 2 == 1) throwing() }
            Trick.LOBS -> if (beat(0.48f, 6 + more)) { throwing(); shot(Kind.BLOT, run.pace - 4.5f - random.nextFloat() * 4f, 5f + random.nextFloat() * 5f, 11f) }
            Trick.CROSS -> {
                if (count == 0 && beat(1f, 1)) run.put(Kind.BEAM, run.x, if (run.body.y > CEILING / 2) 6.3f else 1.8f)
                if (count in 1..3 && beat(0.9f, 4)) run.put(Kind.CORK, run.x, run.body.y)
            }
        }
    }

    /** A shaken bottle got it. */
    fun hit() {
        if (beaten) return
        hits++; sinceHit = 0f
        if (hits >= whole) { gone = 0f; run.tell(What.BOSS_GONE, run.x + ahead, y, place.ordinal) } else run.tell(What.BOSS_HIT, run.x + ahead, y, hits)
    }

    private companion object {
        val TRICKS = arrayOf(
            arrayOf(Trick.CORKS, Trick.FAN), arrayOf(Trick.LANES, Trick.LOBS), arrayOf(Trick.FAN, Trick.LOBS, Trick.WALLS),
            arrayOf(Trick.SNAKE, Trick.HEAVIES, Trick.CORKS), arrayOf(Trick.LANES, Trick.WALLS, Trick.CROSS), arrayOf(Trick.LANES, Trick.SNAKE, Trick.CROSS, Trick.WALLS, Trick.HEAVIES),
        )
    }
}
