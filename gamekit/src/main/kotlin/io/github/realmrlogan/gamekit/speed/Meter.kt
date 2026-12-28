package io.github.realmrlogan.gamekit.speed

import android.app.Activity
import android.app.Application
import android.content.Context
import android.os.Build
import android.os.Bundle
import android.os.Debug
import android.os.Handler
import android.os.HandlerThread
import android.os.Process
import android.os.SystemClock
import android.util.Log
import android.view.FrameMetrics
import android.view.Window
import io.github.realmrlogan.gamekit.Callbacks
import io.github.realmrlogan.gamekit.askToybox

private const val SETTLE_MS = 2_000L // a screen that has just opened is still loading
private const val SHORTEST_S = 10.0  // less than this says little

/** What happens on the main thread, with whatever kept it from starting on time. The rest of a picture's time goes into drawing. */
private val WORK = intArrayOf(FrameMetrics.UNKNOWN_DELAY_DURATION, FrameMetrics.INPUT_HANDLING_DURATION, FrameMetrics.ANIMATION_DURATION, FrameMetrics.LAYOUT_MEASURE_DURATION, FrameMetrics.DRAW_DURATION)

/**
 * Notes how smoothly every game runs on the tablet it is played on, and tells Toybox when a screen is left. Toybox shows it under
 * Settings; it never leaves the tablet by itself. SaveProvider starts it in every game, so a game needn't do anything.
 */
object Meter {
    private class Play(val screen: Activity, hz: Float) {
        val smooth = Smoothness((1e9 / hz).toLong())
        val from = SystemClock.uptimeMillis() + SETTLE_MS
        val garbage = garbageSoFar()
        @Volatile var drawnIn3D = false
    }

    @Volatile private var play: Play? = null
    private val watch by lazy { HandlerThread("meter", Process.THREAD_PRIORITY_BACKGROUND).apply { start() }.let { Handler(it.looper) } }

    private val listener = Window.OnFrameMetricsAvailableListener { _, m, _ ->
        val p = play ?: return@OnFrameMetricsAvailableListener
        if (p.drawnIn3D || SystemClock.uptimeMillis() < p.from) return@OnFrameMetricsAvailableListener
        p.smooth.picture(m.getMetric(FrameMetrics.INTENDED_VSYNC_TIMESTAMP), m.getMetric(FrameMetrics.TOTAL_DURATION), WORK.sumOf(m::getMetric))
    }

    fun install(app: Application) = app.registerActivityLifecycleCallbacks(object : Callbacks {
        override fun onActivityResumed(activity: Activity) {
            play = Play(activity, activity.display?.refreshRate?.takeIf { it >= 30f } ?: 60f)
            if (activity.window.peekDecorView() != null) activity.window.addOnFrameMetricsAvailableListener(listener, watch)
        }

        override fun onActivityPaused(activity: Activity) {
            runCatching { activity.window.removeOnFrameMetricsAvailableListener(listener) } // it throws if there was none
            val p = play?.takeIf { it.screen === activity } ?: return
            play = null
            watch.post { tell(activity.applicationContext, p) }
        }
    })

    /** GameSurface calls this for every picture: Android doesn't time what is drawn in 3D. */
    internal fun pictureIn3D() {
        val p = play ?: return
        if (SystemClock.uptimeMillis() < p.from) return
        p.drawnIn3D = true
        p.smooth.turn(System.nanoTime())
    }

    private fun tell(context: Context, p: Play) {
        if (p.smooth.seconds < SHORTEST_S) return
        val report = p.smooth.report(mapOf(
            "version" to context.packageManager.getPackageInfo(context.packageName, 0).versionName.orEmpty(),
            "device" to "${Build.MANUFACTURER} ${Build.MODEL}",
            "android" to Build.VERSION.RELEASE,
            "garbageKB" to (garbageSoFar() - p.garbage) / 1024,
        ))
        // A Toybox from before this, or none at all, doesn't matter to the game.
        try { askToybox(context, "played", Bundle().apply { putString("report", report) }) } catch (e: Exception) { Log.d("Meter", "Toybox didn't note how smooth it was", e) }
    }

    private fun garbageSoFar() = Debug.getRuntimeStat("art.gc.bytes-allocated")?.toLongOrNull() ?: 0L
}
