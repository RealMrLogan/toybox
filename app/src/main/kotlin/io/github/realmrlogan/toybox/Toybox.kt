package io.github.realmrlogan.toybox

import android.app.Application
import android.content.Context
import io.github.realmrlogan.toybox.device.CatalogSource
import io.github.realmrlogan.toybox.device.DeviceApps
import io.github.realmrlogan.toybox.device.ImageCache
import io.github.realmrlogan.toybox.device.Installer
import io.github.realmrlogan.toybox.device.Notifier
import io.github.realmrlogan.toybox.device.StorePrefs
import io.github.realmrlogan.toybox.store.Store
import io.github.realmrlogan.toybox.system.InstallReceiver
import io.github.realmrlogan.toybox.system.SyncJob
import io.github.realmrlogan.toybox.ui.StoreActivity
import java.io.File

/** Composition root: the one place that wires the store's parts together. */
class Toybox : Application() {
    val store: Store by lazy {
        val prefs = StorePrefs(this)
        Store(
            context = this,
            catalogSource = CatalogSource(BuildConfig.CATALOG_URL, filesDir),
            images = ImageCache(File(filesDir, "images")),
            apps = DeviceApps(this, prefs),
            installer = Installer(this, InstallReceiver::class.java),
            prefs = prefs,
            notifier = Notifier(this, StoreActivity::class.java),
            downloads = File(cacheDir, "downloads"),
        )
    }

    override fun onCreate() {
        super.onCreate()
        SyncJob.schedule(this)
    }

    companion object {
        fun store(context: Context) = (context.applicationContext as Toybox).store
    }
}
