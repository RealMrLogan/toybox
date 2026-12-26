package io.github.realmrlogan.parlantern.play

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WordsTest {
    private val de = Shelves.books[Lang.DE]!!; private val fr = Shelves.books[Lang.FR]!!; private val da = Shelves.books[Lang.DA]!!; private val es = Shelves.books[Lang.ES]!!; private val en = Shelves.books[Lang.EN]!!

    @Test fun `every language can say the same things`() { for (b in Shelves.books.values) assertEquals(en.names, b.names) }

    /** The endings that are easiest to get wrong. */
    @Test fun `words agree with each other`() {
        assertEquals("Ich möchte einen roten Apfel, bitte.", de.text("want.1.red.apple")); assertEquals("Ich möchte ein rotes Kleid, bitte.", de.text("want.1.red.dress")); assertEquals("Ich möchte eine rote Lampe, bitte.", de.text("want.1.red.lamp")); assertEquals("Ich möchte drei rote Hüte, bitte.", de.text("want.3.red.hat"))
        assertEquals("Ich möchte einen kleinen Bären, bitte.", de.text("want.1.small.bear")); assertEquals("Das ist ein schwarzer Bär.", de.text("is.black.bear")); assertEquals("Die Katze ist unter dem Tisch.", de.text("at.cat.under_table")); assertEquals("Der schwarze Hund kommt unter den Tisch.", de.text("put.black.dog.under_table"))
        assertEquals("Je voudrais une grande vache, s'il te plaît.", fr.text("want.1.big.cow")); assertEquals("Je voudrais deux robes blanches, s'il te plaît.", fr.text("want.2.white.dress")); assertEquals("L'horloge est verte.", fr.text("colour.green.clock")); assertEquals("Non, je n'ai pas d'oranges.", fr.text("no.have.orange"))
        assertEquals("Jeg vil gerne have et stort bord, tak.", da.text("want.1.big.table")); assertEquals("Jeg vil gerne have to små katte, tak.", da.text("want.2.small.cat")); assertEquals("Det grønne ur skal på stolen.", da.text("put.green.clock.on_chair")); assertEquals("Uret er sort.", da.text("colour.black.clock"))
        assertEquals("Quisiera dos camisas azules, por favor.", es.text("want.2.blue.shirt")); assertEquals("¿Te gustan las vacas?", es.text("q.like.cow")); assertEquals("I would like an umbrella, please.", en.text("want.1.-.umbrella")); assertEquals("I would like a white egg, please.", en.text("want.1.white.egg")); assertEquals("I would like two mice, please.", en.text("want.2.-.mouse"))
    }

    @Test fun `tiles that mean something else are understood`() {
        assertEquals("want.2.green.pear", de.meaning(de.tiles("want.2.green.pear"))); assertNull(de.meaning(listOf("Ich möchte", "eine", "roten", "Apfel,", "bitte.")))
    }

    @Test fun `every word that is taught can be shown and said`() {
        val names = Night.taughtBy(47); assertEquals(names.size, names.toSet().size)
        for (w in names) assertTrue(w, w in Shelves.stock.goods || w in en || w.startsWith("p.") || w.startsWith("s.")); assertEquals(Shelves.stock.goods.keys, names.filter { it in Shelves.stock.goods }.toSet())
    }

    @Test fun `memory grows slowly and survives being saved`() {
        val m = Memory(); m.meet("apple"); m.right("apple"); m.right("apple"); m.right("apple"); assertEquals(2, m.strength("apple")); assertTrue(!m.due("apple"))
        m.night += 2; assertTrue(m.due("apple")); m.right("apple"); val again = Memory(m.save(), m.night); assertEquals(3, again.strength("apple")); again.wrong("apple"); assertEquals(2, again.strength("apple")); assertTrue(again.due("apple"))
        assertEquals(0, Memory("nonsense;a:b:c:d;x", 0).size)
    }
}
