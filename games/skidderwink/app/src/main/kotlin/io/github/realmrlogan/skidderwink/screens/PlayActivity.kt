package io.github.realmrlogan.skidderwink.screens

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
import io.github.realmrlogan.skidderwink.ButtonStyle
import io.github.realmrlogan.skidderwink.Fonts
import io.github.realmrlogan.skidderwink.Icon
import io.github.realmrlogan.skidderwink.Palette
import io.github.realmrlogan.skidderwink.board
import io.github.realmrlogan.skidderwink.look
import io.github.realmrlogan.skidderwink.play.Body
import io.github.realmrlogan.skidderwink.play.Coat
import io.github.realmrlogan.skidderwink.play.Event
import io.github.realmrlogan.skidderwink.play.Place
import io.github.realmrlogan.skidderwink.play.Progress
import io.github.realmrlogan.skidderwink.play.RACES
import io.github.realmrlogan.skidderwink.play.Race
import io.github.realmrlogan.skidderwink.play.Ride
import io.github.realmrlogan.skidderwink.scene.Table
import io.github.realmrlogan.skidderwink.toyButton
import java.util.concurrent.Executors
import kotlin.random.Random

/** The whole game on one screen: the table, with a menu or another card over it. */
class PlayActivity : Activity() {
    private lateinit var game: Game
    private val backListener = BackListener(this, ::back)
    private val progress by lazy { Progress(PrefsStore(this)) }
    private lateinit var sounds: Sounds
    private val music by lazy { Music(this, 0.4f) }
    private lateinit var screen: FrameLayout
    private lateinit var table: TableView
    private lateinit var hud: HudView

    // One of these shows at a time, or none during a race.
    private lateinit var title: View
    private lateinit var map: View
    private lateinit var garage: View
    private lateinit var pauseCard: View
    private lateinit var endCard: View
    private val cards get() = listOf(title, map, garage, pauseCard, endCard)

    private lateinit var play: Button
    private lateinit var mapTitle: TextView
    private lateinit var tiles: List<RaceTile>
    private lateinit var placeNames: List<TextView>
    private lateinit var carName: TextView
    private lateinit var coats: List<CoatTile>
    private lateinit var drivers: List<Button>
    private lateinit var choose: Button
    private lateinit var endTitle: TextView
    private lateinit var endPicture: FinishView
    private lateinit var endText: TextView
    private lateinit var next: Button
    private lateinit var pause: Button
    private lateinit var bank: TextView
    private lateinit var sound: Button

    private val roomy get() = resources.configuration.smallestScreenWidthDp >= 600 // a tablet
    private val narrow get() = resources.configuration.screenWidthDp < 480         // a phone held upright
    private val upright get() = resources.configuration.run { screenWidthDp < screenHeightDp }
    private val buttonDp get() = if (roomy) 64 else 54

