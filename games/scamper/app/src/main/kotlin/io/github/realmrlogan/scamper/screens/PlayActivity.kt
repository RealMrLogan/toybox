package io.github.realmrlogan.scamper.screens

import android.annotation.SuppressLint
import android.app.Activity
import android.content.pm.ApplicationInfo
import android.graphics.drawable.LayerDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.widget.Button
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import io.github.realmrlogan.gamekit.BackListener
import io.github.realmrlogan.gamekit.Music
import io.github.realmrlogan.gamekit.dp
import io.github.realmrlogan.gamekit.exitToToybox
import io.github.realmrlogan.gamekit.goFullscreen
import io.github.realmrlogan.gamekit.showIf
import io.github.realmrlogan.scamper.ButtonStyle
import io.github.realmrlogan.scamper.Fonts
import io.github.realmrlogan.scamper.Icon
import io.github.realmrlogan.scamper.Palette
import io.github.realmrlogan.scamper.leaf
import io.github.realmrlogan.scamper.leafButton
import io.github.realmrlogan.scamper.look
import io.github.realmrlogan.scamper.play.Hat
import io.github.realmrlogan.scamper.play.Phase
import io.github.realmrlogan.scamper.play.Progress
import io.github.realmrlogan.scamper.play.Run
import io.github.realmrlogan.scamper.play.Runner
import io.github.realmrlogan.scamper.play.TRAILS_PER_ZONE
import io.github.realmrlogan.scamper.play.Trail
import io.github.realmrlogan.scamper.play.Zone
import io.github.realmrlogan.scamper.scene.Shot
import kotlin.random.Random

/** The whole game on one screen: the trail, with a menu or another card over it. */
class PlayActivity : Activity() {
    private val game = Game()
    private val backListener = BackListener(this, ::back)
    private val progress by lazy { Progress(PrefsStore(this)) }
    private lateinit var sounds: Sounds
    private val music by lazy { Music(this) }
    private lateinit var trailView: TrailView

    // One of these shows at a time, or none during a run.
    private lateinit var title: View
    private lateinit var trails: View
    private lateinit var picker: View
    private lateinit var wardrobe: View
    private lateinit var pauseCard: View
    private lateinit var endCard: View

    private lateinit var play: Button
    private lateinit var trailButtons: List<Button>
    private lateinit var zoneNames: List<TextView>
    private lateinit var wild: Button
    private lateinit var animals: List<Button>
    private lateinit var animalName: TextView
    private lateinit var animalPerk: TextView
    private lateinit var choose: Button
    private lateinit var hats: List<Button>
    private lateinit var wear: Button
    private lateinit var endTitle: TextView
    private lateinit var endStars: TextView
    private lateinit var endText: TextView
    private lateinit var next: Button
    private lateinit var pause: Button
    private lateinit var bank: TextView
    private lateinit var gentle: Button
    private lateinit var sound: Button

    private val roomy by lazy { resources.configuration.smallestScreenWidthDp >= 600 } // a tablet
    private val narrow by lazy { resources.configuration.screenWidthDp < 480 }   // a phone held upright
    private val short by lazy { resources.configuration.screenHeightDp < 480 }   // a phone on its side
    private val buttonDp get() = if (roomy) 62 else 52

