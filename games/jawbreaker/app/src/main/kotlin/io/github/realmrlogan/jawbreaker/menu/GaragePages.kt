package io.github.realmrlogan.jawbreaker.menu

import io.github.realmrlogan.jawbreaker.art.Glyphs
import io.github.realmrlogan.jawbreaker.art.Metal
import io.github.realmrlogan.jawbreaker.garage.Jobs
import io.github.realmrlogan.jawbreaker.garage.Need
import io.github.realmrlogan.jawbreaker.garage.Part
import io.github.realmrlogan.jawbreaker.garage.Ride
import io.github.realmrlogan.jawbreaker.garage.Slot
import io.github.realmrlogan.jawbreaker.garage.Wardrobe
import io.github.realmrlogan.jawbreaker.garage.Wear
import io.github.realmrlogan.jawbreaker.run.Gadget
import io.github.realmrlogan.jawbreaker.run.Worlds

/** Pick a machine and its gadget. */
internal class GaragePage(private val m: Menu) {
    private val ui = m.ui; private val career = m.career

    fun draw() {
        val all = m.content
        val split = all.l + all.w * 0.63f
        val strip = Box(all.l, all.b - 58, split - 5, all.b)
        val show = Box(all.l, all.t, split - 5, strip.t - 9)
        ui.plate(show, Face.CARD)
        ui.left(career.ride.title, show.l + 14, show.t + 22, 24f, Ink.TITLE)
        ui.left(career.ride.perk, show.l + 14, show.t + 43, 13f, Ink.SOFT, fit = show.w - 28, soft = true)
        m.machine(career.ride, career.wardrobe.look, show.cx - 4, show.b - 16, minOf(show.w / 6f, (show.h - 50) / 3.9f), lively = true)

        for (ride in Ride.entries) {
            val at = strip.cell(ride.ordinal, Ride.entries.size, gap = 6f); val open = career.isOpen(ride)
            ui.plate(at, if (open) Face.KEY else Face.WELL, picked = ride == career.ride)
            if (open) {
                m.machine(ride, career.wardrobe.look, at.cx, at.b - 19, at.w / 6.4f)
                ui.say(ride.title, at.cx, at.b - 9, 10.5f, fit = at.w - 6)
            } else {
                ui.icon(Glyphs.LOCK, at.cx, at.t + 21, 20f, Ink.DIM)
                if (ride.crowns > 0) ui.icon(Glyphs.CROWN, at.cx - 11, at.b - 12, 12f, Metal.HOT) else ui.star(at.cx - 11, at.b - 12, 6f)
                ui.say("${maxOf(ride.stars, ride.crowns)}", at.cx + 8, at.b - 12, 12f, Ink.SOFT)
            }
            ui.tap(ride.title, at) {
                if (open) { career.choose(ride); m.fitted() }
                else m.say(if (ride.crowns > 0) "${ride.title}: ${ride.crowns} Overdrive crowns, you have ${career.totalCrowns}" else "${ride.title}: ${ride.stars} stars, you have ${career.totalStars}")
            }
        }

        val gadgets = Box(split + 5, all.t, all.r, all.t + all.h * 0.47f)
        ui.plate(gadgets, Face.CARD)
        ui.left("Gadget", gadgets.l + 12, gadgets.t + 16, 16f)
        val grid = Box(gadgets.l + 9, gadgets.t + 31, gadgets.r - 9, gadgets.b - 9)
        for (g in Gadget.entries) {
            val at = grid.cell(g.ordinal % 3, 3, g.ordinal / 3, 2, 7f)
            if (g.gears <= career.totalGears) ui.tile(g.title, at, Glyphs.of(g), picked = g == career.gadget) { career.choose(g); m.host.clank(); m.say(g.hint) }
            else {
                ui.plate(at, Face.WELL); ui.icon(Glyphs.of(g), at.cx, at.t + at.h * 0.36f, 20f, Ink.DIM)
                ui.gear(at.cx - 11, at.b - 11, 6f); ui.say("${g.gears}", at.cx + 9, at.b - 11, 12f, Ink.SOFT)
                ui.tap(g.title, at) { m.say("${g.title}: ${g.gears} golden gears, you have ${career.totalGears}") }
            }
        }

        val next = Box(split + 5, gadgets.b + 10, all.r, all.b)
        ui.plate(next, Face.CARD)
        ui.left("Next up", next.l + 12, next.t + 16, 16f)
        val place = (0 until Jobs.PLACES).maxBy { career.jobs.done(it).toFloat() / career.jobs.at(it).target }
        val button = Box(next.l + 9, next.b - 43, next.r - 9, next.b - 9)
        job(ui, career.jobs, place, Box(next.l + 9, next.t + 30, next.r - 9, button.t - 9))
        val track = career.newestOpen
        ui.button("Next track", button, Face.MAIN, Glyphs.PLAY, Worlds.name(track), 16f) { m.host.drive(track) }
    }
}

