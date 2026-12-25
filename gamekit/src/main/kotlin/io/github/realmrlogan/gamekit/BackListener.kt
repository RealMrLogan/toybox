package io.github.realmrlogan.gamekit

import android.app.Activity
import android.os.Build
import android.window.OnBackInvokedCallback
import android.window.OnBackInvokedDispatcher

/**
 * Takes over Android 13's Back while [listen] is on; the rest of the time Back leaves the app as usual.
 * Android 12 and below still call the activity's own onBackPressed.
 */
class BackListener(private val activity: Activity, onBack: () -> Unit) {
    private val callback: Any? = if (Build.VERSION.SDK_INT >= 33) OnBackInvokedCallback(onBack) else null
    private var listening = false

    fun listen(on: Boolean) {
        if (Build.VERSION.SDK_INT < 33 || on == listening) return
        listening = on
        val dispatcher = activity.onBackInvokedDispatcher
        if (on) dispatcher.registerOnBackInvokedCallback(OnBackInvokedDispatcher.PRIORITY_DEFAULT, callback as OnBackInvokedCallback)
        else dispatcher.unregisterOnBackInvokedCallback(callback as OnBackInvokedCallback)
    }
}
