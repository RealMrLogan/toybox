package io.github.realmrlogan.flapjack.cosmetics

import io.github.realmrlogan.flapjack.Slot

import android.content.Context

/** Adapter: the profile in SharedPreferences. */
class PrefsProfileStore(context: Context) : ProfileStore {
    private val prefs = context.getSharedPreferences("profile", Context.MODE_PRIVATE)

    override fun load() = Profile(
        coins = prefs.getInt("coins", 0).coerceAtLeast(0),
        owned = prefs.getStringSet("owned", null)?.toSet() ?: emptySet(), // copy: the returned set must not be kept
        equipped = Slot.entries.mapNotNull { s -> prefs.getString(key(s), null)?.let { s to it } }.toMap(),
    )

    // BODY was CHARACTER: keep its old key so a saved body choice survives the rename.
    private fun key(s: Slot) = "equipped_" + if (s == Slot.BODY) "CHARACTER" else s.name

    override fun save(p: Profile) {
        prefs.edit().apply {
            putInt("coins", p.coins)
            putStringSet("owned", p.owned)
            for ((slot, id) in p.equipped) putString(key(slot), id)
        }.apply()
    }
}
