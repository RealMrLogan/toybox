package io.github.realmrlogan.parlantern.screens

import android.content.Context
import io.github.realmrlogan.parlantern.play.Store

class PrefsStore(c: Context) : Store {
    private val prefs = c.getSharedPreferences("progress", Context.MODE_PRIVATE)
    override fun int(key: String, or: Int) = prefs.getInt(key, or)
    override fun text(key: String) = prefs.getString(key, "")!!
    override fun put(key: String, value: Int) = prefs.edit().putInt(key, value).apply()
    override fun put(key: String, value: String) = prefs.edit().putString(key, value).apply()
}
