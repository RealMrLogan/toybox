package io.github.realmrlogan.parlantern.play

import kotlin.random.Random

/** What came of an answer. [meant] names the sentence the player did say, when it means something else. */
sealed class Reply {
    class Good(val coins: Int, val first: Boolean) : Reply()
    /** [kept] is how many tiles at the start may stay. */
    class Wrong(val meant: String?, val kept: Int = 0) : Reply()
}

/** What the player has bought that helps. */
class Help(val tea: Int = 0, val bowl: Int = 0, val glass: Int = 0)

/** One night at the stall: its customers one after another, and how it goes. Without a [night] it is the Long Night, which goes on until three slips. */
class Shop(stock: Stock, book: Book, val memory: Memory, val night: Night?, private val dice: Random, help: Help = Help(), val byEar: Boolean = false, voices: Set<String> = emptySet(), reach: Int = 0) {
    private val book = book
    private val maker = Maker(stock, book, memory, dice, night ?: Night.ALL[reach], byEar).also { it.voices = voices }
    private val line: ArrayDeque<Kind>
    private val kinds = Night.ALL.take(reach + 1).flatMap { it.wants }.filter { it !in SOCIAL }
    private val patience = 1f + 0.25f * help.tea; private val bowl = help.bowl
    /** Hints that don't cost a coin. */
    var hints = HINTS[help.glass]; private set

    val customers = night?.wants?.size ?: Int.MAX_VALUE
    var served = 0; private set
    var first = 0; private set
    var coins = 0; private set
    var streak = 0; private set
    var best = 0; private set
    var hearts = if (night == null) 3 else 0; private set
    var slips = 0; private set
    private var hinted = false; private var paidHint = false
    /** How much of the customer's lantern is left, from 1 to 0. */
    var light = 1f; private set
    private var burn = 0f
    var over = false; private set

    init {
        val w = (night?.wants ?: emptyList()).toMutableList()
        // A greeting comes first and a goodbye last. The rest is mixed, but what is new gets served before it is talked about.
        val start = w.filter { it == Kind.HOW || it == Kind.NAME }; val end = w.filter { it == Kind.BYE || it == Kind.THANKS }; w.removeAll(start + end)
        val lead = w.filter { it == Kind.SERVE }.take(w.size / 3); for (k in lead) w.remove(k)
        line = ArrayDeque(start + lead + w.shuffled(dice) + end)
    }

    var visit: Visit = take(); private set

    private fun take(): Visit {
        val k = if (night == null) kinds[dice.nextInt(kinds.size)] else line.removeFirst(); val v = maker.next(k)
        light = 1f; slips = 0; hinted = false; paidHint = false
        burn = 1f / (patience * when (v.kind) { Kind.SERVE, Kind.WHAT, Kind.PRICE, Kind.SKY -> 30f; Kind.GUIDE -> 75f; Kind.PAIR, Kind.PLACE, Kind.COLOUR -> 38f; else -> 48f })
        if (night == null) burn *= (1f + served * 0.02f).coerceAtMost(1.8f)
        return v
    }

    /** Time goes by while the player thinks. Nobody ever leaves: they only tip less. */
    fun wait(dt: Float) { if (!over && !visit.shown) light = (light - burn * dt).coerceAtLeast(0f) }

    fun serve(tray: Map<Ware, Int>): Reply {
        val v = visit as Serve; val want = v.wants.associate { Ware(it.good, it.paint) to it.count }
        if (tray == want) return right()
        val given = tray.keys; val missing = ArrayList<String>()
        for (i in v.wants) {
            val w = Ware(i.good, i.paint)
            when { tray[w] == i.count -> Unit; w in given -> missing += "c.${i.count}"; given.any { it.good == i.good } -> missing += "a.${i.paint}"; else -> missing += i.good }
        }
        val other = given.firstOrNull { g -> v.wants.none { it.good == g.good } }
        return wrong(missing, other?.let { "is.-.${it.good}" })
    }

