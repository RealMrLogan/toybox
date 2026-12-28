package io.github.realmrlogan.fibbercake.screens

import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.ApplicationInfo
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.os.Handler
import android.os.Looper
import android.view.Choreographer
import android.view.MotionEvent
import android.view.View
import io.github.realmrlogan.fibbercake.Fonts
import io.github.realmrlogan.fibbercake.Palette
import io.github.realmrlogan.fibbercake.fade
import io.github.realmrlogan.fibbercake.play.Event
import io.github.realmrlogan.fibbercake.play.Filling
import io.github.realmrlogan.fibbercake.play.Hunt
import io.github.realmrlogan.fibbercake.play.Knife
import io.github.realmrlogan.fibbercake.play.Level
import io.github.realmrlogan.fibbercake.play.Line
import io.github.realmrlogan.fibbercake.play.Maker
import io.github.realmrlogan.fibbercake.play.Outlines
import io.github.realmrlogan.fibbercake.play.Piece
import io.github.realmrlogan.fibbercake.play.Rush
import io.github.realmrlogan.fibbercake.play.Stage
import io.github.realmrlogan.fibbercake.play.What
import io.github.realmrlogan.fibbercake.play.Wish
import io.github.realmrlogan.fibbercake.play.World
import io.github.realmrlogan.fibbercake.scene.HuntArt
import io.github.realmrlogan.fibbercake.scene.HuntScene
import io.github.realmrlogan.fibbercake.scene.Layout
import io.github.realmrlogan.fibbercake.scene.Scene
import io.github.realmrlogan.fibbercake.scene.StageArt
import io.github.realmrlogan.fibbercake.scene.TitleArt
import io.github.realmrlogan.fibbercake.scene.TitleShow
import io.github.realmrlogan.fibbercake.scene.picture
import java.util.concurrent.Executors
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random

private const val MAX_FRAME_S = 1f / 20 // after a stall things slow down rather than jump
private const val AFTER_WON_S = 1.5f    // everybody is happy for a moment before the card comes
private const val AFTER_STUCK_S = 1.5f
private const val HINT_S = 7f           // how long the words at the start of a level stay
private const val TAP_DP = 14f          // a finger that moves less than this has only tapped

/** Runs the clock, takes the player's strokes and draws the table. Everything but loading is on the main thread. */
@SuppressLint("ViewConstructor")
class PlayView(context: Context, private val sounds: Sounds, private val ended: Ended) : View(context) {
    interface Ended { fun stage(s: Stage); fun hunt(h: Hunt); fun rush(r: Rush); fun missed(s: Stage) }

    private val dp = resources.displayMetrics.density
    private val loader = Executors.newSingleThreadExecutor()
    private val main = Handler(Looper.getMainLooper())
    val outlines by lazy { context.assets.open("outlines.txt").bufferedReader().use { Outlines(it.readText()) } }
    private val play: (String) -> Unit = { sounds.play(it) }
    private val scene = Scene(dp, play); private val huntScene = HuntScene(dp, play); private val show = TitleShow(dp)

    var stage: Stage? = null; private set
    var hunt: Hunt? = null; private set
    var rush: Rush? = null; private set
    private var stageArt: StageArt? = null; private var huntArt: HuntArt? = null; private var titleArt: TitleArt? = null
    private var world = World.CAFE; private var filling = Filling.VICTORIA; private var knife = Knife.CAKE; private var fillings = listOf(Filling.VICTORIA)
    private var eyes: Bitmap? = null
    /** The last table, shown while the next things are fetched. */
    private var cloth: Bitmap? = null
    /** The Late Rush's next cake isn't ready yet. The last one stays in the picture until it is. */
    private var baking = false
    private var loading = 0; private var ready = false
    /** Keeps everything where it is, under the pause card. */
    var held = false
    var safeLeft = 0f; private set
    var safeRight = 0f; private set
    private var after = -1f; private var lastNs = 0L; private var awake = false
    private var hint: String? = null; private var hintT = 0f
    private var served = "0"; private var rushT = 0f
    private val meter = if (context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0) FrameMeter() else null
    private val see: (Event) -> Unit = { e -> val s = stage; val a = stageArt; if (s != null && a != null) { scene.see(e, s, a); if (e.what == What.WON) after = AFTER_WON_S; if (e.what == What.STUCK) after = AFTER_STUCK_S } }

    private val frame = object : Choreographer.FrameCallback {
        override fun doFrame(ns: Long) {
            if (!awake) return
            val dt = if (lastNs == 0L) 0f else (ns - lastNs) / 1e9f
            lastNs = ns; meter?.frame(dt)
            advance(dt.coerceIn(0f, MAX_FRAME_S)); invalidate()
            if (!held) Choreographer.getInstance().postFrameCallback(this) // nothing moves under the pause card
        }
    }

