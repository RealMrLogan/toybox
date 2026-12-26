package io.github.realmrlogan.dabblewing.screens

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
import io.github.realmrlogan.dabblewing.ButtonStyle
import io.github.realmrlogan.dabblewing.DabDrawable
import io.github.realmrlogan.dabblewing.Fonts
import io.github.realmrlogan.dabblewing.Icon
import io.github.realmrlogan.dabblewing.OneStar
import io.github.realmrlogan.dabblewing.Palette
import io.github.realmrlogan.dabblewing.StarsDrawable
import io.github.realmrlogan.dabblewing.dabButton
import io.github.realmrlogan.dabblewing.lift
import io.github.realmrlogan.dabblewing.look
import io.github.realmrlogan.dabblewing.play.BossKind
import io.github.realmrlogan.dabblewing.play.Coat
import io.github.realmrlogan.dabblewing.play.Cut
import io.github.realmrlogan.dabblewing.play.FoeKind
import io.github.realmrlogan.dabblewing.play.Level
import io.github.realmrlogan.dabblewing.play.PER_PLACE
import io.github.realmrlogan.dabblewing.play.Place
import io.github.realmrlogan.dabblewing.play.Progress
import io.github.realmrlogan.dabblewing.play.Run
import io.github.realmrlogan.dabblewing.scene.Pose
import io.github.realmrlogan.dabblewing.scene.file
import io.github.realmrlogan.dabblewing.scene.picture
import kotlin.random.Random

/** The whole game on one screen: the hills, with the first screen or another card over them. */
class PlayActivity : Activity() {
    /** What is over the hills. */
    private enum class Card { TITLE, HILLS, SMUDGES, COATS, PAUSE, END }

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
    private var ended: Ended? = null

    /** What the card after a run says. Kept, so that turning the screen doesn't change it. */
    private class Ended(val run: Run, val title: String, val text: String, var seen: Boolean = false)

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
        view = PlayView(this, sounds, onBoss = { music.play("boss") }, onOver = ::onOver)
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

    /** Builds what's over the hills for the screen as it is now. The hills themselves are the same view throughout. */
    private fun layOut() {
        root.removeAllViews()
        root.addView(view)
        pause = button("", ButtonStyle.SECONDARY, Icon.PAUSE, says = "Pause") { hold() }
        root.addView(pause)
        placeButtons()
        shown = null
    }

    private fun placeButtons() {
        val right = view.safeRight.toInt()
        pause.layoutParams = FrameLayout.LayoutParams(dp(buttonDp), dp(buttonDp), Gravity.TOP or Gravity.END).apply { setMargins(0, dp(10), dp(12) + right, 0) }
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
        shown = when (what) { Card.TITLE -> title(); Card.HILLS -> hillList(); Card.SMUDGES -> smudges(); Card.COATS -> coats(); Card.PAUSE -> paused(); Card.END -> end(); null -> null }
        shown?.let { root.addView(it, FrameLayout.LayoutParams(MATCH_PARENT, MATCH_PARENT)); if (what != Card.PAUSE && what != Card.END) clearOfCamera(it) }
        val playing = what == null
        pause.showIf(playing)
        backListener.listen(what != Card.TITLE)
        if (what == Card.HILLS || what == Card.SMUDGES || what == Card.COATS) view.sleep() else view.wake() // those cover it
        if (playing) view.requestFocus()
    }

    private fun button(label: String, style: ButtonStyle, icon: Icon? = null, says: String = label, size: Float = sp, onClick: () -> Unit) =
        dabButton(this, label, style, icon, says, size) { sounds.tap(); onClick() }.apply { isSoundEffectsEnabled = false }