/** One job with how far along it is. */
internal fun job(ui: Ui, jobs: Jobs, place: Int, at: Box) {
    val job = jobs.at(place); val got = jobs.done(place)
    ui.plate(at, Face.WELL)
    ui.right("${job.reward}", at.r - 10, at.t + at.h * 0.28f, 14f, Ink.GOLD)
    val reward = ui.wide("${job.reward}", 14f)
    ui.bolt(at.r - 19 - reward, at.t + at.h * 0.28f, 6.5f)
    ui.left(job.text, at.l + 10, at.t + at.h * 0.28f, 14f, fit = at.w - 46 - reward)
    ui.bar(at.l + 10, at.t + at.h * 0.55f, at.w - 20, got.toFloat() / job.target)
    ui.left("$got of ${job.target}", at.l + 10, at.t + at.h * 0.8f, 11.5f, Ink.SOFT, soft = true)
}

/** Spend bolts on upgrades. */
internal class PartsPage(private val m: Menu) {
    private val ui = m.ui; private val garage = m.garage
    private val rows = (Part.entries.size + 1) / 2

    fun draw() {
        val low = Box(m.content.l, m.content.b - 38, m.content.r, m.content.b)
        val all = Box(low.l, m.content.t, low.r, low.t - 8)
        rebuild(low)
        for (p in Part.entries) part(p, all.cell(p.ordinal / rows, 2, p.ordinal % rows, rows, 7f))
    }

    /** What to do once everything is bought. */
    private fun rebuild(at: Box) {
        val rebuild = m.career.rebuild
        ui.plate(at, Face.WELL)
        ui.icon(Glyphs.AGAIN, at.l + 22, at.cy, 21f, Metal.HOT)
        ui.left("Rebuild", at.l + 42, at.cy, 16f)
        val go = Box(at.r - 96, at.t + 5, at.r - 6, at.b - 5); val x = at.l + 52 + ui.wide("Rebuild", 16f)
        ui.left("Finish every part, then trade them in for a power you keep", x, at.t + at.h * 0.32f, 12f, Ink.SOFT, fit = go.l - x - 12, soft = true)
        ui.bar(x, at.t + at.h * 0.72f, go.l - x - 12, rebuild.fullParts.toFloat() / Part.entries.size, Metal.HOT)
        ui.button("Rebuild", go, if (rebuild.ready) Face.MAIN else Face.CARD, label = if (rebuild.ready) "Ready!" else "${rebuild.fullParts} of ${Part.entries.size}", size = 15f) { m.go(Page.REBUILD) }
    }

    private fun part(p: Part, at: Box) {
        val level = garage.level(p); val price = garage.price(p); val can = garage.canBuy(p)
        ui.plate(at, Face.CARD)
        ui.icon(Glyphs.of(p), at.l + 22, at.cy, 28f, Ink.GOLD)
        val buy = Box(at.r - 66, at.t + 7, at.r - 7, at.b - 7)
        val prize = Wardrobe.of(p); val won = garage.wasFull(p)
        val badge = Box(buy.l - 39, at.cy - 16, buy.l - 7, at.cy + 16)
        val x = at.l + 44; val room = badge.l - 6 - x
        ui.left(p.title, x, at.t + at.h * 0.25f, 17f, fit = room)
        ui.left(p.hint, x, at.t + at.h * 0.52f, 11.5f, Ink.SOFT, fit = room, soft = true)
        val step = minOf(room / p.levels, 11f)
        for (i in 0 until p.levels) { ui.dot(x + (i + 0.5f) * step, at.b - at.h * 0.2f, step * 0.43f, Metal.SOOT); if (i < level) ui.dot(x + (i + 0.5f) * step, at.b - at.h * 0.2f, step * 0.31f, Ink.GOLD) }
        if (price == null) { ui.plate(buy, Face.WELL); ui.say("Max", buy.cx, buy.cy, 16f, Metal.GREEN) } else {
            ui.plate(buy, if (can) Face.MAIN else Face.WELL)
            ui.bolt(buy.cx, buy.t + buy.h * 0.3f, 7f)
            ui.say(count(price), buy.cx, buy.t + buy.h * 0.7f, 16f, if (can) Ink.DARK else Ink.DIM, fit = buy.w - 8)
        }
        ui.tap(p.title, at) {
            if (garage.buy(p)) { m.fitted(); if (garage.price(p) == null) m.say("New ${prize.slot.title.lowercase()}: ${prize.title}!") }
            else m.say(if (price == null) "${p.title} is finished" else "That takes ${count(price)} bolts")
        }
        // What the last level brings, on top of the upgrade itself.
        ui.plate(badge, Face.WELL)
        ui.icon(Glyphs.of(prize.slot), badge.cx, badge.cy, 18f, if (won) Metal.GREEN else Ink.DIM)
        ui.tap("${p.title} prize", badge) { m.go(Page.STYLE); m.state.slot = prize.slot; m.state.trying = prize }
    }
}

