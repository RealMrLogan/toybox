package io.github.realmrlogan.warblewall.screens

import android.annotation.SuppressLint
import android.app.Activity
import android.content.res.Configuration
import android.graphics.Shader
import android.graphics.drawable.BitmapDrawable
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
import io.github.realmrlogan.warblewall.ButtonStyle
import io.github.realmrlogan.warblewall.Fonts
import io.github.realmrlogan.warblewall.Icon
import io.github.realmrlogan.warblewall.OneStar
import io.github.realmrlogan.warblewall.Palette
import io.github.realmrlogan.warblewall.PaneDrawable
import io.github.realmrlogan.warblewall.StarsDrawable
import io.github.realmrlogan.warblewall.look
import io.github.realmrlogan.warblewall.play.Bird
import io.github.realmrlogan.warblewall.play.Charts
import io.github.realmrlogan.warblewall.play.Glaze
import io.github.realmrlogan.warblewall.play.Hall
import io.github.realmrlogan.warblewall.play.PER_HALL
import io.github.realmrlogan.warblewall.play.Progress
import io.github.realmrlogan.warblewall.play.Run
import io.github.realmrlogan.warblewall.play.Song
import io.github.realmrlogan.warblewall.scene.fit
import io.github.realmrlogan.warblewall.scene.picture
import io.github.realmrlogan.warblewall.tileButton
import kotlin.random.Random

/** The whole game on one screen: the wall, with the first screen or another card over it. */
class PlayActivity : Activity() {
    /** What is over the wall. */
    private enum class Card { TITLE, SONGS, BIRDS, TILES, PAUSE, END }

    private val backListener = BackListener(this, ::back)
    private val progress by lazy { Progress(PrefsStore(this)) }
    private lateinit var sounds: Sounds
    private val music by lazy { Music(this, loudness = 0.4f) }
    private lateinit var view: PlayView
    private lateinit var root: FrameLayout
    private val art by lazy { CardArt(this) }

    /** Null during a run. */
    private var card: Card? = Card.TITLE
    private var shown: View? = null
    private lateinit var pause: Button
    private var ended: Ended? = null
    /** Whether the list shows the encores: the same songs, faster. */
    private var encores = false

    /** What the card after a song says. Kept, so that turning the screen doesn't change it. */
    private class Ended(val run: Run, val title: String, val text: String, val woke: Boolean, var seen: Boolean = false)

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
        view = PlayView(this, sounds, onOver = ::onOver)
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

