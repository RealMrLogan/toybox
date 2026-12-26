package io.github.realmrlogan.waddlemore.screens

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
import io.github.realmrlogan.waddlemore.BoardDrawable
import io.github.realmrlogan.waddlemore.ButtonStyle
import io.github.realmrlogan.waddlemore.Fonts
import io.github.realmrlogan.waddlemore.Icon
import io.github.realmrlogan.waddlemore.OneStar
import io.github.realmrlogan.waddlemore.Palette
import io.github.realmrlogan.waddlemore.StarsDrawable
import io.github.realmrlogan.waddlemore.boardButton
import io.github.realmrlogan.waddlemore.look
import io.github.realmrlogan.waddlemore.play.Flock
import io.github.realmrlogan.waddlemore.play.Learner
import io.github.realmrlogan.waddlemore.play.PER_PLACE
import io.github.realmrlogan.waddlemore.play.Place
import io.github.realmrlogan.waddlemore.play.Progress
import io.github.realmrlogan.waddlemore.play.Road
import io.github.realmrlogan.waddlemore.play.Run
import io.github.realmrlogan.waddlemore.play.Skill
import io.github.realmrlogan.waddlemore.play.Stage
import io.github.realmrlogan.waddlemore.scene.file
import io.github.realmrlogan.waddlemore.scene.picture
import kotlin.random.Random

/** The whole game on one screen: the road, with the first screen or another card over them. */
class PlayActivity : Activity() {
    /** What is over the road. */
    private enum class Card { TITLE, PLAYERS, SUMS, ROADS, FLOCKS, PAUSE, END }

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
    private val me get() = progress.player
    /** The road to go to once the sums are picked. */
    private var bound: Road? = null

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

