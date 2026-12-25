package io.github.realmrlogan.dabblewing.play

import kotlin.math.abs
import kotlin.math.atan
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

const val STEP_S = 1f / 120
const val LIGHT = 13f                 // gravity with the wings out
const val HEAVY = 46f                 // and curled up
private const val DRAG = 0.0085f      // times the speed squared, on the ground
private const val AIR_DRAG = 0.0032f
private const val SOFT = 0.4f          // how much of what a landing should cost is given back
private const val SLOWEST = 7f        // Dab always scurries on at least this fast
private const val FASTEST = 44f
const val DAB_R = 0.8f
const val SWOOP_AIR_S = 0.32f         // only a real flight counts as one
const val SWOOP_LOSS = 0.30f          // the part of the speed that goes into the ground, at most
private const val THUD_LOSS = 0.62f
const val FLOW_AT = 3                 // this many swoops in a row
private const val WAVE = 24f           // a good landing sends paint this far ahead, over the next hill
private const val DAZED_S = 0.5f
private const val KITE_S = 2.3f
private const val KITE_SPEED = 25f
private const val BEAM_BACK = 32f
private const val RESCUE_S = 1.3f
private const val SOAKED_S = 0.9f     // this long in the rain and it's over
private const val RAIN_WAITS_S = 2.5f
private const val SKIM_SPEED = 8f

/** One run over the hills. It allocates nothing while it goes, except when a run without an end needs more hills. */
class Run(val level: Level, val tries: Int = 0, seed: Int = 1) {
    val hills = Hills(level, if (level.endless) seed else level.index * 7919 + (if (level.moon) 31 else 5))

    var time = 0f; private set
    /** Where Dab touches the ground, or would. */
    var x = 0f; private set
    var y = 0f; private set
    var vx = 9f; private set
    var vy = 0f; private set
    val speed get() = hypot(vx, vy)
    /** The finger is down: curled up and heavy. */
    var tucked = false
    var onGround = true; private set
    var air = 0f; private set
    var sinceLand = 9f; private set
    var swoops = 0; private set
    var bestSwoops = 0; private set
    val flow get() = swoops >= FLOW_AT
    var dazed = 0f; private set
    var kite = 0f; private set
    /** Seconds left of being blown back out of a gap. */
    var rescue = 0f; private set
    private var fromX = 0f; private var fromY = 0f; private var toX = 0f
    private var wet = 0f; private var wasWater = false; private var sinceShroom = 9f

    /** The front of the rain. Lost tries in a row slow it down, so nobody stays stuck. */
    var rain = -26f; private set
    private val eased = 1f - 0.045f * min(tries, 10)
    private var warned = false
    var soaked = 0f; private set

    var suns = 0; private set
    var drops = 0; private set
    val popped = IntArray(FoeKind.entries.size)
    /** When each stretch of one was painted, or -1. */
    var paint = FloatArray(if (level.long > 1e8f) 4096 else level.long.toInt() + 90) { -1f }; private set
    private var painted = 0
    private var paintable = 0
    /** Out of 100. */
    val percent get() = if (paintable == 0) 0 else min(100, painted * 100 / paintable)

    val boss = level.boss?.let { Boss(it, level.moon, tries) }
    var won = false; private set
    var over = false; private set
    var paid = false; internal set
    val far get() = max(0f, x)
    /** Bits: 1 home before the rain, 2 all three suns, 4 enough painted. A boss has no suns, and its hills have no end, so beating it gives 2, and never having been near the rain 4. */
    val stars get() = if (!won) 0 else if (boss != null) 3 or (if (close) 0 else 4) else 1 or (if (suns == 7) 2 else 0) or (if (percent >= level.paint) 4 else 0)
    /** The rain has been close behind. */
    var close = false; private set

    /** What's near, as places in the lists. */
    var itemFrom = 0; private set; var itemTo = 0; private set
    var foeFrom = 0; private set; var foeTo = 0; private set

    init {
        x = -4f; y = hills.ground(x)
        if (level.long < 1e8f) for (i in 0..level.long.toInt()) if (hills.ground(i + 0.5f) != NOWHERE && !hills.water(i + 0.5f)) paintable++
    }

    // ---- What happens, step by step