    private fun title(): View {
        val w = resources.configuration.screenWidthDp
        val play = button("Play", ButtonStyle.PRIMARY, Icon.PLAY, says = "Play ${name(progress.furthest)}", size = if (roomy) 42f else 31f) { start(progress.furthest) }
        play.setPadding(dp(if (roomy) 46 else 32), 0, dp(if (roomy) 56 else 40), dp(4)); play.look(ButtonStyle.PRIMARY, Icon.PLAY, if (roomy) 44 else 32)
        val small = if (roomy) 88 else 64
        val more = listOf(
            button("", ButtonStyle.SECONDARY, Icon.HILLS, says = "All hills") { show(Card.HILLS) },
            button("", ButtonStyle.SECONDARY, Icon.BRUSH, says = "Coats") { show(Card.COATS) },
            button("", ButtonStyle.SECONDARY, Icon.SMUDGE, says = "The Smudges") { show(Card.SMUDGES) },
        )
        val logo = ImageView(this).apply { setImageBitmap(assets.picture("logo")); adjustViewBounds = true; contentDescription = "Dabblewing" }
        val column = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER_HORIZONTAL; clipChildren = false
            addView(logo, LinearLayout.LayoutParams(dp((w * if (upright) 0.90f else 0.50f).toInt().coerceAtMost(720)), WRAP_CONTENT))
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
        setBackgroundColor(Palette.SHEET)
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

    private fun starTally() = label("${progress.allStars}/${(if (progress.moonOpen) 6 else 3) * Level.ALL.size}", if (upright) sp * 0.85f else sp).apply {
        setCompoundDrawablesRelativeWithIntrinsicBounds(OneStar(dp(if (roomy) 32 else 24)), null, null, null); compoundDrawablePadding = dp(6); contentDescription = "${progress.allStars} stars"
        setPadding(dp(6), 0, dp(8), 0); gravity = Gravity.CENTER_VERTICAL
    }

    private fun name(l: Level) = if (l.moon) "${l.title} by moonlight" else l.title

    private fun hillList(): View {
        val open = progress.endlessOpen
        val endless = button(if (open) (if (progress.best > 0 && (roomy || !upright)) "The Long Way: ${progress.best}" else "The Long Way") else "Finish hill $PER_PLACE", ButtonStyle.PRIMARY, says = if (open) "The Long Way, best ${progress.best}" else "The Long Way, opens after hill $PER_PLACE", size = sp * 0.85f) { start(Level.ENDLESS) }.apply { setPadding(dp(14), 0, dp(16), dp(6)) }
        endless.isEnabled = open; endless.look(if (open) ButtonStyle.PRIMARY else ButtonStyle.LOCKED, if (open) Icon.ENDLESS else Icon.LOCK)
        val tall = if (roomy) 132 else 96; val furthest = progress.furthest
        var next: View? = null
        val body = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            fun heading(s: String, size: Float = sp) = addView(label(s, size).apply { gravity = Gravity.START; setPadding(dp(8), dp(14), 0, dp(4)) })
            for (part in if (progress.moonOpen) listOf(Level.ALL, Level.MOON) else listOf(Level.ALL)) {
                if (part === Level.MOON) heading("By moonlight", sp * 1.3f)
                for (p in Place.entries) {
                    heading(p.title)
                    val cards = part.filter { it.place == p }.map { l -> HillCard(context, l, art, if (l.moon) lift(Palette.of(p), -0.35f) else Palette.of(p), progress.stars(l), progress.open(l), l === furthest) { sounds.tap(); start(l) }.apply { isSoundEffectsEnabled = false } }
                    addView(rows(cards, if (upright) 3 else if (roomy) 9 else 5, tall)); cards.find { it.level === furthest }?.let { next = it }
                }
            }
            if (!progress.moonOpen) heading("Finish hill ${Level.ALL.size} to see the hills by moonlight")
        }
        return page("", LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL; addView(starTally()); addView(endless, LinearLayout.LayoutParams(WRAP_CONTENT, dp(buttonDp))) }, body).also { v ->
            v.post { next?.let { n -> var y = 0; var q: View = n; while (q !== body) { y += q.top; q = q.parent as View }; (body.parent as ScrollView).scrollTo(0, (y - dp(tall)).coerceAtLeast(0)) } }
        }
    }

    private fun smudges(): View {
        val reached = { index: Int -> progress.stars(Level.ALL[index]) != 0 }
        val small = FoeKind.entries.map { k ->
            val n = progress.met(k); val first = Level.ALL.first { FOUND[k.ordinal] in it.cuts }.index
            FoeCard(this, if (n > 0) "${k.title} x$n" else k.title, k.how, art.foe(k), n > 0 || reached(first), k.ordinal)
        }
        val big = BossKind.entries.map { k -> FoeCard(this, k.title, Place.entries[k.ordinal].title, art.boss(k), reached(k.ordinal * PER_PLACE + PER_PLACE - 1), 10 + k.ordinal, big = true) }
        return page("The Smudges", null, rows(small + big, if (upright) 2 else if (roomy) 5 else 4, if (roomy) 236 else 158))
    }

    private fun coats(): View = page("Coats", starTally(), rows(Coat.entries.map { t ->
        val owned = progress.owns(t)
        CoatCard(this, t, owned, t == progress.coat, art).apply { isEnabled = owned; isSoundEffectsEnabled = false; setOnClickListener { sounds.tap(); progress.coat = t; show(Card.COATS) } }
    }, if (upright) (if (roomy) 3 else 2) else 4, if (roomy) 200 else 136))

    private fun paused() = over(label("Paused", sp * 1.7f), buttons(
        button("Carry on", ButtonStyle.PRIMARY, Icon.PLAY) { carryOn() },
    ), buttons(
        button("Again", ButtonStyle.SECONDARY, Icon.AGAIN) { again() },
        button("Home", ButtonStyle.SECONDARY, Icon.HOME) { home() },
    ))

    private fun end(): View {
        val e = ended!!; val p = e.run.level
        val parts = ArrayList<View>()
        parts += label(e.title, sp * 1.6f)
        if (!p.endless) {
            val size = dp(if (roomy) 150 else if (upright) 110 else 76)
            val dab = ImageView(this).apply { setImageBitmap(art.dab(progress.coat, if (e.run.won) Pose.CHEER else Pose.DIZZY)) }
            val stars = StarsDrawable(dp(if (roomy) 62 else 42), dp(8)).apply { bits = progress.stars(p) }
            if (!e.seen) { // this run's stars come one by one
                stars.bits = progress.stars(p) and e.run.stars.inv()
                var k = 0
                for (i in 0..2) if (e.run.stars shr i and 1 == 1) { val at = k++; dab.postDelayed({ stars.bits = stars.bits or (1 shl i); sounds.star(at) }, 350L + at * 320) }
                e.seen = true
            }
            parts += LinearLayout(this).apply {
                gravity = Gravity.CENTER
                addView(dab, LinearLayout.LayoutParams(size, size).apply { marginEnd = dp(18) })
                addView(ImageView(context).apply { setImageDrawable(stars); contentDescription = "${progress.starCount(p)} of 3 stars" })
            }
        }
        if (e.text.isNotEmpty()) parts += label(e.text, sp * 0.85f).apply { setTextColor(Palette.SOFT); setLineSpacing(dp(3).toFloat(), 1f) }
        val next = (if (p.moon) Level.MOON else Level.ALL).getOrNull(p.index + 1)?.takeIf { !p.endless && progress.open(it) } ?: Level.MOON[0].takeIf { e.run.won && !p.moon && p.index == Level.ALL.lastIndex }
        val then = ArrayList<View>()
        if (next != null) then += button("Next", ButtonStyle.PRIMARY, Icon.NEXT) { start(next) }
        then += button("Again", if (next == null) ButtonStyle.PRIMARY else ButtonStyle.SECONDARY, Icon.AGAIN) { start(p) }
        then += button("Home", ButtonStyle.SECONDARY, Icon.HOME) { home() }
        if (upright && !roomy && then.size > 2) { parts += buttons(then[0]); parts += buttons(then[1], then[2]) } else parts += buttons(*then.toTypedArray())
        return over(*parts.toTypedArray())
    }

    /** A big card in the middle, over the dimmed hills. Scrolls if a small screen can't fit it. */
    private fun over(vararg parts: View): View = FrameLayout(this).apply {
        setBackgroundColor(0x8022243C.toInt()); isClickable = true
        addView(ScrollView(context).apply {
            background = DabDrawable(Palette.PAPER, dp(8).toFloat(), round = 0.12f, line = 0xFF9A98A8.toInt())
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
        for (x in b) addView(x, LinearLayout.LayoutParams(WRAP_CONTENT, dp(buttonDp)).apply { setMargins(dp(5), dp(9), dp(5), dp(6)) })
    }

    private fun label(s: String, size: Float) = TextView(this).apply {
        text = s; textSize = size; typeface = Fonts.display; setTextColor(Palette.INK); gravity = Gravity.CENTER; includeFontPadding = false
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

    private fun home() {
        keep()
        view.rest(progress.furthest, progress.coat)
        music.play("home")
        show(Card.TITLE)
    }

    private fun start(p: Level) {
        keep()
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        val run = Run(p, progress.tries(p), Random.nextInt())
        view.start(run, progress.coat, progress.best)
        music.play(view.place.file)
        show(null)
    }

    private fun again() { view.run?.let { start(it.level) } }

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
        val p = run.level; val best = progress.best; val hadEndless = progress.endlessOpen; val hadMoon = progress.moonOpen; val had = progress.stars(p)
        val coats = progress.keep(run)
        val now = progress.stars(p); val boss = run.boss
        val title = when {
            p.endless -> if (run.far.toInt() > best) "New best!" else "What a flight!"
            run.won -> if (p.index == Level.ALL.lastIndex) "The sun is out!" else if (boss != null) "${boss.kind.title} is washed off!" else "Home and dry!"
            boss != null && boss.hits < boss.whole -> "So close!"
            had != 0 -> "Good try!"
            else -> "Nearly there!"
        }
        val text = buildList {
            if (p.endless) add("You got to ${run.far.toInt()}. Your best is ${progress.best}.")
            else if (!run.won) add(when (progress.tries(p)) {
                0, 1 -> if (boss != null) "Hold on the way down to catch it up. It has to rest now and then." else "You got ${(run.far / run.hills.home * 100).toInt().coerceIn(0, 99)}% of the way home."
                2, 5, 8 -> "The rain will be a little slower now."
                3, 6 -> "Hold when you're over a slope down, and let go on the way up."
                else -> "Every good landing makes you faster."
            }) else if (boss != null) { if (now and 4 == 0) add("Never let the rain get close for a star.") }
            else {
                if (now and 2 == 0) add("Suns: ${Integer.bitCount(progress.suns(p))} of 3. Find them all for a star.")
                if (now and 4 == 0) add("Painted: ${run.percent}%. Paint ${p.paint}% for a star.")
            }
            for (t in coats) add("New coat: ${t.title}!")
            if (!hadEndless && progress.endlessOpen) add("The Long Way is open!")
            if (!hadMoon && progress.moonOpen) add("Now see the hills by moonlight. There are ${Level.MOON.size} more!")
        }.joinToString("\n")
        ended = Ended(run, title, text)
        window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        show(Card.END)
    }

    // ---- Android

    override fun onResume() { super.onResume(); if (card == null || card == Card.TITLE || card == Card.PAUSE || card == Card.END) view.wake(); sounds.resume(); music.resume() }

    override fun onPause() { hold(); view.sleep(); sounds.pause(); music.pause(); super.onPause() }

    override fun onDestroy() { view.release(); sounds.release(); music.release(); super.onDestroy() }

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

    private companion object {
        /** What each kind of Smudge comes with. */
        val FOUND = arrayOf(Cut.BLOTS, Cut.PUFFS, Cut.PUDDLES, Cut.ZAPS)
    }
}
