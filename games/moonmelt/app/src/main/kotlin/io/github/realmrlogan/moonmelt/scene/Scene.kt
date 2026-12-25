package io.github.realmrlogan.moonmelt.scene

import android.graphics.Bitmap
import android.graphics.BlendMode
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import android.graphics.RectF
import android.graphics.Shader
import io.github.realmrlogan.gamekit.starPath
import io.github.realmrlogan.moonmelt.Fonts
import io.github.realmrlogan.moonmelt.Palette
import io.github.realmrlogan.moonmelt.fade
import io.github.realmrlogan.moonmelt.play.Burn
import io.github.realmrlogan.moonmelt.play.Event
import io.github.realmrlogan.moonmelt.play.Glim
import io.github.realmrlogan.moonmelt.play.HELD_Y
import io.github.realmrlogan.moonmelt.play.LINE
import io.github.realmrlogan.moonmelt.play.Make
import io.github.realmrlogan.moonmelt.play.Night
import io.github.realmrlogan.moonmelt.play.PRISM_R
import io.github.realmrlogan.moonmelt.play.Piece
import io.github.realmrlogan.moonmelt.play.Place
import io.github.realmrlogan.moonmelt.play.Run
import io.github.realmrlogan.moonmelt.play.SOOT_R
import io.github.realmrlogan.moonmelt.play.Stuff
import io.github.realmrlogan.moonmelt.play.Thaw
import io.github.realmrlogan.moonmelt.play.Tint
import io.github.realmrlogan.moonmelt.play.What
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

private const val TALL = 16.2f       // jar units from under the floor to over Luna
private const val UNDER = 0.75f
private const val MOTES = 22
private const val INTRO_S = 2.1f     // the goal is shown big, then goes to its corner

/** Where things go on a screen of this size. All in pixels. */
class Layout(val w: Int, val h: Int, val dp: Float, val safeLeft: Float, val safeRight: Float, widest: Float, val afloat: Boolean) {
    val upright = h > w
    /** For the goal and what's next: beside the jar, or over it if the screen is upright. */
    val strip = if (upright) (if (w >= 600 * dp) 164 else 128) * dp else 0f
    private val foot = if (upright) 78 * dp else 0f
    val unit = min((h - strip - foot) / TALL, if (upright) w / (2 * widest + 1.5f) else (w - 2 * 150 * dp) / (2 * widest + 1.5f))
    private val spare = h - strip - foot - TALL * unit
    val x = w / 2f
    /** The middle of the jar's floor. In a jar that's turned over, the floor is at the top. */
    val y = if (afloat) strip + spare / 2 + UNDER * unit else h - foot - spare / 2 - UNDER * unit
    val up = if (afloat) 1f else -1f
    /** What's left of the screen beside the jar. */
    val side = (w - (2 * widest + 1.5f) * unit) / 2
}

/** Draws the game: the place, the jar and what's in it, Luna, and the goal. */
class Scene(private val art: Art, private val dp: Float) {
    private val halo = Paint(Paint.FILTER_BITMAP_FLAG).apply { blendMode = BlendMode.PLUS }
    private val plain = Paint(Paint.FILTER_BITMAP_FLAG)
    private val flat = Paint(Paint.ANTI_ALIAS_FLAG)
    private val text = Paint(Paint.ANTI_ALIAS_FLAG).apply { typeface = Fonts.display; color = Palette.TEXT }
    private val glows = Array(Glim.ALL.size) { PorterDuffColorFilter(Palette.of(Glim.ALL[it]), PorterDuff.Mode.SRC_IN) }
    private val heat = PorterDuffColorFilter(0xFFFF9A3C.toInt(), PorterDuff.Mode.SRC_IN)
    private val alarm = PorterDuffColorFilter(Palette.ALARM, PorterDuff.Mode.SRC_IN)
    private val white = PorterDuffColorFilter(0xFFFFFFFF.toInt(), PorterDuff.Mode.SRC_IN)
    private val silver = PorterDuffColorFilter(0xFFBFD8FF.toInt(), PorterDuff.Mode.SRC_IN)
    private val at = RectF()
    private val star = Path()
    private val moon = MoonPhase()
    val sparks = Sparks(art.halo)

