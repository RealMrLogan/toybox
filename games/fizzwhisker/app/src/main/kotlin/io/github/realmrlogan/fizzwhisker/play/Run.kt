package io.github.realmrlogan.fizzwhisker.play

import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random

private const val MOST_THINGS = 260
private const val MOST_EVENTS = 48
/** How long each place is. */
const val LEG = 420f
private const val LAID = 30f          // the way is laid out this far ahead
const val FIZZ_S = 4.5f
const val MAGNET_S = 11f
const val GASP_S = 1.5f                // the needle goes across and back in twice this
const val MOST_BOTTLES = 5
private const val TUMBLE_S = 1.5f

/** What a run counts, for the missions. */
enum class Stat { METRES, CAPS, FOAMED, WHISKERS, RIDES, SMASHED, BOSS_HITS, BOSSES, FIZZES, DODGED, PLACES, FLOOR, CEILING, POOR, RIDDEN, GIFTS, PERFECTS }

/** What the captain sets out with. */
class Kit(val gadgets: List<Gadget> = emptyList(), val levels: IntArray = IntArray(Ride.entries.size), val bubble: Boolean = false, val goals: List<Goal> = emptyList(), val lap: Int = 0)
/** A mission as a run sees it: how many of what are still to go. */
class Goal(val stat: Stat, val left: Int) { var done = false }

/** One flight, from the start until the captain is out of fizz. Knows nothing of Android. */
class Run(start: Place = Place.WORKS, seed: Int = 1, val kit: Kit = Kit(), val twist: Twist? = null, /** Whether it's only for show, behind the first screen. */ val calm: Boolean = false) {
    private val random = Random(seed * 7919 + 13)
    val things = Array(MOST_THINGS) { Thing() }
    var count = 0; private set
    private val events = Array(MOST_EVENTS) { Event() }; private var told = 0

    val body = Body().apply { y = low }
    var held = false
    var x = 0f; private set
    var time = 0f; private set
    /** Units a second just now, and without any fizz. */
    var vx = 0f; private set
    var pace = 8.4f; private set
    /** How far ahead of the captain the screen goes. Corks come from there. */
    var ahead = 12.6f

    var place = start; private set
    /** How often the captain went through all six. */
    var lap = kit.lap; private set
    private var leg = 0f
    var boss: Boss? = null; private set
    /** Seconds until the bottle that was fired gets to the boss, or -1. */
    var rocket = -1f; private set

    var bubble = kit.bubble || wears(Gadget.BUBBLE); private set
    var magnet = 0f; private set
    /** Seconds left of FIZZ TIME, and of being safe after a knock. */
    var fizz = 0f; private set
    var safe = 0f; private set
    /** Knocks that the ride can still take. */
    private var armour = 0
    var bottles = if (wears(Gadget.SHAKE)) 1 else 0; private set
    val tally = IntArray(Stat.entries.size)
    val caps get() = tally[Stat.CAPS.ordinal]
    /** Metres won in the last gasp. */
    private var extra = 0
    val metres get() = x.toInt() + extra
    /** The six bosses, a bit each for those beaten in this run. */
    var beat = 0; private set
    private var floor = 0f; private var roof = 0f; private var ridden = 0f

    enum class Phase { FLY, TUMBLE, GASP, OVER }
    var phase = Phase.FLY; private set
    val over get() = phase == Phase.OVER
    var since = 0f; private set
    /** Where the needle of the last gasp is, from 0 to 1. The middle is best. */
    val needle get() = (since % (GASP_S * 2) / GASP_S).let { if (it > 1f) 2f - it else it }
    private var winded = false
    private val course = Course(seed, this)
    var paid = false

    init { if (wears(Gadget.HEADSTART) && !calm) fizz = 6f; course.from(if (fizz > 0f) 60f else 9f) }

    fun wears(g: Gadget) = g in kit.gadgets
    fun level(r: Ride) = kit.levels[r.ordinal]

