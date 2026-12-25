package io.github.realmrlogan.leapleaf.play

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt
import kotlin.random.Random

const val STEP_S = 1f / 120
const val GRAVITY = 25f
const val BOUNCE_HIGH = 4.3f          // units up from an ordinary ledge
private const val CRISP_HIGH = 5.5f   // from one that was turned to just in time
private const val SPRING_HIGH = 9.2f
private const val RUBBER_HIGH = 8f
private const val STOMP_HIGH = 4.6f
private const val FLING_HIGH = 9.5f   // back up after a fall
const val FASTEST = 13f               // sideways
private const val FASTEST_FALL = 17f
private const val STEER = 16f         // how hard it goes after the finger
const val CRISP_S = 0.3f              // turn this soon before landing for a crisp one
private const val FAIR_S = 0.2f       // what turning the page has just put in the way doesn't hurt yet
private const val FLIP_REST_S = 0.1f
private const val SAFE_S = 2.2f       // after a knock or a fall nothing hurts, and every ledge holds
private const val PLANE_S = 2.3f
private const val PLANE_UP = 12f
const val BUBBLE_UP = 5f
private const val BUBBLE_SPEED = 4.6f
const val HEARTS = 3
const val CONFETTI_HEART = 50         // this much confetti mends a heart
const val TUCK_R = 0.42f
private const val EYE = 5.2f          // Tuck's height on the screen
private const val DANGER_LAG = 6.5f   // the danger is never further below the screen than this
const val MOST_SHOTS = 24
private const val MENDS_S = 3.5f      // torn ledges are pasted back

/** One climb. It allocates nothing while it goes, except when the endless scroll is unrolled further. */
class Run(val page: Page, val tries: Int = 0, seed: Int = 1) {
    private val random = Random(seed)
    private val cutter = if (page.endless) Cutter(page, seed) else Cutter(page)
    val ledges: ArrayList<Ledge> = cutter.ledges; val foes: ArrayList<Foe> = cutter.foes; val items: ArrayList<Item> = cutter.items; val winds: ArrayList<Wind> = cutter.winds
    /** What's near the screen, as places in the lists. */
    var ledgeFrom = 0; private set; var ledgeTo = 0; private set
    var foeFrom = 0; private set; var foeTo = 0; private set
    var itemFrom = 0; private set; var itemTo = 0; private set
    private var windNow = 0

    var time = 0f; private set
    /** The middle of Tuck's feet. */
    var x = 5f; private set
    var y = 0f; private set
    var vx = 0f; private set
    var vy = up(BOUNCE_HIGH); private set
    var side = Side.DAY; private set
    var sinceFlip = 9f; private set
    var sinceLand = 9f; private set
    var facing = 1f; private set
    /** How far the finger still wants to go. */
    var want = 0f; private set
    private var push = 0f

    /** The bottom of the screen. It only goes up. */
    var camera = -1.5f; private set
    /** Where the danger from below is, or far down if there's none. */
    var danger = if (page.rise > 0f || page.endless) -9f else -99f; private set
    val high get() = max(best, 0f)
    private var best = 0f

    /** Lost tries bring a little more. */
    val whole = HEARTS + (if (tries >= 2) 1 else 0) + (if (tries >= 5) 1 else 0) + (if (tries >= 8) 1 else 0)
    var hearts = whole; private set
    var crane = tries >= 3; private set
    var safe = 0f; private set
    /** Seconds of flight left in the paper plane. */
    var plane = 0f; private set
    var bubble: Item? = null; private set
    var confetti = 0; private set
    private var toHeart = 0
    /** One bit for each gold scrap. */
    var scraps = 0; private set
    var crisp = 0; private set
    var bestCrisp = 0; private set
    var stomps = 0; private set
    val stomped = IntArray(FoeKind.entries.size)
    var unhurt = true; private set
    var wind = 0f; private set
    /** Till the page turns by itself; far off if it doesn't. */
    var turnIn = if (page.turn > 0f) page.turn + 2f else 1e6f; private set
    private var turnEvery = page.turn

