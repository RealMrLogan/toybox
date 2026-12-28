package io.github.realmrlogan.fibbercake

import android.os.SystemClock
import android.view.MotionEvent
import io.github.realmrlogan.fibbercake.play.Chef
import io.github.realmrlogan.fibbercake.play.Piece
import io.github.realmrlogan.fibbercake.play.SIDE
import io.github.realmrlogan.fibbercake.play.Shape
import io.github.realmrlogan.fibbercake.play.Stage
import io.github.realmrlogan.fibbercake.scene.HuntArt
import io.github.realmrlogan.fibbercake.scene.Layout
import io.github.realmrlogan.fibbercake.screens.PlayView
import io.github.realmrlogan.bench.peek

/** A finger on the real table, that plays as [Chef] would. Each move is a sequence with one item for each frame that it takes. */
class Hand(private val game: PlayView, private val chef: Chef = Chef(reach = 640f)) {
    private val dp = game.resources.displayMetrics.density
    val stage get() = game.stage!!
    private val layout get() = Layout(game.width, game.height, dp, game.safeLeft, game.safeRight, stage.guests.size)

    fun touch(action: Int, x: Float, y: Float) { val now = SystemClock.uptimeMillis(); MotionEvent.obtain(now, now, action, x, y, 0).let { game.dispatchTouchEvent(it); it.recycle() } }
    fun screen(x: Float, y: Float): Pair<Float, Float> { val l = layout; val c = Shape.cos(stage.turn); val n = Shape.sin(stage.turn); val a = x - SIDE / 2; val b = y - SIDE / 2; return l.x + (a * c - b * n) * l.unit to l.y + (a * n + b * c) * l.unit }
    fun guest(i: Int): Pair<Float, Float> { val at = FloatArray(3); layout.place(i, stage.guests.size, at); return at[0] to at[1] }

    /** Drags a finger from one place to another in [n] frames, and leaves it down if [stay]. */
    fun drag(from: () -> Pair<Float, Float>, to: () -> Pair<Float, Float>, n: Int = 14, stay: Boolean = false) = sequence {
        val a = from(); touch(MotionEvent.ACTION_DOWN, a.first, a.second)
        for (k in 1..n) { yield(Unit); val b = to(); touch(MotionEvent.ACTION_MOVE, a.first + (b.first - a.first) * k / n, a.second + (b.second - a.second) * k / n) }
        if (!stay) { val b = to(); touch(MotionEvent.ACTION_UP, b.first, b.second) }
    }
    private fun tap(at: Pair<Float, Float>) = sequence { touch(MotionEvent.ACTION_DOWN, at.first, at.second); yield(Unit); touch(MotionEvent.ACTION_UP, at.first, at.second) }
    private fun wait(n: Int) = sequence { repeat(n) { yield(Unit) } }

    /** Draws the next stroke that the level wants. */
    fun cut(stay: Boolean = false): Sequence<Unit> { val l = chef.stroke(stage)!!; return drag({ screen(l.x0, l.y0) }, { screen(l.x1, l.y1) }, if (stage.level.spin != 0f) 3 else 14, stay) }
    /** Somewhere on a piece, near its middle. */
    private fun on(p: Piece): Pair<Float, Float> { val s = p.shape; val t = (0 until 400).map { s.left + (s.right - s.left) * (it % 20 + .5f) / 20 to s.top + (s.bottom - s.top) * (it / 20 + .5f) / 20 }.filter { s.has(it.first, it.second) }.minBy { (x, y) -> (x - s.cx) * (x - s.cx) + (y - s.cy) * (y - s.cy) }; return screen(t.first + p.x, t.second + p.y) }
    /** Gives guest [i] what suits it best, dragged over or with a tap. */
    fun serve(i: Int, tap: Boolean = false, stay: Boolean = false): Sequence<Unit> { val p = chef.pick(stage, stage.guests[i])!!; return if (tap) tap(on(p)) else drag({ on(p) }, { guest(i) }, stay = stay) }
    /** Picks thing [i] in Spot the Fibber. */
    fun spot(i: Int): Sequence<Unit> { val p = peek<HuntArt>(game, "huntArt").place(game.hunt!!.round, i); return tap(p[0] to p[1]) }

    /** Cuts all that's needed, and feeds everyone. */
    fun carve() = sequence { val s = stage; while (!s.over && s.hint != null && s.left > 0) { val was = s.cuts; yieldAll(cut()); check(s.cuts > was) { "stroke ${was + 1} of level ${s.level.index + 1} did nothing" }; yieldAll(wait(28)) } }
    fun feed() = sequence { val s = stage; for (i in s.guests.indices) { var n = 0; while (!s.over && !s.guests[i].full && n++ < 5) { yieldAll(serve(i)); yieldAll(wait(110)) } } }
    fun find() = sequence { val h = game.hunt!!; while (!h.won) { yieldAll(wait(60)); if (!h.found) yieldAll(spot(h.fibber)); yieldAll(wait(130)) } }
}
