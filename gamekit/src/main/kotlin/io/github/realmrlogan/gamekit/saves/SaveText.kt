package io.github.realmrlogan.gamekit.saves

import android.content.Context
import android.content.SharedPreferences
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/**
 * Everything a game saved, as text: all of its SharedPreferences files. Toybox keeps the text without reading it.
 * Copies made by older versions must stay readable, so only ever add to this format.
 */
internal object SaveText {
    private const val FORMAT = 1

    /** The game's save now; empty if it hasn't saved anything. */
    fun read(context: Context): String {
        val files = JSONObject()
        for (name in fileNames(context)) {
            val values = JSONObject()
            for ((key, value) in prefs(context, name).all) encode(value)?.let { values.put(key, it) }
            if (values.length() > 0) files.put(name, values)
        }
        return if (files.length() == 0) "" else JSONObject().put("format", FORMAT).put("files", files).toString()
    }

    /** Puts a save back. Reads all of [text] before it changes anything, and throws if it can't. */
    fun write(context: Context, text: String) {
        val save = JSONObject(text)
        require(save.getInt("format") == FORMAT) { "unknown save format" }
        val files = save.getJSONObject("files").let { all ->
            all.keys().asSequence().associateWith { name ->
                require(name.isNotEmpty() && '/' !in name) { "bad file name" }
                val values = all.getJSONObject(name)
                values.keys().asSequence().associateWith { decode(values.getJSONArray(it)) }
            }
        }
        for ((name, values) in files) {
            val edit = prefs(context, name).edit().clear()
            for ((key, value) in values) edit.putAny(key, value)
            check(edit.commit()) { "couldn't write $name" }
        }
    }

    /** Forgets everything the game saved. True once that is on disk. */
    fun clear(context: Context) = fileNames(context).map { prefs(context, it).edit().clear().commit() }.all { it }

    private fun prefs(context: Context, name: String) = context.getSharedPreferences(name, Context.MODE_PRIVATE)

    /** A .bak is what Android leaves, and reads next time, when a write was cut short. */
    private fun fileNames(context: Context) = File(context.dataDir, "shared_prefs").list().orEmpty()
        .map { it.removeSuffix(".bak") }.filter { it.endsWith(".xml") }.map { it.removeSuffix(".xml") }.distinct().sorted()

    // Each value carries its type, because a game that saved an Int crashes when it reads back a Long.
    private fun encode(value: Any?): JSONArray? = when (value) {
        is Int -> JSONArray().put("int").put(value.toString())
        is Long -> JSONArray().put("long").put(value.toString())
        is Float -> JSONArray().put("float").put(value.toString())
        is Boolean -> JSONArray().put("boolean").put(value.toString())
        is String -> JSONArray().put("string").put(value)
        is Set<*> -> JSONArray().put("set").apply { value.forEach { put(it as String) } }
        else -> null
    }

    private fun decode(value: JSONArray): Any = when (val type = value.getString(0)) {
        "int" -> value.getString(1).toInt()
        "long" -> value.getString(1).toLong()
        "float" -> value.getString(1).toFloat()
        "boolean" -> value.getString(1).toBooleanStrict()
        "string" -> value.getString(1)
        "set" -> (1 until value.length()).map { value.getString(it) }.toSet()
        else -> throw IllegalArgumentException("unknown type $type")
    }

    private fun SharedPreferences.Editor.putAny(key: String, value: Any) {
        when (value) {
            is Int -> putInt(key, value)
            is Long -> putLong(key, value)
            is Float -> putFloat(key, value)
            is Boolean -> putBoolean(key, value)
            is String -> putString(key, value)
            is Set<*> -> putStringSet(key, value.map { it as String }.toSet())
        }
    }
}
