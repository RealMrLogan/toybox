package io.github.realmrlogan.wigglewatt.scene

import io.github.realmrlogan.wigglewatt.play.*
import io.github.realmrlogan.wigglewatt.scene.Batch.Companion.mix
import io.github.realmrlogan.wigglewatt.scene.Batch.Companion.tint
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

const val COMMON = 0
const val LOCAL = 1
private const val WHITE = 0xFFFFFF
private const val YELLOW = 0xFFE04A
private const val RED = 0xFF3B4E
private const val TILE = 2f          // units of body to one repeat of what's painted on it
private const val WALL_PARTS = 120

/** What a district's own light is like: the wall round it, and how much can be seen without any tubes. */
class Mood(val wall: Int, val dusk: Int)
val MOODS = arrayOf(Mood(0xFF2E88, 0x2C2446), Mood(0x19E3FF, 0x2E2458), Mood(0x3AF5B5, 0x1C3452), Mood(0xFFE04A, 0x40263E), Mood(0xFF8A1F, 0x2E2A44), Mood(0xB45CFF, 0x23284A))

/** Turns an [Arena] into two batches: the [glow] that falls on the ground, small and soft, and the [glass] itself, sharp and on top. */
class Painter(private val common: Sheet, private var local: Sheet) {
    val glow = Batch(); val glass = Batch(); val bits = Bits()
    private var time = 0f

    private val tube = common["tube"]; private val beam = common["beam"]; private val blob = common["blob"]; private val plain = common["white"]
    private val over = arrayOf(null, common["stripe"], common["twist"], common["beads"], null, common["dash"])
    private val heads = Array(Skin.entries.size) { common[Skin.entries[it].head] }
    private val pupil = common["pupil"]; private val spark = common["spark"]; private val big = common["big"]; private val bit = common["bit"]; private val ring = common["ring"]; private val cap = common["cap"]
    private val chevron = common["chevron"]; private val crown = common["crown"]; private val moth = arrayOf(common["moth-0"], common["moth-1"]); private val bumper = common["bumper"]; private val hub = common["hub"]; private val bolt = common["bolt"]
    private val wagon = common["wagon"]; private val train = common["train"]; private val lamp = common["lamp"]
    private val bulbs = Array(BulbKind.entries.size) { common[BulbKind.entries[it].name.lowercase()] }
    private val off = arrayOfNulls<Sprite>(4); private val on = arrayOfNulls<Sprite>(4); private var boss = local["boss"]; private var bossToo: Sprite? = null; private var dizzy = local["boss-dizzy"]

    init { enter(local) }
    /** Goes to another district. */
    fun enter(s: Sheet) { local = s; for (i in 0..3) { off[i] = s["sign-$i-off"]; on[i] = s["sign-$i-on"] }; boss = s["boss"]; bossToo = s.find("boss-too"); dizzy = s["boss-dizzy"] }

    private fun Batch.sprite(s: Sprite, x: Float, y: Float, half: Float, turn: Float = 0f, colour: Int = WHITE_FULL) = put(s, x, y, cos(turn) * half * s.reach, sin(turn) * half * s.reach, colour)
    private fun light(x: Float, y: Float, r: Float, rgb: Int, k: Float) = glow.put(blob, x, y, r, 0f, tint(rgb, k, add = true))

    fun step(dt: Float) { time += dt; bits.step(dt) }

    fun draw(a: Arena, c: Camera) {
        glow.clear(); glass.clear(); glow.use(COMMON); glass.use(COMMON)
        wall(a, c); belts(a, c); tracks(a, c)
        glass.use(LOCAL); signs(a, c)
        glass.use(COMMON); rounds(a, c); flash(a)
        for (b in a.bumpers) if (c.sees(b.x, b.y, 4f)) { glass.sprite(bumper, b.x, b.y, Bumper.R * (1f + 0.12f * b.hit), time * 0.4f); light(b.x, b.y, 4.6f, 0xFF2E88, 0.40f + 0.6f * b.hit) }
        sparks(a, c); lures(a, c)
        for (w in a.wigglers) if (w.id != 0 && w.alive) body(a, w, c)
        if (a.player.alive) body(a, a.player, c)
        for (s in a.spinners) if (c.sees(s.x, s.y, s.arm + 2)) { arms(s.x, s.y, s.angle, s.arms, s.arm, 1f); glass.sprite(hub, s.x, s.y, 0.75f, -s.angle) }
        trains(a, c)
        a.boss?.let { b -> tail(b); glass.use(LOCAL); boss(b); glass.use(COMMON); shots(a, c); arrows(b) }
        crowns(a, c); splinters(c)
        glass.finish(); glow.finish()
    }

