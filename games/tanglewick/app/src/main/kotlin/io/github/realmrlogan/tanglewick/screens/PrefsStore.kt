package io.github.realmrlogan.tanglewick.screens

import android.content.Context
import io.github.realmrlogan.tanglewick.play.Store

class PrefsStore(c: Context) : Store {
    private val prefs = c.getSharedPreferences("progress", Context.MODE_PRIVATE)
    override fun get(key: String): String? = prefs.getString(key, null)
    override fun put(key: String, value: String) = prefs.edit().putString(key, value).apply()
}
