package io.github.realmrlogan.hopstitch.screens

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
import io.github.realmrlogan.hopstitch.Fonts
import io.github.realmrlogan.hopstitch.Palette
import io.github.realmrlogan.hopstitch.felt
import io.github.realmrlogan.hopstitch.play.Blanket
import io.github.realmrlogan.hopstitch.play.EDGE
import io.github.realmrlogan.hopstitch.play.Fate
import io.github.realmrlogan.hopstitch.play.Ground
import io.github.realmrlogan.hopstitch.play.NOBODY
import io.github.realmrlogan.hopstitch.play.Phase
import io.github.realmrlogan.hopstitch.play.Run
import io.github.realmrlogan.hopstitch.play.START_ROW
import io.github.realmrlogan.hopstitch.play.Way
import io.github.realmrlogan.hopstitch.scene.woolOf
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.sin

private const val SWIPE_DP = 18f
private const val HOME_S = 2.0f       // to watch her get home before the card
private const val OUT_S = 1.5f
private const val BANNER_S = 1.8f
private const val WAY_DP = 460f       // the longest the way home is drawn
private const val BEHIND = 4          // rows back, before a Knit needs pointing at

/** Everything flat on top of the blanket: buttons, Knits, the way home and hints. Also where the finger taps and swipes. */
@SuppressLint("ViewConstructor") // only ever made in code
class HudView(c: Context, private val game: Game, private val sounds: Sounds, private val onBlanket: (Blanket) -> Unit, private val onOver: () -> Unit) : View(c) {
    private val d = resources.displayMetrics.density
    private val sketch = Sketch(d)
    private val chip = c.felt(Palette.CREAM, 24)
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    private val line = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE; strokeWidth = 3 * d; color = Palette.INK; strokeJoin = Paint.Join.ROUND; strokeCap = Paint.Cap.ROUND
    }
    private val text = Paint(Paint.ANTI_ALIAS_FLAG).apply { typeface = Fonts.display; textAlign = Paint.Align.CENTER }
    private val outline = Paint(text).apply { style = Paint.Style.STROKE; strokeJoin = Paint.Join.ROUND; color = Palette.INK }
    private val box = RectF()
    private val shape = Path()

    /** Debug read-out, or null for none. */
    var readOut: (() -> String)? = null
    /** The best score on the Long Blanket so far. */
    var best = 0

    private var seen: Run? = null
    private var over = false
    private var blanket: Blanket? = null
    private var sideways = false            // she has been hopped to a side since the game was opened
    private var buttons = -1
    private var buttonText = ""
    private var score = -1
    private var scoreText = ""

    // The finger that is down.
    private var fromX = 0f
    private var fromY = 0f
    private var used = false

    init { isFocusable = true; isFocusableInTouchMode = true }

    /** A tap hops ahead and a swipe hops its own way, as soon as it's clear which way that is. */
    @SuppressLint("ClickableViewAccessibility") // steering, not clicking
    override fun onTouchEvent(e: MotionEvent): Boolean {
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN -> { fromX = e.x; fromY = e.y; used = false }
            MotionEvent.ACTION_MOVE -> {
                val dx = e.x - fromX
                val dy = e.y - fromY
                if (!used && maxOf(abs(dx), abs(dy)) > SWIPE_DP * d) {
                    used = true
                    hop(if (abs(dx) > abs(dy)) (if (dx > 0) Way.RIGHT else Way.LEFT) else if (dy > 0) Way.BACK else Way.AHEAD)
                }
            }
            MotionEvent.ACTION_POINTER_DOWN -> hop(Way.AHEAD) // two thumbs, tapping in turn
            MotionEvent.ACTION_UP -> if (!used) hop(Way.AHEAD)
        }
        return true
    }

    /** For keyboards and TV remotes. */
    override fun onKeyDown(code: Int, e: KeyEvent): Boolean {
        val way = when (code) {
            KeyEvent.KEYCODE_DPAD_LEFT, KeyEvent.KEYCODE_A -> Way.LEFT
            KeyEvent.KEYCODE_DPAD_RIGHT, KeyEvent.KEYCODE_D -> Way.RIGHT
            KeyEvent.KEYCODE_DPAD_UP, KeyEvent.KEYCODE_W, KeyEvent.KEYCODE_SPACE, KeyEvent.KEYCODE_DPAD_CENTER -> Way.AHEAD
            KeyEvent.KEYCODE_DPAD_DOWN, KeyEvent.KEYCODE_S -> Way.BACK
            else -> return super.onKeyDown(code, e)
        }
        if (!synchronized(game) { game.live }) return super.onKeyDown(code, e)
        if (e.repeatCount == 0) hop(way)
        return true
    }

    private fun hop(way: Way) = synchronized(game) {
        if (!game.live) return@synchronized
        if (way.dx != 0) sideways = true
        game.run.hop(way)
    }

    override fun onDraw(c: Canvas) {
        synchronized(game) {
            val run = game.run
            if (run !== seen) { seen = run; over = false; blanket = null }
            if (game.playing) {
                val on = run.rows[run.purl.spot.row].blanket
                if (on != blanket) { blanket = on; post { onBlanket(on) } }
                sounds.play(game.heard)
                if (!over) draw(c, run)
                val wait = if (run.phase == Phase.HOME) HOME_S else OUT_S
                if ((run.phase == Phase.HOME || run.phase == Phase.OUT) && run.since > wait && !over) { over = true; post(onOver) }
            }
        }
        readOut?.let { write(c, it(), width - 150 * d, height - 12 * d, 14f, Palette.CREAM) }
        postInvalidateOnAnimation()
    }

    private fun draw(c: Canvas, run: Run) {
        val w = width.toFloat()
        val narrow = w < 560 * d
        val right = buttons(c, run)
        val journey = run.journey
        if (journey != null) {
            knits(c, run, right + 12 * d)
            val from = if (narrow) w * 0.12f else right + 174 * d
            way(c, run, from, minOf(from + WAY_DP * d, if (narrow) w * 0.88f else w - 100 * d), if (narrow) 96 * d else 38 * d)
        } else score(c, run, w / 2, if (narrow) 112 * d else 58 * d)
        behind(c, run)
        val middle = maxOf(height * 0.25f, 150 * d)
        when {
            game.countdown > 0f -> write(c, COUNT[ceil(game.countdown / BEAT_S).toInt().coerceIn(1, 3)], w / 2, height * 0.45f, 96f, Palette.SUNNY)
            run.phase == Phase.HOME -> write(c, "Home!", w / 2, middle, 60f, Palette.SUNNY)
            hint(c, run, w / 2) -> {}
            run.since < BANNER_S && run.furthest <= START_ROW && run.time < BANNER_S ->
                write(c, journey?.title ?: "The Long Blanket", w / 2, middle, 44f, Palette.CREAM, minOf(1f, (BANNER_S - run.time) * 3))
        }
    }

    /** Returns where it ends. */
    private fun buttons(c: Canvas, run: Run): Float {
        if (run.buttons != buttons) { buttons = run.buttons; buttonText = buttons.toString() }
        text.textSize = 28 * d
        val right = 72 * d + maxOf(20 * d, text.measureText(buttonText))
        chip.setBounds((12 * d).toInt(), (12 * d).toInt(), right.toInt(), (64 * d).toInt())
        chip.draw(c)
        sketch.button(c, 39 * d, 38 * d, 14 * d, Palette.SUNNY)
        text.color = Palette.INK
        c.drawText(buttonText, (58 * d + right - 8 * d) / 2, 38 * d - (text.ascent() + text.descent()) / 2, text)
        return right
    }

    /** The Knits of this journey: still lost, on the string, or tucked in. */
    private fun knits(c: Canvas, run: Run, left: Float) {
        chip.setBounds(left.toInt(), (12 * d).toInt(), (left + 142 * d).toInt(), (64 * d).toInt())
        chip.draw(c)
        for (i in run.knits.indices) {
            val k = run.knits[i]
            val x = left + (29 + 42 * i) * d
            val bob = if (k.fate == Fate.FOLLOWING) 3 * d * abs(sin(SystemClock.uptimeMillis() % 60_000 / 160f + i)) else 0f
            sketch.knit(c, x, 43 * d - bob, 13 * d, woolOf(k.number), k.fate == Fate.WAITING || k.fate == Fate.BOUNCING)
            if (k.fate == Fate.TUCKED) { // under a blanket
                box.set(x - 15 * d, 45 * d, x + 15 * d, 57 * d)
                fill.color = Palette.CHERRY
                c.drawRoundRect(box, 5 * d, 5 * d, fill)
            }
        }
    }

    /** A row of knitting that grows towards home. */
    private fun way(c: Canvas, run: Run, from: Float, to: Float, y: Float) {
        val f = (run.furthest - START_ROW).toFloat() / (run.lastRow - START_ROW)
        line.strokeWidth = 14 * d; line.color = Palette.INK
        c.drawLine(from, y, to, y, line)
        line.strokeWidth = 9 * d; line.color = Palette.CREAM
        c.drawLine(from, y, to, y, line)
        line.color = Palette.CHERRY
        c.drawLine(from, y, from + (to - from) * f, y, line)
        line.strokeWidth = 3 * d; line.color = Palette.INK
        shape.rewind() // a house at the end
        shape.moveTo(to - 14 * d, y - 2 * d); shape.lineTo(to, y - 17 * d); shape.lineTo(to + 14 * d, y - 2 * d)
        shape.lineTo(to + 10 * d, y - 2 * d); shape.lineTo(to + 10 * d, y + 13 * d); shape.lineTo(to - 10 * d, y + 13 * d); shape.lineTo(to - 10 * d, y - 2 * d); shape.close()
        fill.color = if (f >= 1f) Palette.SUNNY else Palette.CREAM
        c.drawPath(shape, fill)
        c.drawPath(shape, line)
    }

    private fun score(c: Canvas, run: Run, x: Float, y: Float) {
        if (run.score != score) { score = run.score; scoreText = score.toString() }
        write(c, scoreText, x, y, 52f, if (best in 1 until score) Palette.SUNNY else Palette.CREAM)
    }

    /** Points back at a Knit that's off the bottom of the screen. */
    private fun behind(c: Canvas, run: Run) {
        if (run.journey == null || run.phase != Phase.PLAYING) return
        for (i in run.knits.indices) {
            val k = run.knits[i]
            if (k.fate != Fate.WAITING || k.spot.row > run.purl.spot.row - BEHIND) continue
            val x = width * (0.5f + (k.x - run.purl.x) / (4f * EDGE)).coerceIn(0.12f, 0.88f)
            val y = height - 62 * d + 5 * d * sin(SystemClock.uptimeMillis() % 60_000 / 150f)
            fill.color = Palette.CREAM
            c.drawCircle(x, y - 6 * d, 30 * d, fill)
            shape.rewind()
            shape.moveTo(x - 14 * d, y + 20 * d); shape.lineTo(x + 14 * d, y + 20 * d); shape.lineTo(x, y + 40 * d); shape.close()
            c.drawPath(shape, fill)
            sketch.knit(c, x, y, 15 * d, woolOf(k.number), false)
        }
    }

    /** On the very first journey, shows what to do next. True if there is something to show. */
    private fun hint(c: Canvas, run: Run, x: Float): Boolean {
        if (run.journey?.index != 0 || run.phase != Phase.PLAYING) return false
        val s = run.purl.spot
        val y = height * 0.70f
        val knit = nextKnit(run)
        val side = when {
            sideways || !run.purl.resting -> 0
            run.nudged < 4f || (knit != NOBODY && knit.toFloat() != s.at) -> if (knit != NOBODY && knit < s.at || knit == NOBODY && s.at > 0) -1 else 1
            else -> 0
        }
        val beat = SystemClock.uptimeMillis() % 900 / 900f
        when {
            side != 0 -> { arrow(c, side, x, y, beat); write(c, "Swipe to hop sideways", x, y + 78 * d, 28f, Palette.CREAM) }
            run.furthest <= START_ROW + 1 -> { finger(c, x, y, beat); write(c, "Tap to hop", x, y + 78 * d, 28f, Palette.CREAM) }
            run.rows[s.row + 1].ground == Ground.ROAD && run.furthest == s.row && s.row < 6 -> write(c, "Wait for a gap, then hop!", x, y + 78 * d, 28f, Palette.CREAM)
            else -> return false
        }
        return true
    }

    /** The column of a Knit that waits on this row or the next two, or [NOBODY]. */
    private fun nextKnit(run: Run): Int {
        for (i in run.knits.indices) run.knits[i].let { if (it.fate == Fate.WAITING && it.spot.row - run.purl.spot.row in 0..2) return it.spot.at.toInt() }
        return NOBODY
    }

    /** A finger that taps, with a ring going out from it. */
    private fun finger(c: Canvas, x: Float, y: Float, beat: Float) {
        line.color = Palette.CREAM; line.strokeWidth = 5 * d; line.alpha = ((1f - beat) * 255).toInt()
        c.drawCircle(x, y, (16 + 34 * beat) * d, line)
        line.alpha = 255; line.color = Palette.INK; line.strokeWidth = 3 * d
        val r = (if (beat < 0.25f) 15 else 19) * d
        fill.color = Palette.SUNNY
        c.drawCircle(x, y, r, fill)
        c.drawCircle(x, y, r, line)
    }

    private fun arrow(c: Canvas, side: Int, x: Float, y: Float, beat: Float) {
        val s = 34 * d
        c.save()
        c.translate(x + side * (beat - 0.5f) * 60 * d, y)
        c.scale(side.toFloat(), 1f)
        shape.rewind()
        shape.moveTo(-s, -s * 0.3f); shape.lineTo(0f, -s * 0.3f); shape.lineTo(0f, -s * 0.8f); shape.lineTo(s, 0f)
        shape.lineTo(0f, s * 0.8f); shape.lineTo(0f, s * 0.3f); shape.lineTo(-s, s * 0.3f); shape.close()
        fill.color = Palette.SUNNY
        line.color = Palette.INK; line.strokeWidth = 3 * d
        c.drawPath(shape, fill)
        c.drawPath(shape, line)
        c.restore()
    }

    /** Outlined, so it reads over any blanket. [y] is the baseline. Shrinks to fit the screen. */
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

    private companion object { val COUNT = arrayOf("", "1", "2", "3") }
}