    // ---- The ground

    private fun wall(a: Arena, c: Camera) {
        val r = a.level.size; val rgb = MOODS[a.level.district.ordinal].wall; val col = tint(rgb); val g = tint(rgb, 0.55f, add = true)
        if (hypot(c.x, c.y) + hypot(c.halfW, c.halfH) < r - 3f) return
        for (i in 0 until WALL_PARTS) {
            val t0 = i * 2 * PI.toFloat() / WALL_PARTS; val t1 = (i + 1) * 2 * PI.toFloat() / WALL_PARTS; val c0 = cos(t0); val s0 = sin(t0); val c1 = cos(t1); val s1 = sin(t1)
            if (!c.sees(c0 * r, s0 * r, 5f)) continue
            glass.piece(tube, c0 * (r + .3f), s0 * (r + .3f), c0 * .42f, s0 * .42f, col, c1 * (r + .3f), s1 * (r + .3f), c1 * .42f, s1 * .42f, col)
            glow.piece(beam, c0 * r, s0 * r, c0 * 4f, s0 * 4f, g, c1 * r, s1 * r, c1 * 4f, s1 * 4f, g)
            if (i % 5 == 0) glass.put(cap, c0 * (r + .3f), s0 * (r + .3f), -s0 * .8f, c0 * .8f, WHITE_FULL)
        }
    }

    private fun belts(a: Arena, c: Camera) {
        for (b in a.belts) {
            if (!c.sees(b.x, b.y, b.long)) continue
            glass.put(plain, b.x, b.y, b.dx * b.long / 2, b.dy * b.long / 2, tint(0x0A1430, 0.55f), b.wide / b.long)
            for (k in -1..1 step 2) glass.line(tube, b.x - b.dx * b.long / 2 - b.dy * b.wide / 2 * k, b.y - b.dy * b.long / 2 + b.dx * b.wide / 2 * k, b.x + b.dx * b.long / 2 - b.dy * b.wide / 2 * k, b.y + b.dy * b.long / 2 + b.dx * b.wide / 2 * k, 0.17f, tint(0x3F7BFF, 0.9f))
            val gap = 1.8f; val shift = time * Belt.SPEED % gap; var u = -b.long / 2 + shift
            while (u < b.long / 2) { val fade = min(1f, (b.long / 2 - abs(u)) * 0.8f); glass.put(chevron, b.x + b.dx * u, b.y + b.dy * u, b.dx * 1.1f, b.dy * 1.1f, tint(0x19E3FF, 0.8f * fade)); u += gap }
            glow.line(beam, b.x - b.dx * b.long / 2, b.y - b.dy * b.long / 2, b.x + b.dx * b.long / 2, b.y + b.dy * b.long / 2, 3.4f, tint(0x19E3FF, 0.30f, add = true))
        }
    }

    private fun tracks(a: Arena, c: Camera) {
        for (t in a.tracks) {
            val half = a.level.size; val reach = kotlin.math.sqrt(half * half - t.at * t.at); val dark = tint(0x242240); val rail = tint(0x5A5790)
            var u = -reach + 0.8f
            while (u < reach) { if (if (t.upright) c.sees(t.at, u, 2f) else c.sees(u, t.at, 2f)) { if (t.upright) glass.line(plain, t.at - 1.1f, u, t.at + 1.1f, u, 0.16f, dark) else glass.line(plain, u, t.at - 1.1f, u, t.at + 1.1f, 0.16f, dark) }; u += 1.3f }
            for (k in -1..1 step 2) { val v = t.at + 0.75f * k; if (t.upright) glass.line(tube, v, -reach, v, reach, 0.14f, rail) else glass.line(tube, -reach, v, reach, v, 0.14f, rail) }
            if (t.warning) { // lamps along the line, that blink before a train and stay on while it passes
                val lit = t.running || time * 4 % 1f < 0.55f; u = -reach + 2f
                while (u < reach) { for (k in -1..1 step 2) { val x = if (t.upright) t.at + 1.6f * k else u; val y = if (t.upright) u else t.at + 1.6f * k; if (c.sees(x, y, 2f)) { glass.sprite(lamp, x, y, 0.42f, 0f, if (lit) WHITE_FULL else tint(0x55304A)); if (lit) light(x, y, 2.6f, RED, 0.55f) } }; u += 3.2f }
            }
        }
    }

