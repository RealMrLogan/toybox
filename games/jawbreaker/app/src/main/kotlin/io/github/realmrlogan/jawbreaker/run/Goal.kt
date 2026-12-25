package io.github.realmrlogan.jawbreaker.run

/**
 * What a track asks for. [title] names it on the map, [ask] is the line before the start and [star] says how to earn the
 * second star. A % stands for the number to reach.
 */
enum class Goal(val title: String, val ask: String, val star: String, /** What the number on the screen counts. */ val counts: String) {
    FINISH("Drive", "Get to the end", "Eat % hunters", "Eaten"),
    RACE("Race", "Get there before the clock runs out", "Keep a fifth of the time", "Eaten"),
    HUNT("Hunt", "Eat % hunters before the clock runs out", "Keep a quarter of the time", "Eaten"),
    STUNT("Stunts", "Flips and loops count. Get to the end", "Do % tricks", "Tricks"),
    CHASE("Chase", "Catch the gold hauler before it gets away", "Catch it in half the time", "Eaten"),
    SURVIVE("Last stand", "Stay in one piece until the clock stops", "Eat % hunters", "Eaten"),
    COLLECT("Bolt rush", "Pick up % bolts on the way", "Pick up a third more", "Bolts"),
    CLIMB("Rising slag", "Climb! The slag is right behind you", "Eat % hunters", "Eaten"),
    DUEL("Duel", "Eat the giant", "Beat it before the clock stops", "Eaten");

    /** The road goes on until something else ends the run. */
    val roams get() = this == HUNT || this == SURVIVE || this == DUEL || this == CHASE
    /** One machine to catch, and nothing else counts. */
    val hasPrize get() = this == CHASE || this == DUEL
}

/** A [goal], the number it takes, and the seconds there are for it; 0 for no clock. */
class Aim(val goal: Goal = Goal.FINISH, val need: Int = 0, val clock: Float = 0f)
