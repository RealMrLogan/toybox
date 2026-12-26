package io.github.realmrlogan.swishtail.screens

import android.annotation.SuppressLint
import android.app.Activity
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.view.WindowManager
import android.widget.Button
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import io.github.realmrlogan.gamekit.BackListener
import io.github.realmrlogan.gamekit.Music
import io.github.realmrlogan.gamekit.dp
import io.github.realmrlogan.gamekit.exitToToybox
import io.github.realmrlogan.gamekit.goFullscreen
import io.github.realmrlogan.gamekit.paintsEverything
import io.github.realmrlogan.gamekit.showIf
import io.github.realmrlogan.swishtail.ButtonStyle
import io.github.realmrlogan.swishtail.DabDrawable
import io.github.realmrlogan.swishtail.Dabs
import io.github.realmrlogan.swishtail.Fonts
import io.github.realmrlogan.swishtail.Icon
import io.github.realmrlogan.swishtail.Palette
import io.github.realmrlogan.swishtail.SwatchDrawable
import io.github.realmrlogan.swishtail.inkButton
import io.github.realmrlogan.swishtail.look
import io.github.realmrlogan.swishtail.play.Brush
import io.github.realmrlogan.swishtail.play.Picture
import io.github.realmrlogan.swishtail.play.Progress
import io.github.realmrlogan.swishtail.play.Run
import io.github.realmrlogan.swishtail.play.Scroll
import io.github.realmrlogan.swishtail.scene.lookOf
import io.github.realmrlogan.swishtail.scene.picture
import java.util.concurrent.Executors
import kotlin.random.Random

/** The whole game on one screen: the picture, with the first screen or another card over it. */
class PlayActivity : Activity() {
    private val backListener = BackListener(this, ::back)
    private val progress by lazy { Progress(PrefsStore(this)) }
    private lateinit var sounds: Sounds
    private val music by lazy { Music(this, loudness = 0.4f) }
    private val loader = Executors.newSingleThreadExecutor()
    private lateinit var view: PlayView

    // One of these shows at a time, or none during a run.
    private lateinit var title: View
    private lateinit var gallery: View
    private lateinit var brushes: View
    private lateinit var pauseCard: View
    private lateinit var endCard: View

    private lateinit var play: Button
    private lateinit var sound: Button
    private lateinit var pause: Button
    private lateinit var wall: HorizontalScrollView
    private lateinit var cards: List<ScrollCard>
    private lateinit var long: Button
    private lateinit var tally: TextView
    private lateinit var brushButtons: List<Button>
    private lateinit var endTitle: TextView
    private lateinit var endSeals: List<ImageView>
    private lateinit var endText: TextView
    private lateinit var next: Button

    private val roomy by lazy { resources.configuration.smallestScreenWidthDp >= 600 } // a tablet
    private val buttonDp get() = if (roomy) 68 else 54
    private val sp get() = if (roomy) 30f else 23f

