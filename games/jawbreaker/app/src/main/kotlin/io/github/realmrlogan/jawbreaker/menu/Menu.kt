package io.github.realmrlogan.jawbreaker.menu

import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Shader
import io.github.realmrlogan.jawbreaker.art.Glyph
import io.github.realmrlogan.jawbreaker.art.Glyphs
import io.github.realmrlogan.jawbreaker.art.MachineArt
import io.github.realmrlogan.jawbreaker.art.Metal
import io.github.realmrlogan.jawbreaker.art.Sample
import io.github.realmrlogan.jawbreaker.art.fade
import io.github.realmrlogan.jawbreaker.art.line
import io.github.realmrlogan.jawbreaker.art.shaded
import io.github.realmrlogan.jawbreaker.garage.Career
import io.github.realmrlogan.jawbreaker.garage.Challenge
import io.github.realmrlogan.jawbreaker.garage.Garage
import io.github.realmrlogan.jawbreaker.garage.Keepsake
import io.github.realmrlogan.jawbreaker.garage.Look
import io.github.realmrlogan.jawbreaker.garage.Need
import io.github.realmrlogan.jawbreaker.garage.Ride
import io.github.realmrlogan.jawbreaker.garage.ScrapRun
import io.github.realmrlogan.jawbreaker.garage.Slot
import io.github.realmrlogan.jawbreaker.garage.Wear
import io.github.realmrlogan.jawbreaker.run.Worlds
import io.github.realmrlogan.jawbreaker.run.specOf
import kotlin.math.abs
import kotlin.math.sin
import kotlin.random.Random

/** The menu screens. Each belongs under one of the buttons on the rail. */
enum class Page(val title: String, val rail: Tab, val up: Page?) {
    DRIVE("Drive", Tab.DRIVE, null),
    WORLD("World", Tab.DRIVE, DRIVE),
    GARAGE("Garage", Tab.GARAGE, null),
    SCRAP("Scrap run", Tab.DRIVE, DRIVE),
    PARTS("Parts", Tab.PARTS, null),
    REBUILD("Rebuild", Tab.PARTS, PARTS),
    STYLE("Style", Tab.STYLE, null),
    GOALS("Goals", Tab.GOALS, null),
}

/** The buttons down the left side, the same on every screen. */
enum class Tab(val title: String) { DRIVE("Drive"), GARAGE("Garage"), PARTS("Parts"), STYLE("Style"), GOALS("Goals") }

/** What the menu asks of whoever shows it. */
interface MenuHost {
    fun drive(track: Int, overdrive: Boolean = false)
    /** The next stop of the scrap run that is going on. */
    fun driveScrap()
    fun drive(challenge: Challenge)
    fun exit()
    fun soundOn(): Boolean
    fun toggleSound()
    /** Something was bought or fitted. */
    fun clank()
}

/** Where the player is in the menus. Outlives a change of the screen's size. */
class MenuState {
    var page = Page.GARAGE
    var world = -1
    var overdrive = false
    var slot = Slot.PAINT
    /** What is being tried on, owned or not. */
    var trying: Wear? = null
    // For the scrap run that is about to start: which machines are on offer, and what was picked.
    var seed = Random.nextInt()
    var tier = 0
    var loan: Ride? = null
    var keepsake: Keepsake? = null
    /** Something that can't be undone was tapped once. */
    var quitting = false
}

/** Draws the page the player is on, inside the frame that they all share, and takes the touches. Knows nothing about views. */
class Menu(internal val garage: Garage, internal val career: Career, private val pixelsW: Int, private val pixelsH: Int, val state: MenuState, internal val host: MenuHost) {
    val ui = Ui(pixelsW, pixelsH)
    internal var time = 0f; private set
    /** Runs down from 1 after something was fitted, while the machine snaps its jaw. */
    private var chomp = 0f
    private var note = ""; private var noteLeft = 0f

