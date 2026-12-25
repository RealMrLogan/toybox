package io.github.realmrlogan.wigglewatt.screens

import android.annotation.SuppressLint
import android.app.Activity
import android.content.pm.ApplicationInfo
import android.content.res.Configuration
import android.graphics.BitmapFactory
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
import io.github.realmrlogan.gamekit.showIf
import io.github.realmrlogan.wigglewatt.ButtonStyle
import io.github.realmrlogan.wigglewatt.Fonts
import io.github.realmrlogan.wigglewatt.Icon
import io.github.realmrlogan.wigglewatt.OneStar
import io.github.realmrlogan.wigglewatt.Palette
import io.github.realmrlogan.wigglewatt.StarsDrawable
import io.github.realmrlogan.wigglewatt.TubeDrawable
import io.github.realmrlogan.wigglewatt.look
import io.github.realmrlogan.wigglewatt.play.Arena
import io.github.realmrlogan.wigglewatt.play.District
import io.github.realmrlogan.wigglewatt.play.Level
import io.github.realmrlogan.wigglewatt.play.PER_DISTRICT
import io.github.realmrlogan.wigglewatt.play.Phase
import io.github.realmrlogan.wigglewatt.play.Progress
import io.github.realmrlogan.wigglewatt.play.Skin
import io.github.realmrlogan.wigglewatt.tubeButton
import kotlin.random.Random

/** The whole game on one screen: the arena, what's written over it, and the first screen or another card on top. */
class PlayActivity : Activity() {
    /** What is over the arena. */
    private enum class Card { TITLE, ROUNDS, WIGGLERS, PAUSE, END }

    private val backListener = BackListener(this, ::back)
    private val progress by lazy { Progress(PrefsStore(this)) }
    private lateinit var sounds: Sounds
    private val music by lazy { Music(this, loudness = 0.42f) }
    private val pictures by lazy { Pictures(assets) }
    private val game = Game()
    private lateinit var arena: ArenaView
    private lateinit var hud: HudView
    private lateinit var root: FrameLayout

    /** Null during a round. */
    private var card: Card? = Card.TITLE
    private var shown: View? = null
    private lateinit var pause: Button
    private var ended: Ended? = null
    /** The list shows the rush hour. */
    private var rush = false
    private var safe = 0

    /** What the card after a round says. Kept, so that laying it out again doesn't change it. */
    private class Ended(val arena: Arena, val title: String, val text: String, var seen: Boolean = false)

