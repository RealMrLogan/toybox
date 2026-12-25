package io.github.realmrlogan.jawbreaker.art

import android.graphics.Canvas
import io.github.realmrlogan.jawbreaker.run.Avalanche
import io.github.realmrlogan.jawbreaker.run.Boss
import io.github.realmrlogan.jawbreaker.run.Dynamo
import io.github.realmrlogan.jawbreaker.run.Track
import kotlin.math.PI
import kotlin.math.atan
import kotlin.math.sin

/** Four road wheels in one long tread, which both of the last bosses roll on. */
private class Tread(private val half: Float) {
    private val soot = solid(Metal.SOOT); private val iron = solid(Metal.IRON); private val steel = solid(Metal.STEEL)
    private val wheel = cog(0.7f, 11, 0.14f)
    fun draw(c: Canvas, stride: Float) {
        c.drawRoundRect(-half, -1.7f, half, 0.1f, 0.9f, 0.9f, soot)
        c.drawRoundRect(-half + 0.16f, -1.54f, half - 0.16f, -0.06f, 0.75f, 0.75f, iron)
        val gap = 0.62f; val slide = ((stride % gap) + gap) % gap
        var x = -half + 0.7f
        while (x < half - 0.6f) { c.drawRect(x + slide * 0.9f, -1.74f, x + slide * 0.9f + 0.26f, -1.54f, steel); c.drawRect(x + gap - slide * 0.9f - 0.26f, -0.08f, x + gap - slide * 0.9f, 0.1f, steel); x += gap }
        for (i in 0 until 4) { c.save(); c.translate(-half + 1.05f + i * (2 * half - 2.1f) / 3, -0.8f); c.rotate(stride * 80); c.drawPath(wheel, steel); c.drawCircle(0f, 0f, 0.26f, soot); c.restore() }
    }
}

/** A snow cat with a blower on its tail. Its three engine blocks are its hearts, and ice covers them while they are stuck. */
class AvalancheArt(private val boss: Avalanche) : BossArt {
    private val body = Plate(floatArrayOf(-3.2f, -3.3f, 3.1f, -3.3f, 3.5f, -2.2f, 3f, -1.4f, -3f, -1.4f, -3.4f, -2.3f), 0xFFD8E6EE.toInt(), 0xFF56788C.toInt(), 0.1f, 0.55f)
    private val cab = Plate(floatArrayOf(0.9f, -5.7f, 2.9f, -5.7f, 3.3f, -3.3f, 0.7f, -3.3f), 0xFFE0573F.toInt(), 0xFF6E1E18.toInt(), 0.1f, 0.5f)
    private val face = Plate(floatArrayOf(-3.5f, -5f, -2.1f, -5.2f, -1.8f, -3.1f, -3.3f, -2.9f), 0xFFE0573F.toInt(), 0xFF6E1E18.toInt(), 0.09f, 0.45f)
    private val chute = Plate(floatArrayOf(-4.3f, -1.9f, -2.9f, -2.2f, -2.8f, -0.8f, -4.2f, -0.6f), Metal.STEEL, Metal.GUN, 0.09f, 0.4f)
    private val block = Plate(floatArrayOf(-0.5f, -1.1f, 0.5f, -1.1f, 0.5f, 0f, -0.5f, 0f), Metal.GUN_LIGHT, Metal.IRON, 0.08f, 0.3f)
    private val stump = Plate(floatArrayOf(-0.5f, -0.35f, -0.1f, -0.1f, 0.5f, -0.45f, 0.5f, 0f, -0.5f, 0f), Metal.RUST_DARK, Metal.IRON, 0.08f, 0.5f)
    private val soot = solid(Metal.SOOT); private val hot = solid(Metal.HOT); private val glass = solid(0xFFFFE6A8.toInt()); private val steel = solid(Metal.STEEL)
    private val ice = solid(0xC8A9F0FF.toInt()); private val iceEdge = line(0xFFE9FCFF.toInt(), 0.09f); private val halo = solid(fade(0xFFA9F0FF.toInt(), 0.3f)); private val snow = solid(0xFFF3FAFF.toInt())
    private val shard = polygon(-0.75f, 0.1f, -0.7f, -0.9f, -0.35f, -1.5f, 0.05f, -1.15f, 0.4f, -1.65f, 0.75f, -0.8f, 0.7f, 0.1f)
    private val fan = cog(0.62f, 7, 0.22f)
    private val tread = Tread(3.3f)
    private val glare = Glare()

