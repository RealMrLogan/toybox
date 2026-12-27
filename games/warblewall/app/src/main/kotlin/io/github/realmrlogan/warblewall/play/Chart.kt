package io.github.realmrlogan.warblewall.play

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random

const val LANES = 4

/** How a tile is played. */
enum class Kind { TAP, HOLD, PAIR, RING, GLIDE }

/** One note that sounds [at] so long after its tile's own place. [layer] 0 always sounds; the others need more of the choir awake. */
class Sound(val at: Float, val pitch: Int, val volume: Float, val layer: Int)

/** What is played at one moment: a tile, or two side by side. Times are seconds as the song goes at the start. */
class Row(
    val at: Float, val lane: Int, val kind: Kind,
    /** The other tile of a pair, or where a floating tile is going. -1 for neither. */ val other: Int,
    /** How long a long tile is held. */ val long: Float,
    /** Taps a bell needs. */ val taps: Int,
    /** Only opens when it's near. */ val bud: Boolean,
    /** The cat pushes it over, instead of it floating. */ val swat: Boolean,
    /** Where a cat lies asleep beside it, or -1. */ val cat: Int,
    /** For each tap, the first of its [sounds]; one more at the end. */ val from: IntArray,
    val sounds: Array<Sound>,
    /** Which tile this is out of the whole song, for the look of it. */ val n: Int,
) {
    val floats get() = other >= 0 && kind != Kind.PAIR
}

/** The cat asleep on the wall in front of the tiles, over the left or the right two lanes. */
class Nap(val from: Float, val to: Float, val right: Boolean)

/** A stretch of the song at one speed, from [at] on. */
class Stretch(val at: Float, val speed: Float, val song: Song)

/** A song laid out as tiles. The same song always has the same tiles. */
class Chart(val rows: Array<Row>, val stretches: Array<Stretch>, val naps: Array<Nap>, /** How tall a tile is, in seconds. */ val tall: Float, val look: Float, val end: Float) {
    fun speedAt(at: Float): Float { var s = stretches[0].speed; for (i in stretches.indices) if (stretches[i].at <= at) s = stretches[i].speed else break; return s }
}

// ---- Tuning
private const val HOLD_S = 0.72f      // notes at least this long become long tiles
private const val RING_GAP_S = 0.52f  // the same note again within this becomes a bell
private const val GLIDE_GAP_S = 0.46f // a run of notes this close can be a ribbon
private const val PAIR_ROOM_S = 0.31f // free time a pair needs on both sides
private const val ENCORE_SPEED = 1.22f
const val LOWEST = 36
const val HIGHEST = 91

object Charts {
    fun of(song: Song, encore: Boolean = false): Chart = build(listOf(song), encore) { if (encore) ENCORE_SPEED else 1f }

    /** The Long Song: one song after another, each a little faster. */
    fun long(songs: List<Song>, seed: Int): Chart {
        val r = Random(seed); val list = ArrayList<Song>()
        while (list.size < LONG_SONGS) list += songs.shuffled(r).filter { it != list.lastOrNull() }
        return build(list.take(LONG_SONGS), false, short = true) { i -> 1f + 0.055f * i }
    }

    private const val LONG_SONGS = 24

    private class Draft(val at: Float, var long: Float, val pitch: Int, val strong: Boolean) { val also = ArrayList<Note2>() }
    private class Note2(val at: Float, val pitch: Int)

    private fun build(songs: List<Song>, encore: Boolean, short: Boolean = false, speed: (Int) -> Float): Chart {
        val rows = ArrayList<Row>(); val stretches = ArrayList<Stretch>(); val naps = ArrayList<Nap>()
        var start = 0f; var tall = 9f
        for ((i, song) in songs.withIndex()) {
            val r = Random(song.index * 31 + if (encore) 1000 else 7)
            val order = song.form.split(' ').let { if (short) it.take(if (it[0] == "I") 3 else 2) else it }
            val hurry = if (short) 0f else song.hurry
            val whole = order.sumOf { ticks(song, it) }
            val melody = ArrayList<Note>(); val under = ArrayList<Pair<Int, Sound>>()
            var tick = 0
            for (part in order) {
                stretches += Stretch(start + tick / song.pace, speed(i) * (1f + hurry * tick / whole), song)
                val up = part.substringAfter('+', "0").toInt(); val (tune, chords) = song.parts.getValue(part.substringBefore('+'))
                for (n in readNotes(tune, up)) melody += Note(tick + n.at, n.long, n.pitch)
                accompany(song, chords, up, tick, under)
                tick += ticks(song, part)
            }
            val gap = song.gap * speed(i).let { if (encore) it * 0.94f else it }
            val new = lay(song, thin(song, melody, gap), under, start, r, rows.lastOrNull(), rows.size, encore)
            if (song.boss && !short) nap(new, naps, r)
            var last = -9f; for (row in new) { if (row.at - last > 0.01f) tall = min(tall, row.at - last); last = row.at }
            rows += new
            start += tick / song.pace + if (short) 0.35f else 0f
        }
        val look = songs.minOf { it.look }
        return Chart(rows.toTypedArray(), stretches.toTypedArray(), naps.toTypedArray(), (tall * 0.94f).coerceIn(look * 0.135f, look * 0.23f), look, start)
    }

