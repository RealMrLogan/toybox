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

    // Tracks are saved by position, so new ones may only go at the end.
    override fun stars(track: Int) = prefs.getInt("stars_$track", 0)
    override fun setStars(track: Int, stars: Int) = prefs.edit().putInt("stars_$track", stars).apply()
    override fun losses(track: Int) = prefs.getInt("losses_$track", 0)
    override fun setLosses(track: Int, losses: Int) = prefs.edit().putInt("losses_$track", losses).apply()

    override fun gears(track: Int) = prefs.getInt("gears_$track", 0)
    override fun setGears(track: Int, found: Int) = prefs.edit().putInt("gears_$track", found).apply()
    override var gadget: String?
        get() = prefs.getString("gadget", null)
        set(value) = prefs.edit().putString("gadget", value).apply()
    override var coat: String?
        get() = prefs.getString("coat", null)
        set(value) = prefs.edit().putString("coat", value).apply()
    override var farthest: Int
        get() = prefs.getInt("farthest", 0)
        set(value) = prefs.edit().putInt("farthest", value).apply()

    // The first release only knew whether the Hopper was chosen.
    override var ride: String?
        get() = prefs.getString("ride", null) ?: if (prefs.getBoolean("hopper", false)) Ride.HOPPER.name else null
        set(value) = prefs.edit().putString("ride", value).apply()
    override var muted: Boolean
        get() = prefs.getBoolean("muted", false)
        set(value) = prefs.edit().putBoolean("muted", value).apply()

    override fun crown(track: Int) = prefs.getBoolean("crown_$track", false)
    override fun setCrown(track: Int) = prefs.edit().putBoolean("crown_$track", true).apply()
    override fun job(place: Int) = prefs.getInt("job_$place", place)
    override fun jobDone(place: Int) = prefs.getInt("job_done_$place", 0)
    override fun setJob(place: Int, job: Int, done: Int) = prefs.edit().putInt("job_$place", job).putInt("job_done_$place", done).apply()
}
