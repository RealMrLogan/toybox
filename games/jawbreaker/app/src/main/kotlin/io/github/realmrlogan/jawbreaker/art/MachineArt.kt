package io.github.realmrlogan.jawbreaker.art

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import io.github.realmrlogan.jawbreaker.garage.Coat
import io.github.realmrlogan.jawbreaker.garage.Hat
import io.github.realmrlogan.jawbreaker.garage.Look
import io.github.realmrlogan.jawbreaker.garage.Teeth
import io.github.realmrlogan.jawbreaker.garage.Wheels
import io.github.realmrlogan.jawbreaker.garage.Part
import io.github.realmrlogan.jawbreaker.run.AXLE_Y
import io.github.realmrlogan.jawbreaker.run.Kind
import io.github.realmrlogan.jawbreaker.run.Machine
import io.github.realmrlogan.jawbreaker.run.Spec
import kotlin.math.PI
import kotlin.math.abs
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
    Kind.DIGGER -> Shape(
        Metal.YELLOW, Metal.YELLOW_DARK, Metal.GLOW,
        chassis = floatArrayOf(-1.7f, -0.45f, 0.75f, -0.5f, 0.9f, 0.1f, 0.7f, 0.28f, -1.5f, 0.28f, -1.75f, 0.05f),
        cab = floatArrayOf(-1.15f, -0.45f, -1.1f, -1.35f, -0.1f, -1.35f, 0.25f, -0.5f),
        window = floatArrayOf(-0.5f, -1.2f, -0.18f, -1.2f, 0.05f, -0.75f, -0.5f, -0.75f),
        hingeX = 0.45f, hingeY = -0.62f,
        upper = floatArrayOf(-0.15f, -0.22f, 0.7f, -0.5f, 1.45f, -0.3f, 1.75f, 0.3f, 1.4f, 0.32f, 0f, 0.3f),
        lower = floatArrayOf(0.65f, -0.14f, 2.1f, -0.14f, 2.35f, 0.05f, 1.9f, 0.4f, 0.75f, 0.34f),
        lip = -0.14f, teethFrom = 1.05f, teethTo = 2.15f, teeth = 4,
        stacks = floatArrayOf(-1.3f, -0.45f), cogX = -0.6f, cogY = -0.1f, cogR = 0.24f)
    Kind.SHUNTER -> Shape(
        Metal.YELLOW, Metal.YELLOW_DARK, Metal.GLOW,
        chassis = floatArrayOf(-2.05f, -0.3f, 1f, -0.3f, 1.15f, 0.35f, 0.95f, 0.45f, -1.95f, 0.45f, -2.1f, 0.2f),
        cab = floatArrayOf(-2f, -0.3f, -2f, -1.45f, -0.85f, -1.45f, -0.8f, -0.95f, 0.75f, -0.95f, 0.85f, -0.3f),
        window = floatArrayOf(-1.55f, -1.28f, -1.05f, -1.28f, -1.05f, -0.8f, -1.55f, -0.8f),
        hingeX = 0.7f, hingeY = -0.45f,
        upper = floatArrayOf(-0.15f, -0.4f, 0.55f, -0.42f, 1.5f, -0.05f, 1.72f, 0.2f, 0f, 0.22f),
        lower = floatArrayOf(0.85f, -0.12f, 2.25f, -0.12f, 2.55f, 0.4f, 2f, 0.42f, 0.9f, 0.32f),
        lip = -0.12f, teethFrom = 1.2f, teethTo = 2.3f, teeth = 5,
        stacks = floatArrayOf(0.1f, -0.92f), cogX = -1.35f, cogY = 0.02f, cogR = 0.26f)
    Kind.COMET -> Shape(
        Metal.YELLOW, Metal.YELLOW_DARK, Metal.GLOW,
        chassis = floatArrayOf(-1.8f, -0.42f, 0.7f, -0.25f, 0.95f, 0.15f, 0.6f, 0.32f, -1.5f, 0.32f, -1.85f, 0.1f),
        cab = floatArrayOf(-1.5f, -0.38f, -0.7f, -0.98f, -0.05f, -0.9f, 0.5f, -0.28f),
        window = floatArrayOf(-0.45f, -0.84f, -0.12f, -0.8f, 0.2f, -0.42f, -0.4f, -0.5f),
        hingeX = 0.45f, hingeY = -0.36f,
        upper = floatArrayOf(-0.12f, -0.16f, 0.8f, -0.16f, 1.6f, 0.1f, 1.62f, 0.2f, 0f, 0.2f),
        lower = floatArrayOf(0.6f, -0.08f, 2f, -0.08f, 2.15f, 0.02f, 1.7f, 0.18f, 0.65f, 0.26f),
        lip = -0.08f, teethFrom = 0.95f, teethTo = 2f, teeth = 6,
        stacks = floatArrayOf(-1.35f, -0.3f), cogX = -0.95f, cogY = -0.02f, cogR = 0.22f)
    Kind.GOLIATH -> Shape(
        Metal.YELLOW, Metal.YELLOW_DARK, Metal.GLOW,
        chassis = floatArrayOf(-2.2f, -0.55f, 0.95f, -0.6f, 1.15f, 0.3f, 0.9f, 0.5f, -2f, 0.5f, -2.25f, 0.2f),
        cab = floatArrayOf(-1.35f, -0.55f, -1.3f, -1.5f, -0.35f, -1.5f, 0.1f, -0.6f),
        window = floatArrayOf(-0.8f, -1.35f, -0.45f, -1.35f, -0.18f, -0.85f, -0.8f, -0.88f),
        hingeX = 0.4f, hingeY = -0.85f,
        upper = floatArrayOf(-0.25f, -0.35f, 0.9f, -0.62f, 1.9f, -0.3f, 2.3f, 0.45f, 1.9f, 0.5f, 0f, 0.42f),
        lower = floatArrayOf(0.75f, -0.16f, 2.5f, -0.16f, 2.8f, 0.05f, 2.35f, 0.45f, 0.85f, 0.42f),
        lip = -0.16f, teethFrom = 1.1f, teethTo = 2.55f, teeth = 4,
        stacks = floatArrayOf(-1.6f, -0.55f), cogX = -0.7f, cogY = -0.08f, cogR = 0.34f)
    Kind.MAMMOTH -> Shape(
        Metal.YELLOW, Metal.YELLOW_DARK, Metal.GLOW,
        chassis = floatArrayOf(-2f, -0.6f, 0.9f, -0.62f, 1.1f, 0.25f, 0.85f, 0.45f, -1.8f, 0.45f, -2.05f, 0.15f),
        cab = floatArrayOf(-1.75f, -0.6f, -1.55f, -1.35f, -0.9f, -1.55f, 0f, -1.4f, 0.35f, -0.65f),
        window = floatArrayOf(-0.5f, -1.24f, -0.15f, -1.2f, 0.08f, -0.8f, -0.5f, -0.84f),
        hingeX = 0.5f, hingeY = -0.75f,
        upper = floatArrayOf(-0.2f, -0.38f, 0.8f, -0.58f, 1.7f, -0.2f, 2.05f, 0.4f, 1.6f, 0.44f, 0f, 0.38f),
        lower = floatArrayOf(0.75f, -0.14f, 2.4f, -0.14f, 2.65f, 0.1f, 2.1f, 0.42f, 0.8f, 0.38f),
        lip = -0.14f, teethFrom = 1.1f, teethTo = 2.4f, teeth = 4,
        stacks = floatArrayOf(-1.75f, -0.6f), cogX = -0.75f, cogY = -0.1f, cogR = 0.3f)
    Kind.VOLT -> Shape(
        Metal.YELLOW, Metal.YELLOW_DARK, Metal.GLOW,
        chassis = floatArrayOf(-1.75f, -0.3f, 0.7f, -0.42f, 0.95f, 0.1f, 0.6f, 0.36f, -1.55f, 0.36f, -1.85f, 0.1f),
        cab = floatArrayOf(-0.9f, -0.32f, -0.6f, -1.02f, 0.05f, -1.1f, 0.5f, -0.4f),
        window = floatArrayOf(-0.25f, -0.92f, 0.04f, -0.94f, 0.28f, -0.54f, -0.25f, -0.58f),
        hingeX = 0.45f, hingeY = -0.48f,
        upper = floatArrayOf(-0.12f, -0.18f, 0.75f, -0.4f, 1.35f, -0.12f, 1.62f, 0.22f, 0f, 0.24f),
        lower = floatArrayOf(0.62f, -0.1f, 1.98f, -0.1f, 2.15f, 0f, 1.75f, 0.2f, 0.66f, 0.3f),
        lip = -0.1f, teethFrom = 0.98f, teethTo = 2f, teeth = 6,
        stacks = floatArrayOf(-0.95f, -0.3f), cogX = -0.95f, cogY = 0.02f, cogR = 0.24f)
    Kind.PLOUGH -> Shape(
        0xFFB04A3C.toInt(), 0xFF4A1A16.toInt(), Metal.HOT,
        chassis = floatArrayOf(-2f, -0.5f, 1.1f, -0.5f, 1.25f, 0.35f, -1.9f, 0.42f),
        cab = floatArrayOf(-0.3f, -0.5f, -0.25f, -1.45f, 0.55f, -1.5f, 1f, -0.55f),
        window = floatArrayOf(0.05f, -1.28f, 0.45f, -1.3f, 0.72f, -0.8f, 0.05f, -0.82f),
        hingeX = 0.95f, hingeY = -0.5f,
        upper = floatArrayOf(-0.12f, -0.2f, 0.7f, -0.28f, 1.35f, 0.2f, 0f, 0.26f),
        lower = floatArrayOf(1f, -0.1f, 2.35f, -0.1f, 2.15f, 0.25f, 1.05f, 0.32f),
        lip = -0.1f, teethFrom = 1.4f, teethTo = 2.2f, teeth = 4,
        stacks = floatArrayOf(-0.6f, -0.5f), cogX = -0.7f, cogY = -0.04f, cogR = 0.26f)
    Kind.ZAPPER -> Shape(
        0xFF8A5A9C.toInt(), 0xFF35203F.toInt(), Metal.HOT,
        chassis = floatArrayOf(-1.6f, -0.32f, 0.7f, -0.4f, 0.82f, 0.32f, -1.4f, 0.4f, -1.65f, 0.1f),
        cab = floatArrayOf(-0.4f, -0.32f, -0.32f, -0.95f, 0.18f, -0.98f, 0.52f, -0.38f),
        window = floatArrayOf(-0.12f, -0.83f, 0.14f, -0.84f, 0.33f, -0.5f, -0.12f, -0.52f),
        hingeX = 0.42f, hingeY = -0.46f,
        upper = floatArrayOf(-0.12f, -0.16f, 0.75f, -0.26f, 1.45f, 0.2f, 0f, 0.22f),
        lower = floatArrayOf(0.6f, -0.1f, 1.95f, -0.1f, 1.7f, 0.18f, 0.65f, 0.28f),
        lip = -0.1f, teethFrom = 0.95f, teethTo = 1.8f, teeth = 5,
        stacks = floatArrayOf(), cogX = -0.65f, cogY = 0.04f, cogR = 0.2f)
    Kind.LEAPER -> Shape(
        0xFF5FAE8B.toInt(), 0xFF1D4335.toInt(), Metal.HOT,
        chassis = floatArrayOf(-1.4f, -0.5f, 0.55f, -0.55f, 0.75f, 0.05f, -1.1f, 0.12f, -1.45f, -0.15f),
        cab = floatArrayOf(-0.65f, -0.5f, -0.45f, -1.1f, 0.15f, -1.12f, 0.45f, -0.52f),
        window = floatArrayOf(-0.2f, -0.98f, 0.08f, -0.98f, 0.26f, -0.64f, -0.2f, -0.66f),
        hingeX = 0.35f, hingeY = -0.55f,
        upper = floatArrayOf(-0.1f, -0.15f, 0.8f, -0.22f, 1.4f, 0.2f, 0f, 0.24f),
        lower = floatArrayOf(0.5f, -0.2f, 1.8f, -0.2f, 1.5f, 0.05f, 0.55f, 0.12f),
        lip = -0.2f, teethFrom = 0.8f, teethTo = 1.65f, teeth = 5,
        stacks = floatArrayOf(), cogX = -0.85f, cogY = -0.2f, cogR = 0.2f)
    Kind.DRONE -> Shape(
        0xFF8D83B8.toInt(), 0xFF2C2744.toInt(), Metal.HOT,
        chassis = floatArrayOf(-1.15f, -0.25f, 0.55f, -0.4f, 0.75f, 0.2f, 0.3f, 0.42f, -0.9f, 0.36f),
        cab = floatArrayOf(-0.6f, -0.3f, -0.35f, -0.78f, 0.2f, -0.8f, 0.5f, -0.38f),
        window = floatArrayOf(-0.1f, -0.7f, 0.14f, -0.7f, 0.34f, -0.44f, -0.1f, -0.46f),
        hingeX = 0.35f, hingeY = -0.32f,
        upper = floatArrayOf(-0.1f, -0.14f, 0.65f, -0.18f, 1.15f, 0.18f, 0f, 0.2f),
        lower = floatArrayOf(0.5f, -0.02f, 1.5f, -0.02f, 1.25f, 0.2f, 0.55f, 0.26f),
        lip = -0.02f, teethFrom = 0.75f, teethTo = 1.4f, teeth = 4,
        stacks = floatArrayOf(), cogX = -0.6f, cogY = 0.05f, cogR = 0.2f)
    Kind.TORCH -> Shape(
        0xFFB5562B.toInt(), 0xFF3E1A12.toInt(), Metal.GLOW,
        chassis = floatArrayOf(-1.65f, -0.3f, 0.7f, -0.38f, 0.8f, 0.35f, -1.45f, 0.42f, -1.7f, 0.1f),
        cab = floatArrayOf(-0.35f, -0.3f, -0.3f, -0.9f, 0.2f, -0.92f, 0.52f, -0.36f),
        window = floatArrayOf(-0.1f, -0.78f, 0.15f, -0.8f, 0.34f, -0.48f, -0.1f, -0.5f),
        hingeX = 0.42f, hingeY = -0.46f,
        upper = floatArrayOf(-0.12f, -0.16f, 0.75f, -0.26f, 1.45f, 0.2f, 0f, 0.22f),
        lower = floatArrayOf(0.6f, -0.1f, 1.95f, -0.1f, 1.7f, 0.18f, 0.65f, 0.28f),
        lip = -0.1f, teethFrom = 0.95f, teethTo = 1.8f, teeth = 4,
        stacks = floatArrayOf(), cogX = -1.2f, cogY = 0.06f, cogR = 0.2f)
    Kind.BUFFER -> Shape(
        0xFF4F7387.toInt(), 0xFF1B2A34.toInt(), Metal.HOT,
        chassis = floatArrayOf(-1.9f, -0.5f, 0.9f, -0.5f, 1f, 0.35f, -1.75f, 0.45f, -1.95f, 0.15f),
        cab = floatArrayOf(-1.5f, -0.5f, -1.45f, -1.2f, -0.35f, -1.2f, 0.2f, -0.52f),
        window = floatArrayOf(-0.85f, -1.02f, -0.45f, -1.02f, -0.12f, -0.66f, -0.85f, -0.7f),
        hingeX = 0.5f, hingeY = -0.55f,
        upper = floatArrayOf(-0.12f, -0.2f, 0.7f, -0.28f, 1.1f, 0f, 1.1f, 0.3f, 0f, 0.3f),
        lower = floatArrayOf(0.6f, -0.1f, 1.7f, -0.1f, 1.7f, 0.3f, 0.65f, 0.3f),
        lip = -0.1f, teethFrom = 0.9f, teethTo = 1.55f, teeth = 3,
        stacks = floatArrayOf(-1.65f, -0.5f), cogX = -1.3f, cogY = -0.02f, cogR = 0.28f)
    Kind.SAPPER -> Shape(
        0xFF6E927E.toInt(), 0xFF25382F.toInt(), Metal.HOT,
        chassis = floatArrayOf(-1.95f, -0.25f, 0.9f, -0.35f, 1f, 0.38f, -1.8f, 0.42f),
        cab = floatArrayOf(-0.4f, -0.3f, -0.35f, -1.25f, 0.4f, -1.3f, 0.8f, -0.36f),
        window = floatArrayOf(-0.02f, -1.08f, 0.32f, -1.1f, 0.55f, -0.62f, -0.02f, -0.66f),
        hingeX = 0.7f, hingeY = -0.44f,
        upper = floatArrayOf(-0.12f, -0.16f, 0.75f, -0.24f, 1.3f, 0.2f, 0f, 0.22f),
        lower = floatArrayOf(0.8f, -0.1f, 2.1f, -0.1f, 1.9f, 0.2f, 0.85f, 0.28f),
        lip = -0.1f, teethFrom = 1.2f, teethTo = 2f, teeth = 4,
        stacks = floatArrayOf(-0.6f, -0.3f), cogX = -0.7f, cogY = 0.04f, cogR = 0.22f)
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

