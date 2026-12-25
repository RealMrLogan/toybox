package io.github.realmrlogan.jawbreaker.art

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import io.github.realmrlogan.jawbreaker.garage.Part
import io.github.realmrlogan.jawbreaker.run.AXLE_Y
import io.github.realmrlogan.jawbreaker.run.Kind
import io.github.realmrlogan.jawbreaker.run.Machine
import io.github.realmrlogan.jawbreaker.run.Spec
import kotlin.math.PI
import kotlin.math.sin

/** Shapes of one kind of machine, in metres around its centre. */
private class Shape(
    val light: Int, val dark: Int, val eye: Int,
    val chassis: FloatArray, val cab: FloatArray,
    val window: FloatArray,
    val hingeX: Float, val hingeY: Float,
    val upper: FloatArray,  // around the hinge
    val lower: FloatArray,
    val lip: Float,         // where the teeth meet
    val teethFrom: Float, val teethTo: Float, val teeth: Int,
    val stacks: FloatArray, // x, y of each pipe's foot
    val cogX: Float, val cogY: Float, val cogR: Float,
)

private fun shapeOf(kind: Kind) = when (kind) {
    Kind.BREAKER -> Shape(
        Metal.YELLOW, Metal.YELLOW_DARK, Metal.GLOW,
        chassis = floatArrayOf(-1.7f, -0.35f, 0.85f, -0.4f, 0.95f, 0.35f, 0.7f, 0.5f, -1.45f, 0.5f, -1.75f, 0.2f),
        cab = floatArrayOf(-0.8f, -0.35f, -0.62f, -1.1f, 0.2f, -1.15f, 0.62f, -0.4f),
        window = floatArrayOf(-0.1f, -0.98f, 0.18f, -0.98f, 0.42f, -0.55f, -0.1f, -0.62f),
        hingeX = 0.5f, hingeY = -0.5f,
        upper = floatArrayOf(-0.15f, -0.2f, 0.9f, -0.36f, 1.5f, -0.1f, 1.7f, 0.22f, 0f, 0.24f),
        lower = floatArrayOf(0.7f, -0.12f, 2.05f, -0.12f, 2.2f, 0f, 1.85f, 0.2f, 0.75f, 0.32f),
        lip = -0.12f, teethFrom = 1.05f, teethTo = 2.1f, teeth = 5,
        stacks = floatArrayOf(-1.05f, -0.35f, -1.35f, -0.35f), cogX = -1.15f, cogY = -0.02f, cogR = 0.3f)
    Kind.HOPPER -> Shape(
        Metal.YELLOW, Metal.YELLOW_DARK, Metal.GLOW,
        chassis = floatArrayOf(-1.4f, -0.3f, 0.55f, -0.36f, 0.7f, 0.2f, 0.4f, 0.34f, -1.1f, 0.34f, -1.5f, 0.05f),
        cab = floatArrayOf(-0.95f, -0.3f, -0.5f, -1.05f, 0f, -1.1f, 0.42f, -0.34f),
        window = floatArrayOf(-0.25f, -0.94f, 0f, -0.95f, 0.24f, -0.5f, -0.25f, -0.58f),
        hingeX = 0.32f, hingeY = -0.44f,
        upper = floatArrayOf(-0.12f, -0.16f, 0.75f, -0.26f, 1.3f, 0f, 1.48f, 0.2f, 0f, 0.22f),
        lower = floatArrayOf(0.5f, -0.1f, 1.75f, -0.1f, 1.85f, 0f, 1.5f, 0.16f, 0.55f, 0.26f),
        lip = -0.1f, teethFrom = 0.8f, teethTo = 1.75f, teeth = 5,
        stacks = floatArrayOf(-0.95f, -0.3f), cogX = -0.72f, cogY = -0.02f, cogR = 0.24f)
    Kind.MAGNET -> Shape(
        0xFF8C4A63.toInt(), 0xFF43202F.toInt(), Metal.HOT,
        chassis = floatArrayOf(-1.65f, -0.3f, 0.7f, -0.38f, 0.8f, 0.35f, -1.45f, 0.42f, -1.7f, 0.1f),
        cab = floatArrayOf(-0.6f, -0.3f, -0.5f, -0.95f, 0.15f, -1f, 0.52f, -0.36f),
        window = floatArrayOf(-0.15f, -0.84f, 0.12f, -0.85f, 0.32f, -0.48f, -0.15f, -0.54f),
        hingeX = 0.42f, hingeY = -0.46f,
        upper = floatArrayOf(-0.12f, -0.16f, 0.75f, -0.26f, 1.45f, 0.2f, 0f, 0.22f),
        lower = floatArrayOf(0.6f, -0.1f, 1.95f, -0.1f, 1.7f, 0.18f, 0.65f, 0.28f),
        lip = -0.1f, teethFrom = 0.95f, teethTo = 1.8f, teeth = 4,
        stacks = floatArrayOf(-1.4f, -0.3f), cogX = -1.1f, cogY = 0.02f, cogR = 0.24f)
    Kind.NIPPER -> Shape(
        Metal.RUST, Metal.RUST_DARK, Metal.HOT,
        chassis = floatArrayOf(-1.15f, -0.2f, 0.55f, -0.28f, 0.65f, 0.35f, -0.95f, 0.38f, -1.2f, 0.1f),
        cab = floatArrayOf(-0.75f, -0.2f, -0.35f, -0.72f, 0.12f, -0.75f, 0.42f, -0.26f),
        window = floatArrayOf(-0.15f, -0.62f, 0.1f, -0.62f, 0.28f, -0.36f, -0.1f, -0.42f),
        hingeX = 0.3f, hingeY = -0.36f,
        upper = floatArrayOf(-0.1f, -0.14f, 0.7f, -0.2f, 1.35f, 0.16f, 0f, 0.18f),
        lower = floatArrayOf(0.45f, -0.08f, 1.65f, -0.08f, 1.35f, 0.14f, 0.5f, 0.22f),
        lip = -0.08f, teethFrom = 0.75f, teethTo = 1.55f, teeth = 5,
        stacks = floatArrayOf(-0.85f, -0.2f), cogX = -0.7f, cogY = 0.03f, cogR = 0.2f)
    Kind.RAM -> Shape(
        Metal.GUN_LIGHT, Metal.IRON, Metal.HOT,
        chassis = floatArrayOf(-2f, -0.5f, 0.95f, -0.6f, 1.1f, 0.4f, -1.7f, 0.5f, -2.05f, 0.2f),
        cab = floatArrayOf(-1.2f, -0.5f, -1.1f, -1.25f, 0f, -1.3f, 0.45f, -0.58f),
        window = floatArrayOf(-0.4f, -1.08f, -0.05f, -1.1f, 0.2f, -0.74f, -0.35f, -0.8f),
        hingeX = 0.55f, hingeY = -0.68f,
        upper = floatArrayOf(-0.15f, -0.25f, 0.7f, -0.42f, 1.75f, 0.3f, 1.6f, 0.44f, 0f, 0.44f),
        lower = floatArrayOf(0.8f, -0.12f, 2.35f, -0.12f, 2.6f, 0.45f, 2.2f, 0.4f, 0.9f, 0.35f),
        lip = -0.12f, teethFrom = 1.15f, teethTo = 2.2f, teeth = 4,
        stacks = floatArrayOf(-1.45f, -0.5f, -1.75f, -0.5f), cogX = -1.45f, cogY = -0.05f, cogR = 0.32f)
    Kind.HAULER -> Shape(
        0xFF7C8A6A.toInt(), 0xFF37402F.toInt(), Metal.GLOW,
        chassis = floatArrayOf(-2.75f, -0.2f, 1.3f, -0.3f, 1.4f, 0.4f, -2.6f, 0.45f),
        cab = floatArrayOf(0.15f, -0.25f, 0.2f, -1.55f, 0.85f, -1.6f, 1.2f, -0.75f, 1.3f, -0.28f),
        window = floatArrayOf(0.5f, -1.38f, 0.78f, -1.4f, 1.02f, -0.85f, 0.5f, -0.88f),
        hingeX = 1.1f, hingeY = -0.42f,
        upper = floatArrayOf(-0.1f, -0.16f, 0.8f, -0.22f, 1.4f, 0.1f, 1.45f, 0.24f, 0f, 0.24f),
        lower = floatArrayOf(1.2f, -0.08f, 2.6f, -0.08f, 2.5f, 0.2f, 1.3f, 0.32f),
        lip = -0.08f, teethFrom = 1.55f, teethTo = 2.45f, teeth = 4,
        stacks = floatArrayOf(0.02f, -0.9f), cogX = -0.5f, cogY = 0.08f, cogR = 0.24f)
}