    /** How many play the race that is chosen next: 1 or 2. */
    private var people = 1
    /** Whose car is in the garage, 0 or 1. */
    private var driver = 0
    private var kept: Race? = null // the race whose stars were already given
    // The next race's table is made while the player looks at something else.
    private val workshop = Executors.newSingleThreadExecutor()
    private var ready: Table? = null
    /** The race that starts as soon as its table is ready. */
    private var wanted: Event? = null
    /** Writes the end card of the last race, again if the screen turns. */
    private var tellEnd = {}

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) // a finger that lies still is no touch to Android
        Fonts.load(assets)
        sounds = Sounds(assets)
        game = Game(Table(progress.furthest))
        table = TableView(this, game)
        hud = HudView(this, game, sounds, ::onOver)
        if (applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0) hud.readOut = { "${table.fps} fps, ${table.slowestMs} ms, ${table.triangles / 1000}k" }
        screen = FrameLayout(this).apply { addView(table); addView(hud) }
        setContentView(screen)
        layCards()
        home()
        hud.requestFocus()
    }

    /** Makes everything over the game, for the screen's size as it is now. */
    private fun layCards() {
        screen.removeViews(2, screen.childCount - 2)
        title = buildTitle()
        map = buildMap()
        garage = buildGarage()
        pauseCard = buildPause()
        endCard = buildEnd()
        pause = toyButton(this, "", ButtonStyle.PLAIN, Icon.PAUSE, says = "Pause") { hold() }
        sound = toyButton(this, "", ButtonStyle.PLAIN, Icon.SOUND) { nextSound() }
        bank = label("", 25f).apply {
            background = board(Palette.CREAM, 24)
            setCompoundDrawablesRelative(Icon.STAR.drawable(0xFFE0A21C.toInt(), dp(28)), null, null, null)
            compoundDrawablePadding = dp(8)
            setPadding(dp(14), dp(11), dp(18), dp(11))
        }
        screen.run {
            addView(title, FrameLayout.LayoutParams(MATCH_PARENT, MATCH_PARENT))
            for (card in listOf(map, pauseCard)) addView(card, FrameLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT, Gravity.CENTER).apply { setMargins(dp(8), dp(8), dp(8), dp(8)) })
            // The car stays in view beside these, or above them on a tall screen.
            for (card in listOf(garage, endCard)) {
                addView(card, FrameLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT, if (upright) Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL else Gravity.END or Gravity.CENTER_VERTICAL)
                    .apply { setMargins(dp(8), dp(if (upright) 72 else 8), dp(if (upright) 8 else if (roomy) 32 else 12), dp(8)) })
            }
            addView(pause, corner(Gravity.END, dp(buttonDp)))
            addView(sound, corner(Gravity.END, dp(buttonDp)))
            addView(bank, corner(Gravity.START, WRAP_CONTENT))
        }
        showSound()
    }

    /** The screen turned, or changed its size. The race goes on, and whatever was open is laid out again. */
    override fun onConfigurationChanged(c: Configuration) {
        super.onConfigurationChanged(c)
        val open = cards.indexOfFirst { it.visibility == View.VISIBLE }
        layCards()
        showPlay()
        when (open) { 1 -> showMap(); 2 -> showGarage(); 4 -> tellEnd() }
        if (open == 2 || open == 4) aside()
        show(cards.getOrNull(open))
    }

    private fun corner(side: Int, height: Int) = FrameLayout.LayoutParams(WRAP_CONTENT, height, Gravity.TOP or side).apply { setMargins(dp(12), dp(12), dp(12), 0) }

    // ---- Cards

    private fun buildTitle(): View {
        play = toyButton(this, "", ButtonStyle.PRIMARY, Icon.PLAY, textSp = if (roomy) 34f else if (narrow) 20f else 26f) { people = 1; start(progress.furthest) }
        val side = dp(if (roomy) 78 else 60); val large = if (roomy) 42 else 32; val gap = dp(if (narrow) 4 else 6)
        val low = LinearLayout(this).apply {
            gravity = Gravity.CENTER_VERTICAL
            fun add(b: Button, height: Int) = addView(b, LinearLayout.LayoutParams(WRAP_CONTENT, height).apply { setMargins(gap, 0, gap, 0) })
            fun small(icon: Icon, says: String, onClick: () -> Unit) = add(toyButton(this@PlayActivity, "", ButtonStyle.SECONDARY, icon, says = says, onClick = onClick).apply { look(ButtonStyle.SECONDARY, icon, large) }, side)
            small(Icon.CAR, "Cars") { openGarage() }
            if (!narrow) add(play, dp(if (roomy) 98 else 76))
            small(Icon.TRACKS, "All races") { people = 1; openMap() }
            small(Icon.TWO, "Two players") { people = 2; openMap() }
        }
        val all = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER_HORIZONTAL
            if (narrow) addView(play, LinearLayout.LayoutParams(WRAP_CONTENT, dp(76)).apply { bottomMargin = dp(10) })
            addView(low, LinearLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT))
        }
        val logo = ImageView(this).apply {
            setImageBitmap(assets.open("pictures/logo.webp").use { BitmapFactory.decodeStream(it) })
            contentDescription = "Skidderwink"
            adjustViewBounds = true
        }
        val wide = if (roomy) 660 else if (narrow) 330 else 400
        val exit = toyButton(this, if (roomy) "Exit" else "", ButtonStyle.PLAIN, Icon.EXIT, says = "Exit to Toybox") { exitToToybox() }
        return FrameLayout(this).apply {
            addView(logo, FrameLayout.LayoutParams(dp(wide), WRAP_CONTENT, Gravity.TOP or Gravity.CENTER_HORIZONTAL).apply { topMargin = dp(if (roomy) if (upright) 120 else 84 else if (narrow) 88 else 62) })
            addView(all, FrameLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT, Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL).apply { bottomMargin = dp(if (roomy) 32 else 18) })
            // On a phone held upright the buttons fill the bottom, so it goes above them.
            addView(exit, FrameLayout.LayoutParams(WRAP_CONTENT, dp(buttonDp), Gravity.BOTTOM or Gravity.START).apply { setMargins(dp(12), 0, 0, dp(if (narrow) 184 else if (roomy && upright) 150 else 12)) })
        }
    }

    /** Every race is a tile, and every place a row of them. */
    private fun buildMap(): View {
        mapTitle = label("", if (roomy) 28f else 22f)
        tiles = Event.ALL.map { e -> RaceTile(this, e) { start(e) } }
        placeNames = Place.entries.map { label("", if (roomy) 19f else 16f).apply { gravity = Gravity.START or Gravity.CENTER_VERTICAL } }
        val beside = !narrow; val names = if (roomy && !upright) 210 else 150
        val across = resources.configuration.screenWidthDp - 16 - 28 - if (beside) names else 0
        val gap = if (roomy) 4 else 2
        val wide = minOf(across / RACES - 2 * gap, 132)
        val high = if (narrow) 66 else minOf(wide, if (roomy) 92 else 70)
        val rows = Place.entries.map { p ->
            LinearLayout(this).apply {
                orientation = if (beside) LinearLayout.HORIZONTAL else LinearLayout.VERTICAL
                gravity = if (beside) Gravity.CENTER_VERTICAL else Gravity.START
                addView(placeNames[p.ordinal], LinearLayout.LayoutParams(if (beside) dp(names) else WRAP_CONTENT, WRAP_CONTENT))
                addView(LinearLayout(context).apply {
                    for (i in 0 until RACES) addView(tiles[p.first + i], LinearLayout.LayoutParams(dp(wide), dp(high)).apply { setMargins(dp(gap), dp(gap), dp(gap), dp(gap)) })
                }, LinearLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT))
            }
        }
        return card(listOf<View>(mapTitle) + rows, row(listOf(toyButton(this, "Back", ButtonStyle.PLAIN, Icon.HOME) { home() })))
    }

    private fun buildGarage(): View {
        carName = label("", if (roomy) 28f else 22f).apply { maxLines = 1 }
        coats = Coat.entries.map { k -> CoatTile(this, k) { fit(tried().copy(coat = k)) } }
        drivers = List(2) { i -> toyButton(this, "Player ${i + 1}", ButtonStyle.PLAIN, textSp = 17f) { driver = i; synchronized(game) { game.garage(progress.ride(i)) }; aside(); showGarage() } }
        choose = toyButton(this, "", ButtonStyle.PRIMARY, Icon.TICK) { if (progress.short(tried().body) == 0) { progress.choose(driver, tried()); home() } }
        fun turn(by: Int) = fit(tried().let { r -> r.copy(body = Body.entries[(r.body.ordinal + by + Body.entries.size) % Body.entries.size]) })
        val size = if (roomy) 70 else 54
        val paints = coats.chunked(4).map { some ->
            LinearLayout(this).apply { gravity = Gravity.CENTER; for (v in some) addView(v, LinearLayout.LayoutParams(dp(size), dp(size)).apply { setMargins(dp(3), dp(3), dp(3), dp(3)) }) }
        }
        val name = LinearLayout(this).apply {
            gravity = Gravity.CENTER_VERTICAL
            val b = dp(buttonDp)
            addView(toyButton(context, "", ButtonStyle.SECONDARY, Icon.LEFT, says = "The car before") { turn(-1) }, LinearLayout.LayoutParams(WRAP_CONTENT, b))
            addView(carName, LinearLayout.LayoutParams(dp(if (roomy) 230 else 176), WRAP_CONTENT))
            addView(toyButton(context, "", ButtonStyle.SECONDARY, Icon.RIGHT, says = "The next car") { turn(1) }, LinearLayout.LayoutParams(WRAP_CONTENT, b))
        }
        return card(listOf<View>(row(drivers), name) + paints, row(listOf(choose, toyButton(this, "", ButtonStyle.PLAIN, Icon.HOME, says = "Back") { home() })))
    }

    private fun buildPause() = card(
        listOf(label("Paused", 38f), row(listOf(toyButton(this, "Carry on", ButtonStyle.PRIMARY, Icon.PLAY) { carryOn() }))),
        row(listOf(
            toyButton(this, "Again", ButtonStyle.SECONDARY, Icon.AGAIN) { start(game.event) },
            toyButton(this, "Home", ButtonStyle.SECONDARY, Icon.HOME) { home() },
        )),
    )

    private fun buildEnd(): View {
        endTitle = label("", if (roomy) 38f else 28f)
        endPicture = FinishView(this)
        endText = label("", if (roomy) 20f else 17f).apply { setLineSpacing(dp(4).toFloat(), 1f) }
        next = toyButton(this, if (narrow) "" else "Next", ButtonStyle.PRIMARY, Icon.NEXT, says = "Next") { game.event.next?.let(::start) }
        val low = row(listOf(
            next,
            toyButton(this, "", ButtonStyle.SECONDARY, Icon.AGAIN, says = "Again") { start(game.event) },
            toyButton(this, "", ButtonStyle.SECONDARY, Icon.TRACKS, says = "All races") { home(); openMap() },
            toyButton(this, "", ButtonStyle.PLAIN, Icon.HOME, says = "Home") { home() },
        ))
        endPicture.layoutParams = LinearLayout.LayoutParams(dp(if (roomy) 340 else 280), dp(if (roomy) 230 else 136)).apply { setMargins(0, dp(6), 0, dp(6)) }
        return card(listOf(endTitle, endPicture, endText), low)
    }

    private fun label(s: String, sp: Float) = TextView(this).apply {
        text = s; textSize = sp; typeface = Fonts.display; setTextColor(Palette.INK); gravity = Gravity.CENTER; includeFontPadding = false
        setPadding(dp(4), dp(4), dp(4), dp(4))
    }

    private fun row(buttons: List<View>) = LinearLayout(this).apply {
        gravity = Gravity.CENTER
        for (b in buttons) addView(b, LinearLayout.LayoutParams(WRAP_CONTENT, dp(buttonDp)).apply { setMargins(dp(4), dp(4), dp(4), dp(4)) })
    }

    /** A board with [parts] on it. They scroll if a small screen can't fit them, and the buttons [below] stay in sight. */
    private fun card(parts: List<View>, below: View) = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        gravity = Gravity.CENTER_HORIZONTAL
        background = board(Palette.CREAM, 28, flag = true)
        isClickable = true // so that a stray tap doesn't reach the game
        setPadding(dp(14), dp(24), dp(14), dp(10))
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

    private fun showMap() {
        val now = progress.furthest
        mapTitle.text = if (people == 2) "Two players: pick a race" else "Pick a race"
        for (t in tiles) t.show(progress.open(t.event), t.event == now, progress.stars(t.event), progress.crown(t.event))
        for (p in Place.entries) {
            val short = progress.short(p)
            placeNames[p.ordinal].text = if (short == 0) p.title else "${p.title}${if (narrow) ": " else "\n"}${more(short)}"
        }
    }

    private fun tried(): Ride = synchronized(game) { game.fitting ?: progress.ride(driver) }

    private fun fit(r: Ride) {
        synchronized(game) { game.fitting = r }
        showGarage()
    }

    private fun showGarage() {
        val r = tried(); val short = progress.short(r.body)
        carName.text = r.body.title
        for (t in coats) t.show(t.coat == r.coat)
        drivers.forEachIndexed { i, b -> b.look(if (i == driver) ButtonStyle.SECONDARY else ButtonStyle.PLAIN, null); b.isSelected = i == driver }
        choose.text = if (short == 0) "Drive it" else more(short)
        choose.contentDescription = choose.text
        choose.isEnabled = short == 0
        choose.look(if (short == 0) ButtonStyle.PRIMARY else ButtonStyle.LOCKED, if (short == 0) Icon.TICK else Icon.LOCK)
    }

    private fun more(stars: Int) = if (stars == 1) "1 more star" else "$stars more\u00A0stars"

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
        val (icon, says) = when {
            progress.muted -> Icon.SILENT to "Sound is off"
            progress.noMusic -> Icon.SOUND to "Sounds, without music"
            else -> Icon.MUSIC to "Sounds and music"
        }
        sound.look(ButtonStyle.PLAIN, icon)
        sound.contentDescription = says
    }

    private fun showPlay() {
        val e = progress.furthest
        play.text = "${e.place.title} ${e.number + 1}"
        play.contentDescription = "Play ${play.text}"
        bank.text = progress.allStars.toString()
        bank.contentDescription = "${bank.text} stars"
    }

    // ---- Moving between them

    private fun show(card: View?) {
        wanted = null
        for (v in cards) v.showIf(v === card)
        val playing = synchronized(game) { game.playing }
        pause.showIf(card == null)
        sound.showIf(card === title || card === pauseCard)
        bank.showIf(card === title || card === garage)
        // During a race and on its cards Android's own Back mustn't leave the app; on the title it should.
        backListener.listen(card !== title)
        if (!playing) sounds.still()
        music.play(if (playing) game.event.place.name.lowercase() else "home")
        if (card == null) hud.requestFocus()
    }

    /** Moves the picture out from under a card at the side. */
    private fun aside() = synchronized(game) {
        if (upright) game.camera.toTop = 0.42f else game.camera.toSide = -0.40f
    }

    private fun home() {
        synchronized(game) { game.home(progress.ride(0)) }
        showPlay()
        show(title)
        prepare(progress.furthest)
    }

    private fun openMap() {
        showMap()
        show(map)
        val now = tiles[progress.furthest.index]
        now.post { now.requestRectangleOnScreen(Rect(0, 0, now.width, now.height), true) } // a small screen shows only some of it
    }

    private fun openGarage() {
        driver = 0
        synchronized(game) { game.garage(progress.ride(0)) }
        aside()
        showGarage()
        show(garage)
    }

    private fun start(e: Event) {
        val t = listOf(game.table, ready).firstOrNull { it?.event === e }
        if (t == null) { wanted = e; return prepare(e) }
        synchronized(game) { game.start(t, progress.rides(people), Random.nextInt(1, 1000)) }
        show(null)
    }

    /** Makes the table for [e] in the background, and starts the race there if that's what the player is waiting for. */
    private fun prepare(e: Event) {
        if (game.event === e || ready?.event === e) return
        val place = game.event.place
        workshop.execute {
            val t = Table(e)
            if (e.place != place) table.prepare(e.place)
            runOnUiThread { ready = t; if (wanted === e && !isDestroyed) start(e) }
        }
    }

    /** Stops a race, and shows how to carry on. Does nothing on the other screens. */
    private fun hold() {
        synchronized(game) {
            if (!game.playing || game.paused || game.race.over) return
            game.pause()
        }
        sounds.still()
        show(pauseCard)
    }

    private fun carryOn() {
        synchronized(game) { game.carryOn() }
        show(null)
    }

    // ---- The end of a race

    private fun onOver() {
        val race = synchronized(game) { game.race }
        if (!race.over || race === kept || !synchronized(game) { game.playing }) return
        kept = race
        val rides = synchronized(game) { race.cars.sortedBy(race::place).map { game.rides[it.number] } }
        val places = List(game.people) { race.place(race.cars[it]) }
        val e = game.event
        if (game.people == 1) {
            val car = race.cars[0]
            val haul = progress.keep(e, places[0], car.falls, car.done)
            tellEnd = { tellOne(e, haul, places[0], rides, car.done) }
        } else tellEnd = { tellTwo(e, places, rides) }
        tellEnd()
        aside()
        show(endCard)
        prepare((if (next.visibility == View.VISIBLE) e.next else null) ?: progress.furthest)
    }

    private fun tellOne(e: Event, haul: Progress.Haul, place: Int, rides: List<Ride>, time: Float) {
        endTitle.text = when { haul.crown -> "A perfect race!"; place == 1 -> "You won!"; place == 2 -> "So close!"; else -> "You made it!" }
        endPicture.show(rides, setOf(place - 1), haul.stars, haul.crown)
        endText.text = buildString {
            append("%.1f seconds".format(time))
            if (haul.best) append(", your best yet")
            haul.car?.let { append("\nA new car: ${it.title}!") }
            haul.opened?.let { append("\n${it.title} is open!") }
            e.next?.let { if (!progress.open(it)) append("\n${it.place.title} opens with ${more(progress.short(it.place))}") }
        }
        next.showIf(e.next?.let(progress::open) == true)
    }

    private fun tellTwo(e: Event, places: List<Int>, rides: List<Ride>) {
        val winner = if (places[0] < places[1]) 0 else 1
        endTitle.text = "Player ${winner + 1} wins!"
        endPicture.show(rides, places.map { it - 1 }.toSet(), -1, false)
        endText.text = "Player 1 was ${PLACES[places[0]]}, player 2 was ${PLACES[places[1]]}"
        next.showIf(e.next?.let(progress::open) == true)
    }

    // ---- Android

    override fun onResume() {
        super.onResume()
        table.onResume()
        sounds.resume()
        music.resume()
    }

    override fun onPause() {
        hold()
        sounds.pause()
        music.pause()
        table.onPause()
        super.onPause()
    }

    override fun onDestroy() {
        workshop.shutdown()
        sounds.release()
        music.release()
        super.onDestroy()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) goFullscreen() else hold() // notification shade, a call, recents
    }

    /** Back pauses a race, then leaves it. On the title it's Android's own Back, which leaves the app. */
    private fun back() {
        if (synchronized(game) { game.playing && !game.paused && !game.race.over }) hold() else home()
    }

    @SuppressLint("GestureBackNavigation") // Android 12 and below only; backListener does the job after that
    @Deprecated("Android 13 and up use backListener instead")
    override fun onBackPressed() {
        @Suppress("DEPRECATION")
        if (title.visibility == View.VISIBLE) super.onBackPressed() else back()
    }
}
