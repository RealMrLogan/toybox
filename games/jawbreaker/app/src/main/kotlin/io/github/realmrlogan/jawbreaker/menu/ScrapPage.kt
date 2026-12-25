package io.github.realmrlogan.jawbreaker.menu

import android.graphics.Paint
import io.github.realmrlogan.jawbreaker.art.Glyphs
import io.github.realmrlogan.jawbreaker.art.Metal
import io.github.realmrlogan.jawbreaker.garage.Find
import io.github.realmrlogan.jawbreaker.garage.Need
import io.github.realmrlogan.jawbreaker.garage.Rarity
import io.github.realmrlogan.jawbreaker.garage.Road
import io.github.realmrlogan.jawbreaker.garage.ScrapRun
import io.github.realmrlogan.jawbreaker.garage.Wardrobe
import io.github.realmrlogan.jawbreaker.run.Goal
import io.github.realmrlogan.jawbreaker.run.Worlds

/** The scrap run between its drives: choose a machine, then a part and a road before every stop. */
internal class ScrapPage(private val m: Menu) {
    private val ui = m.ui; private val scrap = m.career.scrap

    fun draw() { val run = scrap.run; if (run == null) start() else going(run) }

    private fun start() {
        val all = m.content; val state = m.state
        if (state.tier !in 1..scrap.open) state.tier = scrap.open
        val rides = ScrapRun.rides(state.seed)
        if (state.loan !in rides) state.loan = rides[0]
        ui.lines("Your garage parts stay at home. Find new ones on the way, and get past nine stops with three bosses.", all.l, all.t + 9, all.w, 13f)
        val low = Box(all.l, all.b - 62, all.r, all.b)
        val cards = Box(all.l, all.t + 26, all.r, low.t - 10)
        for ((i, ride) in rides.withIndex()) {
            val at = cards.cell(i, rides.size, gap = 10f); val picked = ride == state.loan
            ui.plate(at, if (picked) Face.KEY else Face.CARD, picked)
            m.machine(ride, m.career.wardrobe.look, at.cx - at.w * 0.03f, at.t + at.h * 0.68f, minOf(at.w / 6f, at.h / 4.6f), lively = picked, bare = true)
            ui.say(ride.title, at.cx, at.b - at.h * 0.2f, 19f, if (picked) Ink.TITLE else Ink.WHITE)
            ui.say(ride.perk, at.cx, at.b - at.h * 0.08f, 12f, Ink.SOFT, fit = at.w - 14, soft = true)
            ui.tap(ride.title, at) { state.loan = ride; m.host.clank() }
        }
        ui.plate(low, Face.CARD)
        ui.left("Tier", low.l + 14, low.cy, 18f)
        // Only the tiers near the highest open one, so that all of them stay big enough to press.
        val first = maxOf(1, minOf(scrap.open - 2, ScrapRun.TIERS - 3))
        var x = low.l + 62
        for (tier in first..first + 3) {
            val at = Box(x, low.cy - 19, x + 38, low.cy + 19); val open = tier <= scrap.open
            ui.plate(at, if (open) Face.KEY else Face.WELL, picked = tier == state.tier)
            if (open) ui.say("$tier", at.cx, at.cy, 19f) else ui.icon(Glyphs.LOCK, at.cx, at.cy, 16f, Ink.DIM)
            ui.tap("Tier $tier", at) { if (open) state.tier = tier else m.say("Win tier ${tier - 1} first") }
            x += 44
        }
        val go = Box(low.r - 128, low.t + 10, low.r - 10, low.b - 10)
        val prize = Wardrobe.all.firstOrNull { it.need == Need.Tier(state.tier) }?.takeIf { !m.career.wardrobe.owns(it) }
        val wins = "Win it for ${count(scrap.prize(state.tier))} bolts" + if (prize != null) " and the ${prize.title} ${prize.slot.title.lowercase()}" else ""
        ui.lines(if (state.tier == 1) wins else "Hunters are ${(state.tier - 1) * 33}% tougher. $wins", x + 8, low.cy - if (ui.wide(wins, 12f, soft = true) > go.l - x - 20 || state.tier > 1) 8 else 0, go.l - x - 20, 12f)
        ui.button("Start", go, Face.MAIN, Glyphs.PLAY, size = 20f) { scrap.start(state.tier, state.seed, state.loan!!); m.host.clank() }
    }

