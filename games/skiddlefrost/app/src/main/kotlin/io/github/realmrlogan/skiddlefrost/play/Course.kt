package io.github.realmrlogan.skiddlefrost.play

import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

private const val STRETCH = 24f          // something new stands on each stretch this long
private const val AHEAD = 90f
private const val BEHIND = 45f

/** Makes the endless window as the sled goes along. Marshmallows show a way that works; trouble stands beside and on it. */
class Course(private val run: Run, seed: Int) {
    private val random = Random(seed); private val lean = random.nextFloat() * 6f
    private var made = 0f
    /** Where the frost has melted: x, y and radius. */
    val warm = ArrayList<FloatArray>()

    /** The height of the way at [x]: on the whole it goes down. */
    fun line(x: Float) = 2f + x * 0.17f + min(1f, x / 120f) * (3f * sin(x * 0.045f + lean) + 0.9f * sin(x * 0.11f))

    fun start() { ice(-5f, 26f, 0f); made = 30f; step(0f) }

    private fun ice(from: Float, to: Float, off: Float) { var x = from; while (x < to - 0.1f) { val q = min(to, x + 1.5f); run.pane.add(x, line(x) + off + 0.65f, q, line(q) + off + 0.65f, Ink.ICE, 0); x = q } }
    private fun put(kind: ThingKind, x: Float, y: Float) { run.things += Thing(kind, x, y) }

    fun warmAt(x: Float, y: Float): Boolean { for (i in warm.indices) { val q = warm[i]; if ((x - q[0]) * (x - q[0]) + (y - q[1]) * (y - q[1]) < q[2] * q[2]) return true }; return false }

    fun step(x: Float) {
        if (made > x + AHEAD) return
        val from = made; made += STRETCH; val hard = min(1f, from / 1200f); val mid = from + STRETCH / 2
        for (i in 0..2) { val mx = from + 4f + i * 8f; put(ThingKind.MALLOW, mx, line(mx) - 0.4f) }
        when (random.nextInt(if (from < 100f) 2 else if (from < 220f) 4 else 7)) {
            0 -> ice(from + 6f, from + 6f + 10f * (1 - hard * 0.4f), 0f)
            1 -> put(ThingKind.CUP, mid, line(mid) + 5.5f)
            2 -> put(ThingKind.BURR, mid, line(mid) + if (random.nextBoolean()) 4.6f else -5.2f)
            3 -> warm += floatArrayOf(mid, line(mid) + 1.5f, 2.2f + 1.3f * hard)
            4 -> { put(ThingKind.BURR, mid - 1f, line(mid) + 4.4f - hard); put(ThingKind.BURR, mid + 3f, line(mid) - 5.4f + hard) }
            5 -> run.things += Thing(ThingKind.SWING, mid, line(mid) - 12f, 7f, 40f, 3.2f, random.nextFloat())
            else -> { warm += floatArrayOf(mid - 1.5f, line(mid) + 1.2f, 2.6f); warm += floatArrayOf(mid + 2f, line(mid) + 2f, 2.2f + hard); put(ThingKind.BURR, mid + 9f, line(mid + 9f) - 5f) }
        }
        run.pane.forget(x - BEHIND)
        var m = 0; for (i in 0 until run.things.size) { val t = run.things[i]; if (t.x > x - BEHIND) run.things[m++] = t }; while (run.things.size > m) run.things.removeAt(run.things.size - 1)
        m = 0; for (i in 0 until warm.size) { val q = warm[i]; if (q[0] > x - BEHIND) warm[m++] = q }; while (warm.size > m) warm.removeAt(warm.size - 1)
    }
}
