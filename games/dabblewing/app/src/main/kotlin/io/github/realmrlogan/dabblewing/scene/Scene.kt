package io.github.realmrlogan.dabblewing.scene

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LightingColorFilter
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import io.github.realmrlogan.dabblewing.Fonts
import io.github.realmrlogan.dabblewing.Palette
import io.github.realmrlogan.dabblewing.fade
import io.github.realmrlogan.dabblewing.lift
import io.github.realmrlogan.dabblewing.play.Boss
import io.github.realmrlogan.dabblewing.play.DAB_R
import io.github.realmrlogan.dabblewing.play.Event
import io.github.realmrlogan.dabblewing.play.FLOW_AT
import io.github.realmrlogan.dabblewing.play.Foe
import io.github.realmrlogan.dabblewing.play.FoeKind
import io.github.realmrlogan.dabblewing.play.Hills
import io.github.realmrlogan.dabblewing.play.Item
import io.github.realmrlogan.dabblewing.play.ItemKind
import io.github.realmrlogan.dabblewing.play.NOWHERE
import io.github.realmrlogan.dabblewing.play.Place
import io.github.realmrlogan.dabblewing.play.Run
import io.github.realmrlogan.dabblewing.play.What
import io.github.realmrlogan.dabblewing.play.strikes
import io.github.realmrlogan.dabblewing.play.warns
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

private const val VIEW = 20f          // the height of what's shown at first, in units
private const val WIDEST = 38f        // and of the most that's ever shown
private const val NARROW = 23f        // an upright screen shows at least this much from side to side
private const val COLUMN = 0.5f       // the hills are drawn in slices this wide
private const val SLOT = 6.5f         // one thing at most stands on each stretch this long
private const val HINT_S = 6f
private const val TAIL = 44