    /** The trail to play, or null for a Wild Run. */
    private var trail: Trail? = null
    private var trying = Runner.FOX
    private var tryingHat: Hat? = null
    private var paid: Run? = null // the run already paid out

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        Fonts.load(assets)
        trail = progress.furthest
        sounds = Sounds(assets)
        trailView = TrailView(this, game)
        val hud = HudView(this, game, sounds, { if (synchronized(game) { game.playing }) music.play(it.name.lowercase()) }, ::onOver)
        if (applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0) hud.readOut = { "${trailView.fps} fps, ${trailView.slowestMs} ms" }
        title = buildTitle()
        trails = buildTrails()
        picker = buildPicker()
        wardrobe = buildWardrobe()
        pauseCard = buildPause()
        endCard = buildEnd()
        pause = leafButton(this, "", ButtonStyle.SECONDARY, Icon.PAUSE, says = "Pause") { hold() }
        sound = leafButton(this, "", ButtonStyle.SECONDARY, Icon.SOUND) { nextSound() }
        gentle = leafButton(this, "Gentle", ButtonStyle.PLAIN, Icon.SNAIL, textSp = 18f) { progress.gentle = !progress.gentle; showSwitches() }
        bank = label("", 26f).apply {
            background = leaf(Palette.CREAM, 20)
            setCompoundDrawablesRelative(Icon.COIN.drawable(Palette.INK, dp(28)), null, null, null)
            compoundDrawablePadding = dp(8)
            setPadding(dp(12), dp(8), dp(18), dp(8))
        }
        val switches = LinearLayout(this).apply {
            addView(gentle, LinearLayout.LayoutParams(WRAP_CONTENT, dp(buttonDp)).apply { marginEnd = dp(8) })
            addView(sound, LinearLayout.LayoutParams(WRAP_CONTENT, dp(buttonDp)))
        }
        setContentView(FrameLayout(this).apply {
            addView(trailView)
            addView(hud)
            addView(title, FrameLayout.LayoutParams(MATCH_PARENT, MATCH_PARENT))
            for (card in listOf(picker, wardrobe)) {
                addView(card, FrameLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT, Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL).apply { setMargins(dp(8), dp(64), dp(8), dp(10)) })
            }
            for (card in listOf(trails, pauseCard, endCard)) {
                addView(card, FrameLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT, Gravity.CENTER).apply { setMargins(dp(10), dp(8), dp(10), dp(8)) })
            }
            addView(pause, corner(Gravity.END, dp(buttonDp)))
            addView(switches, corner(Gravity.END, WRAP_CONTENT))
            addView(bank, corner(Gravity.START, WRAP_CONTENT))
        })
        showSwitches()
        home()
        hud.requestFocus()
    }

    private fun corner(side: Int, height: Int) = FrameLayout.LayoutParams(WRAP_CONTENT, height, Gravity.TOP or side).apply { setMargins(dp(12), dp(12), dp(12), 0) }

    // ---- Cards

    private fun buildTitle(): View {
        play = leafButton(this, "", ButtonStyle.PRIMARY, Icon.PLAY, textSp = if (roomy) 34f else 28f) { start(progress.furthest) }
        val low = LinearLayout(this).apply {
            gravity = Gravity.CENTER_VERTICAL
            val side = dp(if (roomy) 76 else 62)
            fun add(b: Button, height: Int) = addView(b, LinearLayout.LayoutParams(WRAP_CONTENT, height).apply { setMargins(dp(6), 0, dp(6), 0) })
            add(leafButton(this@PlayActivity, "", ButtonStyle.SECONDARY, Icon.PAW, says = "Pick a runner") { openPicker() }, side)
            add(play, dp(if (roomy) 96 else 76))
            add(leafButton(this@PlayActivity, "", ButtonStyle.SECONDARY, Icon.MAP, says = "All trails") { openTrails() }, side)
        }
        val exit = leafButton(this, if (roomy) "Exit" else "", ButtonStyle.PLAIN, Icon.EXIT, says = "Exit to Toybox") { exitToToybox() }
        return FrameLayout(this).apply {
            addView(OutlinedText(context, "Scamper", if (roomy) 104f else 68f), FrameLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT, Gravity.TOP or Gravity.CENTER_HORIZONTAL).apply { topMargin = dp(if (roomy) 44 else 64) })
            addView(low, FrameLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT, Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL).apply { bottomMargin = dp(if (roomy) 32 else 20) })
            // On a phone held upright the buttons fill the bottom, so it goes above them.
            addView(exit, FrameLayout.LayoutParams(WRAP_CONTENT, dp(buttonDp), Gravity.BOTTOM or Gravity.START).apply { setMargins(dp(12), 0, 0, dp(if (narrow) 112 else 12)) })
        }
    }

    private fun buildTrails(): View {
        val sp = if (roomy) 18f else 13f
        val gap = if (roomy) 3 else 2
        trailButtons = Trail.ALL.map { t -> leafButton(this, "", ButtonStyle.SECONDARY, textSp = sp) { start(t) }.apply { maxLines = 2; setPadding(0, 0, 0, dp(5)) } }
        zoneNames = Zone.entries.map { label("", if (roomy) 20f else 16f).apply { gravity = Gravity.START or Gravity.CENTER_VERTICAL } }
        wild = leafButton(this, "", ButtonStyle.PRIMARY, Icon.PAW, textSp = 20f) { start(null) }
        val rows = Zone.entries.map { z ->
            row(emptyList()).apply {
                addView(zoneNames[z.ordinal], LinearLayout.LayoutParams(dp(if (roomy) 150 else 84), WRAP_CONTENT))
                for (i in 0 until TRAILS_PER_ZONE) {
                    addView(trailButtons[Trail(z, i).index], LinearLayout.LayoutParams(dp(if (roomy) 84 else 50), dp(if (short) 44 else buttonDp)).apply { setMargins(dp(gap), dp(gap), dp(gap), dp(gap)) })
                }
            }
        }
        val back = leafButton(this, "Back", ButtonStyle.PLAIN) { home() }
        val low = if (narrow) listOf(row(listOf(wild)), row(listOf(back))) else listOf(row(listOf(wild, back)))
        // A phone on its side has room for two zones across, but not for seven down.
        val lines = if (short && resources.configuration.screenWidthDp >= 680) rows.chunked(2).map { pair ->
            row(emptyList()).apply {
                gravity = Gravity.START
                pair.forEachIndexed { i, r -> addView(r, LinearLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT).apply { if (i > 0) marginStart = dp(18) }) }
            }
        } else rows
        return card(*lines.toTypedArray(), *low.toTypedArray())
    }

    /** The animal stands above the card, so this one stays low. */
    private fun buildPicker(): View {
        animals = Runner.entries.map { r -> leafButton(this, r.title, ButtonStyle.SECONDARY, textSp = if (roomy) 20f else 15f) { trying = r; showPicker() } }
        animalName = label("", if (roomy) 32f else 26f)
        animalPerk = label("", 18f)
        choose = leafButton(this, "", ButtonStyle.PRIMARY) { if (progress.pick(trying)) home() }
        val lines = if (resources.configuration.screenWidthDp >= 700) listOf(animals) else animals.chunked(3)
        return card(*lines.map(::row).toTypedArray(), animalName, animalPerk, row(listOf(
            choose,
            leafButton(this, "", ButtonStyle.SECONDARY, Icon.HAT, says = "Hats") { openWardrobe() },
            leafButton(this, "Back", ButtonStyle.PLAIN) { home() },
        )))
    }

    /** Hats, laid out like the animals so that the one being tried shows above. */
    private fun buildWardrobe(): View {
        hats = (listOf<Hat?>(null) + Hat.entries).map { h ->
            leafButton(this, h?.title ?: "None", ButtonStyle.SECONDARY, textSp = if (roomy) 20f else 15f) { tryingHat = h; showWardrobe() }
        }
        wear = leafButton(this, "", ButtonStyle.PRIMARY) { if (progress.wear(tryingHat)) home() }
        return card(*hats.chunked(if (narrow) 3 else 5).map(::row).toTypedArray(), row(listOf(
            wear,
            leafButton(this, "", ButtonStyle.SECONDARY, Icon.PAW, says = "Pick a runner") { openPicker() },
            leafButton(this, "Back", ButtonStyle.PLAIN) { home() },
        )))
    }

    private fun buildPause() = card(
        label("Paused", 40f),
        row(listOf(leafButton(this, "Carry on", ButtonStyle.PRIMARY, Icon.PLAY) { carryOn() })),
        row(listOf(
            leafButton(this, "Again", ButtonStyle.SECONDARY, Icon.AGAIN) { start(trail) },
            leafButton(this, "Home", ButtonStyle.SECONDARY, Icon.HOME) { home() },
        )),
    )

    private fun buildEnd(): View {
        endTitle = label("", if (roomy) 40f else 32f)
        endStars = label("", if (roomy) 64f else 52f).apply { setTextColor(Palette.ORANGE) }
        endText = label("", 20f).apply { setLineSpacing(dp(4).toFloat(), 1f) }
        next = leafButton(this, "Next", ButtonStyle.PRIMARY, Icon.NEXT) { trail?.next?.let(::start) }
        return card(endTitle, endStars, endText, row(listOf(
            next,
            leafButton(this, if (narrow) "" else "Again", ButtonStyle.SECONDARY, Icon.AGAIN, says = "Again") { start(trail) },
            leafButton(this, "", ButtonStyle.PLAIN, Icon.HOME, says = "Home") { home() },
        )))
    }

    private fun label(s: String, sp: Float) = TextView(this).apply {
        text = s; textSize = sp; typeface = Fonts.display; setTextColor(Palette.INK); gravity = Gravity.CENTER; includeFontPadding = false
        setPadding(0, dp(4), 0, dp(4))
    }

    private fun row(buttons: List<View>) = LinearLayout(this).apply {
        gravity = Gravity.CENTER
        for (b in buttons) addView(b, LinearLayout.LayoutParams(WRAP_CONTENT, dp(buttonDp)).apply { setMargins(dp(4), dp(4), dp(4), dp(4)) })
    }

    /** Scrolls if a small screen can't fit it. */
    private fun card(vararg parts: View) = ScrollView(this).apply {
        background = LayerDrawable(arrayOf(leaf(Palette.INK, 44), leaf(Palette.CREAM, 44, 4))).apply { setLayerInset(0, 0, dp(7), 0, 0); setLayerInset(1, 0, 0, 0, dp(7)) }
        isVerticalScrollBarEnabled = false
        addView(LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(dp(18), dp(12), dp(18), dp(16))
            for (p in parts) addView(p, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT))
        }, FrameLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT))
    }

    // ---- Filling them in

    private fun starsText(won: Int) = "★".repeat(won) + "☆".repeat(3 - won)

    private fun showTrails() {
        for (t in Trail.ALL) {
            val open = progress.open(t)
            val won = Integer.bitCount(progress.stars(t))
            trailButtons[t.index].run {
                isEnabled = open
                text = if (open) "${t.step + 1}\n${starsText(won)}" else ""
                contentDescription = if (open) "${t.title}, $won of 3 stars" else "${t.title}, locked"
                look(if (!open) ButtonStyle.LOCKED else if (t == progress.furthest) ButtonStyle.PRIMARY else ButtonStyle.SECONDARY, null)
                foreground = if (open) null else Icon.LOCK.drawable(ButtonStyle.LOCKED.text, dp(22))
                foregroundGravity = Gravity.CENTER
                gravity = Gravity.CENTER
            }
        }
        for (z in Zone.entries) {
            val short = z.needs - progress.allStars
            zoneNames[z.ordinal].text = if (short > 0) "${z.title}\n$short more ★" else z.title
        }
        val open = progress.wildOpen
        wild.isEnabled = open
        wild.text = when { !open -> "Wild Run: finish Jungle 4"; progress.best > 0 -> "Wild Run: ${progress.best} m"; else -> "Wild Run" }
        wild.look(if (open) ButtonStyle.PRIMARY else ButtonStyle.LOCKED, if (open) Icon.PAW else Icon.LOCK)
    }

    private fun showPicker() {
        synchronized(game) { game.pose(progress.furthest, trying, Shot.PICKER); game.hat = progress.hat }
        Runner.entries.forEachIndexed { i, r ->
            animals[i].look(if (r == trying) ButtonStyle.PRIMARY else if (progress.owns(r)) ButtonStyle.SECONDARY else ButtonStyle.LOCKED, if (progress.owns(r) || narrow) null else Icon.LOCK, 18)
            animals[i].contentDescription = if (progress.owns(r)) r.title else "${r.title}, locked"
        }
        animalName.text = trying.title
        animalPerk.text = trying.perk
        val owned = progress.owns(trying)
        val ready = owned || trying.price in 1..progress.coins
        choose.text = when {
            owned -> "Run as ${trying.title}"
            trying == Runner.FROG -> "Finish Jungle 4"
            trying.stars > 0 -> "${trying.stars - progress.allStars} more ★"
            ready -> "Get for ${trying.price}"
            else -> "${trying.price - progress.coins} more coins"
        }
        choose.isEnabled = ready
        choose.look(if (ready) ButtonStyle.PRIMARY else ButtonStyle.LOCKED, null)
    }

    private fun showWardrobe() {
        synchronized(game) { game.pose(progress.furthest, progress.runner, Shot.PICKER); game.hat = tryingHat }
        (listOf<Hat?>(null) + Hat.entries).forEachIndexed { i, h ->
            val owned = h == null || progress.owns(h)
            hats[i].look(if (h == tryingHat) ButtonStyle.PRIMARY else if (owned) ButtonStyle.SECONDARY else ButtonStyle.LOCKED, if (owned || narrow) null else Icon.LOCK, 18)
            hats[i].contentDescription = "${h?.title ?: "No hat"}${if (owned) "" else ", locked"}"
        }
        val h = tryingHat
        val ready = h == null || progress.owns(h) || h.price in 1..progress.coins
        wear.text = when {
            h == null -> "No hat"
            progress.owns(h) -> "Wear it"
            h.stars > 0 -> "${h.stars - progress.allStars} more ★"
            ready -> "Get for ${h.price}"
            else -> "${h.price - progress.coins} more coins"
        }
        wear.isEnabled = ready
        wear.look(if (ready) ButtonStyle.PRIMARY else ButtonStyle.LOCKED, null)
    }

    /** From everything, to effects only, to nothing, and round again. */
    private fun nextSound() {
        when {
            progress.muted -> { progress.muted = false; progress.noMusic = false }
            progress.noMusic -> progress.muted = true
            else -> progress.noMusic = true
        }
        showSwitches()
    }

    private fun showSwitches() {
        sounds.muted = progress.muted
        music.muted = progress.muted || progress.noMusic
        sound.look(ButtonStyle.SECONDARY, if (progress.muted) Icon.SILENT else if (progress.noMusic) Icon.SOUND else Icon.MUSIC)
        sound.contentDescription = if (progress.muted) "Turn sound and music on" else if (progress.noMusic) "Turn sound off" else "Turn music off"
        gentle.text = if (progress.gentle) "Gentle: on" else "Gentle: off"
        gentle.contentDescription = "Gentle: slower, and hearts never run out. ${if (progress.gentle) "On" else "Off"}"
        gentle.look(if (progress.gentle) ButtonStyle.PRIMARY else ButtonStyle.PLAIN, if (narrow) null else Icon.SNAIL)
    }

    private fun show(card: View?) {
        for (v in listOf(title, trails, picker, wardrobe, pauseCard, endCard)) v.showIf(v === card)
        pause.showIf(card == null)
        (sound.parent as View).showIf(card === title)
        bank.showIf(card === title || card === picker || card === wardrobe)
        bank.text = progress.coins.toString()
        bank.contentDescription = "${progress.coins} coins"
        backListener.listen(card !== title)
    }

    // ---- What the buttons do

    private fun home() {
        payOut()
        synchronized(game) { game.pose(progress.furthest, progress.runner, Shot.PORTRAIT); game.hat = progress.hat }
        music.play("home")
        play.text = progress.furthest.title
        play.contentDescription = "Play ${progress.furthest.title}"
        show(title)
    }

    private fun openTrails() { showTrails(); show(trails) }

    private fun openPicker() { trying = progress.runner; showPicker(); show(picker) }

    private fun openWardrobe() { tryingHat = progress.hat; showWardrobe(); show(wardrobe) }

    private fun start(t: Trail?) {
        payOut()
        trail = t
        synchronized(game) {
            game.best = progress.best
            game.hat = progress.hat
            game.start(t, progress.runner, progress.gentle, t?.seed ?: Random.nextInt(1 shl 20), helped = t != null && progress.helps(t))
        }
        show(null)
    }

    /** Stops a live run, and shows how to carry on. Does nothing on the other screens. */
    private fun hold() {
        synchronized(game) {
            if (!game.playing || game.paused || game.run.phase != Phase.RUNNING) return
            game.paused = true
        }
        show(pauseCard)
    }

    private fun carryOn() {
        synchronized(game) { game.carryOn() }
        show(null)
    }

    // ---- What a run earns

    /** Keeps the coins and stars of the run on screen, once. Leaving half way keeps its coins too. True if it was a new best. */
    private fun payOut(): Boolean {
        val run = synchronized(game) { if (!game.playing || game.run === paid) return false else game.run }
        paid = run
        progress.earn(run.coins)
        val t = run.route.trail ?: return progress.ran(run.distance.toInt())
        if (run.phase == Phase.OUT) progress.fell(t) else progress.award(t, run.stars)
        return false
    }

    private fun onOver() {
        val run = synchronized(game) { game.run }
        if (run.phase == Phase.RUNNING) return // a new run started meanwhile
        val hadFrog = progress.owns(Runner.FROG)
        val best = payOut()
        val t = run.route.trail
        val won = run.phase == Phase.FINISHED
        endTitle.text = when { t == null -> if (best) "New best!" else "Good run!"; won -> t.title; else -> "Nearly there!" }
        endStars.showIf(t != null)
        endStars.text = starsText(Integer.bitCount(run.stars))
        endText.text = buildString {
            if (t == null) append("${run.distance.toInt()} metres. Your best is ${progress.best}.\n")
            append("+${run.coins} coins")
            if (won) {
                if (run.coins < run.coinsForStar) append("\n★ for ${run.coinsForStar} coins")
                if (run.hits > 0) append("\n★ for not getting hit")
            }
            if (!won && t != null && progress.helps(t)) append("\nHave a bubble to help you.")
            if (!hadFrog && progress.owns(Runner.FROG)) append("\nThe Frog wants to run with you!")
        }
        val onward = won && t?.next?.let(progress::open) == true
        next.showIf(onward)
        show(endCard)
    }

    // ---- Android

    override fun onResume() {
        super.onResume()
        trailView.onResume()
        sounds.resume()
        music.resume()
    }

    override fun onPause() {
        hold()
        sounds.pause()
        music.pause()
        trailView.onPause()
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
        if (synchronized(game) { game.playing && !game.paused && game.run.phase == Phase.RUNNING }) hold() else home()
    }

    @SuppressLint("GestureBackNavigation") // Android 12 and below only; backListener does the job after that
    @Deprecated("Android 13 and up use backListener instead")
    override fun onBackPressed() {
        @Suppress("DEPRECATION")
        if (title.visibility == View.VISIBLE) super.onBackPressed() else back()
    }
}
