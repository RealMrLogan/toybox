package io.github.realmrlogan.fizzwhisker.screens

import android.annotation.SuppressLint
import android.app.Activity
import android.content.res.Configuration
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
import io.github.realmrlogan.fizzwhisker.ButtonStyle
import io.github.realmrlogan.fizzwhisker.Fonts
import io.github.realmrlogan.fizzwhisker.Icon
import io.github.realmrlogan.fizzwhisker.Palette
import io.github.realmrlogan.fizzwhisker.PanelDrawable
import io.github.realmrlogan.fizzwhisker.comicButton
import io.github.realmrlogan.fizzwhisker.look
import io.github.realmrlogan.fizzwhisker.roomForSlant
import io.github.realmrlogan.fizzwhisker.play.Daily
import io.github.realmrlogan.fizzwhisker.play.Gadget
import io.github.realmrlogan.fizzwhisker.play.Jet
import io.github.realmrlogan.fizzwhisker.play.Mission
import io.github.realmrlogan.fizzwhisker.play.Payout
import io.github.realmrlogan.fizzwhisker.play.Place
import io.github.realmrlogan.fizzwhisker.play.Progress
import io.github.realmrlogan.fizzwhisker.play.Ride
import io.github.realmrlogan.fizzwhisker.play.Run
import io.github.realmrlogan.fizzwhisker.play.Suit
import io.github.realmrlogan.fizzwhisker.play.TUNE_PRICE
import io.github.realmrlogan.fizzwhisker.play.TUNING
import io.github.realmrlogan.fizzwhisker.play.WORN_AT_ONCE
import io.github.realmrlogan.fizzwhisker.play.Wear
import io.github.realmrlogan.fizzwhisker.scene.Pose
import io.github.realmrlogan.fizzwhisker.scene.file
import io.github.realmrlogan.fizzwhisker.scene.picture
import io.github.realmrlogan.gamekit.BackListener
import io.github.realmrlogan.gamekit.Music
import io.github.realmrlogan.gamekit.dp
import io.github.realmrlogan.gamekit.exitToToybox
import io.github.realmrlogan.gamekit.goFullscreen
import io.github.realmrlogan.gamekit.paintsEverything
import io.github.realmrlogan.gamekit.showIf
import java.time.LocalDate
import kotlin.random.Random

/** The whole game on one screen: the flight, with the first screen or another card over it. */
class PlayActivity : Activity() {
    /** What is over the flight. */
    private enum class Card { TITLE, STRIP, PLACES, SUITS, JETS, RIDES, GADGETS, MISSIONS, DAY, PAUSE, END; val covers get() = this != TITLE && this != PAUSE && this != END }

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
    private var ended: Ended? = null
    /** The day whose run this is, or null for any other run. */
    private var day: Int? = null
    private val today get() = LocalDate.now().toEpochDay().toInt()

    /** What the card after a run says. Kept, so that turning the screen doesn't change it. */
    private class Ended(val title: String, val metres: Int, val payout: Payout, val missions: List<Triple<Mission, Boolean, Int>>, val news: List<String>)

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
        view = PlayView(this, sounds, onPlace = { p, boss -> music.play(if (boss) "boss" else p.file) }, onOver = ::onOver)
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

    /** Builds what's over the flight for the screen as it is now. The flight itself is the same view throughout. */
    private fun layOut() {
        root.removeAllViews()
        root.addView(view)
        pause = button("", ButtonStyle.SECONDARY, Icon.PAUSE, says = "Pause") { hold() }
        root.addView(pause)
        placeButtons()
        shown = null
    }

    private fun placeButtons() { pause.layoutParams = FrameLayout.LayoutParams(dp(buttonDp), dp(buttonDp), Gravity.TOP or Gravity.END).apply { setMargins(0, dp(10), dp(12) + view.safeRight.toInt(), 0) } }
    private fun clearOfCamera(v: View) { val s = maxOf(view.safeLeft, view.safeRight).toInt(); v.setPadding(s, 0, s, 0) }

    override fun onConfigurationChanged(c: Configuration) { super.onConfigurationChanged(c); layOut(); show(card) }

