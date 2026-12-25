package io.github.realmrlogan.gamekit.saves

import android.content.Context
import android.util.Log
import java.io.File

/** A save as Toybox holds it. [installedAt] tells which install of the game made it. */
internal class Copy(val save: String, val installedAt: Long)

/** Toybox's side of the deal. Both calls block, and throw if Toybox can't be asked. */
internal interface Keep {
    /** The copy Toybox holds of this game's save, or null if it has none. */
    fun fetch(): Copy?
    fun store(copy: Copy)
}

/**
 * Keeps a copy of the game's save in Toybox, and takes it back once after the game was deleted and installed again.
 *
 * The one thing that must never happen is losing progress, so:
 * - a save is only replaced by a copy from *another* install, and only the first time this install starts;
 * - nothing is handed over until that is settled, so a fresh game can't overwrite the copy it should have taken back.
 */
internal class SaveKeeper(private val context: Context, private val installedAt: Long, private val keep: Keep) {
    /** Outside Android's own backups: a restored backup is a new install and has to ask again. */
    private val settledMark = File(context.noBackupFilesDir, "save-settled")
    private var handedOver: String? = null
    private var cleared = false

    private val settled get() = settledMark.exists()

    /** Before the game reads its save: takes the copy back if this is a new install. [fetch] may give up by throwing. */
    @Synchronized fun start(fetch: () -> Copy? = keep::fetch) {
        if (settled) return
        quietly("taking back the save") {
            val copy = fetch()
            if (copy != null && copy.installedAt != installedAt) SaveText.write(context, copy.save)
            settledMark.createNewFile()
        }
    }

    /** Gives Toybox the save as it is now, if it changed. */
    @Synchronized fun handOver() {
        if (cleared) return
        quietly("handing over the save") {
            val save = current() ?: return
            if (save.isEmpty() || save == handedOver) return
            keep.store(Copy(save, installedAt))
            handedOver = save
        }
    }

    /** The save now, or null while an older copy waits in Toybox for the next start of the game. */
    @Synchronized fun current(): String? {
        if (!settled) {
            // Toybox didn't answer at the start. The game has been running since, so it's too late to take a copy back.
            if (keep.fetch().let { it != null && it.installedAt != installedAt }) return null
            settledMark.createNewFile()
        }
        return SaveText.read(context)
    }

    /** Forgets the save. The game must close after this: it still has the old one in memory. */
    @Synchronized fun clear(): Boolean {
        cleared = true
        settledMark.createNewFile()
        return SaveText.clear(context)
    }

    private inline fun quietly(what: String, block: () -> Unit) = try {
        block()
    } catch (e: Exception) {
        Log.w("SaveKeeper", "$what failed", e)
        Unit
    }
}