    fun step() {
        if (over) return
        val dt = STEP_S; time += dt; sinceLand += dt; sinceShroom += dt
        if (level.long > 1e8f) { hills.more(x); if (x + 300 > paint.size) paint = paint.copyOf(paint.size * 2).also { it.fill(-1f, paint.size) } }
        dazed = max(0f, dazed - dt)
        when { rescue > 0f -> rescued(dt); kite > 0f -> fly(dt); else -> move(dt) }
        if (flow && !onGround) dye(x, 0.6f)
        near(); items(); foes(dt)
        boss?.let { b ->
            if (time > 1f && !told) { told = true; tell(What.BOSS_COMES, b.x, b.y) }
            b.step(dt, hills, x, throwing)
            if (!b.beaten && !b.safe && abs(b.x - x) < BOSS_R + DAB_R && abs(b.y - y - DAB_R) < BOSS_R + DAB_R + 1.4f) {
                b.hit(); dye(x, 9f); push(4f); vy = max(vy, 7f); onGround = false; dazed = 0f
                if (b.beaten) { won = true; over = true; tell(What.BOSS_BEATEN, b.x, b.y) } else { rain = min(rain, x - 34f); tell(What.BOSS_HIT, b.x, b.y, b.hits) }
            }
        }
        rain(dt)
        if (!over && boss == null && x >= hills.home) { won = true; over = true; tell(What.WON, x, y) }
    }
    private var told = false
    private val throwing: (FoeKind, Float) -> Unit = { kind, at -> thrown(kind, at) }

    private fun thrown(kind: FoeKind, at: Float) {
        val g = hills.ground(at); if (g == NOWHERE || hills.water(at) || at < x + 6f) return
        val f = Foe(kind, at, g + when (kind) { FoeKind.BLOT -> 0.8f; FoeKind.PUDDLE -> 0f; FoeKind.PUFF -> 4.5f; FoeKind.ZAP -> 9f }, time)
        var i = hills.foes.size; while (i > 0 && hills.foes[i - 1].x > at) i--
        hills.foes.add(i, f); if (i < foeFrom) foeFrom++
    }

    private fun move(dt: Float) {
        val curled = tucked && dazed <= 0f
        // Rising air lifts open wings, and does nothing for a ball.
        val lift = if (!curled) hills.inside(hills.drafts, x) else null
        if (lift != null && y < hills.bed(x) + DRAFT_HIGH) { if (vy < 11f) vy += 42f * dt } else vy -= (if (curled) HEAVY else LIGHT) * dt
        if (lift == null || onGround && vy <= 0f) Unit else if (onGround) { onGround = false; air = 0f }
        val v0 = speed; val ground0 = onGround
        val k = (if (onGround) (if (level.place == Place.SNOW) DRAG * 0.8f else DRAG) else AIR_DRAG) * (if (flow) 0.72f else 1f)
        if (v0 > 0.01f) { val f = max(0f, 1f - k * v0 * dt); vx *= f; vy *= f }
        x += vx * dt; y += vy * dt
        val g = hills.ground(x)
        if (g == NOWHERE) {
            if (onGround) { onGround = false; air = 0f; tell(What.LAUNCH, x, y) }
            air += dt; if (y < hills.bed(x) - 7f) fall(); return
        }
        if (y > g) {
            if (ground0) { onGround = false; air = 0f }
            val before = air; air += dt; if (before < 0.22f && air >= 0.22f && speed > 12f) tell(What.LAUNCH, x, y); return
        }
        // In a gap's far wall rather than on it.
        if (y < g - 1.6f) { fall(); return }
        touch(g, dt, curled)
    }

