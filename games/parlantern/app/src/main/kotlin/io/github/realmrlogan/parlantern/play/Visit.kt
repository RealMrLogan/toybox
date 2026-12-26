package io.github.realmrlogan.parlantern.play

import kotlin.random.Random

/** Something on the shelf: a good, and the colour or size it is in. */
data class Ware(val good: String, val paint: String?)

/** What one customer wants. [ask] names the sentence they say; [words] are the words it practises. */
sealed class Visit(val kind: Kind, val ask: String, val words: List<String>) {
    /** Which of the regulars it is. The same words always bring the same one. */
    var who = 0
    /** There's a picture of it in the bubble, because a word in it is new. */
    var shown = false
    /** Only said, not written, until the bubble is tapped. */
    var byEar = false
}

/** Hand over what they ask for. */
class Serve(kind: Kind, ask: Ask, val shelf: List<Ware>) : Visit(kind, ask.name, ask.items.flatMap { it.words }) { val wants = ask.items }

/** Put one of [things] where they say. */
class Put(val thing: Ware, val spot: String, val things: List<Ware>) : Visit(Kind.PLACE, "put.${thing.paint ?: "-"}.${thing.good}.$spot", listOfNotNull(thing.good, thing.paint?.let { "a.$it" }, "s.$spot"))

/** Say it with tiles. Any of [answers] is right. What it is about is drawn: [item], [coins], [spot], [stock] or [sky]. With none of these, the wish is written in the player's own language. */
class Say(
    kind: Kind, ask: String, words: List<String>, val answers: List<String>, val bank: List<String>, val given: List<String> = emptyList(),
    val item: Item? = null, val coins: Int = 0, val spot: String? = null, val stock: List<Ware>? = null, val sky: String? = null,
) : Visit(kind, ask, words)

/** Tell them the way, with tiles that can be used again and again. */
class Guide(val streets: Streets, val steps: List<Step>, val bank: List<String>, val whole: Boolean) : Visit(Kind.GUIDE, "q.way.${streets.goal}", listOf("p.${streets.goal}") + steps.map { it.file }.distinct())

/** Thinks up what the customers want, so that new words come up often and old ones come back when they are due. */
class Maker(private val stock: Stock, private val book: Book, private val memory: Memory, private val dice: Random, private val night: Night, private val hard: Boolean = false) {
    private val taught = Night.taughtBy(night.index)
    private val known = taught.toHashSet()
    private val goods = taught.filter { it in stock.goods }
    private val town = goods.filter { g -> Night.ALL.any { it.town == night.town && g in it.teaches } }.ifEmpty { goods }
    private val used = HashMap<String, Int>()
    private val said = HashSet<String>()
    private val places = taught.filter { it.startsWith("p.") }.map { it.drop(2) }
    private val steps = Step.entries.filter { it.file in known }
    private val spots = taught.filter { it.startsWith("s.") }.map { it.drop(2) }
    private val skies = taught.filter { it.startsWith("sky.") }

    /** How much a word wants to be asked for now. */
    private fun wish(word: String): Float {
        val base = when { word in night.teaches -> 6f; !memory.known(word) -> 4f; memory.due(word) -> 6f; word in town -> 1.5f; else -> 0.7f }
        return base / (1 + 1.6f * (used[word] ?: 0))
    }
    private fun wish(words: List<String>, fresh: String? = null): Float { var s = 0f; for (w in words) s += wish(w); return (s / words.size + words.maxOf(::wish)) * if (fresh != null && fresh in said) 0.15f else 1f }
    private fun <T> pick(from: List<T>, weight: (T) -> Float): T {
        var all = 0f; val w = FloatArray(from.size) { i -> weight(from[i]).coerceAtLeast(0.01f).also { all += it } }; var at = dice.nextFloat() * all
        for (i in from.indices) { at -= w[i]; if (at <= 0) return from[i] }
        return from.last()
    }

