package io.github.realmrlogan.toybox.device

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentSender
import android.content.pm.PackageInstaller
import android.content.pm.PackageManager
import android.os.Build
import java.io.File

/**
 * Installs, updates, removes and archives games through the system PackageInstaller.
 * Every call reports back to [statusReceiver] with one of the actions below; Android asks the user to confirm whatever
 * it requires (first installs, removals), while updates to games we installed go through silently.
 */
class Installer(private val context: Context, private val statusReceiver: Class<out BroadcastReceiver>) {
    companion object {
        const val INSTALL = "io.github.realmrlogan.toybox.INSTALL"
        const val UNINSTALL = "io.github.realmrlogan.toybox.UNINSTALL"
        const val ARCHIVE = "io.github.realmrlogan.toybox.ARCHIVE"
        const val UNARCHIVE = "io.github.realmrlogan.toybox.UNARCHIVE"
        const val EXTRA_PACKAGE = "io.github.realmrlogan.toybox.PACKAGE"
    }

    private val installer = context.packageManager.packageInstaller

    /** Installs a downloaded, already-verified [apk]. Blocking; call off the main thread. */
    fun install(pkg: String, apk: File, unarchiveId: Int? = null) {
        val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL).apply {
            setAppPackageName(pkg)
            setSize(apk.length())
            setInstallReason(PackageManager.INSTALL_REASON_USER)
            setPackageSource(PackageInstaller.PACKAGE_SOURCE_STORE)
            setRequireUserAction(PackageInstaller.SessionParams.USER_ACTION_NOT_REQUIRED)
            if (unarchiveId != null && Build.VERSION.SDK_INT >= 35) setUnarchiveId(unarchiveId)
        }
        val sessionId = installer.createSession(params)
        try {
            installer.openSession(sessionId).use { session ->
                session.openWrite("base.apk", 0, apk.length()).use { out ->
                    apk.inputStream().use { it.copyTo(out) }
                    session.fsync(out)
                }
                session.commit(statusSender(INSTALL, pkg, sessionId))
            }
        } catch (e: Exception) {
            installer.abandonSession(sessionId)
            throw e
        }
    }

    /** Asks Android to remove [pkg]; the user confirms in a system dialog. */
    fun uninstall(pkg: String) = installer.uninstall(pkg, statusSender(UNINSTALL, pkg, pkg.hashCode()))

    /** Android 15+: removes the code but keeps the game's data and home-screen icon. */
    val canArchive get() = Build.VERSION.SDK_INT >= 35

    fun archive(pkg: String) {
        if (Build.VERSION.SDK_INT < 35) error("archiving needs Android 15")
        installer.requestArchive(pkg, statusSender(ARCHIVE, pkg, pkg.hashCode()))
    }

    /** Starts restoring an archived game; Android answers with an ACTION_UNARCHIVE_PACKAGE broadcast. */
    fun requestUnarchive(pkg: String) {
        if (Build.VERSION.SDK_INT < 35) error("archiving needs Android 15")
        installer.requestUnarchive(pkg, statusSender(UNARCHIVE, pkg, pkg.hashCode()))
    }

    fun reportUnarchival(unarchiveId: Int, status: Int) {
        if (Build.VERSION.SDK_INT >= 35) installer.reportUnarchivalStatus(unarchiveId, status, 0, null)
    }

    private fun statusSender(action: String, pkg: String, requestCode: Int): IntentSender {
        val intent = Intent(context, statusReceiver)
            .setAction(action)
            .putExtra(EXTRA_PACKAGE, pkg)
        // Mutable: the system adds the status extras to it.
        return PendingIntent.getBroadcast(context, requestCode, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE).intentSender
    }
}