    private fun signs(a: Arena, c: Camera) {
        for (s in a.signs) {
            if (!c.sees(s.x, s.y, s.r * 2)) continue
            val k = if (!s.lit) 0f else if (s.since < 0.8f && (s.since * 17).toInt() % 3 == 0) 0.25f else 1f // it stutters as it comes on
            if (k < 1f) glass.sprite(off[s.kind]!!, s.x, s.y, s.r)
            if (k > 0f) { glass.sprite(on[s.kind]!!, s.x, s.y, s.r, 0f, tint(WHITE, k)); light(s.x, s.y, s.r * 2.6f, SIGN_LIGHT[(a.level.district.ordinal + s.kind) % SIGN_LIGHT.size], 0.6f * k) }
        }
    }

    /** Dots round whatever wants a ring. They're bright when the player is long enough for it. */
    private fun rounds(a: Arena, c: Camera) {
        for (s in a.signs) if (!s.lit && c.sees(s.x, s.y, s.r * 2)) dots(s.x, s.y, s.r + 0.7f, if (a.player.long > s.needs * 1.08f) YELLOW else 0x6D6A98)
        a.boss?.let { if (!it.out && !it.guarded) dots(it.x, it.y, it.r + 0.8f + if (it.arms > 0 && it.puff > 0.15f) it.armLong - it.kind.r else 0f, if (a.player.long > 6.6f * (it.r + 0.8f)) YELLOW else 0x6D6A98) }
        for (m in a.moths) if (!m.caught && c.sees(m.x, m.y, 3f)) dots(m.x, m.y, 1.5f, YELLOW)
    }
    private fun dots(x: Float, y: Float, r: Float, rgb: Int) { val n = (r * 5).toInt(); val col = tint(rgb, 0.9f); for (i in 0 until n) { val t = i * 2 * PI.toFloat() / n + time * 0.5f; glass.put(spark, x + cos(t) * r, y + sin(t) * r, 0.3f, 0f, col) } }

    /** The inside of a ring lights up as it closes. */
    private fun flash(a: Arena) {
        val t = a.ringSince; if (t > 0.7f || a.ringCount < 4) return
        val k = 1f - t / 0.7f; val n = a.ringCount; val rgb = a.wigglers[a.ringOwner].skin.main; var mx = 0f; var my = 0f
        for (i in 0 until n) { mx += a.ringX[i]; my += a.ringY[i] }
        mx /= n; my /= n
        val own = if (a.ringOwner == 0) 1f else 0.35f; val inside = tint(rgb, 0.75f * k * own, add = true); val on = tint(rgb, 0.16f * k * own, add = true); val step = 1 + n / 60; var p = n - 1
        for (i in 0 until n step step) { glow.patch(plain, mx, my, inside, a.ringX[p], a.ringY[p], a.ringX[i], a.ringY[i], inside); glass.patch(plain, mx, my, on, a.ringX[p], a.ringY[p], a.ringX[i], a.ringY[i], on); p = i }
    }

    // ---- What's on it

    private fun sparks(a: Arena, c: Camera) {
        for (i in 0 until SPARKS) {
            val worth = a.sWorth[i]; if (worth <= 0f) continue
            val x = a.sx[i]; val y = a.sy[i]; if (!c.sees(x, y, 1f)) continue
            val pop = min(1f, a.sAge[i] * 4f); val beat = 1f + 0.14f * sin(time * 5 + i)
            if (worth > 0.4f) { val r = (0.42f + min(0.34f, worth * 0.22f)) * pop * beat; val t = time * 1.3f + i; glass.put(big, x, y, cos(t) * r, sin(t) * r, tint(a.sColour[i])); light(x, y, 1.9f, a.sColour[i], 0.40f) }
            else { glass.put(spark, x, y, 0.40f * pop * beat, 0f, tint(a.sColour[i])); light(x, y, 1.2f, a.sColour[i], 0.32f) }
        }
    }

