package io.github.realmrlogan.sandyclaws.play

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.Gravity
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.widget.Button
import android.widget.FrameLayout
import android.widget.LinearLayout
import io.github.realmrlogan.gamekit.paintsEverything
import io.github.realmrlogan.sandyclaws.Beach
import io.github.realmrlogan.sandyclaws.Fonts
import io.github.realmrlogan.sandyclaws.Icon
import io.github.realmrlogan.sandyclaws.Sound
import io.github.realmrlogan.sandyclaws.Sounds
import io.github.realmrlogan.gamekit.dp
import io.github.realmrlogan.gamekit.goFullscreen
import io.github.realmrlogan.sandyclaws.level
import io.github.realmrlogan.sandyclaws.map.RewardsActivity
import io.github.realmrlogan.sandyclaws.picture
import io.github.realmrlogan.sandyclaws.progress.LevelId
import io.github.realmrlogan.sandyclaws.progress.PrefsProfileStore
import io.github.realmrlogan.sandyclaws.progress.Progress
import io.github.realmrlogan.sandyclaws.progress.Reward
import io.github.realmrlogan.sandyclaws.roundButton
import io.github.realmrlogan.gamekit.showIf

private const val SMALL = 72 // dp
private const val BIG = 112
private const val BEACH = "beach"
private const val NUMBER = "number"

/** Plays one level, then the next ones for as long as the player likes. */
class PlayActivity : Activity() {
    private lateinit var progress: Progress
    private lateinit var sounds: Sounds
    private lateinit var view: PlayView
    private lateinit var results: LinearLayout
    private lateinit var again: Button
    private lateinit var next: Button
    private lateinit var skip: Button
    private lateinit var gift: Button
    private lateinit var at: LevelId

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        paintsEverything()
        Fonts.load(assets)
        progress = Progress(PrefsProfileStore(this), Beach.entries.size)
        sounds = Sounds(this, progress.muted)
        at = levelFrom(b) ?: levelFrom(intent.extras) ?: LevelId(0, 0)
        val sprites = Sprites(resources, progress.worn(Reward.Slot.SLINGSHOT), progress.worn(Reward.Slot.HAT), progress.worn(Reward.Slot.TRAIL))
        view = PlayView(this, sprites, resources.picture(Beach.entries[at.beach].scene), sounds::play, ::onPhase)

        val bar = LinearLayout(this).apply {
            addView(button(SMALL, "Map", Icon.MAP) { finish() })
            addView(button(SMALL, "Start again", Icon.AGAIN) { open(at) })
        }
        again = button(BIG, "Try again", Icon.AGAIN) { open(at) }
        gift = button(BIG, "New present", Icon.GIFT) { startActivity(Intent(this, RewardsActivity::class.java)); finish() }
        skip = button(BIG, "Skip this level", Icon.SKIP) { if (progress.skip(at)) goOn() }
        next = button(BIG, "Next level", Icon.NEXT) { goOn() }
        results = LinearLayout(this).apply { for (x in listOf(again, gift, skip, next)) addView(x) }
        setContentView(FrameLayout(this).apply {
            addView(view)
            addView(bar, FrameLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT, Gravity.TOP or Gravity.START).apply { setMargins(dp(8), dp(8), 0, 0) })
            addView(results, FrameLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT, Gravity.CENTER_HORIZONTAL or Gravity.CENTER_VERTICAL).apply { topMargin = dp(48) })
        })
        open(at)
    }

    private fun button(sizeDp: Int, says: String, icon: Icon, onClick: () -> Unit) = roundButton(this, sizeDp, says, icon, onClick).apply {
        layoutParams = LinearLayout.LayoutParams(dp(sizeDp), dp(sizeDp)).apply { setMargins(dp(8), dp(8), dp(8), dp(8)) }
    }

    private fun open(level: LevelId) {
        at = level
        view.start(assets.level(level), progress.failedTries(level))
    }

    /** The next level on this beach, or back to the map when the beach is done. */
    private fun goOn() {
        val to = progress.next(at)
        if (to == null || to.beach != at.beach) finish() else open(to)
    }

    private fun onPhase(play: Play) {
        var rewards = emptyList<Reward>()
        when (play.phase) {
            Phase.WON -> {
                rewards = progress.win(at, spare = play.throwsLeft > 0, gold = play.gotStar)
                sounds.play(Sound.WIN)
            }
            Phase.LOST -> { progress.fail(at); sounds.play(Sound.AGAIN) }
            else -> {}
        }
        val won = play.phase == Phase.WON
        results.showIf(won || play.phase == Phase.LOST)
        gift.showIf(rewards.isNotEmpty())
        next.showIf(won)
        skip.showIf(!won && progress.canSkip(at))
    }

    override fun onSaveInstanceState(out: Bundle) {
        super.onSaveInstanceState(out)
        out.putInt(BEACH, at.beach); out.putInt(NUMBER, at.number)
    }

    override fun onDestroy() {
        sounds.release()
        super.onDestroy()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) goFullscreen()
    }

    companion object {
        fun intent(c: Context, level: LevelId): Intent =
            Intent(c, PlayActivity::class.java).putExtra(BEACH, level.beach).putExtra(NUMBER, level.number)

        private fun levelFrom(b: Bundle?) = b?.takeIf { it.containsKey(BEACH) }?.let { LevelId(it.getInt(BEACH), it.getInt(NUMBER)) }
    }
}
