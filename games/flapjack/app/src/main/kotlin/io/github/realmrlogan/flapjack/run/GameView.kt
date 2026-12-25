package io.github.realmrlogan.flapjack.run

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.view.Choreographer
import android.view.MotionEvent
import android.view.View
import io.github.realmrlogan.flapjack.Fonts
import io.github.realmrlogan.flapjack.Palette
import io.github.realmrlogan.flapjack.TEXT_OUTLINE
import io.github.realmrlogan.flapjack.drawCoin
import io.github.realmrlogan.flapjack.Cosmetic
import io.github.realmrlogan.flapjack.Outfit
import io.github.realmrlogan.flapjack.drawSkyDecor
import io.github.realmrlogan.flapjack.drawFlapjack
import io.github.realmrlogan.flapjack.drawPillarDown
import io.github.realmrlogan.flapjack.drawPillarUp
import io.github.realmrlogan.flapjack.mix

/** What the player is wearing; the game doesn't know where it comes from. */
class Skin(val outfit: Outfit, val background: Cosmetic, val coin: Cosmetic, val obstacle: Cosmetic)

private fun paint(color: Int, face: Typeface? = null, center: Boolean = false) = Paint(Paint.ANTI_ALIAS_FLAG).apply {
    this.color = color
    if (face != null) typeface = face
    if (center) textAlign = Paint.Align.CENTER
}

/** How far the hat floats above the head at full fall speed, in body radii. */
private const val HAT_FLOAT_R = 0.3f

// Menu pill from GameActivity, top-right: the HUD keeps clear of it.
internal const val MENU_TOP_DP = 28
internal const val MENU_H_DP = 60
private const val MENU_SIDE_DP = 180f // 32 margin + ~135 wide (icon + "Menu") + slack
private const val MIN_UI = 0.9f       // UI never below 0.9 dp per design px unless it can't fit: HUD text ≥ ~23 dp
private const val READY_TEXT = "Tap to fly"
private val TILE_LABELS = arrayOf("SCORE", "COINS", "HIGH SCORE")

/**
 * Screen px per design px for UI that needs [needW]×[needH] design px: the height scale (as on the 1280×800 design),
 * raised to [floor] so text stays readable on short phones, but always small enough to fit the screen.
 */
fun uiScale(w: Float, h: Float, needW: Float, needH: Float, floor: Float) = minOf(maxOf(h / 800f, floor), w / needW, h / needH)

/** Run-over card: px per design px, and whether the stat tiles are stacked (card 420×627 instead of 500×427). */
class CardFit(val scale: Float, val stacked: Boolean)

/**
 * Side by side (the design) unless that would scale the card below [floor]; then stacked, if stacking scales it up.
 * Narrow portrait phones stack; short landscape screens stay side by side (stacking is taller).
 */
fun fitCard(w: Float, h: Float, floor: Float): CardFit {
    val side = uiScale(w, h, 540f, 445f, floor) // card 500×427 + margins and shadow
    if (side >= floor) return CardFit(side, false)
    val stacked = uiScale(w, h, 460f, 667f, floor) // card 420×627 + margins and shadow
    return if (stacked > side) CardFit(stacked, true) else CardFit(side, false)
}

/**
 * Humble view: draws a [Run] and forwards taps. No bitmaps, no allocations per frame.
 * [onCoinsEarned] gets coins as they are banked: when a run ends, or when it pauses because the app is left.
 * [onIdleChanged] says when the game is waiting for a tap (ready / result shown), so screen buttons can show.
 * The world is the 1280×800 design scaled by [s] = h/800; the HUD by [u] and the run-over card by [cu] (see [uiScale], [fitCard]).
 */
