package io.github.realmrlogan.sparklode.scene

import android.graphics.Bitmap
import android.graphics.BlendMode
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import io.github.realmrlogan.sparklode.Palette
import io.github.realmrlogan.sparklode.play.CELLS
import io.github.realmrlogan.sparklode.play.EMBER
import io.github.realmrlogan.sparklode.play.Event
import io.github.realmrlogan.sparklode.play.GEODE
import io.github.realmrlogan.sparklode.play.NOTHING
import io.github.realmrlogan.sparklode.play.PRISM
import io.github.realmrlogan.sparklode.play.Place
import io.github.realmrlogan.sparklode.play.Power
import io.github.realmrlogan.sparklode.play.ROCK
import io.github.realmrlogan.sparklode.play.Run
import io.github.realmrlogan.sparklode.play.BACK_S
import io.github.realmrlogan.sparklode.play.SIDE
import io.github.realmrlogan.sparklode.play.SWAP_S
import io.github.realmrlogan.sparklode.play.What
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

private const val GHOSTS = 72
private const val MOTES = 26
private const val POP_S = 0.2f
private const val THUMP_S = 0.85f
private const val SPIN = 15f // turns of the picture in a second, for the stone that's picked
private const val HINT_S = 1.6f

/** Draws a run, and the first screen. It keeps only what is for show: what counts is in [Run]. */
class Scene(private val art: Art, private val dp: Float) {
    var backdrop: Backdrop? = null; private set
    val layout get() = backdrop?.layout
    private var treasure: Bitmap? = null
    private val sparks = Sparks(art.wall)
    private val hud = Hud(art)
    private val random = Random(3)
    private var time = 0f

    /** The stone that's picked, the cell under the finger when the mole is aimed, and a move to point out. */
    var picked = -1
    var aiming = false
    var aim = -1
    private var hintFrom = -1; private var hintTo = -1; private var hintAt = 0f; private var hand = false

    // Stones that are on their way out
    private val gx = FloatArray(GHOSTS); private val gy = FloatArray(GHOSTS); private val ga = FloatArray(GHOSTS) { 1f }; private val gk = IntArray(GHOSTS); private val gtx = FloatArray(GHOSTS); private val gty = FloatArray(GHOSTS); private var nextGhost = 0
    private var madeX = 0f; private var madeY = 0f; private var madeKind = NOTHING; private var madeAt = 9f
    private var prismX = 0f; private var prismY = 0f; private var prismAt = 9f; private var prismKind = NOTHING
    private var lastMatch = NOTHING
    private var shake = 0f
    private var twinkle = 0.4f
    private var thumpAt = -1; private var thumped = 9f
    private var foundAt = 9f
    private var mood = Mood.IDLE; private var moodFor = 0f; private var blink = 2f
    private var hop = 9f
    private val mx = FloatArray(MOTES); private val my = FloatArray(MOTES); private val mz = FloatArray(MOTES); private val mp = FloatArray(MOTES)

    private val pic = Paint(Paint.FILTER_BITMAP_FLAG)
    private val glow = Paint(Paint.FILTER_BITMAP_FLAG).apply { blendMode = BlendMode.PLUS }
    private val at = RectF()

    init { for (i in 0 until MOTES) { mx[i] = random.nextFloat(); my[i] = random.nextFloat(); mz[i] = 0.3f + random.nextFloat(); mp[i] = random.nextFloat() * 6.28f } }

    fun use(b: Backdrop, found: Bitmap?) { val old = backdrop; backdrop = b; treasure = found; if (old !== b) old?.picture?.recycle() }

    fun reset(run: Run?) {
        sparks.clear(); ga.fill(1f); picked = -1; aiming = false; aim = -1; noHint(); thumped = 9f; thumpAt = -1; foundAt = 9f; prismAt = 9f; madeAt = 9f; shake = 0f; hop = 9f; moodFor = 0f
        hud.reset(run)
    }

    fun hint(from: Int, to: Int, hand: Boolean) { hintFrom = from; hintTo = to; hintAt = 0f; this.hand = hand }
    fun noHint() { hintFrom = -1 }
    val hinting get() = hintFrom >= 0

    // ---- What happens

