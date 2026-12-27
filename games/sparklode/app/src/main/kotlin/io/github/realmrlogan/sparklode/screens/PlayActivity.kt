package io.github.realmrlogan.sparklode.screens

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
import io.github.realmrlogan.sparklode.ButtonStyle
import io.github.realmrlogan.sparklode.CutDrawable
import io.github.realmrlogan.sparklode.Fonts
import io.github.realmrlogan.sparklode.Icon
import io.github.realmrlogan.sparklode.OneStar
import io.github.realmrlogan.sparklode.Palette
import io.github.realmrlogan.sparklode.StarsDrawable
import io.github.realmrlogan.sparklode.cutButton
import io.github.realmrlogan.sparklode.look
import io.github.realmrlogan.sparklode.play.Cut
import io.github.realmrlogan.sparklode.play.Level
import io.github.realmrlogan.sparklode.play.PER_PLACE
import io.github.realmrlogan.sparklode.play.Place
import io.github.realmrlogan.sparklode.play.Progress
import io.github.realmrlogan.sparklode.play.Run
import io.github.realmrlogan.sparklode.play.Treasure
import io.github.realmrlogan.sparklode.scene.Layout
import io.github.realmrlogan.sparklode.scene.Mood
import io.github.realmrlogan.sparklode.scene.picture
import kotlin.random.Random

private const val TIP_MOVES = 3 // how long a tip stays

/** The whole game on one screen: the wall of stones, with the first screen or another card over it. */
class PlayActivity : Activity() {
    /** What is over the wall. */
    private enum class Card { TITLE, MAP, TREASURES, CUTS, PAUSE, END }

    private val backListener = BackListener(this, ::back)
    private val progress by lazy { Progress(PrefsStore(this)) }
    private lateinit var sounds: Sounds
    private val music by lazy { Music(this, loudness = 0.42f) }
    private lateinit var view: PlayView
    private lateinit var root: FrameLayout
    private val art by lazy { CardArt(this) }

    /** Null during a run. */
    private var card: Card? = Card.TITLE
    private var shown: View? = null
    private lateinit var pause: Button
    /** Over the drawing of Mudge, so that he can be touched and is read out. */
    private lateinit var mole: View
    private lateinit var tip: TextView
    private var placed: Layout? = null
    private var tipText: String? = null
    private var moleSays = -1
    private var ended: Ended? = null

    /** What the card after a level says. Kept, so that turning the screen doesn't change it. */
    private class Ended(val run: Run, val title: String, val text: String, val fresh: Treasure?, var seen: Boolean = false)

    private val roomy get() = resources.configuration.smallestScreenWidthDp >= 600 // a tablet
    private val upright get() = resources.configuration.run { screenHeightDp > screenWidthDp }
    private val buttonDp get() = if (roomy) 68 else 54
    private val sp get() = if (roomy) 27f else 19f

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        paintsEverything()
        Fonts.load(assets)
        window.attributes = window.attributes.apply { layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS }
        sounds = Sounds(assets)
        view = PlayView(this, sounds, onChange = ::onChange, onPlaced = { placed = it; placeRound(it) }, onOver = ::onOver)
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

    /** Builds what's round the wall for the screen as it is now. The wall itself is the same view throughout. */
    private fun layOut() {
        root.removeAllViews()
        root.addView(view)
        mole = View(this).apply { isClickable = true; isSoundEffectsEnabled = false; setOnClickListener { if (view.run?.awake == true) sounds.tap(); view.callMole(); showTip() } }
        tip = label("", if (roomy) 23f else 15.5f).apply { background = CutDrawable(0xFF4A2A78.toInt(), dp(4).toFloat()); setPadding(dp(14), dp(10), dp(14), dp(10)) }
        pause = button("", ButtonStyle.SECONDARY, Icon.PAUSE, says = "Pause") { hold() }
        root.addView(mole); root.addView(tip); root.addView(pause)
        moleSays = -1
        placeButtons()
        placed?.let(::placeRound)
        shown = null
    }

