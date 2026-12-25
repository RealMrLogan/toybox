package io.github.realmrlogan.tanglewick.scene

import android.content.res.AssetManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import io.github.realmrlogan.tanglewick.play.Event
import io.github.realmrlogan.tanglewick.play.Ground
import io.github.realmrlogan.tanglewick.play.JUMP_S
import io.github.realmrlogan.tanglewick.play.Kind
import io.github.realmrlogan.tanglewick.play.Mood
import io.github.realmrlogan.tanglewick.play.Orc
import io.github.realmrlogan.tanglewick.play.PAD_DOWN_S
import io.github.realmrlogan.tanglewick.play.Run
import io.github.realmrlogan.tanglewick.play.World
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

private const val FEET = 13f // where people stand in a tile
private const val WICK_ = -1; private const val FRIEND = -2; private const val GATE = -3
private const val LAMP = 84f // how far Wick's lantern reaches in the dark

/** Draws a maze and everybody in it. The rules never see it; it makes nothing while a run is going. */
class Scene(private val assets: AssetManager, val atlas: Atlas) {
    private var run: Run? = null
    private lateinit var baker: Baker
    private var light: Light? = null
    private var sheetOf: World? = null; private var sheet: Bitmap? = null
    lateinit var dress: Dress; private set
    /** The very first maze points the way to the first rune, for those who can't read the hint. */
    var teach = false
    val bits = Bits(atlas)

    // The camera, in the maze's pixels. Every picture pixel is [zoom] of the screen's.
    var zoom = 4; private set
    private var vw = 0f; private var vh = 0f
    private var camX = 0f; private var camY = 0f; private var left = 0f; private var right = 0f; private var top = 0f
    private var clock = 0f; private var shake = 0f; private var strideWick = 0f; private var sinceStep = 0f
    private val trailX = FloatArray(12); private val trailY = FloatArray(12); private var trailAt = 0; private var sinceTrail = 0f
    private var friendLeft = false; private var found = 0; private var ended = -1f

    private val order = IntArray(24); private val depth = FloatArray(24)
    private val ghost = Paint().apply { isFilterBitmap = false; alpha = 120 }
    private val water = Paint().apply { isFilterBitmap = false }
    private val shadowPaint = Paint().apply { isFilterBitmap = false; alpha = 90 }
    private val glowPaint = Paint().apply { isFilterBitmap = false }
    private val eye = Paint().apply { color = 0xFFFFE14A.toInt() }
    private val whole = Paint().apply { isFilterBitmap = false }
    private val glow = Bitmap.createBitmap(64, 64, Bitmap.Config.ARGB_8888).apply {
        for (y in 0 until 64) for (x in 0 until 64) {
            val d = hypot(x - 31.5f, y - 31.5f) + if ((x + y) and 1 == 0) 1f else 0f
            setPixel(x, y, (if (d < 14) 78 else if (d < 21) 52 else if (d < 30) 26 else 0) shl 24 or 0xFFFFFF)
        }
    }

    private val seas = arrayOf(atlas.row("sea", 3), atlas.row("bog", 3), atlas.row("sky", 3))
    private val grass = atlas.row("grass", 2); private val whirl = atlas.row("whirl", 2); private val flame = atlas.row("flame", 2)
    private val vent = atlas["vent"]; private val ventHot = atlas["vent_hot"]; private val pad = atlas["pad"]; private val cloud = atlas["cloud"]
    private val coin = atlas.row("coin", 4); private val chest = atlas["chest"]; private val chestOpen = atlas["chest_open"]
    private val runes = atlas.row("rune", 5); private val gate = atlas["gate"]; private val gateOpen = atlas["gate_open"]
    val specials = arrayOf(atlas["boots"], atlas["cloak"], atlas["pie"], atlas["bell"])
    val boosts = arrayOf(atlas["feather"], atlas["bubble"], atlas["magnet"], atlas["compass"], atlas["heart"])
    private val shadow = atlas["shadow"]; private val crystal = atlas["crystal"]; private val crystalLit = atlas["crystal_lit"]
    private val alert = atlas["alert"]; private val lost = atlas["lost"]; private val zz = atlas["zz"]; private val dizzy = atlas.row("dizzy", 2)
    private val note = atlas["note"]; private val puff = atlas["puff"]; private val shard = atlas["shard"]; private val snowball = atlas["snowball"]
    private val star = atlas["step/sparks"]; private val arrow = atlas["arrow"]; private val bubble = atlas["bubble"]; private val pie = atlas["pie"]
    private val ways = arrayOf("up", "side", "down", "side")
    private val orcs = Array(Kind.entries.size) { k -> Array(4) { d -> Array(3) { atlas["orc/${Kind.entries[k].name.lowercase()}/${ways[d]}$it"] } } }
    private var warden: Array<Array<Sprite>>? = null

