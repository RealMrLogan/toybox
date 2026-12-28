package io.github.realmrlogan.sparklode.play

const val PER_PLACE = 8

/** Where the wall of stones is, from the top of the mountain to its heart. With [turns], stones fall the way the last one was moved. */
enum class Place(val title: String, val turns: Boolean = false) {
    LANTERNS("Lantern Row"), BONES("Bone Beds"), FROST("Frost Hollow"), LODESTONE("Lodestone Hall", turns = true), EMBERS("Ember Deep"), HEART("The Heart"),
}

enum class Kind { GEM, EARTH, ICE, ROCK, EMBER, GEODE, TREASURE }

/** Something to do in a level. [n] stones of [gem] for GEM; for the rest it's all that the level starts with. */
class Goal(val kind: Kind, val n: Int = 0, val gem: Gem = Gem.RUBY)

/** Something old under the earth. Saved by name, so never rename; the order is that of the levels. */
enum class Treasure(val title: String, val wide: Int, val tall: Int) {
    LANTERN("Miner's lantern", 2, 2), KEY("Rusty key", 3, 2), COIN("Giant's coin", 2, 2), TEAPOT("Silver teapot", 3, 2),
    AMMONITE("Ammonite", 2, 2), BONE("Thigh bone", 3, 2), TRILOBITE("Trilobite", 2, 3), SKULL("Dinosaur skull", 3, 3),
    BELL("Ice bell", 2, 2), TUSK("Mammoth tusk", 3, 2), GOBLET("Frost goblet", 2, 3), CROWN("Winter crown", 3, 2),
    COMPASS("Compass", 2, 2), HORSESHOE("Lucky horseshoe", 2, 2), WATCH("Pocket watch", 2, 3), ORRERY("Star machine", 3, 3),
    HAMMER("Smith's hammer", 2, 3), RING("Fire ring", 2, 2), SWORD("Old sword", 3, 2), EGG("Dragon egg", 2, 3),
    MASK("Moon mask", 2, 2), HARP("Golden harp", 2, 3), CHEST("Tiny chest", 3, 2), HEART("Heart of the mountain", 3, 3),
}

/**
 * One level. The [wall] is eight rows from the top, with a character for each cell: `.` a stone, `_` no cell, `e` and `E` earth behind the stone, once or twice deep,
 * `i` and `I` ice over it, `x` both, `1` `2` `3` a rock and the knocks it takes, `*` an ember, `o` a geode.
 * The second star asks for [spare] moves left over, and the third for setting off [sparks] powers.
 * The treasure's top left corner is at [tx], [ty].
 */
class Level(val wall: String, val colours: Int, val moves: Int, val spare: Int, val sparks: Int, vararg val goals: Goal, val cart: Pull = Pull.DOWN, val tx: Int = -1, val ty: Int = -1) {
    var index = 0; private set
    var treasure: Treasure? = null; private set
    val place get() = Place.entries[if (index < 0) -index - 1 else index / PER_PLACE]
    val number get() = index + 1
    val endless get() = index < 0