    var boss: Boss? = null; private set
    val shots = Array(MOST_SHOTS) { Shot() }
    private var nextShot = 0

    var won = false; private set
    var over = false; private set
    var paid = false; internal set
    /** Bits: 1 to the top, 2 all three scraps, 4 no heart lost. A boss has no scraps, so beating it gives both. */
    val stars get() = if (!won) 0 else 1 or (if (scraps == 7 || page.boss != null) 2 else 0) or (if (unhurt) 4 else 0)

    init { see() }

    // ---- The player

    /** Moves the finger by [dx]. */
    fun steer(dx: Float) { want = (want + dx).coerceIn(-WIDE * 0.6f, WIDE * 0.6f) }
    /** Goes [dx] from here, whatever was wanted before. */
    fun aim(dx: Float) { want = dx }
    /** Keys: -1 left, 1 right, 0 let go. */
    fun hold(dir: Float) { push = dir; if (dir != 0f) want = 0f }
    fun letGo() { want = 0f }

    fun flip() {
        if (over || sinceFlip < FLIP_REST_S) return
        turnPage()
        if (page.turn > 0f || turnEvery > 0f) turnIn = max(turnIn, 1.2f) // never straight back under your feet
    }

    private fun turnPage() {
        side = side.other; sinceFlip = 0f; tell(What.FLIP, x, y)
        if (bubble != null) pop()
    }

    // ---- Time

    fun step() {
        val dt = STEP_S
        time += dt; sinceFlip += dt; sinceLand += dt
        for (i in ledgeFrom until ledgeTo) ledges[i].step(time, dt)
        for (i in foeFrom until foeTo) foes[i].step(time, dt)
        stepShots(dt)
        boss?.step(this, dt)
        if (over) { if (!won) { vy = max(-FASTEST_FALL, vy - GRAVITY * dt); y += vy * dt }; return }
        if (safe > 0f) safe -= dt
        if (turnIn < 1e5f) { val soon = turnIn > TURN_WARN_S; turnIn -= dt; if (soon && turnIn <= TURN_WARN_S) tell(What.TURN_SOON, x, y); if (turnIn <= 0f) { turnPage(); turnIn = turnEvery } }

        val from = y
        move(dt)
        if (plane <= 0f && bubble == null) land(from)
        pick()
        touch()
        rise(dt)
        if (!over && y < max(camera - 1f, danger)) fall()
        see()
        if (page.boss != null && boss == null && y > page.long + 1f) enterRoom()
    }

    private fun move(dt: Float) {
        wind = 0f
        while (windNow < winds.size && winds[windNow].to < y) windNow++
        if (windNow < winds.size && y > winds[windNow].from) wind = winds[windNow].push
        if (push != 0f) vx += (push * FASTEST * 0.72f - vx) * min(1f, dt * 14)
        else { vx = (want * STEER).coerceIn(-FASTEST, FASTEST); want -= vx * dt; if (abs(want) < 0.001f) want = 0f }
        if (abs(vx) > 0.6f) facing = if (vx > 0) 1f else -1f
        x = wrap(x + (vx + if (plane > 0f) 0f else wind) * dt)
        val b = bubble
        when {
            plane > 0f -> { plane -= dt; vy = PLANE_UP; y += vy * dt; if (plane <= 0f) { vy = up(BOUNCE_HIGH); safe = max(safe, 1.2f) } }
            b != null -> { vy = BUBBLE_SPEED; y += vy * dt; if (y > b.y + BUBBLE_UP) pop() }
            else -> { vy = max(-FASTEST_FALL, vy - GRAVITY * dt); y += vy * dt }
        }
        best = max(best, y)
    }

    private fun up(high: Float) = sqrt(2 * GRAVITY * high)

    /** Whether [l] would hold Tuck now. */
    fun holds(l: Ledge) = l.gone <= 0f && l.open && (l.side == Side.BOTH || l.side == side || safe > 0f)
    fun real(s: Side) = s == Side.BOTH || s == side

