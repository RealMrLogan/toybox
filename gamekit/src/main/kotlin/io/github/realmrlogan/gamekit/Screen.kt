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

/** For a screen that always paints every pixel itself. Otherwise Android fills the whole window with the theme's colour first, every frame. */
fun Activity.paintsEverything() {
    window.decorView // made now, as that is what puts the theme's colour there
    window.setBackgroundDrawable(null)
}

fun View.showIf(on: Boolean) { visibility = if (on) View.VISIBLE else View.GONE }
