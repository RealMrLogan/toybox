package io.github.realmrlogan.toybox.device

import android.content.Context
import io.github.realmrlogan.toybox.store.Memory

/** Small bits of store memory: which games the user has seen, launches, and what was already notified. */
class StorePrefs(context: Context) : Memory {
    private val prefs = context.getSharedPreferences("store", Context.MODE_PRIVATE)

    override var seen: Set<String>
        get() = prefs.getStringSet("seen", emptySet())!!.toSet()
        set(value) = prefs.edit().putStringSet("seen", value).apply()

    /** Packages already announced in a "new game" notification. */
    override var announced: Set<String>
        get() = prefs.getStringSet("announced", emptySet())!!.toSet()
        set(value) = prefs.edit().putStringSet("announced", value).apply()

    fun lastLaunch(pkg: String) = prefs.getLong("launch:$pkg", 0)
    fun recordLaunch(pkg: String, at: Long) = prefs.edit().putLong("launch:$pkg", at).apply()

    /** When the user last said "Keep it" for [pkg]. */
    override fun keptAt(pkg: String) = prefs.getLong("kept:$pkg", 0)
    override fun recordKept(pkg: String, at: Long) = prefs.edit().putLong("kept:$pkg", at).apply()

    override fun lastTidyNudge(pkg: String) = prefs.getLong("tidy:$pkg", 0)
    override fun recordTidyNudge(pkg: String, at: Long) = prefs.edit().putLong("tidy:$pkg", at).apply()
}