    private fun going(run: ScrapRun) {
        val all = m.content
        ui.left(when (run.stage) { ScrapRun.Stage.PICK -> "Pick a part"; ScrapRun.Stage.ROAD -> if (run.bossNext) "A boss is next" else "Pick a road"; ScrapRun.Stage.DRIVE -> "On the road" }, all.l, all.t + 11, 20f)
        steps(run, Box(all.r - 290, all.t, all.r, all.t + 24))
        val low = Box(all.l, all.b - 62, all.r, all.b)
        val cards = Box(all.l, all.t + 33, all.r, low.t - 10)
        when (run.stage) {
            ScrapRun.Stage.PICK -> run.offer.let { offer -> offer.forEachIndexed { i, find -> part(run, find, cards.cell(i, offer.size, gap = 12f)) } }
            ScrapRun.Stage.ROAD -> run.roads.let { roads -> roads.forEachIndexed { i, road -> road(road, middle(cards, i, roads.size), "Road ${i + 1}") { scrap.take(i); m.host.driveScrap() } } }
            ScrapRun.Stage.DRIVE -> road(run.taken, middle(cards, 0, 1), "Drive on", m.host::driveScrap)
        }
        foot(run, low)
    }

    /** The cards keep their size when there are fewer than three. */
    private fun middle(cards: Box, i: Int, of: Int) = cards.cell(i + if (of == 1) 1 else 0, 3, gap = 12f)

    /** Nine dots, with a skull for every boss. */
    private fun steps(run: ScrapRun, at: Box) {
        val tier = Box(at.r - 52, at.t, at.r, at.b)
        ui.plate(tier, Face.WELL); ui.say("Tier ${run.tier}", tier.cx, tier.cy, 13f, fit = tier.w - 8)
        val step = (tier.l - 8 - at.l) / ScrapRun.STOPS
        for (i in 0 until ScrapRun.STOPS) {
            val x = at.l + step * (i + 0.5f); val color = if (i < run.stop) Metal.GREEN else if (i == run.stop) Ink.GOLD else Ink.DIM
            if (i > 0) ui.rect(Box(x - step + 9, at.cy - 1, x - 9, at.cy + 1), Ink.DIM)
            if (ScrapRun.isBoss(i)) ui.icon(Glyphs.SKULL, x, at.cy, 19f, if (i < run.stop) Metal.GREEN else if (i == run.stop) Ink.GOLD else Metal.HOT) else { ui.dot(x, at.cy, 7f, Metal.SOOT); ui.dot(x, at.cy, 5f, color) }
        }
    }

    private fun tint(rarity: Rarity) = when (rarity) { Rarity.COMMON -> Ink.WHITE; Rarity.RARE -> 0xFF8FD8FF.toInt(); Rarity.EPIC -> Ink.TITLE }

    private fun part(run: ScrapRun, find: Find, at: Box) {
        val color = tint(find.rarity)
        ui.plate(at, Face.KEY)
        ui.rect(Box(at.l + 6, at.t + 5, at.r - 6, at.t + 9), color, 2f)
        ui.icon(Glyphs.of(find.part), at.cx, at.t + at.h * 0.27f, minOf(at.h * 0.3f, 56f), color)
        ui.say(find.title, at.cx, at.t + at.h * 0.53f, 20f, fit = at.w - 16)
        ui.lines(find.about, at.cx, at.t + at.h * 0.66f, at.w - 28, 13.5f, align = Paint.Align.CENTER)
        val have = run.finds.count { it == find }
        ui.say(if (have > 0) "${find.rarity.title}, you have $have" else find.rarity.title, at.cx, at.b - 14, 12.5f, color)
        ui.tap(find.title, at) { scrap.pick(find); m.fitted() }
    }