    fun wear(d: Dress) { dress = d; glowPaint.colorFilter = PorterDuffColorFilter(d.glow, PorterDuff.Mode.SRC_IN) }

    /** Gets ready to draw [r] on a screen of [w] by [h], of which [leftPx], [rightPx] and [topPx] at the edges are under buttons. */
    fun open(r: Run, w: Int, h: Int, leftPx: Int, rightPx: Int, topPx: Int) {
        val new = r !== run
        run = r
        if (sheetOf != r.level.world) { sheetOf = r.level.world; sheet = assets.picture("tiles-${r.level.world.ordinal}") }
        val usual = max(2, Math.round(h / (TILE * 12f)))
        // A small maze is drawn bigger, as long as all of it fits.
        val fits = min((w - leftPx - rightPx) / (r.maze.w * TILE + TILE), (h - topPx) / (r.maze.h * TILE + TILE))
        zoom = fits.coerceIn(usual, max(usual + 1, usual * 3 / 2))
        vw = w.toFloat() / zoom; vh = h.toFloat() / zoom
        left = max(TILE / 2f, leftPx.toFloat() / zoom); right = max(TILE / 2f, rightPx.toFloat() / zoom); top = max(TILE / 2f, topPx.toFloat() / zoom)
        val sideX = max(max(left, right), (vw - r.maze.w * TILE) / 2 + abs(right - left) / 2); val sideY = max(top, (vh - r.maze.h * TILE) / 2 + top / 2)
        baker = Baker(atlas, sheet!!, r, ceil(sideX / TILE).toInt() + 1, ceil(sideY / TILE).toInt() + 1)
        light = if (r.level.dark) Light(vw.toInt() + 1, vh.toInt() + 1) else null
        warden = if (r.level.warden) Array(4) { d -> Array(3) { atlas["warden/${r.level.world.ordinal}/${ways[d]}$it"] } } else null
        if (new) { bits.clear(); clock = 0f; shake = 0f; found = 0; ended = -1f; strideWick = 0f; for (i in trailX.indices) { trailX[i] = r.x * TILE + 8; trailY[i] = r.y * TILE + FEET } }
        look(1f)
    }

    private fun aim(at: Float, view: Float, size: Float, before: Float, after: Float) =
        if (size + before + after <= view) (size + after - before - view) / 2 else (at - view / 2 + (after - before) / 2).coerceIn(-before, size + after - view)

    private fun look(k: Float) {
        val r = run ?: return; val m = r.maze
        camX += (aim(r.x * TILE + 8, vw, m.w * TILE.toFloat(), left, right) - camX) * k
        camY += (aim(r.y * TILE + 4, vh, m.h * TILE.toFloat(), top, TILE / 2f) - camY) * k
    }

    fun step(dt: Float) {
        val r = run ?: return
        clock += dt; shake = max(0f, shake - dt)
        look(1 - exp(-dt * 7))
        bits.step(dt)
        if (ended >= 0) ended += dt
        val x = r.x * TILE + 8; val y = r.y * TILE + FEET
        if (r.moving && !r.over) {
            strideWick += dt * r.speed / 4.5f; sinceStep += dt
            if (sinceStep > 0.2f) { sinceStep = 0f; bits.add(dress.step, x - 2 + (clock * 40 % 5), y - 1, vy = -5f, life = 0.7f) }
        } else strideWick = 0f
        if (r.feather > 0 && r.moving) bits.add(star, x, y - 6, life = 0.25f)
        // The friend goes where Wick went.
        sinceTrail += dt
        if (sinceTrail > 0.045f && hypot(trailX[trailAt] - x, trailY[trailAt] - y) > 1.5f) { sinceTrail = 0f; trailAt = (trailAt + 1) % trailX.size; trailX[trailAt] = x; trailY[trailAt] = y }
        for (k in r.orcs.indices) { val o = r.orcs[k]; if (o.mood == Mood.DASH && (clock * 20).toInt() % 3 == 0) bits.add(puff, orcX(o), orcY(o), life = 0.35f) }
        baker.keepUp()
    }

