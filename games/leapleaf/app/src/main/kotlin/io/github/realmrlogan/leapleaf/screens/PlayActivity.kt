package io.github.realmrlogan.leapleaf.screens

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
import io.github.realmrlogan.leapleaf.ButtonStyle
import io.github.realmrlogan.leapleaf.CardDrawable
import io.github.realmrlogan.leapleaf.Fonts
import io.github.realmrlogan.leapleaf.Icon
import io.github.realmrlogan.leapleaf.OneStar
import io.github.realmrlogan.leapleaf.Palette
import io.github.realmrlogan.leapleaf.StarsDrawable
import io.github.realmrlogan.leapleaf.look
import io.github.realmrlogan.leapleaf.paperButton
import io.github.realmrlogan.leapleaf.play.BossKind
import io.github.realmrlogan.leapleaf.play.Chapter
import io.github.realmrlogan.leapleaf.play.Cut
import io.github.realmrlogan.leapleaf.play.FoeKind
import io.github.realmrlogan.leapleaf.play.PER_CHAPTER
import io.github.realmrlogan.leapleaf.play.Page
import io.github.realmrlogan.leapleaf.play.Paper
import io.github.realmrlogan.leapleaf.play.Progress
import io.github.realmrlogan.leapleaf.play.Run
import io.github.realmrlogan.leapleaf.play.Side
import io.github.realmrlogan.leapleaf.scene.picture
import kotlin.random.Random

/** The whole game on one screen: the book, with the first screen or another card over it. */
class PlayActivity : Activity() {
    /** What is over the book. */
    private enum class Card { TITLE, PAGES, GANG, PAPERS, PAUSE, END }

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

    /** What the card after a climb says. Kept, so that turning the screen doesn't change it. */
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