    private fun road(road: Road, at: Box, name: String, act: () -> Unit) {
        val hot = road.kind == Road.Kind.ROUGH || road.boss != null
        val color = if (hot) Metal.HOT else if (road.kind == Road.Kind.YARD) Metal.GREEN else Ink.WHITE
        val place = Worlds.all[road.theme.ordinal]
        ui.plate(at, Face.KEY)
        ui.icon(if (road.boss != null) Glyphs.SKULL else if (road.kind == Road.Kind.YARD) Glyphs.SPANNER else Glyphs.of(road.goal), at.cx, at.t + at.h * 0.2f, minOf(at.h * 0.26f, 48f), color)
        ui.say(if (road.boss != null) place.names.last() else road.kind.title, at.cx, at.t + at.h * 0.43f, 19f, fit = at.w - 16)
        val about = if (road.boss != null) "It waits in the ${place.title}" else "${if (road.goal == Goal.FINISH) "Reach the end" else road.goal.title}, ${place.title}"
        ui.lines(about, at.cx, at.t + at.h * 0.56f, at.w - 24, 13f, align = Paint.Align.CENTER)
        val go = Box(at.l + 12, at.b - 42, at.r - 12, at.b - 10)
        ui.lines(road.kind.gives, at.cx, go.t - 24, at.w - 20, 12.5f, if (hot) Ink.GOLD else color, Paint.Align.CENTER)
        ui.button("$name go", go, if (road.boss != null) Face.HOT else Face.MAIN, Glyphs.PLAY, "Go", 18f, act)
        ui.tap(name, at, act)
    }

    /** The machine as it is now, and what was found so far. */
    private fun foot(run: ScrapRun, at: Box) {
        ui.plate(at, Face.CARD)
        m.machine(run.ride, m.career.wardrobe.look, at.l + 46, at.b - 8, 12.5f, scrap = run)
        val quit = Box(at.r - 92, at.t + 14, at.r - 10, at.b - 14)
        val armour = run.spec.armour
        ui.icon(Glyphs.of(io.github.realmrlogan.jawbreaker.garage.Part.ARMOUR), at.l + 98, at.t + 17, 15f, Metal.GREEN)
        ui.bar(at.l + 110, at.t + 17, 130f, run.share, if (run.share < 0.35f) Metal.HOT else Metal.GREEN)
        ui.left("${(armour * run.share).toInt()} of ${armour.toInt()}", at.l + 248, at.t + 17, 12f)
        val found = run.finds.groupingBy { it }.eachCount().entries.toList()
        if (found.isEmpty()) ui.left("No parts yet", at.l + 92, at.b - 19, 12.5f, Ink.SOFT, soft = true)
        val step = minOf(34f, (quit.l - at.l - 104) / maxOf(1, found.size))
        found.forEachIndexed { i, (find, n) ->
            val box = Box(at.l + 90 + i * step, at.b - 33, at.l + 90 + i * step + step - 4, at.b - 7)
            ui.plate(box, Face.WELL); ui.icon(Glyphs.of(find.part), box.cx - if (n > 1) 5 else 0, box.cy, 15f, tint(find.rarity))
            if (n > 1) ui.say("$n", box.r - 7, box.cy + 5, 10.5f)
            ui.tap("Found ${find.title}", box) { m.say("${find.title}: ${find.about.replaceFirstChar(Char::lowercase)}") }
        }
        val sure = m.state.quitting
        ui.button("Give up", quit, if (sure) Face.HOT else Face.CARD, label = if (sure) "Sure?" else "Give up", size = 14f) { if (sure) { scrap.giveUp(); m.go(Page.DRIVE) } else m.state.quitting = true }
    }
}
