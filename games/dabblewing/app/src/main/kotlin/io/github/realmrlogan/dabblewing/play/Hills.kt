package io.github.realmrlogan.dabblewing.play

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

const val PUDDLE_HALF = 2.2f
const val SHROOM_HALF = 1.3f
const val DRAFT_HIGH = 17f    // how far up rising air reaches
const val NOWHERE = -1e4f     // the ground in a gap
private const val CHUNK = 30  // hills made at a time on a run without an end

/**
 * The ground: hilltops and dips in turn, with a smooth line between, and all that is on it.
 * An endless run and a boss get more of it as they go; the rest is made at once.
 */
class Hills(private val level: Level, seed: Int) {
    private val random = Random(seed)
    private var kx = FloatArray(512); private var ky = FloatArray(512); private var n = 0
    /** For a slope that breaks off half way up: how wide and how high the whole one is, kept with the place where it breaks. 0 for the others. */
    private var wide = FloatArray(512); private var high = FloatArray(512)
    val gaps = ArrayList<Stretch>(); val snow = ArrayList<Stretch>(); val ponds = ArrayList<Stretch>(); val drafts = ArrayList<Stretch>()
    val shrooms = ArrayList<Float>()
    val items = ArrayList<Item>(); val foes = ArrayList<Foe>()
    /** Where the last hill made so far ends. */
    val end get() = kx[n - 1]
    private var made = 0
    /** The water in the last dip, till the hill on its far side is there. */
    private var pending: Stretch? = null

    init {
        // A long slope to start on: nobody has to know anything to get going.
        knot(-60f, 13f); knot(-14f, 12.5f); knot(6f, 12f); knot(24f, 2f)
        if (level.long < 1e8f) { while (end < level.long) hill(); level(); suns() } else repeat(CHUNK) { hill() }
        sort()
    }

    fun more(x: Float) { if (level.long > 1e8f && x > end - 260f) { repeat(CHUNK) { hill() }; sort() } }

    private fun sort() { items.sortBy { it.x }; foes.sortBy { it.x } }
    private fun knot(x: Float, y: Float, w: Float = 0f, h: Float = 0f) {
        if (n == kx.size) { kx = kx.copyOf(n * 2); ky = ky.copyOf(n * 2); wide = wide.copyOf(n * 2); high = high.copyOf(n * 2) }
        kx[n] = x; ky[n] = y; wide[n] = w; high[n] = h; n++
    }
    private fun has(c: Cut) = c in level.cuts
    private fun roll(a: Float, b: Float) = a + (b - a) * random.nextFloat()
    private fun chance(p: Float) = random.nextFloat() < p

