package io.github.realmrlogan.snackhorizon.screens

import android.annotation.SuppressLint
import android.app.Activity
import android.content.pm.ApplicationInfo
import android.content.res.Configuration
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.text.SpannableString
import android.text.Spanned
import android.text.style.RelativeSizeSpan
import android.view.Gravity
import android.view.View
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.widget.Button
import android.widget.FrameLayout
import android.widget.GridLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import io.github.realmrlogan.gamekit.BackListener
import io.github.realmrlogan.gamekit.Music
import io.github.realmrlogan.gamekit.dp
import io.github.realmrlogan.gamekit.exitToToybox
import io.github.realmrlogan.gamekit.goFullscreen
import io.github.realmrlogan.gamekit.showIf
import io.github.realmrlogan.snackhorizon.ButtonStyle
import io.github.realmrlogan.snackhorizon.Fonts
import io.github.realmrlogan.snackhorizon.Icon
import io.github.realmrlogan.snackhorizon.Palette
import io.github.realmrlogan.snackhorizon.look
import io.github.realmrlogan.snackhorizon.pill
import io.github.realmrlogan.snackhorizon.play.Journey
import io.github.realmrlogan.snackhorizon.play.Mode
import io.github.realmrlogan.snackhorizon.play.Progress
import io.github.realmrlogan.snackhorizon.play.Skin
import io.github.realmrlogan.snackhorizon.play.Stage

private const val MENU_MUSIC = "space"

/** The whole game on one screen: the stage, with a menu or another card over it. */
class PlayActivity : Activity() {
    private val game = Game()
    private val backListener = BackListener(this, ::back)
    private val progress by lazy { Progress(PrefsStore(this)) }
    private lateinit var sounds: Sounds
    private val tunes by lazy { Music(this) }
    private lateinit var stageView: StageView

    private lateinit var menu: View
    private lateinit var skinCard: View
    private lateinit var bookCard: View
    private lateinit var book: BookCard
    private lateinit var stagePicks: GridLayout
    private lateinit var pauseCard: View
    private lateinit var overCard: View
    private lateinit var overTitle: TextView
    private lateinit var overText: TextView
    private lateinit var again: Button
    private lateinit var pause: Button
    private lateinit var dust: Button  // stardust, and the way to the skins
    private lateinit var sound: Button
    private lateinit var music: Button
    private lateinit var openBook: Button
    private lateinit var exit: Button
    private lateinit var corners: List<LinearLayout>
    private lateinit var picks: List<Button>
    private lateinit var skins: List<Button>
    private lateinit var wear: Button

    private val roomy by lazy { resources.configuration.smallestScreenWidthDp >= 600 } // a tablet
    private val buttonDp get() = if (roomy) 64 else 54