/** Dress the machine up. Anything can be tried on; what is earned or bought stays on. */
internal class StylePage(private val m: Menu) {
    private val ui = m.ui; private val career = m.career; private val wardrobe = career.wardrobe

    fun draw() {
        val all = m.content; val state = m.state
        wardrobe.look(state.slot)
        val worn = wardrobe.look
        val trying = state.trying ?: worn.at(state.slot)
        val look = worn.with(trying)
        val split = all.l + all.w * 0.36f

        val show = Box(all.l, all.t, split - 5, all.b)
        ui.plate(show, Face.CARD)
        ui.left(trying.title, show.l + 13, show.t + 21, 22f, Ink.TITLE, fit = show.w - 26)
        val owns = wardrobe.owns(trying)
        ui.lines(if (!owns) m.words(trying.need) else if (worn.at(trying.slot) == trying) "On your machine now" else "Yours", show.l + 13, show.t + 43, show.w - 26, 13f)
        val size = minOf(show.w / 5.1f, (show.h - 130) / 3.2f)
        m.machine(career.ride, look, show.cx + if (trying.slot == Slot.FLAME) size * 0.75f else -4f, show.t + show.h * 0.68f, if (trying.slot == Slot.FLAME) size * 0.66f else size, lively = true, boosting = trying.slot == Slot.FLAME)
        val low = Box(show.l + 12, show.b - 46, show.r - 12, show.b - 12)
        val need = trying.need
        if (owns) {
            val owned = wardrobe.owned.size
            ui.left("Collected", low.l, low.t + 8, 13f); ui.right("$owned of ${Wardrobe.all.size}", low.r, low.t + 8, 13f, Ink.GOLD)
            ui.bar(low.l, low.t + 26, low.w, owned.toFloat() / Wardrobe.all.size, Metal.YELLOW)
        } else if (need is Need.Bolts) ui.button("Buy", low, if (wardrobe.canBuy(trying)) Face.MAIN else Face.WELL, label = "Buy for ${count(need.price)}") {
            if (wardrobe.buy(trying)) m.fitted() else m.say("That takes ${count(need.price)} bolts")
        } else {
            val (have, want) = wardrobe.progress(need)
            ui.left("$have of ${count(want)}", low.l, low.t + 8, 13f, Ink.GOLD)
            ui.bar(low.l, low.t + 26, low.w, have.toFloat() / want)
        }

        val tabs = Box(split + 5, all.t, all.r, all.t + 38)
        for (slot in Slot.entries) {
            val at = tabs.cell(slot.ordinal, Slot.entries.size, gap = 6f)
            ui.plate(at, if (slot == state.slot) Face.KEY else Face.WELL, picked = slot == state.slot)
            ui.icon(Glyphs.of(slot), at.l + 13, at.cy, 15f); ui.left(slot.title, at.l + 24, at.cy, 12.5f, fit = at.w - 29)
            if (wardrobe.hasNew(slot)) ui.dot(at.r - 6, at.t + 6, 4f, Metal.HOT)
            ui.tap(slot.title, at) { state.slot = slot; state.trying = null }
        }
        val grid = Box(split + 5, tabs.b + 9, all.r, all.b)
        Wardrobe.of(state.slot).forEachIndexed { i, wear -> item(wear, grid.cell(i % 5, 5, i / 5, 3, 8f), wear == trying, worn.at(state.slot) == wear) }
    }

