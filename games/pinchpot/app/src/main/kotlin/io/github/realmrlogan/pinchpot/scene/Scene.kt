package io.github.realmrlogan.pinchpot.scene

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.graphics.RectF
import io.github.realmrlogan.pinchpot.play.BossKind
import io.github.realmrlogan.pinchpot.play.COLS
import io.github.realmrlogan.pinchpot.play.Clay
import io.github.realmrlogan.pinchpot.play.Event
import io.github.realmrlogan.pinchpot.play.Foe
import io.github.realmrlogan.pinchpot.play.FoeKind
import io.github.realmrlogan.pinchpot.play.Kind
import io.github.realmrlogan.pinchpot.play.MALLET_WIDE
import io.github.realmrlogan.pinchpot.play.Move
import io.github.realmrlogan.pinchpot.play.Piece
import io.github.realmrlogan.pinchpot.play.Place
import io.github.realmrlogan.pinchpot.play.ROWS
import io.github.realmrlogan.pinchpot.play.Run
import io.github.realmrlogan.pinchpot.play.Shot
import io.github.realmrlogan.pinchpot.play.ShotKind
import io.github.realmrlogan.pinchpot.play.TIDE_COL
import io.github.realmrlogan.pinchpot.play.WHEEL_COL
import io.github.realmrlogan.pinchpot.play.WHEEL_ROW
import io.github.realmrlogan.pinchpot.play.What
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/** What the player holds: a tub's clay, the mallet or the scraper. */
enum class Held { RED, YELLOW, BLUE, WHITE, MALLET, SCRAPER;
    val clay get() = if (ordinal < 4) Clay.entries[ordinal] else null
}

// As in tools/art/folk.py: a picture's width in tiles, and how far up it the middle of the tile is.
private const val SPAN = 1.5f; private const val FOOT = 0.3f; private const val BOSS_SPAN = 4.2f; private const val BOSS_FOOT = 0.6f
private const val TAKES_A_SECOND = 7f // stop motion: poses change this often, though everything glides
private const val DARK_W = 40; private const val DARK_H = 20

/** What shows round the board while it shakes, and before it is ready. */
internal val EDGE = 0xFF4A2416.toInt()

/** Draws a level. Allocates nothing once it is made. */
class Scene(private val art: Art, val board: Board) {
    val l = board.l; private val u = l.unit
    private val sparks = Sparks(art)
    private val pic = Paint(Paint.FILTER_BITMAP_FLAG); private val flash = Paint(Paint.FILTER_BITMAP_FLAG); private val ghost = Paint(Paint.FILTER_BITMAP_FLAG).apply { alpha = 170 }
    private val unseen = Paint(Paint.FILTER_BITMAP_FLAG); private val sleepy = Paint(Paint.FILTER_BITMAP_FLAG); private val ink = Paint(Paint.ANTI_ALIAS_FLAG); private val fading = Paint(Paint.FILTER_BITMAP_FLAG)
    private val at = RectF()
    private var time = 0f; private var shake = 0f; private var tideIn = 0f
    /** The mallet coming down, and where. */
    private var blow = 9f; private var blowX = 0f; private var blowY = 0f
    private val dark = Bitmap.createBitmap(DARK_W, DARK_H, Bitmap.Config.ARGB_8888); private val darkness = IntArray(DARK_W * DARK_H); private var relight = 0f; private var litFor: Run? = null
    /** Where a finger hovers with something in it. */
    var hoverRow = -1; var hoverCol = -1; var hoverX = 0f; var hoverY = 0f; var held: Held? = null

