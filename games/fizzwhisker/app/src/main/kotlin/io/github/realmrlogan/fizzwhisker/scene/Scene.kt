package io.github.realmrlogan.fizzwhisker.scene

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LightingColorFilter
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import io.github.realmrlogan.fizzwhisker.Fonts
import io.github.realmrlogan.fizzwhisker.Palette
import io.github.realmrlogan.fizzwhisker.play.BEAM_AIM_S
import io.github.realmrlogan.fizzwhisker.play.BEAM_ON_S
import io.github.realmrlogan.fizzwhisker.play.BOSS_IN_S
import io.github.realmrlogan.fizzwhisker.play.CEILING
import io.github.realmrlogan.fizzwhisker.play.CORK_LOCK_S
import io.github.realmrlogan.fizzwhisker.play.CORK_WARN_S
import io.github.realmrlogan.fizzwhisker.play.Event
import io.github.realmrlogan.fizzwhisker.play.Jet
import io.github.realmrlogan.fizzwhisker.play.Kind
import io.github.realmrlogan.fizzwhisker.play.Place
import io.github.realmrlogan.fizzwhisker.play.Ride
import io.github.realmrlogan.fizzwhisker.play.Run
import io.github.realmrlogan.fizzwhisker.play.Thing
import io.github.realmrlogan.fizzwhisker.play.What
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

private const val HIGH = 10f          // the height of the picture, in units
private const val WIDE = 15f          // an upright screen shows this much from side to side
private const val STAND = 3.7f        // the captain is this far from the left
private const val ABOVE = 0.8f        // how much of the ceiling is seen
private const val WALL_PACE = 0.35f   // the wall goes by this much slower than the floor
private const val PROP_PACE = 0.62f
private const val PROP_EVERY = 5.4f
private const val HERO = 0.86f        // the captain is shown a little smaller than drawn
private const val RIDE = 0.86f
private const val WIPE_S = 1.5f
private const val SPLASH_S = 2.5f
private const val BANNER_S = 2.6f