/** A part looks finished at this level; past it, the plating turns to brass. */
private const val FULL_LOOK = 5

/** Draws one kind of machine. [levels] makes the player's upgrades visible. Reuse one instance per kind. */
class MachineArt(private val kind: Kind, private val spec: Spec, levels: Map<Part, Int> = emptyMap(), wearing: Look = Look(), /** See [Sprite]. */ scale: Float = 0f,
    /** Covered in gold, for the hauler that everyone is after. */
    gilded: Boolean = false,
) {
    private val shape = shapeOf(kind)
    // Only the player dresses up.
    private val look = if (kind.isPlayers) wearing else Look()
    private val wear = WearArt()
    val length = spec.jawX - spec.tailX
    private val jawLevel = minOf(levels[Part.JAW] ?: 0, FULL_LOOK + 2)
    private val armourLevel = minOf(levels[Part.ARMOUR] ?: 0, FULL_LOOK)
    private val brass = (levels[Part.ARMOUR] ?: 0) > FULL_LOOK
    private val boostLevel = minOf(levels[Part.BOOST] ?: 0, FULL_LOOK)
    private val stacks = if (!kind.isPlayers) shape.stacks else shape.stacks[0].let { first ->
        FloatArray(2 * (2 + minOf(levels[Part.ENGINE] ?: 0, FULL_LOOK) / 2)) { if (it % 2 == 0) first + 0.05f - 0.2f * (it / 2) else shape.stacks[1] }
    }

    private val light = if (gilded) Coat.GOLD.light else if (kind.isPlayers) look.coat.light else shape.light
    private val dark = if (gilded) Coat.GOLD.dark else if (kind.isPlayers) look.coat.dark else shape.dark
    private val chassis = Plate(shape.chassis, light, dark)
    private val cab = Plate(shape.cab, mix(light, Metal.STEEL_LIGHT, 0.12f), dark)
    private val upper = Plate(shape.upper, light, dark)
    private val lower = Plate(shape.lower, Metal.STEEL, Metal.GUN)
    private val armour = List((armourLevel + 1) / 2) { i ->
        val x = shape.chassis[0] + 0.15f + i * if (kind == Kind.HOPPER) 0.58f else 0.72f
        Plate(floatArrayOf(x, -0.24f, x + 0.55f, -0.24f, x + 0.5f, 0.28f, x + 0.06f, 0.28f), if (brass) 0xFFE0A94A.toInt() else Metal.STEEL, if (brass) 0xFF6B4313.toInt() else Metal.GUN, rivetGap = 0.2f)
    }
    private val bin = if (kind != Kind.HAULER) null else
        Plate(floatArrayOf(-2.8f, -1.35f, -0.05f, -1.35f, -0.15f, -0.2f, -2.65f, -0.2f), if (gilded) Coat.GOLD.light else Metal.RUST, if (gilded) Coat.GOLD.dark else Metal.RUST_DARK)
    private val stripes = if (kind != Kind.RAM) null else Path().apply {
        for (i in 0 until 4) {
            val x = -1.75f + i * 0.62f
            moveTo(x, -0.4f); lineTo(x + 0.26f, -0.4f); lineTo(x + 0.1f, -0.16f); lineTo(x - 0.16f, -0.16f); close()
        }
    }

    private val window = polygon(*shape.window)
    private val spikeLevel = levels[Part.SPIKES] ?: 0
    private val spikes = Path().apply { // along the back, one more for each level
        val from = shape.chassis[0] + 0.12f
        for (i in 0 until if (kind == Kind.MAMMOTH) maxOf(3, spikeLevel) else spikeLevel) { val x = from + i * 0.25f; val y = shape.chassis[1] + 0.06f; moveTo(x - 0.14f, y); lineTo(x - 0.1f, y - 0.42f); lineTo(x + 0.13f, y); close() }
    }
    private val padded = (levels[Part.PADDING] ?: 0) > 0
    private val toothSize = 0.2f + 0.022f * jawLevel + (if (kind == Kind.RAM) 0.06f else 0f) + look.teeth.longer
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
    private val tooth = solid(if (look.teeth != Teeth.STEEL) look.teeth.color else if (jawLevel >= 3) 0xFFFFF3D0.toInt() else Metal.STEEL_LIGHT)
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
            moveTo(x, y); lineTo(x + w * (0.62f - look.teeth.bent * 0.6f), y + tall); lineTo(x + w * 0.95f, y); close()
        }
    }

    /** Draws a machine from the run at its own place in the world. */
    fun draw(c: Canvas, m: Machine, time: Float, gas: Boolean, boosting: Boolean) {
        c.save()
        c.translate(m.x, m.y)
        c.rotate(m.angle * 180 / PI.toFloat())
        val size = m.spec.size
        c.scale(size, size)
        val jaw = (m.jawOpen * (1 - m.snap)).coerceIn(0f, 1f)
        if (kind == Kind.ZAPPER) { if (m.firing) volt.draw(c, -1.05f, -1.9f, 5.5f, -0.4f, time, 0.6f) else if (m.lighting) for (k in 0..2) volt.draw(c, -1.05f, -1.75f, -1.05f + (k - 1) * 0.9f, -2.5f + abs(k - 1) * 0.5f, time + k, 0.2f) }
        else if (m.firing) blaze(c, time) else if (m.lighting) { flash.alpha = 255; c.drawCircle(1.95f, -0.75f, 0.14f + 0.07f * sin(time * 40), flash) }
        draw(c, jaw, m.wheelTurn, m.squash[0] / size, m.squash[1] / size, m.armour / m.spec.armour, m.hurt, time, gas, boosting)
        if (m.chill > 0f) { // frost, until it thaws
            frost.alpha = (150 * minOf(1f, m.chill)).toInt()
            c.drawPath(chassisShape, frost); c.drawPath(cabShape, frost)
            frost.alpha = (230 * minOf(1f, m.chill)).toInt()
            for (k in 0 until 4) { c.drawPath(drip, frost); c.translate(0.6f, 0f) }
        }
        c.restore()
    }

    fun draw(c: Canvas, jaw: Float, turn: Float, rear: Float, front: Float, health: Float, hurt: Float, time: Float, gas: Boolean, boosting: Boolean) {
        val turnDeg = turn * 180 / PI.toFloat()
        val shake = if (gas) sin(time * 70) * 0.012f else sin(time * 30) * 0.006f

        c.save(); c.translate(shape.chassis[0] + 1.7f, 0f)
        if (boosting) flame(c, time)
        c.restore()
        c.save(); c.translate(0f, shake * 2); back.draw(c); c.restore()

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

        if (kind == Kind.SAPPER) for (i in 0 until 3) charges.charge(c, -1.6f + i * 0.5f, -0.6f - (i % 2) * 0.1f, time)
        body.draw(c)

        c.save()
        c.translate(shape.hingeX, shape.hingeY); c.rotate(open)
        topJaw.draw(c)
        c.restore()
        hull.draw(c)

        // Piston from the cab to the top jaw.
        val a = open * PI.toFloat() / 180
        val px = shape.hingeX + 0.55f * kotlin.math.cos(a) + 0.12f * sin(a)
        val py = shape.hingeY + 0.55f * sin(a) - 0.12f * kotlin.math.cos(a)
        val fx = shape.hingeX - 0.42f; val fy = shape.hingeY - 0.12f
        c.drawLine(fx, fy, px, py, rodDark)
        c.drawLine(fx, fy, px, py, rod)
        c.drawLine(fx, fy, fx + (px - fx) * 0.5f, fy + (py - fy) * 0.5f, sleeve)
        pins.draw(c)

        c.save()
        c.translate(shape.cogX, shape.cogY)
        c.rotate(turnDeg * 0.7f)
        gearWheel.draw(c)
        c.restore()

        if (health < 0.7f) crackAt(c, shape.chassis[0] * 0.35f, -0.05f)
        if (health < 0.4f) { crackAt(c, shape.chassis[0] * 0.75f, 0.1f); crackAt(c, shape.hingeX - 0.5f, shape.hingeY - 0.2f) }

        if (kind == Kind.BUFFER) bumper(c, jaw)
        if (kind == Kind.MAMMOTH) tusks.draw(c)
        if (kind == Kind.VOLT) { c.drawLine(-1.45f, -0.35f, -1.45f, -0.95f, rodDark); c.drawCircle(-1.45f, -1.05f, 0.24f, soot); c.drawCircle(-1.45f, -1.05f, 0.17f, blue); volt.draw(c, -1.45f, -1.05f, -0.7f, -0.95f, time, 0.16f) }
        if (kind == Kind.LEAPER) coils(c, rear, front)
        if (kind == Kind.DRONE) rotors(c, time) else if (kind == Kind.DIGGER) crawler(c, turn, rear, front) else {
            wheel(c, -spec.wheelBase / 2, AXLE_Y - rear, turnDeg)
            wheel(c, spec.wheelBase / 2, AXLE_Y - front, turnDeg + 20)
        }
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

    private val charges = DrumArt()
    private val volt = Volt(); private val blue = solid(Volt.BLUE)
    private val frost = solid(0xFFC9F2FF.toInt())
    private val chassisShape = polygon(*shape.chassis); private val cabShape = polygon(*shape.cab)
    private val drip = polygon(-1.35f, 0.3f, -1f, 0.3f, -1.18f, 0.85f)
    private val tusk = Path().apply { moveTo(1.25f, 0.18f); quadTo(2.3f, 0.75f, 2.95f, -0.35f) }
    private val tuskEdge = line(Metal.SOOT, 0.34f); private val tuskBone = line(0xFFFFF3D0.toInt(), 0.2f)

    /** A zapper's coil: rings around a post with a ball on top. */
    private fun coil(c: Canvas) {
        c.drawLine(-1.05f, -0.3f, -1.05f, -1.5f, rodDark)
        for (k in 0 until 4) { c.drawLine(-1.38f + k * 0.05f, -0.5f - k * 0.26f, -0.72f - k * 0.05f, -0.5f - k * 0.26f, rodDark); c.drawLine(-1.36f + k * 0.05f, -0.5f - k * 0.26f, -0.74f - k * 0.05f, -0.5f - k * 0.26f, copper) }
        c.drawCircle(-1.05f, -1.7f, 0.3f, soot); c.drawCircle(-1.05f, -1.7f, 0.22f, blue)
    }
    private val copper = line(0xFFE39A45.toInt(), 0.1f)

    /** The steel shield on a plough's tail that a plain bite can't dent, and the snow it carries. */
    private fun tail(c: Canvas) {
        for (k in 0 until 4) c.drawCircle(-1.65f + k * 0.4f, -0.62f - 0.12f * (k % 2), 0.36f, snow)
        shield.draw(c)
        c.drawRect(-2.32f, -0.75f, -2f, -0.5f, hot.apply { alpha = 255 }); c.drawRect(-2.32f, -0.1f, -2f, 0.15f, hot)
    }
    private val snow = solid(0xFFF1F8FC.toInt())
    private val shield = Plate(floatArrayOf(-2.4f, -1.25f, -2f, -1.15f, -1.92f, 0.4f, -2.4f, 0.5f), Metal.STEEL_LIGHT, Metal.GUN_LIGHT, 0.08f, 0.35f)

    /** A torch's gas bottle and long burner. */
    private fun burner(c: Canvas) {
        c.drawRoundRect(-1.6f, -0.95f, -0.45f, -0.3f, 0.3f, 0.3f, soot)
        c.drawRoundRect(-1.53f, -0.88f, -0.52f, -0.37f, 0.24f, 0.24f, hot.apply { alpha = 255 })
        c.drawRect(-1.2f, -0.9f, -1.08f, -0.35f, soot); c.drawRect(-0.9f, -0.9f, -0.78f, -0.35f, soot)
        c.drawLine(-0.6f, -0.75f, 1.6f, -0.75f, rodDark); c.drawLine(-0.6f, -0.75f, 1.6f, -0.75f, rod)
        c.drawRect(1.45f, -0.9f, 1.85f, -0.6f, soot); c.drawRect(1.5f, -0.86f, 1.8f, -0.64f, steel)
    }

    /** What the torch blows, as far as it reaches. */
    private fun blaze(c: Canvas, time: Float) {
        for (k in 0 until 12) {
            val t = (time * 3 + k / 12f) % 1f
            val paint = if (t < 0.4f) flash else hot
            paint.alpha = (235 * (1 - t * 0.7f)).toInt()
            c.drawCircle(1.9f + t * 4.4f, -0.72f + sin(k * 5f + time * 9) * 0.35f * t, 0.14f + 0.55f * t, paint)
        }
    }

    /** Two sprung buffers that shove whatever is in front. */
    private fun bumper(c: Canvas, open: Float) {
        for (k in 0..1) {
            val y = if (k == 0) -0.42f else 0.2f
            c.drawLine(1f, y, 1.75f + 0.25f * open, y, rodDark); c.drawLine(1f, y, 1.75f + 0.25f * open, y, rod)
            c.drawRoundRect(1.7f + 0.25f * open, y - 0.3f, 2f + 0.25f * open, y + 0.3f, 0.1f, 0.1f, soot)
            c.drawRoundRect(1.75f + 0.25f * open, y - 0.24f, 1.94f + 0.25f * open, y + 0.24f, 0.08f, 0.08f, stripe)
        }
    }

    private val spring = FloatArray(16)
    /** Springs between a leaper's wheels and its body. */
    private fun coils(c: Canvas, rear: Float, front: Float) {
        for (side in 0..1) {
            val x = spec.wheelBase / 2 * if (side == 0) -1 else 1; val foot = AXLE_Y - if (side == 0) rear else front
            for (i in 0 until 4) {
                val y = -0.1f + (foot + 0.1f) * i / 4; val y2 = -0.1f + (foot + 0.1f) * (i + 1) / 4; val s = if (i % 2 == 0) 0.2f else -0.2f
                spring[4 * i] = x - s; spring[4 * i + 1] = y; spring[4 * i + 2] = x + s; spring[4 * i + 3] = y2
            }
            c.drawLines(spring, rodDark); c.drawLines(spring, rod)
        }
    }

    /** What keeps a drone up: one rotor over it, and a smaller one behind. */
    private fun rotors(c: Canvas, time: Float) {
        c.drawLine(-0.1f, -0.75f, -0.1f, -1.15f, rodDark)
        c.drawLine(-1.1f, -0.1f, -1.5f, -0.35f, rodDark)
        val wide = 1.5f * kotlin.math.abs(kotlin.math.cos(time * 31)) + 0.25f
        flash.alpha = 60; c.drawOval(-1.75f, -1.26f, 1.55f, -1.04f, flash)
        c.drawLine(-0.1f - wide, -1.15f, -0.1f + wide, -1.15f, rodDark); c.drawLine(-0.1f - wide, -1.15f, -0.1f + wide, -1.15f, rod)
        c.save(); c.translate(-1.5f, -0.35f); c.rotate(time * 1400); c.drawLine(-0.35f, 0f, 0.35f, 0f, rodDark); c.drawLine(-0.35f, 0f, 0.35f, 0f, rod); c.restore()
    }

    /** One tread around both wheels. */
    private fun crawler(c: Canvas, turn: Float, rear: Float, front: Float) {
        val r = spec.wheelR; val half = spec.wheelBase / 2
        val a = AXLE_Y - rear; val b = AXLE_Y - front
        tread.strokeWidth = 2 * r; c.drawLine(-half, a, half, b, tread)
        belly.strokeWidth = 2 * r - 0.26f; c.drawLine(-half, a, half, b, belly)
        val gap = 0.32f; val slide = (turn * r) % gap
        for (side in floatArrayOf(-1f, 1f)) { // the links run forwards on top and backwards underneath
            var x = -half + if (side < 0) (slide + gap) % gap else (gap - slide) % gap
            while (x < half) {
                val y = a + (b - a) * (x + half) / (2 * half) + side * (r - 0.07f)
                c.drawRect(x - 0.08f, y - 0.07f, x + 0.08f, y + 0.07f, steel)
                x += gap
            }
        }
        for (k in 0..2) {
            c.save(); c.translate(-half + k * half, a + (b - a) * k / 2); c.rotate(turn * 57.3f)
            sprockets.draw(c)
            c.restore()
        }
    }
    private val tread = line(Metal.SOOT, 1f); private val belly = line(Metal.GUN, 0.7f)
    private val sprocket = cog(0.31f, 8, 0.07f)

    private fun flame(c: Canvas, time: Float) = wear.flame(c, look.flame, 1.5f + 0.35f * sin(time * 60) + 0.12f * boostLevel, time)

    private fun wheel(c: Canvas, x: Float, y: Float, deg: Float) {
        c.save()
        c.translate(x, y); c.rotate(deg)
        roadWheel.draw(c)
        c.restore()
    }

    private fun crackAt(c: Canvas, x: Float, y: Float) {
        c.drawLine(x, y - 0.2f, x + 0.12f, y - 0.02f, crack)
        c.drawLine(x + 0.12f, y - 0.02f, x - 0.02f, y + 0.08f, crack)
        c.drawLine(x - 0.02f, y + 0.08f, x + 0.14f, y + 0.24f, crack)
    }

    // What never changes shape is painted once, in the order it lies on the machine.
    private val back = Sprite(shape.chassis[0] - 0.9f, -2.3f, shape.hingeX + 0.6f, 0.6f, scale) { c ->
        if (kind.isPlayers) { c.save(); c.translate(shape.chassis[0] + 1.7f, 0f); nozzle(c); c.restore() }
        for (i in stacks.indices step 2) stack(c, stacks[i], stacks[i + 1])
        bin?.let { b ->
            for (i in 0 until 4) { // the load, poking out of the bin
                c.save(); c.translate(-2.4f + i * 0.65f, -1.38f - (i % 2) * 0.12f); c.rotate(i * 37f)
                c.drawPath(junk, if (i % 2 == 0) gun else steel); c.drawPath(junk, outline); c.drawCircle(0f, 0f, 0.14f, soot)
                c.restore()
            }
            b.draw(c)
        }
    }
    private val body = Sprite(shape.chassis[0] - 1f, -2.6f, shape.lower.max() + 0.2f, 0.7f, scale) { c ->
        when (kind) {
            Kind.MAGNET -> horseshoe(c)
            Kind.TORCH -> burner(c)
            Kind.ZAPPER -> coil(c)
            Kind.PLOUGH -> tail(c)
            else -> {}
        }
        c.drawPath(lowerTeeth, tooth); c.drawPath(lowerTeeth, outline)
        lower.draw(c)
        cab.draw(c)
        c.drawPath(window, soot)
        if (look.hat != Hat.NONE) { // in the middle of the roof
            val roof = shape.cab.filterIndexed { i, _ -> i % 2 == 1 }.min()
            val along = (0 until shape.cab.size / 2).filter { shape.cab[2 * it + 1] < roof + 0.12f }.map { shape.cab[2 * it] }
            c.save(); c.translate(along.average().toFloat(), roof + 0.04f); wear.hat(c, look.hat); c.restore()
        }
    }
    private val topJaw = Sprite(-0.4f, -0.9f, shape.upper.max() + 0.3f, 1f, scale) { c ->
        c.drawPath(upperTeeth, tooth); c.drawPath(upperTeeth, outline)
        upper.draw(c)
    }
    private val hull = Sprite(shape.chassis[0] - 0.3f, -1.1f, shape.hingeX + 1f, 0.8f, scale) { c ->
        chassis.draw(c)
        stripes?.let { c.drawPath(it, stripe) }
        if (spikeLevel > 0 || kind == Kind.MAMMOTH) { c.drawPath(spikes, tooth); c.drawPath(spikes, outline) }
        if (padded) { c.drawRoundRect(shape.chassis[0] - 0.14f, 0.1f, shape.chassis[0] + 0.12f, 0.5f, 0.1f, 0.1f, soot); c.drawRoundRect(shape.hingeX + 0.1f, 0.2f, shape.hingeX + 0.75f, 0.46f, 0.12f, 0.12f, soot); c.drawRoundRect(shape.hingeX + 0.16f, 0.25f, shape.hingeX + 0.69f, 0.34f, 0.05f, 0.05f, gun) }
        for (p in armour) p.draw(c)
        wear.mark(c, look.mark, polygon(*shape.chassis), shape.chassis.filterIndexed { i, _ -> i % 2 == 0 }.min(), shape.chassis.filterIndexed { i, _ -> i % 2 == 1 }.min(), shape.chassis.filterIndexed { i, _ -> i % 2 == 0 }.max(), shape.chassis.filterIndexed { i, _ -> i % 2 == 1 }.max())
    }
    /** What sits on top of the hull and never moves: the eye, the pin of the jaw and the bearing of the cog. */
    private val pins = run {
        val r = shape.cogR * 1.18f; val xs = shape.window.filterIndexed { i, _ -> i % 2 == 0 }; val ys = shape.window.filterIndexed { i, _ -> i % 2 == 1 }
        Sprite(minOf(xs.min(), shape.cogX - r, shape.hingeX) - 0.2f, minOf(ys.min(), shape.cogY - r, shape.hingeY) - 0.2f,
            maxOf(xs.max(), shape.cogX + r, shape.hingeX) + 0.2f, maxOf(ys.max(), shape.cogY + r, shape.hingeY) + 0.2f, scale) { c ->
            eye(c)
            c.drawCircle(shape.hingeX, shape.hingeY + 0.05f, 0.13f, soot); c.drawCircle(shape.hingeX, shape.hingeY + 0.05f, 0.085f, steel)
            c.drawCircle(shape.cogX, shape.cogY, r, soot)
        }
    }
    private val gearWheel = Sprite.round(shape.cogR * 1.1f, scale) { c ->
        c.drawPath(gear, steel); c.drawCircle(0f, 0f, shape.cogR * 0.42f, iron); c.drawCircle(0f, shape.cogR * 0.22f, shape.cogR * 0.12f, steel)
    }
    private val roadWheel = Sprite.round(spec.wheelR * 1.16f, scale) { c ->
        if (look.wheels != Wheels.STEEL) { wear.wheel(c, look.wheels, spec.wheelR, tyre); return@round }
        val r = spec.wheelR
        c.drawPath(tyre, soot)
        c.drawCircle(0f, 0f, r * 0.8f, iron)
        c.drawCircle(0f, 0f, r * 0.6f, soot)
        c.drawCircle(0f, 0f, r * 0.54f, steel)
        c.drawCircle(0f, 0f, r * 0.44f, gun)
        for (i in 0 until 5) { c.rotate(72f); c.drawCircle(r * 0.31f, 0f, r * 0.085f, steel) }
        c.drawCircle(0f, 0f, r * 0.15f, steel)
    }
    private val sprockets = Sprite.round(0.33f, if (kind == Kind.DIGGER) scale else 0f) { c -> c.drawPath(sprocket, steel); c.drawCircle(0f, 0f, 0.11f, soot); c.drawCircle(0.17f, 0f, 0.04f, soot) }
    private val tusks = Sprite(1f, -0.6f, 3.2f, 0.8f, if (kind == Kind.MAMMOTH) scale else 0f) { c -> c.drawPath(tusk, tuskEdge); c.drawPath(tusk, tuskBone) }
}
