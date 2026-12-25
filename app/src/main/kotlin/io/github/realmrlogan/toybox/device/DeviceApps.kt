package io.github.realmrlogan.toybox.device

import android.app.AppOpsManager
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.os.Build
import android.os.Process
import io.github.realmrlogan.toybox.library.InstalledApp
import io.github.realmrlogan.toybox.store.Apps
import io.github.realmrlogan.toybox.store.Saves

/** What is on the device: the catalog's games, plus any game this store installed that left the catalog. */
class DeviceApps(private val context: Context, private val prefs: StorePrefs, private val saves: Saves) : Apps {
    private val pm = context.packageManager
    private val self = context.packageName

    override fun list(catalogPackages: Set<String>): List<InstalledApp> {
        val usage = lastUsedTimes()
        val packages = if (Build.VERSION.SDK_INT >= 35) {
            pm.getInstalledPackages(PackageManager.PackageInfoFlags.of(PackageManager.MATCH_ARCHIVED_PACKAGES))
        } else {
            @Suppress("DEPRECATION") pm.getInstalledPackages(0)
        }
        return packages
            .filter { it.packageName in catalogPackages || it.packageName == self || isOurs(it) }
            .map { info ->
                val pkg = info.packageName
                InstalledApp(
                    packageName = pkg,
                    label = info.applicationInfo?.loadLabel(pm)?.toString() ?: pkg,
                    versionCode = info.longVersionCode,
                    archived = isArchived(info),
                    lastUsed = maxOf(usage[pkg] ?: 0L, prefs.lastLaunch(pkg), info.firstInstallTime),
                    handsOverSave = !isArchived(info) && saves.handsOver(pkg),
                )
            }
    }

    private fun isOurs(info: PackageInfo): Boolean {
        val app = info.applicationInfo ?: return false
        if (app.flags and ApplicationInfo.FLAG_SYSTEM != 0) return false
        return try {
            pm.getInstallSourceInfo(info.packageName).installingPackageName == self
        } catch (e: PackageManager.NameNotFoundException) {
            false
        }
    }

    private fun isArchived(info: PackageInfo) =
        Build.VERSION.SDK_INT >= 35 && info.applicationInfo?.isArchived == true

    /** Whether an admin has turned on Usage access for the store; without it only store launches count as play. */
    override fun hasUsageAccess(): Boolean {
        val ops = context.getSystemService(AppOpsManager::class.java)
        return ops.unsafeCheckOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), self) ==
            AppOpsManager.MODE_ALLOWED
    }

    private fun lastUsedTimes(): Map<String, Long> {
        if (!hasUsageAccess()) return emptyMap()
        val now = System.currentTimeMillis()
        val usm = context.getSystemService(UsageStatsManager::class.java)
        return usm.queryAndAggregateUsageStats(now - 365L * 86_400_000L, now).mapValues { it.value.lastTimeUsed }
    }

    /** Opens the game; returns false if it has no launcher screen (or vanished). */
    override fun launch(pkg: String): Boolean {
        val intent = pm.getLaunchIntentForPackage(pkg) ?: return false
        context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        prefs.recordLaunch(pkg, System.currentTimeMillis())
        return true
    }

    override fun canInstall() = pm.canRequestPackageInstalls()
}
