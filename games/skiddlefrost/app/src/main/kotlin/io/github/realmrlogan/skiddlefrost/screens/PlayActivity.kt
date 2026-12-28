package io.github.realmrlogan.skiddlefrost.screens

import android.annotation.SuppressLint
import android.app.Activity
import android.content.res.Configuration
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
import io.github.realmrlogan.skiddlefrost.ButtonStyle
import io.github.realmrlogan.skiddlefrost.Fonts
import io.github.realmrlogan.skiddlefrost.Icon
import io.github.realmrlogan.skiddlefrost.InkDrawable
import io.github.realmrlogan.skiddlefrost.OneStar
import io.github.realmrlogan.skiddlefrost.Palette
import io.github.realmrlogan.skiddlefrost.PlateDrawable
import io.github.realmrlogan.skiddlefrost.StarsDrawable
import io.github.realmrlogan.skiddlefrost.lift
import io.github.realmrlogan.skiddlefrost.look
import io.github.realmrlogan.skiddlefrost.plateButton
import io.github.realmrlogan.skiddlefrost.play.Hat
import io.github.realmrlogan.skiddlefrost.play.Level
import io.github.realmrlogan.skiddlefrost.play.OWN_WINDOWS
import io.github.realmrlogan.skiddlefrost.play.Place
import io.github.realmrlogan.skiddlefrost.play.Progress
import io.github.realmrlogan.skiddlefrost.play.Ride
import io.github.realmrlogan.skiddlefrost.play.Run
import io.github.realmrlogan.skiddlefrost.play.Sketch
import io.github.realmrlogan.skiddlefrost.scene.Frame
import io.github.realmrlogan.skiddlefrost.scene.Pose
import io.github.realmrlogan.skiddlefrost.scene.file
import io.github.realmrlogan.skiddlefrost.scene.picture
import io.github.realmrlogan.skiddlefrost.tool
import kotlin.random.Random

private const val HINT_AFTER = 2 // rides that didn't get home, before the way can be shown

/** The whole game on one screen: the window, with its tools on the frame, and the first screen or another card over it. */
class PlayActivity : Activity() {
    /** What is over the window. */
    private enum class Card { TITLE, WINDOWS, OWN, CLOSET, PAUSE, END }

    private val backListener = BackListener(this, ::back)
    private val progress by lazy { Progress(PrefsStore(this)) }
    private lateinit var sounds: Sounds
    private val music by lazy { Music(this, loudness = 0.4f) }
    private lateinit var view: PlayView
    private lateinit var root: FrameLayout
    private val art by lazy { CardArt(this) }

    /** Null while the player draws and rides. */
    private var card: Card? = Card.TITLE
    private var shown: View? = null
    private var ended: Ended? = null
    /** Which of the player's own windows is open. */
    private var slot = 0
    private var safeLeft = 0; private var safeRight = 0

