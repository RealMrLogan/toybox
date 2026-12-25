package io.github.realmrlogan.leapleaf.play

import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random

private const val CUT_LONG = 24f     // how high one stretch goes, about
private const val WIDEST = 1.35f     // half a ledge, on the first page
private const val NARROWEST = 0.74f
private const val SMALL_STEP = 2.2f  // between ledges, on the first page
private const val QUIET = 9f        // nothing nasty below this
private const val BIG_STEP = 3.35f   // a bounce goes BOUNCE_HIGH

/**
 * Cuts a page out: always the same one for the same page, so it can be learned. There's always a way up, ledge by ledge,
 * each within reach of the last. Everything else is put round that.
 */
class Cutter(private val page: Page, seed: Int = page.index * 977 + (if (page.back) 5 else 1)) {
    val ledges = ArrayList<Ledge>(); val foes = ArrayList<Foe>(); val items = ArrayList<Item>(); val winds = ArrayList<Wind>()
    private val r = Random(seed)
    private var x = 5f; private var y = 0f
    private var side = Side.DAY
    private var hard = page.hard
    private var turn = 0
    private var scraps = 0
    private var cranes = 0
    private var hearts = 0

    init {
        ledges += Ledge(5f, 0f, 3f, Side.BOTH, LedgeKind.PLAIN)
        if (page.endless) more() else cutPage()
    }

    private fun cutPage() {
        while (y < page.long) {
            cut(page.cuts[turn++ % page.cuts.size])
            if (page.boss == null && scraps < 3 && y > page.long * SCRAPS_AT[scraps]) scrap()
            if (cranes == 0 && page.hard > 0.3f && y > page.long * 0.45f) { cranes++; crane() }
            if (hearts < 2 && page.hard > 0.3f && y > page.long * HEARTS_AT[hearts]) { hearts++; next(); ledge(Side.BOTH); items += Item(ItemKind.HEART, x, y + 2.4f, Side.BOTH) }
        }
        if (page.boss == null) { while (scraps < 3) scrap(); next(); ledges += Ledge(5f, y, 2.6f, Side.BOTH, LedgeKind.FINISH) }
        ledges.sortBy { it.baseY }; items.sortBy { it.y }; foes.sortBy { it.baseY }
    }

    /** Goes on with the scroll that never ends, a stretch at a time. */
    fun more() {
        val from = ledges.size; val f = foes.size; val i = items.size
        hard = min(1f, 0.05f + y / 1100f)
        val open = min(Cut.entries.size, 3 + (y / 38f).toInt())
        cut(if (y < 20f) Cut.STEPS else Cut.entries[r.nextInt(open)])
        if (++turn % 6 == 0) crane()
        ledges.subList(from, ledges.size).sortBy { it.baseY }; foes.subList(f, foes.size).sortBy { it.baseY }; items.subList(i, items.size).sortBy { it.y }
    }
    val top get() = y

    // ---- Pieces

    private fun between(a: Float, b: Float) = a + (b - a) * r.nextFloat()
    private fun mix(a: Float, b: Float) = a + (b - a) * hard
    private fun half() = mix(WIDEST, NARROWEST) * between(0.92f, 1.12f)
    private fun flipSide() { side = side.other }

    /** Moves on to where the next ledge goes: never straight above, never out of reach. */
    private fun next(least: Float = 1.2f, most: Float = mix(3f, 4.4f), step: Float = mix(SMALL_STEP, BIG_STEP) * between(0.86f, 1f)) {
        x = wrap(x + between(least, most) * if (r.nextBoolean()) 1 else -1).coerceIn(0.9f, WIDE - 0.9f); y += step
    }

    private fun ledge(s: Side, kind: LedgeKind = LedgeKind.PLAIN, wide: Float = 1f, sway: Float = 0f, pace: Float = 1f) =
        Ledge(x, y, half() * wide, s, kind, sway, pace, if (kind == LedgeKind.SHUTTER) r.nextFloat() else between(0f, 6.28f)).also(ledges::add)

    private fun foe(kind: FoeKind, fx: Float, fy: Float, s: Side, reach: Float, pace: Float) { if (fy > QUIET || kind == FoeKind.RUBBER) foes += Foe(kind, wrap(fx), fy, s, reach, pace, r.nextFloat() * if (kind == FoeKind.BLOT || kind == FoeKind.PUNCH) 1f else 6.28f) }

    /** Easy pages have ledges to spare. */
    private fun spare() { if (r.nextFloat() < 0.55f - hard) ledges += Ledge(wrap(x + between(3.4f, 5f)), y + between(-0.5f, 0.5f), half() * 0.9f, if (r.nextBoolean()) Side.BOTH else side, LedgeKind.PLAIN) }

    private fun confetti(fx: Float, fy: Float, n: Int, s: Side = Side.BOTH, gap: Float = 0.85f) { for (i in 0 until n) items += Item(ItemKind.CONFETTI, fx, fy + i * gap, s, r.nextInt(6)) }
    private fun treat(s: Side) { if (r.nextFloat() < 0.4f) confetti(x, y + 1.3f, 3, s) }

