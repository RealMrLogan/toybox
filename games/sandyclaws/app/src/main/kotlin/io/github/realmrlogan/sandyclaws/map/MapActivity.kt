package io.github.realmrlogan.sandyclaws.map

import android.app.Activity
import android.content.Intent
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.widget.Button
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import io.github.realmrlogan.sandyclaws.Beach
import io.github.realmrlogan.sandyclaws.Fonts
import io.github.realmrlogan.sandyclaws.Icon
import io.github.realmrlogan.sandyclaws.Palette
import io.github.realmrlogan.sandyclaws.R
import io.github.realmrlogan.gamekit.dp
import io.github.realmrlogan.gamekit.exitToToybox
import io.github.realmrlogan.gamekit.goFullscreen
import io.github.realmrlogan.sandyclaws.look
import io.github.realmrlogan.sandyclaws.play.PlayActivity
import io.github.realmrlogan.sandyclaws.progress.LevelId
import io.github.realmrlogan.sandyclaws.progress.PrefsProfileStore
import io.github.realmrlogan.sandyclaws.progress.Progress
import io.github.realmrlogan.sandyclaws.progress.WINS_TO_MOVE_ON
import io.github.realmrlogan.sandyclaws.roundButton
import io.github.realmrlogan.gamekit.showIf

/** The first screen: straight to the beach, with the next level one tap away. */
class MapActivity : Activity() {
    private lateinit var progress: Progress
    private lateinit var map: MapView
    private lateinit var back: Button
    private lateinit var on: Button
    private lateinit var needed: TextView
    private lateinit var total: TextView
    private lateinit var mute: Button
    private val buttonDp by lazy { if (resources.configuration.smallestScreenWidthDp >= 600) 72 else 56 } // smaller on a phone, to clear the stones
    private var beach = 0
    private var leaving = false // a double tap would otherwise open two levels

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        Fonts.load(assets)
        beach = b?.getInt("beach") ?: furthestBeach()
        map = MapView(this, ::play)
        back = button("Beach before", Icon.BACK) { beach--; refresh() }
        on = button("Next beach", Icon.NEXT) { beach++; refresh() }
        needed = label()
        total = label().apply { withPicture(R.drawable.starfish) }
        mute = button("", Icon.SOUND_ON) { progress.mute(!progress.muted); refresh() }

        val beaches = LinearLayout(this).apply {
            gravity = Gravity.CENTER_VERTICAL
            addView(back); addView(on); addView(needed)
        }
        val mine = LinearLayout(this).apply {
            gravity = Gravity.CENTER_VERTICAL
            addView(total)
            addView(button("Presents", Icon.GIFT) { leaveFor(Intent(this@MapActivity, RewardsActivity::class.java)) })
            addView(mute)
            addView(button("Exit to Toybox", Icon.EXIT) { exitToToybox() })
        }
        setContentView(FrameLayout(this).apply {
            addView(map)
            addView(beaches, corner(Gravity.START))
            addView(mine, corner(Gravity.END))
        })
    }

    private fun corner(side: Int) = FrameLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT, Gravity.TOP or side).apply { setMargins(dp(8), dp(8), dp(8), 0) }

    private fun button(says: String, icon: Icon, onClick: () -> Unit) = roundButton(this, buttonDp, says, icon, onClick).apply {
        layoutParams = LinearLayout.LayoutParams(dp(buttonDp), dp(buttonDp)).apply { setMargins(dp(8), dp(8), dp(8), dp(8)) }
    }

    private fun label() = TextView(this).apply {
        typeface = Fonts.display; textSize = 32f; setTextColor(Palette.INK); setPadding(dp(12), dp(4), dp(16), dp(4))
        // A plate of its own: the boats and waves behind would muddle it.
        background = GradientDrawable().apply { setColor(Palette.PAPER); cornerRadius = dp(28).toFloat() }
    }

    private fun TextView.withPicture(id: Int) {
        val pic = getDrawable(id) ?: return
        pic.setBounds(0, 0, context.dp(48), context.dp(48))
        setCompoundDrawablesRelative(pic, null, null, null)
    }

    private fun furthestBeach() = Progress(PrefsProfileStore(this), Beach.entries.size).let { p -> Beach.entries.indices.last(p::isOpen) }

    private fun refresh() {
        val now = Beach.entries[beach]
        map.show(now, progress)
        map.contentDescription = now.says
        back.showIf(beach > 0)
        on.showIf(beach < Beach.entries.lastIndex)
        // Beside the arrow to a closed beach: how many of the wins it needs are in.
        val closed = beach < Beach.entries.lastIndex && !progress.isOpen(beach + 1)
        needed.showIf(closed)
        needed.text = getString(R.string.wins_of, progress.wins(beach), WINS_TO_MOVE_ON)
        on.look(Icon.NEXT, buttonDp, if (closed) Palette.LOCKED else Palette.SUN)
        total.text = "${progress.starfish}"
        total.contentDescription = resources.getQuantityString(R.plurals.starfish, progress.starfish, progress.starfish)
        mute.look(if (progress.muted) Icon.SOUND_OFF else Icon.SOUND_ON, buttonDp, Palette.SUN)
        mute.contentDescription = if (progress.muted) "Turn sound on" else "Turn sound off"
    }

    private fun play(level: LevelId) = leaveFor(PlayActivity.intent(this, level))

    private fun leaveFor(screen: Intent) {
        if (leaving) return
        leaving = true
        startActivity(screen)
    }

    override fun onResume() {
        super.onResume()
        leaving = false
        progress = Progress(PrefsProfileStore(this), Beach.entries.size) // a level or a present may have changed it
        refresh()
    }

    override fun onSaveInstanceState(out: Bundle) {
        super.onSaveInstanceState(out)
        out.putInt("beach", beach)
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) goFullscreen()
    }
}
