package io.github.realmrlogan.jawbreaker

import android.app.Activity
import android.graphics.Typeface
import android.os.Bundle
import android.view.WindowInsets
import android.view.WindowInsetsController
import io.github.realmrlogan.jawbreaker.art.Fonts

/** Base for every screen: loads the font and keeps the screen fullscreen. */
open class JawbreakerActivity : Activity() {
    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        Fonts.stencil = Typeface.createFromAsset(assets, "fonts/SairaStencilOne.ttf")
    }

    // Hides the system bars; an edge swipe shows them briefly.
    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) window.insetsController?.run {
            hide(WindowInsets.Type.systemBars())
            systemBarsBehavior = WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        }
    }
}
