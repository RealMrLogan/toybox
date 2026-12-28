package io.github.realmrlogan.jitterbox.screens

import android.annotation.SuppressLint
import android.app.Activity
import android.content.res.Configuration
import android.graphics.Shader
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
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
import io.github.realmrlogan.jitterbox.ButtonStyle
import io.github.realmrlogan.jitterbox.CardDrawable
import io.github.realmrlogan.jitterbox.Fonts
import io.github.realmrlogan.jitterbox.Icon
import io.github.realmrlogan.jitterbox.OneStar
import io.github.realmrlogan.jitterbox.Palette
import io.github.realmrlogan.jitterbox.StarsDrawable
import io.github.realmrlogan.jitterbox.cardButton
import io.github.realmrlogan.jitterbox.look
import io.github.realmrlogan.jitterbox.play.JAM_AFTER
import io.github.realmrlogan.jitterbox.play.JAM_TAKES
import io.github.realmrlogan.jitterbox.play.Look
import io.github.realmrlogan.jitterbox.play.OWN_SONGS
import io.github.realmrlogan.jitterbox.play.Place
import io.github.realmrlogan.jitterbox.play.Progress
import io.github.realmrlogan.jitterbox.play.Run
import io.github.realmrlogan.jitterbox.play.Song
import io.github.realmrlogan.jitterbox.play.State
import io.github.realmrlogan.jitterbox.play.demo
import io.github.realmrlogan.jitterbox.play.jam
import io.github.realmrlogan.jitterbox.scene.fit
import io.github.realmrlogan.jitterbox.scene.picture
import kotlin.random.Random

private const val JAM_BPM = 118f

/** The whole game on one screen: the course, with the first screen or another card over it. */
class PlayActivity : Activity() {
    /** What is over the course. */
    private enum class Card { TITLE, SONGS, BOXES, STUDIO, PAUSE, END }

    /** What can be played: one of the songs, a jam session, or a song of the player's own. */
    private sealed interface Tune
    private class Record(val song: Song) : Tune
    private object Jam : Tune
    private class Mine(val slot: Int) : Tune

    private val backListener = BackListener(this, ::back)
    private val progress by lazy { Progress(PrefsStore(this)) }
    private val songs by lazy { Song.NAMES.mapIndexed { i, n -> Song.read(i, assets.open("songs/$n.txt").bufferedReader().use { it.readText() }) } }
    private lateinit var sounds: Sounds
    private val music by lazy { Music(this, loudness = .55f) }
    private val track by lazy { Track(this) }
    private lateinit var view: PlayView
    private lateinit var root: FrameLayout
    private val art by lazy { CardArt(this) }

    /** Null during a run. */
    private var card: Card? = Card.TITLE
    private var shown: View? = null
    private lateinit var pause: Button
    private lateinit var ahead: Button
    private var tune: Tune? = null
    private var ended: Ended? = null
    private var slot = 0

    /** What the card after a song says. Kept, so that turning the screen doesn't change it. */
    private class Ended(val tune: Tune, val title: String, val text: String, val won: List<Look>, /** The stars before this run, and now. */ val before: Int, val stars: Int, var seen: Boolean = false)

    private val roomy get() = resources.configuration.smallestScreenWidthDp >= 600 // a tablet
    private val buttonDp get() = if (roomy) 68 else 54
    private val sp get() = if (roomy) 27f else 20f

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        paintsEverything()
        Fonts.load(assets)
        window.attributes = window.attributes.apply { layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS }
        sounds = Sounds(assets)
        view = PlayView(this, sounds, track, progress::knows, progress::learn, onStuck = { on -> if (::ahead.isInitialized) ahead.showIf(on && card == null) }, onOver = ::onOver)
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

    /** Builds what's over the course for the screen as it is now. The course itself is the same view throughout. */
    private fun layOut() {
        root.removeAllViews()
        root.addView(view)
        pause = button("", ButtonStyle.SECONDARY, Icon.PAUSE, says = "Pause") { hold() }
        ahead = button("Skip ahead", ButtonStyle.PRIMARY, Icon.AHEAD, says = "Skip ahead to the next flag") { ahead.showIf(false); view.skipAhead() }
        ahead.showIf(false)
        root.addView(pause); root.addView(ahead)
        placeButtons()
        shown = null
    }