    private fun x(cell: Int) = cell % SIDE + 0.5f
    private fun y(cell: Int) = cell / SIDE + 0.5f
    private fun feel(m: Mood, long: Float) { mood = m; moodFor = long }

    fun see(e: Event, run: Run) {
        val x = x(e.cell); val y = y(e.cell); val c = Palette.of(e.kind)
        when (e.what) {
            What.POP -> {
                val i = nextGhost; nextGhost = (nextGhost + 1) % GHOSTS; gx[i] = x; gy[i] = y; gk[i] = e.kind; ga[i] = 0f
                val joins = madeAt < 0.12f && madeKind == e.kind; gtx[i] = if (joins) madeX else x; gty[i] = if (joins) madeY else y
                sparks.burst(x, y, c, if (joins) 2 else 4, 5.5f)
                if (prismAt < 1.6f && prismKind >= 0) sparks.bolt(prismX, prismY, x, y)
            }
            What.MATCH -> { lastMatch = e.kind; sparks.points(x, y, e.n * 10 * max(1, run.combo), c); if (run.combo >= 3) feel(Mood.CHEER, 1.1f) }
            What.MADE -> { madeX = x; madeY = y; madeKind = if (e.kind == PRISM) lastMatch else e.kind; madeAt = 0f; sparks.flash(x, y, Bit.RING, 0xFFFFFFFF.toInt(), 0.4f, 0.4f, 1.6f, 1.6f, 0.4f); sparks.flash(x, y, Bit.HALO, c, 2.4f, 2.4f, 0.4f, 0.4f, 0.5f); if (!run.won) feel(Mood.WOW, 0.8f) }
            What.FIRE -> when {
                e.kind == PRISM -> { prismX = x; prismY = y; prismAt = 0f; prismKind = if (e.n == 2) -1 else 0; val k = e.n * 1f; sparks.flash(x, y, Bit.FLARE, 0xFFFFFFFF.toInt(), 2f, 2f, 4f * k, 4f * k, 0.6f); if (e.n == 2) { sparks.flash(x, y, Bit.RING, 0xFFFFE9A0.toInt(), 1f, 1f, 15f, 15f, 0.8f); shake = 0.5f } }
                e.power == Power.BURST -> { val big = if (e.n == 2) 7.5f else 5f; sparks.flash(x, y, Bit.RING, c, 0.6f, 0.6f, big, big, 0.42f); sparks.flash(x, y, Bit.HALO, c, 3f, 3f, big * 0.6f, big * 0.6f, 0.45f); sparks.burst(x, y, c, 8, 11f, Bit.HALO, 0.3f, 0f, 0.4f); shake = max(shake, if (e.n == 2) 0.5f else 0.3f) }
                else -> { val down = e.power == Power.COLUMN; val far = 2f * max(if (down) y else x, SIDE - if (down) y else x); val thick = if (e.n == 2) 2.2f else 1.1f; sparks.flash(x, y, Bit.RAY, c, 1f, thick, far, -thick * 0.7f, 0.45f, down); sparks.flash(x, y, Bit.RAY, 0xFFFFFFFF.toInt(), 1f, thick * 0.4f, far, -thick * 0.3f, 0.35f, down); shake = max(shake, 0.16f) }
            }
            What.CRACK -> { sparks.burst(x, y, 0xFFC8F2FF.toInt(), 6, 5f, Bit.SHARD, 0.17f); sparks.flash(x, y, Bit.GLEAM, 0xFFD8F6FF.toInt(), 1.4f, 1.4f, 0.6f, 0.6f, 0.35f) }
            What.DIG -> sparks.burst(x, y, 0xFFB07A48.toInt(), 5, 3.6f, Bit.DUST, 0.2f, 16f, 0.5f)
            What.CHIP -> sparks.burst(x, y, 0xFFB9A8A8.toInt(), 5, 4.4f, Bit.SHARD, 0.17f)
            What.BREAK -> { sparks.burst(x, y, 0xFFB09890.toInt(), 6, 5f, Bit.DUST, 0.34f, 9f, 0.6f); sparks.burst(x, y, 0xFFCDB8B0.toInt(), 5, 6f, Bit.SHARD, 0.22f); shake = max(shake, 0.1f) }
            What.DOUSE -> { sparks.burst(x, y, 0xFFE6EEF8.toInt(), 7, 2.6f, Bit.DUST, 0.34f, -5f, 0.8f); hop = 0f }
            What.SPREAD -> { sparks.burst(x, y, 0xFFFF7A1E.toInt(), 8, 3f, Bit.HALO, 0.3f, -7f, 0.7f); feel(Mood.WOW, 0.9f) }
            What.GEODE -> { sparks.burst(x, y, 0xFFC58AFF.toInt(), 14, 8f, Bit.SHARD, 0.26f); sparks.flash(x, y, Bit.FLARE, 0xFFD8A6FF.toInt(), 2f, 2f, 4f, 4f, 0.7f); feel(Mood.CHEER, 1.3f) }
            What.TREASURE -> { foundAt = 0f; feel(Mood.CHEER, 2f); run.level.treasure?.let { t -> val tx = run.level.tx + t.wide / 2f; val ty = run.level.ty + t.tall / 2f; sparks.flash(tx, ty, Bit.FLARE, Palette.GOLD, 3f, 3f, 6f, 6f, 1.1f); sparks.burst(tx, ty, Palette.GOLD, 26, 9f, Bit.STAR, 0.24f, 7f, 1.1f) } }
            What.LOOT -> { sparks.burst(x, y, Palette.GOLD, 10, 6f, Bit.STAR, 0.22f); feel(Mood.CHEER, 0.9f) }
            What.CHARGED -> { feel(Mood.CHEER, 1f); hop = 0f }
            What.THUMP -> { thumpAt = e.cell; thumped = 0f; shake = 0.55f; sparks.burst(x, y, 0xFFD0B090.toInt(), 16, 6f, Bit.DUST, 0.42f, 8f, 0.8f) }
            What.DEEPER -> { shake = max(shake, 0.12f); hop = 0f }
            What.GOAL -> { feel(Mood.CHEER, 30f); hop = 0f }
            What.OVER -> if (e.n == 0 && !run.deep) feel(Mood.SAD, 30f) else feel(Mood.CHEER, 30f)
            What.NOPE, What.SWAP, What.LAND, What.SHUFFLE, What.FINALE -> Unit
        }
        hud.see(e, run)
    }

