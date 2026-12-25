package io.github.realmrlogan.gamekit

import android.app.Activity
import android.content.Context
import android.view.View
import android.view.WindowInsets
import android.view.WindowInsetsController

fun Context.dp(v: Int) = (v * resources.displayMetrics.density).toInt()

/** Hides status bar, nav bar and the tablet taskbar; an edge swipe shows them briefly. */
fun Activity.goFullscreen() = window.insetsController?.run {
    hide(WindowInsets.Type.systemBars())
    systemBarsBehavior = WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
}

fun View.showIf(on: Boolean) { visibility = if (on) View.VISIBLE else View.GONE }
