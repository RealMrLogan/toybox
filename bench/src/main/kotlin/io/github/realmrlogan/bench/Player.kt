package io.github.realmrlogan.bench

import android.app.Activity
import android.content.Intent
import android.content.SharedPreferences
import android.graphics.Canvas
import android.content.pm.ApplicationInfo
import android.view.View
import android.view.ViewGroup
import org.robolectric.Robolectric
import org.robolectric.RuntimeEnvironment
import org.robolectric.shadows.ShadowChoreographer
import org.robolectric.shadows.ShadowLooper
import org.robolectric.shadows.ShadowMediaPlayer
import java.time.Duration
import java.util.concurrent.TimeUnit

/** Opens a game's real screen and finds its way about, a frame at a time. */
class Player<T : Activity>(screen: Class<T>, prefs: String = "progress", intent: Intent? = null, save: SharedPreferences.Editor.() -> Unit = {}) {
    init {
        Luck.same()
        val app = RuntimeEnvironment.getApplication()
        app.applicationInfo.run { flags = flags and ApplicationInfo.FLAG_DEBUGGABLE.inv() } // no frame rate on top
        ShadowChoreographer.setPaused(true) // frames come as this moves the clock
        ShadowChoreographer.setFrameDelay(Duration.ofMillis(16))
        ShadowMediaPlayer.setMediaInfoProvider { ShadowMediaPlayer.MediaInfo(60_000, 0) }
        app.getSharedPreferences(prefs, 0).edit().run { save(); commit() }
    }
    val activity: T = Robolectric.buildActivity(screen, intent).setup().get()
    val root: ViewGroup = activity.findViewById(android.R.id.content)

    /** Everything in the window, with what Android puts behind the game. */
    fun paint(c: Canvas) = activity.window.decorView.draw(c)

    fun all(v: View = root): List<View> = listOf(v) + if (v is ViewGroup) (0 until v.childCount).flatMap { all(v.getChildAt(it)) } else emptyList()
    inline fun <reified V : View> view(): V = all().filterIsInstance<V>().first()

    private fun named(v: View) = (v.createAccessibilityNodeInfo().contentDescription ?: v.contentDescription)?.toString().orEmpty()
    fun press(says: String) {
        val can = all().filter { it.isShown && it.isClickable }
        (can.firstOrNull { named(it).startsWith(says) } ?: error("No $says among ${can.map(::named)}")).performClick(); settle()
    }

    fun frame() = ShadowLooper.idleMainLooper(16, TimeUnit.MILLISECONDS)
    fun frames(n: Int) = repeat(n) { frame() }
    /** Waits for what loads in the background. */
    fun settle() = repeat(16) { Thread.sleep(25); frame() }
}

/** What [name] holds in [of]: tests reach into a game rather than have it show them more. */
@Suppress("UNCHECKED_CAST")
fun <T> peek(of: Any, name: String): T {
    var c: Class<*>? = of.javaClass
    while (c != null) { c.declaredFields.firstOrNull { it.name == name }?.let { it.isAccessible = true; return it.get(of) as T }; c = c.superclass }
    error("No $name in ${of.javaClass}")
}

/** Does what the drawing thread of gamekit's GameSurface would. There's no graphics chip here: [Chip] only counts. */
class Surface(private val view: View) {
    private fun call(name: String, vararg types: Class<*>) = generateSequence<Class<*>>(view.javaClass) { it.superclass }.firstNotNullOf { c -> c.declaredMethods.firstOrNull { it.name == name && it.parameterTypes.contentEquals(types) } }.apply { isAccessible = true }
    private val frame = call("frame", Float::class.java)
    init {
        val shrink = minOf(1f, 1600f / maxOf(view.width, view.height)) // as GameSurface does
        call("createScene").invoke(view); call("resizeScene", Int::class.java, Int::class.java).invoke(view, (view.width * shrink).toInt(), (view.height * shrink).toInt())
    }
    fun frame() { frame.invoke(view, 1 / 60f) }
}