    private fun lures(a: Arena, c: Camera) {
        for (b in a.bulbs) if (b.there && c.sees(b.x, b.y, 3f)) { val rgb = BULB_LIGHT[b.kind.ordinal]; glass.sprite(ring, b.x, b.y, 1.05f + 0.06f * sin(time * 4), 0f, tint(rgb, 0.8f)); glass.sprite(bulbs[b.kind.ordinal], b.x, b.y, 0.72f, 0.12f * sin(time * 3)); light(b.x, b.y, 3.6f, rgb, 0.6f) }
        for (m in a.moths) if (!m.caught && c.sees(m.x, m.y, 2f)) { glass.sprite(moth[if (sin(m.flap) > 0) 0 else 1], m.x, m.y, 0.85f, m.heading + (PI / 2).toFloat()); light(m.x, m.y, 2.6f, 0xB6FF2E, 0.5f) }
    }

    private fun body(a: Arena, w: Wiggler, c: Camera) {
        val n = w.points; if (n < 1) return
        val mine = w.id == 0; val s = w.skin; val part = w.since / SPACING
        val dim = if (mine) 1f else 1f - 0.86f * a.darkness
        val main = mix(0x0B0A1E, s.main, dim); val second = mix(0x0B0A1E, s.second, dim); val fade = s.tube == Tube.FADE
        val half = w.r * 1.32f * (1f + 0.05f * w.gulp); val painted = over[s.tube.ordinal]; val shine = (0.30f + 0.25f * w.rush) * dim
        // From the tail to the head, so that the head is on top where it crosses itself.
        var lx = 0f; var ly = 0f; var lnx = 0f; var lny = 0f; var had = false; var lc = 0; var gx = 0f; var gy = 0f; var gHad = false
        for (i in n - 1 downTo -1) {
            var x: Float; var y: Float
            if (i < 0) { x = w.x; y = w.y } else {
                val q = w.slot(i); x = w.nx[q]; y = w.ny[q]
                if (i == n - 1 && n > 1) { val o = w.slot(i - 1); x += (w.nx[o] - x) * part; y += (w.ny[o] - y) * part } // the tail slides along, it doesn't jump
            }
            // Which way it goes here: from the point behind to the one ahead.
            val f = if (i <= 0) -1 else w.slot(i - 1); val fx = if (f < 0) w.x else w.nx[f]; val fy = if (f < 0) w.y else w.ny[f]; val b = if (i >= n - 1) -1 else w.slot(i + 1)
            var dx = fx - if (b < 0) x else w.nx[b]; var dy = fy - if (b < 0) y else w.ny[b]
            if (i < 0) { dx = cos(w.heading); dy = sin(w.heading) }
            val d = hypot(dx, dy); if (d < 0.0001f) continue
            dx /= d; dy /= d
            val sway = 0.10f * w.r * sin(i * 0.55f + time * 7f) * min(1f, max(0, i) * 0.12f); x -= dy * sway; y += dx * sway
            val thin = min(1f, 0.45f + (n - 1 - i) * 0.09f); val nx = -dy * half * thin; val ny = dx * half * thin
            val along = (i + 1) * SPACING - part * SPACING
            val rgb = if (fade) mix(main, second, 0.5f - 0.5f * cos(along * 0.42f - time * 1.5f)) else main; val col = tint(rgb)
            if (had && (c.sees(x, y, 1.5f) || c.sees(lx, ly, 1.5f))) {
                glass.piece(tube, lx, ly, lnx, lny, lc, x, y, nx, ny, col)
                if (painted != null) { var u = (i + 1) * SPACING % TILE / TILE; if (u < 0) u += 1f; val v = u + SPACING / TILE; val o = tint(second); if (v <= 1.001f) glass.piece(painted, lx, ly, lnx, lny, o, x, y, nx, ny, o, min(1f, v), u) }
            } else if (!had && c.sees(x, y, 1.5f) && n > 3) glass.put(cap, x, y, -dx * half * 1.2f, -dy * half * 1.2f, tint(WHITE, dim))
            lx = x; ly = y; lnx = nx; lny = ny; lc = col; had = true
            if (i % 4 == 0 || i == -1) { if (gHad && (c.sees(x, y, 4f) || c.sees(gx, gy, 4f))) glow.line(beam, gx, gy, x, y, 2.5f + w.r, tint(rgb, shine, add = true)); gx = x; gy = y; gHad = true }
        }
        if (!c.sees(w.x, w.y, 4f)) return
        val seen = max(dim, 0.45f); val hx = cos(w.heading); val hy = sin(w.heading); val r = w.r * 1.42f * (1f + 0.10f * w.gulp)
        glass.sprite(heads[s.ordinal], w.x, w.y, r, w.heading, tint(WHITE, seen))
        // The eyes look where it wants to go.
        val lookX = hx * 0.10f + cos(w.want) * 0.10f; val lookY = hy * 0.10f + sin(w.want) * 0.10f
        for (k in -1..1 step 2) glass.put(pupil, w.x + (hx * 0.30f - hy * 0.44f * k + lookX) * r, w.y + (hy * 0.30f + hx * 0.44f * k + lookY) * r, 0.22f * r, 0f, WHITE_FULL)
        light(w.x, w.y, 4.2f, s.main, (0.5f + 0.4f * w.rush) * dim)
        if (w.insulated > 0f && w.insulated < 50f && (w.insulated > 1.2f || time * 8 % 1f < 0.6f)) glass.sprite(ring, w.x, w.y, w.r * 2.4f, 0f, tint(0x19E3FF, 0.75f))
        if (w.magnet > 0f) { val t = time * 1.4f % 1f; glass.sprite(ring, w.x, w.y, 6f * (1f - t) + 0.8f, 0f, tint(RED, 0.5f * t)) }
        if (w.surge > 0f) glass.sprite(ring, w.x, w.y, w.r * 2f + 0.12f * sin(time * 25), 0f, tint(YELLOW, 0.8f))
    }

