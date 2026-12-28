package io.github.realmrlogan.fibbercake.play

/** Whole numbers kept by name; 0 when never set. */
interface ProgressStore {
    fun get(name: String): Int
    fun set(name: String, value: Int)
}

/** What cakes are like inside, from the top down. Saved by its place in the list, so only add at the end. */
enum class Filling(val title: String, val stars: Int, /** Sponge, cream, sponge, jam and so on. */ val layers: List<Int>) {
    VICTORIA("Victoria", 0, listOf(0xF6D58E, 0xFFF6E4, 0xD9304C, 0xF6D58E)), CHOCOLATE("Chocolate", 6, listOf(0x6B3B26, 0xF7E3C8, 0x5A2F1E, 0xF7E3C8, 0x6B3B26)),
    VELVET("Red velvet", 18, listOf(0xB3203A, 0xFFF8F0, 0xA41A34, 0xFFF8F0, 0xB3203A)), MINT("Mint chip", 32, listOf(0x8FE0BC, 0x4A2C22, 0x8FE0BC, 0x4A2C22, 0x8FE0BC)),
    CHECKERS("Battenberg", 48, listOf(0xF7A8B8, 0xFFE59A, 0xF7A8B8, 0xFFE59A)), BLUEBERRY("Blueberry", 66, listOf(0xE9D9F7, 0x5A4FC0, 0xE9D9F7, 0x5A4FC0, 0xE9D9F7)),
    CARROT("Carrot", 86, listOf(0xE08A3C, 0xFFF3DC, 0xD67C30, 0xFFF3DC, 0xE08A3C)), RAINBOW("Rainbow", 108, listOf(0xF2545B, 0xFF9F43, 0xFFE05C, 0x5CCB72, 0x4AA8F0, 0x9A6BE0)),
    LAGOON("Lagoon", 132, listOf(0x9DF0F0, 0x2FB8C9, 0x9DF0F0, 0x1B7FA8, 0x9DF0F0)), GALAXY("Galaxy", 160, listOf(0x2B2360, 0xE05AC8, 0x3A2E86, 0x59D8F0, 0x2B2360)),
}

/** What it's cut with, only for looks. Saved by its place in the list, so only add at the end. */
enum class Knife(val title: String, val stars: Int) {
    CAKE("Cake knife", 0), WOOD("Wooden spoon", 12), PIZZA("Pizza wheel", 25), SAW("Tiny saw", 40), SWORD("Pirate sword", 57), FEATHER("Peacock feather", 76), WAND("Magic wand", 97), COMET("Comet", 145);
}

/** Everything the player keeps. Names never change: older versions saved under them. */
class Progress(private val store: ProgressStore) {
    /** Bits: 1 everyone was fed, 2 snugly, 4 without a stroke too many. */
    fun stars(l: Level) = store.get("stars${l.index}") and 7
    fun starCount(w: World) = w.levels.sumOf { Integer.bitCount(stars(it)) }
    val allStars get() = Level.ALL.sumOf { Integer.bitCount(stars(it)) }
    fun done(l: Level) = stars(l) != 0

    /** The first two levels that aren't done are both open, so that one that is too hard can wait. */
    fun open(l: Level) = done(l) || l.index == 0 || Level.ALL.take(l.index).count { !done(it) } <= 1 && done(Level.ALL[0])
    fun open(w: World) = open(w.levels[0])
    val furthest get() = Level.ALL.firstOrNull { !done(it) } ?: Level.ALL.last()
    val rushOpen get() = World.CAFE.levels.count(::done) >= RUSH_AFTER
    /** Whether a cake has been in the player's hands, for the pictures on the shelf. */
    fun met(c: Cake) = Level.ALL.any { it.cake == c && done(it) }

    /** Lost tries in a row: the knife gets steadier, and after two the first stroke can be shown. */
    fun tries(l: Level) = store.get("tries${l.index}")
    fun lost(l: Level) = store.set("tries${l.index}", tries(l) + 1)

    /** Keeps what was won, and returns what the new stars open. */
    private fun keep(l: Level, stars: Int): List<Enum<*>> {
        val before = allStars
        store.set("stars${l.index}", stars(l) or stars); store.set("tries${l.index}", 0)
        val won = before + 1..allStars
        return Filling.entries.filter { it.stars in won } + Knife.entries.filter { it.stars in won }
    }
    fun keep(s: Stage): List<Enum<*>> { if (!s.won || s.paid) return emptyList(); s.paid = true; return keep(s.level, s.stars) }
    fun keep(h: Hunt): List<Enum<*>> { if (!h.won || h.paid) return emptyList(); h.paid = true; return keep(h.level, h.stars) }
    fun keep(r: Rush) { if (r.served > best) best = r.served }

    /** Most guests fed in one Late Rush. */
    var best get() = store.get("best"); private set(v) = store.set("best", v)
    fun owns(f: Filling) = allStars >= f.stars
    fun owns(k: Knife) = allStars >= k.stars
    var filling: Filling
        get() = Filling.entries.getOrNull(store.get("filling"))?.takeIf(::owns) ?: Filling.VICTORIA
        set(f) { if (owns(f)) store.set("filling", f.ordinal) }
    var knife: Knife
        get() = Knife.entries.getOrNull(store.get("knife"))?.takeIf(::owns) ?: Knife.CAKE
        set(k) { if (owns(k)) store.set("knife", k.ordinal) }
    var muted get() = store.get("muted") != 0; set(v) = store.set("muted", if (v) 1 else 0)
    var noMusic get() = store.get("noMusic") != 0; set(v) = store.set("noMusic", if (v) 1 else 0)

    companion object { const val RUSH_AFTER = 8 }
}