    fun wake() { if (awake) return; awake = true; lastNs = 0L; Choreographer.getInstance().postFrameCallback(frame) }
    fun sleep() { awake = false; Choreographer.getInstance().removeFrameCallback(frame) }
    private fun nudge() { if (awake) { lastNs = 0L; Choreographer.getInstance().run { removeFrameCallback(frame); postFrameCallback(frame) } } }
    fun release() { sleep(); loader.shutdown() }
    fun clearOfCamera(left: Float, right: Float) { if (left == safeLeft && right == safeRight) return; safeLeft = left; safeRight = right; load() }
    fun carryOn() { held = false; nudge() }

    // ---- What is on the screen

    private fun clear() { stage = null; stageArt = null; baking = false; hunt = null; rush = null; held = false; after = -1f; letGo(); scene.reset(); huntScene.reset(); hint = null }
    fun look(f: Filling, k: Knife, owned: List<Filling>) { filling = f; knife = k; fillings = owned }

    fun rest(at: World) { clear(); world = at; show.reset(); load() }

    fun start(l: Level, tries: Int, first: Boolean, words: String?) {
        clear(); world = l.world; hint = words; hintT = HINT_S
        if (l.isSpot) { hunt = Hunt(l); hint = null } else stage = Stage(l.fresh(), outlines[l.cake], tries)
        scene.guiding = first; load()
    }
    fun startRush(r: Rush) { clear(); rush = r; baking = true; served = "0"; scene.guiding = false; load() }
    fun showHow() { stage?.helped = true }

    /** Makes the pictures for what's on now at the size it has now; until they're there, the clock waits. */
    private fun load() {
        ready = false; invalidate()
        if (width == 0) return
        val turn = ++loading; val w = width; val h = height; val at = world; val f = filling; val k = knife; val l = safeLeft; val r = safeRight; val assets = context.assets
        val s = if (baking) null else stage; val hu = hunt; val ru = rush; val had = eyes; val some = fillings
        loader.execute {
            if (turn != loading) return@execute
            val e = had ?: assets.picture("part/eye")
            var next: Stage? = null; var art: StageArt? = null; var ha: HuntArt? = null; var ta: TitleArt? = null
            if (hu != null) ha = HuntArt(assets, outlines, w, h, dp, hu, f, k)
            else if (s != null || ru != null) {
                val level = s?.level ?: ru!!.next(); next = s ?: Stage(level, outlines[level.cake])
                art = StageArt(assets, Layout(w, h, dp, l, r, next.guests.size), next, if (ru != null) World.entries[level.cake.ordinal / 6] else level.world, level.index, f, k)
            } else {
                val luck = Random(System.nanoTime()); val shows = at.cakes.shuffled(luck).take(3).map { c -> val o = outlines[c]; Stage(Maker.make(0, c, o, Wish(2), luck, 30).let { Level(0, c, it.cuts, emptyList()) }, o) }
                ta = TitleArt(assets, Layout(w, h, dp, l, r, 1, title = true), at, shows, List(3) { some[it % some.size] }.shuffled(luck), k)
            }
            main.post {
                if (turn != loading) return@post
                eyes = e; scene.eyes = e; cloth = art?.back ?: ha?.back ?: ta?.back; stageArt = art; huntArt = ha; titleArt = ta
                if (baking) { baking = false; stage = next; scene.reset() }
                ha?.let(huntScene::ready); ready = true; nudge(); invalidate()
            }
        }
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) { for (p in stage?.pieces.orEmpty()) p.held = false; load() }

    // ---- Time

    private fun advance(dt: Float) {
        if (held || !ready) return
        val s = stage; val a = stageArt; val h = hunt; val ha = huntArt; val r = rush
        if (s != null && a != null) {
            s.step(dt); s.eachEvent(see); scene.step(dt, s, a)
            if (hintT > 0 && (s.cuts == 0 || !scene.guiding)) hintT -= dt
            if (r != null && !s.over && !r.step(dt)) { sounds.play("lost"); after = .9f; letGo() }
            if (after >= 0 && !scene.busy) {
                after -= dt
                if (after < 0) when {
                    r == null -> if (s.won) ended.stage(s) else ended.missed(s)
                    else -> { if (s.won) { r.fed(); served = "${r.served}"; sounds.play("star") } else if (s.stuck) { sounds.play("lost"); r.lost() }; if (r.over) ended.rush(r) else { baking = true; load() } }
                }
            }
        } else if (h != null && ha != null) {
            huntScene.step(dt); hintT -= dt
            if (h.found && huntScene.sinceFound > 1.7f) { if (h.won) { if (after != -2f) { after = -2f; ended.hunt(h) } } else { h.nextRound(); huntScene.nextRound(h) } }
        } else titleArt?.let { show.step(dt, it) }
    }

    // ---- The player

