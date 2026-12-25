package io.github.realmrlogan.jawbreaker.garage

import io.github.realmrlogan.jawbreaker.run.Gadget
import io.github.realmrlogan.jawbreaker.run.Goal
import io.github.realmrlogan.jawbreaker.run.Run
import io.github.realmrlogan.jawbreaker.run.Theme
import io.github.realmrlogan.jawbreaker.run.Trail
import io.github.realmrlogan.jawbreaker.run.Worlds
import kotlin.random.Random

/** What is different about a challenge's road. */
enum class Twist(val about: String) {
    DARK("Lights out"), WIND("Gusts of wind"), METEORS("Falling rocks"), SHREDDER("A shredder behind you"), CROWD("Twice the hunters"), LOOPS("Loops all the way")
}

/**
 * A road that is there for one day or one week, the same for everybody. The machine and its parts are on loan, so it is as hard for
 * a new player as for one who owns everything. [number] counts the days or weeks.
 */
class Challenge(val weekly: Boolean, val number: Long) {
    private val random = Random(number * 31 + if (weekly) 1_000_003 else 7)
    val ride = Ride.entries[random.nextInt(Ride.entries.size)]
    val gadget = Gadget.entries[random.nextInt(Gadget.entries.size)]
    val theme = Theme.entries[random.nextInt(Theme.entries.size)]
    val goal = GOALS[random.nextInt(GOALS.size)]
    val twists: List<Twist> = Twist.entries.filter { it != Twist.SHREDDER || !goal.roams && goal != Goal.CLIMB }.filter { it != Twist.WIND || theme != Theme.MOON }.shuffled(random).take(if (weekly) 2 else 1)
    val title get() = if (weekly) "This week's run" else "Today's run"
    val reward get() = if (weekly) 900 else 300
    private val trackSeed = random.nextInt()

    /** In a line or two: what is asked, where, and with what. */
    val about get() = "${goal.title} in the ${Worlds.all[theme.ordinal].title}. ${twists.joinToString(" and ") { it.about.replaceFirstChar(Char::lowercase) }.replaceFirstChar(Char::uppercase)}. You drive the ${ride.title}."

    fun track() = Trail.lay(theme.ordinal, goal, Random(trackSeed), (if (weekly) 5.2f else 4.6f) * Trail.even(goal), title, if (weekly) 12 else 9, Trail.crew(theme.ordinal), crowd = Twist.CROWD in twists, loops = Twist.LOOPS in twists) {
        if (Twist.DARK in twists) dark = true
        if (Twist.WIND in twists) wind = true
        if (Twist.METEORS in twists) meteors = true
        if (Twist.SHREDDER in twists) shredder = 0.72f
    }
    val levels = Part.entries.associateWith { if (it.levels > 5) 6 else 3 }
    fun newRun() = Run(track(), Garage.spec(ride.kind, levels::getValue), ride.kind, 1f, gadget, 3)

    companion object {
        private val GOALS = listOf(Goal.FINISH, Goal.RACE, Goal.HUNT, Goal.STUNT, Goal.CHASE, Goal.SURVIVE, Goal.COLLECT, Goal.CLIMB, Goal.DUEL, Goal.FINISH)
        fun ofDay(day: Long) = Challenge(false, day)
        /** Weeks begin on a Monday; day 0 was a Thursday. */
        fun ofWeek(day: Long) = Challenge(true, Math.floorDiv(day + 3, 7L))
        fun daysLeft(day: Long) = 7 - Math.floorMod(day + 3, 7L).toInt()
    }
}

/** Which challenges there are [today] (a count of days), and which were won. */
class Challenges(private val store: GarageStore, private val garage: Garage, private val today: () -> Long) {
    // They take a moment to work out, and the menu asks on every frame.
    private var known: Triple<Long, Challenge, Challenge>? = null
    private fun now(): Triple<Long, Challenge, Challenge> { val day = today(); return known?.takeIf { it.first == day } ?: Triple(day, Challenge.ofDay(day), Challenge.ofWeek(day)).also { known = it } }
    val day get() = now().second
    val week get() = now().third
    val daysLeft get() = Challenge.daysLeft(now().first)

    fun isWon(c: Challenge) = store.lastWon(c.weekly) == c.number
    /** How many were ever won. There is no streak to lose. */
    fun won(weekly: Boolean) = store.wins(weekly)

    /** Records that [c] was won. Returns what it pays, which is nothing the second time. */
    fun win(c: Challenge): Int {
        if (isWon(c)) return 0
        store.setWon(c.weekly, c.number, store.wins(c.weekly) + 1)
        garage.earn(c.reward)
        return c.reward
    }
}
