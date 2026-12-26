package io.github.realmrlogan.jawbreaker.art

import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

/** Rust, gunmetal and soot. Yellow is kept for the player and HOT for danger. */
object Metal {
    const val SOOT = 0xFF14161A.toInt()
    const val IRON = 0xFF23272D.toInt()
    const val GUN = 0xFF3D444D.toInt()
    const val GUN_LIGHT = 0xFF66707B.toInt()
    const val STEEL = 0xFF98A3AD.toInt()
    const val STEEL_LIGHT = 0xFFDDE3E8.toInt()
    const val RUST = 0xFFA9532A.toInt()
    const val RUST_DARK = 0xFF552A18.toInt()
    const val YELLOW = 0xFFF7C11E.toInt()
    const val YELLOW_DARK = 0xFFB4760A.toInt()
    const val HOT = 0xFFFF6A1F.toInt()
    const val GLOW = 0xFFFFD27A.toInt()
    const val GREEN = 0xFF8FCB5B.toInt()
}

/** The stencil face used for every word and number; loaded once from the assets. */
object Fonts { lateinit var stencil: Typeface }

fun mix(a: Int, b: Int, t: Float): Int {
    fun ch(shift: Int) = (((a ushr shift) and 255) + ((((b ushr shift) and 255) - ((a ushr shift) and 255)) * t)).toInt() shl shift
    return ch(24) or ch(16) or ch(8) or ch(0)
}

fun fade(color: Int, alpha: Float) = (color and 0xFFFFFF) or ((alpha.coerceIn(0f, 1f) * 255).toInt() shl 24)

fun solid(color: Int) = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color }
/** For a paint that gets a shader: the paint's own alpha dims the shader, so it has to be opaque. */
fun shaded() = solid(Metal.SOOT)
fun line(color: Int, width: Float) = solid(color).apply {
    style = Paint.Style.STROKE; strokeWidth = width; strokeJoin = Paint.Join.ROUND; strokeCap = Paint.Cap.ROUND
}
fun text(color: Int, align: Paint.Align = Paint.Align.CENTER) = solid(color).apply { typeface = Fonts.stencil; textAlign = align }

/** Draws [s] with its middle at [cy]. */
fun Canvas.label(s: String, x: Float, cy: Float, size: Float, paint: Paint) {
    paint.textSize = size
    drawText(s, x, cy - (paint.ascent() + paint.descent()) / 2, paint)
}

fun polygon(vararg p: Float) = Path().apply {
    moveTo(p[0], p[1])
    for (i in 2 until p.size step 2) lineTo(p[i], p[i + 1])
    close()
}

/** A cog outline of [teeth] teeth, centred on 0,0. */
fun cog(radius: Float, teeth: Int, depth: Float) = Path().apply {
    val step = 2 * PI / teeth
    for (i in 0 until teeth) {
        val a = i * step
        for ((k, r) in listOf(0.0 to radius - depth, 0.18 to radius, 0.5 to radius, 0.68 to radius - depth)) {
            val px = (cos(a + k * step) * r).toFloat(); val py = (sin(a + k * step) * r).toFloat()
            if (i == 0 && k == 0.0) moveTo(px, py) else lineTo(px, py)
        }
    }
    close()
}

/** A five-pointed star of radius 1. */
fun starShape() = polygon(*FloatArray(20) {
    val a = PI / 5 * (it / 2) - PI / 2
    val r = if (it / 2 % 2 == 0) 1.0 else 0.45
    ((if (it % 2 == 0) cos(a) else sin(a)) * r).toFloat()
})

/**
 * A steel plate: lit from above, outlined in soot, with rivets just inside its edges.
 * Everything is built once, so drawing it allocates nothing.
 */
class Plate(private val points: FloatArray, light: Int, dark: Int, private val edge: Float = 0.06f, rivetGap: Float = 0.32f) {
    private val path = polygon(*points)
    private val fill = solid(light).apply {
        val ys = points.filterIndexed { i, _ -> i % 2 == 1 }
        shader = LinearGradient(0f, ys.min(), 0f, ys.max(), light, dark, Shader.TileMode.CLAMP)
    }
    private val outline = line(Metal.SOOT, edge)
    private val shine = line(fade(Metal.STEEL_LIGHT, 0.55f), edge * 0.45f)
    private val rivet = solid(mix(light, Metal.STEEL_LIGHT, 0.45f))
    private val rivetShade = solid(fade(Metal.SOOT, 0.6f))
    private val rivets: FloatArray