    private fun item(wear: Wear, at: Box, picked: Boolean, worn: Boolean) {
        val owns = wardrobe.owns(wear)
        ui.plate(at, if (owns) Face.KEY else Face.WELL, picked = picked)
        val y = at.t + at.h * 0.32f
        m.swatch(wear, at.cx, y, at.h * 0.4f)
        if (worn) { ui.dot(at.r - 11, at.t + 11, 8f, Metal.SOOT); ui.icon(Glyphs.TICK, at.r - 11, at.t + 11, 11f, Metal.GREEN) }
        ui.say(wear.title, at.cx, at.t + at.h * 0.64f, 12.5f, if (owns) Ink.WHITE else Ink.SOFT, fit = at.w - 8)
        if (!owns) price(wear.need, at.cx, at.t + at.h * 0.84f, at.w - 10)
        ui.tap(wear.title, at) { m.state.trying = wear; if (owns) { wardrobe.wear(wear); m.fitted() } }
    }

    /** What a locked item asks for, as an icon and a number or a word. */
    private fun price(need: Need, x: Float, y: Float, fit: Float) {
        val s = when (need) {
            Need.Nothing -> ""
            is Need.Bolts -> count(need.price); is Need.Gears -> "${need.count}"; is Need.Stars -> "${need.count}"; is Need.Crowns -> "${need.count}"
            is Need.Metres -> "${count(need.count)} m"; is Need.Full -> need.part.title; is Need.Boss -> "Boss ${need.world + 1}"
            is Need.Tier -> "Tier ${need.count}"; is Need.Days -> if (need.count == 1) "1 day" else "${need.count} days"; is Need.Weeks -> if (need.count == 1) "1 week" else "${need.count} weeks"; is Need.Rank -> "Rebuild ${need.count}"
        }
        val half = minOf(ui.wide(s, 11.5f), fit - 16) / 2
        val at = x - half - 2
        when (need) {
            is Need.Bolts -> ui.bolt(at, y, 5.5f); is Need.Gears -> ui.gear(at, y, 5.5f); is Need.Stars -> ui.star(at, y, 5.5f)
            is Need.Crowns -> ui.icon(Glyphs.CROWN, at, y, 11f, Metal.HOT); is Need.Metres -> ui.icon(Glyphs.LOOP, at, y, 11f, Ink.GOLD)
            is Need.Full -> ui.icon(Glyphs.of(need.part), at, y, 11f, Ink.GOLD); is Need.Boss -> ui.icon(Glyphs.SKULL, at, y, 11f, Metal.HOT); Need.Nothing -> {}
            is Need.Tier -> ui.icon(Glyphs.FLAG, at, y, 11f, Ink.GOLD); is Need.Days -> ui.icon(Glyphs.CLOCK, at, y, 11f, Ink.GOLD); is Need.Weeks -> ui.icon(Glyphs.CALENDAR, at, y, 11f, Ink.GOLD); is Need.Rank -> ui.icon(Glyphs.AGAIN, at, y, 11f, Metal.HOT)
        }
        ui.say(s, x + 7, y, 11.5f, Ink.GOLD, fit = fit - 16)
    }
}

/** Jobs, and what every other collection leads to next. */
internal class GoalsPage(private val m: Menu) {
    private val ui = m.ui; private val career = m.career

    /** The first thing after [have] that some amount opens, and how much that takes. */
    private fun next(have: Int, vararg lists: List<Pair<String, Int>>) = lists.flatMap { it }.filter { it.second > have }.minByOrNull { it.second }
    private inline fun <reified N : Need> wear(amount: (N) -> Int) = Wardrobe.all.mapNotNull { w -> (w.need as? N)?.let { "${w.title} ${w.slot.title.lowercase()}" to amount(it) } }

