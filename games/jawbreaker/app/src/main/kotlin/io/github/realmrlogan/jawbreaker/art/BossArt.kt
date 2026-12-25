package io.github.realmrlogan.jawbreaker.art

import android.graphics.Canvas
import io.github.realmrlogan.jawbreaker.run.Avalanche
import io.github.realmrlogan.jawbreaker.run.Boss
import io.github.realmrlogan.jawbreaker.run.Claw
import io.github.realmrlogan.jawbreaker.run.Crusher
import io.github.realmrlogan.jawbreaker.run.Dynamo
import io.github.realmrlogan.jawbreaker.run.Express
import io.github.realmrlogan.jawbreaker.run.Overlord
import io.github.realmrlogan.jawbreaker.run.Refiner
import io.github.realmrlogan.jawbreaker.run.Smelter
import io.github.realmrlogan.jawbreaker.run.Track
import kotlin.math.PI
import kotlin.math.atan
import kotlin.math.cos
import kotlin.math.sin

/** Draws one boss, in world metres. */
interface BossArt {
    fun draw(c: Canvas, track: Track, time: Float)

    companion object {
        fun of(boss: Boss): BossArt = when (boss) {
            is Crusher -> CrusherArt(boss)
            is Smelter -> SmelterArt(boss)
            is Express -> ExpressArt(boss)
            is Refiner -> RefinerArt(boss)
            is Claw -> ClawArt(boss)
            is Overlord -> OverlordArt(boss)
            is Avalanche -> AvalancheArt(boss)
            is Dynamo -> DynamoArt(boss)
            else -> error("no art for $boss")
        }
    }
}

/** The stamping legs that the walking bosses share. */
internal class Legs(private val spread: Float) {
    private val shoe = Plate(floatArrayOf(-0.55f, -0.4f, 0.55f, -0.4f, 0.7f, 0f, -0.7f, 0f), Metal.GUN_LIGHT, Metal.IRON, 0.07f, 0.35f)
    private val dark = line(Metal.SOOT, 0.5f)
    private val leg = line(Metal.GUN_LIGHT, 0.32f)

    fun draw(c: Canvas, b: Boss, track: Track) {
        for (i in 0 until 4) { // back pair first
            val phase = b.stride * 1.1f + i * 1.7f
            val footX = b.x - spread / 2 + (i % 2) * spread + (i / 2) * 0.5f + cos(phase) * 0.6f
            val footY = track.groundY(footX) - maxOf(0f, sin(phase)) * 0.7f
            val hipX = b.x + (i % 2 - 0.45f) * spread * 0.88f; val hipY = b.y - 2f
            val kneeX = (hipX + footX) / 2 + 0.5f; val kneeY = (hipY + footY) / 2
            for (p in 0..1) { val paint = if (p == 0) dark else leg; c.drawLine(hipX, hipY, kneeX, kneeY, paint); c.drawLine(kneeX, kneeY, footX, footY - 0.3f, paint) }
            c.save(); c.translate(footX, footY); shoe.draw(c); c.restore()
        }
    }
}

/** One angry eye under a heavy brow, looking back at the player. */
internal class Glare {
    private val soot = solid(Metal.SOOT); private val eye = solid(Metal.HOT); private val brow = line(Metal.SOOT, 0.3f)
    fun draw(c: Canvas, x: Float, y: Float) {
        c.drawCircle(x, y, 0.62f, soot); c.drawCircle(x - 0.1f, y + 0.05f, 0.45f, eye); c.drawCircle(x - 0.25f, y + 0.08f, 0.17f, soot)
        c.drawLine(x - 0.85f, y - 0.25f, x + 0.65f, y - 0.65f, brow)
    }
}