    /** Builds what's over the road for the screen as it is now. The road itself is the same view throughout. */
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
        shown = when (what) { Card.TITLE -> title(); Card.PLAYERS -> players(); Card.SUMS -> sums(); Card.ROADS -> roadList(); Card.FLOCKS -> flocks(); Card.PAUSE -> paused(); Card.END -> end(); null -> null }
        shown?.let { root.addView(it, FrameLayout.LayoutParams(MATCH_PARENT, MATCH_PARENT)); if (what != Card.PAUSE && what != Card.END) clearOfCamera(it) }
        val playing = what == null
        pause.showIf(playing)
        backListener.listen(what != Card.TITLE)
        if (what == Card.PLAYERS || what == Card.SUMS || what == Card.ROADS || what == Card.FLOCKS) view.sleep() else view.wake() // those cover it
        if (playing) view.requestFocus()
    }

    private fun button(label: String, style: ButtonStyle, icon: Icon? = null, says: String = label, size: Float = sp, onClick: () -> Unit) =
        boardButton(this, label, style, icon, says, size) { sounds.tap(); onClick() }.apply { isSoundEffectsEnabled = false }

    private fun title(): View {
        val w = resources.configuration.screenWidthDp
        val play = button("Play", ButtonStyle.PRIMARY, Icon.PLAY, says = "Play ${me.furthest.title}", size = if (roomy) 42f else 31f) { start(me.furthest) }
        play.setPadding(dp(if (roomy) 46 else 32), 0, dp(if (roomy) 56 else 40), dp(6)); play.look(ButtonStyle.PRIMARY, Icon.PLAY, if (roomy) 44 else 32)
        val small = if (roomy) 88 else 64
        val more = listOf(
            button("", ButtonStyle.SECONDARY, Icon.ROADS, says = "All roads") { show(Card.ROADS) },
            button("", ButtonStyle.SECONDARY, Icon.DUCK, says = "Flocks") { show(Card.FLOCKS) },
            button("", ButtonStyle.SECONDARY, Icon.SUMS, says = "Sums") { show(Card.SUMS) },
        )
        for ((i, b) in more.withIndex()) b.look(ButtonStyle.SECONDARY, listOf(Icon.ROADS, Icon.DUCK, Icon.SUMS)[i], if (roomy) 44 else 31)
        val logo = ImageView(this).apply { setImageBitmap(assets.picture("logo")); adjustViewBounds = true; contentDescription = "Waddlemore"; background = BoardDrawable(Palette.CREAM, dp(5).toFloat(), round = 0.22f); setPadding(dp(if (roomy) 22 else 12), dp(if (roomy) 14 else 8), dp(if (roomy) 22 else 12), dp(if (roomy) 20 else 12)) }
        val column = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER_HORIZONTAL; clipChildren = false
            addView(logo, LinearLayout.LayoutParams(dp(if (upright) (w * 0.94f).toInt().coerceAtMost(700) else minOf((w * 0.62f).toInt(), w - 316, 800)), WRAP_CONTENT))
            val row = LinearLayout(context).apply { gravity = Gravity.CENTER; clipChildren = false }
            fun put(v: View, wide: Int, tall: Int, to: LinearLayout) = to.addView(v, LinearLayout.LayoutParams(if (wide > 0) dp(wide) else WRAP_CONTENT, dp(tall)).apply { setMargins(dp(8), 0, dp(8), 0) })
            if (upright) { put(play, 0, if (roomy) 108 else 78, this); (play.layoutParams as LinearLayout.LayoutParams).topMargin = dp(if (roomy) 26 else 14) } else put(play, 0, if (roomy) 108 else 74, row)
            for (x in more) put(x, small, small, row)
            addView(row, LinearLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT).apply { topMargin = dp(if (roomy) 24 else 12) })
        }
        return FrameLayout(this).apply {
            addView(column, FrameLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT, Gravity.TOP or Gravity.CENTER_HORIZONTAL).apply { topMargin = dp(resources.configuration.screenHeightDp / if (upright) 7 else if (roomy) 11 else 36) })
            addView(button("Exit", ButtonStyle.SECONDARY, Icon.EXIT, says = "Exit to Toybox") { exitToToybox() }, FrameLayout.LayoutParams(WRAP_CONTENT, dp(buttonDp), Gravity.TOP or Gravity.START).apply { setMargins(dp(12), dp(10), 0, 0) })
            sound = button("", ButtonStyle.SECONDARY, Icon.SOUND) { nextSound() }
            addView(LinearLayout(context).apply {
                addView(button("${progress.who + 1}", ButtonStyle.SECONDARY, Icon.WHO, says = "Player ${progress.who + 1}, change") { show(Card.PLAYERS) }, LinearLayout.LayoutParams(WRAP_CONTENT, dp(buttonDp)).apply { marginEnd = dp(8) })
                addView(sound, LinearLayout.LayoutParams(dp(buttonDp), dp(buttonDp)))
            }, FrameLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT, Gravity.TOP or Gravity.END).apply { setMargins(0, dp(10), dp(12), 0) })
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

    private fun starTally() = label("${me.allStars}/${3 * Road.ALL.size}", if (upright) sp * 0.85f else sp).apply {
        setCompoundDrawablesRelativeWithIntrinsicBounds(OneStar(dp(if (roomy) 32 else 24)), null, null, null); compoundDrawablePadding = dp(6); contentDescription = "${me.allStars} stars"
        setPadding(dp(6), 0, dp(8), 0); gravity = Gravity.CENTER_VERTICAL
    }

    /** Four can share a tablet. */
    private fun players(): View = page("Who's playing?", null, rows(progress.players.map { p ->
        PlayerCard(this, p, p.id == progress.who, art).apply { isSoundEffectsEnabled = false; setOnClickListener { sounds.tap(); progress.who = p.id; if (p.begun) home() else show(Card.SUMS) } }
    }, if (upright) 2 else 4, if (roomy) (if (upright) 330 else 420) else if (upright) 220 else 210))

    /** Which sums, and how they are going. A new player comes here on the way to the first road. */
    private fun sums(): View {
        val across = if (upright) 2 else 5; val fresh = !me.begun
        val body = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            addView(label(if (fresh) "Pick one to start. The sums get harder as you do well." else "They get harder by themselves as you do well.", sp * 0.8f).apply { gravity = Gravity.START; setTextColor(Palette.INK); setPadding(dp(8), 0, 0, dp(6)) })
            addView(rows(Stage.entries.map { s ->
                StageCard(context, s, me.begun && s == me.stage, me.points(s) / Learner.FULL.toFloat()).apply {
                    isSoundEffectsEnabled = false
                    setOnClickListener { sounds.tap(); me.stage = s; val to = bound; if (to != null) start(to) else if (fresh) home() else show(Card.SUMS) }
                }
            }, across, if (roomy) (if (fresh && !upright) 420 else 300) else 196))
            val met = Skill.entries.filter { me.asked(it) > 0 }
            if (met.isNotEmpty()) { addView(label("Practised so far", sp).apply { gravity = Gravity.START; setPadding(dp(8), dp(14), 0, dp(4)) }); addView(rows(met.map { SkillRow(context, me, it) }, if (upright) 1 else 2, if (roomy) 52 else 40)) }
        }
        return page(if (fresh) "Which sums?" else "Sums", null, body)
    }

    private fun roadList(): View {
        val open = me.endlessOpen; val best = me.best
        val endless = button(if (open) (if (best > 0 && (roomy || !upright)) "The Long Parade: $best" else "The Long Parade") else "Finish road $PER_PLACE", ButtonStyle.PRIMARY, says = if (open) "The Long Parade, best $best" else "The Long Parade, opens after road $PER_PLACE", size = sp * 0.85f) { start(Road.endless(me.furthest.place)) }.apply { setPadding(dp(14), 0, dp(16), dp(6)) }
        endless.isEnabled = open; endless.look(if (open) ButtonStyle.PRIMARY else ButtonStyle.LOCKED, if (open) Icon.ENDLESS else Icon.LOCK)
        val tall = if (roomy) 132 else 96; val furthest = me.furthest
        var next: View? = null
        val body = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            if (upright && !roomy) addView(buttons(endless))
            for (p in Place.entries) {
                addView(label(p.title, sp).apply { gravity = Gravity.START; setPadding(dp(8), dp(14), 0, dp(4)) })
                val cards = Road.ALL.filter { it.place == p }.map { r -> RoadCard(context, r, art, Palette.of(p), me.stars(r), me.open(r), r === furthest) { sounds.tap(); start(r) }.apply { isSoundEffectsEnabled = false } }
                addView(rows(cards, if (upright) 4 else if (roomy) 8 else 4, tall)); cards.find { it.road === furthest }?.let { next = it }
            }
        }
        return page("", LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL; addView(starTally()); if (!upright || roomy) addView(endless, LinearLayout.LayoutParams(WRAP_CONTENT, dp(buttonDp))) }, body).also { v ->
            v.post { next?.let { n -> var y = 0; var q: View = n; while (q !== body) { y += q.top; q = q.parent as View }; (body.parent as ScrollView).scrollTo(0, (y - dp(tall)).coerceAtLeast(0)) } }
        }
    }

    private fun flocks(): View = page("Flocks", starTally(), rows(Flock.entries.map { t ->
        val owned = me.owns(t)
        FlockCard(this, t, owned, t == me.flock, art).apply { isEnabled = owned; isSoundEffectsEnabled = false; setOnClickListener { sounds.tap(); me.flock = t; show(Card.FLOCKS) } }
    }, if (upright) 2 else 5, if (roomy) (if (upright) 270 else 325) else 150))

    private fun paused() = over(label("Paused", sp * 1.7f), buttons(
        button("Carry on", ButtonStyle.PRIMARY, Icon.PLAY) { carryOn() },
    ), buttons(
        button("Again", ButtonStyle.SECONDARY, Icon.AGAIN) { again() },
        button("Home", ButtonStyle.SECONDARY, Icon.HOME) { home() },
    ))

    private fun end(): View {
        val e = ended!!; val p = e.run.road
        val parts = ArrayList<View>()
        parts += label(e.title, sp * 1.6f)
        if (!p.endless) {
            val size = dp(if (roomy) 150 else if (upright) 110 else 72)
            val toy = ImageView(this).apply { setImageBitmap(art.flock(me.flock)) }
            val stars = StarsDrawable(dp(if (roomy) 62 else 42), dp(8)).apply { bits = me.stars(p) }
            if (!e.seen) { // this run's stars come one by one
                stars.bits = me.stars(p) and e.run.stars.inv()
                var k = 0
                for (i in 0..2) if (e.run.stars shr i and 1 == 1) { val at = k++; toy.postDelayed({ stars.bits = stars.bits or (1 shl i); sounds.star(at) }, 350L + at * 320) }
                e.seen = true
            }
            parts += LinearLayout(this).apply {
                gravity = Gravity.CENTER
                addView(toy, LinearLayout.LayoutParams(size, size).apply { marginEnd = dp(18) })
                addView(ImageView(context).apply { setImageDrawable(stars); contentDescription = "${Integer.bitCount(me.stars(p))} of 3 stars" })
            }
        }
        if (e.text.isNotEmpty()) parts += label(e.text, sp * 0.85f).apply { setLineSpacing(dp(3).toFloat(), 1f) }
        val harder = Stage.entries.getOrNull(me.stage.ordinal + 1)?.takeIf { me.learner().ready }
        if (harder != null) parts += buttons(button("Try harder sums: ${harder.title}", ButtonStyle.SECONDARY, Icon.UP) { me.stage = harder; show(Card.END) })
        val next = Road.ALL.getOrNull(p.index + 1)?.takeIf { !p.endless && me.open(it) }
        val then = ArrayList<View>()
        if (next != null) then += button("Next", ButtonStyle.PRIMARY, Icon.NEXT) { start(next) }
        then += button("Again", if (next == null) ButtonStyle.PRIMARY else ButtonStyle.SECONDARY, Icon.AGAIN) { start(p) }
        then += button("Home", ButtonStyle.SECONDARY, Icon.HOME) { home() }
        if (upright && !roomy && then.size > 2) { parts += buttons(then[0]); parts += buttons(then[1], then[2]) } else parts += buttons(*then.toTypedArray())
        return over(*parts.toTypedArray())
    }

    /** A big card in the middle, over the dimmed road. Scrolls if a small screen can't fit it. */
    private fun over(vararg parts: View): View = FrameLayout(this).apply {
        setBackgroundColor(0x8033202A.toInt()); isClickable = true
        addView(ScrollView(context).apply {
            background = BoardDrawable(Palette.CARD, dp(8).toFloat(), round = 0.12f)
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
    private fun keep() { view.run?.let(me::keep) }

    private fun home() {
        keep()
        bound = null
        view.rest(me.furthest.place, me.flock)
        music.play("title")
        show(Card.TITLE)
    }

    private fun start(p: Road) {
        keep()
        if (!me.begun) { bound = p; show(Card.SUMS); return }
        bound = null
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        view.start(Run(p, me.learner(), me.tries(p), Random.nextInt(), me.flock), if (p.endless) me.best else 0)
        music.play(view.place.file)
        show(null)
    }

    private fun again() { view.run?.let { start(it.road) } }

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
        val p = run.road; val best = me.best; val hadEndless = me.endlessOpen; val had = me.stars(p); val most = me.most(p)
        val flocks = me.keep(run)
        val now = me.stars(p); val boss = run.boss; val many = if (run.n == 1) run.flock.one else run.flock.title.lowercase()
        val title = when {
            p.endless -> if (run.far > best) "New best!" else "What a parade!"
            run.won -> if (p.index == Road.ALL.lastIndex) "You did it all!" else if (boss != null) "${boss.kind.title} gives up!" else "Home!"
            run.away -> "${boss!!.kind.title} got away!"
            had != 0 -> "Good try!"
            else -> "Nearly there!"
        }
        val text = buildList {
            if (p.endless) add("You got to ${run.far}. Your best is ${me.best}.")
            else if (run.won) {
                add("${run.n} $many home" + if (run.n > most && most > 0) ", your most yet!" else "!")
                if (now and 2 == 0) add("Golden eggs: ${Integer.bitCount(me.eggs(p))} of ${p.nests}. Bring a nest just the number it shows.")
                if (now and 4 == 0) add("Right the first time: ${run.smart} of ${run.asked}. Miss one at most for a star.")
            } else if (run.away) add("Get the number right the first time, and the whole flock bumps at once.")
            else add("The flock ran out. Go round what stands in the way.")
            for (t in flocks) add("New flock: ${t.title}!")
            if (!hadEndless && me.endlessOpen) add("The Long Parade is open!")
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
}
