package io.github.realmrlogan.parlantern.play

/** How well every word of one language is known, and when it should be asked for again. */
class Memory(saved: String = "", var night: Int = 0) {
    private class Known(var strength: Int, var due: Int, var seen: Int, var grew: Int = -1)
    private val words = HashMap<String, Known>()

    init { for (w in saved.split(';')) { val p = w.split(':'); if (p.size == 4) words[p[0]] = Known(p[1].toIntOrNull()?.coerceIn(0, BEST) ?: continue, p[2].toIntOrNull() ?: 0, p[3].toIntOrNull() ?: 1) } }
    fun save() = words.entries.sortedBy { it.key }.joinToString(";") { (k, v) -> "$k:${v.strength}:${v.due}:${v.seen}" }

    fun strength(word: String) = words[word]?.strength ?: 0
    fun seen(word: String) = words[word]?.seen ?: 0
    fun known(word: String) = word in words
    val size get() = words.count { it.value.strength > 0 }
    /** About to be forgotten: the regulars will ask for it. */
    fun due(word: String) = words[word]?.let { it.due <= night } ?: false
    fun meet(word: String) { words.getOrPut(word) { Known(0, night, 0) }.seen++ }

    /** Remembered. It grows once a night, or twice when it is new, and then rests longer and longer. */
    fun right(word: String) {
        val w = words.getOrPut(word) { Known(0, night, 1) }
        if (w.grew == night && w.strength > 1) return
        w.grew = night; w.strength = (w.strength + 1).coerceAtMost(BEST); w.due = night + REST[w.strength]
    }
    fun wrong(word: String) { val w = words.getOrPut(word) { Known(0, night, 1) }; w.strength = (w.strength - if (w.strength > 3) 2 else 1).coerceAtLeast(0); w.due = night }

    companion object { const val BEST = 6; private val REST = intArrayOf(0, 1, 2, 4, 7, 12, 20) }
}
