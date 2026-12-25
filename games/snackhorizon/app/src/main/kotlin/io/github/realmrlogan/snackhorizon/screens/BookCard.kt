package io.github.realmrlogan.snackhorizon.screens

import android.content.Context
import android.graphics.Bitmap
import android.graphics.PorterDuff
import android.graphics.drawable.GradientDrawable
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.widget.GridLayout
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import io.github.realmrlogan.gamekit.dp
import io.github.realmrlogan.gamekit.gl.Model
import io.github.realmrlogan.snackhorizon.ButtonStyle
import io.github.realmrlogan.snackhorizon.Fonts
import io.github.realmrlogan.snackhorizon.Icon
import io.github.realmrlogan.snackhorizon.Palette
import io.github.realmrlogan.snackhorizon.look
import io.github.realmrlogan.snackhorizon.pill
import io.github.realmrlogan.snackhorizon.play.Kind
import io.github.realmrlogan.snackhorizon.play.Progress
import io.github.realmrlogan.snackhorizon.play.Skin
import io.github.realmrlogan.snackhorizon.play.Stage
import io.github.realmrlogan.snackhorizon.scene.portrait
import java.util.concurrent.Executors

private const val MOST_COLUMNS = 9

/**
 * The collection book: a page for each stage, with a picture of everything swallowed there and a shadow of everything that
 * hasn't been yet. A full page gives a ring.
 */
class BookCard(
    private val c: Context,
    private val progress: Progress,
    private val roomy: Boolean,
    private val onWear: (Skin) -> Unit,
    onBack: () -> Unit,
) {
    private val pictures = HashMap<String, Bitmap>()
    private val painter = Executors.newSingleThreadExecutor()
    private val main = Handler(Looper.getMainLooper())
    private val cell = c.dp(if (roomy) 88 else 56)

    private var stage = Stage.TOWN
    private var picked: Kind? = null

    private val heading = words(if (roomy) 28f else 18f, Palette.GLOW)
    private val about = words(if (roomy) 20f else 16f, Palette.MUTED).apply { minLines = 2; maxLines = 2 }
    private val grid = GridLayout(c)
    private val prizePicture = ImageView(c)
    private val prize = pill(c, "", ButtonStyle.SECONDARY, textSp = if (roomy) 20f else 16f) { claim() }

    private val buttonDp = if (roomy) 64 else 54
    private fun button(v: View) = LinearLayout.LayoutParams(WRAP_CONTENT, c.dp(buttonDp)).also { it.setMargins(c.dp(4), c.dp(4), c.dp(4), c.dp(4)); v.layoutParams = it }

    val parts: List<View> = listOf(
        line(turner("Page before", -1), heading.apply { minWidth = c.dp(if (roomy) 300 else 160) }, turner("Next page", 1)),
        line(grid),
        about,
        line(prizePicture.apply { layoutParams = LinearLayout.LayoutParams(c.dp(48), c.dp(48)) }, prize.apply(::button), pill(c, "Back", ButtonStyle.SECONDARY) { onBack() }.apply(::button)),
    )

    private fun turner(says: String, by: Int) =
        pill(c, "", ButtonStyle.SECONDARY, if (by < 0) Icon.BEFORE else Icon.AFTER, says) { open(Stage.entries[(stage.ordinal + by).mod(Stage.entries.size)]) }.apply(::button)

    private fun line(vararg views: View) = LinearLayout(c).apply { gravity = Gravity.CENTER; views.forEach(::addView) }

    private fun words(sp: Float, color: Int) = TextView(c).apply { textSize = sp; typeface = Fonts.display; setTextColor(color); gravity = Gravity.CENTER }

    fun open(at: Stage) {
        stage = at
        picked = null
        show()
    }

    /** Lays the page out for the screen as it is now. */
    fun show() {
        val kinds = stage.kinds
        heading.text = "${stage.title}${if (roomy) "  " else "\n"}${progress.found(stage)}/${kinds.size}"
        grid.removeAllViews()
        val room = c.resources.displayMetrics.widthPixels - c.dp(64)
        grid.columnCount = (room / (cell + c.dp(4))).coerceIn(3, MOST_COLUMNS)
        for (k in kinds) grid.addView(square(k), GridLayout.LayoutParams().apply { width = cell; height = cell; setMargins(c.dp(2), c.dp(2), c.dp(2), c.dp(2)) })
        describe()
        showPrize()
    }

    private fun square(k: Kind) = ImageButton(c).apply {
        val known = progress.tasted(k)
        scaleType = ImageView.ScaleType.FIT_CENTER
        setPadding(c.dp(4), c.dp(4), c.dp(4), c.dp(4))
        contentDescription = if (known) k.title else "Not found yet"
        background = frame(k === picked)
        paint(this, k.id, known)
        setOnClickListener {
            picked = k
            for (i in 0 until grid.childCount) grid.getChildAt(i).background = frame(i == k.spot)
            describe()
        }
    }

    private fun frame(on: Boolean) = GradientDrawable().apply {
        cornerRadius = c.dp(14).toFloat()
        setColor(Palette.QUIET)
        setStroke(c.dp(3), if (on) Palette.GLOW else Palette.QUIET)
    }

    private fun describe() {
        val k = picked
        about.text = when {
            k == null -> if (progress.full(stage)) "You found everything here!" else "Swallow one of everything to win a ring."
            progress.tasted(k) -> "${k.title}\n${k.fact}"
            else -> "Not found yet\nIt fits a size ${k.size} hole."
        }
    }

    private fun showPrize() {
        val ring = Skin.prizeOf(stage)
        val won = progress.owns(ring)
        val worn = won && progress.skin == ring
        paint(prizePicture, ring.model, won)
        prize.text = when { worn -> "Wearing it"; won -> "Wear ${ring.title}"; else -> "${ring.title} ring" }
        prize.contentDescription = if (won) prize.text else "${ring.title} ring, for a full page"
        prize.isEnabled = won && !worn
        prize.look(if (won && !worn) ButtonStyle.PRIMARY else ButtonStyle.LOCKED, if (won) null else Icon.LOCK, if (roomy) 26 else 20)
    }

    private fun claim() {
        val ring = Skin.prizeOf(stage)
        if (!progress.wear(ring)) return
        onWear(ring)
        showPrize()
    }

    /** Puts a model's picture in [view] as soon as it is made; as a plain shadow if it isn't [known] yet. */
    private fun paint(view: ImageView, model: String, known: Boolean) {
        if (known) view.clearColorFilter() else view.setColorFilter(SHADOW, PorterDuff.Mode.SRC_IN)
        view.tag = model // a picture still being made for this view is now out of date
        pictures[model]?.let { view.setImageBitmap(it); return }
        view.setImageDrawable(null)
        painter.execute {
            val side = cell
            val pixels = portrait(Model.parse(c.assets.open("models/$model.glb").use { it.readBytes() }), side)
            val picture = Bitmap.createBitmap(pixels, side, side, Bitmap.Config.ARGB_8888)
            main.post {
                pictures[model] = picture
                if (view.tag == model) view.setImageBitmap(picture)
            }
        }
    }

    fun release() = painter.shutdownNow()

    private companion object { const val SHADOW = 0xFF120C2A.toInt() }
}
