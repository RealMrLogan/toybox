package io.github.realmrlogan.dangledusk.screens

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
import io.github.realmrlogan.dangledusk.PaneDrawable
import io.github.realmrlogan.dangledusk.ButtonStyle
import io.github.realmrlogan.dangledusk.Fonts
import io.github.realmrlogan.dangledusk.Icon
import io.github.realmrlogan.dangledusk.OneStar
import io.github.realmrlogan.dangledusk.Palette
import io.github.realmrlogan.dangledusk.StarsDrawable
import io.github.realmrlogan.dangledusk.paneButton
import io.github.realmrlogan.dangledusk.look
import io.github.realmrlogan.dangledusk.play.Act
import io.github.realmrlogan.dangledusk.play.Friend
import io.github.realmrlogan.dangledusk.play.Level
import io.github.realmrlogan.dangledusk.play.PER_ACT
import io.github.realmrlogan.dangledusk.play.Progress
import io.github.realmrlogan.dangledusk.play.Stage
import io.github.realmrlogan.dangledusk.scene.file
import io.github.realmrlogan.dangledusk.scene.picture
import kotlin.random.Random

/** The whole game on one screen: the stage, with the first screen or another card over them. */
class PlayActivity : Activity() {
    /** What is over the stage. */
    private enum class Card { TITLE, SCENES, FRIENDS, PAUSE, END }

    private val backListener = BackListener(this, ::back)
    private val progress by lazy { Progress(PrefsStore(this)) }
    private lateinit var sounds: Sounds
    private val music by lazy { Music(this, loudness = 0.45f) }
    private lateinit var view: PlayView
    private lateinit var root: FrameLayout
    private val art by lazy { CardArt(this) }

    /** Null during a scene. */
    private var card: Card? = Card.TITLE
    private var shown: View? = null
    private lateinit var pause: Button
    private lateinit var again: Button
    private var ended: Ended? = null

