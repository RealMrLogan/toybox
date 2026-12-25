package io.github.realmrlogan.dangledusk.scene

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.Rect
import android.graphics.RectF
import io.github.realmrlogan.dangledusk.Fonts
import io.github.realmrlogan.dangledusk.Icon
import io.github.realmrlogan.dangledusk.Palette
import io.github.realmrlogan.dangledusk.fade
import io.github.realmrlogan.dangledusk.play.*
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/** Where the lamp's handle runs, and how far it goes from the middle to either end. */
const val LAMP_Y = 0.42f
const val LAMP_LONG = 3f
private const val DOTS = 26

/** Draws the theatre: the lit cloth, everybody's shadows on it, and the curtains and boards around. */
class Painter(private val art: Art, val dp: Float) {
    private val pic = Paint(Paint.FILTER_BITMAP_FLAG); private val pale = Paint(Paint.FILTER_BITMAP_FLAG)
    private val shine = Paint(Paint.FILTER_BITMAP_FLAG).apply { xfermode = PorterDuffXfermode(PorterDuff.Mode.ADD) }
    private val flat = Paint(Paint.ANTI_ALIAS_FLAG)
    private val line = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND }
    private val type = Paint(Paint.ANTI_ALIAS_FLAG).apply { typeface = Fonts.display; textAlign = Paint.Align.CENTER }
    private val at = RectF(); private val from = Rect(); private val path = Path(); private val matrix = Matrix(); private val dots = FloatArray(DOTS * 2)
    val bits = Bits(art.scrap)
    private val snips = Icon.SCISSORS.drawable(Palette.CREAM, (26 * dp).toInt())

    private var set: SceneArt? = null
    val ready get() = set != null
    var w = 1; private set
    var h = 1; private set
    /** Pixels to a unit. */
    var unit = 1f; private set
    /** The curtains at the sides, where the buttons are. */
    var wing = 0f; private set
    private var ox = 0f; private var low = 0f; private var camX = 0f
    fun sx(x: Float) = ox + (x - camX) * unit
    fun sy(y: Float) = low - y * unit
    fun ux(px: Float) = (px - ox) / unit + camX
    fun uy(py: Float) = (low - py) / unit

    private var time = 0f; private var shake = 0f; private var glad = 0f; private var gulp = 9f; private var nod = 0f; private var gape = 0f; private var opening = 0f
    private var bossX = 0f; private var bossY = 0f; private var hurt = 0f; private var spin = 0f; private var fanned = -1; private var fannedFor = 0f
    private val gained = FloatArray(3)
    private var best = 0; private var passed = false

    fun use(s: SceneArt, w: Int, h: Int, safe: Float) {
        set = s; this.w = w; this.h = h; val roomy = min(w, h) >= 600 * dp; val side = (if (roomy) 92 else 66) * dp + safe
        unit = if (h > w) w / (WIDE + 0.4f) else min((w - 2 * side) / WIDE, (h - (if (roomy) 26 else 14) * dp) / TALL)
        ox = (w - WIDE * unit) / 2; wing = max(0f, ox); val spare = h - TALL * unit; low = h - spare * 0.42f - 2 * dp
    }
    fun reset(s: Stage?, best: Int) { bits.clear(); gust = 0f; saidScore = -1; saidTouches = -1; shake = 0f; glad = 0f; gulp = 9f; nod = 0f; gape = 0f; opening = 0f; hurt = 0f; camX = 0f; gained.fill(0f); this.best = best; passed = false; fanned = -1; s?.boss?.let { bossX = it.x; bossY = it.y } }

    fun step(dt: Float, s: Stage) {
        time += dt; shake = max(0f, shake - dt * 2.5f); gulp += dt; hurt = max(0f, hurt - dt * 2f); gust = max(0f, gust - dt * 1.5f); opening = min(1f, opening + dt * 2.6f); fannedFor -= dt
        if (s.fed) glad = min(1f, glad + dt * 1.6f)
        for (i in 0..2) if (gained[i] > 0f) gained[i] = max(0f, gained[i] - dt * 1.6f)
        s.boss?.let { b -> val k = if (b.hides) 1f else min(1f, dt * 14); bossX += (b.x - bossX) * k; bossY += (b.y - bossY) * k }
        val p = s.spark; val f = s.level; var wantNod = sin(time * 1.7f) * 2.5f; var wantGape = 0f
        if (s.endless) { val b = s.bodies[0]; camX += (max(0f, b.x - 5.2f) - camX) * min(1f, dt * 5f) }
        else if (s.fed) { wantNod = if (gulp < 1.1f) sin(gulp * 17f) * 7f else 4f + sin(time * 5f) * 4f; wantGape = if (gulp < 1.1f) abs(sin(gulp * 12f)) * 9f else 6f }
        else if (s.lost) { wantNod = -13f + sin(time * 2f) }
        else if (p != null) { val dx = abs(p.x - f.friendX); val dy = p.y - f.friendY; val d = hypot(dx, dy); wantNod += (atan2(dy, dx + 0.6f) * 180 / PI.toFloat() * 0.36f).coerceIn(-14f, 26f); wantGape = ((3.6f - d) / 2.4f).coerceIn(0f, 1f) * 30f }
        val k = min(1f, dt * 11); nod += (wantNod - nod) * k; gape += (wantGape - gape) * min(1f, dt * 18)
        if (p != null && !s.over && abs(p.vx) + abs(p.vy) > 5f) { spin += dt * 34; while (spin > 1f) { spin--; bits.burst(p.x, p.y, 1, 0.8f, Bits.LIGHT, 0.16f, ay = 0f) } }
        for (i in s.parts.indices) { val g = s.parts[i]; if (g is Draught) { wind += dt * 5; if (wind > 1f) { wind = 0f; val a = (time * 7.3f) % 1f - 0.5f; val b = (time * 4.1f) % 1f - 0.5f; bits.burst(g.x + a * g.w * 0.9f, g.y + b * g.h * 0.9f, 1, 0.3f, Bits.WIND, 0.18f, g.ax * 0.45f, g.ay * 0.3f) } } }
        if (s.endless && best > 60 && !passed && s.score > best) { passed = true; bits.say(s.bodies[0].x, 7f, "New best!") }
        bits.step(dt)
    }
    private var wind = 0f
    /** A miss makes the candle flare: 1 just after, down to 0. */
    private var gust = 0f

    fun see(e: Event, s: Stage) {
        when (e.what) {
            What.SNIP -> bits.burst(e.x, e.y, 5, 2f, -1, 0.14f)
            What.CATCH -> bits.burst(e.x, e.y, 8, 3f, 3, 0.18f)
            What.DRUM -> { bits.burst(e.x, e.y, 9, 3.5f, 0, 0.2f); shake = max(shake, 0.25f) }
            What.KNOCK -> bits.burst(e.x, e.y, 3, 2f, 1, 0.14f)
            What.FLY -> { bits.burst(e.x, e.y, 14, 4f, Bits.LIGHT, 0.24f); if (!s.endless) gained[(e.n - 1).coerceIn(0, 2)] = 1f }
            What.PUFF -> { val f = s.parts[e.n] as Fan; fanned = e.n; fannedFor = 0.3f; for (k in 0..11) bits.burst(f.x + f.dx * k * 0.3f, f.y + f.dy * k * 0.3f, 1, 0.8f, Bits.WIND, 0.3f, f.dx * 7f, f.dy * 7f) }
            What.POP -> bits.burst(e.x, e.y, 16, 4f, 6, 0.24f)
            What.FLOAT -> bits.burst(e.x, e.y, 7, 2f, Bits.WIND, 0.2f)
            What.DOOR -> bits.burst(e.x, e.y, 16, 4f, 5, 0.22f)
            What.OUT -> { bits.burst(e.x, e.y, 26, 5f, Bits.LIGHT, 0.24f); shake = 0.6f }
            What.MOTH -> bits.burst(e.x, e.y, 20, 4f, 5, 0.24f)
            What.FED -> { gulp = 0f; bits.burst(e.x, e.y, 60, 9f, -1, 0.3f, ay = 4f) }
            What.BOSS_HIT -> { bits.burst(e.x, e.y, 34, 7f, -1, 0.3f); bits.say(e.x, e.y + 1.6f, if (e.n > 0) "Bonk!" else "Got you!"); shake = 1f; hurt = 1f }
            What.BOSS_SAFE -> bits.burst(e.x, e.y, 8, 3f, 0, 0.18f)
            What.BOSS_BEATEN -> { bits.burst(e.x, e.y, 60, 10f, -1, 0.34f); shake = 1.4f }
            What.MISS -> { bits.burst(e.x, e.y, 12, 3f, Bits.WIND, 0.3f); bits.say(e.x, 1.1f, "Missed!"); gust = 1f }
            else -> Unit
        }
    }

    // ---- Pieces

    /** Puts [s] with its point at (x, y), turned by [turn] degrees, the way angles go on the stage. */
    private fun put(c: Canvas, s: Sprite, x: Float, y: Float, turn: Float = 0f, k: Float = 1f, flip: Boolean = false, p: Paint = pic) {
        val px = sx(x); val py = sy(y); val u = unit * k; if (px < -4 * unit || px > w + 4 * unit) return
        at.set(px + s.x0 * u, py + s.y0 * u, px + (s.x0 + s.wide) * u, py + (s.y0 + s.tall) * u)
        if (turn == 0f && !flip) { c.drawBitmap(s.bitmap, null, at, p); return }
        c.save(); if (turn != 0f) c.rotate(-turn, px, py); if (flip) c.scale(-1f, 1f, px, py); c.drawBitmap(s.bitmap, null, at, p); c.restore()
    }
    private fun glow(c: Canvas, x: Float, y: Float, r: Float, a: Int) { shine.alpha = a.coerceIn(0, 255); val px = sx(x); val py = sy(y); val u = r * unit; at.set(px - u, py - u, px + u, py + u); c.drawBitmap(art.glow, null, at, shine) }

    /** A board or a drum of any length: its two ends, cut from one long picture. */
    private fun plank(c: Canvas, s: Sprite, x: Float, y: Float, long: Float, turn: Float) {
        val b = s.bitmap; val half = (long / 2 + BOARD_R) * unit; val cut = min(b.width / 2, ((long / 2 + BOARD_R) / s.wide * b.width).toInt()); val px = sx(x); val py = sy(y)
        c.save(); c.rotate(-turn, px, py); val top = py + s.y0 * unit; val low = top + s.tall * unit
        from.set(0, 0, cut, b.height); at.set(px - half, top, px, low); c.drawBitmap(b, from, at, pic); from.set(b.width - cut, 0, b.width, b.height); at.set(px, top, px + half, low); c.drawBitmap(b, from, at, pic); c.restore()
    }

    /** Someone who waits, looking at the middle of the stage. The head turns on its pin, and the jaw on the head. */
    fun friend(c: Canvas, f: FriendArt, x: Float, y: Float, flip: Boolean, k: Float = 1f, turn: Float = nod, open: Float = gape) {
        val u = unit * k; c.save(); c.translate(sx(x), sy(y)); if (flip) c.scale(-1f, 1f)
        val hop = if (glad > 0f && gulp > 1.1f) abs(sin(time * 6f)) * 0.12f * u else 0f; c.translate(0f, -hop)
        c.save(); c.rotate(sin(time * 2.1f) * 5f + glad * sin(time * 11f) * 8f, FriendArt.TAIL_X * u, FriendArt.TAIL_Y * u); sheet(c, f.tail, u); c.restore()
        sheet(c, f.body, u)
        c.rotate(-turn, FriendArt.NECK_X * u, FriendArt.NECK_Y * u)
        c.save(); c.rotate(open - 6f, FriendArt.JAW_X * u, FriendArt.JAW_Y * u); sheet(c, f.jaw, u); c.restore()
        sheet(c, f.head, u); c.restore()
    }
    private fun sheet(c: Canvas, s: Sprite, u: Float) { at.set(s.x0 * u, s.y0 * u, (s.x0 + s.wide) * u, (s.y0 + s.tall) * u); c.drawBitmap(s.bitmap, null, at, pic) }

    private fun thread(c: Canvas, s: Strand) {
        line.color = 0xFF2A1218.toInt().fade((255 * (1f - s.gone)).toInt()); line.strokeWidth = unit * 0.085f; path.rewind()
        for (part in 0..1) { val a = if (part == 0) 0 else s.cut; val b = if (part == 0) (if (s.cut == 0) NODES else s.cut) else NODES; if (part == 1 && s.cut == 0) break
            path.moveTo(sx(s.x[a]), sy(s.y[a])); for (i in a + 1 until b) { val mx = (s.x[i] + s.x[i - 1]) / 2; val my = (s.y[i] + s.y[i - 1]) / 2; path.quadTo(sx(s.x[i - 1]), sy(s.y[i - 1]), sx(mx), sy(my)) }; path.lineTo(sx(s.x[b - 1]), sy(s.y[b - 1])) }
        c.drawPath(path, line)
    }
    private fun ring(c: Canvas, x: Float, y: Float, r: Float, colour: Int, turn: Float) {
        for (i in 0 until DOTS) { val a = i * 6.2832f / DOTS + turn; dots[i * 2] = sx(x + cos(a) * r); dots[i * 2 + 1] = sy(y + sin(a) * r) }
        line.color = colour; line.strokeWidth = unit * 0.1f; c.drawPoints(dots, line)
    }

    // ---- The whole picture

    fun draw(c: Canvas, s: Stage) {
        val a = set ?: return; c.save(); if (shake > 0f) c.translate(sin(time * 71f) * shake * 4 * dp, cos(time * 57f) * shake * 3 * dp)
        back(c, a, s)
        for (i in s.parts.indices) behind(c, a, s, i)
        if (s.endless) swing(c, s)
        s.boss?.let { boss(c, a, it) }
        if (!s.endless) seat(c, s, a)
        for (i in s.strands.indices) thread(c, s.strands[i])
        for (i in s.parts.indices) part(c, a, s, i)
        if (!s.endless) flies(c, s)
        for (i in s.bodies.indices) body(c, s, s.bodies[i])
        for (i in s.parts.indices) if (s.parts[i] is Moth) { val beat = ((time * 9 + i).toInt()) and 1; put(c, art.moth[beat], s.mothX[i], s.mothY[i], sin(time * 3 + i) * 10) }
        bits.draw(c, this)
        if (s.lamp0()) lamp(c, s)
        c.restore(); front(c, a); bits.drawWords(c, this); tally(c, s)
        if (opening < 1f) { flat.color = Palette.INK.fade((255 * (1f - opening)).toInt()); c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), flat) }
    }
    private fun Stage.lamp0() = level.lamp

    private fun back(c: Canvas, a: SceneArt, s: Stage) {
        val b = a.cloth; val k = max(w / b.width.toFloat(), h / b.height.toFloat()) * 1.03f; at.set((w - b.width * k) / 2, (h - b.height * k) / 2, (w + b.width * k) / 2, (h + b.height * k) / 2); c.drawBitmap(b, null, at, pic)
        val f = a.far; val wide = max(w + 0.9f * unit, 17.2f * unit); val tall = wide * f.height / f.width; val off = if (s.endless) 0f else s.lamp * 0.3f * unit + sin(time * 0.9f) * 0.03f * unit
        if (s.endless) { val go = (camX * unit * 0.25f) % (wide * 2); for (i in 0..2) { val x = i * wide - go; if (x < w && x + wide > 0) { c.save(); if (i % 2 == 1) c.scale(-1f, 1f, x + wide / 2, 0f); at.set(x, h - tall, x + wide + 1, h.toFloat()); c.drawBitmap(f, null, at, pic); c.restore() } } }
        else { at.set((w - wide) / 2 + off, h - tall, (w + wide) / 2 + off, h.toFloat()); c.drawBitmap(f, null, at, pic) }
        if (glad > 0f) glow(c, s.level.friendX, s.level.friendY, 3f + glad * 9f, (150 * glad).toInt())
    }

    /** What the threads and the spark pass in front of. */
    private fun behind(c: Canvas, a: SceneArt, s: Stage, i: Int) {
        when (val p = s.parts[i]) {
            is Rail -> { line.color = Palette.INK; line.strokeWidth = unit * 0.13f; c.drawLine(sx(p.x), sy(p.y), sx(p.x2), sy(p.y2), line); line.color = 0xFF25A5BD.toInt(); line.strokeWidth = unit * 0.04f; c.drawLine(sx(p.x), sy(p.y), sx(p.x2), sy(p.y2), line); put(c, art.pin, p.x, p.y, 0f, 0.6f); put(c, art.pin, p.x2, p.y2, 0f, 0.6f) }
            is Spool -> if (s.state[i] == 0f) ring(c, p.x, p.y, p.r, 0xB02A1218.toInt(), time * 0.25f)
            is Draught -> { flat.color = 0x16FFFFFF; at.set(sx(p.x - p.w / 2), sy(p.y + p.h / 2), sx(p.x + p.w / 2), sy(p.y - p.h / 2)); c.drawRoundRect(at, unit, unit, flat); streaks(c, p, i) }
            is Door -> glow(c, p.x + p.nx * 0.3f, p.y + p.ny * 0.3f, 1.25f + sin(time * 3f) * 0.08f, 120)
            is Board -> if (p.deep != 0f) reach(c, p.x, p.y, p.deep) 
            is Thorn -> if (p.deep != 0f) reach(c, p.x, p.y, p.deep)
            else -> Unit
        }
    }
    /** How far the shadow of a thing goes with the lamp. */
    private fun reach(c: Canvas, x: Float, y: Float, deep: Float) { line.color = 0x66332052; line.strokeWidth = unit * 0.06f; var k = -1f; while (k < 1f) { c.drawLine(sx(x + deep * k), sy(y), sx(x + deep * (k + 0.05f)), sy(y), line); k += 0.125f } }
    private fun streaks(c: Canvas, p: Draught, seed: Int) {
        val v = hypot(p.ax, p.ay); val dx = p.ax / v; val dy = p.ay / v; line.strokeWidth = unit * 0.05f
        for (i in 0 until 12) {
            val go = (time * (0.35f + v * 0.02f) + i * 0.381f + seed) % 1f; val side = (i * 0.618f % 1f) - 0.5f; val long = abs(dx) * p.w + abs(dy) * p.h; val wide = abs(dy) * p.w + abs(dx) * p.h
            val x = p.x + dx * (go - 0.5f) * long - dy * side * wide * 0.95f; val y = p.y + dy * (go - 0.5f) * long + dx * side * wide * 0.95f; if (abs(x - p.x) > p.w / 2 || abs(y - p.y) > p.h / 2) continue
            line.color = 0xFFFFFF.fade((150 * sin(go * PI.toFloat())).toInt()); c.drawLine(sx(x), sy(y), sx(x + dx * 0.7f), sy(y + dy * 0.7f), line)
        }
    }

    private fun part(c: Canvas, a: SceneArt, s: Stage, i: Int) {
        when (val p = s.parts[i]) {
            is Pin -> put(c, art.pin, p.x, p.y); is Bag -> put(c, art.pin, p.x, p.y, 0f, 0.8f)
            is Rail -> { val x = s.pinX(i); val y = s.pinY(i); if (s.tied(i)) glow(c, x, y, 1.1f + sin(time * 4) * 0.1f, 90); put(c, art.runner, x, y) }
            is Reel -> { val on = s.winding(i) && s.tied(i); if (s.tied(i)) glow(c, p.x, p.y, 1.2f + sin(time * 4) * 0.1f, 90); put(c, art.reel, p.x, p.y, if (on) -time * 260f else 0f) }
            is Spool -> put(c, art.spool, p.x, p.y, if (s.state[i] == 0f) time * 30 else 0f)
            is Board -> { val deep = if (p.deep != 0f) 1 else 0; plank(c, (if (p.bouncy) art.drum else art.board)[deep], s.pinX(i), p.y, p.long, s.angle(i)); if (p.turn != 0f) put(c, art.hub, p.x, p.y, s.angle(i)) }
            is Thorn -> put(c, a.thorn[if (p.deep != 0f) 1 else 0], s.pinX(i), p.y, sin(time * 0.8f + i) * 5, p.r / 0.72f)
            is Fan -> { val on = fanned == i && fannedFor > 0f; put(c, art.fan, p.x, p.y, p.angle + (if (on) sin(fannedFor * 40) * 22 else sin(time * 2 + i) * 3)) }
            is Door -> { val low = min(i, p.pair); var n = 0; for (j in 0 until low) if (s.parts[j] is Door) n++; put(c, art.door[(n / 2) and 1], p.x, p.y, p.angle) }
            is Jelly -> if (s.state[i] == 0f) put(c, art.jelly[(time * 1.6f + i).toInt() and 1], p.x, p.y + sin(time * 1.8f + i) * 0.1f)
            is Moth, is Draught -> Unit
        }
    }

    private fun seat(c: Canvas, s: Stage, a: SceneArt) {
        val f = s.level; val y = f.friendY - 1.3f; put(c, art.perch, f.friendX, y + 0.02f)
        val foot = y - 1.5f; if (foot > -0.4f) { flat.color = Palette.INK; c.drawRect(sx(f.friendX - 0.14f), sy(foot), sx(f.friendX + 0.14f), h.toFloat(), flat) }
        friend(c, a.friend, f.friendX, f.friendY, f.friendX > WIDE / 2)
    }

    private fun flies(c: Canvas, s: Stage) {
        for (i in 0 until s.level.flies.size / 2) if (s.flies shr i and 1 == 0) { val x = s.level.flies[i * 2] + cos(time * 1.3f + i * 2) * 0.07f; val y = s.level.flies[i * 2 + 1] + sin(time * 2.1f + i * 2) * 0.09f; glow(c, x, y, 0.85f + sin(time * 4 + i) * 0.12f, 190); put(c, art.firefly, x, y, sin(time * 1.7f + i) * 9) }
    }

    private fun body(c: Canvas, s: Stage, b: Body) {
        if (!b.live) return
        if (b.bag) { put(c, art.bag, b.x, b.y, (-b.vx * 3f).coerceIn(-30f, 30f)); return }
        if (s.fed) { if (gulp < 0.16f) put(c, art.spark, s.level.friendX, s.level.friendY, 0f, 1f - gulp / 0.16f); return }
        if (s.lost && s.boss == null && !s.endless && s.bodies[0].y > -0.6f && s.bodies[0].y < TALL + 1.5f && s.bodies[0].x in -1.1f..WIDE + 1.1f) { pale.alpha = 120; put(c, art.spark, b.x, b.y, 0f, 0.8f, p = pale); return } // out
        glow(c, b.x, b.y, 1.9f + sin(time * 13f) * 0.08f + sin(time * 7.7f) * 0.06f, 235); put(c, art.spark, b.x, b.y, -b.x * 70)
        val n = Integer.bitCount(s.flies); for (i in 0 until n) { val q = time * 3.4f + i * 6.2832f / n; put(c, art.firefly, b.x + cos(q) * 0.62f, b.y + sin(q) * 0.42f, 0f, 0.55f) }
        if (b.jelly >= 0) put(c, art.jelly[(time * 3).toInt() and 1], b.x, b.y + 0.12f, sin(time * 3) * 5, 1.12f)
    }

    private fun boss(c: Canvas, a: SceneArt, b: Boss) {
        if (b.hides && a.window != null) { val p = b.windows; for (i in 0 until p.size / 2) put(c, a.window, p[i * 2], p[i * 2 + 1]) }
        val dazed = b.dazed > 0f || b.beaten; val art1 = a.bosses[if (dazed) 1 else 0]; val flip = b.way < 0; val x = bossX + if (hurt > 0f) sin(time * 60) * 0.12f * hurt else 0f
        val y = if (b.beaten) bossY - glad * 6f else bossY; val lean = if (dazed) sin(time * 9) * 8 else sin(time * 3.4f) * 3 - b.leap * (1 - b.leap) * 30 * (if (flip) -1 else 1)
        c.save()
        if (b.hides) { c.clipRect(sx(x - 1.05f), 0f, sx(x + 1.05f), sy(bossY - 1f)); if (b.seen > 0f) put(c, art1, x, y - (1 - b.seen) * 2.7f, lean * 0.4f, 0.92f, flip) } else put(c, art1, x, y, lean, 1f, flip)
        c.restore()
        if (b.parasol) (if (b.safe) a.parasol else a.folded)?.let { put(c, it, x + b.way * (if (b.safe) 0.2f else 0.75f), y + (if (b.safe) 1.35f else 0.2f), if (b.safe) sin(time * 3) * 4 else 12f * -b.way) }
        if (!b.beaten && b.seen > 0.5f) { val sx = x + b.way * 1.25f; val sy = y + 0.55f + sin(time * 4) * 0.05f; glow(c, sx, sy, 1.1f, 190); put(c, art.spark, sx, sy, time * 40, 0.72f) }
    }

    private fun lamp(c: Canvas, s: Stage) {
        val y = sy(LAMP_Y - 0.28f); line.color = Palette.INK; line.strokeWidth = unit * 0.2f; c.drawLine(sx(8 - LAMP_LONG - 0.6f), y, sx(8 + LAMP_LONG + 0.6f), y, line); line.color = Palette.AMBER; line.strokeWidth = unit * 0.05f; c.drawLine(sx(8 - LAMP_LONG - 0.5f), y, sx(8 + LAMP_LONG + 0.5f), y, line)
        val x = 8 + s.lamp * LAMP_LONG; glow(c, x + 0.55f, LAMP_Y + 0.45f, 1.5f + sin(time * 11) * 0.06f, 220); put(c, art.lamp, x, LAMP_Y + 0.12f, 0f, 1.15f)
    }

    private fun swing(c: Canvas, s: Stage) {
        for (i in 0 until Stage.RINGS) { if (!s.ringUsed[i]) ring(c, s.ringX[i], s.ringY[i], Stage.RING_R, 0xA02A1218.toInt(), time * 0.25f); put(c, art.spool, s.ringX[i], s.ringY[i], if (s.ringUsed[i]) 0f else time * 30)
            if (s.glowOn[i]) { val y = s.glowY[i] + sin(time * 2 + i) * 0.08f; glow(c, s.glowX[i], y, 0.85f, 190); put(c, art.firefly, s.glowX[i], y) } }
        // The dark that comes behind, with moths at its edge.
        val x = sx(s.dark); if (x > -2 * unit) { flat.color = Palette.INK; c.drawRect(0f, 0f, x - unit * 0.6f, h.toFloat(), flat); for (i in 0..11) { val y = i * TALL / 10f; c.drawCircle(x - unit * 0.7f, sy(y), unit * (0.75f + 0.18f * sin(time * 2 + i * 1.7f)), flat) }; for (i in 0..3) put(c, art.moth[(time * 9 + i).toInt() and 1], s.dark + 0.1f + sin(time * 1.3f + i) * 0.25f, 1.4f + i * 2.1f + cos(time + i) * 0.3f, -70f) }
    }

    /** What's in front of the cloth. */
    private fun front(c: Canvas, a: SceneArt) {
        val wide = max(w.toFloat(), 17f * unit); val n = a.near; val tall = wide * n.height / n.width; at.set((w - wide) / 2, h - tall, (w + wide) / 2, h.toFloat()); if (h <= w) c.drawBitmap(n, null, at, pic)
        val cw = max(wing * 1.32f, 1.0f * unit); at.set(0f, 0f, cw, h.toFloat()); c.drawBitmap(art.curtain, null, at, pic); c.save(); c.scale(-1f, 1f, w / 2f, 0f); c.drawBitmap(art.curtain, null, at, pic); c.restore()
        val b = art.valance; val vh = max(0.55f * unit, (sy(TALL)) + 0.25f * unit).coerceAtMost(h * 0.09f); val vw = vh * b.width / b.height; val k = (w / vw).toInt() + 1; val each = w.toFloat() / k; for (i in 0 until k) { at.set(i * each, 0f, (i + 1) * each + 1, vh); c.drawBitmap(b, null, at, pic) }
    }

    /** On the left curtain: the fireflies, and the touches so far out of as many as it takes. For a boss: the candle, and how many hits are left. */
    private fun tally(c: Canvas, s: Stage) {
        if (s.level.par == 0 && s.boss == null && !s.endless) return
        val upright = h > w; val x = if (upright) 40 * dp else max(28 * dp, wing * 0.46f); val top = if (upright) (if (w >= 600 * dp) 90 else 62) * dp else h * 0.24f; val z = min(if (upright) (if (w >= 600 * dp) 34 else 22) * dp else wing * 0.30f, 34 * dp)
        type.color = Palette.CREAM; type.textSize = z * 0.95f; type.setShadowLayer(0f, 0f, 0f, 0)
        plate(c, x, top + z * 2.9f, z * 1.25f, z * 4.4f)
        val b = s.boss
        if (s.endless) { mini(c, art.firefly, x, top, z * 1.5f, pic); c.drawText(NUMBERS[s.gathered.coerceIn(0, NUMBERS.lastIndex)], x, top + z * 1.7f, type); type.textSize = z * 1.15f; if (s.score != saidScore) { saidScore = s.score; said = "$saidScore" }; c.drawText(said, x, top + z * 4.6f, type) }
        else if (b != null) {
            val tall = z * 5.4f; val left = (b.candle / b.burn).coerceIn(0f, 1f); val foot = top + tall; flat.color = 0x55FFE9BE; at.set(x - z * 0.34f, top + z * 0.4f, x + z * 0.34f, foot); c.drawRoundRect(at, z * 0.12f, z * 0.12f, flat)
            val y = foot - (tall - z * 0.4f) * left; flat.color = if (left < 0.25f || gust > 0f) 0xFFFF8A5A.toInt() else Palette.CREAM; at.set(x - z * 0.34f, y, x + z * 0.34f, foot); c.drawRoundRect(at, z * 0.12f, z * 0.12f, flat); shine.alpha = 255; val r = z * (1.1f + 0.1f * sin(time * 12) + 0.9f * gust); at.set(x - r, y - z * 0.35f - r, x + r, y - z * 0.35f + r); c.drawBitmap(art.glow, null, at, shine); flat.color = 0xFFFFD34A.toInt(); c.drawOval(x - z * 0.17f, y - z * 0.72f, x + z * 0.17f, y, flat)
            type.textSize = z * 1.1f; c.drawText(NUMBERS[b.hp.coerceIn(0, NUMBERS.lastIndex)], x, foot + z * 1.25f, type)
        } else {
            for (i in 0..2) { val on = i < Integer.bitCount(s.flies); val y = top + i * z * 1.45f; if (on) { shine.alpha = 200; val r = z * (0.9f + gained[i]); at.set(x - r, y - r, x + r, y + r); c.drawBitmap(art.glow, null, at, shine) }; pale.alpha = if (on) 255 else 70; mini(c, art.firefly, x, y, z * (1.35f + gained[i] * 0.6f), pale) }
            val y = top + z * 4.7f; snips.setBounds((x - z * 0.5f).toInt(), (y - z * 0.5f).toInt(), (x + z * 0.5f).toInt(), (y + z * 0.5f).toInt()); snips.draw(c)
            type.color = if (s.touches > s.level.par) 0xFFFFA58A.toInt() else Palette.CREAM; if (s.touches != saidTouches || s.level.par != saidPar) { saidTouches = s.touches; saidPar = s.level.par; said = "$saidTouches/$saidPar" }; c.drawText(said, x, y + z * 1.55f, type)
        }
    }
    private var saidScore = -1; private var saidTouches = -1; private var saidPar = -1; private var said = ""
    private fun plate(c: Canvas, x: Float, y: Float, rx: Float, ry: Float) { flat.color = 0xB02A1218.toInt(); at.set(x - rx, y - ry, x + rx, y + ry); c.drawRoundRect(at, rx * 0.5f, rx * 0.5f, flat) }
    private fun mini(c: Canvas, s: Sprite, x: Float, y: Float, size: Float, p: Paint) { at.set(x - size / 2, y - size / 2, x + size / 2, y + size / 2); c.drawBitmap(s.bitmap, null, at, p) }

    // ---- The player's hand

    /** The way a finger has just gone. */
    fun trail(c: Canvas, x: FloatArray, y: FloatArray, n: Int, left: Float) { if (n < 2) return; line.color = 0xFFF3C4.fade((230 * left).toInt()); for (i in 1 until n) { line.strokeWidth = unit * 0.11f * i / n + dp; c.drawLine(x[i - 1], y[i - 1], x[i], y[i], line) } }

    /** Shows what to touch: a hand that does it over and over. [soon] is how many seconds are left until the moment for it, 0 when it's now. */
    fun show(c: Canvas, s: Stage, t: Touch, soon: Float) {
        val k = (time * 0.75f) % 1f; var x = 8f; var y = 4f; var dx = 0f; var dy = 0f
        when (t.what) {
            Touch.Kind.SNIP -> { val i = s.threads.indices.firstOrNull { s.threads[it].part == t.on && !s.threads[it].cut } ?: return; val q = s.strands[i]; val m = NODES / 2; x = q.x[m]; y = q.y[m]; val ax = q.x[m + 2] - q.x[m - 2]; val ay = q.y[m + 2] - q.y[m - 2]; val d = max(0.01f, hypot(ax, ay)); dx = abs(ay / d); dy = -ax / d * (if (ay < 0) -1 else 1); val go = (k * 1.5f).coerceAtMost(1f) * 2 - 1; x += dx * go * 1.1f; y += dy * go * 1.1f }
            Touch.Kind.SLIDE -> { val go = (k * 1.4f).coerceAtMost(1f); if (t.on == LAMP) { x = 8 + (s.lamp + (t.to - s.lamp) * go) * LAMP_LONG; y = LAMP_Y } else { val r = s.parts[t.on] as Rail; val q = s.state[t.on] + (t.to - s.state[t.on]) * go; x = r.x + (r.x2 - r.x) * q; y = r.y + (r.y2 - r.y) * q } }
            else -> { val p = s.parts[t.on]; val b = s.bodies[0]; if (p is Jelly && b.jelly == t.on) { x = b.x; y = b.y } else { x = p.x; y = p.y } }
        }
        val r = 0.75f + soon.coerceAtMost(2f) * 0.8f; line.color = (if (soon > 0f) 0xFFF3C4 else 0xFFFFFF).fade(if (soon > 0f) 130 else 230); line.strokeWidth = unit * 0.09f; c.drawCircle(sx(x), sy(y), r * unit * (if (soon > 0f) 1f else 0.95f + 0.12f * sin(time * 9)), line)
        val tap = if (t.what == Touch.Kind.TAP || t.what == Touch.Kind.HOLD) abs(sin(time * 3.5f)) * 0.22f else 0f; pale.alpha = if (soon > 0f) 150 else 255; put(c, art.hand, x, y - tap, 0f, 1.05f, p = pale)
    }

    private companion object { val NUMBERS = Array(200) { "$it" } }
}
