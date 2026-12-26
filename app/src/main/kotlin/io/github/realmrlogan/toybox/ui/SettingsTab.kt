package io.github.realmrlogan.toybox.ui

import android.app.NotificationManager
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.view.View
import io.github.realmrlogan.toybox.BuildConfig
import io.github.realmrlogan.toybox.R
import io.github.realmrlogan.toybox.library.Shelf
import io.github.realmrlogan.toybox.library.Speed
import io.github.realmrlogan.toybox.library.Verdict
import io.github.realmrlogan.toybox.library.byNeed
import io.github.realmrlogan.toybox.library.scoreboard

// The "Settings" tab: what the store is allowed to do on this device. Each opens Android's own setting.
// Below them, how smoothly the games run on it.

internal fun StoreActivity.renderSettings(shelf: Shelf) {
    content.addView(header("Settings", null))
    content.addView(column(12).apply {
        addView(actionRow(R.drawable.ic_get, "Install games", "Toybox needs this to add and update games.",
            end = state(store.canInstall(), "Allowed", "Not allowed")) { openInstallSetting() })
        addView(actionRow(R.drawable.ic_games, "Usage access", "Helps Toybox notice games you no longer play, also when you open them from the home screen.",
            end = state(store.hasUsageAccess(), "On", "Off")) { startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)) })
        val notifies = getSystemService(NotificationManager::class.java).areNotificationsEnabled()
        addView(actionRow(R.drawable.ic_bell, "Notifications", "Tells you about new games.", end = state(notifies, "On", "Off")) {
            startActivity(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, packageName))
        })
    })
    renderSpeeds(shelf)
    content.addView(prose("Toybox ${BuildConfig.VERSION_NAME}", 14))
}

/** What the games themselves noted while they were played here. The targets are in docs/performance.md. */
private fun StoreActivity.renderSpeeds(shelf: Shelf) {
    val names = (shelf.myGames + shelf.putAway).associate { it.packageName to it.name }
    val known = byNeed(speeds.mapNotNull { (pkg, speed) -> names[pkg]?.let { it to speed } })
    content.addView(sectionHeader("How smoothly games run", "", null))
    content.addView(column(12).apply {
        if (known.isEmpty()) addView(prose("Play a game for a minute, and how smoothly it ran on this device shows up here.", 14))
        for ((name, speed) in known) addView(speedRow(name, speed))
        if (known.isNotEmpty()) addView(actionRow(R.drawable.ic_speed, "Share these results", "Nothing leaves this device unless you share it.") {
            startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, scoreboard(known)), null))
        })
    })
}

private fun StoreActivity.speedRow(name: String, speed: Speed) = row(16).apply {
    background = surface(Palette.SURFACE, 16)
    setPadding(dp(16), dp(14), dp(16), dp(14))
    addView(column(5, text(name, 16, Fonts.medium), prose(speed.details, 14)).lp(0, weight = 1f))
    addView(text(speed.verdict.words, 15, Fonts.medium, when (speed.verdict) {
        Verdict.SMOOTH -> Palette.GOOD
        Verdict.HICCUPS -> Palette.ACCENT
        Verdict.STUTTERS -> Palette.DANGER
    }))
}

internal fun StoreActivity.openInstallSetting() =
    startActivity(Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:$packageName")))

private fun StoreActivity.state(on: Boolean, yes: String, no: String): View =
    text(if (on) yes else no, 15, Fonts.medium, if (on) Palette.GOOD else Palette.TEXT_SOFT)
