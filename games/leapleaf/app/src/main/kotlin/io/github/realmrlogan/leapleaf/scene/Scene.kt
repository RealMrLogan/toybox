package io.github.realmrlogan.leapleaf.scene

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import android.graphics.RectF
import io.github.realmrlogan.leapleaf.Fonts
import io.github.realmrlogan.leapleaf.Palette
import io.github.realmrlogan.leapleaf.fade
import io.github.realmrlogan.leapleaf.play.Boss
import io.github.realmrlogan.leapleaf.play.Event
import io.github.realmrlogan.leapleaf.play.Foe
import io.github.realmrlogan.leapleaf.play.FoeKind
import io.github.realmrlogan.leapleaf.play.Item
import io.github.realmrlogan.leapleaf.play.ItemKind
import io.github.realmrlogan.leapleaf.play.Ledge
import io.github.realmrlogan.leapleaf.play.LedgeKind
import io.github.realmrlogan.leapleaf.play.Run
import io.github.realmrlogan.leapleaf.play.Side
import io.github.realmrlogan.leapleaf.play.VIEW
import io.github.realmrlogan.leapleaf.play.WIDE
import io.github.realmrlogan.leapleaf.play.What
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

private const val TURN_S = 0.24f     // how long the leaf takes to go over
private const val DRIFTS = 7
private const val HINT_S = 5.5f

/** Where things go on a screen of this size. All in pixels. */
class Layout(val w: Int, val h: Int, val dp: Float, val safeLeft: Float, val safeRight: Float) {
    val unit = min(w / WIDE, h / VIEW)
    /** Room for the hearts and the turning corner beside the page. Without it they go over the page. */
    val beside = (w - WIDE * unit) / 2 > 92 * dp
    val left = (w - WIDE * unit) / 2
    /** What a tall screen has to spare goes mostly over the page, with a little under it for a thumb. */
    private val foot = (h - VIEW * unit) * 0.35f
    fun x(x: Float) = left + x * unit
    fun y(y: Float, camera: Float) = h - foot - (y - camera) * unit
    /** The corner that turns the page. */
    val cornerR = if (beside) min(74 * dp, left * 0.42f) else 46 * dp
    val cornerX = if (beside) w - safeRight - (left - safeRight) / 2 else w - safeRight - cornerR * 0.98f
    val cornerY = h - cornerR * (if (beside) 1.35f else 1.02f)
}

