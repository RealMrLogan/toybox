package io.github.realmrlogan.jitterbox.screens

import android.content.Context
import io.github.realmrlogan.jitterbox.play.ProgressStore

class PrefsStore(c: Context) : ProgressStore {
    private val prefs = c.getSharedPreferences("progress", Context.MODE_PRIVATE)
    override fun get(name: String) = prefs.getInt(name, 0)
    override fun set(name: String, value: Int) = prefs.edit().putInt(name, value).apply()
    override fun words(name: String) = prefs.getString(name, "")!!
    override fun set(name: String, value: String) = prefs.edit().putString(name, value).apply()
}