/** Draws a run as a comic: the place, the traps, the captain, and what the player needs to know. */
class Scene(private val art: Art, private val dp: Float) {
    private val pic = Paint(Paint.FILTER_BITMAP_FLAG)
    private val white = Paint(Paint.FILTER_BITMAP_FLAG).apply { colorFilter = LightingColorFilter(0xFFFFFFFF.toInt(), 0x606060) }
    private val flat = Paint(Paint.ANTI_ALIAS_FLAG)
    private val ink = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; color = Palette.INK; strokeJoin = Paint.Join.ROUND }
    private val text = Paint(Paint.ANTI_ALIAS_FLAG).apply { typeface = Fonts.display }
    private val rim = Paint(text).apply { style = Paint.Style.STROKE; strokeJoin = Paint.Join.ROUND; color = Palette.INK }
    private val words = Paint(Paint.ANTI_ALIAS_FLAG).apply { typeface = Fonts.text }
    private val at = RectF(); private val path = Path(); private val random = Random(3)
    val bits = Bits(art)

    private var hero: HeroArt? = null
    private var set: PlaceArt? = null; private var coming: PlaceArt? = null
    val ready get() = set?.place == wanted && hero != null && w > 1
    /** Whether there is anything to show at all. */
    val shows get() = set != null && hero != null && w > 1
    var w = 1; private set
    var h = 1; private set
    private var safeLeft = 0f; private var safeRight = 0f
    /** Pixels to a unit, and how far down the picture begins on an upright screen. */
    var unit = 1f; private set
    private var top = 0f; private var camX = 0f; private var shakeX = 0f; private var shakeY = 0f
    private var stand = STAND
    fun sx(x: Float) = safeLeft + (x - camX + stand) * unit + shakeX
    fun sy(y: Float) = top + (ABOVE + CEILING - y) * unit + shakeY

    private var time = 0f; private var shake = 0f; private var squash = 0f; private var spin = 0f; private var foam = 0f; private var nod = 0f
    /** Seconds since each of these began; none is going on once it's past its time. */
    private var wipe = WIPE_S; private var splash = SPLASH_S; private var banner = BANNER_S; private var word = 9f
    private var wipeTo = Place.WORKS
    private var bannerText = ""; private var goals: List<String> = emptyList()
    private var best = 0; private var passed = false; private var capBump = 0f; private var got = ""; private var gotAt = 9f; private var gotColour = 0
    private var hint = ""; private var hintLeft = 0f; private var rocketFrom = 0f
    private var goal = 0

    // ---- What to draw

    fun size(w: Int, h: Int, left: Float, right: Float) {
        this.w = w; this.h = h; safeLeft = left; safeRight = right
        unit = min(h / HIGH, w / WIDE); top = (h - HIGH * unit) / 2
    }
    /** How far ahead of the captain the picture goes. */
    val ahead get() = min(19f, (w - safeLeft) / unit - stand)
    fun wear(a: HeroArt) { hero = a }
    fun wears(s: Enum<*>, j: Jet) = hero?.suit == s && hero?.jet == j
    private var wanted = Place.WORKS
    /** Shows [p] now if the run is there, or else when it gets there. */
    fun use(p: PlaceArt) { if (p.place == wanted) { set = p; coming = null } else coming = p }
    fun has(p: Place) = set?.place == p || coming?.place == p
    /** Where the run is now, without a wipe. */
    fun begin(p: Place) { wanted = p; if (coming?.place == p) { set = coming; coming = null } }

    fun reset(run: Run?, best: Int, goals: List<String>, hint: String, goal: Int = 0) {
        bits.clear(); shake = 0f; spin = 0f; wipe = WIPE_S; splash = SPLASH_S; banner = BANNER_S; gotAt = 9f; passed = false; capBump = 0f; nod = 0f
        this.best = best; this.goals = goals; this.goal = goal; this.hint = hint; hintLeft = if (hint.isEmpty()) 0f else 5f
        if (run != null) { stand = if (run.calm) 2.1f else STAND; camX = run.x; begin(run.place) }
    }
    fun hint(s: String) { hint = s; hintLeft = 4f }
    private fun tell(s: String) { bannerText = s; banner = 0f }
    private fun got(s: String, colour: Int) { got = s; gotAt = 0f; gotColour = colour }

    // ---- What happens

    fun see(e: Event, run: Run) {
        val v = run.vx
        when (e.what) {
            What.CAP -> { capBump = 1f; if (e.n % 2 == 0) bits.one(Bit.STAR, e.x, e.y, v * 0.9f, 2f, 0.30f, 0.3f) }
            What.WHISKER -> { bits.say(Word.WHISKER, e.x + 1.2f, e.y + 1.5f); capBump = 1f }
            What.FOAM -> bits.burst(Bit.PUFF, e.x, e.y, 4, 3f, drink(), 0.45f)
            What.BUBBLE -> { bits.burst(Bit.BUBBLE, e.x, e.y, 8, 5f, along = v); bits.say(Word.POP, e.x + 1.4f, e.y + 1.2f); squash = 1f }
            What.MAGNET, What.SHAKEN -> { bits.burst(Bit.STAR, e.x, e.y, 7, 6f, along = v); squash = 1f; if (e.what == What.SHAKEN) got("Bottle for a last gasp", Palette.YELLOW) else got("Cap magnet!", Palette.PINK) }
            What.MINT -> { bits.say(Word.MINTY, e.x + 3.4f, 5.4f); bits.burst(Bit.PUFF, e.x, e.y, 14, 9f, drink(), 0.8f, v); shake = 0.6f }
            What.CRATE -> { bits.burst(Bit.SCRAP, e.x, e.y, 10, 7f, along = v); shake = 0.35f; squash = 1f; got(TITLES[e.n], Palette.YELLOW); hint(HOWS[e.n]) }
            What.SMASH -> { bits.burst(Bit.SCRAP, e.x, e.y, 5, 8f, Bits.STEEL, 0.5f, v); bits.burst(Bit.PUFF, e.x, e.y, 3, 4f, 0, 0.7f, v); if (word > 0.55f) { word = 0f; bits.say(if (random.nextBoolean()) Word.BOOM else Word.POW, e.x + 1f, e.y) }; shake = max(shake, 0.4f) }
            What.POP -> { bits.burst(Bit.BUBBLE, e.x, e.y, 16, 7f, along = v * 0.8f); bits.say(Word.POP, e.x + 1.2f, e.y + 1.4f); shake = 0.7f }
            What.WRECK -> { bits.burst(Bit.SCRAP, e.x, e.y, 14, 9f, along = v * 0.7f); bits.burst(Bit.PUFF, e.x, e.y, 6, 5f, 0, 0.9f, v * 0.7f); bits.say(Word.CLONK, e.x + 1.4f, e.y + 1.4f); shake = 0.9f }
            What.BLINK -> { bits.burst(Bit.STAR, e.x, e.y, 6, 5f, along = v); squash = 1f }
            What.HOP, What.FLIP -> { bits.burst(Bit.PUFF, e.x, if (e.y > 6f) e.y + 0.6f else e.y - 0.6f, 3, 2.5f, big = 0.35f, along = v * 0.4f); squash = 1f }
            What.FLAP -> squash = 0.8f
            What.LAND -> { bits.burst(Bit.PUFF, e.x, 0.15f, 3, 2f, big = 0.35f, along = v * 0.5f); squash = 1f }
            What.CORK -> bits.burst(Bit.PUFF, e.x - 1.5f, e.y, 4, 4f, big = 0.6f, along = v)
            What.BEAM -> shake = max(shake, 0.2f)
            What.BOSS_COMES -> { splash = 0f; hintLeft = 0f }
            What.THROW -> nod = 1f
            What.FIRE -> { rocketFrom = e.y; bits.burst(Bit.STAR, e.x, e.y, 8, 6f, along = v) }
            What.BOSS_HIT -> { shake = 1f; bits.say(Word.HIT, e.x - 0.6f, e.y + 1f); bits.burst(Bit.PUFF, e.x - 0.6f, e.y, 12, 8f, drink(), 0.8f, v); bits.burst(Bit.STAR, e.x, e.y, 8, 9f, along = v) }
            What.BOSS_GONE -> { shake = 1f; bits.say(Word.BOOM, e.x - 0.5f, e.y + 0.8f); bits.burst(Bit.PUFF, e.x, e.y, 18, 10f, drink(), 1f, v); bits.burst(Bit.SCRAP, e.x, e.y, 14, 10f, along = v); tell(BEATEN[e.n]) }
            What.PLACE -> { wipe = 0f; wipeTo = Place.entries[e.n] }
            What.MISSION -> tell(goals.getOrElse(e.n) { "" })
            What.OUCH -> { shake = 1f; bits.burst(Bit.STAR, e.x, e.y, 12, 8f); bits.say(HURTS[(e.n - Kind.SPARKER.ordinal).coerceIn(0, HURTS.lastIndex)], e.x + 1.3f, e.y + 1.3f) }
            What.PERFECT -> { shake = 0.7f; got("Perfect! +100 metres", Palette.YELLOW) }
            What.GOOD -> got("Good! +40 metres", Palette.WHITE)
            What.MISS -> got("+15 caps", Palette.ORANGE)
            What.WIND -> { shake = 0.8f; got("Second wind!", Palette.YELLOW); bits.burst(Bit.PUFF, e.x, e.y, 18, 9f, drink(), 0.9f, run.pace); bits.say(Word.YES, e.x + 3.4f, 6f) }
            else -> {}
        }
    }

    private var rainbow = 0
    /** The colour of the next bit of foam. */
    private fun drink(): Int = hero.let { if (it == null) 0 else if (it.jet == Jet.RAINBOW) Bits.RAINBOW + (rainbow++ / 3) % Palette.RAINBOW.size else Bits.JETS + it.jet.ordinal }

    fun step(dt: Float, run: Run) {
        time += dt; shake = max(0f, shake - dt * 2.6f); squash = max(0f, squash - dt * 6f); nod = max(0f, nod - dt * 2.5f); capBump = max(0f, capBump - dt * 7); word += dt; gotAt += dt; hintLeft -= dt
        if (splash < SPLASH_S) splash += dt; if (banner < BANNER_S) banner += dt
        if (wipe < WIPE_S) { val was = wipe; wipe += dt; if (was < WIPE_S / 2 && wipe >= WIPE_S / 2) { wanted = wipeTo; if (coming?.place == wipeTo) { set = coming; coming = null } } }
        camX = run.x
        val k = shake * shake * 0.22f * unit; shakeX = (random.nextFloat() - 0.5f) * 2 * k; shakeY = (random.nextFloat() - 0.5f) * 2 * k
        bits.step(dt, if (run.phase == Run.Phase.FLY) run.vx * 0.93f else run.vx)
        spin = if (run.phase == Run.Phase.TUMBLE && run.body.vy != 0f) spin + dt * 560f else if (run.phase == Run.Phase.FLY) 0f else 90f
        if (!run.calm && best > 100 && !passed && run.metres > best) { passed = true; tell("New best!") }
        jets(dt, run)
    }

    /** Foam from the two bottles while they're on. */
    private fun jets(dt: Float, run: Run) {
        val b = run.body; val on = run.phase == Run.Phase.FLY && (b.ride == null && run.held || run.fizz > 0f)
        if (!on) { foam = 0f; return }
        foam += dt * 34f
        while (foam >= 1f) {
            foam -= 1f; val j = random.nextFloat()
            if (run.fizz > 0f) bits.one(Bit.PUFF, run.x - 1.2f, b.y + (j - 0.5f) * 0.9f, run.vx * 0.2f, (j - 0.5f) * 3f, 0.4f + 0.4f * j, 0.45f, drink())
            else bits.one(if (random.nextInt(4) == 0) Bit.BUBBLE else if (random.nextInt(3) == 0) Bit.DROP else Bit.PUFF, run.x - 0.42f + j * 0.16f, b.y - 0.52f, run.vx * 0.72f + (j - 0.5f) * 2.4f, -9f - 4f * j, 0.26f + 0.24f * j, 0.34f + 0.2f * j, drink(), 6f)
        }
    }

    // ---- Drawing

    fun put(c: Canvas, b: Bitmap, x: Float, y: Float, w: Float, h: Float, turn: Float = 0f, p: Paint = pic) {
        val r = max(w, h) * 0.75f; if (x + r < 0 || x - r > this.w) return
        at.set(x - w / 2, y - h / 2, x + w / 2, y + h / 2)
        if (turn == 0f) c.drawBitmap(b, null, at, p) else { c.save(); c.rotate(turn, x, y); c.drawBitmap(b, null, at, p); c.restore() }
    }
    /** At the size that it was drawn for, or [k] times that. */
    private fun thing(c: Canvas, b: Bitmap, x: Float, y: Float, k: Float = 1f, turn: Float = 0f, p: Paint = pic) = put(c, b, x, y, b.width / PIXELS * unit * k, b.height / PIXELS * unit * k, turn, p)

    fun draw(c: Canvas, run: Run) {
        val s = set ?: return
        place(c, s)
        if (run.fizz > 0f) streaks(c)
        val b = run.boss
        for (i in 0 until run.count) { val t = run.things[i]; if (t.kind == Kind.PRESS) press(c, t) }
        for (i in 0 until run.count) { val t = run.things[i]; if (t.kind == Kind.CAP) thing(c, art.caps[glint(t.x)], sx(t.x), sy(t.y)) }
        for (i in 0 until run.count) { val t = run.things[i]; if (t.kind != Kind.CAP && t.kind != Kind.PRESS && t.kind != Kind.BEAM) one(c, t, run, s) }
        if (b != null) {
            val mood = if (b.beaten || b.sinceHit < 0.7f) 2 else if (b.sinceThrow < 0.45f) 1 else 0; val p = s.boss[mood]
            thing(c, p, sx(run.x + b.ahead) - nod * unit * 0.4f, sy(b.y) + sin(time * 3f) * unit * 0.08f, 0.88f, if (b.beaten) b.gone * 70f else sin(time * 2f) * 2f - nod * 5f, if (b.sinceHit < 0.12f) white else pic)
            if (run.rocket >= 0f) { val k = 1 - run.rocket / 0.45f; thing(c, art.shaken, sx(run.x + 0.6f + (b.ahead - 1f) * k), sy(rocketFrom + (b.y - rocketFrom) * k + sin(k * PI.toFloat()) * 0.8f), 0.9f, 90f + k * 40f); bits.one(Bit.PUFF, run.x + 0.4f + (b.ahead - 1f) * k, rocketFrom + (b.y - rocketFrom) * k, 0f, 0f, 0.5f, 0.3f, drink()) }
        }
        bits.draw(c, this)
        captain(c, run)
        for (i in 0 until run.count) { val t = run.things[i]; if (t.kind == Kind.BEAM) beam(c, t) else if (t.kind == Kind.CORK && t.age in 0f..CORK_WARN_S) warning(c, t, run) }
        bits.drawWords(c, this)
        if (top > 1f) page(c)
        if (!run.calm) told(c, run)
        if (wipe < WIPE_S) wipe(c)
        if (run.phase == Run.Phase.GASP) gasp(c, run)
    }

    /** Caps turn over one after another, so that most of them can be seen well at any time. */
    private fun glint(x: Float): Int { val k = Math.floorMod((time * 12 - x * 1.6f).toInt(), 20); return if (k < 6) k else 0 }

    private fun place(c: Canvas, s: PlaceArt) {
        val u = unit
        tiles(c, s.wall, WALL_PIXELS, WALL_PACE, ABOVE - 0.1f)
        val from = floor((camX * PROP_PACE - stand - 5) / PROP_EVERY).toInt(); val n = ((w / u + 10) / PROP_EVERY).toInt()
        for (i in from..from + n) {
            val k = Math.floorMod(i * 7 + i / 3, 5); if (k > 2) continue
            val b = s.props[k]; val pw = b.width / WALL_PIXELS * u; val ph = b.height / WALL_PIXELS * u; val x = safeLeft + (i * PROP_EVERY - camX * PROP_PACE + stand) * u + shakeX; val y = sy(0f) + 0.03f * u
            if (x > w || x + pw < 0) continue
            at.set(x, y - ph, x + pw, y); c.drawBitmap(b, null, at, pic)
        }
        tiles(c, s.ceiling, PIXELS, 1f, ABOVE - 1f); tiles(c, s.floor, PIXELS, 1f, ABOVE + CEILING)
    }

    /** The same picture again and again from side to side. */
    private fun tiles(c: Canvas, b: Bitmap, pixels: Float, pace: Float, y: Float) {
        val tw = b.width / pixels * unit; val th = b.height / pixels * unit; val from = camX * pace * unit % tw; var x = safeLeft - from + shakeX; while (x > 0f) x -= tw
        val t = top + y * unit + shakeY
        while (x < w) { at.set(floor(x), t, floor(x + tw) + 1f, t + th); c.drawBitmap(b, null, at, pic); x += tw }
    }

    private fun one(c: Canvas, t: Thing, run: Run, s: PlaceArt) {
        val x = sx(t.x); if (x > w + unit * 3 || x < -unit * 3) return
        val u = unit
        when (t.kind) {
            Kind.SPARKER -> {
                val k = 180f / PI.toFloat(); val cx = kotlin.math.cos(t.turn) * t.size; val cy = sin(t.turn) * t.size
                put(c, art.zaps[(time * 14 + t.x).toInt() % 3], x, sy(t.y), t.size * 2 * u, 0.74f * u, -t.turn * k)
                thing(c, art.bulb, x + cx * u, sy(t.y + cy), 0.95f, 90 - t.turn * k); thing(c, art.bulb, x - cx * u, sy(t.y - cy), 0.95f, -90 - t.turn * k)
            }
            Kind.CORK -> if (t.age > CORK_WARN_S) { thing(c, art.cork, x, sy(t.y), 0.92f, sin(time * 30) * 3); if (random.nextInt(4) == 0) bits.one(Bit.PUFF, t.x + 0.9f, t.y, run.vx * 0.3f, 0f, 0.4f, 0.35f) }
            Kind.HEAVY -> thing(c, art.heavies[s.place.ordinal], x, sy(t.bob() - 0.1f), 1f, sin(t.turn * 0.7f + t.x) * 8)
            Kind.SHOT -> thing(c, art.shot, x, sy(t.y), 0.95f, time * 200)
            Kind.BLOT -> thing(c, art.blot, x, sy(t.y), 0.85f, time * 160)
            Kind.BOT -> { val near = t.x - run.x in -1f..5f; val step = (time * (if (near) 9 else 5) + t.x).toInt() and 1; val b = art.bots[t.look * 5 + if (t.age >= 0f) 4 else step + if (near) 2 else 0]; thing(c, b, x, sy(0f) - b.height / PIXELS * u * 0.41f, 0.9f) }
            Kind.BUBBLE -> gift(c, art.bubble, x, t); Kind.MAGNET -> gift(c, art.magnet, x, t); Kind.MINT -> gift(c, art.mint, x, t); Kind.SHAKEN -> gift(c, art.shaken, x, t); Kind.CRATE -> gift(c, art.crate, x, t)
            else -> {}
        }
    }
    private fun gift(c: Canvas, b: Bitmap, x: Float, t: Thing) = thing(c, b, x, sy(t.y + 0.12f * sin(time * 4 + t.x)), 1.02f + 0.06f * sin(time * 7), 7 * sin(time * 3 + t.x))

    private fun press(c: Canvas, t: Thing) {
        val x = sx(t.x); if (x > w + unit * 2 || x < -unit * 2) return
        val mid = t.bob(); val ph = art.press.height / PIXELS * unit; val pw = art.press.width / PIXELS * unit; val rw = art.rod.width / PIXELS * unit; val rh = art.rod.height / PIXELS * unit
        val a = sy(mid + t.size); val b = sy(mid - t.size)
        var y = a - ph * 0.72f; while (y > sy(CEILING)) { at.set(x - rw / 2, y - rh, x + rw / 2, y); c.drawBitmap(art.rod, null, at, pic); y -= rh * 0.985f }
        y = b + ph * 0.72f; while (y < sy(0f)) { at.set(x - rw / 2, y, x + rw / 2, min(y + rh, sy(-1.1f))); c.drawBitmap(art.rod, null, at, pic); y += rh * 0.985f }
        at.set(x - pw / 2, a - ph * 0.92f, x + pw / 2, a + ph * 0.08f); c.drawBitmap(art.press, null, at, pic)
        c.save(); c.scale(1f, -1f, x, b); c.drawBitmap(art.press, null, at.apply { set(x - pw / 2, b - ph * 0.92f, x + pw / 2, b + ph * 0.08f) }, pic); c.restore()
    }

    private fun beam(c: Canvas, t: Thing) {
        if (t.age < 0f) return
        val y = sy(t.y); val lw = art.lamp.width / PIXELS * unit; val lh = art.lamp.height / PIXELS * unit; val on = t.age - BEAM_AIM_S
        val slide = (min(1f, t.age * 5) - 1) * lw + if (on > BEAM_ON_S - 0.15f) -(on - BEAM_ON_S + 0.15f) / 0.15f * lw else 0f
        if (on < 0f) { if ((t.age * 8).toInt() % 3 != 2) { val tw = art.aim.width / PIXELS * unit; val th = art.aim.height / PIXELS * unit; var x = -(t.age * unit * 3 % tw); while (x < w) { at.set(x, y - th / 2, x + tw, y + th / 2); c.drawBitmap(art.aim, null, at, pic); x += tw } } }
        else {
            val k = min(1f, on * 9) * min(1f, (BEAM_ON_S - on) * 8).coerceAtLeast(0.05f) * (1f + 0.08f * sin(time * 40)); val tw = art.beam.width / PIXELS * unit; val th = art.beam.height / PIXELS * unit * k
            var x = -(time * unit * 9 % tw); while (x < w) { at.set(x, y - th / 2, x + tw + 1, y + th / 2); c.drawBitmap(art.beam, null, at, pic); x += tw }
        }
        at.set(slide - lw * 0.1f, y - lh / 2, slide + lw * 0.9f, y + lh / 2); c.drawBitmap(art.lamp, null, at, pic)
        c.save(); c.scale(-1f, 1f, w / 2f, 0f); c.drawBitmap(art.lamp, null, at, pic); c.restore()
    }

    private fun warning(c: Canvas, t: Thing, run: Run) {
        val locked = t.age > CORK_WARN_S - CORK_LOCK_S; val k = if (locked) 1.15f + 0.15f * sin(time * 40) else 0.9f + 0.08f * sin(time * 14)
        thing(c, if (locked) art.hot else art.warn, min(sx(run.x + run.ahead) - safeRight, w.toFloat()) - unit * 0.8f, sy(t.y), k)
    }

    /** Lines that rush by in FIZZ TIME. */
    private fun streaks(c: Canvas) { flat.color = Palette.WHITE.fadeTo(110); for (i in 0 until 9) { val y = sy(0.5f + i * 0.86f); val x = w - (time * 26 + i * 7.3f) % (w / unit + 8) * unit; c.drawRect(x, y, x + (2.5f + i % 3) * unit, y + unit * 0.07f, flat) } }
    private fun Int.fadeTo(a: Int) = this and 0xFFFFFF or (a shl 24)

    // ---- The captain

    private fun captain(c: Canvas, run: Run) {
        val a = hero ?: return; val b = run.body; val x = sx(run.x); val y = sy(b.y); val u = unit
        flat.color = 0x381B1430; val r = u * (0.62f - 0.045f * b.y); at.set(x - r, sy(0.02f) - r * 0.13f, x + r, sy(0.02f) + r * 0.13f); c.drawOval(at, flat)
        if (run.phase != Run.Phase.FLY) { figure(c, a, Pose.OUCH, x, y, spin - 24f); return }
        if (run.safe > 0f && run.fizz <= 0f && (time * 14).toInt() % 3 == 0) return
        val s = 1 + squash * 0.13f
        c.save(); c.scale(s, 2 - s, x, y)
        if (run.fizz > 0f) { val k = if (run.fizz < 0.8f) run.fizz / 0.8f else 1f; val bw = art.blast.width / PIXELS * u * k; val bh = art.blast.height / PIXELS * u * (0.94f + 0.1f * sin(time * 38)); at.set(x + 0.1f * u - bw * 0.93f, y - bh / 2, x + 0.1f * u + bw * 0.07f, y + bh / 2); c.drawBitmap(art.blast, null, at, pic) }
        val ride = b.ride
        if (ride == null) {
            val pose = when { run.boss?.beaten == true && !run.held -> Pose.CHEER; run.held || run.fizz > 0f -> if ((time * 9).toInt() and 1 == 0) Pose.FLY0 else Pose.FLY1; b.onFloor -> Pose.entries[Pose.RUN0.ordinal + (run.x * 1.9f).toInt() % 6]; else -> Pose.FALL0 }
            figure(c, a, pose, x, y, if (run.fizz > 0f) 62f else (-b.vy * 1.6f).coerceIn(-14f, 14f))
        } else ride(c, a, ride, run, x, y)
        c.restore()
        if (run.bubble) thing(c, art.shield, x, y, (if (ride == null) 0.74f else 0.98f) + 0.02f * sin(time * 5), sin(time * 1.4f) * 12)
        if (run.magnet > 0f && (run.magnet > 2f || (time * 6).toInt() and 1 == 0)) thing(c, art.magnet, x + 0.75f * u, y - 0.75f * u, 0.55f, 20 * sin(time * 5))
    }

    private fun figure(c: Canvas, a: HeroArt, pose: Pose, x: Float, y: Float, turn: Float, k: Float = HERO) {
        val b = a.poses[pose.ordinal]; val l = x - HERO_X * unit * k; val t = y - HERO_Y * unit * k
        at.set(l, t, l + b.width / PIXELS * unit * k, t + b.height / PIXELS * unit * k)
        if (turn == 0f) c.drawBitmap(b, null, at, pic) else { c.save(); c.rotate(turn, x, y); c.drawBitmap(b, null, at, pic); c.restore() }
    }

    private fun ride(c: Canvas, a: HeroArt, r: Ride, run: Run, x: Float, y: Float) {
        val u = unit; val k = RIDE; val b = run.body; val go = run.x
        when (r) {
            Ride.BALL -> {
                thing(c, art.ballBack, x, y, k); c.save(); if (b.up) c.scale(1f, -1f, x, y)
                figure(c, a, if (b.onFloor || b.y > b.high - 0.05f) Pose.entries[Pose.RUN0.ordinal + (go * 1.9f).toInt() % 6] else Pose.FALL0, x, y + 0.24f * u, 0f, 0.66f); c.restore()
                thing(c, art.ball, x, y, k, (if (b.up) -1 else 1) * go * 54f); thing(c, art.shine, x, y, k)
            }
            Ride.STOMPER -> {
                val swing = if (b.onFloor) sin(go * 1.5f) else 0.55f; val other = if (b.onFloor) -swing else -0.35f
                fun leg(i: Int, s: Float) = thing(c, art.legs[i], x + (0.06f + s * 0.34f) * u, y + (0.40f - max(0f, if (b.onFloor) kotlin.math.cos(go * 1.5f) * (if (i == 0) -1 else 1) else 0.4f) * 0.20f) * u, 0.80f, -s * 14)
                leg(0, other); thing(c, art.stompBack, x, y - 0.18f * u, k); figure(c, a, Pose.SIT, x + 0.02f * u, y - 0.50f * u, 0f, 0.74f); thing(c, art.stomp, x, y - 0.18f * u, k); leg(1, swing)
                if (!b.onFloor && run.held && b.vy < 0) bits.one(Bit.PUFF, go - 0.1f, b.y - 0.9f, run.vx * 0.8f, -5f, 0.36f, 0.25f, drink())
            }
            Ride.COPTER -> { val t = -b.vy * 1.5f; c.save(); c.rotate(t, x, y); thing(c, art.copterBack, x, y - 0.1f * u, k); figure(c, a, Pose.SIT, x, y - 0.02f * u, 0f, 0.72f); thing(c, art.copter, x, y - 0.1f * u, k); thing(c, art.blades[(time * (if (squash > 0f) 34 else 20)).toInt() % 3], x - 0.09f * u, y - 1.12f * u, k); c.restore() }
            Ride.SCOOTER -> {
                val t = if (b.onFloor) 0f else -b.vy * 1.6f; c.save(); c.rotate(t, x, y)
                thing(c, art.wheel, x - 0.62f * u, y + 0.46f * u, 0.82f, go * 90); thing(c, art.wheel, x + 0.80f * u, y + 0.46f * u, 0.82f, go * 90)
                figure(c, a, Pose.SIT, x - 0.22f * u, y - 0.34f * u, 0f, 0.80f); thing(c, art.scoot, x, y + 0.02f * u, k); c.restore()
                if (random.nextInt(3) == 0) bits.one(Bit.PUFF, go - 1.3f, b.y - 0.2f, run.vx * 0.4f, 1f, 0.35f, 0.3f, drink())
            }
            Ride.BOOTH -> {
                val m = sy(b.mark); path.rewind(); val g = u * 0.34f; for (side in -1..1 step 2) { path.moveTo(x + side * u * 0.86f, m); path.lineTo(x + side * (u * 0.86f + g), m - g * 0.8f); path.lineTo(x + side * (u * 0.86f + g), m + g * 0.8f); path.close() }
                flat.color = Palette.YELLOW; c.drawPath(path, flat); ink.strokeWidth = u * 0.05f; c.drawPath(path, ink)
                thing(c, art.boothBack, x, y, 0.68f); figure(c, a, Pose.FALL0, x + 0.04f * u, y + 0.10f * u, 0f, 0.62f); thing(c, art.booth, x, y, 0.68f)
            }
            Ride.WHALE -> { val t = -b.vy * 1.4f; c.save(); c.rotate(t, x, y); thing(c, art.whale, x, y - 0.04f * u, 0.80f); figure(c, a, Pose.SIT, x, y + 0.42f * u, 0f, 0.52f); thing(c, art.basket, x, y + 0.80f * u, 0.70f); c.restore(); if (run.held && random.nextInt(3) == 0) bits.one(Bit.DROP, go - 1f, b.y + 0.8f, run.vx * 0.6f, 2f, 0.3f, 0.3f, Bits.JETS + 5, 10f) }
        }
    }

    // ---- What the player needs to know

    private val digits = CharArray(16)
    /** Writes a number without making a string of it. */
    private fun number(n: Int, end: Char = ' '): Int { var k = digits.size; if (end != ' ') { digits[--k] = end; digits[--k] = ' ' }; var v = max(0, n); do { digits[--k] = '0' + v % 10; v /= 10 } while (v > 0); return k }
    private fun number(c: Canvas, n: Int, x: Float, y: Float, size: Float, colour: Int, end: Char = ' ') { val k = number(n, end); both(size, colour, 255); c.drawText(digits, k, digits.size - k, x, y, rim); c.drawText(digits, k, digits.size - k, x, y, text) }
    private fun both(size: Float, colour: Int, alpha: Int) { text.textAlign = Paint.Align.LEFT; rim.textAlign = Paint.Align.LEFT; text.textSize = size; rim.textSize = size; rim.strokeWidth = size * 0.24f; text.color = colour; text.alpha = alpha; rim.alpha = alpha }
    private fun line(c: Canvas, s: String, x: Float, y: Float, size: Float, colour: Int, alpha: Int = 255, turn: Float = 0f) {
        both(size, colour, alpha); text.textAlign = Paint.Align.CENTER; rim.textAlign = Paint.Align.CENTER
        val most = w * 0.92f; val long = text.measureText(s); if (long > most) { val z = size * most / long; text.textSize = z; rim.textSize = z }
        if (turn != 0f) { c.save(); c.rotate(turn, x, y) }; c.drawText(s, x, y, rim); c.drawText(s, x, y, text); if (turn != 0f) c.restore()
    }

    private fun told(c: Canvas, run: Run) {
        val z = max(21 * dp, unit * 0.46f); val x = safeLeft + 14 * dp; val y = 10 * dp + z
        number(c, run.metres, x, y, z * 1.12f, Palette.WHITE, 'm')
        val s = z * 0.92f; put(c, art.caps[0], x + s / 2, y + z * 0.86f, s, s); number(c, run.caps, x + s * 1.2f, y + z * 1.2f, z * (0.9f + 0.12f * capBump), Palette.YELLOW)
        val bh = z * 1.5f; val bw = bh * art.shaken.width / art.shaken.height
        for (i in 0 until run.bottles) put(c, art.shaken, x + bw * 0.5f + i * bw * 0.86f, y + z * 2.35f, bw, bh)
        if (goal > 0) { val k = min(1f, run.metres / goal.toFloat()); at.set(x, y + z * 3.4f, x + z * 4, y + z * 3.65f); flat.color = Palette.INK; c.drawRect(at.left - 2 * dp, at.top - 2 * dp, at.right + 2 * dp, at.bottom + 2 * dp, flat); flat.color = Palette.WHITE; c.drawRect(at, flat); at.right = at.left + z * 4 * k; flat.color = Palette.TEAL; c.drawRect(at, flat) }
        val b = run.boss
        if (b != null && !b.beaten && b.time > BOSS_IN_S * 0.7f) { val q = z * 1.25f; val left = w / 2f - (b.whole - 1) * q * 0.55f; for (i in 0 until b.whole) if (i >= b.hits) put(c, art.caps[0], left + i * q * 1.1f, 10 * dp + q * 0.6f, q, q) ; for (i in 0 until b.hits) { flat.color = 0x661B1430; c.drawCircle(left + i * q * 1.1f, 10 * dp + q * 0.6f, q * 0.3f, flat) } }
        if (gotAt < 1.4f) line(c, got, sx(run.x) + unit * 2.2f, sy(run.body.y.coerceIn(1f, 6f) + 1.6f + gotAt * 0.5f), z, gotColour, (255 * min(1f, (1.4f - gotAt) * 4)).toInt(), -4f)
        if (banner < BANNER_S) ribbon(c, z)
        if (hintLeft > 0f && splash >= SPLASH_S && run.phase == Run.Phase.FLY) line(c, hint, w / 2f, top + (HIGH - 0.32f) * unit, z, Palette.WHITE, (255 * min(1f, hintLeft * 3)).toInt())
        if (splash < SPLASH_S) splash(c, run)
    }

    /** A mission that's done, or good news. */
    private fun ribbon(c: Canvas, z: Float) {
        val k = min(1f, min(banner, BANNER_S - banner) * 6); val y = 12 * dp + z * 2f * k - z * 2; text.textSize = z; val half = min(w * 0.46f, text.measureText(bannerText) / 2 + z * 1.6f)
        at.set(w / 2f - half, y, w / 2f + half, y + z * 1.7f); flat.color = Palette.INK; at.offset(4 * dp, 4 * dp); c.drawRect(at, flat); at.offset(-4 * dp, -4 * dp); flat.color = Palette.YELLOW; c.drawRect(at, flat); ink.strokeWidth = 3 * dp; c.drawRect(at, ink)
        text.textAlign = Paint.Align.CENTER; text.color = Palette.INK; val long = text.measureText(bannerText); if (long > half * 1.7f) text.textSize = z * half * 1.7f / long
        put(c, art.bits[Bit.STAR.ordinal], at.left + z * 0.9f, at.centerY(), z, z); c.drawText(bannerText, w / 2f + z * 0.4f, y + z * 1.2f, text)
    }

    /** A strip of the page that says who's coming. */
    private fun splash(c: Canvas, run: Run) {
        val t = splash; val k = if (t < 0.25f) t / 0.25f else if (t > SPLASH_S - 0.25f) (SPLASH_S - t) / 0.25f else 1f; val place = run.place; val u = unit; val x0 = w * (1 - k) * if (t < 1f) 1 else -1
        val cy = top + 4.7f * u; val hh = 1.5f * u; val slant = 0.7f * u
        path.rewind(); path.moveTo(x0 - u, cy - hh + slant); path.lineTo(x0 + w + u, cy - hh - slant); path.lineTo(x0 + w + u, cy + hh - slant); path.lineTo(x0 - u, cy + hh + slant); path.close()
        flat.color = Palette.RED; c.drawPath(path, flat); ink.strokeWidth = u * 0.14f; c.drawPath(path, ink)
        val turn = -Math.toDegrees(kotlin.math.atan2(2 * slant, w + 2 * u).toDouble()).toFloat()
        val b = set?.boss?.get(1); if (b != null) { val bh = 4.3f * u; put(c, b, x0 + w * 0.80f, cy - 0.1f * u + sin(time * 12) * 0.05f * u, bh * b.width / b.height, bh) }
        line(c, place.boss, x0 + w * 0.36f, cy - 0.05f * u, 1.25f * u, Palette.YELLOW, 255, turn)
        words.color = Palette.WHITE; words.textAlign = Paint.Align.CENTER; words.textSize = 0.56f * u; val long = words.measureText(place.threat); if (long > w * 0.6f) words.textSize *= w * 0.6f / long
        c.save(); c.rotate(turn, x0 + w * 0.36f, cy + 0.85f * u); c.drawText(place.threat, x0 + w * 0.36f, cy + 0.85f * u, words); c.restore()
    }

    /** From one place to the next, as if turning over to another panel. */
    private fun wipe(c: Canvas) {
        val t = wipe / WIPE_S; val u = unit; val wide = w * 1.35f; val x = w * 1.2f - (w * 1.2f + wide + 2 * u) * (if (t < 0.38f) t / 0.38f * 0.5f else if (t > 0.62f) 0.5f + (t - 0.62f) / 0.38f * 0.5f else 0.5f)
        path.rewind(); path.moveTo(x + 1.4f * u, -u); path.lineTo(x + wide + 1.4f * u, -u); path.lineTo(x + wide - 1.4f * u, h + u); path.lineTo(x - 1.4f * u, h + u); path.close()
        flat.color = Palette.of(wipeTo); c.drawPath(path, flat); ink.strokeWidth = u * 0.3f; ink.color = Palette.PAPER; c.drawPath(path, ink); ink.color = Palette.INK
        val cx = x + wide / 2; hero?.let { figure(c, it, if ((time * 9).toInt() and 1 == 0) Pose.FLY0 else Pose.FLY1, cx - (1 - 2 * t) * u, h / 2f - 2f * u, -4f, 1.9f) }
        line(c, wipeTo.title, cx, h / 2f + 1.9f * u, 1.5f * u, Palette.YELLOW, 255, -5f)
    }

    /** What's left over on an upright screen is the page that the panel is on. */
    private fun page(c: Canvas) {
        flat.color = Palette.PAPER; c.drawRect(0f, 0f, w.toFloat(), top, flat); c.drawRect(0f, h - top, w.toFloat(), h.toFloat(), flat)
        flat.color = Palette.INK; val l = 4 * dp; c.drawRect(0f, top - l / 2, w.toFloat(), top + l, flat); c.drawRect(0f, h - top - l, w.toFloat(), h - top + l / 2, flat)
    }

    private fun gasp(c: Canvas, run: Run) {
        val u = unit; val cx = w / 2f; val cy = top + 4.9f * u; val k = min(1f, run.since * 6 + if (gotAt < 9f && gotAt < 1f) 1f else 0f); val hw = min(w * 0.46f, 5.2f * u); val hh = 2.5f * u * k
        flat.color = 0x801B1430.toInt(); c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), flat)
        at.set(cx - hw, cy - hh, cx + hw, cy + hh); at.offset(0.14f * u, 0.14f * u); flat.color = Palette.INK; c.drawRect(at, flat); at.offset(-0.14f * u, -0.14f * u); flat.color = Palette.PURPLE; c.drawRect(at, flat); ink.strokeWidth = 0.1f * u; c.drawRect(at, ink)
        if (k < 1f) return
        line(c, "Last gasp!", cx, cy - 1.25f * u, 1.2f * u, Palette.YELLOW, 255, -3f)
        val l = cx - hw * 0.84f; val r = cx + hw * 0.84f; val t = cy - 0.35f * u; val b = cy + 0.45f * u; val long = r - l
        flat.color = Palette.RED; c.drawRect(l, t, r, b, flat); flat.color = Palette.ORANGE; c.drawRect(cx - long * 0.22f, t, cx + long * 0.22f, b, flat); flat.color = Palette.GREEN; c.drawRect(cx - long * 0.075f, t, cx + long * 0.075f, b, flat); c.drawRect(l, t, r, b, ink)
        val bh = 1.7f * u; put(c, art.shaken, l + long * run.needle, (t + b) / 2, bh * art.shaken.width / art.shaken.height, bh, sin(time * 40) * 6)
        for (i in 1 until run.bottles) put(c, art.shaken, cx + (i - run.bottles / 2f) * 0.6f * u, cy + 1.65f * u, 0.55f * u, 0.78f * u)
        line(c, if (gotAt < 0.8f) got else "Tap in the green!", cx, cy + 1.15f * u + if (run.bottles > 1) 0f else 0.5f * u, 0.6f * u, if (gotAt < 0.8f) gotColour else Palette.WHITE)
    }

    private companion object {
        val TITLES = Array(Ride.entries.size) { Ride.entries[it].title + "!" }; val HOWS = Array(Ride.entries.size) { Ride.entries[it].how }
        val BEATEN = Array(Place.entries.size) { Place.entries[it].boss + " fizzled out!" }
        /** What it sounds like to run into each kind of trap. */
        val HURTS = arrayOf(Word.ZAP, Word.CLONK, Word.ZAP, Word.CLONK, Word.CLONK, Word.SPLAT, Word.SPLAT)
    }
}