    fun tell(what: What, x: Float, y: Float, n: Int = 0) { if (told < MOST_EVENTS) events[told++].let { it.what = what; it.x = x; it.y = y; it.n = n } }
    fun eachEvent(see: (Event) -> Unit) { for (i in 0 until told) see(events[i]); told = 0 }
    fun put(kind: Kind, x: Float, y: Float): Thing? = if (count >= MOST_THINGS || calm && kind != Kind.CAP && kind != Kind.BOT) null else things[count++].set(kind, x, y)
    private fun drop(i: Int) { count--; val t = things[i]; things[i] = things[count]; things[count] = t }

    fun add(s: Stat, n: Int = 1) {
        tally[s.ordinal] += n
        for (i in kit.goals.indices) { val g = kit.goals[i]; if (!g.done && g.stat == s && tally[s.ordinal] >= g.left) { g.done = true; tell(What.MISSION, x, body.y, i) } }
    }
    private fun earn(n: Int) = add(Stat.CAPS, if (twist == Twist.RICH) n * 2 else n)

    fun step(d: Float = STEP_S) {
        time += d; since += d
        when (phase) {
            Phase.FLY -> fly(d)
            Phase.TUMBLE -> {
                vx = max(0f, vx - 7f * d); travel(d); body.vy -= 24f * d; body.y += body.vy * d
                if (body.y < 0.5f) { body.y = 0.5f; if (body.vy < -3f) { body.vy *= -0.45f; tell(What.LAND, x, 0f) } else body.vy = 0f }
                move(d)
                if (since > TUMBLE_S) { since = 0f; phase = if (bottles > 0) Phase.GASP else Phase.OVER; if (phase == Phase.GASP) tell(What.GASP, x, body.y) }
            }
            Phase.GASP -> {}
            Phase.OVER -> {}
        }
    }

    private fun travel(d: Float) { val from = metres; x += vx * d; if (metres > from) { add(Stat.METRES, metres - from); if (caps == 0) add(Stat.POOR, metres - from) } }

    private fun fly(d: Float) {
        val b = boss
        pace = if (calm) 5.5f else 8.4f + 4.2f * (1 - exp(-(x + lap * 1500f + place.ordinal * 160f) / 2600f)) + min(1.2f, lap * 0.4f)
        val want = pace * if (fizz > 0f) 1.9f else 1f; vx += (want - vx) * min(1f, d * 4f)
        travel(d); leg += vx * d
        body.step(held, d, if (twist == Twist.FLOATY) 0.62f else if (place == Place.MOON) 0.85f else 1f)
        body.did?.let { tell(it, x, body.y) }
        if (body.onFloor && body.ride == null) { floor += vx * d; if (floor >= 1f) { floor -= 1f; add(Stat.FLOOR) } }
        if (body.y > body.high - 0.05f) { roof += vx * d; if (roof >= 1f) { roof -= 1f; add(Stat.CEILING) } }
        if (body.ride != null) { ridden += vx * d; if (ridden >= 1f) { ridden -= 1f; add(Stat.RIDDEN) } }
        if (magnet > 0f) magnet -= d; if (safe > 0f) safe -= d
        if (fizz > 0f) { fizz -= d; if (fizz <= 0f) { fizz = 0f; safe = 1.3f } }
        // The way ahead, until this place comes to its end and somebody waits there.
        if (b == null) {
            if (calm || leg + LAID < LEG) while (course.x < x + LAID) course.more()
            else if (leg > LEG && fizz <= 0f && clear()) { boss = Boss(place, this, random); tell(What.BOSS_COMES, x, body.y, place.ordinal) }
        } else {
            b.step(d)
            if (rocket >= 0f) { rocket -= d; if (rocket < 0f) { rocket = -1f; add(Stat.BOSS_HITS); b.hit(); if (b.beaten) won(b) } }
            if (b.gone > BOSS_OUT_S) next()
        }
        move(d); meet()
    }

    /** Whether no trap is left in front. */
    private fun clear(): Boolean { for (i in 0 until count) if (things[i].hurts && things[i].x > x - 1f) return false; return true }

    private fun won(b: Boss) {
        add(Stat.BOSSES); beat = beat or (1 shl place.ordinal)
        for (i in count - 1 downTo 0) if (things[i].hurts) { tell(What.SMASH, things[i].x, things[i].y); drop(i) }
        for (i in 0 until 40) put(Kind.CAP, x + b.ahead + 1f + i % 10 * 0.62f, 2.8f + i / 10 * 0.62f)?.look = place.ordinal
    }

