package io.github.realmrlogan.skiddlefrost.scene

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import io.github.realmrlogan.skiddlefrost.Fonts
import io.github.realmrlogan.skiddlefrost.Palette
import io.github.realmrlogan.skiddlefrost.fade
import io.github.realmrlogan.gamekit.starPath
import io.github.realmrlogan.skiddlefrost.play.Body
import io.github.realmrlogan.skiddlefrost.play.Event
import io.github.realmrlogan.skiddlefrost.play.Guide
import io.github.realmrlogan.skiddlefrost.play.Hat
import io.github.realmrlogan.skiddlefrost.play.Ink
import io.github.realmrlogan.skiddlefrost.play.MOST_LINES
import io.github.realmrlogan.skiddlefrost.play.Run
import io.github.realmrlogan.skiddlefrost.play.Thing
import io.github.realmrlogan.skiddlefrost.play.ThingKind
import io.github.realmrlogan.skiddlefrost.play.What
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

private const val TAIL = 7               // the long end of the hat, in this many links
private const val LINK = 0.30f           // each this long
private const val FREE_VIEW = 26f        // units from top to bottom on the big pane, at first
private const val DASH_VIEW = 25f        // and in the endless run
private const val CLOSEST = 14f
private const val FARTHEST = 95f
private const val RIDE_ZOOM = 1.28f      // a ride is seen from a little closer
private const val HINT_S = 5.5f

