package io.github.realmrlogan.leapleaf.play

import kotlin.math.abs
import kotlin.math.sqrt
import kotlin.random.Random

private const val LOOK_S = 1f / 30
private const val NEVER = 99

/**
 * A scripted player. It sees only what's on the screen, thinks [thinks] times a second, lands up to [wobble] beside where it aims,
 * and forgets to turn the page for one landing in every 1/[slips]. For each place it could land it looks ahead at
 * what it would meet on either side of the page, and when to turn.
 */
class Bot(val run: Run, seed: Int = 1, private val wobble: Float = 0.2f, private val slips: Float = 0f, private val thinks: Int = 20, private val greedy: Boolean = true, /** What a gold scrap is worth to it, in units of height. */ private val scrap: Float = 9f) {
    private val r = Random(seed)
    private var off = 0f; private var forgets = false; private var landed = 9f
    private var left = 0
    private var highest = 0f; private var since = 0f
    /** Nothing gained for a long time: it doesn't see a way on. */
    val stuck get() = run.boss == null && run.time - since > 30f
    /** Leaves less room round what hurts, when there's no better way. */
    private var tight = false
    private val bad = Array(2) { BooleanArray(80) }

    fun play(most: Float = 600f): Run {
        while (!run.over && run.time < most && !stuck) { step(); run.step() }
        return run
    }

    fun step() {
        if (run.high > highest + 0.5f) { highest = run.high; since = run.time }
        if (run.sinceLand < landed) { off = (r.nextFloat() * 2 - 1) * wobble; forgets = r.nextFloat() < slips }
        landed = run.sinceLand
        if (left-- > 0) return
        left = 120 / thinks
        think()
    }

    /** Seconds till Tuck comes down past [h], or -1 if he doesn't get there. */
    private fun until(h: Float): Float { val d = run.vy * run.vy + 2 * GRAVITY * (run.y - h); return if (d < 0f) -1f else (run.vy + sqrt(d)) / GRAVITY }

    /** Looks along the way to ([tx], in [t] seconds). Returns how many turns it takes to get there on [side] unharmed; the lowest bit says to turn now. */
    private fun plan(tx: Float, t: Float, side: Side, prey: Any?): Int {
        val n = (t / LOOK_S).toInt().coerceIn(1, 79)
        var px = run.x; val b = run.boss
        for (i in 0..n) {
            val s = i * LOOK_S; val py = run.y + run.vy * s - GRAVITY / 2 * s * s; val down = run.vy - GRAVITY * s < 0
            var day = false; var night = false
            fun mark(on: Side) { if (on != Side.NIGHT) day = true; if (on != Side.DAY) night = true }
            if (s > run.safe) {
                for (k in run.foeFrom until run.foeTo) { val f = run.foes[k]; if (f.beaten || f.kind == FoeKind.RUBBER || f === prey && down) continue
                    val dy = py - f.yAt(run.time + s); if (dy > f.kind.r + (if (tight) 0.12f else 0.25f) || dy < -f.kind.r - (if (tight) 0.45f else 0.65f) || f.kind == FoeKind.TACK && !down) continue
                    if (abs(across(px, f.xAt(run.time + s))) > (if (tight) f.kind.r * 0.7f + 0.28f else f.kind.r + 0.35f) || f.kind.stomp && down && dy > -0.2f) continue
                    mark(f.side) }
                for (q in run.shots) if (q.live && abs(across(px, q.x + q.vx * s)) < 0.8f && abs(q.y + q.vy * s - py - 0.45f) < 0.95f) mark(q.side)
                if (b != null && b.canBeHit && (prey !== b || !down) && (abs(across(px, b.x)) < b.r + (if (tight) 0.1f else 0.5f) && py - b.y in -2.1f..(if (down) 0.1f else 1.3f) || b.dives && abs(across(px, b.toX)) < b.r + 0.3f && py - b.toY in -2.1f..(if (down) 0.1f else 1.3f))) mark(b.side)
            }
            if (i * LOOK_S > t - 0.1f && side != Side.BOTH) mark(side.other)
            bad[0][i] = day; bad[1][i] = night
            px = wrap(px + (across(px, tx) * 16f).coerceIn(-FASTEST, FASTEST) * LOOK_S + run.wind * LOOK_S)
        }
        var d = if (bad[0][n]) NEVER else 0; var g = if (bad[1][n]) NEVER else 0
        for (i in n - 1 downTo 0) {
            val s = i * LOOK_S; val auto = run.turnIn > s && run.turnIn <= s + LOOK_S
            val d1 = if (auto) g else d; val g1 = if (auto) d else g
            d = if (bad[0][i]) NEVER else minOf(d1, g1 + 1); g = if (bad[1][i]) NEVER else minOf(g1, d1 + 1)
        }
        val here = if (run.side == Side.DAY) d else g; val there = if (run.side == Side.DAY) g else d
        return if (here < NEVER) here * 2 else if (there < NEVER) (there + 1) * 2 + 1 else -1
    }

    private fun think() { tight = false; if (!choose()) { tight = true; if (!choose()) nearest(run.y - 1f)?.let { run.aim(across(run.x, it.x)); if (!run.real(it.side) && !forgets && run.vy < 0f && run.y - it.y < 2.5f) run.flip() } } }