    private var from = Stage.TOWN
    private var trying = Skin.EMBER
    private var banked = 0 // stardust already paid out for this journey

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        Fonts.load(assets)
        from = progress.reached
        game.skin = progress.skin
        sounds = Sounds(assets).apply { muted = progress.muted }
        stageView = StageView(this, game)
        val hud = HudView(this, game, sounds, progress, ::onStage, ::onOver)
        if (applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0) hud.readOut = { "${stageView.fps} fps, ${stageView.slowestMs} ms" }
        buildMenu()
        buildSkinCard()
        buildBook()
        buildPauseCard()
        buildOverCard()
        pause = pill(this, "", ButtonStyle.SECONDARY, Icon.PAUSE, says = "Pause") { hold() }
        dust = pill(this, "0", ButtonStyle.SECONDARY, Icon.RING) { openSkins() }
        sound = pill(this, "", ButtonStyle.SECONDARY, Icon.SOUND, says = "Sound") { progress.muted = !progress.muted; showSound() }
        music = pill(this, "", ButtonStyle.SECONDARY, Icon.MUSIC, says = "Music") { progress.musicOff = !progress.musicOff; showSound() }
        openBook = pill(this, "", ButtonStyle.SECONDARY, Icon.BOOK, says = "Collection book") { book.open(from); show(bookCard) }
        exit = pill(this, if (roomy) "Exit" else "", ButtonStyle.SECONDARY, Icon.EXIT, says = "Exit to Toybox") { exitToToybox() }
        corners = listOf(row(listOf(dust, openBook)), row(listOf(music, sound)))
        val (left, right) = corners
        setContentView(FrameLayout(this).apply {
            addView(stageView)
            addView(hud)
            for ((corner, side) in listOf(row(listOf(pause)) to Gravity.END, right to Gravity.END, left to Gravity.START)) {
                addView(corner, FrameLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT, Gravity.TOP or side).apply { setMargins(dp(8), dp(8), dp(8), 0) })
            }
            // At the bottom: on a phone the top corners are full.
            addView(exit, FrameLayout.LayoutParams(WRAP_CONTENT, dp(buttonDp), Gravity.BOTTOM or Gravity.START).apply { setMargins(dp(12), 0, 0, dp(12)) })
            for (card in cards) {
                addView(card, FrameLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT, Gravity.CENTER).apply { setMargins(dp(12), dp(8), dp(12), dp(8)) })
            }
        })
        fitScreen()
        showSound()
        home()
    }

    // ---- Cards

    private fun buildMenu() {
        picks = Stage.entries.map { s -> pill(this, s.title, ButtonStyle.SECONDARY, textSp = if (roomy) 18f else 15f) { from = s; showPicks() }.apply { maxLines = 2 } }
        stagePicks = GridLayout(this)
        for (p in picks) stagePicks.addView(p, GridLayout.LayoutParams().apply {
            width = WRAP_CONTENT; height = dp(buttonDp)
            setGravity(Gravity.FILL_HORIZONTAL)
            setMargins(dp(4), dp(4), dp(4), dp(4))
        })
        val big = if (roomy) 26f else 20f
        val small = if (roomy) 22f else 18f
        menu = card(
            title("Snack Horizon", if (roomy) 56f else 36f),
            line(stagePicks),
            row(listOf(pill(this, "Journey", ButtonStyle.PRIMARY, Icon.PLAY, textSp = big) { play(Mode.JOURNEY) })),
            row(listOf(
                pill(this, "Showdown", ButtonStyle.SECONDARY, Icon.CROWN, says = "Showdown: most mass in two minutes wins", textSp = small) { play(Mode.SHOWDOWN) },
                pill(this, "Drift", ButtonStyle.SECONDARY, Icon.DRIFT, says = "Drift: no clock and no rivals", textSp = small) { play(Mode.DRIFT) },
            )),
        )
    }

    /** The hole behind the card wears whatever is picked, before anything is bought. */
    private fun buildSkinCard() {
        skins = Skin.SHOP.map { s -> pill(this, s.title, ButtonStyle.SECONDARY, textSp = if (roomy) 18f else 15f) { trying = s; showSkins() }.apply { maxLines = 2 } }
        wear = pill(this, "", ButtonStyle.PRIMARY) { if (progress.wear(trying)) leaveCard() }
        skinCard = card(
            row(skins.take(3)), row(skins.drop(3)),
            row(listOf(wear, pill(this, "Back", ButtonStyle.SECONDARY) { leaveCard() })),
        )
    }

    private fun buildBook() {
        book = BookCard(this, progress, roomy, onWear = { game.skin = it }, onBack = ::leaveCard)
        bookCard = card(*book.parts.toTypedArray())
    }

    private fun buildPauseCard() {
        pauseCard = card(
            title("Paused", 40f),
            row(listOf(pill(this, "Carry on", ButtonStyle.PRIMARY, Icon.PLAY) { carryOn() })),
            row(listOf(
                pill(this, "Again", ButtonStyle.SECONDARY, Icon.AGAIN) { play(game.journey.mode) },
                pill(this, "Menu", ButtonStyle.SECONDARY, Icon.HOME) { home() },
            )),
        )
    }

    private fun buildOverCard() {
        overTitle = title("", if (roomy) 40f else 32f)
        overText = words("")
        again = pill(this, "Again", ButtonStyle.PRIMARY, Icon.AGAIN) { play(game.journey.mode) }
        overCard = card(overTitle, overText, row(listOf(again, pill(this, "Menu", ButtonStyle.SECONDARY, Icon.HOME) { home() })))
    }

    private fun title(s: String, sp: Float) = TextView(this).apply {
        text = s; textSize = sp; typeface = Fonts.display; setTextColor(Palette.GLOW); gravity = Gravity.CENTER; includeFontPadding = false
    }

    private fun words(s: String) = TextView(this).apply {
        text = s; textSize = 18f; typeface = Fonts.display; setTextColor(Palette.MUTED); gravity = Gravity.CENTER
        setPadding(0, dp(6), 0, dp(6))
    }

    private fun line(v: View) = LinearLayout(this).apply { gravity = Gravity.CENTER; addView(v) }

    private fun row(buttons: List<View>) = LinearLayout(this).apply {
        gravity = Gravity.CENTER
        for (b in buttons) addView(b, LinearLayout.LayoutParams(WRAP_CONTENT, dp(buttonDp)).apply { setMargins(dp(4), dp(4), dp(4), dp(4)) })
    }

    /** Scrolls if a small screen can't fit it. */
    private fun card(vararg parts: View) = ScrollView(this).apply {
        background = GradientDrawable().apply { cornerRadius = dp(28).toFloat(); setColor(Palette.PANEL); setStroke(dp(2), Palette.LINE) }
        isVerticalScrollBarEnabled = false
        addView(LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(dp(16), dp(14), dp(16), dp(10))
            for (p in parts) addView(p, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT))
        }, FrameLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT))
    }

    private fun twoLines(first: String, second: String) = SpannableString("$first\n$second").apply {
        setSpan(RelativeSizeSpan(0.8f), first.length, length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
    }

    private fun showPicks() = Stage.entries.forEachIndexed { i, s ->
        val open = progress.unlocked(s)
        val stars = progress.stars(s)
        picks[i].isEnabled = open
        val missing = s.starsNeeded - progress.allStars // side trips say what opens them
        picks[i].text = when {
            open -> twoLines(s.title, "★".repeat(stars) + "☆".repeat(3 - stars))
            s.sideTrip -> twoLines(s.title, "$missing more ★")
            else -> s.title
        }
        picks[i].contentDescription = when {
            open -> "${s.title}, $stars of 3 stars"
            s.sideTrip -> "${s.title}, opens with $missing more ${if (missing == 1) "star" else "stars"}"
            else -> "${s.title}, locked"
        }
        picks[i].look(if (!open) ButtonStyle.LOCKED else if (s == from) ButtonStyle.PRIMARY else ButtonStyle.SECONDARY, if (open) null else Icon.LOCK, if (roomy) 26 else 20)
    }

    private fun showSkins() {
        game.skin = trying
        dust.text = progress.dust.toString()
        dust.contentDescription = "${progress.dust} stardust. Change your ring"
        Skin.SHOP.forEachIndexed { i, s ->
            skins[i].text = twoLines(s.title, if (progress.owns(s)) "Yours" else s.price.toString())
            skins[i].look(if (s == trying) ButtonStyle.PRIMARY else ButtonStyle.SECONDARY, null)
        }
        val short = trying.price - progress.dust
        val ready = progress.owns(trying) || short <= 0
        wear.text = when { progress.owns(trying) -> "Wear it"; ready -> "Get it for ${trying.price}"; else -> "$short more to go" }
        wear.isEnabled = ready
        wear.look(if (ready) ButtonStyle.PRIMARY else ButtonStyle.LOCKED, null)
    }

    /** The skins go beside the hole on a wide screen and below it on a tall one, so the new ring can be seen. */
    private fun fitScreen() {
        val wide = resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
        stagePicks.columnCount = if (resources.configuration.screenWidthDp >= 560) 4 else 2
        for (c in corners) { // stacked where the menu would cover them
            c.orientation = if (wide && !roomy) LinearLayout.VERTICAL else LinearLayout.HORIZONTAL
            c.gravity = if (c === corners[0]) Gravity.START else Gravity.END
        }
        for (p in picks) p.layoutParams = p.layoutParams // so the grid places them again
        if (bookCard.visibility == View.VISIBLE) book.show()
        skinCard.layoutParams = (skinCard.layoutParams as FrameLayout.LayoutParams).apply {
            gravity = if (wide) Gravity.END or Gravity.CENTER_VERTICAL else Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
        }
    }

    private val cards get() = listOf(menu, skinCard, bookCard, pauseCard, overCard)

    private fun show(card: View?) {
        for (v in cards) v.showIf(v === card)
        pause.showIf(card == null)
        dust.showIf(card === menu || card === skinCard)
        openBook.showIf(card === menu)
        exit.showIf(card === menu)
        for (b in listOf(sound, music)) b.showIf(card === menu || card === pauseCard)
        backListener.listen(card !== menu)
    }

    // ---- What the buttons do

    private fun home() {
        bank()
        synchronized(game) { game.start(from, Mode.DEMO) }
        trying = progress.skin
        showSkins()
        showPicks()
        tunes.play(MENU_MUSIC)
        show(menu)
    }

    private fun play(mode: Mode) {
        bank()
        banked = 0
        synchronized(game) { game.start(from, mode, progress::help) }
        show(null)
    }

    private fun openSkins() {
        trying = progress.skin
        showSkins()
        show(skinCard)
    }

    /** Back to the menu from the skins or the book. */
    private fun leaveCard() {
        trying = progress.skin
        showSkins()
        showPicks()
        show(menu)
    }

    /** Stops a live game, and shows how to carry on. Does nothing on the other screens. */
    private fun hold() {
        synchronized(game) {
            if (game.demo || game.journey.over) return
            game.paused = true
            game.journey.steer(0f, 0f)
        }
        show(pauseCard)
    }

    private fun carryOn() {
        synchronized(game) { game.paused = false }
        show(null)
    }

    private fun showSound() {
        sounds.muted = progress.muted
        sound.look(ButtonStyle.SECONDARY, if (progress.muted) Icon.SILENT else Icon.SOUND)
        sound.contentDescription = if (progress.muted) "Turn sound on" else "Turn sound off"
        tunes.muted = progress.musicOff
        music.look(ButtonStyle.SECONDARY, if (progress.musicOff) Icon.QUIET else Icon.MUSIC)
        music.contentDescription = if (progress.musicOff) "Turn music on" else "Turn music off"
    }

    // ---- What the game reports

    private fun onStage(stage: Stage) {
        from = stage // Again starts from here
        progress.reach(stage)
        tunes.play(stage.music)
    }

    /** Pays out stardust earned since the last time, so leaving half way keeps it and nothing is paid twice. */
    private fun bank() {
        val earned = synchronized(game) { if (game.demo) return else game.journey.dust }
        progress.earn(earned - banked)
        banked = earned
    }

    private fun onOver() {
        val journey = game.journey
        if (!journey.over) return // a new game started meanwhile
        bank()
        val outOfTime = journey.mode == Mode.JOURNEY && !journey.won
        if (outOfTime) progress.miss(journey.stage)
        overTitle.text = when {
            journey.won && journey.stage.sideTrip -> "You swallowed it all!"
            journey.won -> "You swallowed the universe!"
            journey.mode == Mode.SHOWDOWN -> if (journey.round.place == 1) "You won!" else "You came ${PLACES[journey.round.place - 1]}"
            journey.round.wayOut > 0.75f -> "So close!"
            else -> "Time's up!"
        }
        overText.text = summary(journey)
        if (journey.won && !journey.stage.sideTrip) from = Stage.TOWN
        show(overCard)
    }

    private fun summary(journey: Journey) = buildString {
        if (journey.won && !journey.stage.sideTrip) append("Then it popped back out as a tiny new town.\n")
        if (journey.mode == Mode.JOURNEY && !journey.won) append("${(journey.round.wayOut * 100).toInt()}% of the way out of the ${journey.stage.title.lowercase()}\n")
        append("${journey.swallowed} things swallowed")
        val rivals = journey.rivalsSwallowed
        if (rivals > 0) append(", and $rivals black ${if (rivals == 1) "hole" else "holes"}")
        append("\n+${journey.dust} stardust")
    }

    // ---- Android

    override fun onResume() {
        super.onResume()
        stageView.onResume()
        sounds.resume()
        tunes.resume()
    }

    override fun onPause() {
        hold()
        bank()
        sounds.pause()
        tunes.pause()
        stageView.onPause()
        super.onPause()
    }

    override fun onDestroy() {
        sounds.release()
        tunes.release()
        book.release()
        super.onDestroy()
    }

    override fun onConfigurationChanged(c: Configuration) {
        super.onConfigurationChanged(c)
        fitScreen()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) goFullscreen() else hold() // notification shade, a call, recents
    }

    /** Back pauses a game, then leaves it. On the menu it's Android's own Back, which leaves the app. */
    private fun back() {
        if (skinCard.visibility == View.VISIBLE || bookCard.visibility == View.VISIBLE) leaveCard()
        else if (game.paused || game.journey.over) home() else hold()
    }

    @SuppressLint("GestureBackNavigation") // Android 12 and below only; backListener does the job after that
    @Deprecated("Android 13 and up use backListener instead")
    override fun onBackPressed() {
        @Suppress("DEPRECATION")
        if (menu.visibility == View.VISIBLE) super.onBackPressed() else back()
    }
}
