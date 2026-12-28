package io.github.realmrlogan.fibbercake.screens

import android.annotation.SuppressLint
import android.app.Activity
import android.content.res.Configuration
import android.graphics.drawable.GradientDrawable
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
import io.github.realmrlogan.fibbercake.BiscuitDrawable
import io.github.realmrlogan.fibbercake.ButtonStyle
import io.github.realmrlogan.fibbercake.Fonts
import io.github.realmrlogan.fibbercake.Icon
import io.github.realmrlogan.fibbercake.MenuDrawable
import io.github.realmrlogan.fibbercake.OneStar
import io.github.realmrlogan.fibbercake.Palette
import io.github.realmrlogan.fibbercake.StarsDrawable
import io.github.realmrlogan.fibbercake.biscuitButton
import io.github.realmrlogan.fibbercake.look
import io.github.realmrlogan.fibbercake.play.Filling
import io.github.realmrlogan.fibbercake.play.Hunt
import io.github.realmrlogan.fibbercake.play.Knife
import io.github.realmrlogan.fibbercake.play.Level
import io.github.realmrlogan.fibbercake.play.PER_WORLD
import io.github.realmrlogan.fibbercake.play.Progress
import io.github.realmrlogan.fibbercake.play.Rush
import io.github.realmrlogan.fibbercake.play.Stage
import io.github.realmrlogan.fibbercake.play.World
import io.github.realmrlogan.fibbercake.scene.picture
import io.github.realmrlogan.gamekit.BackListener
import io.github.realmrlogan.gamekit.Music
import io.github.realmrlogan.gamekit.dp
import io.github.realmrlogan.gamekit.exitToToybox
import io.github.realmrlogan.gamekit.goFullscreen
import io.github.realmrlogan.gamekit.paintsEverything
import io.github.realmrlogan.gamekit.showIf

/** The whole game on one screen: the table, with the first screen or another card over it. */
class PlayActivity : Activity(), PlayView.Ended {
    /** What is over the table. */
    private enum class Card { TITLE, LEVELS, PANTRY, PAUSE, END }

    private val backListener = BackListener(this, ::back)
    private val progress by lazy { Progress(PrefsStore(this)) }
    private lateinit var sounds: Sounds
    private val music by lazy { Music(this, loudness = .35f) }
    private lateinit var view: PlayView
    private lateinit var root: FrameLayout
    private val art by lazy { CardArt(this) { view.outlines } }

    /** Null while playing. */
    private var card: Card? = Card.TITLE
    private var shown: View? = null
    private lateinit var pause: Button; private lateinit var again: Button; private lateinit var bulb: Button
    private val logo by lazy { assets.picture("logo") }
    private var ended: Ended? = null
    private var level: Level? = null

    /** What the card at the end says. Kept, so that turning the screen doesn't change it. */
    private class Ended(val title: String, val text: String, val level: Level?, val stars: Int, val won: Boolean, var seen: Boolean = false)

