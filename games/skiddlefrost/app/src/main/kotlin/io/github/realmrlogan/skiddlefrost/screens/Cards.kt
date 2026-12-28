package io.github.realmrlogan.skiddlefrost.screens

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.drawable.Drawable
import android.os.Handler
import android.os.Looper
import android.view.View
import io.github.realmrlogan.gamekit.dp
import io.github.realmrlogan.skiddlefrost.Fonts
import io.github.realmrlogan.skiddlefrost.Icon
import io.github.realmrlogan.skiddlefrost.OneStar
import io.github.realmrlogan.skiddlefrost.Palette
import io.github.realmrlogan.skiddlefrost.Plain
import io.github.realmrlogan.skiddlefrost.PlateDrawable
import io.github.realmrlogan.skiddlefrost.StarsDrawable
import io.github.realmrlogan.skiddlefrost.lift
import io.github.realmrlogan.skiddlefrost.play.Hat
import io.github.realmrlogan.skiddlefrost.play.Ink
import io.github.realmrlogan.skiddlefrost.play.Level
import io.github.realmrlogan.skiddlefrost.play.Place
import io.github.realmrlogan.skiddlefrost.play.Ride
import io.github.realmrlogan.skiddlefrost.play.Run
import io.github.realmrlogan.skiddlefrost.play.Sketch
import io.github.realmrlogan.skiddlefrost.play.ThingKind
import io.github.realmrlogan.skiddlefrost.scene.Pose
import io.github.realmrlogan.skiddlefrost.scene.file
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors

/** The few pictures the cards show. All are loaded in the background when the game opens; a card that is quicker shows them a moment later. */
class CardArt(private val c: Context) {
    private val kept = ConcurrentHashMap<String, Bitmap>()
    private val waiting = ArrayList<View>()
    private val loader = Executors.newSingleThreadExecutor(); private val main = Handler(Looper.getMainLooper())

    init {
        for (n in listOf("mallow", "cup", "mug")) load("thing/$n"); load("teasel/sit"); load("teasel/cheer")
        for (p in Place.entries) { load("place/${p.file}", 4); load("place/${p.file}-frost") }; for (h in Hat.entries) load("hat/${h.file}"); for (r in Ride.entries) load("ride/${r.file}")
        later({ }) { for (v in waiting) v.invalidate(); waiting.clear() }
    }
    /** [part] 4 is a quarter of the size, for what is only shown small. */
    private fun load(path: String, part: Int = 1) = loader.execute { val b = c.assets.open("art/$path.webp").use { BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = part }) }!!; b.setHasMipMap(true); b.prepareToDraw(); kept[path] = b }
    private fun of(path: String, v: View): Bitmap? = kept[path] ?: null.also { if (v !in waiting) waiting += v }

    /** Does [work] in the background, and then [done] with it. */
    fun <T> later(work: () -> T, done: (T) -> Unit) = loader.execute { val t = work(); main.post { done(t) } }
    fun release() = loader.shutdownNow()

    fun place(p: Place, v: View) = of("place/${p.file}", v)
    fun frosted(p: Place, v: View) = of("place/${p.file}-frost", v)
    fun teasel(p: Pose, v: View) = of("teasel/${p.file}", v)
    fun cap(h: Hat, v: View) = of("hat/${h.file}", v)
    fun ride(r: Ride, v: View) = of("ride/${r.file}", v)
    fun thing(k: ThingKind, v: View) = of("thing/${k.file}", v)
}

/** One of the pictures in the middle of a button or a card, as large as fits in [size]. */
class PictureDrawable(private val size: Int, private val picture: () -> Bitmap?) : Plain() {
    private val p = Paint(Paint.FILTER_BITMAP_FLAG); private val at = RectF()
    override fun getIntrinsicWidth() = size
    override fun getIntrinsicHeight() = size
    override fun draw(c: Canvas) { val b = picture() ?: return; val k = minOf(bounds.width() / b.width.toFloat(), bounds.height() / b.height.toFloat()) / 2; val x = bounds.exactCenterX(); val y = bounds.exactCenterY(); at.set(x - b.width * k, y - b.height * k, x + b.width * k, y + b.height * k); c.drawBitmap(b, null, at, p) }
}

private fun Drawable.drawAt(c: Canvas, x: Float, y: Float) { setBounds((x - intrinsicWidth / 2f).toInt(), (y - intrinsicHeight / 2f).toInt(), (x + intrinsicWidth / 2f).toInt(), (y + intrinsicHeight / 2f).toInt()); draw(c) }

