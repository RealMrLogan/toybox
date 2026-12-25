package io.github.realmrlogan.snackhorizon.screens

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.view.MotionEvent
import android.view.View
import io.github.realmrlogan.snackhorizon.Fonts
import io.github.realmrlogan.snackhorizon.Palette
import io.github.realmrlogan.gamekit.starPath
import io.github.realmrlogan.snackhorizon.play.Hole
import io.github.realmrlogan.snackhorizon.play.Journey
import io.github.realmrlogan.snackhorizon.play.Mode
import io.github.realmrlogan.snackhorizon.play.NEEDED
import io.github.realmrlogan.snackhorizon.play.POP_S
import io.github.realmrlogan.snackhorizon.play.Phase
import io.github.realmrlogan.snackhorizon.play.Power
import io.github.realmrlogan.snackhorizon.play.Progress
import io.github.realmrlogan.snackhorizon.play.Round
import io.github.realmrlogan.snackhorizon.play.Stage
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.ceil
import kotlin.math.hypot
import kotlin.math.sin

private const val THUMB_DP = 56f     // full speed this far from where the thumb went down
private const val BANNER_S = 2.2f
private const val HURRY_S = 10
private const val NEW_MS = 1800L
private const val STUCK_S = 0.35f
private const val MOST_WARNINGS = 3
internal val PLACES = arrayOf("1st", "2nd", "3rd", "4th", "5th")
private val EFFECTS = arrayOf(Power.BOOST, Power.MAGNET)

