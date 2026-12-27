package io.github.realmrlogan.fizzwhisker.play

import kotlin.random.Random

/** Whole numbers kept by name; 0 when never set. */
interface ProgressStore {
    fun get(name: String): Int
    fun set(name: String, value: Int)
}

/** What a run brought. */
class Payout(val caps: Int, val newBest: Boolean, /** Of the three missions, those done in this run. */ val done: List<Mission>, val issueUp: Boolean, val reward: Int, val won: List<Wear>, val stars: Int)

const val WORN_AT_ONCE = 2
const val DAY_STARS = 3

/** What the run of the day is: the same for everybody, worked out from the date alone. */
class Daily(val day: Int) {
    val twist = Twist.entries[Random(day * 31 + 7).nextInt(Twist.entries.size)]
    val place = Place.entries[Random(day * 17 + 3).nextInt(Place.entries.size)]
    fun run(kit: Kit) = Run(place, day, kit, twist)
    companion object { val GOALS = intArrayOf(300, 600, 1000); const val STAR_PAY = 60 }
}

/** Everything the player keeps. Names never change: older versions saved under them. */
class Progress(private val store: ProgressStore) {
    private fun bit(name: String, i: Int) = store.get(name) shr i and 1 == 1
    private fun mark(name: String, i: Int) = store.set(name, store.get(name) or (1 shl i))

    var caps get() = store.get("caps"); private set(v) = store.set("caps", v.coerceIn(0, 9_999_999))
    var best get() = store.get("best"); private set(v) = store.set("best", v)
    var runs get() = store.get("runs"); private set(v) = store.set("runs", v)

    // ---- The places

    fun beaten(p: Place) = bit("beaten", p.ordinal)
    /** A place can be started from once the boss before it is beaten. */
    fun open(p: Place) = p.ordinal == 0 || beaten(Place.entries[p.ordinal - 1])
    var start: Place
        get() = Place.entries.getOrNull(store.get("start"))?.takeIf(::open) ?: Place.WORKS
        set(p) { if (open(p)) store.set("start", p.ordinal) }

    // ---- Missions

    /** Counts up through every volume. */
    private var steps get() = store.get("issue"); set(v) = store.set("issue", v)
    val volume get() = steps / Mission.ISSUES + 1
    val issue get() = steps % Mission.ISSUES + 1
    fun missions(): List<Mission> = List(Mission.AT_ONCE) { i -> Mission.ALL[(issue - 1) * Mission.AT_ONCE + i].let { m -> if (volume == 1) m else Mission(m.stat, if (m.n < 4) m.n + (volume - 1).coerceAtMost(3) else (m.n * (1 + 0.5f * (volume - 1).coerceAtMost(4))).toInt() / 5 * 5, m.once) } }
    fun done(i: Int) = bit("missionsDone", i)
    /** How much of a mission is done, over all runs. */
    fun soFar(i: Int) = if (done(i)) missions()[i].n else if (missions()[i].once) 0 else store.get("mission$i")
    val reward get() = 80 + steps * 12

    /** Each new volume pays a tenth more caps. */
    val bonus get() = 1f + 0.1f * (volume - 1)

    // ---- Wearing and tuning

    fun owns(w: Wear) = w.price == 0 && w.won == null || bit(if (w is Suit) "suits" else "jets", (w as Enum<*>).ordinal)
    fun buy(w: Wear): Boolean { if (owns(w) || w.won != null || caps < w.price) return false; caps -= w.price; give(w); return true }
    private fun give(w: Wear) = mark(if (w is Suit) "suits" else "jets", (w as Enum<*>).ordinal)
    var suit: Suit
        get() = Suit.entries.getOrNull(store.get("suit"))?.takeIf(::owns) ?: Suit.CAPTAIN
        set(s) { if (owns(s)) store.set("suit", s.ordinal) }
    var jet: Jet
        get() = Jet.entries.getOrNull(store.get("jet"))?.takeIf(::owns) ?: Jet.COLA
        set(j) { if (owns(j)) store.set("jet", j.ordinal) }

