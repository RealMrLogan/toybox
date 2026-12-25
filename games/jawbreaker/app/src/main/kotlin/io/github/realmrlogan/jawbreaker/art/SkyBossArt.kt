package io.github.realmrlogan.jawbreaker.art

import android.graphics.Canvas
import io.github.realmrlogan.jawbreaker.run.Boss
import io.github.realmrlogan.jawbreaker.run.Claw
import io.github.realmrlogan.jawbreaker.run.Overlord
import io.github.realmrlogan.jawbreaker.run.Track
import kotlin.math.sin

/** A harbour crane on legs. Its three pulleys are its hearts, and its claw hangs out behind it. */
class ClawArt(private val boss: Claw) : BossArt {
    private val body = Plate(floatArrayOf(-2.4f, -5f, 2.2f, -5f, 2.8f, -3.2f, 2.4f, -1.7f, -2.2f, -1.7f, -2.7f, -3.4f), 0xFFC9772E.toInt(), 0xFF4A2410.toInt(), 0.1f, 0.55f)
    private val cab = Plate(floatArrayOf(-2.5f, -6.4f, -0.5f, -6.4f, -0.3f, -4.8f, -2.4f, -4.8f), 0xFFE39A45.toInt(), 0xFF6B3516.toInt(), 0.09f, 0.45f)
    private val soot = solid(Metal.SOOT); private val steel = solid(Metal.STEEL); private val burnt = solid(Metal.RUST_DARK)
    private val hot = solid(Metal.HOT); private val danger = solid(fade(Metal.HOT, 0.5f)); private val halo = solid(fade(Metal.GLOW, 0.3f))
    private val boomDark = line(Metal.SOOT, 0.62f); private val boom = line(0xFFC9772E.toInt(), 0.4f)
    private val cable = line(Metal.SOOT, 0.16f)
    private val pulley = cog(0.62f, 10, 0.12f)
    private val hub = Plate(floatArrayOf(-0.75f, -3f, 0.75f, -3f, 0.95f, -2f, -0.95f, -2f), Metal.STEEL, Metal.GUN, 0.08f, 0.35f)
    private val finger = polygon(0.1f, -2.4f, 1.1f, -2.2f, 1.45f, -1.1f, 0.75f, 0.15f, 0.8f, -1.1f, 0.4f, -1.7f)
    private val edge = line(Metal.SOOT, 0.12f)
    private val legs = Legs(4f)
    private val glare = Glare()

    override fun draw(c: Canvas, track: Track, time: Float) {
        val y = boss.y + sin(boss.stride * 2.2f) * 0.05f
        val topY = y - 8.2f
        // The boom reaches back over the claw.
        for (p in 0..1) { val paint = if (p == 0) boomDark else boom; c.drawLine(boss.x + 0.6f, y - 5f, boss.x - 1.6f, topY, paint); c.drawLine(boss.x - 1.6f, topY, boss.clawX, topY, paint) }
        c.drawLine(boss.clawX, topY, boss.clawX, boss.clawY - 2.8f, cable)
        c.drawCircle(boss.clawX, topY, 0.45f, soot); c.drawCircle(boss.clawX, topY, 0.3f, steel)
        legs.draw(c, boss, track)
        c.save(); c.translate(boss.x, y)
        cab.draw(c); body.draw(c)
        for (i in 0 until Boss.HEARTS) {
            c.save(); c.translate(-1.2f + i * 1.4f, -2.8f)
            if (i < boss.hearts) { c.drawCircle(0f, 0f, 0.7f, soot); c.rotate(boss.clawY * 90); c.drawPath(pulley, steel); c.drawCircle(0f, 0f, 0.24f, hot) }
            else { c.drawCircle(0f, 0f, 0.6f, soot); c.drawCircle(0f, 0f, 0.4f, burnt) }
            c.restore()
        }
        glare.draw(c, -1.6f, -5.5f)
        c.restore()

        val ground = track.groundY(boss.clawX)
        if (boss.state == Claw.State.AIM && (time * 8).toInt() % 2 == 0) c.drawRect(boss.clawX - Claw.CLAW_HALF, ground - 0.28f, boss.clawX + Claw.CLAW_HALF, ground, danger)
        c.save(); c.translate(boss.clawX + if (boss.state == Claw.State.AIM) sin(time * 50) * 0.05f else 0f, boss.clawY)
        if (boss.open) c.drawCircle(0f, -1.4f, 2.1f, halo)
        for (side in 0..1) { c.save(); if (side == 1) c.scale(-1f, 1f); c.drawPath(finger, edge); c.drawPath(finger, if (boss.open) hot else steel); c.restore() }
        hub.draw(c)
        c.restore()
    }
}

/** A mining saucer. Its three engines are its hearts. */
class OverlordArt(private val boss: Overlord) : BossArt {
    private val rim = Plate(floatArrayOf(-3.1f, -0.1f, -2f, -0.75f, 2f, -0.75f, 3.1f, -0.1f, 2.1f, 0.55f, -2.1f, 0.55f), 0xFF8D83B8.toInt(), 0xFF2C2744.toInt(), 0.1f, 0.5f)
    private val dome = Plate(floatArrayOf(-1.4f, -0.7f, -1.1f, -1.6f, -0.5f, -2f, 0.5f, -2f, 1.1f, -1.6f, 1.4f, -0.7f), 0xFF6FD0C4.toInt(), 0xFF1C4A4C.toInt(), 0.09f, 0.5f)
    private val nozzle = Plate(floatArrayOf(-0.35f, 0f, 0.35f, 0f, 0.55f, 0.6f, -0.55f, 0.6f), Metal.STEEL, Metal.GUN, 0.07f, 0.35f)
    private val soot = solid(Metal.SOOT); private val glow = solid(Metal.GLOW); private val hot = solid(Metal.HOT); private val dull = solid(Metal.RUST_DARK)
    private val beam = solid(0xFF8FF0E0.toInt())
    private val glare = Glare()

    override fun draw(c: Canvas, track: Track, time: Float) {
        c.save(); c.translate(boss.x, boss.middleY); c.rotate(sin(time * 1.7f) * 4 + boss.hurt * 8)
        for (i in 0 until Boss.HEARTS) {
            c.save(); c.translate(-1.5f + i * 1.5f, 0.5f)
            if (i < boss.hearts) for (k in 0 until 3) { val t = (time * 3 + k / 3f + i * 0.2f) % 1f; beam.alpha = (170 * (1 - t)).toInt(); c.drawOval(-0.4f - 0.3f * t, 0.5f + t, 0.4f + 0.3f * t, 0.8f + t, beam) }
            nozzle.draw(c); c.drawRect(-0.42f, 0.5f, 0.42f, 0.66f, if (i < boss.hearts) hot else dull)
            c.restore()
        }
        dome.draw(c)
        glare.draw(c, -0.3f, -1.25f)
        rim.draw(c)
        for (k in 0 until 6) c.drawCircle(-2.3f + k * 0.92f, -0.1f, 0.2f, if ((time * 3).toInt() % 6 == k) glow else soot)
        if (boss.recoil > 0f) c.drawCircle(0f, 0.8f, 0.7f * boss.recoil, glow)
        c.restore()
    }
}