    private fun orcX(o: Orc) = o.px * TILE + 8
    private fun orcY(o: Orc) = o.py * TILE + FEET

    /** Something happened at tile [i]. */
    fun see(e: Event, i: Int) {
        val r = run ?: return
        val x = r.maze.x(i) * TILE + 8f; val y = r.maze.y(i) * TILE + 8f
        when (e) {
            Event.COIN -> bits.add(star, x, y - 4, vy = -24f, life = 0.3f)
            Event.RUNE -> { bits.ring(star, x, y - 4, 10, 62f, 0.6f); bits.add(runes[found++ % 5], x, y - 10, vy = -26f, life = 0.8f) }
            Event.GATE -> bits.ring(star, x, y - 8, 14, 50f, 0.9f)
            Event.CHEST -> { bits.ring(coin[0], x, y - 6, 8, 48f, 0.7f, 120f) }
            Event.SPECIAL, Event.BOOST, Event.HEART -> bits.ring(star, x, y - 4, 7, 48f)
            Event.JUMP, Event.SINK -> bits.ring(puff, x, y + 4, 6, 30f, 0.35f)
            Event.CLOAK -> bits.ring(puff, x, y, 12, 40f)
            Event.PIE -> bits.ring(star, x, y, 6, 30f)
            Event.BELL -> { bits.ring(note, x, y - 8, 12, 95f, 1f); shake = 0.1f }
            Event.BUMP -> { bits.ring(star, x, y - 6, 9, 70f); shake = 0.3f }
            Event.POP -> bits.ring(dress.step, x, y - 6, 10, 70f, 0.4f)
            Event.CRASH -> { bits.ring(puff, x, y, 8, 46f); shake = 0.2f }
            Event.HORN -> for (k in 0..3) bits.add(note, x + k * 4 - 6, y - 16, (k - 1.5f) * 22, -26f, 0.9f, wait = k * 0.12f)
            Event.SPLAT -> bits.ring(puff, x, y, 6, 40f, 0.35f)
            Event.SMASH -> { bits.ring(shard, x, y, 12, 64f, 0.7f, 90f); bits.ring(puff, x, y, 8, 36f); shake = 0.3f }
            Event.WHIRL -> { bits.ring(puff, x, y, 9, 44f); look(1f) }
            Event.CLEAR -> { ended = 0f; bits.ring(star, x, y - 8, 16, 80f, 1f); bits.ring(coin[0], x, y - 8, 8, 60f, 0.9f) }
            Event.LOST -> { ended = 0f; bits.ring(puff, x, y, 8, 30f, 0.8f) }
            Event.RAM, Event.THROW, Event.SPOTTED, Event.BURST, Event.WAKE -> Unit
        }
    }

    // ---- Drawing

    fun draw(c: Canvas) {
        val r = run ?: return; val m = r.maze
        val jolt = if (shake > 0) sin(clock * 90) * shake * 6 else 0f
        val cx = Math.round((camX + jolt) * zoom).toFloat() / zoom; val cy = Math.round(camY * zoom).toFloat() / zoom
        c.save(); c.scale(zoom.toFloat(), zoom.toFloat()); c.translate(-cx, -cy)
        c.drawBitmap(baker.ground, -baker.padX * TILE.toFloat(), -baker.padY * TILE.toFloat(), whole)
        val x0 = (cx / TILE).toInt().coerceIn(0, m.w - 1); val x1 = ((cx + vw) / TILE).toInt().coerceIn(0, m.w - 1)
        val y0 = (cy / TILE).toInt().coerceIn(0, m.h - 1); val y1 = ((cy + vh) / TILE + 1).toInt().coerceIn(0, m.h - 1)
        for (y in y0..y1) for (x in x0..x1) under(c, r, m.at(x, y), x * TILE.toFloat(), y * TILE.toFloat())
        people(c, r)
        for (y in y0..y1) for (x in x0..x1) if (m.ground[m.at(x, y)] == Ground.GRASS) atlas.put(c, grass[blade(x, y)], x * TILE.toFloat(), y * TILE + 7f)
        c.drawBitmap(baker.over, -baker.padX * TILE.toFloat(), -baker.padY * TILE.toFloat(), whole)
        high(c, r)
        light?.let { dark(c, r, it, cx, cy) } ?: glow(c, r.x * TILE + 8, r.y * TILE + 4)
        signs(c, r)
        bits.draw(c)
        c.restore()
    }

