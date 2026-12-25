package io.github.realmrlogan.jawbreaker.garage

import android.content.Context

/** Keeps progress on the device. */
class PrefsGarageStore(context: Context) : GarageStore {
    private val prefs = context.getSharedPreferences("garage", Context.MODE_PRIVATE)

    override var bolts: Int
        get() = prefs.getInt("bolts", 0)
        set(value) = prefs.edit().putInt("bolts", value).apply()

    override fun level(part: Part) = prefs.getInt("level_${part.name}", 0)
    override fun setLevel(part: Part, level: Int) = prefs.edit().putInt("level_${part.name}", level).apply()

    // Tracks are saved by position, so new ones may only be added at the end of a world.
    override fun stars(track: Int) = prefs.getInt("stars_$track", 0)
    override fun setStars(track: Int, stars: Int) = prefs.edit().putInt("stars_$track", stars).apply()
    override fun losses(track: Int) = prefs.getInt("losses_$track", 0)
    override fun setLosses(track: Int, losses: Int) = prefs.edit().putInt("losses_$track", losses).apply()

    override var hopperChosen: Boolean
        get() = prefs.getBoolean("hopper", false)
        set(value) = prefs.edit().putBoolean("hopper", value).apply()
    override var muted: Boolean
        get() = prefs.getBoolean("muted", false)
        set(value) = prefs.edit().putBoolean("muted", value).apply()
}
