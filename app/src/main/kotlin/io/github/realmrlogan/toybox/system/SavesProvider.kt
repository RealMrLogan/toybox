package io.github.realmrlogan.toybox.system

import android.content.ContentProvider
import android.content.ContentValues
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Binder
import android.os.Bundle
import android.os.Process
import io.github.realmrlogan.toybox.Toybox
import io.github.realmrlogan.toybox.device.KeptSaves

/**
 * Where games hand over their saves, and take them back after being installed again. A game only ever reaches its own.
 * They also tell how smoothly they ran here.
 * The other end is `SaveProvider` in gamekit.
 */
class SavesProvider : ContentProvider() {
    override fun onCreate() = true

    override fun call(method: String, arg: String?, extras: Bundle?): Bundle? {
        val context = context!!
        if (context.packageManager.checkSignatures(Binder.getCallingUid(), Process.myUid()) != PackageManager.SIGNATURE_MATCH) {
            throw SecurityException("only Toybox's own games may keep saves here")
        }
        val game = callingPackage ?: return null // Android checks that the caller really is this package
        val saves = Toybox.of(context).keptSaves
        return when (method) {
            "keep" -> {
                val save = requireNotNull(extras?.getString("save"))
                saves.write(game, KeptSaves.Copy(save, extras.getLong("installedAt")))
                Bundle()
            }
            "kept" -> Bundle().apply {
                saves.read(game)?.let {
                    putString("save", it.save)
                    putLong("installedAt", it.installedAt)
                }
            }
            "played" -> { // see gamekit's Meter
                Toybox.of(context).playReports.add(game, requireNotNull(extras?.getString("report")))
                Bundle()
            }
            else -> null
        }
    }

    override fun query(uri: Uri, projection: Array<String>?, selection: String?, args: Array<String>?, order: String?) = null
    override fun getType(uri: Uri) = null
    override fun insert(uri: Uri, values: ContentValues?) = null
    override fun delete(uri: Uri, selection: String?, args: Array<String>?) = 0
    override fun update(uri: Uri, values: ContentValues?, selection: String?, args: Array<String>?) = 0
}
