package io.github.realmrlogan.jawbreaker.menu

import io.github.realmrlogan.jawbreaker.art.Glyph
import io.github.realmrlogan.jawbreaker.art.Glyphs
import io.github.realmrlogan.jawbreaker.art.Metal
import io.github.realmrlogan.jawbreaker.art.Scenery
import io.github.realmrlogan.jawbreaker.art.fade
import io.github.realmrlogan.jawbreaker.garage.Career
import io.github.realmrlogan.jawbreaker.garage.Challenge
import io.github.realmrlogan.jawbreaker.garage.ENDLESS
import io.github.realmrlogan.jawbreaker.garage.ScrapRun
import io.github.realmrlogan.jawbreaker.run.Goal
import io.github.realmrlogan.jawbreaker.run.Theme
import io.github.realmrlogan.jawbreaker.run.Track
import io.github.realmrlogan.jawbreaker.run.Worlds

/** Every way to drive, one card each. */
internal class DrivePage(private val m: Menu) {
    private val ui = m.ui; private val career = m.career
    private var scenery: Pair<Int, Scenery>? = null

    fun draw() {
        val all = m.content
        val split = all.l + all.w * 0.38f
        val track = career.newestOpen; val world = Worlds.world(track)
        val worlds = Box(all.l, all.t, split - 5, all.b)
        ui.plate(worlds, Face.CARD)
        val view = Box(worlds.l + 6, worlds.t + 6, worlds.r - 6, worlds.t + worlds.h * 0.42f)
        val c = ui.c; val s = ui.scale
        val land = scenery?.takeIf { it.first == world }?.second ?: Scenery((view.w * s).toInt(), (view.h * s).toInt(), Theme.entries[world]).also { scenery = world to it }
        c.save(); c.clipRect(view.l, view.t, view.r, view.b); c.translate(view.l, view.t); c.scale(1 / s, 1 / s)
        land.drawBackdrop(c, m.time * 0.8f, view.h * s / 11.5f)
        c.restore()
        m.machine(career.ride, career.wardrobe.look, view.cx, view.b - 6, view.h / 4.4f, lively = true)

        ui.left("Worlds", worlds.l + 14, view.b + 22, 23f, Ink.TITLE)
        ui.lines("Eight worlds with 16 tracks each, and a boss in every one", worlds.l + 14, view.b + 44, worlds.w - 28, 13f)
        val low = Box(worlds.l + 11, worlds.b - 49, worlds.r - 11, worlds.b - 11)
        val crowns = Box(low.l, low.t - 62, low.r, low.t - 30)
        ui.button("Overdrive", crowns, if (career.overdriveOpen) Face.HOT else Face.WELL, if (career.overdriveOpen) Glyphs.CROWN else Glyphs.LOCK,
            if (career.overdriveOpen) "Overdrive, ${career.totalCrowns} of ${Worlds.size}" else "Overdrive", 14f) {
            if (career.overdriveOpen) { m.state.world = 0; m.state.overdrive = true; m.go(Page.WORLD) } else m.say("Beat ${Worlds.name(Career.OVERDRIVE_AFTER)} to open Overdrive")
        }
        ui.left("Next: ${Worlds.all[world].title}, ${Worlds.name(track)}", worlds.l + 14, low.t - 14, 12.5f, Ink.GOLD, fit = worlds.w - 28)
        ui.button("Go", low.cell(0, 2), Face.MAIN, Glyphs.PLAY, size = 20f) { m.host.drive(track) }
        ui.button("Map", low.cell(1, 2), glyph = Glyphs.MAP, size = 18f) { m.state.world = world; m.state.overdrive = false; m.go(Page.WORLD) }

        val grid = Box(split + 5, all.t, all.r, all.b)
        val scrap = career.scrap.run
        card(grid.cell(0, 2, 0, 2, 9f), "Scrap run", Glyphs.FLAG, "Start with a bare machine and build a new one on the way. No two runs are alike",
            if (scrap != null) "Stop ${scrap.stop + 1} of ${ScrapRun.STOPS}" else "Tier ${career.scrap.open} is open", true) { m.go(Page.SCRAP) }
        challenge(grid.cell(1, 2, 0, 2, 9f), career.challenges.day, Glyphs.CLOCK, "New one tomorrow")
        challenge(grid.cell(0, 2, 1, 2, 9f), career.challenges.week, Glyphs.CALENDAR, career.challenges.daysLeft.let { if (it == 1) "Last day" else "$it days left" })
        card(grid.cell(1, 2, 1, 2, 9f), "Endless", Glyphs.LOOP, "One road without an end. It keeps getting harder",
            if (!career.endlessOpen) "Beat ${Worlds.name(Worlds.TRACKS - 1)} to open" else if (career.farthest == 0) "How far can you get?" else "Best: ${count(career.farthest)} m", career.endlessOpen) { m.host.drive(ENDLESS) }
    }

    private fun challenge(at: Box, c: Challenge, glyph: Glyph, time: String) {
        val won = career.challenges.isWon(c)
        card(at, c.title, glyph, c.about, if (won) "Won! $time" else "+${c.reward} bolts", true, if (won) Face.KEY else Face.HOT) { m.host.drive(c) }
    }

