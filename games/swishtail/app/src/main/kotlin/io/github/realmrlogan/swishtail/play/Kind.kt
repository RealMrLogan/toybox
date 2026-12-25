package io.github.realmrlogan.swishtail.play

/**
 * Everything that flies past. Sizes are in tenths of the screen's height.
 * [worth] is the colour one whole thing pays, shared over its [cuts]. The art's file name is the name in lower case.
 */
enum class Kind(val radius: Float, val worth: Int, val cuts: Int = 1, val juice: Int) {
    APPLE(0.78f, 2, juice = 0xFFE0453C.toInt()),
    ORANGE(0.76f, 2, juice = 0xFFF7932A.toInt()),
    PEAR(0.8f, 2, juice = 0xFFB9CC45.toInt()),
    MELON(1.05f, 5, cuts = 3, juice = 0xFFEF3E4A.toInt()),
    PLUM(0.68f, 2, juice = 0xFF8A4AB4.toInt()),
    KIWI(0.72f, 2, juice = 0xFF7CC230.toInt()),
    BAMBOO(0.85f, 3, juice = 0xFF6DBB4C.toInt()),
    PEACH(0.78f, 2, juice = 0xFFFF8F78.toInt()),
    FIG(0.76f, 2, juice = 0xFFC93A60.toInt()),
    PUMPKIN(1.05f, 4, cuts = 2, juice = 0xFFF28A1C.toInt()),
    LANTERN(0.78f, 1, juice = 0xFFFFD34A.toInt()),
    CHESTNUT(0.8f, 4, cuts = 2, juice = 0xFFE0B04A.toInt()),
    POMEGRANATE(0.8f, 2, juice = 0xFFD92B45.toInt()),
    DRAGONFRUIT(0.8f, 2, juice = 0xFFEA3D8C.toInt()),
    STARFRUIT(0.76f, 2, juice = 0xFFF2C51F.toInt()),
    PEAPOD(0.8f, 2, juice = 0xFF58B848.toInt()),
    PEA(0.42f, 1, juice = 0xFF7ACB52.toInt()),
    BLOT(0.8f, 0, juice = 0xFF0D0B12.toInt());

    /** How wide the picture of it is. The things in the art fill about 200 of its 256 pixels. */
    val size get() = radius * 2.6f
}

/** How things travel. Each scroll has its own. */
enum class Motion { LEAP, CROSS, HANG, FALL, FLOAT }

/** Said at the start of a picture that brings something new. */
enum class Hint(val words: String, val kind: Kind) {
    SWIPE("Swipe to cut", Kind.APPLE),
    FLOURISH("Cut 3 in one stroke", Kind.ORANGE),
    BLOT("Leave blots alone", Kind.BLOT),
    MELON("Big ones take 3 cuts", Kind.MELON),
    BIG_BLOT("Follow the dotted line", Kind.BLOT),
    CROSS("They come from the sides", Kind.PLUM),
    BAMBOO("Cut across the stalk", Kind.BAMBOO),
    PUMPKIN("Pumpkins take 2 cuts", Kind.PUMPKIN),
    LANTERN("Lanterns slow everything", Kind.LANTERN),
    CHESTNUT("Crack it, then cut it", Kind.CHESTNUT),
    PEAPOD("Pop the pod, then the peas", Kind.PEAPOD),
    CIRCLING("Watch for circling blots", Kind.BLOT),
}