    private fun placeButtons() {
        pause.layoutParams = FrameLayout.LayoutParams(dp(buttonDp), dp(buttonDp), Gravity.TOP or Gravity.END).apply { setMargins(0, dp(10), dp(12) + view.safeRight.toInt(), 0) }
    }

    private fun placeRound(l: Layout) {
        mole.layoutParams = FrameLayout.LayoutParams(l.mudge.width().toInt(), l.mudge.height().toInt()).apply { leftMargin = l.mudge.left.toInt(); topMargin = l.mudge.top.toInt() }
        tip.layoutParams = FrameLayout.LayoutParams(l.bubble.width().toInt(), WRAP_CONTENT).apply { leftMargin = l.bubble.left.toInt(); topMargin = l.bubble.top.toInt() }
        tip.maxHeight = l.bubble.height().toInt().coerceAtLeast(1)
        tip.setAutoSizeTextTypeUniformWithConfiguration(11, if (roomy) 23 else 16, 1, android.util.TypedValue.COMPLEX_UNIT_SP)
        showTip()
    }

    private fun clearOfCamera(v: View) { val s = maxOf(view.safeLeft, view.safeRight).toInt(); v.setPadding(s, 0, s, 0) }

    override fun onConfigurationChanged(c: Configuration) {
        super.onConfigurationChanged(c)
        placed = null; layOut(); show(card)
    }

    // ---- Cards, made when they're shown

    private fun show(what: Card?) {
        card = what
        shown?.let(root::removeView)
        shown = when (what) { Card.TITLE -> title(); Card.MAP -> map(); Card.TREASURES -> treasures(); Card.CUTS -> cuts(); Card.PAUSE -> paused(); Card.END -> end(); null -> null }
        shown?.let { root.addView(it, FrameLayout.LayoutParams(MATCH_PARENT, MATCH_PARENT)); if (what != Card.PAUSE && what != Card.END) clearOfCamera(it) }
        val playing = what == null
        pause.showIf(playing); mole.showIf(playing); showTip()
        backListener.listen(what != Card.TITLE)
        if (what == Card.MAP || what == Card.TREASURES || what == Card.CUTS) view.sleep() else view.wake() // those cover it
        if (playing) view.requestFocus()
    }

    private fun button(label: String, style: ButtonStyle, icon: Icon? = null, says: String = label, size: Float = sp, onClick: () -> Unit) =
        cutButton(this, label, style, icon, says, size) { sounds.tap(); onClick() }.apply { isSoundEffectsEnabled = false }

