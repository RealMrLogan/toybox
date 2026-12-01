package io.github.realmrlogan.toybox.system

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import io.github.realmrlogan.toybox.Toybox
import io.github.realmrlogan.toybox.device.Installer

/** Receives PackageInstaller results for the requests [Installer] made. Not exported: only our PendingIntents reach it. */
class InstallReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pkg = intent.getStringExtra(Installer.EXTRA_PACKAGE) ?: return
        // Unarchive answers in EXTRA_UNARCHIVE_STATUS; its -1/0 match STATUS_PENDING_USER_ACTION/STATUS_SUCCESS.
        val key = if (intent.hasExtra(PackageInstaller.EXTRA_STATUS)) PackageInstaller.EXTRA_STATUS
            else PackageInstaller.EXTRA_UNARCHIVE_STATUS
        val status = intent.getIntExtra(key, PackageInstaller.STATUS_FAILURE)
        val confirm = intent.getParcelableExtra(Intent.EXTRA_INTENT, Intent::class.java)
        val message = intent.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE)
        Toybox.store(context).onStatus(intent.action ?: return, pkg, status, message, confirm)
    }
}

/**
 * Android 15+: Android asks the store, as the installer of an archived game, to bring it back.
 * The broadcast is protected, so only the system can send it.
 */
class UnarchiveReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_UNARCHIVE_PACKAGE) return
        val pkg = intent.getStringExtra(PackageInstaller.EXTRA_UNARCHIVE_PACKAGE_NAME) ?: return
        val id = intent.getIntExtra(PackageInstaller.EXTRA_UNARCHIVE_ID, -1)
        if (id < 0) return
        val store = Toybox.store(context)
        val pending = goAsync()
        store.background.execute {
            try {
                store.restore(pkg, id)
            } finally {
                pending.finish()
            }
        }
    }
}