    override fun draw(c: Canvas, track: Track, time: Float) {
        c.save(); c.translate(boss.x, boss.y); c.rotate(atan(track.slope(boss.x)) * 180 / PI.toFloat())
        tread.draw(c, boss.stride)
        c.translate(if (boss.open) sin(time * 34) * 0.04f else 0f, sin(boss.stride * 3) * 0.04f)
        cab.draw(c)
        c.drawRect(1.35f, -5.2f, 2.5f, -4.2f, soot); c.drawRect(1.45f, -5.1f, 2.4f, -4.3f, glass)
        for (i in 0 until Boss.HEARTS) {
            c.save(); c.translate(-1.35f + i * 1.0f, -3.25f)
            if (i < boss.hearts) {
                if (boss.open) c.drawCircle(0f, -0.6f, 1.3f, halo)
                block.draw(c)
                for (k in 0 until 3) c.drawRect(-0.34f, -0.95f + k * 0.28f, 0.34f, -0.83f + k * 0.28f, if (boss.open) steel else hot)
                if (boss.open) { c.drawPath(shard, ice); c.drawPath(shard, iceEdge) }
            } else stump.draw(c)
            c.restore()
        }
        body.draw(c)
        for (k in 0 until 5) c.drawCircle(-2.4f + k * 1.25f, -3.3f, 0.34f + 0.1f * (k % 2), snow) // snow caught on its deck
        c.save(); c.translate(-0.25f * boss.recoil, 0f)
        chute.draw(c)
        c.translate(-3.6f, -1.35f); c.rotate(if (boss.open) 0f else time * 500); c.drawCircle(0f, 0f, 0.7f, soot); c.drawPath(fan, steel); c.drawCircle(0f, 0f, 0.18f, soot)
        c.restore()
        face.draw(c)
        glare.draw(c, -2.65f, -4.1f)
        c.restore()
    }
}

/** A power station on treads. Its three coils are its hearts; the lamps on its flank show what its battery has left. */
class DynamoArt(private val boss: Dynamo) : BossArt {
    private val body = Plate(floatArrayOf(-3.4f, -3.8f, 3.2f, -3.8f, 3.6f, -2.6f, 3.2f, -1.4f, -3.2f, -1.4f, -3.6f, -2.6f), 0xFF6A5FA0.toInt(), 0xFF241E44.toInt(), 0.1f, 0.55f)
    private val drum = Plate(floatArrayOf(-0.6f, -5.6f, 2.8f, -5.6f, 3.1f, -3.8f, -0.9f, -3.8f), 0xFFC9772E.toInt(), 0xFF5A2C12.toInt(), 0.1f, 0.5f)
    private val face = Plate(floatArrayOf(-3.7f, -5.5f, -1.9f, -5.8f, -1.5f, -3.4f, -3.4f, -3.2f), 0xFF8B7DD0.toInt(), 0xFF322A60.toInt(), 0.09f, 0.45f)
    private val mast = Plate(floatArrayOf(-0.22f, -1.5f, 0.22f, -1.5f, 0.42f, 0f, -0.42f, 0f), Metal.STEEL, Metal.GUN, 0.07f, 0.5f)
    private val soot = solid(Metal.SOOT); private val steel = solid(Metal.STEEL_LIGHT); private val glow = solid(Metal.GLOW); private val dull = solid(Metal.RUST_DARK); private val hot = solid(Metal.HOT)
    private val volt = solid(Volt.BLUE); private val halo = solid(fade(Metal.GLOW, 0.3f))
    private val wound = line(0xFF6B3516.toInt(), 0.12f); private val ring = line(Metal.STEEL, 0.16f)
    private val field = line(Volt.BLUE, 0.14f)
    private val arc = Volt()
    private val tread = Tread(3.4f)
    private val glare = Glare()

    override fun draw(c: Canvas, track: Track, time: Float) {
        c.save(); c.translate(boss.x, boss.y); c.rotate(atan(track.slope(boss.x)) * 180 / PI.toFloat())
        tread.draw(c, boss.stride)
        c.translate(if (boss.open) sin(time * 30) * 0.05f else 0f, sin(boss.stride * 3) * 0.04f)
        for (i in 0 until Boss.HEARTS) {
            c.save(); c.translate(-0.2f + i * 1.25f, -5.5f)
            if (i < boss.hearts) {
                mast.draw(c)
                for (k in 0 until 3) c.drawLine(-0.4f, -0.3f - k * 0.38f, 0.4f, -0.3f - k * 0.38f, ring)
                if (boss.open) c.drawCircle(0f, -1.8f, 0.95f, halo)
                c.drawCircle(0f, -1.8f, 0.52f, soot); c.drawCircle(0f, -1.8f, 0.42f, if (boss.open) hot else volt)
            } else { c.drawRect(-0.4f, -0.5f, 0.4f, 0f, soot); c.drawCircle(0f, -0.5f, 0.3f, dull) }
            c.restore()
            if (!boss.open && i + 1 < boss.hearts) arc.draw(c, -0.2f + i * 1.25f, -7.3f, 1.05f + i * 1.25f, -7.3f, time + i, 0.3f)
        }
        drum.draw(c)
        for (k in 0 until 8) c.drawLine(-0.3f + k * 0.4f, -5.35f, -0.4f + k * 0.4f, -4f, wound)
        body.draw(c)
        for (k in 0 until Dynamo.FULL) { // the battery
            c.drawRect(-1.5f + k * 0.8f, -3.2f, -0.86f + k * 0.8f, -2.1f, soot)
            c.drawRect(-1.4f + k * 0.8f, -3.1f, -0.96f + k * 0.8f, -2.2f, if (!boss.open && k < boss.charge) glow else dull)
        }
        if (boss.recoil > 0f) c.drawCircle(-0.2f, -7.3f, 1f * boss.recoil, steel)
        face.draw(c)
        glare.draw(c, -2.75f, -4.6f)
        if (!boss.open) {
            field.alpha = (150 + 70 * sin(time * 6)).toInt()
            c.drawArc(-4.6f, -8.6f, 1.4f, 0.4f, 105f, 150f, false, field)
            arc.draw(c, -4.5f, -5.4f, -4.35f, -1.6f, time, 0.35f)
        }
        c.restore()
    }
}
