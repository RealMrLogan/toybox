package io.github.realmrlogan.snackhorizon.scene

import io.github.realmrlogan.snackhorizon.play.Stage

/** The light in a stage, as 0xRRGGBB. [edge] is the ground past the last tile, [sky] the light from above, [shadow] what shadows turn to. */
class Look(val edge: Int, val sky: Int, val shadow: Int, val shadowStrength: Float)

fun lookOf(stage: Stage) = when (stage) {
    Stage.TOWN -> Look(0x91C653, 0xFFF4D6, 0x3D7A4A, 0.42f)
    Stage.CITY -> Look(0xDDD5D1, 0xFFF0E4, 0x76729C, 0.45f)
    Stage.WORLD -> Look(0x4497E2, 0xFFF8E8, 0x1F5FAE, 0.4f)
    Stage.SOLAR -> Look(0x13102B, 0xDFE6FF, 0x090714, 0.5f)
    Stage.GALAXY -> Look(0x260E30, 0xFFE3F4, 0x12041A, 0.5f)
    Stage.PLAYROOM -> Look(0xF0CEAB, 0xFFF6E2, 0x8A5236, 0.4f)
    Stage.SEA -> Look(0xC5D9C3, 0xD8F1FF, 0x3A7396, 0.4f)
    Stage.CANDY -> Look(0xB5EED8, 0xFFF4F4, 0x3F8F86, 0.38f)
}
