package io.github.realmrlogan.sandyclaws.play

import android.content.Context
import android.content.pm.ApplicationInfo
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import android.view.Choreographer
import android.view.MotionEvent
import android.view.View
import io.github.realmrlogan.sandyclaws.Fonts
import io.github.realmrlogan.sandyclaws.Palette
import io.github.realmrlogan.sandyclaws.Sound
import kotlin.math.PI
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

private const val SAND_BELOW = 1.64f      // metres of beach under the castle's feet
private const val PICTURE_GROUND = 8.36f  // where that line sits in the beach picture, in metres from its top
private const val POP_S = 1.3f            // a crab's hop and scuttle to the sea
private const val CRUMB_S = 0.9f
private const val SEA_UP = 2.9f           // the shoreline, in metres above the sand line
private const val SPLASH_S = 0.35f
private const val STAR_FLY_S = 0.7f       // the golden starfish on its way up to the score
private const val DOT_GAP_S = 0.07
private const val MAX_CRUMBS = 120
private const val CRAB_FEET = 144f / 156   // how far down its picture a crab's feet are
private const val CRAB_SIZE = 0.78f

/** Looks only: a bit thrown up when something breaks or splashes. Recycled, so breaking things allocates nothing. */
private class Crumb {
    var x = 0f; var y = 0f; var vx = 0f; var vy = 0f; var turn = 0f; var spin = 0f
    var age = CRUMB_S; var size = 1f; var pic: Bitmap? = null
}

/** Looks only: a popped crab on its way to the sea. */
private class Runaway(val pic: Bitmap, val hat: Bitmap?, val x: Float, val y: Float) { var age = 0f }

/** Looks only: something shown for a moment where it happened. */
private class Flash { var x = 0f; var y = 0f; var age = Float.MAX_VALUE }

/**
 * Humble view: draws a [Play], turns drags into pulls and taps into powers. Both work anywhere on the screen, so small
 * hands needn't hit the shell.
 * [onPhase] gets every change of phase, so the screen can show its buttons.
 */
