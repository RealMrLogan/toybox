package io.github.realmrlogan.flapjack.cosmetics

import io.github.realmrlogan.flapjack.EyeStyle
import io.github.realmrlogan.flapjack.Slot

internal val EYES = listOf(
    c("eye_classic", Slot.EYE, "Classic", 0, 0, 0),
    c("eye_happy", Slot.EYE, "Happy", 25, 0xFF1B1636, 0xFFFF8FB1, eye = EyeStyle.HAPPY),
    c("eye_sleepy", Slot.EYE, "Sleepy", 40, 0xFF1B1636, 0xFF1B1636, eye = EyeStyle.SLEEPY),
    c("eye_grumpy", Slot.EYE, "Grumpy", 60, 0xFF1B1636, 0xFF1B1636, eye = EyeStyle.GRUMPY),
    c("eye_lashes", Slot.EYE, "Lashes", 80, 0xFF6A3FD0, 0xFF1B1636, eye = EyeStyle.LASHES),
    c("eye_googly", Slot.EYE, "Googly", 105, 0xFF1B1636, 0xFF1B1636, eye = EyeStyle.GOOGLY),
    c("eye_star", Slot.EYE, "Star", 130, 0xFFF59E0B, 0, eye = EyeStyle.STAR),
    c("eye_button", Slot.EYE, "Button", 160, 0xFF5AA9FF, 0xFF2A62B8, 0xFF16264F, eye = EyeStyle.BUTTON),
    c("eye_heart", Slot.EYE, "Heart", 190, 0xFFF0466A, 0, eye = EyeStyle.HEART),
    c("eye_wow", Slot.EYE, "Wow", 220, 0xFF1B1636, 0, eye = EyeStyle.WOW),
    c("eye_cat", Slot.EYE, "Cat", 255, 0xFF9BE15D, 0xFF1B1636, eye = EyeStyle.CAT),
    c("eye_glasses", Slot.EYE, "Glasses", 290, 0xFFE8455A, 0xFF1B1636, eye = EyeStyle.GLASSES),
    c("eye_sparkle", Slot.EYE, "Sparkle", 330, 0xFF7B5CFF, 0xFF2A1A6E, 0xFFFFFFFF, eye = EyeStyle.SPARKLE),
    c("eye_pirate", Slot.EYE, "Pirate", 370, 0xFF1B1636, 0xFFFFD166, eye = EyeStyle.PATCH),
    c("eye_monocle", Slot.EYE, "Monocle", 415, 0xFFC7861C, 0xFF1B1636, eye = EyeStyle.MONOCLE),
    c("eye_goggles", Slot.EYE, "Goggles", 460, 0xFF8FE3FF, 0xFFFF8A5B, 0xFF1B1636, eye = EyeStyle.GOGGLES),
    c("eye_alien", Slot.EYE, "Alien", 510, 0xFF17122B, 0xFF7CF25C, 0xFFFFFFFF, eye = EyeStyle.ALIEN),
    c("eye_shades", Slot.EYE, "Shades", 570, 0xFF15121F, 0xFFFF6FB5, 0xFFFFFFFF, eye = EyeStyle.SHADES),
    c("eye_robot", Slot.EYE, "Robot", 640, 0xFF2B2F3A, 0xFFB4BED2, 0xFF5CF2FF, eye = EyeStyle.ROBOT),
    c("eye_hero", Slot.EYE, "Hero mask", 750, 0xFF2F6BFF, 0xFFFFD166, 0xFF1B1636, eye = EyeStyle.HERO),
)