/** Draws one kind of machine. [levels] makes the player's upgrades visible. Reuse one instance per kind. */
class MachineArt(private val kind: Kind, private val spec: Spec, levels: Map<Part, Int> = emptyMap()) {
    private val shape = shapeOf(kind)
    private val jawLevel = levels[Part.JAW] ?: 0
    private val armourLevel = levels[Part.ARMOUR] ?: 0
    private val boostLevel = levels[Part.BOOST] ?: 0
    private val stacks = if (!kind.isPlayers) shape.stacks else shape.stacks[0].let { first ->
        FloatArray(2 * (2 + (levels[Part.ENGINE] ?: 0) / 2)) { if (it % 2 == 0) first + 0.05f - 0.2f * (it / 2) else shape.stacks[1] }
    }

    private val chassis = Plate(shape.chassis, shape.light, shape.dark)
    private val cab = Plate(shape.cab, mix(shape.light, Metal.STEEL_LIGHT, 0.12f), shape.dark)
    private val upper = Plate(shape.upper, shape.light, shape.dark)
    private val lower = Plate(shape.lower, Metal.STEEL, Metal.GUN)
    private val armour = List((armourLevel + 1) / 2) { i ->
        val x = shape.chassis[0] + 0.15f + i * if (kind == Kind.HOPPER) 0.58f else 0.72f
        Plate(floatArrayOf(x, -0.24f, x + 0.55f, -0.24f, x + 0.5f, 0.28f, x + 0.06f, 0.28f), Metal.STEEL, Metal.GUN, rivetGap = 0.2f)
    }
    private val bin = if (kind != Kind.HAULER) null else
        Plate(floatArrayOf(-2.8f, -1.35f, -0.05f, -1.35f, -0.15f, -0.2f, -2.65f, -0.2f), Metal.RUST, Metal.RUST_DARK)
    private val stripes = if (kind != Kind.RAM) null else Path().apply {
        for (i in 0 until 4) {
            val x = -1.75f + i * 0.62f
            moveTo(x, -0.4f); lineTo(x + 0.26f, -0.4f); lineTo(x + 0.1f, -0.16f); lineTo(x - 0.16f, -0.16f); close()
        }
    }