    /** Off to one side, printed on the side that the way up isn't on, with a small ledge under it. */
    private fun scrap() {
        next(); val main = ledge(Side.BOTH); val s = side.other; val sx = wrap(main.x + 4.6f)
        ledges += Ledge(sx, y + 1.2f, 1f, s, LedgeKind.PLAIN)
        items += Item(ItemKind.SCRAP, sx, y + 3.2f, s, scraps++)
        if (hard > 0.25f) foe(if (hard > 0.5f) FoeKind.SNIP else FoeKind.CLIP, if (hard > 0.5f) sx else main.x, if (hard > 0.5f) y + 5.6f else y + FoeKind.CLIP.r, s, if (hard > 0.5f) 1.6f else main.half - 0.3f, 1.4f)
        val d = if (main.x < 5f) 1 else -1
        for (o in STAND_CLEAR) { x = main.x + o * d; y += mix(SMALL_STEP, BIG_STEP) * 0.93f; ledge(Side.BOTH) } // nothing right over it to bump into on the way there
    }

    private fun crane() { next(); ledge(Side.BOTH); items += Item(ItemKind.CRANE, wrap(x + 3f), y + 2.6f, side.other) }

    private fun cut(c: Cut) {
        val end = y + CUT_LONG * between(0.8f, 1.15f)
        when (c) {
            Cut.STEPS -> while (y < end) { next(); ledge(Side.BOTH); spare(); treat(Side.BOTH) }
            // Several on one side, then several on the other; by the end every one is a turn.
            Cut.PAGES -> { var left = 0; while (y < end) { next(); if (left-- <= 0) { flipSide(); left = max(0, mix(3f, 0.4f).toInt() + r.nextInt(2)) }; ledge(side); spare(); treat(side) } }
            // Two ways at every height, one on each side.
            Cut.TWINS -> while (y < end) { next(); val s = if (r.nextBoolean()) Side.DAY else Side.NIGHT; ledge(s); ledges += Ledge(wrap(x + 4.6f), y + between(-0.4f, 0.6f), half() * 0.9f, s.other, LedgeKind.PLAIN); if (hard > 0.3f && r.nextFloat() < 0.4f) foe(FoeKind.CLIP, x, y + FoeKind.CLIP.r, s, 0.4f, mix(1.2f, 2.4f)) else confetti(x + 0f, y + 1.4f, 2, s) }
            Cut.SPRINGS -> while (y < end) { next(); ledge(if (hard > 0.2f) side.also { flipSide() } else Side.BOTH, LedgeKind.SPRING); confetti(x, y + 2.2f, 6, gap = 1f); y += 5.4f; next(0.6f, 3f, 1.6f); ledge(Side.BOTH) }
            Cut.CLIPS -> while (y < end) { next(); val s = if (r.nextFloat() < 0.5f) Side.BOTH else { flipSide(); side }; val l = ledge(s, wide = 1.35f); if (r.nextFloat() < mix(0.55f, 0.9f)) foe(FoeKind.CLIP, x, y + FoeKind.CLIP.r, s, l.half - 0.35f, mix(1f, 2.2f)); spare() }
            Cut.TACKS -> while (y < end) { next(); val s = if (r.nextFloat() < 0.5f) Side.BOTH else { flipSide(); side }; val l = ledge(s, wide = 1.5f); if (r.nextFloat() < mix(0.55f, 0.85f)) foe(FoeKind.TACK, x + (if (r.nextBoolean()) 1 else -1) * (l.half - 0.25f), y + 0.3f, s, 0f, 1f); treat(s) }
            Cut.SWINGS -> while (y < end) { next(); if (r.nextFloat() < 0.35f) flipSide(); ledge(if (r.nextFloat() < 0.4f) Side.BOTH else side, LedgeKind.SWING, 1.05f, between(1.6f, mix(2.2f, 3.6f)), mix(0.9f, 1.7f)) }
            Cut.BUBBLES -> while (y < end) { next(); ledge(Side.BOTH, wide = 1.2f); next(1f, 2.4f, 2.6f); val s = if (hard > 0.35f && r.nextBoolean()) side else Side.BOTH; items += Item(ItemKind.BUBBLE, x, y, s); confetti(x, y + 1.6f, 4); y += BUBBLE_UP + 0.6f; next(0.5f, 2.6f, 1.6f); ledge(Side.BOTH, wide = 1.15f); if (r.nextBoolean()) flipSide() }
            Cut.BLOTS -> while (y < end) { next(); if (r.nextFloat() < 0.5f) flipSide(); ledge(if (r.nextFloat() < 0.5f) Side.BOTH else side); if (r.nextFloat() < mix(0.35f, 0.6f)) foe(FoeKind.BLOT, x + (if (r.nextBoolean()) 1.7f else -1.7f), y + 2f, if (r.nextFloat() < 0.4f) Side.BOTH else side.other, 7f, mix(0.2f, 0.32f)); spare() }
            Cut.TEARS -> while (y < end) { next(); if (r.nextFloat() < 0.4f) flipSide(); ledge(if (r.nextFloat() < 0.45f) Side.BOTH else side, LedgeKind.TEAR); if (r.nextFloat() < 0.6f - 0.4f * hard) ledges += Ledge(wrap(x + between(3f, 5f)), y + between(-0.6f, 0.4f), half(), Side.BOTH, LedgeKind.TEAR); treat(Side.BOTH) }
            Cut.GUSTS -> { winds += Wind(y + 1f, end + 1f, (if (r.nextBoolean()) 1 else -1) * mix(2.2f, 4.6f)); while (y < end) { next(); if (r.nextFloat() < 0.45f) flipSide(); ledge(if (r.nextFloat() < 0.5f) Side.BOTH else side, wide = 1.1f); spare() } }
            Cut.SNIPS -> while (y < end) { next(); if (r.nextFloat() < 0.45f) flipSide(); ledge(if (r.nextFloat() < 0.5f) Side.BOTH else side); if (r.nextFloat() < mix(0.35f, 0.6f)) foe(FoeKind.SNIP, between(1f, 9f), y + 1.7f, if (r.nextFloat() < 0.12f) Side.BOTH else if (r.nextBoolean()) Side.DAY else Side.NIGHT, between(2f, 4f), mix(0.8f, 1.5f)); treat(side) }
            Cut.SHUTTERS -> while (y < end) { next(); if (r.nextFloat() < 0.35f) flipSide(); ledge(if (r.nextFloat() < 0.6f) Side.BOTH else side, LedgeKind.SHUTTER, 1.1f, pace = 1f / mix(3.2f, 2.3f)); if (r.nextFloat() < 0.75f - hard * 0.4f) ledges += Ledge(wrap(x + between(3.4f, 5f)), y + between(-0.4f, 0.2f), half(), Side.BOTH, LedgeKind.SHUTTER, 0f, 1f / mix(3.2f, 2.3f), r.nextFloat())
                if (r.nextFloat() < 0.65f) { next(); if (r.nextBoolean()) flipSide(); ledge(if (r.nextFloat() < 0.5f) Side.BOTH else side) } } // somewhere to wait
            Cut.PUNCHES -> while (y < end) { next(); if (r.nextFloat() < 0.4f) flipSide(); val s = if (r.nextFloat() < 0.5f) Side.BOTH else side; val foeHere = r.nextFloat() < mix(0.4f, 0.65f); ledge(s, wide = if (foeHere) 1.5f else 1f); if (foeHere) foe(FoeKind.PUNCH, x, y + FoeKind.PUNCH.r, if (s == Side.BOTH) (if (r.nextFloat() < 0.5f) side else Side.BOTH) else s, 1.5f, mix(0.5f, 0.75f)); spare() }
            Cut.LIFTS -> while (y < end) { next(step = mix(SMALL_STEP, BIG_STEP) * 1.1f); if (r.nextFloat() < 0.45f) flipSide(); ledge(if (r.nextFloat() < 0.4f) Side.BOTH else side, LedgeKind.LIFT, 1.05f, between(0.8f, 1.3f), mix(1.2f, 2f)); treat(side); next(); ledge(if (r.nextFloat() < 0.6f) Side.BOTH else side) }
            Cut.RUBBERS -> while (y < end) { next(); ledge(Side.BOTH, wide = 1.15f); next(0.6f, 2.2f, 2.3f); foe(FoeKind.RUBBER, x, y, if (hard > 0.6f && r.nextBoolean()) side else Side.BOTH, 0.3f, 2f); confetti(x, y + 2f, 5, gap = 1f); y += 5f; next(0.6f, 2.6f, 1.8f); ledge(Side.BOTH, wide = 1.1f) }
            // The ledge is on one side, and something nasty is over it on the other: turn at the last moment.
            Cut.TRAPS -> while (y < end) { next(); flipSide(); ledge(side, wide = 1.1f); if (r.nextFloat() < mix(0.5f, 0.85f)) foe(if (r.nextFloat() < hard) FoeKind.SNIP else FoeKind.RUBBER, x, y + 1.9f, side.other, 0.7f, mix(1.2f, 2f)); treat(side) }
            Cut.FLIGHT -> { next(); ledge(Side.BOTH); items += Item(ItemKind.PLANE, x, y + 2.2f, side); val from = y; while (y < from + 30f) { next(); ledge(Side.BOTH); confetti(x, y, 3) } }
        }
    }

    private companion object { val SCRAPS_AT = floatArrayOf(0.2f, 0.5f, 0.78f); val HEARTS_AT = floatArrayOf(0.33f, 0.7f); val STAND_CLEAR = floatArrayOf(1.7f, 0.2f) }
}
