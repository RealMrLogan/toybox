package io.github.realmrlogan.tanglewick.play

/** Where progress is kept. The rules don't know it's SharedPreferences. */
interface Store {
    fun get(key: String): String?
    fun put(key: String, value: String)
}

/** What finishing a maze brought, for the card that says so. */
class Reward(val before: Int, val after: Int, val coins: Int, val opened: World?, val prize: Item?, val wildOpened: Boolean, val best: Boolean)

/** Everything the player keeps. Saved as it happens; anything missing or unreadable counts as not earned yet. */
class Progress(private val store: Store) {
    private fun number(key: String, most: Int = Int.MAX_VALUE) = (store.get(key)?.toIntOrNull() ?: 0).coerceIn(0, most)
    private fun put(key: String, n: Int) = store.put(key, n.toString())

    var coins get() = number("coins"); private set(v) = put("coins", v)
    fun percent(w: World) = number("percent_${w.name}", 100)
    fun cleared(w: World) = number("cleared_${w.name}")
    /** Times lost in a row on the maze this world is at. */
    fun losses(w: World) = number("losses_${w.name}")
    val total get() = World.entries.sumOf { percent(it) } / World.entries.size

    fun open(w: World) = w.ordinal == 0 || percent(World.entries[w.ordinal - 1]) >= OPENS_AT
    val openWorlds get() = World.entries.count(::open)
    /** Where Play goes: the last world played, or the next one once that is done. */
    var world: World
        get() {
            val last = World.entries.getOrNull(number("world")) ?: World.GREENHOLLOW
            return if (percent(last) < 100 && open(last)) last else World.entries.firstOrNull { open(it) && percent(it) < 100 } ?: last
        }
        set(w) = put("world", w.ordinal)

    val wildOpen get() = percent(World.GREENHOLLOW) >= 100
    val wildBest get() = number("wild_best")

    var muted get() = number("muted") == 1; set(v) = put("muted", if (v) 1 else 0)
    var noMusic get() = number("no_music") == 1; set(v) = put("no_music", if (v) 1 else 0)
    /** Hints already shown, so each is shown once. */
    fun told(hint: String): Boolean { val t = store.get("told_$hint") != null; if (!t) store.put("told_$hint", "1"); return t }

    var satchel: IntArray
        get() = IntArray(4) { number("special_${Special.entries[it].name}", SATCHEL_MOST) }
        set(v) = v.forEachIndexed { i, n -> put("special_${Special.entries[i].name}", n) }

    fun next(w: World) = levelFor(w, percent(w), cleared(w), losses(w))

    /** Keeps the coins of a run that may never be finished. The caller remembers how many, for [finish]. */
    fun bank(n: Int) { if (n > 0) coins += n }

    /** Coins are kept however a maze ends; everything else needs the gate. Call once for each run, with what was [banked] on the way. */
    fun finish(run: Run, banked: Int = 0): Reward {
        val w = run.level.world; val had = percent(w); val wild = run.level.deep > 0
        bank(run.coins - banked)
        if (wild) { val best = run.cleared && run.level.deep > wildBest; if (best) put("wild_best", run.level.deep); return Reward(0, 0, run.coins, null, null, false, best) }
        if (!run.cleared) { put("losses_${w.name}", losses(w) + 1); return Reward(had, had, run.coins, null, null, false, false) }
        satchel = run.satchel
        put("losses_${w.name}", 0); put("cleared_${w.name}", cleared(w) + 1)
        val now = when { had >= WARDEN_AT -> 100; else -> minOf(WARDEN_AT, had + STEP_CLEAR + if (run.chest) STEP_CHEST else 0) }
        val nextWorld = World.entries.getOrNull(w.ordinal + 1); val shut = nextWorld != null && !open(nextWorld); val wildShut = !wildOpen
        put("percent_${w.name}", now)
        val prize = if (had < 100 && now == 100) Wardrobe.prize(w)?.also { own(it) } else null
        return Reward(had, now, run.coins, nextWorld?.takeIf { shut && open(it) }, prize, wildShut && wildOpen, false)
    }

    // ---- Things to wear

    private val owned: MutableSet<String> = store.get("owned")?.split(' ')?.filter { it.isNotEmpty() }?.toMutableSet() ?: mutableSetOf()
    private fun own(i: Item) { if (owned.add(i.key)) store.put("owned", owned.joinToString(" ")) }
    fun owns(i: Item) = i.price == 0 || i.key in owned
    fun worn(s: Slot): Item = Wardrobe.of(s).firstOrNull { it.id == store.get("worn_${s.name}") && owns(it) } ?: Wardrobe.of(s).first()
    fun wears(i: Item) = worn(i.slot) === i
    fun wear(i: Item): Boolean { if (!owns(i)) return false; store.put("worn_${i.slot.name}", i.id); return true }
    /** Buys and puts it on. */
    fun buy(i: Item): Boolean {
        if (owns(i) || i.price < 0 || coins < i.price) return false
        coins -= i.price; own(i); return wear(i)
    }
}
