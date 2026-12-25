package io.github.realmrlogan.gamekit

import android.content.Context
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import android.graphics.drawable.LayerDrawable
import android.graphics.drawable.StateListDrawable
import android.widget.Button

/** A face on a solid [lip] px high; the face drops onto the lip while pressed. Both are made twice, once per state. */
fun onALip(lip: Int, base: () -> Drawable, face: () -> Drawable): Drawable {
    fun layered(pressed: Boolean) = LayerDrawable(arrayOf(base(), face())).apply {
        setLayerInset(0, 0, lip, 0, 0)
        if (pressed) setLayerInset(1, 0, lip, 0, 0) else setLayerInset(1, 0, 0, 0, lip)
    }
    return StateListDrawable().apply {
        addState(intArrayOf(android.R.attr.state_pressed), layered(pressed = true))
        addState(intArrayOf(), layered(pressed = false))
    }
}

/** An unpainted button in the game's own [font]; give it a look with [dress]. [says] is for screen readers when there's no label. */
fun gameButton(c: Context, label: String, font: Typeface, says: String, textSp: Float, onClick: () -> Unit) = Button(c).apply {
    stateListAnimator = null // drop Material's elevation shadow
    minWidth = 0; minimumWidth = 0
    isAllCaps = false
    typeface = font
    textSize = textSp
    text = label
    contentDescription = says
    val side = when { label.isEmpty() -> 14; textSp < 16f -> 14; else -> 22 }
    maxLines = 1
    setPadding(c.dp(side), 0, c.dp(side), c.dp(5))
    setOnClickListener { onClick() }
}

fun Button.dress(back: Drawable, textColor: Int, icon: Drawable?) {
    background = back
    setTextColor(textColor)
    setCompoundDrawablesRelative(icon, null, null, null)
    compoundDrawablePadding = if (text.isEmpty()) 0 else context.dp(10)
}