    init {
        flash.colorFilter = ColorMatrixColorFilter(ColorMatrix(floatArrayOf(1f, 0f, 0f, 0f, 70f, 0f, 1f, 0f, 0f, 70f, 0f, 0f, 1f, 0f, 70f, 0f, 0f, 0f, 1f, 0f)))
        unseen.colorFilter = ColorMatrixColorFilter(ColorMatrix(floatArrayOf(.10f, .04f, .04f, 0f, 12f, .04f, .10f, .04f, 0f, 8f, .08f, .08f, .16f, 0f, 30f, 0f, 0f, 0f, 1f, 0f)))
        sleepy.colorFilter = ColorMatrixColorFilter(ColorMatrix().apply { setSaturation(0.25f) })
    }

    fun reset() { sparks.clear(); blow = 9f; shake = 0f; tideIn = 0f; litFor = null; held = null; hoverRow = -1 }

    fun step(dt: Float) { time += dt; blow += dt; shake = max(0f, shake - dt * 2.4f); sparks.step(dt, u) }

    fun see(e: Event) {
        val x = l.px(e.x); val y = l.py(e.row.toFloat())
        when (e.what) {
            What.PLACE, What.PEEL -> sparks.kind(Kind.ALL[e.n], 5, x, y + u * 0.1f, u, 0.6f)
            What.MIX -> sparks.kind(Kind.ALL[e.n], 12, x, y, u)
            What.SPLAT -> sparks.splat(Kind.POPPER, x, y + u * 0.1f, u)
            What.HIT -> sparks.foe(e.n, 1, x - u * 0.15f, y, u)
            What.CRACK -> { sparks.foe(e.n, 10, x, y, u); if (e.n < 0) shake = 0.8f }
            What.CRUST -> { sparks.foe(-1, 14, x, y, u); shake = 0.6f }
            What.PUFF -> sparks.gust(x + u * 0.7f, y, u)
            What.PICK -> sparks.pick(x, l.py(e.n / 100f), u)
            What.BEATEN -> { sparks.flat(FoeKind.ALL[e.n], x, y, u); sparks.foe(e.n, 6, x, y, u) }
            What.EATEN -> { sparks.kind(Kind.ALL[e.n], 12, x, y, u); shake = max(shake, 0.25f) }
            What.MALLET -> { blow = 0f; blowX = x; blowY = y; shake = 1f; for (r in -1..1) sparks.dust(x + r * u * 0.7f, y + r * u * 0.6f, u) }
            What.BLOB -> { sparks.dust(x, y, u); shake = max(shake, 0.4f) }
            What.WAKE -> sparks.heart(x, y, u)
            What.PIN -> shake = max(shake, 0.3f)
            What.WON -> sparks.stars(26, l.px(4f), l.py(2f), u)
            else -> Unit
        }
    }

    // ---- Everything, back to front

    fun draw(c: Canvas, run: Run) {
        c.save()
        if (shake > 0f) { c.drawColor(EDGE); c.translate(sin(time * 61f) * shake * u * 0.05f, cos(time * 53f) * shake * u * 0.05f) }
        c.drawBitmap(board.back, 0f, 0f, null)
        ground(c, run)
        sparks.draw(c, ground = true)
        val boss = run.boss; val night = run.place == Place.ATTIC
        for (r in 0 until ROWS) {
            for (col in 0 until COLS) run.cells[r * COLS + col]?.let { if (it.turn == 0f) piece(c, run, it) }
            for (f in run.foes) if (f.live && f.row == r) foe(c, run, f)
            if (run.pins[r] < 2) pin(c, run, r)
            for (s in run.shots) if (s.live && s.row == r) shot(c, s)
            if (boss != null && !night && min(ROWS - 1, boss.row + 1) == r) boss(c, run)
        }
        if (run.turning > 0f) for (p in run.cells) if (p != null && p.turn > 0f) piece(c, run, p)
        if (night) { shadows(c, run); if (boss != null) boss(c, run) }
        for (i in run.marks.indices) if (run.marks[i] > 0f) mark(c, i / COLS, i % COLS, run.marks[i])
        sparks.draw(c, ground = false)
        for (p in run.lumps) if (p.live) { val pop = min(1f, p.age * 5f); val y = l.py(p.y) - sin(pop * PI.toFloat()) * u * 0.5f; val s = u * (0.30f + 0.03f * sin(time * 5f + p.x)); picture(c, art.shadow, l.px(p.x), l.py(p.y) + s * 0.62f, s * 0.8f, s * 0.36f, pic); picture(c, art.glow, l.px(p.x), y, s * 1.7f, s * 1.7f, pic); picture(c, art.lump, l.px(p.x), y, s, s, pic) }
        hover(c, run)
        if (blow < 0.5f) { val k = min(1f, blow / 0.07f); fading.alpha = (min(1f, (0.5f - blow) * 6f) * 255).toInt(); val s = u * 1.6f; picture(c, art.mallet, blowX + u * 0.1f, blowY - s * 0.55f - (1 - k) * u * 2.5f, s, s, fading) }
        c.restore()
    }