/** A blast furnace on crawler tracks. Its three chimneys count the parts that are left; the door shows when to bite. */
class SmelterArt(private val boss: Smelter) : BossArt {
    private val body = Plate(floatArrayOf(-2.7f, -1.2f, -2.9f, -3f, -1.8f, -5f, 1.6f, -5f, 2.8f, -3f, 2.7f, -1.2f), 0xFF7A3B2B.toInt(), 0xFF2E1512.toInt(), 0.1f, 0.6f)
    private val collar = Plate(floatArrayOf(-2.1f, -5.4f, 1.9f, -5.4f, 1.9f, -4.8f, -2.1f, -4.8f), Metal.GUN_LIGHT, Metal.IRON, 0.08f, 0.5f)
    private val chimney = Plate(floatArrayOf(-0.42f, -1.7f, 0.42f, -1.7f, 0.5f, 0f, -0.5f, 0f), Metal.GUN_LIGHT, Metal.IRON, 0.08f, 0.5f)
    private val stump = Plate(floatArrayOf(-0.42f, -0.5f, 0f, -0.25f, 0.42f, -0.6f, 0.5f, 0f, -0.5f, 0f), Metal.GUN, Metal.IRON, 0.08f, 0.5f)
    private val door = Plate(floatArrayOf(-0.16f, -0.95f, 0.16f, -0.95f, 0.16f, 0.95f, -0.16f, 0.95f), Metal.STEEL, Metal.GUN, 0.08f, 0.5f)
    private val soot = solid(Metal.SOOT); private val steel = solid(Metal.STEEL); private val iron = solid(Metal.IRON)
    private val hot = solid(Metal.HOT); private val glow = solid(Metal.GLOW); private val halo = solid(fade(Metal.GLOW, 0.25f))
    private val seam = line(Metal.HOT, 0.1f)
    private val wheel = cog(0.62f, 10, 0.14f)
    private val glare = Glare()

    override fun draw(c: Canvas, track: Track, time: Float) {
        c.save(); c.translate(boss.x, boss.y); c.rotate(atan(track.slope(boss.x)) * 180 / PI.toFloat())
        c.drawRoundRect(-3f, -1.5f, 3f, 0.1f, 0.8f, 0.8f, soot)
        c.drawRoundRect(-2.85f, -1.35f, 2.85f, -0.05f, 0.65f, 0.65f, iron)
        for (i in 0 until 4) { c.save(); c.translate(-2.1f + i * 1.4f, -0.7f); c.rotate(boss.stride * 90); c.drawPath(wheel, steel); c.drawCircle(0f, 0f, 0.22f, soot); c.restore() }
        c.translate(0f, sin(boss.stride * 3) * 0.04f)
        for (i in 0 until Boss.HEARTS) {
            c.save(); c.translate(-1.2f + i * 1.15f, -5.3f + if (i == 0) boss.recoil * 0.3f else 0f)
            if (i < boss.hearts) { chimney.draw(c); c.drawOval(-0.36f, -1.8f, 0.36f, -1.6f, if (i == 0 && boss.recoil > 0.3f) glow else hot) } else stump.draw(c)
            c.restore()
        }
        body.draw(c)
        collar.draw(c)
        seam.alpha = (150 + 90 * sin(time * 5)).toInt()
        c.drawLine(-0.4f, -4.4f, 0.5f, -3.4f, seam); c.drawLine(0.5f, -3.4f, 0.2f, -2.4f, seam); c.drawLine(0.5f, -3.4f, 1.6f, -2.9f, seam)
        // The furnace mouth; its door slides up when it has to cool.
        c.drawRect(-3.05f, -3f, -1.35f, -1.1f, soot)
        if (boss.door > 0.05f) {
            c.drawCircle(-2.4f, -2f, 1.7f * boss.door, halo)
            c.drawRect(-2.95f, -2.95f, -1.45f, -1.15f, hot); c.drawCircle(-2.2f, -1.9f, 0.55f + 0.1f * sin(time * 12), glow)
        }
        for (k in 0 until 4) { c.save(); c.translate(-2.75f + k * 0.38f, -2.05f - 1.7f * boss.door); door.draw(c); c.restore() }
        glare.draw(c, -1.3f, -4.05f)
        c.restore()
    }
}

