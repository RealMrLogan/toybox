package io.github.realmrlogan.pinchpot.screens

import android.annotation.SuppressLint
import android.app.Activity
import android.content.res.Configuration
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.view.WindowManager
import android.widget.Button
import android.widget.FrameLayout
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
import io.github.realmrlogan.pinchpot.ButtonStyle
import io.github.realmrlogan.pinchpot.ClayDrawable
import io.github.realmrlogan.pinchpot.Fonts
import io.github.realmrlogan.pinchpot.Icon
import io.github.realmrlogan.pinchpot.OneStar
import io.github.realmrlogan.pinchpot.Palette
import io.github.realmrlogan.pinchpot.StarsDrawable
import io.github.realmrlogan.pinchpot.clayButton
import io.github.realmrlogan.pinchpot.look
import io.github.realmrlogan.pinchpot.play.FoeKind
import io.github.realmrlogan.pinchpot.play.Kind
import io.github.realmrlogan.pinchpot.play.Level
import io.github.realmrlogan.pinchpot.play.PER_PLACE
import io.github.realmrlogan.pinchpot.play.Place
import io.github.realmrlogan.pinchpot.play.Progress
import io.github.realmrlogan.pinchpot.play.Run
import io.github.realmrlogan.pinchpot.play.Tool
import io.github.realmrlogan.pinchpot.scene.picture
import kotlin.random.Random

/** The whole game on one screen: the table, with the first screen or another card over it. */
class PlayActivity : Activity() {
    /** What is over the table. */
    private enum class Card { TITLE, LEVELS, BOOK, TOOLS, NEWS, PAUSE, END }

    private val backListener = BackListener(this, ::back)
    private val progress by lazy { Progress(PrefsStore(this)) }
    private lateinit var sounds: Sounds
    private val music by lazy { Music(this, loudness = 0.4f) }
    private lateinit var view: PlayView
    private lateinit var root: FrameLayout
    private val art by lazy { CardArt(this) { view.art } }
    private val logoPicture by lazy { assets.picture("logo") }

    /** Null during a run. */
    private var card: Card? = Card.TITLE
    private var shown: View? = null
    private lateinit var pause: Button; private lateinit var speed: Button
    private var sound: Button? = null
    private var hard = false
    private var ended: Ended? = null

    /** What the card after a level says. Kept, so that turning the screen doesn't change it. */
    private class Ended(val run: Run, val title: String, val text: String, var seen: Boolean = false)