    private var place: Bitmap? = null
    private var jar: JarArt? = null
    lateinit var layout: Layout private set
    private var time = 0f
    private var intro = 9f
    private var happy = 0f
    private var bump = 0f // the goal's picture jumps when it fills
    private var hold = 0f // the next piece grows into Luna's arms
    private var shake = 0f
    private val mx = FloatArray(MOTES); private val my = FloatArray(MOTES); private val mr = FloatArray(MOTES)

    init { val r = Random(3); for (i in 0 until MOTES) { mx[i] = r.nextFloat(); my[i] = r.nextFloat(); mr[i] = 0.4f + r.nextFloat() } }

    /** Bitmaps made for one size: the place, and the jar if there is one. Slow, so not on the main thread. */
    class Set(val place: Bitmap, val jar: JarArt?, val layout: Layout)

    fun use(s: Set) { place = s.place; jar = s.jar; layout = s.layout }
    val ready get() = place != null

    fun reset(run: Run?) {
        sparks.clear(); intro = if (run == null || run.night === Night.LONG) 9f else 0f; happy = 0f; bump = 0f; hold = 1f; shake = 0f
        words = ""; wordsFor = Int.MIN_VALUE; dropsFor = -1; streakFor = -1
    }

    fun step(dt: Float) {
        time += dt; intro += dt
        happy = max(0f, happy - dt); bump = max(0f, bump - dt * 2.2f); hold = min(1f, hold + dt * 5f); shake = max(0f, shake - dt * 1.6f)
        sparks.step(dt)
    }

    fun see(e: Event) {
        when (e.what) {
            What.MELT -> { val c = Palette.of(e.glim); sparks.burst(e.x, e.y, e.size, c, 8 + e.glim.ordinal, 4f + e.size * 2.5f); sparks.ring(e.x, e.y, e.size, c); if (e.glim.ordinal >= Glim.OWL.ordinal) { happy = 1.5f; shake = 0.5f } }
            What.STREAK -> sparks.streak(e.x, e.y, e.n)
            What.THAW -> { sparks.burst(e.x, e.y, e.size, 0xFFBFEBFF.toInt(), 14, 5f); bump = 1f }
            What.BURN -> { sparks.burst(e.x, e.y, e.size, 0xFFFF8A2E.toInt(), 16, 6f, gravity = 3f); sparks.ring(e.x, e.y, e.size, 0xFFFF8A2E.toInt()); bump = 1f }
            What.PRISM -> { sparks.burst(e.x, e.y, 0.6f, 0xFFFF7AD9.toInt(), 8, 7f); sparks.burst(e.x, e.y, 0.6f, 0xFF5BD6FF.toInt(), 8, 7f) }
            What.BLOW -> { for (i in -2..2) sparks.burst(i * 1.8f, 0.6f, 0.5f, 0xFFCFE4FF.toInt(), 7, 7f, gravity = 16f); shake = 0.35f }
            What.MOONBURST -> { for (i in 1..3) sparks.ring(e.x, e.y, i * 2f, 0xFFFFE9A8.toInt()); sparks.burst(e.x, e.y, 2f, 0xFFFFE9A8.toInt(), 60, 14f, big = 0.6f); happy = 3f; shake = 1f }
            What.GOAL -> { happy = 9f; bump = 1f; for (i in -2..2) sparks.burst(i * 2f, 6f, 1f, Palette.GOLD, 14, 11f, big = 0.45f) }
            What.DROP -> hold = 0f
            else -> Unit
        }
    }

    // ---- The first screen