    /** What the card after a scene says. Kept, so that turning the screen doesn't change it. */
    private class Ended(val stage: Stage, val title: String, val text: String, var seen: Boolean = false)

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
            view.clearOfCamera(maxOf(hole?.safeInsetLeft ?: 0, hole?.safeInsetRight ?: 0).toFloat())
            root.setPadding(0, 0, 0, 0); placeButtons(); shown?.let(::clearOfCamera)
            insets
        }
        layOut()
        showSound()
        home()
    }

    /** Builds what's over the stage for the screen as it is now. The stage itself is the same view throughout. */
    private fun layOut() {
        root.removeAllViews()
        root.addView(view)
        pause = button("", ButtonStyle.SECONDARY, Icon.PAUSE, says = "Pause") { hold() }
        again = button("", ButtonStyle.SECONDARY, Icon.AGAIN, says = "Again") { again() }
        root.addView(pause); root.addView(again)
        placeButtons()
        shown = null
    }

    /** On the right curtain, one under the other. */
    private fun placeButtons() {
        val side = dp(if (roomy) 12 else 6) + view.safe.toInt(); val top = dp(if (roomy) 44 else 30)
        fun at(down: Int) = FrameLayout.LayoutParams(dp(buttonDp), dp(buttonDp), Gravity.TOP or Gravity.END).apply { setMargins(0, down, side, 0) }
        pause.layoutParams = at(top); again.layoutParams = at(top + dp(buttonDp + 12))
    }

    private fun clearOfCamera(v: View) { val s = view.safe.toInt(); v.setPadding(s, 0, s, 0) }

    override fun onConfigurationChanged(c: Configuration) {
        super.onConfigurationChanged(c)
        layOut(); show(card)
    }

    // ---- Cards, made when they're shown

    private fun show(what: Card?) {
        card = what
        shown?.let(root::removeView)
        shown = when (what) { Card.TITLE -> title(); Card.SCENES -> sceneList(); Card.FRIENDS -> friends(); Card.PAUSE -> paused(); Card.END -> end(); null -> null }
        shown?.let { root.addView(it, FrameLayout.LayoutParams(MATCH_PARENT, MATCH_PARENT)); if (what != Card.PAUSE && what != Card.END) clearOfCamera(it) }
        val playing = what == null
        pause.showIf(playing); again.showIf(playing)
        backListener.listen(what != Card.TITLE)
        if (what == Card.SCENES || what == Card.FRIENDS) view.sleep() else view.wake() // those cover it
        if (playing) view.requestFocus()
    }

    private fun button(label: String, style: ButtonStyle, icon: Icon? = null, says: String = label, size: Float = sp, onClick: () -> Unit) =
        paneButton(this, label, style, icon, says, size) { sounds.tap(); onClick() }.apply { isSoundEffectsEnabled = false }

    private fun title(): View {
        val w = resources.configuration.screenWidthDp; val tall = resources.configuration.screenHeightDp
        val play = button("Play", ButtonStyle.PRIMARY, Icon.PLAY, says = "Play ${progress.furthest.title}", size = if (roomy) 46f else 33f) { start(progress.furthest) }
        play.setPadding(dp(if (roomy) 46 else 32), 0, dp(if (roomy) 56 else 40), dp(6)); play.look(ButtonStyle.PRIMARY, Icon.PLAY, if (roomy) 44 else 32)
        val small = if (roomy) 88 else 64
        val icons = listOf(Icon.SCENES, Icon.FRIENDS)
        val more = listOf(
            button("", ButtonStyle.SECONDARY, icons[0], says = "All scenes") { show(Card.SCENES) },
            button("", ButtonStyle.SECONDARY, icons[1], says = "Friends") { show(Card.FRIENDS) },
        )
        for ((i, b) in more.withIndex()) b.look(ButtonStyle.SECONDARY, icons[i], if (roomy) 44 else 31)
        val logo = ImageView(this).apply { setImageBitmap(assets.picture("logo")); adjustViewBounds = true; contentDescription = "Dangledusk" }
        val row = LinearLayout(this).apply { gravity = Gravity.CENTER; clipChildren = false; for ((v, high) in listOf(play to (if (roomy) 108 else 74)) + more.map { it to small }) addView(v, LinearLayout.LayoutParams(if (v === play) WRAP_CONTENT else dp(high), dp(high)).apply { setMargins(dp(8), 0, dp(8), 0) }) }
        return FrameLayout(this).apply {
            clipChildren = false
            addView(logo, FrameLayout.LayoutParams(dp(if (upright) (w * 0.94f).toInt() else minOf((w * 0.66f).toInt(), (tall * 1.25f).toInt())), WRAP_CONTENT, Gravity.TOP or Gravity.CENTER_HORIZONTAL).apply { topMargin = if (upright) dp(tall / 9) else 0 })
            addView(row, FrameLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT, Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL).apply { bottomMargin = dp(tall / if (upright) 7 else 6); leftMargin = if (upright) 0 else dp(w / 7) })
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
            addView(label(heading, sp * 1.3f).apply { gravity = Gravity.START; setTextColor(Palette.CREAM) }, LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f).apply { if (heading.isNotEmpty()) marginStart = dp(16) })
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

    private fun starTally() = label("${progress.allStars}/${3 * Level.ALL.size}", sp).apply {
        setTextColor(Palette.CREAM); setCompoundDrawablesRelativeWithIntrinsicBounds(OneStar(dp(if (roomy) 32 else 24)), null, null, null); compoundDrawablePadding = dp(6); contentDescription = "${progress.allStars} stars"
        setPadding(dp(6), 0, dp(8), 0); gravity = Gravity.CENTER_VERTICAL
    }

    private fun sceneList(): View {
        val open = progress.endlessOpen; val best = progress.best
        val endless = button(if (open) (if (best > 0 && (roomy || !upright)) "The Long Swing: $best" else "The Long Swing") else "Finish scene $PER_ACT", ButtonStyle.PRIMARY, says = if (open) "The Long Swing, best $best" else "The Long Swing, opens after scene $PER_ACT", size = sp * 0.9f) { start(swing(progress.furthest.act)) }.apply { setPadding(dp(14), 0, dp(16), dp(6)) }
        endless.isEnabled = open; endless.look(if (open) ButtonStyle.PRIMARY else ButtonStyle.LOCKED, if (open) Icon.ENDLESS else Icon.LOCK)
        val tall = if (roomy) 128 else 96; val furthest = progress.furthest
        var next: View? = null
        val body = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            if (upright && !roomy) addView(buttons(endless))
            for (a in Act.entries) {
                addView(label(a.title, sp * 1.1f).apply { gravity = Gravity.START; setTextColor(Palette.CREAM); setPadding(dp(8), dp(14), 0, dp(4)) })
                val cards = Level.ALL.filter { it.act == a }.map { l -> SceneCard(context, l, art, Palette.of(a), progress.stars(l), progress.open(l), l === furthest) { sounds.tap(); start(l) }.apply { isSoundEffectsEnabled = false } }
                addView(rows(cards, if (upright) (if (roomy) 6 else 3) else 6, tall)); cards.find { it.level === furthest }?.let { next = it }
            }
        }
        return page("", LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL; addView(starTally()); if (!upright || roomy) addView(endless, LinearLayout.LayoutParams(WRAP_CONTENT, dp(buttonDp))) }, body).also { v ->
            v.post { next?.let { n -> var y = 0; var q: View = n; while (q !== body) { y += q.top; q = q.parent as View }; (body.parent as ScrollView).scrollTo(0, (y - dp(tall)).coerceAtLeast(0)) } }
        }
    }

    private fun friends(): View = page("Friends", starTally(), rows(Friend.entries.map { t ->
        val owned = progress.owns(t)
        FriendCard(this, t, owned, t == progress.friend, art).apply { isEnabled = owned; isSoundEffectsEnabled = false; setOnClickListener { sounds.tap(); progress.friend = t; show(Card.FRIENDS) } }
    }, if (upright) 2 else 5, if (roomy) (if (upright) 270 else 318) else 150))

    private fun paused() = over(label("Paused", sp * 1.7f), buttons(
        button("Carry on", ButtonStyle.PRIMARY, Icon.PLAY) { carryOn() },
    ), buttons(
        button("Again", ButtonStyle.SECONDARY, Icon.AGAIN) { again() },
        button("Home", ButtonStyle.SECONDARY, Icon.HOME) { home() },
    ), *listOfNotNull(helpButton(view.stage!!.level)).map { buttons(it) }.toTypedArray())

    /** Only after a few lost tries, so that everyone has a think first. */
    private fun helpButton(l: Level): View? = if (l.how.isEmpty() || progress.tries(l) < 2 || view.stage?.helped == true) null else button("Show me how", ButtonStyle.SECONDARY, Icon.HINT) { start(l, help = true) }

    private fun end(): View {
        val e = ended!!; val l = e.stage.level; val stage = e.stage
        val parts = ArrayList<View>()
        parts += label(e.title, sp * 1.7f)
        if (!l.endless && stage.fed) {
            val size = dp(if (roomy) 170 else if (upright) 120 else 92); val all = progress.stars(l); val now = Progress.earned(stage)
            val who = ImageView(this).apply { setImageBitmap(art.friend(progress.friend)) }
            val stars = StarsDrawable(dp(if (roomy) 62 else 42), dp(8)).apply { bits = all }
            if (!e.seen) { // this go's stars come one by one
                stars.bits = all and now.inv()
                var k = 0
                for (i in 0..2) if (now shr i and 1 == 1) { val at = k++; who.postDelayed({ stars.bits = stars.bits or (1 shl i); sounds.star(at) }, 350L + at * 320) }
                e.seen = true
            }
            parts += LinearLayout(this).apply {
                gravity = Gravity.CENTER
                addView(who, LinearLayout.LayoutParams(size, size).apply { marginEnd = dp(18) })
                addView(ImageView(context).apply { setImageDrawable(stars); contentDescription = "${Integer.bitCount(all)} of 3 stars" })
            }
        }
        if (e.text.isNotEmpty()) parts += label(e.text, sp * 0.95f).apply { setLineSpacing(dp(3).toFloat(), 1f) }
        val next = Level.ALL.getOrNull(l.index + 1)?.takeIf { !l.endless && stage.fed && progress.open(it) }
        val then = ArrayList<View>()
        if (next != null) then += button("Next", ButtonStyle.PRIMARY, Icon.NEXT) { start(next) }
        then += button("Again", if (next == null) ButtonStyle.PRIMARY else ButtonStyle.SECONDARY, Icon.AGAIN) { start(l) }
        if (!stage.fed) helpButton(l)?.let { then += it }
        then += button("Home", ButtonStyle.SECONDARY, Icon.HOME) { home() }
        if (upright && !roomy && then.size > 2) { parts += buttons(then[0]); parts += buttons(*then.drop(1).toTypedArray()) } else parts += buttons(*then.toTypedArray())
        return over(*parts.toTypedArray())
    }

    /** A big card in the middle, over the dimmed stage. Scrolls if a small screen can't fit it. */
    private fun over(vararg parts: View): View = FrameLayout(this).apply {
        setBackgroundColor(0x992A1218.toInt()); isClickable = true
        addView(ScrollView(context).apply {
            background = PaneDrawable(Palette.CARD, dp(8).toFloat(), round = 0.12f)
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

    /** What was earned so far is the player's, however it ends. */
    private fun keep() { view.stage?.let(progress::keep) }

    private fun home() {
        keep()
        view.rest(progress.furthest.act, progress.friend)
        music.play("title")
        show(Card.TITLE)
    }

    private fun swing(a: Act) = Level(a.ordinal * PER_ACT, "spark 2.6 5.4", endless = true)

    private fun start(l: Level, help: Boolean = false) {
        keep()
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        val s = Stage(l, live = true, easier = progress.tries(l)); if (l.endless) s.startSwing(Random.nextInt())
        view.start(s, progress.friend, if (l.endless) progress.best else 0, help, teach = l.tip.isNotEmpty() && progress.stars(l) == 0)
        music.play(if (l.boss != null) "boss" else l.act.file)
        show(null); showTip(if (help) "Do what the hand shows you" else if (l.endless && progress.best == 0) "Tap to let go. Fly to the next spool!" else if (progress.stars(l) == 0) l.tip else "")
    }

    private var tip: TextView? = null
    /** A line under the valance, which goes away by itself. */
    private fun showTip(s: String) {
        tip?.let(root::removeView); tip = null; if (s.isEmpty()) return
        val t = label(s, sp).apply { setTextColor(Palette.CREAM); setBackgroundColor(0); background = PaneDrawable(0xFF5A2A2A.toInt(), dp(4).toFloat()); setPadding(dp(22), dp(9), dp(22), dp(14)) }
        tip = t; root.addView(t, FrameLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT, Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL).apply { setMargins(dp(buttonDp + 16), 0, dp(buttonDp + 16), dp(if (roomy) 26 else 10)) })
        t.animate().alpha(0f).setStartDelay(5000).setDuration(600).withEndAction { root.removeView(t); if (tip === t) tip = null }
    }

    private fun again() { view.stage?.let { start(it.level, it.helped) } }

    /** Stops a live scene and shows how to carry on. Does nothing on the other screens. */
    private fun hold() {
        val s = view.stage ?: return
        if (card != null || s.over) return
        keep()
        view.letGo(); view.held = true
        window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        show(Card.PAUSE)
    }

    private fun carryOn() { window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON); show(null); view.carryOn() }

    private fun onOver(s: Stage) {
        showTip("")
        val l = s.level; val best = progress.best; val hadEndless = progress.endlessOpen; val boss = l.boss
        val friends = progress.keep(s); val now = progress.stars(l); val who = progress.friend.title
        val title = when {
            l.endless -> if (s.score > best) "New best!" else "What a swing!"
            s.fed -> if (l.index == Level.ALL.lastIndex) "The lamp is yours!" else if (boss != null) "${boss.title} is off!" else if (now == 7) "Bravo!" else "Yum!"
            boss != null -> "The candle burnt down"
            else -> "Nearly there!"
        }
        val text = buildList {
            if (l.endless) add("You got ${s.score}. Your best is ${progress.best}.")
            else if (s.fed) {
                if (boss != null) { if (now and 2 == 0) add("Keep half the candle for a star."); if (now and 4 == 0) add("Waste no more than two sandbags for a star.") }
                else { if (now and 2 == 0) add("Fireflies: ${Integer.bitCount(s.flies)} of 3. Get them all in one go."); if (now and 4 == 0) add("Touches: ${s.touches}. Can you do it in ${l.par}?") }
            } else if (boss != null) add("Drop the sandbags where ${boss.title} is going to be.")
            else add("$who is still hungry.")
            for (t in friends) add("New friend: ${t.title}!")
            if (!hadEndless && progress.endlessOpen) add("The Long Swing is open!")
        }.joinToString("\n")
        ended = Ended(s, title, text)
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

    /** Back pauses a scene, then leaves it. On the first screen it's Android's own Back, which leaves the app. */
    private fun back() { if (card == null) hold() else home() }

    @SuppressLint("GestureBackNavigation") // Android 12 and below only; backListener does the job after that
    @Deprecated("Android 13 and up use backListener instead")
    override fun onBackPressed() {
        @Suppress("DEPRECATION")
        if (card == Card.TITLE) super.onBackPressed() else back()
    }
}
