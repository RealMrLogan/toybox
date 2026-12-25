package io.github.realmrlogan.jawbreaker

import android.app.Activity
import android.graphics.Typeface
import android.os.Bundle
import io.github.realmrlogan.gamekit.goFullscreen
import io.github.realmrlogan.jawbreaker.art.Fonts

/** Base for every screen: loads the font and keeps the screen fullscreen. */
open class JawbreakerActivity : Activity() {
    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        Fonts.stencil = Typeface.createFromAsset(assets, "fonts/SairaStencilOne.ttf")
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) goFullscreen()
    }
}
