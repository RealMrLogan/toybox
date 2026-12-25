package io.github.realmrlogan.leapleaf.play

import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/** The page is this wide, and joined at the edges: out on one side is in on the other. Everything is in these units. */
const val WIDE = 10f
/** How much of the page counts as being in sight. The screen may show a little more at the top. */
const val VIEW = 14f

/** Which side of the page something is printed on. It's only real while that side is up. */
enum class Side { DAY, NIGHT, BOTH; val other get() = when (this) { DAY -> NIGHT; NIGHT -> DAY; BOTH -> BOTH } }

/** The shortest way from [a] to [b], round the edge if that's nearer. */
fun across(a: Float, b: Float): Float { var d = (b - a) % WIDE; if (d > WIDE / 2) d -= WIDE; if (d < -WIDE / 2) d += WIDE; return d }
fun wrap(x: Float) = ((x % WIDE) + WIDE) % WIDE

enum class LedgeKind { PLAIN, SPRING, SWING, LIFT, TEAR, SHUTTER, FINISH }

/** Somewhere to land. [half] is half its width; [y] is its top. */
class Ledge(val baseX: Float, val baseY: Float, val half: Float, val side: Side, val kind: LedgeKind, val sway: Float = 0f, val pace: Float = 1f, val phase: Float = 0f) {
    var x = baseX; var y = baseY
    /** Seconds until it's back, if it's torn. */
    var gone = 0f
    /** Seconds since it was landed on. */
    var pressed = 9f
    var open = true
    /** A shutter that's about to close. */
    var closing = false

    fun step(t: Float, dt: Float) {
        pressed += dt; if (gone > 0f) gone -= dt
        when (kind) {
            LedgeKind.SWING -> x = xAt(t)
            LedgeKind.LIFT -> y = yAt(t)
            LedgeKind.SHUTTER -> { open = openAt(t); closing = open && !openAt(t + 0.45f) }
            else -> Unit
        }
    }
    fun xAt(t: Float) = if (kind == LedgeKind.SWING) wrap(baseX + sway * sin(t * pace + phase)) else baseX
    fun yAt(t: Float) = if (kind == LedgeKind.LIFT) baseY + sway * sin(t * pace + phase) else baseY
    fun openAt(t: Float) = kind != LedgeKind.SHUTTER || (t * pace + phase) % 1f < 0.64f
}

/** The Drawer Gang: things from a desk drawer that are bad for paper. */
enum class FoeKind(val title: String, val r: Float, val stomp: Boolean) {
    /** A paperclip that crawls along a ledge. */
    CLIP("Clip", 0.5f, true),
    /** A drawing pin, point up. Never land on it. */
    TACK("Tack", 0.42f, false),
    /** Small scissors that fly from side to side. */
    SNIP("Snip", 0.6f, true),
    /** Ink that drips down the page. */
    BLOT("Blot", 0.5f, false),
    /** A hole punch that hops where it stands. */
    PUNCH("Punch", 0.6f, true),
    /** A rubber that bobs about. Bouncing on it throws you high. */
    RUBBER("Rubber", 0.62f, true),
}

/** [reach] is how far it goes from ([baseX], [baseY]), and [y] is its middle. */
class Foe(val kind: FoeKind, val baseX: Float, val baseY: Float, val side: Side, val reach: Float, val pace: Float, val phase: Float) {
    var x = baseX; var y = baseY; var facing = 1f
    var beaten = false
    /** Seconds since it was beaten. */
    var gone = 0f

    fun step(t: Float, dt: Float) {
        if (beaten) { gone += dt; return }
        x = xAt(t); y = yAt(t)
        if (kind == FoeKind.CLIP || kind == FoeKind.SNIP) facing = if (cos(t * pace + phase) >= 0f) 1f else -1f
    }
    fun xAt(t: Float) = if (kind == FoeKind.CLIP || kind == FoeKind.SNIP) wrap(baseX + reach * sin(t * pace + phase)) else baseX
    fun yAt(t: Float): Float {
        val a = t * pace + phase
        return when (kind) {
            FoeKind.CLIP, FoeKind.TACK -> baseY
            FoeKind.SNIP -> baseY + 0.35f * sin(a * 2.3f)
            FoeKind.BLOT -> baseY + reach - (a % 1f) * 2 * reach
            FoeKind.PUNCH -> { val k = a % 1f; baseY + if (k < 0.55f) reach * 4 * (k / 0.55f) * (1 - k / 0.55f) else 0f }
            FoeKind.RUBBER -> baseY + reach * sin(a)
        }
    }
}

enum class ItemKind { CONFETTI, SCRAP, PLANE, CRANE, HEART, BUBBLE }

class Item(val kind: ItemKind, val x: Float, val y: Float, val side: Side, val n: Int = 0) {
    var taken = false
    /** Seconds until a burst bubble is blown again. */
    var back = 0f
}

/** Air that pushes sideways between two heights. */
class Wind(val from: Float, val to: Float, val push: Float)

/** Something a boss throws. Made once and used again. */
class Shot { var live = false; var x = 0f; var y = 0f; var vx = 0f; var vy = 0f; var side = Side.BOTH; var age = 0f }

enum class What { BOUNCE, SPRING, CRISP, FLIP, TEAR, CONFETTI, SCRAP, PLANE, CRANE, SAVED, HEART, BUBBLE, POP, STOMP, HURT, FALL, TURN_SOON, BOSS_COMES, BOSS_SHOOTS, BOSS_DIVES, BOSS_HIT, BOSS_BEATEN, WON, LOST }

class Event { var what = What.BOUNCE; var x = 0f; var y = 0f; var n = 0 }

internal fun near(a: Float, b: Float, r: Float) = abs(across(a, b)) < r
