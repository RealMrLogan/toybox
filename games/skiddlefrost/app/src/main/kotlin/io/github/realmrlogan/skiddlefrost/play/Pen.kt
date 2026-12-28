package io.github.realmrlogan.skiddlefrost.play

import kotlin.math.sqrt

private const val HOP = 0.15f     // a finger's way is walked in steps this long
private const val FOLLOW = 0.20f  // how closely the line follows it: less is smoother
private const val PIECE = 0.45f
const val SNAP = 0.95f            // a line that starts or ends this close to another joins it
private const val BESIDE = 0.42f   // and one that runs this close along another is that line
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
    private val at = FloatArray(2)
    private val undo = ArrayDeque<Pane.Copy>()
    val canUndo get() = undo.isNotEmpty()

    private fun remember() { if (undo.size == UNDOS) undo.removeFirst(); undo.addLast(pane.copy()) }
    fun forget() { undo.clear(); down = false }
    fun undo(): Boolean { if (down) lift(); pane.back(undo.removeLastOrNull() ?: return false); run.count(); return true }

    fun start(x: Float, y: Float) {
        remember(); id++; down = true; cold = false; broken = run.warmAt(x, y); any = false; along = false
        if (pane.snap(x, y, SNAP, id, at)) { lx = at[0]; ly = at[1] } else { lx = x; ly = y }
        fx = lx; fy = ly; sx = lx; sy = ly; if (x != lx || y != ly) move(x, y)
    }

    fun move(x: Float, y: Float) {
        if (!down) return
        val dx = x - fx; val dy = y - fy; val far = sqrt(dx * dx + dy * dy); val hops = (far / HOP).toInt(); if (hops == 0) return
        val ox = fx; val oy = fy
        for (i in 1..hops) {
            fx = ox + dx * i / hops; fy = oy + dy * i / hops; sx += (fx - sx) * FOLLOW; sy += (fy - sy) * FOLLOW
            if ((sx - lx) * (sx - lx) + (sy - ly) * (sy - ly) >= PIECE * PIECE) lay(sx, sy)
        }
    }

    /** On to ([x], [y]), unless the frost has melted there. */
    private fun lay(x: Float, y: Float) {
        // Along a line that is there already, nothing new is needed: two so close together would only catch the sled between them.
        val same = pane.beside(lx, ly, x, y, BESIDE, id)
        if (same >= 0) { pane.change(same, ink); any = true; along = true; lx = grain(x); ly = grain(y); return }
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
        val gap = sqrt((fx - lx) * (fx - lx) + (fy - ly) * (fy - ly))
        if (any && pane.snap(fx, fy, SNAP, id, at)) lay(at[0], at[1]) else if (gap > 0.1f && !along) lay(fx, fy)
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