    fun step(dt: Float, run: Run?) {
        time += dt; madeAt += dt; prismAt += dt; thumped += dt; foundAt += dt; hop += dt; hintAt += dt
        shake = max(0f, shake - dt * (0.5f + shake)); moodFor -= dt; blink -= dt; if (blink < -0.13f) blink = 1.6f + 2.6f * random.nextFloat()
        for (i in 0 until GHOSTS) if (ga[i] < 1f) ga[i] = min(1f, ga[i] + dt / POP_S)
        sparks.step(dt); hud.step(dt)
        if (run == null) return
        twinkle -= dt
        if (twinkle <= 0f) { // now and then a stone catches the light
            twinkle = 0.22f + 0.5f * random.nextFloat(); val i = random.nextInt(CELLS)
            if (run.board.isGem(i) && !run.board.hole[i] && run.board.away[i] == 0f) sparks.flash(x(i) - 0.18f + 0.1f * random.nextFloat(), y(i) - 0.22f, Bit.GLEAM, 0xFFFFFFFF.toInt(), 0.2f, 0.2f, 0.65f, 0.65f, 0.55f)
        }
        val b = run.board
        for (i in 0 until CELLS) if (b.what[i] == EMBER && !b.hole[i] && random.nextFloat() < dt * 1.6f) sparks.burst(x(i), y(i), 0xFFFF8A2A.toInt(), 1, 0.7f, Bit.HALO, 0.15f, -4f, 1f)
    }

    // ---- The wall

