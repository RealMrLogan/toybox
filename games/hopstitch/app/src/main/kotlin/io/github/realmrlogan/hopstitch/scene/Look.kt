package io.github.realmrlogan.hopstitch.scene

import io.github.realmrlogan.hopstitch.play.Blanket

/** The light on a blanket, what lies behind it and what drives and grows on it. Colours are 0xRRGGBB. */
class Look(
    val far: Int, val sun: Int, val shade: Int, val shadow: Int, val fringe: Int,
    val small: String, val big: String, val cars: IntArray,
)

fun lookOf(b: Blanket) = LOOKS[b.ordinal]

private val LOOKS = listOf(
    Look(0xF7E7C1, 0xFFF8E8, 0xB4B9E0, 0x3B4A6B, 0xFBF1DE, "car", "bus", intArrayOf(0xDE5148, 0xF6C445, 0x58B7DD, 0xEE8A3C, 0x8E6BC1)),
    Look(0xF8D9A0, 0xFFF1D2, 0xC4A8C8, 0x5A3348, 0xB5532C, "tractor", "hay-cart", intArrayOf(0xDE5148, 0x7FA650, 0x3C9C95, 0xC98A5E)),
    Look(0xD8E8F7, 0xFFFDF8, 0xA9BCE8, 0x35508A, 0xDE5148, "snowcat", "sleigh", intArrayOf(0xDE5148, 0x3C9C95, 0xEE8A3C, 0x8E6BC1)),
    Look(0x272650, 0xE9E6FF, 0x7E80CC, 0x12112E, 0xF2D98A, "mouse", "night-bus", intArrayOf(0xB9BFD9, 0xF48FB1, 0x9BE0C2, 0xF2B66D)),
    Look(0xFDEDEF, 0xFFFBF4, 0xC9BDF0, 0x7A5C9E, 0xFFFFFF, "plane", "airship", intArrayOf(0xF2787F, 0x58B7DD, 0xF6C445, 0x8FD9A8)),
)

/** The Knits' wool, by their number. */
private val WOOL = intArrayOf(0xF6C445, 0x58B7DD, 0xF48FB1, 0x9BE0C2, 0xEE8A3C, 0xB79BE6, 0xDE5148, 0xFBF1DE, 0x8CC867, 0xF7B1A0)
fun woolOf(number: Int) = WOOL[(number * 7 + number / 10 * 3) % WOOL.size]
val BUTTONS = intArrayOf(0xF6C445, 0xDE5148, 0x58B7DD, 0xF48FB1, 0x8FD9A8)
