package io.github.realmrlogan.wigglewatt.play

/** How a tube is blown. */
enum class Tube { PLAIN, STRIPE, TWIST, BEADS, FADE, DASH }

/** Who the player is, won with stars and only for looks. Rivals are the others. Saved by its place in the list, so only add at the end. */
enum class Skin(val title: String, val stars: Int, val main: Int, val second: Int, val tube: Tube) {
    WATT("Watt", 0, 0xFF2E88, 0xFFB03A, Tube.PLAIN),
    ZUZU("Zuzu", 6, 0x19E3FF, 0x2F6BFF, Tube.STRIPE),
    PIP("Pip", 14, 0xB6FF2E, 0x18D67A, Tube.BEADS),
    OHM("Ohm", 26, 0xFF8A1F, 0xFF3B3B, Tube.TWIST),
    VOLTA("Volta", 40, 0xB45CFF, 0xFF4FD8, Tube.FADE),
    FUSE("Fuse", 56, 0xFFE04A, 0xFF5A2A, Tube.DASH),
    DOT("Dot", 74, 0xFF5E7E, 0xFFF0E0, Tube.BEADS),
    RELAY("Relay", 94, 0x3AF5B5, 0x7A5CFF, Tube.TWIST),
    GLIM("Glim", 114, 0xFFF3C8, 0xFFC23A, Tube.FADE),
    BUZZ("Buzz", 134, 0xFFD21F, 0x30405E, Tube.STRIPE),
    PRISM("Prism", 170, 0xFF4F6E, 0x4FD0FF, Tube.FADE),
    HALO("Halo", 220, 0xF4FBFF, 0x66E0FF, Tube.TWIST);

    /** Its picture's name. */
    val head = "head-" + name.lowercase()
}
