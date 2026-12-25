package io.github.realmrlogan.flapjack.cosmetics

import io.github.realmrlogan.flapjack.Slot
import io.github.realmrlogan.flapjack.WingShape

internal val WINGS = listOf(
    c("wing_classic", Slot.WING, "Classic", 0, 0, 0),
    c("wing_feathers", Slot.WING, "Feathers", 25, 0xFFFF8A5B, 0xFF6EC6FF, 0xFF6FD6A8, wing = WingShape.FEATHERS),
    c("wing_leaf", Slot.WING, "Leaf", 40, 0xFF5CC45C, 0xFF2E8B45, wing = WingShape.LEAF),
    c("wing_paper", Slot.WING, "Paper plane", 60, 0xFFFFFFFF, 0xFFB8C4E0, wing = WingShape.PAPER),
    c("wing_buzzy", Slot.WING, "Buzzy", 80, 0xD9E4F7FF, 0xFF7FB6D9, wing = WingShape.BUZZY),
    c("wing_butterfly", Slot.WING, "Butterfly", 105, 0xFFFF6FB5, 0xFFFFE066, 0xFF5A3D8A, wing = WingShape.BUTTERFLY),
    c("wing_angel", Slot.WING, "Angel", 130, 0xFFFFFFFF, 0xFFB8D8F0, wing = WingShape.ANGEL),
    c("wing_heart", Slot.WING, "Heart", 160, 0xFFF0466A, 0xFFFFA8C5, wing = WingShape.HEART),
    c("wing_bat", Slot.WING, "Bat", 190, 0xFF7A5CC8, 0xFFFFA8D2, wing = WingShape.BAT),
    c("wing_rainbow", Slot.WING, "Rainbow", 220, 0xFFFF5A5A, 0xFF9B7BFF, wing = WingShape.RAINBOW),
    c("wing_cloud", Slot.WING, "Cloud", 255, 0xFFFFFFFF, 0xFFB5CDEB, wing = WingShape.CLOUD),
    c("wing_propeller", Slot.WING, "Propeller", 290, 0xFF4FA3F7, 0xFFF0566A, 0xFF8A93A8, wing = WingShape.PROPELLER),
    c("wing_cape", Slot.WING, "Cape", 330, 0xFFF0566A, 0xFFB83248, 0xFFFFF3D6, wing = WingShape.CAPE),
    c("wing_flame", Slot.WING, "Flame", 370, 0xFFFF7A3D, 0xFFFFD166, 0xFFFFF6D8, wing = WingShape.FLAME),
    c("wing_ice", Slot.WING, "Ice", 415, 0xFFA8E6FF, 0xFFFFFFFF, wing = WingShape.ICE),
    c("wing_pizza", Slot.WING, "Pizza", 460, 0xFFFFEDA6, 0xFFC9803A, 0xFFE0402E, wing = WingShape.PIZZA),
    c("wing_dragon", Slot.WING, "Dragon", 510, 0xFF2F9E5A, 0xFF8EE04A, 0xFFFFD166, wing = WingShape.DRAGON),
    c("wing_robot", Slot.WING, "Robot", 570, 0xFFB4BED2, 0xFF8A93A8, 0xFF5A6378, wing = WingShape.ROBOT),
    c("wing_rocket", Slot.WING, "Rocket", 640, 0xFFE8ECF5, 0xFF5A6378, 0xFFF0566A, wing = WingShape.ROCKET),
    c("wing_comet", Slot.WING, "Shooting star", 750, 0xFFFFF6C8, 0xFFFF8FC7, 0xFF7FD8FF, wing = WingShape.COMET),
)