    private fun ticks(song: Song, part: String) = song.parts.getValue(part.substringBefore('+')).second.split('|').size * song.bar

    /** Leaves out tiles that would come too close together. Their notes still sound, after the tile before them. */
    private fun thin(song: Song, melody: List<Note>, gap: Float): List<Draft> {
        val out = ArrayList<Draft>(); val beat = if (song.bar % 16 == 0) 4 else if (song.bar == 24) 6 else if (song.under == Under.JIG) 6 else 4
        for ((i, n) in melody.withIndex()) {
            val at = n.at / song.pace; val last = out.lastOrNull(); val strong = n.at % beat == 0
            val nextStrong = !strong && melody.getOrNull(i + 1)?.let { it.at % beat == 0 && it.at / song.pace - at < gap - 0.001f } == true
            if (last != null && (at - last.at < gap - 0.001f || nextStrong)) last.also += Note2(at, n.pitch)
            else out += Draft(at, n.long / song.pace, n.pitch, strong)
        }
        return out
    }

    /** Bass and chords, as many bars as [chords] has. */
    private fun accompany(song: Song, chords: String, up: Int, from: Int, out: MutableList<Pair<Int, Sound>>) {
        val beat = song.bar / 4
        for ((b, inBar) in chords.split('|').withIndex()) {
            val names = inBar.trim().split(' '); val each = song.bar / names.size
            for ((k, name) in names.withIndex()) {
                val c = readChord(name); val at = from + b * song.bar + k * each
                var root = LOWEST + (c.root + up) % 12; if (root < 40) root += 12
                val low = root + 12; val mid = low + c.third; val top = low + c.fifth
                fun put(t: Int, pitch: Int, v: Float, layer: Int) { if (t < each) out += (at + t) to Sound(0f, pitch, v, layer) }
                when (song.under) {
                    Under.MARCH -> { put(0, root, .55f, 0); put(8, root + 7, .45f, 0); for (t in intArrayOf(4, 12)) { put(t, mid, .30f, 1); put(t, top, .30f, 1) } }
                    Under.WALTZ -> { put(0, root, .55f, 0); for (t in intArrayOf(4, 8)) { put(t, mid, .28f, 1); put(t, top, .28f, 1) } }
                    Under.JIG -> { put(0, root, .55f, 0); put(6, root + 7, .42f, 0); for (t in intArrayOf(4, 10)) { put(t, mid, .28f, 1); put(t, top, .28f, 1) } }
                    Under.ALBERTI -> for (t in 0 until each step 2) when (t / 2 % 4) { 0 -> put(t, if (t == 0) root else low, if (t == 0) .5f else .3f, if (t == 0) 0 else 1); 2 -> put(t, mid, .27f, 1); else -> put(t, top, .24f, 1) }
                    Under.ROLL -> for (t in 0 until each step 2) put(t, when (t / 2 % 8) { 0 -> root; 1 -> root + 7; 2 -> low; 3 -> mid; 4 -> top; 5 -> mid; 6 -> low; else -> root + 7 }, if (t == 0) .5f else .26f, if (t == 0) 0 else 1)
                    Under.HABANERA -> { put(0, root, .55f, 0); put(6, top, .34f, 1); put(8, mid + 12, .30f, 1); put(12, top, .34f, 0) }
                    Under.BELL -> { put(0, root, .5f, 0); put(0, low, .3f, 0); put(beat, mid, .24f, 1); put(beat * 2, top, .26f, 1); put(beat * 3, mid, .22f, 1) }
                    Under.STILL -> { put(0, root, .5f, 0); put(0, root + 7, .2f, 1) }
                }
            }
        }
    }