    private val window = polygon(*shape.window)
    private val toothSize = 0.2f + 0.022f * jawLevel + if (kind == Kind.RAM) 0.06f else 0f
    private val lowerTeeth = teeth(shape.teethFrom, shape.teethTo, shape.lip, -toothSize)
    private val upperTeeth = teeth(shape.teethFrom - shape.hingeX + 0.08f, shape.teethTo - shape.hingeX, shape.lip - shape.hingeY - 0.16f, toothSize)
    private val mouth = Path()

    private val gear = cog(shape.cogR, 9, shape.cogR * 0.28f)
    private val tyre = cog(spec.wheelR, 14, spec.wheelR * 0.12f)
    private val junk = cog(0.42f, 8, 0.12f)

    private val soot = solid(Metal.SOOT)
    private val iron = solid(Metal.IRON)
    private val gun = solid(Metal.GUN)
    private val steel = solid(Metal.STEEL)
    private val tooth = solid(if (jawLevel >= 3) 0xFFFFF3D0.toInt() else Metal.STEEL_LIGHT)
    private val hot = solid(Metal.HOT)
    private val eye = solid(shape.eye)
    private val stripe = solid(Metal.HOT)
    private val outline = line(Metal.SOOT, 0.05f)
    private val rodDark = line(Metal.SOOT, 0.17f)
    private val rod = line(Metal.STEEL_LIGHT, 0.08f)
    private val sleeve = line(Metal.GUN_LIGHT, 0.13f)
    private val crack = line(fade(Metal.SOOT, 0.85f), 0.045f)
    private val flash = solid(Metal.GLOW)

    private fun teeth(from: Float, to: Float, y: Float, tall: Float) = Path().apply {
        val w = (to - from) / shape.teeth
        for (i in 0 until shape.teeth) {
            val x = from + i * w
            moveTo(x, y); lineTo(x + w * 0.62f, y + tall); lineTo(x + w * 0.95f, y); close()
        }
    }

    /** Draws a machine from the run at its own place in the world. */
    fun draw(c: Canvas, m: Machine, time: Float, gas: Boolean, boosting: Boolean) {
        c.save()
        c.translate(m.x, m.y)
        c.rotate(m.angle * 180 / PI.toFloat())
        val jaw = (m.jawOpen * (1 - m.snap)).coerceIn(0f, 1f)
        draw(c, jaw, m.wheelTurn, m.squash[0], m.squash[1], m.armour / m.spec.armour, m.hurt, time, gas, boosting)
        c.restore()
    }