    private fun land(from: Float) {
        if (vy > 0f) return
        for (i in ledgeFrom until ledgeTo) {
            val l = ledges[i]
            if (from + 0.02f < l.y - 0.05f || y > l.y || !holds(l) || !near(x, l.x, l.half + 0.22f)) continue
            y = l.y; l.pressed = 0f; sinceLand = 0f
            when (l.kind) {
                LedgeKind.FINISH -> { vy = up(BOUNCE_HIGH); win(); return }
                LedgeKind.SPRING -> { vy = up(SPRING_HIGH); tell(What.SPRING, x, y) }
                else -> {
                    val c = l.side != Side.BOTH && sinceFlip < CRISP_S
                    if (c) { crisp++; bestCrisp = max(bestCrisp, crisp); vy = up(CRISP_HIGH); tell(What.CRISP, x, y, crisp); gather(min(crisp, 5)) }
                    else { if (l.side != Side.BOTH) crisp = 0; vy = up(BOUNCE_HIGH); tell(What.BOUNCE, x, y) }
                    if (l.kind == LedgeKind.TEAR) { l.gone = MENDS_S; tell(What.TEAR, l.x, l.y) }
                }
            }
            return
        }
    }

    private fun gather(n: Int) {
        confetti += n; toHeart += n
        if (toHeart >= CONFETTI_HEART) { toHeart -= CONFETTI_HEART; if (hearts < whole) { hearts++; tell(What.HEART, x, y) } }
    }

    private fun pick() {
        for (i in itemFrom until itemTo) {
            val t = items[i]
            if (t.kind == ItemKind.BUBBLE && t.taken) { t.back -= STEP_S; if (t.back <= 0f) t.taken = false else continue } // nobody gets stranded
            if (t.taken || !real(t.side) || abs(t.y - (y + 0.5f)) > 0.95f || !near(x, t.x, 0.95f)) continue
            if (t.kind == ItemKind.BUBBLE && (plane > 0f || bubble != null)) continue
            t.taken = true
            when (t.kind) {
                ItemKind.CONFETTI -> { gather(1); tell(What.CONFETTI, t.x, t.y, t.n) }
                ItemKind.SCRAP -> { scraps = scraps or (1 shl t.n); tell(What.SCRAP, t.x, t.y, t.n) }
                ItemKind.PLANE -> { plane = PLANE_S; bubble = null; tell(What.PLANE, t.x, t.y) }
                ItemKind.CRANE -> { crane = true; tell(What.CRANE, t.x, t.y) }
                ItemKind.HEART -> { if (hearts < whole) hearts++; tell(What.HEART, t.x, t.y) }
                ItemKind.BUBBLE -> { bubble = t; t.back = BUBBLE_UP / BUBBLE_SPEED + 1.5f; tell(What.BUBBLE, t.x, t.y) }
            }
        }
    }

    private fun pop() { bubble = null; vy = up(BOUNCE_HIGH); tell(What.POP, x, y + 0.5f) }

