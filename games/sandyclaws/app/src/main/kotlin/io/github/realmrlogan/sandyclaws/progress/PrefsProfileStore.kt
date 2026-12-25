package io.github.realmrlogan.sandyclaws.progress

import android.content.Context

/**
 * Adapter: the profile in SharedPreferences. Level keys count from 1, like the map.
 * Anything unreadable is dropped, so a damaged or newer save can't stop the game from opening.
 */
class PrefsProfileStore(context: Context) : ProfileStore {
    private val prefs = context.getSharedPreferences("profile", Context.MODE_PRIVATE)

    override fun load() = decodeProfile(prefs.all)

    override fun save(p: Profile) {
        prefs.edit().clear().apply {
            for ((key, value) in encodeProfile(p)) when (value) {
                is Int -> putInt(key, value)
                is Boolean -> putBoolean(key, value)
                is String -> putString(key, value)
            }
        }.apply()
    }
}

fun encodeProfile(p: Profile): Map<String, Any> = buildMap {
    for ((id, feats) in p.feats) put("feats_${id.key}", feats.sorted().joinToString(",") { it.name })
    for (id in p.skipped) put("skipped_${id.key}", true)
    for ((id, n) in p.failedTries) put("failed_${id.key}", n)
    for ((slot, reward) in p.worn) put("worn_${slot.name}", reward.name)
    put("muted", p.muted)
}

fun decodeProfile(all: Map<String, *>): Profile {
    fun <T> each(prefix: String, read: (LevelId, Any?) -> T?) = all.entries.mapNotNull { (key, value) ->
        if (!key.startsWith(prefix)) return@mapNotNull null
        val id = levelId(key.removePrefix(prefix)) ?: return@mapNotNull null
        read(id, value)?.let { id to it }
    }.toMap()

    return Profile(
        feats = each("feats_") { _, v -> (v as? String)?.split(",")?.mapNotNull { n -> Feat.entries.firstOrNull { it.name == n } }?.toSet() },
        skipped = each("skipped_") { _, v -> v as? Boolean }.filterValues { it }.keys,
        failedTries = each("failed_") { _, v -> (v as? Int)?.coerceAtLeast(0) },
        worn = Reward.Slot.entries.mapNotNull { slot ->
            Reward.entries.firstOrNull { it.name == all["worn_${slot.name}"] && it.slot == slot }?.let { slot to it }
        }.toMap(),
        muted = all["muted"] as? Boolean ?: false,
    )
}

private val LevelId.key get() = "${beach + 1}_${number + 1}"

private fun levelId(key: String): LevelId? {
    val (beach, number) = key.split("_").takeIf { it.size == 2 }?.map { it.toIntOrNull() ?: return null } ?: return null
    return if (beach >= 1 && number in 1..LEVELS_PER_BEACH) LevelId(beach - 1, number - 1) else null
}