    private val roomy get() = resources.configuration.smallestScreenWidthDp >= 600 // a tablet
    private val upright get() = resources.configuration.run { screenHeightDp > screenWidthDp }
    private val buttonDp get() = if (roomy) 68 else 54
    private val sp get() = if (roomy) 25f else 18f

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        Fonts.load(assets)
        window.attributes = window.attributes.apply { layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS }
        sounds = Sounds(assets)
        arena = ArenaView(this, game, pictures, sounds)
        hud = HudView(this, game, pictures, ::onOver)
        if (applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0) hud.readOut = { "${arena.fps} fps, ${arena.slowestMs} ms" }
        root = FrameLayout(this)
        root.setBackgroundColor(Palette.NIGHT)
        setContentView(root)
        root.setOnApplyWindowInsetsListener { _, insets ->
            val hole = insets.displayCutout; safe = maxOf(hole?.safeInsetLeft ?: 0, hole?.safeInsetRight ?: 0)
            hud.safe = safe.toFloat(); placePause(); shown?.let(::clearOfCamera)
            insets
        }
        layOut()
        showSound()
        home()
    }

    /** Builds what's over the arena for the screen as it is now. The arena itself is the same view throughout. */
    private fun layOut() {
        if (arena.parent == null) { root.addView(arena); root.addView(hud) }
        while (root.childCount > 2) root.removeViewAt(2)
        hud.roomy = roomy
        pause = button("", ButtonStyle.SECONDARY, Icon.PAUSE, says = "Pause") { hold() }
        root.addView(pause); placePause()
        shown = null
    }

    private fun placePause() { pause.layoutParams = FrameLayout.LayoutParams(dp(buttonDp), dp(buttonDp), Gravity.TOP or Gravity.END).apply { setMargins(0, dp(8), dp(10) + safe, 0) } }
    private fun clearOfCamera(v: View) = v.setPadding(safe, 0, safe, 0)

    override fun onConfigurationChanged(c: Configuration) { super.onConfigurationChanged(c); layOut(); show(card) }

    // ---- Cards, made when they're shown

    private fun show(what: Card?) {
        card = what
        shown?.let(root::removeView)
        shown = when (what) { Card.TITLE -> title(); Card.ROUNDS -> rounds(); Card.WIGGLERS -> wigglers(); Card.PAUSE -> paused(); Card.END -> end(); null -> null }
        shown?.let { root.addView(it, FrameLayout.LayoutParams(MATCH_PARENT, MATCH_PARENT)); if (what != Card.PAUSE && what != Card.END) clearOfCamera(it) }
        pause.showIf(what == null)
        backListener.listen(what != Card.TITLE)
        // The lists cover the arena, and nothing moves under the pause card.
        arena.renderMode = if (what == Card.ROUNDS || what == Card.WIGGLERS || what == Card.PAUSE) android.opengl.GLSurfaceView.RENDERMODE_WHEN_DIRTY else android.opengl.GLSurfaceView.RENDERMODE_CONTINUOUSLY
        if (what == null) hud.requestFocus()
        hud.invalidate()
    }

    private fun button(label: String, style: ButtonStyle, icon: Icon? = null, says: String = label, size: Float = sp, onClick: () -> Unit) =
        tubeButton(this, label, style, icon, says, size) { sounds.tap(); onClick() }.apply { isSoundEffectsEnabled = false }

    private fun title(): View {
        val w = resources.configuration.screenWidthDp; val tall = resources.configuration.screenHeightDp; val next = progress.furthest
        val play = button("Play", ButtonStyle.PRIMARY, Icon.PLAY, says = "Play ${next.title}", size = if (roomy) 44f else 31f) { start(next) }
        play.setPadding(dp(if (roomy) 46 else 32), 0, dp(if (roomy) 56 else 40), 0); play.look(ButtonStyle.PRIMARY, Icon.PLAY, if (roomy) 44 else 32)
        val small = if (roomy) 88 else 64
        val more = listOf(Icon.CITY to button("", ButtonStyle.SECONDARY, says = "All rounds") { rush = progress.furthest.rush; show(Card.ROUNDS) }, Icon.WIGGLER to button("", ButtonStyle.SECONDARY, says = "Wigglers") { show(Card.WIGGLERS) })
        for ((i, b) in more) b.look(ButtonStyle.SECONDARY, i, if (roomy) 44 else 31)
        val logo = ImageView(this).apply { setImageBitmap(assets.open("art/logo.webp").use(BitmapFactory::decodeStream)); adjustViewBounds = true; contentDescription = "Wigglewatt" }
        val row = LinearLayout(this).apply { gravity = Gravity.CENTER; clipChildren = false; for ((v, high) in listOf<Pair<View, Int>>(play to (if (roomy) 104 else 72)) + more.map { it.second to small }) addView(v, LinearLayout.LayoutParams(if (v === play) WRAP_CONTENT else dp(high), dp(high)).apply { setMargins(dp(8), 0, dp(8), 0) }) }
        return FrameLayout(this).apply {
            clipChildren = false; setBackgroundColor(0x700B0A1E) // the city stays behind the name
            addView(logo, FrameLayout.LayoutParams(dp(if (upright) (w * 0.94f).toInt() else minOf((w * 0.66f).toInt(), (tall * 1.35f).toInt())), WRAP_CONTENT, Gravity.TOP or Gravity.CENTER_HORIZONTAL).apply { topMargin = dp(tall / if (upright) 7 else 9) })
            addView(row, FrameLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT, Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL).apply { bottomMargin = dp(tall / 8) })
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
            addView(label(heading, sp * 1.3f).apply { gravity = Gravity.START; setTextColor(Palette.WHITE) }, LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f).apply { if (heading.isNotEmpty()) marginStart = dp(16) })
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
        setPadding(dp(6), 0, dp(12), 0); gravity = Gravity.CENTER_VERTICAL
    }

    private fun rounds(): View {
        val open = progress.endlessOpen; val best = progress.best; val tight = upright && !roomy
        val night = button(if (open) (if (best > 0 && !tight) "All Night: $best" else "All Night") else "After round $PER_DISTRICT", ButtonStyle.SECONDARY, says = if (open) "All Night, best $best" else "All Night, opens after round $PER_DISTRICT", size = sp * 0.9f) { start(Level.endless(progress.furthest.district)) }
        night.isEnabled = open; night.look(if (open) ButtonStyle.GOLD else ButtonStyle.LOCKED, if (open) Icon.MOON else Icon.LOCK)
        val hour = if (!progress.rushOpen) null else button(if (rush) "First time" else "Rush hour", ButtonStyle.PRIMARY, Icon.BOLT, size = sp * 0.9f) { rush = !rush; show(Card.ROUNDS) }
        val all = if (rush && progress.rushOpen) Level.RUSH else Level.ALL
        val tall = if (roomy) 124 else 92; val furthest = progress.furthest
        var next: View? = null
        val body = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            if (tight) addView(buttons(*listOfNotNull(night, hour).toTypedArray()))
            for (d in District.entries) {
                val here = all.filter { it.district == d }; val lit = here.any(progress::open)
                addView(label(d.title, sp * 1.1f).apply { gravity = Gravity.START; setTextColor(if (lit) Palette.of(d) else Palette.OFF); setPadding(dp(8), dp(14), 0, dp(4)) })
                val cards = here.map { l -> RoundCard(context, l, pictures, Palette.of(d), progress.stars(l), progress.open(l), l === furthest) { sounds.tap(); start(l) }.apply { isSoundEffectsEnabled = false } }
                addView(rows(cards, if (tight) 3 else if (roomy && !upright) 9 else 5, tall)); cards.find { it.level === furthest }?.let { next = it }
            }
        }
        val end = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL; addView(starTally()); if (!tight) for (b in listOfNotNull(hour, night)) addView(b, LinearLayout.LayoutParams(WRAP_CONTENT, dp(buttonDp)).apply { marginStart = dp(6) }) }
        return page("", end, body).also { v ->
            v.post { next?.let { n -> var y = 0; var q: View = n; while (q !== body) { y += q.top; q = q.parent as View }; (body.parent as ScrollView).scrollTo(0, (y - dp(tall)).coerceAtLeast(0)) } }
        }
    }

    private fun wigglers(): View = page("Wigglers", starTally(), rows(Skin.entries.map { t ->
        val owned = progress.owns(t)
        SkinCard(this, t, owned, t == progress.skin, pictures).apply { isEnabled = owned; isSoundEffectsEnabled = false; setOnClickListener { sounds.tap(); progress.skin = t; show(Card.WIGGLERS) } }
    }, if (upright) 3 else if (roomy) 4 else 4, if (roomy) 212 else 142))

    private fun paused(): View = over(label("Paused", sp * 1.7f), label(goalOf(game.arena.level), sp).apply { setTextColor(Palette.YELLOW) }, buttons(
        button("Carry on", ButtonStyle.PRIMARY, Icon.PLAY) { carryOn() },
        button("", ButtonStyle.SECONDARY, Icon.SWAP, says = "Hurry button on the other side") { progress.swapped = !progress.swapped; hud.swapped = progress.swapped; hud.invalidate() },
    ), buttons(
        button("Again", ButtonStyle.SECONDARY, Icon.AGAIN) { start(game.arena.level) },
        button("Home", ButtonStyle.SECONDARY, Icon.HOME) { home() },
    ))

    private fun end(): View {
        val e = ended!!; val a = e.arena; val l = a.level; val won = a.phase == Phase.WON
        val parts = ArrayList<View>()
        parts += label(e.title, sp * 1.7f).apply { setTextColor(if (won) Palette.YELLOW else Palette.WHITE) }
        if (!l.endless && won) {
            val all = progress.stars(l); val now = Progress.earned(a)
            val stars = StarsDrawable(dp(if (roomy) 72 else 50), dp(10)).apply { bits = all }
            val row = ImageView(this).apply { setImageDrawable(stars); contentDescription = "${Integer.bitCount(all)} of 3 stars"; setPadding(0, dp(8), 0, dp(4)) }
            if (!e.seen) { // this go's stars come one by one
                stars.bits = all and now.inv()
                var k = 0
                for (i in 0..2) if (now shr i and 1 == 1) { val at = k++; row.postDelayed({ stars.bits = stars.bits or (1 shl i); sounds.star(at) }, 350L + at * 320) }
                e.seen = true
            }
            parts += row
        }
        if (e.text.isNotEmpty()) parts += label(e.text, sp * 0.95f).apply { setLineSpacing(dp(4).toFloat(), 1f); setTextColor(Palette.SOFT) }
        val after = (if (l.rush) Level.RUSH else Level.ALL).getOrNull(l.number)?.takeIf { !l.endless && won && progress.open(it) }
        val then = ArrayList<View>()
        if (after != null) then += button("Next", ButtonStyle.PRIMARY, Icon.NEXT) { start(after) }
        then += button("Again", if (after == null) ButtonStyle.PRIMARY else ButtonStyle.SECONDARY, Icon.AGAIN) { start(l) }
        then += button("Home", ButtonStyle.SECONDARY, Icon.HOME) { home() }
        if (upright && !roomy && then.size > 2) { parts += buttons(then[0]); parts += buttons(*then.drop(1).toTypedArray()) } else parts += buttons(*then.toTypedArray())
        return over(*parts.toTypedArray())
    }

    /** A big card in the middle, over the dimmed arena. Scrolls if a small screen can't fit it. */
    private fun over(vararg parts: View): View = FrameLayout(this).apply {
        setBackgroundColor(0x880B0A1E.toInt()); isClickable = true
        addView(ScrollView(context).apply {
            background = TubeDrawable(Palette.PINK, dp(4).toFloat(), 0xF4161338.toInt(), round = 0.1f)
            isVerticalScrollBarEnabled = false
            addView(LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER_HORIZONTAL
                setPadding(dp(if (upright) 18 else 34), dp(if (roomy) 28 else 16), dp(if (upright) 18 else 34), dp(if (roomy) 26 else 14))
                for (p in parts) addView(p, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT))
            }, ViewGroup.LayoutParams(WRAP_CONTENT, WRAP_CONTENT))
        }, FrameLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT, Gravity.CENTER).apply { setMargins(dp(10), dp(8), dp(10), dp(8)) })
    }

    private fun buttons(vararg b: View) = LinearLayout(this).apply {
        gravity = Gravity.CENTER
        for (x in b) addView(x, LinearLayout.LayoutParams(WRAP_CONTENT, dp(buttonDp)).apply { setMargins(dp(5), dp(9), dp(5), dp(6)) })
    }

    private fun label(s: String, size: Float) = TextView(this).apply {
        text = s; textSize = size; typeface = Fonts.display; setTextColor(Palette.WHITE); gravity = Gravity.CENTER; includeFontPadding = false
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
    private fun keep() = synchronized(game) { if (game.playing) progress.keep(game.arena) else emptyList() }

    private fun home() {
        keep(); hud.letGo()
        val d = progress.furthest.district
        synchronized(game) { if (game.playing || card == Card.TITLE || game.arena.level.district != d) game.home(d) }
        window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        music.play("title")
        show(Card.TITLE)
    }

    private fun start(l: Level) {
        keep(); hud.letGo()
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        hud.best = progress.best; hud.swapped = progress.swapped; hud.banner = goalOf(l); hud.tip = if (progress.stars(l) == 0) tipOf(l) else ""
        synchronized(game) { game.start(l, progress.skin, Random.nextInt(), progress.tries(l)) }
        music.play(if (l.boss != null) "boss" else l.district.file)
        show(null)
    }

    /** Stops a live round and shows how to carry on. Does nothing on the other screens. */
    private fun hold() {
        if (card != null) return
        if (synchronized(game) { game.arena.phase != Phase.PLAYING }) return
        hud.letGo()
        synchronized(game) { game.paused = true; if (game.arena.level.endless) progress.keep(game.arena) }
        window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        show(Card.PAUSE)
    }

    private fun carryOn() { window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON); synchronized(game) { game.carryOn() }; show(null) }

    private fun onOver() {
        val a = game.arena; val l = a.level; val best = progress.best; val hadNight = progress.endlessOpen; val hadRush = progress.rushOpen; val won = a.phase == Phase.WON
        val new = keep(); val now = progress.stars(l); val most = a.most.toInt()
        val title = when {
            l.endless -> if (most > best) "New best!" else "What a night!"
            won -> if (l.number == Level.ALL.size) "The city shines again!" else if (l.boss != null) "${l.boss.title} gives up!" else if (now == 7) "Dazzling!" else "All lit up!"
            else -> "Nearly there!"
        }
        val text = buildList {
            if (l.endless) add("You shone at $most watts. Your best is ${progress.best}.")
            else if (won) { if (now and 2 == 0) add("Lose no fuse for a star."); if (now and 4 == 0) add("Finish in ${l.par} seconds for a star.") }
            else add(if (l.boss != null) "It got ${a.done} of its ${a.needed} lamps knocked out." else "You got to ${a.done} of ${a.needed}.")
            for (s in new) add("New wiggler: ${s.title}!")
            if (!hadNight && progress.endlessOpen) add("All Night is open!")
            if (!hadRush && progress.rushOpen) add("Rush hour is open!")
        }.joinToString("\n")
        ended = Ended(a, title, text)
        window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        show(Card.END)
    }

    // ---- Android

    override fun onResume() { super.onResume(); arena.onResume(); sounds.resume(); music.resume() }

    override fun onPause() { hold(); arena.onPause(); sounds.pause(); music.pause(); super.onPause() }

    override fun onDestroy() { sounds.release(); music.release(); super.onDestroy() }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) goFullscreen() else hold() // notification shade, a call, recents
    }

    /** Back pauses a round, then leaves it. On the first screen it's Android's own Back, which leaves the app. */
    private fun back() { if (card == null) hold() else home() }

    @SuppressLint("GestureBackNavigation") // Android 12 and below only; backListener does the job after that
    @Deprecated("Android 13 and up use backListener instead")
    override fun onBackPressed() {
        @Suppress("DEPRECATION")
        if (card == Card.TITLE) super.onBackPressed() else back()
    }
}