    private val roomy get() = resources.configuration.smallestScreenWidthDp >= 600 // a tablet
    private val buttonDp get() = if (roomy) 68 else 52
    private val sp get() = if (roomy) 26f else 18f

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        paintsEverything()
        Fonts.load(assets)
        window.attributes = window.attributes.apply { layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS }
        sounds = Sounds(assets)
        view = PlayView(this, sounds, dp((if (roomy) 60 else 50) + 6).toFloat(), ::onOver)
        root = FrameLayout(this); setContentView(root)
        root.setOnApplyWindowInsetsListener { _, insets ->
            val hole = insets.displayCutout
            view.clearOfCamera((hole?.safeInsetLeft ?: 0).toFloat(), (hole?.safeInsetRight ?: 0).toFloat())
            placeButtons(); shown?.let(::clearOfCamera); insets
        }
        layOut(); showSound(); home()
    }

    /** Builds what's round the table for the screen as it is now. The table itself is the same view throughout. */
    private fun layOut() {
        root.removeAllViews(); root.addView(view)
        pause = button("", ButtonStyle.PLAIN, Icon.PAUSE, says = "Pause") { hold() }
        speed = button("", ButtonStyle.PLAIN, Icon.FAST, says = "Go faster") { view.fast = !view.fast; showSpeed() }
        root.addView(speed); root.addView(pause); placeButtons(); showSpeed(); shown = null
    }

    private fun showSpeed() { speed.look(if (view.fast) ButtonStyle.PRIMARY else ButtonStyle.PLAIN, Icon.FAST); speed.contentDescription = if (view.fast) "Go slower" else "Go faster" }

    private fun placeButtons() {
        val right = view.safeRight.toInt(); val size = dp(if (roomy) 60 else 50); val gap = dp(6); val top = if (roomy) dp(6) else 0
        pause.layoutParams = FrameLayout.LayoutParams(size, size, Gravity.TOP or Gravity.END).apply { setMargins(0, top, gap + right, 0) }
        speed.layoutParams = FrameLayout.LayoutParams(size, size, Gravity.TOP or Gravity.END).apply { setMargins(0, top, gap * 2 + size + right, 0) }
    }

    private fun clearOfCamera(v: View) { val s = maxOf(view.safeLeft, view.safeRight).toInt(); v.setPadding(s, 0, s, 0) }

    override fun onConfigurationChanged(c: Configuration) { super.onConfigurationChanged(c); layOut(); show(card) }

    // ---- Cards, made when they're shown

    private fun show(what: Card?) {
        card = what
        shown?.let(root::removeView)
        shown = when (what) { Card.TITLE -> title(); Card.LEVELS -> levels(); Card.BOOK -> book(); Card.TOOLS -> tools(); Card.NEWS -> news(); Card.PAUSE -> paused(); Card.END -> end(); null -> null }
        val over = what == Card.PAUSE || what == Card.END || what == Card.NEWS
        shown?.let { root.addView(it, FrameLayout.LayoutParams(MATCH_PARENT, MATCH_PARENT)); if (!over) clearOfCamera(it) }
        val playing = what == null
        pause.showIf(playing); speed.showIf(playing)
        backListener.listen(what != Card.TITLE)
        if (what == Card.LEVELS || what == Card.BOOK || what == Card.TOOLS) view.sleep() else view.wake() // those cover it
    }

    private fun button(label: String, style: ButtonStyle, icon: Icon? = null, says: String = label, size: Float = sp, onClick: () -> Unit) =
        clayButton(this, label, style, icon, says, size) { sounds.tap(); onClick() }.apply { isSoundEffectsEnabled = false }

    private fun title(): View {
        val next = progress.furthest()
        val play = button("Play", ButtonStyle.PRIMARY, Icon.PLAY, says = "Play ${next.title}", size = if (roomy) 44f else 30f) { start(next) }
        play.setPadding(dp(if (roomy) 46 else 32), 0, dp(if (roomy) 56 else 40), dp(8)); play.look(ButtonStyle.PRIMARY, Icon.PLAY, if (roomy) 44 else 32)
        val small = if (roomy) 88 else 64
        val more = listOf(
            button("", ButtonStyle.SECONDARY, Icon.LEVELS, says = "All levels") { hard = false; show(Card.LEVELS) },
            button("", ButtonStyle.SECONDARY, Icon.MIX, says = "Colour book") { show(Card.BOOK) },
            button("", ButtonStyle.SECONDARY, Icon.TOOLS, says = "Workbench") { show(Card.TOOLS) },
            button("", ButtonStyle.SECONDARY, Icon.SOUND) { nextSound() }.also { sound = it },
        )
        showSound()
        return FrameLayout(this).apply {
            val logo = ImageView(context).apply { setImageBitmap(logoPicture); contentDescription = "Pinchpot"; adjustViewBounds = true; scaleType = ImageView.ScaleType.FIT_CENTER }
            val h = resources.configuration.screenHeightDp
            addView(logo, FrameLayout.LayoutParams(dp((h * 1.05f).toInt()), dp((h * 0.27f).toInt()), Gravity.TOP or Gravity.CENTER_HORIZONTAL).apply { topMargin = dp((h * 0.035f).toInt()) })
            addView(play, FrameLayout.LayoutParams(WRAP_CONTENT, dp(if (roomy) 112 else 78), Gravity.CENTER).apply { topMargin = dp((h * 0.05f).toInt()) })
            addView(LinearLayout(context).apply { for (b in more) addView(b, LinearLayout.LayoutParams(dp(small), dp(small)).apply { setMargins(dp(7), 0, dp(7), 0) }) },
                FrameLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT, Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL).apply { bottomMargin = dp(if (roomy) 40 else 14) })
            addView(button("Exit", ButtonStyle.PLAIN, Icon.EXIT, says = "Exit to Toybox") { exitToToybox() }, FrameLayout.LayoutParams(WRAP_CONTENT, dp(buttonDp), Gravity.TOP or Gravity.START).apply { setMargins(dp(12), dp(10), 0, 0) })
            addView(starTally().apply { background = ClayDrawable(0xFFFFE9C4.toInt(), dp(24).toFloat(), print = false); setPadding(dp(14), dp(4), dp(16), dp(10)) }, FrameLayout.LayoutParams(WRAP_CONTENT, dp(buttonDp), Gravity.TOP or Gravity.END).apply { setMargins(0, dp(10), dp(12), 0) })
        }
    }

    /** A whole screen of things under a bar with Back on it. */
    private fun page(name: String, right: View?, body: View): View = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL; setBackgroundColor(Palette.SAND); isClickable = true
        addView(LinearLayout(context).apply {
            gravity = Gravity.CENTER_VERTICAL; setPadding(dp(12), dp(8), dp(12), dp(6))
            addView(button("", ButtonStyle.SECONDARY, Icon.BACK, says = "Back") { home() }, LinearLayout.LayoutParams(dp(buttonDp), dp(buttonDp)))
            addView(label(name, sp * 1.25f).apply { gravity = Gravity.START or Gravity.CENTER_VERTICAL; setPadding(dp(16), 0, 0, 0) }, LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f))
            right?.let { addView(it) }
        })
        addView(ScrollView(context).apply { isVerticalScrollBarEnabled = false; addView(body, ViewGroup.LayoutParams(MATCH_PARENT, WRAP_CONTENT)); setPadding(dp(10), 0, dp(10), 0) }, LinearLayout.LayoutParams(MATCH_PARENT, 0, 1f))
    }

    private fun rows(cards: List<View>, across: Int, tall: Int) = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        for (line in cards.chunked(across)) addView(LinearLayout(context).apply {
            for (v in line) addView(v, LinearLayout.LayoutParams(0, dp(tall), 1f).apply { setMargins(dp(5), dp(5), dp(5), dp(5)) })
            repeat(across - line.size) { addView(View(context), LinearLayout.LayoutParams(0, 1, 1f).apply { setMargins(dp(5), 0, dp(5), 0) }) }
        })
    }

    private fun starTally() = label("${progress.allStars}", sp).apply {
        setCompoundDrawablesRelativeWithIntrinsicBounds(OneStar(dp(if (roomy) 32 else 24)), null, null, null); compoundDrawablePadding = dp(6); contentDescription = "${progress.allStars} stars"
        setPadding(dp(6), 0, dp(10), 0); gravity = Gravity.CENTER_VERTICAL
    }

    private fun levels(): View {
        val open = progress.longOpen; val next = progress.furthest(hard)
        val bar = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL; addView(starTally()) }
        fun add(b: Button) = bar.addView(b, LinearLayout.LayoutParams(WRAP_CONTENT, dp(buttonDp)).apply { marginStart = dp(6) })
        // Twice fired is kept quiet until it's there to be had.
        if (progress.hardOpen) add(button(if (hard) "Twice fired" else "Fire again", if (hard) ButtonStyle.PRIMARY else ButtonStyle.PLAIN, Icon.FLAME, says = if (hard) "Back to the first firing" else "Twice fired: tougher levels", size = sp * 0.8f) { hard = !hard; show(Card.LEVELS) })
        val long = button(if (!open) "Win level $PER_PLACE" else if (progress.best > 0) "Long Table: ${progress.best}" else "Long Table", ButtonStyle.SECONDARY, says = if (open) "The Long Table, best ${progress.best} waves" else "The Long Table, opens after level $PER_PLACE", size = sp * 0.8f) { start(Level.LONG) }
        long.isEnabled = open; long.look(if (open) ButtonStyle.SECONDARY else ButtonStyle.LOCKED, if (open) Icon.ENDLESS else Icon.LOCK); add(long)
        val tall = if (roomy) 136 else 92; var at: View? = null
        val body = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            for (p in Place.entries) {
                addView(label(p.title, sp).apply { gravity = Gravity.START; setPadding(dp(8), dp(12), 0, dp(2)) })
                val cards = Level.ALL.filter { it.place == p }.map { l -> LevelCard(context, l, art, progress.open(l, hard), l == next, progress.stars(l, hard), Palette.of(p)) { sounds.tap(); start(l) }.apply { isSoundEffectsEnabled = false } }
                addView(rows(cards, PER_PLACE, tall)); cards.find { it.level == next }?.let { at = it }
            }
        }
        return page("Levels", bar, body).also { v -> v.post { at?.let { n -> var y = 0; var q: View = n; while (q !== body) { y += q.top; q = q.parent as View }; (body.parent as ScrollView).scrollTo(0, (y - dp(tall) / 2).coerceAtLeast(0)) } } }
    }

    private fun book(): View = page("Colour book", null, LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL; val across = 5; val tall = if (roomy) 236 else 168
        addView(rows(Kind.ALL.map { KindCard(context, it, progress.made(it), art) }, across, tall))
        addView(label("The Crumbles", sp * 1.25f).apply { gravity = Gravity.START; setPadding(dp(8), dp(14), 0, dp(2)) })
        addView(rows(FoeKind.ALL.map { FoeCard(context, it, progress.beaten(it), art) }, across, tall))
    })

    private fun tools(): View = page("Workbench", starTally(), rows(Tool.entries.map { t ->
        ToolCard(this, t, progress.owns(t), t == progress.tool, art) { sounds.tap(); progress.tool = t; show(Card.TOOLS) }.apply { isSoundEffectsEnabled = false }
    }, 4, if (roomy) 290 else 150))

    /** Before a level: where it is, and what is new. */
    private fun news(): View {
        val run = view.run!!; val l = run.level; val parts = ArrayList<View>()
        parts += label(l.title, sp * 1.3f)
        val lines = ArrayList<View>()
        if (l.boss != null) lines += NewsView(this, art.of(l), l.boss.title, "A big one is on its way!", null)
        l.fresh?.let { lines += NewsView(this, art.of(it), it.title, it.about, null) }
        l.tip?.let { lines += NewsView(this, art.of(it), it.title, it.does, it) }
        if (l.index < 0) lines += NewsView(this, art.of(Kind.CASTLE), "How long can you stand?", if (progress.best > 0) "Your best is ${progress.best} waves" else "It never ends", null)
        for (v in lines) parts += v
        if (l.index < 0 || l.number == 1 || lines.isEmpty()) parts += label(if (l.index < 0) "Every ten waves, the table changes its tricks." else l.place.twist, sp * 0.8f)
        parts += buttons(button("Ready!", ButtonStyle.PRIMARY, Icon.PLAY) { carryOn() })
        return over(*parts.toTypedArray())
    }

    private fun paused() = over(label("Paused", sp * 1.7f), buttons(button("Carry on", ButtonStyle.PRIMARY, Icon.PLAY) { carryOn() }),
        buttons(button("Again", ButtonStyle.SECONDARY, Icon.AGAIN) { again() }, button("Home", ButtonStyle.SECONDARY, Icon.HOME) { home() }))

    private fun end(): View {
        val e = ended!!; val l = e.run.level; val parts = ArrayList<View>()
        parts += label(e.title, sp * 1.6f)
        if (l.index >= 0) {
            val stars = StarsDrawable(dp(if (roomy) 76 else 48), dp(8)).apply { bits = progress.stars(l, e.run.hard) }
            val image = ImageView(this).apply { setImageDrawable(stars); contentDescription = "${progress.starCount(l, e.run.hard)} of 3 stars"; setPadding(0, dp(4), 0, dp(4)) }
            if (!e.seen) { // this run's stars come one by one
                stars.bits = stars.bits and e.run.stars.inv(); var k = 0
                for (i in 0..2) if (e.run.stars shr i and 1 == 1) { val n = k++; image.postDelayed({ stars.bits = stars.bits or (1 shl i); sounds.star(n) }, 350L + n * 320) }
                e.seen = true
            }
            parts += image
        }
        if (e.text.isNotEmpty()) parts += label(e.text, sp * 0.8f).apply { setTextColor(Palette.SOFT); setLineSpacing(dp(3).toFloat(), 1f) }
        val next = Level.ALL.getOrNull(l.index + 1)?.takeIf { l.index >= 0 && progress.open(it, e.run.hard) }
        val then = ArrayList<View>()
        if (next != null) then += button("Next", ButtonStyle.PRIMARY, Icon.NEXT) { start(next, e.run.hard) }
        then += button("Again", if (next == null) ButtonStyle.PRIMARY else ButtonStyle.SECONDARY, Icon.AGAIN) { again() }
        then += button("Home", ButtonStyle.SECONDARY, Icon.HOME) { home() }
        parts += buttons(*then.toTypedArray())
        return over(*parts.toTypedArray())
    }

    /** A slab of clay in the middle, over a dimmed table. Scrolls if a small screen can't fit it. */
    private fun over(vararg parts: View): View = FrameLayout(this).apply {
        setBackgroundColor(0x70301408); isClickable = true
        addView(ScrollView(context).apply {
            background = ClayDrawable(0xFFFFE9C4.toInt(), dp(34).toFloat()); isVerticalScrollBarEnabled = false
            addView(LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER_HORIZONTAL; setPadding(dp(30), dp(if (roomy) 26 else 12), dp(30), dp(if (roomy) 32 else 20))
                for (p in parts) addView(p, if (p is NewsView) LinearLayout.LayoutParams(dp(if (roomy) 560 else 400), dp(if (roomy) 104 else 70)).apply { setMargins(0, dp(5), 0, dp(5)) } else LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT))
            }, ViewGroup.LayoutParams(WRAP_CONTENT, WRAP_CONTENT))
        }, FrameLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT, Gravity.CENTER).apply { setMargins(dp(10), dp(8), dp(10), dp(8)) })
    }

    private fun buttons(vararg b: View) = LinearLayout(this).apply { gravity = Gravity.CENTER; for (x in b) addView(x, LinearLayout.LayoutParams(WRAP_CONTENT, dp(buttonDp)).apply { setMargins(dp(5), dp(6), dp(5), dp(6)) }) }

    private fun label(s: String, size: Float) = TextView(this).apply { text = s; textSize = size; typeface = Fonts.display; setTextColor(Palette.INK); gravity = Gravity.CENTER; includeFontPadding = false; setPadding(0, dp(5), 0, dp(5)) }

    // ---- What the buttons do

    /** From everything, to effects only, to nothing, and round again. */
    private fun nextSound() {
        when { progress.muted -> { progress.muted = false; progress.noMusic = false }; progress.noMusic -> progress.muted = true; else -> progress.noMusic = true }
        showSound()
    }

    private fun showSound() {
        sounds.muted = progress.muted; music.muted = progress.muted || progress.noMusic
        sound?.look(ButtonStyle.SECONDARY, if (progress.muted) Icon.SILENT else if (progress.noMusic) Icon.SOUND else Icon.MUSIC)
        sound?.contentDescription = if (progress.muted) "Turn sound and music on" else if (progress.noMusic) "Turn sound off" else "Turn music off"
    }

    /** What the run earned so far is the player's, however it ends. */
    private fun keep() { view.run?.let(progress::keep) }

    private fun home() {
        keep(); window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        view.rest(progress.furthest().place); music.play("home"); show(Card.TITLE)
    }

    private fun start(l: Level, tough: Boolean = hard) {
        keep(); hard = tough && l.index >= 0
        view.start(Run(l, Random.nextInt(), progress.tool, progress.tries(l), hard))
        music.play(if (l.boss != null) "boss" else l.place.name.lowercase()); show(Card.NEWS)
    }

    private fun again() { view.run?.let { start(it.level, it.hard) } }

    /** Stops a live run and shows how to carry on. Does nothing on the other screens. */
    private fun hold() {
        val run = view.run ?: return
        if (card != null || run.over) return
        keep(); view.letGo(); view.held = true; window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON); show(Card.PAUSE)
    }

    private fun carryOn() { window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON); show(null); view.carryOn() }

    private fun onOver(run: Run) {
        val l = run.level; val best = progress.best; val hadLong = progress.longOpen; val hadHard = progress.hardOpen; val had = progress.stars(l, run.hard)
        val won = progress.keep(run); val now = progress.stars(l, run.hard)
        val title = when { l.index < 0 -> if (run.wavesStood > best) "New best!" else "Well stood!"; run.won -> if (l == Level.ALL.last()) "The pot is safe!" else if (l.boss != null) "${l.boss.title} is squashed!" else "Squashed them!"; had != 0 -> "Good try!"; else -> "Nearly there!" }
        val text = buildList {
            if (l.index < 0) add("You stood ${run.wavesStood} waves. Your best is ${progress.best}.")
            else if (!run.won) add("Next time will be a little easier.")
            else { if (now and 2 == 0) add("Keep every rolling pin for a star."); if (now and 4 == 0) add("Lose ${l.mayLose} or fewer clay friends for a star.") }
            for (t in won) add("New on the workbench: ${t.title}!")
            if (!hadLong && progress.longOpen) add("The Long Table is open!")
            if (!hadHard && progress.hardOpen) add("Now try them all twice fired!")
        }.joinToString("\n")
        ended = Ended(run, title, text); window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON); show(Card.END)
    }

    // ---- Android

    override fun onResume() { super.onResume(); if (card != Card.LEVELS && card != Card.BOOK && card != Card.TOOLS) view.wake(); sounds.resume(); music.resume() }
    override fun onPause() { hold(); view.sleep(); sounds.pause(); music.pause(); super.onPause() }
    override fun onDestroy() { view.release(); sounds.release(); music.release(); super.onDestroy() }

    override fun onWindowFocusChanged(hasFocus: Boolean) { super.onWindowFocusChanged(hasFocus); if (hasFocus) goFullscreen() else hold() } // notification shade, a call, recents

    /** Back pauses a run, then leaves it. On the first screen it's Android's own Back, which leaves the app. */
    private fun back() { if (card == null) hold() else home() }

    @SuppressLint("GestureBackNavigation") // Android 12 and below only; backListener does the job after that
    @Deprecated("Android 13 and up use backListener instead")
    override fun onBackPressed() {
        @Suppress("DEPRECATION")
        if (card == Card.TITLE) super.onBackPressed() else back()
    }
}
