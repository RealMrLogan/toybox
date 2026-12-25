package io.github.realmrlogan.toybox.device

import android.content.Context
import android.content.pm.PackageManager
import android.os.Bundle
import android.util.Log
import io.github.realmrlogan.toybox.store.Saves
import java.io.File

/** Copies of the games' saves, one file each: which install of the game made it, then the save as the game wrote it. */
class KeptSaves(private val dir: File) {
    class Copy(val save: String, val installedAt: Long)

    private fun file(pkg: String) = File(dir, pkg)

    fun has(pkg: String) = file(pkg).exists()

    @Synchronized fun read(pkg: String): Copy? {
        val text = file(pkg).takeIf { it.exists() }?.readText() ?: return null
        val installedAt = text.substringBefore('\n').toLongOrNull() ?: return null
        return Copy(text.substringAfter('\n'), installedAt)
    }

    /** Writes beside the old copy and then swaps, so a full or failing disk leaves the old one whole. */
    @Synchronized fun write(pkg: String, copy: Copy) {
        dir.mkdirs()
        val fresh = File(dir, "$pkg.new")
        fresh.outputStream().use {
            it.write("${copy.installedAt}\n${copy.save}".toByteArray())
            it.fd.sync()
        }
        check(fresh.renameTo(file(pkg))) { "couldn't keep the save of $pkg" }
    }

    @Synchronized fun delete(pkg: String) {
        file(pkg).delete()
    }
}

/**
 * Asks installed games for their saves, through the provider that gamekit's `SaveProvider` puts in every game.
 * The names here are shared with it, and with games already installed, so they can't change.
 */
class GameSaves(private val context: Context, private val kept: KeptSaves) : Saves {
    private val pm = context.packageManager

    override fun kept(pkg: String) = kept.has(pkg)
    override fun forget(pkg: String) = kept.delete(pkg)

    override fun handsOver(pkg: String): Boolean {
        val owner = pm.resolveContentProvider("$pkg.saves", 0)?.packageName
        return owner == pkg && pm.checkSignatures(pkg, context.packageName) == PackageManager.SIGNATURE_MATCH
    }

    override fun collect(pkg: String): Boolean {
        val save = ask(pkg, "read")?.getString("save") ?: return false
        if (save.isEmpty()) return true // never played: nothing to lose
        return try {
            kept.write(pkg, KeptSaves.Copy(save, pm.getPackageInfo(pkg, 0).firstInstallTime))
            true
        } catch (e: Exception) {
            Log.w("GameSaves", "keeping the save of $pkg failed", e)
            false
        }
    }

    override fun clearInGame(pkg: String) = ask(pkg, "clear")?.getBoolean("cleared") == true

    private fun ask(pkg: String, method: String): Bundle? {
        if (!handsOver(pkg)) return null
        return try {
            // Unstable: the game closes itself after clearing, and a stable client would be closed with it.
            context.contentResolver.acquireUnstableContentProviderClient("$pkg.saves")?.use { it.call(method, null, null) }
        } catch (e: Exception) {
            Log.w("GameSaves", "$method in $pkg failed", e)
            null
        }
    }
}
