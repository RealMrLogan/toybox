package io.github.realmrlogan.tanglewick.screens

import android.annotation.SuppressLint
import android.app.Activity
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.os.Bundle
import android.view.Gravity
import android.view.KeyEvent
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
import io.github.realmrlogan.gamekit.paintsEverything
import io.github.realmrlogan.gamekit.showIf
import io.github.realmrlogan.tanglewick.play.HEARTS
import io.github.realmrlogan.tanglewick.play.HEARTS_MOST
import io.github.realmrlogan.tanglewick.play.Level
import io.github.realmrlogan.tanglewick.play.OPENS_AT
import io.github.realmrlogan.tanglewick.play.Progress
import io.github.realmrlogan.tanglewick.play.Run
import io.github.realmrlogan.tanglewick.play.Special
import io.github.realmrlogan.tanglewick.play.Twist
import io.github.realmrlogan.tanglewick.play.World
import io.github.realmrlogan.tanglewick.play.heartsAfter
import io.github.realmrlogan.tanglewick.play.wildLevel
import io.github.realmrlogan.tanglewick.scene.Dress
import kotlin.random.Random

/** The whole game on one screen: the maze, with the first screen or another card over it. */
class PlayActivity : Activity() {
    private val backListener = BackListener(this, ::back)
    private val progress by lazy { Progress(PrefsStore(this)) }
    private lateinit var sounds: Sounds
    private val music by lazy { Music(this, loudness = 0.4f) }
    private lateinit var view: PlayView

    // One of these shows at a time, or none during a run.
    private lateinit var title: View
    private lateinit var land: FrameLayout
    private lateinit var wardrobe: WardrobeView
    private lateinit var pauseCard: View
    private lateinit var endCard: View

    private lateinit var play: Button
    private lateinit var sound: Button
    private lateinit var map: MapView
    private lateinit var wild: Button
    private lateinit var purse: TextView
    private lateinit var whisper: TextView
    private lateinit var pause: Button
    private lateinit var satchel: List<Button>
    private lateinit var satchelColumn: LinearLayout
    private lateinit var banner: TextView
    private lateinit var endTitle: TextView
    private lateinit var endCoins: TextView
    private lateinit var endBar: Bar
    private lateinit var endText: TextView
    private lateinit var endPrize: ImageView
    private lateinit var next: Button

    private val roomy get() = Ui.roomy
    private val buttonDp get() = if (roomy) 68 else 52
    private val sp get() = if (roomy) 26f else 20f