/** Something to choose from a list. */
abstract class Tile(context: Context) : View(context) {
    protected val pic = Paint(Paint.FILTER_BITMAP_FLAG)
    protected val unseen = Paint(Paint.FILTER_BITMAP_FLAG).apply { colorFilter = PorterDuffColorFilter(0xFFB3C1DC.toInt(), PorterDuff.Mode.SRC_IN) }
    protected val flat = Paint(Paint.ANTI_ALIAS_FLAG)
    protected val text = Paint(Paint.ANTI_ALIAS_FLAG).apply { typeface = Fonts.display; textAlign = Paint.Align.CENTER; color = Palette.INK }
    protected val at = RectF()
    protected fun dpf(n: Int) = context.dp(n).toFloat()

    protected fun put(c: Canvas, b: Bitmap, x: Float, y: Float, w: Float, p: Paint = pic) { val h = w * b.height / b.width; at.set(x - w / 2, y - h / 2, x + w / 2, y + h / 2); c.drawBitmap(b, null, at, p) }
    protected fun rimmed(c: Canvas, s: String, x: Float, y: Float) { text.style = Paint.Style.STROKE; text.strokeJoin = Paint.Join.ROUND; text.strokeWidth = text.textSize * 0.26f; text.color = Palette.WHITE; c.drawText(s, x, y, text); text.style = Paint.Style.FILL; text.color = Palette.INK; c.drawText(s, x, y, text) }
    override fun drawableStateChanged() { super.drawableStateChanged(); val k = if (isPressed) 0.95f else 1f; scaleX = k; scaleY = k }
}

/** A small window: its frame, and the view through it, clear or still frosted. */
abstract class WindowTile(context: Context, private val place: Place, private val art: CardArt, private val clear: Boolean, private val shut: Boolean, private val next: Boolean) : Tile(context) {
    private val glass = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply { color = 0xFFC9D8F2.toInt() }
    protected val pane = RectF()

    override fun onSizeChanged(w: Int, h: Int, ow: Int, oh: Int) {
        val e = dpf(8); pane.set(e, e, w - e, h - e); glass.shader = null
    }
    private fun look() {
        val b = (if (clear) art.place(place, this) else art.frosted(place, this)) ?: return; val m = Matrix(); val k = maxOf(pane.width() / b.width, pane.height() / b.height)
        m.setScale(k, k); m.postTranslate(pane.centerX() - b.width * k / 2, pane.centerY() - b.height * k / 2); glass.shader = BitmapShader(b, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP).apply { setLocalMatrix(m) }
    }

    override fun onDraw(c: Canvas) {
        if (glass.shader == null) look()
        val base = if (shut) 0xFF9FB0CE.toInt() else if (next) Palette.GOLD else Palette.frame(place); val r = dpf(10)
        at.set(0f, dpf(2), width.toFloat(), height.toFloat()); flat.color = lift(base, -0.45f); c.drawRoundRect(at, r, r, flat); at.set(0f, 0f, width.toFloat(), height - dpf(3)); flat.color = base; c.drawRoundRect(at, r, r, flat)
        at.set(pane); at.inset(-dpf(2), -dpf(2)); flat.color = lift(base, 0.35f); c.drawRoundRect(at, r * 0.6f, r * 0.6f, flat); c.drawRoundRect(pane, r * 0.4f, r * 0.4f, glass)
        if (shut) { flat.color = 0x8CEAF3FF.toInt(); c.drawRoundRect(pane, r * 0.4f, r * 0.4f, flat) }
    }
}

/** One window in the list, with its number and its stars. */
@SuppressLint("ViewConstructor")
class WindowCard(context: Context, val level: Level, art: CardArt, bits: Int, private val open: Boolean, next: Boolean, onClick: () -> Unit) :
    WindowTile(context, level.place, art, bits != 0, !open, next) {
    private val stars = StarsDrawable(context.dp(20), context.dp(1), off = 0x99FFFFFF.toInt()).also { it.bits = bits }
    private val lock = Icon.LOCK.drawable(Palette.SOFT, context.dp(26))
    private val number = "${level.index + 1}"

    init { isEnabled = open; setOnClickListener { onClick() }; contentDescription = if (open) "Window $number, ${Integer.bitCount(bits)} of 3 stars" else "Window $number, locked" }

    override fun onDraw(c: Canvas) {
        super.onDraw(c)
        if (!open) { lock.drawAt(c, width / 2f, height / 2f); return }
        text.textSize = height * 0.36f; rimmed(c, number, width / 2f, height * 0.53f); stars.drawAt(c, width / 2f, height * 0.75f)
    }
}

/** One of the player's own windows, with what's drawn on it, small. */
@SuppressLint("ViewConstructor")
class OwnCard(context: Context, index: Int, place: Place, art: CardArt, private val sketch: String, onClick: () -> Unit) : WindowTile(context, place, art, sketch.isNotEmpty(), false, false) {
    private val plus = "+"
    private var lines = FloatArray(0); private var inks = ByteArray(0); private var shown = FloatArray(0)
    private val line = Paint(Paint.ANTI_ALIAS_FLAG).apply { strokeCap = Paint.Cap.ROUND; style = Paint.Style.STROKE }