    /** What is being played; null is the Long Scroll. */
    private var playing: Picture? = null
    private var painted = BooleanArray(Picture.ALL.size) // which thumbnails on the wall are in colour
    private lateinit var sealOn: android.graphics.Bitmap
    private lateinit var sealOff: android.graphics.Bitmap

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        paintsEverything()
        Fonts.load(assets); Dabs.load(assets)
        window.attributes = window.attributes.apply { layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS }
        sealOn = assets.picture("ui/seal-on"); sealOff = assets.picture("ui/seal-off")
        sounds = Sounds(assets)
        view = PlayView(this, sounds, ::onOver)
        title = buildTitle()
        gallery = buildGallery()
        brushes = buildBrushes()
        pauseCard = buildPause()
        endCard = buildEnd()
        pause = button("", ButtonStyle.SECONDARY, Icon.PAUSE, says = "Pause") { hold() }
        setContentView(FrameLayout(this).apply {
            addView(view)
            addView(title, FrameLayout.LayoutParams(MATCH_PARENT, MATCH_PARENT))
            addView(gallery, FrameLayout.LayoutParams(MATCH_PARENT, MATCH_PARENT))
            for (card in listOf(brushes, pauseCard, endCard)) addView(card, FrameLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT, Gravity.CENTER).apply { setMargins(dp(10), dp(8), dp(10), dp(8)) })
            addView(pause, FrameLayout.LayoutParams(dp(buttonDp), dp(buttonDp), Gravity.TOP or Gravity.END).apply { setMargins(0, dp(10), dp(12), 0) })
        })
        view.setOnApplyWindowInsetsListener { _, insets -> clearOfCamera(insets.displayCutout?.safeInsetLeft ?: 0, insets.displayCutout?.safeInsetRight ?: 0); insets }
        showSound()
        home()
    }

    /** The picture goes behind a phone's camera hole, but nothing to read or press does. */
    private fun clearOfCamera(left: Int, right: Int) {
        title.setPadding(left, 0, right, 0)
        gallery.setPadding(left, 0, right, 0)
        pause.layoutParams = (pause.layoutParams as FrameLayout.LayoutParams).apply { marginEnd = dp(12) + right }
        view.safeLeft = left.toFloat()
    }

    // ---- Cards

    private fun button(label: String, style: ButtonStyle, icon: Icon? = null, says: String = label, size: Float = sp, onClick: () -> Unit) =
        inkButton(this, label, style, icon, says, size) { sounds.tap(); onClick() }

    private fun buildTitle(): View {
        play = button("Play", ButtonStyle.PRIMARY, Icon.PLAY, size = if (roomy) 46f else 34f) { start(progress.furthest) }.apply { setPadding(dp(if (roomy) 48 else 34), 0, dp(if (roomy) 56 else 40), 0); look(ButtonStyle.PRIMARY, Icon.PLAY, if (roomy) 48 else 36) }
        sound = button("", ButtonStyle.SECONDARY, Icon.SOUND) { nextSound() }
        val row = LinearLayout(this).apply {
            gravity = Gravity.CENTER_VERTICAL
            addView(play, LinearLayout.LayoutParams(WRAP_CONTENT, dp(if (roomy) 112 else 82)))
            for (x in listOf(
                button("", ButtonStyle.SECONDARY, Icon.PICTURES, says = "All pictures") { openGallery() },
                button("", ButtonStyle.SECONDARY, Icon.BRUSH, says = "Brushes") { openBrushes() },
            )) addView(x, LinearLayout.LayoutParams(dp(if (roomy) 88 else 66), dp(if (roomy) 88 else 66)).apply { marginStart = dp(16) })
        }
        val logo = ImageView(this).apply { setImageBitmap(assets.picture("ui/logo")); adjustViewBounds = true; contentDescription = "Swishtail" }
        val w = resources.configuration.screenWidthDp
        return FrameLayout(this).apply {
            addView(LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                addView(logo, LinearLayout.LayoutParams(dp((w * 0.5f).toInt().coerceAtMost(620)), WRAP_CONTENT))
                addView(row, LinearLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT).apply { topMargin = dp(if (roomy) 40 else 12) })
            }, FrameLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT, Gravity.CENTER_VERTICAL or Gravity.START).apply { marginStart = dp((w * 0.07f).toInt()) })
            addView(button("Exit", ButtonStyle.SECONDARY, Icon.EXIT, says = "Exit to Toybox") { exitToToybox() }, FrameLayout.LayoutParams(WRAP_CONTENT, dp(buttonDp), Gravity.TOP or Gravity.START).apply { setMargins(dp(12), dp(10), 0, 0) })
            addView(sound, FrameLayout.LayoutParams(dp(buttonDp), dp(buttonDp), Gravity.TOP or Gravity.END).apply { setMargins(0, dp(10), dp(12), 0) })
        }
    }

    /** A wall of hanging scrolls, a place at a time. */
    private fun buildGallery(): View {
        val tall = resources.configuration.screenHeightDp
        val rowH = ((tall - buttonDp - 74) / 2 - 14).coerceIn(92, 310)
        cards = Picture.ALL.map { p -> ScrollCard(this, p, sealOn, sealOff) { sounds.tap(); start(p) } }
        val line = LinearLayout(this).apply {
            setPadding(dp(16), 0, dp(16), 0)
            for (s in Scroll.entries) addView(LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                addView(label(s.title, if (roomy) 32f else 24f).apply { gravity = Gravity.START })
                for (r in 0..1) addView(LinearLayout(context).apply {
                    for (i in 0..2) addView(cards[s.ordinal * 6 + r * 3 + i], LinearLayout.LayoutParams(dp((rowH * 1.36f).toInt()), dp(rowH)).apply { setMargins(0, dp(5), dp(16), dp(7)) })
                })
            }, LinearLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT).apply { marginEnd = dp(26) })
        }
        wall = HorizontalScrollView(this).apply { isHorizontalScrollBarEnabled = false; clipToPadding = false; addView(line) }
        long = button("", ButtonStyle.PRIMARY, Icon.ENDLESS) { start(null) }
        tally = label("", sp).apply { setCompoundDrawablesRelative(android.graphics.drawable.BitmapDrawable(resources, sealOn).apply { setBounds(0, 0, dp(34), dp(34)) }, null, null, null); compoundDrawablePadding = dp(8) }
        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(0xFFF7F0DF.toInt())
            isClickable = true // nothing behind it can be touched
            addView(LinearLayout(context).apply {
                gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(12), dp(10), dp(16), dp(4))
                addView(button("Back", ButtonStyle.SECONDARY, Icon.BACK) { home() }, LinearLayout.LayoutParams(WRAP_CONTENT, dp(buttonDp)))
                addView(View(context), LinearLayout.LayoutParams(0, 1, 1f))
                addView(tally, LinearLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT).apply { marginEnd = dp(20) })
                addView(long, LinearLayout.LayoutParams(WRAP_CONTENT, dp(buttonDp)))
            })
            addView(wall, LinearLayout.LayoutParams(MATCH_PARENT, 0, 1f))
        }
    }

    private fun buildBrushes(): View {
        brushButtons = Brush.entries.map { b -> button(b.title, ButtonStyle.SECONDARY, size = if (roomy) 24f else 18f) { if (progress.owns(b)) { progress.brush = b; view.brush(b); showBrushes() } } }
        return card(label("Brushes", if (roomy) 40f else 28f), *brushButtons.chunked(4).map { line ->
            row(line, if (roomy) 160 else 118, if (roomy) 78 else 54)
        }.toTypedArray(), row(listOf(button("Back", ButtonStyle.SECONDARY, Icon.BACK) { home() })))
    }

    private fun buildPause() = card(
        label("Paused", if (roomy) 48f else 36f),
        row(listOf(button("Carry on", ButtonStyle.PRIMARY, Icon.PLAY) { carryOn() })),
        row(listOf(
            button("Again", ButtonStyle.SECONDARY, Icon.AGAIN) { start(playing) },
            button("Home", ButtonStyle.SECONDARY, Icon.HOME) { home() },
        )),
    )

    private fun buildEnd(): View {
        endTitle = label("", if (roomy) 48f else 34f)
        endText = label("", if (roomy) 26f else 20f).apply { setLineSpacing(dp(3).toFloat(), 1f) }
        endSeals = List(3) { ImageView(this) }
        next = button("Next", ButtonStyle.PRIMARY, Icon.NEXT) { playing?.let { Picture.ALL.getOrNull(it.index + 1) }?.let(::start) }
        val size = if (roomy) 104 else 72
        return card(endTitle, LinearLayout(this).apply {
            gravity = Gravity.CENTER; clipChildren = false
            for (s in endSeals) addView(s, LinearLayout.LayoutParams(dp(size), dp(size)).apply { setMargins(dp(8), dp(4), dp(8), dp(4)) })
        }, endText, row(listOf(
            next,
            button("Again", ButtonStyle.SECONDARY, Icon.AGAIN) { start(playing) },
            button("Home", ButtonStyle.SECONDARY, Icon.HOME) { home() },
        )))
    }

    private fun label(s: String, size: Float) = TextView(this).apply {
        text = s; textSize = size; typeface = Fonts.display; setTextColor(Palette.INK); gravity = Gravity.CENTER; includeFontPadding = false
        setPadding(0, dp(4), 0, dp(4))
    }

    private fun row(buttons: List<View>, wide: Int = 0, tall: Int = buttonDp) = LinearLayout(this).apply {
        gravity = Gravity.CENTER
        for (b in buttons) addView(b, LinearLayout.LayoutParams(if (wide > 0) dp(wide) else WRAP_CONTENT, dp(tall)).apply { setMargins(dp(6), dp(5), dp(6), dp(5)) })
    }

    /** A big dab of bare paper. Scrolls if a small screen can't fit it. */
    private fun card(vararg parts: View) = ScrollView(this).apply {
        background = DabDrawable(Dabs.wide, Palette.PAPER)
        isVerticalScrollBarEnabled = false; isClickable = true; clipChildren = false
        addView(LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            clipChildren = false
            setPadding(dp(34), dp(18), dp(34), dp(20))
            for (p in parts) addView(p, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT))
        }, FrameLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT))
    }

    // ---- Filling them in

    private fun showGallery() {
        for (c in cards) c.show(progress.seals(c.picture), progress.open(c.picture), c.picture == progress.furthest)
        tally.text = "${progress.allSeals} of ${Picture.ALL.size * 3}"
        val open = progress.longOpen
        long.isEnabled = open
        long.text = when { !open -> "Long Scroll: paint all of ${Scroll.entries[0].title}"; progress.best > 0 -> "Long Scroll: ${progress.best}"; else -> "Long Scroll" }
        long.contentDescription = long.text
        long.look(if (open) ButtonStyle.PRIMARY else ButtonStyle.LOCKED, if (open) Icon.ENDLESS else Icon.LOCK)
        val want = BooleanArray(cards.size) { progress.seals(cards[it].picture) != 0 }
        for (c in cards) {
            val i = c.picture.index
            if (c.thumb != null && painted[i] == want[i]) continue
            painted[i] = want[i]
            loader.execute { val t = assets.picture("thumbs/${i + 1}-${if (want[i]) "colour" else "ink"}"); runOnUiThread { c.thumb = t } }
        }
    }

    private fun showBrushes() {
        Brush.entries.forEachIndexed { i, b ->
            val owned = progress.owns(b); val on = b == progress.brush
            brushButtons[i].run {
                isEnabled = owned
                val look = lookOf(b).colours
                text = if (owned) b.title else "${b.seals} seals"
                contentDescription = when { !owned -> "${b.title}, needs ${b.seals} seals"; on -> "${b.title}, in use"; else -> b.title }
                look(if (owned) ButtonStyle.SECONDARY else ButtonStyle.LOCKED, if (owned) null else Icon.LOCK, 18)
                if (owned) background = SwatchDrawable(Dabs.wide, look)
                setTextColor(if (b == Brush.MOONLIGHT || b == Brush.GOLD || b == Brush.FIREFLY || b == Brush.PETAL) (if (owned) Palette.INK else Palette.PAPER) else Palette.PAPER)
                setPadding(dp(8), 0, dp(8), 0)
                foreground = if (on) android.graphics.drawable.BitmapDrawable(resources, sealOn).apply { gravity = Gravity.TOP or Gravity.END; setTargetDensity((resources.displayMetrics.densityDpi * if (roomy) 0.22f else 0.16f).toInt().coerceAtLeast(20)) } else null
            }
        }
    }

    /** From everything, to effects only, to nothing, and round again. */
    private fun nextSound() {
        when {
            progress.muted -> { progress.muted = false; progress.noMusic = false }
            progress.noMusic -> progress.muted = true
            else -> progress.noMusic = true
        }
        showSound()
    }

    private fun showSound() {
        sounds.muted = progress.muted
        music.muted = progress.muted || progress.noMusic
        sound.look(ButtonStyle.SECONDARY, if (progress.muted) Icon.SILENT else if (progress.noMusic) Icon.SOUND else Icon.MUSIC)
        sound.contentDescription = if (progress.muted) "Turn sound and music on" else if (progress.noMusic) "Turn sound off" else "Turn music off"
    }

    private fun show(card: View?) {
        for (v in listOf(title, gallery, brushes, pauseCard, endCard)) v.showIf(v === card)
        pause.showIf(card == null)
        backListener.listen(card !== title)
        if (card === gallery) view.sleep() else view.wake() // the wall covers it
    }

    // ---- What the buttons do

    private fun home() {
        val p = progress.furthest.let { if (progress.seals(it) == 0 && it.index > 0) Picture.ALL[it.index - 1] else it } // the last one painted
        view.brush(progress.brush)
        view.rest(p, painted = progress.seals(p) != 0)
        music.play("home")
        play.contentDescription = "Play ${progress.furthest.title}"
        show(title)
    }

    private fun openGallery() {
        showGallery(); show(gallery)
        wall.post { val c = cards[progress.furthest.index]; wall.scrollTo((((c.parent as View).parent as View).left - dp(16)).coerceAtLeast(0), 0) }
    }

    private fun openBrushes() { showBrushes(); show(brushes) }

    private fun start(p: Picture?) {
        playing = p
        val help = p?.let(progress::help) ?: 0f
        val on = p ?: Picture.ALL[Random.nextInt(progress.openScrolls * 6)]
        val open = progress.openScrolls
        view.brush(progress.brush)
        view.start(p, on) { half -> Run(p, half, help, open, Random.nextInt(1 shl 20)) }
        music.play(if (p != null && p.strokes.isNotEmpty()) "big_blot" else on.scroll.name.lowercase())
        show(null)
    }

    /** Stops a live run and shows how to carry on. Does nothing on the other screens. */
    private fun hold() {
        if (pause.visibility != View.VISIBLE || view.run?.over == true) return
        view.letGo(); view.held = true
        show(pauseCard)
    }

    private fun carryOn() { show(null); view.carryOn() }

    private fun onOver(run: Run) {
        val p = run.picture
        val hadLong = progress.longOpen
        val best = progress.best
        val brushes = progress.finish(run)
        val won = run.seals != 0
        endTitle.text = when { p == null -> if (run.score > best) "New best!" else "Well cut!"; run.colour >= 1f -> "Beautiful!"; won -> "Painted!"; progress.seals(p) != 0 -> "Good try!"; else -> "Nearly there!" }
        endSeals[0].let { (it.parent as View).showIf(p != null) }
        if (p != null) endSeals.forEachIndexed { i, v ->
            val now = run.seals shr i and 1 == 1; val had = progress.seals(p) shr i and 1 == 1
            v.setImageBitmap(if (now || had) sealOn else sealOff)
            v.contentDescription = listOf("Half painted", "All painted", "${p.flourish} in one stroke")[i] + if (had) ", won" else ""
            v.animate().cancel(); v.rotation = -6f + i * 6f
            if (now) { v.alpha = 0f; v.scaleX = 2.2f; v.scaleY = 2.2f; v.animate().alpha(1f).scaleX(1f).scaleY(1f).setStartDelay(200L + i * 260).setDuration(160).withEndAction { sounds.stamp(i) } } else { v.alpha = 1f; v.scaleX = 1f; v.scaleY = 1f }
        }
        endText.text = buildList {
            if (p == null) add("${run.score} points. Your best is ${progress.best}.")
            else {
                val missing = 7 and progress.seals(p).inv()
                when { missing == 7 -> add(if (progress.help(p) > 0f) "Smudge will start it for you." else "Cut more fruit to paint half."); missing and 2 != 0 -> add("Paint all of it for a seal."); missing and 4 != 0 -> add("Cut ${p.flourish} in one stroke for a seal.") }
            }
            for (b in brushes) add("New brush: ${b.title}!")
            if (!hadLong && progress.longOpen) add("The Long Scroll is open!")
        }.joinToString("\n")
        endText.showIf(endText.text.isNotEmpty())
        val on = p?.let { Picture.ALL.getOrNull(it.index + 1) }
        next.showIf(on != null && progress.open(on))
        show(endCard)
    }

    // ---- Android

    override fun onResume() { super.onResume(); if (gallery.visibility != View.VISIBLE) view.wake(); sounds.resume(); music.resume() }

    override fun onPause() { hold(); view.sleep(); sounds.pause(); music.pause(); super.onPause() }

    override fun onDestroy() { view.release(); loader.shutdown(); sounds.release(); music.release(); super.onDestroy() }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) goFullscreen() else hold() // notification shade, a call, recents
    }

    /** Back pauses a run, then leaves it. On the first screen it's Android's own Back, which leaves the app. */
    private fun back() {
        if (pause.visibility == View.VISIBLE) { if (view.run?.over != true) hold() } else home()
    }

    @SuppressLint("GestureBackNavigation") // Android 12 and below only; backListener does the job after that
    @Deprecated("Android 13 and up use backListener instead")
    override fun onBackPressed() {
        @Suppress("DEPRECATION")
        if (title.visibility == View.VISIBLE) super.onBackPressed() else back()
    }
}
