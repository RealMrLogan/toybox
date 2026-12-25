package io.github.realmrlogan.leapleaf.play

import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

/** The end of each chapter: the big ones from the Drawer. [hits] beat it. Numbers are tuned in LevelsTest. */
enum class BossKind(
    val title: String, val hits: Int, val shots: Int, val every: Float, val shotSpeed: Float, val pace: Float, val turns: Float, val rest: Float,
    /** Punches or inks a ledge away for a while with each shot that lands on one. */ val breaks: Boolean = false,
    /** Comes across the whole page when it dives, instead of down at one place. */ val sweeps: Boolean = false,
    /** Turns the page by itself this often. */ val turnsPage: Float = 0f,
    /** Its teeth come up from below. */ val teeth: Boolean = false,
) {
    STAPLER("Sir Staple", 4, 1, 2.2f, 5.5f, 1f, 6f, 2.3f),
    INKPOT("Old Inky", 4, 2, 2.4f, 5f, 1f, 5.4f, 2.1f, breaks = true),
    TAPE("Sticky Roll", 5, 1, 2f, 5.8f, 1.1f, 5f, 1.9f, sweeps = true),
    PUNCHER("Madam Punch", 5, 2, 2.3f, 5.6f, 1.1f, 5f, 2f, breaks = true),
    SNIPPER("The Big Snip", 6, 2, 2.1f, 6.2f, 1.25f, 4.2f, 1.6f, sweeps = true),
    SHREDDER("The Great Shredder", 6, 3, 2.8f, 5.6f, 1.2f, 4.4f, 1.8f, breaks = true, sweeps = true, turnsPage = 8f, teeth = true),
}

private const val HIGH = 12.2f        // over the floor of its room, while it roams
private const val WARN_S = 0.75f      // it shakes before it dives, and before it turns over
private const val HURT_S = 1.3f
private const val FASTER = 0.07f      // for each hit

/** A boss in its room, whose floor is at [floor]. Like everything else it's only real while its side is up. */
class Boss(val kind: BossKind, val floor: Float, private val tough: Boolean, private val random: Random, tries: Int = 0) {
    enum class Mood { COMES, ROAMS, WARNS, DIVES, RESTS, CLIMBS, BEATEN }

    val r = 1.25f
    /** Every third lost try takes one off, quietly. */
    val whole = kind.hits + (if (tough) 2 else 0) - (tries / 3).coerceAtMost(3)
    var hits = whole; private set
    var x = 5f; private set
    var y = floor + VIEW + 3f; private set
    var side = Side.DAY; private set
    var mood = Mood.COMES; private set
    var time = 0f; private set
    /** Seconds since it was hit. */
    var hurt = 9f; private set
    /** Seconds till it turns over. */
    var turnIn = kind.turns; private set
    val turnsSoon get() = turnIn < WARN_S
    var facing = 1f; private set
    private var shootIn = 1.5f; private var diveIn = 5f
    /** Where it will dive to. Chosen, and shown, when it starts to shake. */
    var toX = 5f; private set
    var toY = 0f; private set
    private var sweep = 1f
    val dives get() = mood == Mood.WARNS || mood == Mood.DIVES
    /** Seconds left in reach, while it rests. */
    val restLeft get() = if (mood == Mood.RESTS) restS - time else 0f
    private val restS get() = kind.rest * (if (kind.sweeps) 1.35f else 1f)
    val speed get() = kind.pace * (1f + FASTER * (whole - hits)) * if (tough) 1.12f else 1f

    fun step(run: Run, dt: Float) {
        time += dt; hurt += dt
        if (mood == Mood.BEATEN) { y -= 7f * dt * time; return }
        val v = dt * speed
        if (mood != Mood.COMES) { turnIn -= v; if (turnIn <= 0f) { side = side.other; turnIn = kind.turns } }
        when (mood) {
            Mood.COMES -> { y -= 4f * dt; if (y <= floor + HIGH) { y = floor + HIGH; go(Mood.ROAMS) } }
            Mood.ROAMS -> {
                val nx = 5f + 3.7f * sin(time * 1.15f * speed); facing = if (nx >= x) 1f else -1f
                x += (nx - x) * minOf(1f, dt * 5); y += (floor + HIGH + 0.35f * sin(time * 2.6f) - y) * minOf(1f, dt * 5)
                shootIn -= v; if (shootIn <= 0f) { shootIn = kind.every; shoot(run) }
                diveIn -= v; if (diveIn <= 0f) { toX = run.x; toY = (run.y + 0.4f).coerceIn(floor + 3.4f, floor + 5.6f); sweep = if (across(x, toX) >= 0) 1f else -1f; go(Mood.WARNS) }
            }
            Mood.WARNS -> if (time > WARN_S) { run.tell(What.BOSS_DIVES, x, y); go(Mood.DIVES) }
            Mood.DIVES -> { val dx = across(x, toX); val dy = toY - y; val d = hypot(dx, dy); val s = 8.5f * v; if (abs(dx) > 0.2f) facing = if (dx > 0) 1f else -1f; if (d <= s) go(Mood.RESTS) else { x = wrap(x + dx / d * s); y += dy / d * s } }
            Mood.RESTS -> { if (kind.sweeps) { x = wrap(x + sweep * 3.4f * v); facing = sweep }; if (time > restS) go(Mood.CLIMBS) }
            Mood.CLIMBS -> { y += 7f * v; if (y >= floor + HIGH) { diveIn = 4.4f; go(Mood.ROAMS) } }
            Mood.BEATEN -> Unit
        }
    }

    private fun go(m: Mood) { mood = m; time = 0f; if (m == Mood.ROAMS) { val s = ((x - 5f) / 3.7f).coerceIn(-1f, 1f); time = kotlin.math.asin(s) / (1.15f * speed); if (time < 0f) time += 6.2832f / (1.15f * speed) } }

    private fun shoot(run: Run) {
        run.tell(What.BOSS_SHOOTS, x, y)
        val n = kind.shots + if (tough) 1 else 0
        for (i in 0 until n) {
            val dx = across(x, run.x) + (i - (n - 1) / 2f) * 2.4f; val dy = (run.y + 0.5f) - y; val d = hypot(dx, dy).coerceAtLeast(0.1f)
            run.shoot(x, y - 0.8f, dx / d * kind.shotSpeed, dy / d * kind.shotSpeed, if (n > 1 && i % 2 == 1) side.other else if (random.nextFloat() < 0.25f) Side.BOTH else side)
        }
    }

    fun hit(): Boolean {
        hits--; hurt = 0f
        if (hits <= 0) { go(Mood.BEATEN); return true }
        go(Mood.CLIMBS); return false
    }
    val canBeHit get() = hurt > HURT_S && mood != Mood.COMES && mood != Mood.BEATEN
}
