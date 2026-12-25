package io.github.realmrlogan.toybox.ui

import android.app.Activity
import android.app.Dialog
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.view.Gravity
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ScrollView
import io.github.realmrlogan.toybox.R
import io.github.realmrlogan.toybox.library.Game
import io.github.realmrlogan.toybox.store.Store

/**
 * "Remove X?" with Remove / Keep it. Android 15+ archives the game, which keeps its progress; older versions delete the
 * progress too, and the dialog says which.
 */
object RemoveDialog {
    /** [suggested] when the store brought it up, rather than the player. */
    fun show(activity: Activity, store: Store, game: Game, suggested: Boolean, onDone: () -> Unit) = with(activity) {
        val dialog = Dialog(this)
        val keepsData = store.canArchive
        val card = column(18).apply {
            background = surface(Palette.SURFACE, 28, Palette.LINE)
            setPadding(dp(22), dp(22), dp(22), dp(22))
            addView(row(16, GameIcon(context, game, dp(72)), title("Remove ${game.name}?", 22).lp(0, weight = 1f)))
            if (suggested) addView(prose(if (game.listing == null) "It's not in the store any more." else "You haven't played it in a while."))
            addView(row(12).apply {
                val ink = if (keepsData) Palette.GOOD else Palette.DANGER
                background = surface(if (keepsData) Palette.RAISED else Palette.DANGER_FILL, 14)
                setPadding(dp(14), dp(12), dp(14), dp(12))
                addView(icon(if (keepsData) R.drawable.ic_shield else R.drawable.ic_trash, 22, ink))
                addView(prose(if (keepsData) "Your progress is kept. You can bring the game back any time." else
                    "Your progress in this game will be deleted.", 15, Palette.TEXT).lp(0, weight = 1f))
            })
            addView(column(10,
                button("Remove", R.drawable.ic_trash, if (keepsData) ButtonStyle.MAIN else ButtonStyle.DANGER, 56) {
                    store.putAway(game.packageName)
                    dialog.dismiss()
                }.lp(),
                button("Keep it", heightDp = 56) {
                    store.keep(game.packageName)
                    dialog.dismiss()
                }.lp()))
        }
        dialog.setContentView(ScrollView(this).apply {
            addView(FrameLayout(context).apply {
                setPadding(dp(20), dp(20), dp(20), dp(20))
                addView(card, FrameLayout.LayoutParams(minOf(dp(420), resources.displayMetrics.widthPixels - dp(40)),
                    ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER))
            })
        })
        dialog.window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
        dialog.window?.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        dialog.setOnDismissListener { onDone() }
        dialog.show()
    }
}
