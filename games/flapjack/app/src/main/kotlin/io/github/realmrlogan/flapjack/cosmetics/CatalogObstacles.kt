package io.github.realmrlogan.flapjack.cosmetics

import io.github.realmrlogan.flapjack.PillarPattern
import io.github.realmrlogan.flapjack.Slot

// color = pillar body, accent = cap band, extra = pattern detail.
internal val OBSTACLES = listOf(
    c("obs_mint", Slot.OBSTACLE, "Mint", 0, 0xFF6FD6A8, 0xFF4FB88C),
    c("obs_dotty", Slot.OBSTACLE, "Dotty", 25, 0xFF7FC8F8, 0xFF4F9FD6, 0xFFFFFFFF, pillar = PillarPattern.DOTS),
    c("obs_clay", Slot.OBSTACLE, "Clay", 40, 0xFFE0855A, 0xFFB8643F, 0xFFF2C2A4, pillar = PillarPattern.BRICKS),
    c("obs_wood", Slot.OBSTACLE, "Wood", 60, 0xFFC48A55, 0xFF8E5A30, 0xFF9E6638, pillar = PillarPattern.WOOD),
    c("obs_checkers", Slot.OBSTACLE, "Checkers", 80, 0xFFFFF4DC, 0xFFE8505B, 0xFFE8505B, pillar = PillarPattern.CHECKERS),
    c("obs_steel", Slot.OBSTACLE, "Steel", 105, 0xFF8A96A8, 0xFF5E6878, 0xFFD3DAE4, pillar = PillarPattern.STEEL),
    c("obs_zigzag", Slot.OBSTACLE, "Zigzag", 130, 0xFFB197FC, 0xFF8466D9, 0xFFFFE066, pillar = PillarPattern.ZIGZAG),
    c("obs_bamboo", Slot.OBSTACLE, "Bamboo", 160, 0xFF9CCB5A, 0xFF6E9E38, 0xFF3F8A3C, pillar = PillarPattern.BAMBOO),
    c("obs_candy", Slot.OBSTACLE, "Candy", 190, 0xFFF28AB2, 0xFFFFFFFF, 0xFFFFFFFF, pillar = PillarPattern.STRIPES),
    c("obs_ice", Slot.OBSTACLE, "Ice", 220, 0xFFA8E4F5, 0xFFFFFFFF, 0xFFFFFFFF, pillar = PillarPattern.ICE),
    c("obs_giraffe", Slot.OBSTACLE, "Giraffe", 255, 0xFFFFD98A, 0xFFB8743A, 0xFFB8743A, pillar = PillarPattern.GIRAFFE),
    c("obs_cactus", Slot.OBSTACLE, "Cactus", 290, 0xFF5DBB63, 0xFF3E8E45, 0xFFFF7EB6, pillar = PillarPattern.CACTUS),
    c("obs_tree", Slot.OBSTACLE, "Tree", 330, 0xFF9C6B43, 0xFF3FA34D, 0xFF7FD35B, pillar = PillarPattern.TREE),
    c("obs_coral", Slot.OBSTACLE, "Coral", 370, 0xFFFF8A80, 0xFFE5645A, 0xFFFFD3CC, pillar = PillarPattern.CORAL),
    c("obs_pencil", Slot.OBSTACLE, "Pencil", 415, 0xFFFFC93C, 0xFFFF8FA8, 0xFFC3CBD8, pillar = PillarPattern.PENCIL),
    c("obs_crystal", Slot.OBSTACLE, "Crystal", 460, 0xFF8C7BF0, 0xFF6A57D6, 0xFFC7BDFF, pillar = PillarPattern.CRYSTAL),
    c("obs_honey", Slot.OBSTACLE, "Honey", 510, 0xFFFFC23D, 0xFFE09A1A, 0xFFD98E0B, pillar = PillarPattern.HONEY),
    c("obs_rainbow", Slot.OBSTACLE, "Rainbow", 570, 0xFFFF6B6B, 0xFFFFFFFF, pillar = PillarPattern.RAINBOW),
    c("obs_gift", Slot.OBSTACLE, "Gift", 640, 0xFFE8505B, 0xFFFFD166, 0xFFFFD166, pillar = PillarPattern.GIFT),
    c("obs_neon", Slot.OBSTACLE, "Neon", 750, 0xFF221C4A, 0xFF5CF2FF, 0xFFFF6FD8, pillar = PillarPattern.NEON),
)