    /** Builds what's over the wall for the screen as it is now. The wall itself is the same view throughout. */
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
        shown = when (what) { Card.TITLE -> title(); Card.SONGS -> songs(); Card.BIRDS -> birds(); Card.TILES -> tiles(); Card.PAUSE -> paused(); Card.END -> end(); null -> null }
        shown?.let { root.addView(it, FrameLayout.LayoutParams(MATCH_PARENT, MATCH_PARENT)); if (what != Card.PAUSE && what != Card.END) clearOfCamera(it) }
        val playing = what == null
        pause.showIf(playing)
        backListener.listen(what != Card.TITLE)
        if (what == Card.SONGS || what == Card.BIRDS || what == Card.TILES) view.sleep() else view.wake() // those cover it
        if (playing) view.requestFocus()
    }

    private fun button(label: String, style: ButtonStyle, icon: Icon? = null, says: String = label, size: Float = sp, onClick: () -> Unit) =
        tileButton(this, label, style, icon, says, size) { sounds.tap(); onClick() }.apply { isSoundEffectsEnabled = false }

    private fun title(): View {
        val w = resources.configuration.screenWidthDp
        val play = button("Play", ButtonStyle.PRIMARY, Icon.PLAY, says = "Play ${progress.furthest.title}", size = if (roomy) 42f else 31f) { start(progress.furthest, encore = progress.encoreOpen && progress.stars(progress.furthest) != 0) }
        play.setPadding(dp(if (roomy) 46 else 32), 0, dp(if (roomy) 56 else 40), dp(4)); play.look(ButtonStyle.PRIMARY, Icon.PLAY, if (roomy) 44 else 32)
        val small = if (roomy) 88 else 64
        val more = listOf(
            button("", ButtonStyle.SECONDARY, Icon.MUSIC, says = "All songs") { show(Card.SONGS) },
            button("", ButtonStyle.SECONDARY, Icon.BIRD, says = "Birds") { show(Card.BIRDS) },
            button("", ButtonStyle.SECONDARY, Icon.TILES, says = "Tiles") { show(Card.TILES) },
        )
        val logo = ImageView(this).apply { setImageBitmap(assets.picture("logo")); adjustViewBounds = true; contentDescription = "Warblewall" }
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
        background = BitmapDrawable(resources, assets.picture("part/wall").fit(dp(if (roomy) 96 else 72))).apply { setTileModeXY(Shader.TileMode.REPEAT, Shader.TileMode.REPEAT) }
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

    private fun starTally() = label("${progress.allStars}", sp).apply {
        setCompoundDrawablesRelativeWithIntrinsicBounds(OneStar(dp(if (roomy) 32 else 24)), null, null, null); compoundDrawablePadding = dp(6); contentDescription = "${progress.allStars} stars"
        setPadding(dp(6), 0, dp(10), 0); gravity = Gravity.CENTER_VERTICAL
    }

    private fun songs(): View {
        if (!progress.encoreOpen) encores = false
        val open = progress.longOpen; val tight = upright && !roomy
        val long = button(if (open) (if (tight) "" else if (progress.best > 0) "Long Song: ${progress.best}" else "Long Song") else "Long Song", ButtonStyle.PRIMARY, says = if (open) "The Long Song, best ${progress.best}" else "The Long Song, opens after song $PER_HALL", size = sp * 0.85f) { start(null) }
        long.isEnabled = open; long.look(if (open) ButtonStyle.PRIMARY else ButtonStyle.LOCKED, if (open) Icon.ENDLESS else Icon.LOCK)
        var next: View? = null
        val across = if (tight) 1 else 5
        val tall = if (tight) 92 else if (roomy) 190 else 138
        val first = progress.furthest
        val body = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            for (h in Hall.entries) {
                addView(heading(h.title))
                val cards = Song.ALL.filter { it.hall == h }.map { s ->
                    SongCard(context, s, art, progress.awake(s.bird), progress.open(s, encores), s == first, progress.stars(s, encores), encores) { sounds.tap(); start(s, encores) }
                }
                addView(rows(cards, across, tall)); cards.find { it.song == first }?.let { next = it }
            }
        }
        return page("", LinearLayout(this).apply {
            gravity = Gravity.CENTER_VERTICAL; addView(starTally())
            if (progress.encoreOpen) addView(button(if (tight) "" else if (encores) "Songs" else "Encores", ButtonStyle.SECONDARY, if (encores) Icon.MUSIC else Icon.FAST, says = if (encores) "Songs at their own speed" else "Encores: every song, faster", size = sp * 0.85f) { encores = !encores; show(Card.SONGS) }, LinearLayout.LayoutParams(WRAP_CONTENT, dp(buttonDp)).apply { marginEnd = dp(8) })
            addView(long, LinearLayout.LayoutParams(WRAP_CONTENT, dp(buttonDp)))
        }, body).also { v ->
            v.post { next?.let { n -> var y = 0; var q: View = n; while (q !== body) { y += q.top; q = q.parent as View }; (body.parent as ScrollView).scrollTo(0, (y - dp(tall) / 2).coerceAtLeast(0)) } }
        }
    }

    /** A hall's name on a tile of its own, so that it can be read over the wall. */
    private fun heading(s: String) = LinearLayout(this).apply {
        setPadding(dp(5), dp(12), 0, dp(2))
        addView(label(s, sp).apply { setPadding(dp(16), dp(7), dp(16), dp(7)); background = PaneDrawable(dp(12).toFloat()) })
    }

    private fun birds(): View = page("Birds", tally("${progress.birds}/${Bird.entries.size}"), rows(Song.ALL.map { s ->
        BirdCard(this, s.bird, art, progress.awake(s.bird), Palette.of(s.hall), s.title) { sing(s, it) }
    }, if (!upright) 6 else if (roomy) 5 else 3, if (roomy) 186 else 126))
    private fun tally(s: String) = label(s, sp).apply { setPadding(0, 0, dp(12), 0); gravity = Gravity.CENTER_VERTICAL }

    /** A bird sings the start of its song on the chosen instrument. */
    private fun sing(s: Song, card: BirdCard) {
        hush()
        val rows = Charts.of(s).rows; val run = ++singing
        for (i in 0 until 9) for (n in rows[i].sounds) if (n.layer == 0) root.postDelayed({ if (run == singing && this.card == Card.BIRDS) { sounds.note(n); if (n.volume > .7f) card.sing() } }, ((rows[i].at + n.at) * 1000).toLong())
    }
    private var singing = 0
    private fun hush() { singing++ }

    private fun tiles(): View = page("Tiles", starTally(), rows(Glaze.entries.map { g ->
        val owned = progress.owns(g); val on = g == progress.glaze
        GlazeCard(this, g, art, owned, on).apply { setOnClickListener { progress.glaze = g; show(Card.TILES); taste(g) } }
    }, if (upright) 2 else 5, if (roomy) (if (upright) 216 else 296) else 150))

    private fun taste(g: Glaze) {
        sounds.taste(g); val run = ++singing
        for (i in 0 until Sounds.TASTES) root.postDelayed({ if (run == singing) sounds.tasteNote(i) }, 160L + i * 130)
    }

    private fun paused() = over(label("Paused", sp * 1.7f), buttons(
        button("Carry on", ButtonStyle.PRIMARY, Icon.PLAY) { carryOn() },
    ), buttons(
        button("Again", ButtonStyle.SECONDARY, Icon.AGAIN) { again() },
        button("Home", ButtonStyle.SECONDARY, Icon.HOME) { home() },
    ))

    private fun end(): View {
        val e = ended!!; val r = e.run; val s = r.song
        val parts = ArrayList<View>()
        parts += label(e.title, sp * 1.6f)
        if (s != null) {
            val size = dp(if (roomy) 170 else if (upright) 104 else 92)
            val bird = BirdView(this, s.bird, art, size).apply { how = if (progress.awake(s.bird)) 2 else 0 }
            val now = progress.stars(s, r.encore)
            val stars = StarsDrawable(dp(if (roomy) 62 else if (upright) 38 else 42), dp(if (upright) 6 else 8)).apply { bits = now }
            if (!e.seen) { // the bird wakes up, then this run's stars come one by one
                stars.bits = now and r.stars.inv()
                if (e.woke) { bird.how = 0; bird.postDelayed({ bird.how = 2; sounds.wake() }, 450) }
                var k = 0
                for (i in 0..2) if (r.stars shr i and 1 == 1) { val at = k++; bird.postDelayed({ stars.bits = stars.bits or (1 shl i); sounds.star(at) }, (if (e.woke) 1500L else 350L) + at * 320) }
                e.seen = true
            }
            parts += LinearLayout(this).apply {
                gravity = Gravity.CENTER
                addView(bird, LinearLayout.LayoutParams(size, size).apply { marginEnd = dp(18) })
                addView(ImageView(context).apply { setImageDrawable(stars); contentDescription = "${Integer.bitCount(now)} of 3 stars" })
            }
        }
        if (e.text.isNotEmpty()) parts += label(e.text, sp * 0.85f).apply { setTextColor(Palette.SOFT); setLineSpacing(dp(3).toFloat(), 1f) }
        val next = s?.next?.takeIf { progress.open(it, r.encore) }
        val then = ArrayList<View>()
        if (next != null) then += button("Next", ButtonStyle.PRIMARY, Icon.NEXT) { start(next, r.encore) }
        then += button("Again", if (next == null) ButtonStyle.PRIMARY else ButtonStyle.SECONDARY, Icon.AGAIN) { start(s, r.encore) }
        then += button("Home", ButtonStyle.SECONDARY, Icon.HOME) { home() }
        if (upright && !roomy && then.size > 2) { parts += buttons(then[0]); parts += buttons(then[1], then[2]) } else parts += buttons(*then.toTypedArray())
        return over(*parts.toTypedArray())
    }

    /** A sheet of cream glaze in the middle, over a dimmed wall. Scrolls if a small screen can't fit it. */
    private fun over(vararg parts: View): View = FrameLayout(this).apply {
        setBackgroundColor(0x8010183A.toInt()); isClickable = true
        addView(ScrollView(context).apply {
            background = PaneDrawable(dp(30).toFloat())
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
    private fun keep() { view.run?.let(progress::keep); if (view.taught) view.run?.song?.let { progress.show(it.hall) } }

    private fun home() {
        keep(); hush()
        val s = progress.furthest; val done = Song.ALL.count { it.hall == s.hall && progress.stars(it) != 0 }
        // The last three birds that woke up, or the first three still asleep.
        val up = Song.ALL.filter { progress.stars(it) != 0 }.takeLast(3).map { it.bird }
        view.rest(s.hall, (done + 5f) / (PER_HALL + 5f), (up + Song.ALL.filter { progress.stars(it) == 0 }.map { it.bird }).take(3), up.size.coerceAtLeast(1))
        sounds.tune(progress.glaze)
        music.play("home")
        show(Card.TITLE)
    }

    /** Null is the Long Song. */
    private fun start(s: Song?, encore: Boolean = false) {
        keep(); hush()
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        val open = Song.ALL.filter { progress.stars(it) != 0 }
        val chart = if (s != null) Charts.of(s, encore) else Charts.long(open, Random.nextInt())
        val run = Run(s, encore, chart, if (s != null) progress.tries(s, encore) else 0)
        val hall = s?.hall ?: open.random().hall
        val teach = if (s == null || progress.shown(hall)) -1 else chart.rows.indexOfFirst { it.isNewIn(hall) }
        val choir = if (s == null) open.shuffled().take(3).map { it.bird } else { val k = if (s.index < 2) intArrayOf(1, 2) else intArrayOf(-1, -2); listOf(s.bird, Song.ALL[s.index + k[0]].bird, Song.ALL[s.index + k[1]].bird) }
        sounds.tune(progress.glaze); music.play(null)
        view.start(run, hall, progress.glaze, choir, if (s == null) "The Long Song" else "${s.title} (${s.by})", teach)
        show(null)
    }

    private fun again() { view.run?.let { start(it.song, it.encore) } }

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
        val s = run.song; val best = progress.best; val hadLong = progress.longOpen; val hadEncores = progress.encoreOpen
        val slept = s != null && !progress.awake(s.bird)
        if (view.taught && s != null) progress.show(s.hall)
        val sets = progress.keep(run); val woke = slept && run.won
        val title = when { s == null -> if (run.played > best) "New best!" else "What a song!"; woke -> "The ${s.bird.title} woke up!"; run.stars == 7 -> "Perfect!"; run.won -> "Beautiful!"; run.through > .5f -> "Nearly there!"; else -> "Good try!" }
        val text = buildList {
            if (s == null) add("${run.played} tiles. Your best is ${progress.best}.")
            else if (!run.won) add("You played ${(run.through * 100).toInt()}% of ${s.title}. " + if (progress.tries(s, run.encore) <= 4) "It will go a little slower now." else "")
            else { val now = progress.stars(s, run.encore); if (now and 2 == 0) add("Play it without a slip for a star."); if (now and 4 == 0) add("Tap more tiles on the gold line for a star.") }
            for (g in sets) add("New tiles: ${g.title}, with ${g.voice.lowercase()}!")
            if (!hadLong && progress.longOpen) add("The Long Song is open!")
            if (!hadEncores && progress.encoreOpen) add("Every bird is awake. The encores are open!")
        }.joinToString("\n")
        ended = Ended(run, title, text, woke)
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
}