    /** From one dip over a top to the next, and what is on the way. */
    private fun hill() {
        val hard = min(1.45f, level.hard + if (level.endless) made * 0.004f else 0f); val first = made < 4 && !level.moon; made++
        val x0 = end; val y0 = ky[n - 1]
        val steep = 1f + 0.18f * hard + if (level.place == Place.SNOW) 0.1f else 0f
        val up = roll(9.5f, 15f - 1.5f * hard); val down = roll(10f, 15.5f)
        // The ups and downs wander, but not far from where they began.
        val lean = -y0 * 0.35f
        val rise = (up * roll(0.40f, 0.58f) * steep + lean * 0.5f).coerceIn(3.2f, 9.5f); val low = (down * roll(0.42f, 0.60f) * steep - lean * 0.5f).coerceIn(3.4f, 10f)
        val gap = has(Cut.GAPS) && !first && chance(0.30f + 0.12f * hard)
        val top: Float; val yTop: Float
        if (gap) { // the slope breaks off on the way up, and goes on beyond
            val cut = x0 + up * 0.62f; val lip = y0 + rise * (1 - cos(PI.toFloat() * 0.62f)) / 2; val far = roll(8.5f, 11.5f + 2.5f * hard)
            knot(cut, lip, up, rise); top = cut + far; yTop = lip - roll(0.6f, 2.6f)
            knot(top, yTop); gaps += Stretch(cut, top)
            for (k in 1..3) items += Item(ItemKind.DROP, cut + far * k / 4f, lip + 2.6f + 1.1f * (1 - (k - 2) * (k - 2)), k)
        } else { top = x0 + up; yTop = y0 + rise; knot(top, yTop) }
        val x1 = top + down; val y1 = yTop - low; knot(x1, y1)
        pending?.let(::shore); pending = null

        val pond = has(Cut.PONDS) && !first && chance(if (level.place == Place.LAKES) 0.55f else 0.22f)
        if (pond) pending = Stretch(x1, x1, y1 + low * roll(0.12f, 0.22f)) // fills the dip
        var busy = pond || gap
        if (!busy && has(Cut.SHROOMS) && !first && chance(if (level.place == Place.WOOD) 0.45f else 0.2f)) { shrooms += top - up * roll(0.05f, 0.3f); busy = true }
        if (!busy && has(Cut.DRAFTS) && !first && chance(if (level.place == Place.MILLS) 0.4f else 0.18f)) { val a = top - roll(1f, 4f); drafts += Stretch(a, a + roll(7f, 11f)); for (k in 0..3) items += Item(ItemKind.DROP, a + 2f + k * 2f, yTop + 5f + k * 1.6f, k); busy = true }
        if (has(Cut.SNOW) && !gap && !first && chance(0.42f + 0.1f * hard)) { val a = x0 + up * roll(0.35f, 0.5f); snow += Stretch(a, a + roll(4f, 7f)) }
        if (first) return drops(x0, top, x1)
        val much = 0.75f + 0.45f * hard; val boss = level.boss != null
        if (!boss) {
            if (has(Cut.BLOTS) && !gap && chance(0.24f * much)) { val x = if (chance(0.5f)) top + down * roll(0.55f, 0.8f) else x0 + up * roll(0.5f, 0.8f); foes += Foe(FoeKind.BLOT, x, raw(x) + 0.8f, roll(0f, 6f)) }
            else if (has(Cut.PUDDLES) && !pond && chance(0.24f * much)) { val x = top + down * roll(0.35f, 0.75f); foes += Foe(FoeKind.PUDDLE, x, raw(x)) }
            if (has(Cut.PUFFS) && chance(0.24f * much)) { val x = top + down * roll(0f, 0.8f); foes += Foe(FoeKind.PUFF, x, yTop + roll(3.5f, 7.5f), roll(0f, 6f)) }
            else if (has(Cut.ZAPS) && !gap && chance(0.24f * much)) { val x = top + down * roll(0f, 0.6f); foes += Foe(FoeKind.ZAP, x, yTop + roll(8.5f, 10f), roll(0f, ZAP_EVERY_S)) }
            if (has(Cut.KITES) && chance(0.05f)) items += Item(ItemKind.KITE, top + 2f, yTop + roll(3f, 5.5f))
            else if (has(Cut.BEAMS) && chance(0.05f + 0.02f * hard)) items += Item(ItemKind.BEAM, top + 1f, yTop + roll(2f, 5f))
        }
        drops(x0, top, x1)
    }

    /** Drops lie where a good slide or a good jump goes. */
    private fun drops(x0: Float, top: Float, x1: Float) {
        when {
            chance(0.36f) -> for (k in 0..4) { val x = top + (x1 - top) * (0.25f + 0.14f * k); items += Item(ItemKind.DROP, x, raw(x) + 1.1f, k) }
            chance(0.36f) -> { val h = roll(2.5f, 5.5f); for (k in 0..4) { val q = k / 4f; items += Item(ItemKind.DROP, top - 1f + 10f * q, raw(top) + h + 5f * q * (1 - q) - 3f * q * q, k) } }
        }
    }

    /** Where the water meets the slopes on both sides of a dip. */
    private fun shore(p: Stretch) { var a = p.from; while (raw(a) < p.top && a > p.from - 20) a -= 0.1f; var b = p.from; while (raw(b) < p.top && b < p.from + 20) b += 0.1f; ponds += Stretch(a, b, p.top); items.removeAll { it.x > a && it.x < b && it.y < p.top + 0.5f } }

