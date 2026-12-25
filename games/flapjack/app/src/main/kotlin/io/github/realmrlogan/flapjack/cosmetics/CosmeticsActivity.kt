package io.github.realmrlogan.flapjack.cosmetics

import io.github.realmrlogan.flapjack.Slot
import io.github.realmrlogan.flapjack.Cosmetic

import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.text.TextUtils
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.FrameLayout
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import io.github.realmrlogan.flapjack.ButtonStyle
import io.github.realmrlogan.flapjack.Fonts
import io.github.realmrlogan.flapjack.FlapjackActivity
import io.github.realmrlogan.flapjack.Icon
import io.github.realmrlogan.flapjack.Palette
import io.github.realmrlogan.flapjack.dp
import io.github.realmrlogan.flapjack.leadingIcon
import io.github.realmrlogan.flapjack.pill
import io.github.realmrlogan.flapjack.pillBackground

/**
 * Wardrobe: a try-on preview with one big action button, a tab per slot and a scrolling grid of item tiles.
 * Tapping a tile only selects it (the preview tries it on); the action button wears or buys it.
 */
class CosmeticsActivity : FlapjackActivity() {
    private lateinit var shop: Shop
    private lateinit var wallet: CoinBalance
    private lateinit var scene: PreviewScene
    private lateinit var chip: TextView
    private lateinit var name: TextView
    private lateinit var action: Button
    private lateinit var grid: LinearLayout
    private lateinit var scroll: ScrollView
    private val tabs = ArrayList<View>()
    private val icons = ArrayList<SlotIcon>()
    private var tiles = emptyList<ItemTile>()
    private var slot = Slot.BODY
    private lateinit var selected: Cosmetic
    private var cols = 3
    private var actionSp = 24f
    private var perRow = Slot.entries.size
    private var big = false

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        shop = Shop(PrefsProfileStore(this))
        b?.getString(KEY_SLOT)?.let { saved -> Slot.entries.firstOrNull { it.name == saved }?.let { slot = it } }
        selected = b?.getString(KEY_ITEM)?.let { id -> Catalog.all.firstOrNull { it.id == id && it.slot == slot } } ?: shop.equipped(slot)

        val w = resources.configuration.screenWidthDp
        val h = resources.configuration.screenHeightDp
        val landscape = w > h
        big = minOf(w, h) >= 600 // tablet
        // Short landscape (phones): tabs go into the header, no title, tighter gaps, so 2-3 tile rows show.
        val compact = landscape && h < 520
        val side = if (!big) 16 else if (w >= 900) 48 else 32
        val gap = if (big) 24 else if (compact) 8 else 14
        val topPad = if (h >= 600) 28 else if (compact) 8 else 12
        val panelW = if (w >= 1100) 400 else (w * if (compact) 0.3f else 0.35f).toInt()
        val gridW = if (landscape) w - 2 * side - panelW - gap else w - 2 * side
        val tabH = if (big) 60 else if (compact) 52 else 56
        cols = if (compact) compactColumns(gridW, h - topPad - tabH - gap) else tileColumns(gridW)
        if (!compact) perRow = tabsPerRow(gridW) // the header row (compact) always has room for one row
        actionSp = if (big) 32f else 24f

        wallet = CoinBalance(this)
        val header = LinearLayout(this).apply {
            gravity = Gravity.CENTER_VERTICAL
            addView(Button(context).apply {
                text = "Back"; pill(ButtonStyle.SECONDARY, if (big) 24f else 20f); leadingIcon(Icon.BACK, if (big) 28 else 24)
                setOnClickListener { finish() }
            }, LinearLayout.LayoutParams(-2, dp(tabH)))
            if (compact) addView(tabRow(tabH), LinearLayout.LayoutParams(0, dp(tabH), 1f).apply { marginStart = dp(12); marginEnd = dp(12) })
            else addView(TextView(context).apply {
                text = "Cosmetics"; typeface = Fonts.displayBold; textSize = 44f; setTextColor(Palette.WHITE)
                maxLines = 1; setPadding(dp(24), 0, dp(24), 0); gravity = Gravity.CENTER_VERTICAL
                setAutoSizeTextTypeUniformWithConfiguration(24, 44, 2, TypedValue.COMPLEX_UNIT_SP)
                if (w < 600) visibility = View.INVISIBLE // no room next to Back and the coins
            }, LinearLayout.LayoutParams(0, dp(tabH), 1f))
            addView(wallet)
        }