    /** What the card after a ride says. Kept, so that turning the screen doesn't change it. */
    private class Ended(val run: Run, val title: String, val text: String, val prize: Boolean, var seen: Boolean = false)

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
        view = PlayView(this, sounds, onChange = ::refresh, onMissed = ::onMissed, onOver = ::onOver)
        root = FrameLayout(this)
        setContentView(root)
        root.setOnApplyWindowInsetsListener { _, insets ->
            val hole = insets.displayCutout; val l = hole?.safeInsetLeft ?: 0; val r = hole?.safeInsetRight ?: 0
            if (l != safeLeft || r != safeRight) { safeLeft = l; safeRight = r; layOut(); view.fit(frame()); show(card) }
            insets
        }
        layOut()
        showSound()
        home()
    }

    // ---- The window and its tools

    /** The frame is wide where the tools are, and thin on the other sides. */
    private fun frame(): Frame {
        val thin = dp(if (roomy) 14 else 9); val wide = dp(if (roomy) 92 else 64)
        if (view.run == null) return Frame(thin + safeLeft, thin, thin + safeRight, thin)
        return if (upright) Frame(thin, wide, thin, wide) else Frame(wide + safeLeft, thin, wide + safeRight, thin)
    }

    private lateinit var tools: FrameLayout
    private val chosen = ArrayList<Pair<Tool, Button>>()
    private var goButton: Button? = null; private var undoButton: Button? = null; private var hintButton: Button? = null

    /** Builds what's over the window for the screen as it is now. The window itself is the same view throughout. */
    private fun layOut() {
        root.removeAllViews()
        root.addView(view)
        tools = FrameLayout(this)
        root.addView(tools, FrameLayout.LayoutParams(MATCH_PARENT, MATCH_PARENT))
        placeTools()
        shown = null
    }

    /** The tools that this window has. */
    private fun placeTools() {
        tools.removeAllViews(); chosen.clear(); goButton = null; undoButton = null; hintButton = null
        val run = view.run ?: return; val size = if (roomy) 70 else 50
        val first = ArrayList<View>(); val second = ArrayList<View>()
        first += button("", ButtonStyle.SECONDARY, Icon.PAUSE, says = "Pause") { hold() }
        if (!run.endless) { undoButton = button("", ButtonStyle.SECONDARY, Icon.UNDO, says = "Undo") { view.undo() }.also(first::add) }
        if (run.free) { first += pick(Tool.TEASEL, "Move Teasel", small(art.teasel(Pose.SIT))); first += pick(Tool.MALLOW, "Marshmallow", small(art.thing("mallow"))); first += pick(Tool.CUP, "Suction cup", small(art.thing("cup"))); first += pick(Tool.MUG, "Cocoa", small(art.thing("mug"))) }
        else if (!run.endless) { first += button("", ButtonStyle.SECONDARY, Icon.WIPE, says = "Clean the glass") { view.wipe() }; hintButton = button("", ButtonStyle.SECONDARY, Icon.HINT, says = "Show me") { view.showWay(); view.halt(); view.say("Draw along the dots!") }.also(first::add) }
        for (k in run.level.inks) second += pick(Tool.entries.first { it.ink == k }, "${k.title} line", InkDrawable(k, dp(if (roomy) 44 else 32)))
        if (!run.endless) { second += pick(Tool.RUB, "Eraser", Icon.RUB.drawable(Palette.INK, dp(if (roomy) 34 else 26))); goButton = button("", ButtonStyle.PRIMARY, Icon.PLAY, says = "Go") { if (view.run?.riding == true) view.halt() else view.go() }.also(second::add) }
        dock(first, size, atStart = true); dock(second, size, atStart = false)
        refresh()
    }

    private fun small(b: android.graphics.Bitmap): Drawable { val most = dp(if (roomy) 44 else 32); val k = most / maxOf(b.width, b.height).toFloat(); return object : BitmapDrawable(resources, b) { override fun getIntrinsicWidth() = (b.width * k).toInt(); override fun getIntrinsicHeight() = (b.height * k).toInt() } }

    private fun pick(t: Tool, says: String, face: Drawable): Button = button("", ButtonStyle.SECONDARY, says = says) { view.tool = t; refresh() }.also { b -> b.setTag(face); chosen += t to b }

    /** A row or column of tools on one side of the frame. The button to ride with is at the far end, and bigger. */
    private fun dock(all: List<View>, size: Int, atStart: Boolean) {
        val wide = if (roomy) 92 else 64; val room = (if (upright) resources.configuration.screenWidthDp else resources.configuration.screenHeightDp) - 16; val gap = ((room - all.size * size - 14) / all.size / 2).coerceIn(1, 6)
        val line = LinearLayout(this).apply { orientation = if (upright) LinearLayout.HORIZONTAL else LinearLayout.VERTICAL; gravity = Gravity.CENTER; clipChildren = false; clipToPadding = false }
        for (v in all) {
            val go = v === goButton; val s = if (go) (if (roomy) 82 else 58) else size
            if (go) line.addView(View(this), LinearLayout.LayoutParams(0, 0, 1f))
            line.addView(v, LinearLayout.LayoutParams(dp(s), dp(s)).apply { if (upright) setMargins(dp(gap), 0, dp(gap), 0) else setMargins(0, dp(gap), 0, dp(gap)) })
        }
        val pad = dp(8)
        if (upright) { line.setPadding(pad, 0, pad, 0); if (atStart || goButton == null) line.gravity = Gravity.START or Gravity.CENTER_VERTICAL } else { line.setPadding(0, pad, 0, pad); if (atStart || goButton == null) line.gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL }
        tools.addView(line, if (upright) FrameLayout.LayoutParams(MATCH_PARENT, dp(wide), if (atStart) Gravity.TOP else Gravity.BOTTOM) else FrameLayout.LayoutParams(dp(wide), MATCH_PARENT, if (atStart) Gravity.START else Gravity.END).apply { if (atStart) leftMargin = safeLeft else rightMargin = safeRight })
    }

    /** Shows on the tools what can be done now. */
    private fun refresh() {
        val run = view.run ?: return
        for ((t, b) in chosen) b.tool(b.tag as Drawable, t == view.tool)
        undoButton?.let { val on = run.pen.canUndo; if (it.isEnabled != on || it.tag == null) { it.tag = true; it.isEnabled = on; it.look(if (on) ButtonStyle.SECONDARY else ButtonStyle.LOCKED, Icon.UNDO) } }
        hintButton?.showIf(progress.misses(run.level) >= HINT_AFTER || progress.stars(run.level) != 0)
        goButton?.let { it.look(if (run.riding) ButtonStyle.SECONDARY else ButtonStyle.PRIMARY, if (run.riding) Icon.STOP else Icon.PLAY, if (roomy) 36 else 27); it.contentDescription = if (run.riding) "Stop" else "Go" }
        if (run.level.index == 0 && run.used > 12f && !run.riding && progress.stars(run.level) == 0) view.say("Now press the red button!")
    }

    override fun onConfigurationChanged(c: Configuration) {
        super.onConfigurationChanged(c)
        view.letGo(); layOut(); view.fit(frame()); show(card)
    }

    // ---- Cards, made when they're shown

    private fun show(what: Card?) {
        card = what
        shown?.let(root::removeView)
        shown = when (what) { Card.TITLE -> title(); Card.WINDOWS -> windowList(); Card.OWN -> ownWindows(); Card.CLOSET -> closet(); Card.PAUSE -> paused(); Card.END -> end(); null -> null }
        shown?.let { root.addView(it, FrameLayout.LayoutParams(MATCH_PARENT, MATCH_PARENT)); if (what != Card.PAUSE && what != Card.END) { val s = maxOf(safeLeft, safeRight); it.setPadding(s, 0, s, 0) } }
        val playing = what == null
        tools.showIf(playing)
        backListener.listen(what != Card.TITLE)
        if (what == Card.WINDOWS || what == Card.OWN || what == Card.CLOSET) view.sleep() else view.wake() // those cover it
        if (playing) view.requestFocus()
    }

    private fun button(label: String, style: ButtonStyle, icon: Icon? = null, says: String = label, size: Float = sp, onClick: () -> Unit) =
        plateButton(this, label, style, icon, says, size) { sounds.tap(); onClick() }.apply { isSoundEffectsEnabled = false }

    private fun title(): View {
        val w = resources.configuration.screenWidthDp; val h = resources.configuration.screenHeightDp; val l = progress.furthest
        val play = button("Play", ButtonStyle.PRIMARY, Icon.PLAY, says = "Play window ${l.index + 1}", size = if (roomy) 42f else 31f) { start(l) }
        play.setPadding(dp(if (roomy) 46 else 32), 0, dp(if (roomy) 56 else 40), dp(6)); play.look(ButtonStyle.PRIMARY, Icon.PLAY, if (roomy) 44 else 32)
        val small = if (roomy) 88 else 62; val open = progress.endlessOpen
        val more = listOf(
            button("", ButtonStyle.SECONDARY, Icon.WINDOWS, says = "All windows") { show(Card.WINDOWS) },
            button("", ButtonStyle.SECONDARY, Icon.PENCIL, says = "My own windows") { show(Card.OWN) },
            button("", ButtonStyle.SECONDARY, Icon.DASH, says = if (open) "The big thaw, best ${progress.best}" else "The big thaw, opens after window 4") { start(Level.ENDLESS) }.apply { if (!open) { isEnabled = false; look(ButtonStyle.LOCKED, Icon.LOCK) } },
            button("", ButtonStyle.SECONDARY, Icon.HAT, says = "Hats and sleds") { show(Card.CLOSET) },
        )
        if (roomy) for (b in more) b.look(if (b.isEnabled) ButtonStyle.SECONDARY else ButtonStyle.LOCKED, when (b) { more[0] -> Icon.WINDOWS; more[1] -> Icon.PENCIL; more[2] -> if (open) Icon.DASH else Icon.LOCK; else -> Icon.HAT }, 38)
        val logo = ImageView(this).apply { setImageBitmap(assets.picture("logo")); adjustViewBounds = true; contentDescription = "Skiddlefrost" }
        val row = LinearLayout(this).apply { for (x in more) addView(x, LinearLayout.LayoutParams(dp(small), dp(small)).apply { setMargins(dp(7), 0, dp(7), 0) }) }
        val logoWide = dp((w * if (upright) 0.9f else 0.46f).toInt().coerceAtMost(if (roomy) 660 else 420)); val playTall = dp(if (roomy) 108 else 78)
        return FrameLayout(this).apply {
            val under = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER_HORIZONTAL; clipChildren = false }
            if (upright) addView(logo, FrameLayout.LayoutParams(logoWide, WRAP_CONTENT, Gravity.TOP or Gravity.CENTER_HORIZONTAL).apply { topMargin = dp(buttonDp + 26) }) else under.addView(logo, LinearLayout.LayoutParams(logoWide, WRAP_CONTENT))
            under.addView(play, LinearLayout.LayoutParams(WRAP_CONTENT, playTall).apply { topMargin = dp(if (roomy) 24 else 8) })
            under.addView(row, LinearLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT).apply { topMargin = dp(if (roomy) 24 else 12) })
            addView(under, FrameLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT, if (upright) Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL else Gravity.CENTER_VERTICAL or Gravity.START).apply { if (upright) bottomMargin = dp(h / 13) else { marginStart = dp((w * 0.04f).toInt()); topMargin = dp(20) } })
            addView(button("Exit", ButtonStyle.SECONDARY, Icon.EXIT, says = "Exit to Toybox") { exitToToybox() }, FrameLayout.LayoutParams(WRAP_CONTENT, dp(buttonDp), Gravity.TOP or Gravity.START).apply { setMargins(dp(18), dp(16), 0, 0) })
            sound = button("", ButtonStyle.SECONDARY, Icon.SOUND) { nextSound() }
            addView(sound, FrameLayout.LayoutParams(dp(buttonDp), dp(buttonDp), Gravity.TOP or Gravity.END).apply { setMargins(0, dp(16), dp(18), 0) })
            showSound()
        }
    }

    private var sound: Button? = null

    /** A full screen of its own, with a way back and something at the other end of the top. */
    private fun page(heading: String, end: View?, body: View): View = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setBackgroundColor(0xFFCFE0F7.toInt())
        isClickable = true // nothing behind it can be touched
        addView(LinearLayout(context).apply {
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(12), dp(10), dp(12), dp(6))
            addView(button("", ButtonStyle.SECONDARY, Icon.BACK, says = "Back") { home() }, LinearLayout.LayoutParams(dp(buttonDp), dp(buttonDp)))
            addView(label(heading, sp * 1.3f).apply { gravity = Gravity.START }, LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f).apply { marginStart = dp(16) })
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
        setCompoundDrawablesRelativeWithIntrinsicBounds(OneStar(dp(if (roomy) 32 else 24)), null, null, null); compoundDrawablePadding = dp(6); contentDescription = "${progress.allStars} stars"
        setPadding(dp(6), 0, dp(8), 0); gravity = Gravity.CENTER_VERTICAL
    }
    private fun heading(s: String) = label(s, sp).apply { gravity = Gravity.START; setPadding(dp(8), dp(14), 0, dp(4)) }

    private fun windowList(): View {
        val tall = if (roomy) (if (upright) 150 else 128) else 92; val furthest = progress.furthest; var next: View? = null
        val body = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            for (p in Place.entries) {
                addView(heading(p.title))
                val cards = Level.ALL.filter { it.place == p }.map { l -> WindowCard(context, l, art, progress.stars(l), progress.open(l), l === furthest) { sounds.tap(); start(l) }.apply { isSoundEffectsEnabled = false } }
                addView(rows(cards, if (roomy && !upright) 8 else 4, tall)); cards.find { it.level === furthest }?.let { next = it }
            }
        }
        return page(if (upright && !roomy) "Windows" else "All windows", starTally(), body).also { v ->
            v.post { next?.let { n -> var y = 0; var q: View = n; while (q !== body) { y += q.top; q = q.parent as View }; (body.parent as ScrollView).scrollTo(0, (y - dp(tall)).coerceAtLeast(0)) } }
        }
    }

    private fun ownWindows(): View = page("My windows", null, rows(List(OWN_WINDOWS) { i -> OwnCard(this, i, progress.ownPlace(i), art, progress.own(i)) { sounds.tap(); startOwn(i) }.apply { isSoundEffectsEnabled = false } }, if (upright) (if (roomy) 3 else 2) else 4, if (roomy) 200 else 122))

    private fun closet(): View {
        fun wear(v: WearCard, owned: Boolean, put: () -> Unit) = v.apply { isEnabled = owned; isSoundEffectsEnabled = false; setOnClickListener { sounds.tap(); put(); val y = (shown as? ViewGroup)?.let { (it.getChildAt(1) as ScrollView).scrollY } ?: 0; show(Card.CLOSET); ((shown as ViewGroup).getChildAt(1) as ScrollView).let { s -> s.post { s.scrollTo(0, y) } } } }
        val across = if (upright) (if (roomy) 4 else 3) else 6; val tall = if (roomy) 176 else 122
        return page(if (upright && !roomy) "Closet" else "Hats and sleds", starTally(), LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            addView(rows(Hat.entries.map { h -> wear(WearCard(context, h.title, h.stars, progress.owns(h), h == progress.hat, h, null, art), progress.owns(h)) { progress.hat = h } }, across, tall))
            addView(View(context), LinearLayout.LayoutParams(1, dp(18)))
            addView(rows(Ride.entries.map { r -> wear(WearCard(context, r.title, r.stars, progress.owns(r), r == progress.ride, null, r, art), progress.owns(r)) { progress.ride = r } }, across, tall))
        })
    }

    private fun paused(): View {
        val run = view.run!!; val on = buttons(button("Carry on", ButtonStyle.PRIMARY, Icon.PLAY) { carryOn() }); val home = button("Home", ButtonStyle.SECONDARY, Icon.HOME) { home() }
        val name = label(if (run.free) "My window ${slot + 1}" else if (run.endless) "Paused" else "Window ${run.level.index + 1}", sp * 1.7f)
        return when {
            run.free -> over(name, on, buttons(button("New view", ButtonStyle.SECONDARY, Icon.WINDOWS, says = "Look out of another house") { nextView() }, button("Clean", ButtonStyle.SECONDARY, Icon.WIPE, says = "Clean the glass") { view.wipe(); carryOn() }), buttons(home))
            run.endless -> over(name, on, buttons(button("Again", ButtonStyle.SECONDARY, Icon.AGAIN) { again() }, home))
            else -> over(name, on, buttons(button("Windows", ButtonStyle.SECONDARY, Icon.WINDOWS) { keep(); home(); show(Card.WINDOWS) }, home))
        }
    }

    private fun end(): View {
        val e = ended!!; val p = e.run.level; val endless = e.run.endless
        val parts = ArrayList<View>()
        parts += label(e.title, sp * 1.6f)
        if (!endless) {
            val size = dp(if (roomy) 150 else if (upright) 110 else 76)
            val teasel = ImageView(this).apply { setImageBitmap(art.teasel(Pose.CHEER)) }
            val stars = StarsDrawable(dp(if (roomy) 62 else 42), dp(8)).apply { bits = progress.stars(p) }
            if (!e.seen) { // this ride's stars come one by one
                stars.bits = progress.stars(p) and e.run.stars.inv()
                var k = 0
                for (i in 0..2) if (e.run.stars shr i and 1 == 1) { val at = k++; teasel.postDelayed({ stars.bits = stars.bits or (1 shl i); sounds.star(at) }, 300L + at * 320) }
                if (e.prize) teasel.postDelayed({ sounds.prize() }, 500L + k * 320)
                e.seen = true
            }
            parts += LinearLayout(this).apply {
                gravity = Gravity.CENTER
                addView(teasel, LinearLayout.LayoutParams(size, size).apply { marginEnd = dp(18) })
                addView(ImageView(context).apply { setImageDrawable(stars); contentDescription = "${progress.starCount(p)} of 3 stars" })
            }
        }
        if (e.text.isNotEmpty()) parts += label(e.text, sp * 0.85f).apply { setTextColor(Palette.SOFT); setLineSpacing(dp(3).toFloat(), 1f) }
        val next = Level.ALL.getOrNull(p.index + 1)?.takeIf { !endless }; val then = ArrayList<View>()
        if (next != null) then += button("Next", ButtonStyle.PRIMARY, Icon.NEXT) { start(next) }
        then += button("Again", if (next == null) ButtonStyle.PRIMARY else ButtonStyle.SECONDARY, Icon.AGAIN) { start(p) }
        then += button("Home", ButtonStyle.SECONDARY, Icon.HOME) { home() }
        if (upright && !roomy && then.size > 2) { parts += buttons(then[0]); parts += buttons(then[1], then[2]) } else parts += buttons(*then.toTypedArray())
        return over(*parts.toTypedArray())
    }

    /** A big card in the middle, over the dimmed window. Scrolls if a small screen can't fit it. */
    private fun over(vararg parts: View): View = FrameLayout(this).apply {
        setBackgroundColor(0x73101C44); isClickable = true
        addView(ScrollView(context).apply {
            background = PlateDrawable(Palette.WHITE, dp(9).toFloat(), round = 0.1f, ring = lift(Palette.frame(view.place), 0.1f))
            isVerticalScrollBarEnabled = false
            addView(LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER_HORIZONTAL
                setPadding(dp(if (upright) 16 else 32), dp(if (roomy) 28 else 16), dp(if (upright) 16 else 32), dp(if (roomy) 26 else 14))
                for (p in parts) addView(p, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT))
            }, ViewGroup.LayoutParams(WRAP_CONTENT, WRAP_CONTENT))
        }, FrameLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT, Gravity.CENTER).apply { setMargins(dp(10), dp(8), dp(10), dp(8)) })
    }

    private fun buttons(vararg b: View) = LinearLayout(this).apply {
        gravity = Gravity.CENTER
        for (x in b) addView(x, LinearLayout.LayoutParams(WRAP_CONTENT, dp(buttonDp)).apply { setMargins(dp(5), dp(7), dp(5), dp(6)) })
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

    /** What is drawn is kept, and so is how far an endless run got. */
    private fun keep() {
        val run = view.run ?: return
        when {
            run.endless -> progress.far(run.far.toInt())
            run.free -> { progress.own(slot, if (run.pane.drawn() == 0f && run.things.isEmpty()) "" else Sketch.write(run)); progress.ownPlace(slot, view.place) }
            else -> progress.lines(run.level, Sketch.write(run))
        }
    }

    private fun home() {
        keep(); awake(false); sounds.quiet()
        view.rest(progress.furthest.place, progress.hat, progress.ride, restFrame())
        music.play("home")
        show(Card.TITLE)
    }
    private fun restFrame(): Frame { val thin = dp(if (roomy) 14 else 9); return Frame(thin + safeLeft, thin, thin + safeRight, thin) }

    private fun start(p: Level) {
        keep(); val run = Run(p, Random.nextInt()); if (!run.endless) Sketch.read(progress.lines(p), run)
        begin(run, if (run.endless) Place.entries.random() else p.place, if (run.endless) "dash" else p.place.file)
        if (run.endless) view.say("Draw a line, and keep drawing!") else { Level.tip(p)?.let(view::say); if (p.index == 0 && progress.stars(p) == 0) view.showWay() }
    }

    private fun startOwn(i: Int) {
        keep(); slot = i; val run = Run(Level.FREE); Sketch.read(progress.own(i), run); val place = progress.ownPlace(i)
        begin(run, place, place.file); if (progress.own(i).isEmpty()) view.say("Draw anything you like! Two fingers move the window.")
    }

    private fun begin(run: Run, place: Place, tune: String) {
        awake(true); view.start(run, place, progress.hat, progress.ride, progress.best, Frame(0, 0, 0, 0)); view.fit(frame())
        placeTools(); music.play(tune); show(null)
    }

    private fun awake(on: Boolean) = if (on) window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) else window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

    private fun again() { view.run?.let { start(it.level) } }

    /** The player's own window looks out of the next house. */
    private fun nextView() { val p = Place.entries[(view.place.ordinal + 1) % Place.entries.size]; progress.ownPlace(slot, p); view.fit(frame(), p); music.play(p.file); carryOn() }

    /** Stops a live run and shows how to carry on. Does nothing on the other screens. */
    private fun hold() {
        val run = view.run ?: return
        if (card != null || run.over && (run.endless || run.won && !run.free)) return
        view.letGo(); keep(); view.held = true; sounds.quiet(); awake(false)
        show(Card.PAUSE)
    }

    private fun carryOn() { awake(true); show(null); view.carryOn() }

    private fun onMissed(run: Run) {
        progress.missed(run.level); val n = progress.misses(run.level)
        if (n == HINT_AFTER) view.say("Need help? Press the light bulb!") else if (n % 3 == 1) view.say(MISSED[n / 3 % MISSED.size])
        refresh()
    }

    private fun onOver(run: Run) {
        val p = run.level; val best = progress.best; val hadEndless = progress.endlessOpen; val won = progress.keep(run); keep(); val now = progress.stars(p)
        val title = when { run.endless -> if (run.far.toInt() > best) "New best!" else "What a ride!"; p.index == Level.ALL.lastIndex -> "The last window is clear!"; now == 7 -> "Perfect!"; else -> "Cocoa time!" }
        val text = buildList {
            if (run.endless) add("You got to ${run.far.toInt()}. Your best is ${progress.best}.")
            else {
                if (now and 2 == 0) add("Marshmallows: ${run.mallows} of 3. Pick up all three for a star.")
                if (now and 4 == 0) add("Use less warmth for a star: stop before the star on the bar.")
            }
            for (h in won.hats) add("New hat: ${h.title}!"); for (r in won.rides) add("New sled: ${r.title}!")
            if (!hadEndless && progress.endlessOpen) add("The big thaw is open!")
        }.joinToString("\n")
        ended = Ended(run, title, text, won.hats.isNotEmpty() || won.rides.isNotEmpty())
        awake(false); sounds.quiet()
        show(Card.END)
    }

    // ---- Android

    override fun onResume() { super.onResume(); if (card == null || card == Card.TITLE || card == Card.PAUSE || card == Card.END) view.wake(); sounds.resume(); music.resume() }

    override fun onPause() { hold(); keep(); view.sleep(); sounds.pause(); music.pause(); super.onPause() }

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

    private companion object { val MISSED = listOf("Oops! Change your lines and try again.", "Try a gentler slope.", "Smooth curves are the fastest.") }
}