    /** What is new tonight comes first. */
    private fun pickWord(from: List<String>, weight: (String) -> Float): String { val fresh = night.teaches.filter { it in from && it !in used }; return if (fresh.isNotEmpty()) fresh[dice.nextInt(fresh.size)] else pick(from, weight) }

    /** First the word to practise, then a sentence that has it in it. */
    private fun pickAsk(from: List<Ask>): Ask {
        val words = HashMap<String, ArrayList<Ask>>(); for (a in from) for (i in a.items) for (w in i.words) words.getOrPut(w) { ArrayList() } += a
        return pick(words.getValue(pickWord(words.keys.sorted()) { val x = wish(it); x * x })) { a -> wish(a.items.flatMap(Item::words), a.name) }
    }

    fun next(kind: Kind): Visit {
        val v = when (kind) {
            Kind.SERVE -> serve(); Kind.PAIR -> pair(); Kind.ORDER -> order(); Kind.GUIDE -> guide(); Kind.PLACE -> place()
            Kind.HOW, Kind.NAME, Kind.BYE, Kind.THANKS -> social(kind)
            Kind.WHAT -> what(); Kind.PRICE -> price(); Kind.HAVE -> have(); Kind.LIKE -> like(); Kind.COLOUR -> colour(); Kind.WHERE -> where(); Kind.SKY -> sky()
        }
        v.shown = v.words.any { memory.seen(it) == 0 }
        v.byEar = !v.shown && (hard || night.index >= 6 && v.words.all { memory.strength(it) >= 3 } && dice.nextBoolean())
        v.who = Math.floorMod(v.words[0].hashCode() * 31 + 7, REGULARS)
        said += v.ask; if (v is Say) said += v.answers[0]
        for (w in v.words) used.merge(w, 1, Int::plus)
        return v
    }

    private fun can(a: Ask) = a.items.all { it.good in known && ("c.${it.count}" in known || it.count == 1) && (it.paint == null || "a.${it.paint}" in known) }
    private val asks by lazy { stock.asked.filter(::can) }
    private val wants by lazy { asks.filter { it.name.startsWith("want") } }
    private val pairs by lazy { stock.pairs.filter(::can) }

    private fun shelf(wants: List<Item>): List<Ware> {
        val out = LinkedHashSet<Ware>(); for (w in wants) out += Ware(w.good, w.paint)
        val size = (5 + night.index / 6).coerceAtMost(10)
        val paint = wants.firstNotNullOfOrNull { it.paint }
        if (paint != null) { // the same in other colours, and other things in the same colour
            val same = stock.goods[wants[0].good]!!.paints.filter { "a.$it" in known && it != paint && (it in SIZES) == (paint in SIZES) }.shuffled(dice); for (p in same.take(2)) out += Ware(wants[0].good, p)
            for (g in town.shuffled(dice)) if (out.size < size - 1 && paint in stock.goods[g]!!.paints) out += Ware(g, paint)
        }
        val more = (town.shuffled(dice) + goods.shuffled(dice)).distinct()
        for (g in more) if (out.size < size && out.none { it.good == g }) out += Ware(g, null)
        return out.shuffled(dice)
    }

    private fun serve(): Visit { val a = pickAsk(asks); return Serve(Kind.SERVE, a, shelf(a.items)) }
    private fun pair(): Visit { if (pairs.isEmpty()) return serve(); val a = pickAsk(pairs); return Serve(Kind.PAIR, a, shelf(a.items)) }

    /** The tiles of [answers], and up to [extra] more from sentences that mean something else. */
    private fun bank(answers: List<String>, others: List<String>, extra: Int, given: List<String> = emptyList()): List<String> {
        val need = ArrayList<String>()
        for (a in answers) { val t = book.tiles(a); for (x in t.distinct()) { val n = t.count { it == x } - need.count { it == x } - given.count { it == x }; repeat(n) { need += x } } }
        val more = LinkedHashSet<String>(); for (o in others) if (more.size < extra) for (x in book.tiles(o)) if (x !in need && x !in given && more.size < extra) more += x
        return (need + more).shuffled(dice)
    }
    private val extra get() = (2 + night.index / 8).coerceAtMost(5) + if (hard) 1 else 0