    private fun touch(g: Float, dt: Float, curled: Boolean) {
        val s = hills.slope(x); val len = hypot(1f, s); val tx = 1f / len; val ty = s / len; val water = hills.water(x)
        val v = speed; val along = vx * tx + vy * ty; val into = if (v > 0.1f) abs(vx * ty - vy * tx) / v else 0f
        y = g
        var now = if (onGround) v * (if (along < 0f) -1f else 1f) else along + SOFT * (v - along)
        if (!onGround) {
            onGround = true; sinceLand = 0f
            if (air > SWOOP_AIR_S && !water) when {
                s < -0.1f && into < SWOOP_LOSS -> { swoops++; bestSwoops = max(bestSwoops, swoops); dye(x, 5f, WAVE); now += 1.6f; tell(if (swoops == FLOW_AT) What.FLOW else What.SWOOP, x, y, swoops) }
                else -> { if (flow) tell(What.FLOW_ENDS, x, y); swoops = 0; if (into > THUD_LOSS) { tell(What.THUD, x, y); dye(x, 1f) } }
            }
            air = 0f
        }
        if (water) {
            if (!wasWater || sinceLand == 0f) { if (!curled && v > SKIM_SPEED) { now = v * 0.97f; tell(What.SKIM, x, y) } else { now *= 0.55f; swoops = 0; tell(What.SPLASH, x, y) } }
            if (curled || now < SKIM_SPEED) now -= 9f * dt
        } else dye(x, 0.6f)
        wasWater = water
        if (now > SLOWEST && !flow && hills.inside(hills.snow, x) != null) now -= 13f * dt
        for (i in foeFrom until foeTo) { val f = hills.foes[i]; if (!f.gone && f.kind == FoeKind.PUDDLE && abs(f.x - x) < PUDDLE_HALF && dazed <= 0f) {
            if (flow || sinceLand == 0f && curled) pop(f) else { now *= 0.5f; dazed = DAZED_S; swoops = 0; f.gone = true; f.goneAt = time; tell(What.BUMP, x, y, FoeKind.PUDDLE.ordinal) }
        } }
        if (now < SLOWEST) now = min(SLOWEST, max(now, 1.5f) + 22f * dt)
        now = min(now, FASTEST); vx = now * tx; vy = now * ty
        for (i in 0 until hills.shrooms.size) { val q = hills.shrooms[i]; if (abs(q - x) < SHROOM_HALF && sinceShroom > 0.5f) { vy = if (curled) 23f else 16f; vx = max(vx, 11f); onGround = false; air = 0f; sinceShroom = 0f; dye(x, 4f); tell(What.SHROOM, x, y); break } }
    }

    private fun push(by: Float) { val v = speed; if (v > 0.1f) { val k = min(FASTEST, v + by) / v; vx *= k; vy *= k } }

    /** Colours the hills under Dab, from [half] before to [ahead] after. Water and air take none. */
    private fun dye(at: Float, half: Float, ahead: Float = half) {
        for (i in max(0, (at - half).toInt())..min(paint.size - 1, (at + ahead).toInt())) if (paint[i] < 0f && hills.ground(i + 0.5f) != NOWHERE) {
            paint[i] = time + abs(i + 0.5f - at) * 0.025f; if (i <= level.long && !hills.water(i + 0.5f)) painted++
        }
    }

    private fun fly(dt: Float) {
        kite -= dt; val g = hills.bed(x + 4f) + 8.5f; val want = ((g - y) * 1.6f).coerceIn(-9f, 9f)
        vx += (KITE_SPEED - vx) * min(1f, dt * 4); vy += (want - vy) * min(1f, dt * 5); x += vx * dt; y += vy * dt; onGround = false; air += dt; dye(x, 0.6f)
    }

    private fun fall() {
        swoops = 0; rescue = RESCUE_S; fromX = x; fromY = y; val i = hills.after(hills.gaps, x - 3f); toX = if (i < hills.gaps.size && hills.gaps[i].from < x + 3f) hills.gaps[i].to + 1f else x + 6f
        tell(What.WHOOPS, x, y)
    }
    /** A breeze carries Dab to the far side. */
    private fun rescued(dt: Float) {
        rescue -= dt; val k = 1 - max(0f, rescue) / RESCUE_S; val q = k * k * (3 - 2 * k); val ty = hills.bed(toX)
        x = fromX + (toX - fromX) * q; y = fromY + (ty - fromY) * q + 4f * sin(3.1416f * k)
        if (rescue <= 0f) { x = toX; y = ty; vx = 9f; vy = 0f; onGround = true; air = 0f }
    }

    // ---- What's on the hills

    private fun near() {
        val a = x - 45f; val b = x + 110f; val it = hills.items; val f = hills.foes
        while (itemFrom < it.size && it[itemFrom].x < a) itemFrom++
        itemTo = max(itemTo, itemFrom); while (itemTo < it.size && it[itemTo].x < b) itemTo++
        while (foeFrom < f.size && f[foeFrom].x < a) foeFrom++
        foeTo = max(foeTo, foeFrom); while (foeTo < f.size && f[foeTo].x < b) foeTo++
    }

