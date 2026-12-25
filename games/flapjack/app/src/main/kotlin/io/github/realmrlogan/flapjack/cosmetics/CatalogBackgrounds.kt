package io.github.realmrlogan.flapjack.cosmetics

import io.github.realmrlogan.flapjack.Scenery
import io.github.realmrlogan.flapjack.Slot

// color = sky, accent = ground, extra = scenery detail (clouds, sun, bubbles, ...).
internal val BACKGROUNDS = listOf(
    c("bg_night", Slot.BACKGROUND, "Night", 0, 0xFF2B2360, 0xFF1B1636),
    c("bg_sunny", Slot.BACKGROUND, "Sunny", 25, 0xFF7EC8F2, 0xFF3F9B4F, 0xFFFFFFFF, scenery = Scenery.SUN),
    c("bg_dawn", Slot.BACKGROUND, "Dawn", 40, 0xFF5B4B8A, 0xFF2E2448, 0xFFFF9E7A, scenery = Scenery.SUNSET),
    c("bg_rainy", Slot.BACKGROUND, "Rainy", 60, 0xFF6C86A8, 0xFF3E5A4C, 0xFFD5DEEA, scenery = Scenery.RAIN),
    c("bg_snowy", Slot.BACKGROUND, "Snowy", 80, 0xFF7F9CCF, 0xFFEFF4FF, 0xFFFFFFFF, scenery = Scenery.SNOW),
    c("bg_ocean", Slot.BACKGROUND, "Ocean", 105, 0xFF0F4C5C, 0xFF0A2E36, 0xFF8FDCE8, scenery = Scenery.BUBBLES),
    c("bg_rainbow", Slot.BACKGROUND, "Rainbow", 130, 0xFF9AD8F5, 0xFF4FA35E, 0xFFFFFFFF, scenery = Scenery.RAINBOW),
    c("bg_meadow", Slot.BACKGROUND, "Meadow", 160, 0xFFA6E0F2, 0xFF4C9A48, 0xFFFFFFFF, scenery = Scenery.MEADOW),
    c("bg_autumn", Slot.BACKGROUND, "Autumn", 190, 0xFF8EC5E8, 0xFF8A5A2E, 0xFFE8572E, scenery = Scenery.LEAVES),
    c("bg_desert", Slot.BACKGROUND, "Desert", 220, 0xFFC9884A, 0xFF8B4A24, 0xFFF3D9B1, scenery = Scenery.SUN),
    c("bg_balloons", Slot.BACKGROUND, "Balloons", 255, 0xFFB5E3F5, 0xFF5AA65A, 0xFFFFFFFF, scenery = Scenery.BALLOONS),
    c("bg_candy", Slot.BACKGROUND, "Candy", 290, 0xFFFFC6DD, 0xFFC2588E, 0xFFFFFFFF, scenery = Scenery.CANDY),
    c("bg_volcano", Slot.BACKGROUND, "Volcano", 330, 0xFF5A2E48, 0xFF2A1420, 0xFFFF7A2E, scenery = Scenery.VOLCANO),
    c("bg_city", Slot.BACKGROUND, "City", 370, 0xFF3B3F86, 0xFF1D1E3A, 0xFF262A5C, scenery = Scenery.CITY),
    c("bg_fireflies", Slot.BACKGROUND, "Fireflies", 415, 0xFF173B36, 0xFF0B1F1C, 0xFFE8FF6A, scenery = Scenery.FIREFLIES),
    c("bg_aurora", Slot.BACKGROUND, "Aurora", 460, 0xFF0F1D3D, 0xFF081226, 0xFF4DF2A6, scenery = Scenery.AURORA),
    c("bg_kites", Slot.BACKGROUND, "Kites", 510, 0xFF86CFF0, 0xFF4E9C53, 0xFFFFFFFF, scenery = Scenery.KITES),
    c("bg_castle", Slot.BACKGROUND, "Castle", 570, 0xFFB79BE8, 0xFF4B7A52, 0xFF7E63B8, scenery = Scenery.CASTLE),
    c("bg_space", Slot.BACKGROUND, "Space", 640, 0xFF0D0A24, 0xFF4A3F6B, 0xFFF59E6B, scenery = Scenery.SPACE),
    c("bg_fireworks", Slot.BACKGROUND, "Fireworks", 750, 0xFF15163F, 0xFF0B0B22, 0xFFFFFFFF, scenery = Scenery.FIREWORKS),
)