    private fun card(at: Box, title: String, glyph: Glyph, about: String, status: String, open: Boolean, face: Face = Face.KEY, act: () -> Unit) {
        ui.plate(at, Face.CARD)
        ui.icon(glyph, at.l + 21, at.t + 20, 21f, if (open) Ink.GOLD else Ink.DIM)
        ui.left(title, at.l + 38, at.t + 20, 17f, if (open) Ink.WHITE else Ink.DIM, fit = at.w - 46)
        ui.lines(about, at.l + 11, at.t + 42, at.w - 22, 12f)
        val go = Box(at.r - 62, at.b - 38, at.r - 9, at.b - 9)
        ui.left(status, at.l + 11, go.cy, 12.5f, Ink.GOLD, fit = go.l - at.l - 18)
        if (open) ui.button("$title go", go, face, label = "Go", size = 17f, act = act) else { ui.plate(go, Face.WELL); ui.icon(Glyphs.LOCK, go.cx, go.cy, 18f, Ink.DIM); ui.tap("$title go", go) { m.say(status) } }
    }
}

/** The 16 tracks of one world: the way to its boss, and what is behind it. */
internal class WorldPage(private val m: Menu) {
    private val ui = m.ui; private val career = m.career

    fun draw() {
        val all = m.content; val state = m.state
        val tabs = Box(all.l, all.t, all.r, all.t + 30)
        for ((i, world) in Worlds.all.withIndex()) {
            val at = tabs.cell(i, Worlds.all.size, gap = 5f); val open = career.isOpen(Worlds.number(i, 0))
            ui.plate(at, if (i == state.world) Face.KEY else Face.WELL, picked = i == state.world)
            ui.say(world.title, at.cx, at.cy, 12.5f, if (open) Ink.WHITE else Ink.DIM, fit = at.w - 8)
            ui.tap(world.title, at) { state.world = i }
        }
        val low = Box(all.l, all.b - 32, all.r, all.b)
        val grid = Box(all.l, tabs.b + 9, all.r, low.t - 10)
        for (place in 0 until Worlds.IN_WORLD) track(Worlds.number(state.world, place), place, grid.cell(place % 4, 4, place / 4, 4, 8f))

        val normal = Box(low.l, low.t, low.l + 90, low.b); val overdrive = Box(normal.r + 6, low.t, normal.r + 126, low.b)
        ui.button("Normal", normal, if (state.overdrive) Face.CARD else Face.KEY, size = 15f) { state.overdrive = false }
        ui.button("Overdrive", overdrive, if (state.overdrive) Face.HOT else if (career.overdriveOpen) Face.CARD else Face.WELL, Glyphs.CROWN, size = 15f) {
            if (career.overdriveOpen) state.overdrive = true else m.say("Beat ${Worlds.name(Career.OVERDRIVE_AFTER)} to open Overdrive")
        }
        val behind = career.isOpen(Worlds.number(state.world, Worlds.TRACKS))
        ui.left(if (state.overdrive) "Tougher hunters, and a crown for each track" else if (!behind) "Beat the boss to open the last eight" else "Behind the boss, every track asks for something else",
            overdrive.r + 14, low.cy, 12.5f, Ink.SOFT, fit = low.r - 84 - overdrive.r - 20, soft = true)
        if (state.overdrive) { ui.icon(Glyphs.CROWN, low.r - 66, low.cy, 20f, Metal.HOT); ui.right("${career.worldCrowns(state.world)}/${Worlds.IN_WORLD}", low.r - 4, low.cy, 17f) }
        else { ui.star(low.r - 68, low.cy, 9f); ui.right("${career.worldStars(state.world)}/${Worlds.IN_WORLD * 3}", low.r - 4, low.cy, 17f) }
    }

    private fun track(track: Int, place: Int, at: Box) {
        val overdrive = m.state.overdrive
        val open = if (overdrive) career.isOpenInOverdrive(track) else career.isOpen(track)
        val next = open && !overdrive && career.stars(track) == 0
        val goal = Worlds.goal(track); val boss = place == Worlds.TRACKS - 1
        ui.plate(at, if (next) Face.MAIN else if (open) Face.KEY else Face.WELL)
        val ink = if (next) Ink.DARK else if (open) Ink.WHITE else Ink.DIM
        ui.say("${place + 1}", at.l + 19, at.t + at.h * 0.3f, 19f, ink)
        ui.left(Worlds.name(track), at.l + 36, at.t + at.h * 0.3f, 14f, ink, fit = at.w - 44)
        val y = at.t + at.h * 0.72f
        ui.icon(if (boss) Glyphs.SKULL else Glyphs.of(goal), at.l + 19, y, 16f, if (open && !next) (if (boss || goal == Goal.DUEL) Metal.HOT else Ink.GOLD) else ink)
        ui.left(if (boss) "Boss" else goal.title, at.l + 36, y, 11.5f, ink, fit = if (open) at.w - 118 else at.w - 62)
        if (!open) ui.icon(Glyphs.LOCK, at.r - 16, y, 15f, Ink.DIM)
        else {
            if (overdrive) ui.icon(Glyphs.CROWN, at.r - 58, y, 19f, if (career.crown(track)) Metal.HOT else fade(Metal.SOOT, 0.6f))
            else for (k in 0 until 3) ui.star(at.r - 78 + k * 14, y, 6f, k < career.stars(track))
            for (k in 0 until Track.GEARS) ui.gear(at.r - 33 + k * 11, y, 5f, career.gears(track) shr k and 1 == 1)
        }
        ui.tap(Worlds.name(track), at) { if (open) m.host.drive(track, overdrive) else m.say(if (overdrive) "Finish it the normal way first" else if (place == Worlds.TRACKS) "Beat the boss first" else "Finish the track before it first") }
    }
}