    fun draw(c: Canvas, run: Run) {
        val back = backdrop ?: return; val l = back.layout; val s = l.cell
        c.drawBitmap(back.picture, 0f, 0f, null)
        motes(c, l, run.level.place)
        c.save()
        val quake = shake * shake * s * 0.55f; c.translate(l.x + quake * sin(time * 71f), l.y + quake * sin(time * 83f + 1f))
        c.save(); val side = s * SIDE; c.clipRect(0f, 0f, side, side)
        if (run.phase == Run.Phase.RISE) c.translate(0f, s * (1 - smooth(min(1f, run.clock / 0.24f))))
        floor(c, run, s)
        behind(c, run, s)
        stones(c, run, s)
        front(c, run, s)
        c.restore()
        ghosts(c, s)
        thump(c, s)
        sparks.draw(c, s)
        marks(c, run, s)
        sparks.drawNumbers(c, s)
        c.restore()
        mudge(c, l, run)
        hud.draw(c, l, run, time)
    }

    private fun smooth(k: Float) = k * k * (3 - 2 * k)
    private fun box(cx: Float, cy: Float, half: Float) = at.set(cx - half, cy - half, cx + half, cy + half)

    /** The treasure, and the earth over it. */
    private fun floor(c: Canvas, run: Run, s: Float) {
        val b = run.board; val t = run.level.treasure; val old = treasure
        if (t != null && old != null && !run.found) { val cx = (run.level.tx + t.wide / 2f) * s; val cy = (run.level.ty + t.tall / 2f) * s; at.set(cx - t.wide * s * 0.47f, cy - t.tall * s * 0.47f, cx + t.wide * s * 0.47f, cy + t.tall * s * 0.47f); c.drawBitmap(old, null, at, pic) }
        val h = s * 0.535f
        for (i in 0 until CELLS) { val e = b.earth[i]; if (e > 0) { box(x(i) * s, y(i) * s, h); c.drawBitmap(art.wall, if (e > 1) Bit.EARTH2.from else Bit.EARTH1.from, at, pic) } }
    }

    // Where the stone of a cell is drawn just now
    private var px = 0f; private var py = 0f; private var kx = 1f; private var ky = 1f
    /** False if it can't be seen. */
    private fun place(run: Run, i: Int, s: Float): Boolean {
        val b = run.board; var x = x(i); var y = y(i); kx = 1f; ky = 1f
        val a = b.away[i]
        if (a > 0f) {
            x -= b.pull.dx * a; y -= b.pull.dy * a
            if (x < -0.5f || y < -0.5f || x > SIDE + 0.5f || y > SIDE + 0.5f) return false
            val cx = x.toInt().coerceIn(0, SIDE - 1); val cy = y.toInt().coerceIn(0, SIDE - 1); if (b.hole[cy * SIDE + cx]) return false
            if (b.pull.dx == 0) { kx = 0.96f; ky = 1.05f } else { kx = 1.05f; ky = 0.96f }
        } else if (b.landed[i] < 0.24f) { // gives a little when it lands
            val k = b.landed[i] / 0.24f; val squash = 0.17f * sin(k * PI.toFloat()) * (1 - k * 0.5f)
            if (b.pull.dx == 0) { ky = 1 - squash; kx = 1 + squash * 0.7f; y += b.pull.dy * squash * 0.45f } else { kx = 1 - squash; ky = 1 + squash * 0.7f; x += b.pull.dx * squash * 0.45f }
        }
        if (i == run.from || i == run.to) {
            val o = if (i == run.from) run.to else run.from
            val k = when (run.phase) { Run.Phase.SWAP -> smooth(min(1f, run.clock / SWAP_S)); Run.Phase.BACK -> 0.62f * sin(min(1f, run.clock / BACK_S) * PI.toFloat()); else -> 0f }
            if (k > 0f) { x += (x(o) - x) * k; y += (y(o) - y) * k; val lift = (if (i == run.from) 0.14f else -0.10f) * sin(k * PI.toFloat()); kx += lift; ky += lift }
        }
        if (b.fuse[i] in 0f..0.05f) { kx *= 1.07f; ky *= 1.07f }
        if (hintFrom >= 0 && (i == hintFrom || i == hintTo) && run.ready) { val k = (hintAt % HINT_S) / HINT_S; val go = if (k < 0.5f) sin(k * 2 * PI.toFloat()) else 0f; val o = if (i == hintFrom) hintTo else hintFrom; x += (x(o) - x(i)) * 0.24f * go; y += (y(o) - y(i)) * 0.24f * go }
        px = x * s; py = y * s
        return true
    }

