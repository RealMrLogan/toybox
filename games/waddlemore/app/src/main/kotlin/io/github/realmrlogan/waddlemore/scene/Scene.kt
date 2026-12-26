package io.github.realmrlogan.waddlemore.scene

import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import io.github.realmrlogan.gamekit.starPath
import io.github.realmrlogan.waddlemore.Fonts
import io.github.realmrlogan.waddlemore.Palette
import io.github.realmrlogan.waddlemore.fade
import io.github.realmrlogan.waddlemore.lift
import io.github.realmrlogan.waddlemore.play.Band
import io.github.realmrlogan.waddlemore.play.Bar
import io.github.realmrlogan.waddlemore.play.Boss
import io.github.realmrlogan.waddlemore.play.BossKind
import io.github.realmrlogan.waddlemore.play.Event
import io.github.realmrlogan.waddlemore.play.Gate
import io.github.realmrlogan.waddlemore.play.Mover
import io.github.realmrlogan.waddlemore.play.Test
import io.github.realmrlogan.waddlemore.play.Op
import io.github.realmrlogan.waddlemore.play.Piece
import io.github.realmrlogan.waddlemore.play.Place
import io.github.realmrlogan.waddlemore.play.ROAD
import io.github.realmrlogan.waddlemore.play.Run
import io.github.realmrlogan.waddlemore.play.Stage
import io.github.realmrlogan.waddlemore.play.TEN
import io.github.realmrlogan.waddlemore.play.TEN_GAP
import io.github.realmrlogan.waddlemore.play.TestKind
import io.github.realmrlogan.waddlemore.play.What
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin

private const val ROAD_TALL = 0.445f   // how much of the screen's height the road takes
private const val ROAD_TOP = 0.385f    // where it begins
private const val NARROW = 11f         // an upright screen shows at least this many units from side to side
private const val SIGN_W = 2.3f
private const val SIGN_H = 1.45f
private const val SLOT = 2.7f          // something stands beside the road on every stretch this long
private const val THINGS = 260