    // ---- Cards, made when they're shown

    private fun show(what: Card?) {
        val again = what == card; val scrolled = if (again) (shown?.findViewWithTag<View>(SCROLL))?.scrollY ?: 0 else 0
        card = what
        shown?.let(root::removeView)
        shown = when (what) {
            Card.TITLE -> title(); Card.STRIP -> strip(); Card.PLACES -> places(); Card.SUITS, Card.JETS -> wardrobe(what == Card.SUITS); Card.RIDES -> rides(); Card.GADGETS -> gadgets()
            Card.MISSIONS -> missions(); Card.DAY -> daily(); Card.PAUSE -> paused(); Card.END -> end(); null -> null
        }
        shown?.let { v -> root.addView(v, FrameLayout.LayoutParams(MATCH_PARENT, MATCH_PARENT)); if (what != Card.PAUSE && what != Card.END) clearOfCamera(v); if (scrolled > 0) v.findViewWithTag<View>(SCROLL)?.let { it.post { it.scrollTo(0, scrolled) } } }
        val playing = what == null
        pause.showIf(playing)
        backListener.listen(what != Card.TITLE)
        if (what?.covers == true) view.sleep() else view.wake()
        if (playing) view.requestFocus()
    }

    private fun button(label: String, style: ButtonStyle, icon: Icon? = null, says: String = label, size: Float = sp, onClick: () -> Unit) =
        comicButton(this, label, style, icon, says, size) { sounds.tap(); onClick() }.apply { isSoundEffectsEnabled = false }

    private fun label(s: String, size: Float, colour: Int = Palette.INK) = TextView(this).apply {
        text = s; textSize = size; typeface = Fonts.display; setTextColor(colour); gravity = Gravity.CENTER; includeFontPadding = false; letterSpacing = 0.03f; roomForSlant()
        setPadding(dp(4), dp(5), dp(4), dp(5))
    }
    private fun words(s: String, size: Float) = label(s, size).apply { typeface = Fonts.text; letterSpacing = 0f }

    /** How many caps there are to spend. */
    private fun purse() = label("${progress.caps}", sp).apply {
        val s = dp(if (roomy) 38 else 28); setCompoundDrawablesRelative(BitmapDrawable(resources, art.cap).apply { setBounds(0, 0, s, s) }, null, null, null); compoundDrawablePadding = dp(8)
        background = PanelDrawable(Palette.YELLOW, dp(4).toFloat()); setPadding(dp(14), 0, dp(20), dp(3)); gravity = Gravity.CENTER; contentDescription = "${progress.caps} caps"
    }

    private var sound: Button? = null

