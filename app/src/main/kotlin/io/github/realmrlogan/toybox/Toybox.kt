package io.github.realmrlogan.toybox

import android.app.Application
import android.content.Context
import android.os.Handler
import android.os.Looper
import android.util.Log
import io.github.realmrlogan.toybox.device.CatalogSource
import io.github.realmrlogan.toybox.device.DeviceApps
import io.github.realmrlogan.toybox.device.ImageCache
import io.github.realmrlogan.toybox.device.Installer
import io.github.realmrlogan.toybox.device.Notifier
import io.github.realmrlogan.toybox.device.StorePrefs
import io.github.realmrlogan.toybox.device.download
import io.github.realmrlogan.toybox.store.Downloader
import io.github.realmrlogan.toybox.store.Logger
import io.github.realmrlogan.toybox.store.Store
import io.github.realmrlogan.toybox.store.StoreEvents
import io.github.realmrlogan.toybox.system.InstallReceiver
import io.github.realmrlogan.toybox.system.SyncJob
import io.github.realmrlogan.toybox.ui.StoreActivity
import java.io.File

/** Composition root: the one place that wires the store's parts together. */
class Toybox : Application() {
    /** Shared by the store (which downloads artwork) and the screens (which draw it). */
    val images by lazy { ImageCache(File(filesDir, "images")) }

    val notifier by lazy {
        Notifier(this, openGetGames = { StoreActivity.openGetGames(this) }, openTidy = { StoreActivity.openTidy(this, it) })
    }

    val store: Store by lazy {
        val prefs = StorePrefs(this)
        val main = Handler(Looper.getMainLooper())
        Store(
            self = packageName,
            catalogFeed = CatalogSource(BuildConfig.CATALOG_URL, filesDir),
            artwork = images,
            apps = DeviceApps(this, prefs),
            packages = Installer(this, InstallReceiver::class.java),
            memory = prefs,
            notifications = notifier,
            downloader = Downloader { url, dest, size, sha256, onProgress -> download(url, dest, size, sha256, onProgress) },
            downloads = File(cacheDir, "downloads"),
            events = StoreEvents { main.post(it) },
            logger = Logger { message, error -> if (error == null) Log.i(TAG, message) else Log.w(TAG, message, error) },
        )
    }

    override fun onCreate() {
        super.onCreate()
        SyncJob.schedule(this)
    }

    companion object {
        private const val TAG = "Toybox"
        fun of(context: Context) = context.applicationContext as Toybox
        fun store(context: Context) = of(context).store
    }
}