/** Draws the game: the place, the hills with the paint that spreads over them, Dab, and what the player needs to know. */
class Scene(private val art: Art, val dp: Float) {
    private val pic = Paint(Paint.FILTER_BITMAP_FLAG)
    private val dim = Paint(Paint.FILTER_BITMAP_FLAG)
    /** For what belongs to the place, which gets dark by moonlight. Dab and all that matters stay bright. */
    private val land = Paint(Paint.FILTER_BITMAP_FLAG)
    private val night = LightingColorFilter(0xFF989FD4.toInt(), 0)
    private val flash = LightingColorFilter(0xFFFFFFFF.toInt(), 0x2C2414)
    private val far = Paint(Paint.FILTER_BITMAP_FLAG)
    private val flat = Paint(Paint.ANTI_ALIAS_FLAG)
    private val ink = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND; color = Palette.INK }
    private val veil = Paint()
    private val text = Paint(Paint.ANTI_ALIAS_FLAG).apply { typeface = Fonts.display; textAlign = Paint.Align.CENTER }
    private val at = RectF(); private val from = Rect(); private val path = Path()
    private val sketch = Mesh(6, 220); private val painted = Mesh(6, 220); private val strip = Mesh(2, 220); private val wake = Mesh(5, TAIL + 1)
    /** The paper of the hills, a little more tinted further down. */
    private val plain = IntArray(6)
    val bits = Bits(art.splats)

    private var set: PlaceArt? = null
    val ready get() = set != null
    var w = 1; private set
    var h = 1; private set
    private var safeLeft = 0f; private var safeRight = 0f
    /** How far across the screen Dab is. */
    private var stand = 0.27f
    private var foot = 0f

    /** Pixels to a unit, and where the screen is over the hills. */
    var unit = 1f; private set
    private var camX = 0f; private var low = 0f; private var view = VIEW; private var fresh = true
    fun sx(x: Float) = stand * w + (x - camX) * unit
    fun sy(y: Float) = h - foot - (y - low) * unit

    private var time = 0f
    /** Seconds since the run was over. */
    private var after = 0f
    private var shake = 0f; private var bump = 0f; private var spin = 0f; private var lean = 0f; private var squash = 0f
    private var hint: String? = null; private var hintAt = 0f
    private var best = 0; private var passed = false
    private val tailX = FloatArray(TAIL); private val tailY = FloatArray(TAIL); private var tail = 0; private var bright = 0f

    fun use(s: PlaceArt, left: Float, right: Float) {
        set = s; w = s.w; h = s.h; safeLeft = left; safeRight = right; fresh = true
        far.colorFilter = if (s.moon) night else null; land.colorFilter = far.colorFilter
        for (r in 0..5) { val k = 0.03f + r * 0.036f; val tone = Palette.of(s.place); val dark = if (s.moon) 0xFF8A90B8.toInt() else -1; plain[r] = Color.rgb(part(tone, dark, 16, k), part(tone, dark, 8, k), part(tone, dark, 0, k)) }
        veil.shader = LinearGradient(0f, 0f, 1f, 0f, 0xE0343A5C.toInt(), 0x00343A5C, Shader.TileMode.CLAMP)
    }

    private fun part(tone: Int, paper: Int, shift: Int, k: Float) = ((paper shr shift and 255) * (1 - k * (1 - (tone shr shift and 255) / 255f))).toInt()

    fun reset(run: Run?, best: Int) {
        bits.clear(); shake = 0f; bump = 0f; spin = 0f; after = 0f; tail = 0; bright = 0f; this.best = best; passed = false; fresh = true; numberFor = -1
        hint = run?.level?.let { l -> if (l.calm || l.endless || l.moon) null else HINTS[l.index] }; hintAt = 0f
    }

    fun step(dt: Float, run: Run) {
        time += dt; hintAt += dt; shake = max(0f, shake - dt * 2.4f); bump = max(0f, bump - dt * 3f); squash = max(0f, squash - dt * 6f)
        if (run.over) after += dt
        bits.step(dt, if (run.over) 0f else run.vx * 0.93f); look(dt, run)
        spin = if (run.tucked && !run.onGround && run.kite <= 0f && run.rescue <= 0f && !run.over) spin + dt * 700f else 0f
        val want = if (run.rescue > 0f || run.over) 0f else run.lean; lean += (want - lean) * min(1f, dt * (if (run.onGround) 18f else 8f))
        // The wake that a flow leaves behind.
        bright = if (run.flow || run.kite > 0f) min(1f, bright + dt * 4) else max(0f, bright - dt * 2)
        val i = tail % TAIL; if (tail == 0 || run.x - tailX[(tail - 1) % TAIL] > 0.35f) { tailX[i] = run.x; tailY[i] = run.y + DAB_R; tail++ }
        if (run.level.endless && best > 60 && !passed && run.x > best) { passed = true; bits.say(run.x, run.y + 3f, "New best!", Palette.RED) }
    }

    /** Dab stays where the player looks, and the picture grows when Dab flies high. */
    private fun look(dt: Float, run: Run) {
        val hills = run.hills; val x = run.x; val upright = h > w
        stand = if (run.level.calm) (if (upright) 0.36f else 0.62f) else if (upright) 0.26f else 0.30f
        val ground = (hills.bed(x) + hills.bed(x + 7f) + hills.bed(x + 14f) + hills.bed(x + 20f)) / 4
        val under = if (run.level.calm) 4.5f else 6.2f
        val bottom = min(ground - under, run.y - 4.5f); val top = max(run.y + 5f, bottom + VIEW)
        val k = if (fresh) 1f else min(1f, dt * 3.2f); fresh = false
        view += (min(WIDEST, top - bottom) - view) * k; low += (max(bottom, top - WIDEST) - low) * k
        low = low.coerceIn(run.y + 3.2f - view, max(run.y + 3.2f - view, run.y - 2.2f))
        camX = x; unit = min(h / view, w / (NARROW * view / VIEW)); foot = if (run.level.calm && upright) h * 0.40f else (h - view * unit) * 0.3f
    }

    fun see(e: Event) {
        when (e.what) {
            What.SWOOP -> { squash = 1f; bits.burst(e.x, e.y, 10, 7f, -1, 0.6f, along = 6f); bits.say(e.x, e.y + 2.6f, SWOOPS[min(e.n, SWOOPS.size - 1)], Palette.BLUE) }
            What.FLOW -> { squash = 1f; bits.burst(e.x, e.y, 26, 11f, -1, 0.9f, along = 8f); bits.say(e.x, e.y + 2.8f, "Flow!", Palette.RED); bump = 1f }
            What.THUD -> { squash = 1.4f; bits.burst(e.x, e.y, 6, 4f, Bits.GREY, 0.5f) }
            What.DROP -> bits.burst(e.x, e.y, 4, 4f, e.n % 5, 0.4f)
            What.SUN -> { bits.burst(e.x, e.y, 16, 8f, 2, 0.7f); bits.say(e.x, e.y + 1f, "Sun!", 0xFFD07A00.toInt()); bump = 1f }
            What.KITE -> { bits.burst(e.x, e.y, 12, 7f, -1); bits.say(e.x, e.y + 1f, "Whee!", Palette.RED) }
            What.BEAM -> { bits.burst(e.x, e.y, 14, 8f, 2); bits.say(e.x, e.y + 1f, "Back, rain!", 0xFFD07A00.toInt()) }
            What.SHROOM -> { bits.burst(e.x, e.y, 10, 6f, 0); bits.say(e.x, e.y + 2.5f, "Boing!", Palette.RED) }
            What.SKIM -> bits.burst(e.x, e.y, 6, 5f, 4, 0.45f, up = 4f, along = 5f)
            What.SPLASH -> { bits.burst(e.x, e.y, 16, 7f, 4, 0.7f, up = 7f); shake = max(shake, 0.2f) }
            What.POP -> { bits.burst(e.x, e.y, 18, 9f, -1, 0.9f); bits.say(e.x, e.y + 1.5f, "Pop!", 0xFF8C4AA8.toInt()); shake = max(shake, 0.2f) }
            What.BUMP, What.ZAP -> { bits.burst(e.x, e.y + 0.6f, 14, 6f, if (e.what == What.ZAP) 2 else Bits.GREY, 0.8f); shake = 0.7f }
            What.WHOOPS -> { shake = 0.4f; bits.say(e.x, e.y + 8f, "Whoops!", Palette.BLUE) }
            What.RAIN_NEAR -> bits.say(e.x + 2f, e.y + 4f, "Hurry!", Palette.RAIN)
            What.BOSS_COMES -> shake = 0.6f
            What.BOSS_HIT -> { bits.burst(e.x, e.y, 40, 13f, -1, 1.3f); shake = 0.8f; bits.say(e.x, e.y + 2f, "Splat!", Palette.RED) }
            What.BOSS_BEATEN -> { bits.burst(e.x, e.y, 80, 17f, -1, 1.6f); shake = 1.3f }
            What.WON -> bits.burst(e.x, e.y + 3f, 60, 13f, -1, 1.1f, up = 7f)
            else -> Unit
        }
    }

    // ---- Pieces

    private fun put(c: Canvas, b: Bitmap, x: Float, y: Float, w: Float, h: Float, p: Paint = pic) { at.set(x - w / 2, y - h / 2, x + w / 2, y + h / 2); c.drawBitmap(b, null, at, p) }
    /** A picture at its own size with its middle at ([x], [y]) over the hills. */
    private fun place(c: Canvas, b: Bitmap, x: Float, y: Float, k: Float = 1f, turn: Float = 0f, p: Paint = pic) {
        val z = unit / PIXELS * k; val px = sx(x); val py = sy(y)
        if (turn == 0f) { put(c, b, px, py, b.width * z, b.height * z, p); return }
        c.save(); c.rotate(-turn, px, py); put(c, b, px, py, b.width * z, b.height * z, p); c.restore()
    }

    private fun behind(c: Canvas, s: PlaceArt) {
        c.drawBitmap(s.sky, 0f, 0f, null)
        for (i in 0..1) {
            val b = s.far[i]; val z = h * (if (i == 0) 0.52f else 0.44f) / b.height; val wide = b.width * z; val y = h * (if (i == 0) 0.36f else 0.56f) + (low + 6f) * unit * (if (i == 0) 0.05f else 0.12f)
            var x = -((camX * unit * (if (i == 0) 0.07f else 0.17f)) % wide); if (x > 0) x -= wide
            while (x < w) { at.set(floor(x), y, floor(x + wide), y + b.height * z); c.drawBitmap(b, null, at, far); x += wide }
            if (y + b.height * z < h) { from.set(0, b.height - 3, b.width, b.height - 1); x = -((camX * unit * (if (i == 0) 0.07f else 0.17f)) % wide); while (x < w) { at.set(floor(x), y + b.height * z, floor(x + wide), h.toFloat()); c.drawBitmap(b, from, at, far); x += wide } } // on down to the edge
        }
    }

    /** Seconds since the hills were painted at [x], below 0 if they aren't. After a win the paint runs out both ways. */
    private fun since(run: Run, x: Int): Float {
        val p = run.paint; val t = if (x < 0) 9f else if (x >= p.size || p[x] < 0f) -1f else run.time + after - p[x]
        return if (run.won) max(t, after - abs(x - camX) * 0.045f) else t
    }

    /** Hills in pencil, and over them the paint, which runs down from the line where Dab touched it. */
    private fun hills(c: Canvas, s: PlaceArt, run: Run) {
        val hills = run.hills; val x0 = camX - stand * w / unit - 1f; val x1 = camX + (1 - stand) * w / unit + 1f; val floor = low - foot / unit - 0.5f
        val slice = if ((x1 - x0) / COLUMN > 190) COLUMN * 2 else COLUMN
        sketch.clear(); painted.clear()
        var g = hills.after(hills.gaps, x0); var x = floor(x0 / slice) * slice; var first = true
        val base = floor(x0 / 16f) * 16f; val moon = s.moon; val tint = if (moon) 0x9AA2DE else 0xFFFFFF
        while (x < x1 && !sketch.full) {
            val gap = if (g < hills.gaps.size) hills.gaps[g] else null
            if (gap != null && x >= gap.from) { // up to the edge, and on from the other
                if (!first && x > gap.from) { column(run, hills, gap.from, base, floor, tint); sketch.join(); painted.join() }
                x = gap.to; first = true; g++; if (sketch.full) break
            }
            column(run, hills, x, base, floor, tint)
            if (!first) { sketch.join(); painted.join() }
            first = false; val snap = floor(x / slice + 1.001f) * slice; val next = if (g < hills.gaps.size) hills.gaps[g].from else 1e9f
            x = if (x < next && snap > next) next + 0.0001f else snap
        }
        sketch.draw(c, art.sketch); painted.draw(c, s.hill)
        // The torn edges of a gap.
        ink.strokeWidth = 0.09f * unit; ink.color = if (moon) 0xFF1D1B33.toInt() else Palette.INK
        g = hills.after(hills.gaps, x0); while (g < hills.gaps.size && hills.gaps[g].from < x1) { val q = hills.gaps[g]; cliff(c, q.from, hills.bed(q.from), floor, 1f); cliff(c, q.to, hills.bed(q.to), floor, -1f); g++ }
    }

    private fun cliff(c: Canvas, x: Float, y: Float, floor: Float, out: Float) {
        path.rewind(); path.moveTo(sx(x), sy(y)); var d = 0f; var i = 0
        while (y - d > floor) { d += 1.7f; i++; path.quadTo(sx(x) + out * unit * 0.22f, sy(y - d + 0.8f), sx(x), sy(y - d)) }
        c.drawPath(path, ink)
    }

    private fun column(run: Run, hills: Hills, x: Float, base: Float, floor: Float, tint: Int) {
        val g = hills.bed(x); val px = sx(x); val u = (x - base) * HILL_PIXELS; val i = floor(x).toInt()
        val rough = 0.16f * sin(x * 2.7f) + 0.12f * sin(x * 6.1f)
        val deep = max(7.5f, g - floor)
        for (r in 0..5) {
            val d = if (r == 5) deep else DEPTHS[r]; val v = if (r == 5) min(760f, HILL_TOP + deep * HILL_PIXELS) else HILL_TOP + d * HILL_PIXELS; val y = sy(g - d)
            val late = max(0f, d) * (0.05f + 0.04f * rough) + rough * 0.4f + 0.05f
            // The edge of the paint strays from side to side on its way down.
            val q = x + STRAY[r] + 0.35f * sin(r * 2.1f + i * 0.7f) * min(1, r); val n = floor(q).toInt(); val f = q - n; val a = since(run, n); val b = since(run, n - 1); val ka = soak(a, late); val kb = soak(b, late)
            sketch.point(px, y, u, v, plain[r]); painted.point(px, y, u, v, ((kb + (ka - kb) * f) * 255).toInt() shl 24 or tint)
        }
    }
    private fun soak(since: Float, late: Float) = if (since < 0f) 0f else ((since - late) * 3.6f).coerceIn(0f, 1f)

    /** Ponds and deep snow lie over the hills. */
    private fun strips(c: Canvas, s: PlaceArt, run: Run) {
        val hills = run.hills; val x0 = camX - stand * w / unit - 1f; val x1 = camX + (1 - stand) * w / unit + 1f; val base = floor(x0 / 16f) * 16f; val tint = if (s.moon) 0xFF9AA4E0.toInt() else -1
        strip.clear(); var i = hills.after(hills.ponds, x0)
        while (i < hills.ponds.size && hills.ponds[i].from < x1) {
            val p = hills.ponds[i++]; var x = p.from; var first = true
            while (!strip.full) { val top = p.top + 0.05f * sin(x * 2.2f + time * 2.4f); val bed = min(top, hills.bed(x)); strip.point(sx(x), sy(top + 0.2f), (x - base) * HILL_PIXELS, 0f, tint); strip.point(sx(x), sy(bed), (x - base) * HILL_PIXELS, min(250f, 13f + (top - bed) * HILL_PIXELS), tint); if (!first) strip.join(); first = false; if (x >= p.to) break; x = min(p.to, x + COLUMN) }
        }
        strip.draw(c, art.water)
        strip.clear(); i = hills.after(hills.snow, x0)
        while (i < hills.snow.size && hills.snow[i].from < x1) {
            val p = hills.snow[i++]; var x = p.from; var first = true
            while (!strip.full) { val t = (x - p.from) / (p.to - p.from); val k = sqrt(max(0f, 4 * t * (1 - t))); val g = hills.bed(x); strip.point(sx(x), sy(g + 0.55f * k), (x - base) * HILL_PIXELS, 0f, tint); strip.point(sx(x), sy(g - 1.0f * k), (x - base) * HILL_PIXELS, 128f, tint); if (!first) strip.join(); first = false; if (x >= p.to) break; x = min(p.to, x + COLUMN) }
        }
        strip.draw(c, art.drift)
    }

    /** What stands on the hills: a pencil drawing till the paint gets there, and then it pops into colour. */
    private fun stands(c: Canvas, s: PlaceArt, run: Run) {
        val hills = run.hills; val x1 = camX + (1 - stand) * w / unit + 3f; var slot = floor((camX - stand * w / unit - 3f) / SLOT).toInt()
        while (slot * SLOT < x1) {
            var q = slot * 73856093 xor run.level.index * 19349663; q = q xor (q ushr 13); q *= 1274126177; q = q xor (q ushr 16)
            val x = slot * SLOT + (q and 15) * 0.25f; val water = hills.water(x); var kind = q ushr 4 and 3; val lily = s.place == Place.LAKES
            slot++
            if (q ushr 6 and 7 == 0 || hills.gap(x) || hills.gap(x - 1.6f) || hills.gap(x + 1.6f)) continue
            if (water) { if (!lily) continue; kind = 2 } else if (lily && kind == 2) kind = 0
            if (!run.level.calm && x > hills.home - 7f && run.level.long < 1e8f && x < hills.home + 7f) continue
            val slope = if (water) 0f else abs(hills.slope(x)); if (slope > 0.75f) continue
            val since = since(run, max(0, x.toInt())) - 0.12f - (q ushr 9 and 7) * 0.03f; val b = s.stands[kind * 2 + if (since > 0f) 1 else 0]
            val k = (0.85f + (q ushr 12 and 7) * 0.05f) * if (since > 0f && since < 0.45f) 1f + 0.28f * sin(since / 0.45f * PI.toFloat()) else 1f
            val z = unit / PIXELS * k; val px = sx(x); val py = sy((if (water) hills.ground(x) - 0.25f else hills.bed(x)) - 0.12f - slope * b.width / PIXELS * 0.32f)
            val sway = if (since > 0f) 1.6f * sin(time * 1.3f + slot) else 0f
            c.save(); c.translate(px, py); c.rotate(sway); at.set(-b.width * z / 2, -b.height * z, b.width * z / 2, 0f); c.drawBitmap(b, null, at, land)
            if (kind == 0 && since > 0f) s.sails?.let { f -> val hx = (141f / 280 - 0.5f) * b.width * z; val hy = (165f / 430 - 1f) * b.height * z; c.rotate(time * 50f, hx, hy); put(c, f, hx, hy, f.width * z, f.height * z, land) }
            c.restore()
        }
    }

    private fun items(c: Canvas, run: Run) {
        for (i in run.itemFrom until run.itemTo) { val q = run.hills.items[i]; if (!q.taken) item(c, q) }
        val x0 = camX - stand * w / unit - 2f; val x1 = camX + (1 - stand) * w / unit + 2f
        for (i in 0 until run.hills.shrooms.size) { val x = run.hills.shrooms[i]; if (x > x0 && x < x1) { val k = if (abs(x - run.x) < 6f && !run.onGround && run.air < 0.3f) 1f - 0.3f * (1 - run.air / 0.3f) else 1f; val z = unit / PIXELS; val b = art.shroom; at.set(sx(x) - b.width * z / 2, sy(run.hills.bed(x) - 0.35f) - b.height * z * k, sx(x) + b.width * z / 2, sy(run.hills.bed(x) - 0.35f)); c.drawBitmap(b, null, at, pic) } }
        var d = run.hills.after(run.hills.drafts, x0) // curls of rising air
        while (d < run.hills.drafts.size && run.hills.drafts[d].from < x1) {
            val q = run.hills.drafts[d++]
            for (k in 0..4) { val t = (time * 0.55f + k * 0.2f) % 1f; dim.alpha = (230 * sin(t * PI.toFloat())).toInt(); place(c, art.wisp, q.from + (q.to - q.from) * (0.18f + 0.16f * (k * 3 % 5)), run.hills.bed((q.from + q.to) / 2) + 1f + 15f * t, 0.8f, 62f, dim) }
        }
        dim.alpha = 255
    }

    private fun item(c: Canvas, q: Item) {
        val bob = 0.12f * sin(time * 3f + q.x)
        when (q.kind) {
            ItemKind.DROP -> place(c, art.drops[q.n % 5], q.x, q.y + bob, 1.05f)
            ItemKind.SUN -> { halo(c, q.x, q.y + bob); place(c, art.sun, q.x, q.y + bob, 1.1f + 0.06f * sin(time * 4), time * 24f % 360f) }
            ItemKind.KITE -> { halo(c, q.x, q.y + bob); place(c, art.kite, q.x, q.y + bob, 1f, 10f * sin(time * 2f)) }
            ItemKind.BEAM -> { halo(c, q.x, q.y + bob); place(c, art.beam, q.x, q.y + bob, 1f + 0.05f * sin(time * 4)) }
        }
    }
    private fun halo(c: Canvas, x: Float, y: Float) { flat.color = 0x50FFF3B8; c.drawCircle(sx(x), sy(y), unit * (1.55f + 0.15f * sin(time * 4)), flat) }

    private fun foe(c: Canvas, f: Foe, run: Run) {
        val b = art.foes[f.kind.ordinal]
        if (f.gone) { val k = (run.time - f.goneAt) * 4f; if (k < 1f) place(c, b, f.x, f.y + k, 1f - k, k * 160f); return }
        when (f.kind) {
            FoeKind.BLOT -> { val s = 0.07f * sin(time * 5 + f.phase); val z = unit / PIXELS; val g = sy(run.hills.bed(f.x) - 0.15f); at.set(sx(f.x) - b.width * z * (0.5f - s / 2), g - b.height * z * (1 + s), sx(f.x) + b.width * z * (0.5f - s / 2), g); c.drawBitmap(b, null, at, pic) }
            FoeKind.PUFF -> place(c, b, f.x, f.y + 0.6f * sin(run.time * 2 + f.phase), 1f, 5f * sin(time * 1.4f))
            FoeKind.PUDDLE -> place(c, b, f.x, f.y + 0.05f, 1f, Math.toDegrees(kotlin.math.atan(run.hills.bedSlope(f.x)).toDouble()).toFloat())
            FoeKind.ZAP -> {
                val g = run.hills.bed(f.x); val warns = f.warns(run.time); val strikes = f.strikes(run.time)
                if (warns) { ink.color = Palette.GOLD.fade(if ((time * 12).toInt() % 2 == 0) 230 else 90); ink.strokeWidth = 0.13f * unit; var y = f.y - 1f; while (y > g + 0.4f) { c.drawLine(sx(f.x), sy(y), sx(f.x), sy(y - 0.5f), ink); y -= 1f } }
                if (strikes) { val wide = unit * 1.5f; flat.color = 0x70FFF0A0; c.drawRect(sx(f.x) - wide * 0.7f, sy(f.y), sx(f.x) + wide * 0.7f, sy(g), flat); at.set(sx(f.x) - wide / 2, sy(f.y - 0.4f), sx(f.x) + wide / 2, sy(g)); c.drawBitmap(art.bolt, null, at, pic) }
                place(c, b, f.x + if (warns) 0.08f * sin(time * 60) else 0f, f.y, if (strikes) 1.12f else 1f)
            }
        }
    }

    private fun boss(c: Canvas, s: PlaceArt, run: Run) {
        val b = run.boss ?: return; if (s.boss.isEmpty()) return
        val t = after; val y = if (b.beaten) b.y + (9f - 26f * t) * t else b.y; val x = if (b.beaten) b.x + 5f * t else b.x
        val hit = b.sinceHit < 0.7f || b.beaten; val m = if (hit) 1 else if (b.tired) 2 else 0
        val turn = if (b.beaten) t * 260f else if (hit) 14f * sin(b.sinceHit * 40f) else 4f * sin(b.time * (if (b.tired) 2.5f else 9f)); val k = if (hit) 1.12f else 1f + 0.03f * sin(b.time * (if (b.tired) 5f else 10f))
        place(c, s.boss[m], x, y, k, turn)
        val edge = w - safeRight - 34 * dp
        if (!b.beaten && sx(b.x) - 2f * unit > w) { // away to the right: where it is, and how far
            val py = sy(b.y).coerceIn(h * 0.25f, h * 0.8f); val r = 26 * dp; flat.color = Palette.PAPER; c.drawCircle(edge, py, r, flat); ink.color = Palette.INK; ink.strokeWidth = 2.5f * dp; c.drawCircle(edge, py, r, ink)
            put(c, s.boss[m], edge, py, r * 1.7f, r * 1.7f); path.rewind(); path.moveTo(edge + r + 9 * dp, py); path.lineTo(edge + r - 1 * dp, py - 7 * dp); path.lineTo(edge + r - 1 * dp, py + 7 * dp); path.close(); flat.color = Palette.RED; c.drawPath(path, flat)
        }
    }

    private fun wake(c: Canvas, run: Run) {
        if (bright <= 0f || tail < 3) return
        wake.clear(); val n = min(tail, TAIL)
        for (j in 0..n) {
            val i = if (j < n) (tail - n + j) % TAIL else -1; val x = if (i < 0) run.x else tailX[i]; val y = if (i < 0) run.y + DAB_R else tailY[i]; val k = j / n.toFloat(); val half = 0.25f + 0.5f * k; val a = (bright * k * 215).toInt()
            for (r in 0..4) wake.point(sx(x), sy(y + half - half * r / 2f), x * 40f % 4096f, 95f * r / 4, WAKE[r].fade(a))
            if (j > 0) wake.join()
        }
        wake.draw(c, art.trail)
    }

    private fun dab(c: Canvas, s: PlaceArt, run: Run) {
        val done = run.over; var y = run.y; var x = run.x
        if (done && run.won) { val g = run.hills.ground(x).let { if (it == NOWHERE) run.hills.bed(x) else it }; y = max(g, y - 22f * after * after); y += abs(sin(after * 5.5f)) * 1.2f * min(1f, after * 3) }
        val pose = when {
            done && run.won -> Pose.CHEER
            done || run.dazed > 0f || run.rescue > 0f -> Pose.DIZZY
            run.kite > 0f -> Pose.GLIDE0
            run.tucked -> Pose.TUCK
            run.onGround -> if ((run.x * 0.35f).toInt() % 2 == 0) Pose.SLIDE0 else Pose.SLIDE1
            else -> if (run.vy > 2f || (time * 6).toInt() % 2 == 0) Pose.GLIDE0 else Pose.GLIDE1
        }
        val b = s.dab[pose.ordinal]; val r = Math.toRadians(lean.toDouble()); val z = unit / PIXELS * 1.02f
        x -= (DAB_R * sin(r)).toFloat() * if (run.onGround) 1f else 0f; y += DAB_R * (if (run.onGround) cos(r).toFloat() else 1f)
        val px = sx(x); val py = sy(y)
        if (run.kite > 0f) { ink.color = Palette.INK; ink.strokeWidth = 1.6f * dp; c.drawLine(px, py, px - unit * 0.6f, py - 2.6f * unit, ink); put(c, art.kite, px - unit * 0.6f, py - 3.4f * unit, 2.1f * unit, 2.35f * unit) }
        c.save(); c.translate(px, py); c.rotate(-lean + if (run.tucked && !run.onGround) spin else 0f + if (run.dazed > 0f) 12f * sin(time * 30f) else 0f)
        val q = squash * 0.16f; c.scale(1 + q, 1 - q); at.set(-150 * z, -132 * z, 150 * z, 120 * z)
        if (run.flow) pic.colorFilter = flash
        c.drawBitmap(b, null, at, pic); c.restore(); pic.colorFilter = null
    }

    /** The front of the rain, with its cloud over it. Before it can be seen, the left edge gets dark. */
    private fun rain(c: Canvas, run: Run) {
        if (run.level.calm) return
        val front = run.rain + after * (if (run.won) -12f else 9f); val behind = run.x - front; val px = sx(front); val near = ((34f - behind) / 24f).coerceIn(0f, 1f)
        if (near > 0f) { veil.alpha = (200 * near).toInt(); c.save(); c.scale(w * 0.30f * near + 1, 1f); c.drawRect(0f, 0f, 1f, h.toFloat(), veil); c.restore() }
        val b = art.rain; val tall = h * 1.25f; val wide = tall * b.width / b.height; if (px < -wide * 0.3f) return
        val left = px - wide * 0.80f; dim.alpha = 236
        val y = -(tall - h) * (0.5f + 0.5f * sin(time * 0.7f)); at.set(left, y, left + wide, y + tall); c.drawBitmap(b, null, at, dim)
        // The same again behind it, turned round every other time so that no edge shows.
        var end = left; var back = true; val part = wide * 0.6f; from.set(0, 0, (b.width * 0.6f).toInt(), b.height)
        while (end > 0f) { c.save(); if (back) c.scale(-1f, 1f, end - part / 2, 0f); at.set(end - part, y, end, y + tall); c.drawBitmap(b, from, at, dim); c.restore(); end -= part; back = !back }
        dim.alpha = 255; ink.color = 0x90C3D0F2.toInt(); ink.strokeWidth = 2 * dp
        for (i in 0 until 34) { val rx = px - (i * 37 % 100) / 100f * max(wide * 0.8f, px); val ry = ((i * 53 % 97) / 97f + time * 1.9f) % 1f * h * 1.15f; if (rx > -9f) c.drawLine(rx, ry, rx - 5 * dp, ry - 24 * dp, ink) }
        val cw = 8.5f * unit; val ch = cw * art.cloud.height / art.cloud.width
        for (i in 0..2) put(c, art.cloud, px - i * cw * 0.7f + 0.2f * unit * sin(time * 2 + i), ch * (0.30f + 0.12f * (i % 2)) + 3 * dp * sin(time * 3 + i), cw, ch)
    }

    fun draw(c: Canvas, run: Run) {
        val s = set ?: return; if (fresh) look(0f, run)
        c.save()
        if (shake > 0f) { c.drawColor(Palette.PAPER); c.translate(sin(time * 61f) * shake * 5 * dp, cos(time * 53f) * shake * 4 * dp) }
        behind(c, s); stands(c, s, run)
        if (run.boss == null && run.level.long < 1e8f) { val x = run.hills.home; if (sx(x) - 5 * unit < w) { val b = art.home; val z = unit / PIXELS; val g = sy(run.hills.bed(x) - 0.3f); at.set(sx(x) - b.width * z / 2, g - b.height * z, sx(x) + b.width * z / 2, g); c.drawBitmap(b, null, at, land) } }
        hills(c, s, run); strips(c, s, run)
        items(c, run)
        for (i in run.foeFrom until run.foeTo) { val f = run.hills.foes[i]; if (sx(f.x) > -3 * unit && sx(f.x) < w + 3 * unit) foe(c, f, run) }
        wake(c, run); boss(c, s, run); dab(c, s, run); bits.draw(c, this); rain(c, run); bits.drawWords(c, this)
        c.restore()
        if (!run.level.calm) hud(c, s, run)
    }

    // ---- What the player needs to know

    private var numberFor = -1; private var number = ""

    private fun say(c: Canvas, s: String, x: Float, y: Float, size: Float, colour: Int) {
        text.textSize = size; text.style = Paint.Style.STROKE; text.strokeWidth = size * 0.24f; text.strokeJoin = Paint.Join.ROUND; text.color = Palette.PAPER; c.drawText(s, x, y, text)
        text.style = Paint.Style.FILL; text.color = colour; c.drawText(s, x, y, text)
    }

    private fun hud(c: Canvas, s: PlaceArt, run: Run) {
        val big = min(w, h) >= 600 * dp; val size = (if (big) 46 else 34) * dp; val x0 = safeLeft + 14 * dp; val top = 12 * dp + size / 2; val tight = w < 520 * dp; val wide = if (tight) w * 0.72f else min(w * 0.36f, 420 * dp); val mid = w / 2f; val l = run.level
        if (run.boss == null && !l.endless) {
            for (i in 0..2) { val got = run.suns shr i and 1 == 1; dim.alpha = if (got) 255 else 80; val z = size * 1.1f * if (got && bump > 0f) 1f + 0.2f * bump else 1f; if (!got) { flat.color = 0x70FDFAF1; c.drawCircle(x0 + size / 2 + i * size * 1.06f, top, size * 0.42f, flat) }; put(c, art.sun, x0 + size / 2 + i * size * 1.06f, top, z, z, dim) }
            dim.alpha = 255
            // How much is painted, with a notch at what a star needs.
            val y = top + size * 0.88f; val bw = size * 3.1f; val bh = size * 0.28f; val k = run.percent / 100f; bar(c, x0, y, bw, bh, k, if (run.percent >= l.paint) 0xFF4FA050.toInt() else Palette.of(l.place))
            val nx = x0 + bw * l.paint / 100f; ink.color = Palette.INK; ink.strokeWidth = 2.6f * dp; c.drawLine(nx, y - bh * 0.95f, nx, y + bh * 0.95f, ink)
        } else {
            val m = if (l.endless) run.far.toInt() else 0
            if (l.endless) { if (m != numberFor) { numberFor = m; number = m.toString() }; text.textAlign = Paint.Align.LEFT; say(c, number, x0, top + size * 0.4f, size * 1.05f, Palette.INK); text.textAlign = Paint.Align.CENTER }
        }
        val y = if (tight) 92 * dp else 12 * dp + size * 0.35f // a narrow screen has its row under the button
        val boss = run.boss
        if (boss != null) hits(c, boss, mid, y, wide) else if (l.long < 1e8f) {
            val a = mid - wide / 2; val k = (run.x / run.hills.home).coerceIn(0f, 1f); bar(c, a, y, wide, 9 * dp, k, Palette.of(l.place))
            val r = (run.rain / run.hills.home).coerceIn(0f, 1f); put(c, art.cloud, a + wide * r, y, size * 0.95f, size * 0.44f); put(c, s.dab[Pose.SLIDE0.ordinal], a + wide * k, y - size * 0.06f, size * 1.0f, size * 0.84f); put(c, art.home, a + wide + size * 0.3f, y, size * 0.8f, size * 0.92f)
        }
        // Good landings in a row fill three drops, and then Dab is in flow.
        val py = y + size * 0.78f
        if (run.swoops > 0) for (i in 0 until FLOW_AT) { val on = i < run.swoops; dim.alpha = if (on) 255 else 70; val z = size * 0.56f * if (run.flow) 1.12f + 0.1f * sin(time * 9 + i) else 1f; put(c, art.drops[if (run.flow) (i * 2 + (time * 5).toInt()) % 5 else 4], mid + (i - 1) * size * 0.62f, py, z * 0.78f, z, dim) }
        dim.alpha = 255
        hint?.let { q -> if (hintAt < HINT_S && !run.over) banner(c, q, h * 0.33f, min(1f, hintAt * 5) * min(1f, (HINT_S - hintAt) * 4)) }
    }

    private fun bar(c: Canvas, x: Float, y: Float, wide: Float, tall: Float, k: Float, colour: Int) {
        val r = tall / 2; at.set(x - 2 * dp, y - r - 2 * dp, x + wide + 2 * dp, y + r + 2 * dp); flat.color = 0xFF55536E.toInt(); c.drawRoundRect(at, r + 2 * dp, r + 2 * dp, flat); at.inset(2 * dp, 2 * dp); flat.color = Palette.PAPER; c.drawRoundRect(at, r, r, flat)
        if (k > 0f) { at.right = x + max(tall, wide * k); flat.color = colour; c.drawRoundRect(at, r, r, flat); at.bottom = y; at.inset(r * 0.5f, r * 0.3f); flat.color = lift(colour, 0.35f).fade(130); c.drawRoundRect(at, r * 0.6f, r * 0.6f, flat) }
    }

    private fun hits(c: Canvas, b: Boss, mid: Float, y: Float, wide: Float) {
        text.style = Paint.Style.FILL; val step = min(30 * dp, wide / b.whole); val z = step * 0.98f
        for (i in 0 until b.whole) { val x = mid + (i - (b.whole - 1) / 2f) * step; val on = i < b.hits; flat.color = 0xFF55536E.toInt(); c.drawCircle(x, y, z * 0.46f, flat); flat.color = if (on) Palette.RED else Palette.PAPER; c.drawCircle(x, y, z * 0.36f, flat) }
    }

    private fun banner(c: Canvas, s: String, y: Float, k: Float) {
        text.textSize = 26 * dp; var half = text.measureText(s) / 2 + 26 * dp; val most = w / 2f - 8 * dp; if (half > most) { text.textSize *= (most - 16 * dp) / (half - 16 * dp); half = most }
        val tall = 27 * dp * k; val x = w / 2f; path.rewind(); path.moveTo(x - half, y - tall * 0.8f); path.quadTo(x - half * 0.4f, y - tall * 1.12f, x + half * 0.2f, y - tall); path.quadTo(x + half * 0.8f, y - tall * 0.9f, x + half, y - tall * 0.95f); path.quadTo(x + half * 1.03f, y, x + half * 0.985f, y + tall * 0.9f); path.quadTo(x + half * 0.3f, y + tall * 1.1f, x - half * 0.3f, y + tall); path.quadTo(x - half * 0.8f, y + tall * 0.9f, x - half * 0.99f, y + tall); path.quadTo(x - half * 1.03f, y, x - half, y - tall * 0.8f); path.close()
        flat.color = Palette.PAPER; c.drawPath(path, flat); ink.color = Palette.BLUE; ink.strokeWidth = 3 * dp; c.drawPath(path, ink)
        if (k > 0.7f) { text.color = Palette.INK; text.style = Paint.Style.FILL; c.drawText(s, x, y + text.textSize * 0.34f, text) }
    }

    private companion object {
        val DEPTHS = floatArrayOf(-0.72f, 0f, 1.2f, 3f, 6.5f)
        val STRAY = floatArrayOf(0.5f, 0.5f, 0.1f, 1.0f, 0.2f, 0.8f)
        val WAKE = intArrayOf(0xFFE4572E.toInt(), 0xFFF2B632.toInt(), 0xFF5FC45A.toInt(), 0xFF3E9FE4.toInt(), 0xFFB05FD0.toInt())
        val SWOOPS = Array(100) { if (it < 2) "Swoop!" else "Swoop x$it" }
        val HINTS = mapOf(
            0 to "Hold to slide down, let go to fly", 1 to "Keep ahead of the rain!", 2 to "Dive on the Blots", 3 to "Three good landings in a row make a flow", 4 to "Catch a kite", 5 to "A sunbeam pushes the rain back", 6 to "Dive through the Puffs",
            8 to "Catch the Thumbprint!", 9 to "Let go to skim over water", 11 to "Fly over the Slicks", 17 to "Catch the Murky Jar!", 18 to "Hold on a toadstool to bounce higher", 26 to "Catch the Coffee Ring!",
            27 to "Let go in rising air", 29 to "Crackles flash before they strike", 35 to "Catch the Crumple!", 36 to "Fly over deep snow", 44 to "Catch Whiteout!", 45 to "Mind the gaps! Take off with speed", 53 to "Old Grey is made of rain. Go!",
        )
    }
}
