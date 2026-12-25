package io.github.realmrlogan.scamper.play

import kotlin.random.Random

/**
 * Plays a [Run] by following the coins. It lets tests play every trail.
 * [slips] is the share of moves it gets wrong with [CALM_S] between them; hurried ones go wrong more often.
 */
class Autopilot(private val slips: Float = 0f, private val random: Random = Random(1)) {
    private var next = 0
    private var acted = -1
    private var slipping = false

    fun steer(run: Run) {
        val rows = run.course.rows
        while (next < rows.size && rows[next].at < run.distance - 0.6f) { next++; slipping = slips > 0f && random.nextFloat() < slips * hurry(run) }
        val row = rows.getOrNull(next) ?: return
        if (slipping) return
        val before = rows.getOrNull(next - 1)
        if (run.lane != row.guide && (before == null || run.distance > before.at + 1f)) run.turn(if (row.guide > run.lane) 1 else -1)
        if (acted == next || run.lane != row.guide) return
        val seconds = (row.at - run.distance) / run.speed
        when (row.cells[row.guide]) {
            'l', 'L', 'g' -> if (seconds < run.runner.jumpS / 2 && !run.airborne) { run.jump(); acted = next }
            'h', 'H' -> if (seconds < SLIDE_S / 2) { run.duck(); acted = next }
        }
    }

    private fun hurry(run: Run): Float {
        val rows = run.course.rows
        if (next >= rows.size) return 1f
        val seconds = (rows[next].at - rows[next - 1].at) / run.route.speed(run.distance)
        return (CALM_S / seconds) * (CALM_S / seconds)
    }

    private companion object { const val CALM_S = 1.5f }
}
