package io.github.realmrlogan.parlantern.play

/** The languages, in the order they are offered. Their names are how they are saved. */
enum class Lang(val code: String, val own: String) { EN("en", "English"), ES("es", "Español"), FR("fr", "Français"), DE("de", "Deutsch"), DA("da", "Dansk") }

/** Something the stall sells. [paints] are the colours and sizes it can be asked for in. */
class Good(val key: String, val paints: List<String>, val liked: Boolean, val stands: Boolean)

/** Some of one good: two red apples. No [paint] means as it usually is. */
data class Item(val count: Int, val paint: String?, val good: String) {
    val name get() = "$count.${paint ?: "-"}.$good"
    val words get() = listOfNotNull(good, paint?.let { "a.$it" }, "c.$count".takeIf { count > 1 })
}

/** What is the same in every language: the goods, and what is ever asked for. From assets/words/goods.txt. */
class Stock(text: String) {
    val goods = LinkedHashMap<String, Good>()
    /** The sentences customers ask for goods with. All of these have a voice. */
    val asked = ArrayList<Ask>()
    val pairs = ArrayList<Ask>()

    init {
        for (line in text.lineSequence()) {
            if (line.startsWith("good ")) { val p = line.split(' '); goods[p[1]] = Good(p[1], if (p[2] == "-") emptyList() else p[2].split(','), p[3] == "1", p[4] == "1") }
            else if (line.isNotEmpty()) { val p = line.split('.'); if (p[0] == "pair") pairs += Ask(line, listOf(Item(p[1].toInt(), null, p[2]), Item(p[3].toInt(), null, p[4]))) else asked += Ask(line, listOf(item(line))) }
        }
    }

    companion object {
        /** The goods named by a sentence such as want.2.red.apple. */
        fun item(name: String): Item { val p = name.split('.'); return Item(p[1].toInt(), p[2].takeIf { it != "-" }, p[3]) }
    }
}

class Ask(val name: String, val items: List<Item>)

/** Every sentence of one language by its name, cut into tiles. The same name means the same in every language. From assets/words/<language>.txt. */
class Book(text: String) {
    private val rows = HashMap<String, String>(12_000)
    init {
        var at = 0
        while (at < text.length) { val end = text.indexOf('\n', at).let { if (it < 0) text.length else it }; val tab = text.indexOf('\t', at); if (tab in at until end) rows[text.substring(at, tab)] = text.substring(tab + 1, end); at = end + 1 }
    }
    /** What a built sentence means, by its tiles. */
    private val meanings by lazy { HashMap<String, String>(rows.size * 2).also { m -> for ((k, v) in rows) if (k.startsWith("want.") || k.startsWith("go.")) m[v] = k } }

    val names: Set<String> get() = rows.keys
    operator fun contains(name: String) = name in rows
    fun tiles(name: String): List<String> = (rows[name] ?: error("no sentence $name")).split('|')
    fun text(name: String): String = (rows[name] ?: error("no sentence $name")).replace('|', ' ')
    fun ui(name: String): String = text("ui.$name")
    fun meaning(tiles: List<String>): String? = meanings[tiles.joinToString("|")]

    companion object {
        /** A tile as it is spoken by itself. */
        fun bare(tile: String) = tile.trim { it in ".,!?¡¿ \u202f" }
        /** How a text is written in the list of voices. */
        fun spoken(text: String) = text.replace('\u202f', ' ')
    }
}