    fun put(thing: Ware, spot: String): Reply {
        val v = visit as Put; if (thing == v.thing && spot == v.spot) return right()
        return wrong(listOfNotNull(if (spot != v.spot) "s.${v.spot}" else null, if (thing.good != v.thing.good) v.thing.good else if (thing != v.thing) "a.${v.thing.paint}" else null), if (thing.good != v.thing.good) "is.-.${thing.good}" else null)
    }

    fun say(tiles: List<String>): Reply {
        val v = visit as Say; val targets = v.answers.map(book::tiles)
        if (tiles in targets) return right()
        val kept = targets.maxOf { t -> t.zip(tiles).takeWhile { (a, b) -> a == b }.size }
        val meant = book.meaning(tiles)
        val missing = if (meant != null && v.item != null) { val i = Stock.item(meant); v.item.words.filter { it !in i.words } } else if (v.item != null && v.kind == Kind.ORDER) emptyList() else v.words.take(1)
        return wrong(missing, meant, if (slips >= 1) maxOf(kept, v.given.size) else v.given.size)
    }

    /** What the tiles say, one step at a time; null stands for something that makes no sense. */
    fun steps(tiles: List<String>): List<Step?> {
        val v = visit as Guide
        if (v.whole) return tiles.map { t -> v.steps().firstOrNull { book.text(it.file) == t } }
        val out = ArrayList<Step?>(); var i = 0
        while (i < tiles.size) { val s = Step.entries.firstOrNull { it.file in book && book.tiles(it.file) == tiles.subList(i, minOf(i + 2, tiles.size)) }; out += s; if (s == null) break; i += 2 }
        return out
    }
    private fun Guide.steps() = Step.entries

    /** Follows the directions, and says where the customer stands after each. The last is null if a step can't be done. */
    fun walk(tiles: List<String>): List<Walker?> {
        val v = visit as Guide; val out = ArrayList<Walker?>(); var at = v.streets.start
        for (s in steps(tiles)) { val n = s?.let { v.streets.go(at, it) }; out += n; at = n ?: break }
        return out
    }
    fun arrive(tiles: List<String>): Reply {
        val v = visit as Guide; val path = walk(tiles); val end = path.lastOrNull() ?: return wrong(emptyList(), null)
        val at = v.streets.placeAt(end)
        return if (at == v.streets.goal) right() else wrong(steps(tiles).filterNotNull().map { it.file }.filter { it !in v.steps.map(Step::file) }.take(1), at?.let { "here.$it" })
    }

    /** The player asked for help. The first few are free. */
    fun hint() { if (hinted) return; hinted = true; if (hints > 0) hints-- else paidHint = true }

    private fun right(): Reply {
        val v = visit; val clean = slips == 0; val quick = when { light > 0.55f -> 2; light > 0.15f -> 1; else -> 0 }
        for (w in v.words) memory.meet(w)
        if (clean) { first++; streak++; best = maxOf(best, streak); if (!hinted || v.shown) v.words.forEach(memory::right) } else streak = 0
        var tip = 2 + bowl + (if (clean) quick else 0) + (if (v.byEar && clean) 2 else 0) - (if (paidHint) 1 else 0) - (slips - 1).coerceIn(0, 1)
        if (clean && streak % 5 == 0) tip += 3
        tip = tip.coerceAtLeast(1); coins += tip; served++
        return Reply.Good(tip, clean)
    }

    private fun wrong(missing: List<String>, meant: String?, kept: Int = 0): Reply {
        slips++; streak = 0; for (w in missing) if (slips == 1) memory.wrong(w)
        if (night == null) { hearts--; if (hearts <= 0) over = true }
        return Reply.Wrong(meant, kept)
    }

    /** The next customer, or the end of the night. */
    fun next(): Boolean { if (night != null && served >= customers) over = true; if (over) return false; visit = take(); return true }

    /** One for finishing, one for three in four right the first time, and one for all but one. */
    val stars: Int get() = if (night == null || !over) 0 else 1 + (if (first * 4 >= customers * 3) 1 else 0) + (if (first >= customers - 1) 1 else 0)

    companion object { val SOCIAL = setOf(Kind.HOW, Kind.NAME, Kind.BYE, Kind.THANKS); private val HINTS = intArrayOf(1, 2, 3, 5) }
}
