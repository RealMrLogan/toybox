package io.github.realmrlogan.hopstitch.screens

import android.annotation.SuppressLint
import android.app.Activity
import android.content.pm.ApplicationInfo
import android.content.res.Configuration
import android.graphics.BitmapFactory
import android.graphics.Rect
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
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
import io.github.realmrlogan.hopstitch.ButtonStyle
import io.github.realmrlogan.hopstitch.Fonts
import io.github.realmrlogan.hopstitch.Icon
import io.github.realmrlogan.hopstitch.Palette
import io.github.realmrlogan.hopstitch.felt
import io.github.realmrlogan.hopstitch.feltButton
import io.github.realmrlogan.hopstitch.look
import io.github.realmrlogan.hopstitch.play.Blanket
import io.github.realmrlogan.hopstitch.play.Journey
import io.github.realmrlogan.hopstitch.play.Jumper
import io.github.realmrlogan.hopstitch.play.Pattern
import io.github.realmrlogan.hopstitch.play.Phase
import io.github.realmrlogan.hopstitch.play.Progress
import io.github.realmrlogan.hopstitch.play.Run
import io.github.realmrlogan.hopstitch.play.STEPS
import io.github.realmrlogan.hopstitch.play.Yarn
import kotlin.random.Random

/** The whole game on one screen: the blanket, with a menu or another card over it. */
class PlayActivity : Activity() {
    private val game = Game()
    private val backListener = BackListener(this, ::back)
    private val progress by lazy { Progress(PrefsStore(this)) }
    private lateinit var sounds: Sounds
    private val music by lazy { Music(this) }
    private lateinit var screen: FrameLayout
    private lateinit var yarnView: YarnView
    private lateinit var hud: HudView

    // One of these shows at a time, or none during a run.
    private lateinit var title: View
    private lateinit var quilt: View
    private lateinit var wardrobe: View
    private lateinit var pauseCard: View
    private lateinit var endCard: View

    private lateinit var play: Button
    private lateinit var patches: List<PatchView>
    private lateinit var blanketNames: List<TextView>
    private lateinit var long: Button
    private lateinit var patterns: List<SwatchView>
    private lateinit var mains: List<SwatchView>
    private lateinit var seconds: List<SwatchView>
    private lateinit var wear: Button
    private lateinit var endTitle: TextView
    private lateinit var endFamily: FamilyView
    private lateinit var endScarf: ScarfView
    private lateinit var endText: TextView
    private lateinit var next: Button
    private lateinit var pause: Button
    private lateinit var bank: TextView
    private lateinit var family: TextView
    private lateinit var sound: Button

    private val roomy get() = resources.configuration.smallestScreenWidthDp >= 600 // a tablet
    private val narrow get() = resources.configuration.screenWidthDp < 480         // a phone held upright
    private val upright get() = resources.configuration.run { screenWidthDp < screenHeightDp }
    private val buttonDp get() = if (roomy) 64 else 54

