package io.github.realmrlogan.fibbercake.play

import java.io.File
import kotlin.random.Random

val OUTLINES by lazy { Outlines(File("src/main/assets/outlines.txt").readText()) }

/** A scripted player that knows where to cut, with hands that shake by up to [shake] units at each end of a stroke. */
class Chef(private val shake: Float = 0f, private val luck: Random = Random(1), /** How far from the middle a stroke starts and ends. */ private val reach: Float = 520f) {
    private fun off() = (luck.nextFloat() * 2 - 1) * shake
    /** What it would draw for its next stroke, across the cake and a bit further. */
    fun stroke(s: Stage): Line? = s.hint?.let { l -> val mid = l.along(s.outline.cx, s.outline.cy); Line(l.x0 + l.dx * (mid - reach) + off(), l.y0 + l.dy * (mid - reach) + off(), l.x0 + l.dx * (mid + reach) + off(), l.y0 + l.dy * (mid + reach) + off()) }
    /** The piece that suits this guest best. */
    fun pick(s: Stage, g: Guest): Piece? = g.hole?.let { h -> s.pieces.filter { !it.eaten }.maxByOrNull { h.best(it.shape).share } }

    fun play(s: Stage): Stage {
        while (!s.over) { val l = stroke(s) ?: break; if (!s.cut(l)) break }
        for (g in s.guests) while (!s.over && !g.full) { val p = pick(s, g) ?: break; val was = g.at; s.serve(p, g); if (g.at == was) break }
        return s
    }
}