    private fun placeButtons() {
        val right = view.safeRight.toInt()
        pause.layoutParams = FrameLayout.LayoutParams(dp(buttonDp), dp(buttonDp), Gravity.TOP or Gravity.END).apply { setMargins(0, dp(10), dp(12) + right, 0) }
        ahead.layoutParams = FrameLayout.LayoutParams(WRAP_CONTENT, dp(buttonDp), Gravity.BOTTOM or Gravity.END).apply { setMargins(0, 0, dp(12) + right, dp(12)) }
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
        shown = when (what) { Card.TITLE -> title(); Card.SONGS -> jukebox(); Card.BOXES -> boxes(); Card.STUDIO -> studio(); Card.PAUSE -> paused(); Card.END -> end(); null -> null }
        shown?.let { root.addView(it, FrameLayout.LayoutParams(MATCH_PARENT, MATCH_PARENT)); if (what != Card.PAUSE && what != Card.END) clearOfCamera(it) }
        val playing = what == null
        pause.showIf(playing); ahead.showIf(playing && tune is Record && (view.run?.stuck ?: 0) >= SKIP_AFTER)
        backListener.listen(what != Card.TITLE)
        if (what == Card.SONGS || what == Card.BOXES || what == Card.STUDIO) view.sleep() else view.wake() // those cover it
        if (playing) view.requestFocus()
    }

    private fun button(label: String, style: ButtonStyle, icon: Icon? = null, says: String = label, size: Float = sp, onClick: () -> Unit) =
        cardButton(this, label, style, icon, says, size) { sounds.tap(); onClick() }.apply { isSoundEffectsEnabled = false }