    private fun items() {
        val cy = y + DAB_R
        for (i in itemFrom until itemTo) {
            val q = hills.items[i]; if (q.taken) continue
            if (q.x > x + 4f) break
            val r = if (q.kind == ItemKind.DROP) 1.7f else 2.1f; val dx = q.x - x; val dy = q.y - cy; if (dx * dx + dy * dy > r * r) continue
            q.taken = true
            when (q.kind) {
                ItemKind.DROP -> { drops++; push(0.4f); dye(q.x, 2.2f); tell(What.DROP, q.x, q.y, drops) }
                ItemKind.SUN -> { suns = suns or (1 shl q.n); tell(What.SUN, q.x, q.y, Integer.bitCount(suns)) }
                ItemKind.KITE -> { kite = KITE_S; tell(What.KITE, q.x, q.y) }
                ItemKind.BEAM -> { rain -= BEAM_BACK; soaked = 0f; tell(What.BEAM, q.x, q.y) }
            }
        }
    }

    private fun pop(f: Foe) { f.gone = true; f.goneAt = time; popped[f.kind.ordinal]++; dye(f.x, 7f); push(2.5f); tell(What.POP, f.x, f.y, f.kind.ordinal) }

    private fun foes(dt: Float) {
        if (rescue > 0f) return
        val cy = y + DAB_R
        for (i in foeFrom until foeTo) {
            val f = hills.foes[i]; if (f.gone || f.kind == FoeKind.PUDDLE) continue
            if (f.x > x + 4f) break
            val dx = f.x - x
            if (f.kind == FoeKind.ZAP) {
                if (abs(dx) < 1.5f && cy < f.y && f.strikes(time) && dazed <= 0f && kite <= 0f) { vx *= 0.4f; vy *= 0.4f; dazed = DAZED_S; swoops = 0; tell(What.ZAP, x, y) }
                else if (hypot(dx, f.y - cy) < 2.1f) pop(f)
                continue
            }
            val dy = f.y + (if (f.kind == FoeKind.PUFF) 0.6f * sin(time * 2 + f.phase) else 0f) - cy; if (dx * dx + dy * dy > 1.75f * 1.75f) continue
            if (flow || kite > 0f || tucked && !onGround || tucked && f.kind == FoeKind.BLOT && speed > 15f) pop(f)
            else if (dazed <= 0f) { vx *= 0.5f; vy *= 0.5f; dazed = DAZED_S; swoops = 0; f.gone = true; f.goneAt = time; tell(What.BUMP, x, y, f.kind.ordinal) }
        }
    }

    // ---- The rain

    private fun rain(dt: Float) {
        if (over || level.calm || time < RAIN_WAITS_S) return
        val pace = (level.rain + if (level.endless) min(11f, x / 420f) else if (boss != null) 0.5f * (boss.whole - boss.hits) else 0f) * eased
        rain = max(rain + pace * dt, x - level.lead)
        val behind = x - rain
        if (behind < 16f) { close = true; if (!warned) { warned = true; tell(What.RAIN_NEAR, x, y) } } else if (behind > 26f) warned = false
        if (behind < 0f) { soaked += dt; if (soaked > SOAKED_S) { over = true; tell(What.LOST, x, y) } } else soaked = max(0f, soaked - dt * 0.5f)
    }

    // ---- What happened since anyone looked

    private val events = Array(32) { Event() }
    private var told0 = 0; private var told1 = 0
    private fun tell(what: What, x: Float, y: Float, n: Int = 0) { if (told1 - told0 >= events.size) return; events[told1 % events.size].also { it.what = what; it.x = x; it.y = y; it.n = n }; told1++ }
    fun eachEvent(see: (Event) -> Unit) { while (told0 < told1) see(events[told0++ % events.size]) }

    /** How Dab leans: along the ground, or along the flight. In degrees, up is more. */
    val lean get() = Math.toDegrees(atan(if (onGround) hills.slope(x) else if (vx > 0.1f) vy / vx else 0f).toDouble()).toFloat()
}
