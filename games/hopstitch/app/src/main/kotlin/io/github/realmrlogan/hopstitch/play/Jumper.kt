package io.github.realmrlogan.hopstitch.play

/** A colour of wool, as 0xRRGGBB, and what it costs in buttons. Saved by place, so only add at the end. */
enum class Yarn(val title: String, val color: Int, val price: Int) {
    CHERRY("Cherry", 0xDE5148, 0),
    CREAM("Cream", 0xFBF1DE, 0),
    SUNNY("Sunny", 0xF6C445, 0),
    TEAL("Teal", 0x3C9C95, 15),
    PLUM("Plum", 0x8E6BC1, 15),
    ROSE("Rose", 0xF48FB1, 20),
    SKY("Sky", 0x58B7DD, 20),
    MOSS("Moss", 0x7FA650, 25),
    CLEMENTINE("Clementine", 0xEE8A3C, 25),
    NIGHT("Night", 0x3D4680, 30),
    COCOA("Cocoa", 0x8B5636, 30),
    MINT("Mint", 0x9BE0C2, 40),
}

const val CHART_WIDE = 24
const val CHART_HIGH = 8

/** A knitting chart that goes round the jumper: `b` is a stitch in the second colour. Saved by place, so only add at the end. */
enum class Pattern(val title: String, val price: Int, private vararg val chart: String) {
    STRIPES("Stripes", 0, "aaaaaaaa", "aaaaaaaa", "bbbbbbbb", "aaaaaaaa", "aaaaaaaa", "bbbbbbbb", "aaaaaaaa", "aaaaaaaa"),
    PLAIN("Plain", 0, "aaaaaaaa", "aaaaaaaa", "aaaaaaaa", "aaaaaaaa", "aaaaaaaa", "aaaaaaaa", "aaaaaaaa", "aaaaaaaa"),
    DOTS("Dots", 20, "aaaa", "abaa", "aaaa", "aaab", "aaaa", "abaa", "aaaa", "aaaa"),
    ZIGZAG("Zigzag", 30, "aaaaaa", "aaaaaa", "aabbaa", "abbbba", "bbaabb", "baaaab", "aaaaaa", "aaaaaa"),
    HEARTS("Hearts", 40, "aaaaaaaa", "aaaaaaaa", "abbabbaa", "abbbbbaa", "aabbbaaa", "aaabaaaa", "aaaaaaaa", "aaaaaaaa"),
    CHECKS("Checks", 40, "bbaa", "bbaa", "aabb", "aabb", "bbaa", "bbaa", "aabb", "aabb"),
    CARROTS("Carrots", 50, "abababaa", "aabbbaaa", "aabbbaaa", "aabbbaaa", "aabbbaaa", "aaabaaaa", "aaabaaaa", "aaaaaaaa"),
    STARS("Stars", 60, "aaaaaaaa", "aaabaaaa", "baabaaba", "abbabbaa", "aabbbaaa", "abbabbaa", "baabaaba", "aaabaaaa"),
    SNOW("Snow", 60, "babababa", "aaaaaaaa", "aabaabaa", "abbbbbba", "aabaabaa", "aaaaaaaa", "babababa", "bbbbbbbb"),
    ;

    /** Whether stitch [x] of row [y], from the top, is in the second colour. */
    fun second(x: Int, y: Int) = chart[y].let { it[x % it.length] == 'b' }
}

data class Jumper(val pattern: Pattern, val main: Yarn, val second: Yarn)
