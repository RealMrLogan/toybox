package io.github.realmrlogan.pinchpot

import android.content.Context
import android.content.res.AssetManager
import android.graphics.Canvas
import android.graphics.ColorFilter
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import android.graphics.drawable.StateListDrawable
import android.view.Gravity
import android.widget.Button
import io.github.realmrlogan.gamekit.IconDrawable
import io.github.realmrlogan.gamekit.Shape
import io.github.realmrlogan.gamekit.Shapes
import io.github.realmrlogan.gamekit.dp
import io.github.realmrlogan.gamekit.dress
import io.github.realmrlogan.gamekit.gameButton
import io.github.realmrlogan.gamekit.starPath
import io.github.realmrlogan.pinchpot.play.Clay
import io.github.realmrlogan.pinchpot.play.FoeKind
import io.github.realmrlogan.pinchpot.play.Kind
import io.github.realmrlogan.pinchpot.play.Place

object Palette {
    const val INK = 0xFF4A2416.toInt()
    const val SOFT = 0xFF8A5A40.toInt()
    const val CREAM = 0xFFFFF3DC.toInt()
    const val SAND = 0xFFF0D8B0.toInt()
    const val GOLD = 0xFFFFB81F.toInt()
    const val STAR_OFF = 0x3A4A2416
    const val ALARM = 0xFFE8362E.toInt()

    /** Same colours as in tools/art/folk.py. */
    fun of(c: Clay) = when (c) { Clay.RED -> 0xFFE8362E.toInt(); Clay.YELLOW -> 0xFFFFC61A.toInt(); Clay.BLUE -> 0xFF2F6FE4.toInt(); Clay.WHITE -> 0xFFF4EFE4.toInt() }
    fun of(k: Kind) = KINDS[k.ordinal]
    fun of(k: FoeKind) = FOES[k.ordinal]
    fun of(p: Place) = when (p) { Place.GARDEN -> 0xFF6DB83E.toInt(); Place.ROCKPOOLS -> 0xFF3FA9CC.toInt(); Place.KILN -> 0xFFD06A3C.toInt(); Place.ATTIC -> 0xFF6A5AA8.toInt(); Place.WHEEL -> 0xFF4F9E94.toInt() }

    private val KINDS = intArrayOf(0xFFE8362E.toInt(), 0xFFFFC61A.toInt(), 0xFF2F6FE4.toInt(), 0xFFF4EFE4.toInt(), 0xFFC91830.toInt(), 0xFFF2A80C.toInt(), 0xFF1F4FC0.toInt(), 0xFFC9D4E6.toInt(), 0xFFFF8420.toInt(), 0xFF8A3FD0.toInt(), 0xFF4DB83A.toInt(), 0xFFFF85AC.toInt(), 0xFFFFE58A.toInt(), 0xFF83C8F5.toInt())
    private val FOES = intArrayOf(0xFFCDB698.toInt(), 0xFFCDB698.toInt(), 0xFFB8744A.toInt(), 0xFFBFAE9A.toInt(), 0xFFC8A0B8.toInt(), 0xFFB5523A.toInt(), 0xFFA9B48C.toInt(), 0xFFB49AD0.toInt(), 0xFFD8A860.toInt())
}

fun Int.fade(alpha: Int) = this and 0xFFFFFF or (alpha.coerceIn(0, 255) shl 24)

/** Towards white, or black when [k] is below 0. */
fun lift(colour: Int, k: Float): Int {
    fun part(shift: Int): Int { val v = colour shr shift and 255; return (if (k >= 0) v + (255 - v) * k else v * (1 + k)).toInt() shl shift }
    return part(16) or part(8) or part(0) or (0xFF shl 24)
}

object Fonts {
    lateinit var display: Typeface private set
    fun load(assets: AssetManager) { if (!::display.isInitialized) display = Typeface.createFromAsset(assets, "fonts/Gluten.ttf") }
}