/** Draws the game: the place, the road and all that's on it, the flock, and the signs. */
class Scene(private val art: Art, val dp: Float) {
    private val pic = Paint(Paint.FILTER_BITMAP_FLAG)
    private val pale = Paint(Paint.FILTER_BITMAP_FLAG)
    private val flat = Paint(Paint.ANTI_ALIAS_FLAG)
    private val line = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND }
    private val sky = Paint(); private val land = Paint(Paint.FILTER_BITMAP_FLAG); private val under = Paint()
    private val type = Paint(Paint.ANTI_ALIAS_FLAG).apply { typeface = Fonts.display; textAlign = Paint.Align.CENTER }
    private val rim = Paint(type).apply { style = Paint.Style.STROKE; strokeJoin = Paint.Join.ROUND }
    private val at = RectF(); private val path = Path(); private val matrix = Matrix()
    val bits = Bits(art.shaving)

    private var set: PlaceArt? = null; private var shader: BitmapShader? = null
    val ready get() = set != null
    var w = 1; private set
    var h = 1; private set
    private var safeLeft = 0f; private var safeRight = 0f
    /** Bigger letters on a tablet. */
    var text = 1f; private set
    /** Pixels to a unit. */
    var unit = 1f; private set
    private var middle = 0f; private var camX = 0f; private var stand = 0.3f; private var fresh = true
    fun sx(x: Float) = stand * w + (x - camX) * unit
    fun sy(y: Float) = middle + y * unit * SQUASH

    private var time = 0f; private var shake = 0f; private var bump = 0f; private var hurt = 0f; private var eggBump = 0f
    private var best = 0; private var passed = false; private var hint: String? = null; private var hintFor = 0f

    // What stands on the road, from the far side to the near one.
    private val key = FloatArray(THINGS); private val code = IntArray(THINGS); private var things = 0

    fun use(s: PlaceArt, w: Int, h: Int, left: Float, right: Float) {
        set = s; this.w = w; this.h = h; safeLeft = left; safeRight = right; fresh = true
        text = (min(w, h) / dp / 520f).coerceIn(0.72f, 1.35f)
        unit = min(h * ROAD_TALL / (2 * ROAD * SQUASH), w / NARROW); middle = max(h * ROAD_TOP + ROAD * SQUASH * unit, h - (ROAD + FRONT) * SQUASH * unit * 1.02f).coerceAtMost(h * 0.64f)
        val (top, low) = SKIES[s.place.ordinal]; sky.shader = LinearGradient(0f, 0f, 0f, horizon, top, low, Shader.TileMode.CLAMP)
        shader = BitmapShader(s.ground, Shader.TileMode.REPEAT, Shader.TileMode.CLAMP).also { land.shader = it }
        under.color = s.ground.getPixel(5, s.ground.height - 3)
    }
    private val horizon get() = sy(-ROAD - BACK)

    fun reset(run: Run?, best: Int) { bits.clear(); shake = 0f; bump = 0f; hurt = 0f; fresh = true; this.best = best; passed = false; hintFor = 0f; hint = run?.let { r -> if (r.road.calm || r.road.endless) null else HINTS.getOrNull(r.road.index) }; for (i in shownText.indices) shownText[i] = null; countFor = -1; targetFor = -1 }

    fun duck(i: Int): Bitmap = set!!.ducks[i and 3]

    fun step(dt: Float, run: Run) {
        time += dt; shake = max(0f, shake - dt * 2.4f); bump = max(0f, bump - dt * 3.2f); hurt = max(0f, hurt - dt * 2.2f); eggBump = max(0f, eggBump - dt * 1.4f); hintFor += dt
        val tail = run.tail; var to = 0.27f + min(0.16f, tail * unit / w * 0.45f); var x = run.x
        if (run.road.calm) to = 0.72f
        if (run.homeFor >= 0f) { val rows = ceil(run.counted / TEN.toFloat()) * TEN_GAP; x += max(0f, rows - (0.55f * w / unit - 4f)); to = 0.27f }
        val k = if (fresh) 1f else min(1f, dt * 2.6f); stand += (to - stand) * k; camX = if (fresh || run.homeFor < 0f) x else camX + (x - camX) * min(1f, dt * 5); fresh = false
        bits.step(dt, if (run.homeFor >= 0f) 0f else run.speed * 0.96f)
        if (run.rush > 0f && !run.over) { spill += dt * 26; while (spill > 1f) { spill--; bits.burst(run.x - tail * 0.5f, run.y, 1, 2.4f, -1, 0.26f, along = run.speed * 0.4f) } }
        if (run.road.endless && best > 40 && !passed && run.far > best) { passed = true; bits.say(run.x + 1f, -ROAD, "New best!", Palette.RED) }
    }
    private var spill = 0f

    fun see(e: Event, run: Run) {
        val up = e.y - 1.6f
        when (e.what) {
            What.TICK -> bump = max(bump, 0.5f)
            What.LEAVE -> bits.fly(e.x, e.y, (e.x * 7).toInt() and 1)
            What.GOOD -> {
                val g = run.gates.firstOrNull { it.x == e.x } ?: return; val s = g.signs[e.n]; bump = 1f; bits.burst(e.x, e.y, 10, 5f, Bits.WOOD, along = run.speed)
                // First what the sign comes to, and then what that makes of the flock.
                if (s.isSum) bits.say(e.x + 2.6f, ROAD + 0.7f, "${s.body} = ${s.value}", Palette.of(s.op), 0.95f)
                bits.say(e.x + 2.6f, ROAD + if (s.isSum) 1.8f else 1.1f, "${g.came} ${s.op.mark} ${s.value} = ${g.results[e.n]}", Palette.INK, 1.1f, if (s.isSum) 0.35f else 0f)
            }
            What.OPEN -> { bits.burst(e.x, 0f, 40, 8f, -1, 0.36f, along = 4f); bits.say(e.x + 1.5f, -ROAD - 0.5f, "Yes, ${e.n}!", Palette.GREEN, 1.5f); shake = 0.5f; bump = 1f }
            What.SHUT -> { bits.burst(e.x - 0.8f, e.y, 14, 6f, Bits.WOOD, 0.3f, along = -4f); bits.say(e.x + 0.5f, -ROAD - 0.5f, "${run.n} is not ${e.n}", Palette.RED, 1.4f); shake = 0.7f; hurt = 1f }
            What.RUSH -> { bits.burst(e.x, e.y, 34, 8f, -1, 0.36f, along = 6f); bits.say(e.x + 1.5f, -ROAD - 1.1f, "Rush!", Palette.RED, 1.5f); shake = 0.3f }
            What.HIT, What.SNAP, What.FALL -> { bits.fly(e.x, e.y, (e.x * 7).toInt() and 1); if (e.what != What.FALL) bits.burst(e.x, e.y, 3, 3f, Bits.WOOD, 0.22f); hurt = 1f }
            What.JOIN -> bits.burst(e.x, e.y, 4, 3f, 2, 0.24f)
            What.KNOCK -> { bits.burst(e.x, e.y, 30, 8f, 3, 0.36f, along = 6f); bits.say(e.x + 1f, up, "Bonk!", Palette.GREEN); shake = 0.5f }
            What.EGG -> { bits.burst(e.x, e.y, 34, 7f, 2, 0.34f); bits.say(e.x + 1f, up, "Exactly ${run.n}!", 0xFFB36A10.toInt(), 1.4f); eggBump = 1f }
            What.NO_EGG -> { val q = run.tests.firstOrNull { it.x == e.x }; bits.say(e.x + 1f, up, "It wanted ${q?.target ?: 0}", Palette.SOFT) }
            What.BOSS_COMES -> { bits.say(run.x + 5f, -ROAD - 0.6f, "${run.boss?.kind?.title}!", Palette.RED, 1.4f); shake = 0.6f }
            What.BOSS_BUMP -> { bits.burst(e.x - 0.8f, e.y, 34, 9f, -1, 0.36f); val b = run.boss!!; bits.say(e.x - 1f, up - 1.2f, "− ${e.n}", Palette.RED, 1.5f); shake = 1f }
            What.BOSS_AWAY -> { val b = run.boss!!; if (b.charges < b.most) bits.say(e.x - 1f, up - 1f, if (b.most - b.charges == 1) "Last chance!" else "${e.n} to go!", Palette.INK, 1.2f) }
            What.BOSS_BEATEN -> { bits.burst(e.x, e.y, 80, 12f, -1, 0.44f); shake = 1.4f; bits.say(e.x - 1f, up - 1f, "Hooray!", Palette.RED, 1.6f) }
            What.TEN -> bits.burst(e.x, -ROAD, 8, 4f, -1)
            What.WON -> bits.burst(e.x, e.y, 70, 9f, -1, 0.40f)
            else -> Unit
        }
    }

    // ---- Pieces

    /** A toy with its feet at ([x], [y]) on the ground, [foot] units above the picture's lower edge, and [z] units up in the air. */
    private fun toy(c: Canvas, b: Bitmap, x: Float, y: Float, foot: Float, k: Float = 1f, z: Float = 0f, lean: Float = 0f, p: Paint = pic) {
        val s = unit / PIXELS * k; val px = sx(x); val py = sy(y) - z * unit; val bw = b.width * s / 2; if (px + bw < 0 || px - bw > w) return
        val low = py + foot * k * unit; at.set(px - bw, low - b.height * s, px + bw, low)
        if (lean == 0f) c.drawBitmap(b, null, at, p) else { c.save(); c.rotate(lean, px, py); c.drawBitmap(b, null, at, p); c.restore() }
    }
    private fun shade(c: Canvas, x: Float, y: Float, wide: Float) { val px = sx(x); val py = sy(y); val r = wide * unit / 2; at.set(px - r, py - r * 0.42f, px + r, py + r * 0.42f); c.drawBitmap(art.shadow, null, at, pic) }

    /** A number with a pale edge, which can be read on anything. */
    private fun number(c: Canvas, s: String, x: Float, y: Float, size: Float, colour: Int) { rim.textSize = size; rim.strokeWidth = size * 0.24f; rim.color = Palette.CREAM; type.textSize = size; type.color = colour; c.drawText(s, x, y + size * 0.36f, rim); c.drawText(s, x, y + size * 0.36f, type) }

    private fun behind(c: Canvas, s: PlaceArt) {
        c.drawRect(0f, 0f, w.toFloat(), horizon + 2, sky)
        // Clouds on strings.
        line.color = 0x55FFFFFF; line.strokeWidth = 1.5f * dp
        val cw = min(w * 0.17f, h * 0.30f); for (i in 0..3) { val span = w + cw * 2; var x = (i * 0.27f + 0.1f) * span - camX * unit * 0.03f; x = ((x % span) + span) % span - cw; val y = horizon * (0.18f + 0.16f * ((i * 3) % 4)) + sin(time * 0.8f + i) * 2 * dp; c.drawLine(x - cw * 0.2f, 0f, x - cw * 0.2f, y, line); c.drawLine(x + cw * 0.2f, 0f, x + cw * 0.2f, y, line); val ch = cw * art.cloud.height / art.cloud.width; at.set(x - cw / 2, y - ch * 0.35f, x + cw / 2, y + ch * 0.65f); pale.alpha = if (s.place == Place.ROCKET) 90 else 235; c.drawBitmap(art.cloud, null, at, pale) }
        for (i in 0..1) {
            val b = s.backs[i]; val tall = max(h * 0.34f, unit * 2.6f); val wide = b.width * tall / b.height; val go = camX * unit * (if (i == 0) 0.12f else 0.3f)
            var x = -(go % wide); if (x > 0) x -= wide
            while (x < w) { at.set(floor(x), horizon - tall, floor(x + wide) + 1, horizon + 2); c.drawBitmap(b, null, at, pic); x += wide }
        }
        val top = horizon; val low = sy(ROAD + FRONT); val k = LONG * unit / s.ground.width
        matrix.setScale(k, (low - top) / s.ground.height); matrix.postTranslate(sx(0f), top); shader!!.setLocalMatrix(matrix); land.shader = shader
        c.drawRect(0f, top, w.toFloat(), low, land); if (low < h) c.drawRect(0f, low - 1, w.toFloat(), h.toFloat(), under)
    }

    /** What stands beside the road is made up from where it is, so it's always the same. */
    private fun beside(c: Canvas, s: PlaceArt, near: Boolean) {
        var i = floor((camX - stand * w / unit - 2) / SLOT).toInt(); val last = ceil((camX + (1 - stand) * w / unit + 2) / SLOT).toInt()
        while (i <= last) {
            val dice = (i * 73856093) xor (if (near) 19349663 else 83492791); val a = (dice ushr 3 and 255) / 255f; val b = (dice ushr 11 and 255) / 255f
            if (dice and 7 != 0) { val y = if (near) ROAD + 1.35f + b * 0.55f else -ROAD - 0.35f - b * 0.6f; val x = (i + a * 0.7f) * SLOT; shade(c, x, y, 1.1f); toy(c, s.props[(dice ushr 19) and 3], x, y, 0.5f, if (near) 0.95f else 0.82f) }
            i++
        }
    }

    // ---- The road

    private fun mats(c: Canvas, run: Run) {
        for (i in run.gates.indices) {
            val g = run.gates[i]; val px = sx(g.x); if (px < -unit || px > w + unit) continue
            for (l in 0 until g.lanes) {
                val y0 = sy(-ROAD + g.wide * l + 0.08f); val y1 = sy(-ROAD + g.wide * (l + 1) - 0.08f); flat.color = (if (g.shown >= 0f && l < g.signs.size) Palette.of(g.signs[l].op) else Palette.BLUE).fade(if (g.went >= 0 && g.went != l) 70 else 170)
                c.drawRoundRect(px - unit * 0.3f, y0, px + unit * 0.3f, y1, unit * 0.12f, unit * 0.12f, flat)
            }
        }
        for (i in run.bars.indices) { val b = run.bars[i]; if (b.hole) hole(c, b.x0, b.x1, b.y0, b.y1) }
        for (i in run.tests.indices) { val q = run.tests[i]; if (q.kind == TestKind.BRIDGE) bridge(c, q, run.time) }
        if (run.homeX < Float.MAX_VALUE) { // the finishing line
            val px = sx(run.homeX); val s = unit * 0.375f; if (px < w + unit && px > -unit) for (k in 0 until 16) for (j in 0..1) { flat.color = if ((k + j) and 1 == 0) Palette.INK else Palette.CREAM; val y0 = sy(-ROAD + k * 0.375f); c.drawRect(px + (j - 1) * s, y0, px + j * s, sy(-ROAD + (k + 1) * 0.375f), flat) }
        }
    }

    /** A gap across the whole road. With the right number its planks slide in one after another. */
    private fun bridge(c: Canvas, q: Test, now: Float) {
        val x0 = q.x; val x1 = q.x + Run.BRIDGE; if (sx(x1) < 0 || sx(x0) > w) return
        hole(c, x0, x1, -ROAD, ROAD); val planks = 5; val wide = Run.BRIDGE / planks; val open = if (q.result == 1) (now - q.time) * 9f else 0f
        for (k in 0 until planks) {
            val a = min(1f, max(0f, open - k * 0.7f)); val from = if (a > 0f) (1 - a) * (1 - a) * (ROAD * 2 + 0.6f) else ROAD * 2 + 0.35f; if (a <= 0f && q.result == 1) continue
            // Until then they lie in a pile beside the road.
            val px0 = sx(x0 + wide * k) + unit * 0.02f; val px1 = sx(x0 + wide * (k + 1)) - unit * 0.02f; val y0: Float; val y1: Float
            if (a > 0f) { y0 = sy(-ROAD - from); y1 = sy(ROAD - from) } else { y0 = sy(-ROAD - 0.95f); y1 = sy(-ROAD - 0.25f) }
            flat.color = if (k and 1 == 0) 0xFFE3B777.toInt() else 0xFFD5A562.toInt(); c.drawRoundRect(px0, y0, px1, y1, unit * 0.05f, unit * 0.05f, flat); flat.color = 0xFF9C6A38.toInt(); c.drawRect(px0, y1 - unit * 0.06f, px1, y1, flat)
            flat.color = 0xFF7A5230.toInt(); c.drawCircle((px0 + px1) / 2, y0 + unit * 0.16f, unit * 0.045f, flat); if (a > 0f) c.drawCircle((px0 + px1) / 2, y1 - unit * 0.2f, unit * 0.045f, flat)
        }
    }

    private fun hole(c: Canvas, left: Float, right: Float, far: Float, near: Float) {
        val x0 = sx(left); val x1 = sx(right); if (x1 < 0 || x0 > w) return; val y0 = sy(far); val y1 = sy(near); val r = unit * 0.1f
        flat.color = 0xFF2B1A24.toInt(); c.drawRoundRect(x0, y0, x1, y1, r, r, flat)
        flat.color = 0xFF6B4530.toInt(); c.drawRect(x0 + r, y0 + r * 0.5f, x1 - r, y0 + unit * 0.24f, flat); flat.color = 0xFF8A5C3E.toInt(); c.drawRect(x0 + r, y0 + r * 0.5f, x1 - r, y0 + unit * 0.09f, flat)
        line.color = Palette.YELLOW; line.strokeWidth = unit * 0.07f; at.set(x0, y0, x1, y1); c.drawRoundRect(at, r, r, line)
    }

    private fun add(y: Float, what: Int) { if (things >= THINGS) return; var i = things++; while (i > 0 && key[i - 1] > y) { key[i] = key[i - 1]; code[i] = code[i - 1]; i-- }; key[i] = y; code[i] = what }

    private fun stand(c: Canvas, run: Run, s: PlaceArt) {
        things = 0
        for (i in 0 until run.out) add(run.y + run.dy[i], i)
        for (i in run.bars.indices) { val b = run.bars[i]; if (!b.hole && seen(b.x0)) { var k = 0; var y = b.y0 + 0.39f; while (y < b.y1 && k < 9) { add(y + 0.3f, CUBE or (i shl 4) or k); y += 0.70f; k++ } } }
        for (i in run.movers.indices) { val m = run.movers[i]; if (seen(m.x)) add(m.atY(run.time), MOVER or i) }
        for (i in run.bands.indices) { val b = run.bands[i]; if (seen(b.x)) for (k in 0 until min(b.left, 40)) add(snapY(b, k), SNAP or (i shl 6) or k) }
        for (i in run.loose.indices) { val l = run.loose[i]; if (!l.taken && seen(l.x)) add(l.y, LOOSE or i) }
        for (i in run.tests.indices) if (seen(run.tests[i].x)) { if (run.tests[i].kind == TestKind.NEST) add(0.4f, NEST or i) else if (run.tests[i].kind == TestKind.WALL && !(run.tests[i].result == 1 && run.time - run.tests[i].time > 0.9f)) for (k in 0 until BRICKS) add(brickY(k) + 0.35f, WALL or (i shl 4) or k) }
        run.boss?.let { add(it.y + 0.3f, BOSS) }
        if (run.homeX < Float.MAX_VALUE) add(-ROAD + 1.2f, HOUSE)
        val z = run.unitScale()
        for (i in 0 until things) { val x = code[i]; if (x < CUBE) shade(c, run.x + run.dx[x], key[i], 0.95f * z) else if (x >= SNAP && x < LOOSE) { val b = run.bands[(x and 0xFFF) shr 6]; shade(c, snapX(b, x and 63), key[i], 0.9f) } }
        for (i in 0 until things) {
            val x = code[i]; val n = x and 0xFFF
            when (x and 0xF000) {
                0 -> waddler(c, s, run, x, z)
                CUBE -> { val b = run.bars[n shr 4]; toy(c, art.cubes[(n + (n shr 4)) and 3], b.x0 + 0.45f, key[i], 0.30f) }
                MOVER -> mover(c, run.movers[n], run.time)
                SNAP -> { val b = run.bands[n shr 6]; val k = n and 63; toy(c, art.snappers[if (sin(time * 9 + k * 2.1f) > 0) 0 else 1], snapX(b, k), key[i], 0.24f, 0.86f, z = if (b.met) 0.12f * abs(sin(time * 20 + k)) else 0f) }
                LOOSE -> { val l = run.loose[n]; shade(c, l.x, l.y, 0.9f); toy(c, s.ducks[n % 3], l.x, l.y, 0.24f, 0.86f, z = 0.18f * abs(sin(time * 6 + n))) }
                NEST -> nest(c, run.tests[n])
                WALL -> brick(c, run.tests[n shr 4], n and 15, key[i], run.time)
                BOSS -> boss(c, s, run)
                HOUSE -> { val hx = run.homeX + Run.HOME_IN + max(3f, ceil(run.n / TEN.toFloat())) * TEN_GAP + 2.2f; toy(c, art.house, hx, -0.4f, 0.7f, 1.05f) }
            }
        }
    }
    private fun seen(x: Float): Boolean { val p = sx(x); return p > -3 * unit && p < w + 3 * unit }
    private fun Run.unitScale() = if (n <= 12) 0.98f else if (n <= 50) 0.98f - (n - 12) / 38f * 0.14f else max(0.64f, 0.84f * (50f / n).pow(0.22f))
    /** Snappers stand in lines of up to five across their part of the road. */
    private fun rows(b: Band) = max(1, min(b.all, if (b.y1 - b.y0 > 4) 8 else 5))
    private fun snapX(b: Band, k: Int) = b.x + (k / rows(b)) * 0.62f
    private fun snapY(b: Band, k: Int): Float { val r = rows(b); return b.y0 + (b.y1 - b.y0) * ((k % r) + 0.5f) / r }

    private fun waddler(c: Canvas, s: PlaceArt, run: Run, i: Int, z: Float) {
        val own = run.own[i]; val a = run.age[i]; val going = min(1f, run.speed / 2.5f); val beat = time * (if (run.rush > 0f) 17f else 10f) + own * 6.28f
        val pop = if (a < 0.28f) { val k = a / 0.28f; 0.3f + 1.0f * k - 0.3f * k * k * k } else 1f
        val cheer = if (run.won) abs(sin(time * 9 + own * 6)) * 0.35f else 0f; val b = if (i == 0) s.ducks[3] else s.ducks[(own * 3).toInt()]
        toy(c, b, run.x + run.dx[i], run.y + run.dy[i], 0.24f, z * pop * if (i == 0) 1.16f else 1f, z = abs(sin(beat)) * 0.07f * going + cheer, lean = if (going > 0.1f) sin(beat) * 5f else 0f)
    }

    private fun mover(c: Canvas, m: Mover, t: Float) {
        val x = m.atX(t); val y = m.atY(t)
        when (m.kind) {
            Piece.BALLS -> { shade(c, x, y, 1.4f); toy(c, art.balls[floor((y * 95f / 15f % 6) + 6).toInt() % 6], x, y, 0.16f + 0.05f) }
            Piece.TOPS -> { line.color = 0x55FFFFFF; line.strokeWidth = unit * 0.06f; at.set(sx(m.x - 1.1f), sy(m.y - 1.1f), sx(m.x + 1.1f), sy(m.y + 1.1f)); c.drawOval(at, line); shade(c, x, y, 1.3f); toy(c, art.tops[(time * 22).toInt() % 3], x, y, 0.30f, 1.08f, lean = sin(time * 5) * 6) }
            else -> {
                val k = m.lift(t); val px = sx(m.x); val py = sy(m.y); val r = m.r * unit; val warn = m.warns(t)
                flat.color = (if (warn || k < 0.3f) Palette.RED else 0xFFFFFFFF.toInt()).fade(if (warn) 90 + (60 * sin(time * 24)).toInt() else 60); at.set(px - r, py - r * SQUASH, px + r, py + r * SQUASH); c.drawOval(at, flat)
                val f = art.mallets[((1 - k) * 4 + 0.4f).toInt().coerceIn(0, 4)]; toy(c, f, m.x - 0.3f + if (warn) sin(time * 50) * 0.05f else 0f, m.y + 0.35f, 0.80f)
            }
        }
    }

    private fun brickY(k: Int) = -ROAD + 0.42f + k * (ROAD * 2 - 0.84f) / (BRICKS - 1)
    /** A wall stands until the right number comes, and then flies apart. A wrong one only makes it shake. */
    private fun brick(c: Canvas, q: Test, k: Int, y: Float, now: Float) {
        val b = art.bricks[if (k == 0 || k == BRICKS - 1) 1 else 0]
        if (q.result == 1) { val t = now - q.time; val a = t / 0.9f; val way = 3f + (k * 5 % 4) * 1.6f; pale.alpha = (255 * min(1f, (1 - a) * 2.5f)).toInt().coerceIn(0, 255); toy(c, b, q.x + 0.45f + t * way * 1.6f, y + (y - 0.3f) * a * 0.5f, 0.30f, 1f - a * 0.25f, z = t * (7f + k % 3) - 9f * t * t, lean = t * (if (k and 1 == 0) 260f else -190f), p = pale); return }
        val hit = now - q.missed; val jolt = if (hit < 0.45f) sin(hit * 55f + k) * 5f * (1 - hit / 0.45f) else 0f
        shade(c, q.x + 0.45f, y, 1.1f); toy(c, b, q.x + 0.45f, y, 0.30f, lean = jolt)
    }

    private fun nest(c: Canvas, q: Test) {
        shade(c, q.x, 0.4f, 1.6f); if (q.result == 0) { val r = unit * (1.1f + 0.1f * sin(time * 4)); at.set(sx(q.x) - r, sy(0f) - r * 1.2f, sx(q.x) + r, sy(0f) + r * 0.8f); c.drawBitmap(art.glow, null, at, pic) }
        toy(c, art.nests[if (q.result == 1) 1 else 0], q.x, 0.4f, 0.50f, 1.15f, z = if (q.result == 1) 0.3f * abs(sin(time * 8)) else 0f)
    }

    /**
     * The number that is wanted hangs over what wants it, after the signs. With the flock's own number and a sign it reads like a sum.
     * It waits at the edge of the screen until there is room.
     */
    private fun goal(c: Canvas, run: Run, q: Test) {
        val k = ROAD * SQUASH * 0.93f / SIGN_H; val high = SIGN_H * k * unit; val since = if (q.result != 0) run.time - q.time else 0f; if (since > 0.8f) return
        if (targetFor != q.target) { targetFor = q.target; targetText = "= ${q.target}" }
        var size = unit * 1.15f; type.textSize = size; var half = type.measureText(targetText) / 2 + size * 0.3f; val most = goalWide() * unit / 2; if (half > most) { size *= most / half; half = most }
        val px = min(sx(q.x + if (q.kind == TestKind.BRIDGE) Run.BRIDGE / 2 else 0.45f), w - safeRight - half - unit * 0.15f); if (px + half < 0) return
        val hit = run.time - q.missed; val swing = if (hit < 0.8f) sin(hit * 26f) * 9f * (1 - hit / 0.8f) else sin(time * 1.6f) * 1.2f
        val y = sy(-0.2f) - high * 0.1f - since * since * unit * 6f; val tall = size * 0.72f
        line.color = Palette.CREAM; line.strokeWidth = unit * 0.05f; for (s in -1..1 step 2) c.drawLine(px + s * half * 0.7f, 0f, px + s * half * 0.7f, y - tall, line)
        c.save(); c.rotate(swing, px, y - tall)
        flat.color = 0xFFB36A10.toInt(); at.set(px - half, y - tall + unit * 0.09f, px + half, y + tall + unit * 0.09f); c.drawRoundRect(at, size * 0.28f, size * 0.28f, flat)
        flat.color = if (q.kind == TestKind.NEST) 0xFFFFD85A.toInt() else 0xFFFFEDBE.toInt(); at.offset(0f, -unit * 0.09f); c.drawRoundRect(at, size * 0.28f, size * 0.28f, flat); line.color = Palette.YELLOW; line.strokeWidth = unit * 0.09f; c.drawRoundRect(at, size * 0.28f, size * 0.28f, line)
        type.textSize = size; type.color = Palette.INK; c.drawText(targetText, px, y + size * 0.36f, type); c.restore()
    }
    private fun goalWide() = if (w / unit < NARROW + 1) 2f else 2.9f
    private var targetFor = -1; private var targetText = ""

    private fun boss(c: Canvas, s: PlaceArt, run: Run) {
        val b = run.boss!!; val mood = if (b.beaten || b.hurt < 0.7f && b.charges > 0) 1 else if (b.open) 2 else 0
        shade(c, b.x, b.y + 0.3f, 3.1f)
        if (b.beaten) { val k = min(1f, b.hurt / 1.2f); toy(c, s.bosses[1], b.x + k * 3, b.y + 0.3f, 0.66f, 1f - k * 0.3f, z = sin(k * PI.toFloat()) * 2.4f, lean = k * 200); return }
        val jolt = if (b.hurt < 0.4f && b.charges > 0) sin(b.hurt * 60) * 6 * (1 - b.hurt / 0.4f) else 0f; val hop = if (mood == 0) max(abs(sin(time * 7)) * 0.08f, over(run, b.x)) else 0f
        toy(c, s.bosses[mood], b.x, b.y + 0.3f, 0.66f, z = hop, lean = jolt)
        val (px, py) = PLATES[b.kind.ordinal]; if (countFor != b.left) { countFor = b.left; countText = "${b.left}" }
        type.textSize = unit * if (countText.length > 2) 0.38f else 0.50f; type.color = Palette.INK; c.drawText(countText, sx(b.x) + px * unit, sy(b.y + 0.3f) - (py + hop) * unit + type.textSize * 0.36f, type)
    }
    /** A boss on the move jumps over walls and bridges. */
    private fun over(run: Run, x: Float): Float { for (i in run.tests.indices) { val q = run.tests[i]; val half = if (q.kind == TestKind.BRIDGE) 2.4f else 1.9f; val d = abs(x - q.x - half * 0.4f); if (q.kind != TestKind.NEST && d < half) return 2.3f * (1 - d * d / (half * half)) }; return 0f }
    private var countFor = -1; private var countText = ""

    // ---- The signs

    private val shownText = arrayOfNulls<String>(2); private var bubbleFor = -1

    private fun signs(c: Canvas, run: Run) {
        val room = (goalWide() + 0.25f) * unit; for (i in run.tests.indices) { val q = run.tests[i]; if (q.target > 0 && (q.result == 0 || q.result == 1)) goal(c, run, q) }
        var ahead = 0; for (i in run.gates.indices) if (run.gates[i].went < 0 && run.gates[i].shown >= 0f) ahead++
        for (i in run.gates.indices) {
            val g = run.gates[i]; val k = g.wide * SQUASH * 0.93f / SIGN_H; val bw = SIGN_W * k * unit; var px = sx(g.x)
            if (g.went < 0 && g.shown >= 0f) { px = min(px, w - safeRight - room - bw * (ahead - 0.44f)); ahead-- } // a sign that is being looked at never waits out of sight
            if (px - bw > w || px + bw < 0) continue
            val gone = if (g.went >= 0) run.time - g.passed else 0f; if (gone > 1.5f) continue
            for (l in g.lanes - 1 downTo 0) sign(c, run, g, l, px, k, bw, gone)
        }
    }

    private fun sign(c: Canvas, run: Run, g: Gate, l: Int, x: Float, k: Float, bw: Float, gone: Float) {
        val bh = SIGN_H * k * unit; val since = if (g.shown < 0f) -1f else run.time - g.shown; val chosen = g.went == l
        val up = if (g.went < 0) 0f else min(1f, gone * 2.4f).let { it * it } * unit * if (chosen) 1.0f else 0.4f
        val y = sy(g.middle(l)) - up - bh * 0.04f; val a = if (gone > 1.0f) (255 * (1 - (gone - 1.0f) * 2)).toInt().coerceIn(0, 255) else if (g.went >= 0 && !chosen) 150 else if (g.tried shr l and 1 == 1) 130 else 255; pale.alpha = a
        val aim = g === run.gate && g.lane(run.aim) == l; val big = if (chosen) 1f + 0.12f * min(1f, gone * 5) else if (aim) 1.03f else 1f
        line.color = Palette.CREAM.fade(a); line.strokeWidth = unit * 0.05f; val over = if (l == 0) 0f else sy(g.middle(l - 1)) + bh * 0.4f; for (s in -1..1 step 2) c.drawLine(x + s * bw * 0.348f, over, x + s * bw * 0.348f, y - bh * 0.42f, line)
        val turn = if (since < 0f) 1f else if (since < 0.14f) 1 - since / 0.14f else min(1f, (since - 0.14f) / 0.16f); val front = since >= 0.14f && l < g.signs.size
        c.save(); c.scale(big, big * max(0.04f, turn), x, y)
        if (aim) { flat.color = Palette.YELLOW; at.set(x - bw * 0.485f, y - bh * 0.385f, x + bw * 0.485f, y + bh * 0.49f); c.drawRoundRect(at, bh * 0.12f, bh * 0.12f, flat) }
        at.set(x - bw / 2, y - bh / 2, x + bw / 2, y + bh / 2); c.drawBitmap(if (front) art.signs[g.signs[l].op.ordinal] else art.signBack, null, at, pale)
        if (front) face(c, run, g, l, x, y + bh * 0.055f, bw, bh, a)
        c.restore()
    }

    private fun face(c: Canvas, run: Run, g: Gate, l: Int, x: Float, y: Float, bw: Float, bh: Float, a: Int) {
        val s = g.signs[l]; val shut = g.went < 0 && g.tried shr l and 1 == 1; val body = if (g.went >= 0 || shut) g.text(l) else s.body
        type.textSize = bh * 0.62f; type.color = Palette.WHITE; type.alpha = a; val mark = if (g.went >= 0 || shut) "=" else s.op.mark; c.drawText(mark, x - bw * 0.345f, y + bh * 0.21f, type)
        type.color = Palette.INK; type.alpha = a; val dots = run.learner.stage == Stage.COUNT && g.went < 0 && !shut && s.value <= 10 && !s.isSum
        var size = bh * if (dots) 0.46f else 0.56f; type.textSize = size; val wide = type.measureText(body); val room = bw * 0.55f; if (wide > room) { size *= room / wide; type.textSize = size }
        val mx = x + bw * 0.113f; c.drawText(body, mx, y + size * 0.36f - if (dots) bh * 0.12f else 0f, type)
        if (dots) { flat.color = Palette.of(s.op).fade(a); val r = bh * 0.042f; val rows = if (s.value > 5) 2 else 1; for (i in 0 until s.value) { val row = i / 5; val inRow = min(5, s.value - row * 5); c.drawCircle(mx + (i % 5 - (inRow - 1) / 2f) * r * 2.7f, y + bh * (if (rows == 2) 0.19f else 0.225f) + row * r * 2.5f, r, flat) } }
    }
    /** What a sign that has gone by came to. Written once. */
    private val made = arrayOfNulls<String>(3); private var madeFor: Gate? = null
    private fun Gate.text(l: Int): String { if (madeFor !== this) { madeFor = this; for (i in results.indices) made[i] = "${results[i]}" }; return made[l] ?: "" }

    // ---- What the player needs to know

    private var flockText = ""

    private fun bubble(c: Canvas, run: Run) {
        val n = if (run.homeFor >= 0f) run.counted else run.out; if (bubbleFor != n) { bubbleFor = n; flockText = "$n" }
        val size = max(unit * 0.92f, 34 * dp) * (1 + 0.18f * bump); val x: Float; val y: Float
        if (run.homeFor >= 0f) { x = sx(run.homeX + Run.HOME_IN + max(0f, ceil(n / TEN.toFloat()) - 1) * TEN_GAP); y = sy(ROAD) + size * 0.4f } else { x = sx(run.x - min(run.tail, 5f) * 0.4f); var top = 0f; for (i in 0 until run.out) top = min(top, run.dy[i]); y = sy(run.y + top) - unit * 1.05f - size * 0.35f }
        type.textSize = size; val half = type.measureText(flockText) / 2 + size * 0.34f
        flat.color = Palette.INK.fade(70); at.set(x - half, y - size * 0.56f + 3 * dp, x + half, y + size * 0.60f + 3 * dp); c.drawRoundRect(at, size * 0.4f, size * 0.4f, flat)
        flat.color = if (hurt > 0f) 0xFFF6B8AC.toInt() else Palette.CREAM; at.offset(0f, -3 * dp); c.drawRoundRect(at, size * 0.4f, size * 0.4f, flat); line.color = if (run.rush > 0f) Palette.RED else 0xFFD9A869.toInt(); line.strokeWidth = size * 0.09f; c.drawRoundRect(at, size * 0.4f, size * 0.4f, line)
        type.color = if (hurt > 0f) Palette.RED else Palette.INK; c.drawText(flockText, x, y + size * 0.38f, type)
        if (run.homeFor < 0f && run.row > 0 && run.rush <= 0f) for (i in 0..2) { starPath(path, x + (i - 1) * size * 0.42f, y - size * 0.80f, size * 0.20f); flat.color = if (i < run.row) Palette.YELLOW else 0x55FFFFFF; c.drawPath(path, flat); line.color = Palette.INK.fade(if (i < run.row) 200 else 90); line.strokeWidth = size * 0.035f; c.drawPath(path, line) }
    }

    private fun tens(c: Canvas, run: Run) {
        val rows = run.counted / TEN
        for (i in 0 until rows) number(c, TENS[min(i, TENS.lastIndex)], sx(run.homeX + Run.HOME_IN + i * TEN_GAP), sy(-ROAD) - unit * (if (i % 2 == 0) 0.75f else 1.2f), unit * 0.46f, Palette.POTS[i % 6].let { if (it == Palette.YELLOW) 0xFFB36A10.toInt() else lift(it, -0.12f) })
    }

    private fun hud(c: Canvas, run: Run) {
        val y = 26 * dp * text + 6 * dp; val x0 = safeLeft + 22 * dp
        if (run.road.endless) { if (farFor != run.far) { farFor = run.far; farText = "${run.far}" }; type.textAlign = Paint.Align.LEFT; rim.textAlign = Paint.Align.LEFT; number(c, farText, x0, y, 30 * dp * text, Palette.INK); type.textAlign = Paint.Align.CENTER; rim.textAlign = Paint.Align.CENTER }
        else { // a bead for each gate, and an egg for each nest
            val r = 7.5f * dp * text; val b = run.boss
            line.color = Palette.CREAM; line.strokeWidth = 5 * dp * text; val n = run.total; val step = min(r * 3f, w * 0.42f / max(1, n)); c.drawLine(x0, y, x0 + (n - 1) * step + step * 0.9f, y, line); line.color = Palette.INK.fade(120); line.strokeWidth = 1.5f * dp
            var k = 0; var nest = 0
            for (i in run.road.pieces.indices) { val p = run.road.pieces[i]; if (p != Piece.GATE && p != Piece.NEST) continue; val x = x0 + k * step; val egg = p == Piece.NEST
                val won = egg && run.eggs shr nest and 1 == 1; flat.color = if (won) Palette.YELLOW else if (k < run.done) (if (egg) Palette.GREY else 0xFF4FA64A.toInt()) else Palette.CREAM
                if (egg) { nest++; at.set(x - r * 1.05f, y - r * 1.5f, x + r * 1.05f, y + r * 1.2f); c.drawOval(at, flat); c.drawOval(at, line) } else { c.drawCircle(x, y, r, flat); c.drawCircle(x, y, r, line) }; k++ }
            if (b != null) for (i in 0 until b.most) { starPath(path, x0 + i * r * 3f + r * 0.4f, y + r * 3.4f, r * 1.35f); flat.color = if (i < b.charges) 0x44000000 else Palette.RED; c.drawPath(path, flat); c.drawPath(path, line) }
        }
    }
    private var farFor = -1; private var farText = ""

    /** A few words at the bottom when something is new, and a finger that taps the signs on the very first road. */
    private fun help(c: Canvas, run: Run) {
        val g = run.gate
        if (run.road.index == 0 && !run.road.endless && run.asked == 0 && g != null && run.time - g.shown > 0.8f) {
            val l = ((run.time - g.shown) / 1.1f).toInt() % 2; val k = ((run.time - g.shown) / 1.1f) % 1f; val x = min(sx(g.x), w - safeRight - unit * 1.6f) + unit * 0.95f; val y = sy(g.middle(l)) + unit * 0.45f; val press = if (k in 0.3f..0.6f) 0.85f else 1f
            if (k in 0.35f..0.75f) { line.color = Palette.WHITE.fade((255 * (0.75f - k) * 2.5f).toInt()); line.strokeWidth = unit * 0.08f; c.drawCircle(x, y - unit * 0.35f, unit * (k - 0.2f) * 1.6f, line) }
            c.save(); c.translate(x, y - unit * 0.35f); c.rotate(-14f); c.scale(unit * press, unit * press)
            flat.color = Palette.BLUE; c.drawRoundRect(-0.12f, 0.98f, 0.52f, 1.28f, 0.08f, 0.08f, flat); flat.color = 0xFFF3C79A.toInt(); c.drawPath(HAND, flat)
            line.strokeWidth = 0.06f; line.color = Palette.INK; c.drawRoundRect(-0.12f, 0.98f, 0.52f, 1.28f, 0.08f, 0.08f, line); c.drawPath(HAND, line); c.restore()
        }
        val s = hint ?: return; if (hintFor > 8f || run.homeFor >= 0f) return; val z = 21 * dp * text; type.textSize = z; val half = type.measureText(s) / 2 + z * 0.8f; val y = h - z * 1.4f; val a = (255 * min(1f, min(hintFor * 3, (8f - hintFor) * 2))).toInt()
        flat.color = Palette.INK.fade(a * 200 / 255); at.set(w / 2f - half, y - z * 0.85f, w / 2f + half, y + z * 0.75f); c.drawRoundRect(at, z * 0.6f, z * 0.6f, flat); type.color = Palette.CREAM.fade(a); c.drawText(s, w / 2f, y + z * 0.32f, type)
    }

    fun draw(c: Canvas, run: Run) {
        val s = set ?: return; c.save()
        if (shake > 0f) { c.drawColor(Palette.CREAM); c.translate(sin(time * 71) * shake * unit * 0.10f, cos(time * 57) * shake * unit * 0.08f) }
        behind(c, s); mats(c, run); beside(c, s, false)
        if (run.rush > 0f) { val r = unit * (2.4f + run.tail * 0.4f); val x = sx(run.x - run.tail / 2); val y = sy(run.y) - unit * 0.3f; at.set(x - r * 1.5f, y - r, x + r * 1.5f, y + r); pale.alpha = (200 * min(1f, run.rush)).toInt(); c.drawBitmap(art.glow, null, at, pale) }
        stand(c, run, s); beside(c, s, true)
        for (i in run.bands.indices) { val b = run.bands[i]; if (b.left > 0 && seen(b.x)) number(c, NUMBERS[min(b.left, NUMBERS.lastIndex)], sx(b.x + 0.2f), sy(b.y0) - unit * 0.12f, unit * 0.72f, Palette.GREEN) }
        bits.draw(c, this)
        if (run.homeFor >= 0f) tens(c, run)
        if (!run.road.calm) { if (!run.over || run.won) bubble(c, run); signs(c, run) }
        c.restore()
        if (!run.road.calm) { hud(c, run); help(c, run) }
        bits.drawWords(c, this)
    }

    private companion object {
        const val CUBE = 0x1000; const val MOVER = 0x2000; const val SNAP = 0x3000; const val LOOSE = 0x4000; const val NEST = 0x5000; const val BOSS = 0x6000; const val HOUSE = 0x7000; const val WALL = 0x8000; const val BRICKS = 8
        val SKIES = arrayOf(0xFF7CC7EE.toInt() to 0xFFD8F0FA.toInt(), 0xFF8FC2EA.toInt() to 0xFFF5E3CF.toInt(), 0xFF63BDE6.toInt() to 0xFFCFEFF5.toInt(), 0xFFFFC27A.toInt() to 0xFFFFE9C2.toInt(), 0xFF93B4E3.toInt() to 0xFFE4EEFA.toInt(), 0xFF221F4D.toInt() to 0xFF5A4F9E.toInt())
        /** Where the plate for the number is on each boss, in units from its feet. */
        val PLATES = Array(BossKind.entries.size) { val (z, y) = listOf(0.96f to -0.47f, 1.12f to -0.59f, 1.08f to -0.89f, 0.60f to -0.75f, 1.04f to -0.63f, 1.10f to -0.55f)[it]; y * 0.342f to z * 0.866f + y * 0.94f * 0.5f }
        val NUMBERS = Array(201) { "$it" }; val TENS = Array(21) { "${(it + 1) * 10}" }
        /** A pointing hand, its fingertip at 0, 0. */
        val HAND = Path().apply {
            addRoundRect(-0.14f, -0.02f, 0.14f, 0.8f, 0.14f, 0.14f, Path.Direction.CW)
            for (p in listOf(floatArrayOf(-0.14f, 0.5f, 0.56f, 1.06f, 0.2f), floatArrayOf(-0.36f, 0.56f, 0f, 0.8f, 0.12f))) op(Path().apply { addRoundRect(p[0], p[1], p[2], p[3], p[4], p[4], Path.Direction.CW) }, Path.Op.UNION)
        }
        val HINTS = arrayOf("Which sign makes just the number after the =?", "Slide up and down to steer", "A golden nest asks only once", "Go round the blocks", "Three right in a row make a rush", "Snappers take one duck each. Which side has fewer?", "Tap a sign to hurry to it", "Right the first time makes the biggest bump", "Watch out for the rolling ball")
    }
}