    /** Builds what's over the book for the screen as it is now. The book itself is the same view throughout. */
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
        shown = when (what) { Card.TITLE -> title(); Card.PAGES -> pages(); Card.GANG -> gang(); Card.PAPERS -> papers(); Card.PAUSE -> paused(); Card.END -> end(); null -> null }
        shown?.let { root.addView(it, FrameLayout.LayoutParams(MATCH_PARENT, MATCH_PARENT)); if (what != Card.PAUSE && what != Card.END) clearOfCamera(it) }
        val playing = what == null
        pause.showIf(playing)
        backListener.listen(what != Card.TITLE)
        if (what == Card.PAGES || what == Card.GANG || what == Card.PAPERS) view.sleep() else view.wake() // those cover it
        if (playing) view.requestFocus()
    }

    private fun button(label: String, style: ButtonStyle, icon: Icon? = null, says: String = label, size: Float = sp, onClick: () -> Unit) =
        paperButton(this, label, style, icon, says, size) { sounds.tap(); onClick() }.apply { isSoundEffectsEnabled = false }

    private fun title(): View {
        val w = resources.configuration.screenWidthDp
        val play = button("Play", ButtonStyle.PRIMARY, Icon.PLAY, says = "Play ${name(progress.furthest)}", size = if (roomy) 42f else 31f) { start(progress.furthest) }
        play.setPadding(dp(if (roomy) 46 else 32), 0, dp(if (roomy) 56 else 40), dp(4)); play.look(ButtonStyle.PRIMARY, Icon.PLAY, if (roomy) 44 else 32)
        val small = if (roomy) 88 else 64
        val more = listOf(
            button("", ButtonStyle.SECONDARY, Icon.BOOK, says = "All pages") { show(Card.PAGES) },
            button("", ButtonStyle.SECONDARY, Icon.PAPERS, says = "Papers") { show(Card.PAPERS) },
            button("", ButtonStyle.SECONDARY, Icon.GANG, says = "The Drawer Gang") { show(Card.GANG) },
        )
        val logo = ImageView(this).apply { setImageBitmap(assets.picture("logo")); adjustViewBounds = true; contentDescription = "Leapleaf" }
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
        setBackgroundColor(0xFFEBDCC3.toInt())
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

    private fun starTally() = label("${progress.allStars}/${(if (progress.backOpen) 6 else 3) * Page.ALL.size}", if (upright) sp * 0.85f else sp).apply {
        setCompoundDrawablesRelativeWithIntrinsicBounds(OneStar(dp(if (roomy) 32 else 24)), null, null, null); compoundDrawablePadding = dp(6); contentDescription = "${progress.allStars} stars"
        setPadding(dp(6), 0, dp(8), 0); gravity = Gravity.CENTER_VERTICAL
    }

    private fun name(p: Page) = if (p.back) "Back of ${p.title.lowercase()}" else p.title

    private fun pages(): View {
        val open = progress.endlessOpen
        val endless = button(if (open) (if (progress.best > 0 && (roomy || !upright)) "Endless: ${progress.best}" else "Endless") else "Climb page $PER_CHAPTER", ButtonStyle.PRIMARY, says = if (open) "The Endless Scroll, best ${progress.best}" else "The Endless Scroll, opens after page $PER_CHAPTER", size = sp * 0.85f) { start(Page.ENDLESS) }.apply { setPadding(dp(14), 0, dp(16), dp(6)) }
        endless.isEnabled = open; endless.look(if (open) ButtonStyle.PRIMARY else ButtonStyle.LOCKED, if (open) Icon.ENDLESS else Icon.LOCK)
        val tall = if (roomy) 132 else 96; val furthest = progress.furthest
        var next: View? = null
        val body = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            fun heading(s: String, size: Float = sp) = addView(label(s, size).apply { gravity = Gravity.START; setPadding(dp(8), dp(14), 0, dp(4)) })
            for (part in if (progress.backOpen) listOf(Page.ALL, Page.BACK) else listOf(Page.ALL)) {
                if (part === Page.BACK) heading("The back of the book", sp * 1.3f)
                for (ch in Chapter.entries) {
                    heading(ch.title)
                    val cards = part.filter { it.chapter == ch }.map { p -> PageCard(context, p, art, Palette.of(ch), progress.stars(p), progress.open(p), p === furthest) { sounds.tap(); start(p) }.apply { isSoundEffectsEnabled = false } }
                    addView(rows(cards, if (upright) (if (roomy) 5 else 4) else 5, tall)); cards.find { it.page === furthest }?.let { next = it }
                }
            }
            if (!progress.backOpen) heading("Climb page ${Page.ALL.size} to turn the whole book over")
        }
        return page("", LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL; addView(starTally()); addView(endless, LinearLayout.LayoutParams(WRAP_CONTENT, dp(buttonDp))) }, body).also { v ->
            v.post { next?.let { n -> var y = 0; var q: View = n; while (q !== body) { y += q.top; q = q.parent as View }; (body.parent as ScrollView).scrollTo(0, (y - dp(tall)).coerceAtLeast(0)) } }
        }
    }

    private fun gang(): View {
        val reached = { index: Int -> progress.stars(Page.ALL[index]) != 0 }
        val small = FoeKind.entries.map { k ->
            val n = progress.met(k); val first = Page.ALL.first { p -> p.cuts.any { it == HOME[k.ordinal] } }.index
            FoeCard(this, k.title, if (k.stomp) (if (n > 0) "Jumped on x$n" else "Jump on it") else "Keep off!", art.foe(k), n > 0 || reached(first), k.ordinal)
        }
        val big = BossKind.entries.map { k -> val at = k.ordinal * PER_CHAPTER + PER_CHAPTER - 1; val beaten = reached(at); FoeCard(this, k.title, if (k == BossKind.SHREDDER) "Eats whole books" else Chapter.entries[k.ordinal].title, art.boss(k), beaten, 10 + k.ordinal, big = true) }
        return page("The Drawer Gang", null, rows(small + big, if (upright) 2 else if (roomy) 4 else 3, if (roomy) 236 else 158))
    }

    private fun papers(): View = page("Papers", starTally(), rows(Paper.entries.map { t ->
        val owned = progress.owns(t)
        PaperCard(this, t, owned, t == progress.paper, art).apply { isEnabled = owned; isSoundEffectsEnabled = false; setOnClickListener { sounds.tap(); progress.paper = t; show(Card.PAPERS) } }
    }, if (upright) (if (roomy) 3 else 2) else 4, if (roomy) 200 else 136))

    private fun paused() = over(label("Paused", sp * 1.7f), buttons(
        button("Carry on", ButtonStyle.PRIMARY, Icon.PLAY) { carryOn() },
    ), buttons(
        button("Again", ButtonStyle.SECONDARY, Icon.AGAIN) { again() },
        button("Home", ButtonStyle.SECONDARY, Icon.HOME) { home() },
    ))

    private fun end(): View {
        val e = ended!!; val p = e.run.page
        val parts = ArrayList<View>()
        parts += label(e.title, sp * 1.6f)
        if (!p.endless) {
            val size = dp(if (roomy) 150 else if (upright) 110 else 76)
            val tuck = ImageView(this).apply { setImageBitmap(art.tuck(progress.paper, e.run.side == Side.NIGHT, up = e.run.won)) }
            val stars = StarsDrawable(dp(if (roomy) 62 else 42), dp(8)).apply { bits = progress.stars(p) }
            if (!e.seen) { // this climb's stars come one by one
                stars.bits = progress.stars(p) and e.run.stars.inv()
                var k = 0
                for (i in 0..2) if (e.run.stars shr i and 1 == 1) { val at = k++; tuck.postDelayed({ stars.bits = stars.bits or (1 shl i); sounds.star(at) }, 350L + at * 320) }
                e.seen = true
            }
            parts += LinearLayout(this).apply {
                gravity = Gravity.CENTER
                addView(tuck, LinearLayout.LayoutParams(size, size).apply { marginEnd = dp(18) })
                addView(ImageView(context).apply { setImageDrawable(stars); contentDescription = "${progress.starCount(p)} of 3 stars" })
            }
        }
        if (e.text.isNotEmpty()) parts += label(e.text, sp * 0.85f).apply { setTextColor(Palette.SOFT); setLineSpacing(dp(3).toFloat(), 1f) }
        val next = (if (p.back) Page.BACK else Page.ALL).getOrNull(p.index + 1)?.takeIf { !p.endless && progress.open(it) } ?: Page.BACK[0].takeIf { e.run.won && !p.back && p.index == Page.ALL.lastIndex }
        val then = ArrayList<View>()
        if (next != null) then += button("Next", ButtonStyle.PRIMARY, Icon.NEXT) { start(next) }
        then += button("Again", if (next == null) ButtonStyle.PRIMARY else ButtonStyle.SECONDARY, Icon.AGAIN) { start(p) }
        then += button("Home", ButtonStyle.SECONDARY, Icon.HOME) { home() }
        if (upright && !roomy && then.size > 2) { parts += buttons(then[0]); parts += buttons(then[1], then[2]) } else parts += buttons(*then.toTypedArray())
        return over(*parts.toTypedArray())
    }

    /** A big card in the middle, over the dimmed page. Scrolls if a small screen can't fit it. */
    private fun over(vararg parts: View): View = FrameLayout(this).apply {
        setBackgroundColor(0x90180C30.toInt()); isClickable = true
        addView(ScrollView(context).apply {
            background = CardDrawable(0xFFF3E4C8.toInt(), dp(9).toFloat())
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
        view.rest(progress.furthest.chapter, progress.paper)
        music.play("home")
        show(Card.TITLE)
    }

    private fun start(p: Page) {
        keep()
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        val run = Run(p, progress.tries(p), Random.nextInt())
        view.start(run, progress.paper, progress.best)
        music.play(view.chapter.name.lowercase())
        show(null)
    }

    private fun again() { view.run?.let { start(it.page) } }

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
        val p = run.page; val best = progress.best; val hadEndless = progress.endlessOpen; val hadBack = progress.backOpen; val had = progress.stars(p)
        val papers = progress.keep(run)
        val now = progress.stars(p); val last = p.index == Page.ALL.lastIndex
        val title = when {
            p.endless -> if (run.high.toInt() > best) "New best!" else "What a climb!"
            run.won -> if (last) "The book is saved!" else if (p.boss != null) "${p.boss.title} is beaten!" else "${p.title} climbed!"
            p.boss != null && run.boss != null -> "So close!"
            had != 0 -> "Good try!"
            else -> "Nearly there!"
        }
        val text = buildList {
            if (p.endless) add("You got to ${run.high.toInt()}. Your best is ${progress.best}.")
            else if (!run.won) add(when (progress.tries(p)) { 0, 1 -> if (run.boss != null) "Land on it when its side is up." else "You climbed ${(run.high / p.long * 100).toInt().coerceIn(0, 99)}% of the page."; 2, 5, 8 -> "Here's one more heart for you."; 3 -> "Take a lucky crane with you."; else -> "Your extra hearts are ready." })
            else {
                if (now and 2 == 0) add("Gold scraps: ${Integer.bitCount(progress.scraps(p))} of 3. Find them all for a star.")
                if (now and 4 == 0) add("Lose no hearts for a star.")
            }
            for (t in papers) add("New paper: ${t.title}!")
            if (!hadEndless && progress.endlessOpen) add("The Endless Scroll is open!")
            if (!hadBack && progress.backOpen) add("Now turn the whole book over. There are 60 more pages on the back!")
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
        /** Where each of the gang is first met. */
        val HOME = arrayOf(Cut.CLIPS, Cut.TACKS, Cut.SNIPS, Cut.BLOTS, Cut.PUNCHES, Cut.RUBBERS)
    }
}