    /** The first screen: a few friends, and those they are waiting for. */
    fun drawTitle(c: Canvas) {
        c.drawBitmap(board.back, 0f, 0f, null)
        for (i in CROWD.indices step 3) { val k = CROWD[i]; val col = CROWD[i + 1] * 1f; val row = CROWD[i + 2]
            val t = (time * TAKES_A_SECOND).toInt() + i * 5; val x = l.px(col); val y = l.py(row.toFloat())
            shadow(c, x, y, 0.42f); body(c, if (k >= 0) art.piece(Kind.ALL[k], idle(t)) else art.foe(FoeKind.ALL[-k - 1], (t / 2) % 4), x, y, 1f, 1f, pic) }
    }

    private fun idle(t: Int) = if (t % 29 == 0) Art.BLINK else t / 2 % 2

    private fun picture(c: Canvas, b: Bitmap, x: Float, y: Float, halfW: Float, halfH: Float, p: Paint) { at.set(x - halfW, y - halfH, x + halfW, y + halfH); c.drawBitmap(b, null, at, p) }
    private fun shadow(c: Canvas, x: Float, y: Float, wide: Float) = picture(c, art.shadow, x, y + u * 0.03f, u * wide, u * wide * 0.42f, pic)
    /** Somebody standing with their feet in the middle of the tile, squashed or stretched. */
    private fun body(c: Canvas, b: Bitmap, x: Float, y: Float, wide: Float, tall: Float, p: Paint) { val foot = y + u * 0.08f; at.set(x - SPAN / 2 * u * wide, foot - (SPAN - FOOT) * u * tall, x + SPAN / 2 * u * wide, foot + FOOT * u * tall); c.drawBitmap(b, null, at, p) }

    private fun ground(c: Canvas, run: Run) {
        board.disc?.let { d -> if (run.place == Place.WHEEL) {
            val x = l.px(WHEEL_COL + 1f); val y = l.py(WHEEL_ROW + 1f); c.save(); c.translate(x, y); c.scale(1f, ROW)
            if (run.wheelSoon) c.rotate(sin(time * 40f) * 1.2f); c.rotate(-90f * ease(run.turning)); picture(c, d, 0f, 0f, 1.56f * u, 1.56f * u, pic); c.restore()
        } }
        for (i in run.hot.indices) if (run.hot[i]) { fading.alpha = (190 + 60 * sin(time * 3f + i)).toInt(); picture(c, art.hot, l.px((i % COLS).toFloat()), l.py((i / COLS).toFloat()), u * 0.49f, u * 0.44f, fading) }
        board.tide?.let { b -> tideIn = (tideIn + if (run.tide) 0.02f else -0.02f).coerceIn(0f, 1f); if (tideIn > 0f) c.drawBitmap(b, l.w - (l.w - l.px(TIDE_COL) + u * 0.4f) * ease(tideIn) + sin(time * 1.6f) * u * 0.06f, l.y - u * 0.6f * ROW, null) }
        for (p in run.cells) if (p != null && p.kind == Kind.GLOOP && p.turn == 0f && p.asleep <= 0f) { val g = min(1f, p.age * 2f); picture(c, art.goo, l.px(p.col + 0.2f + 1.45f * g), l.py(p.row.toFloat()) - u * 1.1f, u * 1.75f * g, u * 1.75f, pic) }
    }