    /** Light behind stones that have a power. */
    private fun behind(c: Canvas, run: Run, s: Float) {
        val b = run.board; val beat = 1f + 0.08f * sin(time * 5f)
        for (i in 0 until CELLS) {
            if (b.hole[i] || b.power[i] == Power.NONE && b.what[i] != PRISM && b.what[i] != EMBER) continue
            if (!place(run, i, s)) continue
            val burst = b.power[i] == Power.BURST; val h = s * beat * (if (burst) 0.74f else 0.62f)
            glow.alpha = if (burst) 255 else if (b.what[i] == EMBER) 130 + (60 * sin(time * 7f + i)).toInt() else 190
            box(px, py, h); glow.colorFilter = tints[if (b.what[i] == EMBER) 1 else if (b.what[i] == PRISM) 6 else b.what[i]]
            if (burst) { c.save(); c.rotate(time * 40f % 360f, px, py); c.drawBitmap(art.wall, Bit.FLARE.from, at, glow); c.restore() } else c.drawBitmap(art.wall, Bit.HALO.from, at, glow)
        }
        glow.colorFilter = null; glow.alpha = 255
    }

    private fun stones(c: Canvas, run: Run, s: Float) {
        val b = run.board; val sheet = art.stones; val h = s * 0.49f
        for (i in 0 until CELLS) {
            if (b.hole[i] || !b.isGem(i) || !place(run, i, s)) continue
            var turn = 0
            if (i == picked) { turn = (time * SPIN).toInt() % TURNS; kx *= 1.1f; ky *= 1.1f }
            at.set(px - h * kx, py - h * ky, px + h * kx, py + h * ky); c.drawBitmap(sheet, Art.stone(b.what[i], turn), at, pic)
        }
    }

    /** All that comes from the other sheet: rocks, embers, geodes, prisms, the marks of the powers, and ice. */
    private fun front(c: Canvas, run: Run, s: Float) {
        val b = run.board
        for (i in 0 until CELLS) {
            if (b.hole[i]) continue
            val w = b.what[i]
            val bit = when (w) { ROCK -> if (b.loot[i]) Bit.NUGGET else if (b.hard[i] > 2) Bit.ROCK3 else if (b.hard[i] == 2) Bit.ROCK2 else Bit.ROCK1; EMBER -> Bit.EMBER; GEODE -> Bit.GEODE; PRISM -> Bit.PRISM; else -> null }
            if (bit != null && place(run, i, s)) { val h = s * (if (w == ROCK) 0.52f else 0.49f); at.set(px - h * kx, py - h * ky, px + h * kx, py + h * ky); c.drawBitmap(art.wall, bit.from, at, pic) }
        }
        glow.alpha = 190 + (60 * sin(time * 6f)).toInt()
        for (i in 0 until CELLS) if (!b.hole[i] && b.isGem(i) && b.power[i] == Power.ROW && place(run, i, s)) { box(px, py, s * 0.5f); c.drawBitmap(art.wall, Bit.BEAM.from, at, glow) }
        for (i in 0 until CELLS) if (!b.hole[i] && b.isGem(i) && b.power[i] == Power.COLUMN && place(run, i, s)) { c.save(); c.rotate(90f, px, py); box(px, py, s * 0.5f); c.drawBitmap(art.wall, Bit.BEAM.from, at, glow); c.restore() }
        glow.alpha = 255
        for (i in 0 until CELLS) if (b.ice[i] > 0) { box(x(i) * s, y(i) * s, s * 0.5f); c.drawBitmap(art.wall, if (b.ice[i] > 1) Bit.ICE2.from else Bit.ICE1.from, at, pic) }
    }