    /** A Moon as [full] as the player has made it, with animals floating round it. */
    fun drawTitle(c: Canvas, full: Float, met: BooleanArray) {
        c.drawBitmap(place ?: return, 0f, 0f, null)
        val w = layout.w; val h = layout.h
        val x = if (layout.upright) w / 2f else w * 0.755f; val y = if (layout.upright) h * 0.315f else h * 0.47f
        val r = if (layout.upright) min(w * 0.235f, h * 0.14f) else min(h * 0.245f, w * 0.135f)
        aura(c, x, y, r * (1.02f + 0.03f * sin(time * 1.3f)), glows[10], 70 + (150 * full).toInt())
        motes(c)
        for (pass in 0..1) {
            if (pass == 1) moon.draw(c, art.animal(Glim.MOON, if (full >= 0.999f) Mood.HAPPY else mood(0, 0f)), x, y, r, full)
            for (i in 0..5) { // the near half of the ring goes over the Moon
                val a = time * 0.28f + i * PI.toFloat() / 3; val near = sin(a)
                if ((near > 0) != (pass == 1)) continue
                val g = Glim.ALL[ROUND[i]]; val s = r * (0.17f + 0.025f * ROUND[i]) * (0.88f + 0.16f * near)
                val px = x + cos(a) * r * 1.46f; val py = y + near * r * 0.5f + cos(a) * r * 0.22f + sin(time * 1.7f + i) * r * 0.05f
                val known = met[ROUND[i]]
                if (known) aura(c, px, py, s, glows[ROUND[i]], 150)
                animal(c, g, mood(i + 1, 0f), px, py, s, 10f * sin(time + i), 0f, 0f, if (known) 255 else 130)
            }
        }
        val lx = x + r * 1.15f * cos(time * 0.55f); val ly = y - r * 1.32f + r * 0.13f * sin(time * 1.9f)
        luna(c, lx, ly, r * 0.36f, 0.3f * sin(time * 0.55f))
    }

    // ---- A night

    fun draw(c: Canvas, run: Run) {
        val l = layout; val u = l.unit; val jar = jar ?: return
        c.drawBitmap(place ?: return, 0f, 0f, null)
        motes(c)
        c.save()
        if (shake > 0f) c.translate(sin(time * 61f) * shake * 4 * dp, cos(time * 53f) * shake * 3 * dp)
        c.translate(l.x, l.y)
        c.rotate(-run.pile.lean * DEGREES, 0f, 5f * u * l.up)
        c.drawBitmap(jar.back, jar.left, jar.top, plain)

        for (g in run.night.pegs) peg(c, g.x * u, g.y * u * l.up, g.r * u, g.spin * run.time * 360f * l.up)
        val over = run.over && !run.won
        for (p in run.pile.pieces) if (p.live && p.stuff != Stuff.SOOT) { // all the light first, so that it falls on every neighbour
            val a = if (p.frosted) 45 else (if (over) 70 else 150) + (105 * heatOf(p)).toInt()
            aura(c, p.x * u, p.y * u * l.up, p.r * u * (1f + 0.12f * heatOf(p)), if (p.stuff == Stuff.PRISM) white else glows[p.glim.ordinal], a)
        }
        for (p in run.pile.pieces) if (p.live) piece(c, p, run)
        if (run.danger > 0.05f) line(c, run)
        c.drawBitmap(jar.front, jar.left, jar.top, plain)
        if (!run.over) aim(c, run)
        sparks.draw(c, u, l.up)
        lunaAt(c, run)
        c.restore()
        hud(c, run)
    }

    private fun heatOf(p: Piece) = min(1f, p.hot / 1.1f)

    private fun piece(c: Canvas, p: Piece, run: Run) {
        val u = layout.unit; val x = p.x * u; val y = p.y * u * layout.up; val r = p.r * u; val turn = p.turn * DEGREES * layout.up
        when (p.stuff) {
            Stuff.SOOT -> sprite(c, art.soot, x, y, p.r / SOOT_R * SOOT_R * u * 1.12f, turn, 255)
            Stuff.PRISM -> { sprite(c, art.prism, x, y, r * ROOM, turn, 255) }
            Stuff.GLASS -> {
                val m = when { p.frosted -> Mood.BLINK; happy > 0f || p.age < 0.8f && p.chain > 0 -> Mood.HAPPY; run.over && !run.won || p.above > 0.4f || run.danger > 0.5f -> Mood.WORRIED; else -> mood(p.id, 0f) }
                animal(c, p.glim, m, x, y, r, turn, p.knock * 0.13f * sin(p.age * 34f), heatOf(p), 255)
                if (p.frosted) sprite(c, art.frost, x, y, r * ROOM, turn, 255)
            }
        }
    }

    /** Everyone blinks now and then, each in their own time. */
    private fun mood(id: Int, shift: Float): Mood { val t = (time + shift + id * 1.37f) % (3.1f + id % 5 * 0.7f); return if (t < 0.14f) Mood.BLINK else Mood.CALM }

