package io.github.realmrlogan.toybox.device

import android.content.Context

/** Small bits of store memory: which games the user has seen, launches, and what was already notified. */
class StorePrefs(context: Context) {
    private val prefs = context.getSharedPreferences("store", Context.MODE_PRIVATE)

    var seen: Set<String>
        get() = prefs.getStringSet("seen", emptySet())!!.toSet()
        set(value) = prefs.edit().putStringSet("seen", value).apply()

    /** Packages already announced in a "new game" notification. */
    var announced: Set<String>
        get() = prefs.getStringSet("announced", emptySet())!!.toSet()
        set(value) = prefs.edit().putStringSet("announced", value).apply()

    fun lastLaunch(pkg: String) = prefs.getLong("launch:$pkg", 0)
    fun recordLaunch(pkg: String, at: Long) = prefs.edit().putLong("launch:$pkg", at).apply()

    /** When the user last said "Keep it" for [pkg]. */
    fun keptAt(pkg: String) = prefs.getLong("kept:$pkg", 0)
    fun recordKept(pkg: String, at: Long) = prefs.edit().putLong("kept:$pkg", at).apply()

    fun lastTidyNudge(pkg: String) = prefs.getLong("tidy:$pkg", 0)
    fun recordTidyNudge(pkg: String, at: Long) = prefs.edit().putLong("tidy:$pkg", at).apply()
}
