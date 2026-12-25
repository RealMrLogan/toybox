package io.github.realmrlogan.dangledusk.play

import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

/** The stage is this wide and tall, whatever the screen. y goes up. */
const val WIDE = 16f
const val TALL = 9f
/** Scenes in each act. The last is the boss's. */
const val PER_ACT = 12

/** Saved by their place in the list, so only add at the end. */
enum class Act(val title: String) { LANTERNS("Lantern Street"), BAMBOO("Whispering Bamboo"), SEA("The Moonlit Sea"), DUNES("Caravan Dunes"), CLOCK("The Clockwork Palace"), STORM("Storm Peak") }

/** How each boss gets about is in [Boss]. */
enum class BossKind(val title: String) { MAGPIE("Lady Pilfer"), STOAT("Slinkum"), ANGLER("Old Gulper"), JACKAL("Prince Parasol"), CUCKOO("Tick-Tock Tom"), SNUFFER("The Great Snuffer") }

/** Something on the stage. [deep] is how far its shadow goes when the lamp slides from the middle to an end; 0 for most things. */
sealed class Part(val x: Float, val y: Float, val deep: Float = 0f)
/** Where a thread is tied. [len] is its length, or 0 for just as long as it has to be. */
class Pin(x: Float, y: Float, val len: Float) : Part(x, y)
/** A pin that slides between two ends of a rail. */
class Rail(x: Float, y: Float, val x2: Float, val y2: Float, val at: Float, val len: Float) : Part(x, y) { val long = hypot(x2 - x, y2 - y) }
/** Winds its thread in for as long as it's held, down to [least]. */
class Reel(x: Float, y: Float, val least: Float, val len: Float) : Part(x, y)
/** Throws a thread at the spark the first time it comes within [r]. */
class Spool(x: Float, y: Float, val r: Float) : Part(x, y)
/** Straight and solid. A [bouncy] one is a drum, and one with a [turn] is a mill that goes round, in degrees a second. */
class Board(x: Float, y: Float, val long: Float, val angle: Float, deep: Float, val bouncy: Boolean = false, val turn: Float = 0f) : Part(x, y, deep)
/** Puts the spark out. */
class Thorn(x: Float, y: Float, val r: Float, deep: Float) : Part(x, y, deep)
/** Carries the spark up until it's popped. */
class Jelly(x: Float, y: Float) : Part(x, y)
/** Blows along [angle] when it's tapped. */
class Fan(x: Float, y: Float, val angle: Float) : Part(x, y) { val dx = cos(Math.toRadians(angle.toDouble())).toFloat(); val dy = sin(Math.toRadians(angle.toDouble())).toFloat() }
/** One of a pair. What goes in at the front of either comes out of the front of the other; [angle] is the way the front faces. */
class Door(x: Float, y: Float, val angle: Float, val pair: Int) : Part(x, y) { val nx = cos(Math.toRadians(angle.toDouble())).toFloat(); val ny = sin(Math.toRadians(angle.toDouble())).toFloat() }
/** Flies at the light, slowly. */
class Moth(x: Float, y: Float) : Part(x, y)
/** Moving air, [w] by [h] around its middle. */
class Draught(x: Float, y: Float, val w: Float, val h: Float, val ax: Float, val ay: Float) : Part(x, y)
/** A sandbag on a thread. Another one comes down once it has gone. */
class Bag(x: Float, y: Float, val len: Float) : Part(x, y)

/** A touch: what it did and when, in seconds from the start. [on] is a part's place in the list, or [LAMP]. */
class Touch(val at: Float, val what: Kind, val on: Int, val to: Float = 0f) {
    enum class Kind { SNIP, TAP, SLIDE, HOLD, LET_GO }
    override fun toString() = "$at ${"stphl"[what.ordinal]}$on" + if (what == Kind.SLIDE) " $to" else ""
}
const val LAMP = 99

/** One scene, as it's written down in Scenes.kt. */
class Level(val index: Int, script: String, val endless: Boolean = false) {
    val act = Act.entries[(index / PER_ACT).coerceIn(0, Act.entries.lastIndex)]
    val title = if (endless) "The Long Swing" else "Scene ${index + 1}"
    var friendX = 0f; private set
    var friendY = 0f; private set
    var sparkX = 0f; private set
    var sparkY = 0f; private set
    val parts = ArrayList<Part>()
    /** Three fireflies, x and y in turn. */
    val flies = ArrayList<Float>()
    /** The fewest touches it can be done in. */
    var par = 0; private set
    /** One way to do it in [par] touches, for hints. */
    val how = ArrayList<Touch>()
    /** One way to get every firefly. */
    val all = ArrayList<Touch>()
    var boss: BossKind? = null; private set
    var bossHp = 0; private set
    /** How long the candle burns. */
    var candle = 0f; private set
    /** The boss's way over the stage, x and y in turn. */
    val path = ArrayList<Float>()
    /** Said at the start, where something is new. */
    var tip = ""; private set

    init {
        for (line in script.split(';')) {
            val w = line.trim().split(Regex("\\s+")); if (w[0].isEmpty()) continue
            fun n(i: Int, or: Float = 0f) = w.getOrNull(i)?.toFloat() ?: or
            when (w[0]) {
                "friend" -> { friendX = n(1); friendY = n(2) }
                "spark" -> { sparkX = n(1); sparkY = n(2) }
                "pin" -> parts += Pin(n(1), n(2), n(3))
                "rail" -> parts += Rail(n(1), n(2), n(3), n(4), n(5), n(6))
                "reel" -> parts += Reel(n(1), n(2), n(3, 1f), n(4))
                "spool" -> parts += Spool(n(1), n(2), n(3, 1.8f))
                "board" -> parts += Board(n(1), n(2), n(3), n(4), n(5))
                "drum" -> parts += Board(n(1), n(2), n(3), n(4), n(5), bouncy = true)
                "mill" -> parts += Board(n(1), n(2), n(3), n(4), 0f, turn = n(5))
                "thorn" -> parts += Thorn(n(1), n(2), n(3, 0.5f), n(4))
                "jelly" -> parts += Jelly(n(1), n(2))
                "fan" -> parts += Fan(n(1), n(2), n(3))
                "door" -> { val i = parts.size; parts += Door(n(1), n(2), n(3), i + 1); parts += Door(n(4), n(5), n(6), i) }
                "moth" -> parts += Moth(n(1), n(2))
                "draught" -> parts += Draught(n(1), n(2), n(3), n(4), n(5), n(6))
                "bag" -> parts += Bag(n(1), n(2), n(3))
                "fly" -> { flies += n(1); flies += n(2) }
                "par" -> par = n(1).toInt()
                "how", "all" -> (if (w[0] == "how") how else all) += Touch(n(1), Touch.Kind.entries["stphl".indexOf(w[2][0])], w[2].drop(1).toInt(), n(3))
                "boss" -> { boss = BossKind.valueOf(w[1]); bossHp = n(2).toInt(); candle = n(3) }
                "path" -> for (i in 1 until w.size) path += n(i)
                "tip" -> tip = line.trim().removePrefix("tip ")
                else -> error("Scene ${index + 1}: ${w[0]}?")
            }
        }
    }

    /** True when something here moves with the lamp. */
    val lamp = parts.any { it.deep != 0f }
    /** Where the spark comes to hang before anyone touches it. */
    val rest: FloatArray by lazy { Stage(this, settled = false).settle() }

    companion object { val ALL: List<Level> by lazy { SCENES.trim().lines().filter { it.isNotBlank() && !it.trim().startsWith("#") }.mapIndexed { i, s -> Level(i, s) } } }
}