    private fun ease(k: Float) = k * k * (3 - 2 * k)

    private fun piece(c: Canvas, run: Run, p: Piece) {
        var x = l.px(p.col.toFloat()); var y = l.py(p.row.toFloat())
        if (p.turn > 0f) { // carried round by the wheel
            val dx = (p.col - WHEEL_COL - 1).toFloat(); val dy = (p.row - WHEEL_ROW - 1).toFloat(); val a = -PI.toFloat() / 2 * ease(p.turn); val s = sin(a); val k = cos(a)
            x = l.px(WHEEL_COL + 1 + dx * k - dy * s); y = l.py(WHEEL_ROW + 1 + dx * s + dy * k)
        }
        val t = (run.time * TAKES_A_SECOND).toInt() + p.col * 7 + p.row * 11
        val busy = p.acted < when (p.kind) { Kind.DOLLOP, Kind.HONEYPOT -> 0.45f; Kind.PUFF -> 0.55f; Kind.GLOOP -> 0.35f; Kind.POPPER -> 0.35f; else -> 0.17f }
        val left = p.hp / p.kind.hp; val bitten = if (left < 0.34f) 2 else if (left < 0.67f) 1 else 0
        val b = when {
            busy -> art.piece(p.kind, Art.DOES)
            p.asleep > 0f -> art.piece(p.kind, Art.BLINK)
            bitten > 0 && art.worn(p.kind, bitten) != null -> art.worn(p.kind, bitten)!!
            p.wait < 0.22f && p.kind.ordinal in READIES && p.acted > 0.5f && p.age > 1f -> art.piece(p.kind, Art.READY)
            p.kind == Kind.CUDDLE || p.kind == Kind.LANTERN -> art.piece(p.kind, if (t % 12 < 3) Art.DOES else t / 2 % 2)
            else -> art.piece(p.kind, idle(t))
        }
        var wide = 1f; var tall = 1f
        if (p.age < 0.35f) { val k = p.age / 0.35f; val s = sin(k * PI.toFloat() * 2.2f) * (1 - k); tall = 0.55f + 0.45f * min(1f, k * 2f) + s * 0.25f; wide = 1.35f - 0.35f * min(1f, k * 2f) - s * 0.15f }
        if (p.hurt < 0.2f) { wide *= 1f + 0.07f * sin(p.hurt * 60f); tall *= 1f - 0.05f * sin(p.hurt * 60f) }
        shadow(c, x, y, 0.45f)
        if (run.pace(p) > 1f && p.asleep <= 0f) { fading.alpha = (110 + 50 * sin(time * 6f)).toInt(); picture(c, art.glow, x, y - u * 0.3f, u * 0.75f, u * 0.75f, fading) }
        body(c, b, x, y, wide, tall, if (p.asleep > 0f || run.soaked(p)) sleepy else if (p.hurt < 0.09f) flash else pic)
        if (p.asleep > 0f) for (i in 0..2) { val k = (time * 0.5f + i / 3f) % 1f; ink.color = 0xFFFFFFFF.toInt(); ink.alpha = ((1 - k) * 230).toInt(); c.drawCircle(x + u * (0.15f + 0.25f * k), y - u * (0.75f + 0.45f * k), u * (0.04f + 0.05f * k), ink) }
        if (left < 0.5f && art.worn(p.kind, 1) == null) bar(c, x, y + u * 0.24f, left, 0xFF6DB83E.toInt())
    }