/** Draws the game: what is outside, the frost, the lines that let it through, Teasel, and what the player needs to know. */
class Scene(private val art: Art, val dp: Float) {
    private val pic = Paint(Paint.FILTER_BITMAP_FLAG); private val dim = Paint(Paint.FILTER_BITMAP_FLAG); private val flat = Paint(Paint.ANTI_ALIAS_FLAG)
    private val line = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND }
    /** Lets the view through. */
    private val clear = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply { style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND }
    private val hole = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val pale = Paint(Paint.FILTER_BITMAP_FLAG); private val frost = Paint(Paint.FILTER_BITMAP_FLAG).apply { shader = art.frost }
    private val text = Paint(Paint.ANTI_ALIAS_FLAG).apply { typeface = Fonts.display; textAlign = Paint.Align.CENTER }
    private val at = RectF(); private val path = Path(); private val m = Matrix()
    val bits = Bits(arrayOf(art.flake, art.star, art.star, art.drop, art.star))

    private var set: PlaceArt? = null; private var outfit: Outfit? = null
    val ready get() = set != null && outfit != null
    var glassLeft = 0f; private set
    var glassRight = 1f; private set
    var glassTop = 0f; private set
    var glassBottom = 1f; private set
    private val midX get() = (glassLeft + glassRight) / 2
    private var midY = 0f

    /** Pixels to a unit, and the middle of what's seen. */
    var unit = 1f; private set
    var camX = 0f; private set
    var camY = 0f; private set
    fun sx(x: Float) = midX + (x - camX) * unit
    fun sy(y: Float) = midY + (y - camY) * unit
    fun wx(px: Float) = camX + (px - midX) / unit
    fun wy(py: Float) = camY + (py - midY) / unit
    private var fit = 1f; private var fresh = true
    /** Where the player has moved the window to: the middle, and how much closer than the whole of it. */
    private var lookX = 0f; private var lookY = 0f; private var closer = 1f

    private var time = 0f; private var shake = 0f; private var bump = 0f; private var after = 0f; private var squash = 0f; private var lean = 0f; private var blink = 0f
    private val tx = FloatArray(TAIL); private val ty = FloatArray(TAIL); private val ox = FloatArray(TAIL); private val oy = FloatArray(TAIL); private var limp = true
    /** Shows the way that is sure to work. */
    var guide: List<Guide>? = null
    var hint: String? = null; private var hintAt = 0f
    private var first = ""; private var second = ""
    /** In two halves, for a window too narrow for all of it. */
    fun say(s: String) { hint = s; hintAt = 0f; val at = s.indices.filter { s[it] == ' ' }.minByOrNull { abs(it - s.length / 2) } ?: s.length; first = s.take(at); second = s.drop(at + 1) }

    fun use(s: PlaceArt, o: Outfit) {
        set = s; outfit = o; glassLeft = s.frame.left.toFloat(); glassTop = s.frame.top.toFloat(); glassRight = (s.w - s.frame.right).toFloat(); glassBottom = (s.h - s.frame.bottom).toFloat(); clear.shader = s.clear; hole.shader = s.clear; pale.shader = s.pale; fresh = true
    }

    fun reset(run: Run?) { bits.clear(); shake = 0f; bump = 0f; after = 0f; fresh = true; limp = true; guide = null; hint = null; closer = 1f; if (run != null) { lookX = if (run.free) Float.NaN else run.level.w / 2; lookY = if (run.free) run.startY + 7f else run.level.h / 2 } }

    // ---- The player looks about

    /** Two fingers moved by ([dx], [dy]) pixels and spread by [k], around a point on the screen. */
    fun pinch(run: Run, dx: Float, dy: Float, k: Float, px: Float, py: Float) {
        if (run.endless || run.riding && !run.free) return
        val was = fit * closer; val u = (was * k).coerceIn(if (run.free) (glassBottom - glassTop) / FARTHEST else fit, (glassBottom - glassTop) / CLOSEST * if (run.free) 1f else 0.9f); closer = u / fit
        val ax = lookX + (px - midX) / was; val ay = lookY + (py - midY) / was
        lookX = ax - (px + dx - midX) / u; lookY = ay - (py + dy - midY) / u; hold(run); if (!run.riding) { camX = lookX; camY = lookY; unit = u }
    }
    private fun hold(run: Run) {
        val u = fit * closer; val halfW = (glassRight - glassLeft) / 2 / u; val halfH = (glassBottom - glassTop) / 2 / u; val l = run.level
        lookX = if (halfW * 2 >= l.w) l.w / 2 else lookX.coerceIn(halfW, l.w - halfW); lookY = if (halfH * 2 >= l.h) l.h / 2 else lookY.coerceIn(halfH, l.h - halfH)
    }

    private fun look(dt: Float, run: Run) {
        val gw = glassRight - glassLeft; val gh = glassBottom - glassTop; val bar = if (run.free) 0f else 38 * dp; midY = (glassTop + bar + glassBottom) / 2
        var u: Float; var x: Float; var y: Float; val k = if (fresh) 1f else min(1f, dt * 5f)
        if (run.endless) { u = min(gh / DASH_VIEW, gw / 22f); x = run.x + gw / u * 0.24f; y = run.y + 3f }
        else {
            fit = if (run.free) min(gh / FREE_VIEW, gw / 30f) else min(gw / run.level.w, (gh - bar) / run.level.h); if (lookX.isNaN()) lookX = run.startX - 5f + gw / 2 / (fit * closer); if (fresh) hold(run)
            if (run.riding) { u = if (run.free) fit * closer.coerceIn(0.5f, 1.6f) else fit * if (run.level.index < 0) 1f else max(closer, RIDE_ZOOM); x = run.x + if (run.free) run.vx * 0.25f else 0f; y = run.y; val hw = gw / 2 / u; val hh = (gh - bar) / 2 / u; if (!run.free) { x = if (hw * 2 >= run.level.w) run.level.w / 2 else x.coerceIn(hw, run.level.w - hw); y = if (hh * 2 >= run.level.h) run.level.h / 2 else y.coerceIn(hh, run.level.h - hh) } }
            else { u = fit * closer; x = lookX; y = lookY }
        }
        // It keeps up with a fast sled, and glides home after a ride.
        unit += (u - unit) * (if (fresh) 1f else min(1f, dt * 3f)); camX += (x - camX) * k; camY += (y - camY) * k; fresh = false
        if (run.endless || run.free && run.riding) { camX = camX.coerceIn(x - gw / unit * 0.2f, x + gw / unit * 0.2f); camY = camY.coerceIn(y - gh / unit * 0.25f, y + gh / unit * 0.25f) }
    }

    // ---- Time

    fun step(dt: Float, run: Run) {
        time += dt; hintAt += dt; blink -= dt; shake = max(0f, shake - dt * 2.4f); bump = max(0f, bump - dt * 3f); squash = max(0f, squash - dt * 5f)
        after = if (run.over) after + dt else 0f
        look(dt, run); bits.step(dt); tail(dt, run)
        val s = run.sled; if (run.riding && !run.tumbled && s.touching && (s.pushing || abs(s.vx) > 3f) && bits.chance((if (s.pushing) 0.4f else min(0.8f, s.speed * 0.035f)) * dt * 60)) bits.spray(s.x - 0.9f * cos(s.a) * (if (s.vx > 0) 1 else -1), s.y + 0.4f - 0.9f * sin(s.a) * (if (s.vx > 0) 1 else -1), s.vx, if (s.zipping) Bits.GOLD else Bits.SNOW)
    }

    /** The end of the hat streams behind. */
    private fun tail(dt: Float, run: Run) {
        val b = if (run.tumbled) run.ball else run.sled; val c = cos(b.a); val s = sin(b.a); val hx = if (run.tumbled) 0f else HAT_X - 0.30f; val hy = if (run.tumbled) -0.5f else HAT_Y - 0.42f; val x = b.x + hx * c - hy * s; val y = b.y + hx * s + hy * c
        if (limp || abs(x - tx[0]) + abs(y - ty[0]) > 5f) { for (i in 0 until TAIL) { tx[i] = x - i * LINK * 0.8f; ty[i] = y + i * LINK * 0.5f; ox[i] = tx[i]; oy[i] = ty[i] }; limp = false }
        val h = min(dt, 1 / 30f)
        for (i in 1 until TAIL) { val vx = (tx[i] - ox[i]) * 0.90f; val vy = (ty[i] - oy[i]) * 0.90f; ox[i] = tx[i]; oy[i] = ty[i]; tx[i] += vx + sin(time * 9 + i) * 0.4f * h * h * 60; ty[i] += vy + 11f * h * h }
        tx[0] = x; ty[0] = y
        for (round in 0..3) for (i in 1 until TAIL) { val dx = tx[i] - tx[i - 1]; val dy = ty[i] - ty[i - 1]; val d = max(0.001f, sqrt(dx * dx + dy * dy)); val k = (d - LINK) / d; if (i == 1) { tx[i] -= dx * k; ty[i] -= dy * k } else { tx[i] -= dx * k * 0.5f; ty[i] -= dy * k * 0.5f; tx[i - 1] += dx * k * 0.5f; ty[i - 1] += dy * k * 0.5f } }
    }

    fun see(e: Event) {
        when (e.what) {
            What.LAND -> { squash = min(1f, e.n / 10f); if (e.n > 4) bits.burst(e.x, e.y + 0.6f, 5 + e.n / 2, 5f, Bits.SNOW, 0.4f) }
            What.MALLOW -> { bits.burst(e.x, e.y, 9, 6f, Bits.PINK, 0.42f); bump = 1f }
            What.CUP, What.BOUNCE -> { squash = 1f; bits.burst(e.x, e.y + 0.5f, 7, 6f, Bits.PINK, 0.4f); if (e.what == What.CUP) bits.say(e.x, e.y - 1.5f, "Boing!", 0xFFD2432A.toInt()) }
            What.ZIP -> bits.burst(e.x, e.y + 0.5f, 6, 6f, Bits.GOLD, 0.4f)
            What.TUMBLE -> { shake = 0.8f; bits.burst(e.x, e.y, 18, 8f, Bits.SNOW, 0.6f); bits.say(e.x, e.y - 1.5f, "Oops!", Palette.INK) }
            What.BELL -> { bits.burst(e.x, e.y, 14, 8f, Bits.GOLD, 0.6f); bits.say(e.x, e.y - 1.5f, "Ding!", 0xFFB9641A.toInt()) }
            What.HOLE -> { bits.burst(e.x, e.y, 14, 7f, Bits.BLUE, 0.6f); limp = true }
            What.FLIP -> bits.say(e.x, e.y - 2f, if (e.n > 1) "Double flip!" else "Flip!", Palette.RED)
            What.AIR -> bits.say(e.x, e.y - 2f, "Big air!", 0xFF2F6FC4.toInt())
            What.WON -> { bits.burst(e.x, e.y - 0.5f, 46, 11f, Bits.GOLD, 0.8f); bits.burst(e.x, e.y - 0.5f, 26, 9f, Bits.PINK, 0.6f); bump = 1f }
            What.THAW_NEAR -> bits.say(e.x + 2f, e.y - 3f, "Hurry!", Palette.WARM)
            else -> Unit
        }
    }
    /** The finger has drawn as far as here. */
    fun drew(x: Float, y: Float, dt: Float) { if (bits.chance(dt * 7)) bits.drip(x, y + 0.2f) }

    // ---- Pieces

    /** A picture at its own size, times [k], with its middle at ([x], [y]). */
    private fun put(c: Canvas, b: Bitmap, x: Float, y: Float, k: Float = 1f, turn: Float = 0f, p: Paint = pic) {
        val z = unit / PIXELS * k * 0.5f; val px = sx(x); val py = sy(y); if (px + b.width < glassLeft || px - b.width > glassRight) return
        at.set(px - b.width * z, py - b.height * z, px + b.width * z, py + b.height * z)
        if (turn == 0f) { c.drawBitmap(b, null, at, p); return }
        c.save(); c.rotate(turn, px, py); c.drawBitmap(b, null, at, p); c.restore()
    }

    // The lines in sight, four numbers each, one list for each kind.
    private val lists = Array(4) { FloatArray(0) }; private val many = IntArray(4)
    private fun gather(run: Run) {
        val pane = run.pane; if (lists[0].size < pane.most * 4) { val big = if (run.free) MOST_LINES * 4 else pane.most * 4; for (i in lists.indices) lists[i] = FloatArray(big) }
        many.fill(0); pane.near(wx(glassLeft) - 1, wy(glassTop) - 1, wx(glassRight) + 1, wy(glassBottom) + 1)
        for (k in 0 until pane.hits) { val i = pane.found[k]; val q = pane.ink[i].toInt(); val l = lists[q]; val n = many[q]; l[n] = sx(pane.x0[i]); l[n + 1] = sy(pane.y0[i]); l[n + 2] = sx(pane.x1[i]); l[n + 3] = sy(pane.y1[i]); many[q] = n + 4 }
    }
    private fun all(c: Canvas, wide: Float, colour: Int) { line.strokeWidth = wide * unit; line.color = colour; for (q in 0..3) if (many[q] > 0) c.drawLines(lists[q], 0, many[q], line) }
    private fun some(c: Canvas, ink: Ink, wide: Float, colour: Int) { val q = ink.ordinal; if (many[q] == 0) return; line.strokeWidth = wide * unit; line.color = colour; c.drawLines(lists[q], 0, many[q], line) }

    private fun lines(c: Canvas, run: Run) {
        gather(run)
        all(c, 0.66f, 0xE6FFFFFF.toInt()); all(c, 0.48f, Palette.INK)
        some(c, Ink.ICE, 0.36f, 0xFF8FD4F6.toInt())
        if (many[1] > 0) { clear.strokeWidth = 0.35f * unit; c.drawLines(lists[1], 0, many[1], clear) }
        some(c, Ink.ZIP, 0.35f, Palette.ZIP); some(c, Ink.BOUNCE, 0.36f, Palette.BOUNCE)
        // A shine on ice, sparks that run along a zip line, and beads on a bouncy one: they can be told apart without their colours.
        if (many[0] > 0) { c.save(); c.translate(-0.05f * unit, -0.09f * unit); some(c, Ink.ICE, 0.09f, Palette.WHITE); c.restore() }
        beads(c, Ink.ZIP, 0.17f, 0xFFFFF3B0.toInt(), 3, (time * 9).toInt()); beads(c, Ink.BOUNCE, 0.52f, Palette.BOUNCE, 2, 0); beads(c, Ink.BOUNCE, 0.20f, 0xFFFFE3F1.toInt(), 2, 0)
    }
    private val dots = FloatArray(1200)
    /** Every [every]th piece has a dot where it begins. */
    private fun beads(c: Canvas, ink: Ink, wide: Float, colour: Int, every: Int, shift: Int) {
        val l = lists[ink.ordinal]; var n = 0; var i = 0; val most = many[ink.ordinal]
        while (i < most && n < dots.size - 1) { if ((i / 4 + 1000 * every - shift % every) % every == 0) { dots[n++] = l[i]; dots[n++] = l[i + 1] }; i += 4 }
        if (n > 0) { line.strokeWidth = wide * unit; line.color = colour; c.drawPoints(dots, 0, n, line) }
    }

    /** Where the frost has melted, the glass is clear. */
    private fun warm(c: Canvas, w: List<FloatArray>) {
        if (w.isEmpty()) return
        flat.color = 0xD9FFFFFF.toInt(); for (i in w.indices) { val q = w[i]; if (seen(q)) c.drawCircle(sx(q[0]), sy(q[1]), (q[2] + 0.22f + 0.04f * sin(time * 2 + i)) * unit, flat) }
        for (i in w.indices) { val q = w[i]; if (seen(q)) c.drawCircle(sx(q[0]), sy(q[1]), q[2] * unit, hole) }
    }
    /** The steam of the cocoa clears the whole window. */
    private fun melt(c: Canvas, run: Run) {
        val t = run.things.firstOrNull { it.kind == ThingKind.MUG } ?: return; val r = 2f + after * after * 34f
        if (r > run.level.w * 1.6f) { c.drawRect(glassLeft - 9 * dp, glassTop - 9 * dp, glassRight + 9 * dp, glassBottom + 9 * dp, hole); return }
        flat.color = 0xD9FFFFFF.toInt(); c.drawCircle(sx(t.x), sy(t.y), (r + 0.5f) * unit, flat); c.drawCircle(sx(t.x), sy(t.y), r * unit, hole)
    }
    private fun seen(q: FloatArray) = sx(q[0] + q[2]) > glassLeft && sx(q[0] - q[2]) < glassRight

    private val steps = FloatArray(800)
    private fun guide(c: Canvas, g: List<Guide>) {
        for (i in g.indices) { val p = g[i].points; var n = 0; var k = (time * 6).toInt() % 3 * 2; while (k < p.size - 1 && n < steps.size - 1) { steps[n++] = sx(p[k]); steps[n++] = sy(p[k + 1]); k += 6 }
            line.strokeWidth = 0.52f * unit; line.color = Palette.WHITE; c.drawPoints(steps, 0, n, line); line.strokeWidth = 0.32f * unit; line.color = when (g[i].ink) { Ink.ZIP -> Palette.ZIP; Ink.BOUNCE -> Palette.BOUNCE; else -> 0xFF3F86DA.toInt() }; c.drawPoints(steps, 0, n, line) }
    }

    private fun drafts(c: Canvas, t: Thing) {
        val l = sx(t.x); val r = sx(t.x + t.x2); val top = sy(t.y); val low = sy(t.y + t.y2); flat.color = 0x3A6FC8FF; at.set(l, top, r, low); c.drawRoundRect(at, unit, unit, flat)
        val turn = Math.toDegrees(kotlin.math.atan2(t.b, t.a).toDouble()).toFloat(); val up = abs(t.b) > abs(t.a)
        for (k in 0 until 9) { val q = (time * 0.6f + k * 0.37f) % 1f; val side = (k * 0.618f) % 1f * 0.7f + 0.15f; val go = if ((if (up) t.b else t.a) > 0) q else 1 - q; dim.alpha = (255 * sin(q * PI.toFloat())).toInt(); put(c, art.wisp, t.x + t.x2 * if (up) side else go, t.y + t.y2 * if (up) go else side, 0.9f, turn, dim) }
        dim.alpha = 255
    }

    private fun thing(c: Canvas, t: Thing, run: Run) {
        val since = run.time - t.at; val i = t.x * 0.7f
        when (t.kind) {
            ThingKind.MALLOW -> if (!t.done) put(c, art.mallow, t.x, t.y + 0.10f * sin(time * 3 + i), 1.12f, 7f * sin(time * 2 + i)) else if (since < 0.3f) put(c, art.mallow, t.x, t.y - since * 6, 1.1f + since, since * 500, faded(1 - since / 0.3f))
            ThingKind.MUG -> { for (k in 0..1) { val q = (time * 0.35f + k * 0.5f) % 1f; put(c, art.steam, t.x - 0.3f + k * 0.5f, t.y - 1.0f - q * 1.3f, 0.9f + q * 0.5f, 0f, faded(sin(q * PI.toFloat()) * 0.8f)) }; put(c, art.mug, t.x, t.y + 0.02f, 0.98f + if (run.won) 0.10f * bump else 0f) }
            ThingKind.CUP -> put(c, art.cup, t.x, t.y, 0.95f * if (since < 0.35f) 1f + 0.25f * sin(since / 0.35f * PI.toFloat()) else 1f)
            ThingKind.BURR -> put(c, art.burr, t.x, t.y, 0.95f, 10f * sin(time * 1.6f + i))
            ThingKind.SWING -> { val q = if (run.riding) run.time else 0f; val bx = t.swingX(q); val by = t.swingY(q); line.strokeWidth = 0.22f * unit; line.color = Palette.INK; c.drawLine(sx(t.x), sy(t.y), sx(bx), sy(by), line); line.strokeWidth = 0.10f * unit; line.color = 0xFFC9D6FF.toInt(); c.drawLine(sx(t.x), sy(t.y), sx(bx), sy(by), line); flat.color = Palette.INK; c.drawCircle(sx(t.x), sy(t.y), 0.3f * unit, flat); put(c, art.burr, bx, by, 0.95f, Math.toDegrees(-t.turn(q).toDouble()).toFloat()) }
            ThingKind.BELL -> put(c, art.bell, t.x, t.y, 1.05f, if (t.done) 26f * sin(since * 16) * max(0f, 1 - since / 1.6f) else 4f * sin(time * 2.4f), if (t.done) faded(0.62f) else pic)
            ThingKind.BAR -> bar(c, t, if (t.done) max(0f, 1 - since * 2.5f) else 1f)
            ThingKind.HOLE -> { val k = 1f + 0.03f * sin(time * 4) + if (since < 0.4f) 0.2f * (1 - since / 0.4f) else 0f; put(c, art.hole, t.x, t.y, k); put(c, art.hole2, t.x2, t.y2, k) }
            ThingKind.DRAFT -> Unit
        }
    }
    private fun faded(k: Float): Paint { dim.alpha = (255 * k.coerceIn(0f, 1f)).toInt(); return dim }
    /** A brass rod between two caps, which draws back when the bell rings. */
    private fun bar(c: Canvas, t: Thing, k: Float) {
        val x0 = sx(t.x); val y0 = sy(t.y); val x1 = sx(t.x + (t.x2 - t.x) * k); val y1 = sy(t.y + (t.y2 - t.y) * k)
        if (k > 0.02f) { line.strokeWidth = 0.62f * unit; line.color = Palette.INK; c.drawLine(x0, y0, x1, y1, line); line.strokeWidth = 0.42f * unit; line.color = 0xFFF0A92E.toInt(); c.drawLine(x0, y0, x1, y1, line); c.save(); c.translate(-0.08f * unit, -0.05f * unit); line.strokeWidth = 0.09f * unit; line.color = 0xFFFFF0B8.toInt(); c.drawLine(x0, y0, x1, y1, line); c.restore() }
    }

    private val stripes = FloatArray(TAIL * 4)
    private fun hatTail(c: Canvas, o: Outfit) {
        var n = 0; for (i in 1 until TAIL) { stripes[n++] = sx(tx[i - 1]); stripes[n++] = sy(ty[i - 1]); stripes[n++] = sx(tx[i]); stripes[n++] = sy(ty[i]) }
        line.strokeWidth = 0.44f * unit; line.color = 0xFF3A2238.toInt(); c.drawLines(stripes, 0, n, line)
        val a = HAT_COLOURS[o.hat.ordinal * 2]; val b = HAT_COLOURS[o.hat.ordinal * 2 + 1]; line.strokeWidth = 0.32f * unit
        for (i in 0 until TAIL - 1) { line.color = if (o.hat == Hat.RAINBOW) BOW[i] else if (i % 2 == 0) a else b; c.drawLines(stripes, i * 4, 4, line) }
        put(c, o.bobble, tx[TAIL - 1], ty[TAIL - 1], 0.95f)
    }

    /** A picture that belongs to a body: its point ([px], [py]) sits at ([bx], [by]) of the body. The canvas is there already. */
    private fun part(c: Canvas, b: Bitmap, px: Float, py: Float, bx: Float, by: Float, k: Float) { val z = unit / PIXELS * k; val l = bx * unit - px * z; val t = by * unit - py * z; at.set(l, t, l + b.width * z, t + b.height * z); c.drawBitmap(b, null, at, pic) }

    private fun teasel(c: Canvas, run: Run, o: Outfit) {
        if (run.tumbled) {
            val e = run.empty; c.save(); at(c, e); part(c, o.sled, 130f, 120f, 0.05f, RUNNERS, SLED_K); c.restore()
            hatTail(c, o); val b = run.ball; put(c, art.poses[(if (run.over) Pose.DIZZY else Pose.BALL).ordinal], b.x, b.y - 0.12f, 0.86f, if (run.over) 0f else Math.toDegrees(b.a.toDouble()).toFloat())
            c.save(); c.translate(sx(b.x), sy(b.y - 0.62f)); part(c, o.cap, 80f, 96f, 0f, 0f, HAT_K * 0.8f); c.restore(); return
        }
        if (run.won) { val t = run.things.firstOrNull { it.kind == ThingKind.MUG } ?: return; val hop = abs(sin(after * 6)) * 0.5f; c.save(); c.translate(sx(t.x - 2.0f), sy(t.y + 0.55f - hop)); part(c, art.poses[Pose.CHEER.ordinal], 150f, 236f, 0f, 0.62f, TEASEL_K); c.translate((HAT_X + 0.12f) * unit, (HAT_Y - 0.13f + 0.62f) * unit); c.rotate(-24f); part(c, o.cap, 80f, 96f, 0f, 0f, HAT_K); c.restore(); return }
        hatTail(c, o)
        val s = run.sled; val pose = if (!run.riding) (if ((time * 0.35f) % 1f > 0.86f) Pose.WAIT else Pose.SIT) else if (run.inAir > 0.35f) Pose.AIR else if (s.speed > 13f) Pose.FAST else Pose.SIT
        lean += ((if (pose == Pose.FAST) 0f else (s.vx * 0.25f).coerceIn(-4f, 4f)) - lean) * 0.1f
        c.save(); at(c, s); part(c, o.sled, 130f, 120f, 0.05f, RUNNERS, SLED_K)
        c.translate(SEAT_X * unit, SEAT_Y * unit); val q = squash * 0.14f; c.scale(1 + q, 1 - q); c.rotate(-lean); part(c, art.poses[pose.ordinal], 150f, 222f, 0f, 0f, TEASEL_K)
        val back = if (pose == Pose.FAST) -13f else if (pose == Pose.AIR) 6f else 0f; c.rotate(back); c.translate((HAT_X - SEAT_X) * unit, (HAT_Y - SEAT_Y) * unit); c.rotate(-12f); part(c, o.cap, 80f, 96f, 0f, 0f, HAT_K); c.restore()
    }
    private fun at(c: Canvas, b: Body) { c.translate(sx(b.x), sy(b.y)); c.rotate(Math.toDegrees(b.a.toDouble()).toFloat()) }

    fun draw(c: Canvas, run: Run) {
        val s = set ?: return; val o = outfit ?: return; if (fresh) look(0f, run)
        c.save(); c.clipRect(glassLeft, glassTop, glassRight, glassBottom)
        val far = if (run.free || run.endless) 0.05f else 0.03f; s.aim((camX - if (run.endless || run.free) 0f else run.level.w / 2) * unit * far, ((camY - if (run.endless || run.free) 0f else run.level.h / 2) * unit * far).coerceIn(-s.glassH * 0.04f, s.glassH * 0.04f), m)
        c.drawRect(glassLeft, glassTop, glassRight, glassBottom, pale)
        if (shake > 0f) c.translate(sin(time * 61f) * shake * 4 * dp, cos(time * 53f) * shake * 3 * dp)
        val z = FROST_UNITS * unit / 1024; m.setScale(z, z); m.postTranslate(sx(0f) % (FROST_UNITS * unit), sy(0f) % (FROST_UNITS * unit)); art.frost.setLocalMatrix(m); c.drawRect(glassLeft - 9 * dp, glassTop - 9 * dp, glassRight + 9 * dp, glassBottom + 9 * dp, frost)
        warm(c, run.holes ?: run.level.warm)
        if (run.won && !run.free) melt(c, run)
        val things = run.things; for (i in things.indices) if (things[i].kind == ThingKind.DRAFT) drafts(c, things[i])
        if (!run.riding) guide?.let { guide(c, it) }
        lines(c, run)
        val l = wx(glassLeft) - 12f; val r = wx(glassRight) + 12f; for (i in things.indices) { val t = things[i]; if (t.x > l && t.x < r || t.kind == ThingKind.HOLE) thing(c, t, run) }
        teasel(c, run, o); bits.draw(c, this)
        if (run.endless) thaw(c, run)
        val k = min(glassRight - glassLeft, glassBottom - glassTop) * 0.36f; if (!run.won || run.free) { corner(c, glassLeft, glassTop, k, k); corner(c, glassRight, glassTop, -k * 0.8f, k * 0.8f); corner(c, glassRight, glassBottom, -k * 0.7f, -k * 0.7f) }
        bits.drawWords(c, this); c.restore()
        frame(c, s)
    }

    private fun corner(c: Canvas, x: Float, y: Float, w: Float, h: Float) { c.save(); c.translate(x, y); c.scale(w / art.corner.width, h / art.corner.height); c.drawBitmap(art.corner, 0f, 0f, pic); c.restore() }

    private fun thaw(c: Canvas, run: Run) {
        val x = sx(run.thaw); val near = ((28f - (run.x - run.thaw)) / 20f).coerceIn(0f, 1f); val wide = 9f * unit; if (x < glassLeft - wide * 0.3f) return
        val clear = min(glassRight, x - 1.7f * unit); if (clear > glassLeft) c.drawRect(glassLeft, glassTop, clear, glassBottom, hole)
        at.set(x - wide * 0.63f, glassTop, x + wide * 0.37f, glassBottom); c.drawBitmap(art.thaw, null, at, faded(0.75f + 0.25f * near))
    }

    private fun frame(c: Canvas, s: PlaceArt) {
        c.drawBitmap(s.left, 0f, 0f, null); c.drawBitmap(s.right, glassRight, 0f, null); c.drawBitmap(s.top, glassLeft, 0f, null); c.drawBitmap(s.bottom, glassLeft, glassBottom, null)
        line.strokeWidth = 3 * dp; line.color = Palette.frame(s.place).let { io.github.realmrlogan.skiddlefrost.lift(it, -0.55f) }; c.drawRect(glassLeft, glassTop, glassRight, glassBottom, line)
        line.strokeWidth = 1.5f * dp; line.color = 0x66FFFFFF; c.drawRect(glassLeft - 3 * dp, glassTop - 3 * dp, glassRight + 3 * dp, glassBottom + 3 * dp, line)
    }

    // ---- What the player needs to know

    private var numberFor = 0; private var number = ""

    private fun say(c: Canvas, s: String, x: Float, y: Float, size: Float, colour: Int) {
        text.textSize = size; text.style = Paint.Style.STROKE; text.strokeWidth = size * 0.24f; text.strokeJoin = Paint.Join.ROUND; text.color = Palette.WHITE; c.drawText(s, x, y, text)
        text.style = Paint.Style.FILL; text.color = colour; c.drawText(s, x, y, text)
    }

    fun hud(c: Canvas, run: Run, best: Int) {
        if (!run.free) {
            val size = 27 * dp; val y = glassTop + 23 * dp; val wide = min((glassRight - glassLeft) * 0.42f, 320 * dp); val left = midX - wide / 2 + if (run.endless) 0f else 40 * dp
            // How warm the finger is, with a star at what still wins one.
            val k = run.warmth; at.set(left - 3 * dp, y - 9 * dp, left + wide + 3 * dp, y + 9 * dp); flat.color = Palette.INK; c.drawRoundRect(at, 9 * dp, 9 * dp, flat); at.inset(3 * dp, 3 * dp); flat.color = 0xFFDCE8FA.toInt(); c.drawRoundRect(at, 6 * dp, 6 * dp, flat)
            if (k > 0.01f) { at.right = left + max(12 * dp, wide * k); flat.color = if (k < 0.2f) 0xFF5C8FE0.toInt() else Palette.WARM; c.drawRoundRect(at, 6 * dp, 6 * dp, flat); at.bottom = y - 1 * dp; at.inset(4 * dp, 0f); flat.color = 0x66FFFFFF; c.drawRoundRect(at, 3 * dp, 3 * dp, flat) }
            if (!run.endless) {
                val l = run.level; val notch = left + wide * (1 - l.thrifty / l.warmth); starPath(path, notch, y, 11 * dp); val still = run.used <= l.thrifty; flat.color = if (still) Palette.GOLD else 0xFFB4C0D8.toInt(); c.drawPath(path, flat); line.strokeWidth = 2 * dp; line.color = Palette.INK; c.drawPath(path, line)
                for (i in 0..2) { val got = i < run.mallows; val z = size * if (got && i == run.mallows - 1) 1f + 0.3f * bump else 1f; val x = left - 26 * dp - (2 - i) * size * 0.98f; at.set(x - z / 2, y - z / 2, x + z / 2, y + z / 2); dim.alpha = if (got) 255 else 85; c.drawBitmap(art.mallow, null, at, dim) }
                dim.alpha = 255
            } else {
                val f = run.far.toInt(); if (f < numberFor || f >= numberFor + 5 || run.over && f != numberFor || number.isEmpty()) { numberFor = f; number = f.toString() }
                say(c, number, midX, y + 44 * dp, 34 * dp, if (f > best && best > 0) Palette.RED else Palette.INK)
            }
        }
        hint?.let { q -> if (hintAt < HINT_S && !run.over) banner(c, q, glassBottom - 44 * dp, min(1f, hintAt * 5) * min(1f, (HINT_S - hintAt) * 4)) }
    }

    private fun banner(c: Canvas, s: String, y: Float, k: Float) {
        text.textSize = 23 * dp; text.style = Paint.Style.FILL; var half = text.measureText(s) / 2 + 22 * dp; val most = (glassRight - glassLeft) / 2 - 8 * dp; val two = half > most
        if (two) { val wide = max(text.measureText(first), text.measureText(second)) / 2 + 20 * dp; if (wide > most) text.textSize *= most / wide; half = min(wide, most) }
        val round = 24 * dp * k; val tall = if (two) 34 * dp * k else round; at.set(midX - half, y - tall, midX + half, y + tall); flat.color = Palette.INK; c.drawRoundRect(at, round, round, flat); at.inset(3 * dp, 3 * dp * k); flat.color = Palette.WHITE; c.drawRoundRect(at, round, round, flat)
        if (k > 0.7f) { text.color = Palette.INK; if (two) { c.drawText(first, midX, y - text.textSize * 0.2f, text); c.drawText(second, midX, y + text.textSize * 0.9f, text) } else c.drawText(s, midX, y + text.textSize * 0.34f, text) }
    }

    companion object {
        // Where Teasel sits on the sled, in units from its middle, and how big everything is. The numbers of the pictures are in tools/art/teasel.py.
        private const val RUNNERS = 0.42f; private const val SLED_K = 0.92f; private const val SEAT_X = -0.12f; private const val SEAT_Y = 0.17f; private const val TEASEL_K = 0.80f
        private const val HAT_K = TEASEL_K * 0.74f; private const val HAT_X = SEAT_X + 6 * TEASEL_K / PIXELS; private const val HAT_Y = SEAT_Y - 172 * TEASEL_K / PIXELS
        /** Two for each hat, as in tools/art/teasel.py. */
        private val HAT_COLOURS = longArrayOf(0xFFE8354F, 0xFFFFD9DC, 0xFF2F9E62, 0xFFEAF7C9, 0xFFFFB52E, 0xFFA8541A, 0xFFFFFFFF, 0xFFE63A4E, 0xFF2F8FE0, 0xFFA7F0F2, 0xFF8A4BC4, 0xFFFFC861, 0xFFFFD23A, 0xFF40283A, 0xFFD8ECFA, 0xFF7FB1DC, 0xFF2FB58C, 0xFFFF7A3C, 0xFF3B3590, 0xFFFF8FE0, 0xFFFF5A5A, 0xFF4AC6FF, 0xFFFFC52E, 0xFFFFF1B0).let { a -> IntArray(a.size) { a[it].toInt() } }
        private val BOW = intArrayOf(0xFFF4515A.toInt(), 0xFFFF9C3A.toInt(), 0xFFFFD83C.toInt(), 0xFF4FC46A.toInt(), 0xFF3F9FEE.toInt(), 0xFF9A62DC.toInt())
    }
}