/** Draws the game: the place, the page with everything on it, Tuck, and what the player needs to know. */
class Scene(private val art: Art, private val dp: Float) {
    private val pic = Paint(Paint.FILTER_BITMAP_FLAG)
    private val ghost = Paint(Paint.FILTER_BITMAP_FLAG).apply { alpha = 74 }
    private val far = Paint(Paint.FILTER_BITMAP_FLAG)
    private val dusk = PorterDuffColorFilter(0x8C1E2468.toInt(), PorterDuff.Mode.SRC_ATOP)
    private val shade = Paint(Paint.FILTER_BITMAP_FLAG).apply { colorFilter = PorterDuffColorFilter(0xFF3A2C5C.toInt(), PorterDuff.Mode.SRC_ATOP); alpha = 150 }
    private val white = PorterDuffColorFilter(0xB0FFFFFF.toInt(), PorterDuff.Mode.SRC_ATOP)
    private val flat = Paint(Paint.ANTI_ALIAS_FLAG)
    private val mark = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; pathEffect = DashPathEffect(floatArrayOf(9 * dp, 7 * dp), 0f); strokeCap = Paint.Cap.ROUND }
    private val text = Paint(Paint.ANTI_ALIAS_FLAG).apply { typeface = Fonts.display; textAlign = Paint.Align.CENTER }
    private val at = RectF()
    private val strip = Path()
    val bits = Bits()

    private var set: PageArt? = null
    lateinit var layout: Layout private set
    val ready get() = set != null
    private var time = 0f
    private var shake = 0f
    private var bump = 0f
    private var hint: String? = null
    private var hintAt = 0f
    private var best = 0
    private val dx = FloatArray(DRIFTS); private val dy = FloatArray(DRIFTS); private val dk = FloatArray(DRIFTS)
    private var side = Side.DAY

    init { val r = Random(9); for (i in 0 until DRIFTS) { dx[i] = r.nextFloat(); dy[i] = (i + r.nextFloat() * 0.7f) / DRIFTS; dk[i] = 0.7f + 0.5f * r.nextFloat() } }

    fun use(s: PageArt) { set = s; layout = s.layout }

    fun reset(run: Run?, best: Int) {
        bits.clear(); shake = 0f; bump = 0f; this.best = best; hint = run?.let { HINTS[it.page.index].takeIf { _ -> !run.page.back } }; hintAt = 0f; heightFor = -1; side = Side.DAY
        bestText = "Best $best"
    }

    fun step(dt: Float) { time += dt; hintAt += dt; shake = max(0f, shake - dt * 2.2f); bump = max(0f, bump - dt * 3f); bits.step(dt) }

    fun see(e: Event) {
        when (e.what) {
            What.BOUNCE -> bits.burst(e.x, e.y, 3, 1.6f, Palette.CREAM, big = 0.12f, up = 1f)
            What.SPRING -> bits.burst(e.x, e.y, 10, 4f, 0xFFF2545B.toInt(), 0xFFFFD84D.toInt())
            What.CRISP -> { bits.burst(e.x, e.y, 9, 4.5f, Palette.GOLD, Palette.CREAM); bits.say(e.x, e.y + 1.9f, CRISPS[min(e.n, CRISPS.size - 1)], if (side == Side.NIGHT) Palette.NIGHT else 0xFFF2603A.toInt()) }
            What.TEAR -> bits.burst(e.x, e.y, 12, 3f, Palette.CREAM, 0xFFD9C7A6.toInt(), 0.26f, 0f)
            What.CONFETTI -> bits.burst(e.x, e.y, 3, 2.4f, Palette.GOLD, 0xFF4FA9E0.toInt(), 0.12f)
            What.SCRAP -> { bits.party(e.x, e.y, 18, 6f); bits.say(e.x, e.y + 1f, "Gold scrap!", 0xFFD98A00.toInt()); bump = 1f }
            What.PLANE -> { bits.party(e.x, e.y, 14, 5f); bits.say(e.x, e.y + 1f, "Whee!", 0xFFF2603A.toInt()) }
            What.CRANE -> bits.say(e.x, e.y + 1f, "A lucky crane!", 0xFFD63A68.toInt())
            What.SAVED -> { bits.burst(e.x, e.y + 0.5f, 18, 5f, 0xFFF27CA0.toInt(), Palette.CREAM); bits.say(e.x, e.y + 1.4f, "Saved!", 0xFFD63A68.toInt()) }
            What.HEART -> { bits.burst(e.x, e.y, 10, 4f, 0xFFF2405B.toInt()); bump = 1f }
            What.POP -> bits.burst(e.x, e.y, 10, 4f, 0xFFBDF0FF.toInt(), Palette.WHITE)
            What.STOMP -> { bits.burst(e.x, e.y, 12, 5f, Palette.CREAM, 0xFF9A5BD0.toInt()); shake = max(shake, 0.25f) }
            What.HURT -> { bits.burst(e.x, e.y + 0.5f, 14, 5f, 0xFFF2545B.toInt(), Palette.CREAM); shake = 0.8f; bump = 1f }
            What.FALL -> { shake = 0.5f; bump = 1f; bits.burst(e.x, e.y, 14, 6f, Palette.CREAM, 0xFF4FA9E0.toInt(), up = 9f) }
            What.BOSS_COMES -> shake = 1f
            What.BOSS_HIT -> { bits.party(e.x, e.y + 1f, 22, 7f); shake = 0.7f }
            What.BOSS_BEATEN -> { bits.party(e.x, e.y, 80, 12f); shake = 1.4f }
            What.WON -> { bits.party(e.x - 2f, e.y + 1f, 30, 9f); bits.party(e.x + 2f, e.y + 1f, 30, 9f) }
            else -> Unit
        }
    }

    // ---- Pieces

    /** A picture that is [w] units wide on the screen, its middle at ([x], [y]) in pixels. */
    private fun put(c: Canvas, b: Bitmap, x: Float, y: Float, w: Float, h: Float, p: Paint = pic) { at.set(x - w / 2, y - h / 2, x + w / 2, y + h / 2); c.drawBitmap(b, null, at, p) }

    /** A picture at its own size round ([x], [y]) in page units, and again at the other edge if it hangs over this one. */
    private fun onPage(c: Canvas, b: Bitmap, x: Float, y: Float, cam: Float, p: Paint = pic, kx: Float = 1f, ky: Float = 1f, turn: Float = 0f) {
        val l = layout; val w = b.width / PIXELS * l.unit * kx; val h = b.height / PIXELS * l.unit * ky; val half = abs(w) / l.unit / 2
        val py = l.y(y, cam); if (py < -abs(h) || py > l.h + abs(h)) return
        for (o in -1..1) {
            val ox = x + o * WIDE; if (o != 0 && (ox + half < 0f || ox - half > WIDE)) continue
            if (kx == 1f && ky == 1f && turn == 0f) put(c, b, l.x(ox), py, w, h, p)
            else { c.save(); c.translate(l.x(ox), py); c.rotate(turn); c.scale(if (kx < 0) -1f else 1f, 1f); at.set(-abs(w) / 2, -h / 2, abs(w) / 2, h / 2); c.drawBitmap(b, null, at, p); c.restore() }
        }
    }

    /** The place behind. While the leaf goes over, the new side covers the old one from the left. */
    private fun place(c: Canvas, s: PageArt, now: Side, since: Float, climbed: Float) {
        val new = if (now == Side.NIGHT) s.night else s.day; val old = if (now == Side.NIGHT) s.day else s.night; val k = since / TURN_S
        if (k >= 1f) { c.drawBitmap(new, 0f, 0f, null); drifts(c, s, now, climbed); return }
        val x = layout.w * k * (2 - k)
        c.drawBitmap(old, 0f, 0f, null); drifts(c, s, now.other, climbed)
        c.save(); c.clipRect(0f, 0f, x, layout.h.toFloat()); c.drawBitmap(new, 0f, 0f, null); drifts(c, s, now, climbed); c.restore()
        // The leaf itself, on its way.
        val fold = layout.w * 0.10f * sin(k * PI.toFloat()); flat.color = 0x38180C30; c.drawRect(x, 0f, x + fold * 1.7f, layout.h.toFloat(), flat); flat.color = Palette.CREAM; c.drawRect(x - fold * 0.3f, 0f, x + fold, layout.h.toFloat(), flat); flat.color = 0xFFE7D9C2.toInt(); c.drawRect(x + fold * 0.7f, 0f, x + fold, layout.h.toFloat(), flat)
    }

    private fun drifts(c: Canvas, s: PageArt, now: Side, climbed: Float) {
        val l = layout; far.colorFilter = if (now == Side.NIGHT) dusk else null; far.alpha = 135
        for (i in 0 until DRIFTS) {
            val k = dk[i]; val high = l.h * 1.5f; var y = (dy[i] * high + climbed * l.unit * 0.22f * k) % high; y -= l.h * 0.25f
            val w = l.unit * 2.3f * k; val span = l.w + w * 2; val x = (dx[i] * span + time * dp * 7 * (if (i % 2 == 0) 1 else -1) * k + 100 * span) % span - w
            put(c, s.drift[i % 3], x, y + sin(time * 0.8f + i) * 5 * dp, w * (if (i % 2 == 0) 1f else 1f), w * 2 / 3, far)
        }
    }

    /** How far up something stands [since] seconds after its side came up. It pops up a little too far, like a page in a pop-up book. */
    private fun pop(since: Float): Float { val k = min(1f, since / 0.2f); return 1f + 2.2f * (k - 1) * (k - 1) * (k - 1) + 1.2f * (k - 1) * (k - 1) }

    private fun ledge(c: Canvas, s: PageArt, l: Ledge, run: Run) {
        val cam = run.camera; if (l.y < cam - 5f || l.y > cam + 20f) return
        val solid = run.holds(l); val wide = l.half * 2
        val size = if (wide < 1.8f) 0 else if (wide < 2.5f) 1 else 2
        val press = if (l.pressed < 0.3f) -0.16f * sin(l.pressed / 0.3f * PI.toFloat()) else 0f
        if (l.kind == LedgeKind.FINISH) { onPage(c, art.finish, l.x, l.y - 0.325f + press, cam); return }
        val b = if (l.side == Side.BOTH) s.ground[size] else art.sided[l.side.ordinal * 3 + size]
        val kx = (wide + 0.5f) / (Art.WIDTHS[size] + 0.5f)
        val shown = l.side == Side.BOTH || l.side == run.side
        val badge = when (l.kind) { LedgeKind.SWING -> 0; LedgeKind.LIFT -> 1; LedgeKind.TEAR -> 2; LedgeKind.SHUTTER -> 3; else -> -1 }
        when {
            l.gone > 0f || !shown && !solid -> { // only where it was, or will be
                if (l.side != Side.BOTH && l.gone <= 0f) onPage(c, art.flat[l.side.ordinal * 3 + size], l.x, l.y - 0.325f, cam, kx = kx)
                else if (l.gone < 0.8f || l.gone > 0f) onPage(c, b, l.x, l.y - 0.325f, cam, ghost, kx = kx, ky = 0.5f)
            }
            !l.open -> onPage(c, b, l.x, l.y - 0.2f, cam, ghost, kx = kx, ky = 0.25f) // folded shut
            else -> {
                val up = if (l.side == Side.BOTH) 1f else pop(run.sinceFlip)
                val ky = if (l.closing) 0.85f + 0.12f * sin(time * 40f) else up
                if (l.kind == LedgeKind.SPRING) { val k = if (l.pressed < 0.35f) 1f + 0.9f * sin(l.pressed / 0.35f * PI.toFloat()) else 0.8f; onPage(c, art.spring, l.x, l.y - 0.2f - 0.42f, cam, ky = k); onPage(c, b, l.x, l.y - 0.325f + (k - 0.8f) * 0.5f, cam, kx = kx, ky = ky) }
                else onPage(c, b, l.x, l.y - 0.325f + press, cam, kx = kx, ky = ky)
            }
        }
        if (badge >= 0 && l.gone <= 0f) onPage(c, art.badges[badge], l.x + l.half * 0.62f, l.y - 0.3f + press, cam, if (solid) pic else ghost, 0.8f, 0.8f)
    }

    private fun item(c: Canvas, i: Item, run: Run) {
        if (i.taken) return
        val real = run.real(i.side); val p = if (real) pic else ghost; val bob = 0.08f * sin(time * 3f + i.x * 2 + i.y)
        when (i.kind) {
            ItemKind.CONFETTI -> onPage(c, if (i.side == Side.BOTH) art.bits[i.n % 6] else if (i.side == Side.DAY) art.sun else art.moon, i.x, i.y + bob, run.camera, p, turn = 14f * sin(time * 2 + i.y))
            ItemKind.SCRAP -> { val k = if (real) 1.05f + 0.08f * sin(time * 4) else 0.9f; onPage(c, if (i.side == Side.DAY) art.scrapDay else art.scrapNight, i.x, i.y + bob, run.camera, if (real) pic else ghost, k, k, 8f * sin(time * 2)) }
            ItemKind.PLANE -> onPage(c, art.plane, i.x, i.y + bob, run.camera, p, 0.72f, 0.72f, -12f)
            ItemKind.CRANE -> onPage(c, art.crane, i.x, i.y + bob, run.camera, p, 0.85f, 0.85f)
            ItemKind.HEART -> onPage(c, art.heart, i.x, i.y + bob, run.camera, p, 1.1f, 1.1f)
            ItemKind.BUBBLE -> onPage(c, art.bubble, i.x, i.y + bob, run.camera, p)
        }
    }

    private fun foe(c: Canvas, f: Foe, run: Run) {
        if (f.beaten) { if (f.gone < 0.5f) onPage(c, art.foe(f.kind, f.side, 0), f.x, f.y - f.gone * 9f * f.gone * 2, run.camera, kx = f.facing, ky = 0.45f, turn = f.gone * 200) ; return }
        val real = run.real(f.side); val frame = when (f.kind) { FoeKind.PUNCH -> if (f.y > f.baseY + 0.2f) 1 else 0; else -> if ((time * (if (f.kind == FoeKind.SNIP) 8f else 3.5f)).toInt() % 2 == 0) 0 else 1 }
        val up = if (real && f.side != Side.BOTH) pop(run.sinceFlip) else 1f
        onPage(c, art.foe(f.kind, f.side, frame), f.x, f.y, run.camera, if (real) pic else ghost, f.facing, up)
    }

    /** Tuck, his feet at ([x], [y]) in pixels. [turning] runs from 0 to 1 while he turns over with the page. */
    private fun tuck(c: Canvas, s: PageArt, x: Float, y: Float, unit: Float, night: Boolean, up: Boolean, facing: Float, turning: Float, squash: Float, tilt: Float, p: Paint) {
        val k = if (turning < 1f) cos(turning * PI.toFloat()) else 1f; val old = turning < 0.5f
        val b = s.tuck[(if (night != old) 2 else 0) + if (up) 0 else 1]
        c.save(); c.translate(x, y); c.rotate(tilt); c.scale(facing * max(0.08f, abs(k)) * (1 + squash), 1 - squash); val r = unit; at.set(-r, -1.80f * r, r, 0.2f * r); c.drawBitmap(b, null, at, p); c.restore()
    }

    private fun tuck(c: Canvas, s: PageArt, run: Run) {
        val l = layout
        if (run.safe > 0f && !run.over && run.plane <= 0f && (time * 14).toInt() % 3 == 0) return
        var y = run.y; val won = run.over && run.won; if (won) y += abs(sin(time * 5f)) * 1.1f
        val lost = run.over && !run.won
        val squash = if (run.sinceLand < 0.16f) 0.2f * (1 - run.sinceLand / 0.16f) else -min(0.09f, max(0f, run.vy) * 0.006f)
        val tilt = if (lost) run.time * 260f % 360f else (run.vx * 1.1f).coerceIn(-14f, 14f)
        for (o in -1..1) {
            val x = run.x + o * WIDE; if (o != 0 && (x < -1.1f || x > WIDE + 1.1f)) continue
            val px = l.x(x); val py = l.y(y, run.camera)
            if (run.crane) put(c, art.crane, px - run.facing * 1.05f * l.unit, py - (1.75f + 0.12f * sin(time * 5)) * l.unit, 0.95f * l.unit, 0.83f * l.unit)
            if (run.plane > 0f) { c.save(); c.translate(px, py); c.scale(run.facing, 1f); c.rotate(-34f); at.set(-1.5f * l.unit, -0.5f * l.unit, 1.5f * l.unit, l.unit); c.drawBitmap(art.plane, null, at, pic); c.restore() }
            tuck(c, s, px, py, l.unit * 0.88f, run.side == Side.NIGHT, run.vy > 1.5f || won || lost, run.facing, min(1f, run.sinceFlip / 0.18f), squash, tilt, pic)
            if (run.bubble != null) put(c, art.bubble, px, py - 0.7f * l.unit, 2.35f * l.unit, 2.35f * l.unit)
        }
    }

    private fun boss(c: Canvas, s: PageArt, run: Run) {
        val b = run.boss ?: return; val cam = run.camera
        if (b.dives) { // where it's going to land
            val k = 1f + 0.08f * sin(time * 18f); mark.color = 0xFFE5384D.toInt(); mark.strokeWidth = 3.4f * dp
            val px = layout.x(b.toX); val py = layout.y(b.toY, cam); val r = b.r * k * layout.unit; at.set(px - r, py - r, px + r, py + r); c.drawOval(at, mark)
        }
        for (q in run.shots) if (q.live) onPage(c, s.shots[q.side.ordinal], q.x, q.y, cam, if (run.real(q.side)) pic else ghost, turn = q.age * 300)
        val real = run.real(b.side); val hurt = b.hurt < 0.45f || b.mood == Boss.Mood.BEATEN; val i = (if (b.side == Side.NIGHT) 2 else 0) + if (hurt || b.mood == Boss.Mood.DIVES) 1 else 0
        val wobble = if (b.mood == Boss.Mood.WARNS) 7f * sin(time * 46f) else if (b.mood == Boss.Mood.BEATEN) b.time * 160f else 4f * sin(time * 2.2f)
        val turn = if (b.turnsSoon) max(0.12f, abs(cos(b.turnIn / 0.75f * PI.toFloat()))) else 1f
        val breath = if (b.mood == Boss.Mood.RESTS) 0.06f * sin(time * 9f) else 0f
        pic.colorFilter = if (b.hurt < 0.12f) white else null
        onPage(c, s.bosses[i], b.x, b.y, cam, if (real) pic else ghost, b.facing * turn * 0.93f, 0.93f * (1 - breath), wobble)
        pic.colorFilter = null
    }

    private fun wind(c: Canvas, run: Run) {
        if (run.wind == 0f) return
        val l = layout; flat.color = 0x9CFFFFFF.toInt(); val d = if (run.wind > 0) 1 else -1
        for (i in 0 until 9) { val k = ((time * (0.5f + 0.07f * (i % 4)) + i * 0.37f) % 1f); val x = if (d > 0) k else 1 - k; val y = ((i * 0.618f) % 1f) * l.h; val len = l.unit * (1.2f + 0.3f * (i % 3)); val px = l.left + x * (WIDE * l.unit + len) - len / 2; c.drawRect(px - len / 2, y, px + len / 2, y + 2.6f * dp, flat) }
    }

    // ---- A page

    fun draw(c: Canvas, run: Run) {
        val s = set ?: return; val l = layout; val cam = run.camera; side = run.side
        place(c, s, run.side, run.sinceFlip, cam)
        c.save()
        if (l.left > 1f) { flat.color = 0x3A180C30; c.drawRect(0f, 0f, l.left, l.h.toFloat(), flat); c.drawRect(l.w - l.left, 0f, l.w.toFloat(), l.h.toFloat(), flat); c.clipRect(l.left, 0f, l.w - l.left, l.h.toFloat()) }
        if (shake > 0f) c.translate(sin(time * 61f) * shake * 5 * dp, cos(time * 53f) * shake * 4 * dp)
        wind(c, run)
        if (run.page.endless && best > 5) { val y = l.y(best.toFloat(), cam); if (y > 0 && y < l.h) { mark.color = Palette.GOLD; mark.strokeWidth = 3 * dp; c.drawLine(l.left, y, l.w - l.left, y, mark); say(c, bestText, l.x(1.4f), y - 6 * dp, 18 * dp, Palette.GOLD) } }
        for (i in run.ledgeFrom until run.ledgeTo) ledge(c, s, run.ledges[i], run)
        for (i in run.itemFrom until run.itemTo) item(c, run.items[i], run)
        for (i in run.foeFrom until run.foeTo) { val f = run.foes[i]; if (f.y > cam - 3f && f.y < cam + 20f) foe(c, f, run) }
        boss(c, s, run)
        tuck(c, s, run)
        s.flood?.let { b -> // its top is a unit down its picture
            val y = l.y(run.danger, cam) - l.unit * (1f + 0.12f * sin(time * 2.4f)); if (y < l.h) {
                val shift = (time * l.unit * (if (run.page.boss?.teeth == true) 3f else 0.7f)) % (WIDE * l.unit); val w = WIDE * l.unit; val h = b.height / PIXELS * l.unit
                val rim = l.unit * 0.16f // a dark one just behind, so that pale snow shows up on a pale page
                for (i in 0..1) { at.set(l.left - shift + i * w, y - rim, l.left - shift + i * w + w + 1, y - rim + h); c.drawBitmap(b, null, at, shade) }
                for (i in 0..1) { at.set(l.left - shift + i * w, y, l.left - shift + i * w + w + 1, y + h); c.drawBitmap(b, null, at, pic) }
                if (y + h < l.h) { flat.color = FLOOR[s.chapter.ordinal]; if (run.page.boss?.teeth == true) flat.color = 0xFF4C5470.toInt(); c.drawRect(l.left, y + h - 2, l.w - l.left, l.h.toFloat(), flat) }
            }
        }
        bits.draw(c, l, cam)
        c.restore()
        if (l.left > 6 * dp) { // the torn sides of the page
            val w = art.edge.width / PIXELS * 60 * dp; val h = art.edge.height / PIXELS * 60 * dp; var y = (cam * l.unit) % h - h
            while (y < l.h) { at.set(l.left - w, y, l.left, y + h + 1); c.save(); c.translate(at.centerX() * 2, 0f); c.scale(-1f, 1f); c.drawBitmap(art.edge, null, at, pic); c.restore(); at.offset(l.w - 2 * l.left + w, 0f); c.drawBitmap(art.edge, null, at, pic); y += h }
        }
        hud(c, run)
    }

    // ---- What the player needs to know

    private var heightFor = -1; private var height = ""; private var bestText = ""

    private fun say(c: Canvas, s: String, x: Float, y: Float, size: Float, colour: Int) {
        text.textSize = size; text.style = Paint.Style.STROKE; text.strokeWidth = size * 0.22f; text.strokeJoin = Paint.Join.BEVEL; text.color = Palette.CREAM; c.drawText(s, x, y, text)
        text.style = Paint.Style.FILL; text.color = colour; c.drawText(s, x, y, text)
    }

    private fun hud(c: Canvas, run: Run) {
        val l = layout; val mid = l.safeLeft + (l.left - l.safeLeft) / 2; val size = (if (l.beside) min(38 * dp, (l.left - l.safeLeft) / 5.2f) else if (l.w >= 600 * dp) 42 * dp else 30 * dp)
        // Hearts, then the gold scraps.
        val row = size * 1.02f; val x0 = if (l.beside) mid - (min(run.whole, 4) - 1) * row / 2 else l.safeLeft + 12 * dp + size / 2; val top = 14 * dp + size / 2
        for (i in 0 until run.whole) { val k = if (bump > 0f && i == run.hearts - 1) 1f + 0.35f * bump else 1f; put(c, if (i < run.hearts) art.heart else art.noHeart, x0 + i % 4 * row, top + i / 4 * row, size * 1.12f * k, size * 1.12f * k) }
        val second = top + size * 1.25f + (run.whole - 1) / 4 * row
        if (run.page.endless) {
            val h = run.high.toInt(); if (h != heightFor) { heightFor = h; height = h.toString() }
            if (l.beside) say(c, height, mid, second + size * 0.9f, size * 1.5f, Palette.INK) else say(c, height, l.w / 2f, top + size * 0.45f, size * 1.3f, Palette.INK)
        } else if (run.page.boss == null) for (i in 0..2) { val got = run.scraps shr i and 1 == 1; put(c, art.scrapDay, (if (l.beside) mid - row else x0) + i * row, second, size * 1.1f, size * 1.1f, if (got) pic else ghost) }
        run.boss?.let { b -> if (b.whole > 0 && b.mood != Boss.Mood.BEATEN) { // its hits
            val w = 5.4f * l.unit; val x = l.w / 2f - w / 2; val y = if (l.beside) 12 * dp else 74 * dp; val hh = 13 * dp; flat.color = 0x60180C30; c.drawRect(x - 2 * dp, y, x + w + 4 * dp, y + hh + 6 * dp, flat); flat.color = Palette.CREAM; c.drawRect(x - 3 * dp, y - 3 * dp, x + w + 3 * dp, y + hh + 3 * dp, flat)
            for (i in 0 until b.whole) { flat.color = if (i < b.hits) 0xFFE5384D.toInt() else 0x302A1B47; c.drawRect(x + w * i / b.whole + dp, y, x + w * (i + 1) / b.whole - dp, y + hh, flat) }
        } }
        if (!run.page.endless && run.boss == null) ribbon(c, run)
        corner(c, run)
        hint?.let { h -> if (hintAt < HINT_S) banner(c, h, l.h * (if (l.beside) 0.24f else 0.27f), min(1f, hintAt * 5) * min(1f, (HINT_S - hintAt) * 4)) }
    }

    /** How far up the page Tuck is. */
    private fun ribbon(c: Canvas, run: Run) {
        val l = layout; val x = if (l.beside) l.left - 20 * dp else l.w - l.safeRight - 9 * dp; val y1 = l.h * (if (l.beside) 0.92f else 0.80f); val y0 = l.h * (if (l.beside) 0.30f else 0.20f); val k = (run.high / run.page.long).coerceIn(0f, 1f)
        flat.color = 0x48180C30; c.drawRect(x - 3.5f * dp, y0, x + 3.5f * dp, y1, flat); flat.color = Palette.GOLD; c.drawRect(x - 3.5f * dp, y1 + (y0 - y1) * k, x + 3.5f * dp, y1, flat)
        flat.color = Palette.CREAM; c.drawCircle(x, y1 + (y0 - y1) * k, 9 * dp, flat); flat.color = 0xFF5CC252.toInt(); c.drawCircle(x, y1 + (y0 - y1) * k, 6.5f * dp, flat)
        flat.color = if (run.page.rise > 0f) 0xFFE5384D.toInt() else 0; if (flat.color != 0) { val d = (run.danger / run.page.long).coerceIn(0f, 1f); c.drawRect(x - 7 * dp, y1 + (y0 - y1) * d - 2 * dp, x + 7 * dp, y1 + (y0 - y1) * d + 2 * dp, flat) }
    }

    /** The corner of the page, turned up to show what's on the other side. It shakes when the page is about to turn by itself. */
    private fun corner(c: Canvas, run: Run) {
        val l = layout; val soon = run.turnIn < Run.TURN_WARN_S; val r = l.cornerR * (if (soon) 1.12f + 0.1f * sin(time * 40f) else if (run.sinceFlip < 0.15f) 0.88f else 1f)
        flat.color = 0x40180C30; c.drawCircle(l.cornerX + 2 * dp, l.cornerY + 5 * dp, r, flat); flat.color = Palette.CREAM; c.drawCircle(l.cornerX, l.cornerY, r, flat)
        flat.color = if (run.side == Side.DAY) Palette.NIGHT else Palette.DAY; c.drawCircle(l.cornerX, l.cornerY, r * 0.88f, flat)
        put(c, if (run.side == Side.DAY) art.moon else art.sun, l.cornerX, l.cornerY, r * 1.5f, r * 1.5f)
    }

    private fun banner(c: Canvas, s: String, y: Float, k: Float) {
        val l = layout; text.textSize = 25 * dp; var w = text.measureText(s) / 2 + 22 * dp; val most = l.w / 2f - 6 * dp; if (w > most) { text.textSize *= (most - 14 * dp) / (w - 14 * dp); w = most }
        val h = 25 * dp * k; val x = l.w / 2f
        strip.rewind(); strip.moveTo(x - w, y - h); strip.lineTo(x, y - h * 0.94f); strip.lineTo(x + w, y - h * 1.04f); strip.lineTo(x + w - 9 * dp, y); strip.lineTo(x + w, y + h); strip.lineTo(x, y + h * 0.95f); strip.lineTo(x - w, y + h * 1.03f); strip.lineTo(x - w + 9 * dp, y); strip.close()
        c.save(); c.translate(2 * dp, 5 * dp); flat.color = 0x50180C30; c.drawPath(strip, flat); c.restore(); flat.color = 0xFFF2603A.toInt(); c.drawPath(strip, flat)
        if (k > 0.7f) { text.color = Palette.WHITE; text.style = Paint.Style.FILL; c.drawText(s, x, y + text.textSize * 0.34f, text) }
    }

    // ---- The first screen

    /** Tuck leaps from ledge to ledge, and the page turns under him each time. */
    fun drawTitle(c: Canvas) {
        val s = set ?: return; val l = layout; val upright = l.h > l.w; val beat = 1.15f; val n = (time / beat).toInt(); val k = time / beat - n; val night = n / 2 % 2 == 1
        val since = if (n % 2 == 0 && n > 0) k * beat else 1f
        place(c, s, if (night) Side.NIGHT else Side.DAY, since, time * 0.8f)
        val u = if (upright) l.w / 9.5f else l.h / 8.5f; val mx = if (upright) l.w * 0.5f else l.w * 0.755f; val base = if (upright) l.h * 0.47f else l.h * 0.80f; val reach = u * 1.75f; val dir = if (n % 2 == 0) 1f else -1f
        for (q in 0..1) { // one ledge a side
            val here = (q == 1) == night; val b = if (here) art.sided[q * 3 + 1] else art.flat[q * 3 + 1]; val y = base - (if (q == 1) u * 0.9f else 0f); val w = b.width / PIXELS * u; val h = b.height / PIXELS * u; for (o in 0..1) put(c, b, mx + (if ((q + o) % 2 == 0) -reach else reach), y + u * 0.325f, w, h * (if (here) pop(since) else 1f), if (o == 0 || here) pic else ghost) }
        val y0 = base - (if (night) u * 0.9f else 0f); val high = 4 * k * (1 - k) * u * 3f
        tuck(c, s, mx - dir * reach + dir * reach * 2 * k, y0 - high, u * 1.35f, night, k < 0.5f, dir, min(1f, since / 0.18f), if (k < 0.12f) 0.2f * (1 - k / 0.12f) else 0f, dir * 8f * (1 - 2 * k), pic)
    }

    private companion object {
        val CRISPS = Array(100) { if (it < 2) "Crisp!" else "Crisp x$it" }
        val FLOOR = intArrayOf(0xFF62BFDC.toInt(), 0xFF62BFDC.toInt(), 0xFF3A5A3C.toInt(), 0xFF211A3E.toInt(), 0xFFFFFFFF.toInt(), 0xFF4C5470.toInt())
        val HINTS = mapOf(
            0 to "Slide to steer", 1 to "Tap to turn the page", 2 to "Springs throw you high", 3 to "Jump on the clips", 5 to "Don't land on the pins", 7 to "Turn just before you land", 9 to "Land on Sir Staple when he's your side up",
            10 to "These ledges swing", 11 to "Ride the bubbles", 12 to "Dodge the ink", 14 to "The tide is rising!", 20 to "These ledges tear", 21 to "Mind the wind", 22 to "Jump on the scissors", 27 to "Brambles are growing!",
            30 to "Ledges open and shut", 31 to "Punches jump", 40 to "These go up and down", 41 to "Bounce on the rubbers", 42 to "Climb! Here comes the snow", 50 to "Now the page turns by itself", 59 to "The Great Shredder is awake",
        )
    }
}