    fun owns(g: Gadget) = bit("gadgets", g.ordinal)
    fun buy(g: Gadget): Boolean { if (owns(g) || caps < g.price) return false; caps -= g.price; mark("gadgets", g.ordinal); if (worn().size < WORN_AT_ONCE) wear(g); return true }
    fun wears(g: Gadget) = owns(g) && bit("worn", g.ordinal)
    fun worn() = Gadget.entries.filter(::wears)
    /** Puts a gadget on, or takes it off. False if both places are taken. */
    fun wear(g: Gadget): Boolean {
        if (!owns(g)) return false
        if (!wears(g) && worn().size >= WORN_AT_ONCE) return false
        store.set("worn", store.get("worn") xor (1 shl g.ordinal)); return true
    }

    fun level(r: Ride) = store.get("ride${r.ordinal}").coerceIn(0, TUNING.size)
    /** Tunes a ride a step further. The last step brings a suit too, which is returned by [settle]. */
    fun tune(r: Ride): Boolean { val l = level(r); if (l >= TUNING.size || caps < TUNE_PRICE[l]) return false; caps -= TUNE_PRICE[l]; store.set("ride${r.ordinal}", l + 1); return true }

    private fun has(w: Won) = when (w) {
        Won.BALL, Won.STOMPER, Won.COPTER, Won.SCOOTER, Won.BOOTH, Won.WHALE -> level(Ride.valueOf(w.name)) == TUNING.size
        Won.FLATT -> beaten(Place.MOON)
        Won.ISSUE10 -> steps >= 9
        Won.VOLUME2 -> volume > 1
        Won.DAYS -> allDayStars >= 10
    }
    /** Hands over all that has been won since, and returns it. */
    fun settle(): List<Wear> = (Suit.entries + Jet.entries).filter { it.won != null && !owns(it) && has(it.won!!) }.onEach(::give)

    // ---- The run of the day

    val allDayStars get() = store.get("dayStars")
    /** The stars won on [day], and the furthest flown. */
    fun dayStars(day: Int) = if (store.get("day") == day) store.get("dayWon") else 0
    fun dayBest(day: Int) = if (store.get("day") == day) store.get("dayBest") else 0

    // ---- Runs

    /** What to set out with. Whoever is new, or had a few short runs, starts with a bubble. */
    fun kit(lap: Int = 0) = Kit(worn(), IntArray(Ride.entries.size) { level(Ride.entries[it]) }, bubble = runs < 4 || store.get("short") >= 3,
        goals = missions().mapIndexed { i, m -> Goal(m.stat, m.n - soFar(i)).also { it.done = done(i) } }, lap = lap)

    /** Keeps all that a run brought. Call it whenever a run is over or may be left: it's paid once. */
    fun keep(run: Run, day: Int? = null): Payout {
        if (run.paid) return Payout(0, false, emptyList(), false, 0, emptyList(), 0)
        run.paid = true
        val got = (run.caps * bonus).toInt(); caps += got; runs++
        val newBest = run.metres > best; if (newBest) best = run.metres
        store.set("short", if (run.metres < 260) store.get("short") + 1 else 0)
        store.set("beaten", store.get("beaten") or run.beat)
        val now = missions(); val done = ArrayList<Mission>()
        for ((i, m) in now.withIndex()) if (!done(i)) {
            val n = run.tally[m.stat.ordinal] + soFar(i)
            if (n >= m.n) { mark("missionsDone", i); done += m } else if (!m.once) store.set("mission$i", n)
        }
        val up = now.indices.all(::done); val pay = reward
        if (up) { caps += pay; steps++; store.set("missionsDone", 0); for (i in now.indices) store.set("mission$i", 0) }
        var stars = 0
        if (day != null) {
            if (store.get("day") != day) { store.set("day", day); store.set("dayWon", 0); store.set("dayBest", 0) }
            val had = dayStars(day); val won = Daily.GOALS.count { run.metres >= it }
            if (won > had) { stars = won - had; store.set("dayWon", won); store.set("dayStars", allDayStars + stars); caps += stars * Daily.STAR_PAY }
            if (run.metres > dayBest(day)) store.set("dayBest", run.metres)
        }
        return Payout(got, newBest, done, up, if (up) pay else 0, settle(), stars)
    }

    var seenStrip get() = store.get("seenStrip") != 0; set(v) = store.set("seenStrip", if (v) 1 else 0)
    var muted get() = store.get("muted") != 0; set(v) = store.set("muted", if (v) 1 else 0)
    var noMusic get() = store.get("noMusic") != 0; set(v) = store.set("noMusic", if (v) 1 else 0)
}