    private fun animal(c: Canvas, g: Glim, m: Mood, x: Float, y: Float, r: Float, turn: Float, squash: Float, hot: Float, alpha: Int) {
        val s = r * ROOM
        c.save(); c.translate(x, y); c.scale(1 + squash, 1 - squash)
        at.set(-s, -s, s, s); plain.alpha = alpha
        c.save(); c.rotate(turn); c.drawBitmap(art.animal(g, m), null, at, plain); c.restore()
        c.drawBitmap(art.marble(g), null, at, plain) // the light on the glass stays put while the animal rolls
        plain.alpha = 255
        if (hot > 0f) { halo.colorFilter = heat; halo.alpha = (150 * hot).toInt(); val q = r * 1.25f; at.set(-q, -q, q, q); c.drawBitmap(art.halo, null, at, halo) }
        c.restore()
    }

    private fun sprite(c: Canvas, b: Bitmap, x: Float, y: Float, r: Float, turn: Float, alpha: Int) {
        c.save(); c.translate(x, y); c.rotate(turn); at.set(-r, -r, r, r); plain.alpha = alpha; c.drawBitmap(b, null, at, plain); plain.alpha = 255; c.restore()
    }

    private fun glow(c: Canvas, x: Float, y: Float, r: Float, tint: PorterDuffColorFilter, alpha: Int) {
        halo.colorFilter = tint; halo.alpha = alpha.coerceIn(0, 255); at.set(x - r, y - r, x + r, y + r); c.drawBitmap(art.halo, null, at, halo)
    }

    /** Light round something of radius [r]. */
    private fun aura(c: Canvas, x: Float, y: Float, r: Float, tint: PorterDuffColorFilter, alpha: Int) {
        halo.colorFilter = tint; halo.alpha = alpha.coerceIn(0, 255); val q = r * 2; at.set(x - q, y - q, x + q, y + q); c.drawBitmap(art.aura, null, at, halo)
    }

    private fun peg(c: Canvas, x: Float, y: Float, r: Float, turn: Float) { if (r > layout.unit * 0.8f) sprite(c, art.gear, x, y, r * 1.06f, turn, 255) else sprite(c, art.peg, x, y, r * 1.08f, 0f, 255) }

    private fun line(c: Canvas, run: Run) {
        val u = layout.unit; val w = run.night.jar.mouth * u; val y = LINE * u * layout.up
        val a = (70 + 160 * run.danger * (0.6f + 0.4f * sin(time * 11f))).toInt()
        halo.colorFilter = alarm; halo.alpha = a.coerceIn(0, 255); at.set(-w, y - 0.5f * u, w, y + 0.5f * u); c.drawBitmap(art.halo, null, at, halo)
        flat.style = Paint.Style.STROKE; flat.strokeWidth = 0.08f * u; flat.color = Palette.ALARM.fade(a); c.drawLine(-w, y, w, y, flat); flat.style = Paint.Style.FILL
    }

    /** A thread of light down to where the next piece will land. */
    private fun aim(c: Canvas, run: Run) {
        if (!run.ready) return
        val u = layout.unit; val end = run.landing(run.aim); var y = HELD_Y - run.held.r - 0.5f
        flat.color = 0x8CFFFFFF.toInt()
        val drift = time * 1.4f % 0.62f
        while (y - drift > end) { c.drawCircle(run.aim * u, (y - drift) * u * layout.up, 0.055f * u, flat); y -= 0.62f }
    }

    private fun lunaAt(c: Canvas, run: Run) {
        val u = layout.unit; val x = run.aim * u; val r = if (run.heldStuff == Stuff.PRISM) PRISM_R else run.held.r
        val bob = sin(time * 3.1f) * 0.06f
        luna(c, x, (HELD_Y + r * 0.72f + 0.62f + bob) * u * layout.up, 1.2f * u, 0f)
        if (run.over) return
        val s = r * u * (0.35f + 0.65f * hold); val y = (HELD_Y + bob) * u * layout.up
        if (run.heldStuff == Stuff.PRISM) { aura(c, x, y, s, white, 130); sprite(c, art.prism, x, y, s * ROOM, time * 40f, 255) }
        else { aura(c, x, y, s, glows[run.held.ordinal], 150); animal(c, run.held, mood(3, 0f), x, y, s, 0f, 0f, 0f, if (run.ready) 255 else 190) }
    }