    /** The journey to play, or null for the Long Blanket. */
    private var journey: Journey? = null
    private var paid: Run? = null // the run already paid out
    /** Writes the end card of the last run, again if the screen turns. */
    private var tellEnd = {}

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        Fonts.load(assets)
        sounds = Sounds(assets)
        yarnView = YarnView(this, game)
        hud = HudView(this, game, sounds, { if (synchronized(game) { game.playing }) music.play(if (journey == null) "long" else it.name.lowercase()) }, ::onOver)
        if (applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0) hud.readOut = { "${yarnView.fps} fps, ${yarnView.slowestMs} ms, ${yarnView.triangles / 1000}k" }
        screen = FrameLayout(this).apply { addView(yarnView); addView(hud) }
        setContentView(screen)
        layCards()
        home()
        hud.requestFocus()
    }

    /** Makes everything over the game, for the screen's size as it is now. */
    private fun layCards() {
        screen.removeViews(2, screen.childCount - 2)
        title = buildTitle()
        quilt = buildQuilt()
        wardrobe = buildWardrobe()
        pauseCard = buildPause()
        endCard = buildEnd()
        pause = feltButton(this, "", ButtonStyle.PLAIN, Icon.PAUSE, says = "Pause") { hold() }
        sound = feltButton(this, "", ButtonStyle.PLAIN, Icon.SOUND) { nextSound() }
        bank = chip(Icon.BUTTON)
        family = chip(Icon.KNIT)
        val earned = LinearLayout(this).apply {
            addView(bank)
            addView(family, LinearLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT).apply { marginStart = dp(8) })
        }
        screen.run {
            addView(title, FrameLayout.LayoutParams(MATCH_PARENT, MATCH_PARENT))
            for (card in listOf(quilt, pauseCard)) addView(card, FrameLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT, Gravity.CENTER).apply { setMargins(dp(8), dp(8), dp(8), dp(8)) })
            // Purl stays in view beside these, or above them on a tall screen.
            for (card in listOf(wardrobe, endCard)) {
                addView(card, FrameLayout.LayoutParams(WRAP_CONTENT, if (narrow && card === wardrobe) dp(resources.configuration.screenHeightDp * 56 / 100) else WRAP_CONTENT, if (upright) Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL else Gravity.END or Gravity.CENTER_VERTICAL)
                    .apply { setMargins(dp(8), dp(if (upright) 72 else 8), dp(if (upright) 8 else if (roomy) 32 else 12), dp(8)) })
            }
            addView(pause, corner(Gravity.END, dp(buttonDp)))
            addView(sound, corner(Gravity.END, dp(buttonDp)))
            addView(earned, corner(Gravity.START, WRAP_CONTENT))
        }
        showSound()
    }

    /** The screen turned, or changed its size. The run goes on, and whatever was open is laid out again. */
    override fun onConfigurationChanged(c: Configuration) {
        super.onConfigurationChanged(c)
        val open = listOf(title, quilt, wardrobe, pauseCard, endCard).indexOfFirst { it.visibility == View.VISIBLE }
        layCards()
        showPlay()
        if (open == 1) showQuilt()
        if (open == 2) showWardrobe()
        if (open == 4) tellEnd()
        if (open == 2 || open == 4) aside()
        show(listOf(title, quilt, wardrobe, pauseCard, endCard).getOrNull(open))
    }

    private fun corner(side: Int, height: Int) = FrameLayout.LayoutParams(WRAP_CONTENT, height, Gravity.TOP or side).apply { setMargins(dp(12), dp(12), dp(12), 0) }

    private fun chip(icon: Icon) = label("", 25f).apply {
        background = felt(Palette.CREAM, 24)
        setCompoundDrawablesRelative(icon.drawable(Palette.INK, dp(28)), null, null, null)
        compoundDrawablePadding = dp(8)
        setPadding(dp(14), dp(11), dp(18), dp(11))
    }

    // ---- Cards

    private fun buildTitle(): View {
        play = feltButton(this, "", ButtonStyle.PRIMARY, Icon.PLAY, textSp = if (roomy) 34f else if (narrow) 20f else 26f) { start(progress.furthest) }
        val low = LinearLayout(this).apply {
            gravity = Gravity.CENTER_VERTICAL
            val side = dp(if (roomy) 78 else 62)
            val large = if (roomy) 42 else 32
            fun add(b: Button, height: Int) = addView(b, LinearLayout.LayoutParams(WRAP_CONTENT, height).apply { setMargins(dp(6), 0, dp(6), 0) })
            add(feltButton(this@PlayActivity, "", ButtonStyle.SECONDARY, Icon.JUMPER, says = "Knit a jumper") { openWardrobe() }.apply { look(ButtonStyle.SECONDARY, Icon.JUMPER, large) }, side)
            add(play, dp(if (roomy) 98 else 76))
            add(feltButton(this@PlayActivity, "", ButtonStyle.SECONDARY, Icon.QUILT, says = "All journeys") { openQuilt() }.apply { look(ButtonStyle.SECONDARY, Icon.QUILT, large) }, side)
        }
        val logo = ImageView(this).apply {
            setImageBitmap(assets.open("art/logo.webp").use { BitmapFactory.decodeStream(it) })
            contentDescription = "Hopstitch"
            adjustViewBounds = true
            rotation = -2f
        }
        val wide = if (roomy) 620 else 310
        val exit = feltButton(this, if (roomy) "Exit" else "", ButtonStyle.PLAIN, Icon.EXIT, says = "Exit to Toybox") { exitToToybox() }
        return FrameLayout(this).apply {
            addView(logo, FrameLayout.LayoutParams(dp(wide), WRAP_CONTENT, Gravity.TOP or Gravity.CENTER_HORIZONTAL).apply { topMargin = dp(if (roomy) if (upright) 110 else 76 else if (narrow) 88 else 68) })
            addView(low, FrameLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT, Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL).apply { bottomMargin = dp(if (roomy) 32 else 18) })
            // On a phone held upright the buttons fill the bottom, so it goes above them.
            addView(exit, FrameLayout.LayoutParams(WRAP_CONTENT, dp(buttonDp), Gravity.BOTTOM or Gravity.START).apply { setMargins(dp(12), 0, 0, dp(if (narrow) 108 else 12)) })
        }
    }

    /** Every journey is a patch, and every blanket a row of them. */
    private fun buildQuilt(): View {
        val wool = Blanket.entries.map { patchOf(this, it) }
        patches = Journey.ALL.map { j -> PatchView(this, j, wool[j.blanket.ordinal]) { start(j) } }
        blanketNames = Blanket.entries.map { label("", if (roomy) 21f else 17f).apply { gravity = Gravity.START or Gravity.CENTER_VERTICAL } }
        long = feltButton(this, "", ButtonStyle.PRIMARY, Icon.NEXT, textSp = if (roomy) 21f else 17f) { start(null) }
        val beside = !narrow
        val across = resources.configuration.screenWidthDp - 16 - 28 - if (beside) 132 else 0
        val gap = if (roomy) 4 else 2
        val wide = minOf(across / STEPS - 2 * gap, 124)
        val high = if (narrow) 62 else minOf(wide, if (roomy) 100 else 68)
        val rows = Blanket.entries.map { b ->
            LinearLayout(this).apply {
                orientation = if (beside) LinearLayout.HORIZONTAL else LinearLayout.VERTICAL
                gravity = if (beside) Gravity.CENTER_VERTICAL else Gravity.START
                addView(blanketNames[b.ordinal], LinearLayout.LayoutParams(if (beside) dp(132) else WRAP_CONTENT, WRAP_CONTENT))
                addView(LinearLayout(context).apply {
                    for (i in 0 until STEPS) addView(patches[Journey(b, i).index], LinearLayout.LayoutParams(dp(wide), dp(high)).apply { setMargins(dp(gap), dp(gap), dp(gap), dp(gap)) })
                }, LinearLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT))
            }
        }
        val back = feltButton(this, if (narrow) "" else "Back", ButtonStyle.PLAIN, Icon.HOME, says = "Back") { home() }
        return card(rows, row(listOf(long, back)))
    }

    private fun buildWardrobe(): View {
        patterns = Pattern.entries.map { p -> SwatchView(this, p) { trying { copy(pattern = p) } } }
        mains = Yarn.entries.map { y -> SwatchView(this, y) { trying { copy(main = y) } } }
        seconds = Yarn.entries.map { y -> SwatchView(this, y) { trying { copy(second = y) } } }
        wear = feltButton(this, "", ButtonStyle.PRIMARY) { if (progress.wear(tried())) home() }
        val size = if (roomy) 66 else 50
        fun shelf(all: List<View>, across: Int) = all.chunked(across).map { some ->
            LinearLayout(this).apply { gravity = Gravity.CENTER; for (v in some) addView(v, LinearLayout.LayoutParams(dp(size), dp(size)).apply { setMargins(dp(1), dp(1), dp(1), dp(1)) }) }
        }
        val gapped = { s: String -> label(s, 17f).apply { setPadding(0, dp(8), 0, dp(2)) } }
        return card(
            listOf(gapped("Pattern")) + shelf(patterns, 5) + gapped("Yarn") + shelf(mains, 6) + gapped("Second yarn") + shelf(seconds, 6),
            row(listOf(wear, feltButton(this, "", ButtonStyle.PLAIN, Icon.HOME, says = "Back") { home() })),
        )
    }

    private fun buildPause() = card(
        listOf(label("Paused", 38f), row(listOf(feltButton(this, "Carry on", ButtonStyle.PRIMARY, Icon.PLAY) { carryOn() }))),
        row(listOf(
            feltButton(this, "Again", ButtonStyle.SECONDARY, Icon.AGAIN) { start(journey) },
            feltButton(this, "Home", ButtonStyle.SECONDARY, Icon.HOME) { home() },
        )),
    )

    private fun buildEnd(): View {
        endTitle = label("", if (roomy) 38f else 28f)
        endFamily = FamilyView(this)
        endScarf = ScarfView(this)
        endText = label("", if (roomy) 21f else 18f).apply { setLineSpacing(dp(4).toFloat(), 1f) }
        next = feltButton(this, if (narrow) "" else "Next", ButtonStyle.PRIMARY, Icon.NEXT, says = "Next") { journey?.next?.let(::start) }
        val low = row(listOf(
            next,
            feltButton(this, "", ButtonStyle.SECONDARY, Icon.AGAIN, says = "Again") { start(journey) },
            feltButton(this, "", ButtonStyle.SECONDARY, Icon.QUILT, says = "All journeys") { home(); openQuilt() },
            feltButton(this, "", ButtonStyle.PLAIN, Icon.HOME, says = "Home") { home() },
        ))
        val wide = dp(if (roomy) 340 else 280)
        return card(listOf(endTitle, sized(endFamily, wide, dp(if (roomy) 110 else 78)), sized(endScarf, wide, dp(if (roomy) 130 else 96)), endText), low)
    }

    private fun sized(v: View, w: Int, h: Int) = v.apply { layoutParams = LinearLayout.LayoutParams(w, h).apply { setMargins(0, dp(6), 0, dp(6)) } }

    private fun label(s: String, sp: Float) = TextView(this).apply {
        text = s; textSize = sp; typeface = Fonts.display; setTextColor(Palette.INK); gravity = Gravity.CENTER; includeFontPadding = false
        setPadding(0, dp(4), 0, dp(4))
    }

    private fun row(buttons: List<View>) = LinearLayout(this).apply {
        gravity = Gravity.CENTER
        for (b in buttons) addView(b, LinearLayout.LayoutParams(WRAP_CONTENT, dp(buttonDp)).apply { setMargins(dp(4), dp(4), dp(4), dp(4)) })
    }

    /** A piece of felt with [parts] on it. They scroll if a small screen can't fit them, and the buttons [below] stay in sight. */
    private fun card(parts: List<View>, below: View) = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        gravity = Gravity.CENTER_HORIZONTAL
        background = felt(Palette.CREAM, 28)
        isClickable = true // so that a stray tap doesn't reach the game
        setPadding(dp(14), dp(12), dp(14), dp(10))
        addView(ScrollView(context).apply {
            isVerticalScrollBarEnabled = false
            addView(LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER_HORIZONTAL
                for (p in parts) if (p.layoutParams != null) addView(p) else addView(p, LinearLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT))
            }, FrameLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT))
        }, LinearLayout.LayoutParams(WRAP_CONTENT, 0, 1f))
        addView(below, LinearLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT))
    }

    // ---- Filling them in

    private fun showQuilt() {
        val now = progress.furthest
        for (p in patches) p.show(progress.open(p.journey), p.journey == now, progress.gold(p.journey), progress.home(p.journey))
        for (b in Blanket.entries) {
            val short = progress.short(b)
            blanketNames[b.ordinal].text = if (short == 0) b.title else "${b.title}${if (narrow) ": " else "\n"}${more(short)}"
        }
        val open = progress.longOpen
        long.isEnabled = open
        long.text = when { !open -> "Long Blanket: finish ${Progress.LONG_AFTER.title}"; progress.best > 0 -> "Long Blanket: ${progress.best}"; else -> "The Long Blanket" }
        long.contentDescription = long.text
        long.look(if (open) ButtonStyle.PRIMARY else ButtonStyle.LOCKED, if (open) Icon.NEXT else Icon.LOCK)
    }

    private fun tried() = synchronized(game) { game.jumper }

    private fun trying(change: Jumper.() -> Jumper) {
        synchronized(game) { game.jumper = game.jumper.change() }
        showWardrobe()
    }

    private fun showWardrobe() {
        val j = tried()
        for (s in patterns) s.show(s.pattern == j.pattern, progress.owns(s.pattern!!), j.main, j.second)
        for (s in mains) s.show(s.yarn == j.main, progress.owns(s.yarn!!), j.main, j.second)
        for (s in seconds) s.show(s.yarn == j.second, progress.owns(s.yarn!!), j.main, j.second)
        val price = progress.price(j)
        val short = price - progress.buttons
        wear.text = if (price == 0) "Wear it" else if (short > 0) "$short more button${if (short == 1) "" else "s"}" else "Knit it for $price"
        wear.contentDescription = wear.text
        wear.isEnabled = short <= 0
        wear.look(if (short <= 0) ButtonStyle.PRIMARY else ButtonStyle.LOCKED, if (price > 0) Icon.BUTTON else Icon.JUMPER)
    }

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
        sound.look(ButtonStyle.PLAIN, if (progress.muted) Icon.SILENT else if (progress.noMusic) Icon.SOUND else Icon.MUSIC)
        sound.contentDescription = if (progress.muted) "Turn sound and music on" else if (progress.noMusic) "Turn sound off" else "Turn music off"
    }

    private fun show(card: View?) {
        for (v in listOf(title, quilt, wardrobe, pauseCard, endCard)) v.showIf(v === card)
        pause.showIf(card == null)
        sound.showIf(card === title)
        bank.showIf(card === title || card === wardrobe)
        family.showIf(card === title)
        bank.text = progress.buttons.toString()
        bank.contentDescription = "${progress.buttons} buttons"
        family.text = progress.allHome.toString()
        family.contentDescription = "${progress.allHome} Knits home"
        backListener.listen(card !== title)
    }

    /** Moves the picture so that Purl isn't behind the card at the side, or at the bottom of a tall screen. */
    private fun aside() = synchronized(game) { game.camera.run { toSide = if (upright) 0f else -0.42f; toTop = if (upright) 0.46f else 0f } }

    // ---- What the buttons do

    private fun home() {
        payOut()
        val everyone = progress.family()
        synchronized(game) { game.jumper = progress.jumper; game.home(everyone) }
        music.play("home")
        showPlay()
        show(title)
    }

    private fun showPlay() {
        play.text = progress.furthest.title
        play.contentDescription = "Play ${progress.furthest.title}"
        play.look(ButtonStyle.PRIMARY, Icon.PLAY, if (roomy) 44 else if (narrow) 24 else 34)
    }

    private fun openQuilt() {
        showQuilt()
        show(quilt)
        val now = patches[progress.furthest.index]
        now.post { now.requestRectangleOnScreen(Rect(0, 0, now.width, now.height), true) } // a small screen shows only some of it
    }

    private fun openWardrobe() {
        synchronized(game) { game.fitting() }
        aside()
        showWardrobe()
        show(wardrobe)
    }

    private fun start(j: Journey?) {
        payOut()
        journey = j
        hud.best = progress.best
        synchronized(game) { game.start(j, j?.seed ?: Random.nextInt(1 shl 20)) }
        show(null)
    }

    /** Stops a live run, and shows how to carry on. Does nothing on the other screens. */
    private fun hold() {
        synchronized(game) {
            if (!game.playing || game.paused || game.run.phase == Phase.HOME || game.run.phase == Phase.OUT) return
            game.paused = true
        }
        show(pauseCard)
    }

    private fun carryOn() {
        synchronized(game) { game.carryOn() }
        show(null)
    }

    private fun buttons(n: Int) = if (n == 1) "1 button" else "$n buttons"
    private fun more(knits: Int) = if (knits == 1) "1 more Knit" else "$knits more Knits"

    // ---- What a run earns

    /** Keeps what the run on screen earned, once. Leaving half way keeps the Knits already tucked in. */
    private fun payOut(): Progress.Haul? {
        val run = synchronized(game) { if (!game.playing || game.run === paid) return null else game.run }
        paid = run
        return synchronized(game) { progress.keep(run) }
    }

    private fun onOver() {
        val run = synchronized(game) { game.run }
        if (run.phase != Phase.HOME && run.phase != Phase.OUT) return // a new run started meanwhile
        val wasOpen = Blanket.entries.count { progress.short(it) == 0 }
        val longWasOpen = progress.longOpen
        val haul = payOut() ?: return
        val opened = Blanket.entries.filter { progress.short(it) == 0 }.takeIf { it.size > wasOpen }?.last()
        val longOpened = !longWasOpen && progress.longOpen
        tellEnd = { if (run.journey == null) tellLong(run, haul) else tellJourney(run, run.journey, haul, opened, longOpened) }
        tellEnd()
        aside()
        show(endCard)
    }

    private fun tellJourney(run: Run, j: Journey, haul: Progress.Haul, opened: Blanket?, longOpened: Boolean) {
        val missing = run.knits.size - Integer.bitCount(progress.home(j))
        endFamily.showIf(true)
        endScarf.showIf(false)
        endFamily.show(j, progress.home(j))
        endTitle.text = if (Integer.bitCount(run.home) == run.knits.size) "Everyone's home!" else "Home at last!"
        endText.text = buildString {
            append("+${buttons(haul.buttons)}")
            if (run.gold) append("\nNot one bump: a gold edge!")
            if (missing > 0) append(if (missing == 1) "\nOne Knit is still out there" else "\n$missing Knits are still out there")
            if (longOpened) append("\nThe Long Blanket is open!")
            if (opened != null) append("\nThe ${opened.title} blanket is open!")
            j.next?.let { if (!progress.open(it)) append("\n${it.blanket.title} opens with ${more(progress.short(it.blanket))}") }
        }
        next.showIf(j.next?.let(progress::open) == true)
    }

    private fun tellLong(run: Run, haul: Progress.Haul) {
        endFamily.showIf(false)
        endScarf.showIf(true)
        endScarf.show(run.score, progress.best)
        endTitle.text = if (haul.best) "Your longest yet!" else "What a long way!"
        endText.text = "${run.score} long, longest ${progress.best}\n+${buttons(haul.buttons)}"
        next.showIf(false)
    }

    // ---- Android

    override fun onResume() {
        super.onResume()
        yarnView.onResume()
        sounds.resume()
        music.resume()
    }

    override fun onPause() {
        hold()
        sounds.pause()
        music.pause()
        yarnView.onPause()
        super.onPause()
    }

    override fun onDestroy() {
        sounds.release()
        music.release()
        super.onDestroy()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) goFullscreen() else hold() // notification shade, a call, recents
    }

    /** Back pauses a run, then leaves it. On the title it's Android's own Back, which leaves the app. */
    private fun back() {
        if (synchronized(game) { game.playing && !game.paused && game.run.phase != Phase.HOME && game.run.phase != Phase.OUT }) hold() else home()
    }

    @SuppressLint("GestureBackNavigation") // Android 12 and below only; backListener does the job after that
    @Deprecated("Android 13 and up use backListener instead")
    override fun onBackPressed() {
        @Suppress("DEPRECATION")
        if (title.visibility == View.VISIBLE) super.onBackPressed() else back()
    }
}
