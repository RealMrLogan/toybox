package io.github.realmrlogan.jawbreaker.run

import kotlin.math.abs

/** What a canister on the road does to whoever drives through it, for [seconds]; 0 for something that happens at once. */
enum class Power(val title: String, val seconds: Float) {
    FIX("Repaired!", 0f),
    BITE("Double bite!", 8f),
    SHIELD("Shield!", 5f),
    TURBO("Endless boost!", 5f),
    MAGNET("Bolt magnet!", 10f),
    BOLTS("Double bolts!", 10f),
}

/** A canister floating at ([x], [y]). */
class Canister(val power: Power, val x: Float, val y: Float)

/**
 * Where a track's canisters are: every so often, and up on a high road or down on a low one if there is one near.
 * The same track always has the same ones, and a different track starts with a different one.
 */
internal fun canistersOf(track: Track): List<Canister> {
    val every = if (track.boss != null || track.aim.goal.roams) 62f else 96f
    val turn = track.name.sumOf { it.code }
    val order = if (track.boss != null || track.aim.goal.roams) FIGHTING else DRIVING
    val out = ArrayList<Canister>()
    var x = 78f
    while (x < minOf(track.finishX - 30f, LAST)) {
        val power = order[(turn + out.size) % order.size]
        val deck = track.decks.filter { !it.weak && abs(it.middle - x) < every / 2 - 6 && it.to - it.from > 12f }.minByOrNull { it.at(it.middle) }
        val low = track.secrets.firstOrNull { abs(it - x) < every / 2 - 6 }
        out += if (deck != null && (low == null || out.size % 2 == 0)) Canister(power, deck.middle + 4.5f, deck.at(deck.middle + 4.5f) - 1.5f)
        else (low ?: x).let { at -> Canister(power, at, track.groundY(at) - 1.5f) }
        x += every
    }
    return out
}

private val DRIVING = listOf(Power.BITE, Power.FIX, Power.MAGNET, Power.TURBO, Power.FIX, Power.SHIELD, Power.BOLTS)
private val FIGHTING = listOf(Power.BITE, Power.FIX, Power.SHIELD)
private const val LAST = 6000f
