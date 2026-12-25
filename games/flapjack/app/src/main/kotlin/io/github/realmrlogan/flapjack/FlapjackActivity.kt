package io.github.realmrlogan.flapjack

import android.app.Activity
import android.content.Context
import android.os.Bundle
import android.view.WindowInsets
import android.view.WindowInsetsController

/** Base for every screen: loads the fonts and keeps the screen fullscreen. */
open class FlapjackActivity : Activity() {
    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        Fonts.load(assets)
    }

    // Hides status bar, nav bar and the tablet taskbar; an edge swipe shows them briefly.
    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) window.insetsController?.run {
            hide(WindowInsets.Type.systemBars())
            systemBarsBehavior = WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        }
    }
}

fun Context.dp(v: Int) = (v * resources.displayMetrics.density).toInt()
