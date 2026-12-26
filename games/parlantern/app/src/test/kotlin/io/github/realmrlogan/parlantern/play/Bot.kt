package io.github.realmrlogan.parlantern.play

import java.io.File
import kotlin.random.Random

object Shelves {
    private fun read(name: String) = File("src/main/assets/words/$name.txt").readText()
    val stock by lazy { Stock(read("goods")) }
    val books by lazy { Lang.entries.associateWith { Book(read(it.code)) } }
    val voices by lazy { Lang.entries.associateWith { l -> File("src/main/assets/voice/${l.code}.txt").takeIf { it.exists() }?.readLines()?.map { it.substringBefore('\t') }?.toSet() ?: emptySet() } }
}

/** A scripted player that knows the answer [good] of the time, and otherwise does something else that the screen allows. */
class Bot(private val shop: Shop, private val book: Book, private val good: Float, private val dice: Random) {
    fun answer(): Reply {
        val right = dice.nextFloat() < good
        return when (val v = shop.visit) {
            is Serve -> { val tray = v.wants.associate { Ware(it.good, it.paint) to it.count }; shop.serve(if (right) tray else mapOf(v.shelf[dice.nextInt(v.shelf.size)] to 1 + dice.nextInt(3))) }
            is Put -> if (right) shop.put(v.thing, v.spot) else shop.put(v.things[dice.nextInt(v.things.size)], "on_table")
            is Say -> { val t = book.tiles(v.answers[dice.nextInt(v.answers.size)]); shop.say(if (right) t else v.given + v.bank.shuffled(dice).take(t.size - v.given.size)) }
            is Guide -> { val w = v.steps.flatMap { if (v.whole) listOf(book.text(it.file)) else book.tiles(it.file) }; shop.arrive(if (right) w else List(2) { v.bank[dice.nextInt(v.bank.size)] }) }
        }
    }
}