    private fun blade(x: Int, y: Int) = ((clock * 1.6f).toInt() + x + y) and 1
    private fun glow(c: Canvas, x: Float, y: Float) = c.drawBitmap(glow, x - 32, y - 32, glowPaint)

    /** Whatever lies on tile [i]. */
    private fun under(c: Canvas, r: Run, i: Int, x: Float, y: Float) {
        val m = r.maze
        if (!m.open[i]) { if (r.level.world.dark && crystalAt(r, i)) atlas.stand(c, if (r.lit[i]) crystalLit else crystal, x + 8, y + 7); return }
        val wave = (clock * 2.4f).toInt() % 3
        when (m.ground[i]) {
            Ground.GRASS -> atlas.put(c, grass[blade(m.x(i), m.y(i))], x, y - 1)
            Ground.TIDE -> { val t = r.tide; if (t > 0) { water.alpha = (t * 200).toInt(); atlas.put(c, seas[0][wave], x, y, 1f, water) } }
            Ground.PAD -> {
                val up = r.level.world == World.CLOUDCROWN; val down = r.padDown[i]
                atlas.put(c, seas[if (up) 2 else 1][wave], x, y)
                if (down <= 0 || down < 0.7f && (clock * 12).toInt() % 2 == 0) atlas.middle(c, if (up) cloud else pad, x + 8, y + 9 + if (down <= 0) sin(clock * 2 + i) * 0.7f else 1f)
                else if (down > PAD_DOWN_S - 0.25f) { ghost.alpha = 120; atlas.middle(c, if (up) cloud else pad, x + 8, y + 11, 0.8f, ghost) }
            }
            Ground.VENT -> { val v = r.vent(i); atlas.middle(c, if (v == 0 || v == 1 && (clock * 9).toInt() % 2 == 0) vent else ventHot, x + 8, y + 9); if (v == 2) atlas.stand(c, flame[(clock * 11).toInt() % 2], x + 8, y + 12, 1.3f) }
            Ground.WHIRL -> atlas.middle(c, whirl[(clock * 9).toInt() % 2], x + 8, y + 7)
            else -> Unit
        }
        if (r.coin[i]) atlas.middle(c, coin[(clock * 7 + m.x(i) + m.y(i)).toInt() % 4], x + 8, y + 5)
        val bob = sin(clock * 3 + i) * 1.2f
        if (r.specials[i] >= 0) thing(c, specials[r.specials[i]], x, y, bob)
        if (r.boosts[i] >= 0) thing(c, boosts[r.boosts[i]], x, y, bob)
        for (k in m.runes.indices) if (m.runes[k] == i && !r.got[k]) { glow(c, x + 8, y + 4); thing(c, runes[k % 5], x, y, bob) }
        if (i == m.chest) atlas.stand(c, if (r.chest) chestOpen else chest, x + 8, y + 11)
        if (i == r.pie) thing(c, pie, x, y, 0f)
    }
    private fun thing(c: Canvas, s: Sprite, x: Float, y: Float, bob: Float) { atlas.middle(c, shadow, x + 8, y + 11, 0.8f, shadowPaint); atlas.stand(c, s, x + 8, y + 10 + bob) }
    private fun crystalAt(r: Run, i: Int): Boolean { val l = r.maze.crystals; for (k in l.indices) if (l[k] == i) return true; return false }

    private fun put(n: Int, who: Int, y: Float) { var k = n; while (k > 0 && depth[k - 1] > y) { depth[k] = depth[k - 1]; order[k] = order[k - 1]; k-- }; depth[k] = y; order[k] = who }

