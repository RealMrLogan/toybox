package io.github.realmrlogan.parlantern.screens

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.view.View
import io.github.realmrlogan.parlantern.Fonts
import io.github.realmrlogan.parlantern.Icon
import io.github.realmrlogan.parlantern.Palette
import io.github.realmrlogan.parlantern.StarsDrawable
import io.github.realmrlogan.parlantern.TicketDrawable
import io.github.realmrlogan.parlantern.coin
import io.github.realmrlogan.parlantern.fade
import io.github.realmrlogan.parlantern.play.Extra
import io.github.realmrlogan.parlantern.play.Memory
import io.github.realmrlogan.parlantern.play.Shelf
import io.github.realmrlogan.parlantern.play.Tool
import io.github.realmrlogan.parlantern.play.Ware
import io.github.realmrlogan.parlantern.scene.Art
import io.github.realmrlogan.parlantern.scene.Face
import io.github.realmrlogan.parlantern.scene.Folk
import io.github.realmrlogan.parlantern.scene.Lettering
import io.github.realmrlogan.parlantern.scene.Painter
import io.github.realmrlogan.parlantern.scene.Picture
import io.github.realmrlogan.parlantern.scene.Room
import io.github.realmrlogan.parlantern.scene.Stall
import io.github.realmrlogan.parlantern.scene.Thing
import kotlin.math.min

/** A ticket that can be pressed, with something printed on it. */
@SuppressLint("ViewConstructor")
abstract class PrintedCard(c: Context, private val colour: Int = Palette.PAPER, line: Int = 0x401D2440) : View(c) {
    protected val dp = resources.displayMetrics.density; protected val painter = Painter(); protected val p = painter.p; protected val path = Path()
    private val up = TicketDrawable(colour, 4 * dp, line); private val pushed = TicketDrawable(colour, 4 * dp, line, pressed = true)
    protected val pen = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 2.8f; strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND }
    override fun onDraw(c: Canvas) {
        val d = if (isPressed && isClickable) pushed else up; d.setBounds(0, 0, width, height); d.draw(c); if (d === pushed) c.translate(0f, 3 * dp); print(c, width.toFloat(), height - 4 * dp)
    }
    abstract fun print(c: Canvas, w: Float, h: Float)
    override fun drawableStateChanged() { super.drawableStateChanged(); invalidate() }
    protected fun icon(c: Canvas, i: Icon, x: Float, y: Float, s: Float, colour: Int, wide: Float = 2.8f) { path.rewind(); i.shape(path); pen.color = colour; pen.strokeWidth = wide; c.save(); c.translate(x - s / 2, y - s / 2); c.scale(s / 24, s / 24); c.drawPath(path, pen); c.restore() }
    protected fun price(c: Canvas, t: Lettering, x: Float, y: Float, s: Float, star: Boolean) { // coin or star, then the number
        val w = s * 1.2f + t.width; val left = x - w / 2; if (star) { stars.of = 1; stars.n = 1; c.save(); c.translate(left, y - s / 2); c.scale(s / 100f, s / 100f); stars.paint(c, 0f, 0f); c.restore() } else coin(c, left + s / 2, y, s * 0.46f, p, path)
        t.draw(c, left + s * 1.2f, y - t.height / 2)
    }
    private val stars = StarsDrawable(100, 0)
}

