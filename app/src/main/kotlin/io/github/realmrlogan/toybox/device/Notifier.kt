package io.github.realmrlogan.toybox.device

import android.app.Activity
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent

/** Short, kid-readable notifications. Tapping one opens [screen] with the extras below, or Android's confirm dialog. */
class Notifier(private val context: Context, private val screen: Class<out Activity>) {
    companion object {
        const val EXTRA_OPEN = "io.github.realmrlogan.toybox.OPEN"
        const val OPEN_GET_GAMES = "get"
        const val OPEN_TIDY = "tidy"
        const val EXTRA_PACKAGE = "io.github.realmrlogan.toybox.NOTIFIED_PACKAGE"
        private const val CHANNEL = "games"
        private const val ID_NEW = 1
        private const val ID_TIDY = 2
    }

    private val manager = context.getSystemService(NotificationManager::class.java)

    init {
        manager.createNotificationChannel(NotificationChannel(CHANNEL, "Games", NotificationManager.IMPORTANCE_DEFAULT))
    }

    fun newGames(names: List<String>) {
        val title = if (names.size == 1) "New game: ${names[0]}" else "${names.size} new games!"
        post(ID_NEW, title, "Tap to have a look", open(OPEN_GET_GAMES, null))
    }

    fun tidy(pkg: String, name: String) =
        post(ID_TIDY, "Put away $name?", "You haven't played it in a while", open(OPEN_TIDY, pkg))

    /** Android needs a tap to finish installing or updating [name]. */
    fun confirm(pkg: String, name: String, confirm: Intent) {
        val tap = PendingIntent.getActivity(context, pkg.hashCode(), confirm.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        post(confirmId(pkg), "$name is ready", "Tap to finish", tap)
    }

    fun clearConfirm(pkg: String) = manager.cancel(confirmId(pkg))

    private fun confirmId(pkg: String) = 1000 + (pkg.hashCode() and 0xFFFF)

    private fun open(what: String, pkg: String?): PendingIntent {
        val intent = Intent(context, screen).putExtra(EXTRA_OPEN, what).putExtra(EXTRA_PACKAGE, pkg)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        return PendingIntent.getActivity(context, what.hashCode(), intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    }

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