    /** Everyone on the ground, those behind first. */
    private fun people(c: Canvas, r: Run) {
        val m = r.maze; var n = 0
        put(n++, GATE, m.y(m.gate) * TILE + 9f)
        if (r.air < 0) put(n++, WICK_, r.y * TILE + FEET)
        val f = (trailAt + 1) % trailX.size
        if (dress.friend != null && hypot(trailX[f] - trailX[trailAt], trailY[f] - trailY[trailAt]) > 3) put(n++, FRIEND, trailY[f])
        for (k in r.orcs.indices) if (!r.orcs[k].floats && n < order.size) put(n++, k, orcY(r.orcs[k]))
        for (k in 0 until n) when (val who = order[k]) {
            GATE -> atlas.stand(c, if (r.gateOpen) gateOpen else gate, m.x(m.gate) * TILE + 8f, m.y(m.gate) * TILE + 15f)
            WICK_ -> wick(c, r, r.x * TILE + 8, r.y * TILE + FEET)
            FRIEND -> friend(c, trailX[f], trailY[f])
            else -> orc(c, r.orcs[who])
        }
    }

    private fun friend(c: Canvas, x: Float, y: Float) {
        val s = dress.friend ?: return; val dx = trailX[trailAt] - x
        if (abs(dx) > 1) friendLeft = dx < 0
        atlas.middle(c, shadow, x, y, 0.8f, shadowPaint)
        atlas.cell(c, s, x, y - abs(sin(clock * 7)) * 2, s.ox + s.w / 2, s.oy + s.h, friendLeft)
    }

    private fun wick(c: Canvas, r: Run, x: Float, y: Float) {
        if (r.cleared && ended > 0.35f) return // through the gate
        atlas.middle(c, shadow, x, y, 1f, shadowPaint)
        if (r.safe > 0 && r.hearts > 0 && (clock * 14).toInt() % 2 == 0) return
        val down = r.hearts <= 0
        val p = if (r.cloak > 0 && (r.cloak > 1.2f || (clock * 8).toInt() % 2 == 0)) ghost.apply { alpha = 105 } else atlas.paint
        val step = if (down || !r.moving) 0 else when ((strideWick * 9).toInt() % 4) { 0 -> 1; 2 -> 2; else -> 0 }
        val way = if (down) (min(ended, 0.7f) * 12).toInt().plus(r.wick.face) % 4 else if (r.whirled < 0.3f) (clock * 20).toInt() % 4 else r.wick.face
        dress.draw(c, x, y, way, step, (clock * 5).toInt() % 2, p)
        if (r.bubble) atlas.middle(c, bubble, x, y - 11, 2.6f, atlas.paint)
        if (down || r.slow > 0) atlas.stand(c, dizzy[(clock * 6).toInt() % 2], x, y - 27)
    }

    private fun orc(c: Canvas, o: Orc) {
        val big = o.warden; val s = if (big) warden!! else orcs[o.kind.ordinal]
        val jig = when (o.mood) { Mood.WIND_UP, Mood.SMASH, Mood.THROW -> sin(clock * 60) * 1f; else -> 0f }
        val hop = if (o.mood == Mood.LAUGH || o.mood == Mood.EAT) abs(sin(clock * 12)) * 3 else 0f
        val x = orcX(o) + jig; val y = orcY(o)
        atlas.middle(c, shadow, x, y, if (big) 2.4f else 1.6f, shadowPaint)
        val step = if (o.left > 0 && o.mood != Mood.DASH || !o.going) 0 else when ((o.stride * if (o.mood == Mood.STROLL) 6 else 10).toInt() % 4) { 0 -> 1; 2 -> 2; else -> 0 }
        val d = if (o.mood == Mood.DIZZY) (clock * 6).toInt() % 4 else if (o.mood == Mood.LAUGH || o.mood == Mood.EAT || o.mood == Mood.SLEEP) 2 else o.face
        atlas.cell(c, s[d][step], x, y - hop, if (big) 24 else 17, if (big) 42 else 30, d == 3)
    }