    fun draw() {
        val all = m.content
        val split = all.l + all.w * 0.44f
        val board = Box(all.l, all.t, split - 5, all.b)
        ui.plate(board, Face.CARD)
        ui.left("Jobs", board.l + 13, board.t + 19, 20f)
        ui.right("Any run counts", board.r - 13, board.t + 20, 12f, Ink.SOFT, soft = true)
        val list = Box(board.l + 10, board.t + 38, board.r - 10, board.b - 10)
        for (i in 0 until Jobs.PLACES) job(ui, career.jobs, i, list.cell(0, 1, i, Jobs.PLACES, 9f))

        val grid = Box(split + 5, all.t, all.r, all.b)
        val stars = career.totalStars; val gears = career.totalGears; val crowns = career.totalCrowns; val far = career.farthest
        goal(grid, 0, "Stars", "$stars", stars, next(stars, Ride.entries.map { it.title to it.stars }, wear<Need.Stars> { it.count })) { x, y -> ui.star(x, y, 12f) }
        goal(grid, 1, "Golden gears", "$gears", gears, next(gears, Gadget.entries.map { "${it.title} gadget" to it.gears }, wear<Need.Gears> { it.count })) { x, y -> ui.gear(x, y, 12f) }
        goal(grid, 2, "Overdrive", "$crowns", crowns, next(crowns, Ride.entries.map { it.title to it.crowns }, wear<Need.Crowns> { it.count })) { x, y -> ui.icon(Glyphs.CROWN, x, y, 26f, Metal.HOT) }
        goal(grid, 3, "Endless", "${count(far)} m", far, next(far, wear<Need.Metres> { it.count })) { x, y -> ui.icon(Glyphs.LOOP, x, y, 28f, Ink.GOLD) }
        val bosses = (0 until Worlds.all.size).count { career.wardrobe.progress(Need.Boss(it)).first > 0 }
        goal(grid, 4, "Bosses", "$bosses", bosses, Wardrobe.all.mapNotNull { w -> (w.need as? Need.Boss)?.takeIf { it.world == bosses }?.let { "${w.title} ${w.slot.title.lowercase()}" to bosses + 1 } }.firstOrNull()) { x, y -> ui.icon(Glyphs.SKULL, x, y, 26f, Ink.WHITE) }
        val tier = career.scrap.won; val days = career.challenges.won(weekly = false); val weeks = career.challenges.won(weekly = true); val rank = career.rebuild.rank
        goal(grid, 6, "Scrap run", if (tier == 0) "0" else "Tier $tier", tier, next(tier, wear<Need.Tier> { it.count })) { x, y -> ui.icon(Glyphs.FLAG, x, y, 24f, Ink.GOLD) }
        goal(grid, 7, "Daily runs", "$days", days, next(days, wear<Need.Days> { it.count })) { x, y -> ui.icon(Glyphs.CLOCK, x, y, 24f, Ink.GOLD) }
        goal(grid, 8, "Weekly runs", "$weeks", weeks, next(weeks, wear<Need.Weeks> { it.count })) { x, y -> ui.icon(Glyphs.CALENDAR, x, y, 24f, Ink.GOLD) }
        goal(grid, 9, "Rebuilds", "$rank", rank, next(rank, wear<Need.Rank> { it.count })) { x, y -> ui.icon(Glyphs.AGAIN, x, y, 24f, Metal.HOT) }
        val full = Part.entries.count(m.garage::wasFull)
        val part = Part.entries.firstOrNull { !m.garage.wasFull(it) }
        goal(grid, 5, "Full parts", "$full", full, part?.let { Wardrobe.of(it) }?.let { "${it.title} ${it.slot.title.lowercase()}" to full + 1 }) { x, y -> ui.icon(Glyphs.SPANNER, x, y, 26f, Ink.GOLD) }
    }

    private fun goal(grid: Box, i: Int, name: String, amount: String, have: Int, next: Pair<String, Int>?, mark: (Float, Float) -> Unit) {
        val at = grid.cell(i % 2, 2, i / 2, 5, 7f)
        ui.plate(at, Face.CARD)
        mark(at.l + 23, at.cy)
        val x = at.l + 44; val wide = at.r - 12 - x
        ui.right(amount, at.r - 12, at.t + at.h * 0.23f, 15f, Ink.GOLD)
        ui.left(name, x, at.t + at.h * 0.23f, 15f, fit = wide - ui.wide(amount, 15f) - 8)
        ui.bar(x, at.t + at.h * 0.5f, wide, if (next == null) 1f else have.toFloat() / next.second)
        ui.left(if (next == null) "Everything found!" else "${next.first} at ${count(next.second)}", x, at.t + at.h * 0.79f, 11.5f, Ink.SOFT, fit = wide, soft = true)
    }
}