enum class Icon(val shape: Shape) {
    PLAY(Shapes.PLAY), AGAIN(Shapes.AGAIN), PAUSE(Shapes.PAUSE), HOME(Shapes.HOME), EXIT(Shapes.EXIT), LOCK(Shapes.LOCK), SOUND(Shapes.SOUND), SILENT(Shapes.SILENT),
    MUSIC({ moveTo(9f, 17.5f); lineTo(9f, 5f); lineTo(19f, 3.5f); lineTo(19f, 15.5f); addOval(4f, 15f, 9f, 20f, Path.Direction.CW); addOval(14f, 13f, 19f, 18f, Path.Direction.CW) }),
    NEXT({ moveTo(5f, 12f); lineTo(19f, 12f); moveTo(13f, 6f); lineTo(19f, 12f); lineTo(13f, 18f) }),
    BACK({ moveTo(19f, 12f); lineTo(5f, 12f); moveTo(11f, 6f); lineTo(5f, 12f); lineTo(11f, 18f) }),
    LEVELS({ for (y in 0..1) for (x in 0..1) addRoundRect(4f + x * 9f, 4f + y * 9f, 11f + x * 9f, 11f + y * 9f, 2f, 2f, Path.Direction.CW) }),
    /** Two clays, half pressed together. */
    MIX({ addCircle(8.5f, 12f, 5.5f, Path.Direction.CW); addCircle(15.5f, 12f, 5.5f, Path.Direction.CW) }),
    TOOLS({ addRoundRect(5f, 3.5f, 19f, 10f, 2f, 2f, Path.Direction.CW); moveTo(12f, 10f); lineTo(12f, 20.5f) }),
    ENDLESS({ moveTo(12f, 12f); cubicTo(8f, 6f, 3f, 7f, 3f, 12f); cubicTo(3f, 17f, 8f, 18f, 12f, 12f); cubicTo(16f, 6f, 21f, 7f, 21f, 12f); cubicTo(21f, 17f, 16f, 18f, 12f, 12f) }),
    FAST({ moveTo(4.5f, 6f); lineTo(11.5f, 12f); lineTo(4.5f, 18f); close(); moveTo(12.5f, 6f); lineTo(19.5f, 12f); lineTo(12.5f, 18f); close() }),
    FLAME({ moveTo(12f, 3f); cubicTo(13f, 8f, 18f, 9f, 18f, 14.5f); cubicTo(18f, 18.5f, 15.5f, 21f, 12f, 21f); cubicTo(8.5f, 21f, 6f, 18.5f, 6f, 14.5f); cubicTo(6f, 12f, 7.5f, 11f, 8.5f, 9f); cubicTo(9.5f, 11f, 11f, 10f, 12f, 3f); close() });

    fun drawable(colour: Int, size: Int) = IconDrawable(shape, colour, size)
}

/** A soft slab of clay: lit from above, a dark foot, and the ridges of a fingertip in one corner. */
class ClayDrawable(private val colour: Int, private val round: Float, private val pressed: Boolean = false, private val print: Boolean = true) : Drawable() {
    private val p = Paint(Paint.ANTI_ALIAS_FLAG); private val box = RectF(); private val face = Path()
    private var body: Shader? = null
    private val shade = lift(colour, -0.32f); private val gleam = lift(colour, 0.5f).fade(150); private val ridge = lift(colour, -0.18f).fade(90)

    override fun onBoundsChange(b: Rect) {
        val lip = minOf(b.height() * 0.09f, round * 0.5f); box.set(b.left + 1f, b.top + (if (pressed) lip * 0.7f else 0f) + 1, b.right - 1f, b.bottom - (if (pressed) lip * 0.3f else lip) - 1)
        body = LinearGradient(0f, box.top, 0f, box.bottom, intArrayOf(lift(colour, 0.2f), colour, lift(colour, -0.08f)), floatArrayOf(0f, 0.4f, 1f), Shader.TileMode.CLAMP)
        val r = minOf(round, box.height() / 2); face.rewind(); face.addRoundRect(box, r, r, Path.Direction.CW)
    }

    override fun draw(c: Canvas) {
        val r = minOf(round, box.height() / 2)
        p.style = Paint.Style.FILL; p.shader = null; p.color = shade; c.drawRoundRect(box.left, box.top + r * 0.3f, box.right, bounds.bottom - 1f, r, r, p)
        p.shader = body; c.drawPath(face, p); p.shader = null
        c.save(); c.clipPath(face); p.style = Paint.Style.STROKE
        if (print) { p.color = ridge; p.strokeWidth = maxOf(1f, r * 0.05f); val x = box.right - r * 0.9f; val y = box.bottom + r * 0.1f; for (i in 1..7) c.drawOval(x - r * 0.17f * i, y - r * 0.22f * i, x + r * 0.17f * i, y + r * 0.22f * i, p) }
        c.restore()
        p.color = gleam; p.strokeWidth = maxOf(2f, r * 0.09f); p.strokeCap = Paint.Cap.ROUND; val e = r * 0.24f
        c.drawArc(box.left + e, box.top + e, box.left + e + r * 1.3f, box.top + e + r * 1.3f, 190f, 80f, false, p); if (box.width() > r * 3) c.drawLine(box.left + e + r * 0.75f, box.top + e, box.left + box.width() * 0.45f, box.top + e, p)
    }

