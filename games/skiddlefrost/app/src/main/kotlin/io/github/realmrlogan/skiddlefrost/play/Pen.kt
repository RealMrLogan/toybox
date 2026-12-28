package io.github.realmrlogan.skiddlefrost.play

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

private const val HOP = 0.15f     // a finger's way is walked in steps this long
private const val FOLLOW = 0.20f  // how closely the line follows it: less is smoother
private const val PIECE = 0.45f
private const val EASE = 5f        // a line that joins another bends towards it over this many units
const val SNAP = 1.3f            // a line that starts or ends this close to another joins it
private const val BESIDE = 0.42f   // and one that runs this close along another is that line
private const val CATCH = 2.2f    // dots this near take hold of the finger
private const val TRACE = 3.5f    // and keep it this far
private const val END = 14          // points: a line caught this near its end is drawn from there
private const val FEW = 6           // and one that stops this near it goes on to it
private const val UNDOS = 30

/** Turns a finger on the glass into smooth lines, and takes them back. */
class Pen(private val pane: Pane, private val run: Run) {
    var ink = Ink.SLIDE
    var down = false; private set
    /** Set when a line stopped because the finger is cold, or had nothing to draw on. */
    var cold = false; private set
    private var id = 1
    private var fx = 0f; private var fy = 0f      // the finger
    private var sx = 0f; private var sy = 0f      // the smooth point that follows it
    private var lx = 0f; private var ly = 0f      // the end of the line so far
    private var broken = false; private var any = false; private var along = false
    private var offX = 0f; private var offY = 0f  // from the finger to the line it joined
    private var gone = 0f                         // how far the finger has come
    private val at = FloatArray(2)
    private val undo = ArrayDeque<Pane.Copy>()
    val canUndo get() = undo.isNotEmpty()

    private fun remember() { if (undo.size == UNDOS) undo.removeFirst(); undo.addLast(pane.copy()) }
    fun forget() { undo.clear(); down = false }
    fun undo(): Boolean { if (down) lift(); pane.back(undo.removeLastOrNull() ?: return false); run.count(); return true }

    // ---- Along the dots

    /** The way that is shown in dots, if it is. A finger near it draws exactly that, however much it shakes. */
    var dots: List<Guide>? = null
    private var trace: Guide? = null; private var from = 0; private var to = 0

    /** Looks for the dots near ([x], [y]), on the line being traced first. */
    private fun follow(x: Float, y: Float): Boolean {
        val all = dots ?: return false; val now = trace
        if (now != null) { val j = nearest(now, x, y, from - 14, to + 14, TRACE); if (j >= 0) { reach(now, j); return true } }
        var best: Guide? = null; var at = 0; var near = CATCH * CATCH
        for (i in all.indices) { val g = all[i]; val j = nearest(g, x, y, 0, g.points.size / 2 - 1, CATCH); if (j >= 0) { val d = apart(g, j, x, y); if (d < near) { near = d; best = g; at = j } } }
        val g = best ?: return false
        if (g !== now) { finish(); trace = g; val end = g.points.size / 2 - 1; from = if (at <= min(END, end / 2)) 0 else if (at >= end - END) end else at; to = from } // from its end, if that's near: no gap is left where two lines meet
        reach(g, at); return true
    }
    private fun apart(g: Guide, j: Int, x: Float, y: Float): Float { val dx = g.points[j * 2] - x; val dy = g.points[j * 2 + 1] - y; return dx * dx + dy * dy }
    private fun nearest(g: Guide, x: Float, y: Float, first: Int, last: Int, r: Float): Int {
        var best = -1; var near = r * r
        for (j in max(0, first)..min(g.points.size / 2 - 1, last)) { val d = apart(g, j, x, y); if (d < near) { near = d; best = j } }
        return best
    }
    /** A line that is traced nearly to its end is done. */
    private fun finish() { val g = trace ?: return; val end = g.points.size / 2 - 1; if (from == to) return; if (to >= end - FEW) reach(g, end); if (from <= FEW) reach(g, 0) }

    /** Draws on from what is traced already to point [j]. */
    private fun reach(g: Guide, j: Int) {
        while (to < j) { piece(g, to); to++ }
        while (from > j) { from--; piece(g, from) }
    }
    private fun piece(g: Guide, i: Int) {
        val p = g.points; val ax = p[i * 2]; val ay = p[i * 2 + 1]; val bx = p[i * 2 + 2]; val by = p[i * 2 + 3]; any = true
        if (pane.has(ax, ay, bx, by, g.ink)) return
        val long = sqrt((bx - ax) * (bx - ax) + (by - ay) * (by - ay)); if (run.left < long || !pane.add(ax, ay, bx, by, g.ink, id)) cold = true else run.spend(long)
    }