    private fun title(): View {
        val w = resources.configuration.screenWidthDp; val next = progress.furthest
        val play = button("Play", ButtonStyle.PRIMARY, Icon.PLAY, says = "Play level ${next.number}", size = if (roomy) 44f else 32f) { start(next) }
        play.setPadding(dp(if (roomy) 48 else 34), 0, dp(if (roomy) 58 else 42), dp(2)); play.look(ButtonStyle.PRIMARY, Icon.PLAY, if (roomy) 44 else 32)
        val small = if (roomy) 88 else 64
        val more = listOf(
            button("", ButtonStyle.SECONDARY, Icon.MAP, says = "All levels") { show(Card.MAP) },
            button("", ButtonStyle.SECONDARY, Icon.TREASURE, says = "Treasures") { show(Card.TREASURES) },
            button("", ButtonStyle.SECONDARY, Icon.GEM, says = "Cuts") { show(Card.CUTS) },
        )
        for (b in more) b.look(ButtonStyle.SECONDARY, when (b) { more[0] -> Icon.MAP; more[1] -> Icon.TREASURE; else -> Icon.GEM }, if (roomy) 40 else 28)
        val logo = ImageView(this).apply { setImageBitmap(assets.picture("logo")); adjustViewBounds = true; contentDescription = "Sparklode" }
        val column = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER_HORIZONTAL; clipChildren = false
            if (!upright) addView(logo, LinearLayout.LayoutParams(dp((w * 0.50f).toInt().coerceAtMost(680)), WRAP_CONTENT))
            addView(play, LinearLayout.LayoutParams(WRAP_CONTENT, dp(if (roomy) 108 else 78)).apply { topMargin = dp(if (roomy) 34 else 12) })
            addView(LinearLayout(context).apply { for (x in more) addView(x, LinearLayout.LayoutParams(dp(small), dp(small)).apply { setMargins(dp(8), 0, dp(8), 0) }) }, LinearLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT).apply { topMargin = dp(if (roomy) 26 else 14) })
        }
        return FrameLayout(this).apply {
            if (upright) addView(logo, FrameLayout.LayoutParams(dp((w * 0.9f).toInt()), WRAP_CONTENT, Gravity.TOP or Gravity.CENTER_HORIZONTAL).apply { topMargin = dp(buttonDp + 26) })
            addView(column, FrameLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT, if (upright) Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL else Gravity.CENTER_VERTICAL or Gravity.START).apply {
                if (upright) bottomMargin = dp(resources.configuration.screenHeightDp / 16) else { marginStart = dp((w * 0.035f).toInt()); topMargin = dp(22) }
            })
            addView(button("Exit", ButtonStyle.SECONDARY, Icon.EXIT, says = "Exit to Toybox") { exitToToybox() }, FrameLayout.LayoutParams(WRAP_CONTENT, dp(buttonDp), Gravity.TOP or Gravity.START).apply { setMargins(dp(12), dp(10), 0, 0) })
            sound = button("", ButtonStyle.SECONDARY, Icon.SOUND) { nextSound() }
            addView(sound, FrameLayout.LayoutParams(dp(buttonDp), dp(buttonDp), Gravity.TOP or Gravity.END).apply { setMargins(0, dp(10), dp(12), 0) })
            showSound()
        }
    }

    private var sound: Button? = null

    /** A full screen of its own, with a way back and something at the other end of the top. */
    private fun page(heading: String, end: View?, body: View, margin: Int = 12): View = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setBackgroundColor(Palette.PAGE)
        isClickable = true // nothing behind it can be touched
        addView(LinearLayout(context).apply {
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(12), dp(10), dp(12), dp(6))
            addView(button("", ButtonStyle.SECONDARY, Icon.BACK, says = "Back") { home() }, LinearLayout.LayoutParams(dp(buttonDp), dp(buttonDp)))
            addView(label(heading, sp * 1.3f).apply { gravity = Gravity.START }, LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f).apply { if (heading.isNotEmpty()) marginStart = dp(16) })
            if (end != null) addView(end, LinearLayout.LayoutParams(WRAP_CONTENT, dp(buttonDp)))
        })
        addView(ScrollView(context).apply { isVerticalScrollBarEnabled = false; clipToPadding = false; setPadding(dp(margin), 0, dp(margin), dp(margin)); addView(body) }, LinearLayout.LayoutParams(MATCH_PARENT, 0, 1f))
    }

    /** Rows of things that all have one size and fill the width. */
    private fun rows(things: List<View>, across: Int, tall: Int) = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        for (line in things.chunked(across)) addView(LinearLayout(context).apply {
            for (t in line) addView(t, LinearLayout.LayoutParams(0, dp(tall), 1f).apply { setMargins(dp(5), dp(5), dp(5), dp(5)) })
            repeat(across - line.size) { addView(View(context), LinearLayout.LayoutParams(0, 1, 1f).apply { setMargins(dp(5), 0, dp(5), 0) }) }
        })
    }

    private fun starTally() = tally("${progress.allStars}/${Level.ALL.size * 3}", "${progress.allStars} stars").apply {
        setCompoundDrawablesRelativeWithIntrinsicBounds(OneStar(dp(if (roomy) 32 else 24)), null, null, null); compoundDrawablePadding = dp(6)
    }
    private fun tally(s: String, says: String) = label(s, if (upright && !roomy) sp * 0.85f else sp).apply { contentDescription = says; setPadding(dp(6), 0, dp(8), 0); gravity = Gravity.CENTER_VERTICAL }

    /** Down through the mountain, place by place, with the endless walls at the top. */
    private fun map(): View {
        fun mode(l: Level, name: String, icon: Icon, after: Int, text: String): Button {
            val open = progress.open(l)
            return button(if (open) text else "Level $after", ButtonStyle.PRIMARY, says = if (open) name else "$name, opens after level $after", size = sp * 0.82f) { start(l) }.apply { setPadding(dp(12), 0, dp(14), 0); isEnabled = open; look(if (open) ButtonStyle.PRIMARY else ButtonStyle.LOCKED, if (open) icon else Icon.LOCK, if (roomy) 26 else 20) }
        }
        val brief = upright && !roomy
        val deep = mode(Level.DEEP, "The Deep, best ${progress.deepest} metres", Icon.DEEP, Progress.DEEP_AFTER, if (brief) "Deep" else if (progress.deepest > 0) "The Deep: ${progress.deepest} m" else "The Deep")
        val quiet = mode(Level.QUIET, "The Quiet Seam", Icon.QUIET, Progress.QUIET_AFTER, if (brief) "Quiet" else "Quiet Seam")
        val across = if (upright) 4 else 8; var next: LevelCard? = null
        val body = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            for (p in Place.entries) {
                val cards = Level.ALL.subList(p.ordinal * PER_PLACE, (p.ordinal + 1) * PER_PLACE).map { l -> LevelCard(context, l, progress.stars(l), progress.open(l), l == progress.furthest) { sounds.tap(); start(l) }.apply { isSoundEffectsEnabled = false } }
                val here = cards.find { it.level == progress.furthest }; if (here != null) next = here
                addView(PlaceMap(context, p, art, cards, across, here), LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT))
            }
        }
        val end = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL; if (!brief) addView(starTally()); addView(quiet, LinearLayout.LayoutParams(WRAP_CONTENT, dp(buttonDp)).apply { marginEnd = dp(6) }); addView(deep, LinearLayout.LayoutParams(WRAP_CONTENT, dp(buttonDp))) }
        return page("", end, body, margin = 0).also { v -> v.post { next?.let { n -> val at = n.parent as View; (body.parent as ScrollView).run { scrollTo(0, (at.top + at.height / 2 - height / 2).coerceAtLeast(0)) } } } }
    }

    private fun treasures(): View = page("Treasures", tally("${progress.treasures}/${Treasure.entries.size}", "${progress.treasures} found"), rows(Treasure.entries.map { TreasureCard(this, it, progress.has(it), art) }, if (upright) 3 else 6, if (roomy) (if (upright) 210 else 188) else 120))

    private fun cuts(): View = page("Cuts", starTally(), rows(Cut.entries.map { t ->
        val owned = progress.owns(t); val on = t == progress.cut
        CutCard(this, t, owned, on, art).apply { isEnabled = owned; isSoundEffectsEnabled = false; setOnClickListener { sounds.tap(); progress.cut = t; show(Card.CUTS) } }
    }, if (upright) 1 else 2, if (roomy) 250 else 118))

    private fun paused() = over(label("Paused", sp * 1.7f), label(view.run!!.level.run { if (this === Level.DEEP) "The Deep" else if (endless) "The Quiet Seam" else "${place.title}, level $number" }, sp * 0.85f).apply { setTextColor(Palette.SOFT) }, buttons(
        button("Carry on", ButtonStyle.PRIMARY, Icon.PLAY) { carryOn() },
    ), buttons(
        button("Again", ButtonStyle.SECONDARY, Icon.AGAIN) { again() },
        button("Home", ButtonStyle.SECONDARY, Icon.HOME) { home() },
    ))

    private fun end(): View {
        val e = ended!!; val l = e.run.level
        val parts = ArrayList<View>()
        parts += label(e.title, sp * 1.6f)
        val size = dp(if (roomy) 168 else if (upright) 120 else 84)
        val stars = StarsDrawable(dp(if (roomy) 62 else 42), dp(8)).apply { bits = progress.stars(l) }
        val picture = ImageView(this).apply { setImageDrawable(stars); contentDescription = "${progress.starCount(l)} of 3 stars" }
        if (!l.endless && !e.seen) { // this run's stars come one by one
            stars.bits = progress.stars(l) and e.run.stars.inv(); var k = 0
            for (i in 0..2) if (e.run.stars shr i and 1 == 1) { val at = k++; picture.postDelayed({ stars.bits = stars.bits or (1 shl i); sounds.star(at) }, 350L + at * 320) }
        }
        e.seen = true
        parts += LinearLayout(this).apply {
            gravity = Gravity.CENTER
            addView(if (e.fresh != null) FoundView(context, art.treasure(e.fresh)).apply { contentDescription = e.fresh.title } else ImageView(context).apply { setImageBitmap(art.mudge(if (e.run.won || l.endless) Mood.CHEER else Mood.SAD)) }, LinearLayout.LayoutParams(size, size).apply { if (!l.endless) marginEnd = dp(18) })
            if (!l.endless) addView(picture)
        }
        if (e.text.isNotEmpty()) parts += label(e.text, sp * 0.85f).apply { setTextColor(Palette.SOFT); setLineSpacing(dp(3).toFloat(), 1f) }
        val next = Level.ALL.getOrNull(l.index + 1)?.takeIf { !l.endless && progress.open(it) }
        val then = ArrayList<View>()
        if (next != null) then += button("Next", ButtonStyle.PRIMARY, Icon.NEXT) { start(next) }
        then += button("Again", if (next == null) ButtonStyle.PRIMARY else ButtonStyle.SECONDARY, Icon.AGAIN) { start(l) }
        then += button("Home", ButtonStyle.SECONDARY, Icon.HOME) { home() }
        if (upright && !roomy && then.size > 2) { parts += buttons(then[0]); parts += buttons(then[1], then[2]) } else parts += buttons(*then.toTypedArray())
        return over(*parts.toTypedArray())
    }

    /** A slab in the middle, over a dimmed wall. Scrolls if a small screen can't fit it. */
    private fun over(vararg parts: View): View = FrameLayout(this).apply {
        setBackgroundColor(0x90100618.toInt()); isClickable = true
        addView(ScrollView(context).apply {
            background = CutDrawable(0xFF43246E.toInt(), dp(12).toFloat())
            isVerticalScrollBarEnabled = false
            addView(LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER_HORIZONTAL
                setPadding(dp(if (upright) 22 else 38), dp(if (roomy) 32 else 18), dp(if (upright) 22 else 38), dp(if (roomy) 28 else 18))
                for (p in parts) addView(p, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT))
            }, ViewGroup.LayoutParams(WRAP_CONTENT, WRAP_CONTENT))
        }, FrameLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT, Gravity.CENTER).apply { setMargins(dp(8), dp(6), dp(8), dp(6)) })
    }

    private fun buttons(vararg b: View) = LinearLayout(this).apply {
        gravity = Gravity.CENTER
        for (x in b) addView(x, LinearLayout.LayoutParams(WRAP_CONTENT, dp(buttonDp)).apply { setMargins(dp(5), dp(6), dp(5), dp(6)) })
    }

    private fun label(s: String, size: Float) = TextView(this).apply {
        text = s; textSize = size; typeface = Fonts.display; setTextColor(Palette.TEXT); gravity = Gravity.CENTER; includeFontPadding = false
        setPadding(0, dp(5), 0, dp(5))
    }

    // ---- What Mudge says

    /** Said the first few moves of a level that has something new, until the level is won. */
    private fun tipFor(l: Level): String? = when (l.index) {
        0 -> "Swap two stones to line up three."; 1 -> "Dig here! Match on the earth to clear it."; 2 -> "Four in a line makes a beam."; 3 -> "I wake up when the bar is full. Tap me, then a stone!"; 4 -> "A corner or a T makes a burst."; 5 -> "Five in a line makes a prism. Swap it with any stone!"
        6 -> "Match beside rocks to break them."; 9 -> "Swap two powers for a bigger bang."; 16 -> "Match frozen stones to thaw them."; 24 -> "Here stones fall the way you swap!"; 25 -> "Send the geode to my cart."; 32 -> "Match beside embers, or they spread!"
        -5 -> "Break rocks to go deeper. Every row gives oil."; -1 -> "No hurry here. Play as long as you like."
        else -> null
    }?.takeIf { progress.stars(l) == 0 }

    private fun showTip() {
        val r = view.run
        val say = when { card != null || r == null || r.over || r.won -> null; view.aiming -> "Where shall I dig?"; else -> tipText }
        if (say != null) { tip.text = say; tip.gravity = Gravity.CENTER }
        tip.showIf(say != null)
    }

    private fun onChange(r: Run) {
        val says = if (r.won) 0 else if (r.awake) 1 else 2
        if (says != moleSays) { moleSays = says; mole.contentDescription = if (says == 1) "Mudge is awake. Send him digging" else "Mudge"; if (says == 0) showTip() }
        if (aimed != view.aiming) { aimed = view.aiming; showTip() }
        if (tipText != null && r.made >= TIP_MOVES) { tipText = null; showTip() }
    }
    private var aimed = false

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
        window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        view.rest(progress.cut)
        music.play("home")
        show(Card.TITLE)
    }

    private fun start(l: Level) {
        keep()
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        had = l.treasure?.let(progress::has) == true; newCuts = emptyList()
        tipText = tipFor(l); moleSays = -1
        view.start(Run(l, Random.nextInt(), progress.tries(l)), progress.cut)
        music.play(l.place.name.lowercase())
        show(null)
    }
    /** The treasure of this level was found before. */
    private var had = false

    private fun again() { view.run?.let { start(it.level) } }

    /** Stops a live run and shows how to carry on. Does nothing on the other screens. */
    private fun hold() {
        val run = view.run ?: return
        if (card != null || run.over) return
        newCuts = newCuts + progress.keep(run)
        view.letGo(); view.held = true
        window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        show(Card.PAUSE)
    }
    private var newCuts = emptyList<Cut>()

    private fun carryOn() { window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON); show(null); view.carryOn() }

    private fun onOver(run: Run) {
        val l = run.level; val deepest = progress.deepest; val before = progress.stars(l); val hadDeep = progress.open(Level.DEEP); val hadQuiet = progress.open(Level.QUIET)
        val cuts = progress.keep(run) + newCuts; newCuts = emptyList()
        val now = progress.stars(l)
        val title = when { run.deep -> if (run.depth > deepest) "Deepest yet!" else "What a dig!"; run.won -> if (l == Level.ALL.last()) "The mountain glows!" else "Sparkling!"; before != 0 -> "Good try!"; else -> "Nearly there!" }
        val fresh = l.treasure?.takeIf { run.found && !had }
        val text = buildList {
            if (run.deep) add("${run.depth} metres down. Your best is ${progress.deepest}.")
            else if (!run.won) add("Out of moves. You get ${if (progress.tries(l) <= 6) "3 more" else "extra moves"} next time.")
            else {
                if (fresh != null) add("You found: ${fresh.title}!")
                if (now and 2 == 0) add("Keep ${l.spare} moves for a star.")
                if (now and 4 == 0) add("Set off ${l.sparks} ${if (l.sparks == 1) "power" else "powers"} for a star.")
            }
            for (t in cuts) add("New cut: ${t.title}!")
            if (!hadQuiet && progress.open(Level.QUIET)) add("The Quiet Seam is open!")
            if (!hadDeep && progress.open(Level.DEEP)) add("The Deep is open!")
        }.joinToString("\n")
        ended = Ended(run, title, text, fresh)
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
