package io.github.realmrlogan.tanglewick.scene

import android.graphics.Canvas
import android.graphics.Paint
import io.github.realmrlogan.tanglewick.play.Item
import io.github.realmrlogan.tanglewick.play.Slot

private const val BROW = 11 // a hat covers a head down to here
private const val FOOT_X = 14; private const val FOOT_Y = 32

/** Wick in what they wear: every picture that takes, looked up once. */
class Dress(private val atlas: Atlas, worn: (Slot) -> Item) {
    private val folk = worn(Slot.FOLK).id; private val hat = worn(Slot.HAT).id; private val outfit = worn(Slot.OUTFIT).id; private val back = worn(Slot.BACK).id
    val glow = worn(Slot.LIGHT).glow
    val step = atlas["step/${worn(Slot.STEPS).id}"]
    val friend = atlas.find("friend/${worn(Slot.FRIEND).id}")
    private val light = atlas["light/${worn(Slot.LIGHT).id}"]
    private val ways = arrayOf("up", "side", "down", "side")
    private val hats = Array(4) { atlas.find("hat/$hat/${ways[it]}") }
    private val heads = Array(4) { atlas["folk/$folk/${ways[it]}"].run { if (hats[it] != null) below(BROW) else this } }
    private val bodies = Array(4) { d -> Array(3) { atlas["body/$outfit/${ways[d]}$it"] } }
    private val hands = Array(4) { d -> Array(3) { atlas["hand/$folk/${ways[d]}$it"] } }
    private val backs = Array(4) { d -> Array(2) { atlas.find("back/$back/${ways[d]}$it") } }

    /** [d] is the way they face, [step] 0 standing or 1 and 2 walking, and [flap] 0 or 1 for wings. */
    fun draw(c: Canvas, x: Float, y: Float, d: Int, step: Int, flap: Int, p: Paint = atlas.paint) {
        val left = d == 3; val up = if (step == 0) 0f else -1f
        val b = backs[d][flap]
        if (b != null && d != 0) atlas.cell(c, b, x, y + up, FOOT_X, FOOT_Y, left, p)
        if (d == 0) lamp(c, x, y, d, up, p)
        atlas.cell(c, bodies[d][step], x, y, FOOT_X, FOOT_Y, left, p)
        atlas.cell(c, hands[d][step], x, y, FOOT_X, FOOT_Y, left, p)
        atlas.cell(c, heads[d], x, y + up, FOOT_X, FOOT_Y, left, p)
        hats[d]?.let { atlas.cell(c, it, x, y + up, FOOT_X, FOOT_Y, left, p) }
        if (b != null && d == 0) atlas.cell(c, b, x, y + up, FOOT_X, FOOT_Y, left, p)
        if (d != 0) lamp(c, x, y, d, up, p)
    }

    private fun lamp(c: Canvas, x: Float, y: Float, d: Int, up: Float, p: Paint) = atlas.stand(c, light, x + when (d) { 0 -> 8f; 1 -> 8f; 2 -> -8f; else -> -8f }, y - 1 + up, 1f, p)
}