class PlayView(
    c: Context,
    private val sprites: Sprites,
    private val beach: Bitmap,
    private val sound: (Sound, Float) -> Unit,
    private val onPhase: (Play) -> Unit,
) : View(c), PlayEvents {
    private val pics = Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG)
    private val line = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND }
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    private val m = Matrix()

    private lateinit var play: Play
    private var shown = Phase.AIMING
    private val crumbs = Array(MAX_CRUMBS) { Crumb() }
    private var nextCrumb = 0
    private val runaways = mutableListOf<Runaway>()
    private val splash = Flash()
    private val star = Flash()
    private var sinceEnd = 0f
    private var clock = 0f

    // The screen: px per metre, the left edge of the 16 m stage, and the sand line.
    private var s = 1f
    private var left = 0f
    private var ground = 0f

    private var finger = MotionEvent.INVALID_POINTER_ID
    private var downX = 0f
    private var downY = 0f

    // Paced by the display's vsync, like Flapjack, so motion is even.
    private var vsyncNs = 0L
    private var lastNs = 0L
    private var waiting = false
    private val nextFrame = Choreographer.FrameCallback { t -> waiting = false; vsyncNs = t; invalidate() }

    // Debug builds show frame rate, to check the slowest tablet.
    private val meter = if (c.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0) FrameMeter() else null

    fun start(level: Level, failedTries: Int) {
        play = Play(level, failedTries, this)
        shown = play.phase
        runaways.clear()
        for (k in crumbs) k.age = CRUMB_S
        sinceEnd = 0f
        splash.age = SPLASH_S; star.age = STAR_FLY_S
        finger = MotionEvent.INVALID_POINTER_ID
        onPhase(play)
        invalidate()
    }

    override fun onSizeChanged(w: Int, h: Int, ow: Int, oh: Int) {
        s = min(w / VIEW_W.toFloat(), h / VIEW_H.toFloat())
        left = (w - VIEW_W.toFloat() * s) / 2
        ground = h - SAND_BELOW * s // spare height goes to the sky
    }

    private fun sx(x: Float) = left + x * s
    private fun sy(y: Float) = ground - y * s

    // ---- Input ----

    override fun onTouchEvent(e: MotionEvent): Boolean {
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN -> when (play.phase) {
                Phase.AIMING -> { finger = e.getPointerId(0); downX = e.x; downY = e.y }
                Phase.FLYING -> if (play.usePower()) performClick()
                else -> {}
            }
            MotionEvent.ACTION_MOVE -> { // other fingers, or a resting palm, are ignored
                val i = e.findPointerIndex(finger)
                if (i >= 0) play.pullTo(((e.getX(i) - downX) / s).toDouble(), ((downY - e.getY(i)) / s).toDouble())
            }
            MotionEvent.ACTION_UP -> letGo()
            MotionEvent.ACTION_POINTER_UP -> if (e.getPointerId(e.actionIndex) == finger) letGo()
            MotionEvent.ACTION_CANCEL -> { play.cancelPull(); finger = MotionEvent.INVALID_POINTER_ID }
        }
        invalidate()
        return true
    }

    private fun letGo() {
        if (finger == MotionEvent.INVALID_POINTER_ID) return
        finger = MotionEvent.INVALID_POINTER_ID
        if (play.release()) performClick()
    }

    override fun performClick() = super.performClick()

    // ---- What the rules report ----

    override fun thrown(ammo: Ammo) = sound(Sound.FLING, 1f)

    override fun power(shell: Thing) { if ((shell.kind as Shell).ammo != Ammo.BALLOON) sound(Sound.POWER, 1f) }

    override fun thud(strength: Double) = sound(Sound.THUD, min(1f, strength.toFloat() / 8))

    override fun splash(x: Double, y: Double) {
        splash.x = x.toFloat(); splash.y = y.toFloat(); splash.age = 0f
        repeat(12) { scatter(sprites.drops.random(), x, y, 0.8, 0.8, 4.0) }
        sound(Sound.SPLASH, 1f)
    }

    override fun broke(block: Thing) {
        val kind = block.kind as Block
        val bits = sprites.crumbs(block, kind)
        repeat(8) { scatter(bits.random(), block.x(1.0), block.y(1.0), kind.w * 0.4, kind.h * 0.4) }
        sound(when (kind.material) { Material.SAND -> Sound.SAND; Material.WOOD -> Sound.WOOD; Material.GLASS -> Sound.GLASS }, 1f)
    }

    override fun lostHat(crab: Thing) {
        val pic = if ((crab.kind as Critter).crab == Crab.KING) sprites.crown else sprites.bucket
        scatter(pic, crab.x(1.0), crab.y(1.0) + 0.7, 0.05, 0.05)
        sound(Sound.POP, 0.6f)
    }

    override fun popped(crab: Thing) {
        val kind = (crab.kind as Critter).crab
        // Leaving by its last bump, a bucket or king crab has no hat any more, unless it fell off the beach with it on.
        val plain = kind == Crab.PLAIN || crab.bumps == 0
        runaways += Runaway(
            sprites.crabs.getValue(if (plain) Crab.PLAIN else kind).popped, if (kind == Crab.PLAIN) sprites.hat else null,
            crab.x(1.0).toFloat(), crab.y(1.0).toFloat(),
        )
        sound(Sound.POP, 1f)
    }

    override fun gotStar(star: Thing) {
        this.star.x = star.x(1.0).toFloat(); this.star.y = star.y(1.0).toFloat(); this.star.age = 0f
        sound(Sound.STAR, 1f)
    }

    override fun shellGone(shell: Thing) = repeat(4) {
        scatter(sprites.crumbs(shell, Block(Material.SAND, Shape.BLOCK)).random(), shell.x(1.0), shell.y(1.0), 0.2, 0.2)
    }

    private fun scatter(pic: Bitmap, x: Double, y: Double, rx: Double, ry: Double, speed: Double = 2.5) {
        val r = Random
        crumbs[nextCrumb].apply {
            this.pic = pic
            this.x = (x + r.nextDouble(-rx, rx)).toFloat(); this.y = (y + r.nextDouble(-ry, ry)).toFloat()
            vx = r.nextDouble(-speed, speed).toFloat(); vy = r.nextDouble(0.5, 2 + speed).toFloat()
            turn = r.nextFloat() * 360; spin = r.nextDouble(-400.0, 400.0).toFloat()
            size = r.nextDouble(0.8, 1.4).toFloat(); age = 0f
        }
        nextCrumb = (nextCrumb + 1) % MAX_CRUMBS
    }

    // ---- Drawing ----

    override fun onDraw(c: Canvas) {
        val now = if (vsyncNs != 0L) vsyncNs else System.nanoTime()
        val dt = if (lastNs == 0L) 0f else ((now - lastNs) / 1e9f).coerceIn(0f, 1 / 20f) // no jump after a stall
        lastNs = now
        val began = System.nanoTime()

        play.step(dt)
        val lively = animate(dt)
        if (play.phase != shown) { shown = play.phase; post { onPhase(play) } } // buttons can't change mid-draw
        paint(c)

        if (play.moving || lively) {
            meter?.frame(dt, System.nanoTime() - began)
            if (!waiting) { waiting = true; Choreographer.getInstance().postFrameCallback(nextFrame) }
        } else { vsyncNs = 0L; lastNs = 0L } // an idle beach costs no battery
    }

    /** Moves the looks-only things on. True while any of them is still going. */
    private fun animate(dt: Float): Boolean {
        var lively = false
        for (k in crumbs) if (k.age < CRUMB_S) {
            k.age += dt; k.vy -= 11f * dt; k.x += k.vx * dt; k.y += k.vy * dt; k.turn += k.spin * dt
            if (k.y < 0.05f) { k.y = 0.05f; k.vx = 0f; k.vy = 0f; k.spin = 0f }
            lively = true
        }
        for (i in runaways.indices.reversed()) {
            runaways[i].age += dt
            if (runaways[i].age >= POP_S) runaways.removeAt(i)
            lively = true
        }
        if (splash.age < SPLASH_S) { splash.age += dt; lively = true }
        if (star.age < STAR_FLY_S) { star.age += dt; lively = true }
        if (play.phase == Phase.WON && sinceEnd < 2f) { sinceEnd += dt; lively = true }
        clock += dt
        return lively
    }

    private fun paint(c: Canvas) {
        beach(c)
        if (play.phase == Phase.AIMING) dots(c)
        spareShells(c)
        val worried = play.phase == Phase.FLYING || play.willThrow
        val t = play.blend
        for (i in play.things.indices) {
            val o = play.things[i]
            val x = o.x(t).toFloat()
            val y = o.y(t).toFloat()
            val turn = -Math.toDegrees(o.angle(t)).toFloat() // screens turn the other way
            when (val k = o.kind) {
                is Block -> picture(c, sprites.block(o, k), x, y, turn)
                is Critter -> {
                    val faces = sprites.faces(o, k.crab)
                    crab(c, if (worried) faces.worried else faces.happy, sprites.hat.takeIf { k.crab == Crab.PLAIN }, x, y, turn)
                }
                is Star -> picture(c, sprites.starfish, x, y, turn, 0.75f)
                is Shell -> {
                    if (play.hasPower) powerRing(c, x, y)
                    picture(c, sprites.ammo.getValue(k.ammo), x, y, turn, if (k.small) 0.65f else 1f)
                }
            }
        }
        slingshot(c)
        if (splash.age < SPLASH_S) picture(c, sprites.splash, splash.x, splash.y, 0f, 0.4f + 0.75f * splash.age / SPLASH_S)
        for (k in crumbs) if (k.age < CRUMB_S) k.pic?.let { picture(c, it, k.x, k.y, k.turn, k.size * min(1f, (CRUMB_S - k.age) * 4)) }
        for (r in runaways) runaway(c, r)
        if (star.age < STAR_FLY_S) flyingStar(c)
        if (play.phase == Phase.WON) starfish(c)
        meter?.draw(c, width - 12f * resources.displayMetrics.density, height - 12f * resources.displayMetrics.density)
    }

    private fun beach(c: Canvas) {
        c.drawColor(Palette.SKY)
        val pic = beach
        val pxPerM = pic.width / VIEW_W.toFloat()
        // Big enough to cover the screen on both sides of the sand line.
        val k = max(width / VIEW_W.toFloat(), max(ground / PICTURE_GROUND, (height - ground) / SAND_BELOW))
        m.setScale(k / pxPerM, k / pxPerM)
        m.postTranslate((width - VIEW_W.toFloat() * k) / 2, ground - PICTURE_GROUND * k)
        c.drawBitmap(pic, m, pics)
    }

    /** Draws [pic] centred on a spot, turned by [deg] clockwise. */
    private fun picture(c: Canvas, pic: Bitmap, x: Float, y: Float, deg: Float, size: Float = 1f) {
        val k = s / SPRITE_PX * size
        m.setTranslate(-pic.width / 2f, -pic.height / 2f)
        m.postScale(k, k)
        m.postRotate(deg)
        m.postTranslate(sx(x), sy(y))
        c.drawBitmap(pic, m, pics)
    }

    /** The picture is taller than the body that gets hit: claws, eyes and hats stick out of the top. */
    private fun crab(c: Canvas, pic: Bitmap, hat: Bitmap?, x: Float, y: Float, deg: Float, size: Float = 1f) {
        val k = s / SPRITE_PX * CRAB_SIZE * size
        m.setTranslate(-pic.width / 2f, -pic.height * CRAB_FEET)
        m.postScale(k, k)
        m.postTranslate(0f, CRAB_H.toFloat() / 2 * s * size)
        m.postRotate(deg)
        m.postTranslate(sx(x), sy(y))
        c.drawBitmap(pic, m, pics)
        if (hat != null) c.drawBitmap(hat, m, pics) // drawn on the same canvas as the crabs
    }

    /** Hops up, then scuttles away up the beach, getting smaller, until it reaches the sea. */
    private fun runaway(c: Canvas, r: Runaway) {
        val t = r.age / POP_S
        val run = ((t - 0.35f) / 0.65f).coerceIn(0f, 1f)
        val hop = sin(min(1f, t / 0.35f) * PI.toFloat()) * 1.1f
        val y = r.y + hop + (SEA_UP - r.y) * run
        val wiggle = if (run > 0) sin(r.age * 40) * 8 else r.age * 360 / (0.35f * POP_S)
        crab(c, r.pic, r.hat, r.x + run * 0.8f, y, wiggle, 1 - 0.72f * run)
    }

    /** A pulsing ring round a shell whose power is ready: tap now. */
    private fun powerRing(c: Canvas, x: Float, y: Float) {
        line.color = Palette.PAPER
        line.strokeWidth = 0.08f * s
        c.drawCircle(sx(x), sy(y), (0.62f + 0.1f * sin(clock * 14)) * s, line)
    }

    /** What is left to throw, next one nearest the slingshot. */
    private fun spareShells(c: Canvas) {
        val from = play.thrown + if (play.phase == Phase.AIMING) 1 else 0
        for (i in from until play.level.throws.size) {
            picture(c, sprites.ammo.getValue(play.level.throws[i]), 2.4f - (i - from) * 0.62f, -0.6f, 0f, 0.62f)
        }
    }

    private fun slingshot(c: Canvas) {
        val pic = sprites.slingshot
        val k = s / SPRITE_PX
        val x = SLING_X.toFloat()
        val loaded = play.loaded.takeIf { play.phase == Phase.AIMING }?.let { sprites.ammo.getValue(it) }
        val px = x + play.pullX.toFloat()
        val py = SLING_Y.toFloat() + play.pullY.toFloat()
        // Elastic: the far strand goes behind the shell, the near one in front.
        line.color = sprites.elastic
        line.strokeWidth = 0.13f * s
        val tipY = SLING_Y.toFloat() - 0.08f
        if (loaded != null) c.drawLine(sx(x + 0.56f), sy(tipY), sx(px), sy(py - 0.1f), line)
        m.setTranslate(-pic.width / 2f, -pic.height * 0.96f)
        m.postScale(k, k)
        m.postTranslate(sx(x), sy(-0.12f))
        c.drawBitmap(pic, m, pics)
        if (loaded != null) {
            picture(c, loaded, px, py, 0f)
            c.drawLine(sx(x - 0.54f), sy(tipY), sx(px - 0.05f), sy(py - 0.3f), line)
        } else c.drawLine(sx(x - 0.54f), sy(tipY), sx(x + 0.56f), sy(tipY), line)
    }

    private fun dots(c: Canvas) {
        if (!play.willThrow) return
        val end = play.aimSeconds
        var t = DOT_GAP_S * 2
        while (t < end) {
            val x = sx(play.aimX(t).toFloat())
            val y = sy(play.aimY(t).toFloat())
            val r = 0.085f * s
            fill.color = Palette.INK; c.drawCircle(x, y, r * 1.45f, fill)
            fill.color = Palette.PAPER; c.drawCircle(x, y, r, fill)
            t += DOT_GAP_S
        }
    }

    /** The three starfish of the level: earned ones pop in one after the other, the rest are shadows. */
    private fun starfish(c: Canvas) {
        for (i in 0..2) {
            val x = VIEW_W.toFloat() / 2 + (i - 1) * 2.1f
            val y = if (i == 1) 6.7f else 6.4f
            val turn = (i - 1) * 8f
            pics.alpha = 70
            picture(c, sprites.starfish, x, y, turn, 1.7f)
            pics.alpha = 255
            val earned = when (i) { 0 -> true; 1 -> play.throwsLeft > 0; else -> play.gotStar }
            val t = ((sinceEnd - 0.2f - i * 0.35f) / 0.35f).coerceIn(0f, 1f)
            if (earned && t > 0) picture(c, sprites.starfish, x, y, turn, 1.7f * (t + 0.35f * sin(t * PI.toFloat())))
        }
    }

    private fun flyingStar(c: Canvas) {
        val t = star.age / STAR_FLY_S
        picture(c, sprites.starfish, star.x, star.y + 2.2f * sin(t * PI.toFloat() / 2), t * 360, 0.75f * (1 + t) * min(1f, (1 - t) * 4))
    }

    override fun onDetachedFromWindow() {
        Choreographer.getInstance().removeFrameCallback(nextFrame)
        waiting = false
        super.onDetachedFromWindow()
    }
}

/** Frames per second and the worst simulate-and-draw time, over the last second of movement. */
private class FrameMeter {
    private val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Palette.INK; typeface = Fonts.display; textAlign = Paint.Align.RIGHT }
    private var frames = 0
    private var time = 0f
    private var worst = 0L
    private var text = ""

    fun frame(dt: Float, workNs: Long) {
        frames++; time += dt; worst = max(worst, workNs)
        if (time < 1f) return
        text = "%.0f fps · worst %.1f ms".format(frames / time, worst / 1e6)
        frames = 0; time = 0f; worst = 0
    }

    fun draw(c: Canvas, right: Float, bottom: Float) {
        p.textSize = c.height / 40f
        c.drawText(text, right, bottom, p)
    }
}