    init {
        val n = points.size / 2
        var cx = 0f; var cy = 0f
        for (i in 0 until n) { cx += points[2 * i] / n; cy += points[2 * i + 1] / n }
        val out = ArrayList<Float>()
        for (i in 0 until n) {
            val ax = points[2 * i]; val ay = points[2 * i + 1]
            val bx = points[2 * ((i + 1) % n)]; val by = points[2 * ((i + 1) % n) + 1]
            val len = hypot(bx - ax, by - ay)
            val count = (len / rivetGap).toInt()
            for (k in 0 until count) {
                val t = (k + 0.5f) / count
                val px = ax + (bx - ax) * t; val py = ay + (by - ay) * t
                val d = hypot(cx - px, cy - py)
                if (d > edge * 4) { out += px + (cx - px) / d * edge * 1.9f; out += py + (cy - py) / d * edge * 1.9f }
            }
        }
        rivets = out.toFloatArray()
    }

    fun draw(c: Canvas) {
        c.drawPath(path, fill)
        c.drawPath(path, outline)
        c.drawLine(points[0], points[1] + edge * 0.7f, points[2], points[3] + edge * 0.7f, shine)
        for (i in rivets.indices step 2) {
            c.drawCircle(rivets[i], rivets[i + 1] + edge * 0.25f, edge * 0.55f, rivetShade)
            c.drawCircle(rivets[i], rivets[i + 1], edge * 0.45f, rivet)
        }
    }
}

/** A flat panel for the screens: bolted corners and a pressed-in face. */
class Panel(light: Int, dark: Int) {
    private val face = solid(light)
    private val rim = solid(Metal.SOOT)
    private val shine = line(fade(Metal.STEEL_LIGHT, 0.4f), 1f)
    private val bolt = line(Metal.STEEL, 1f)
    private val slot = line(Metal.SOOT, 1f)
    private val heads = FloatArray(8); private val slots = FloatArray(16) // drawn four at a time
    private val shade = LinearGradient(0f, 0f, 0f, 1f, light, dark, Shader.TileMode.CLAMP) // one pixel tall, stretched over whatever is drawn
    private val stretch = Matrix()

    fun draw(c: Canvas, r: RectF, u: Float, bolts: Boolean = true) {
        val round = 6 * u
        stretch.setScale(1f, r.height()); stretch.postTranslate(0f, r.top)
        shade.setLocalMatrix(stretch); face.shader = shade
        c.drawRoundRect(r.left - 2.5f * u, r.top - 2.5f * u, r.right + 2.5f * u, r.bottom + 4.5f * u, round * 1.3f, round * 1.3f, rim)
        c.drawRoundRect(r.left, r.top, r.right, r.bottom, round, round, face)
        shine.strokeWidth = 1.6f * u
        c.drawLine(r.left + round, r.top + 1.5f * u, r.right - round, r.top + 1.5f * u, shine)
        if (!bolts) return
        bolt.strokeWidth = 7.2f * u; slot.strokeWidth = 1.2f * u
        for (i in 0..3) {
            val x = if (i % 2 == 0) r.left + 9 * u else r.right - 9 * u
            val y = if (i < 2) r.top + 9 * u else r.bottom - 9 * u
            heads[2 * i] = x; heads[2 * i + 1] = y
            slots[4 * i] = x - 2.2f * u; slots[4 * i + 1] = y - 1.5f * u; slots[4 * i + 2] = x + 2.2f * u; slots[4 * i + 3] = y + 1.5f * u
        }
        c.drawPoints(heads, bolt); c.drawLines(slots, slot)
    }
}

/** The bolt that stands for money: a hex nut seen from the front. */
class BoltIcon(/** How many pixels its radius takes; see [Sprite]. */ pixels: Float = 0f) {
    private val nut = Path().apply {
        for (i in 0 until 6) {
            val a = PI / 3 * i
            val x = cos(a).toFloat(); val y = sin(a).toFloat()
            if (i == 0) moveTo(x, y) else lineTo(x, y)
        }
        close()
    }
    private val fill = solid(Metal.GLOW).apply {
        shader = LinearGradient(0f, -1f, 0f, 1f, Metal.STEEL_LIGHT, 0xFFC98A2B.toInt(), Shader.TileMode.CLAMP)
    }
    private val outline = line(Metal.SOOT, 0.22f)
    private val hole = solid(Metal.IRON)

    fun draw(c: Canvas, x: Float, y: Float, r: Float, turn: Float = 0f) {
        c.save()
        c.translate(x, y); c.scale(r, r); c.rotate(turn)
        face.draw(c)
        c.restore()
    }
    private val face = Sprite.round(1.2f, pixels) { c -> c.drawPath(nut, outline); c.drawPath(nut, fill); c.drawCircle(0f, 0f, 0.42f, hole) }
}