class GameView(
    c: Context,
    private val skin: Skin,
    private val highScore: HighScore,
    private val onCoinsEarned: (coins: Int) -> Unit,
    private val onIdleChanged: (idle: Boolean) -> Unit,
) : View(c) {
    private val fill = paint(0)
    private val hillFar = mix(skin.background.color, Palette.WHITE, 0.06f)
    private val hillNear = mix(skin.background.color, Palette.WHITE, 0.12f)
    private val burst = paint(Palette.WHITE)
    private val score = paint(Palette.WHITE, Fonts.displayBold, center = true)
    private val ready = paint(Palette.WHITE, Fonts.displayBold, center = true)
    private val hud = paint(Palette.WHITE, Fonts.display)
    private val title = paint(Palette.WHITE, Fonts.displayBold, center = true)
    private val label = paint(Palette.MUTED, Fonts.bodyHeavy, center = true).apply { letterSpacing = 1.5f / 16 }
    private val stat = paint(Palette.WHITE, Fonts.displayBold, center = true)
    private val best = paint(Palette.WHITE, Fonts.displayBold, center = true)
    private val again = paint(Palette.CORAL, Fonts.display, center = true)
    private val border = paint(Palette.LINE).apply { style = Paint.Style.STROKE }
    // Bonus coins: a pulsing gold ring and their value written on them (outlined so it reads on any coin skin).
    private val bonusRing = paint(0xB3FFD166.toInt()).apply { style = Paint.Style.STROKE }
    private val bonusText = paint(Palette.WHITE, Fonts.displayBold, center = true)
    private val bonusEdge = paint(Palette.INK, Fonts.displayBold, center = true).apply {
        style = Paint.Style.STROKE; strokeJoin = Paint.Join.ROUND
    }
    private var bonusLift = 0f // baseline offset that centres the number vertically
    private var pulse = 1f
    private val fm = Paint.FontMetrics()

    private val hills = arrayOf(RectF(), RectF(), RectF())
    private val pill = RectF()
    private val card = RectF()
    private val tiles = arrayOf(RectF(), RectF(), RectF()) // score, coins, high score

    private lateinit var run: Run
    private var s = 1f
    private var u = 1f
    private var cu = 1f
    private var resultCoinY = 0f
    private var scoreX = 0f
    private var coinsX = 0f
    private var scoreBase = 0f
    private var readyBase = 0f
    private var hudBase = 0f
    private var titleBase = 0f
    private val labelBase = FloatArray(3) // per tile
    private val statBase = FloatArray(2)
    private var bestLabelX = 0f
    private var bestX = 0f
    private var bestBase = 0f
    private var againBase = 0f

    private var lastNs = 0L
    // Frames are paced by the display's vsync timestamp, not by when onDraw happens to run: steady steps,
    // so the character moves the same distance every frame instead of jittering with draw timing.
    private var vsyncNs = 0L
    private val nextFrame = Choreographer.FrameCallback { t -> vsyncNs = t; invalidate() }
    // Strings are rebuilt only when their number changes.
    private var shownScore = -1
    private var scoreText = ""
    private var shownCoins = -1
    private var coinText = ""
    private var coinTextW = 0f
    private var newBest = false
    private var bestText = ""
    private var resultText = ""
    private var resultW = 0f
    private var idle = true

    override fun onSizeChanged(nw: Int, nh: Int, ow: Int, oh: Int) {
        val old = if (::run.isInitialized) run else null
        run = Run(nw.toFloat(), nh.toFloat())
        old?.let { bank(); run.continueFrom(it) } // rotation or split screen: keep the run, paused
        bonusRing.strokeWidth = run.coinR * 0.18f
        bonusText.textSize = run.coinR * 1.25f
        bonusEdge.textSize = bonusText.textSize
        bonusEdge.strokeWidth = run.coinR * 0.35f
        bonusLift = -(bonusText.ascent() + bonusText.descent()) / 2
        s = nh / 800f
        val fx = nw / 1280f
        hills[0].set(-300 * fx, 500 * s, -300 * fx + 900 * s, 1100 * s)
        hills[1].set(640 * fx, 540 * s, 640 * fx + 860 * s, 1060 * s)
        hills[2].set(200 * fx, 610 * s, 200 * fx + 760 * s, 1010 * s)
        val d = resources.displayMetrics.density
        u = uiScale(nw.toFloat(), nh.toFloat(), 500f, 400f, MIN_UI * d)
        val fit = fitCard(nw.toFloat(), nh.toFloat(), MIN_UI * d)
        cu = fit.scale
        score.textSize = 104 * u
        ready.textSize = 64 * u
        hud.textSize = 26 * u
        title.textSize = 64 * cu
        label.textSize = (if (fit.stacked) 20 else 16) * cu // stacked: phone portrait, labels ≥ 16 dp
        stat.textSize = 56 * cu
        best.textSize = (if (fit.stacked) 56 else 38) * cu
        again.textSize = 28 * cu
        border.strokeWidth = 2 * cu
        // Score / "Tap to fly" row: drops below the coin pill and Menu button when it would run into them.
        val side = maxOf(100 * u + hud.measureText("00"), MENU_SIDE_DP * d) + 8 * u
        val rowW = maxOf(ready.measureText(READY_TEXT), score.measureText("888"))
        val rowTop = if (rowW / 2 > nw / 2f - side) maxOf(74 * u, (MENU_TOP_DP + MENU_H_DP) * d) + 8 * u else 36 * u
        scoreBase = baseline(score, rowTop + 52 * u)
        readyBase = baseline(ready, rowTop + 52 * u)
        hudBase = baseline(hud, 51 * u)
        // Result card stack: padding 40, title 64, gap 28, tile (18 + 22 + 4 + 59 + 18), gap 12, high score row 56, gap 28, line 34, padding 36.
        // Stacked: card 420 wide, three tiles 340 wide one above the other with gap 16, so the card is 627 tall.
        if (fit.stacked) {
            val top = maxOf(8 * d, nh / 2f - 318 * cu)
            card.set(nw / 2f - 210 * cu, top, nw / 2f + 210 * cu, top + 627 * cu)
            for (i in 0..2) {
                tiles[i].set(card.left + 40 * cu, top + (134 + 137 * i) * cu, card.right - 40 * cu, top + (255 + 137 * i) * cu)
                labelBase[i] = baseline(label, tiles[i].top + 29 * cu)
            }
            scoreX = card.centerX()
            coinsX = scoreX
            titleBase = baseline(title, top + 74 * cu)
            for (i in 0..1) statBase[i] = baseline(stat, tiles[i].top + 73.5f * cu)
            resultCoinY = tiles[1].top + 73.5f * cu
            bestLabelX = scoreX
            bestX = scoreX
            bestBase = baseline(best, tiles[2].top + 73.5f * cu)
            againBase = baseline(again, top + 574 * cu)
        } else {
            // About where the design has it (top 170 of 800), pulled down to stay on screen when the card is scaled up.
            val top = maxOf(8 * d, nh / 2f - 235 * cu)
            card.set(nw / 2f - 250 * cu, top, nw / 2f + 250 * cu, top + 427 * cu)
            // Two tiles 200 wide, gap 16, inside 42 padding, and a row as wide as both under them.
            val left = card.left + 42 * cu
            for (i in 0..1) { val x = left + i * 216 * cu; tiles[i].set(x, top + 134 * cu, x + 200 * cu, top + 255 * cu) }
            tiles[2].set(left, top + 267 * cu, left + 416 * cu, top + 323 * cu)
            scoreX = left + 100 * cu
            coinsX = left + 316 * cu
            titleBase = baseline(title, top + 74 * cu)
            labelBase.fill(baseline(label, top + 163 * cu))
            labelBase[2] = baseline(label, tiles[2].centerY())
            statBase.fill(baseline(stat, top + 207.5f * cu))
            resultCoinY = top + 207.5f * cu
            bestLabelX = scoreX // label under SCORE, number under COINS
            bestX = coinsX
            bestBase = baseline(best, tiles[2].centerY())
            againBase = baseline(again, top + 370 * cu)
        }
        shownCoins = -1 // re-measure at the new text size
        if (resultText.isNotEmpty()) resultW = stat.measureText(resultText)
    }

    /** Baseline that centres [p]'s text on screen y [center]. */
    private fun baseline(p: Paint, center: Float): Float {
        p.getFontMetrics(fm)
        return center - (fm.ascent + fm.descent) / 2
    }

    override fun onTouchEvent(e: MotionEvent): Boolean {
        if (e.actionMasked == MotionEvent.ACTION_DOWN || e.actionMasked == MotionEvent.ACTION_POINTER_DOWN) { // two-thumb tapping
            run.tap()
            performClick()
            invalidate()
        }
        return true
    }

    override fun performClick() = super.performClick()

    /** Freezes a live run and banks its coins; the next tap carries on. Safe to call at any time. */
    fun pause() {
        if (!::run.isInitialized) return // before the first layout
        run.pause()
        bank()
        invalidate()
    }

    private fun bank() {
        val earned = run.takeUnpaid()
        if (earned > 0) onCoinsEarned(earned)
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (!hasFocus) pause() // notification shade, a call, recents
    }

    override fun onDetachedFromWindow() {
        Choreographer.getInstance().removeFrameCallback(nextFrame)
        super.onDetachedFromWindow()
    }

    override fun onDraw(c: Canvas) {
        val now = if (vsyncNs != 0L) vsyncNs else System.nanoTime() // first frame after a tap: no vsync stamp yet
        // clamp: no tunnelling after a stall/resume, no negative step when switching to vsync time
        val dt = if (lastNs == 0L) 0f else ((now - lastNs) / 1e9f).coerceIn(0f, 1 / 30f)
        lastNs = now
        pulse = 1f + 0.08f * kotlin.math.sin((now % 700_000_000L) / 700_000_000f * 2 * Math.PI.toFloat())
        val wasPlaying = run.phase == Phase.PLAYING
        run.step(dt)
        if (wasPlaying && run.phase == Phase.DEAD) {
            resultText = "+${run.coins}"
            resultW = stat.measureText(resultText)
            newBest = highScore.record(run.score)
            bestText = highScore.best.toString()
            bank()
        }

        draw(c, run)

        // Only animate while something moves; idle screens cost nothing on battery.
        val nowIdle = !(run.phase == Phase.PLAYING || (run.phase == Phase.DEAD && !run.canRestart))
        if (nowIdle) { lastNs = 0L; vsyncNs = 0L } else Choreographer.getInstance().postFrameCallback(nextFrame)
        if (nowIdle != idle) {
            idle = nowIdle
            post { onIdleChanged(nowIdle) } // not mid-draw: the listener changes other views
        }
    }

    private val VALUE_TEXT = arrayOf("", "", "2", "3") // no allocation when drawing a bonus coin's number

    private fun drawGameCoin(c: Canvas, r: Run, i: Int) {
        val x = r.coinX(i)
        val y = r.coinY[i]
        val cr = r.coinRadius(i)
        val v = r.coinValue[i]
        if (v > 1) c.drawCircle(x, y, cr * 1.3f * pulse, bonusRing)
        drawCoin(c, x, y, cr, skin.coin, fill)
        if (v > 1) {
            c.drawText(VALUE_TEXT[v], x, y + bonusLift, bonusEdge)
            c.drawText(VALUE_TEXT[v], x, y + bonusLift, bonusText)
        }
    }

    private fun draw(c: Canvas, r: Run) {
        val w = r.w
        val h = r.h
        c.drawColor(skin.background.color)
        drawSkyDecor(c, 0f, 0f, w, r.groundY, skin.background, fill)
        fill.color = hillFar
        c.drawOval(hills[0], fill)
        c.drawOval(hills[1], fill)
        fill.color = hillNear
        c.drawOval(hills[2], fill)

        val capH = 22 * s
        for (i in 0 until r.n) {
            if (r.px[i] > w) continue
            val x = r.px[i]
            val top = r.gapTop[i]
            drawPillarDown(c, x, r.pipeW, 0f, top, capH, skin.obstacle, fill)
            drawPillarUp(c, x, r.pipeW, top + r.gap[i], r.groundY, capH, skin.obstacle, fill)
            if (!r.coinTaken[i]) drawGameCoin(c, r, i)
        }
        fill.color = Palette.LINE
        c.drawRect(0f, r.groundY, w, h, fill)
        fill.color = skin.background.accent
        c.drawRect(0f, r.groundY + 6 * s, w, h, fill)

        drawFlapjack(c, r.birdX, r.birdY, r.radius, r.tiltDeg, skin.outfit, r.phase == Phase.DEAD, fill,
            wingLiftDeg = r.wingLiftDeg, hatLift = HAT_FLOAT_R * r.hatLift) // drawing only: collisions use r.radius

        if (r.phase == Phase.DEAD && r.sinceDeath < BURST_S) {
            // Burst at the hit point: a flash that shrinks while a ring expands, both fading out.
            val t = r.sinceDeath / BURST_S
            burst.alpha = (255 * (1 - t)).toInt()
            burst.style = Paint.Style.FILL
            c.drawCircle(r.hit[0], r.hit[1], r.radius * 0.8f * (1 - t), burst)
            burst.style = Paint.Style.STROKE
            burst.strokeWidth = r.radius * 0.3f
            c.drawCircle(r.hit[0], r.hit[1], r.radius * (0.5f + 2.5f * t), burst)
        }

        if (r.score != shownScore) { shownScore = r.score; scoreText = r.score.toString() }
        if (r.coins != shownCoins) { shownCoins = r.coins; coinText = r.coins.toString(); coinTextW = hud.measureText(coinText) }
        if (r.canRestart) { result(c, w); return }

        // Coin pill: padding 8/18/8/10, coin 30, gap 10.
        pill.set(32 * u, 28 * u, 100 * u + coinTextW, 74 * u)
        fill.color = Palette.INK
        fill.alpha = 230 // 90%: the count reads on any sky
        c.drawRoundRect(pill, pill.height() / 2, pill.height() / 2, fill)
        fill.alpha = 255
        drawCoin(c, 57 * u, 51 * u, 15 * u, skin.coin, fill)
        c.drawText(coinText, 82 * u, hudBase, hud)

        if (r.phase == Phase.READY || r.phase == Phase.PAUSED) outlined(c, READY_TEXT, w / 2, readyBase, ready)
        else outlined(c, scoreText, w / 2, scoreBase, score)
    }

    private fun result(c: Canvas, w: Float) {
        c.drawColor(Palette.DIM)
        val k = 36 * cu
        fill.color = Palette.PANEL_SHADOW
        card.offset(0f, 10 * cu)
        c.drawRoundRect(card, k, k, fill)
        card.offset(0f, -10 * cu)
        fill.color = Palette.PANEL
        c.drawRoundRect(card, k, k, fill)
        c.drawRoundRect(card, k, k, border)

        title.color = if (newBest) Palette.SUN else Palette.WHITE
        c.drawText(if (newBest) "New best!" else "Bonk!", w / 2, titleBase, title)
        for (i in 0..2) {
            fill.color = Palette.INK
            c.drawRoundRect(tiles[i], 22 * cu, 22 * cu, fill)
            c.drawText(TILE_LABELS[i], if (i == 2) bestLabelX else tiles[i].centerX(), labelBase[i], label)
        }
        best.color = title.color
        c.drawText(bestText, bestX, bestBase, best)
        stat.color = Palette.WHITE
        c.drawText(scoreText, scoreX, statBase[0], stat)
        // Coin icon 34 + gap 10 + "+n", centred as a group.
        val start = coinsX - (44 * cu + resultW) / 2
        drawCoin(c, start + 17 * cu, resultCoinY, 17 * cu, skin.coin, fill)
        stat.color = Palette.SUN
        c.drawText(resultText, start + 44 * cu + resultW / 2, statBase[1], stat)

        c.drawText("Tap anywhere to fly again", w / 2, againBase, again)
    }

    /**
     * White text with an ink outline and a solid drop shadow 6 design px down, so it reads on any sky, cloud or pillar
     * (no setShadowLayer: it's slow).
     */
    private fun outlined(c: Canvas, text: String, x: Float, y: Float, p: Paint) {
        p.color = Palette.INK
        p.style = Paint.Style.STROKE
        p.strokeJoin = Paint.Join.ROUND
        p.strokeWidth = TEXT_OUTLINE * p.textSize
        c.drawText(text, x, y + 6 * u, p)
        c.drawText(text, x, y, p)
        p.style = Paint.Style.FILL
        p.color = Palette.WHITE
        c.drawText(text, x, y, p)
    }
}
