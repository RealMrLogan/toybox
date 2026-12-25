package io.github.realmrlogan.gamekit.saves

import android.app.Activity
import android.app.ActivityManager
import android.app.Application
import android.content.ContentProvider
import android.content.ContentValues
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Binder
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.Process
import io.github.realmrlogan.gamekit.TOYBOX
import java.util.concurrent.Callable
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

/** How long the first start of a new install waits for Toybox. */
private const val PATIENCE_SECONDS = 4L

/**
 * Connects [SaveKeeper] to Toybox, in every game, without the game doing anything: Android creates a provider before
 * any screen, which is early enough to put a save back. The names in here are shared with Toybox's `GameSaves` and
 * `SavesProvider`, and with games already installed, so they can't change.
 */
class SaveProvider : ContentProvider() {
    private lateinit var keeper: SaveKeeper
    private val worker = Executors.newSingleThreadExecutor()

    override fun onCreate(): Boolean {
        val context = context!!
        val keep = ToyboxKeep(context)
        val installedAt = context.packageManager.getPackageInfo(context.packageName, 0).firstInstallTime
        keeper = SaveKeeper(context, installedAt, keep)
        // Only the asking is off the main thread, so that an answer that comes too late changes nothing.
        keeper.start { worker.submit(Callable { keep.fetch() }).get(PATIENCE_SECONDS, TimeUnit.SECONDS) }

        val main = Handler(Looper.getMainLooper())
        (context.applicationContext as Application).registerActivityLifecycleCallbacks(object : Callbacks {
            // Posted: Android writes what the screen saved to disk right after this callback.
            override fun onActivityStopped(activity: Activity) {
                main.post { worker.execute { keeper.handOver() } }
            }
        })
        return true
    }

    override fun call(method: String, arg: String?, extras: Bundle?): Bundle? {
        val context = context!!
        if (context.packageManager.checkSignatures(Binder.getCallingUid(), Process.myUid()) != PackageManager.SIGNATURE_MATCH) {
            throw SecurityException("only Toybox may ask for a save")
        }
        return when (method) {
            "read" -> keeper.current()?.let { Bundle().apply { putString("save", it) } }
            "clear" -> Bundle().apply {
                putBoolean("cleared", keeper.clear())
                closeGame(context)
            }
            else -> null
        }
    }

    /** Ends the game's process once Toybox has its answer, because a paused game still has the old save in memory. */
    private fun closeGame(context: Context) {
        Thread {
            context.getSystemService(ActivityManager::class.java).appTasks.forEach { it.finishAndRemoveTask() }
            Thread.sleep(300)
            keeper.clear() // whatever a closing screen just saved
            Process.killProcess(Process.myPid())
        }.start()
    }

    override fun query(uri: Uri, projection: Array<String>?, selection: String?, args: Array<String>?, order: String?) = null
    override fun getType(uri: Uri) = null
    override fun insert(uri: Uri, values: ContentValues?) = null
    override fun delete(uri: Uri, selection: String?, args: Array<String>?) = 0
    override fun update(uri: Uri, values: ContentValues?, selection: String?, args: Array<String>?) = 0
}

/** Asks the Toybox app. Without a Toybox that keeps saves, every call throws, and the game plays on as before. */
private class ToyboxKeep(private val context: Context) : Keep {
    override fun fetch(): Copy? {
        val answer = ask("kept", null)
        return answer.getString("save")?.let { Copy(it, answer.getLong("installedAt")) }
    }

    override fun store(copy: Copy) {
        ask("keep", Bundle().apply {
            putString("save", copy.save)
            putLong("installedAt", copy.installedAt)
        })
    }

    private fun ask(method: String, extras: Bundle?): Bundle {
        val pm = context.packageManager
        // Another app could use the name while Toybox isn't there.
        val owner = pm.resolveContentProvider("$TOYBOX.saves", 0)?.packageName ?: error("this Toybox doesn't keep saves")
        check(pm.checkSignatures(owner, context.packageName) == PackageManager.SIGNATURE_MATCH) { "$owner isn't Toybox" }
        // Unstable: if Toybox is updated during the call, a stable one would take the game down with it.
        val client = context.contentResolver.acquireUnstableContentProviderClient("$TOYBOX.saves") ?: error("Toybox didn't answer")
        return client.use { it.call(method, null, extras) } ?: error("Toybox didn't $method")
    }
}

private interface Callbacks : Application.ActivityLifecycleCallbacks {
    override fun onActivityCreated(activity: Activity, state: Bundle?) {}
    override fun onActivityStarted(activity: Activity) {}
    override fun onActivityResumed(activity: Activity) {}
    override fun onActivityPaused(activity: Activity) {}
    override fun onActivityStopped(activity: Activity) {}
    override fun onActivitySaveInstanceState(activity: Activity, state: Bundle) {}
    override fun onActivityDestroyed(activity: Activity) {}
}