    private fun title(): View {
        val c = resources.configuration; val next = songs[progress.furthest]
        val play = button("Play", ButtonStyle.PRIMARY, Icon.PLAY, says = "Play ${next.title}", size = if (roomy) 48f else 34f) { start(Record(next)) }
        play.setPadding(dp(if (roomy) 44 else 30), 0, dp(if (roomy) 56 else 40), dp(5)); play.look(ButtonStyle.PRIMARY, Icon.PLAY, if (roomy) 46 else 34)
        val small = if (roomy) 78 else 58
        fun more(label: String, icon: Icon, says: String, to: Card) = button(label, ButtonStyle.SECONDARY, icon, says, if (roomy) 26f else 19f) { show(to) }
        val logo = ImageView(this).apply { setImageBitmap(assets.picture("logo")); adjustViewBounds = true; contentDescription = "Jitterbox" }
        return FrameLayout(this).apply {
            addView(LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                addView(logo, LinearLayout.LayoutParams(dp((c.screenWidthDp * .56f).toInt().coerceAtMost(760)), WRAP_CONTENT))
                addView(play, LinearLayout.LayoutParams(WRAP_CONTENT, dp(if (roomy) 116 else 80)).apply { topMargin = dp(if (roomy) 40 else 14) })
                addView(LinearLayout(context).apply {
                    for (x in listOf(more("Songs", Icon.RECORD, "All songs", Card.SONGS), more("Boxes", Icon.BOX, "Boxes to hop as", Card.BOXES), more("Studio", Icon.PENCIL, "Studio, make your own songs", Card.STUDIO))) addView(x, LinearLayout.LayoutParams(WRAP_CONTENT, dp(small)).apply { marginEnd = dp(if (roomy) 14 else 8) })
                }, LinearLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT).apply { topMargin = dp(if (roomy) 26 else 12) })
            }, FrameLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT, Gravity.CENTER_VERTICAL or Gravity.START).apply { marginStart = dp((c.screenWidthDp * .045f).toInt()); topMargin = dp(if (roomy) 0 else 22) })
            addView(button("Exit", ButtonStyle.SECONDARY, Icon.EXIT, says = "Exit to Toybox") { exitToToybox() }, FrameLayout.LayoutParams(WRAP_CONTENT, dp(buttonDp), Gravity.TOP or Gravity.START).apply { setMargins(dp(12), dp(10), 0, 0) })
            sound = button("", ButtonStyle.SECONDARY, Icon.SOUND) { nextSound() }
            addView(sound, FrameLayout.LayoutParams(dp(buttonDp), dp(buttonDp), Gravity.TOP or Gravity.END).apply { setMargins(0, dp(10), dp(12), 0) })
            showSound()
        }
    }

    private var sound: Button? = null

    private fun paper(): Drawable = BitmapDrawable(resources, assets.picture("part/paper").fit(dp(if (roomy) 320 else 240))).apply { setTileModeXY(Shader.TileMode.REPEAT, Shader.TileMode.REPEAT) }

    /** A full screen of its own, with a way back and something at the other end of the top. */
    private fun page(heading: String, end: View?, body: View): View = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL; background = paper(); isClickable = true // nothing behind it can be touched
        addView(LinearLayout(context).apply {
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(12), dp(10), dp(12), dp(6))
            addView(button("", ButtonStyle.SECONDARY, Icon.BACK, says = "Back") { home() }, LinearLayout.LayoutParams(dp(buttonDp), dp(buttonDp)))
            addView(label(heading, sp * 1.4f, Palette.CREAM).apply { gravity = Gravity.START }, LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f).apply { marginStart = dp(16) })
            if (end != null) addView(end, LinearLayout.LayoutParams(WRAP_CONTENT, dp(buttonDp)))
        })
        addView(ScrollView(context).apply { isVerticalScrollBarEnabled = false; clipToPadding = false; setPadding(dp(10), 0, dp(10), dp(14)); addView(body) }, LinearLayout.LayoutParams(MATCH_PARENT, 0, 1f))
    }

    /** Rows of things that all have one size and fill the width. */
    private fun rows(things: List<View>, across: Int, tall: Int) = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        for (line in things.chunked(across)) addView(LinearLayout(context).apply {
            for (t in line) addView(t, LinearLayout.LayoutParams(0, dp(tall), 1f).apply { setMargins(dp(5), dp(5), dp(5), dp(5)) })
            repeat(across - line.size) { addView(View(context), LinearLayout.LayoutParams(0, 1, 1f).apply { setMargins(dp(5), 0, dp(5), 0) }) }
        })
    }

    private fun starTally() = label("${progress.allStars}", sp * 1.1f, Palette.CREAM).apply {
        setCompoundDrawablesRelativeWithIntrinsicBounds(OneStar(dp(if (roomy) 34 else 26)), null, null, null); compoundDrawablePadding = dp(6); contentDescription = "${progress.allStars} stars"
        setPadding(dp(6), 0, dp(10), 0); gravity = Gravity.CENTER_VERTICAL
    }

    private fun jukebox(): View {
        val first = progress.furthest; val cards = ArrayList<View>()
        for (s in songs) {
            val open = progress.open(s.index); val n = progress.starCount(s.index)
            cards += SleeveCard(this, s, s.title, "", "Song ${s.index + 1}, ${s.title}" + if (open) ", $n of 3 stars" else ", locked", art, open, s.index == first, progress.stars(s.index)) { sounds.tap(); start(Record(s)) }
        }
        val open = progress.jamOpen; val best = progress.bestJam
        cards += SleeveCard(this, null, "Jam Session", if (!open) "Finish $JAM_AFTER songs" else if (best > 0) "Best: $best bars" else "How long can you last?", if (open) "Jam Session, best $best bars" else "Jam Session, opens after $JAM_AFTER songs", art, open, false, 0) { sounds.tap(); start(Jam) }
        val tall = if (roomy) 268 else 178
        val body = rows(cards, if (roomy) 5 else 4, tall)
        return page("Songs", starTally(), body).also { v -> v.post { (body.parent as? ScrollView)?.scrollTo(0, (first / (if (roomy) 5 else 4) * dp(tall + 10) - dp(30)).coerceAtLeast(0)) } }
    }

    private fun boxes(): View = page("Boxes", starTally(), rows(Look.entries.map { l -> LookCard(this, l, art, progress.owns(l), l == progress.look) { progress.look = l; sounds.skip(); show(Card.BOXES) } }, if (roomy) 6 else 5, if (roomy) 160 else 116))

    private fun studio(): View = Studio(this, art, roomy, { l, s, i, says, f -> button(l, s, i, says, onClick = f) }, Array(OWN_SONGS, progress::own), slot, keep = { i, o -> slot = i; progress.keepOwn(i, o) }, onBack = ::home, onPlay = { slot = it; start(Mine(it)) }).apply { background = paper() }

    private fun paused() = over(label("Paused", sp * 1.8f), buttons(
        button("Carry on", ButtonStyle.PRIMARY, Icon.PLAY) { carryOn() },
    ), buttons(
        button("From the top", ButtonStyle.SECONDARY, Icon.AGAIN) { tune?.let(::start) },
        if (tune is Mine) button("Studio", ButtonStyle.SECONDARY, Icon.PENCIL) { toStudio() } else button("Home", ButtonStyle.SECONDARY, Icon.HOME) { home() },
    ))

    private fun end(): View {
        val e = ended!!; val t = e.tune; val parts = ArrayList<View>()
        parts += label(e.title, sp * 1.7f)
        if (t is Record) {
            val size = dp(if (roomy) 170 else 96); val stars = StarsDrawable(dp(if (roomy) 70 else 46), dp(10), Palette.INK and 0xFFFFFF or 0x30000000).apply { bits = e.stars }
            val who = LookView(this, progress.look, art, size)
            if (!e.seen) { // the new stars come one by one
                stars.bits = e.before; var k = 0
                for (i in 0..2) if ((e.stars and e.before.inv()) shr i and 1 == 1) { val at = k++; who.postDelayed({ stars.bits = stars.bits or (1 shl i); if (card == Card.END) sounds.star(at) }, 350L + at * 320) }
                e.seen = true
            }
            parts += LinearLayout(this).apply {
                gravity = Gravity.CENTER
                addView(who, LinearLayout.LayoutParams(size, size).apply { marginEnd = dp(16) })
                addView(ImageView(context).apply { setImageDrawable(stars); contentDescription = "${Integer.bitCount(e.stars)} of 3 stars" })
                if (!roomy && e.won.isNotEmpty()) addView(newest(e.won, 64))
            }
        }
        if (e.text.isNotEmpty()) parts += label(e.text, sp * .9f, Palette.SOFT).apply { setLineSpacing(dp(3).toFloat(), 1f) }
        if (roomy && e.won.isNotEmpty()) parts += newest(e.won, 110)
        val then = ArrayList<View>()
        val next = (t as? Record)?.let { songs.getOrNull(it.song.index + 1) }?.takeIf { progress.open(it.index) }
        if (next != null) then += button("Next", ButtonStyle.PRIMARY, Icon.NEXT, says = "Next, ${next.title}") { start(Record(next)) }
        then += button("Again", if (next == null) ButtonStyle.PRIMARY else ButtonStyle.SECONDARY, Icon.AGAIN) { start(t) }
        then += if (t is Mine) button("Studio", ButtonStyle.SECONDARY, Icon.PENCIL) { toStudio() } else button("Home", ButtonStyle.SECONDARY, Icon.HOME) { home() }
        parts += buttons(*then.toTypedArray())
        return over(*parts.toTypedArray())
    }

    /** Who can hop from now on. */
    private fun newest(won: List<Look>, size: Int) = LinearLayout(this).apply { gravity = Gravity.CENTER; for (l in won.take(4)) addView(LookView(context, l, art, dp(size)).apply { contentDescription = l.title }, LinearLayout.LayoutParams(dp(size), dp(size))) }

    /** A sheet of cream card in the middle, over a dimmed course. Scrolls if a small screen can't fit it. */
    private fun over(vararg parts: View): View = FrameLayout(this).apply {
        setBackgroundColor(0x901F1A33.toInt()); isClickable = true
        addView(ScrollView(context).apply {
            background = CardDrawable(Palette.CREAM, dp(8).toFloat())
            isVerticalScrollBarEnabled = false
            addView(LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER_HORIZONTAL
                setPadding(dp(if (roomy) 44 else 28), dp(if (roomy) 26 else 12), dp(if (roomy) 52 else 36), dp(if (roomy) 32 else 18))
                for (p in parts) addView(p, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT))
            }, ViewGroup.LayoutParams(WRAP_CONTENT, WRAP_CONTENT))
        }, FrameLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT, Gravity.CENTER).apply { setMargins(dp(10), dp(8), dp(10), dp(8)) })
    }

    private fun buttons(vararg b: View) = LinearLayout(this).apply {
        gravity = Gravity.CENTER
        for (x in b) addView(x, LinearLayout.LayoutParams(WRAP_CONTENT, dp(buttonDp)).apply { setMargins(dp(5), dp(6), dp(5), dp(6)) })
    }

    private fun label(s: String, size: Float, colour: Int = Palette.INK) = TextView(this).apply {
        text = s; textSize = size; typeface = Fonts.display; setTextColor(colour); gravity = Gravity.CENTER; includeFontPadding = false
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
        val quiet = progress.muted || progress.noMusic
        sounds.muted = progress.muted; music.muted = quiet; track.muted = quiet
        sound?.look(ButtonStyle.SECONDARY, if (progress.muted) Icon.SILENT else if (progress.noMusic) Icon.SOUND else Icon.MUSIC)
        sound?.contentDescription = if (progress.muted) "Turn sound and music on" else if (progress.noMusic) "Turn sound off" else "Turn music off"
    }

    /** What the run earned so far is the player's, however it ends. */
    private fun keep() { val r = view.run ?: return; when (val t = tune) { is Record -> progress.keep(t.song.index, r); is Jam -> progress.keepJam(r); else -> Unit } }

    private fun leave() { keep(); tune = null; window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) }

    private fun home() { leave(); rest(); music.play("home"); show(Card.TITLE) }
    private fun toStudio() { leave(); rest(); music.play("home"); show(Card.STUDIO) }
    private fun rest() = view.rest(Setup(Run(demo(songs), 126f), songs[progress.furthest].place, progress.look, null, null))

    private fun start(t: Tune) {
        keep(); tune = t; music.play(null)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        val look = progress.look
        view.start(when (t) {
            is Record -> { val s = t.song; Setup(Run(s.chart, s.bpm.toFloat()), s.place, look, s.title, s.name, guide = s.index == 0 && progress.stars(0) == 0, found = progress.notes(s.index)) }
            is Jam -> Setup(Run(jam(songs, Random), JAM_BPM, takes = JAM_TAKES), Place.entries.random(), look, "Jam Session", "jam", loops = true, jam = true)
            is Mine -> { val o = progress.own(t.slot); Setup(Run(o.chart(), JAM_BPM), o.place, look, "My song ${t.slot + 1}", "jam", loops = true) }
        })
        show(null)
    }

    /** Stops a live run and shows how to carry on. Does nothing on the other screens. */
    private fun hold() {
        val r = view.run ?: return
        if (card != null || r.lost || r.state == State.WON) return
        keep(); view.hold()
        window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        show(Card.PAUSE)
    }

    private fun carryOn() { window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON); show(null); view.carryOn() }

    private fun onOver(r: Run) {
        val t = tune ?: return; val takes = if (r.take == 1) "in one take" else "in ${r.take} takes"
        ended = when (t) {
            is Record -> {
                val i = t.song.index; val before = progress.stars(i); val hadJam = progress.jamOpen; val won = progress.keep(i, r); val now = progress.stars(i); val text = buildList {
                    add(if (r.helped) "${t.song.title}, with a little help." else "${t.song.title}, $takes.")
                    if (now and 2 == 0) add("Find all three gold notes for a star.")
                    if (now and 4 == 0) add("Do it in one take for a star.")
                    if (won.isNotEmpty()) add("New: " + won.joinToString(" and ") { it.title } + "!")
                    if (!hadJam && progress.jamOpen) add("The Jam Session is open!")
                }.joinToString("\n")
                Ended(t, if (now == 7) "Perfect!" else if (r.oneTake) "One take!" else "What a show!", text, won, before, now)
            }
            is Jam -> { val best = progress.keepJam(r); Ended(t, if (best) "New best!" else "Good jam!", "${r.bars} bars. Your best is ${progress.bestJam}.", emptyList(), 0, 0) }
            is Mine -> Ended(t, "Your song rocks!", "You played it $takes.", emptyList(), 0, 0)
        }
        window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        show(Card.END)
    }

    // ---- Android

    override fun onResume() { super.onResume(); if (card == null || card == Card.TITLE || card == Card.PAUSE || card == Card.END) view.wake(); sounds.resume(); music.resume(); track.resume() }

    override fun onPause() { hold(); view.sleep(); sounds.pause(); music.pause(); track.pause(); super.onPause() }

    override fun onDestroy() { view.release(); sounds.release(); music.release(); track.release(); super.onDestroy() }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) goFullscreen() else hold() // notification shade, a call, recents
    }

    /** Back pauses a run, then leaves it. On the first screen it's Android's own Back, which leaves the app. */
    private fun back() { if (card == null && view.run?.state != State.WON) hold() else if (tune is Mine) toStudio() else home() }

    @SuppressLint("GestureBackNavigation") // Android 12 and below only; backListener does the job after that
    @Deprecated("Android 13 and up use backListener instead")
    override fun onBackPressed() {
        @Suppress("DEPRECATION")
        if (card == Card.TITLE) super.onBackPressed() else back()
    }
}
