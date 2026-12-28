package io.github.realmrlogan.fibbercake.play

import kotlin.random.Random

/** How a fibber gives itself away. */
enum class Tell(val hint: String) { WOBBLE("Real things don't wobble."), CRUMBS("Look for crumbs."), DRIP("Is that icing?"), PALE("One is a little pale."), BACKWARDS("One faces the other way.") }

/** Spot the Fibber: a table full of the same thing, and one of them is cake. Three rounds, with more things each time. */
class Hunt(val level: Level, seed: Int = Random.nextInt()) {
    private val luck = Random(seed)
    private val order = listOf(Tell.entries[(level.world.ordinal + level.inWorld) % 5], Tell.entries[(level.world.ordinal + level.inWorld + 2) % 5], Tell.entries[(level.world.ordinal + level.inWorld + 4) % 5])
    var round = 0; private set
    val things get() = COUNT[round]
    val tell get() = order[round]
    var fibber = luck.nextInt(COUNT[0]); private set
    /** Which ones have turned out to be real, as bits. */
    var tapped = 0; private set
    var wrong = 0; private set
    /** The fibber of this round has been found, and is cut. */
    var found = false; private set
    var won = false; private set
    var paid = false

    /** True for the cake. Null if it doesn't count. */
    fun tap(i: Int): Boolean? {
        if (found || won || i !in 0 until things || tapped shr i and 1 == 1) return null
        if (i == fibber) { found = true; if (round == ROUNDS - 1) won = true; return true }
        tapped = tapped or (1 shl i); wrong++; return false
    }
    fun nextRound() { if (!found || won) return; round++; found = false; tapped = 0; fibber = luck.nextInt(things) }

    /** 1 for finding them all, 2 with at most one wrong stroke, 4 without any. */
    val stars get() = if (!won) 0 else 1 + (if (wrong <= 1) 2 else 0) + if (wrong == 0) 4 else 0

    companion object { const val ROUNDS = 3; private val COUNT = intArrayOf(3, 6, 8) }
}

/** The Late Rush: cake after cake, against the guests' patience, until three of them have gone home hungry. */
class Rush(private val outlines: Outlines, seed: Int = Random.nextInt()) {
    private val luck = Random(seed)
    var served = 0; private set
    var hearts = 3; private set
    val over get() = hearts == 0
    /** What is left of this guest's patience, from 1 to 0. */
    var patience = 1f; private set
    private var last: Cake? = null

    fun next(): Level {
        val cake = Cake.entries.filter { it != last }.random(luck); last = cake
        val cuts = when { served < 3 -> 1; served < 8 -> 1 + luck.nextInt(2); served < 18 -> 2; else -> 2 + luck.nextInt(2) }
        patience = 1f
        return Maker.make(served, cake, outlines[cake], Wish(cuts, turn = if (served < 4) 0f else (served * 12f).coerceAtMost(180f)), luck, tries = 60)
    }
    /** Seconds a guest waits. */
    val wait get() = (34f - served * .7f).coerceAtLeast(15f)
    /** False once the guest has had enough. */
    fun step(dt: Float): Boolean { if (over) return true; patience -= dt / wait; if (patience > 0) return true; lost(); return false }
    fun fed() { served++ }
    fun lost() { patience = 0f; hearts-- }
}
