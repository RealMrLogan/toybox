package io.github.realmrlogan.skiddlefrost.play

private const val LETTERS = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789-_"
private const val HALF = 2048 // two letters hold a step of up to this many grains either way
private val INKS = charArrayOf('i', 's', 'z', 'b')

/**
 * What a player drew, as a short text to keep: the start, the things, and then the lines. Older versions wrote it, so only ever add to it.
 * `1/x,y/KIND,x,y;…/s x y steps…`, where a step is four letters.
 */
object Sketch {
    fun write(run: Run): String {
        val out = StringBuilder("1/"); out.append(run.startX).append(',').append(run.startY).append('/')
        if (run.free) for (t in run.things) out.append(t.kind.name).append(',').append(t.x).append(',').append(t.y).append(';')
        out.append('/')
        val p = run.pane; var ex = Float.NaN; var ey = 0f; var ink = -1
        for (i in 0 until p.n) {
            if (p.ink[i].toInt() == 0) continue
            if (p.x0[i] != ex || p.y0[i] != ey || p.ink[i].toInt() != ink) { ink = p.ink[i].toInt(); if (out.last() != '/') out.append(' '); out.append(INKS[ink]).append(grains(p.x0[i])).append(',').append(grains(p.y0[i])).append(',') }
            step(out, grains(p.x1[i]) - grains(p.x0[i])); step(out, grains(p.y1[i]) - grains(p.y0[i])); ex = p.x1[i]; ey = p.y1[i]
        }
        return out.toString()
    }

    /** Draws it again. What can't be read is left out. */
    fun read(text: String, run: Run) {
        val part = text.split('/'); if (part.size < 4 || part[0] != "1") return
        if (run.free) {
            val at = part[1].split(',').mapNotNull(String::toFloatOrNull); if (at.size == 2 && inside(run, at[0], at[1])) run.moveStart(at[0], at[1])
            run.things.clear()
            for (s in part[2].split(';')) { val v = s.split(','); val kind = ThingKind.entries.find { it.name == v[0] && it in STICKERS } ?: continue; val x = v.getOrNull(1)?.toFloatOrNull() ?: continue; val y = v.getOrNull(2)?.toFloatOrNull() ?: continue; if (inside(run, x, y) && run.things.size < MOST_THINGS) run.things += Thing(kind, x, y) }
        }
        var id = -1
        for (s in part[3].split(' ')) {
            val ink = INKS.indexOf(s.firstOrNull() ?: continue); val a = s.indexOf(','); val b = s.indexOf(',', a + 1); if (ink < 1 || a < 0 || b < 0) continue
            var x = s.substring(1, a).toIntOrNull() ?: continue; var y = s.substring(a + 1, b).toIntOrNull() ?: continue; var k = b + 1; id--
            while (k + 4 <= s.length) { val dx = step(s, k) ?: break; val dy = step(s, k + 2) ?: break; if (!run.pane.add(x / GRAINS, y / GRAINS, (x + dx) / GRAINS, (y + dy) / GRAINS, Ink.entries[ink], id)) break; x += dx; y += dy; k += 4 }
        }
        run.count()
    }

    private fun inside(run: Run, x: Float, y: Float) = x in 0f..run.level.w && y in 0f..run.level.h
    private fun grains(v: Float) = Math.round(v * GRAINS)
    private fun step(out: StringBuilder, v: Int) { val q = (v + HALF).coerceIn(0, 4095); out.append(LETTERS[q shr 6]).append(LETTERS[q and 63]) }
    private fun step(s: String, at: Int): Int? { val a = LETTERS.indexOf(s[at]); val b = LETTERS.indexOf(s[at + 1]); return if (a < 0 || b < 0) null else (a shl 6 or b) - HALF }
}

/** What a player can stick on their own window. */
val STICKERS = listOf(ThingKind.MALLOW, ThingKind.CUP, ThingKind.MUG)
