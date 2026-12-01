package io.github.realmrlogan.toybox.ui

import android.app.Activity
import android.app.Dialog
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.view.Gravity
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.LinearLayout
import io.github.realmrlogan.toybox.R
import io.github.realmrlogan.toybox.library.Game
import io.github.realmrlogan.toybox.store.Store

/**
 * "Put away X?" with Put away / Keep it. Android 15+ archives (progress kept); older versions can only
 * remove the game, so there the dialog says "Remove" and that its progress goes too.
 */
object PutAwayDialog {
    fun show(activity: Activity, store: Store, game: Game, fromTidy: Boolean, onDone: () -> Unit) = with(activity) {
        val dialog = Dialog(this)
        val keepsData = store.canArchive
        val verb = if (keepsData) "Put away" else "Remove"
        val card = column(14).apply {
            gravity = Gravity.CENTER_HORIZONTAL
            background = chunky(Palette.WHITE, 34, shadowDp = 6, pressable = false)
            setPadding(dp(22), dp(24), dp(22) + dp(6), dp(22) + dp(6))
            val size = dp(110)
            addView(SquareFrame(context).apply {
                background = chunky(Palette.tileFor(game.packageName), 30, pressable = false)
                setPadding(0, 0, dp(SHADOW_DP), dp(SHADOW_DP))
                rotation = -6f
                fillIcon(this, game, store, size - dp(SHADOW_DP))
            }, LinearLayout.LayoutParams(size, size))
            addView(title("$verb ${game.name}?", 32).apply { gravity = Gravity.CENTER })
            if (fromTidy) addView(text(if (game.listing == null) "It's not in the store any more." else
                "You haven't played it in a while.", 18, color = Palette.TEXT_SOFT).apply { gravity = Gravity.CENTER })
            addView(row(8).apply {
                background = chunky(if (keepsData) Palette.MINT else Palette.PINK, 99, shadowDp = 0, pressable = false)
                setPadding(dp(14), dp(8), dp(14), dp(8))
                addView(icon(if (keepsData) R.drawable.ic_shield else R.drawable.ic_put_away, 18))
                addView(text(if (keepsData) "Your progress stays safe" else "Its progress will be deleted", 15, Fonts.heavy))
            }.lp(LinearLayout.LayoutParams.WRAP_CONTENT))
            addView(column(12).apply {
                addView(pill(verb, R.drawable.ic_put_away, Palette.PURPLE, Palette.WHITE, heightDp = 68, sizeSp = 26) {
                    store.putAway(game.packageName)
                    dialog.dismiss()
                })
                addView(pill("Keep it", null, Palette.WHITE, heightDp = 68, sizeSp = 26) {
                    store.keep(game.packageName)
                    dialog.dismiss()
                })
            }.lp(), LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                topMargin = dp(8)
            })
        }
        dialog.setContentView(FrameLayout(this).apply {
            setPadding(dp(20), dp(20), dp(20), dp(20))
            addView(card, FrameLayout.LayoutParams(minOf(dp(440), resources.displayMetrics.widthPixels - dp(40)),
                ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER))
        })
        dialog.window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
        dialog.window?.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        dialog.setOnDismissListener { onDone() }
        dialog.show()
    }
}
