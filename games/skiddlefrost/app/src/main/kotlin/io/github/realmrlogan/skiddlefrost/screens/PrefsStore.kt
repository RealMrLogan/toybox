package io.github.realmrlogan.skiddlefrost.screens

import android.content.Context
import io.github.realmrlogan.skiddlefrost.play.ProgressStore

class PrefsStore(c: Context) : ProgressStore {
    private val prefs = c.getSharedPreferences("progress", Context.MODE_PRIVATE)
    override fun get(name: String) = prefs.getInt(name, 0)
    override fun set(name: String, value: Int) = prefs.edit().putInt(name, value).apply()
    override fun text(name: String) = prefs.getString(name, null).orEmpty()
    override fun text(name: String, value: String) = prefs.edit().putString(name, value).apply()
}