    fun draw(c: Canvas, jaw: Float, turn: Float, rear: Float, front: Float, health: Float, hurt: Float, time: Float, gas: Boolean, boosting: Boolean) {
        val turnDeg = turn * 180 / PI.toFloat()
        val shake = if (gas) sin(time * 70) * 0.012f else sin(time * 30) * 0.006f

        c.save(); c.translate(shape.chassis[0] + 1.7f, 0f)
        if (boosting) flame(c, time)
        if (kind.isPlayers) nozzle(c)
        c.restore()
        for (i in stacks.indices step 2) stack(c, stacks[i], stacks[i + 1] + shake * (i + 1))
        bin?.let { b ->
            for (i in 0 until 4) { // the load, poking out of the bin
                c.save(); c.translate(-2.4f + i * 0.65f, -1.38f - (i % 2) * 0.12f); c.rotate(i * 37f)
                c.drawPath(junk, if (i % 2 == 0) gun else steel); c.drawPath(junk, outline); c.drawCircle(0f, 0f, 0.14f, soot)
                c.restore()
            }
            b.draw(c)
        }

        // The furnace shows between the jaws as they open.
        val open = -(5f + 33f * jaw)
        mouth.rewind()
        mouth.moveTo(shape.hingeX, shape.hingeY)
        mouth.lineTo(shape.teethFrom + 0.45f, shape.lip - 0.12f - 0.5f * jaw)
        mouth.lineTo(shape.teethFrom + 0.45f, shape.lip + 0.05f)
        mouth.lineTo(shape.hingeX, shape.lip + 0.1f)
        mouth.close()
        c.drawPath(mouth, soot)
        hot.alpha = (90 + 165 * jaw).toInt()
        c.drawCircle(shape.teethFrom - 0.05f, shape.lip - 0.12f - 0.12f * jaw, 0.13f + 0.1f * jaw, hot)

        if (kind == Kind.MAGNET) horseshoe(c)
        c.drawPath(lowerTeeth, tooth); c.drawPath(lowerTeeth, outline)
        lower.draw(c)
        cab.draw(c)
        c.drawPath(window, soot)

        c.save()
        c.translate(shape.hingeX, shape.hingeY); c.rotate(open)
        c.drawPath(upperTeeth, tooth); c.drawPath(upperTeeth, outline)
        upper.draw(c)
        c.restore()

        chassis.draw(c)
        stripes?.let { c.drawPath(it, stripe) }
        for (p in armour) p.draw(c)

        // Piston from the cab to the top jaw.
        val a = open * PI.toFloat() / 180
        val px = shape.hingeX + 0.55f * kotlin.math.cos(a) + 0.12f * sin(a)
        val py = shape.hingeY + 0.55f * sin(a) - 0.12f * kotlin.math.cos(a)
        val fx = shape.hingeX - 0.42f; val fy = shape.hingeY - 0.12f
        c.drawLine(fx, fy, px, py, rodDark)
        c.drawLine(fx, fy, px, py, rod)
        c.drawLine(fx, fy, fx + (px - fx) * 0.5f, fy + (py - fy) * 0.5f, sleeve)
        eye(c)
        c.drawCircle(shape.hingeX, shape.hingeY + 0.05f, 0.13f, soot)
        c.drawCircle(shape.hingeX, shape.hingeY + 0.05f, 0.085f, steel)

        c.save()
        c.translate(shape.cogX, shape.cogY)
        c.drawCircle(0f, 0f, shape.cogR * 1.18f, soot)
        c.rotate(turnDeg * 0.7f)
        c.drawPath(gear, steel); c.drawCircle(0f, 0f, shape.cogR * 0.42f, iron); c.drawCircle(0f, shape.cogR * 0.22f, shape.cogR * 0.12f, steel)
        c.restore()

        if (health < 0.7f) crackAt(c, shape.chassis[0] * 0.35f, -0.05f)
        if (health < 0.4f) { crackAt(c, shape.chassis[0] * 0.75f, 0.1f); crackAt(c, shape.hingeX - 0.5f, shape.hingeY - 0.2f) }

        wheel(c, -spec.wheelBase / 2, AXLE_Y - rear, turnDeg)
        wheel(c, spec.wheelBase / 2, AXLE_Y - front, turnDeg + 20)
        if (hurt > 0.6f) { flash.alpha = 200; c.drawCircle(shape.chassis[0] * 0.8f, -0.1f, 0.35f * hurt, flash) }
    }

