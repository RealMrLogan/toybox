package io.github.realmrlogan.tanglewick.screens

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.view.View
import android.view.accessibility.AccessibilityNodeInfo
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import io.github.realmrlogan.gamekit.dp
import io.github.realmrlogan.gamekit.showIf
import io.github.realmrlogan.tanglewick.play.Item
import io.github.realmrlogan.tanglewick.play.Progress
import io.github.realmrlogan.tanglewick.play.Slot
import io.github.realmrlogan.tanglewick.play.Wardrobe
import io.github.realmrlogan.tanglewick.scene.Dress
import io.github.realmrlogan.tanglewick.scene.Sprite

/** The picture that stands for an item on its shelf. */
fun pictureOf(i: Item): Sprite = when {
    i.id == "none" -> Ui.atlas["hanger"]
    i.slot == Slot.FOLK -> Ui.atlas["folk/${i.id}/down"]
    i.slot == Slot.HAT -> Ui.atlas["hat/${i.id}/down"]
    i.slot == Slot.OUTFIT -> Ui.atlas["body/${i.id}/down0"]
    i.slot == Slot.BACK -> Ui.atlas["back/${i.id}/up0"]
    i.slot == Slot.LIGHT -> Ui.atlas["light/${i.id}"]
    i.slot == Slot.FRIEND -> Ui.atlas["friend/${i.id}"]
    else -> Ui.atlas["step/${i.id}"]
}

/** Wick on the left in what is being tried on, and shelves of things on the right. Tapping puts on what is owned and tries on what isn't. */
@SuppressLint("ViewConstructor")
class WardrobeView(context: Context, private val progress: Progress, private val sounds: Sounds, onBack: () -> Unit, private val onWear: () -> Unit) : LinearLayout(context) {
    private var slot = Slot.FOLK
    private var trying: Item? = null
    private val stand = Stand(context)
    private val name = label(context, "", if (Ui.roomy) 28f else 20f, CREAM)
    private val note = label(context, "", if (Ui.roomy) 20f else 14f, 0xFFD8C8F0.toInt())
    private val act = pixelButton(context, "", Look.GOLD, "coin0") { buy() }
    private val purse: TextView = label(context, "", if (Ui.roomy) 28f else 21f, CREAM).apply { setCompoundDrawables(SpriteDrawable(Ui.atlas["coin0"]), null, null, null); compoundDrawablePadding = context.dp(6) }
    private val tabs: List<Button> = Slot.entries.map { s -> pixelButton(context, "", Look.PLUM, ICONS[s.ordinal], says = s.title) { sounds.tap(); open(s) } }
    private val shelf = LinearLayout(context).apply { orientation = VERTICAL }
    private val scroll = ScrollView(context).apply { isVerticalScrollBarEnabled = false; addView(shelf) }
    private var cells = emptyList<Cell>()