/** Everything flat on top of the stage: clock, size, names and hints. Also where the thumb steers. */
@SuppressLint("ViewConstructor") // only ever made in code
class HudView(
    c: Context,
    private val game: Game,
    private val sounds: Sounds,
    private val progress: Progress,
    private val onStage: (Stage) -> Unit,
    private val onOver: () -> Unit,
) : View(c) {
    private val d = resources.displayMetrics.density
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    private val line = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 3 * d }
    private val text = Paint(Paint.ANTI_ALIAS_FLAG).apply { typeface = Fonts.display; textAlign = Paint.Align.CENTER }
    private val outline = Paint(text).apply { style = Paint.Style.STROKE; strokeJoin = Paint.Join.ROUND; color = Palette.SPACE }
    private val box = RectF()
    private val arrow = Path()

    /** Debug read-out, or null for none. */
    var readOut: (() -> String)? = null

    private var seen: Journey? = null
    private var seenStage: Stage? = null
    private var toldOver = false
    private var toldStars = 0
    private var toldTasted = 0
    private var newKind = ""    // what was last written in the collection book, and when
    private var newKindAt = 0L
    private var warnings = 0    // how often this journey has said that something is too big
    private var warnedAt = 0L
    private var banner = 0L // when the stage's name went up, in ms
    private var clockSecond = -1
    private var clockText = ""

    private var thumbDown = false
    private var startX = 0f
    private var startY = 0f
    private var thumbX = 0f
    private var thumbY = 0f

    @SuppressLint("ClickableViewAccessibility") // steering, not clicking
    override fun onTouchEvent(e: MotionEvent): Boolean {
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN -> { thumbDown = true; startX = e.x; startY = e.y }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> thumbDown = false
        }
        thumbX = e.x; thumbY = e.y
        val reach = THUMB_DP * d
        val far = hypot(thumbX - startX, thumbY - startY)
        if (far > reach) { // the middle trails behind, so turning back answers at once
            startX = thumbX - (thumbX - startX) * reach / far
            startY = thumbY - (thumbY - startY) * reach / far
        }
        synchronized(game) {
            if (game.demo || game.paused) return true
            if (thumbDown) game.journey.steer((thumbX - startX) / reach, (thumbY - startY) / reach) else game.journey.steer(0f, 0f)
        }
        return true
    }

    override fun onDraw(c: Canvas) {
        synchronized(game) {
            val journey = game.journey
            if (journey !== seen) { seen = journey; seenStage = null; toldOver = false; toldStars = 0; toldTasted = 0; newKindAt = 0L; warnings = 0; thumbDown = false }
            if (!game.demo) {
                sounds.listen(journey)
                val stars = journey.round.stars
                if (stars != toldStars) {
                    toldStars = stars
                    if (stars != 0) progress.award(journey.stage, stars)
                }
                if (journey.round.tasted != toldTasted) {
                    toldTasted = journey.round.tasted
                    note(journey.stage, progress.taste(journey.stage, toldTasted))
                }
                if (journey.stage != seenStage) {
                    seenStage = journey.stage
                    banner = System.currentTimeMillis()
                    post { onStage(journey.stage) } // not mid-draw: the listener changes other views
                }
                if (journey.over && !toldOver) { toldOver = true; post(onOver) }
                draw(c, journey)
            }
        }
        readOut?.let { write(c, it(), width - 70 * d, height - 12 * d, 14f, Palette.WHITE) }
        postInvalidateOnAnimation()
    }

    private fun note(stage: Stage, fresh: Int) {
        if (fresh == 0) return
        val kind = stage.kinds[31 - Integer.numberOfLeadingZeros(fresh)]
        newKind = if (progress.full(stage)) "Page full! You won a ring" else "New: ${kind.title}  ${progress.found(stage)}/${stage.kinds.size}"
        newKindAt = System.currentTimeMillis()
    }

    private fun draw(c: Canvas, journey: Journey) {
        val round = journey.round
        val me = round.player
        val w = width.toFloat()
        val collapsing = round.phase == Phase.COLLAPSING || round.phase == Phase.OUTGROWN
        if (!collapsing && journey.arrival == 1f) {
            for (h in round.holes) if (h !== me && h.inPlay) name(c, h)
            if (round.pickups.left > 0f && !journey.over) point(c, round)
            for (p in round.pops) if (p.age < POP_S && game.camera.project(p.x, 0f, p.z)) {
                val t = p.age / POP_S
                write(c, "+${p.amount}", game.camera.screenX, game.camera.screenY - (30 + 46 * t) * d, 20f + minOf(p.amount, 30) * 0.3f, Palette.GLOW, 1 - t * t)
            }
        }
        if (journey.over) return
        size(c, me, w / 2)
        val up = (System.currentTimeMillis() - banner) / 1000f
        if (journey.mode == Mode.SHOWDOWN && up >= BANNER_S) write(c, PLACES[round.place - 1], w / 2, 116 * d, 24f, if (round.place == 1) Palette.GLOW else Palette.WHITE)
        effects(c, round, w / 2)
        if (round.timed) clock(c, round.left, w / 2)

        val now = System.currentTimeMillis()
        if (now - newKindAt < NEW_MS && !collapsing) found(c, w / 2, 1 - (now - newKindAt) / NEW_MS.toFloat())
        if (round.stuck > STUCK_S && warnings < MOST_WARNINGS && now - warnedAt > 6000) { warnings++; warnedAt = now }

        val middle = maxOf(height * 0.3f, 150 * d)
        when {
            up < BANNER_S -> write(c, journey.stage.title, w / 2, middle, 54f, Palette.WHITE, minOf(1f, (BANNER_S - up) * 2))
            collapsing -> if (round.stars != 0) stars(c, round.stars, w / 2, middle)
            !me.inPlay -> write(c, "Back in ${ceil(me.out).toInt()}", w / 2, middle, 36f, Palette.WHITE)
            round.sincePower < 1.2f -> write(c, round.lastPower!!.title, w / 2, middle, 40f, Palette.GLOW, minOf(1f, (1.2f - round.sincePower) * 3))
            round.sinceRain < 1.4f -> write(c, "Sweet shower!", w / 2, middle, 40f, Palette.WHITE, minOf(1f, (1.4f - round.sinceRain) * 3))
            now - warnedAt < 1200 -> write(c, "Too big! Eat small things first", w / 2, middle, 26f, Palette.WHITE)
            me.sinceGrowth < 0.9f && me.size > 1 -> write(c, "Bigger!", w / 2, middle, 40f, Palette.GLOW, minOf(1f, (0.9f - me.sinceGrowth) * 4))
        }
        if (round.phase == Phase.READY && journey.arrival == 1f) hint(c, w / 2, height * 0.8f)
        if (thumbDown && !collapsing) {
            line.color = 0x66FFFFFF
            c.drawCircle(startX, startY, THUMB_DP * d, line)
            fill.color = 0x99FFFFFF.toInt()
            c.drawCircle(thumbX, thumbY, 20 * d, fill)
        }
    }

    /** Six steps to fill; the last one opens the way out. */
    private fun size(c: Canvas, me: Hole, x: Float) {
        val steps = NEEDED.size
        val step = minOf(38 * d, (x - 90 * d) / 3) // clear of the pause button on a narrow screen
        val gap = 4 * d
        val left = x - steps * step / 2
        val top = 68 * d
        fill.color = Palette.HUD
        box.set(left - 8 * d, top - 6 * d, left + steps * step + 8 * d, top + 18 * d)
        c.drawRoundRect(box, 12 * d, 12 * d, fill)
        for (i in 0 until steps) {
            val full = when { i < me.size - 1 -> 1f; i == me.size - 1 -> me.progress; else -> 0f }
            box.set(left + i * step + gap / 2, top, left + (i + 1) * step - gap / 2, top + 12 * d)
            fill.color = 0x40FFFFFF
            c.drawRoundRect(box, 6 * d, 6 * d, fill)
            if (full <= 0f) continue
            box.right = box.left + maxOf(12 * d, box.width() * full)
            fill.color = Palette.GLOW
            c.drawRoundRect(box, 6 * d, 6 * d, fill)
        }
    }

    /** Something new for the collection book, on a strip above the power-ups' bars. */
    private fun found(c: Canvas, x: Float, left: Float) {
        text.textSize = 20 * d
        val half = text.measureText(newKind) / 2 + 18 * d
        val y = height - 96 * d
        fill.color = Palette.HUD
        box.set(x - half, y - 20 * d, x + half, y + 20 * d)
        c.drawRoundRect(box, 20 * d, 20 * d, fill)
        text.color = Palette.GLOW
        text.alpha = (minOf(1f, left * 5) * 255).toInt()
        c.drawText(newKind, x, y - (text.ascent() + text.descent()) / 2, text)
    }

    /** What is still running, as shrinking bars. */
    private fun effects(c: Canvas, round: Round, x: Float) {
        var y = height - 30 * d
        for (p in EFFECTS) {
            val left = if (p == Power.BOOST) round.boost else round.magnet
            if (left <= 0f) continue
            val half = 70 * d
            fill.color = Palette.HUD
            box.set(x - half, y - 9 * d, x + half, y + 9 * d)
            c.drawRoundRect(box, 9 * d, 9 * d, fill)
            fill.color = if (p == Power.BOOST) 0xFFFFD84D.toInt() else 0xFFFF6B5E.toInt()
            box.right = box.left + maxOf(18 * d, 2 * half * left / p.seconds)
            c.drawRoundRect(box, 9 * d, 9 * d, fill)
            y -= 26 * d
        }
    }

    /** An arrow at the edge of the screen when a power-up is out of sight. */
    private fun point(c: Canvas, round: Round) {
        val inset = 44 * d
        val cx = width / 2f; val cy = height / 2f
        if (!game.camera.project(round.pickups.x, 0f, round.pickups.z)) return
        val dx = game.camera.screenX - cx; val dy = game.camera.screenY - cy
        val over = maxOf(abs(dx) / (cx - inset), abs(dy) / (cy - inset))
        if (over <= 1f) return
        c.save()
        c.translate(cx + dx / over, cy + dy / over)
        c.rotate(Math.toDegrees(atan2(dy, dx).toDouble()).toFloat())
        fill.color = Palette.HUD
        c.drawCircle(0f, 0f, 24 * d, fill)
        fill.color = Palette.GLOW
        arrow.rewind()
        arrow.moveTo(-9 * d, -8 * d); arrow.lineTo(16 * d, 0f); arrow.lineTo(-9 * d, 8 * d); arrow.close()
        c.drawPath(arrow, fill)
        c.restore()
    }

    private fun stars(c: Canvas, won: Int, x: Float, y: Float) {
        for (i in 0..2) starShape(c, x + (i - 1) * 74 * d, y - (if (i == 1) 14 else 0) * d, 30 * d, if (won shr i and 1 == 1) Palette.GLOW else 0x55FFFFFF)
    }

    private fun starShape(c: Canvas, x: Float, y: Float, r: Float, color: Int) {
        fill.color = color
        c.drawPath(starPath(arrow, x, y, r), fill)
    }

    private fun clock(c: Canvas, left: Float, x: Float) {
        val second = ceil(left).toInt()
        if (second != clockSecond) { clockSecond = second; clockText = "%d:%02d".format(second / 60, second % 60) }
        fill.color = Palette.HUD
        box.set(x - 50 * d, 12 * d, x + 50 * d, 56 * d)
        c.drawRoundRect(box, 22 * d, 22 * d, fill)
        val hurry = second <= HURRY_S
        val beat = if (hurry) 1f + 0.12f * (left - left.toInt()) else 1f
        text.textSize = 28 * d * beat
        text.color = if (hurry) Palette.ALARM else Palette.WHITE
        c.drawText(clockText, x, 34 * d - (text.ascent() + text.descent()) / 2, text)
    }

    private fun name(c: Canvas, h: Hole) {
        if (!game.camera.project(h.x, 0f, h.z - h.radius * 1.3f)) return
        write(c, h.name, game.camera.screenX, game.camera.screenY - 6 * d, 18f, h.color or 0xFF000000.toInt())
    }

    /** A thumb sliding from side to side. */
    private fun hint(c: Canvas, x: Float, y: Float) {
        val slide = sin(System.currentTimeMillis() % 2000 / 2000f * 2 * Math.PI).toFloat()
        line.color = Palette.WHITE
        fill.color = 0x66FFFFFF
        box.set(x - 80 * d, y - 26 * d, x + 80 * d, y + 26 * d)
        c.drawRoundRect(box, 26 * d, 26 * d, fill)
        fill.color = Palette.WHITE
        c.drawCircle(x + 54 * d * slide, y, 20 * d, fill)
        write(c, "Drag to move", x, y - 42 * d, 24f, Palette.WHITE)
    }

    /** Outlined, so it reads on any stage. [y] is the baseline. */
    private fun write(c: Canvas, s: String, x: Float, y: Float, sizeDp: Float, color: Int, alpha: Float = 1f) {
        outline.textSize = sizeDp * d
        outline.strokeWidth = maxOf(4 * d, sizeDp * d * 0.16f)
        outline.alpha = (alpha * 255).toInt()
        text.textSize = sizeDp * d
        text.color = color
        text.alpha = (alpha * 255).toInt()
        c.drawText(s, x, y, outline)
        c.drawText(s, x, y, text)
    }
}
