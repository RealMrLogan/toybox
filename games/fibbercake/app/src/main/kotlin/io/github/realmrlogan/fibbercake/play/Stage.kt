package io.github.realmrlogan.fibbercake.play

import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.max

// ---- Tuning

/** How much of a piece and its hole must be shared for a guest to eat it, and for the star for a snug fit. */
const val FED = .80f
const val SNUG = .91f
/** Knife strokes over what a cake needs. */
const val SPARE = 2
/** Bits smaller than this are only crumbs. */
const val CRUMB = 1500f
/** How far pieces move apart after a stroke, in units for each stroke between them. */
const val APART = 34f
/** A stroke this close to a perfect one is pulled a little towards it: by how much at first, and after some lost tries. */
private const val NEAR = 30f; private const val NEAR_TURN = .12f; private const val PULL = .35f; private const val PULL_MORE = .75f
/** A hard sweet is this wide; the knife stops on it. */
const val PEBBLE = 34f
/** Seconds that a shy guest shows its mouth. */
const val PEEK = 2.4f

/** A piece of the cake, lying where it was cut. */
class Piece(val shape: Shape, /** On which side of each stroke it lies: 1 is right of it, -1 left. */ val sides: List<Int> = emptyList()) {
    /** Which way it moves when the pieces go apart. */
    var goX = 0f; var goY = 0f
    /** Where it is now, from where it was cut. */
    var x = 0f; var y = 0f
    var eaten = false; var held = false
    /** Counts up from when it was cut. */
    var age = 0f
    /** For the drawing to keep what it made of this piece. */
    var look: Any? = null
}

/** Someone hungry. Most want one piece; a big one wants a few, one after the other. */
class Guest(val holes: List<Hole>) {
    var at = 0
    val full get() = at >= holes.size
    val hole get() = holes.getOrNull(at)
    /** How long a shy guest still shows its mouth. */
    var peek = PEEK * 1.6f
    val fits = ArrayList<Fit>()
}

enum class What { CUT, CLUNK, MISSED, FED, TOO_BIG, TOO_SMALL, WON, STUCK }
class Event(val what: What, val piece: Piece? = null, val guest: Guest? = null, val fit: Fit? = null, val line: Line? = null)

/** One go at one cake. Everything is in the cake's own square, and turns with it. */
class Stage(val level: Level, val outline: Shape, private val tries: Int = 0) {
    val pieces = ArrayList<Piece>().apply { add(Piece(outline)) }
    val guests: List<Guest>
    val most = level.cuts.size + SPARE
    var cuts = 0; private set
    val left get() = most - cuts
    /** Which way the cake is turned now. */
    var turn = 0f; private set
    /** 0 while the pieces lie together, 1 when they are apart. They come together while the player aims. */
    var apart = 1f
    var aiming = false
    /** The player has been shown where to cut. */
    var helped = false
    var won = false; private set
    var stuck = false; private set
    var paid = false
    val over get() = won || stuck
    var clock = 0f; private set
    private val events = ArrayList<Event>()
    private val strokes = ArrayList<Line>()

    init {
        val holes = level.holes(outline).map(::Hole)
        guests = if (level.big) listOf(Guest(holes)) else holes.map { Guest(listOf(it)) }
    }

    /** 1 fed everyone, 2 every piece fitted snugly, 4 no more strokes than it takes. */
    val stars get() = if (!won) 0 else if (helped) 1 else 1 + (if (guests.all { g -> g.fits.all { it.share >= SNUG } }) 2 else 0) + if (cuts <= level.cuts.size) 4 else 0

    /** Puts the whole cake back. Only for the first screen's show, where nobody eats. */
    fun again() { pieces.clear(); pieces += Piece(outline); strokes.clear(); cuts = 0; stuck = false; events.clear(); for (c in level.cuts) c.made = false }

    fun step(dt: Float) {
        clock += dt
        if (!aiming || level.spin == 0f) { if (!over) turn = (turn + level.spin * dt) % 360 } else turn = (turn + level.spin * dt) % 360
        val to = if (aiming) 0f else 1f; apart += (to - apart) * (1 - exp(-dt * if (aiming) 16f else 9f))
        for (i in pieces.indices) { val p = pieces[i]; p.age += dt; if (!p.held && !p.eaten) { val k = 1 - exp(-dt * 14); p.x += (p.goX * apart - p.x) * k; p.y += (p.goY * apart - p.y) * k } }
        if (level.shy && !aiming) for (i in guests.indices) guests[i].let { it.peek = max(0f, it.peek - dt) } else if (level.shy) for (i in guests.indices) guests[i].peek = 0f
    }

    fun shows(g: Guest) = !level.shy || g.peek > 0f
    fun peek(g: Guest) { if (level.shy && !g.full) g.peek = PEEK }