    private fun order(): Visit {
        val pool = wants.filter { a -> a.items[0].words.all { memory.seen(it) > 0 } }.ifEmpty { wants }
        val a = pickAsk(pool); val i = a.items[0]
        val others = ArrayList<String>(); val counts = (1..10).filter { it != i.count && (it == 1 || "c.$it" in known) }.shuffled(dice)
        val paints = stock.goods[i.good]!!.paints.filter { it != i.paint && "a.$it" in known }.shuffled(dice)
        fun add(x: Item) { val n = "want.${x.name}"; if (n in book) others += n }
        for (k in 0..2) {
            town.filter { it != i.good }.shuffled(dice).firstOrNull()?.let { add(i.copy(good = it, paint = i.paint?.takeIf { p -> p in stock.goods[it]!!.paints })) }
            counts.getOrNull(k)?.let { add(i.copy(count = it)) }
            if (i.paint != null) paints.getOrNull(k)?.let { add(i.copy(paint = it)) }
        }
        val tiles = book.tiles(a.name); val given = if (night.index < 8 && !hard) listOf(tiles[0]) else emptyList()
        return Say(Kind.ORDER, "q.want", i.words, listOf(a.name), bank(listOf(a.name), others, extra, given), given, item = i)
    }

    private fun guide(): Visit {
        val goal = pickWord(places.map { "p.$it" }, ::wish).drop(2); val fresh = steps.filter { it.file in night.teaches }
        val most = (2 + (night.index - 16) / 5).coerceIn(2, 4); var map: Streets? = null; var way = emptyList<Step>()
        // New steps should be on the way.
        for (k in 0 until 12) { map = Streets.make(dice, goal, places.filter { it != goal }.shuffled(dice), steps, (1 + dice.nextInt(most)).coerceAtLeast(if (night.number > 2) 2 else 1)); way = map.way(map.start, steps)!!; if (fresh.isEmpty() || way.any { it in fresh && it !in listOf(Step.LEFT, Step.RIGHT, Step.STRAIGHT) } || fresh.none { it == Step.BRIDGE || it == Step.FOUNTAIN }) break }
        val whole = night.index < 20 && !hard
        val tiles = if (whole) steps.map { book.text(it.file) } else steps.flatMap { book.tiles(it.file) }.distinct().sortedBy { it.last() in ".!" }
        return Guide(map!!, way, tiles, whole)
    }

    private fun place(): Visit {
        val stands = goods.filter { stock.goods[it]!!.stands }; val good = pick(stands, ::wish); val spot = pickWord(spots.map { "s.$it" }, ::wish).drop(2)
        val paints = listOf(null) + stock.goods[good]!!.paints.filter { it !in SIZES && "a.$it" in known }
        val voiced = paints.filter { it == null || Book.spoken(book.text("put.$it.$good.$spot")) in voices }
        val paint = voiced[dice.nextInt(voiced.size)]
        val out = linkedSetOf(Ware(good, paint))
        if (paint != null) paints.filter { it != null && it != paint }.shuffled(dice).take(1).forEach { out += Ware(good, it) }
        for (g in stands.shuffled(dice)) if (out.size < 4 && out.none { it.good == g }) out += Ware(g, null)
        return Put(Ware(good, paint), spot, out.shuffled(dice))
    }
    /** What can be said aloud, to choose sentences that have a voice. Empty means only the plain ones. */
    var voices: Set<String> = emptySet()

    private fun social(kind: Kind): Visit {
        val a = when (kind) { Kind.HOW -> "how"; Kind.NAME -> "name"; Kind.BYE -> "bye"; else -> "thanks" }
        return Say(kind, "q.$a", listOf("t.$a"), listOf("a.$a"), bank(listOf("a.$a"), listOf("how", "name", "bye", "thanks").filter { it != a }.shuffled(dice).map { "a.$it" }, extra))
    }
    private fun pickGood(from: List<String> = goods) = pick(from) { wish(it) + if (it in town) 1f else 0f }
    private fun some(n: Int, but: String, from: List<String> = goods) = from.filter { it != but }.shuffled(dice).take(n)