    private var grabbed: Piece? = null; private var grabX = 0f; private var grabY = 0f; private var downX = 0f; private var downY = 0f; private var moved = false; private var aiming = false
    private val at = FloatArray(2)

    /** Drops whatever the finger was doing. */
    fun letGo() { grabbed?.held = false; grabbed = null; aiming = false; scene.aim = null; scene.fingerX = Float.NaN; stage?.aiming = false }

    @SuppressLint("ClickableViewAccessibility") // where it's touched is the point
    override fun onTouchEvent(e: MotionEvent): Boolean {
        if (stage == null && hunt == null) return false
        if (held || !ready || e.actionIndex != 0 && e.actionMasked != MotionEvent.ACTION_MOVE) return true
        hunt?.let { h -> val a = huntArt; if (a != null && e.actionMasked == MotionEvent.ACTION_DOWN && huntScene.settled && !h.found) { val i = huntScene.at(h, a, e.x, e.y); val cake = h.tap(i); if (cake != null) huntScene.tapped(a, i, cake) }; return true }
        val s = stage!!; val a = stageArt ?: return true
        if (s.over || rush != null && after >= 0) { if (e.actionMasked != MotionEvent.ACTION_DOWN) letGo(); return true }
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                downX = e.x; downY = e.y; moved = false; scene.fingerX = e.x; scene.fingerY = e.y
                scene.square(a.layout, s, e.x, e.y, at)
                val p = if (s.cuts > 0) s.at(at[0], at[1]) else null // a whole cake is only ever cut
                if (p != null) { grabbed = p; p.held = true; grabX = p.x - at[0]; grabY = p.y - at[1]; sounds.play("lift", .5f) }
                else aiming = true // from anywhere, even over a guest
            }
            MotionEvent.ACTION_MOVE -> {
                scene.fingerX = e.x; scene.fingerY = e.y; if (hypot(e.x - downX, e.y - downY) > TAP_DP * dp) moved = true
                grabbed?.let { p -> scene.square(a.layout, s, e.x, e.y, at); p.x = at[0] + grabX; p.y = at[1] + grabY }
                if (aiming && moved) { s.aiming = true; aim(s, a, e.x, e.y) }
            }
            MotionEvent.ACTION_UP -> {
                scene.fingerX = Float.NaN; val p = grabbed; val g = scene.guestAt(a, e.x, e.y)
                if (p != null) {
                    grabbed = null
                    if (g >= 0 && moved) offer(s, a, p, g) else { p.held = false; if (!moved) offer(s, a, p, keenest(s, p)) }
                } else if (aiming && moved) {
                    aim(s, a, e.x, e.y); val l = scene.aim; aiming = false; scene.aim = null
                    // The pieces stay together until the knife is through.
                    if (l == null || s.left <= 0 || !s.cut(l)) s.aiming = false
                    if (l != null && s.left <= 0 && s.pieces.any { !it.eaten }) sounds.play("swish", .4f)
                    s.eachEvent(see)
                } else { if (g >= 0) { s.peek(s.guests[g]); sounds.play("lift", .5f) }; letGo() }
                aiming = false; scene.aim = null
            }
            MotionEvent.ACTION_CANCEL -> letGo()
        }
        return true
    }

    private fun aim(s: Stage, a: StageArt, x: Float, y: Float) {
        scene.square(a.layout, s, downX, downY, at); val x0 = at[0]; val y0 = at[1]; scene.square(a.layout, s, x, y, at)
        if (hypot(at[0] - x0, at[1] - y0) < 50f) { scene.aim = null; return }
        val l = Line(x0, y0, at[0], at[1]); scene.aim = l; val t = s.steady(l); scene.aimOk = s.left > 0 && s.crosses(t); scene.aimBad = s.left <= 0 || s.blocked(t)
    }

    /** Whose mouth suits the piece best. */
    private fun keenest(s: Stage, p: Piece): Int { var best = -1; var share = 0f; for (i in s.guests.indices) { val f = s.guests[i].hole?.best(p.shape) ?: continue; if (f.share > share) { share = f.share; best = i } }; return best }

    private fun offer(s: Stage, a: StageArt, p: Piece, g: Int) {
        if (g < 0) { p.held = false; return }
        val hole = s.guests[g].at; val fit = s.serve(p, s.guests[g])
        if (fit == null) p.held = false else { p.held = true; scene.send(s, a, p, g, hole, fit, p.eaten) }
        s.eachEvent(see)
    }

    // ---- The picture

    private val pic = Paint(Paint.FILTER_BITMAP_FLAG); private val ink = Paint(Paint.ANTI_ALIAS_FLAG)
    private val words = Paint(Paint.ANTI_ALIAS_FLAG).apply { typeface = Fonts.display; textAlign = Paint.Align.CENTER; color = Palette.COCOA }

    override fun onDraw(c: Canvas) {
        val from = System.nanoTime(); val s = stage; val a = stageArt; val h = hunt; val ha = huntArt; val t = titleArt
        if ((ready || baking) && s != null && a != null) { scene.draw(c, s, a); strokes(c, s, a); rush?.let { late(c, it, a) }; if (rush == null) say(c, if (s.left == 0 && !s.over && s.cuts > 0) "No more cuts. Give the guests what fits!" else if (!s.over && (hintT > 0 || scene.guiding)) hint else null) }
        else if (ready && h != null && ha != null) { huntScene.draw(c, h, ha); top(c, "Which one is cake?"); if (h.wrong > 0 && !h.found) say(c, h.tell.hint) }
        else if (ready && t != null) show.draw(c, t)
        else cloth?.takeIf { it.width == width && it.height == height }?.let { c.drawBitmap(it, 0f, 0f, null) } ?: c.drawColor(0xFFF6D9CC.toInt())
        meter?.run { work(System.nanoTime() - from); draw(c, height) }
    }

    /** The strokes that are left, with a star at the end of the ones that a neat cook needs. */
    private fun strokes(c: Canvas, s: Stage, a: StageArt) {
        val b = a.parts.pip; val step = b.width * .62f; val x = 14 * dp + safeLeft; val y = 10 * dp; val par = s.level.cuts.size
        ink.color = 0xE6FFF8EC.toInt(); c.drawRoundRect(x, y, x + step * s.most + b.width * .55f + 12 * dp, y + b.height + 8 * dp, 16 * dp, 16 * dp, ink)
        for (i in 0 until s.most) { pic.alpha = if (i < s.left) (if (s.left - i > s.most - par) 255 else 255) else 60; c.drawBitmap(b, x + 4 * dp + step * i, y + 4 * dp, pic) }
        pic.alpha = 255
    }

    private fun late(c: Canvas, r: Rush, a: StageArt) {
        // Between the strokes and the pause button, in the middle if there's room.
        val left = 14 * dp + safeLeft + a.parts.pip.width * 2.4f + 62 * dp; val w = min(min(width * .30f, 320 * dp), width - safeRight - 84 * dp - left); val x = max(left, width / 2f - w / 2); val y = 16 * dp; val h = 22 * dp; val hot = r.patience < .3f
        ink.color = 0xE6FFF8EC.toInt(); c.drawRoundRect(x - 5 * dp, y - 5 * dp, x + w + 5 * dp, y + h + 5 * dp, h, h, ink)
        ink.color = if (hot) 0xFFEF4D55.toInt() else 0xFF5FCB8A.toInt(); c.drawRoundRect(x, y, x + max(h, w * r.patience), y + h, h / 2, h / 2, ink)
        val b = a.parts.heart; for (i in 0 until 3) { pic.alpha = if (i < r.hearts) 255 else 50; c.drawBitmap(b, 16 * dp + safeLeft + i * b.width * 1.15f, 14 * dp + a.parts.pip.height + 8 * dp, pic) }; pic.alpha = 255
        scene.shout(c, served, x - 34 * dp, y + h, 34 * dp, Palette.PINK, 1f, width)
    }

    private fun top(c: Canvas, s: String) = scene.shout(c, s, width / 2f, 50 * dp, min(34 * dp, width * .062f), Palette.PINK, 1f, width)

    private fun say(c: Canvas, s: String?) {
        if (s == null) return
        words.textSize = min(21 * dp, width * .92f / max(1f, words.measureText(s) / words.textSize)); val w = words.measureText(s) / 2 + 18 * dp; val y = height - 14 * dp; val alpha = if (hintT in 0f..0.4f && !scene.guiding && stage?.left != 0) hintT / .4f else 1f
        ink.color = 0xF2FFF8EC.toInt().fade((242 * alpha).toInt()); c.drawRoundRect(width / 2f - w, y - 30 * dp, width / 2f + w, y + 6 * dp, 18 * dp, 18 * dp, ink); words.color = Palette.COCOA.fade((255 * alpha).toInt()); c.drawText(s, width / 2f, y - 5 * dp, words)
    }

    /** Frames a second, and the most work any one of them took. Debug builds only. */
    private class FrameMeter {
        private val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Palette.COCOA; typeface = Fonts.display; textSize = 22f; textAlign = Paint.Align.LEFT }
        private var frames = 0; private var time = 0f; private var worst = 0L; private var text = ""
        fun work(ns: Long) { worst = max(worst, ns) }
        fun frame(dt: Float) { frames++; time += dt; if (time < 1f) return; text = "${(frames / time + .5f).toInt()} fps, ${worst / 1_000_000} ms"; frames = 0; time = 0f; worst = 0L }
        fun draw(c: Canvas, h: Int) = c.drawText(text, 8f, h - 8f, p)
    }
}
