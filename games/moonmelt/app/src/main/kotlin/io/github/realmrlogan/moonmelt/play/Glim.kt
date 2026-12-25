package io.github.realmrlogan.moonmelt.play

/** The glass animals, from smallest to biggest: two that match melt into the next. Saved by place in the list, so only add at the end. */
enum class Glim(val title: String, val many: String, val r: Float) {
    SPARK("Spark", "Sparks", 0.42f), FIREFLY("Firefly", "Fireflies", 0.56f), LADYBIRD("Ladybird", "Ladybirds", 0.74f), SNAIL("Snail", "Snails", 0.92f),
    BAT("Bat", "Bats", 1.12f), FROG("Frog", "Frogs", 1.34f), FISH("Fish", "Fish", 1.60f), BUNNY("Bunny", "Bunnies", 1.88f),
    OWL("Owl", "Owls", 2.18f), CAT("Cat", "Cats", 2.50f), MOON("Moon", "Moons", 2.85f);

    /** Points for making one. */
    val points = (ordinal * (ordinal + 1)) / 2

    companion object { val ALL = entries.toTypedArray() }
}

/** What a piece in the jar is. */
enum class Stuff {
    /** A glass animal. */
    GLASS,
    /** Dull and in the way, until hot glass touches it. */
    SOOT,
    /** Melts with the first animal it touches, whatever that is. */
    PRISM,
}

const val SOOT_R = 0.72f
const val PRISM_R = 0.62f