/** A word with its picture, and what it means. [strength] is null where that is not the point. */
@SuppressLint("ViewConstructor")
class WordCard(c: Context, private val word: String, private val says: String, private val means: String, private val art: Art, private val strength: Int?) : PrintedCard(c) {
    private var picture: Picture? = null; private var room: Room? = null
    private val a = Lettering(Fonts.bold, Palette.INK); private val b = Lettering(Fonts.text, Palette.SOFT); private val digit = Lettering(Fonts.bold, Palette.RED, centred = true)
    init {
        contentDescription = "$says, $means"
        when {
            word.startsWith("s.") -> art.behind({ Room(art) to Picture(listOf(Thing(art.ware(Ware("ball", null)))), spot = word.drop(2)) }) { room = it.first; picture = it.second; invalidate() }
            '.' !in word || word.startsWith("p.") || word.startsWith("sky.") || word == "go.fountain" -> art.behind({ art.ofWord(word)?.let { Picture(listOf(Thing(it))) } }) { picture = it; invalidate() }
        }
    }
    override fun onSizeChanged(w: Int, h: Int, ow: Int, oh: Int) {
        val hh = h - 4 * dp; val room = w - hh * 1.02f - 8 * dp; a.set(says, room, hh * 0.46f, hh * 0.3f); b.set(means, room, hh * 0.3f, hh * 0.21f); if (word.startsWith("c.")) digit.set(word.drop(2), hh, hh, hh * 0.6f)
    }
    override fun print(c: Canvas, w: Float, h: Float) {
        val m = h * 0.5f; val s = h * 0.74f
        when {
            word.startsWith("c.") -> digit.draw(c, m, m - digit.height / 2)
            word == "a.big" || word == "a.small" -> { val big = word == "a.big"; p.color = if (big) Palette.TEAL else Palette.GREY; c.drawCircle(m - s * 0.12f, m, s * 0.36f, p); p.color = if (big) Palette.GREY else Palette.TEAL; c.drawCircle(m + s * 0.36f, m + s * 0.22f, s * 0.14f, p) }
            word.startsWith("a.") -> { p.color = Palette.INK.fade(90); c.drawCircle(m, m, s * 0.41f, p); p.color = Palette.paint(word.drop(2)); c.drawCircle(m, m, s * 0.385f, p) }
            word.startsWith("go.") && word != "go.fountain" -> icon(c, when (word) { "go.left" -> Icon.LEFT; "go.right" -> Icon.RIGHT; "go.bridge" -> Icon.BRIDGE; else -> Icon.AHEAD }, m, m, s * 0.8f, Palette.RED)
            word.startsWith("t.") -> icon(c, Icon.TALK, m, m, s * 0.8f, Palette.TEAL)
            else -> picture?.let { q -> val r = room; if (r != null) painter.picture(c, q, r, m - s / 2, m - s / 2, s, s) else painter.image(c, q.things[0].art, m, m, s) }
        }
        val x = h * 1.02f; val n = strength; val tall = a.height + b.height + if (n != null) h * 0.14f else 0f; var y = (h - tall) / 2; a.draw(c, x, y); y += a.height; b.draw(c, x, y); y += b.height + h * 0.09f
        if (n != null) for (i in 0 until Memory.BEST) { p.color = if (i < n) Palette.TEAL else 0x331D2440; c.drawCircle(x + h * 0.045f + i * h * 0.125f, y, h * 0.042f, p) }
    }
}

/** One night of a town. */
@SuppressLint("ViewConstructor")
class NightCard(c: Context, private val n: Int, stars: Int, private val ear: Boolean, private val open: Boolean, next: Boolean, says: String) : PrintedCard(c, if (next) Palette.RED else if (open) Palette.PAPER else 0xFFB9AC8E.toInt(), if (next) 0x99FFFAF0.toInt() else 0x401D2440) {
    private val t = Lettering(Fonts.bold, if (next) Palette.WHITE else Palette.INK, centred = true); private val won = stars; private var s: StarsDrawable? = null; private val off = if (next) 0x40FFFFFF else 0x2E1D2440
    init { contentDescription = says; isEnabled = open; isClickable = open }
    override fun onSizeChanged(w: Int, h: Int, ow: Int, oh: Int) { t.set("$n", w * 0.8f, h * 0.55f, h * 0.44f); s = StarsDrawable((h * 0.27f).toInt(), (h * 0.02f).toInt(), off).also { it.n = won } }
    override fun print(c: Canvas, w: Float, h: Float) {
        if (!open) { icon(c, Icon.LOCK, w / 2, h / 2, h * 0.5f, 0x801D2440.toInt()); return }
        t.draw(c, w / 2, h * 0.08f); s!!.let { it.paint(c, (w - it.intrinsicWidth) / 2, h * 0.6f) }; if (ear) icon(c, Icon.EAR, w - h * 0.2f, h * 0.24f, h * 0.27f, Palette.TEAL)
    }
}

/** A town's poster, as the back of its nights. */
class PosterBack(private val dp: Float, b: Bitmap) : io.github.realmrlogan.parlantern.Drawn() {
    private val shader = BitmapShader(b, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP); private val m = Matrix(); private val bw = b.width; private val bh = b.height; private val r = RectF()
    init { p.isFilterBitmap = true }
    override fun onBoundsChange(b: android.graphics.Rect) { val k = maxOf(b.width() / bw.toFloat(), b.height() / bh.toFloat()); m.setScale(k, k); m.postTranslate((b.width() - bw * k) / 2, (b.height() - bh * k) * 0.35f); shader.setLocalMatrix(m) }
    override fun draw(c: Canvas) { r.set(bounds); val k = 12 * dp; p.shader = null; p.color = Palette.INK; c.drawRoundRect(r, k, k, p); r.inset(3 * dp, 3 * dp); p.shader = shader; c.drawRoundRect(r, k - 3 * dp, k - 3 * dp, p) }
}