    /** Luna the moth. [r] is half her width with her wings open. */
    private fun luna(c: Canvas, x: Float, y: Float, r: Float, tilt: Float) {
        glow(c, x, y, r * 1.7f, silver, 60)
        val beat = 0.62f + 0.38f * abs(sin(time * 7.5f))
        c.save(); c.translate(x, y); c.rotate(tilt * DEGREES)
        for (s in 0..1) { c.save(); c.scale(if (s == 0) beat else -beat, 1f); at.set(-r, -r, r, r); c.drawBitmap(art.wing, null, at, plain); c.restore() }
        val b = r * 0.62f; at.set(-b, -b * 0.95f, b, b * 1.05f); c.drawBitmap(art.luna, null, at, plain)
        c.restore()
    }

    /** Specks of light drifting about: up in the lagoon, down like snow everywhere else. */
    private fun motes(c: Canvas) {
        val l = layout; val span = l.h * 1.1f; halo.colorFilter = silver
        for (i in 0 until MOTES) {
            val drift = time * (0.012f + 0.02f * mr[i]); val k = (my[i] + if (l.afloat) 1000 - drift else drift) % 1f
            val x = mx[i] * l.w + sin(time * 0.6f * mr[i] + i) * 14 * dp; val y = k * span - 0.05f * l.h; val r = 5 * dp * mr[i]
            halo.alpha = (90 + 60 * sin(time * 1.6f + i * 2)).toInt(); at.set(x - r, y - r, x + r, y + r); c.drawBitmap(art.halo, null, at, halo)
        }
    }

    // ---- What to do, and how it's going. Texts are made anew only when they change.

    private var words = ""; private var wordsFor = Int.MIN_VALUE
    private var drops = ""; private var dropsFor = -1
    private var streak = ""; private var streakFor = -1
    private val panel = RectF()

    private fun hud(c: Canvas, run: Run) {
        val l = layout; val long = run.night === Night.LONG
        val big = if (l.upright) (l.strip - 50 * dp) else min(l.side * 0.44f, l.h * 0.15f).coerceIn(44 * dp, 104 * dp)
        val x0 = l.safeLeft + 12 * dp; val y0 = 10 * dp
        val fig = big * 0.42f
        // The goal and the stars.
        val w = if (l.upright) min(l.w * 0.44f, 250 * dp) else min(l.side - l.safeLeft - 14 * dp, big * 2.35f)
        val row = big * 0.36f
        panel.set(x0, y0, x0 + w, y0 + big + (if (long) row * 0.4f else row * 2.15f))
        if (l.upright && !long) panel.bottom = min(panel.bottom, y0 + l.strip - 6 * dp)
        flat.color = Palette.PANEL; c.drawRoundRect(panel, 18 * dp, 18 * dp, flat)
        val value = if (long) run.score else run.done
        if (value != wordsFor) { wordsFor = value; words = if (long) "$value" else "${min(value, run.night.goal.n)}/${run.night.goal.n}" }
        val cx = x0 + big * 0.52f; val cy = y0 + big * 0.52f; val k = intro.let { if (it < INTRO_S) 0f else min(1f, (it - INTRO_S) * 2.6f) }.let { it * it * (3 - 2 * it) }
        text.textSize = fit(words, w - big * 1.12f, big * 0.44f); text.color = Palette.TEXT; text.textAlign = Paint.Align.LEFT
        c.drawText(words, x0 + big * 1.04f, cy + text.textSize * 0.36f, text)
        if (!long) {
            val sy = y0 + big + row * 0.45f; val step = if (l.upright) 0f else row * 0.98f
            if (dropsFor != run.drops) { dropsFor = run.drops; drops = "${run.drops}/${run.night.par}" }
            if (streakFor != run.best) { streakFor = run.best; streak = "×${run.best}/${run.night.streak}" }
            mark(c, x0 + row * 0.62f, sy, row, drops, run.drops <= run.night.par, true)
            mark(c, x0 + row * 0.62f + (if (l.upright) w * 0.5f else 0f), sy + step, row, streak, run.best >= run.night.streak, false)
        }
        if (!l.upright) ladder(c, run, x0, panel.bottom + 12 * dp, w) else row(c, run)
        next(c, run, big)
        val pop = 1f + 0.25f * bump * abs(sin(bump * 6f))
        if (long) figure(c, MADE[run.biggest.ordinal], cx, cy, fig * pop)
        else if (k < 1f) { // it starts out big in the middle, with a line about what to do
            val r = min(l.w, l.h) * 0.17f; val mx = l.x; val my = l.h * 0.42f; val a = 1 - k
            flat.color = 0x000A0620 or ((150 * a).toInt() shl 24); c.drawRect(0f, 0f, l.w.toFloat(), l.h.toFloat(), flat)
            val inn = min(1f, intro * 4f); figure(c, run.night.goal, mx + (cx - mx) * k, my + (cy - my) * k, (r + (fig - r) * k) * (0.6f + 0.4f * inn))
            text.textAlign = Paint.Align.CENTER; text.color = Palette.TEXT.fade((255 * a * inn).toInt())
            val s = tell(run.night); text.textSize = fit(s, l.w * 0.8f, 34 * dp * (if (min(l.w, l.h) > 560 * dp) 1.4f else 1f)); c.drawText(s, mx, my + r + text.textSize * 1.6f, text)
            tip(run.night)?.let { t -> text.color = Palette.SOFT.fade((255 * a * inn).toInt()); text.textSize = fit(t, l.w * 0.8f, text.textSize * 0.62f); c.drawText(t, mx, my + r + text.textSize * 5.2f, text) }
        } else figure(c, run.night.goal, cx, cy, fig * pop)
        if (run.night.index == 0 && run.drops == 0 && k >= 1f) finger(c, run)
    }

