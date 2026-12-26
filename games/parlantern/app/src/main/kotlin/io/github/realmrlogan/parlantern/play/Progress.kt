package io.github.realmrlogan.parlantern.play

/** Where progress is kept. */
interface Store { fun int(key: String, or: Int = 0): Int; fun text(key: String): String; fun put(key: String, value: Int); fun put(key: String, value: String) }

/** What the stall can wear and use. Saved by name: never rename one, and only add at the end of its shelf. */
enum class Shelf { AWNING, LANTERN, PET }
enum class Extra(val shelf: Shelf, val price: Int, val stars: Int = 0) {
    STRIPES(Shelf.AWNING, 0), WAVES(Shelf.AWNING, 60), DOTS(Shelf.AWNING, 90), CHECKS(Shelf.AWNING, 130), SUNRAYS(Shelf.AWNING, 180), SCALES(Shelf.AWNING, 240), LEAVES(Shelf.AWNING, 320), STARRY(Shelf.AWNING, 0, 60), GOLDEN(Shelf.AWNING, 0, 130),
    ROUND(Shelf.LANTERN, 0), TALL(Shelf.LANTERN, 50), DROP(Shelf.LANTERN, 80), DIAMOND(Shelf.LANTERN, 120), FISH(Shelf.LANTERN, 170), MOON(Shelf.LANTERN, 230), STAR(Shelf.LANTERN, 300), HEART(Shelf.LANTERN, 0, 40), CROWN(Shelf.LANTERN, 0, 110),
    NOBODY(Shelf.PET, 0), MOTH(Shelf.PET, 80), FROG(Shelf.PET, 140), SNAIL(Shelf.PET, 200), PARROT(Shelf.PET, 280), GECKO(Shelf.PET, 360), OWLET(Shelf.PET, 0, 80), DRAGON(Shelf.PET, 0, 144);
    companion object { fun first(s: Shelf) = entries.first { it.shelf == s } }
}
enum class Tool(val prices: IntArray) { TEA(intArrayOf(40, 110, 220)), BOWL(intArrayOf(60, 150, 300)), GLASS(intArrayOf(40, 100, 200)) }

/** One player of up to four. Coins and what they bought are shared by all their languages; nights, stars and words belong to one. */
class Player(private val store: Store, val id: Int) {
    private fun k(s: String) = "p$id$s"
    val begun get() = store.text(k("base")).isNotEmpty()
    private fun lang(s: String, or: Lang) = Lang.entries.firstOrNull { it.name == store.text(k(s)) } ?: or
    var base: Lang get() = lang("base", Lang.EN); set(v) = store.put(k("base"), v.name)
    var learns: Lang get() = lang("learns", Lang.ES); set(v) = store.put(k("learns"), v.name)
    private fun l(s: String) = k("." + learns.code + "." + s)

    var coins: Int get() = store.int(k("coins")); set(v) = store.put(k("coins"), v)
    fun stars(night: Int) = store.int(l("stars$night"))
    fun earned(night: Int, stars: Int) { if (stars > stars(night)) store.put(l("stars$night"), stars) }
    /** The nights done again without the writing. */
    fun ear(night: Int) = store.int(l("ear$night"))
    fun heard(night: Int, stars: Int) { if (stars > ear(night)) store.put(l("ear$night"), stars) }
    val starsHere: Int get() = Night.ALL.sumOf { stars(it.index) }
    /** In every language, for what stars open. By ear counts too. */
    val allStars: Int get() = Lang.entries.sumOf { g -> Night.ALL.sumOf { store.int(k(".${g.code}.stars${it.index}")) + store.int(k(".${g.code}.ear${it.index}")) } }
    fun open(night: Int) = night == 0 || stars(night - 1) > 0
    val furthest: Night get() = Night.ALL.firstOrNull { stars(it.index) == 0 } ?: Night.ALL.last()
    val doneNights get() = Night.ALL.count { stars(it.index) > 0 }

    var longest: Int get() = store.int(l("long")); set(v) = store.put(l("long"), v)
    private var nights: Int get() = store.int(l("nights")); set(v) = store.put(l("nights"), v)
    fun memory() = Memory(store.text(l("words")), nights)
    fun remember(m: Memory, nightOver: Boolean) { store.put(l("words"), m.save()); if (nightOver) nights = m.night + 1 }

    fun friend(who: Int) = store.int(k("friend$who"))
    fun served(who: Int) = store.put(k("friend$who"), friend(who) + 1)

    fun has(e: Extra) = if (e.stars > 0) allStars >= e.stars else e.price == 0 || store.int(k("has${e.name}")) == 1
    fun buy(e: Extra): Boolean { if (has(e) || e.stars > 0 || coins < e.price) return false; coins -= e.price; store.put(k("has${e.name}"), 1); return true }
    fun wears(s: Shelf): Extra = Extra.entries.firstOrNull { it.shelf == s && it.name == store.text(k("wears${s.name}")) && has(it) } ?: Extra.first(s)
    fun wear(e: Extra) { if (has(e)) store.put(k("wears${e.shelf.name}"), e.name) }
    fun level(t: Tool) = store.int(k("tool${t.name}")).coerceIn(0, t.prices.size)
    fun improve(t: Tool): Boolean { val l = level(t); val cost = t.prices.getOrNull(l) ?: return false; if (coins < cost) return false; coins -= cost; store.put(k("tool${t.name}"), l + 1); return true }
    val help get() = Help(level(Tool.TEA), level(Tool.BOWL), level(Tool.GLASS))

    companion object { /** Hearts a regular has given, from how often they were served. */ fun hearts(served: Int) = when { served >= 60 -> 5; served >= 35 -> 4; served >= 18 -> 3; served >= 8 -> 2; served >= 2 -> 1; else -> 0 } }
}

class Progress(private val store: Store) {
    val players = List(PLAYERS) { Player(store, it) }
    var who: Int get() = store.int("who").coerceIn(0, PLAYERS - 1); set(v) = store.put("who", v)
    val player get() = players[who]
    var sound: Boolean get() = store.int("quiet") == 0; set(v) = store.put("quiet", if (v) 0 else 1)
    var music: Boolean get() = store.int("noMusic") == 0; set(v) = store.put("noMusic", if (v) 0 else 1)
    companion object { const val PLAYERS = 4 }
}
