package io.github.realmrlogan.wigglewatt.screens

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.View
import io.github.realmrlogan.gamekit.starPath
import io.github.realmrlogan.wigglewatt.Fonts
import io.github.realmrlogan.wigglewatt.Icon
import io.github.realmrlogan.wigglewatt.Palette
import io.github.realmrlogan.wigglewatt.fade
import io.github.realmrlogan.wigglewatt.play.Arena
import io.github.realmrlogan.wigglewatt.play.BulbKind
import io.github.realmrlogan.wigglewatt.play.Goal
import io.github.realmrlogan.wigglewatt.play.Phase
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

private const val WON_S = 2.1f        // to enjoy it before the card
private const val LOST_S = 1.5f
private const val STICK_DP = 46f      // the furthest a thumb gets from the middle of the stick
private const val STILL_DP = 9f
private const val BANNER_S = 3.2f

/** Everything flat on top of the arena, and where the thumbs steer. Put a thumb down anywhere and slide it; a second one, or the round button, hurries. */
@SuppressLint("ViewConstructor") // only ever made in code
class HudView(c: Context, private val game: Game, private val pictures: Pictures, private val onOver: () -> Unit) : View(c) {
    private val d = resources.displayMetrics.density
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG); private val line = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND }
    private val pic = Paint(Paint.FILTER_BITMAP_FLAG)
    private val text = Paint(Paint.ANTI_ALIAS_FLAG).apply { typeface = Fonts.display; textAlign = Paint.Align.CENTER }
    private val box = RectF(); private val star = Path()
    private val bolt = Icon.BOLT.drawable(Palette.WHITE, (44 * d).toInt())

    /** Debug read-out, or null for none. */
    var readOut: (() -> String)? = null
    var best = 0; set(v) { field = v; bestText = "Best $v" }
    private var bestText = ""
    /** The hurry button is on the left. */
    var swapped = false
    /** Room to leave on both sides for a camera. */
    var safe = 0f
    /** What to do, over the start of a round. */
    var banner = ""; var tip = ""
    var roomy = false
    private var seen: Arena? = null; private var over = false

    private var stick = -1; private var fromX = 0f; private var fromY = 0f; private var toX = 0f; private var toY = 0f
    private var hurry = -1
    private val keys = BooleanArray(4); private var keyHurry = false

    // Words are made again only when what they say changes.
    private class Count(private val make: (Int) -> String) { private var was = Int.MIN_VALUE; private var text = ""; fun of(n: Int): String { if (n != was) { was = n; text = make(n) }; return text } }
    private var doneText = Count { "$it" }; private val wattText = Count { "$it W" }; private val rankText = Count { "$it" + if (it in 11..13) "th" else when (it % 10) { 1 -> "st"; 2 -> "nd"; 3 -> "rd"; else -> "th" } }
    private val timeText = Count { "${it / 60}:${(it % 60).toString().padStart(2, '0')}" }; private val ringText = Count { "Ring +$it" }; private val beatText = Count { "$it" }; private val backText = Count { if (it == 1) "Last fuse!" else "$it fuses left" }

    init { isFocusable = true; isFocusableInTouchMode = true }

    // ---- Steering

    private val buttonR get() = (if (roomy) 54 else 42) * d
    private val buttonX get() = if (swapped) safe + buttonR + 22 * d else width - safe - buttonR - 22 * d
    private val buttonY get() = height - buttonR - 22 * d

    @SuppressLint("ClickableViewAccessibility") // steering, not clicking
    override fun onTouchEvent(e: MotionEvent): Boolean {
        val i = e.actionIndex; val id = e.getPointerId(i)
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN, MotionEvent.ACTION_POINTER_DOWN -> {
                val x = e.getX(i); val y = e.getY(i)
                if (hurry < 0 && (hypot(x - buttonX, y - buttonY) < buttonR * 1.35f || stick >= 0)) hurry = id
                else if (stick < 0) { stick = id; fromX = x; fromY = y; toX = x; toY = y }
            }
            MotionEvent.ACTION_MOVE -> { val k = if (stick < 0) -1 else e.findPointerIndex(stick); if (k >= 0) slide(e.getX(k), e.getY(k)) }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_POINTER_UP -> { if (id == stick) stick = -1; if (id == hurry) hurry = -1; if (e.actionMasked == MotionEvent.ACTION_UP) letGo() }
            MotionEvent.ACTION_CANCEL -> letGo()
        }
        tell()
        return true
    }

    /** The middle of the stick comes along when the thumb goes far, so turning back is always quick. */
    private fun slide(x: Float, y: Float) {
        toX = x; toY = y; val dx = x - fromX; val dy = y - fromY; val far = hypot(dx, dy); val most = STICK_DP * d
        if (far > most) { fromX = x - dx / far * most; fromY = y - dy / far * most }
        if (far > STILL_DP * d) synchronized(game) { if (game.live) game.arena.steer(atan2(dy, dx)) }
    }

    private fun tell() = synchronized(game) { game.arena.let { if (!it.show) it.hurry(game.live && (hurry >= 0 || keyHurry)) } }
    fun letGo() { stick = -1; hurry = -1; keys.fill(false); keyHurry = false; tell() }

    /** Arrow keys or WASD steer, and space hurries. */
    private fun key(code: Int, on: Boolean): Boolean {
        when (code) {
            KeyEvent.KEYCODE_DPAD_LEFT, KeyEvent.KEYCODE_A -> keys[0] = on; KeyEvent.KEYCODE_DPAD_RIGHT, KeyEvent.KEYCODE_D -> keys[1] = on
            KeyEvent.KEYCODE_DPAD_UP, KeyEvent.KEYCODE_W -> keys[2] = on; KeyEvent.KEYCODE_DPAD_DOWN, KeyEvent.KEYCODE_S -> keys[3] = on
            KeyEvent.KEYCODE_SPACE, KeyEvent.KEYCODE_SHIFT_LEFT, KeyEvent.KEYCODE_DPAD_CENTER -> keyHurry = on
            else -> return false
        }
        val x = (if (keys[1]) 1 else 0) - if (keys[0]) 1 else 0; val y = (if (keys[3]) 1 else 0) - if (keys[2]) 1 else 0
        synchronized(game) { if (!game.live) return false; if (x != 0 || y != 0) game.arena.steer(atan2(y.toFloat(), x.toFloat())) }
        tell(); return true
    }
    override fun onKeyDown(code: Int, e: KeyEvent) = key(code, true) || super.onKeyDown(code, e)
    override fun onKeyUp(code: Int, e: KeyEvent) = key(code, false) || super.onKeyUp(code, e)

    // ---- Drawing

    override fun onDraw(c: Canvas) {
        synchronized(game) {
            val a = game.arena
            if (a !== seen) { seen = a; over = false; val n = if (a.level.endless) 0 else a.needed; doneText = Count { if (n > 0) "$it/$n" else "$it" } }
            if (!a.show && !over) {
                draw(c, a)
                if (a.phase != Phase.PLAYING && a.since > (if (a.phase == Phase.WON) WON_S else LOST_S)) { over = true; letGo(); post(onOver) }
            }
        }
        readOut?.let { write(c, it(), width - 150 * d, height - 8 * d, 13f, Palette.SOFT) }
        if (game.playing) postInvalidateOnAnimation()
    }

    private fun write(c: Canvas, s: String, x: Float, y: Float, sp: Float, colour: Int, align: Paint.Align = Paint.Align.CENTER, alpha: Int = 255) {
        text.textAlign = align; text.textSize = sp * d; text.style = Paint.Style.STROKE; text.strokeWidth = sp * d * 0.22f; text.color = Palette.NIGHT.fade(alpha * 200 / 255); c.drawText(s, x, y, text)
        text.style = Paint.Style.FILL; text.color = colour.fade(alpha); c.drawText(s, x, y, text)
    }

    private fun draw(c: Canvas, a: Arena) {
        val w = width.toFloat(); val h = height.toFloat(); val k = if (roomy) 1.35f else 1f; val left = safe + 14 * d
        pointers(c, a, w, h)
        goal(c, a, left, 12 * d, k)
        if (a.level.endless) { write(c, rankText.of(a.rank), w / 2, 38 * d * k, 26 * k, if (a.rank == 1) Palette.YELLOW else Palette.WHITE); write(c, if (a.most.toInt() > best) "New best!" else bestText, w / 2, 58 * d * k, 15 * k, Palette.SOFT) }
        a.boss?.let { b -> // a lamp for every hit it can take
            val n = b.kind.hits; val gap = 24 * d * k; write(c, b.kind.title, w / 2, 30 * d * k, 20 * k, Palette.WHITE)
            for (i in 0 until n) { val x = w / 2 + (i - (n - 1) / 2f) * gap; val y = 47 * d * k; val on = i < b.hits; fill.color = if (on) Palette.RED.fade(80) else 0; if (on) c.drawCircle(x, y, 10 * d * k, fill); fill.color = if (on) Palette.RED else Palette.OFF; c.drawCircle(x, y, 6.5f * d * k, fill); if (on) { fill.color = Palette.WHITE; c.drawCircle(x, y, 2.6f * d * k, fill) } }
        }
        powers(c, a, w, h, k)
        button(c, a, k)
        if (stick >= 0 && game.live) { line.strokeWidth = 3 * d; line.color = Palette.WHITE.fade(60); c.drawCircle(fromX, fromY, STICK_DP * d, line); fill.color = Palette.WHITE.fade(80); val dx = toX - fromX; val dy = toY - fromY; val far = max(1f, hypot(dx, dy)); val s = min(1f, STICK_DP * d / far); c.drawCircle(fromX + dx * s, fromY + dy * s, 18 * d, fill) }
        words(c, a, w, h, k)
    }

    private fun goal(c: Canvas, a: Arena, x: Float, y: Float, k: Float) {
        val s = 24 * d * k; val l = a.level; val cx = x + s; val cy = y + s
        // Dark glass behind it, so that it can be read whatever passes underneath.
        box.set(x - 8 * d, y - 6 * d, x + 2 * s + 8 * d + 126 * d * k, y + 2 * s + (if (l.endless) 6 * d else if (l.goal == Goal.GROW) 30 * d * k else 54 * d * k)); fill.color = Palette.NIGHT.fade(150); c.drawRoundRect(box, 14 * d, 14 * d, fill)
        when (l.goal) {
            Goal.SIGNS -> pictures.of(l.district).draw(c, "sign-0-on", cx, cy, s, pic); Goal.BOSS -> pictures.of(l.district).draw(c, "boss", cx, cy, s * 0.72f, pic)
            Goal.MOTHS -> pictures.common.draw(c, "moth-0", cx, cy, s, pic); Goal.CROWN -> pictures.common.draw(c, "crown", cx, cy, s * 0.95f, pic)
            Goal.CATCH -> pictures.common.draw(c, a.wigglers[1 % a.wigglers.size].skin.head, cx, cy, s * 0.72f, pic, -90f); Goal.GROW, Goal.ENDLESS -> bolt.run { val q = (s * 0.95f).toInt(); setBounds((cx - q).toInt(), (cy - q).toInt(), (cx + q).toInt(), (cy + q).toInt()); draw(c) }
        }
        val tx = x + 2 * s + 8 * d
        write(c, doneText.of(if (l.endless) a.player.watts.toInt() else a.done), tx, y + s * 1.12f, 25 * k, Palette.WHITE, Paint.Align.LEFT)
        if (!l.endless) { // how much of it is done
            val long = 118 * d * k; val by = y + s * 1.52f; line.strokeWidth = 8 * d * k; line.color = Palette.NIGHT.fade(190); c.drawLine(tx + 4 * d, by, tx + long, by, line)
            line.strokeWidth = 4 * d * k; line.color = Palette.OFF; c.drawLine(tx + 4 * d, by, tx + long, by, line)
            val part = min(1f, a.done.toFloat() / a.needed); if (part > 0f) { line.color = Palette.PINK; c.drawLine(tx + 4 * d, by, tx + 4 * d + (long - 4 * d) * part, by, line) }
        }
        // Fuses, the time for a star, and how bright the player is.
        val fy = y + 2 * s + 14 * d * k; var fx = x + 9 * d * k
        if (!l.endless) {
            for (i in 0 until a.fuses) { val on = i < a.fuses - a.lost; box.set(fx - 5 * d * k, fy - 8 * d * k, fx + 5 * d * k, fy + 8 * d * k); fill.color = Palette.NIGHT.fade(200); c.drawRoundRect(box, 4 * d * k, 4 * d * k, fill); box.inset(1.5f * d * k, 1.5f * d * k); fill.color = if (on) Palette.LIME else Palette.OFF; c.drawRoundRect(box, 3 * d * k, 3 * d * k, fill); fx += 15 * d * k }
            fx += 6 * d; val t = (l.par - a.time + a.since); if (t > 0f || a.phase == Phase.WON) { starPath(star, fx + 6 * d * k, fy, 8 * d * k); fill.color = if (t > 0f) Palette.YELLOW else Palette.OFF; c.drawPath(star, fill); if (t > 0f) write(c, timeText.of(ceil(t).toInt()), fx + 19 * d * k, fy + 6 * d * k, 16 * k, if (t < 10f) Palette.RED else Palette.WHITE, Paint.Align.LEFT) }
            if (l.goal != Goal.GROW) write(c, wattText.of(a.player.watts.toInt()), x, fy + 30 * d * k, 16 * k, Palette.SOFT, Paint.Align.LEFT)
        }
    }

    /** What the player has picked up, and how much of it is left. */
    private fun powers(c: Canvas, a: Arena, w: Float, h: Float, k: Float) {
        val p = a.player; var x = w / 2 - 24 * d * k; val y = h - 34 * d * k
        for (b in BulbKind.entries) {
            val left = when (b) { BulbKind.MAGNET -> p.magnet / 9f; BulbKind.RUBBER -> if (p.insulated in 2.7f..50f || p.insulated > 0f && p.insulated < 50f && rubber) p.insulated / 7f else 0f; BulbKind.SURGE -> p.surge / 7f }
            if (b == BulbKind.RUBBER) rubber = left > 0f
            if (left <= 0f) continue
            pictures.common.draw(c, b.name.lowercase(), x, y, 15 * d * k, pic); line.strokeWidth = 4 * d; line.color = Palette.YELLOW; box.set(x - 24 * d * k, y - 24 * d * k, x + 24 * d * k, y + 24 * d * k); c.drawArc(box, -90f, 360f * min(1f, left), false, line); x += 58 * d * k
        }
    }
    private var rubber = false

    private fun button(c: Canvas, a: Arena, k: Float) {
        val x = buttonX; val y = buttonY; val r = buttonR; val can = a.player.watts > 9.5f || a.player.surge > 0f; val on = hurry >= 0 || keyHurry; val col = if (can) Palette.YELLOW else Palette.OFF
        fill.color = if (on && can) 0xC0605010.toInt() else 0x901A1740.toInt(); c.drawCircle(x, y, r, fill)
        line.strokeWidth = 10 * d; line.color = col.fade(50); c.drawCircle(x, y, r, line); line.strokeWidth = 4 * d; line.color = col; c.drawCircle(x, y, r, line)
        val s = (r * 0.62f).toInt(); bolt.setBounds((x - s).toInt(), (y - s).toInt(), (x + s).toInt(), (y + s).toInt()); bolt.draw(c)
    }

    private fun words(c: Canvas, a: Arena, w: Float, h: Float, k: Float) {
        val mid = h * 0.30f
        if (game.countdown > 0.02f) { write(c, beatText.of(ceil(game.countdown / BEAT_S).toInt()), w / 2, h * 0.46f, 74 * k, Palette.WHITE); return }
        if (a.phase == Phase.WON) { val s = min(1f, a.since * 4f); write(c, "All lit up!", w / 2, mid, 46 * k * s + 1f, Palette.YELLOW); return }
        if (!a.player.alive && a.phase == Phase.PLAYING) { write(c, backText.of(a.fuses - a.lost), w / 2, mid, 34 * k, Palette.WHITE); return }
        val t = a.time
        if (t < BANNER_S && a.lost == 0) { val alpha = (255 * min(1f, min(t * 4f, (BANNER_S - t) * 2f))).toInt(); write(c, banner, w / 2, mid, 36 * k, Palette.YELLOW, alpha = alpha) }
        if (tip.isNotEmpty() && t < 8f && a.lost == 0) { val alpha = (255 * min(1f, min(t * 2f, (8f - t) * 2f))).toInt(); text.textSize = 21 * k * d; val fit = min(1f, (w - 2 * (buttonR * 2 + 40 * d + safe)) / text.measureText(tip)); write(c, tip, w / 2, h - 74 * d * k, 21 * k * fit, Palette.WHITE, alpha = alpha) }
        else if (a.darkness > 0.5f && a.time < 40f) write(c, "Power cut!", w / 2, mid, 30 * k, Palette.SOFT)
        if (game.ringedSince < 1f) write(c, ringText.of(game.ringed), w / 2, mid + 44 * d * k - game.ringedSince * 26 * d, (24 + 8 * min(1f, game.ringedSince * 6f)) * k, Palette.CYAN, alpha = (255 * min(1f, (1f - game.ringedSince) * 3f)).toInt())
    }

    // ---- What's off the screen

    private fun pointers(c: Canvas, a: Arena, w: Float, h: Float) {
        if (a.phase != Phase.PLAYING) return
        when (a.level.goal) {
            Goal.SIGNS -> { var n = 0; for (s in a.signs) if (!s.lit) n++; for (s in a.signs) if (!s.lit) point(c, s.x, s.y, w, h, if (a.player.long > s.needs * 1.08f) Palette.YELLOW else Palette.SOFT) }
            Goal.MOTHS -> { var least = 99f; var x = 0f; var y = 0f; for (m in a.moths) if (!m.caught) { val far = hypot(m.x - a.player.x, m.y - a.player.y); if (far < least) { least = far; x = m.x; y = m.y } }; if (least < 99f) point(c, x, y, w, h, Palette.LIME) }
            Goal.BOSS -> a.boss?.let { if (!it.out) point(c, it.x, it.y, w, h, Palette.RED) }
            Goal.CROWN -> if (a.leader > 0) a.wigglers[a.leader].let { point(c, it.x, it.y, w, h, Palette.YELLOW) }
            else -> {}
        }
    }

    private fun point(c: Canvas, x: Float, y: Float, w: Float, h: Float, colour: Int) {
        val cam = game.camera; val px = (x - cam.x) / cam.halfW; val py = (y - cam.y) / cam.halfH; val out = max(abs(px), abs(py)); if (out < 1.02f) return
        val sx = w / 2 + px / out * (w / 2 - safe - 24 * d); val sy = h / 2 + py / out * (h / 2 - 24 * d); val t = atan2(y - cam.y, x - cam.x); val r = 12 * d
        star.rewind(); star.moveTo(sx + cos(t) * r, sy + sin(t) * r); star.lineTo(sx + cos(t + 2.4f) * r, sy + sin(t + 2.4f) * r); star.lineTo(sx + cos(t + 3.14f) * r * 0.35f, sy + sin(t + 3.14f) * r * 0.35f); star.lineTo(sx + cos(t - 2.4f) * r, sy + sin(t - 2.4f) * r); star.close()
        line.strokeWidth = 6 * d; line.color = Palette.NIGHT; c.drawPath(star, line); fill.color = colour; c.drawPath(star, fill)
    }
}
