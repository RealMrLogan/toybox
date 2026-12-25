package io.github.realmrlogan.sandyclaws.map

import android.app.Activity
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.LinearLayout
import io.github.realmrlogan.sandyclaws.Beach
import io.github.realmrlogan.sandyclaws.Fonts
import io.github.realmrlogan.sandyclaws.Icon
import io.github.realmrlogan.sandyclaws.Palette
import io.github.realmrlogan.sandyclaws.R
import io.github.realmrlogan.gamekit.dp
import io.github.realmrlogan.gamekit.goFullscreen
import io.github.realmrlogan.sandyclaws.picture
import io.github.realmrlogan.sandyclaws.play.pictureId
import io.github.realmrlogan.sandyclaws.progress.PrefsProfileStore
import io.github.realmrlogan.sandyclaws.progress.Progress
import io.github.realmrlogan.sandyclaws.progress.Reward
import io.github.realmrlogan.sandyclaws.roundButton

private const val BACK = 72 // dp

/** The presents: tap one that is earned to wear it, tap it again to take it off. */
class RewardsActivity : Activity() {
    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        Fonts.load(assets)
        val progress = Progress(PrefsProfileStore(this), Beach.entries.size)
        val starfish = resources.picture(R.drawable.starfish)
        val crab = resources.picture(R.drawable.crab)
        val tiles = Reward.entries.map { r ->
            RewardView(this, resources.picture(r.pictureId()), crab.takeIf { r.slot == Reward.Slot.HAT }, starfish, r.starfishNeeded, says(r.slot))
        }
        fun refresh() = tiles.forEachIndexed { i, tile ->
            val r = Reward.entries[i]
            tile.show(progress.owns(r), progress.worn(r.slot) == r)
        }
        tiles.forEachIndexed { i, tile -> tile.setOnClickListener { if (progress.toggle(Reward.entries[i])) refresh() } }
        refresh()

        // A row for each kind, each in the order they are earned.
        val rows = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            for (slot in Reward.Slot.entries) addView(LinearLayout(context).apply {
                gravity = Gravity.CENTER
                tiles.filterIndexed { i, _ -> Reward.entries[i].slot == slot }.forEach { tile ->
                    addView(tile, LinearLayout.LayoutParams(0, -1, 1f).apply { setMargins(dp(8), dp(8), dp(8), dp(8)) })
                }
            }, LinearLayout.LayoutParams(-1, 0, 1f))
        }
        setContentView(FrameLayout(this).apply {
            setBackgroundColor(Palette.SKY)
            addView(rows, FrameLayout.LayoutParams(-1, -1).apply { setMargins(dp(BACK + 24), dp(8), dp(BACK + 24), dp(8)) })
            addView(roundButton(context, BACK, "Back", Icon.BACK) { finish() },
                FrameLayout.LayoutParams(dp(BACK), dp(BACK), Gravity.TOP or Gravity.START).apply { setMargins(dp(16), dp(16), 0, 0) })
        })
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) goFullscreen()
    }
}

private fun says(slot: Reward.Slot) = when (slot) {
    Reward.Slot.SLINGSHOT -> "Slingshot"
    Reward.Slot.HAT -> "Crab hat"
    Reward.Slot.TRAIL -> "Shell trail"
}

/** One present on a card. Not earned yet: a shadow, and the starfish it needs. Worn: a yellow card. */
class RewardView(c: Context, private val pic: Bitmap, private val under: Bitmap?, private val starfish: Bitmap, private val needs: Int, private val says: String) : View(c) {
    private val pics = Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG)
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    private val edge = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; color = Palette.INK; strokeWidth = c.dp(4).toFloat() }
    private val text = Paint(Paint.ANTI_ALIAS_FLAG).apply { typeface = Fonts.display; color = Palette.INK }
    private val m = Matrix()
    private var owned = false

    fun show(owned: Boolean, worn: Boolean) {
        this.owned = owned
        fill.color = if (worn) Palette.SUN else Palette.PAPER
        contentDescription = if (owned) says else "$says, needs $needs starfish"
        isSelected = worn
        isEnabled = owned
        invalidate()
    }

    override fun onDraw(c: Canvas) {
        val in2 = edge.strokeWidth / 2
        val round = height * 0.1f
        c.drawRoundRect(in2, in2, width - in2, height - in2, round, round, fill)
        c.drawRoundRect(in2, in2, width - in2, height - in2, round, round, edge)
        val room = minOf(width * 0.8f / pic.width, height * 0.8f / pic.height, 2.5f) // a trail's mark is tiny, and blurs if blown up
        pics.alpha = if (owned) 255 else 60
        if (under != null) sprite(c, under, width / 2f, height * 0.45f, room)
        sprite(c, pic, width / 2f, height * 0.45f + if (under != null) 0f else height * 0.04f, room)
        pics.alpha = 255
        if (owned) return
        text.textSize = minOf(height * 0.2f, width * 0.27f) // seven narrow cards share a row
        val star = text.textSize * 1.3f
        val left = (width - star - text.measureText("$needs")) / 2
        sprite(c, starfish, left + star / 2, height * 0.83f, star / starfish.width)
        c.drawText("$needs", left + star, height * 0.9f, text)
    }

    private fun sprite(c: Canvas, pic: Bitmap, x: Float, y: Float, k: Float) {
        m.setTranslate(-pic.width / 2f, -pic.height / 2f)
        m.postScale(k, k)
        m.postTranslate(x, y)
        c.drawBitmap(pic, m, pics)
    }
}
