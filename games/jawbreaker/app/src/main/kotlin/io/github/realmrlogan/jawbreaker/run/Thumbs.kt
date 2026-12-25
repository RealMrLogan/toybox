package io.github.realmrlogan.jawbreaker.run

enum class Button(val title: String) {
    BRAKE("Brake"), GAS("Gas"), BOOST("Boost"), GADGET(""), PAUSE(""),
    GARAGE("Garage"), SOUND("Sound"), RESUME("Go"), AGAIN("Again"), NEXT("Next");

    /** Works for as long as it is held. */
    val isPedal get() = this == BRAKE || this == GAS || this == BOOST
}

/**
 * Remembers which pedal each finger is on. A finger keeps its pedal when it slips off the edge, until it lifts or
 * slides onto another pedal: thumbs wander, and nobody looks at them while driving.
 */
class Thumbs {
    private val on = arrayOfNulls<Button>(MAX_FINGERS)

    fun down(finger: Int, button: Button?) { if (finger in on.indices) on[finger] = button?.takeIf { it.isPedal } }
    fun move(finger: Int, button: Button?) { if (finger in on.indices && on[finger] != null && button?.isPedal == true) on[finger] = button }
    fun up(finger: Int) { if (finger in on.indices) on[finger] = null }
    fun clear() = on.fill(null)

    fun holds(button: Button): Boolean { for (b in on) if (b == button) return true; return false }

    private companion object { const val MAX_FINGERS = 10 }
}