    // ---- What hurts

    private fun arms(x: Float, y: Float, angle: Float, n: Int, long: Float, k: Float) {
        for (i in 0 until n) {
            val t = angle + i * 2 * PI.toFloat() / n; val ex = x + cos(t) * long; val ey = y + sin(t) * long
            glass.line(tube, x, y, ex, ey, 0.42f, tint(RED, k)); glass.line(tube, x + (ex - x) * 0.55f, y + (ey - y) * 0.55f, ex, ey, 0.42f, tint(WHITE, k)); glass.put(cap, ex, ey, cos(t) * 0.55f, sin(t) * 0.55f, tint(WHITE, k)); glow.line(beam, x, y, ex, ey, 2.4f, tint(RED, 0.6f * k, add = true))
        }
    }

    private fun trains(a: Arena, c: Camera) {
        for (t in a.tracks) {
            if (!t.running) continue
            val mid = (t.front - Track.LONG / 2) * t.way; val x = if (t.upright) t.at else mid; val y = if (t.upright) mid else t.at
            val dx = if (t.upright) 0f else t.way.toFloat(); val dy = if (t.upright) t.way.toFloat() else 0f; val half = Track.LONG / 2 * 9f / 8.5f
            if (!c.sees(x, y, Track.LONG)) continue
            glass.put(train, x, y, dx * half, dy * half, WHITE_FULL)
            glow.line(beam, x - dx * half, y - dy * half, x + dx * half, y + dy * half, 5f, tint(0x19E3FF, 0.7f, add = true)); light(x + dx * (half + 3f), y + dy * (half + 3f), 6f, YELLOW, 0.9f)
        }
    }

    private fun tail(b: Boss) {
        for (i in b.wagons - 1 downTo 0) { val x = b.wagonX(i); val y = b.wagonY(i); val px = if (i == 0) b.x else b.wagonX(i - 1); val py = if (i == 0) b.y else b.wagonY(i - 1); glass.sprite(wagon, x, y, 1.12f, kotlin.math.atan2(py - y, px - x)); light(x, y, 3f, 0xFF8A1F, 0.45f) }
        if (b.arms > 0 && b.puff > 0.05f && !b.out) arms(b.x, b.y, b.spin, b.arms, b.armLong, min(1f, 0.3f + b.puff))
        if (b.kind == BossKind.SLURP && b.puff > 0.1f) for (i in 0..2) { val t = (time * 0.9f + i / 3f) % 1f; glass.sprite(ring, b.x, b.y, 12f * (1f - t) + 1f, 0f, tint(0xFF2E88, b.puff * 0.55f * t)) }
    }