/** Something the stall can wear. */
@SuppressLint("ViewConstructor")
class ExtraCard(c: Context, private val e: Extra, private val owned: Boolean, private val worn: Boolean, private val can: Boolean, says: String, art: Art) : PrintedCard(c, if (worn) 0xFFD5E8D8.toInt() else Palette.PAPER, if (worn) Palette.TEAL else 0x401D2440) {
    private var pet: Bitmap? = null; private val stall = Stall(); private val t = Lettering(Fonts.bold, if (can || owned) Palette.INK else 0xFF77705F.toInt()); private var made: Bitmap? = null
    init { contentDescription = says; if (e.shelf == Shelf.PET && e != Extra.NOBODY) art.behind({ art.picture("folk/pet-${e.name.lowercase()}") }) { pet = it; invalidate() } }
    override fun onSizeChanged(w: Int, h: Int, ow: Int, oh: Int) {
        t.set("${if (e.stars > 0) e.stars else e.price}", w.toFloat(), h * 0.2f, h * 0.17f)
        if (e.shelf == Shelf.AWNING) made = Bitmap.createBitmap((w * 0.84f).toInt(), (h * 0.5f).toInt(), Bitmap.Config.ARGB_8888).also { stall.awning(Canvas(it), e, 0f, 0f, it.width.toFloat(), it.height * 0.94f) }
    }
    override fun print(c: Canvas, w: Float, h: Float) {
        when (e.shelf) {
            Shelf.AWNING -> made?.let { c.drawBitmap(it, (w - it.width) / 2, h * 0.12f, null) }
            Shelf.LANTERN -> stall.lantern(c, e, w / 2, h * 0.05f, h * 0.66f, Palette.LIGHTS[(e.ordinal * 3) % 7], 1f)
            Shelf.PET -> if (e == Extra.NOBODY) icon(c, Icon.WHO, w / 2, h * 0.38f, h * 0.42f, 0x551D2440) else pet?.let { painter.image(c, it, w / 2, h * 0.38f, h * 0.6f) }
        }
        val y = h * 0.84f; if (worn) icon(c, Icon.OK, w / 2, y, h * 0.2f, Palette.TEAL, 4f) else if (!owned) price(c, t, w / 2, y, h * 0.17f, e.stars > 0)
    }
}

/** Something useful that can be improved three times. */
@SuppressLint("ViewConstructor")
class ToolCard(c: Context, private val tool: Tool, private val level: Int, private val can: Boolean, private val title: String, private val text: String) : PrintedCard(c) {
    private val a = Lettering(Fonts.bold, Palette.INK); private val b = Lettering(Fonts.text, Palette.SOFT); private val t = Lettering(Fonts.bold, if (can) Palette.INK else 0xFF77705F.toInt()); private val cost = tool.prices.getOrNull(level)
    init { contentDescription = "$title, $text, $level/${tool.prices.size}" + if (cost != null) ", $cost" else "" }
    override fun onSizeChanged(w: Int, h: Int, ow: Int, oh: Int) { val x = w - h * 0.95f; a.set(title, x, h * 0.28f, h * 0.2f); b.set(text, x, h * 0.3f, h * 0.15f); if (cost != null) t.set("$cost", x, h * 0.2f, h * 0.17f) }
    override fun print(c: Canvas, w: Float, h: Float) {
        val m = h * 0.44f; p.color = 0xFFE6D3A3.toInt(); c.drawCircle(m, h / 2, h * 0.34f, p); c.save(); c.translate(m, h / 2); c.scale(h * 0.006f, h * 0.006f); thing(c); c.restore()
        val x = h * 0.86f; a.draw(c, x, h * 0.1f); b.draw(c, x, h * 0.1f + a.height); val y = h * 0.82f
        for (i in tool.prices.indices) { p.style = Paint.Style.FILL; p.color = if (i < level) Palette.TEAL else 0x331D2440; c.drawCircle(x + h * 0.07f + i * h * 0.17f, y, h * 0.06f, p) }
        if (cost != null) price(c, t, w - h * 0.42f, y, h * 0.17f, false) else icon(c, Icon.OK, w - h * 0.3f, y, h * 0.2f, Palette.TEAL, 4f)
    }
    /** About 80 across, round the middle. */
    private fun thing(c: Canvas) {
        p.style = Paint.Style.FILL; path.rewind()
        when (tool) {
            Tool.TEA -> { p.color = Palette.TEAL; path.addArc(-30f, -34f, 26f, 34f, 0f, 180f); path.close(); c.drawPath(path, p); p.style = Paint.Style.STROKE; p.strokeWidth = 7f; c.drawCircle(27f, 12f, 11f, p); p.color = 0x99FFFFFF.toInt(); p.strokeWidth = 5f; for (i in -1..1) { path.rewind(); path.moveTo(i * 14f - 2, -8f); path.rCubicTo(-8f, -9f, 8f, -13f, 0f, -24f); c.drawPath(path, p) }; p.style = Paint.Style.FILL }
            Tool.BOWL -> { for (i in -1..1) coin(c, i * 15f, -6f - (1 - i * i) * 9f, 13f, p, path); path.rewind(); p.color = Palette.RED; path.addArc(-36f, -34f, 36f, 38f, 0f, 180f); path.close(); c.drawPath(path, p); p.color = 0x33FFFFFF; c.drawRect(-34f, 2f, 34f, 9f, p) }
            Tool.GLASS -> { p.style = Paint.Style.STROKE; p.strokeCap = Paint.Cap.ROUND; p.color = 0xFF8A5231.toInt(); p.strokeWidth = 11f; c.drawLine(13f, 13f, 34f, 34f, p); p.style = Paint.Style.FILL; p.color = 0xFFBFE0EC.toInt(); c.drawCircle(-7f, -7f, 24f, p); p.style = Paint.Style.STROKE; p.strokeWidth = 7f; p.color = Palette.INK; c.drawCircle(-7f, -7f, 24f, p); p.style = Paint.Style.FILL }
        }
    }
}