    /** What is higher than the walls. */
    private fun high(c: Canvas, r: Run) {
        for (k in r.orcs.indices) { val o = r.orcs[k]; if (o.floats) { val s = orcs[Kind.GLIDER.ordinal][if (o.left > 0) 2 else o.face]; atlas.middle(c, shadow, orcX(o), orcY(o) + 3, 1.6f, shadowPaint); atlas.cell(c, s[1 + (clock * 5).toInt() % 2], orcX(o), orcY(o) - 5 + sin(clock * 4 + k) * 2, 17, 30, o.face == 3 && o.left <= 0) } }
        for (b in r.balls) if (b.live) atlas.middle(c, snowball, b.x * TILE + 8, b.y * TILE + 4)
        if (r.air >= 0) {
            val x = r.x * TILE + 8; val y = r.y * TILE + FEET; val up = sin(r.air / JUMP_S * 3.1416f) * 16
            atlas.middle(c, shadow, x, y, 0.8f, shadowPaint)
            dress.draw(c, x, y - up, r.wick.face, 1, (clock * 12).toInt() % 2)
        }
    }

    private fun dark(c: Canvas, r: Run, l: Light, cx: Float, cy: Float) {
        val m = r.maze; val flicker = sin(clock * 5) * 1.5f
        l.clear()
        l.hole(r.x * TILE + 8 - cx, r.y * TILE + 4 - cy, LAMP + flicker)
        for (k in m.runes.indices) if (!r.got[k]) l.hole(m.x(m.runes[k]) * TILE + 8 - cx, m.y(m.runes[k]) * TILE + 6 - cy, 24f)
        l.hole(m.x(m.gate) * TILE + 8 - cx, m.y(m.gate) * TILE - cy, if (r.gateOpen) 52f else 22f)
        for (k in m.crystals.indices) { val i = m.crystals[k]; if (r.lit[i]) l.hole(m.x(i) * TILE + 8 - cx, m.y(i) * TILE + 6 - cy, 46f) }
        if (r.level.world == World.EMBERPEAK) for (i in 0 until m.size) if (m.ground[i] == Ground.VENT && r.vent(i) > 0) l.hole(m.x(i) * TILE + 8 - cx, m.y(i) * TILE + 6 - cy, 26f)
        c.translate(cx, cy); l.draw(c); c.translate(-cx, -cy)
        glow(c, r.x * TILE + 8, r.y * TILE + 4)
        // Eyes in the dark, so nobody is grabbed by something they couldn't have seen.
        for (k in r.orcs.indices) {
            val o = r.orcs[k]; if (o.mood == Mood.SLEEP || o.face == 0 || hypot(o.px - r.x, o.py - r.y) * TILE < LAMP * 0.85f) continue
            val x = Math.round(orcX(o)).toFloat(); val y = Math.round(orcY(o)).toFloat() - if (o.warden) 20 else 14
            if (o.face != 3) c.drawRect(x + 2, y, x + 4, y + 2, eye)
            if (o.face != 1) c.drawRect(x - 4, y, x - 2, y + 2, eye)
        }
    }

    /** Marks over heads, and the arrow that shows the way. */
    private fun signs(c: Canvas, r: Run) {
        for (k in r.orcs.indices) {
            val o = r.orcs[k]; val x = orcX(o); val y = orcY(o) - if (o.warden) 36 else 25
            when (o.mood) {
                Mood.WIND_UP, Mood.BLOW, Mood.THROW, Mood.SMASH -> atlas.stand(c, alert, x, y)
                Mood.LOOK -> atlas.stand(c, lost, x, y)
                Mood.DIZZY -> atlas.stand(c, dizzy[(clock * 6).toInt() % 2], x, y + 2)
                Mood.SLEEP -> atlas.stand(c, zz, x + 6, y - (clock * 6 % 5))
                else -> Unit
            }
        }
        val to = if (r.over) -1 else if (r.compass > 0 || teach && r.found == 0) r.nextGoal() else if (r.gateOpen) r.maze.gate else -1
        if (to < 0) return
        val dx = r.maze.x(to) - r.x; val dy = r.maze.y(to) - r.y
        if (hypot(dx, dy) < 2.5f) return
        val a = atan2(dy, dx); val reach = 25 + sin(clock * 6) * 2
        c.save(); c.translate(r.x * TILE + 8 + cos(a) * reach, r.y * TILE + 2 + sin(a) * reach); c.rotate(a * 57.29578f + 90); atlas.middle(c, arrow, 0f, 0f); c.restore()
    }
}