    private fun bar(c: Canvas, x: Float, y: Float, full: Float, colour: Int) { val w = u * 0.3f; val h = u * 0.035f; ink.color = 0x90301810.toInt(); c.drawRoundRect(x - w, y - h, x + w, y + h, h, h, ink); ink.color = if (full < 0.3f) 0xFFE8362E.toInt() else colour; c.drawRoundRect(x - w, y - h, x - w + 2 * w * full.coerceIn(0.05f, 1f), y + h, h, h, ink) }

    private fun foe(c: Canvas, run: Run, f: Foe) {
        val x = l.px(f.x); val y0 = l.py(f.row.toFloat()); if (x > l.w + u) return
        val hop = if (f.hop > 0f) sin(f.hop * PI.toFloat()) * 1.0f else 0f; val up = if (f.flies) 0.28f + 0.05f * sin(run.time * 5f + f.row) else hop
        // Out of its armour, it is only a Crumb.
        val bare = f.armour <= 0f && (f.kind == FoeKind.THIMBLE || f.kind == FoeKind.BUTTON); val k = if (bare) FoeKind.CRUMB else f.kind
        val t = (run.time * TAKES_A_SECOND).toInt() + f.row * 3
        val take = when { f.hop > 0f -> 0; f.kind == FoeKind.BRICK && f.biting -> if (f.bite < 0.25f) Art.BITE + 1 else Art.BITE; f.biting -> Art.BITE + t / 2 % 2; f.flies || f.kind == FoeKind.SPRING -> t % 4; else -> (abs(f.x) * 4.4f / max(1f, f.kind.speed * 2.4f)).toInt() % 4 }
        val b = art.foe(k, take)
        if (!run.lit(f.row, f.x)) { // two eyes in the dark
            if (x < l.w) { body(c, b, x, y0 - up * u, 1f, 1f, unseen); ink.color = 0xFFFFE27A.toInt(); val o = u * 0.036f; c.drawCircle(x - u * 0.22f, y0 - u * (0.47f + up), o, ink); c.drawCircle(x - u * 0.05f, y0 - u * (0.45f + up), o, ink) }
            return
        }
        shadow(c, x, y0, if (k == FoeKind.BRICK) 0.55f else 0.38f - up * 0.1f)
        val s = if (f.hurt < 0.12f) 0.05f else 0f
        body(c, b, x + if (f.pushed > 0f) sin(time * 50f) * u * 0.03f else 0f, y0 - up * u, 1f + s, 1f - s, if (f.hurt < 0.07f) flash else pic)
        if (f.slow > 0f) picture(c, art.pellet, x, y0 + u * 0.06f, u * 0.2f, u * 0.07f, goo)
        if (f.hurry > 0f) { ink.color = 0xFFFFD23A.toInt(); val h = u * (0.86f + 0.05f * sin(time * 12f)); c.drawCircle(x + u * 0.2f, y0 - h, u * 0.05f, ink); c.drawRect(x + u * 0.235f, y0 - h - u * 0.16f, x + u * 0.25f, y0 - h, ink) }
    }
    private val goo = Paint(Paint.FILTER_BITMAP_FLAG).apply { colorFilter = android.graphics.PorterDuffColorFilter(0xFF6DCC3A.toInt(), android.graphics.PorterDuff.Mode.SRC_ATOP) }

    private fun pin(c: Canvas, run: Run, r: Int) {
        val rolling = run.pins[r] == 1; val x = l.px(if (rolling) run.pinX[r] else -0.74f); val y = l.py(r.toFloat()); val b = art.pins[if (rolling) ((run.pinX[r] + 1) * 5f).toInt() % 3 else 0]
        picture(c, art.shadow, x + u * 0.05f, y + u * 0.3f, u * 0.28f, u * 0.14f, pic); picture(c, b, x, y, u * 0.62f, u * 0.62f, pic)
    }