    private fun boss(b: Boss) {
        for (i in 0..1) if (b.copyThere[i]) glass.sprite(bossToo!!, b.copyX[i], b.copyY[i], b.r)
        if (b.out && b.since > 1.2f) return
        val hurt = b.dizzy > 0f || b.out; val shut = b.kind == BossKind.FIZZ && b.puff > 0.35f
        val s = if (hurt) dizzy else if (shut) bossToo!! else boss
        val shiver = if (b.kind == BossKind.TILT && b.speed < 0.5f) 0.10f * b.puff * sin(time * 60) else 0f; val turn = if (b.out) b.since * 9f else if (hurt) 0.25f * sin(time * 9) else 0.07f * sin(time * 3)
        val k = if (b.out) 1f - b.since / 1.2f else if (b.safe > 0f && !hurt && time * 7 % 1f < 0.4f) 0.45f else 1f
        val size = b.r * (if (shut) 0.80f else 1f) * (1f + 0.03f * sin(time * 5)) * if (b.out) 1f + b.since * 0.5f else 1f
        glass.sprite(s, b.x + shiver, b.y, size, turn, tint(WHITE, k)); light(b.x, b.y, b.r * 3.4f, BOSS_LIGHT[b.kind.ordinal], 0.85f * k)
    }

    private fun shots(a: Arena, c: Camera) { for (i in 0 until BOLTS) if (a.bLeft[i] > 0f && c.sees(a.bx[i], a.by[i], 1f)) { glass.sprite(bolt, a.bx[i], a.by[i], 0.62f, time * 5); light(a.bx[i], a.by[i], 2f, RED, 0.6f) } }

    /** Where a rush will go, a moment before. */
    private fun arrows(b: Boss) {
        if (b.out || b.dizzy > 0f || b.speed > 0.5f || b.puff < 0.55f || b.kind != BossKind.TILT && !(b.kind == BossKind.DIM && b.phase == 1)) return
        for (i in 1..4) { val d = b.r + i * 1.5f; glass.put(chevron, b.x + cos(b.heading) * d, b.y + sin(b.heading) * d, cos(b.heading) * 1.1f, sin(b.heading) * 1.1f, tint(RED, if (((time * 9).toInt() + 4 - i) % 4 == 0) 1f else 0.45f)) }
    }

    private fun crowns(a: Arena, c: Camera) {
        val i = a.leader; if (i < 0 || a.boss != null || a.show) return
        val w = a.wigglers[i]; if (w.alive && c.sees(w.x, w.y, 3f)) glass.sprite(crown, w.x, w.y - w.r * 2.9f - 0.1f * sin(time * 3), 0.75f)
    }

    private fun splinters(c: Camera) {
        val b = bits
        for (i in 0 until Bits.MOST) if (b.left[i] > 0f && c.sees(b.x[i], b.y[i], 1f)) { val k = b.left[i] / b.life[i]; val v = hypot(b.dx[i], b.dy[i]) + 0.01f; val r = b.size[i] * (0.4f + 0.6f * k); glass.put(bit, b.x[i], b.y[i], b.dx[i] / v * r, b.dy[i] / v * r, tint(b.colour[i], min(1f, k * 1.6f))) }
        for (i in 0 until Bits.WAVES) if (b.waveLeft[i] > 0f) { val k = b.waveLeft[i]; glass.sprite(ring, b.waveX[i], b.waveY[i], b.waveSize[i] * (1f - k * k) + 0.3f, 0f, tint(b.waveColour[i], k * 0.9f)); light(b.waveX[i], b.waveY[i], b.waveSize[i], b.waveColour[i], k * 0.8f) }
    }

    private companion object {
        const val WHITE_FULL = -1
        val SIGN_LIGHT = intArrayOf(0xFF2E88, 0x19E3FF, 0x3AF5B5, 0xFF8A1F, 0xFFE04A, 0xB45CFF)
        val BULB_LIGHT = intArrayOf(0xFF3B4E, 0x19E3FF, 0xFFE04A)
        val BOSS_LIGHT = intArrayOf(0xFF3B4E, 0x3F7BFF, 0x19E3FF, 0xFF2E88, 0xFF8A1F, 0x8C86C8)
    }
}
