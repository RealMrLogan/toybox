package io.github.realmrlogan.snackhorizon.play

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.random.Random

const val BLOCKS = 5          // per side
const val PITCH = 24f         // a block and its share of road; also the size of a ground tile
const val ROAD = 6f
const val BLOCK_HALF = (PITCH - ROAD) / 2
const val MAP_HALF = BLOCKS * PITCH / 2 // no hole goes past this

private const val HALF_TURN = PI.toFloat()

fun blockCentre(i: Int) = (i - (BLOCKS - 1) / 2f) * PITCH

/** A square circuit round the block at ([cx], [cz]), [half] from its middle. */
class Loop(val cx: Float, val cz: Float, val half: Float, val speed: Float) {
    val length = 8 * half
}

/** LANDING: coming down from the sky, and not to be swallowed yet. */
enum class State { LANDING, STANDING, FALLING, GONE }

class Thing(val kind: Kind, var x: Float, var z: Float, var yaw: Float, private var loop: Loop? = null, private var along: Float = 0f) {
    var state = State.STANDING
    var y = kind.hover      // height of its foot: 0 on the ground, negative inside a hole
    var fallSpeed = 0f
    var into: Hole? = null  // the hole it is falling down
    var offX = 0f           // where it is inside that hole, from the hole's middle
    var offZ = 0f
    var lean = 0f           // radians, towards (leanX, leanZ)
    var leanX = 0f
    var leanZ = 1f
    var wobble = 0f         // 0..1: shaking because the hole under it is too small

    var wound = -kotlin.math.abs(x + z).mod(1.5f) // for things that dash: seconds left to run, or resting if negative. All start out of step
    var turn = 1f           // how far they turn while resting, in radians

    init { if (loop != null) follow(0f) }

    /** Moves along its loop, if it has one, turning smoothly at the corners. */
    fun travel(dt: Float) { loop?.let { follow(it.speed * dt) } }

    /** Off its loop for good, once something has pulled it aside. */
    fun leaveLoop() { loop = null }

    /** Back into the stage after being swallowed, [height] up. */
    internal fun drop(x: Float, z: Float, height: Float) {
        this.x = x; this.z = z
        y = height
        fallSpeed = 0f
        lean = 0f
        wobble = 0f
        state = State.LANDING
    }

    private fun follow(distance: Float) {
        val l = loop ?: return
        along = (along + distance).mod(l.length)
        val side = (along / (2 * l.half)).toInt().coerceAtMost(3)
        val t = along - side * 2 * l.half - l.half // -half..half along this side
        val aim: Float // models face +z at yaw 0
        when (side) {
            0 -> { x = l.cx + t; z = l.cz + l.half; aim = HALF_TURN / 2 }
            1 -> { x = l.cx + l.half; z = l.cz - t; aim = HALF_TURN }
            2 -> { x = l.cx - t; z = l.cz - l.half; aim = -HALF_TURN / 2 }
            else -> { x = l.cx - l.half; z = l.cz + t; aim = 0f }
        }
        val turn = (aim - yaw + HALF_TURN).mod(2 * HALF_TURN) - HALF_TURN
        yaw += if (distance == 0f) turn else turn * minOf(1f, distance * 0.9f)
    }
}

private val ON_LOOPS = setOf(Moves.WALKS, Moves.DRIVES, Moves.SWIMS)

/** Fills a stage's map, biggest things first so they find room. The same [rnd] seed always gives the same map. */
fun buildStage(stage: Stage, rnd: Random): List<Thing> {
    val all = ArrayList<Thing>()
    for (moves in listOf(Moves.WALKS, Moves.DRIVES)) {
        val travellers = stage.kinds.filter { it.moves == moves }.flatMap { kind -> List(kind.count) { kind } }.shuffled(rnd)
        travellers.forEachIndexed { n, kind -> all += traveller(kind, n, travellers.size, stage.trafficSpeed) }
    }
    for (kind in stage.kinds.filter { it.moves == Moves.SWIMS }) repeat(kind.count) { all += swimmer(kind, it, rnd) }
    for (kind in stage.kinds.filter { it.moves !in ON_LOOPS }.sortedByDescending { it.radius }) repeat(kind.count) {
        findRoom(kind, stage, all, rnd)?.let(all::add)
    }
    return all
}