    private fun lay(song: Song, notes: List<Draft>, under: List<Pair<Int, Sound>>, start: Float, r: Random, before: Row?, first: Int, encore: Boolean): List<Row> {
        val hall = song.hall.ordinal; val out = ArrayList<Row>()
        val sit = song.index % PER_HALL // the first song of a hall shows its new tile a lot, and nothing else that's new
        var lane = before?.lane ?: 1; var busy = -1; var pitch = notes[0].pitch; var u = 0; var i = 0; var glide = 0; var way = 1
        val soft = under.sortedBy { it.first }
        fun gapAfter(k: Int) = (notes.getOrNull(k + 1)?.at ?: 1e6f) - notes[k].at
        fun gapBefore(k: Int) = if (k == 0) 9f else notes[k].at - notes[k - 1].at
        while (i < notes.size) {
            val n = notes[i]
            // The same note again and again is one bell, from the Bell Tower on.
            var taps = 1
            if (hall >= 4 && glide == 0) while (taps < 4 && i + taps < notes.size && notes[i + taps].pitch == n.pitch && gapAfter(i + taps - 1) <= RING_GAP_S) taps++
            // A run that keeps moving is a ribbon, in the Golden Gallery.
            if (hall >= 5 && glide == 0 && taps == 1) {
                var k = 0; while (k < 5 && i + k + 1 < notes.size && gapAfter(i + k) <= GLIDE_GAP_S && notes[i + k + 1].pitch != notes[i + k].pitch) k++
                if (k >= 2 && r.nextFloat() < (if (sit == 0) 0.9f else 0.6f)) { glide = k + 1; way = if (notes[i + 1].pitch >= n.pitch) 1 else -1; if (lane + way !in 0 until LANES) way = -way }
            }
            // Up the scale is to the right, down is to the left, and it turns round at the wall.
            val was = lane
            if (glide > 0) { lane += way; if (lane !in 0 until LANES) { way = -way; lane = was + way } }
            else if (i > 0 || before != null) {
                val d = n.pitch - pitch; val step = if (abs(d) > 4) 2 else 1
                lane += if (d > 0) step else if (d < 0) -step else if (was >= 2) -1 else 1
                if (lane !in 0 until LANES) lane = if (was in 1..2) (if (lane < 0) 0 else LANES - 1) else if (was == 0) 1 + r.nextInt(2) else 1 + r.nextInt(2)
                if (lane == was || lane == busy) { val free = (0 until LANES).filter { it != was && it != busy }; lane = free[r.nextInt(free.size)] }
            }
            pitch = notes[i + taps - 1].pitch
            val last = i + taps - 1; val after = gapAfter(last); val room = min(gapBefore(i), after)
            val held = taps == 1 && glide == 0 && min(n.long, after) >= HOLD_S && n.also.isEmpty()
            var kind = if (taps > 1) Kind.RING else if (glide > 0) Kind.GLIDE else if (held) Kind.HOLD else Kind.TAP
            var other = -1; var swat = false; var cat = -1; var bud = false
            fun chance(p: Float) = r.nextFloat() < p * if (encore) 1.35f else 1f
            fun free(vararg not: Int): Int { val l = (0 until LANES).filter { it != lane && it !in not }; return l[r.nextInt(l.size)] }
            if ((kind == Kind.TAP || kind == Kind.HOLD) && hall >= 1 && n.strong && room >= PAIR_ROOM_S && chance(if (hall == 1) 0.34f else 0.16f)) { kind = Kind.PAIR; other = free(busy) }
            else if (kind == Kind.TAP && song.boss && room > 0.3f && out.size > 6 && chance(0.16f)) { other = lane + if (lane == 0) 1 else if (lane == 3) -1 else if (r.nextBoolean()) 1 else -1; swat = true }
            else if (kind == Kind.TAP && hall >= 2 && gapBefore(i) > 0.3f && chance(if (hall == 2) 0.36f else 0.14f)) other = lane + if (lane == 0) 1 else if (lane == 3) -1 else if (r.nextBoolean()) 1 else -1
            else if (hall >= 3 && kind != Kind.GLIDE && chance(if (hall == 3) 0.4f else 0.12f)) bud = true
            if (hall >= 1 && kind == Kind.TAP && other < 0 && room > 0.3f && !(hall == 1 && sit == 0 && out.size < 12) && chance(if (hall == 1) 0.16f else 0.08f)) cat = free(busy)
            // A long note ends just before the next tile, so that a thumb is free again.
            val long = if (held) max(0f, min(n.long, after - 0.2f)) else if (taps > 1) notes[last].at - n.at else 0f
            busy = if (kind == Kind.HOLD) lane else -1
            // Everything that sounds until the next tile.
            val sounds = ArrayList<Sound>(); val from = IntArray(taps + 1); val harmony = ArrayList<Sound>()
            for (k in 0 until taps) {
                val m = notes[i + k]; val until = notes.getOrNull(i + k + 1)?.at ?: 1e6f
                from[k] = sounds.size
                val now = ArrayList<Sound>()
                now += Sound(0f, m.pitch, 1f, 0); if (m.pitch + 12 <= HIGHEST) now += Sound(0f, m.pitch + 12, .20f, 2)
                for (x in m.also) now += Sound(x.at - m.at, x.pitch, .8f, 0)
                while (u < soft.size && soft[u].first / song.pace < until - 0.001f) { val s = soft[u++]; val at = s.first / song.pace - m.at; if (at > -0.001f) { val e = Sound(max(0f, at), s.second.pitch, s.second.volume, s.second.layer); now += e; if (at < 0.01f) harmony += e } }
                now.sortBy { it.at }; sounds += now
            }
            from[taps] = sounds.size
            out += Row(start + n.at, lane, kind, other, long, taps, bud, swat, cat, from, sounds.toTypedArray(), first + out.size)
            if (glide > 0) glide--
            if (kind == Kind.PAIR) busy = -1
            i += taps
        }
        return out
    }

    /** The cat lies down in front of the tiles now and then. */
    private fun nap(rows: List<Row>, out: MutableList<Nap>, r: Random) {
        var at = rows.first().at + 9f; val end = rows.last().at - 5f; var right = r.nextBoolean()
        while (at < end) { out += Nap(at, at + 3.6f, right); right = !right; at += 11f + r.nextFloat() * 3f }
    }
}