        setContentView(LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Palette.SCREEN)
            setPadding(dp(side), dp(topPad), dp(side), 0)
            addView(header)
            val body = LinearLayout(context).apply { orientation = if (landscape) LinearLayout.HORIZONTAL else LinearLayout.VERTICAL }
            val panel = previewPanel(landscape, compact)
            val right = LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                if (!compact) addView(tabRow(tabH), LinearLayout.LayoutParams(-1, -2))
                scroll = ScrollView(context).apply {
                    isVerticalFadingEdgeEnabled = true // hints that there is more below
                    setFadingEdgeLength(dp(if (compact) 20 else 48))
                    clipToPadding = false
                    setPadding(0, 0, 0, dp(if (compact) 8 else 24))
                    grid = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL; clipChildren = false }
                    addView(grid)
                }
                addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f).apply { if (!compact) topMargin = dp(if (big) 16 else 10) })
            }
            if (landscape) {
                body.addView(panel, LinearLayout.LayoutParams(dp(panelW), -1).apply { bottomMargin = dp(if (big) 32 else if (compact) 8 else 12) })
                body.addView(right, LinearLayout.LayoutParams(0, -1, 1f).apply { marginStart = dp(gap) })
            } else {
                body.addView(panel, LinearLayout.LayoutParams(-1, dp(if (big) 280 else 196)))
                body.addView(right, LinearLayout.LayoutParams(-1, 0, 1f).apply { topMargin = dp(gap) })
            }
            addView(body, LinearLayout.LayoutParams(-1, 0, 1f).apply { topMargin = dp(gap) })
        })
        styleTabs()
        fillGrid()
        refresh()
        // After rotation, bring the selected tile back into view.
        scroll.post { tiles.firstOrNull { it.item.id == selected.id }?.let { scroll.scrollTo(0, (it.parent as View).top) } }
    }

    override fun onSaveInstanceState(out: Bundle) {
        super.onSaveInstanceState(out)
        out.putString(KEY_SLOT, slot.name)
        out.putString(KEY_ITEM, selected.id)
    }

    private fun previewPanel(landscape: Boolean, compact: Boolean): View {
        scene = PreviewScene(this)
        chip = TextView(this).apply {
            text = "Trying on"; typeface = Fonts.bodyHeavy; textSize = if (big) 16f else 13f; setTextColor(Palette.INK)
            background = rounded(Palette.CORAL, 0, dp(999))
            setPadding(dp(12), dp(6), dp(12), dp(6))
        }
        val m = dp(if (big) 20 else 10)
        val sceneBox = FrameLayout(this).apply {
            addView(scene, FrameLayout.LayoutParams(-1, -1))
            addView(chip, FrameLayout.LayoutParams(-2, -2, Gravity.TOP or Gravity.START).apply { setMargins(m, m, 0, 0) })
        }
        val nameSp = if (big) 40 else if (landscape) 24 else 26
        name = TextView(this).apply {
            typeface = Fonts.displayBold; setTextColor(Palette.WHITE); textSize = nameSp.toFloat(); includeFontPadding = false
            maxLines = if (compact) 1 else 2; ellipsize = TextUtils.TruncateAt.END
            if (!landscape) setAutoSizeTextTypeUniformWithConfiguration(16, nameSp, 1, TypedValue.COMPLEX_UNIT_SP)
        }
        action = Button(this).apply {
            maxLines = 1
            setAutoSizeTextTypeUniformWithConfiguration(14, actionSp.toInt(), 1, TypedValue.COMPLEX_UNIT_SP)
            setOnClickListener { act() }
        }
        val pad = dp(if (big) 24 else if (compact) 10 else 14)
        val info = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(pad, pad, pad, pad)
            addView(name, if (landscape) LinearLayout.LayoutParams(-1, -2) else LinearLayout.LayoutParams(-1, 0, 1f))
            addView(action, LinearLayout.LayoutParams(-1, dp(if (big) 80 else if (compact) 56 else if (landscape) 60 else 64))
                .apply { topMargin = dp(if (big) 18 else if (compact) 8 else 10) })
        }
        return LinearLayout(this).apply {
            background = rounded(Palette.PANEL, Palette.LINE, dp(if (big) 32 else 26))
            clipToOutline = true
            if (landscape) {
                orientation = LinearLayout.VERTICAL
                addView(sceneBox, LinearLayout.LayoutParams(-1, 0, 1f))
                addView(info, LinearLayout.LayoutParams(-1, -2))
            } else {
                addView(sceneBox, LinearLayout.LayoutParams(dp(if (big) 260 else 168), -1))
                addView(info, LinearLayout.LayoutParams(0, -1, 1f))
            }
        }
    }

    /** Equal-width picture buttons, [tabsPerRow] to a row: every tab always shows, no scrolling. */
    private fun tabRow(tabH: Int): View {
        val rows = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        for (chunk in Slot.entries.chunked(perRow)) {
            val row = LinearLayout(this)
            for ((i, s) in chunk.withIndex()) {
                val icon = SlotIcon(dp(36))
                icons += icon
                val tab = ImageButton(this).apply {
                    setImageDrawable(icon); scaleType = ImageView.ScaleType.CENTER; contentDescription = s.title; stateListAnimator = null
                    setOnClickListener { pickSlot(s) }
                }
                tabs += tab
                row.addView(tab, LinearLayout.LayoutParams(0, dp(tabH), 1f).apply { if (i > 0) marginStart = dp(TAB_GAP_DP) })
            }
            rows.addView(row, LinearLayout.LayoutParams(-1, -2).apply { if (rows.childCount > 0) topMargin = dp(TAB_GAP_DP) })
        }
        return rows
    }

    private fun styleTabs() {
        for (s in Slot.entries) {
            val on = s == slot
            val style = if (on) ButtonStyle.TAB_ON else ButtonStyle.TAB_OFF
            val tab = tabs[s.ordinal]
            tab.background = pillBackground(style)
            tab.isSelected = on // TalkBack says "selected"
        }
    }

    /** Rebuilds the tiles for the current slot, in rows of [cols]. */
    private fun fillGrid() {
        grid.removeAllViews()
        tiles = Catalog.all.filter { it.slot == slot }.map { c -> ItemTile(this, c, shop::equipped).apply { setOnClickListener { pick(c) } } }
        for (rowTiles in tiles.chunked(cols)) {
            val row = LinearLayout(this).apply { clipChildren = false }
            for (t in rowTiles) row.addView(t, LinearLayout.LayoutParams(0, -2, 1f))
            repeat(cols - rowTiles.size) { row.addView(View(this), LinearLayout.LayoutParams(0, 0, 1f)) } // keep the column width
            grid.addView(row, LinearLayout.LayoutParams(-1, -2))
        }
        scroll.scrollTo(0, 0)
    }

    private fun stateOf(c: Cosmetic) = wardrobeAction(shop.isEquipped(c), shop.owns(c), shop.coins, c.price)

    /** Brings coins, preview, button and tiles in line with the shop and the selection. */
    private fun refresh() {
        wallet.show(shop.coins, shop.equipped(Slot.COIN))
        val body = shop.equipped(Slot.BODY)
        for (s in Slot.entries) icons[s.ordinal].show(shop.equipped(s), body) // tabs show what's worn
        scene.show { s -> if (s == selected.slot) selected else shop.equipped(s) }
        val state = stateOf(selected)
        chip.visibility = if (state == WardrobeAction.WEARING) View.INVISIBLE else View.VISIBLE
        name.text = selected.name
        val price = selected.price
        val (label, style) = when (state) {
            WardrobeAction.WEARING -> "Wearing" to ButtonStyle.EQUIPPED
            WardrobeAction.WEAR -> "Wear" to ButtonStyle.PRIMARY
            WardrobeAction.BUY -> "Buy $price" to ButtonStyle.PRIMARY
            WardrobeAction.LOCKED -> "$price" to ButtonStyle.LOCKED
        }
        action.text = label
        action.contentDescription = when (state) {
            WardrobeAction.BUY -> "Buy for $price coins"
            WardrobeAction.LOCKED -> "$price coins, locked"
            else -> null // the text says it
        }
        action.pill(style, actionSp)
        action.setPadding(dp(12), 0, dp(12), action.paddingBottom)
        action.leadingIcon(when (state) {
            WardrobeAction.BUY -> Icon.COIN
            WardrobeAction.LOCKED -> Icon.LOCK
            else -> null
        }, if (big) 34 else 26)
        action.isEnabled = state == WardrobeAction.WEAR || state == WardrobeAction.BUY
        for (t in tiles) t.bind(t.item.id == selected.id, stateOf(t.item))
    }

    private fun pick(c: Cosmetic) {
        selected = c
        refresh()
    }

    private fun pickSlot(s: Slot) {
        if (s == slot) return
        slot = s
        selected = shop.equipped(s)
        styleTabs()
        fillGrid()
        refresh()
    }

    private fun act() {
        when (stateOf(selected)) {
            WardrobeAction.WEAR -> shop.equip(selected)
            WardrobeAction.BUY -> shop.buy(selected)
            else -> return
        }
        refresh()
    }

    private fun rounded(fill: Int, stroke: Int, radius: Int) = GradientDrawable().apply {
        cornerRadius = radius.toFloat(); setColor(fill); if (stroke != 0) setStroke(dp(2), stroke)
    }

    private companion object {
        const val KEY_SLOT = "slot"
        const val KEY_ITEM = "item"
    }
}