    private fun choose(): Boolean {
        if (run.plane > 0f || run.bubble != null) { nearest(run.y + 5f)?.let { run.aim(across(run.x, it.x)) }; return true }
        var score = -1e9f; var to = run.x; var turn = false
        fun offer(tx: Float, t: Float, side: Side, worth: Float, prey: Any? = null) {
            val dx = across(run.x, tx); if (t < 0.03f || abs(dx) > (t - 0.05f) * FASTEST * 0.8f + 0.35f || worth <= score) return
            if (forgets && side != Side.BOTH && side != run.side) return
            val p = plan(tx, t, side, prey); if (p < 0) return
            val w = worth - 0.15f * (p shr 1) - abs(dx) * 0.05f
            if (w > score) { score = w; to = tx; turn = p and 1 == 1 }
        }
        val b = run.boss; val floor = maxOf(run.camera - 0.5f, run.danger + 0.4f)
        if (b != null && b.canBeHit) { val t = until((if (b.mood == Boss.Mood.DIVES) b.toY else b.y) + 0.7f); if (t < when (b.mood) { Boss.Mood.RESTS -> b.restLeft; Boss.Mood.DIVES -> b.kind.rest; else -> 0.8f }) offer(if (b.mood == Boss.Mood.DIVES) b.toX else wrap(b.x + if (b.mood == Boss.Mood.RESTS && b.kind.sweeps) b.facing * 3.4f * b.speed * t else 0f), t, b.side, 100f, b) }
        for (i in run.ledgeFrom until run.ledgeTo) {
            val l = run.ledges[i]; if (l.gone > 0f || l.y > run.camera + VIEW || l.y < floor) continue
            var t = until(l.y); if (t < 0.03f) continue
            t = until(l.yAt(run.time + t)); if (t < 0.03f) continue
            if (!l.openAt(run.time + t - 0.04f) || !l.openAt(run.time + t + 0.08f)) continue
            var worth = l.y; if (l.kind == LedgeKind.SPRING) worth += 3f
            if (l.kind == LedgeKind.FINISH) worth += 50f else if (b == null) { if (leads(l)) worth += 3f } else worth -= abs(l.y - run.camera - 5f) * 1.6f
            if (greedy && run.time - since < 9f) for (k in run.itemFrom until run.itemTo) { val it = run.items[k]; if (!it.taken && it.y > run.y - 2f && (it.kind == ItemKind.SCRAP || it.kind == ItemKind.CRANE || it.kind == ItemKind.PLANE || it.kind == ItemKind.HEART && run.hearts < run.whole) && it.y - l.y in 0f..3.5f && abs(across(l.x, it.x)) < 1f) worth += if (it.kind == ItemKind.SCRAP) scrap else 5f }
            val x = l.xAt(run.time + t)
            for (k in run.foeFrom until run.foeTo) { val f = run.foes[k]; if (f.kind == FoeKind.CLIP && !f.beaten && (l.side == Side.BOTH || f.side == l.side || f.side == Side.BOTH) && abs(f.baseY - l.y) < 1f && abs(across(f.baseX, l.x)) < 1f) offer(f.xAt(run.time + t), t, if (f.side == Side.BOTH) l.side else f.side, worth + 0.3f, f) }
            for (o in -1..1) offer(wrap(x + (o * 0.62f + off * 0.6f) * l.half), t, l.side, worth - abs(o) * 0.1f)
        }
        for (i in run.itemFrom until run.itemTo) { val it = run.items[i]; if (it.taken || it.kind == ItemKind.CONFETTI || it.y > run.y + 5f || it.y < run.y - 6f) continue
            if (it.kind == ItemKind.SCRAP && scrap > 20f) continue // from its own ledge, straight up, always works
            if (it.kind != ItemKind.BUBBLE && (!greedy || run.time - since > 9f)) continue
            offer(wrap(it.x + off * 0.5f), until(it.y - 0.6f), it.side, it.y + if (it.kind == ItemKind.BUBBLE) 7f else if (it.kind == ItemKind.SCRAP) scrap + 3f else if (it.y - run.camera > 7f) -20f else 6f) }
        for (i in run.foeFrom until run.foeTo) { val f = run.foes[i]; if (f.kind != FoeKind.RUBBER || f.y > run.y + 5f || f.y < floor + 1f) continue; offer(wrap(f.x + off * 0.5f), until(f.y + 0.5f), f.side, f.y + 6f, f) }
        if (score > -1e8f) { run.aim(across(run.x, to) - run.wind / 16f); if (turn && !forgets) run.flip(); return true }
        return false
    }

    /** Whether there's a way on from [l]. */
    private fun leads(l: Ledge): Boolean {
        for (i in run.ledgeFrom until run.ledgeTo) { val n = run.ledges[i]; if (n !== l && n.gone <= 0f && n.baseY - l.baseY in 0.8f..(if (l.kind == LedgeKind.SPRING) 8.8f else 4.1f)) return true }
        for (i in run.itemFrom until run.itemTo) { val n = run.items[i]; if (n.kind == ItemKind.BUBBLE && !n.taken && n.y - l.baseY in 0.5f..4.6f) return true }
        for (i in run.foeFrom until run.foeTo) { val n = run.foes[i]; if (n.kind == FoeKind.RUBBER && n.baseY - l.baseY in 0.5f..3.6f) return true }
        return false
    }

    private fun nearest(h: Float): Ledge? { var b: Ledge? = null; var d = 1e9f
        for (i in run.ledgeFrom until run.ledgeTo) { val l = run.ledges[i]; if (l.gone > 0f || l.y > h) continue; val k = abs(across(run.x, l.x)) + 1.2f * abs(l.y - h); if (k < d) { d = k; b = l } }
        return b }
}
