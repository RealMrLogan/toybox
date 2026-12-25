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

    // Tracks are saved by position, so none may be added, dropped or moved after a release.
    override fun stars(track: Int) = prefs.getInt("stars_$track", 0)
    override fun setStars(track: Int, stars: Int) = prefs.edit().putInt("stars_$track", stars).apply()
    override fun losses(track: Int) = prefs.getInt("losses_$track", 0)
    override fun setLosses(track: Int, losses: Int) = prefs.edit().putInt("losses_$track", losses).apply()

    // The first release only knew whether the Hopper was chosen.
    override var ride: String?
        get() = prefs.getString("ride", null) ?: if (prefs.getBoolean("hopper", false)) Ride.HOPPER.name else null
        set(value) = prefs.edit().putString("ride", value).apply()
    override var muted: Boolean
        get() = prefs.getBoolean("muted", false)
        set(value) = prefs.edit().putBoolean("muted", value).apply()
}
