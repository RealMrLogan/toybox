package io.github.realmrlogan.flapjack.run

import android.content.Context

/** The highest score on this device, in SharedPreferences. */
class HighScore(context: Context) {
    private val prefs = context.getSharedPreferences("scores", Context.MODE_PRIVATE)
    var best = prefs.getInt(KEY, 0); private set

    /** Takes a finished run's score. True if it's a new best. */
    fun record(score: Int): Boolean {
        if (score <= best) return false
        best = score
        prefs.edit().putInt(KEY, score).apply()
        return true
    }

    private companion object { const val KEY = "best" }
}
