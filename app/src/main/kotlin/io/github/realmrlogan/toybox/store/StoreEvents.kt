package io.github.realmrlogan.toybox.store

import android.os.Handler
import android.os.Looper
import java.util.concurrent.ConcurrentHashMap

/**
 * What screens watch. Listeners run on the main thread and get `true` when games or the catalog changed
 * (reload the shelf) or `false` when only download progress moved (update the progress labels).
 */
object StoreEvents {
    private val main = Handler(Looper.getMainLooper())
    private val listeners = mutableSetOf<(Boolean) -> Unit>()

    /** 0..1 while a game downloads; present until Android reports the install finished. */
    val progress = ConcurrentHashMap<String, Float>()

    /** Screens of ours currently on top; while above 0, Android's confirm dialogs can open straight away. */
    @Volatile var visibleScreens = 0

    fun listen(listener: (Boolean) -> Unit) { listeners += listener }
    fun unlisten(listener: (Boolean) -> Unit) { listeners -= listener }

    /** A short message for the user ("Couldn't get Flapjack"); the visible screen shows and clears it. */
    @Volatile var message: String? = null

    fun changed() = notify(true)

    private fun notify(reload: Boolean) = main.post { listeners.toList().forEach { it(reload) } }

    fun say(text: String) {
        message = text
        changed()
    }

    /** Records progress, nudging screens only when the whole percent changes. */
    fun setProgress(pkg: String, fraction: Float) {
        val before = progress.put(pkg, fraction)
        if (before == null || (before * 100).toInt() != (fraction * 100).toInt()) notify(before == null)
    }

    fun clearProgress(pkg: String) {
        if (progress.remove(pkg) != null) changed()
    }
}