    private fun ghosts(c: Canvas, s: Float) {
        for (i in 0 until GHOSTS) if (ga[i] < 1f && gk[i] in 0 until PRISM) {
            val k = ga[i]; val x = (gx[i] + (gtx[i] - gx[i]) * k * k) * s; val y = (gy[i] + (gty[i] - gy[i]) * k * k) * s; val joins = gx[i] != gtx[i] || gy[i] != gty[i]
            val h = s * 0.49f * (if (joins) 1f - 0.4f * k else 1f + 0.28f * k); pic.alpha = (255 * (1 - k)).toInt(); glow.alpha = (210 * (1 - k)).toInt()
            box(x, y, h); c.drawBitmap(art.stones, Art.stone(gk[i], (k * 5).toInt()), at, pic); c.drawBitmap(art.stones, Art.stone(gk[i], (k * 5).toInt()), at, glow)
        }
        pic.alpha = 255; glow.alpha = 255
    }

    /** What's picked, where the mole would come up, and the hand that shows a move. */
    private fun marks(c: Canvas, run: Run, s: Float) {
        if (picked >= 0) { box(x(picked) * s, y(picked) * s, s * (0.55f + 0.02f * sin(time * 8f))); c.drawBitmap(art.wall, Bit.PICK.from, at, glow) }
        if (aiming) { val i = if (aim >= 0) aim else 27; glow.colorFilter = tints[2]; box(x(i) * s, y(i) * s, s * (1.6f + 0.06f * sin(time * 8f))); c.drawBitmap(art.wall, Bit.PICK.from, at, glow); glow.colorFilter = null }
        if (hintFrom >= 0 && run.ready) {
            glow.alpha = 150 + (90 * sin(time * 6f)).toInt(); box(x(hintFrom) * s, y(hintFrom) * s, s * 0.56f); c.drawBitmap(art.wall, Bit.PICK.from, at, glow); box(x(hintTo) * s, y(hintTo) * s, s * 0.56f); c.drawBitmap(art.wall, Bit.PICK.from, at, glow)
            if (hand) { val k = smooth(min(1f, (hintAt % HINT_S) / (HINT_S * 0.6f))); box((x(hintFrom) + (x(hintTo) - x(hintFrom)) * k) * s, (y(hintFrom) + (y(hintTo) - y(hintFrom)) * k) * s, s * 0.4f); glow.alpha = 255; c.drawBitmap(art.wall, Bit.HALO.from, at, glow); box(at.centerX(), at.centerY(), s * 0.24f); c.drawBitmap(art.wall, Bit.RING.from, at, glow) }
            glow.alpha = 255
        }
        if (foundAt < 1.5f) treasure?.let { t -> // up it comes
            val w = run.level.treasure!!; val k = foundAt / 1.5f; val big = 0.47f * s * (1f + 0.5f * sin(min(1f, k * 1.6f) * PI.toFloat() / 2)) * (if (k > 0.8f) (1 - k) / 0.2f else 1f)
            val cx = (run.level.tx + w.wide / 2f) * s; val cy = (run.level.ty + w.tall / 2f) * s; at.set(cx - w.wide * big, cy - w.tall * big, cx + w.wide * big, cy + w.tall * big); c.drawBitmap(t, null, at, pic)
        }
    }

    // ---- Mudge

    /** Comes up out of the wall with his pick. */
    private fun thump(c: Canvas, s: Float) {
        if (thumped >= THUMP_S) return
        val k = thumped / THUMP_S; val up = if (k < 0.18f) k / 0.18f else if (k > 0.78f) (1 - k) / 0.22f else 1f; val h = s * 2.5f * up; val w = s * 2.5f * Layout.RATIO; val foot = (y(thumpAt) + 1.1f) * s
        at.set(x(thumpAt) * s - w / 2, foot - h, x(thumpAt) * s + w / 2, foot); c.drawBitmap(art.mudge(Mood.DIG), null, at, pic)
    }

    private fun mudge(c: Canvas, l: Layout, run: Run) {
        if (thumped < THUMP_S) return // he's in the wall
        val m = when { moodFor > 0f -> mood; !run.awake && !run.won -> Mood.SLEEP; blink < 0f -> Mood.BLINK; else -> if (aiming) Mood.DIG else Mood.IDLE }
        if (run.awake && run.ready) { glow.colorFilter = tints[2]; glow.alpha = 120 + (60 * sin(time * 4f)).toInt(); val r = l.mudge.height() * 0.62f; box(l.mudge.centerX(), l.mudge.centerY(), r); c.drawBitmap(art.wall, Bit.FLARE.from, at, glow); glow.colorFilter = null; glow.alpha = 255 }
        stand(c, m, l.mudge)
    }