/** An engine and its wagons, seen from the side as they flee to the right. */
class ExpressArt(private val boss: Express) : BossArt {
    private val boiler = Plate(floatArrayOf(-0.8f, -3f, 3.2f, -3f, 3.8f, -2.2f, 3.6f, -1.1f, -0.8f, -1.1f), 0xFF3F5F73.toInt(), 0xFF16232C.toInt(), 0.09f, 0.5f)
    private val cab = Plate(floatArrayOf(-3f, -4.1f, -0.6f, -4.1f, -0.6f, -0.9f, -2.8f, -0.9f), 0xFF56798F.toInt(), 0xFF1C2D38.toInt(), 0.09f, 0.5f)
    private val roof = Plate(floatArrayOf(-3.3f, -4.4f, -0.3f, -4.4f, -0.4f, -4f, -3.2f, -4f), Metal.GUN_LIGHT, Metal.IRON, 0.08f, 0.5f)
    private val funnel = Plate(floatArrayOf(2.1f, -4.5f, 3.1f, -4.5f, 2.85f, -2.9f, 2.35f, -2.9f), Metal.GUN_LIGHT, Metal.IRON, 0.08f, 0.5f)
    private val wagon = Plate(floatArrayOf(-2.5f, -2.4f, 2.5f, -2.4f, 2.3f, -0.9f, -2.3f, -0.9f), Metal.RUST, Metal.RUST_DARK, 0.09f, 0.55f)
    private val last = Plate(floatArrayOf(-2.5f, -2.4f, 2.5f, -2.4f, 2.3f, -0.9f, -2.3f, -0.9f), 0xFFC0452F.toInt(), 0xFF4A1812.toInt(), 0.09f, 0.55f)
    private val soot = solid(Metal.SOOT); private val steel = solid(Metal.STEEL); private val gun = solid(Metal.GUN)
    private val glow = solid(Metal.GLOW); private val dull = solid(Metal.RUST_DARK)
    private val rod = line(Metal.STEEL_LIGHT, 0.14f); private val coupling = line(Metal.SOOT, 0.3f)
    private val wheel = cog(0.55f, 12, 0.08f); private val big = cog(0.8f, 14, 0.1f)
    private val scrap = cog(0.55f, 8, 0.15f)
    private val barrels = DrumArt()
    private val glare = Glare()

    override fun draw(c: Canvas, track: Track, time: Float) {
        for (k in boss.hearts - 1 downTo 0) on(c, track, boss.x - Express.ENGINE_BACK - (k + 0.5f) * Express.WAGON) {
            c.drawLine(2.2f, -0.9f, 3.4f, -0.9f, coupling)
            val isLast = k == boss.hearts - 1
            for (i in 0 until 4) {
                if (isLast) barrels.barrel(c, -1.65f + i * 1.1f, -2.75f, 0f)
                else { c.save(); c.translate(-1.6f + i * 1.1f, -2.5f); c.rotate(i * 40f); c.drawPath(scrap, if (i % 2 == 0) steel else gun); c.drawCircle(0f, 0f, 0.18f, soot); c.restore() }
            }
            (if (isLast) last else wagon).draw(c)
            c.drawRect(-2.4f, -1f, 2.4f, -0.7f, soot)
            for (x in floatArrayOf(-1.5f, 1.5f)) wheel(c, x, 0.55f, wheel)
        }
        on(c, track, boss.x) {
            c.translate(0f, sin(boss.stride * 2) * 0.03f)
            funnel.draw(c); boiler.draw(c); cab.draw(c); roof.draw(c)
            glare.draw(c, -1.9f, -3f)
            c.drawCircle(3.7f, -2.3f, 0.3f, soot); c.drawCircle(3.7f, -2.3f, 0.2f, glow)
            c.drawRect(-3f, -1.1f, 3.6f, -0.75f, soot)
            for (x in floatArrayOf(-1.9f, 0f, 1.9f)) wheel(c, x, 0.8f, big)
            val a = boss.stride / 0.8f
            c.drawLine(-1.9f + cos(a) * 0.4f, -0.8f + sin(a) * 0.4f, 1.9f + cos(a) * 0.4f, -0.8f + sin(a) * 0.4f, coupling)
            c.drawLine(-1.9f + cos(a) * 0.4f, -0.8f + sin(a) * 0.4f, 1.9f + cos(a) * 0.4f, -0.8f + sin(a) * 0.4f, rod)
            c.drawCircle(1f, -2.1f, 0.42f, soot); c.drawCircle(1f, -2.1f, 0.32f, if (boss.tired) dull else glow) // the steam gauge
        }
    }

    private inline fun on(c: Canvas, track: Track, x: Float, paint: () -> Unit) {
        c.save(); c.translate(x, track.groundY(x)); c.rotate(atan(track.slope(x)) * 180 / PI.toFloat())
        paint()
        c.restore()
    }

    private fun wheel(c: Canvas, x: Float, r: Float, shape: android.graphics.Path) {
        c.save(); c.translate(x, -r); c.rotate(boss.stride / r * 57)
        c.drawCircle(0f, 0f, r, soot); c.drawPath(shape, steel); c.drawCircle(0f, 0f, r * 0.62f, gun)
        for (k in 0 until 3) { c.rotate(60f); c.drawRect(-r * 0.6f, -0.06f, r * 0.6f, 0.06f, steel) }
        c.restore()
    }
}

