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
        val status = intent.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE)
        val confirm = intent.getParcelableExtra(Intent.EXTRA_INTENT, Intent::class.java)
        Toybox.store(context).onStatus(intent.action ?: return, pkg, status, confirm)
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