    init {
        background = FrameDrawable("dark"); isClickable = true
        val pad = context.dp(if (Ui.roomy) 18 else 9); setPadding(pad, pad, pad, pad)
        val buttonH = context.dp(if (Ui.roomy) 64 else 48)
        addView(LinearLayout(context).apply {
            orientation = VERTICAL; gravity = android.view.Gravity.CENTER_HORIZONTAL
            addView(LinearLayout(context).apply {
                gravity = android.view.Gravity.CENTER_VERTICAL
                addView(pixelButton(context, "Back", Look.PLUM, "back") { sounds.tap(); onBack() }, LayoutParams(LayoutParams.WRAP_CONTENT, buttonH))
                addView(View(context), LayoutParams(0, 1, 1f)); addView(purse)
            }, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))
            addView(stand, LayoutParams(LayoutParams.MATCH_PARENT, 0, 1f)); addView(name); addView(note, LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT).apply { topMargin = context.dp(3); bottomMargin = context.dp(4) })
            addView(act, LayoutParams(LayoutParams.WRAP_CONTENT, buttonH))
        }, LayoutParams(0, LayoutParams.MATCH_PARENT, 0.36f).apply { marginEnd = pad })
        addView(LinearLayout(context).apply {
            orientation = VERTICAL
            addView(LinearLayout(context).apply { for (t in tabs) addView(t, LayoutParams(0, buttonH, 1f).apply { marginEnd = context.dp(4) }) })
            addView(scroll, LayoutParams(LayoutParams.MATCH_PARENT, 0, 1f).apply { topMargin = context.dp(8) })
        }, LayoutParams(0, LayoutParams.MATCH_PARENT, 0.64f))
    }

    fun open(s: Slot = slot) {
        slot = s; trying = null
        tabs.forEachIndexed { i, b -> b.dress(if (i == s.ordinal) Look.GOLD else Look.PLUM, ICONS[i]) }
        shelf.removeAllViews()
        cells = Wardrobe.of(s).map { Cell(context, it) }
        val n = if (resources.configuration.screenWidthDp >= 740) 6 else 5
        for (line in cells.chunked(n)) shelf.addView(LinearLayout(context).apply {
            for (c in line) addView(c, LayoutParams(0, context.dp(if (Ui.roomy) 118 else 84), 1f).apply { setMargins(0, 0, context.dp(4), context.dp(4)) })
            repeat(n - line.size) { addView(View(context), LayoutParams(0, 1, 1f).apply { marginEnd = context.dp(4) }) }
        })
        scroll.scrollTo(0, 0); fill()
    }

    private fun pick(i: Item) {
        if (progress.owns(i)) { trying = null; progress.wear(i); onWear() } else trying = i
        sounds.tap(); fill()
    }

    private fun buy() {
        val i = trying ?: return
        if (progress.buy(i)) { trying = null; sounds.buy(); stand.cheer(); onWear() } else sounds.no()
        fill()
    }

    private fun fill() {
        purse.text = "${progress.coins}"
        val i = trying ?: progress.worn(slot); val own = progress.owns(i); val short = i.price - progress.coins
        stand.dress = Dress(Ui.atlas) { s -> if (trying?.slot == s) trying!! else progress.worn(s) }
        name.text = i.title
        note.text = when { own -> "Wearing"; i.price < 0 -> "Beat the warden of ${i.from!!.title}"; short > 0 -> "$short more coins to go"; else -> "Trying it on" }
        act.showIf(!own && i.price >= 0); act.text = "${i.price}"; act.contentDescription = "Buy ${i.title} for ${i.price} coins"
        act.dress(if (short > 0) Look.GREY else Look.GOLD, "coin0"); act.isEnabled = short <= 0
        for (c in cells) c.invalidate()
    }

    fun awake(on: Boolean) = stand.awake(on)

    /** One thing on the shelf. */
    private inner class Cell(context: Context, val item: Item) : View(context) {
        private val s = pictureOf(item); private val a = Ui.atlas
        private val on = a["frame/tile_on"]; private val off = a["frame/tile_off"]; private val tile = a["frame/tile"]
        private val tick = a["tick"]; private val lock = a["lock"]; private val coin = a["coin0"]
        private val text = Paint(Paint.ANTI_ALIAS_FLAG).apply { typeface = Ui.font; color = INK; textAlign = Paint.Align.LEFT }
        init { isClickable = true; isFocusable = true; setOnClickListener { pick(item) } }
        override fun onInitializeAccessibilityNodeInfo(n: AccessibilityNodeInfo) { super.onInitializeAccessibilityNodeInfo(n); n.className = Button::class.java.name; n.contentDescription = says() }
        fun says() = item.title + when { progress.wears(item) -> ", wearing"; progress.owns(item) -> ""; item.price < 0 -> ", a warden's prize"; else -> ", ${item.price} coins" }
        override fun onDraw(c: Canvas) {
            val w = width.toFloat(); val h = height.toFloat(); val k = Ui.k.toFloat(); val own = progress.owns(item); val worn = progress.wears(item)
            a.frame(c, if (worn || trying === item) on else if (own) tile else off, 0f, 0f, w, h, k)
            val foot = if (Ui.roomy) 34 * k / 2 else 13 * k
            val fit = minOf((w - 12 * k) / s.w, (h - foot - 8 * k) / s.h).toInt().coerceIn(1, if (Ui.roomy) 5 * Ui.k / 2 else 2 * Ui.k).toFloat()
            a.middle(c, s, w / 2, (h - foot) / 2 + 3 * k, fit)
            val y = h - foot / 2 - 3 * k
            if (worn) a.middle(c, tick, w / 2, y, k)
            else if (item.price < 0 && !own) a.middle(c, lock, w / 2, y, k)
            else if (!own) {
                text.textSize = 13 * k; val t = item.price.toString(); val tw = text.measureText(t); val x = (w - tw - 11 * k) / 2
                a.middle(c, coin, x + 4 * k, y, k); c.drawText(t, x + 11 * k, y + 4 * k, text)
            }
        }
    }

    /** Wick, big, walking on the spot and turning round now and then. */
    private class Stand(context: Context) : View(context) {
        var dress: Dress? = null
        private var on = false; private var from = 0L; private var hop = -1f
        private val glow = Paint(); private val floor = Paint().apply { color = 0xFF4A9A4A.toInt() }; private val rim = Paint().apply { color = 0xFF37783A.toInt() }
        fun awake(a: Boolean) { on = a; from = System.nanoTime(); invalidate() }
        fun cheer() { hop = clock() }
        private fun clock() = (System.nanoTime() - from) / 1e9f
        override fun onDraw(c: Canvas) {
            val d = dress ?: return; val t = clock()
            val z = minOf(height / 44f, width / 52f).toInt().coerceAtLeast(1).toFloat(); val x = width / 2f; val y = (height + 34 * z) / 2 - 2 * z
            c.drawRect(x - 22 * z, y - z, x + 22 * z, y + 5 * z, rim); c.drawRect(x - 24 * z, y - 2 * z, x + 24 * z, y + 3 * z, floor); c.drawRect(x - 20 * z, y - 4 * z, x + 20 * z, y + z, floor)
            val up = if (hop >= 0 && t - hop < 0.9f) kotlin.math.abs(kotlin.math.sin((t - hop) * 7)) * 7 else 0f
            glow.color = (d.glow and 0xFFFFFF) or 0x24000000
            c.drawCircle(x - 8 * z, y - 8 * z, 13 * z, glow); c.drawCircle(x - 8 * z, y - 8 * z, 8 * z, glow)
            c.save(); c.scale(z, z)
            val way = WAYS[(t / 1.4f).toInt() % 4]; val step = when ((t * 6).toInt() % 4) { 0 -> 1; 2 -> 2; else -> 0 }
            d.draw(c, x / z, y / z - up, way, step, (t * 4).toInt() % 2)
            d.friend?.let { Ui.atlas.stand(c, it, x / z + 17, y / z + 1 - kotlin.math.abs(kotlin.math.sin(t * 5)) * 2) }
            for (i in 0..2) { val a = (t * 0.8f + i / 3f) % 1; Ui.atlas.middle(c, d.step, x / z - 12 - a * 10, y / z - a * 5) }
            c.restore()
            if (on) postInvalidateOnAnimation()
        }
        private companion object { val WAYS = intArrayOf(2, 1, 0, 3) }
    }

    private companion object { val ICONS = arrayOf("s_folk", "s_hat", "s_body", "s_back", "s_light", "s_friend", "s_steps") }
}