    fun start(x: Float, y: Float) {
        remember(); id++; down = true; cold = false; broken = run.warmAt(x, y); any = false; along = false; trace = null
        if (follow(x, y)) { fx = x; fy = y; return }
        if (pane.snap(x, y, SNAP, id, at)) { lx = at[0]; ly = at[1] } else { lx = x; ly = y }
        offX = lx - x; offY = ly - y; gone = 0f; fx = x; fy = y; sx = x; sy = y
    }

    fun move(x: Float, y: Float) {
        if (!down) return
        if (trace != null) { val far = max(abs(x - fx), abs(y - fy)); val n = (far / PIECE).toInt() + 1; for (i in 1..n) follow(fx + (x - fx) * i / n, fy + (y - fy) * i / n); fx = x; fy = y; return }
        val dx = x - fx; val dy = y - fy; val far = sqrt(dx * dx + dy * dy); val hops = (far / HOP).toInt(); if (hops == 0) return
        val ox = fx; val oy = fy
        for (i in 1..hops) {
            fx = ox + dx * i / hops; fy = oy + dy * i / hops; sx += (fx - sx) * FOLLOW; sy += (fy - sy) * FOLLOW; gone += far / hops
            val k = max(0f, 1 - gone / EASE); val x = sx + offX * k * k; val y = sy + offY * k * k
            if ((x - lx) * (x - lx) + (y - ly) * (y - ly) >= PIECE * PIECE) lay(x, y)
        }
    }

    /** On to ([x], [y]), unless the frost has melted there. */
    private fun lay(x: Float, y: Float) {
        // Along a line that is there already, nothing new is needed: two so close together would only catch the sled between them.
        if (pane.beside(lx, ly, x, y, BESIDE, id) >= 0) { pane.change(lx, ly, x, y, BESIDE, ink); any = true; along = true; lx = grain(x); ly = grain(y); return }
        if (along) { along = false; if (pane.snap(lx, ly, SNAP, id, at)) { lx = at[0]; ly = at[1] } }
        val melted = run.warmAt(x, y) || run.warmAt((x + lx) / 2, (y + ly) / 2)
        if (!melted && !broken) {
            val long = sqrt((x - lx) * (x - lx) + (y - ly) * (y - ly))
            if (run.left < long || !pane.add(lx, ly, x, y, ink, id)) { cold = true; return }
            any = true; run.spend(long)
        }
        broken = melted; lx = grain(x); ly = grain(y)
    }

    fun lift() {
        if (!down) return
        down = false
        if (trace != null) { finish(); trace = null; if (!any) undo.removeLastOrNull(); return }
        val gap = sqrt((fx - lx) * (fx - lx) + (fy - ly) * (fy - ly))
        if (gap > 0.1f && gone > EASE && !along) lay(fx, fy)
        // From where the line really ends, which is a little back when it came to run along another.
        val i = pane.n - 1; if (any && !broken && i >= 0 && pane.stroke[i] == id && pane.snap(pane.x1[i], pane.y1[i], if (along) PIECE else SNAP, id, at)) { pane.pull(id, at[0], at[1], EASE); run.count() }
        if (!any) undo.removeLastOrNull() // only a tap
    }

    /** The finger was the first of two: it never meant to draw. */
    fun cancel() { if (!down) return; down = false; undo.removeLastOrNull()?.let(pane::back); run.count() }

    // ---- Rubbing out

    private var rubbed = false
    fun rubStart(x: Float, y: Float) { remember(); rubbed = false; fx = x; fy = y; rub(x, y) }
    fun rubMove(x: Float, y: Float) { val dx = x - fx; val dy = y - fy; val n = (sqrt(dx * dx + dy * dy) / 0.5f).toInt() + 1; for (i in 1..n) rub(fx + dx * i / n, fy + dy * i / n); fx = x; fy = y }
    fun rubEnd() { if (!rubbed) undo.removeLastOrNull() }
    private fun rub(x: Float, y: Float) { if (pane.rub(x, y, 0.75f) > 0f) { rubbed = true; run.count() } }

    fun wipe() { if (down) lift(); if (pane.drawn() == 0f) return; remember(); pane.wipe(); run.count() }
}
