package io.github.realmrlogan.fizzwhisker.screens

import android.content.Context
import io.github.realmrlogan.fizzwhisker.play.ProgressStore

class PrefsStore(c: Context) : ProgressStore {
    private val prefs = c.getSharedPreferences("progress", Context.MODE_PRIVATE)
    override fun get(name: String) = prefs.getInt(name, 0)
    override fun set(name: String, value: Int) = prefs.edit().putInt(name, value).apply()
}
