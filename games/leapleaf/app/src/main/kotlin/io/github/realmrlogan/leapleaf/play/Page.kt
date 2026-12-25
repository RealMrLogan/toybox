package io.github.realmrlogan.leapleaf.play

const val PER_CHAPTER = 10

/** The chapters of the book. Saved by nothing but the pages' order. */
enum class Chapter(val title: String) { MEADOW("The Meadow"), SEA("The Tissue Sea"), WOOD("The Windy Wood"), TOWN("The Midnight Town"), PEAK("Snowflake Peak"), CLOUDS("The Cloud Castle") }

/** A stretch of the climb. The [Cutter] knows how to make each. */
enum class Cut { STEPS, PAGES, TWINS, SPRINGS, CLIPS, TACKS, SWINGS, BUBBLES, BLOTS, TEARS, GUSTS, SNIPS, SHUTTERS, PUNCHES, LIFTS, RUBBERS, TRAPS, FLIGHT }

/**
 * One page to climb. [long] is how high it goes, [hard] from 0 to 1 how tight it is, and [cuts] what it's made of.
 * [rise] is how fast the danger climbs after you, 0 for none. [turn] is how often the page turns by itself, 0 for never.
 */
class Page(val index: Int, val long: Float, val hard: Float, val cuts: List<Cut>, val rise: Float = 0f, val turn: Float = 0f, val boss: BossKind? = null, val back: Boolean = false) {
    val chapter = Chapter.entries[if (index < 0) 0 else index / PER_CHAPTER]
    val title = if (index < 0) "The Endless Scroll" else "Page ${index + 1}"
    val endless get() = index < 0

    /** The same page from behind: tighter, faster, and with more of the Drawer Gang about. */
    fun turned() = Page(index, long, 0.35f + hard * 0.8f, cuts, if (rise > 0f) rise * 1.15f else 0f, if (turn > 0f) turn * 0.8f else 0f, boss, back = true)