    companion object {
        private fun get(gem: Gem, n: Int) = Goal(Kind.GEM, n, gem)
        private val EARTH = Goal(Kind.EARTH); private val ICE = Goal(Kind.ICE); private val ROCKS = Goal(Kind.ROCK); private val EMBERS = Goal(Kind.EMBER)
        private val GEODES = Goal(Kind.GEODE); private val FIND = Goal(Kind.TREASURE)

        private const val FULL = "......../......../......../......../......../......../......../........"
        private const val ROUND = "_......_/......../......../......../......../......../......../_......_"

        /** Progress is saved by place in this list: never reorder or remove, and keep eight to a place. */
        val ALL = listOf(
            // Lantern Row: lines, powers, and a little digging.
            Level(FULL, 5, 13, 6, 1, get(Gem.RUBY, 15)),
            Level("......../......../......../...ee.../...ee.../......../......../........", 5, 12, 8, 1, FIND, tx = 3, ty = 3),
            Level(ROUND, 5, 18, 8, 5, get(Gem.SAPPHIRE, 24), get(Gem.TOPAZ, 24)),
            Level("_......_/......../......../..eee.../..eee.../......../......../_......_", 5, 17, 7, 5, FIND, get(Gem.EMERALD, 25), tx = 2, ty = 3),
            Level("...__.../...__.../......../......../......../......../...__.../...__...", 5, 24, 7, 6, get(Gem.RUBY, 32), get(Gem.AMBER, 32)),
            Level("__....__/_......_/......../...EE.../...EE.../......../_......_/__....__", 5, 13, 6, 2, FIND, tx = 3, ty = 3),
            Level("......../......../......../......../......../......../11111111/11111111", 5, 24, 14, 5, ROCKS),
            Level("_......_/......../......../..eee.../..eee.../......../1111.111/_111111_", 5, 21, 10, 3, FIND, ROCKS, tx = 2, ty = 3),
            // Bone Beds: earth all over.
            Level("......../......../......../......../......../eeeeeeee/eeeeeeee/eeeeeeee", 5, 19, 11, 4, EARTH),
            Level("......../......../.eeeeee./.eeeeee./.eeeeee./.eeeeee./......../........", 5, 15, 7, 3, FIND, EARTH, tx = 3, ty = 3),
            Level("eee__eee/ee....ee/e......e/......../......../e......e/ee....ee/eee__eee", 5, 31, 15, 5, EARTH),
            Level("......../......../......../..EEEE../..EEEE../......../......../........", 5, 18, 7, 6, FIND, get(Gem.AMBER, 32), tx = 2, ty = 3),
            Level("_......_/......../..1111../..1EE1../..1EE1../..1111../......../_......_", 5, 15, 7, 2, EARTH, ROCKS),
            Level("......../......../......../......../.....eee/11...eee/11...eee/11...eee", 5, 20, 12, 4, FIND, ROCKS, tx = 6, ty = 5),
            Level("ee.__.ee/ee.__.ee/......../..EEEE../..EEEE../......../ee.__.ee/ee.__.ee", 5, 27, 10, 6, EARTH),
            Level("......../......../......../.EEEEEE./.EEEEEE./.EEEEEE./.EEEEEE./.eeeeee.", 5, 14, 6, 3, FIND, tx = 3, ty = 4),
            // Frost Hollow: frozen stones stay where they are until a line frees them.
            Level("......../......../......../..iiii../..iiii../......../......../........", 5, 11, 4, 2, ICE),
            Level("......../......../.xx..ii./.xx..ii./......../..i..i../......../........", 5, 16, 6, 4, FIND, ICE, tx = 1, ty = 2),
            Level("i......i/.i....i./..i..i../...ii.../...ii.../..i..i../.i....i./i......i", 5, 22, 9, 6, ICE),
            Level("_......_/......../..xxx.../..xxx.../......../iiiiiiii/......../_......_", 5, 18, 5, 5, FIND, ICE, tx = 2, ty = 2),
            Level("......../......../II....II/II....II/......../......../II....II/II....II", 5, 39, 15, 6, ICE),
            Level("__....__/__....__/......../...xx.../...xx.../...xx.../......../iiiiiiii", 5, 22, 5, 6, FIND, get(Gem.SAPPHIRE, 35), tx = 3, ty = 3),
            Level("......../.IIIIII./.I....I./.I.ee.I./.I.ee.I./.I....I./.IIIIII./........", 5, 29, 9, 6, ICE, EARTH),
            Level("iiiiiiii/......../..EEE.../..EEE.../......../111..111/......../IIIIIIII", 5, 42, 21, 6, FIND, ICE, tx = 2, ty = 2),
            // Lodestone Hall: stones fall the way you move, and geodes have to be steered to the cart.
            Level(FULL, 5, 13, 3, 6, get(Gem.TOPAZ, 30), get(Gem.SAPPHIRE, 30)),
            Level("......../......../..ee..../..ee..../...o..../......../......../........", 5, 22, 9, 6, FIND, GEODES, cart = Pull.RIGHT, tx = 2, ty = 2),
            Level("......../......o./......../......../......../......../......o./........", 5, 33, 19, 6, GEODES, cart = Pull.LEFT),
            Level("___..___/___..___/......../..ee..../..ee..../......../...o..../...oo...", 5, 39, 25, 6, FIND, GEODES, cart = Pull.UP, tx = 2, ty = 3),
            Level("......../.o....../...11.../...11.../...11.../...11.../.o....../........", 5, 35, 18, 6, GEODES, ROCKS, cart = Pull.RIGHT),
            Level("_......_/.o....../....xx../....xx../....xx../......../......o./_......_", 5, 26, 13, 6, FIND, GEODES, cart = Pull.LEFT, tx = 4, ty = 2),
            Level("......../......../......../...oo.../...oo.../......../......../........", 5, 34, 13, 6, GEODES, get(Gem.RUBY, 25), cart = Pull.RIGHT),
            Level("...o..../......../..EEE.../..EEE.../..EEE.../......../......../....o...", 5, 31, 14, 6, FIND, GEODES, cart = Pull.LEFT, tx = 2, ty = 2),
            // Ember Deep: fire that creeps on unless it's put out.
            Level("......../......../......../......../......../......../*......*/***..***", 5, 27, 20, 4, EMBERS),
            Level("......../......../..eee.../..eee.../..eee.../......../......../.*.**.*.", 5, 27, 20, 2, FIND, EMBERS, tx = 2, ty = 2),
            Level("*......*/......../......../...**.../...**.../......../......../*......*", 5, 29, 18, 6, EMBERS, get(Gem.AMBER, 30)),
            Level("_......_/......../......../...EE.../...EE.../......../1.1**1.1/_111111_", 5, 19, 8, 3, FIND, EMBERS, ROCKS, tx = 3, ty = 3),
            Level("*......*/11....11/......../......../......../......../11....11/*......*", 5, 27, 14, 4, EMBERS, ROCKS),
            Level("..*__*../......../......../.EEE..../.EEE..../......../......../..*__*..", 5, 29, 16, 5, FIND, EMBERS, get(Gem.RUBY, 30), tx = 1, ty = 3),
            Level("......../......../..2222../..2**2../..2**2../..2222../......../........", 5, 18, 5, 2, EMBERS, ROCKS),
            Level("......../......../..EE..../..EE..../..EE..../......../**2222**/22****22", 5, 38, 21, 6, FIND, EMBERS, ROCKS, tx = 2, ty = 2),
            // The Heart: all of it together, with a sixth stone.
            Level("_......_/......../......../......../......../......../......../_......_", 6, 33, 6, 6, get(Gem.AMETHYST, 34), get(Gem.EMERALD, 34)),
            Level("......../.ii..ii./......../...ee.../...ee.../......../.ii..ii./........", 6, 23, 9, 3, FIND, ICE, tx = 3, ty = 3),
            Level("...oo.../......../......../......../22222222/......../......../........", 6, 50, 22, 6, GEODES, ROCKS),
            Level("__....__/_......_/...ee.../...ee.../...ee.../......../_.****._/__....__", 6, 29, 18, 1, FIND, EMBERS, tx = 3, ty = 2),
            Level("ii....ii/i......i/......../..2ee2../..2ee2../......../i......i/ii....ii", 6, 46, 21, 6, ICE, ROCKS, EARTH),
            Level("..o..o../......../......../..eee.../..eee.../......../11111111/........", 6, 53, 25, 6, FIND, GEODES, ROCKS, tx = 2, ty = 3),
            Level("*......*/......../..iiii../..i22i../..i22i../..iiii../......../*......*", 6, 47, 23, 3, EMBERS, ICE, ROCKS),
            Level("_......_/......../..xEx.../..EEE.../..xEx.../......../1*1..1*1/_111111_", 6, 40, 20, 4, FIND, EMBERS, ROCKS, tx = 2, ty = 2),
        ).also { all -> var t = 0; for ((i, l) in all.withIndex()) { l.index = i; if (l.tx >= 0) l.treasure = Treasure.entries[t++] } }

        /** The Deep: down as far as the oil lasts. */
        val DEEP = Level("......../......../......../......../......../11111111/11111111/11111111", 5, 16, 0, 0).apply { index = -5 }
        /** The Quiet Seam: no end and nothing to lose. */
        val QUIET = Level(FULL, 6, Int.MAX_VALUE, 0, 0).apply { index = -1 }
    }
}