    internal val content = Box(RAIL + 12, 56f, ui.w - 12, ui.h - 12)
    private val wall = shaded().apply { shader = LinearGradient(0f, 0f, 0f, ui.h, 0xFF3A4048.toInt(), 0xFF1A1D21.toInt(), Shader.TileMode.CLAMP) }
    private val seam = line(fade(Metal.SOOT, 0.6f), 1.6f)
    private val drive = DrivePage(this); private val world = WorldPage(this); private val workshop = GaragePage(this)
    private val parts = PartsPage(this); private val style = StylePage(this); private val goals = GoalsPage(this)
    private val scrap = ScrapPage(this); private val rebuild = RebuildPage(this)

    /** Shows [message] for a while, for something that can't be done yet. */
    fun say(message: String) { note = message; noteLeft = 3f }
    fun go(page: Page) {
        if (page == Page.WORLD && state.world < 0) state.world = Worlds.world(career.newestOpen)
        if (page == Page.SCRAP && career.scrap.run == null) { state.seed = Random.nextInt(); state.tier = 0 }
        state.page = page; noteLeft = 0f; state.trying = null; state.quitting = false
    }

    /** Goes up one screen. False when there is nothing above this one. */
    fun back(): Boolean { go(state.page.up ?: return false); return true }

    /** Something about the machine changed: it shows it off. */
    fun fitted() { chomp = 1f; host.clank() }
    fun touch(x: Float, y: Float) = ui.touch(x, y)

    fun draw(c: Canvas, dt: Float) {
        time += dt; chomp = maxOf(0f, chomp - dt * 1.6f); noteLeft = maxOf(0f, noteLeft - dt)
        ui.begin(c)
        c.drawRect(0f, 0f, ui.w, ui.h, wall)
        var x = RAIL + 118; while (x < ui.w) { c.drawLine(x, 0f, x, ui.h, seam); x += 118 }
        rail()
        top()
        when (state.page) {
            Page.DRIVE -> drive.draw(); Page.WORLD -> world.draw(); Page.GARAGE -> workshop.draw()
            Page.PARTS -> parts.draw(); Page.STYLE -> style.draw(); Page.GOALS -> goals.draw()
            Page.SCRAP -> scrap.draw(); Page.REBUILD -> rebuild.draw()
        }
        if (noteLeft > 0f) {
            val half = ui.wide(note, 15f) / 2 + 16
            val mid = content.cx.coerceIn(half + 4, ui.w - half - 4)
            ui.plate(Box(mid - half, ui.h - 48, mid + half, ui.h - 18), Face.WELL, picked = true)
            ui.say(note, mid, ui.h - 33, 15f)
        }
        ui.end()
    }

    private fun rail() {
        ui.rect(Box(0f, 0f, RAIL, ui.h), 0xFF1B1F24.toInt())
        val all = Box(8f, 8f, RAIL - 8, ui.h - 46)
        for (tab in Tab.entries) {
            val at = all.cell(0, 1, tab.ordinal, Tab.entries.size, 7f)
            val here = state.page.rail == tab
            ui.tile(tab.title, at, when (tab) { Tab.DRIVE -> Glyphs.PLAY; Tab.GARAGE -> Glyphs.HOME; Tab.PARTS -> Glyphs.SPANNER; Tab.STYLE -> Glyphs.DROP; Tab.GOALS -> Glyphs.JOBS },
                if (tab == Tab.DRIVE) Face.MAIN else if (here) Face.KEY else Face.CARD, picked = here) { go(Page.entries.first { it.rail == tab }) }
            if (tab == Tab.STYLE && Slot.entries.any(career.wardrobe::hasNew)) ui.dot(at.r - 8, at.t + 8, 4.5f, Metal.HOT)
        }
        val low = Box(8f, ui.h - 38, RAIL - 8, ui.h - 10)
        small("Sound", low.cell(0, 2, gap = 6f), if (host.soundOn()) Glyphs.SOUND else Glyphs.SILENT, host::toggleSound)
        small("Exit", low.cell(1, 2, gap = 6f), Glyphs.EXIT, host::exit)
    }
    private fun small(name: String, at: Box, glyph: Glyph, act: () -> Unit) { ui.plate(at, Face.WELL); ui.icon(glyph, at.cx, at.cy, 17f); ui.tap(name, at, act) }