    /** The way home: over a last top, and out along the flat. */
    private fun level() { pending = null; val x = end; val y = ky[n - 1]; knot(x + 14f, y + 4f); knot(x + 34f, y); knot(x + 400f, y) }
    /** Home is on the last top. */
    val home get() = kx[n - 3]

    /** Nothing before the top at [x] that takes the speed out of a jump. */
    private fun clear(x: Float): Boolean { val a = x - 18f; return gaps.none { it.to > a && it.from < x + 1f } && ponds.none { it.to > a && it.from < x } && snow.none { it.to > a && it.from < x } && shrooms.none { it > a && it < x + 6f } }

    /** Three gold suns: over a hilltop, low in a dip, and further up over another top. */
    private fun suns() {
        for (k in 0..2) {
            val want = level.long * (0.22f + 0.27f * k) + roll(-30f, 30f)
            var i = 4; while (i < n - 5 && !(kx[i] > want && ky[i] > ky[i + 1] && ky[i] > ky[i - 1] && (k == 1 || clear(kx[i])))) i++
            val low = k == 1
            val x = if (low) kx[i + 1] else kx[i] + (if (k == 0) 2.5f else 3.5f); val y = if (low) max(raw(x), pondTop(x)) + 1.3f else ky[i] + (if (k == 0) 1.8f else 2.4f + 0.4f * min(1f, level.hard))
            items.removeAll { it.kind != ItemKind.SUN && it.x > x - 2.2f && it.x < x + 2.2f && it.y > y - 2.2f && it.y < y + 2.2f }
            foes.removeAll { it.x > x - 5f && it.x < x + 5f }
            items += Item(ItemKind.SUN, x, y, k)
        }
    }

    // ---- Asking about it

    private fun at(x: Float): Int { var a = 0; var b = n - 1; while (b - a > 1) { val m = (a + b) ushr 1; if (kx[m] <= x) a = m else b = m }; return a }

    /** The line of the hills, without water or gaps. */
    private fun raw(x: Float): Float {
        val i = at(x); if (wide[i + 1] > 0f) return ky[i] + high[i + 1] * (1 - cos(PI.toFloat() * (x - kx[i]) / wide[i + 1])) / 2
        return ky[i] + (ky[i + 1] - ky[i]) * (1 - cos(PI.toFloat() * ((x - kx[i]) / (kx[i + 1] - kx[i])).coerceIn(0f, 1f))) / 2
    }
    private fun rawSlope(x: Float): Float {
        val i = at(x); val broken = wide[i + 1] > 0f; val w = if (broken) wide[i + 1] else kx[i + 1] - kx[i]; val h = if (broken) high[i + 1] else ky[i + 1] - ky[i]
        return h * PI.toFloat() / (2 * w) * sin(PI.toFloat() * ((x - kx[i]) / w).coerceIn(0f, 1f))
    }

    /** The one of [list] that [x] is in, if any. They are in order. */
    fun inside(list: ArrayList<Stretch>, x: Float): Stretch? { val i = after(list, x); return if (i < list.size && list[i].from <= x) list[i] else null }
    /** The first of [list] that ends beyond [x]. */
    fun after(list: ArrayList<Stretch>, x: Float): Int { var a = 0; var b = list.size; while (a < b) { val m = (a + b) ushr 1; if (list[m].to < x) a = m + 1 else b = m }; return a }

    private fun pondTop(x: Float) = inside(ponds, x)?.top ?: NOWHERE
    fun water(x: Float) = inside(ponds, x) != null
    fun gap(x: Float) = inside(gaps, x) != null
    /** What Dab can stand on, or [NOWHERE] over a gap. */
    fun ground(x: Float) = if (inside(gaps, x) != null) NOWHERE else max(raw(x), pondTop(x))
    fun slope(x: Float) = if (inside(ponds, x) != null) 0f else rawSlope(x)
    /** The ground for the drawing: the bed under the water too. */
    fun bed(x: Float) = raw(x)
    fun bedSlope(x: Float) = rawSlope(x)
}
