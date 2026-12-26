package io.github.realmrlogan.bench

import kotlin.random.Random

/** Games roll dice with `Random` for every new run. Here they always fall the same, so a scene is the same scene every time it's measured. */
internal object Luck {
    private class Dice : Random() {
        var rolls = Random(1); var rolled = false
        override fun nextBits(bitCount: Int): Int { rolled = true; return rolls.nextBits(bitCount) }
    }

    /** Put in place once: Java may never look at a fixed field like that again. */
    @Suppress("DEPRECATION") // there's no other way into Kotlin's own Random, and this only runs in tests
    private val dice = Dice().also { dice ->
        val unsafe = sun.misc.Unsafe::class.java.getDeclaredField("theUnsafe").apply { isAccessible = true }.get(null) as sun.misc.Unsafe
        val field = Random::class.java.getDeclaredField("defaultRandom")
        unsafe.putObjectVolatile(unsafe.staticFieldBase(field), unsafe.staticFieldOffset(field), dice)
        Random.nextInt()
        check(dice.rolled) { "the dice are still loose" }
    }

    /** From here on, the same numbers again. */
    fun same() { dice.rolls = Random(1) }
}