/** One of the regulars, and how fond of the stall they are. */
@SuppressLint("ViewConstructor")
class FolkCard(c: Context, who: Folk, private val hearts: Int, private val met: Boolean, art: Art) : PrintedCard(c, if (met) Palette.PAPER else 0xFFB9AC8E.toInt()) {
    private var b: Bitmap? = null; private val t = Lettering(Fonts.bold, Palette.INK, centred = true); private val name = if (met) who.title else "?"
    init { contentDescription = "$name $hearts/5"; isClickable = false; if (met) art.behind({ art.folk(who, if (hearts >= 3) Face.GLAD else Face.CALM) }) { b = it; invalidate() } }
    override fun onSizeChanged(w: Int, h: Int, ow: Int, oh: Int) = t.set(name, w * 0.9f, h * 0.17f, h * 0.14f)
    override fun print(c: Canvas, w: Float, h: Float) {
        val q = b; val tall = h * 0.62f; if (q != null) { val ww = tall * q.width / q.height; rect.set((w - ww) / 2, h * 0.04f, (w + ww) / 2, h * 0.04f + tall); c.drawBitmap(q, null, rect, painter.photo) } else icon(c, Icon.WHO, w / 2, h * 0.36f, h * 0.4f, 0x551D2440)
        p.color = if (met) Palette.PAPER else 0xFFB9AC8E.toInt(); c.drawRect(w * 0.05f, h * 0.66f, w * 0.95f, h * 0.68f, p); t.draw(c, w / 2, h * 0.67f)
        val s = min(h * 0.11f, w * 0.15f); if (met) for (i in 0..4) painter.heart(c, w / 2 + (i - 2) * s * 1.15f, h * 0.9f, s, if (i < hearts) Palette.RED else 0x2E1D2440)
    }
    private val rect = RectF()
}

/** One of the players of this tablet. */
@SuppressLint("ViewConstructor")
class PlayerCard(c: Context, private val title: String, private val text: String, private val stars: Int, now: Boolean, who: Folk, art: Art) : PrintedCard(c, if (now) 0xFFD5E8D8.toInt() else Palette.PAPER, if (now) Palette.TEAL else 0x401D2440) {
    private var b: Bitmap? = null; private val a = Lettering(Fonts.bold, Palette.INK, centred = true); private val t = Lettering(Fonts.text, Palette.SOFT, centred = true); private val n = Lettering(Fonts.bold, Palette.INK); private val rect = RectF()
    init { contentDescription = "$title, $text"; art.behind({ art.folk(who, Face.GLAD) }) { b = it; invalidate() } }
    override fun onSizeChanged(w: Int, h: Int, ow: Int, oh: Int) { a.set(title, w * 0.88f, h * 0.13f, h * 0.1f); t.set(text, w * 0.88f, h * 0.17f, h * 0.07f); n.set("$stars", w * 0.5f, h * 0.1f, h * 0.08f) }
    override fun print(c: Canvas, w: Float, h: Float) {
        val s = min(w * 0.78f, h * 0.5f); p.color = 0x2E1F746E; c.drawCircle(w / 2, h * 0.3f, s / 2, p); path.rewind(); path.addCircle(w / 2, h * 0.3f, s / 2, Path.Direction.CW)
        b?.let { c.save(); c.clipPath(path); val ww = s * 0.86f; rect.set(w / 2 - ww / 2, h * 0.3f - s * 0.44f, w / 2 + ww / 2, h * 0.3f - s * 0.44f + ww * it.height / it.width); c.drawBitmap(it, null, rect, painter.photo); c.restore() }
        a.draw(c, w / 2, h * 0.585f); t.draw(c, w / 2, h * 0.585f + a.height); if (stars > 0) price(c, n, w / 2, h * 0.92f, h * 0.09f, true)
    }
}
