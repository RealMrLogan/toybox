package io.github.realmrlogan.jawbreaker.run

/** What the player's fourth button does. [refillS] is how long one charge takes to come back. */
enum class Gadget(val title: String, val hint: String, val charges: Int, val refillS: Float, /** Golden gears that open it. */ val gears: Int) {
    MINES("Mine", "Drops behind you", 3, 9f, 0),
    SPRINGS("Hop", "Jump over trouble", 3, 5f, 6),
    SHOCK("Shock", "Zaps all hunters near you", 2, 11f, 14),
    SHIELD("Shield", "Nothing hurts for a bit", 2, 13f, 24),
    SAW("Saw", "Cuts what is in front", 3, 8f, 60),
    FIX("Fix", "Mends your armour", 1, 24f, 100),
}