    private fun touch() {
        if (plane > 0f) return
        for (i in foeFrom until foeTo) {
            val f = foes[i]
            if (f.beaten || !real(f.side) || !near(x, f.x, f.kind.r + TUCK_R)) continue
            val dy = y - f.y
            if (dy > f.kind.r + 0.1f || dy < -f.kind.r - 0.4f) continue
            if (f.kind.stomp && vy < 0f && dy > (if (f.kind == FoeKind.CLIP) -0.55f else -0.3f)) { // from above, and only just is enough: landing beside a clip counts
                if (f.kind != FoeKind.RUBBER) f.beaten = true
                stomps++; stomped[f.kind.ordinal]++; sinceLand = 0f; vy = up(if (f.kind == FoeKind.RUBBER) RUBBER_HIGH else STOMP_HIGH); tell(What.STOMP, f.x, f.y, f.kind.ordinal); gather(3)
            } else if (vy > 0f && (f.kind == FoeKind.TACK || f.kind.stomp && dy > -0.3f) || f.kind == FoeKind.RUBBER || !near(x, f.x, f.kind.r * 0.7f + TUCK_R * 0.55f)) continue // brushing past is fine, and so is leaving upwards
            else if (f.side == Side.BOTH || sinceFlip > FAIR_S) { hurt(); return }
        }
        for (s in shots) if (s.live && real(s.side) && (s.side == Side.BOTH || sinceFlip > FAIR_S) && near(x, s.x, 0.54f) && abs(s.y - (y + 0.45f)) < 0.62f) { s.live = false; hurt(); return }
        val b = boss ?: return
        if (!b.canBeHit || !real(b.side) || !near(x, b.x, b.r + 0.2f)) return
        val dy = y - b.y
        if (dy > b.r || dy < -b.r - 0.45f) return
        if (vy < 0f && dy > 0.1f) {
            vy = up(STOMP_HIGH); sinceLand = 0f; safe = max(safe, 0.5f)
            if (b.hit()) { for (s in shots) s.live = false; tell(What.BOSS_BEATEN, b.x, b.y); win() } else { tell(What.BOSS_HIT, b.x, b.y, b.hits); if (b.hits % 2 == 0) gift(if (b.x < 5f) 7.5f else 2.5f, b.floor + 8.2f) }
        } else if (abs(across(x, b.x)) < b.r && sinceFlip > FAIR_S) hurt()
    }

    private fun hurt() {
        if (safe > 0f || over) return
        vy = up(BOUNCE_HIGH * 0.8f); bubble = null
        lose(What.HURT)
    }

    private fun fall() {
        y = max(camera - 1f, danger); vy = up(FLING_HIGH); bubble = null
        lose(What.FALL)
    }

    private fun lose(how: What) {
        crisp = 0; safe = SAFE_S
        if (crane) { crane = false; tell(What.SAVED, x, y); return }
        hearts--; unhurt = false; tell(how, x, y)
        if (hearts <= 0) { over = true; tell(What.LOST, x, y); vy = up(BOUNCE_HIGH) }
    }

    private fun win() { won = true; over = true; tell(What.WON, x, y) }

    private fun rise(dt: Float) {
        val to = y - EYE
        if (boss == null && to > camera) camera += (to - camera) * min(1f, dt * 7)
        val b = boss
        if (b != null) { if (camera < b.floor) camera = min(b.floor, camera + max(1f, (b.floor - camera) * 5) * dt)
            if (b.kind.teeth && b.mood != Boss.Mood.BEATEN) { val k = (time - bossAt + 1f) % TEETH_S; danger = b.floor + if (k > TEETH_S - 3.4f) min(2.6f, (k - TEETH_S + 3.4f) * 2.2f) - 0.4f else max(-1.4f, 2.2f - k * 3f) }
            else danger = min(danger, camera - 2f)
        } else if (page.rise > 0f || page.endless) danger = max(danger + (if (page.endless) ((best - 200f) / 450f).coerceIn(0f, 3.4f) else page.rise) * dt, camera - DANGER_LAG)
    }

    /** Everything from a little under the screen to a little over it. */
    private fun see() {
        if (page.endless) while (cutter.top < camera + VIEW + 25f) cutter.more()
        val lo = camera - 5f; val hi = camera + VIEW + 10f
        while (ledgeFrom < ledges.size && ledges[ledgeFrom].baseY < lo) ledgeFrom++
        while (ledgeTo < ledges.size && ledges[ledgeTo].baseY < hi) ledges[ledgeTo++].step(time, 0f)
        while (foeFrom < foes.size && foes[foeFrom].baseY < lo - 4f) foeFrom++
        while (foeTo < foes.size && foes[foeTo].baseY < hi) foes[foeTo++].step(time, 0f)
        while (itemFrom < items.size && items[itemFrom].y < lo) itemFrom++
        while (itemTo < items.size && items[itemTo].y < hi) itemTo++
    }

