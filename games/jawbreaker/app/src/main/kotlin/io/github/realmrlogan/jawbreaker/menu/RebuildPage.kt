package io.github.realmrlogan.jawbreaker.menu

import io.github.realmrlogan.jawbreaker.art.Glyphs
import io.github.realmrlogan.jawbreaker.art.Metal
import io.github.realmrlogan.jawbreaker.garage.Keepsake
import io.github.realmrlogan.jawbreaker.garage.Need
import io.github.realmrlogan.jawbreaker.garage.Part
import io.github.realmrlogan.jawbreaker.garage.Wardrobe
import io.github.realmrlogan.jawbreaker.run.Gadget

/** Trade ten finished parts for a power that stays. */
internal class RebuildPage(private val m: Menu) {
    private val ui = m.ui; private val rebuild = m.career.rebuild

    fun draw() {
        val all = m.content; val state = m.state
        val split = all.l + all.w * 0.36f
        val left = Box(all.l, all.t, split - 5, all.b)
        ui.plate(left, Face.CARD)
        ui.left("Rebuild ${rebuild.rank + 1}", left.l + 14, left.t + 22, 24f, Ink.TITLE)
        m.machine(m.career.ride, m.career.wardrobe.look, left.cx - 3, left.t + left.h * 0.52f, minOf(left.w / 5.4f, left.h / 6.6f), lively = true)
        var y = left.t + left.h * 0.6f
        y = ui.lines("You keep your machines, stars, cosmetics and bolts.", left.l + 14, y, left.w - 28, 13f, Ink.WHITE) + 5
        y = ui.lines("Your ten parts go back to the start and cost a little more. Hunters get a little tougher, and every track pays out again.", left.l + 14, y, left.w - 28, 12.5f)

        ui.left("Pick a power to keep for good", split + 5, all.t + 10, 17f)
        val low = Box(split + 5, all.b - 42, all.r, all.b)
        val grid = Box(split + 5, all.t + 28, all.r, low.t - 10)
        for (k in Keepsake.entries) {
            val at = grid.cell(k.ordinal % 3, 3, k.ordinal / 3, 2, 9f); val picked = state.keepsake == k
            ui.plate(at, if (picked) Face.KEY else Face.CARD, picked)
            ui.icon(glyph(k), at.cx, at.t + at.h * 0.28f, minOf(at.h * 0.32f, 40f), Ink.GOLD)
            ui.say(k.title, at.cx, at.t + at.h * 0.58f, 16f, fit = at.w - 12)
            ui.say(k.about, at.cx, at.t + at.h * 0.76f, 12.5f, Ink.SOFT, fit = at.w - 12, soft = true)
            if (rebuild.kept(k) > 0) ui.say("You have ${rebuild.kept(k)}", at.cx, at.t + at.h * 0.9f, 11.5f, Metal.GREEN)
            ui.tap(k.title, at) { state.keepsake = k; state.quitting = false }
        }
        val prize = Wardrobe.all.firstOrNull { it.need == Need.Rank(rebuild.rank + 1) }
        val go = Box(low.r - 150, low.t, low.r, low.b)
        val sure = state.quitting
        ui.lines(if (!rebuild.ready) "Finish all ten parts first: ${rebuild.fullParts} of ${Part.entries.size}" else if (sure) "All ten parts go. Tap again to do it" else if (prize != null) "You also get the ${prize.title} ${prize.slot.title.lowercase()}" else "One more power for good", low.l + 2, low.cy, go.l - low.l - 10, 13f, Ink.GOLD)
        ui.button("Rebuild", go, if (!rebuild.ready || state.keepsake == null) Face.WELL else if (sure) Face.HOT else Face.MAIN, Glyphs.AGAIN, if (sure) "Sure?" else "Rebuild", 19f) {
            val pick = state.keepsake
            if (!rebuild.ready) m.say("Finish all ten parts first") else if (pick == null) m.say("Pick a power first") else if (!sure) state.quitting = true
            else if (rebuild.rebuild(pick)) { state.quitting = false; state.keepsake = null; m.go(Page.GARAGE); m.fitted(); m.say("Rebuilt! ${pick.title} is yours for good") }
        }
    }

    private fun glyph(k: Keepsake) = when (k) {
        Keepsake.TEETH -> Glyphs.of(Part.JAW); Keepsake.PLATE -> Glyphs.of(Part.ARMOUR); Keepsake.TANK -> Glyphs.of(Part.BOOST)
        Keepsake.SCRAP -> Glyphs.of(Part.SCOOP); Keepsake.CHARGE -> Glyphs.of(Gadget.MINES); Keepsake.ROOF -> Glyphs.of(Part.PADDING)
    }
}
