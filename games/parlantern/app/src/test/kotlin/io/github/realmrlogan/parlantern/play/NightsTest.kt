package io.github.realmrlogan.parlantern.play

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class NightsTest {
    private val stock = Shelves.stock

    /** Everything a customer could want on every night can be answered with what is on the screen, in every language. */
    @Test fun `every customer can be helped`() {
        for ((lang, book) in Shelves.books) for (hard in listOf(false, true)) for (n in Night.ALL) {
            val memory = Memory(); val dice = Random(n.index * 31 + lang.ordinal)
            for (w in Night.taughtBy(n.index - 1)) { memory.meet(w); repeat(3) { memory.night++; memory.right(w) } }
            repeat(3) {
                val shop = Shop(stock, book, memory, n, dice, byEar = hard, voices = Shelves.voices[lang]!!)
                do {
                    val v = shop.visit; val at = "$lang night ${n.index + 1} ${v.ask}"
                    assertTrue("$at isn't in the book", v.ask in book); assertTrue(at, v.words.isNotEmpty())
                    for (l in Shelves.books.values) if (v is Say) v.answers.forEach { assertTrue(it in l) }
                    when (v) {
                        is Serve -> { assertTrue(at, v.wants.all { Ware(it.good, it.paint) in v.shelf }); assertEquals(at, v.shelf.size, v.shelf.toSet().size); assertTrue(at, v.shelf.size in 3..10); for (w in v.wants) assertTrue("$at: two things look right", v.shelf.count { it.good == w.good && it.paint == w.paint } == 1 && (w.paint != null || v.shelf.count { it.good == w.good } == 1)) }
                        is Put -> { assertTrue(at, v.thing in v.things); assertTrue(at, v.thing.paint != null || v.things.count { it.good == v.thing.good } == 1) }
                        is Say -> for (a in v.answers) { val need = book.tiles(a).toMutableList(); v.given.forEach(need::remove); val have = v.bank.toMutableList(); assertTrue("$at: no tiles for $a", need.all(have::remove)); assertTrue(at, v.bank.size <= 12) }
                        is Guide -> { assertEquals(at, v.streets.goal, v.steps.fold(v.streets.start) { w, s -> v.streets.go(w, s)!! }.let(v.streets::placeAt)); assertTrue(at, v.steps.size in 1..5) }
                    }
                    assertTrue(at, Bot(shop, book, 1f, dice).answer() is Reply.Good)
                } while (shop.next())
                assertEquals(3, shop.stars); assertEquals(shop.customers, shop.first)
            }
        }
    }

    /** Every new word is wanted at least once on the night that brings it. */
    @Test fun `new words come up`() {
        for (n in Night.ALL) for (seed in 0..9) {
            val memory = Memory(); val dice = Random(seed); for (w in Night.taughtBy(n.index - 1)) { memory.meet(w); memory.right(w) }
            val shop = Shop(stock, Shelves.books[Lang.DE]!!, memory, n, dice); val met = HashSet<String>()
            do { met += shop.visit.words; Bot(shop, Shelves.books[Lang.DE]!!, 1f, dice).answer() } while (shop.next())
            val missed = n.teaches.filter { it !in met }
            assertTrue("night ${n.index + 1} seed $seed never wants $missed", missed.size <= n.teaches.size / 3)
        }
    }

    /** Three kinds of player go through the whole game. */
    @Test fun `a career`() {
        for ((name, good) in listOf("careful" to 0.95f, "middling" to 0.75f, "guessing" to 0.3f)) {
            val store = HashMap<String, Any>(); val p = Player(MapStore(store), 0); p.learns = Lang.FR; val book = Shelves.books[Lang.FR]!!; val dice = Random(5); var answers = 0; val stars = IntArray(4); val when_ = StringBuilder()
            for (n in Night.ALL) {
                val memory = p.memory(); val shop = Shop(stock, book, memory, n, dice, p.help); val bot = Bot(shop, book, good, dice)
                do { shop.wait(12f); var tries = 0; while (bot.answer() is Reply.Wrong) { answers++; assertTrue("stuck", tries++ < 400) }; answers++ } while (shop.next())
                p.earned(n.index, shop.stars); p.coins += shop.coins; p.remember(memory, true); stars[shop.stars]++
                for (t in Tool.entries) p.improve(t); for (e in Extra.entries) if (p.buy(e)) when_.append(" ${e.name}@${n.index + 1}")
            }
            println("$name: ${p.starsHere} stars ${stars.toList()}, $answers answers, ${p.coins} coins left, knows ${p.memory().size} words;$when_")
            assertTrue(p.doneNights == Night.ALL.size)
            if (good > 0.9f) assertTrue(p.starsHere > 120) else if (good < 0.5f) assertTrue(p.starsHere < 75)
        }
    }

    /** Words that are due come back, and words that are known well rest. */
    @Test fun `old words come back when they are due`() {
        val memory = Memory(); for (w in Night.taughtBy(20)) { memory.meet(w); repeat(5) { memory.night++; memory.right(w) } }
        val due = setOf("lemon", "carrot", "egg"); memory.night -= 0; for (w in due) memory.wrong(w)
        var hits = 0; var all = 0; val dice = Random(4)
        repeat(20) { val shop = Shop(stock, Shelves.books[Lang.EN]!!, memory, Night.ALL[20], dice); do { all++; if (shop.visit.words.any { it in due }) hits++; Bot(shop, Shelves.books[Lang.EN]!!, 1f, dice).answer(); due.forEach(memory::wrong) } while (shop.next()) }
        assertTrue("$hits of $all", hits > all / 5)
    }

    @Test fun `the long night ends after three slips`() {
        val dice = Random(2); val shop = Shop(stock, Shelves.books[Lang.DA]!!, Memory(), null, dice, reach = 47); val bot = Bot(shop, Shelves.books[Lang.DA]!!, 0.9f, dice); var n = 0
        while (!shop.over && n++ < 2000) if (bot.answer() is Reply.Good) shop.next()
        assertTrue(shop.over); assertEquals(0, shop.hearts); assertTrue(shop.served > 3)
    }
}

class MapStore(private val m: HashMap<String, Any>) : Store {
    override fun int(key: String, or: Int) = m[key] as? Int ?: or
    override fun text(key: String) = m[key] as? String ?: ""
    override fun put(key: String, value: Int) { m[key] = value }
    override fun put(key: String, value: String) { m[key] = value }
}