    // ---- The boss

    private var bossAt = 0f

    private fun enterRoom() {
        val k = page.boss!!; val f = page.long + 1f; val b = Boss(k, f, page.back, random, tries); boss = b; bossAt = time
        winds.clear(); wind = 0f; danger = min(danger, f - 3f)
        // Wide enough to feel safe on, but the best places to jump from are on one side only.
        while (ledges.last().baseY > f + 0.5f) ledges.removeAt(ledges.lastIndex)
        foes.removeAll { it.baseY > f }; items.removeAll { it.y > f }
        val narrow = if (k.ordinal >= 3) 0.85f else 1f
        add(2.2f, f + 1.5f, 1.35f * narrow, Side.BOTH); add(7.8f, f + 1.5f, 1.35f * narrow, Side.BOTH); add(5f, f + 1.9f, 1.1f * narrow, if (k.ordinal >= 2) Side.NIGHT else Side.BOTH)
        add(0f, f + 4.4f, 1.15f * narrow, Side.NIGHT); add(5f, f + 4.7f, 1.15f * narrow, Side.DAY)
        add(2.5f, f + 6.6f, narrow, Side.DAY); add(7.5f, f + 6.6f, narrow, Side.NIGHT)
        ledgeTo = min(ledgeTo, ledges.size); foeTo = min(foeTo, foes.size); itemTo = min(itemTo, items.size)
        ledgeFrom = min(ledgeFrom, ledgeTo); foeFrom = min(foeFrom, foeTo); itemFrom = min(itemFrom, itemTo)
        if (k.turnsPage > 0f) { turnEvery = k.turnsPage; turnIn = turnEvery + 3f }
        if (page.hard > 0.3f || page.back) items += Item(ItemKind.CRANE, 5f, f + 8.2f, Side.BOTH)
        gift(5f, f + 6.4f)
        vy = up(6.5f); safe = max(safe, 1.6f); bubble = null; plane = 0f // the page itself pops him in
        tell(What.BOSS_COMES, 5f, f + 10f)
    }
    /** A heart to fetch. */
    private fun gift(x: Float, y: Float) { items += Item(ItemKind.HEART, x, y, Side.BOTH); see() }
    private fun add(x: Float, y: Float, half: Float, s: Side) { ledges += Ledge(x, y, half, s, LedgeKind.PLAIN) }

    internal fun shoot(x: Float, y: Float, vx: Float, vy: Float, s: Side) { shots[nextShot].run { live = true; this.x = wrap(x); this.y = y; this.vx = vx; this.vy = vy; side = s; age = 0f }; nextShot = (nextShot + 1) % MOST_SHOTS }

    private fun stepShots(dt: Float) {
        for (s in shots) if (s.live) {
            val was = s.y
            s.age += dt; s.x = wrap(s.x + s.vx * dt); s.y += s.vy * dt
            if (s.y < camera - 1f || s.age > 5f) s.live = false
            if (page.boss?.breaks == true) for (i in ledgeFrom until ledgeTo) { val l = ledges[i]
                if (l.gone <= 0f && l.baseY > page.long + 3.5f && was > l.y && s.y <= l.y && (s.side == Side.BOTH || l.side == Side.BOTH || l.side == s.side) && near(s.x, l.x, l.half)) { l.gone = MENDS_S; s.live = false; tell(What.TEAR, l.x, l.y); break }
            }
        }
    }

    // ---- What happened, for the pictures and sounds

    private val events = Array(32) { Event() }
    private var told = 0
    internal fun tell(what: What, x: Float, y: Float, n: Int = 0) { if (told < events.size) events[told++].let { it.what = what; it.x = x; it.y = y; it.n = n } }
    /** Everything since the last call. */
    fun eachEvent(see: (Event) -> Unit) { for (i in 0 until told) see(events[i]); told = 0 }

    companion object { const val TURN_WARN_S = 0.9f; private const val TEETH_S = 11f }
}
