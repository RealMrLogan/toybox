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
import io.github.realmrlogan.jawbreaker.garage.Garage
import io.github.realmrlogan.jawbreaker.garage.Look
import io.github.realmrlogan.jawbreaker.garage.Need
import io.github.realmrlogan.jawbreaker.garage.Ride
import io.github.realmrlogan.jawbreaker.garage.Slot
import io.github.realmrlogan.jawbreaker.garage.Wear
import io.github.realmrlogan.jawbreaker.run.Worlds
import kotlin.math.abs
import kotlin.math.sin

/** The menu screens. Each belongs under one of the buttons on the rail. */
enum class Page(val title: String, val rail: Tab, val up: Page?) {
    DRIVE("Drive", Tab.DRIVE, null),
    WORLD("World", Tab.DRIVE, DRIVE),
    GARAGE("Garage", Tab.GARAGE, null),
    PARTS("Parts", Tab.PARTS, null),
    STYLE("Style", Tab.STYLE, null),
    GOALS("Goals", Tab.GOALS, null),
}

/** The buttons down the left side, the same on every screen. */
enum class Tab(val title: String) { DRIVE("Drive"), GARAGE("Garage"), PARTS("Parts"), STYLE("Style"), GOALS("Goals") }

/** What the menu asks of whoever shows it. */
interface MenuHost {
    fun drive(track: Int, overdrive: Boolean = false)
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

    /** Shows [message] for a while, for something that can't be done yet. */
    fun say(message: String) { note = message; noteLeft = 3f }
    fun go(page: Page) {
        if (page == Page.WORLD && state.world < 0) state.world = Worlds.world(career.newestOpen)
        state.page = page; noteLeft = 0f; state.trying = null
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
    private val machines = HashMap<Ride, Pair<Any, MachineArt>>()

    /** Draws [ride] in [look] standing at [x], [floor], with [size] units to a metre. */
    internal fun machine(ride: Ride, look: Look, x: Float, floor: Float, size: Float, lively: Boolean = false, boosting: Boolean = false) {
        val made = listOf(garage.levels(), look, size)
        val art = machines[ride]?.takeIf { it.first == made }?.second
            ?: MachineArt(ride.kind, garage.playerSpec(ride.kind), garage.levels(), look, size * ui.scale).also { machines[ride] = made to it }
        val c = ui.c
        c.save(); c.translate(x, floor - (0.55f + garage.playerSpec(ride.kind).wheelR) * size); c.scale(size, size)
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