    private fun mark(c: Canvas, x: Float, y: Float, s: Float, words: String, on: Boolean, first: Boolean) {
        flat.color = if (on) Palette.GOLD else Palette.STAR_OFF; c.drawPath(starPath(star, x, y, s * 0.42f), flat)
        text.textAlign = Paint.Align.LEFT; text.color = if (on || !first) Palette.TEXT else Palette.SOFT; text.textSize = s * (if (layout.upright) 0.54f else 0.6f); c.drawText(words, x + s * 0.62f, y + s * 0.22f, text)
    }

    private fun figure(c: Canvas, goal: io.github.realmrlogan.moonmelt.play.Goal, x: Float, y: Float, r: Float) {
        when (goal) {
            is Make -> { aura(c, x, y, r, glows[goal.glim.ordinal], 140); animal(c, goal.glim, mood(2, 0f), x, y, r, 0f, 0f, 0f, 255) }
            is Thaw -> { aura(c, x, y, r, silver, 110); animal(c, Glim.SNAIL, Mood.BLINK, x, y, r, 0f, 0f, 0f, 255); sprite(c, art.frost, x, y, r * ROOM, 0f, 255) }
            is Burn -> { aura(c, x, y, r, heat, 150); sprite(c, art.soot, x, y, r * 1.05f, 0f, 255) }
        }
    }

    /** What comes after the piece in Luna's arms. */
    private fun next(c: Canvas, run: Run, big: Float) {
        val l = layout; val r = big * 0.36f
        val x = if (l.upright) l.w * 0.63f else l.w - l.safeRight - 12 * dp - r * 1.5f; val y = if (l.upright) 12 * dp + r * 1.4f else 10 * dp + l.pauseRoom + r * 1.7f
        flat.color = Palette.PANEL; c.drawCircle(x, y, r * 1.45f, flat)
        if (run.nextStuff == Stuff.PRISM) sprite(c, art.prism, x, y, r * 0.9f, time * 40f, 255)
        else animal(c, run.next, Mood.CALM, x, y, r * (0.6f + 0.1f * run.next.ordinal), 0f, 0f, 0f, 255)
    }
    private val Layout.pauseRoom get() = (if (min(w, h) >= 600 * dp) 78 else 64) * dp

    /** The animals in order, three to a line, so it's plain what comes of what. */
    private fun ladder(c: Canvas, run: Run, x: Float, y: Float, w: Float) {
        val room = layout.h - y - 14 * dp; val s = min(w / 3f, room / 4f)
        if (s < 26 * dp) return
        panel.set(x, y, x + 3 * s, y + 4 * s); flat.color = Palette.PANEL; c.drawRoundRect(panel, 18 * dp, 18 * dp, flat)
        for (i in Glim.ALL.indices) step(c, run, i, x + s * (i % 3 + 0.5f), y + s * (i / 3 + 0.5f), s * 0.40f)
    }

