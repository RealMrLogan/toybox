package io.github.realmrlogan.gamekit

import android.app.Activity
import android.app.Application
import android.content.Context
import android.content.pm.PackageManager
import android.os.Bundle

/**
 * Asks the Toybox app something, through its `SavesProvider`. Without a Toybox, or with one that doesn't know [method] yet, it throws.
 * The names and formats are shared with Toyboxes already installed, so only ever add to them.
 */
internal fun askToybox(context: Context, method: String, extras: Bundle?): Bundle {
    val pm = context.packageManager
    // Another app could use the name while Toybox isn't there.
    val owner = pm.resolveContentProvider("$TOYBOX.saves", 0)?.packageName ?: error("this Toybox doesn't keep saves")
    check(pm.checkSignatures(owner, context.packageName) == PackageManager.SIGNATURE_MATCH) { "$owner isn't Toybox" }
    // Unstable: if Toybox is updated during the call, a stable one would take the game down with it.
    val client = context.contentResolver.acquireUnstableContentProviderClient("$TOYBOX.saves") ?: error("Toybox didn't answer")
    return client.use { it.call(method, null, extras) } ?: error("Toybox didn't $method")
}

/** Android's list of moments in a screen's life, with nothing in them. */
internal interface Callbacks : Application.ActivityLifecycleCallbacks {
    override fun onActivityCreated(activity: Activity, state: Bundle?) {}
    override fun onActivityStarted(activity: Activity) {}
    override fun onActivityResumed(activity: Activity) {}
    override fun onActivityPaused(activity: Activity) {}
    override fun onActivityStopped(activity: Activity) {}
    override fun onActivitySaveInstanceState(activity: Activity, state: Bundle) {}
    override fun onActivityDestroyed(activity: Activity) {}
}
