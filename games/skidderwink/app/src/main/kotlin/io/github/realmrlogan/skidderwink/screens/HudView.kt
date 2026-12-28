package io.github.realmrlogan.skidderwink.screens

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.os.SystemClock
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.View
import io.github.realmrlogan.gamekit.starPath
import io.github.realmrlogan.skidderwink.Fonts
import io.github.realmrlogan.skidderwink.Palette
import io.github.realmrlogan.skidderwink.play.COUNT_S
import io.github.realmrlogan.skidderwink.play.Car
import io.github.realmrlogan.skidderwink.play.Happening
import io.github.realmrlogan.skidderwink.play.Race
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.sin

private const val OVER_S = 1.8f       // to watch the winner before the card
private const val BANNER_S = 1.4f
private const val PAD_DP = 58f        // the radius of a player's pad
private const val FROM = 135f         // where the gauge round a pad begins, and how far round it goes
private const val ROUND = 270f
private const val WINDS = 0.72f       // of the grip: from here on a zip winds up, as in Car.kt
private const val FULL = 1.3f         // of the grip: the end of the gauge

val PLACES = arrayOf("", "1st", "2nd", "3rd", "4th")

/** Everything flat on top of a race: places, laps, lights, hints, and a pad for each player. Also where fingers hold and let go. */
@SuppressLint("ViewConstructor") // only ever made in code
class HudView(c: Context, private val game: Game, private val sounds: Sounds, private val onOver: () -> Unit) : View(c) {
    private val d = resources.displayMetrics.density
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    private val line = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND }
    private val text = Paint(Paint.ANTI_ALIAS_FLAG).apply { typeface = Fonts.display; textAlign = Paint.Align.CENTER }
    private val outline = Paint(text).apply { style = Paint.Style.STROKE; strokeJoin = Paint.Join.ROUND; color = Palette.INK }
    private val box = RectF()
    private val shape = Path()

    /** Debug read-out, or null for none. */
    var readOut: (() -> String)? = null

    private var seen: Race? = null
    private var over = 0f
    private var told = false
    private var lap = -1
    private var lapText = ""
    private val order = IntArray(4)
    private val places = IntArray(4)
    private val held = BooleanArray(2)

    // One banner at a time.
    private var banner = ""
    private var bannerColor = 0
    private var bannerAt = 0L
    private var hinted = 0                  // how far the very first race's hints are
    private var last = 0L

    init { isFocusable = true; isFocusableInTouchMode = true }

    // ---- Fingers

    /** A finger anywhere holds. With two players, each has their own half of the screen. */
    @SuppressLint("ClickableViewAccessibility") // steering, not clicking
    override fun onTouchEvent(e: MotionEvent): Boolean {
        held.fill(false)
        val up = when (e.actionMasked) { MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> return true.also { tell() }; MotionEvent.ACTION_POINTER_UP -> e.actionIndex; else -> -1 }
        for (i in 0 until e.pointerCount) if (i != up) held[if (game.people == 2 && e.getX(i) > width / 2f) 1 else 0] = true
        tell()
        return true
    }

    private fun tell() = synchronized(game) { for (i in 0 until game.people) game.hold(i, held[i]) }

    /** For keyboards and TV remotes. */
    override fun onKeyDown(code: Int, e: KeyEvent) = key(code, true) || super.onKeyDown(code, e)
    override fun onKeyUp(code: Int, e: KeyEvent) = key(code, false) || super.onKeyUp(code, e)

    private fun key(code: Int, on: Boolean): Boolean {
        val player = when (code) {
            KeyEvent.KEYCODE_SPACE, KeyEvent.KEYCODE_A, KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_DPAD_UP, KeyEvent.KEYCODE_BUTTON_A -> 0
            KeyEvent.KEYCODE_ENTER, KeyEvent.KEYCODE_L -> if (synchronized(game) { game.people } == 2) 1 else 0
            else -> return false
        }
        if (!synchronized(game) { game.live }) return false
        held[player] = on
        tell()
        return true
    }

    // ---- Drawing

    override fun onDraw(c: Canvas) {
        val now = SystemClock.uptimeMillis(); val dt = if (last == 0L) 0f else minOf(100L, now - last) / 1000f; last = now
        synchronized(game) {
            val race = game.race
            if (game.playing) {
                if (race !== seen) { seen = race; over = 0f; told = false; lap = -1; banner = ""; held.fill(false) }
                listen(race)
                for (i in 0 until game.people) sounds.drive(i, race.cars[i], game.live && race.running && !told)
                if (!told) draw(c, race)
                if (race.over && game.live) { over += dt; if (over > OVER_S && !told) { told = true; sounds.still(); post(onOver) } }
            }
        }
        readOut?.let { write(c, it(), 90 * d, height - 12 * d, 14f, Palette.CREAM) }
        postInvalidateOnAnimation()
    }

    private fun listen(race: Race) {
        for (i in game.heard.indices) {
            val n = game.heard[i]
            if (n.car < 0) { if (n.what == Happening.GO) say("Go!", Palette.SUNNY); continue }
            if (n.car >= game.people) continue
            if (game.people == 1) when (n.what) {
                Happening.LAST_LAP -> say("Last lap!", Palette.CREAM)
                Happening.ZIP -> { if (game.event.index == 0) say("Zip!", Palette.SUNNY); if (hinted == 2) hinted = 3 } // there is one after most bends
                Happening.FLY -> say("Too fast!", Palette.CREAM)
                else -> {}
            }
            if (n.what == Happening.WIN || n.what == Happening.FINISH) say(if (game.people == 1) PLACES[race.place(race.cars[0])] else "Finish!", Palette.SUNNY)
        }
        sounds.play(game.heard, game.people)
    }

    private fun say(s: String, color: Int) { banner = s; bannerColor = color; bannerAt = SystemClock.uptimeMillis() }

    private fun draw(c: Canvas, race: Race) {
        val w = width.toFloat(); val h = height.toFloat(); val roomy = minOf(w, h) > 560 * d
        rank(race)
        laps(c, race)
        row(c, race, w / 2, 38 * d)
        val r = (if (roomy) PAD_DP * 1.25f else PAD_DP) * d
        if (game.people == 1) pad(c, race, 0, w - r - 26 * d, h - r - 26 * d, r)
        else { pad(c, race, 0, r + 26 * d, h - r - 26 * d, r); pad(c, race, 1, w - r - 26 * d, h - r - 26 * d, r) }
        val middle = maxOf(h * 0.30f, 120 * d)
        val age = (SystemClock.uptimeMillis() - bannerAt) / 1000f
        when {
            game.paused -> {}
            game.countdown > 0f -> write(c, COUNT[ceil(game.countdown / BEAT_S).toInt().coerceIn(1, 3)], w / 2, h * 0.5f, 96f, Palette.SUNNY)
            !race.running -> lights(c, race, w / 2, middle, if (roomy) 34 * d else 24 * d)
            banner.isNotEmpty() && (age < BANNER_S || race.over) -> write(c, banner, w / 2, middle, (if (roomy) 72f else 52f) * minOf(1f, 0.6f + age * 4), bannerColor, if (race.over) 1f else minOf(1f, (BANNER_S - age) * 4))
        }
        if (game.people == 1 && game.event.index == 0) hint(c, race, w / 2, h * 0.62f)
    }

    /** Sorts the cars by their places, without making any garbage. */
    private fun rank(race: Race) {
        for (i in race.cars.indices) { places[i] = race.place(race.cars[i]); order[places[i] - 1] = i }
    }

    private fun laps(c: Canvas, race: Race) {
        val car = race.cars[0]; val n = minOf(car.laps, car.lap + 1)
        if (n != lap) { lap = n; lapText = "Lap $n of ${car.laps}" }
        text.textSize = 24 * d
        plate(c, 12 * d, 12 * d, text.measureText(lapText) + 36 * d, 52 * d)
        put(c, lapText, 12 * d + (text.measureText(lapText) + 36 * d) / 2, 38 * d, Palette.INK)
    }

    private fun plate(c: Canvas, x: Float, y: Float, w: Float, h: Float) {
        box.set(x, y, x + w, y + h)
        fill.color = Palette.CREAM
        c.drawRoundRect(box, h / 2, h / 2, fill)
    }

    /** The cars as counters, the leader first. A player's is larger. */
    private fun row(c: Canvas, race: Race, x: Float, y: Float) {
        val n = race.cars.size; val gap = 34 * d
        val narrow = width < 480 * d
        val from = if (narrow) 12 * d + 14 * d else x - gap * (n - 1) / 2; val at = if (narrow) 88 * d else y
        for (k in 0 until n) {
            val i = order[k]; val mine = i < game.people; val r = (if (mine) 14 else 9) * d; val px = from + k * gap
            fill.color = Palette.CREAM; c.drawCircle(px, at, r + 3 * d, fill)
            fill.color = game.rides[i].coat.first or OPAQUE; c.drawCircle(px, at, r, fill)
        }
    }

    /** Three lamps that go on one by one, and out when the race starts. */
    private fun lights(c: Canvas, race: Race, x: Float, y: Float, r: Float) {
        val lit = ((race.time + COUNT_S) / COUNT_S * 3).toInt()
        fill.color = Palette.INK
        box.set(x - r * 4f, y - r * 1.4f, x + r * 4f, y + r * 1.4f); c.drawRoundRect(box, r * 1.4f, r * 1.4f, fill)
        for (k in 0..2) { fill.color = if (k <= lit) LAMP else DULL; c.drawCircle(x + (k - 1) * r * 2.5f, y, r, fill) }
    }

    /** Where a thumb can rest. Round it, a gauge shows how much of its grip the car uses: a zip winds up in the yellow, and in the red it slides. */
    private fun pad(c: Canvas, race: Race, player: Int, x: Float, y: Float, r: Float) {
        val car = race.cars[player]; val on = car.holding && car.done < 0f; val coat = game.rides[player].coat.first or OPAQUE
        line.strokeWidth = 13 * d; box.set(x - r, y - r, x + r, y + r)
        line.color = Palette.INK; c.drawArc(box, FROM, ROUND, false, line)
        line.strokeWidth = 7 * d
        val load = minOf(1f, car.load / FULL)
        if (car.zip > 0f) { line.color = Palette.SUNNY; c.drawArc(box, FROM, ROUND, false, line) }
        else if (load > 0.02f) { line.color = if (car.load > 1f) Palette.RED else if (car.load > WINDS) Palette.SUNNY else MINT; c.drawArc(box, FROM, ROUND * load, false, line) }
        val inside = r - 14 * d
        fill.color = Palette.INK; c.drawCircle(x, y + 4 * d, inside, fill)
        val drop = if (on) 4 * d else 0f
        fill.color = coat; c.drawCircle(x, y + drop, inside, fill)
        fill.color = GLEAM; c.drawCircle(x, y + drop - inside * 0.12f, inside * 0.80f, fill)
        fill.color = coat; c.drawCircle(x, y + drop, inside * 0.76f, fill)
        starry(car, c, x, y + drop, inside)
        text.textSize = inside * 0.62f
        write(c, PLACES[places[player]], x, y + drop - (text.ascent() + text.descent()) / 2, text.textSize / d, Palette.CREAM)
    }

    /** A star over the pad once a zip has been wound up. */
    private fun starry(car: Car, c: Canvas, x: Float, y: Float, r: Float) {
        val much = if (car.zip > 0f) 1f else minOf(1f, car.wound / 0.3f)
        if (much < 0.1f) return
        fill.color = if (much >= 1f) Palette.SUNNY else PALE
        c.drawPath(starPath(shape, x, y - r * 1.55f, r * 0.42f * much), fill)
    }

    /** On the very first race, what to do and when. */
    private fun hint(c: Canvas, race: Race, x: Float, y: Float) {
        val car = race.cars[0]
        if (!race.running || car.done >= 0f || !car.ready || race.time > 30f && hinted >= 2) return
        val tight = car.limit(car.speed * car.speed / 42f + 0.5f) < car.speed * 1.02f
        val s = when {
            hinted == 0 -> { if (car.gone > 7f) hinted = 1; "Hold to go" }
            tight && hinted < 3 -> { if (hinted == 1 && car.gone > car.track.whole) hinted = 2; "Let go for the bend" }
            else -> return
        }
        val beat = abs(sin(SystemClock.uptimeMillis() % 60_000 / 260f))
        write(c, s, x, y + 5 * d * beat, 36f, Palette.CREAM)
    }

    private fun put(c: Canvas, s: String, x: Float, y: Float, color: Int) { text.color = color; c.drawText(s, x, y - (text.ascent() + text.descent()) / 2, text) }

    /** Outlined, so it reads over anything. [y] is the baseline. Shrinks to fit the screen. */
    private fun write(c: Canvas, s: String, x: Float, y: Float, sizeDp: Float, color: Int, alpha: Float = 1f) {
        text.textSize = sizeDp * d
        val wide = text.measureText(s)
        if (wide > width * 0.94f) text.textSize *= width * 0.94f / wide
        outline.textSize = text.textSize
        outline.strokeWidth = maxOf(4 * d, text.textSize * 0.16f)
        outline.alpha = (alpha * 255).toInt()
        text.color = color
        text.alpha = (alpha * 255).toInt()
        c.drawText(s, x, y, outline)
        c.drawText(s, x, y, text)
        text.alpha = 255
    }

    private companion object {
        val COUNT = arrayOf("", "1", "2", "3")
        const val OPAQUE = 0xFF shl 24
        const val MINT = 0xFF8FE0C0.toInt()
        const val LAMP = 0xFFFF5A46.toInt()
        const val DULL = 0xFF5A4650.toInt()
        const val GLEAM = 0x33FFFFFF
        const val PALE = 0x99FFF4DC.toInt()
    }
}
