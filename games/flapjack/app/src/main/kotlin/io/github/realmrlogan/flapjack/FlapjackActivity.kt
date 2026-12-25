package io.github.realmrlogan.flapjack

import android.app.Activity
import android.os.Bundle
import io.github.realmrlogan.gamekit.goFullscreen

/** Base for every screen: loads the fonts and keeps the screen fullscreen. */
open class FlapjackActivity : Activity() {
    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        Fonts.load(assets)
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) goFullscreen()
    }
}
