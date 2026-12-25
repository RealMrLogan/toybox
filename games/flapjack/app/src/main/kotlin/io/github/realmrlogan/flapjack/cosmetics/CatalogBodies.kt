package io.github.realmrlogan.flapjack.cosmetics

import io.github.realmrlogan.flapjack.BodyPattern
import io.github.realmrlogan.flapjack.Slot

// Ids stay "char_" so purchases saved before the slot was renamed to Body still count.
// Body: color = fill, accent = eye/pupil, extra = pattern colour.
internal val BODIES = listOf(
    c("char_sunny", Slot.BODY, "Sunny", 0, 0xFFFFD166, 0xFF1B1636),
    c("char_mint", Slot.BODY, "Mint", 25, 0xFF7BE0B0, 0xFF14352A),
    c("char_rosy", Slot.BODY, "Rosy", 40, 0xFFFFE3B3, 0xFF3A2410, 0xFFFF6F91, pattern = BodyPattern.CHEEKS),
    c("char_berry", Slot.BODY, "Berry", 60, 0xFFE0607E, 0xFF3A0F1C),
    c("char_dotty", Slot.BODY, "Dotty", 80, 0xFFFF5A5A, 0xFF1B1636, 0xFF2A1A3A, pattern = BodyPattern.SPOTS),
    c("char_tiger", Slot.BODY, "Tiger", 105, 0xFFFFB347, 0xFF1B1636, 0xFF3A2410, pattern = BodyPattern.STRIPES),
    c("char_bee", Slot.BODY, "Bumble", 130, 0xFFFFD23F, 0xFF1B1636, 0xFF3A2A1E, pattern = BodyPattern.BEE),
    c("char_ghost", Slot.BODY, "Ghost", 160, 0xFFE8EAF0, 0xFF6A5ACD),
    c("char_penguin", Slot.BODY, "Penguin", 190, 0xFF5B8DEF, 0xFF1B1636, 0xFFFFFFFF, pattern = BodyPattern.BELLY),
    c("char_star", Slot.BODY, "Star", 220, 0xFF8E7CFF, 0xFF1B1636, 0xFFFFE14D, pattern = BodyPattern.STAR),
    c("char_panda", Slot.BODY, "Panda", 255, 0xFFF7F7FB, 0xFF1B1636, 0xFF34304A, pattern = BodyPattern.PANDA),
    c("char_lovey", Slot.BODY, "Lovey", 290, 0xFFFFA8CF, 0xFF3A0F1C, 0xFFE0245E, pattern = BodyPattern.HEART),
    c("char_zappy", Slot.BODY, "Zappy", 330, 0xFF4FD1E8, 0xFF1B1636, 0xFFFFE14D, pattern = BodyPattern.ZIGZAG),
    c("char_melon", Slot.BODY, "Watermelon", 370, 0xFF3FA650, 0xFF2A1A1E, 0xFFFF5D6C, pattern = BodyPattern.WATERMELON),
    c("char_duo", Slot.BODY, "Duo", 415, 0xFF6EC6FF, 0xFF1B1636, 0xFFFFF3D6, pattern = BodyPattern.HALF),
    c("char_robo", Slot.BODY, "Robo", 460, 0xFFB8C4D6, 0xFF1E88E5, 0xFF5A6478, pattern = BodyPattern.ROBOT),
    c("char_rainbow", Slot.BODY, "Rainbow", 510, 0xFFF2F6FF, 0xFF1B1636, 0xFF5AA9FF, pattern = BodyPattern.RAINBOW),
    c("char_hatchling", Slot.BODY, "Hatchling", 570, 0xFFFFD94A, 0xFF1B1636, 0xFFFFF8EC, pattern = BodyPattern.EGGSHELL),
    c("char_galaxy", Slot.BODY, "Galaxy", 640, 0xFF8455F0, 0xFF1B1636, 0xFFFFF7D6, pattern = BodyPattern.GALAXY),
    c("char_lava", Slot.BODY, "Lava", 750, 0xFF6B3040, 0xFF2A0F16, 0xFFFF7A2E, pattern = BodyPattern.LAVA),
)