    override fun setAlpha(alpha: Int) = Unit
    override fun setColorFilter(cf: ColorFilter?) = Unit
    @Deprecated("Deprecated in Java")
    override fun getOpacity() = PixelFormat.TRANSLUCENT
}

/** Up to three stars in a row; [bits] says which are won. */
class StarsDrawable(private val size: Int, private val gap: Int) : Drawable() {
    var bits = 0; set(v) { field = v; invalidateSelf() }
    private val p = Paint(Paint.ANTI_ALIAS_FLAG); private val path = Path()
    override fun getIntrinsicWidth() = size * 3 + gap * 2
    override fun getIntrinsicHeight() = size
    override fun draw(c: Canvas) {
        for (i in 0..2) {
            starPath(path, bounds.left + size / 2f + i * (size + gap), bounds.top + size * 0.53f, size * 0.5f); val on = bits shr i and 1 == 1
            p.style = Paint.Style.FILL_AND_STROKE; p.strokeJoin = Paint.Join.ROUND; p.strokeWidth = size * 0.1f; p.color = if (on) 0xFFB8740A.toInt() else Palette.STAR_OFF; c.drawPath(path, p)
            if (on) { p.style = Paint.Style.FILL; p.color = Palette.GOLD; c.drawPath(path, p) }
        }
    }
    override fun setAlpha(alpha: Int) = Unit
    override fun setColorFilter(cf: ColorFilter?) = Unit
    @Deprecated("Deprecated in Java")
    override fun getOpacity() = PixelFormat.TRANSLUCENT
}

enum class ButtonStyle(val colour: Int, val ink: Int) { PRIMARY(0xFFF0523C.toInt(), 0xFFFFFFFF.toInt()), SECONDARY(0xFF2F86C8.toInt(), 0xFFFFFFFF.toInt()), LOCKED(0xFFC4AC90.toInt(), 0xFF8A6A54.toInt()), PLAIN(0xFFE9C48C.toInt(), Palette.INK) }

fun clayBack(c: Context, colour: Int, round: Int = 26): Drawable = StateListDrawable().apply {
    addState(intArrayOf(android.R.attr.state_pressed), ClayDrawable(lift(colour, 0.08f), c.dp(round).toFloat(), pressed = true))
    addState(intArrayOf(), ClayDrawable(colour, c.dp(round).toFloat()))
}

fun clayButton(c: Context, label: String, style: ButtonStyle, icon: Icon? = null, says: String = label, textSp: Float = 22f, onClick: () -> Unit): Button =
    gameButton(c, label, Fonts.display, says, textSp, onClick).apply { setPadding(c.dp(20), 0, c.dp(22), c.dp(6)); minWidth = c.dp(54); look(style, icon) }

fun Button.look(style: ButtonStyle, icon: Icon?, iconDp: Int = 26, colour: Int = style.colour) {
    val alone = text.isEmpty()
    val drawn = icon?.drawable(style.ink, context.dp(if (alone) iconDp + 4 else iconDp))
    dress(clayBack(context, colour), style.ink, if (alone) null else drawn)
    foreground = if (alone) drawn else null; foregroundGravity = Gravity.CENTER
}

/** One gold star. */
class OneStar(private val size: Int) : Drawable() {
    private val p = Paint(Paint.ANTI_ALIAS_FLAG); private val path = Path()
    override fun getIntrinsicWidth() = size
    override fun getIntrinsicHeight() = size
    override fun draw(c: Canvas) {
        starPath(path, bounds.exactCenterX(), bounds.exactCenterY(), bounds.width() * 0.48f)
        p.style = Paint.Style.FILL_AND_STROKE; p.strokeJoin = Paint.Join.ROUND; p.strokeWidth = bounds.width() * 0.1f; p.color = 0xFFB8740A.toInt(); c.drawPath(path, p); p.style = Paint.Style.FILL; p.color = Palette.GOLD; c.drawPath(path, p)
    }
    override fun setAlpha(alpha: Int) = Unit
    override fun setColorFilter(cf: ColorFilter?) = Unit
    @Deprecated("Deprecated in Java")
    override fun getOpacity() = PixelFormat.TRANSLUCENT
}