    private val roomy get() = resources.configuration.smallestScreenWidthDp >= 600 // a tablet
    private val upright get() = resources.configuration.run { screenHeightDp > screenWidthDp }
    private val buttonDp get() = if (roomy) 68 else 54
    private val sp get() = if (roomy) 25f else 18f

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        paintsEverything()
        Fonts.load(assets)
        window.attributes = window.attributes.apply { layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS }
        sounds = Sounds(assets)
        view = PlayView(this, sounds, this)
        root = FrameLayout(this)
        setContentView(root)
        root.setOnApplyWindowInsetsListener { _, insets ->
            val hole = insets.displayCutout
            view.clearOfCamera((hole?.safeInsetLeft ?: 0).toFloat(), (hole?.safeInsetRight ?: 0).toFloat())
            root.setPadding(0, 0, 0, 0); placeButtons(); shown?.let(::clearOfCamera)
            insets
        }
        layOut(); showSound(); home()
    }

    /** Builds what's over the table for the screen as it is now. The table itself is the same view throughout. */
    private fun layOut() {
        root.removeAllViews(); root.addView(view)
        pause = button("", ButtonStyle.SECONDARY, Icon.PAUSE, says = "Pause") { hold() }
        again = button("", ButtonStyle.SECONDARY, Icon.AGAIN, says = "A new cake") { again() }
        bulb = button("", ButtonStyle.PRIMARY, Icon.BULB, says = "Show me how") { view.showHow(); bulb.showIf(false) }
        for (b in listOf(pause, again, bulb)) root.addView(b)
        placeButtons(); shown = null
    }

    private fun placeButtons() {
        val right = view.safeRight.toInt()
        listOf(pause, again, bulb).forEachIndexed { i, b -> b.layoutParams = FrameLayout.LayoutParams(dp(buttonDp), dp(buttonDp), Gravity.TOP or Gravity.END).apply { setMargins(0, dp(10), dp(12) + right + i * dp(buttonDp + 8), 0) } }
    }
    private fun clearOfCamera(v: View) { val s = maxOf(view.safeLeft, view.safeRight).toInt(); v.setPadding(s, 0, s, 0) }

    override fun onConfigurationChanged(c: Configuration) { super.onConfigurationChanged(c); layOut(); show(card) }

    // ---- Cards, made when they're shown

    private fun show(what: Card?) {
        card = what
        shown?.let(root::removeView)
        shown = when (what) { Card.TITLE -> title(); Card.LEVELS -> levels(); Card.PANTRY -> pantry(); Card.PAUSE -> paused(); Card.END -> end(); null -> null }
        shown?.let { root.addView(it, FrameLayout.LayoutParams(MATCH_PARENT, MATCH_PARENT)); if (what != Card.PAUSE && what != Card.END) clearOfCamera(it) }
        val l = level; val playing = what == null
        pause.showIf(playing); again.showIf(playing && l != null && !l.isSpot); bulb.showIf(playing && l != null && !l.isSpot && progress.tries(l) >= 2 && view.stage?.helped != true)
        backListener.listen(what != Card.TITLE)
        if (what == Card.LEVELS || what == Card.PANTRY) view.sleep() else view.wake() // those cover it
    }

    private fun button(label: String, style: ButtonStyle, icon: Icon? = null, says: String = label, size: Float = sp, onClick: () -> Unit) =
        biscuitButton(this, label, style, icon, says, size) { sounds.tap(); onClick() }.apply { isSoundEffectsEnabled = false }

    private var sound: Button? = null

    private fun title(): View {
        val w = resources.configuration.screenWidthDp; val next = progress.furthest
        val play = button("Play", ButtonStyle.PRIMARY, Icon.PLAY, says = "Play level ${next.index + 1}", size = if (roomy) 42f else 30f) { start(next) }
        play.setPadding(dp(if (roomy) 46 else 32), 0, dp(if (roomy) 56 else 40), dp(6)); play.look(ButtonStyle.PRIMARY, Icon.PLAY, if (roomy) 44 else 32)
        val small = if (roomy) 88 else if (upright) 64 else 54
        val more = listOf(
            button("", ButtonStyle.SECONDARY, Icon.SLICE, says = "All cakes") { show(Card.LEVELS) },
            button("", ButtonStyle.SECONDARY, Icon.KNIFE, says = "Pantry") { show(Card.PANTRY) },
            button("", ButtonStyle.SECONDARY, Icon.CANDLE, says = if (progress.rushOpen) "The Late Rush, best ${progress.best}" else "The Late Rush, opens after ${Progress.RUSH_AFTER} cakes in the café") { rush() }.apply { if (!progress.rushOpen) { isEnabled = false; look(ButtonStyle.LOCKED, Icon.LOCK) } },
        )
        val sign = ImageView(this).apply { setImageBitmap(logo); adjustViewBounds = true; contentDescription = "Fibbercake" }
        val buttons = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER_HORIZONTAL; clipChildren = false
            if (!upright) addView(sign, LinearLayout.LayoutParams(dp((w * .43f).toInt().coerceAtMost(if (roomy) 600 else ((resources.configuration.screenHeightDp - 200) * 1.45f).toInt())), WRAP_CONTENT))
            addView(play, LinearLayout.LayoutParams(WRAP_CONTENT, dp(if (roomy) 108 else if (upright) 76 else 66)).apply { topMargin = dp(if (roomy) 22 else 6) })
            addView(LinearLayout(context).apply { for (x in more) addView(x, LinearLayout.LayoutParams(dp(small), dp(small)).apply { setMargins(dp(8), 0, dp(8), 0) }) }, LinearLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT).apply { topMargin = dp(if (roomy) 22 else if (upright) 12 else 6) })
        }
        return FrameLayout(this).apply {
            addView(buttons, FrameLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT, if (upright) Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL else Gravity.CENTER_VERTICAL or Gravity.START).apply { if (upright) bottomMargin = dp(resources.configuration.screenHeightDp / 28) else { marginStart = dp((w * .035f).toInt()); if (roomy) topMargin = dp(18) else { gravity = Gravity.BOTTOM or Gravity.START; bottomMargin = dp(8) } } })
            if (upright) addView(sign, FrameLayout.LayoutParams(dp((w * .68f).toInt()), WRAP_CONTENT, Gravity.TOP or Gravity.CENTER_HORIZONTAL).apply { topMargin = dp(buttonDp + 12) })
            addView(button("Exit", ButtonStyle.SECONDARY, Icon.EXIT, says = "Exit to Toybox") { exitToToybox() }, FrameLayout.LayoutParams(WRAP_CONTENT, dp(buttonDp), Gravity.TOP or Gravity.START).apply { setMargins(dp(12), dp(10), 0, 0) })
            sound = button("", ButtonStyle.SECONDARY, Icon.SOUND) { nextSound() }
            addView(sound, FrameLayout.LayoutParams(dp(buttonDp), dp(buttonDp), Gravity.TOP or Gravity.END).apply { setMargins(0, dp(10), dp(12), 0) })
            showSound()
        }
    }

    /** A full screen of its own, with a way back and something at the other end of the top. */
    private fun page(heading: String, end: View?, body: View): View = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL; isClickable = true // nothing behind it can be touched
        background = GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, intArrayOf(0xFFFFE3DC.toInt(), 0xFFFFF3E2.toInt()))
        addView(LinearLayout(context).apply {
            gravity = Gravity.CENTER_VERTICAL; setPadding(dp(12), dp(10), dp(12), dp(6))
            addView(button("", ButtonStyle.SECONDARY, Icon.BACK, says = "Back") { home() }, LinearLayout.LayoutParams(dp(buttonDp), dp(buttonDp)))
            addView(label(heading, sp * 1.3f).apply { gravity = Gravity.START }, LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f).apply { marginStart = dp(16) })
            if (end != null) addView(end, LinearLayout.LayoutParams(WRAP_CONTENT, dp(buttonDp)))
        })
        addView(ScrollView(context).apply { isVerticalScrollBarEnabled = false; clipToPadding = false; setPadding(dp(12), 0, dp(12), dp(16)); addView(body) }, LinearLayout.LayoutParams(MATCH_PARENT, 0, 1f))
    }

    /** Rows of things that all have one size and fill the width. */
    private fun rows(things: List<View>, across: Int, tall: Int) = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        for (l in things.chunked(across)) addView(LinearLayout(context).apply {
            for (t in l) addView(t, LinearLayout.LayoutParams(0, dp(tall), 1f).apply { setMargins(dp(5), dp(5), dp(5), dp(5)) })
            repeat(across - l.size) { addView(View(context), LinearLayout.LayoutParams(0, 1, 1f).apply { setMargins(dp(5), 0, dp(5), 0) }) }
        })
    }

    private fun starTally() = label("${progress.allStars}", sp).apply {
        setCompoundDrawablesRelativeWithIntrinsicBounds(OneStar(dp(if (roomy) 32 else 24)), null, null, null); compoundDrawablePadding = dp(6); contentDescription = "${progress.allStars} stars"
        setPadding(dp(6), 0, dp(10), 0); gravity = Gravity.CENTER_VERTICAL
    }

    /** A name on a biscuit of its own. */
    private fun heading(s: String, colour: Int) = LinearLayout(this).apply {
        setPadding(dp(5), dp(14), 0, dp(2))
        addView(label(s, sp).apply { setTextColor(Palette.CREAM); setPadding(dp(20), dp(8), dp(20), dp(8)); background = BiscuitDrawable(colour, dp(14).toFloat()) })
    }

    private fun levels(): View {
        val across = if (!upright) 6 else if (roomy) 4 else 3; val tall = if (roomy) (if (upright) 178 else 186) else 112; val first = progress.furthest; var next: View? = null
        val body = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            for (w in World.entries) {
                addView(heading(w.title, if (progress.open(w)) Palette.of(w) else Palette.STALE))
                val cards = w.levels.map { l -> LevelCard(context, l, art, progress.open(l), l == first, progress.stars(l)) { sounds.tap(); start(l) } }
                addView(rows(cards, across, tall)); cards.find { it.level == first }?.let { next = it }
            }
        }
        return page("Cakes", starTally(), body).also { v -> v.post { next?.let { n -> var y = 0; var q: View = n; while (q !== body) { y += q.top; q = q.parent as View }; (body.parent as ScrollView).scrollTo(0, (y - dp(tall) / 2).coerceAtLeast(0)) } } }
    }

    private fun pantry(): View {
        val across = if (!upright) 5 else if (roomy) 4 else 3; val tall = if (roomy) 190 else 126
        return page("Pantry", starTally(), LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            addView(heading("Fillings", Palette.PINK)); addView(rows(Filling.entries.map { f -> TreatCard(context, f.title, f.stars, progress.owns(f), f == progress.filling, true, { art.slice(f, it) }) { progress.filling = f; sounds.play("snug"); show(Card.PANTRY) } }, across, tall))
            addView(heading("Knives", Palette.PINK)); addView(rows(Knife.entries.map { k -> TreatCard(context, k.title, k.stars, progress.owns(k), k == progress.knife, false, { art.knife(k, it) }) { progress.knife = k; sounds.play("cut"); show(Card.PANTRY) } }, across, tall))
        })
    }

    private fun paused() = over(label("Paused", sp * 1.7f), buttons(button("Carry on", ButtonStyle.PRIMARY, Icon.PLAY) { carryOn() }), buttons(
        button("Again", ButtonStyle.SECONDARY, Icon.AGAIN) { again() }, button("Home", ButtonStyle.SECONDARY, Icon.HOME) { home() }))

    private fun end(): View {
        val e = ended!!; val l = e.level; val parts = ArrayList<View>()
        parts += label(e.title, sp * 1.6f)
        if (l != null && e.won) {
            val now = progress.stars(l); val stars = StarsDrawable(dp(if (roomy) 72 else 48), dp(8)).apply { bits = now }; val holder = ImageView(this).apply { setImageDrawable(stars); contentDescription = "${Integer.bitCount(now)} of 3 stars" }
            if (!e.seen) { stars.bits = now and e.stars.inv(); var k = 0; for (i in 0..2) if (e.stars shr i and 1 == 1) { val at = k++; holder.postDelayed({ stars.bits = stars.bits or (1 shl i); sounds.star(at) }, 300L + at * 320) }; e.seen = true }
            parts += holder
        }
        if (e.text.isNotEmpty()) parts += label(e.text, sp * .85f).apply { setTextColor(Palette.SOFT); setLineSpacing(dp(3).toFloat(), 1f) }
        val next = l?.next?.takeIf { e.won && progress.open(it) }; val then = ArrayList<View>()
        if (next != null) then += button("Next", ButtonStyle.PRIMARY, Icon.NEXT) { start(next) }
        then += button(if (e.won || l == null) "Again" else "New cake", if (next == null) ButtonStyle.PRIMARY else ButtonStyle.SECONDARY, Icon.AGAIN) { again() }
        if (l != null && !e.won && progress.tries(l) >= 2) then += button("Show me", ButtonStyle.SECONDARY, Icon.BULB) { again(); view.showHow(); bulb.showIf(false) }
        then += button("Home", ButtonStyle.SECONDARY, Icon.HOME) { home() }
        if (upright && !roomy && then.size > 2) { parts += buttons(then[0]); parts += buttons(*then.drop(1).toTypedArray()) } else parts += buttons(*then.toTypedArray())
        return over(*parts.toTypedArray())
    }

    /** A menu in the middle, over a dimmed table. Scrolls if a small screen can't fit it. */
    private fun over(vararg parts: View): View = FrameLayout(this).apply {
        setBackgroundColor(0x70301018); isClickable = true
        addView(ScrollView(context).apply {
            background = MenuDrawable(dp(44).toFloat()); isVerticalScrollBarEnabled = false
            addView(LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER_HORIZONTAL
                setPadding(dp(if (upright && !roomy) 26 else 46), dp(if (roomy) 40 else 28), dp(if (upright && !roomy) 26 else 46), dp(if (roomy) 38 else 26))
                for (p in parts) addView(p, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT))
            }, ViewGroup.LayoutParams(WRAP_CONTENT, WRAP_CONTENT))
        }, FrameLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT, Gravity.CENTER).apply { setMargins(dp(6), dp(6), dp(6), dp(6)) })
    }

    private fun buttons(vararg b: View) = LinearLayout(this).apply { gravity = Gravity.CENTER; for (x in b) addView(x, LinearLayout.LayoutParams(WRAP_CONTENT, dp(buttonDp)).apply { setMargins(dp(5), dp(6), dp(5), dp(6)) }) }

    private fun label(s: String, size: Float) = TextView(this).apply { text = s; textSize = size; typeface = Fonts.display; setTextColor(Palette.COCOA); gravity = Gravity.CENTER; includeFontPadding = false; setPadding(0, dp(5), 0, dp(5)) }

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

    /** What was earned so far is the player's, however it ends. */
    private fun keep() { view.stage?.takeIf { view.rush == null }?.let(progress::keep); view.hunt?.let(progress::keep); view.rush?.let(progress::keep) }
    private fun dress() = view.look(progress.filling, progress.knife, Filling.entries.filter(progress::owns))
    private fun awake(on: Boolean) { if (on) window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) else window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) }

    private fun home() { keep(); awake(false); level = null; dress(); view.rest(progress.furthest.world); music.play("home"); show(Card.TITLE); art.warm() }

    private fun start(l: Level) {
        keep(); awake(true); level = l; dress(); val first = l.index == 0 && !progress.done(l)
        view.start(l, progress.tries(l), first, if (l.inWorld <= 1) l.world.brings else if (l.big) "A big guest! It wants ${l.targets.size} pieces, one after the other." else null)
        music.play(if (l.world.ordinal % 2 == 0) "bake" else "stroll"); show(null)
    }
    private fun rush() { keep(); awake(true); level = null; dress(); view.startRush(Rush(view.outlines)); music.play("rush"); show(null) }
    private fun again() { if (view.rush != null) rush() else level?.let { l -> if (view.stage?.run { cuts > 0 && !over } == true) progress.lost(l); start(l) } }

    /** Stops the game and shows how to carry on. Does nothing on the other screens. */
    private fun hold() { if (card != null) return; keep(); view.letGo(); view.held = true; awake(false); show(Card.PAUSE) }
    private fun carryOn() { awake(true); show(null); view.carryOn() }

    private fun finish(e: Ended, sound: String) { ended = e; awake(false); sounds.play(sound); show(Card.END) }

    /** Keeps what was won, and says what it opened. */
    private fun news(l: Level, keep: () -> List<Enum<*>>): String {
        val hadRush = progress.rushOpen; val won = keep()
        return buildList {
            for (x in won) add(if (x is Filling) "New filling: ${x.title}!" else "New knife: ${(x as Knife).title}!")
            if (!hadRush && progress.rushOpen) add("The Late Rush is open!")
            if (l.inWorld == PER_WORLD - 1 && l.next != null) add("Next stop: ${l.next!!.world.title}!")
        }.joinToString("\n")
    }

    override fun stage(s: Stage) {
        val l = s.level; val stars = s.stars; val news = news(l) { progress.keep(s) }
        val how = if (news.isNotEmpty()) news else if (s.helped) "Now try it without help!" else if (stars == 7) "" else if (stars and 2 == 0) "Fit every piece snugly for a star." else "Use fewer cuts for a star."
        finish(Ended(if (stars == 7) "Perfect!" else if (stars > 1) "Delicious!" else "Yum!", how, l, stars, true), "won")
    }
    override fun missed(s: Stage) { progress.lost(s.level); finish(Ended("Still hungry!", if (progress.tries(s.level) == 1) "Look for the edge that matches the mouth." else "Your knife is steadier now.", s.level, 0, false), "lost") }
    override fun hunt(h: Hunt) { val news = news(h.level) { progress.keep(h) }; finish(Ended(if (h.wrong == 0) "Nothing fools you!" else "Found them all!", news.ifEmpty { if (h.wrong > 0) "Find them all at the first try for more stars." else "" }, h.level, h.stars, true), "won") }
    override fun rush(r: Rush) { val best = progress.best; progress.keep(r); finish(Ended(if (r.served > best) "New best!" else "Closing time!", "You fed ${r.served}. Your best is ${progress.best}.", null, 0, false), if (r.served > best) "won" else "lost") }

    // ---- Android

    override fun onResume() { super.onResume(); if (card != Card.LEVELS && card != Card.PANTRY) view.wake(); sounds.resume(); music.resume() }
    override fun onPause() { hold(); view.sleep(); sounds.pause(); music.pause(); super.onPause() }
    override fun onDestroy() { view.release(); art.release(); sounds.release(); music.release(); super.onDestroy() }
    override fun onWindowFocusChanged(hasFocus: Boolean) { super.onWindowFocusChanged(hasFocus); if (hasFocus) goFullscreen() else hold() } // notification shade, a call, recents

    /** Back pauses the game, then leaves it. On the first screen it's Android's own Back, which leaves the app. */
    private fun back() { if (card == null) hold() else home() }

    @SuppressLint("GestureBackNavigation") // Android 12 and below only; backListener does the job after that
    @Deprecated("Android 13 and up use backListener instead")
    override fun onBackPressed() { @Suppress("DEPRECATION") if (card == Card.TITLE) super.onBackPressed() else back() }
}