    private fun shot(c: Canvas, s: Shot) {
        val x = l.px(s.x); val y = l.py(s.row.toFloat())
        when (s.kind) {
            ShotKind.PELLET -> { picture(c, art.shadow, x, y + u * 0.08f, u * 0.12f, u * 0.05f, pic); picture(c, art.pellet, x, y - u * 0.28f, u * 0.2f, u * 0.2f, pic) }
            ShotKind.LOB -> { val h = 4 * s.t * (1 - s.t) * 1.5f + 0.5f * (1 - s.t); picture(c, art.shadow, x, y + u * 0.05f, u * 0.18f, u * 0.08f, pic); picture(c, art.lob, x, y - u * h, u * 0.27f, u * 0.27f, pic) }
            else -> { val big = s.kind == ShotKind.BOULDER; val r = if (big) 0.5f else 0.34f; shadow(c, x, y, r); c.save(); val cy = y - u * r * 0.75f; c.rotate(s.x / r * 57f, x, cy); picture(c, art.piece(if (big) Kind.BOULDER else Kind.MARBLE, 0), x, cy - u * (if (big) 0.02f else 0.12f), u * SPAN / 2, u * SPAN / 2, pic); c.restore() }
        }
    }

    private fun boss(c: Canvas, run: Run) {
        val b = run.boss!!; val pictures = art.boss ?: return
        val x = l.px(b.x) + if (b.hurt < 0.08f) u * 0.03f else 0f; val y = l.py(b.rowNow + 0.75f)
        val t = (run.time * 3.2f).toInt(); val busy = b.acted < 0.9f && b.move != Move.REST
        val pose = if (b.hp <= 0f) 3 else if (busy) (if (b.acted < 0.5f) 2 else 3) else t % 2
        val s = u * BOSS_SPAN / 2 * 0.94f; val up = if (b.kind == BossKind.HUSH) u * (0.25f + 0.1f * sin(run.time * 2.4f)) else if (b.striding) abs(sin(run.time * 6f)) * u * 0.08f else 0f
        picture(c, art.shadow, x, y, u * 1.5f, u * 0.5f, pic)
        at.set(x - s, y - up - s * 2 * (1 - BOSS_FOOT / BOSS_SPAN), x + s, y - up + s * 2 * BOSS_FOOT / BOSS_SPAN); c.drawBitmap(pictures[pose], null, at, if (b.hurt < 0.06f) flash else pic)
        if (b.crust > 0f) { ink.style = Paint.Style.STROKE; ink.strokeWidth = u * 0.09f; ink.color = 0xFFFFD25A.toInt(); ink.alpha = 120 + (60 * sin(time * 5f)).toInt(); c.drawOval(x - s * 0.82f, y - s * 1.75f, x + s * 0.82f, y + s * 0.12f, ink); ink.style = Paint.Style.FILL }
    }

    private fun mark(c: Canvas, row: Int, col: Int, left: Float) {
        val x = l.px(col.toFloat()); val y = l.py(row.toFloat()); val k = 1f + 0.12f * sin(time * 14f); picture(c, art.mark, x, y, u * 0.46f * k, u * 0.42f * k, pic)
        if (left < 0.7f) { val h = left / 0.7f; val s = u * (0.34f - 0.1f * h); c.save(); c.rotate(left * 500, x, y - h * u * 5); picture(c, art.lump, x, y - h * u * 5, s, s, pic); c.restore() }
    }