    init {
        setOnClickListener { onClick() }; contentDescription = if (sketch.isEmpty()) "Empty window ${index + 1}" else "My window ${index + 1}"
        if (sketch.isNotEmpty()) art.later({ Run(Level.FREE).also { Sketch.read(sketch, it) }.pane }) { p ->
            lines = FloatArray(p.n * 4) { i -> val k = i / 4; when (i % 4) { 0 -> p.x0[k]; 1 -> p.y0[k]; 2 -> p.x1[k]; else -> p.y1[k] } }; inks = p.ink.copyOf(p.n); shown = FloatArray(lines.size); place(); invalidate()
        }
    }

    override fun onSizeChanged(w: Int, h: Int, ow: Int, oh: Int) {
        super.onSizeChanged(w, h, ow, oh); place()
    }
    /** All of the drawing, in the middle of the glass. */
    private fun place() {
        if (lines.isEmpty() || width == 0) return
        var l = 1e9f; var t = 1e9f; var r = -1e9f; var b = -1e9f; for (i in lines.indices step 2) { l = minOf(l, lines[i]); r = maxOf(r, lines[i]); t = minOf(t, lines[i + 1]); b = maxOf(b, lines[i + 1]) }
        val k = minOf(pane.width() * 0.86f / maxOf(12f, r - l), pane.height() * 0.8f / maxOf(8f, b - t)); for (i in lines.indices step 2) { shown[i] = pane.centerX() + (lines[i] - (l + r) / 2) * k; shown[i + 1] = pane.centerY() + (lines[i + 1] - (t + b) / 2) * k }
    }

    override fun onDraw(c: Canvas) {
        super.onDraw(c)
        if (sketch.isEmpty()) { text.textSize = height * 0.5f; rimmed(c, plus, width / 2f, height * 0.66f); return }
        line.strokeWidth = dpf(6); line.color = Palette.WHITE; c.drawLines(shown, line)
        line.strokeWidth = dpf(3); for (i in inks.indices) { line.color = when (inks[i].toInt()) { Ink.ZIP.ordinal -> 0xFFE87600.toInt(); Ink.BOUNCE.ordinal -> 0xFFE8388C.toInt(); else -> Palette.INK }; c.drawLine(shown[i * 4], shown[i * 4 + 1], shown[i * 4 + 2], shown[i * 4 + 3], line) }
    }
}

/** A hat, or something to sit on. */
@SuppressLint("ViewConstructor")
class WearCard(context: Context, private val title: String, needsStars: Int, private val owned: Boolean, on: Boolean, private val hat: Hat?, private val ride: Ride?, private val art: CardArt) : Tile(context) {
    private val back = PlateDrawable(if (on) 0xFFFFEBA8.toInt() else if (owned) Palette.WHITE else 0xFFDCE6F6.toInt(), context.dp(4).toFloat(), round = 0.14f, ring = if (on) Palette.GOLD else 0)
    private val star = OneStar(context.dp(20)); private val needs = "$needsStars"
    init { contentDescription = when { !owned -> "$title, needs $needs stars"; on -> "$title, in use"; else -> title } }

    override fun onSizeChanged(w: Int, h: Int, ow: Int, oh: Int) = back.setBounds(0, 0, w, h)
    override fun onDraw(c: Canvas) {
        back.draw(c)
        val w = width.toFloat(); val h = height.toFloat(); val p = if (owned) pic else unseen
        if (ride != null) art.ride(ride, this)?.let { put(c, it, w / 2, h * 0.42f, minOf(w * 0.82f, h * 0.95f), p) }
        val teasel = if (hat != null) art.teasel(Pose.SIT, this) else null; val cap = if (hat != null) art.cap(hat, this) else null
        if (teasel != null && cap != null) { // on Teasel's head, near enough to see it well
            val k = minOf(w * 0.75f, h * 0.72f) / 300f; val y = h * 0.50f; c.save(); c.clipRect(0f, dpf(6), w, h * 0.74f); put(c, teasel, w / 2, y + 20 * k, 300 * k * 1.1f, p)
            c.translate(w / 2 + 6 * k * 1.1f, y + 20 * k + (222 - 150 - 172) * k * 1.1f); c.rotate(-12f); val z = k * 1.1f * 0.74f; at.set(-80 * z, -96 * z, (cap.width - 80) * z, (cap.height - 96) * z); c.drawBitmap(cap, null, at, p); c.restore()
        }
        text.textSize = h * 0.125f; val most = w * 0.86f; val long = text.measureText(title); if (owned && long > most) text.textSize *= most / long
        if (owned) c.drawText(title, w / 2, h * 0.87f, text)
        else { val half = text.measureText(needs) / 2; c.drawText(needs, w / 2 + star.intrinsicWidth * 0.6f, h * 0.87f, text); star.drawAt(c, w / 2 - half, h * 0.825f) }
    }
}
