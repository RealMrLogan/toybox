package io.github.realmrlogan.moonmelt.screens

import android.animation.ValueAnimator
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
import io.github.realmrlogan.moonmelt.ButtonStyle
import io.github.realmrlogan.moonmelt.Fonts
import io.github.realmrlogan.moonmelt.Icon
import io.github.realmrlogan.moonmelt.OneStar
import io.github.realmrlogan.moonmelt.Palette
import io.github.realmrlogan.moonmelt.PaneDrawable
import io.github.realmrlogan.moonmelt.StarsDrawable
import io.github.realmrlogan.moonmelt.glassButton
import io.github.realmrlogan.moonmelt.look
import io.github.realmrlogan.moonmelt.play.Glim
import io.github.realmrlogan.moonmelt.play.Night
import io.github.realmrlogan.moonmelt.play.PER_PLACE
import io.github.realmrlogan.moonmelt.play.Place
import io.github.realmrlogan.moonmelt.play.Progress
import io.github.realmrlogan.moonmelt.play.Run
import io.github.realmrlogan.moonmelt.play.Tint
import io.github.realmrlogan.moonmelt.scene.picture
import kotlin.random.Random

/** The whole game on one screen: the jar, with the first screen or another card over it. */
class PlayActivity : Activity() {
    /** What is over the jar. */
    private enum class Card { TITLE, NIGHTS, ANIMALS, JARS, PAUSE, END }

    private val backListener = BackListener(this, ::back)
    private val progress by lazy { Progress(PrefsStore(this)) }
    private lateinit var sounds: Sounds
    private val music by lazy { Music(this, loudness = 0.45f) }
    private lateinit var view: PlayView
    private lateinit var root: FrameLayout
    private val art by lazy { CardArt(this) }

    /** Null during a run. */
    private var card: Card? = Card.TITLE
    private var shown: View? = null
    private lateinit var pause: Button
    private lateinit var breath: BreathButton
    private var ended: Ended? = null
    private var filling: ValueAnimator? = null

    /** What the card after a night says. Kept, so that turning the screen doesn't change it. */
    private class Ended(val run: Run, val title: String, val text: String, val before: Float, val after: Float, var seen: Boolean = false)