    private fun what(): Visit {
        val g = pickGood(); val paints = stock.goods[g]!!.paints.filter { "a.$it" in known && it !in SIZES }
        val p = if (paints.isNotEmpty() && dice.nextInt(3) == 0) paints[dice.nextInt(paints.size)] else null; val n = "is.${p ?: "-"}.$g"
        return Say(Kind.WHAT, "q.what", listOfNotNull(g, p?.let { "a.$it" }), listOf(n), bank(listOf(n), some(3, g, town).map { "is.-.$it" } + paints.filter { it != p }.map { "is.$it.$g" }.take(if (p != null) 2 else 0), extra), item = Item(1, p, g))
    }
    private fun price(): Visit {
        val counts = (2..10).filter { "c.$it" in known }; val c = pickWord(counts.map { "c.$it" }, ::wish).drop(2).toInt(); val g = pickGood()
        return Say(Kind.PRICE, "q.price.$g", listOf("c.$c", g), listOf("costs.$c"), bank(listOf("costs.$c"), counts.filter { it != c }.shuffled(dice).map { "costs.$it" } + "is.-.$g", extra), item = Item(1, null, g), coins = c)
    }
    private fun have(): Visit {
        val g = pickGood(); val yes = dice.nextBoolean(); val n = (if (yes) "yes" else "no") + ".have.$g"; val o = some(1, g, town)
        return Say(Kind.HAVE, "q.have.$g", listOf(g, "t.have"), listOf(n), bank(listOf(n), listOf((if (yes) "no" else "yes") + ".have.$g") + o.map { "yes.have.$it" }, extra + 1), stock = (some(3, g, town).map { Ware(it, null) } + if (yes) listOf(Ware(g, null)) else some(1, g, town.drop(3)).map { Ware(it, null) }).distinct().shuffled(dice))
    }
    private fun like(): Visit {
        val g = pickGood(goods.filter { stock.goods[it]!!.liked })
        return Say(Kind.LIKE, "q.like.$g", listOf(g, "t.like"), listOf("yes.like.$g", "no.like.$g"), bank(listOf("yes.like.$g", "no.like.$g"), some(1, g, goods.filter { stock.goods[it]!!.liked }).map { "yes.like.$it" }, 1), item = Item(2, null, g))
    }
    private fun colour(): Visit {
        val able = goods.filter { "q.colour.$it" in book }; val g = pickGood(able); val paints = stock.goods[g]!!.paints.filter { it !in SIZES && "a.$it" in known }; val p = pick(paints) { wish("a.$it") }
        return Say(Kind.COLOUR, "q.colour.$g", listOf("a.$p", g), listOf("colour.$p.$g"), bank(listOf("colour.$p.$g"), paints.filter { it != p }.shuffled(dice).map { "colour.$it.$g" } + some(3, g, able).map { "colour.$p.$it" }.filter { it in book }, extra), item = Item(1, p, g))
    }
    private fun where(): Visit {
        val g = pickGood(goods.filter { stock.goods[it]!!.stands }); val s = pickWord(spots.map { "s.$it" }, ::wish).drop(2)
        return Say(Kind.WHERE, "q.where.$g", listOf("s.$s", g), listOf("at.$g.$s"), bank(listOf("at.$g.$s"), spots.filter { it != s }.shuffled(dice).map { "at.$g.$it" }, extra), item = Item(1, null, g), spot = s)
    }
    private fun sky(): Visit { val s = pickWord(skies, ::wish); return Say(Kind.SKY, "q.weather", listOf(s), listOf(s), bank(listOf(s), skies.filter { it != s }.shuffled(dice), extra), sky = s) }

    companion object { const val REGULARS = 12; val SIZES = setOf("big", "small") }
}