    /** The stroke that the knife makes when the player draws [l]: close to a perfect one, it's drawn to it. */
    fun steady(l: Line): Line {
        val want = level.cuts.filter { !it.made }.map { it.line }.minByOrNull { off(it, l) } ?: return l
        if (off(want, l) > 1f) return l
        val same = want.dx * l.dx + want.dy * l.dy > 0; val sx = if (same) want.dx else -want.dx; val sy = if (same) want.dy else -want.dy
        val k = if (tries >= 2) PULL_MORE else PULL; val mx = (l.x0 + l.x1) / 2; val my = (l.y0 + l.y1) / 2; val d = want.side(mx, my)
        val nx = mx + d * want.dy * k; val ny = my - d * want.dx * k; val dx = l.dx + (sx - l.dx) * k; val dy = l.dy + (sy - l.dy) * k
        return Line(nx - dx * l.length / 2, ny - dy * l.length / 2, nx + dx * l.length / 2, ny + dy * l.length / 2)
    }
    /** Under 1 is close. Measured in the middle of what was drawn. */
    private fun off(want: Line, l: Line) = max(abs(want.side((l.x0 + l.x1) / 2, (l.y0 + l.y1) / 2)) / NEAR, abs(want.dx * l.dy - want.dy * l.dx) / NEAR_TURN)

    /** Whether the line meets any cake, and whether it can go through. */
    fun crosses(l: Line) = pieces.any { !it.eaten && crosses(it.shape, l) }
    private fun crosses(s: Shape, l: Line): Boolean { var a = false; var b = false; for (i in 0 until s.n) { if (l.side(s.x[i], s.y[i]) > 0) a = true else b = true; if (a && b) return true }; return false }
    fun blocked(l: Line) = level.pebbles.any { p -> abs(l.side(p.x, p.y)) < PEBBLE * .8f && pieces.any { !it.eaten && it.shape.has(p.x, p.y) } }

    fun cut(drawn: Line): Boolean {
        if (over || left <= 0) return false
        val l = steady(drawn)
        if (!crosses(l)) { events += Event(What.MISSED, line = l); return false }
        if (blocked(l)) { events += Event(What.CLUNK, line = l); return false }
        val now = ArrayList<Piece>()
        for (p in pieces) {
            if (p.eaten) continue
            val (right, left) = p.shape.split(l)
            if (right.isEmpty() || left.isEmpty()) { now += Piece(p.shape, p.sides + if (left.isEmpty()) 1 else -1).apply { goX = p.goX; goY = p.goY; x = p.x; y = p.y; age = p.age }; continue }
            for ((side, k) in arrayOf(right to 1f, left to -1f)) for (s in side) if (s.area >= CRUMB) now += Piece(s, p.sides + k.toInt()).apply { goX = p.goX - l.dy * k * APART; goY = p.goY + l.dx * k * APART; x = p.x; y = p.y }
        }
        // The whole cake stays in the middle, however it falls apart.
        val a = now.sumOf { it.shape.area.toDouble() }.toFloat(); val mx = now.sumOf { (it.goX * it.shape.area).toDouble() }.toFloat() / a; val my = now.sumOf { (it.goY * it.shape.area).toDouble() }.toFloat() / a
        for (p in now) { p.goX -= mx; p.goY -= my }
        val eaten = pieces.filter { it.eaten }; pieces.clear(); pieces += eaten; pieces += now
        for (c in level.cuts) if (off(c.line, l) <= 1f) c.made = true
        strokes += l; cuts++; events += Event(What.CUT, line = l); look()
        return true
    }

    /** Whether [a] is further along towards [dx], [dy] than [b]: the first stroke that has them on different sides says so. */
    fun beyond(a: Piece, b: Piece, dx: Float, dy: Float): Boolean {
        for (i in strokes.indices) { val s = a.sides.getOrElse(i) { 0 }; if (s != b.sides.getOrElse(i) { 0 }) { val l = strokes[i]; return (dy * l.dx - dx * l.dy) * s > 0 } }
        return (a.shape.cx - b.shape.cx) * dx + (a.shape.cy - b.shape.cy) * dy > 0
    }

    /** The first stroke of a way that works, if it hasn't been made. */
    val hint get() = level.cuts.firstOrNull { !it.made }?.line

    /** Which piece is at this point of the cake's square, as the pieces lie now. */
    fun at(x: Float, y: Float) = pieces.lastOrNull { !it.eaten && it.shape.has(x - it.x, y - it.y) }

    /** Gives a piece to a guest. It's eaten if it fits, or else comes back. */
    fun serve(p: Piece, g: Guest): Fit? {
        val hole = g.hole ?: return null
        if (over || p.eaten) return null
        val fit = hole.best(p.shape)
        if (fit.share >= FED) {
            p.eaten = true; g.at++; g.fits += fit; g.peek = PEEK; events += Event(What.FED, p, g, fit)
            if (guests.all { it.full }) { won = true; events += Event(What.WON) } else look()
        } else { events += Event(if (fit.tooBig) What.TOO_BIG else What.TOO_SMALL, p, g, fit); if (left == 0) look() }
        return fit
    }

    /** With no strokes left, or too little cake, somebody will stay hungry. */
    private fun look() {
        val rest = pieces.filter { !it.eaten }
        val hopeless = guests.any { g -> !g.full && (g.at until g.holes.size).any { i -> rest.none { p -> p.shape.area >= g.holes[i].shape.area * FED * .98f && (left > 0 || p.shape.area * FED <= g.holes[i].shape.area * 1.02f && g.holes[i].best(p.shape).share >= FED) } } }
        if (hopeless) { stuck = true; events += Event(What.STUCK) }
    }

    fun eachEvent(f: (Event) -> Unit) { var i = 0; while (i < events.size) f(events[i++]); events.clear() }
}