    companion object {
        private fun chapter(c: Chapter, long: IntRange, hard: ClosedFloatingPointRange<Float>, vararg pages: P): List<Page> = pages.mapIndexed { i, p ->
            val k = i / (PER_CHAPTER - 1f)
            Page(c.ordinal * PER_CHAPTER + i, if (p.boss != null) 80f + 8f * c.ordinal else long.first + (long.last - long.first) * k, hard.start + (hard.endInclusive - hard.start) * k, p.cuts, p.rise, p.turn, p.boss)
        }
        private class P(vararg c: Cut, val rise: Float = 0f, val turn: Float = 0f, val boss: BossKind? = null) { val cuts = c.toList() }

        val ALL: List<Page> =
            chapter(Chapter.MEADOW, 160..270, 0f..0.26f,
                P(Cut.STEPS), P(Cut.STEPS, Cut.PAGES), P(Cut.PAGES, Cut.STEPS, Cut.SPRINGS), P(Cut.CLIPS, Cut.PAGES, Cut.STEPS), P(Cut.TWINS, Cut.SPRINGS, Cut.PAGES),
                P(Cut.TACKS, Cut.STEPS, Cut.PAGES), P(Cut.PAGES, Cut.CLIPS, Cut.TWINS), P(Cut.TRAPS, Cut.SPRINGS, Cut.PAGES), P(Cut.TWINS, Cut.TACKS, Cut.CLIPS, Cut.PAGES, Cut.FLIGHT),
                P(Cut.PAGES, Cut.CLIPS, boss = BossKind.STAPLER)) +
            chapter(Chapter.SEA, 250..330, 0.2f..0.42f,
                P(Cut.SWINGS, Cut.STEPS, Cut.PAGES), P(Cut.BUBBLES, Cut.SWINGS, Cut.PAGES), P(Cut.BLOTS, Cut.STEPS, Cut.TWINS), P(Cut.SWINGS, Cut.TACKS, Cut.BUBBLES), P(Cut.PAGES, Cut.SWINGS, Cut.STEPS, rise = 1.15f),
                P(Cut.BLOTS, Cut.BUBBLES, Cut.TRAPS), P(Cut.SWINGS, Cut.CLIPS, Cut.TWINS, Cut.SPRINGS), P(Cut.BUBBLES, Cut.PAGES, Cut.BLOTS, Cut.FLIGHT), P(Cut.SWINGS, Cut.TWINS, Cut.BLOTS, rise = 1.3f),
                P(Cut.SWINGS, Cut.BLOTS, boss = BossKind.INKPOT)) +
            chapter(Chapter.WOOD, 280..370, 0.34f..0.55f,
                P(Cut.TEARS, Cut.STEPS, Cut.PAGES), P(Cut.GUSTS, Cut.TEARS, Cut.SPRINGS), P(Cut.SNIPS, Cut.PAGES, Cut.STEPS), P(Cut.TEARS, Cut.CLIPS, Cut.GUSTS), P(Cut.SNIPS, Cut.TWINS, Cut.TEARS),
                P(Cut.GUSTS, Cut.TRAPS, Cut.TACKS), P(Cut.SWINGS, Cut.TEARS, Cut.SNIPS, Cut.FLIGHT), P(Cut.TEARS, Cut.PAGES, Cut.STEPS, rise = 1.4f), P(Cut.GUSTS, Cut.SNIPS, Cut.TRAPS, Cut.TWINS),
                P(Cut.TEARS, Cut.SNIPS, boss = BossKind.TAPE)) +
            chapter(Chapter.TOWN, 300..390, 0.44f..0.63f,
                P(Cut.SHUTTERS, Cut.PAGES, Cut.STEPS), P(Cut.PUNCHES, Cut.SHUTTERS, Cut.SPRINGS), P(Cut.SHUTTERS, Cut.TWINS, Cut.CLIPS), P(Cut.PUNCHES, Cut.TRAPS, Cut.SWINGS), P(Cut.SHUTTERS, Cut.SNIPS, Cut.TEARS),
                P(Cut.PUNCHES, Cut.BLOTS, Cut.PAGES, Cut.FLIGHT), P(Cut.SHUTTERS, Cut.TACKS, Cut.TWINS), P(Cut.SHUTTERS, Cut.PAGES, Cut.PUNCHES, rise = 1.4f), P(Cut.SNIPS, Cut.SHUTTERS, Cut.TRAPS, Cut.PUNCHES),
                P(Cut.SHUTTERS, Cut.PUNCHES, boss = BossKind.PUNCHER)) +
            chapter(Chapter.PEAK, 320..420, 0.56f..0.78f,
                P(Cut.LIFTS, Cut.PAGES, Cut.STEPS), P(Cut.RUBBERS, Cut.LIFTS, Cut.TWINS), P(Cut.TEARS, Cut.LIFTS, Cut.PAGES, rise = 1.5f), P(Cut.RUBBERS, Cut.SNIPS, Cut.TRAPS), P(Cut.LIFTS, Cut.GUSTS, Cut.CLIPS, Cut.FLIGHT),
                P(Cut.SHUTTERS, Cut.LIFTS, Cut.TACKS), P(Cut.RUBBERS, Cut.PAGES, Cut.SWINGS, rise = 1.55f), P(Cut.GUSTS, Cut.RUBBERS, Cut.TRAPS), P(Cut.LIFTS, Cut.TEARS, Cut.SNIPS, Cut.TWINS, rise = 1.6f),
                P(Cut.LIFTS, Cut.RUBBERS, boss = BossKind.SNIPPER)) +
            chapter(Chapter.CLOUDS, 350..460, 0.66f..0.92f,
                P(Cut.PAGES, Cut.STEPS, Cut.TWINS, turn = 6f), P(Cut.TRAPS, Cut.SWINGS, Cut.SPRINGS, turn = 5.5f), P(Cut.BUBBLES, Cut.SNIPS, Cut.SHUTTERS), P(Cut.PAGES, Cut.PUNCHES, Cut.TEARS, turn = 5f), P(Cut.RUBBERS, Cut.TWINS, Cut.BLOTS, rise = 1.6f),
                P(Cut.LIFTS, Cut.TRAPS, Cut.CLIPS, turn = 4.8f), P(Cut.GUSTS, Cut.SHUTTERS, Cut.SNIPS, Cut.FLIGHT), P(Cut.TWINS, Cut.PAGES, Cut.SWINGS, rise = 1.6f, turn = 5f), P(Cut.LIFTS, Cut.TRAPS, Cut.RUBBERS, Cut.PAGES, turn = 5f),
                P(Cut.PAGES, Cut.TEARS, Cut.SPRINGS, rise = 1.7f, boss = BossKind.SHREDDER))
        val BACK: List<Page> = ALL.map(Page::turned)
        val ENDLESS = Page(-1, 1e9f, 0.1f, listOf(Cut.STEPS))
    }
}
