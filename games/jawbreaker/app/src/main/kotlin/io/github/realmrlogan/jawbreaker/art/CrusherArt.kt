package io.github.realmrlogan.jawbreaker.art

import android.graphics.Canvas
import io.github.realmrlogan.jawbreaker.run.Crusher
import io.github.realmrlogan.jawbreaker.run.Track
import kotlin.math.cos
import kotlin.math.sin

private const val BEAM_Y = -5.5f

/** Draws the boss: a car press on four stamping legs, with its three pistons in plain sight. */
class CrusherArt {
    private val body = Plate(floatArrayOf(-2.6f, -4.9f, 2.4f, -5.2f, 3f, -4.2f, 2.7f, -1.8f, -2.3f, -1.7f), 0xFF8A3A2C.toInt(), 0xFF3B1814.toInt(), 0.1f, 0.6f)
    private val skirt = Plate(floatArrayOf(-2.2f, -2.4f, 2.6f, -2.4f, 2.3f, -1.4f, -1.9f, -1.4f), Metal.GUN_LIGHT, Metal.IRON, 0.08f, 0.5f)
    private val beam = Plate(floatArrayOf(-6.9f, BEAM_Y - 0.4f, 1.2f, BEAM_Y - 0.5f, 1.2f, BEAM_Y + 0.4f, -6.9f, BEAM_Y + 0.3f), Metal.GUN_LIGHT, Metal.IRON, 0.08f, 0.6f)
    private val head = Plate(
        floatArrayOf(-Crusher.PRESS_HALF, -1.2f, Crusher.PRESS_HALF, -1.2f, Crusher.PRESS_HALF, -0.12f, -Crusher.PRESS_HALF, -0.12f),
        Metal.STEEL, Metal.GUN, 0.08f, 0.45f,
    )
    private val teeth = polygon(*FloatArray(26) { i ->
        val k = i / 2
        if (i % 2 == 0) -Crusher.PRESS_HALF + k * Crusher.PRESS_HALF / 6 else if (k % 2 == 0) -0.14f else 0.12f
    })
    private val shoe = Plate(floatArrayOf(-0.55f, -0.4f, 0.55f, -0.4f, 0.7f, 0f, -0.7f, 0f), Metal.GUN_LIGHT, Metal.IRON, 0.07f, 0.35f)
    private val gear = cog(0.9f, 12, 0.2f)

    private val soot = solid(Metal.SOOT)
    private val iron = solid(Metal.IRON)
    private val steel = solid(Metal.STEEL)
    private val tooth = solid(Metal.STEEL_LIGHT)
    private val eye = solid(Metal.HOT)
    private val lampOn = solid(Metal.HOT); private val lampOff = solid(Metal.RUST_DARK)
    private val legDark = line(Metal.SOOT, 0.5f); private val leg = line(Metal.GUN_LIGHT, 0.32f)
    private val rodDark = line(Metal.SOOT, 0.42f)
    private val rod = line(Metal.STEEL_LIGHT, 0.24f); private val hotRod = line(Metal.HOT, 0.26f)
    private val glow = line(fade(Metal.GLOW, 0.35f), 0.7f)
    private val brow = line(Metal.SOOT, 0.3f)
    private val danger = solid(fade(Metal.HOT, 0.4f))

    /** In world metres. */
    fun draw(c: Canvas, b: Crusher, track: Track, time: Float) {
        if (b.state == Crusher.State.RAISE) { // the patch of ground to stay out of
            val y = track.groundY(b.pressX)
            if ((time * 8).toInt() % 2 == 0) c.drawRect(b.pressX - Crusher.PRESS_HALF, y - 0.3f, b.pressX + Crusher.PRESS_HALF, y, danger)
        }
        for (i in 0 until 4) { // back pair first
            val phase = b.stride * 1.1f + i * 1.7f
            val footX = b.x - 1.6f + (i % 2) * 3.4f + (i / 2) * 0.5f + cos(phase) * 0.6f
            val footY = track.groundY(footX) - maxOf(0f, sin(phase)) * 0.7f
            val hipX = b.x - 1.4f + (i % 2) * 3f; val hipY = b.y - 2f
            val kneeX = (hipX + footX) / 2 + 0.5f; val kneeY = (hipY + footY) / 2
            for (p in 0..1) { val paint = if (p == 0) legDark else leg; c.drawLine(hipX, hipY, kneeX, kneeY, paint); c.drawLine(kneeX, kneeY, footX, footY - 0.3f, paint) }
            c.save(); c.translate(footX, footY); shoe.draw(c); c.restore()
        }

        // Three pistons from the beam to the press; broken ones hang short.
        val hot = b.state == Crusher.State.STUCK
        for (i in 0 until Crusher.PISTONS) {
            val px = b.pressX + (i - 1) * 0.95f
            val top = b.y + BEAM_Y
            if (i >= b.pistons) { c.drawLine(px, top, px + 0.2f, top + 0.9f, rodDark); continue }
            val foot = b.pressY - 1.1f
            if (hot) c.drawLine(px, top, px, foot, glow)
            c.drawLine(px, top, px, foot, rodDark)
            c.drawLine(px, top, px, foot, if (hot) hotRod else rod)
        }
        c.save(); c.translate(b.pressX, b.pressY)
        c.drawPath(teeth, tooth)
        head.draw(c)
        c.restore()

        c.save(); c.translate(b.x, b.y + sin(b.stride * 2.2f) * 0.06f)
        beam.draw(c)
        body.draw(c)
        skirt.draw(c)
        c.save(); c.translate(1.2f, -3.3f)
        c.drawCircle(0f, 0f, 1.05f, soot); c.rotate(b.stride * 40)
        c.drawPath(gear, steel); c.drawCircle(0f, 0f, 0.35f, iron)
        c.restore()
        c.drawCircle(-1.35f, -3.7f, 0.62f, soot); c.drawCircle(-1.45f, -3.65f, 0.45f, eye); c.drawCircle(-1.6f, -3.62f, 0.17f, soot)
        c.drawLine(-2.2f, -3.95f, -0.7f, -4.35f, brow)
        // The warning lamp on the beam flashes while the press is up.
        c.drawCircle(-6.3f, BEAM_Y - 0.65f, 0.34f, soot)
        c.drawCircle(-6.3f, BEAM_Y - 0.65f, 0.24f, if (b.state == Crusher.State.RAISE && (time * 8).toInt() % 2 == 0) lampOn else lampOff)
        c.restore()
    }
}
