package io.github.realmrlogan.scamper.screens

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.View
import io.github.realmrlogan.scamper.Fonts
import io.github.realmrlogan.scamper.Palette
import io.github.realmrlogan.scamper.play.HEARTS
import io.github.realmrlogan.scamper.play.MAGNET_S
import io.github.realmrlogan.scamper.play.Phase
import io.github.realmrlogan.scamper.play.Run
import io.github.realmrlogan.scamper.play.Zone
import kotlin.math.ceil
import kotlin.math.sin

private const val SWIPE_DP = 22f
private const val END_S = 1.6f        // to watch the cheer, or the tumble, before the card
private const val HINT_ROWS = 6       // the first trail shows its first moves
private const val HINT_S = 2.2f
private const val BANNER_S = 1.8f

/** Everything flat on top of the trail: coins, hearts, the way to the flag and hints. Also where the finger swipes. */
@SuppressLint("ViewConstructor") // only ever made in code
class HudView(c: Context, private val game: Game, private val sounds: Sounds, private val onZone: (Zone) -> Unit, private val onOver: () -> Unit) : View(c) {
    private val d = resources.displayMetrics.density
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    private val line = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE; strokeWidth = 3 * d; color = Palette.INK; strokeJoin = Paint.Join.ROUND; strokeCap = Paint.Cap.ROUND
    }
    private val text = Paint(Paint.ANTI_ALIAS_FLAG).apply { typeface = Fonts.display; textAlign = Paint.Align.CENTER }
    private val outline = Paint(text).apply { style = Paint.Style.STROKE; strokeJoin = Paint.Join.ROUND; color = Palette.INK }
    private val box = RectF()
    private val shape = Path()
    private val swipes = Swipes(SWIPE_DP * d)

    /** Debug read-out, or null for none. */
    var readOut: (() -> String)? = null

    private var seen: Run? = null
    private var toldOver = false
    private var zone: Zone? = null
    private var coins = -1
    private var coinText = ""
    private var metres = -1
    private var metreText = ""

    init { isFocusable = true; isFocusableInTouchMode = true }

    @SuppressLint("ClickableViewAccessibility") // steering, not clicking
    override fun onTouchEvent(e: MotionEvent): Boolean {
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN -> { swipes.down(e.x, e.y); hold(true) }
            MotionEvent.ACTION_MOVE -> {
                for (i in 0 until e.historySize) swipes.move(e.getHistoricalX(i), e.getHistoricalY(i))?.let(::steer)
                swipes.move(e.x, e.y)?.let(::steer)
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> hold(false)
        }
        return true
    }

    /** For keyboards and TV remotes. */
    override fun onKeyDown(code: Int, e: KeyEvent): Boolean {
        val way = when (code) {
            KeyEvent.KEYCODE_DPAD_LEFT -> Swipe.LEFT
            KeyEvent.KEYCODE_DPAD_RIGHT -> Swipe.RIGHT
            KeyEvent.KEYCODE_DPAD_UP -> Swipe.UP
            KeyEvent.KEYCODE_DPAD_DOWN -> Swipe.DOWN
            else -> return super.onKeyDown(code, e)
        }
        if (!synchronized(game) { game.live }) return super.onKeyDown(code, e)
        if (e.repeatCount == 0) { hold(true); steer(way) }
        return true
    }

    override fun onKeyUp(code: Int, e: KeyEvent): Boolean { hold(false); return super.onKeyUp(code, e) }

    private fun hold(on: Boolean) = synchronized(game) { game.run.holding = on }

    private fun steer(way: Swipe) = synchronized(game) {
        if (!game.live) return@synchronized
        when (way) {
            Swipe.LEFT -> game.run.turn(-1)
            Swipe.RIGHT -> game.run.turn(1)
            Swipe.UP -> game.run.jump()
            Swipe.DOWN -> game.run.duck()
        }
    }

    override fun onDraw(c: Canvas) {
        synchronized(game) {
            val run = game.run
            if (run !== seen) { seen = run; toldOver = false; zone = null }
            if (game.playing) {
                if (run.zone != zone) run.zone.let { zone = it; post { onZone(it) } }
                sounds.play(run.events)
                draw(c, run)
                if (run.phase != Phase.RUNNING && run.sinceEnd > END_S && !toldOver) { toldOver = true; post(onOver) }
            }
        }
        readOut?.let { write(c, it(), width - 70 * d, height - 12 * d, 14f, Palette.CREAM) }
        postInvalidateOnAnimation()
    }

    private fun draw(c: Canvas, run: Run) {
        val w = width.toFloat()
        val narrow = w < 560 * d
        if (toldOver) return
        coins(c, run)
        hearts(c, run, w - 74 * d)
        if (run.route.trail != null) way(c, run, if (narrow) w * 0.12f else w * 0.3f, if (narrow) w * 0.88f else w * 0.68f, if (narrow) 88 * d else 36 * d)
        else metres(c, run, w / 2, if (narrow) 100 * d else 48 * d)
        powers(c, run, w / 2)
        val middle = maxOf(height * 0.24f, 140 * d)
        val time = run.distance / run.speed
        when {
            game.countdown > 0f -> write(c, ceil(game.countdown / BEAT_S).toInt().toString(), w / 2, height * 0.45f, 96f, Palette.ORANGE)
            run.phase == Phase.FINISHED -> write(c, "You made it!", w / 2, middle, 48f, Palette.ORANGE)
            run.phase == Phase.OUT -> write(c, "Oof!", w / 2, middle, 48f, Palette.ORANGE)
            !hint(c, run, w / 2) && time < BANNER_S -> write(c, run.route.trail?.title ?: "Wild Run", w / 2, middle, 44f, Palette.CREAM, minOf(1f, (BANNER_S - time) * 3))
        }
    }

    private fun coins(c: Canvas, run: Run) {
        if (run.coins != coins) { coins = run.coins; coinText = coins.toString() }
        text.textSize = 28 * d
        box.set(14 * d, 14 * d, 74 * d + maxOf(24 * d, text.measureText(coinText)), 60 * d)
        panel(c)
        coin(c, 40 * d, 37 * d, 15 * d)
        text.color = Palette.INK
        c.drawText(coinText, (60 * d + box.right - 8 * d) / 2, 37 * d - (text.ascent() + text.descent()) / 2, text)
    }

    private fun panel(c: Canvas) {
        shape.rewind()
        val r = 20 * d; val s = 7 * d
        shape.addRoundRect(box, floatArrayOf(r, r, s, s, r, r, s, s), Path.Direction.CW)
        fill.color = Palette.CREAM
        c.drawPath(shape, fill)
        c.drawPath(shape, line)
    }

    private fun coin(c: Canvas, x: Float, y: Float, r: Float) {
        fill.color = Palette.COIN
        c.drawCircle(x, y, r, fill)
        c.drawCircle(x, y, r, line)
        fill.color = Palette.INK
        c.drawCircle(x, y + r * 0.22f, r * 0.3f, fill)
        for (i in -1..1) c.drawCircle(x + i * r * 0.42f, y - r * (if (i == 0) 0.4f else 0.18f), r * 0.15f, fill)
    }

    private fun hearts(c: Canvas, run: Run, right: Float) {
        for (i in 0 until HEARTS) {
            val x = right - (HEARTS - i) * 40 * d + 10 * d
            val full = i < run.hearts
            val beat = if (full && i == run.hearts - 1 && run.hearts == 1) 1f + 0.12f * sin(System.currentTimeMillis() % 100_000 / 90f) else 1f
            heart(x, 38 * d, 17 * d * beat)
            fill.color = if (full) Palette.HEART else 0x8CFFF4D6.toInt()
            c.drawPath(shape, fill)
            c.drawPath(shape, line)
        }
    }

    private fun heart(x: Float, y: Float, r: Float) = shape.run {
        rewind()
        moveTo(x, y + r * 0.95f)
        cubicTo(x - r * 1.5f, y, x - r * 0.95f, y - r * 1.15f, x, y - r * 0.4f)
        cubicTo(x + r * 0.95f, y - r * 1.15f, x + r * 1.5f, y, x, y + r * 0.95f)
        close()
    }

    /** A vine that grows towards the flag. */
    private fun way(c: Canvas, run: Run, from: Float, to: Float, y: Float) {
        val along = from + (to - from) * (run.distance / run.route.length).coerceIn(0f, 1f)
        box.set(from, y - 7 * d, to, y + 7 * d)
        fill.color = Palette.CREAM
        c.drawRoundRect(box, 7 * d, 7 * d, fill)
        c.drawRoundRect(box, 7 * d, 7 * d, line)
        box.set(from + 2 * d, y - 5 * d, maxOf(from + 12 * d, along), y + 5 * d)
        fill.color = Palette.DEEP_LEAF
        c.drawRoundRect(box, 5 * d, 5 * d, fill)
        shape.rewind()
        shape.moveTo(along - 12 * d, y + 11 * d)
        shape.quadTo(along - 13 * d, y - 13 * d, along + 13 * d, y - 13 * d)
        shape.quadTo(along + 11 * d, y + 11 * d, along - 12 * d, y + 11 * d)
        fill.color = Palette.LEAF
        c.drawPath(shape, fill)
        c.drawPath(shape, line)
        shape.rewind()
        shape.moveTo(to + 6 * d, y + 14 * d); shape.lineTo(to + 6 * d, y - 16 * d); shape.lineTo(to + 26 * d, y - 9 * d); shape.lineTo(to + 6 * d, y - 2 * d)
        fill.color = Palette.ORANGE
        c.drawPath(shape, fill)
        c.drawPath(shape, line)
    }

    private fun metres(c: Canvas, run: Run, x: Float, y: Float) {
        val now = run.distance.toInt()
        if (now != metres) { metres = now; metreText = "$now m" }
        write(c, metreText, x, y, 34f, if (game.best in 1 until now) Palette.COIN else Palette.CREAM)
    }

    /** What is still running, as shrinking bars. */
    private fun powers(c: Canvas, run: Run, x: Float) {
        var y = height - 26 * d
        for (i in 0..1) {
            val left = if (i == 0) run.magnet / MAGNET_S else run.stampede / run.runner.stampedeS
            if (left <= 0f) continue
            val half = 80 * d
            box.set(x - half, y - 10 * d, x + half, y + 10 * d)
            fill.color = Palette.CREAM
            c.drawRoundRect(box, 10 * d, 10 * d, fill)
            c.drawRoundRect(box, 10 * d, 10 * d, line)
            box.set(x - half + 2 * d, y - 8 * d, x - half + 2 * d + maxOf(16 * d, (2 * half - 4 * d) * left), y + 8 * d)
            fill.color = if (i == 0) Palette.HEART else Palette.ORANGE
            c.drawRoundRect(box, 8 * d, 8 * d, fill)
            write(c, if (i == 0) "Magnet" else "Stampede", x, y - 16 * d, 18f, Palette.CREAM)
            y -= 46 * d
        }
    }

    /** On the very first trail, shows the next move as it comes up. True if there is one to show. */
    private fun hint(c: Canvas, run: Run, x: Float): Boolean {
        if (run.route.trail?.index != 0 || run.phase != Phase.RUNNING) return false
        val rows = run.course.rows
        var i = 0
        while (i < HINT_ROWS && rows[i].at < run.distance) i++
        if (i == HINT_ROWS) return false
        val row = rows[i]
        if ((row.at - run.distance) / run.speed > HINT_S) return false
        val way = when (row.cells[run.lane]) {
            'L', 'l' -> Swipe.UP
            'H', 'h' -> Swipe.DOWN
            't' -> if (run.lane > 0 && row.cells[run.lane - 1] != 't') Swipe.LEFT else Swipe.RIGHT
            else -> return false
        }
        arrow(c, way, x, height * 0.62f)
        return true
    }

    private fun arrow(c: Canvas, way: Swipe, x: Float, y: Float) {
        val slide = (System.currentTimeMillis() % 700 / 700f)
        val s = 40 * d
        c.save()
        c.translate(x, y)
        c.rotate(when (way) { Swipe.RIGHT -> 0f; Swipe.DOWN -> 90f; Swipe.LEFT -> 180f; Swipe.UP -> 270f })
        c.translate((slide - 0.5f) * 30 * d, 0f)
        shape.rewind()
        shape.moveTo(-s, -s * 0.32f); shape.lineTo(0f, -s * 0.32f); shape.lineTo(0f, -s * 0.8f); shape.lineTo(s, 0f)
        shape.lineTo(0f, s * 0.8f); shape.lineTo(0f, s * 0.32f); shape.lineTo(-s, s * 0.32f); shape.close()
        fill.color = Palette.ORANGE
        c.drawPath(shape, fill)
        c.drawPath(shape, line)
        c.restore()
        val word = when (way) { Swipe.UP -> "Swipe up to jump"; Swipe.DOWN -> "Swipe down to slide"; else -> "Swipe across to dodge" }
        write(c, word, x, y + 84 * d, 28f, Palette.CREAM)
    }

    /** Outlined, so it reads over any zone. [y] is the baseline. */
    private fun write(c: Canvas, s: String, x: Float, y: Float, sizeDp: Float, color: Int, alpha: Float = 1f) {
        outline.textSize = sizeDp * d
        outline.strokeWidth = maxOf(4 * d, sizeDp * d * 0.16f)
        outline.alpha = (alpha * 255).toInt()
        text.textSize = sizeDp * d
        text.color = color
        text.alpha = (alpha * 255).toInt()
        c.drawText(s, x, y, outline)
        c.drawText(s, x, y, text)
        text.alpha = 255
    }
}
