package io.github.realmrlogan.waddlemore.play

/**
 * How good the player is at the sums. Every good choice climbs a little and every other one slips back a bit more,
 * so that about four in five stay right. It never leaves the stage that was picked.
 */
class Learner(val stage: Stage, points: Int) {
    var points = points.coerceIn(0, FULL); private set
    val rung get() = stage.floor + (points / PER_RUNG).coerceAtMost(RUNGS - 1)
    /** Time to move up a stage. */
    val ready get() = points >= FULL && stage != Stage.entries.last()
    val asked = IntArray(Skill.entries.size); val right = IntArray(Skill.entries.size)
    private var row = 0

    fun note(skill: Skill, good: Boolean) {
        asked[skill.ordinal]++
        if (good) { right[skill.ordinal]++; row++; points += if (row >= 4) 2 else 1 } else { row = 0; points -= 2 }
        points = points.coerceIn(0, FULL)
    }

    /** Seconds to look at a gate before the flock gets there. */
    fun think(steps: Int = 1): Float = (when (stage) { Stage.COUNT -> 4.6f; Stage.ADD -> 5.4f; Stage.TENS -> 6f; Stage.TIMES -> 6.4f; Stage.MASTER -> 6.8f }) + if (steps == 2) 3.2f else 0f

    companion object { const val PER_RUNG = 8; const val FULL = PER_RUNG * RUNGS }
}