    /** Breathes, and hops when he's glad. */
    private fun stand(c: Canvas, m: Mood, r: RectF) {
        val breath = 1f + 0.018f * sin(time * (if (m == Mood.SLEEP) 1.7f else 2.8f)); val cheer = m == Mood.CHEER
        val jump = if (cheer) max(0f, sin(time * 11f)) * r.height() * 0.05f else if (hop < 0.35f) sin(hop / 0.35f * PI.toFloat()) * r.height() * 0.09f else 0f
        val w = r.width() / breath; at.set(r.centerX() - w / 2, r.bottom - r.height() * breath - jump, r.centerX() + w / 2, r.bottom - jump); c.drawBitmap(art.mudge(m), null, at, pic)
    }

    // ---- Air

    /** Dust in the lamplight, snow, or sparks, whichever the place has. */
    private fun motes(c: Canvas, l: Layout, p: Place) {
        val up = when (p) { Place.FROST -> -0.045f; Place.EMBERS -> 0.09f; else -> 0.014f }
        glow.colorFilter = moteTints[p.ordinal]
        for (i in 0 until MOTES) {
            val y = ((my[i] - time * up * mz[i]) % 1f + 1f) % 1f; val x = mx[i] + 0.02f * sin(time * 0.6f + mp[i]); val r = l.unit * 0.26f * mz[i]
            glow.alpha = (110 + 90 * sin(time * 1.3f + mp[i])).toInt(); box(x * l.w, y * l.h, r); c.drawBitmap(art.wall, Bit.HALO.from, at, glow)
        }
        glow.colorFilter = null; glow.alpha = 255
    }

    /** The first screen: Mudge by his hoard. */
    fun drawTitle(c: Canvas) {
        val back = backdrop ?: return; val l = back.layout
        c.drawBitmap(back.picture, 0f, 0f, null); motes(c, l, Place.LANTERNS)
        val tall = if (l.upright) l.h * 0.34f else l.h * 0.66f; val cx = if (l.upright) l.w * 0.5f else l.w * 0.745f; val foot = if (l.upright) l.h * 0.60f else l.h * 0.95f
        titleBox.set(cx - tall * Layout.RATIO / 2, foot - tall, cx + tall * Layout.RATIO / 2, foot)
        val t = time % 9f
        titleStones(c, l, cx, foot, tall, behind = true)
        stand(c, if (t in 5.2f..6.4f) Mood.CHEER else if (blink < 0f) Mood.BLINK else Mood.IDLE, titleBox)
        titleStones(c, l, cx, foot, tall, behind = false)
    }

    /** Stones that turn in the air round him: the far ones are drawn before him, the near ones after. */
    private fun titleStones(c: Canvas, l: Layout, cx: Float, foot: Float, tall: Float, behind: Boolean) {
        for (k in 0 until 7) {
            val a = time * 0.45f + k * 0.898f; val far = cos(a); if (far > 0f != behind) continue
            val x = cx + sin(a) * tall * 0.62f * (if (l.upright) 0.78f else 0.80f); val y = foot - tall * 0.46f - far * tall * 0.16f + sin(time * 1.4f + k) * tall * 0.03f; val h = tall * (0.085f - 0.022f * far)
            box(x, y, h * 1.7f); glow.colorFilter = tints[k]; glow.alpha = 130; c.drawBitmap(art.wall, Bit.HALO.from, at, glow); box(x, y, h); c.drawBitmap(art.stones, Art.stone(k, ((time * 9f).toInt() + k * 3) % TURNS), at, pic)
        }
        glow.colorFilter = null; glow.alpha = 255
    }
    private val titleBox = RectF()

    private companion object {
        val tints = Array(PRISM) { android.graphics.PorterDuffColorFilter(Palette.of(it), android.graphics.PorterDuff.Mode.MULTIPLY) }
        val moteTints = Array(Place.entries.size) { android.graphics.PorterDuffColorFilter(Palette.of(Place.entries[it]), android.graphics.PorterDuff.Mode.MULTIPLY) }
    }
}