    private fun next() {
        boss = null; leg = 0f; add(Stat.PLACES)
        if (place == Place.MOON) lap++
        place = Place.entries[(place.ordinal + 1) % Place.entries.size]
        if (wears(Gadget.BUBBLE)) bubble = true
        course.from(x + LAID - 8f); tell(What.PLACE, x, body.y, place.ordinal)
    }

    private fun move(d: Float) {
        val pull = if (magnet > 0f) 5.5f else if (body.ride?.let { level(it) > 0 } == true) 2.6f else if (wears(Gadget.MAGNET)) 1.9f else 0f
        var i = 0
        while (i < count) {
            val t = things[i]
            when (t.kind) {
                Kind.CAP -> if (pull > 0f || fizz > 0f) { val dx = x - t.x; val dy = body.y - t.y; val r = hypot(dx, dy); if (r < max(pull, if (fizz > 0f) 3.2f else 0f)) { val k = min(1f, d * (12f + 26f / (r + 0.3f))); t.x += dx * k + vx * d * 0.8f; t.y += dy * k } }
                Kind.CORK -> cork(t, d)
                Kind.BEAM -> { val was = t.age; if (t.age >= 0f) t.age += d else if (x >= t.x && phase == Phase.FLY) { t.age = 0f; tell(What.AIM, x, t.y) }; if (was < BEAM_AIM_S && t.age >= BEAM_AIM_S) tell(What.BEAM, x, t.y) }
                Kind.BOT -> if (t.age >= 0f) t.age += d else { t.x += t.vx * d }
                else -> { t.turn += t.spin * d; t.x += t.vx * d; if (t.kind >= Kind.SHOT) { t.y += t.vy * d; t.vy -= t.weight * d } }
            }
            val done = when (t.kind) { Kind.BEAM -> t.age > BEAM_AIM_S + BEAM_ON_S; Kind.CORK -> t.age > CORK_WARN_S && t.x < x - 7f; Kind.SHOT, Kind.BLOT -> t.x < x - 7f || t.y < -1f || t.y > CEILING + 9f; else -> t.x < x - 8f }
            if (done) { if (t.kind == Kind.BEAM && phase == Phase.FLY) add(Stat.DODGED); drop(i) } else i++
        }
    }

    private fun cork(t: Thing, d: Float) {
        val slow = if (wears(Gadget.CORKS)) 0.7f else 1f
        if (t.age < 0f) { if (x >= t.x && phase == Phase.FLY) { t.age = 0f; t.y = body.y; tell(What.WARN, x + ahead, t.y) } else return }
        val was = t.age; t.age += d * if (t.age < CORK_WARN_S) slow else 1f
        if (t.age < CORK_WARN_S) { if (t.age < CORK_WARN_S - CORK_LOCK_S) t.y += (body.y - t.y) * min(1f, d * 4.5f); return }
        if (was < CORK_WARN_S) { t.x = x + ahead + 1.2f; t.vx = -6.5f * slow; tell(What.CORK, t.x, t.y) }
        t.x += t.vx * d
    }

    /** Sees what the captain touches. */
    private fun meet() {
        val r = body.radius; var i = 0
        while (i < count && phase == Phase.FLY) {
            val t = things[i]
            if (t.kind == Kind.BOT) { if (t.age < 0f && kotlin.math.abs(t.x - x) < 0.9f && (if (body.ride != null) body.y < 1.3f else held || fizz > 0f)) { t.age = 0f; add(Stat.FOAMED); if (wears(Gadget.FOAM)) earn(5); tell(What.FOAM, t.x, 0.6f) }; i++; continue }
            if (!t.hurts) { if (hypot(t.x - x, t.y - body.y) < r + (if (t.kind == Kind.CAP) 0.42f else 0.75f)) { take(t); drop(i) } else i++; continue }
            if (boss?.beaten == true) { i++; continue }
            val g = t.gap(x, body.y)
            if (fizz > 0f) { if (g < 1.5f) { smash(t); drop(i) } else i++; continue }
            if (g < r) { if (safe > 0f) { i++; continue }; hurt(i); if (phase != Phase.FLY) return; i++; continue }
            if (g < t.nearest) t.nearest = g
            else if (!t.passed && t.nearest < r + (if (wears(Gadget.WHISKERS)) 0.50f else 0.30f) && g > t.nearest + 0.5f && safe <= 0f) { t.passed = true; add(Stat.WHISKERS); val pay = if (twist == Twist.WHISKERS) 10 else if (wears(Gadget.WHISKERS)) 5 else 2; earn(pay); tell(What.WHISKER, x, body.y, pay) }
            if (t.kind == Kind.CORK && !t.passed && t.age > CORK_WARN_S && t.x < x - 1.5f) { t.passed = true; add(Stat.DODGED) }
            i++
        }
    }

