package io.github.realmrlogan.toybox.device

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import io.github.realmrlogan.toybox.store.Notifications

/**
 * Short, kid-readable notifications. Tapping one opens the screen [openGetGames] or [openTidy] builds, or Android's
 * confirm dialog.
 */
class Notifier(
    private val context: Context,
    private val openGetGames: () -> Intent,
    private val openTidy: (pkg: String) -> Intent,
) : Notifications {
    companion object {
        private const val CHANNEL = "games"
        private const val ID_NEW = 1
        private const val ID_TIDY = 2
    }

    private val manager = context.getSystemService(NotificationManager::class.java)

    init {
        manager.createNotificationChannel(NotificationChannel(CHANNEL, "Games", NotificationManager.IMPORTANCE_DEFAULT))
    }

    override fun newGames(names: List<String>) {
        val title = if (names.size == 1) "New game: ${names[0]}" else "${names.size} new games!"
        post(ID_NEW, title, "Tap to have a look", open(ID_NEW, openGetGames()))
    }

    override fun tidy(pkg: String, name: String) =
        post(ID_TIDY, "Put away $name?", "You haven't played it in a while", open(ID_TIDY, openTidy(pkg)))

    /** Android needs a tap to finish installing or updating [name]. */
    fun confirm(pkg: String, name: String, confirm: Intent) {
        val tap = PendingIntent.getActivity(context, pkg.hashCode(), confirm.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        post(confirmId(pkg), "$name is ready", "Tap to finish", tap)
    }

    override fun clearConfirm(pkg: String) = manager.cancel(confirmId(pkg))

    private fun confirmId(pkg: String) = 1000 + (pkg.hashCode() and 0xFFFF)

    private fun open(requestCode: Int, intent: Intent): PendingIntent =
        PendingIntent.getActivity(context, requestCode, intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)

    private fun post(id: Int, title: String, text: String, tap: PendingIntent) {
        if (!manager.areNotificationsEnabled()) return
        manager.notify(id, Notification.Builder(context, CHANNEL)
            .setSmallIcon(android.R.drawable.stat_sys_download_done)
            .setContentTitle(title)
            .setContentText(text)
            .setContentIntent(tap)
            .setAutoCancel(true)
            .build())
    }
}