    private fun title(): View {
        val w = resources.configuration.screenWidthDp; val tall = resources.configuration.screenHeightDp
        val play = button("Fly!", ButtonStyle.PRIMARY, Icon.PLAY, says = "Fly from ${progress.start.title}", size = if (roomy) 48f else 33f) { start() }
        play.setPadding(dp(if (roomy) 44 else 30), 0, dp(if (roomy) 58 else 42), dp(4)); play.look(ButtonStyle.PRIMARY, Icon.PLAY, if (roomy) 46 else 32)
        val from = button("From: ${progress.start.title}", ButtonStyle.SECONDARY, says = "Choose where to start. Now ${progress.start.title}", size = sp * 0.85f) { show(Card.PLACES) }
        val news = progress.dayStars(today) < 3
        val more = listOf(
            button("Suits", ButtonStyle.SECONDARY, Icon.MASK, says = "Suits and drinks", size = sp * 0.85f) { show(Card.SUITS) },
            button("Rides", ButtonStyle.SECONDARY, Icon.WHEEL, size = sp * 0.85f) { show(Card.RIDES) },
            button("Gadgets", ButtonStyle.SECONDARY, Icon.GADGET, size = sp * 0.85f) { show(Card.GADGETS) },
            button("Missions", ButtonStyle.SECONDARY, Icon.LIST, size = sp * 0.85f) { show(Card.MISSIONS) },
            button("Today", if (news) ButtonStyle.BUY else ButtonStyle.SECONDARY, Icon.DAY, says = "The run of the day", size = sp * 0.85f) { show(Card.DAY) },
        ).onEach { it.setPadding(dp(if (roomy) 16 else 11), 0, dp(if (roomy) 22 else 16), dp(5)); it.compoundDrawablePadding = dp(if (roomy) 9 else 6) }
        val logo = ImageView(this).apply { setImageBitmap(art.of("title/logo")); adjustViewBounds = true; contentDescription = "Fizzwhisker" }
        val wide = minOf((w * if (upright) 0.92f else 0.54f).toInt(), (tall * if (upright) 0.8f else 0.98f).toInt(), 760)
        val column = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER_HORIZONTAL; clipChildren = false
            addView(logo, LinearLayout.LayoutParams(dp(wide), dp(wide * 516 / 1152)))
            addView(LinearLayout(context).apply { gravity = Gravity.CENTER_VERTICAL; addView(play, LinearLayout.LayoutParams(WRAP_CONTENT, dp(if (roomy) 112 else 78))); if (progress.open(Place.KITCHEN)) addView(from, LinearLayout.LayoutParams(WRAP_CONTENT, dp(buttonDp)).apply { marginStart = dp(12) }) }, LinearLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT).apply { topMargin = dp(if (roomy) 22 else 6) })
        }
        val bar = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER
            for (line in if (upright) listOf(more.take(3), more.drop(3)) else listOf(more)) addView(LinearLayout(context).apply { gravity = Gravity.CENTER; for (x in line) addView(x, LinearLayout.LayoutParams(WRAP_CONTENT, dp(buttonDp)).apply { setMargins(dp(4), dp(4), dp(4), dp(4)) }) })
        }
        return FrameLayout(this).apply {
            addView(column, FrameLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT, if (upright) Gravity.CENTER else Gravity.CENTER_HORIZONTAL or Gravity.TOP).apply { topMargin = if (upright) 0 else dp((tall * if (roomy) 0.13f else 0.07f).toInt()); if (!upright) marginStart = dp(w / 7) })
            addView(bar, FrameLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT, Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL).apply { bottomMargin = dp(if (roomy) 18 else 6) })
            addView(button("Exit", ButtonStyle.SECONDARY, Icon.EXIT, says = "Exit to Toybox") { exitToToybox() }, FrameLayout.LayoutParams(WRAP_CONTENT, dp(buttonDp), Gravity.TOP or Gravity.START).apply { setMargins(dp(12), dp(10), 0, 0) })
            sound = button("", ButtonStyle.SECONDARY, Icon.SOUND) { nextSound() }
            addView(LinearLayout(context).apply { gravity = Gravity.CENTER_VERTICAL; addView(purse(), LinearLayout.LayoutParams(WRAP_CONTENT, dp(buttonDp - 8)).apply { marginEnd = dp(8) }); addView(sound, LinearLayout.LayoutParams(dp(buttonDp), dp(buttonDp))) }, FrameLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT, Gravity.TOP or Gravity.END).apply { setMargins(0, dp(10), dp(12), 0) })
            showSound()
        }
    }

    /** How it all began. Seen once, before the first run. */
    private fun strip(): View = FrameLayout(this).apply {
        setBackgroundColor(Palette.PAPER); isClickable = true; contentDescription = "Doctor Flatt took the fizz out of every drink. Hold to fly, let go to fall. Tap to go on."
        setOnClickListener { sounds.tap(); fly() }
        addView(ImageView(context).apply { setImageBitmap(assets.picture("title/strip")); scaleType = ImageView.ScaleType.FIT_CENTER; importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO }, FrameLayout.LayoutParams(MATCH_PARENT, MATCH_PARENT))
        addView(button("Go!", ButtonStyle.PRIMARY, Icon.PLAY) { fly() }, FrameLayout.LayoutParams(WRAP_CONTENT, dp(buttonDp), Gravity.BOTTOM or Gravity.END).apply { setMargins(0, 0, dp(16), dp(12)) })
    }

    /** A full screen of its own, with a way back and the caps at the other end of the top. */
    private fun page(heading: View, body: View): View = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        background = BitmapDrawable(resources, art.of("title/menu")).apply { gravity = Gravity.FILL }
        isClickable = true // nothing behind it can be touched
        addView(LinearLayout(context).apply {
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(12), dp(10), dp(12), dp(6))
            addView(button("", ButtonStyle.SECONDARY, Icon.BACK, says = "Back") { show(Card.TITLE) }, LinearLayout.LayoutParams(dp(buttonDp), dp(buttonDp)))
            addView(heading, LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f).apply { marginStart = dp(12); marginEnd = dp(8) })
            addView(purse(), LinearLayout.LayoutParams(WRAP_CONTENT, dp(buttonDp - 8)))
        })
        addView(ScrollView(context).apply { tag = SCROLL; isVerticalScrollBarEnabled = false; clipToPadding = false; setPadding(dp(10), 0, dp(10), dp(16)); addView(body) }, LinearLayout.LayoutParams(MATCH_PARENT, 0, 1f))
    }
    private fun page(heading: String, body: View) = page(label(heading, sp * if (upright && !roomy) 1.15f else 1.5f).apply { gravity = Gravity.START }, body)

    /** Rows of things that all have one size and fill the width. */
    private fun rows(things: List<View>, across: Int, tall: Int) = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        for (line in things.chunked(across)) addView(LinearLayout(context).apply {
            for (t in line) addView(t, LinearLayout.LayoutParams(0, dp(tall), 1f).apply { setMargins(dp(4), dp(4), dp(4), dp(4)) })
            repeat(across - line.size) { addView(View(context), LinearLayout.LayoutParams(0, 1, 1f).apply { setMargins(dp(4), 0, dp(4), 0) }) }
        })
    }
    private fun column(vararg v: View) = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; for (x in v) addView(x, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT)) }

    /** Shakes its head at a tap that can't be. */
    private fun no(v: View) { sounds.tap(); v.animate().cancel(); v.translationX = dp(8).toFloat(); v.animate().translationX(0f).setInterpolator(android.view.animation.BounceInterpolator()).setDuration(300).start() }

    private fun places(): View = page("Start from", rows(Place.entries.map { p ->
        PlaceCard(this, p, progress.open(p), p == progress.start, progress.beaten(p), art).apply { isSoundEffectsEnabled = false; setOnClickListener { if (progress.open(p)) { sounds.tap(); progress.start = p; home() } else no(this) } }
    }, if (upright) 2 else 3, if (roomy) (if (upright) 300 else 318) else if (upright) 170 else 136))

    private fun wardrobe(suits: Boolean): View {
        val tabs = LinearLayout(this).apply {
            for ((name, on) in listOf("Suits" to suits, "Drinks" to !suits)) addView(button(name, if (on) ButtonStyle.PRIMARY else ButtonStyle.SECONDARY, size = if (upright && !roomy) sp * 0.85f else sp) { show(if (name == "Suits") Card.SUITS else Card.JETS) }.apply { if (upright && !roomy) setPadding(dp(10), 0, dp(15), dp(5)) }, LinearLayout.LayoutParams(WRAP_CONTENT, dp(buttonDp)).apply { marginEnd = dp(6) })
        }
        val all: List<Wear> = if (suits) Suit.entries else Jet.entries
        return page(tabs, rows(all.map { x ->
            val on = x == progress.suit || x == progress.jet
            WearCard(this, x, progress.owns(x), on, art, if (x is Suit) art.captain(x, progress.jet, Pose.FLY0) else art.jet(x as Jet)).apply { isSoundEffectsEnabled = false; setOnClickListener { wear(this) } }
        }, if (upright) (if (roomy) 4 else 2) else if (roomy) 6 else 5, if (roomy) 224 else 152))
    }
    private fun wear(v: WearCard) {
        val x = v.wear
        if (!progress.owns(x)) { if (!progress.buy(x)) { no(v); return }; sounds.buy() } else sounds.tap()
        if (x is Suit) progress.suit = x else progress.jet = x as Jet
        show(card)
    }

    private fun rides(): View = page("Rides", column(caption("Find crates on the way to go for a ride. Tune a ride up fully to win a suit that goes with it."), rows(Ride.entries.map { r ->
        val l = progress.level(r)
        RideCard(this, r, l, TUNE_PRICE.getOrNull(l), art).apply { isSoundEffectsEnabled = false; setOnClickListener { if (progress.tune(r)) { sounds.buy(); val won = progress.settle(); show(Card.RIDES); if (won.isNotEmpty()) present(won) } else no(this) } }
    }, if (upright) 1 else 2, if (roomy) 206 else 150)))

    /** Shows something that was won, which can be put on at once. */
    private fun present(won: List<Wear>) {
        val x = won.first(); val s = dp(if (roomy) 260 else 150); lateinit var v: View
        fun close() { root.removeView(v); show(card) }
        v = over(label("${x.title} is yours!", sp * 1.5f), LinearLayout(this).apply { gravity = Gravity.CENTER; addView(ImageView(context).apply { setImageBitmap(if (x is Suit) art.captain(x, progress.jet, Pose.CHEER) else art.jet(x as Jet)) }, LinearLayout.LayoutParams(s, s)) },
            buttons(button("Wear it", ButtonStyle.PRIMARY, Icon.TICK) { if (x is Suit) progress.suit = x else progress.jet = x as Jet; close() }, button("Later", ButtonStyle.SECONDARY) { close() }))
        root.addView(v, FrameLayout.LayoutParams(MATCH_PARENT, MATCH_PARENT))
    }

    private fun caption(s: String) = words(s, sp * 0.72f).apply { gravity = Gravity.START; setPadding(dp(8), 0, dp(8), dp(4)) }

    private fun gadgets(): View = page("Gadgets", column(caption("Wear up to $WORN_AT_ONCE at a time."), rows(Gadget.entries.map { g ->
        GadgetCard(this, g, progress.owns(g), progress.wears(g), art).apply { isSoundEffectsEnabled = false; setOnClickListener { val had = progress.owns(g); if (if (had) progress.wear(g) else progress.buy(g)) { if (had) sounds.tap() else sounds.buy(); show(Card.GADGETS) } else no(this) } }
    }, if (upright) (if (roomy) 2 else 1) else 2, if (roomy) 150 else 108)))

    private fun rowsOf(m: List<Triple<Mission, Boolean, Int>>) = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; for ((x, done, n) in m) addView(MissionRow(context, x, done, n), LinearLayout.LayoutParams(MATCH_PARENT, dp(if (roomy) 84 else 58)).apply { setMargins(dp(4), dp(3), dp(4), dp(3)) }) }
    private fun missionsNow() = progress.missions().mapIndexed { i, m -> Triple(m, progress.done(i), progress.soFar(i)) }
    private val issueName get() = (if (progress.volume > 1) "Volume ${progress.volume}, issue " else "Issue ") + progress.issue

    private fun missions(): View = page(issueName, column(caption("Do all three to get to the next issue and win ${progress.reward} caps. There are ${Mission.ISSUES} issues in a volume, and each new volume pays more caps for ever."), rowsOf(missionsNow())))

    private fun daily(): View {
        val d = Daily(today); val stars = progress.dayStars(d.day); val best = progress.dayBest(d.day)
        val sheet = column(
            label(d.twist.title, sp * 1.7f, Palette.RED).apply { setPadding(0, dp(if (roomy) 16 else 4), 0, 0) }, words("${d.twist.line}\nIt starts in ${d.place.title}.", sp * 0.9f),
            LinearLayout(this).apply { gravity = Gravity.CENTER; for (i in Daily.GOALS.indices) addView(LinearLayout(context).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER
                addView(ImageView(context).apply { setImageBitmap(art.of("bit/star")); alpha = if (i < stars) 1f else 0.28f }, LinearLayout.LayoutParams(dp(if (roomy) 96 else 56), dp(if (roomy) 96 else 56))); addView(label("${Daily.GOALS[i]} m", sp).apply { maxLines = 1 }) }, LinearLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT).apply { setMargins(dp(if (roomy) 14 else 6), dp(4), dp(if (roomy) 14 else 6), dp(4)) }) },
            words((if (best > 0) "Your best today is $best metres. " else "") + "Each star is worth ${Daily.STAR_PAY} caps.", sp * 0.8f),
            buttons(button("Fly today's run", ButtonStyle.PRIMARY, Icon.PLAY, size = sp * 1.2f) { start(d) }),
        ).apply { background = PanelDrawable(Palette.PAPER, dp(6).toFloat(), round = 0.06f); setPadding(dp(16), dp(if (roomy) 14 else 2), dp(22), dp(if (roomy) 24 else 10)) }
        return page("Run of the day", LinearLayout(this).apply { gravity = Gravity.CENTER; setPadding(0, dp(if (roomy) 24 else 0), 0, 0); addView(sheet, LinearLayout.LayoutParams(dp(if (roomy) 680 else if (upright) 330 else 460).coerceAtMost(resources.displayMetrics.widthPixels - dp(20)), WRAP_CONTENT)) })
    }

    private fun paused(): View {
        val on = button("Carry on", ButtonStyle.PRIMARY, Icon.PLAY) { carryOn() }; val again = button("Again", ButtonStyle.SECONDARY, Icon.AGAIN) { again() }; val home = button("Home", ButtonStyle.SECONDARY, Icon.HOME) { home() }
        val list = LinearLayout(this).apply { gravity = Gravity.CENTER; addView(rowsOf(missionsNow()), LinearLayout.LayoutParams(dp(if (roomy) 640 else if (upright) 310 else 440), WRAP_CONTENT)) }
        return if (upright) over(label("Paused", sp * 1.6f), list, buttons(on), buttons(again, home)) else over(label("Paused", sp * 1.6f), list, buttons(on, again, home))
    }

    private fun end(): View {
        val e = ended!!; val p = e.payout; val big = sp * if (roomy || upright) 2.2f else 1.7f
        val head = listOf(label(e.title, sp * 1.35f, Palette.RED), label("${e.metres} metres", big), LinearLayout(this).apply { gravity = Gravity.CENTER; val s = dp(if (roomy) 40 else 26); addView(ImageView(context).apply { setImageBitmap(art.cap) }, LinearLayout.LayoutParams(s, s).apply { marginEnd = dp(8) }); addView(label("+${p.caps}", sp * 1.1f)) })
        val news = e.news.map { words(it, sp * 0.8f) }
        val then = buttons(button("Again", ButtonStyle.PRIMARY, Icon.AGAIN) { again() }, button("Home", ButtonStyle.SECONDARY, Icon.HOME) { home() })
        if (upright) return over(*(head + rowsOf(e.missions) + news + then).toTypedArray())
        // On its side: how it went at the left, the missions at the right.
        val side = LinearLayout(this).apply {
            gravity = Gravity.CENTER_VERTICAL
            addView(column(*(head + news).toTypedArray()), LinearLayout.LayoutParams(dp(if (roomy) 420 else 250), WRAP_CONTENT).apply { marginEnd = dp(14) })
            addView(rowsOf(e.missions), LinearLayout.LayoutParams(dp(if (roomy) 560 else 310), WRAP_CONTENT))
        }
        return over(side, then)
    }

    /** A big card in the middle, over the dimmed flight. Scrolls if a small screen can't fit it. */
    private fun over(vararg parts: View): View = FrameLayout(this).apply {
        setBackgroundColor(0x901B1430.toInt()); isClickable = true
        addView(ScrollView(context).apply {
            background = PanelDrawable(Palette.PAPER, dp(8).toFloat(), round = 0.05f)
            isVerticalScrollBarEnabled = false
            addView(LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER_HORIZONTAL
                setPadding(dp(if (roomy) 34 else 14), dp(if (roomy) 24 else 10), dp(if (roomy) 42 else 22), dp(if (roomy) 30 else 16)); minimumWidth = dp(if (roomy) 620 else 320)
                for (p in parts) addView(p, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT))
            }, ViewGroup.LayoutParams(WRAP_CONTENT, WRAP_CONTENT))
        }, FrameLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT, Gravity.CENTER).apply { setMargins(dp(8), dp(6), dp(8), dp(6)) })
    }

    private fun buttons(vararg b: View) = LinearLayout(this).apply {
        gravity = Gravity.CENTER
        for (x in b) addView(x, LinearLayout.LayoutParams(WRAP_CONTENT, dp(buttonDp)).apply { setMargins(dp(5), dp(if (roomy) 9 else 4), dp(5), dp(if (roomy) 6 else 3)) })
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
    private fun keep(): Payout? = view.run?.let { progress.keep(it, day) }

    private fun home() {
        keep()
        window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        view.rest(progress.start, progress.suit, progress.jet)
        music.play("home")
        show(Card.TITLE)
    }

    private fun start() { day = null; if (!progress.seenStrip) { show(Card.STRIP); return }; fly() }
    private fun start(d: Daily) { day = d.day; fly() }

    private fun fly() {
        keep()
        progress.seenStrip = true
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        val d = day?.let(::Daily); val run = d?.run(progress.kit()) ?: Run(progress.start, Random.nextInt(), progress.kit())
        view.start(run, progress.suit, progress.jet, progress.best, progress.missions().map { "Done! " + it.text }, if (d != null) d.twist.title + ": " + d.twist.line else if (progress.runs < 4) "Hold to fly. Let go to fall." else "", goal = if (d != null) Daily.GOALS.last() else 0)
        music.play(run.place.file)
        show(null)
    }

    private fun again() = fly()

    /** Stops a live run and shows how to carry on. Does nothing on the other screens. */
    private fun hold() {
        val run = view.run ?: return
        if (card != null || run.over) return
        view.letGo(); view.held = true
        sounds.quiet()
        window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        show(Card.PAUSE)
    }

    private fun carryOn() { window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON); show(null); view.carryOn() }

    private fun onOver(run: Run) {
        val before = missionsNow(); val issue = issueName
        val p = progress.keep(run, day)
        val missions = if (p.issueUp) before.map { Triple(it.first, true, it.first.n) } else missionsNow()
        val title = when { p.newBest && run.metres > 100 -> "New best!"; run.beat != 0 -> "What a hero!"; run.metres >= 420 -> "So close!"; p.done.isNotEmpty() -> "Nice work!"; run.metres > 250 -> "Good flight!"; else -> "Nearly there!" }
        val news = buildList {
            if (p.issueUp) add("$issue is done! +${p.reward} caps")
            if (p.stars > 0) add(if (p.stars == 1) "A star for today! +${Daily.STAR_PAY} caps" else "${p.stars} stars for today! +${p.stars * Daily.STAR_PAY} caps")
            for (x in p.won) add("New: ${x.title}!")
            if (isEmpty() && !p.newBest) add("Your best is ${progress.best} metres.")
        }
        ended = Ended(title, run.metres, p, missions, news)
        window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        show(Card.END)
        if (p.won.isNotEmpty() || p.issueUp) sounds.buy()
    }

    // ---- Android

    override fun onResume() { super.onResume(); if (card?.covers != true) view.wake(); sounds.resume(); music.resume() }

    override fun onPause() { hold(); view.sleep(); sounds.pause(); music.pause(); super.onPause() }

    override fun onDestroy() { view.release(); sounds.release(); music.release(); super.onDestroy() }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) goFullscreen() else hold() // notification shade, a call, recents
    }

    /** Back pauses a run, then leaves it. On the first screen it's Android's own Back, which leaves the app. */
    private fun back() { if (card == null) hold() else if (card == Card.PAUSE || card == Card.END) home() else show(Card.TITLE) }

    @SuppressLint("GestureBackNavigation") // Android 12 and below only; backListener does the job after that
    @Deprecated("Android 13 and up use backListener instead")
    override fun onBackPressed() {
        @Suppress("DEPRECATION")
        if (card == Card.TITLE) super.onBackPressed() else back()
    }

    private companion object { const val SCROLL = "scroll" }
}
