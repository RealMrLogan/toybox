package io.github.realmrlogan.jawbreaker.run

import android.graphics.Canvas
import android.graphics.RectF
import io.github.realmrlogan.jawbreaker.art.BoltIcon
import io.github.realmrlogan.jawbreaker.art.BossArt
import io.github.realmrlogan.jawbreaker.art.GearIcon
import io.github.realmrlogan.jawbreaker.art.Glyphs
import io.github.realmrlogan.jawbreaker.art.HazardArt
import io.github.realmrlogan.jawbreaker.art.Metal
import io.github.realmrlogan.jawbreaker.art.MachineArt
import io.github.realmrlogan.jawbreaker.art.Panel
import io.github.realmrlogan.jawbreaker.art.Scenery
import io.github.realmrlogan.jawbreaker.art.Sprite
import io.github.realmrlogan.jawbreaker.art.TrackArt
import io.github.realmrlogan.jawbreaker.art.WeatherArt
import io.github.realmrlogan.jawbreaker.art.fade
import io.github.realmrlogan.jawbreaker.art.label
import io.github.realmrlogan.jawbreaker.art.line
import io.github.realmrlogan.jawbreaker.art.polygon
import io.github.realmrlogan.jawbreaker.art.solid
import io.github.realmrlogan.jawbreaker.art.starShape
import io.github.realmrlogan.jawbreaker.art.text
import io.github.realmrlogan.jawbreaker.garage.Look
import io.github.realmrlogan.jawbreaker.garage.Outcome
import io.github.realmrlogan.jawbreaker.garage.Part
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private val PEDALS = listOf(Button.PAUSE, Button.BRAKE, Button.GAS, Button.GADGET, Button.BOOST)
private val PAUSED = listOf(Button.GARAGE, Button.SOUND, Button.RESUME)
private val LOST = listOf(Button.GARAGE, Button.AGAIN)
private val STUCK = listOf(Button.GARAGE)
private val ON = listOf(Button.NEXT)
private val WON = listOf(Button.GARAGE, Button.AGAIN, Button.NEXT)

private const val VIEW_H = 11.5f   // metres of world from top to bottom, standing still
private const val VIEW_FAST = 2.2f // and this much more at full speed, to see what is coming
private const val FULL_SPEED = 22f
private val GAUGES = arrayOf("Armour", "Boost", "Rage")
private const val NAME_W = 66f     // width of a gauge's name plate
private const val PARTICLES = 180
private const val HINT_S = 4f
private const val RESULT_DELAY_S = 0.9f // so a thumb still on the gas doesn't skip the result

private val FLAME = Glyphs.of(Part.BOOST)
private const val FROST = 0xFFE4F6FC.toInt()
private const val SMOKE = 1 shl 1 // which kinds of particle to draw, by their place in the list
private const val REST = SMOKE.inv()