/** A refinery that got up and walked. Its three tanks are its hearts, and they glow while it is stunned. */
class RefinerArt(private val boss: Refiner) : BossArt {
    private val deck = Plate(floatArrayOf(-3.2f, -3f, 3.2f, -3f, 2.8f, -1.6f, -2.8f, -1.6f), Metal.GUN_LIGHT, Metal.IRON, 0.1f, 0.5f)
    private val tower = Plate(floatArrayOf(1.7f, -7.6f, 2.7f, -7.6f, 2.9f, -3f, 1.5f, -3f), 0xFF5C7C6B.toInt(), 0xFF1F2E28.toInt(), 0.09f, 0.5f)
    private val face = Plate(floatArrayOf(-3.4f, -4.6f, -1.6f, -4.9f, -1.3f, -2.6f, -3.1f, -2.4f), 0xFF6E927E.toInt(), 0xFF25382F.toInt(), 0.09f, 0.45f)
    private val gun = Plate(floatArrayOf(-0.3f, -2f, 0.3f, -2f, 0.36f, 0f, -0.36f, 0f), Metal.STEEL, Metal.GUN, 0.08f, 0.5f)
    private val soot = solid(Metal.SOOT); private val shell = solid(0xFF7FA38E.toInt()); private val shade = solid(0xFF456355.toInt())
    private val hot = solid(Metal.HOT); private val glow = solid(Metal.GLOW); private val halo = solid(fade(Metal.GLOW, 0.3f)); private val burnt = solid(Metal.RUST_DARK)
    private val shine = solid(fade(Metal.STEEL_LIGHT, 0.5f))
    private val pipeDark = line(Metal.SOOT, 0.36f); private val pipe = line(Metal.STEEL, 0.2f)
    private val band = line(Metal.SOOT, 0.1f)
    private val heat = solid(Metal.HOT)
    private val shard = polygon(-0.95f, 0.1f, -0.8f, -0.5f, -0.5f, -0.1f, -0.2f, -0.6f, 0.1f, -0.05f, 0.5f, -0.45f, 0.95f, 0.1f, 0.6f, 0.8f, -0.6f, 0.8f)
    private val legs = Legs(4.4f)
    private val glare = Glare()

    override fun draw(c: Canvas, track: Track, time: Float) {
        legs.draw(c, boss, track)
        c.save(); c.translate(boss.x, boss.y + sin(boss.stride * 2.2f) * 0.06f)
        if (boss.open) c.rotate(sin(time * 30) * 0.8f)
        tower.draw(c)
        c.drawCircle(2.2f, -7.9f, 0.3f + 0.08f * sin(time * 14), hot); c.drawCircle(2.2f, -7.85f, 0.16f, glow) // the flare on top
        for (p in listOf(pipeDark, pipe)) { c.drawLine(-1f, -3f, -1f, -5.9f, p); c.drawLine(-1f, -5.9f, 1.8f, -5.9f, p); c.drawLine(0.9f, -3f, 0.9f, -5.2f, p) }
        heat.color = mix(Metal.HOT, Metal.GLOW, 0.5f + 0.5f * sin(time * 9)) // a slow pulse: tanks this big mustn't strobe
        for (i in 0 until Boss.HEARTS) {
            val x = -1f + i * 1.15f; val y = -4.15f - (i % 2) * 1.25f
            c.save(); c.translate(x, y)
            if (i < boss.hearts) {
                if (boss.open) c.drawCircle(0f, 0f, 1.35f, halo)
                c.drawCircle(0f, 0f, 1f, soot)
                c.drawCircle(0f, 0f, 0.9f, if (boss.open) heat else shade)
                if (!boss.open) c.drawCircle(-0.12f, -0.15f, 0.7f, shell)
                c.drawLine(-0.9f, 0.1f, 0.9f, 0.1f, band); c.drawCircle(-0.35f, -0.4f, 0.17f, shine)
            } else { c.drawPath(shard, soot); c.scale(0.85f, 0.85f); c.drawPath(shard, burnt) }
            c.restore()
        }
        c.save(); c.translate(-0.6f, -5.2f + boss.recoil * 0.4f); c.rotate(-28f); gun.draw(c); c.restore()
        deck.draw(c)
        face.draw(c)
        glare.draw(c, -2.45f, -3.7f)
        c.restore()
    }
}