    private var banked = 0
    /** How deep into the Everwild this outing is; 0 on the map. */
    private var deep = 0
    private var wildSeed = 0L
    private var wildSatchel = IntArray(4)
    private var wildHearts = HEARTS // the Everwild is played on one set, and gives one back after each maze
    private var fromMap = false // the wardrobe and the map each go back to where they were opened from

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        paintsEverything()
        Ui.load(this)
        window.attributes = window.attributes.apply { layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS }
        sounds = Sounds(assets)
        view = PlayView(this, Ui.atlas, sounds, ::showSatchel, ::onOver)
        title = buildTitle(); land = buildMap(); pauseCard = buildPause(); endCard = buildEnd()
        wardrobe = WardrobeView(this, progress, sounds, ::back) { view.wear(dressed()) }
        pause = button("", Look.PLUM, "pause", says = "Pause") { hold() }
        satchel = Special.entries.map { s -> button("", Look.PLUM, SPECIALS[s.ordinal], says = s.title, size = if (roomy) 22f else 16f) { if (!view.use(s)) sounds.no() } }
        satchelColumn = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            for (x in satchel) addView(x, LinearLayout.LayoutParams(dp(satchelW), dp(satchelH)).apply { topMargin = dp(5) })
        }
        banner = label(this, "", if (roomy) 30f else 21f, CREAM).apply { background = FrameDrawable("dark"); setPadding(dp(22), dp(10), dp(22), dp(11)); accessibilityLiveRegion = View.ACCESSIBILITY_LIVE_REGION_POLITE }
        setContentView(FrameLayout(this).apply {
            addView(view)
            addView(banner, FrameLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT, Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL).apply { bottomMargin = dp(if (roomy) 40 else 16) })
            addView(satchelColumn, FrameLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT, Gravity.BOTTOM or Gravity.END).apply { setMargins(0, 0, dp(10), dp(10)) })
            addView(pause, FrameLayout.LayoutParams(dp(buttonDp), dp(buttonDp), Gravity.TOP or Gravity.END).apply { setMargins(0, dp(10), dp(10), 0) })
            for (v in listOf(title, land, wardrobe)) addView(v, FrameLayout.LayoutParams(MATCH_PARENT, MATCH_PARENT))
            for (v in listOf(pauseCard, endCard)) addView(v, FrameLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT, Gravity.CENTER).apply { setMargins(dp(8), dp(6), dp(8), dp(6)) })
        })
        view.setOnApplyWindowInsetsListener { _, insets -> clearOfCamera(insets.displayCutout?.safeInsetLeft ?: 0, insets.displayCutout?.safeInsetRight ?: 0); insets }
        clearOfCamera(0, 0)
        showSound()
        home()
    }

    private val satchelW get() = if (roomy) 92 else 72
    private val satchelH get() = if (roomy) 72 else 52

    /** The maze goes behind a phone's camera hole, but nothing to read or press does. */
    private fun clearOfCamera(left: Int, right: Int) {
        title.setPadding(left, 0, right, 0)
        for (v in listOf(land.getChildAt(1), wardrobe)) (v.layoutParams as FrameLayout.LayoutParams).run { leftMargin = left; rightMargin = right; v.layoutParams = this }
        for (v in listOf(pause, satchelColumn)) (v.layoutParams as FrameLayout.LayoutParams).run { rightMargin = dp(10) + right; v.layoutParams = this }
        view.leftPx = left + dp(20); view.rightPx = right + dp(satchelW + 16); view.hudLeft = left + dp(10); view.hudTop = dp(10); view.again()
    }

    private fun dressed() = Dress(Ui.atlas, progress::worn)

    // ---- Cards

    private fun button(label: String, look: Look, icon: String? = null, says: String = label, size: Float = sp, iconK: Int = if (label.isEmpty()) Ui.big else Ui.k, onClick: () -> Unit) =
        pixelButton(this, label, look, icon, says, size, iconK) { sounds.tap(); onClick() }

    private fun buildTitle(): View {
        play = button("Play", Look.GOLD, "play", size = if (roomy) 40f else 30f, iconK = Ui.k * 3 / 2) { start(progress.world) }
        play.setPadding(dp(if (roomy) 40 else 28), 0, dp(if (roomy) 46 else 32), Ui.k * 3)
        sound = button("", Look.PLUM, "sound") { nextSound() }
        val side = if (roomy) 92 else 70
        val row = LinearLayout(this).apply {
            gravity = Gravity.CENTER
            addView(button("", Look.PLUM, "map", says = "Map", iconK = Ui.k * 3 / 2) { openMap() }, LinearLayout.LayoutParams(dp(side), dp(side)))
            addView(play, LinearLayout.LayoutParams(WRAP_CONTENT, dp(if (roomy) 112 else 84)).apply { setMargins(dp(16), 0, dp(16), 0) })
            addView(button("", Look.PLUM, "hanger", says = "Wardrobe", iconK = Ui.k * 3 / 2) { fromMap = false; openWardrobe() }, LinearLayout.LayoutParams(dp(side), dp(side)))
        }
        val d = resources.displayMetrics
        val logoK = (minOf(d.widthPixels * 0.72f / 269, d.heightPixels * 0.30f / 49)).toInt().coerceAtLeast(1)
        return FrameLayout(this).apply {
            setBackgroundColor(0x33140A2E)
            isClickable = true
            addView(ImageView(context).apply { setImageDrawable(SpriteDrawable(Ui.atlas["logo"], logoK)); contentDescription = "Tanglewick" }, FrameLayout.LayoutParams(269 * logoK, 49 * logoK, Gravity.TOP or Gravity.CENTER_HORIZONTAL).apply { topMargin = (d.heightPixels * 0.19f).toInt() })
            addView(row, FrameLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT, Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL).apply { bottomMargin = (d.heightPixels * 0.13f).toInt() })
            addView(button("Exit", Look.PLUM, "exit", says = "Exit to Toybox") { exitToToybox() }, FrameLayout.LayoutParams(WRAP_CONTENT, dp(buttonDp), Gravity.TOP or Gravity.START).apply { setMargins(dp(10), dp(10), 0, 0) })
            addView(sound, FrameLayout.LayoutParams(dp(buttonDp), dp(buttonDp), Gravity.TOP or Gravity.END).apply { setMargins(0, dp(10), dp(10), 0) })
        }
    }

    private fun buildMap(): FrameLayout {
        map = MapView(this) { w -> sounds.tap(); if (progress.open(w)) start(w) else whisper(map.why(w)) }
        purse = label(this, "", sp, CREAM).apply { setCompoundDrawables(SpriteDrawable(Ui.atlas["coin0"]), null, null, null); compoundDrawablePadding = dp(6); background = FrameDrawable("dark"); setPadding(dp(14), 0, dp(16), 0) }
        whisper = label(this, "", if (roomy) 24f else 17f, CREAM).apply { background = FrameDrawable("dark"); setPadding(dp(18), dp(10), dp(18), dp(10)) }
        wild = button("Everwild", Look.GREEN, "endless") { if (progress.wildOpen) enterWild() else whisper("Clear all of ${World.GREENHOLLOW.title} first.") }
        return FrameLayout(this).apply {
            isClickable = true
            addView(map, FrameLayout.LayoutParams(MATCH_PARENT, MATCH_PARENT))
            addView(FrameLayout(context).apply {
                addView(button("Back", Look.PLUM, "back") { home() }, FrameLayout.LayoutParams(WRAP_CONTENT, dp(buttonDp), Gravity.TOP or Gravity.START).apply { setMargins(dp(10), dp(10), 0, 0) })
                addView(LinearLayout(context).apply {
                    gravity = Gravity.CENTER_VERTICAL
                    addView(purse, LinearLayout.LayoutParams(WRAP_CONTENT, dp(buttonDp - 6)).apply { marginEnd = dp(8) })
                    addView(button("", Look.PLUM, "hanger", says = "Wardrobe") { fromMap = true; openWardrobe() }, LinearLayout.LayoutParams(dp(buttonDp), dp(buttonDp)))
                }, FrameLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT, Gravity.TOP or Gravity.END).apply { setMargins(0, dp(10), dp(10), 0) })
                addView(wild, FrameLayout.LayoutParams(WRAP_CONTENT, dp(buttonDp), Gravity.BOTTOM or Gravity.END).apply { setMargins(0, 0, dp(10), dp(10)) })
                addView(whisper, FrameLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT, Gravity.BOTTOM or Gravity.START).apply { setMargins(dp(10), 0, 0, dp(10)) })
            }, FrameLayout.LayoutParams(MATCH_PARENT, MATCH_PARENT))
        }
    }

    private fun buildPause() = card(
        label(this, "Paused", if (roomy) 44f else 32f),
        row(button("Carry on", Look.GOLD, "play") { carryOn() }),
        row(button("Again", Look.PLUM, "again") { leaveRun(); again() }, button("Map", Look.PLUM, "map") { leaveRun(); openMap() }, button("Home", Look.PLUM, "home") { leaveRun(); home() }),
    )

    private fun buildEnd(): View {
        endTitle = label(this, "", if (roomy) 44f else 30f)
        endCoins = label(this, "", if (roomy) 32f else 23f).apply { setCompoundDrawables(SpriteDrawable(Ui.atlas["coin0"]), null, null, null); compoundDrawablePadding = dp(6) }
        endBar = Bar(this)
        endPrize = ImageView(this)
        endText = label(this, "", if (roomy) 24f else 17f).apply { setLineSpacing(dp(3).toFloat(), 1f) }
        next = button("Next", Look.GOLD, "next") { again() }
        return card(endTitle, LinearLayout(this).apply { gravity = Gravity.CENTER; addView(endCoins) }, endBar, endPrize, endText, row(
            next,
            button("", Look.PLUM, "map", says = "Map") { openMap() },
            button("", Look.PLUM, "hanger", says = "Wardrobe") { fromMap = true; openWardrobe() },
            button("", Look.PLUM, "home", says = "Home") { home() },
        ))
    }

    private fun row(vararg buttons: Button) = LinearLayout(this).apply {
        gravity = Gravity.CENTER
        for (b in buttons) addView(b, LinearLayout.LayoutParams(if (b.text.isEmpty()) dp(buttonDp) else WRAP_CONTENT, dp(buttonDp)).apply { setMargins(dp(5), dp(6), dp(5), dp(4)) })
    }

    /** A sheet of parchment. Scrolls if a small screen can't fit it. */
    private fun card(vararg parts: View) = ScrollView(this).apply {
        background = FrameDrawable("parchment", Ui.k * 3 / 2)
        isVerticalScrollBarEnabled = false; isClickable = true
        addView(LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER_HORIZONTAL
            setPadding(dp(30), dp(18), dp(30), dp(16))
            for (p in parts) addView(p, LinearLayout.LayoutParams(if (p is Bar) WRAP_CONTENT else MATCH_PARENT, if (p is Bar) dp(if (roomy) 40 else 30) else if (p is ImageView) dp(if (roomy) 96 else 64) else WRAP_CONTENT).apply { setMargins(0, dp(3), 0, dp(3)) })
        }, FrameLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT))
    }

    // ---- Filling them in

    private val hush = Runnable { banner.animate().alpha(0f).setDuration(250).withEndAction { banner.visibility = View.GONE } }
    private fun tell(s: String, ms: Long = 3000) {
        banner.removeCallbacks(hush); banner.animate().cancel()
        banner.text = s; banner.alpha = 1f; banner.visibility = View.VISIBLE
        banner.postDelayed(hush, ms)
    }
    private fun quiet() { banner.removeCallbacks(hush); banner.animate().cancel(); banner.visibility = View.GONE }

    private val unwhisper = Runnable { whisper.visibility = View.GONE }
    private fun whisper(s: String) { whisper.text = s; whisper.visibility = View.VISIBLE; whisper.removeCallbacks(unwhisper); whisper.postDelayed(unwhisper, 3500) }

    private fun showSatchel(r: Run) {
        satchel.forEachIndexed { i, b ->
            val n = r.satchel[i]
            b.visibility = if (n > 0) View.VISIBLE else View.INVISIBLE // each keeps its own place
            if (n > 0) { b.text = "$n"; b.dress(Look.PLUM, SPECIALS[i], Ui.big); b.setPadding(dp(if (roomy) 16 else 12), 0, dp(8), Ui.k * 3); b.contentDescription = "${Special.entries[i].title}, $n" }
        }
        if (r.time > 0 && r.satchel.any { it > 0 } && !progress.told("satchel")) tell("Tap it to use it!")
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
        sound.dress(Look.PLUM, if (progress.muted) "silent" else if (progress.noMusic) "sound" else "music")
        sound.contentDescription = if (progress.muted) "Turn sound and music on" else if (progress.noMusic) "Turn sound off" else "Turn music off"
    }

    private fun show(card: View?) {
        for (v in listOf(title, land, wardrobe, pauseCard, endCard)) v.showIf(v === card)
        for (v in listOf(pause, satchelColumn)) v.showIf(card == null)
        view.keepScreenOn = card == null // a thumb can rest a long time
        if (card != null) quiet()
        backListener.listen(card !== title)
        if (card !== land) map.leave()
        wardrobe.awake(card === wardrobe)
        if (card === land || card === wardrobe) view.sleep() else view.wake() // they cover it
    }

    // ---- What the buttons do

    private fun home() {
        view.wear(dressed())
        val w = progress.world
        play.text = if (progress.cleared(w) == 0 && w.ordinal == 0) "Play" else "${w.title} ${progress.percent(w)}%"
        play.textSize = TALLER * if (play.text.length > 5) sp else if (roomy) 40f else 30f
        play.contentDescription = "Play ${w.title}"
        view.scene.teach = false
        view.show { Run(Level(w, Twist.NONE, Random.nextLong(1L shl 40), 0.2f), startHearts = HEARTS_MOST) }
        music.play("home")
        show(title)
    }

    private fun openMap() {
        map.show(progress); purse.text = "${progress.coins}"; whisper.visibility = View.GONE
        wild.dress(if (progress.wildOpen) Look.GREEN else Look.GREY, if (progress.wildOpen) "endless" else "lock")
        wild.text = if (progress.wildBest > 0) "Everwild: ${progress.wildBest}" else "Everwild"; wild.contentDescription = wild.text
        music.play("home")
        show(land)
    }

    private fun openWardrobe() { wardrobe.open(); show(wardrobe) }

    private fun start(w: World) {
        deep = 0; progress.world = w; world = w
        val level = progress.next(w)
        begin(Run(level, progress.satchel, heartsAfter(progress.losses(w)).coerceAtMost(HEARTS_MOST)))
        val first = w.ordinal == 0 && !progress.told("walk")
        view.scene.teach = w.ordinal == 0 && progress.cleared(w) == 0
        when {
            first -> tell("Drag to walk. Find the runes!", 5000)
            level.warden -> tell(level.twist.title, 2500)
            !progress.told("world_${w.name}") -> tell(w.hint, 4500)
            level.twist != Twist.NONE -> tell(level.twist.title, 2500)
        }
    }
    private var world = World.GREENHOLLOW

    private fun enterWild() { view.scene.teach = false; deep = 1; wildSeed = Random.nextLong(1L shl 40); wildSatchel = IntArray(4); wildHearts = HEARTS; wildMaze() }
    private fun wildMaze() {
        val level = wildLevel(wildSeed, deep, progress.openWorlds)
        begin(Run(level, wildSatchel, wildHearts))
        tell("Everwild $deep" + if (level.twist != Twist.NONE) ": ${level.twist.title}" else "", 2500)
    }

    private fun begin(r: Run) {
        banked = 0; view.wear(dressed()); quiet()
        show(null); view.start(r); showSatchel(r)
        music.play(if (r.level.warden) "warden" else r.level.world.name.lowercase())
    }

    /** The next maze, or the same one after losing it. */
    private fun again() {
        if (deep > 0) { if (view.run?.cleared == true) deep++ else { deep = 1; wildSeed = Random.nextLong(1L shl 40); wildSatchel = IntArray(4); wildHearts = HEARTS }; wildMaze() }
        else start(world)
    }

    /** Stops a live run and shows how to carry on. Does nothing on the other screens. */
    private fun hold() {
        if (pause.visibility != View.VISIBLE || view.run?.over == true) return
        view.letGo(); view.held = true; bank()
        show(pauseCard)
    }

    private fun carryOn() { show(null); view.run?.let(::showSatchel); view.carryOn() }
    private fun bank() { val r = view.run ?: return; progress.bank(r.coins - banked); banked = r.coins }
    private fun leaveRun() = bank()

    private fun onOver(run: Run) {
        val level = run.level; val reward = progress.finish(run, banked)
        endTitle.text = when { run.cleared && level.warden -> "You outran the warden!"; run.cleared -> CHEERS[(level.seed % CHEERS.size).toInt()]; else -> "Nearly there!" }
        endCoins.text = "+${reward.coins}"
        endBar.showIf(deep == 0); if (deep == 0) endBar.show(level.world.title, reward.before, reward.after)
        val prize = reward.prize
        endPrize.showIf(prize != null); if (prize != null) endPrize.setImageDrawable(SpriteDrawable(pictureOf(prize), Ui.k * 2))
        endText.text = buildList {
            if (deep > 0) { if (run.cleared) { wildSatchel = run.satchel.copyOf(); wildHearts = maxOf(run.hearts, (run.hearts + 1).coerceAtMost(HEARTS)) }; add(if (run.cleared) "Maze $deep cleared." else "You reached maze $deep."); add(if (reward.best) "A new best!" else "Your best is ${progress.wildBest}.") }
            else if (!run.cleared) add(if (progress.losses(level.world) >= 2) "The orcs are getting tired." else "You keep the coins you found.")
            else if (!run.chest && reward.after < 95) add("Find the treasure chest for 1% more.")
            if (prize != null) add("You won: ${prize.title}!")
            reward.opened?.let { add("${it.title} is open!") }
            if (reward.wildOpened) add("The Everwild is open! Find it on the map.")
        }.joinToString("\n")
        endText.showIf(endText.text.isNotEmpty())
        if (reward.after >= 100 && reward.before < 100 && deep == 0) world = progress.world
        next.text = if (run.cleared) "Next" else "Try again"; next.contentDescription = next.text; next.dress(Look.GOLD, if (run.cleared) "next" else "again")
        show(endCard)
    }

    // ---- Android

    override fun onResume() { super.onResume(); if (land.visibility != View.VISIBLE && wardrobe.visibility != View.VISIBLE) view.wake(); sounds.resume(); music.resume() }

    override fun onPause() { hold(); view.sleep(); sounds.pause(); music.pause(); super.onPause() }

    override fun onDestroy() { view.sleep(); quiet(); whisper.removeCallbacks(unwhisper); sounds.release(); music.release(); super.onDestroy() }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) goFullscreen() else hold() // notification shade, a call, recents
    }

    override fun dispatchKeyEvent(e: KeyEvent): Boolean = (pause.visibility == View.VISIBLE && e.repeatCount == 0 && e.action != KeyEvent.ACTION_MULTIPLE && view.key(e.keyCode, e.action == KeyEvent.ACTION_DOWN)) || super.dispatchKeyEvent(e)

    /** Back pauses a run, then leaves it. On the first screen it's Android's own Back, which leaves the app. */
    private fun back() {
        when {
            pause.visibility == View.VISIBLE -> if (view.run?.over != true) hold()
            wardrobe.visibility == View.VISIBLE && fromMap -> openMap()
            pauseCard.visibility == View.VISIBLE -> { leaveRun(); home() }
            else -> home()
        }
    }

    @SuppressLint("GestureBackNavigation") // Android 12 and below only; backListener does the job after that
    @Deprecated("Android 13 and up use backListener instead")
    override fun onBackPressed() {
        @Suppress("DEPRECATION")
        if (title.visibility == View.VISIBLE) super.onBackPressed() else back()
    }

    private companion object {
        val SPECIALS = arrayOf("boots", "cloak", "pie", "bell")
        val CHEERS = listOf("Through the gate!", "Untangled!", "Quick feet!", "Well found!")
    }
}