/** Paints a [Run] and says which button is where. Knows nothing about views, so it can be drawn anywhere. */
class RunScene(
    private val run: Run,
    levels: Map<Part, Int>,
    private val w: Int,
    private val h: Int,
    density: Float,
    private val hasNext: Boolean = false,
    look: Look = Look(),
    /** Golden gears found on this track before, one bit for each. */
    private val kept: Int = 0,
    /** The longest endless run so far; null on a track with an end. */
    private val farthest: Int? = null,
    /** Whether the same run can be driven again; see [RunView]. */
    private val retry: Boolean = true,
    private val soundOn: () -> Boolean = { true },
    private val onEvent: (Event) -> Unit = {},
) {
    /** Size unit of the controls: grows with the screen, but no more than thumbs need. */
    private val u = minOf(h / 380f, 1.5f * density)
    private val tallBoss = when (run.boss) { is Claw, is Overlord -> 3f; is Dynamo -> 3.4f; is Avalanche -> 1.5f; else -> 0f }
    private var viewH = VIEW_H + tallBoss
    private val scenery = Scenery(w, h, run.track.theme, h / VIEW_H)
    private val art = (run.track.waves.flatMap { it.kinds.toList() } + run.player.kind + if (run.rivalX < Float.MAX_VALUE) listOf(Trail.giant(run.track.theme)) else emptyList()).distinct()
        .associateWith { MachineArt(it, if (it.isPlayers) run.player.spec else specOf(it), if (it.isPlayers) levels else emptyMap(), look, h / VIEW_H) }
    private val goal = run.track.aim.goal
    private val prizeArt = if (!goal.hasPrize) null else if (goal == Goal.CHASE) MachineArt(Kind.HAULER, specOf(Kind.HAULER), scale = h / VIEW_H, gilded = true)
        else Trail.giant(run.track.theme).let { MachineArt(it, specOf(it), scale = 1.75f * h / VIEW_H) }
    private val ask = when {
        goal != Goal.FINISH -> goal.ask.replace("%", "${run.track.aim.need}")
        run.track.overdrive -> "Overdrive! Tougher hunters, and more"
        else -> "Eat ${run.track.eatTarget} for a star"
    }
    /** What the second star takes. */
    private val starLine = if (run.track.overdrive) ask else "Second star: " + goal.star.replaceFirstChar(Char::lowercase).replace("%", "${run.countTarget}")
    private val paintwork = look.coat.light
    private val bossArt = run.boss?.let(BossArt::of)
    private val hazards = HazardArt(h / VIEW_H)
    private val trackArt = TrackArt(h / VIEW_H)
    private val gear = GearIcon(0.62f * h / VIEW_H)
    private val weather = WeatherArt(run.track, w.toFloat(), h.toFloat())

    /** Set when the run is over and its rewards are known. */
    var outcome: Outcome? = null

    private var camX = run.player.x
    private var camY = run.player.y
    private var shake = 0f
    private var time = 0f
    private var sinceOver = 0f

    val buttons: Map<Button, RectF> = run {
        val big = 104 * u; val small = 80 * u; val gap = 14 * u; val side = 22 * u; val bottom = h - 16 * u
        mapOf(
            Button.BRAKE to RectF(side, bottom - big, side + big, bottom),
            Button.GADGET to RectF(side + big + gap, bottom - small, side + big + gap + small, bottom),
            Button.GAS to RectF(w - side - big, bottom - big, w - side, bottom),
            Button.BOOST to RectF(w - side - big - gap - small, bottom - small, w - side - big - gap, bottom),
            Button.PAUSE to RectF(w - 194 * u, 10 * u, w - 142 * u, 56 * u),
            Button.GARAGE to RectF(), Button.SOUND to RectF(), Button.RESUME to RectF(), Button.AGAIN to RectF(), Button.NEXT to RectF(),
        )
    }

    /** Spreads [row] across the bottom of the plate; how many buttons there are depends on how the run stands. */
    private fun spread(row: List<Button>) = row.forEachIndexed { i, b ->
        val wide = (344 * u - (row.size - 1) * 10 * u) / row.size
        val x = w / 2f - 172 * u + i * (wide + 10 * u)
        buttons.getValue(b).set(x, h / 2f + 74 * u, x + wide, h / 2f + 126 * u)
    }
    private val live get() = when {
        run.phase == Phase.PAUSED -> PAUSED
        !run.over -> PEDALS
        !showingResult -> emptyList()
        !retry -> if (run.phase == Phase.WON) ON else STUCK
        run.phase == Phase.WON && hasNext -> WON
        else -> LOST
    }
    private val resultPlate = RectF(w / 2f - 184 * u, h / 2f - 146 * u, w / 2f + 184 * u, h / 2f + 142 * u)
    val showingResult get() = run.over && sinceOver > RESULT_DELAY_S

    /** The button under a thumb. The pedals reach up a little and out to the edges of the screen, as thumbs do. */
    fun buttonAt(x: Float, y: Float): Button? {
        val row = live
        if (row !== PEDALS) spread(row)
        return row.firstOrNull { b ->
            val r = buttons.getValue(b)
            when {
                row !== PEDALS -> x > r.left - 4 * u && x < r.right + 4 * u && y > r.top - 6 * u && y < r.bottom + 6 * u
                b == Button.PAUSE -> x > r.left - 8 * u && x < r.right + 8 * u && y < r.bottom + 10 * u
                else -> y > r.top - 22 * u && (b == Button.BRAKE || x > r.left - 7 * u) && (b == Button.GAS || x < r.right + 7 * u)
            }
        }
    }

    // Sparks, smoke, scrap and flying bolts share one pool.
    private enum class Bit { SPARK, SMOKE, SCRAP, BOLT, BLAST, PULSE }
    private val bit = Array(PARTICLES) { Bit.SPARK }
    private val px = FloatArray(PARTICLES); private val py = FloatArray(PARTICLES)
    private val pvx = FloatArray(PARTICLES); private val pvy = FloatArray(PARTICLES)
    private val life = FloatArray(PARTICLES); private val span = FloatArray(PARTICLES)
    private val tint = IntArray(PARTICLES)
    private var next = 0
    private var puff = 0f
    private val rnd = Random(1)

    private val sparkPaint = line(Metal.GLOW, 0.07f)
    private val smokePaint = solid(Metal.IRON)
    private val scrapPaint = solid(Metal.STEEL)
    private val scrapEdge = line(Metal.SOOT, 0.05f)
    private val chunk = polygon(-0.28f, -0.12f, 0.1f, -0.2f, 0.3f, 0.06f, 0.02f, 0.2f, -0.24f, 0.12f)
    private val mineBody = solid(Metal.IRON)
    private val mineLamp = solid(Metal.HOT)
    private val bolt = BoltIcon(0.34f * h / VIEW_H)

    private val plate = Panel(Metal.GUN_LIGHT, Metal.GUN)
    private val plateDown = Panel(Metal.IRON, Metal.GUN)
    private val hot = Panel(Metal.HOT, 0xFFB23A08.toInt())
    private val yellow = Panel(Metal.YELLOW, Metal.YELLOW_DARK)
    private val dark = Panel(Metal.IRON, Metal.SOOT)
    private val white = text(Metal.STEEL_LIGHT)
    private val ink = text(Metal.SOOT)
    private val gold = text(Metal.GLOW)
    private val well = solid(Metal.SOOT)
    private val meter = solid(Metal.GREEN)
    private val starWhite = solid(Metal.STEEL_LIGHT)
    private val dim = solid(fade(Metal.SOOT, 0.6f))
    private val alarm = solid(Metal.HOT)
    private val star = solid(Metal.YELLOW); private val noStar = solid(Metal.GUN)
    private val starPath = starShape()
    private var callout = ""; private var calloutLeft = 0f
    private var shownCount = -1; private var countText = ""
    private var shownBolts = -1; private var boltText = ""
    private val r = RectF()

    private var nextHint = 0
    private var hint = ""; private var hintLeft = 0f

    /** Moves the camera and the effects on by [dt]; the rules have already stepped. */
    fun advance(dt: Float) {
        time += dt
        if (run.over) sinceOver += dt
        for (i in run.events.indices) { show(run.events[i]); onEvent(run.events[i]) }
        run.events.clear()
        val p = run.player
        val high = (run.track.groundY(p.x) - p.y - 2.5f).coerceIn(0f, 6f) * 0.35f + tallBoss
        val wide = VIEW_H + VIEW_FAST * (p.speed / FULL_SPEED).coerceIn(0f, 1f) + high
        viewH += (wide - viewH) * minOf(1f, 1.5f * dt)
        val aheadX = p.x + p.vx * 0.32f
        camX += (aheadX - camX) * minOf(1f, 6 * dt)
        // Keeps the ground below a jump in sight, and doesn't let a falling machine drop behind the pedals.
        val below = (run.track.floorY(p.x, p.y) - p.y - 1.5f).coerceIn(0f, 7f)
        val aimY = p.y + below * 0.35f
        camY += (aimY - camY) * minOf(1f, (if (aimY > camY) 9 else 5) * dt)
        shake = maxOf(0f, shake - dt * 2.5f)
        weather.advance(dt, run.gust)
        calloutLeft = maxOf(0f, calloutLeft - dt)
        hintLeft = maxOf(0f, hintLeft - dt)
        run.track.hints.getOrNull(nextHint)?.takeIf { p.x >= it.x }?.let { hint = it.text; hintLeft = HINT_S; nextHint++ }

        for (i in 0 until PARTICLES) {
            if (life[i] <= 0f) continue
            life[i] -= dt
            when (bit[i]) {
                Bit.BOLT -> { // homes in on the player
                    pvx[i] += ((p.x - px[i]) * 9 - pvx[i]) * minOf(1f, 5 * dt); pvy[i] += ((p.y - py[i]) * 9 - pvy[i]) * minOf(1f, 5 * dt)
                }
                Bit.SMOKE -> { pvy[i] -= 1.2f * dt; pvx[i] *= 1 - 1.5f * dt }
                Bit.BLAST, Bit.PULSE -> {}
                else -> {
                    pvy[i] += 15f * dt
                    val floor = run.track.floorY(px[i], py[i] - 0.3f)
                    if (py[i] > floor) { py[i] = floor; pvy[i] *= -0.4f; pvx[i] *= 0.7f }
                }
            }
            px[i] += pvx[i] * dt; py[i] += pvy[i] * dt
        }
        puff += dt
        if (puff > 0.07f && run.phase == Phase.PLAYING) {
            puff = 0f
            smoke(p.worldX(-1.15f, -1.15f), p.worldY(-1.15f, -1.15f), p.vx * 0.55f, if (run.controls.gas) 0.7f else 0.35f)
            if (p.armour < p.spec.armour * 0.35f) smoke(p.x, p.y - 0.6f, p.vx * 0.6f, 0.9f)
        }
    }

    private fun show(e: Event) {
        when (e.effect) {
            Effect.BITE -> { sparks(e.x, e.y, 12); shake = maxOf(shake, 0.25f) }
            Effect.HURT -> { sparks(e.x, e.y, 9); shake = maxOf(shake, 0.45f) }
            Effect.EATEN -> {
                wreck(e.x, e.y, e.kind); repeat(minOf(e.amount, 14)) { add(Bit.BOLT, e.x, e.y, rnd(7f), -4 + rnd(4f), 0.9f, 0) }
                say("Crunch! +${e.amount}"); shake = 0.6f
            }
            Effect.BOOM -> { add(Bit.BLAST, e.x, e.y, 0f, 0f, 0.35f, 0); sparks(e.x, e.y, 14); repeat(6) { smoke(e.x + rnd(1f), e.y, rnd(3f), 1f) }; shake = 0.8f }
            Effect.BOLT -> sparks(e.x, e.y, 2)
            Effect.FLIP -> say("Flip! Boost +")
            Effect.WRECKED -> { wreck(e.x, e.y, run.player.kind); shake = 1f }
            Effect.CLANG -> { sparks(e.x, e.y, 5); say("Clang! Wait for it") }
            Effect.SLAM -> { repeat(8) { smoke(e.x + rnd(1.8f), e.y, rnd(5f), 0.8f) }; shake = 0.9f }
            Effect.PART -> { wreck(e.x, e.y - 1, Kind.RAM); sparks(e.x, e.y - 1, 14); say(run.boss?.broken ?: ""); shake = 0.9f }
            Effect.BOSS_DOWN -> {
                for (k in 0 until 4) { wreck(e.x + rnd(3f), e.y - 1.5f * k, Kind.RAM); add(Bit.BLAST, e.x + rnd(3f), e.y - 1.5f * k, 0f, 0f, 0.5f, 0) }
                repeat(16) { add(Bit.BOLT, e.x, e.y - 3, rnd(8f), -5 + rnd(5f), 0.9f, 0) }
                say(run.boss?.downed ?: ""); shake = 1.2f
            }
            Effect.BURN -> { repeat(3) { add(Bit.SPARK, e.x + rnd(1f), e.y, rnd(3f), -5 + rnd(2f), 0.4f, 0) }; smoke(e.x + rnd(0.8f), e.y - 0.5f, run.player.vx * 0.6f, 0.6f); shake = maxOf(shake, 0.2f) }
            Effect.SPLASH -> { sparks(e.x, e.y, 12); shake = maxOf(shake, 0.35f) }
            Effect.STEAM -> repeat(4) { smoke(e.x + rnd(0.6f), e.y, rnd(2f), 0.8f) }
            Effect.CLANG_BACK -> { sparks(e.x, e.y, 10); say("Return to sender!"); shake = maxOf(shake, 0.4f) }
            Effect.GEAR -> { sparks(e.x, e.y, 10); say(if (run.gears.all { it }) "All three gears!" else "Golden gear!") }
            Effect.SHOCK -> { repeat(3) { add(Bit.PULSE, e.x, e.y, run.player.vx, 0f, 0.35f + it * 0.12f, 0) }; shake = maxOf(shake, 0.4f) }
            Effect.SPRING -> { sparks(e.x, e.y, 5); repeat(3) { smoke(e.x + rnd(0.8f), e.y, rnd(2f), 0.5f) } }
            Effect.GATE -> { wreck(e.x, e.y, Kind.RAM); repeat(8) { add(Bit.BOLT, e.x, e.y, rnd(7f), -4 + rnd(4f), 0.8f, 0) }; say("Smash! +${e.amount}"); shake = 0.7f }
            Effect.SHRED -> { sparks(e.x, e.y, 16); shake = 0.8f; say("Faster!") }
            Effect.PLATED -> { sparks(e.x, e.y, 6); say("Clang! Boost to bite it") }
            Effect.CHILL -> { repeat(6) { add(Bit.SCRAP, e.x + rnd(1f), e.y - 0.3f, rnd(5f), -3 + rnd(2f), 0.6f, FROST) }; if (run.boss != null) say("Frozen! Bite it!") }
            Effect.ZAP -> { sparks(e.x, e.y, 9); shake = maxOf(shake, 0.3f); if (run.boss?.open == true) say("Shield down! Bite it!") }
            Effect.RAMPAGE -> { say("Rampage!"); add(Bit.PULSE, e.x, e.y, run.player.vx, 0f, 0.5f, 0); sparks(e.x, e.y, 14); shake = 0.7f }
            Effect.RIVAL -> { say("A big one!"); shake = maxOf(shake, 0.4f) }
            Effect.SAW -> sparks(e.x, e.y, 6)
            Effect.FIX -> { say("Good as new!"); repeat(3) { add(Bit.PULSE, e.x, e.y, run.player.vx, 0f, 0.3f + it * 0.1f, 0) } }
            Effect.SNOW -> { repeat(12) { add(Bit.SCRAP, e.x + rnd(0.8f), e.y + rnd(0.8f), run.player.vx * 0.5f + rnd(6f), -4 + rnd(4f), 0.9f, FROST) }; if (run.boosting) say("Smash!"); shake = maxOf(shake, 0.5f) }
            Effect.THORNS -> sparks(e.x, e.y, 6)
            Effect.CRASH -> { sparks(e.x, e.y + 1f, 16); repeat(6) { smoke(e.x + rnd(1.4f), e.y + 0.8f, rnd(4f), 0.8f) }; say("Crash! Land on your wheels"); shake = 1f }
            Effect.REVIVE -> { repeat(4) { add(Bit.PULSE, e.x, e.y, run.player.vx, 0f, 0.3f + it * 0.12f, 0) }; say("Spare engine! Go on!"); shake = 1f }
            Effect.POWER -> { repeat(3) { add(Bit.PULSE, e.x, e.y, run.player.vx, 0f, 0.3f + it * 0.1f, 0) }; say(Power.entries[e.amount].title) }
            Effect.LOOP -> { sparks(e.x, e.y, 10); repeat(8) { add(Bit.BOLT, e.x, e.y, rnd(7f), -4 + rnd(4f), 0.8f, 0) }; say("Loop! +${e.amount}") }
            Effect.CREAK -> repeat(3) { smoke(e.x + rnd(1.5f), e.y + 0.3f, rnd(2f), 0.6f) }
            Effect.SHIELD, Effect.CHASER, Effect.MINE, Effect.RAISE, Effect.LOB, Effect.HORN, Effect.FINISH, Effect.MISSED -> {}
        }
    }

    /** One flying plate for each colour that anything has come apart in. */
    private val plateColors = IntArray(32); private val plates = ArrayList<Sprite>()
    private fun scrap(color: Int): Sprite {
        for (i in plates.indices) if (plateColors[i] == color) return plates[i]
        val made = Sprite.round(0.35f, h / VIEW_H) { c -> scrapPaint.color = color; c.drawPath(chunk, scrapPaint); c.drawPath(chunk, scrapEdge) }
        if (plates.size < plateColors.size) { plateColors[plates.size] = color; plates += made }
        return made
    }

    private fun say(s: String) { callout = s; calloutLeft = 1.1f }
    private val gadgetIcon = Glyphs.of(run.gadget)
    private fun rnd(size: Float) = (rnd.nextFloat() * 2 - 1) * size
    private fun sparks(x: Float, y: Float, n: Int) = repeat(n) { add(Bit.SPARK, x, y, run.player.vx * 0.5f + rnd(9f), -3 + rnd(6f), 0.35f, 0) }
    private fun smoke(x: Float, y: Float, vx: Float, size: Float) = add(Bit.SMOKE, x, y, vx, -1.5f, size, 0)
    private fun wreck(x: Float, y: Float, kind: Kind) {
        val main = when (kind) { Kind.RAM, Kind.BUFFER -> Metal.GUN_LIGHT; else -> if (kind.isPlayers) paintwork else Metal.RUST }
        repeat(16) { add(Bit.SCRAP, x + rnd(1f), y + rnd(0.5f), run.player.vx * 0.7f + rnd(7f), -6 + rnd(5f), 1.5f, if (it % 2 == 0) main else Metal.STEEL) }
        repeat(6) { smoke(x + rnd(1f), y, 3 + rnd(3f), 1f) }
    }
    private fun add(kind: Bit, x: Float, y: Float, vx: Float, vy: Float, seconds: Float, color: Int) {
        val i = next; next = (next + 1) % PARTICLES
        bit[i] = kind; px[i] = x; py[i] = y; pvx[i] = vx; pvy[i] = vy; life[i] = seconds; span[i] = seconds; tint[i] = color
    }

    fun draw(c: Canvas) {
        val metre = h / viewH
        val left = camX - w / metre * if (run.boss != null) 0.24f else 0.36f
        val jolt = shake * shake * 0.35f
        val top = camY - viewH * if (tallBoss > 2f) 0.62f else if (tallBoss > 0f) 0.56f else if (run.boss != null) 0.5f else 0.44f + sin(time * 83) * jolt
        val right = left + w / metre
        scenery.drawBackdrop(c, left, h / VIEW_H, scenery.hiddenBelow(run.track, left - 1, right + 1, top, metre))

        c.save()
        c.scale(metre, metre)
        c.translate(-left + cos(time * 71) * jolt, -top)
        if (run.boss == null && abs(run.track.finishX - camX) < w / metre + 4) scenery.drawFinish(c, run.track)
        particles(c, SMOKE)
        scenery.drawGround(c, run.track, left - 1, right + 1, top + viewH + 1)
        hazards.patches(c, run.track, left - 1, right + 1, run.time)
        for (at in run.track.fixtures.indices) { val f = run.track.fixtures[at]; if (f.x > left - 4 && f.x < right + 4) hazards.behind(c, f, run.track, run.time) }
        trackArt.behind(c, run, left, right, time)
        for (i in run.gears.indices) {
            val x = run.track.gearX[i]
            if (!run.gears[i] && x > left - 1 && x < right + 1) gear.draw(c, x, run.track.gearY[i] + 0.12f * sin(time * 3), 0.62f, time * 60, kept shr i and 1 == 0)
        }
        for (i in run.boltTaken.indices) {
            val x = run.track.boltX[i]
            if (!run.boltTaken[i] && x > left - 1 && x < right + 1) bolt.draw(c, x, run.track.boltY[i] + 0.1f * sin(time * 4 + i), 0.34f, 20 * sin(time * 2 + i))
        }
        for (at in run.mines.indices) { val m = run.mines[at]
            c.drawCircle(m.x, m.y, 0.34f, mineBody); c.drawRect(m.x - 0.45f, m.y - 0.02f, m.x + 0.45f, m.y + 0.2f, mineBody)
            if ((m.age * 6).toInt() % 2 == 0) c.drawCircle(m.x, m.y - 0.2f, 0.14f, mineLamp)
        }
        for (at in run.drums.indices) { val d = run.drums[at]; if (d.x > left - 1 && d.x < right + 1) hazards.drum(c, d, time) }
        if (run.boss?.beaten == false) bossArt?.draw(c, run.track, time)
        for (at in run.enemies.indices) { val e = run.enemies[at]; if (e.pulling) pull(c, e) }
        for (at in run.enemies.indices) { val e = run.enemies[at]; if (e.x > left - 5 && e.x < right + 5) (if (e === run.prize) prizeArt!! else art.getValue(e.kind)).draw(c, e, time, true, false) }
        if (run.player.alive) {
            if (run.rampaging) for (i in 0..2) { // a furnace glow that flickers as the rampage runs out
                heat.alpha = if (run.rage < 0.25f && (time * 8).toInt() % 2 == 0) 20 else 46
                c.drawCircle(run.player.x + 0.2f, run.player.y - 0.5f, 1.9f + 0.55f * i + 0.12f * sin(time * 14 + i), heat)
            }
            art.getValue(run.player.kind).draw(c, run.player, time, run.controls.gas, run.boosting || run.rampaging)
        }
        if (run.shield > 0f) {
            bubble.alpha = if (run.shield > 0.8f) 200 else (100 + 80 * sin(time * 12)).toInt()
            c.drawCircle(run.player.x + 0.1f, run.player.y - 0.2f, 2.7f, bubble)
        }
        if (run.track.shredder > 0f && run.shredX > left - 1) trackArt.shredder(c, run.shredX, run.track.groundY(run.shredX), time)
        if (run.slagY < top + viewH + 2) slag(c, left, right, top + viewH + 1)
        for (at in run.shots.indices) { val s = run.shots[at]; hazards.shot(c, s, run.track, time) }
        for (at in run.track.fixtures.indices) { val f = run.track.fixtures[at]; if (f.x > left - 4 && f.x < right + 4) hazards.front(c, f, run.track, run.time) }
        particles(c, REST)
        c.restore()
        weather.dark(c, (run.player.x - left) * metre, (run.player.y - top) * metre)
        weather.draw(c, left * metre, if (run.over) 0f else run.gust, time)

        chaserWarning(c, left)
        prizeAhead(c, right)
        gauges(c)
        if (!run.over) pedals(c)
        if (calloutLeft > 0f) c.label(callout, w / 2f, 108 * u - 14 * u * (1.1f - calloutLeft), 30 * u, gold)
        if (run.phase == Phase.READY) prompt(c, run.track.name, if (farthest == null) ask else if (farthest == 0) "How far can you get?" else "Your best: $farthest m")
        else if (run.phase == Phase.WAITING) prompt(c, null, "Hold Gas to go on")
        else if (hintLeft > 0f && !run.over) prompt(c, null, hint)
        if (run.phase == Phase.PAUSED) paused(c)
        if (showingResult) result(c)
    }

    /** Rings sliding from the player towards the magnet that is dragging on it. */
    private fun pull(c: Canvas, e: Machine) {
        val fromX = e.x - 0.2f; val fromY = e.y - 1.4f
        val toX = run.player.worldX(run.player.spec.tailX, 0f); val toY = run.player.worldY(run.player.spec.tailX, 0f)
        for (i in 0 until 4) {
            val t = 1 - (time * 1.6f + i / 4f) % 1f
            pullRing.alpha = (220 * (1 - t * 0.6f)).toInt()
            c.drawCircle(fromX + (toX - fromX) * t, fromY + (toY - fromY) * t, 0.16f + 0.4f * t, pullRing)
        }
    }
    private val pullRing = line(0xFFFF8A6B.toInt(), 0.09f)
    private val bubble = line(0xFF8FF0E0.toInt(), 0.16f)
    private val heat = solid(Metal.HOT)
    private val pulse = line(0xFF8FF0E0.toInt(), 0.2f)

    private val sparks = FloatArray(4 * PARTICLES)
    private fun particles(c: Canvas, kinds: Int) {
        var lit = 0; var scraps = false; var bolts = false
        for (i in 0 until PARTICLES) {
            if (life[i] <= 0f || kinds shr bit[i].ordinal and 1 == 0) continue
            val t = life[i] / span[i]
            when (bit[i]) {
                Bit.SPARK -> { sparks[4 * lit] = px[i]; sparks[4 * lit + 1] = py[i]; sparks[4 * lit + 2] = px[i] - (pvx[i] - run.player.vx * 0.5f) * 0.04f; sparks[4 * lit + 3] = py[i] - pvy[i] * 0.04f; lit++ }
                Bit.SMOKE -> { smokePaint.alpha = (110 * t).toInt(); c.drawCircle(px[i], py[i], 0.12f + (1 - t) * 0.45f, smokePaint) }
                Bit.SCRAP -> { scrap(tint[i]); scraps = true }
                Bit.BOLT -> bolts = true
                Bit.BLAST -> { alarm.alpha = (230 * t).toInt(); c.drawCircle(px[i], py[i], 2.6f * (1.1f - t), alarm); alarm.alpha = 255 }
                Bit.PULSE -> { pulse.alpha = (230 * t).toInt(); c.drawCircle(px[i], py[i], 9f * (1.02f - t), pulse) }
            }
        }
        // One picture after the other, as a tablet draws all stamps of the same picture in one go.
        if (scraps) for (k in plates.indices) for (i in 0 until PARTICLES) if (life[i] > 0f && bit[i] == Bit.SCRAP && tint[i] == plateColors[k]) {
            c.save(); c.translate(px[i], py[i]); c.rotate(life[i] * 500 + i * 40)
            plates[k].draw(c)
            c.restore()
        }
        if (bolts) for (i in 0 until PARTICLES) if (life[i] > 0f && bit[i] == Bit.BOLT) bolt.draw(c, px[i], py[i], 0.26f, life[i] * 400)
        if (lit > 0) c.drawLines(sparks, 0, 4 * lit, sparkPaint)
    }

    /** An arrow at the left edge while something is catching up off screen. */
    private fun chaserWarning(c: Canvas, left: Float) {
        if (run.over || !anyBehind(left - 0.5f)) return
        if ((time * 5).toInt() % 2 == 0) return
        val y = h * 0.5f; val x = 14 * u
        c.save(); c.translate(x, y); c.scale(u, u); c.drawPath(arrow, alarm); c.restore()
        c.label("!", x + 16 * u, y, 22 * u, ink)
    }
    private fun anyBehind(x: Float): Boolean {
        for (i in run.enemies.indices) if (run.enemies[i].x < x) return true
        return false
    }
    private val arrow = polygon(0f, 0f, 24f, -22f, 24f, 22f)

    /** Points at the machine to catch while it is out of sight, with how far off it is. */
    private fun prizeAhead(c: Canvas, right: Float) {
        val prize = run.prize ?: return
        if (run.over || prize.x < right) return
        val y = h * 0.42f; val x = w - 14 * u
        c.save(); c.translate(x, y); c.scale(-u, u); c.drawPath(arrow, star); c.restore()
        val metres = (prize.x - run.player.x).toInt()
        if (metres != shownAhead) { shownAhead = metres; aheadText = "$metres m" }
        c.label(aheadText, x - 48 * u, y, 18 * u, gold)
    }
    private var shownAhead = -1; private var aheadText = ""

    /** The molten metal that climbs after the player, from its surface down to [bottom]. */
    private fun slag(c: Canvas, left: Float, right: Float, bottom: Float) {
        val y = run.slagY
        c.drawRect(left - 1, y + 0.3f, right + 1, maxOf(y + 0.3f, bottom), slagPaint)
        var x = kotlin.math.floor(left / 1.5f) * 1.5f
        while (x < right + 1.5f) {
            r.set(x - 0.8f, y - 0.35f - 0.18f * sin(time * 2.4f + x * 1.7f), x + 0.8f, y + 1f); c.drawArc(r, 180f, 180f, true, slagPaint)
            c.drawCircle(x + 0.6f, y + 0.75f + 0.3f * sin(time * 1.7f + x), 0.24f, molten)
            x += 1.5f
        }
    }
    private val molten = solid(Metal.GLOW); private val slagPaint = solid(fade(Metal.HOT, 0.88f))

    /** A dial for each canister that is still working. */
    private fun powers(c: Canvas) {
        var x = 42 * u; val y = 126 * u
        for (p in Power.entries) {
            val left = run.powers[p.ordinal]
            if (left <= 0f) continue
            val color = Glyphs.colorOf(p)
            c.drawCircle(x, y, 20 * u, well)
            r.set(x - 16 * u, y - 16 * u, x + 16 * u, y + 16 * u)
            dial.color = color
            c.drawArc(r, -90f, 360 * minOf(1f, left / (p.seconds * run.player.spec.longer)), false, dial)
            Glyphs.of(p).draw(c, x, y, 20 * u, color)
            x += 46 * u
        }
    }
    private val dial = line(Metal.GREEN, 4 * u)

    private fun gauges(c: Canvas) {
        powers(c)
        val x = 24 * u; val y = 18 * u
        gaugeBacks.draw(c)
        gauge(c, x, y, 136 * u, run.player.armour / run.player.spec.armour, if (run.player.armour < run.player.spec.armour * 0.35f) Metal.HOT else Metal.GREEN)
        gauge(c, x, y + 32 * u, 136 * u, run.boost, Metal.YELLOW)
        gauge(c, x, y + 64 * u, 136 * u, run.rage, if (run.rampaging && (time * 6).toInt() % 2 == 0) Metal.GLOW else Metal.HOT)

        for (i in run.gears.indices) gear.draw(c, w - 104 * u + i * 26 * u, y + 52 * u, 10 * u, 0f, run.gears[i] || kept shr i and 1 == 1)
        if (shownBolts != run.bolts) { shownBolts = run.bolts; boltText = "${run.bolts}" }
        r.set(w - 24 * u - 104 * u, y - 4 * u, w - 24 * u, y + 30 * u)
        dark.draw(c, r, u, bolts = false)
        bolt.draw(c, r.left + 20 * u, r.centerY(), 11 * u)
        c.label(boltText, r.left + 66 * u, r.centerY(), 22 * u, white)
        if (farthest != null) {
            if (shownMetres != run.distance) { shownMetres = run.distance; metresText = "$shownMetres m" }
            c.drawRoundRect(w / 2f - 40 * u, 12 * u, w / 2f + 80 * u, 50 * u, 6 * u, 6 * u, well)
            c.label(metresText, w / 2f + 20 * u, 31 * u, 27 * u, if (shownMetres > farthest) gold else white)
            return
        }

        // How far along the track, with a marker for the player.
        val bar = minOf(180 * u, w - 480 * u); val bx = 236 * u + (w - 440 * u - bar) / 2; val by = 28 * u
        c.drawRoundRect(bx - 3 * u, by - 6 * u, bx + bar + 3 * u, by + 6 * u, 6 * u, 6 * u, well)
        meter.color = Metal.GUN_LIGHT
        c.drawRoundRect(bx, by - 3 * u, bx + bar * run.progress, by + 3 * u, 3 * u, 3 * u, meter)
        c.drawCircle(bx + bar * run.progress, by, 8 * u, well); c.drawCircle(bx + bar * run.progress, by, 5.5f * u, star)

        var y2 = by + 11 * u
        if (run.countTarget > 0) {
            if (shownCount != run.count) { shownCount = run.count; countText = "${goal.counts} ${run.count}/${run.countTarget}" }
            c.drawRoundRect(bx + bar / 2 - 54 * u, y2, bx + bar / 2 + 54 * u, y2 + 18 * u, 5 * u, 5 * u, well)
            c.label(countText, bx + bar / 2, y2 + 9 * u, 14 * u, if (run.count >= run.countTarget) gold else white)
            y2 += 21 * u
        }
        if (run.track.aim.clock == 0f) return
        val seconds = kotlin.math.ceil(run.clockLeft).toInt()
        if (shownSeconds != seconds) { shownSeconds = seconds; clockText = "${seconds / 60}:${"%02d".format(seconds % 60)}" }
        c.drawRoundRect(bx + bar / 2 - 40 * u, y2, bx + bar / 2 + 40 * u, y2 + 28 * u, 5 * u, 5 * u, well)
        c.label(clockText, bx + bar / 2, y2 + 14 * u, 24 * u, if (seconds <= 10 && goal != Goal.SURVIVE) red else gold)
    }
    private val red = text(Metal.HOT)
    private var shownSeconds = -1; private var clockText = ""
    private var shownMetres = -1; private var metresText = ""

    private val ticks = FloatArray(28); private val tick = line(well.color, 1.6f * u).apply { strokeCap = android.graphics.Paint.Cap.BUTT }
    private val gaugeBacks = still(RectF(24 * u, 18 * u, (24 + NAME_W + 136) * u, 102 * u)) { c -> GAUGES.forEachIndexed { i, name -> gaugeBack(c, 24 * u, (18 + 32 * i) * u, 136 * u, name) } }
    private fun gaugeBack(c: Canvas, x: Float, y: Float, width: Float, name: String) {
        c.drawRoundRect(x - 3 * u, y - 3 * u, x + NAME_W * u + 4 * u, y + 23 * u, 5 * u, 5 * u, well)
        c.label(name, x + NAME_W * u / 2, y + 10 * u, 15 * u, white)
        r.set(x + NAME_W * u, y, x + NAME_W * u + width, y + 20 * u)
        c.drawRoundRect(r.left - 3 * u, r.top - 3 * u, r.right + 3 * u, r.bottom + 3 * u, 5 * u, 5 * u, well)
        meter.color = Metal.GUN; c.drawRect(r.left, r.top, r.right, r.bottom, meter)
    }
    private fun gauge(c: Canvas, x: Float, y: Float, width: Float, value: Float, color: Int) {
        r.set(x + NAME_W * u, y, x + NAME_W * u + width, y + 20 * u)
        meter.color = color; c.drawRect(r.left, r.top, r.left + width * value.coerceIn(0f, 1f), r.bottom, meter)
        meter.color = fade(Metal.STEEL_LIGHT, 0.35f); c.drawRect(r.left, r.top, r.left + width * value.coerceIn(0f, 1f), r.top + 5 * u, meter)
        for (k in 0 until 7) { val at = r.left + width * (k + 1) / 8; ticks[4 * k] = at; ticks[4 * k + 1] = r.top; ticks[4 * k + 2] = at; ticks[4 * k + 3] = r.bottom }
        c.drawLines(ticks, tick)
    }

    private fun pedals(c: Canvas) {
        val k = run.controls
        pedal(c, Button.BRAKE, k.brake)
        pedal(c, Button.GAS, k.gas)
        pedal(c, Button.BOOST, k.boost, run.boost > 0.08f)
        pedal(c, Button.GADGET, false, run.charges > 0)
        val p = buttons.getValue(Button.PAUSE)
        plate.draw(c, p, u, bolts = false)
        for (k in 0..1) c.drawRect(p.centerX() - 8 * u + k * 10 * u, p.centerY() - 8 * u, p.centerX() - 2 * u + k * 10 * u, p.centerY() + 8 * u, starWhite)
        val m = buttons.getValue(Button.GADGET); val slots = run.slots
        for (i in 0 until slots) {
            val x = m.centerX() + (i - (slots - 1) / 2f) * minOf(16f, 62f / slots) * u; val y = m.top + 13 * u
            c.drawCircle(x, y, 6 * u, well)
            if (i < run.charges) c.drawCircle(x, y, 4 * u, alarm)
        }
    }

    // Every pedal in every state is painted once, as a dozen small pieces each on every frame add up.
    private val pedals = HashMap<Int, Sprite>().also { all ->
        for (b in PEDALS) if (b != Button.PAUSE) for (state in 0..3) all[b.ordinal * 4 + state] = still(buttons.getValue(b)) { paintPedal(it, b, state and 1 == 1, state and 2 == 2) }
    }
    private fun pedal(c: Canvas, b: Button, down: Boolean, ready: Boolean = true) = pedals.getValue(b.ordinal * 4 + (if (down) 1 else 0) + if (ready) 2 else 0).draw(c)

    /** A piece of the controls that is painted once, with room around [at] for its rim. It starts on a whole pixel, so it stays sharp. */
    private fun still(at: RectF, paint: (Canvas) -> Unit) =
        Sprite(kotlin.math.floor(at.left - 6 * u), kotlin.math.floor(at.top - 6 * u), kotlin.math.ceil(at.right + 6 * u), kotlin.math.ceil(at.bottom + 10 * u), 1f, paint)

    private fun paintPedal(c: Canvas, b: Button, down: Boolean, ready: Boolean) {
        val face = if (!ready) plateDown else when (b) { Button.GAS -> yellow; Button.BOOST -> hot; else -> plate }
        val ink = if (b == Button.GAS) ink else white
        val at = buttons.getValue(b)
        r.set(at); if (down) r.offset(0f, 3 * u)
        face.draw(c, r, u)
        // Rubber treads, so it reads as something to press.
        if (b == Button.GAS || b == Button.BRAKE) for (i in 0 until 3) {
            val y = r.top + (22 + i * 12) * u
            c.drawRoundRect(r.left + 22 * u, y, r.right - 22 * u, y + 5 * u, 2 * u, 2 * u, dim)
        }
        val big = b == Button.GAS || b == Button.BRAKE
        if (b == Button.BOOST) FLAME.draw(c, r.centerX(), r.top + 29 * u, 34 * u, ink.color)
        if (b == Button.GADGET) gadgetIcon.draw(c, r.centerX(), r.top + 37 * u, 28 * u, ink.color)
        c.label(if (b == Button.GADGET) run.gadget.title else b.title, r.centerX(), r.bottom - (if (big) 26 else 16) * u, (if (big) 24 else 17) * u, ink)
    }

    /** A plate just above the pedals, or between them when it has a [heading]. */
    private fun prompt(c: Canvas, heading: String?, line: String) {
        white.textSize = 15 * u
        val half = maxOf(104 * u, white.measureText(line) / 2 + 24 * u)
        // Between the pedals if it fits there, and otherwise above them.
        val between = heading != null && half < w / 2f - 228 * u
        val top = h - (if (between) 86 else if (heading != null) 196 else 170) * u
        r.set(w / 2f - half, top, w / 2f + half, top + (if (heading != null) 62 else 36) * u)
        dark.draw(c, r, u, bolts = heading != null)
        if (heading != null) c.label(heading, r.centerX(), r.top + 22 * u, 25 * u, gold)
        c.label(line, r.centerX(), r.bottom - (if (heading != null) 16 else 18) * u, 15 * u, white)
    }

    private fun paused(c: Canvas) {
        c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), dim)
        dark.draw(c, resultPlate, u)
        spread(PAUSED)
        val top = resultPlate.top
        c.label("Paused", w / 2f, top + 44 * u, 42 * u, gold)
        c.label(run.track.name, w / 2f, top + 88 * u, 21 * u, white)
        c.label(if (farthest != null) "${run.distance} m" else starLine, w / 2f, top + 122 * u, 18 * u, white)
        for (b in PAUSED) plateButton(c, b, b.title, main = b == Button.RESUME)
    }

    private fun plateButton(c: Canvas, b: Button, title: String, main: Boolean) {
        val at = buttons.getValue(b)
        (if (main) yellow else plate).draw(c, at, u, bolts = false)
        val paint = if (main) ink else white
        paint.textSize = 19 * u
        val half = paint.measureText(title) / 2
        when (b) {
            Button.GARAGE -> Glyphs.HOME; Button.AGAIN -> Glyphs.AGAIN; Button.NEXT -> Glyphs.NEXT
            Button.SOUND -> if (soundOn()) Glyphs.SOUND else Glyphs.SILENT
            else -> Glyphs.PLAY
        }.draw(c, at.centerX() - half - 2 * u, at.centerY(), 20 * u, paint.color)
        c.label(title, at.centerX() + 12 * u, at.centerY(), 19 * u, paint)
    }

    private fun result(c: Canvas) {
        c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), dim)
        dark.draw(c, resultPlate, u)
        val mid = w / 2f; val top = resultPlate.top
        c.label(when {
            farthest != null -> "Great run!"
            run.phase == Phase.LOST && run.player.alive -> if (goal == Goal.COLLECT) "Not enough bolts!" else "Out of time!"
            run.phase == Phase.LOST -> if (run.progress > 0.6f || run.boss?.hearts == 1) "Nearly there!" else "Good try!"
            run.track.overdrive -> "Overdrive beaten!"
            run.boss != null -> "Boss beaten!"
            else -> "Made it!"
        }, mid, top + 40 * u, 40 * u, gold)
        for (i in run.gears.indices) if (farthest == null) gear.draw(c, mid + 154 * u, top + (76 + i * 28) * u, 11 * u, 0f, run.gears[i] || kept shr i and 1 == 1)
        if (farthest != null) c.label("${run.distance} m", mid, top + 98 * u, 52 * u, white)
        else for (i in 0 until 3) {
            c.save(); c.translate(mid + (i - 1) * 62 * u, top + 98 * u); c.scale(25 * u, 25 * u)
            if (!run.track.overdrive) c.drawPath(starPath, if (i < run.stars) star else noStar)
            c.restore()
        }
        if (run.track.overdrive) Glyphs.CROWN.draw(c, mid, top + 96 * u, 64 * u, if (run.phase == Phase.WON) Metal.HOT else Metal.GUN)
        c.label(if (farthest != null) "Eaten: ${run.eaten}" else starLine, mid, top + 141 * u, if (farthest != null) 19 * u else 15 * u, white)
        val bonus = outcome?.bonus ?: 0
        c.label("+${run.bolts}" + if (bonus > 0) "  and ${bonus} bonus" else "", mid + 12 * u, top + 170 * u, 22 * u, gold)
        bolt.draw(c, mid + 12 * u - gold.measureText("+${run.bolts}" + if (bonus > 0) "  and ${bonus} bonus" else "") / 2 - 18 * u, top + 170 * u, 11 * u)
        val news = listOfNotNull(outcome?.unlockedWorld?.let { "$it is open!" }, outcome?.unlockedRide?.let { "The ${it.title} is in the garage!" }).plus(outcome?.news ?: emptyList()).take(3)
        news.forEachIndexed { i, line -> c.label(line, mid, top + (when (news.size) { 1 -> 201; 2 -> 192 + i * 16; else -> 187 + i * 13 }) * u, (when (news.size) { 1 -> 17; 2 -> 14; else -> 12 }) * u, gold) }
        val row = live
        spread(row)
        for (b in row) plateButton(c, b, b.title, main = b == row.last())
    }
}