    private fun row(c: Canvas, run: Run) {
        val s = min((layout.w - 24 * dp) / 11f, 58 * dp); val y = layout.h - 78 * dp + (if (layout.afloat) 12 * dp else 0f); val room = layout.w - 24 * dp - 92 * dp; val q = min(s, room / 11f)
        for (i in Glim.ALL.indices) step(c, run, i, 14 * dp + q * (i + 0.5f), y + 40 * dp, q * 0.44f)
    }

    private fun step(c: Canvas, run: Run, i: Int, x: Float, y: Float, r: Float) {
        val g = Glim.ALL[i]; val goal = run.night.goal
        if (goal is Make && goal.glim == g && run.night !== Night.LONG) { flat.color = 0x80FFD25A.toInt(); c.drawCircle(x, y, r * 1.16f, flat) }
        animal(c, g, Mood.CALM, x, y, r * (0.74f + 0.024f * i), 0f, 0f, 0f, 255)
    }

    /** For the very first drop: a fingertip that shows how. */
    private fun finger(c: Canvas, run: Run) {
        val u = layout.unit; val x = layout.x + sin(time * 1.6f) * 2.6f * u; val y = layout.y + 6f * u * layout.up
        glow(c, x, y, 1.5f * u, white, 120); flat.color = 0xCCFFFFFF.toInt(); c.drawCircle(x, y, 0.5f * u, flat)
        text.textAlign = Paint.Align.CENTER; text.color = Palette.TEXT; text.textSize = fit(HOW, run.night.jar.mouth * 1.9f * u, 1.0f * u); c.drawText(HOW, layout.x, y + 2f * u, text)
    }

    private fun fit(s: String, room: Float, size: Float): Float { text.textSize = size; val w = text.measureText(s); return if (w > room) size * room / w else size }

    private var toldFor: Night? = null; private var told = ""
    private fun tell(n: Night): String { if (toldFor !== n) { toldFor = n; told = sayGoal(n) }; return told }

    companion object {
        private val MADE = Array(Glim.ALL.size) { Make(Glim.ALL[it]) }
        private const val DEGREES = (180 / PI).toFloat()
        private const val HOW = "Slide, then let go"
        private val ROUND = intArrayOf(0, 7, 3, 9, 5, 8)

        fun sayGoal(n: Night) = when (val g = n.goal) {
            is Make -> if (g.n == 1) "Make ${if (g.glim == Glim.OWL) "an" else if (g.glim == Glim.MOON) "the" else "a"} ${g.glim.title}" else "Make ${g.n} ${g.glim.many}"
            is Thaw -> "Thaw ${g.n} friends"
            is Burn -> "Clear ${g.n} soot"
        }

        /** Said once, where something new begins. */
        private fun tip(n: Night): String? = when (n.index) {
            0 -> "Two the same melt together"
            6 -> "Melt glass beside them: it gets hot!"
            12 -> "The wheel carries glass round"
            13 -> "Hot glass burns it away"
            18 -> "Down here, glass floats up"
            24 -> "Hold on, the jar rocks!"
            else -> null
        }

        /** The middle of a place's picture that fits the screen, at the screen's own size, and the jar. */
        fun make(assets: android.content.res.AssetManager, where: Place, night: Night?, tint: Tint, w: Int, h: Int, dp: Float, safeLeft: Float, safeRight: Float): Set {
            val src = assets.picture("places/${where.name.lowercase()}")
            val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            val k = max(w / src.width.toFloat(), h / src.height.toFloat()); val c = Canvas(out)
            val x = (w - src.width * k) / 2; val y = (h - src.height * k) / 2
            c.drawBitmap(src, null, RectF(x, y, x + src.width * k, y + src.height * k), Paint(Paint.FILTER_BITMAP_FLAG or Paint.DITHER_FLAG))
            src.recycle()
            c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), Paint().apply { shader = LinearGradient(0f, 0f, 0f, h * 0.3f, 0x59100828, 0, Shader.TileMode.CLAMP) })
            out.setHasAlpha(false); out.prepareToDraw()
            val layout = Layout(w, h, dp, safeLeft, safeRight, night?.jar?.widest ?: 5f, night?.place?.afloat == true || night == null && where.afloat)
            return Set(out, night?.let { JarArt(it.jar, tint, layout.unit, it.place.afloat) }, layout)
        }
    }
}
