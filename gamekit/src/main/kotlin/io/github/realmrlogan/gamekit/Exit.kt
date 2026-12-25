package io.github.realmrlogan.gamekit

import android.app.Activity

const val TOYBOX = "io.github.realmrlogan.toybox"

/**
 * Closes the game and shows Toybox, even if the game was opened from the home screen.
 * Without Toybox on the device it only closes the game. Every game's first screen has a button for this.
 */
fun Activity.exitToToybox() {
    packageManager.getLaunchIntentForPackage(TOYBOX)?.let(::startActivity)
    finishAndRemoveTask()
}