    private fun eye(c: Canvas) {
        var x = 0f; var y = 0f
        for (i in 0 until 4) { x += shape.window[2 * i] / 4; y += shape.window[2 * i + 1] / 4 }
        c.drawCircle(x + 0.05f, y + 0.02f, 0.14f, eye)
        c.drawCircle(x + 0.09f, y + 0.03f, 0.055f, soot)
        // A heavy brow plate makes it scowl.
        c.drawLine(shape.window[0], shape.window[1] + 0.02f, shape.window[4], y - 0.04f, rodDark)
        c.drawLine(shape.window[0], shape.window[1], shape.window[4] - 0.02f, y - 0.07f, sleeve)
    }

    private fun stack(c: Canvas, x: Float, foot: Float) {
        c.drawRect(x - 0.1f, foot - 0.72f, x + 0.1f, foot, soot)
        c.drawRect(x - 0.06f, foot - 0.7f, x + 0.06f, foot, gun)
        c.drawRect(x - 0.06f, foot - 0.7f, x - 0.02f, foot, steel)
        c.drawRect(x - 0.13f, foot - 0.78f, x + 0.13f, foot - 0.66f, soot)
        c.drawRect(x - 0.09f, foot - 0.75f, x + 0.09f, foot - 0.69f, steel)
    }

    private fun nozzle(c: Canvas) {
        val r = 0.17f + 0.02f * boostLevel
        c.drawRect(-2f - 0.03f * boostLevel, -r, -1.6f, r, soot)
        c.drawRect(-1.95f - 0.03f * boostLevel, -r + 0.05f, -1.6f, 0f, steel)
        c.drawRect(-1.95f - 0.03f * boostLevel, 0f, -1.6f, r - 0.05f, gun)
    }

    /** A great red horseshoe on a crane arm, pointing forwards at its prey. */
    private fun horseshoe(c: Canvas) {
        c.drawLine(-1.05f, -0.3f, -0.95f, -1.35f, rodDark); c.drawLine(-1.05f, -0.3f, -0.95f, -1.35f, sleeve)
        for (side in floatArrayOf(-1f, 1f)) {
            c.drawLine(-1.1f, -1.45f + side * 0.02f, -0.75f, -1.45f + side * 0.26f, magnetEdge)
            c.drawLine(-0.75f, -1.45f + side * 0.26f, -0.3f, -1.45f + side * 0.26f, magnetEdge)
        }
        for (side in floatArrayOf(-1f, 1f)) {
            c.drawLine(-1.1f, -1.45f + side * 0.02f, -0.75f, -1.45f + side * 0.26f, magnet)
            c.drawLine(-0.75f, -1.45f + side * 0.26f, -0.45f, -1.45f + side * 0.26f, magnet)
            c.drawLine(-0.42f, -1.45f + side * 0.26f, -0.3f, -1.45f + side * 0.26f, magnetTip)
        }
    }
    private val magnetEdge = line(Metal.SOOT, 0.32f)
    private val magnet = line(0xFFD8402A.toInt(), 0.2f)
    private val magnetTip = line(Metal.STEEL_LIGHT, 0.2f)

    private val fire = Path()
    private fun flame(c: Canvas, time: Float) {
        val long = 1.5f + 0.35f * sin(time * 60) + 0.12f * boostLevel
        for (k in 0..1) {
            val s = 1f - 0.45f * k
            fire.rewind()
            fire.moveTo(-1.9f, -0.2f * s); fire.lineTo(-1.9f - long * s, 0.03f * sin(time * 90)); fire.lineTo(-1.9f, 0.2f * s); fire.close()
            hot.alpha = 255
            c.drawPath(fire, if (k == 0) hot else flash.apply { alpha = 255 })
        }
    }

    private fun wheel(c: Canvas, x: Float, y: Float, deg: Float) {
        val r = spec.wheelR
        c.save()
        c.translate(x, y); c.rotate(deg)
        c.drawPath(tyre, soot)
        c.drawCircle(0f, 0f, r * 0.8f, iron)
        c.drawCircle(0f, 0f, r * 0.6f, soot)
        c.drawCircle(0f, 0f, r * 0.54f, steel)
        c.drawCircle(0f, 0f, r * 0.44f, gun)
        for (i in 0 until 5) { c.rotate(72f); c.drawCircle(r * 0.31f, 0f, r * 0.085f, steel) }
        c.drawCircle(0f, 0f, r * 0.15f, steel)
        c.restore()
    }

    private fun crackAt(c: Canvas, x: Float, y: Float) {
        c.drawLine(x, y - 0.2f, x + 0.12f, y - 0.02f, crack)
        c.drawLine(x + 0.12f, y - 0.02f, x - 0.02f, y + 0.08f, crack)
        c.drawLine(x - 0.02f, y + 0.08f, x + 0.14f, y + 0.24f, crack)
    }
}