    /** The dark of the Attic: a small picture of where light falls, stretched softly over the board. */
    private fun shadows(c: Canvas, run: Run) {
        relight -= 1f / 60
        if (relight <= 0f || litFor !== run) {
            relight = 0.12f; litFor = run
            for (j in 0 until DARK_H) for (i in 0 until DARK_W) {
                val x = l.col((i + 0.5f) / DARK_W * l.w); val y = l.row((j + 0.5f) / DARK_H * l.h); var a = ((x - 1.6f) / 2.6f).coerceIn(0f, 1f)
                for (p in run.cells) if (p != null && (p.kind == Kind.DOLLOP || p.kind == Kind.HONEYPOT || p.kind == Kind.LANTERN)) { val d = hypot(p.col - x, p.row - y); val reach = if (p.kind == Kind.LANTERN) 3.5f else 2.2f; a = min(a, (d / reach - 0.45f).coerceIn(0f, 1f)) }
                darkness[j * DARK_W + i] = 0x0E0A2A or ((a * 145).toInt() shl 24)
            }
            // Bitmaps keep their colours multiplied by how solid they are, and setPixels sees to it.
            dark.setPixels(darkness, 0, DARK_W, 0, 0, DARK_W, DARK_H)
        }
        at.set(l.shelfX + l.shelfW, 0f, l.w.toFloat(), l.h.toFloat()); c.save(); c.clipRect(at); at.set(0f, 0f, l.w.toFloat(), l.h.toFloat()); c.drawBitmap(dark, null, at, pic); c.restore()
    }

    private fun hover(c: Canvas, run: Run) {
        val h = held ?: return; val clay = h.clay
        // Where this clay can be pressed in, a ring says so.
        if (clay != null) for (p in run.cells) if (p != null && p.kind.single && p.turn == 0f) { ink.style = Paint.Style.STROKE; ink.strokeWidth = u * 0.035f; ink.color = io.github.realmrlogan.pinchpot.Palette.of(Kind.mix(p.kind, clay)!!); ink.alpha = 170 + (70 * sin(time * 6f)).toInt(); val r = u * 0.42f; c.drawOval(l.px(p.col.toFloat()) - r, l.py(p.row.toFloat()) - r * 0.45f + u * 0.06f, l.px(p.col.toFloat()) + r, l.py(p.row.toFloat()) + r * 0.45f + u * 0.06f, ink); ink.style = Paint.Style.FILL }
        if (hoverRow < 0) return
        val x = l.px(hoverCol.toFloat()); val y = l.py(hoverRow.toFloat())
        val made = clay?.let { run.would(it, hoverRow, hoverCol) }
        ink.color = when { h == Held.MALLET -> 0x50FFFFFF; clay != null && made == null -> 0x50E8362E; else -> 0x60FFFFFF }
        if (h == Held.MALLET) c.drawRoundRect(l.px(hoverX - MALLET_WIDE), l.py(hoverRow - 1.45f), l.px(hoverX + MALLET_WIDE), l.py(hoverRow + 1.45f), u * 0.4f, u * 0.4f, ink)
        else c.drawRoundRect(x - u * 0.49f, y - u * 0.44f, x + u * 0.49f, y + u * 0.44f, u * 0.12f, u * 0.12f, ink)
        when { // lifted a little, so that a finger doesn't hide it
            made != null -> body(c, art.piece(made, (time * TAKES_A_SECOND).toInt() / 2 % 2), x, y - u * 0.12f, 1.05f, 1.05f, ghost)
            h == Held.MALLET -> picture(c, art.mallet, l.px(hoverX) + u * 0.1f, y - u * 1.3f + sin(time * 6f) * u * 0.08f, u * 1.2f, u * 1.2f, ghost)
            h == Held.SCRAPER -> picture(c, art.scraper, x + u * 0.2f, y - u * 0.5f, u * 0.5f, u * 0.5f, pic)
        }
    }

    private companion object {
        val READIES = intArrayOf(Kind.FLICK.ordinal, Kind.DOLLOP.ordinal, Kind.TRIPLET.ordinal, Kind.HONEYPOT.ordinal, Kind.POPPER.ordinal, Kind.THUMPER.ordinal, Kind.PUFF.ordinal)
        /** Who stands on the first screen: a [Kind], or a [FoeKind] as -1 and down, with their column and row. */
        val CROWD = intArrayOf(9, 0, 2, 4, 1, 2, -6, 8, 2, 1, 0, 3, 10, 1, 3, -2, 7, 3, -1, 8, 3, 8, 0, 4, 0, 1, 4, -4, 7, 4, -5, 8, 4)
    }
}