    private val roomy get() = resources.configuration.smallestScreenWidthDp >= 600 // a tablet
    private val upright get() = resources.configuration.run { screenHeightDp > screenWidthDp }
    private val buttonDp get() = if (roomy) 68 else 54
    private val sp get() = if (roomy) 26f else 19f

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        paintsEverything()
        Fonts.load(assets)
        window.attributes = window.attributes.apply { layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS }
        sounds = Sounds(assets)
        view = PlayView(this, sounds, onChange = { breath.show(it) }, onOver = ::onOver)
        root = FrameLayout(this)
        setContentView(root)
        root.setOnApplyWindowInsetsListener { _, insets ->
            val hole = insets.displayCutout
            view.clearOfCamera((hole?.safeInsetLeft ?: 0).toFloat(), (hole?.safeInsetRight ?: 0).toFloat())
            root.setPadding(0, 0, 0, 0); placeButtons(); shown?.let(::clearOfCamera)
            insets
        }
        layOut()
        showSound()
        home()
    }

    /** Builds what's round the jar for the screen as it is now. The jar itself is the same view throughout. */
    private fun layOut() {
        root.removeAllViews()
        root.addView(view)
        breath = BreathButton(this) { view.run?.blow() }.also { b -> view.run?.let(b::show) }
        pause = button("", ButtonStyle.SECONDARY, Icon.PAUSE, says = "Pause") { hold() }
        root.addView(breath); root.addView(pause)
        placeButtons()
        shown = null
    }

    private fun placeButtons() {
        val right = view.safeRight.toInt()
        pause.layoutParams = FrameLayout.LayoutParams(dp(buttonDp), dp(buttonDp), Gravity.TOP or Gravity.END).apply { setMargins(0, dp(10), dp(12) + right, 0) }
        val size = dp(if (roomy) 124 else if (upright) 84 else 92)
        breath.layoutParams = FrameLayout.LayoutParams(size, size, Gravity.BOTTOM or Gravity.END).apply { setMargins(0, 0, dp(if (upright) 6 else 12) + right, dp(if (upright) 4 else 12)) }
    }

    private fun clearOfCamera(v: View) { val s = maxOf(view.safeLeft, view.safeRight).toInt(); v.setPadding(s, 0, s, 0) }

    override fun onConfigurationChanged(c: Configuration) {
        super.onConfigurationChanged(c)
        layOut(); show(card)
    }

    // ---- Cards, made when they're shown

    private fun show(what: Card?) {
        card = what
        shown?.let(root::removeView)
        shown = when (what) { Card.TITLE -> title(); Card.NIGHTS -> nights(); Card.ANIMALS -> animals(); Card.JARS -> jars(); Card.PAUSE -> paused(); Card.END -> end(); null -> null }
        shown?.let { root.addView(it, FrameLayout.LayoutParams(MATCH_PARENT, MATCH_PARENT)); if (what != Card.PAUSE && what != Card.END) clearOfCamera(it) }
        val playing = what == null
        pause.showIf(playing); breath.showIf(playing)
        backListener.listen(what != Card.TITLE)
        if (what == Card.NIGHTS || what == Card.ANIMALS || what == Card.JARS) view.sleep() else view.wake() // those cover it
        if (playing) view.requestFocus()
    }

    private fun button(label: String, style: ButtonStyle, icon: Icon? = null, says: String = label, size: Float = sp, onClick: () -> Unit) =
        glassButton(this, label, style, icon, says, size) { sounds.tap(); onClick() }.apply { isSoundEffectsEnabled = false }

    private fun title(): View {
        val w = resources.configuration.screenWidthDp
        val play = button("Play", ButtonStyle.PRIMARY, Icon.PLAY, says = "Play ${progress.furthest.title}", size = if (roomy) 42f else 31f) { start(progress.furthest) }
        play.setPadding(dp(if (roomy) 46 else 32), 0, dp(if (roomy) 56 else 40), dp(4)); play.look(ButtonStyle.PRIMARY, Icon.PLAY, if (roomy) 44 else 32)
        val small = if (roomy) 88 else 64
        val more = listOf(
            button("", ButtonStyle.SECONDARY, Icon.NIGHTS, says = "All nights") { show(Card.NIGHTS) },
            button("", ButtonStyle.SECONDARY, Icon.ANIMALS, says = "Animals") { show(Card.ANIMALS) },
            button("", ButtonStyle.SECONDARY, Icon.JARS, says = "Jars") { show(Card.JARS) },
        )
        val logo = ImageView(this).apply { setImageBitmap(assets.picture("logo")); adjustViewBounds = true; contentDescription = "Moonmelt" }
        val column = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER_HORIZONTAL; clipChildren = false
            addView(logo, LinearLayout.LayoutParams(dp((w * if (upright) 0.86f else 0.46f).toInt().coerceAtMost(640)), WRAP_CONTENT))
            addView(play, LinearLayout.LayoutParams(WRAP_CONTENT, dp(if (roomy) 108 else 78)).apply { topMargin = dp(if (roomy) 26 else 8) })
            addView(LinearLayout(context).apply { for (x in more) addView(x, LinearLayout.LayoutParams(dp(small), dp(small)).apply { setMargins(dp(8), 0, dp(8), 0) }) }, LinearLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT).apply { topMargin = dp(if (roomy) 24 else 14) })
        }
        return FrameLayout(this).apply {
            addView(column, FrameLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT, if (upright) Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL else Gravity.CENTER_VERTICAL or Gravity.START).apply {
                if (upright) bottomMargin = dp(resources.configuration.screenHeightDp / 14) else { marginStart = dp((w * 0.05f).toInt()); topMargin = dp(18) }
            })
            addView(button("Exit", ButtonStyle.SECONDARY, Icon.EXIT, says = "Exit to Toybox") { exitToToybox() }, FrameLayout.LayoutParams(WRAP_CONTENT, dp(buttonDp), Gravity.TOP or Gravity.START).apply { setMargins(dp(12), dp(10), 0, 0) })
            sound = button("", ButtonStyle.SECONDARY, Icon.SOUND) { nextSound() }
            addView(sound, FrameLayout.LayoutParams(dp(buttonDp), dp(buttonDp), Gravity.TOP or Gravity.END).apply { setMargins(0, dp(10), dp(12), 0) })
            showSound()
        }
    }

    private var sound: Button? = null

    /** A full screen of its own, with a way back and something at the other end of the top. */
    private fun page(heading: String, end: View?, body: View): View = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setBackgroundColor(0xFF1B1446.toInt())
        isClickable = true // nothing behind it can be touched
        addView(LinearLayout(context).apply {
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(12), dp(10), dp(12), dp(6))
            addView(button("", ButtonStyle.SECONDARY, Icon.BACK, says = "Back") { home() }, LinearLayout.LayoutParams(dp(buttonDp), dp(buttonDp)))
            addView(label(heading, sp * 1.3f).apply { gravity = Gravity.START }, LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f).apply { if (heading.isNotEmpty()) marginStart = dp(16) })
            if (end != null) addView(end, LinearLayout.LayoutParams(WRAP_CONTENT, dp(buttonDp)))
        })
        addView(ScrollView(context).apply { isVerticalScrollBarEnabled = false; clipToPadding = false; setPadding(dp(12), 0, dp(12), dp(16)); addView(body) }, LinearLayout.LayoutParams(MATCH_PARENT, 0, 1f))
    }

    /** Rows of things that all have one size and fill the width. */
    private fun rows(things: List<View>, across: Int, tall: Int) = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        for (line in things.chunked(across)) addView(LinearLayout(context).apply {
            for (t in line) addView(t, LinearLayout.LayoutParams(0, dp(tall), 1f).apply { setMargins(dp(5), dp(5), dp(5), dp(5)) })
            repeat(across - line.size) { addView(View(context), LinearLayout.LayoutParams(0, 1, 1f).apply { setMargins(dp(5), 0, dp(5), 0) }) }
        })
    }

    private fun starTally() = label("${progress.allStars}/${Night.ALL.size * 3}", if (upright) sp * 0.85f else sp).apply {
        setCompoundDrawablesRelativeWithIntrinsicBounds(OneStar(dp(if (roomy) 32 else 24)), null, null, null); compoundDrawablePadding = dp(6); contentDescription = "${progress.allStars} stars"
        setPadding(dp(6), 0, dp(8), 0); gravity = Gravity.CENTER_VERTICAL
    }

    private fun nights(): View {
        val open = progress.longOpen
        val long = button(if (open) (if (progress.best > 0 && (roomy || !upright)) "Long Night: ${progress.best}" else "Long Night") else "Win Night $PER_PLACE", ButtonStyle.PRIMARY, says = if (open) "The Long Night, best ${progress.best}" else "The Long Night, opens after Night $PER_PLACE", size = sp * 0.85f) { start(Night.LONG) }.apply { setPadding(dp(14), 0, dp(16), 0) }
        long.isEnabled = open; long.look(if (open) ButtonStyle.PRIMARY else ButtonStyle.LOCKED, if (open) Icon.ENDLESS else Icon.LOCK)
        val across = if (upright) 3 else 6
        val tall = if (roomy) 156 else 108
        var next: View? = null
        val body = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            for (p in Place.entries) {
                addView(label(p.title, sp).apply { gravity = Gravity.START; setPadding(dp(8), dp(12), 0, dp(2)) })
                val cards = Night.ALL.filter { it.place == p }.map { n -> NightCard(context, n, art, Palette.of(p)) { sounds.tap(); start(n) }.apply { isSoundEffectsEnabled = false; show(progress.stars(n), progress.open(n), n == progress.furthest) } }
                addView(rows(cards, across, tall)); cards.find { it.night == progress.furthest }?.let { next = it }
            }
        }
        return page("", LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL; addView(starTally()); addView(long, LinearLayout.LayoutParams(WRAP_CONTENT, dp(buttonDp))) }, body).also { v ->
            v.post { next?.let { n -> var y = 0; var q: View = n; while (q !== body) { y += q.top; q = q.parent as View }; (body.parent as ScrollView).scrollTo(0, (y - dp(tall) / 2).coerceAtLeast(0)) } }
        }
    }

    private fun animals(): View = page("Animals", null, rows(Glim.ALL.map { g -> AnimalCard(this, g, art).apply { show(progress.met(g)) } }, if (upright) 3 else 6, if (roomy) (if (upright) 230 else 250) else 128))

    private fun jars(): View = page("Jars", starTally(), rows(Tint.entries.map { t ->
        val owned = progress.owns(t); val on = t == progress.tint
        JarCard(this, t, owned, on).apply { isEnabled = owned; isSoundEffectsEnabled = false; setOnClickListener { sounds.tap(); progress.tint = t; show(Card.JARS) } }
    }, if (upright) 2 else 5, if (roomy) 270 else 142))

    private fun paused() = over(label("Paused", sp * 1.7f), buttons(
        button("Carry on", ButtonStyle.PRIMARY, Icon.PLAY) { carryOn() },
    ), buttons(
        button("Again", ButtonStyle.SECONDARY, Icon.AGAIN) { again() },
        button("Home", ButtonStyle.SECONDARY, Icon.HOME) { home() },
    ))

    private fun end(): View {
        val e = ended!!; val n = e.run.night; val long = n.index < 0
        val parts = ArrayList<View>()
        parts += label(e.title, sp * 1.6f)
        if (!long) {
            val size = dp(if (roomy) 150 else if (upright) 120 else 76)
            val moon = MoonView(this, art).apply { full = e.after }
            val stars = StarsDrawable(dp(if (roomy) 62 else 42), dp(8)).apply { bits = progress.stars(n) }
            if (!e.seen) { // the Moon fills up, then this run's stars come one by one
                moon.full = e.before
                filling = ValueAnimator.ofFloat(e.before, e.after).apply { startDelay = 300; duration = 900; addUpdateListener { moon.full = it.animatedValue as Float }; start() }
                stars.bits = progress.stars(n) and e.run.stars.inv()
                var k = 0
                for (i in 0..2) if (e.run.stars shr i and 1 == 1) { val at = k++; moon.postDelayed({ stars.bits = stars.bits or (1 shl i); sounds.star(at) }, 350L + at * 320) }
                e.seen = true
            }
            parts += LinearLayout(this).apply {
                gravity = Gravity.CENTER
                addView(moon, LinearLayout.LayoutParams(size, size).apply { marginEnd = dp(22) })
                addView(ImageView(context).apply { setImageDrawable(stars); contentDescription = "${progress.starCount(n)} of 3 stars" })
            }
        }
        if (e.text.isNotEmpty()) parts += label(e.text, sp * 0.85f).apply { setTextColor(Palette.SOFT); setLineSpacing(dp(3).toFloat(), 1f) }
        val next = Night.ALL.getOrNull(n.index + 1)?.takeIf { !long && progress.open(it) }
        val then = ArrayList<View>()
        if (next != null) then += button("Next", ButtonStyle.PRIMARY, Icon.NEXT) { start(next) }
        then += button("Again", if (next == null) ButtonStyle.PRIMARY else ButtonStyle.SECONDARY, Icon.AGAIN) { start(n) }
        then += button("Home", ButtonStyle.SECONDARY, Icon.HOME) { home() }
        if (upright && !roomy && then.size > 2) { parts += buttons(then[0]); parts += buttons(then[1], then[2]) } else parts += buttons(*then.toTypedArray())
        return over(*parts.toTypedArray())
    }

    /** A slab of glass in the middle, over a dimmed jar. Scrolls if a small screen can't fit it. */
    private fun over(vararg parts: View): View = FrameLayout(this).apply {
        setBackgroundColor(0x80100A30.toInt()); isClickable = true
        addView(ScrollView(context).apply {
            background = PaneDrawable(0xFF3A2C86.toInt(), dp(34).toFloat())
            isVerticalScrollBarEnabled = false
            addView(LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER_HORIZONTAL
                setPadding(dp(if (upright) 14 else 30), dp(if (roomy) 26 else 14), dp(if (upright) 14 else 30), dp(if (roomy) 24 else 12))
                for (p in parts) addView(p, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT))
            }, ViewGroup.LayoutParams(WRAP_CONTENT, WRAP_CONTENT))
        }, FrameLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT, Gravity.CENTER).apply { setMargins(dp(10), dp(8), dp(10), dp(8)) })
    }

    private fun buttons(vararg b: View) = LinearLayout(this).apply {
        gravity = Gravity.CENTER
        for (x in b) addView(x, LinearLayout.LayoutParams(WRAP_CONTENT, dp(buttonDp)).apply { setMargins(dp(5), dp(6), dp(5), dp(6)) })
    }

    private fun label(s: String, size: Float) = TextView(this).apply {
        text = s; textSize = size; typeface = Fonts.display; setTextColor(Palette.TEXT); gravity = Gravity.CENTER; includeFontPadding = false
        setPadding(0, dp(5), 0, dp(5))
    }

    // ---- What the buttons do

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
        sound?.look(ButtonStyle.SECONDARY, if (progress.muted) Icon.SILENT else if (progress.noMusic) Icon.SOUND else Icon.MUSIC)
        sound?.contentDescription = if (progress.muted) "Turn sound and music on" else if (progress.noMusic) "Turn sound off" else "Turn music off"
    }

    /** What the run earned so far is the player's, however it ends. */
    private fun keep() { view.run?.let(progress::keep) }

    /** How full the Moon is after some nights: a sliver at first, so that there is something to see. */
    private fun moon(won: Int) = (won + 3f) / (Night.ALL.size + 3f)

    private fun home() {
        keep()
        filling?.end()
        view.rest(progress.furthest.place, moon(progress.won)) { progress.met(it) > 0 }
        music.play("home")
        show(Card.TITLE)
    }

    private fun start(n: Night) {
        keep()
        filling?.end()
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        val run = Run(n, Random.nextInt(), progress.tries(n))
        view.start(run, progress.tint); breath.show(run)
        music.play(n.place.name.lowercase())
        show(null)
    }

    private fun again() { view.run?.let { start(it.night) } }

    /** Stops a live run and shows how to carry on. Does nothing on the other screens. */
    private fun hold() {
        val run = view.run ?: return
        if (card != null || run.over) return
        keep()
        view.letGo(); view.held = true
        window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        show(Card.PAUSE)
    }

    private fun carryOn() { window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON); show(null); view.carryOn() }

    private fun onOver(run: Run) {
        val n = run.night; val long = n.index < 0
        val best = progress.best; val won = progress.won; val hadLong = progress.longOpen; val had = progress.stars(n)
        val tints = progress.keep(run)
        val now = progress.stars(n)
        val title = when { long -> if (run.score > best) "New best!" else "What a glow!"; run.won -> if (n.index == Night.ALL.lastIndex) "The Moon is back!" else "Glowing!"; had != 0 -> "Good try!"; else -> "Nearly there!" }
        val text = buildList {
            if (long) { add("${run.score} points. Your best is ${progress.best}."); add("Biggest: ${run.biggest.title}") }
            else if (!run.won) add(if (progress.tries(n) >= 1) "The jar was full. Luna will help a bit more." else "The jar was full.")
            else { if (now and 2 == 0) add("Use ${n.par} drops or fewer for a star."); if (now and 4 == 0) add("Melt ${n.streak} in a row for a star.") }
            for (t in tints) add("New jar: ${t.title}!")
            if (!hadLong && progress.longOpen) add("The Long Night is open!")
        }.joinToString("\n")
        ended = Ended(run, title, text, moon(won), moon(progress.won))
        window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        show(Card.END)
    }

    // ---- Android

    override fun onResume() { super.onResume(); if (card == null || card == Card.TITLE || card == Card.PAUSE || card == Card.END) view.wake(); sounds.resume(); music.resume() }

    override fun onPause() { hold(); view.sleep(); sounds.pause(); music.pause(); super.onPause() }

    override fun onDestroy() { filling?.cancel(); view.release(); sounds.release(); music.release(); super.onDestroy() }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) goFullscreen() else hold() // notification shade, a call, recents
    }

    /** Back pauses a run, then leaves it. On the first screen it's Android's own Back, which leaves the app. */
    private fun back() { if (card == null) hold() else home() }

    @SuppressLint("GestureBackNavigation") // Android 12 and below only; backListener does the job after that
    @Deprecated("Android 13 and up use backListener instead")
    override fun onBackPressed() {
        @Suppress("DEPRECATION")
        if (card == Card.TITLE) super.onBackPressed() else back()
    }
}