    private fun top() {
        var x = content.l
        if (state.page.up != null) {
            val at = Box(x, 12f, x + 36, 44f)
            ui.plate(at, Face.KEY); ui.icon(Glyphs.BACK, at.cx, at.cy, 20f); ui.tap("Back", at) { back() }
            x += 46
        }
        var r = ui.w - 12
        r = ui.chip(r, 28f, count(garage.bolts)) { cx, cy -> ui.bolt(cx, cy, 9f) } - 8
        r = ui.chip(r, 28f, "${career.totalGears}") { cx, cy -> ui.gear(cx, cy, 9f) } - 8
        r = ui.chip(r, 28f, "${career.totalStars}") { cx, cy -> ui.star(cx, cy, 9f) } - 8
        ui.left(if (state.page == Page.WORLD) Worlds.all[state.world].title else state.page.title, x, 29f, 30f, Ink.TITLE, fit = r - x)
    }

    // One picture for each machine as it is now; they are only painted again when something about them changes.
    private val machines = HashMap<Int, Pair<Any, MachineArt>>()

    /** Draws [ride] in [look] standing at [x], [floor], with [size] units to a metre: as it is in the garage, [bare], or as it is on a [scrap] run. */
    internal fun machine(ride: Ride, look: Look, x: Float, floor: Float, size: Float, lively: Boolean = false, boosting: Boolean = false, bare: Boolean = false, scrap: ScrapRun? = null) {
        val levels = if (bare) emptyMap() else scrap?.levels ?: garage.levels()
        val spec = if (bare) specOf(ride.kind) else scrap?.spec ?: garage.playerSpec(ride.kind)
        val made = listOf(levels, look, size); val key = ride.ordinal * 2 + if (bare || scrap != null) 1 else 0
        val art = machines[key]?.takeIf { it.first == made }?.second
            ?: MachineArt(ride.kind, spec, levels, look, size * ui.scale).also { machines[key] = made to it }
        val c = ui.c
        c.save(); c.translate(x, floor - (0.55f + spec.wheelR) * size); c.scale(size, size)
        val yawn = maxOf(0f, sin(time * 1.3f)) * 0.6f + 0.15f
        art.draw(c, if (!lively) 0.25f else if (chomp > 0f) abs(sin(chomp * 9)) else yawn, if (boosting) time * 9 else 0f, 0f, 0f, 1f, 0f, if (lively) time else 0f, boosting, boosting)
        c.restore()
    }

    internal val samples = HashMap<Wear, Sample>()

    /** What a [need] asks for, in a few words. */
    internal fun words(need: Need): String = when (need) {
        Need.Nothing -> "Yours from the start"
        is Need.Bolts -> "${count(need.price)} bolts"
        is Need.Gears -> "${need.count} golden gears"
        is Need.Stars -> "${need.count} stars"
        is Need.Crowns -> "${need.count} Overdrive crowns"
        is Need.Metres -> "${count(need.count)} m on the endless road"
        is Need.Full -> "Fit every ${need.part.title.lowercase()} upgrade"
        is Need.Tier -> "Win tier ${need.count} of the scrap run"
        is Need.Days -> if (need.count == 1) "Win a daily run" else "Win ${need.count} daily runs"
        is Need.Weeks -> if (need.count == 1) "Win a weekly run" else "Win ${need.count} weekly runs"
        is Need.Rank -> if (need.count == 1) "Rebuild your machine" else "Rebuild your machine ${need.count} times"
        is Need.Boss -> "Beat ${Worlds.name(Worlds.number(need.world, Worlds.TRACKS - 1))}"
    }

    companion object { const val RAIL = 72f }
}

/** A small sample of [wear], [size] units high. */
internal fun Menu.swatch(wear: Wear, x: Float, y: Float, size: Float) {
    val c = ui.c
    c.save(); c.translate(x, y); c.scale(size, size)
    samples.getOrPut(wear) { Sample(wear, size * ui.scale) }.draw(c)
    c.restore()
}