/** The [n]th of [all] walkers or drivers, spread evenly over the blocks and round each loop, so none share a spot. */
private fun traveller(kind: Kind, n: Int, all: Int, trafficSpeed: Float): Thing {
    val blocks = BLOCKS * BLOCKS
    val block = n % blocks
    val walks = kind.moves == Moves.WALKS
    val loop = Loop(
        blockCentre(block % BLOCKS), blockCentre(block / BLOCKS),
        if (walks) BLOCK_HALF - 0.7f else BLOCK_HALF + ROAD / 4,
        if (walks) 1.1f else trafficSpeed,
    )
    val perLoop = (all + blocks - 1) / blocks
    val along = ((n / blocks).toFloat() / perLoop + block * 0.37f) * loop.length
    return Thing(kind, 0f, 0f, 0f, loop, along)
}

private const val SHOAL = 10
private const val SWIM_SPEED = 3f
private const val FISH_APART = 1.5f

/** The [n]th fish. Each shoal keeps together on a wide circuit, over the top of everything else. */
private fun swimmer(kind: Kind, n: Int, rnd: Random): Thing {
    val shoal = n / SHOAL
    val block = (shoal * 7 + 1) % (BLOCKS * BLOCKS) // spread out over the map
    val usual = PITCH / 2 - 2.5f
    val half = usual + (n % SHOAL % 3 - 1) * FISH_APART + rnd.nextFloat() * 0.15f // three abreast, but not on parade
    // Fish on the outside have further to go, so they swim faster to keep up.
    val loop = Loop(blockCentre(block % BLOCKS), blockCentre(block / BLOCKS), half, SWIM_SPEED * half / usual)
    val place = shoal % 4 * 0.25f + 0.08f + ((n % SHOAL) * FISH_APART / 3 + rnd.nextFloat() * 0.15f) / (8 * usual)
    return Thing(kind, 0f, 0f, 0f, loop, place * loop.length)
}

/** A random clear spot, or null if the map is too full for one. */
private fun findRoom(kind: Kind, stage: Stage, all: List<Thing>, rnd: Random): Thing? {
    val margin = if (kind.size == 1) 0.15f else 0.5f
    repeat(90) {
        val x: Float
        val z: Float
        if (stage.streets) {
            // Inside the pavement that walkers use. Buildings fill their radius only at the corners, so they may reach it.
            val reach = BLOCK_HALF - 1.4f - kind.radius * (if (kind.size >= 4) 0.8f else 1f)
            x = blockCentre(rnd.nextInt(BLOCKS)) + (rnd.nextFloat() * 2 - 1) * reach
            z = blockCentre(rnd.nextInt(BLOCKS)) + (rnd.nextFloat() * 2 - 1) * reach
        } else {
            x = (rnd.nextFloat() * 2 - 1) * (MAP_HALF - kind.radius)
            z = (rnd.nextFloat() * 2 - 1) * (MAP_HALF - kind.radius)
        }
        if (stage.turns && hypot(x, z) > MAP_HALF + 4f - kind.radius) return@repeat // or it would swing out of reach
        // Holes start on crossroads, so on open maps the biggest things keep clear of those.
        if (!stage.streets && kind.size >= 5 && STARTS.any { (sx, sz) -> hypot(sx * PITCH - x, sz * PITCH - z) < kind.radius + 3f }) return@repeat
        if (all.all { it.kind.hover > 0f || hypot(it.x - x, it.z - z) > it.kind.radius + kind.radius + margin }) {
            val yaw = if (stage.streets && kind.size >= 3) rnd.nextInt(4) * HALF_TURN / 2 else rnd.nextFloat() * 2 * HALF_TURN
            return Thing(kind, x, z, yaw)
        }
    }
    return null
}

/** Crossroads where holes start, in blocks from the middle: the player first, nearest the viewer. */
val STARTS = arrayOf(0.5f to 1.5f, -1.5f to -1.5f, 1.5f to -1.5f, -1.5f to 1.5f, 2.5f to 0.5f)

internal fun outside(v: Float) = abs(v) > MAP_HALF - 3f
