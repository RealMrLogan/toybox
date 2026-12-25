package io.github.realmrlogan.toybox.ui

import android.app.NotificationManager
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.view.View
import io.github.realmrlogan.toybox.BuildConfig
import io.github.realmrlogan.toybox.R

// The "Settings" tab: what the store is allowed to do on this device. Each opens Android's own setting.

internal fun StoreActivity.renderSettings() {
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
    content.addView(prose("Toybox ${BuildConfig.VERSION_NAME}", 14))
}

internal fun StoreActivity.openInstallSetting() =
    startActivity(Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:$packageName")))

private fun StoreActivity.state(on: Boolean, yes: String, no: String): View =
    text(if (on) yes else no, 15, Fonts.medium, if (on) Palette.GOOD else Palette.TEXT_SOFT)
