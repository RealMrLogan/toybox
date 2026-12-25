package io.github.realmrlogan.toybox.ui

import android.app.Activity
import android.app.Dialog
import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Switch
import io.github.realmrlogan.toybox.R
import io.github.realmrlogan.toybox.library.Game
import io.github.realmrlogan.toybox.store.Store

/**
 * "Remove X?" with a switch to keep its save data, which is on until the player turns it off. A game too old to hand
 * its save over on an Android that can't archive has no switch: the dialog says that its progress goes.
 */
object RemoveDialog {
    /** [suggested] when the store brought it up, rather than the player. */
    fun show(activity: Activity, store: Store, game: Game, suggested: Boolean, onDone: () -> Unit) = with(activity) {
        val dialog = Dialog(this)
        val card = dialogCard(game, "Remove ${game.name}?")
        if (suggested) card.addView(prose(if (game.listing == null) "It's not in the store any more." else "You haven't played it in a while."))

        val canKeep = store.canKeepSave(game)
        var keep = canKeep
        val remove = FrameLayout(this)
        fun showRemove() {
            remove.removeAllViews()
            remove.addView(button("Remove", R.drawable.ic_trash, if (keep) ButtonStyle.MAIN else ButtonStyle.DANGER, 56) {
                store.putAway(game.packageName, keep)
                dialog.dismiss()
            })
        }
        showRemove()
        card.addView(if (canKeep) keepSwitch { keep = it; showRemove() } else warning("Your progress in this game will be deleted."))
        card.addView(column(10,
            remove.lp(),
            button("Keep it", heightDp = 56) {
                store.keep(game.packageName)
                dialog.dismiss()
            }.lp()))
        dialog.setOnDismissListener { onDone() }
        dialog.showCard(card)
    }

    private fun Context.keepSwitch(onChange: (Boolean) -> Unit): View {
        val note = prose("", 14)
        val switch = Switch(this).apply {
            isChecked = true
            isClickable = false // the whole row is the button
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
            val states = arrayOf(intArrayOf(android.R.attr.state_checked), intArrayOf())
            thumbTintList = ColorStateList(states, intArrayOf(Palette.GOOD, Palette.TEXT_SOFT))
            trackTintList = ColorStateList(states, intArrayOf(Palette.GOOD, Palette.TEXT_SOFT))
        }
        return row(12, icon(R.drawable.ic_shield, 24),
            column(5, text("Keep save data", 16, Fonts.medium), note).lp(0, weight = 1f), switch).apply {
            background = pressable(Palette.RAISED, 14)
            setPadding(dp(14), dp(12), dp(14), dp(12))
            minimumHeight = dp(64)
            fun say() {
                note.text = if (switch.isChecked) "Your progress comes back when you get the game again." else
                    "Your progress will be deleted for good."
                note.setTextColor(if (switch.isChecked) Palette.TEXT_SOFT else Palette.DANGER)
                contentDescription = "Keep save data"
                stateDescription = (if (switch.isChecked) "On. " else "Off. ") + note.text
            }
            say()
            setOnClickListener {
                switch.toggle()
                say()
                onChange(switch.isChecked)
            }
        }
    }
}

/** "Clear save data?" with Clear / Keep it. There is no way back, so it never happens without this. */
object ClearSaveDialog {
    fun show(activity: Activity, store: Store, game: Game) = with(activity) {
        val dialog = Dialog(this)
        val card = dialogCard(game, "Clear save data for ${game.name}?")
        card.addView(warning("All progress in this game will be deleted for good." +
            if (game.installed?.archived == true) " The game is removed too." else ""))
        card.addView(column(10,
            button("Clear save data", R.drawable.ic_trash, ButtonStyle.DANGER, 56) {
                store.clearSave(game.packageName)
                dialog.dismiss()
            }.lp(),
            button("Keep it", heightDp = 56) { dialog.dismiss() }.lp()))
        dialog.showCard(card)
    }
}

private fun Context.dialogCard(game: Game, question: String) = column(18).apply {
    background = surface(Palette.SURFACE, 28, Palette.LINE)
    setPadding(dp(22), dp(22), dp(22), dp(22))
    addView(row(16, GameIcon(context, game, dp(72)), title(question, 22).lp(0, weight = 1f)))
}

private fun Context.warning(words: String) = row(12).apply {
    background = surface(Palette.DANGER_FILL, 14)
    setPadding(dp(14), dp(12), dp(14), dp(12))
    addView(icon(R.drawable.ic_trash, 22, Palette.DANGER))
    addView(prose(words, 15, Palette.TEXT).lp(0, weight = 1f))
}

private fun Dialog.showCard(card: LinearLayout) = with(context) {
    setContentView(ScrollView(this).apply {
        addView(FrameLayout(context).apply {
            setPadding(dp(20), dp(20), dp(20), dp(20))
            addView(card, FrameLayout.LayoutParams(minOf(dp(420), resources.displayMetrics.widthPixels - dp(40)),
                ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER))
        })
    })
    window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
    window?.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
    show()
}