    private fun take(t: Thing) {
        val ride = body.ride
        when (t.kind) {
            Kind.CAP -> { earn(if (ride != null && level(ride) > 2) 2 else 1); tell(What.CAP, t.x, t.y, t.look); return }
            Kind.BUBBLE -> { bubble = true; tell(What.BUBBLE, t.x, t.y) }
            Kind.MAGNET -> { magnet = MAGNET_S; tell(What.MAGNET, t.x, t.y) }
            Kind.MINT -> { blast(); tell(What.MINT, t.x, t.y) }
            Kind.SHAKEN -> if (boss?.beaten == false) { if (rocket < 0f) { rocket = 0.45f; tell(What.FIRE, t.x, t.y) } } else { bottles = min(MOST_BOTTLES, bottles + 1); tell(What.SHAKEN, t.x, t.y, bottles) }
            Kind.CRATE -> { val r = Ride.entries.random(random); body.mount(r); armour = if (level(r) > 1) 1 else 0; safe = 1f; add(Stat.RIDES); tell(What.CRATE, t.x, t.y, r.ordinal); if (level(r) > 2) sweep() }
            else -> {}
        }
        add(Stat.GIFTS)
    }

    private fun blast() { fizz = FIZZ_S * if (wears(Gadget.LONG)) 1.5f else 1f; add(Stat.FIZZES) }
    private fun smash(t: Thing) { add(Stat.SMASHED); earn(3); tell(What.SMASH, if (t.kind == Kind.BEAM) x + 2f else t.x, if (t.kind == Kind.PRESS) body.y else t.y) }
    /** Pops every trap on the screen. */
    private fun sweep() { for (i in count - 1 downTo 0) if (things[i].hurts && things[i].x < x + ahead + 1f) { smash(things[i]); drop(i) } }

    private fun hurt(i: Int) {
        val t = things[i]; val ride = body.ride
        if (bubble) { bubble = false; safe = 1.4f; tell(What.POP, x, body.y) }
        else if (ride != null && armour > 0) { armour--; safe = 1.4f; tell(What.POP, x, body.y) }
        else if (ride != null) { body.mount(null); safe = 1.7f; tell(What.WRECK, x, body.y, ride.ordinal) }
        else { phase = Phase.TUMBLE; since = 0f; held = false; body.vy = 5f; tell(What.OUCH, x, body.y, t.kind.ordinal); return }
        if (wears(Gadget.SOFT)) sweep()
    }

    // ---- The last gasp

    /** Uses one shaken bottle when the needle is where it is now. The middle gives a second wind, once. */
    fun gasp() {
        if (phase != Phase.GASP || since < 0.35f) return
        val off = kotlin.math.abs(needle - 0.5f); bottles--
        when {
            off < 0.075f -> { add(Stat.PERFECTS); if (!winded) { winded = true; tell(What.WIND, x, body.y); wind(); return }; extra += 100; add(Stat.METRES, 100); tell(What.PERFECT, x, body.y, 100) }
            off < 0.22f -> { extra += 40; add(Stat.METRES, 40); tell(What.GOOD, x, body.y, 40) }
            else -> { earn(15); tell(What.MISS, x, body.y, 15) }
        }
        since = 0f
        if (bottles == 0) phase = Phase.OVER
    }

    private fun wind() { for (i in count - 1 downTo 0) if (things[i].hurts) drop(i); phase = Phase.FLY; since = 0f; body.vy = 9f; blast(); fizz = 2.6f; vx = pace }

    /** Leaves it at that: the player has had enough. */
    fun stop() { phase = Phase.OVER }
}