/** How much of a world is clear, filling up from what it was. */
@SuppressLint("ViewConstructor")
private class Bar(context: android.content.Context) : View(context) {
    private var name = ""; private var from = 0; private var to = 0; private var since = 0L
    private val bed = Paint().apply { color = 0xFF3A2A4A.toInt() }; private val old = Paint().apply { color = 0xFF4FA04A.toInt() }; private val new = Paint().apply { color = 0xFFFFC83A.toInt() }
    private val mark = Paint().apply { color = Color.WHITE; alpha = 150 }
    private val text = Paint(Paint.ANTI_ALIAS_FLAG).apply { typeface = Ui.font; color = CREAM; textAlign = Paint.Align.CENTER; setShadowLayer(3f, 0f, 1f, INK) }
    fun show(world: String, a: Int, b: Int) { name = world; from = a; to = b; since = System.nanoTime(); contentDescription = "$world, $b percent"; invalidate() }
    override fun onMeasure(w: Int, h: Int) = setMeasuredDimension(resolveSize(context.dp(if (Ui.roomy) 460 else 340), w), MeasureSpec.getSize(h))
    override fun onDraw(c: Canvas) {
        val t = ((System.nanoTime() - since) / 1e9f - 0.3f).coerceIn(0f, 0.8f) / 0.8f; val k = Ui.k.toFloat(); val w = width - 2 * k; val h = height - 2 * k
        val now = from + (to - from) * t
        c.drawRect(0f, k, width.toFloat(), height - k, bed); c.drawRect(k, 0f, width - k, height.toFloat(), bed)
        c.drawRect(k, k, k + w * now / 100, k + h, new); c.drawRect(k, k, k + w * from / 100, k + h, old)
        if (from < OPENS_AT) c.drawRect(k + w * OPENS_AT / 100, k, 2 * k + w * OPENS_AT / 100, k + h, mark) // the next world opens here
        text.textSize = height * 0.72f; c.drawText("$name ${now.toInt()}%", width / 2f, height * 0.74f, text)
        if (t < 1f) postInvalidateOnAnimation()
    }
}
