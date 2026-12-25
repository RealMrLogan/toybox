package io.github.realmrlogan.jawbreaker.art

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import io.github.realmrlogan.gamekit.Shape
import io.github.realmrlogan.gamekit.Shapes
import io.github.realmrlogan.jawbreaker.garage.Part
import io.github.realmrlogan.jawbreaker.garage.Slot
import io.github.realmrlogan.jawbreaker.run.Gadget
import io.github.realmrlogan.jawbreaker.run.Goal
import io.github.realmrlogan.jawbreaker.run.Power

/** A line icon on a 24×24 grid, for buttons that a child who can't read must still know. */
class Glyph(shape: Shape) {
    private val path = Path().apply(shape)
    private val pen = line(Metal.STEEL_LIGHT, 2.8f)

    fun draw(c: Canvas, x: Float, y: Float, size: Float, color: Int) {
        pen.color = color
        c.save(); c.translate(x - size / 2, y - size / 2); c.scale(size / 24, size / 24)
        c.drawPath(path, pen)
        c.restore()
    }
}

object Glyphs {
    val PLAY = Glyph(Shapes.PLAY); val AGAIN = Glyph(Shapes.AGAIN); val EXIT = Glyph(Shapes.EXIT); val HOME = Glyph(Shapes.HOME)
    val SOUND = Glyph(Shapes.SOUND); val SILENT = Glyph(Shapes.SILENT); val LOCK = Glyph(Shapes.LOCK)
    val NEXT = Glyph { moveTo(5f, 5.5f); lineTo(12f, 12f); lineTo(5f, 18.5f); moveTo(12.5f, 5.5f); lineTo(19.5f, 12f); lineTo(12.5f, 18.5f) }
    val SWAP = Glyph { moveTo(4f, 8.5f); lineTo(19f, 8.5f); lineTo(15f, 4.5f); moveTo(20f, 15.5f); lineTo(5f, 15.5f); lineTo(9f, 19.5f) }
    val DROP = Glyph { moveTo(12f, 3f); cubicTo(15f, 8f, 18.5f, 11f, 18.5f, 14.8f); cubicTo(18.5f, 23f, 5.5f, 23f, 5.5f, 14.8f); cubicTo(5.5f, 11f, 9f, 8f, 12f, 3f); close() }
    val LOOP = Glyph {
        moveTo(12f, 12f); cubicTo(15f, 7f, 21.5f, 7f, 21.5f, 12f); cubicTo(21.5f, 17f, 15f, 17f, 12f, 12f)
        cubicTo(9f, 7f, 2.5f, 7f, 2.5f, 12f); cubicTo(2.5f, 17f, 9f, 17f, 12f, 12f); close()
    }

    val JOBS = Glyph { addRoundRect(4.5f, 4.5f, 19.5f, 21.5f, 2f, 2f, Path.Direction.CW); moveTo(9f, 3f); lineTo(15f, 3f); moveTo(8f, 10f); lineTo(16f, 10f); moveTo(8f, 14f); lineTo(16f, 14f); moveTo(8f, 18f); lineTo(13f, 18f) }
    val CROWN = Glyph { moveTo(3.5f, 19.5f); lineTo(20.5f, 19.5f); moveTo(4f, 16f); lineTo(3f, 6.5f); lineTo(8f, 10.5f); lineTo(12f, 4f); lineTo(16f, 10.5f); lineTo(21f, 6.5f); lineTo(20f, 16f); close() }

    val FLAG = Glyph { moveTo(5.5f, 21.5f); lineTo(5.5f, 3.5f); lineTo(19f, 3.5f); lineTo(15.5f, 8.2f); lineTo(19f, 13f); lineTo(5.5f, 13f) }
    val HAT = Glyph { moveTo(3f, 19.5f); lineTo(21f, 19.5f); moveTo(7f, 19.5f); lineTo(7.6f, 5f); lineTo(16.4f, 5f); lineTo(17f, 19.5f); moveTo(7.2f, 14.5f); lineTo(16.8f, 14.5f) }
    val STAR = Glyph { moveTo(12f, 2.8f); lineTo(14.8f, 9f); lineTo(21.4f, 9.6f); lineTo(16.4f, 14f); lineTo(17.9f, 20.6f); lineTo(12f, 17.1f); lineTo(6.1f, 20.6f); lineTo(7.6f, 14f); lineTo(2.6f, 9.6f); lineTo(9.2f, 9f); close() }
    val CLOCK = Glyph { addCircle(12f, 13f, 8.5f, Path.Direction.CW); moveTo(12f, 8.5f); lineTo(12f, 13f); lineTo(15.5f, 15f); moveTo(9.5f, 2.2f); lineTo(14.5f, 2.2f) }
    val CALENDAR = Glyph { addRoundRect(4f, 5.5f, 20f, 20.5f, 2f, 2f, Path.Direction.CW); moveTo(4f, 10.5f); lineTo(20f, 10.5f); moveTo(8.5f, 3f); lineTo(8.5f, 7f); moveTo(15.5f, 3f); lineTo(15.5f, 7f); moveTo(8f, 15.5f); lineTo(16f, 15.5f) }
    val SKULL = Glyph { moveTo(8f, 20.5f); lineTo(8f, 17.2f); cubicTo(0.5f, 14f, 3f, 3.2f, 12f, 3.2f); cubicTo(21f, 3.2f, 23.5f, 14f, 16f, 17.2f); lineTo(16f, 20.5f); close(); addCircle(8.8f, 11f, 1.3f, Path.Direction.CW); addCircle(15.2f, 11f, 1.3f, Path.Direction.CW) }
    val UP = Glyph { moveTo(5f, 11f); lineTo(12f, 4f); lineTo(19f, 11f); moveTo(5f, 19f); lineTo(12f, 12f); lineTo(19f, 19f) }
    val MAP = Glyph { moveTo(3f, 6f); lineTo(9f, 3.5f); lineTo(15f, 6f); lineTo(21f, 3.5f); lineTo(21f, 18f); lineTo(15f, 20.5f); lineTo(9f, 18f); lineTo(3f, 20.5f); close(); moveTo(9f, 3.5f); lineTo(9f, 18f); moveTo(15f, 6f); lineTo(15f, 20.5f) }
    val BACK = Glyph { moveTo(15.5f, 4.5f); lineTo(8f, 12f); lineTo(15.5f, 19.5f) }
    val TICK = Glyph { moveTo(4.5f, 12.5f); lineTo(10f, 18f); lineTo(19.5f, 6.5f) }
    val SPANNER get() = of(Gadget.FIX)

    fun of(slot: Slot) = when (slot) {
        Slot.PAINT -> DROP; Slot.MARK -> FLAG; Slot.HAT -> HAT; Slot.WHEELS -> of(Part.TYRES); Slot.FLAME -> of(Part.BOOST); Slot.TEETH -> of(Part.JAW)
    }
    fun of(goal: Goal) = when (goal) {
        Goal.FINISH -> FLAG; Goal.RACE -> CLOCK; Goal.HUNT -> of(Part.JAW); Goal.STUNT -> AGAIN; Goal.CHASE -> NEXT
        Goal.SURVIVE -> of(Part.ARMOUR); Goal.COLLECT -> nut; Goal.CLIMB -> UP; Goal.DUEL -> SKULL
    }

    private val parts = Part.entries.associateWith {
        Glyph(when (it) {
            Part.ENGINE -> { { moveTo(4f, 17f); addArc(3.5f, 5f, 20.5f, 22f, 180f, 180f); moveTo(12f, 14f); lineTo(16f, 8.5f) } } // a rev counter
            Part.JAW -> { { moveTo(3.5f, 5f); lineTo(20.5f, 5f); moveTo(4.5f, 5f); lineTo(8f, 11f); lineTo(12f, 5f); lineTo(16f, 11f); lineTo(19.5f, 5f); moveTo(3.5f, 20f); lineTo(20.5f, 20f); moveTo(6f, 20f); lineTo(10f, 14f); lineTo(14f, 20f); lineTo(18f, 14f); lineTo(19.5f, 20f) } }
            Part.ARMOUR -> { { moveTo(12f, 3f); lineTo(19.5f, 6f); lineTo(19f, 13f); lineTo(12f, 21f); lineTo(5f, 13f); lineTo(4.5f, 6f); close() } }
            Part.BOOST -> { { moveTo(12.5f, 3f); cubicTo(14f, 8f, 18.5f, 10f, 18.5f, 15f); cubicTo(18.5f, 22.5f, 5.5f, 22.5f, 5.5f, 15f); cubicTo(5.5f, 12f, 8f, 11.5f, 8.5f, 9f); cubicTo(10.5f, 10f, 12.5f, 7f, 12.5f, 3f); close() } }
            Part.TYRES -> { { addCircle(12f, 12f, 9f, Path.Direction.CW); addCircle(12f, 12f, 3.5f, Path.Direction.CW) } }
            Part.SCOOP -> { { moveTo(5f, 4f); lineTo(5f, 12f); cubicTo(5f, 22f, 19f, 22f, 19f, 12f); lineTo(19f, 4f); moveTo(5f, 8f); lineTo(9f, 8f); moveTo(15f, 8f); lineTo(19f, 8f); moveTo(9f, 4f); lineTo(9f, 12f); cubicTo(9f, 16f, 15f, 16f, 15f, 12f); lineTo(15f, 4f) } }
            Part.WELDER -> { { moveTo(12f, 5f); lineTo(12f, 19f); moveTo(5f, 12f); lineTo(19f, 12f) } }
            Part.SPIKES -> { { moveTo(2.5f, 20f); lineTo(21.5f, 20f); moveTo(3.5f, 20f); lineTo(6.5f, 5f); lineTo(9.5f, 20f); lineTo(12f, 5f); lineTo(14.5f, 20f); lineTo(17.5f, 5f); lineTo(20.5f, 20f) } }
            Part.PADDING -> { { addRoundRect(3f, 8f, 21f, 16f, 4f, 4f, Path.Direction.CW); moveTo(9f, 8f); lineTo(9f, 16f); moveTo(15f, 8f); lineTo(15f, 16f); moveTo(12f, 2.5f); lineTo(12f, 4.5f); moveTo(12f, 19.5f); lineTo(12f, 21.5f) } }
            Part.GADGET -> { { moveTo(5f, 4f); lineTo(19f, 4f); moveTo(5f, 20f); lineTo(19f, 20f); moveTo(7f, 4f); lineTo(17f, 20f); moveTo(17f, 4f); lineTo(7f, 20f) } } // an hourglass
        })
    }
    fun of(part: Part) = parts.getValue(part)

    private val gadgets = Gadget.entries.associateWith {
        Glyph(when (it) {
            Gadget.MINES -> { { addArc(5f, 8f, 19f, 22f, 180f, 180f); moveTo(3f, 16f); lineTo(21f, 16f); moveTo(12f, 8f); lineTo(12f, 4f); moveTo(6.5f, 9.5f); lineTo(4f, 7f); moveTo(17.5f, 9.5f); lineTo(20f, 7f) } }
            Gadget.SPRINGS -> { { moveTo(6f, 21f); lineTo(18f, 21f); lineTo(6f, 16.5f); lineTo(18f, 12.5f); lineTo(6f, 8.5f); lineTo(18f, 5f); lineTo(6f, 3f) } }
            Gadget.SHOCK -> { { moveTo(14f, 2.5f); lineTo(6f, 13.5f); lineTo(12f, 13.5f); lineTo(10f, 21.5f); lineTo(18f, 10.5f); lineTo(12f, 10.5f); close() } }
            Gadget.SHIELD -> { { addCircle(12f, 12f, 9.5f, Path.Direction.CW); addArc(6f, 6f, 18f, 18f, 190f, 70f) } }
            Gadget.SAW -> { { addPath(cog(10.5f, 9, 3.4f), 12f, 12f); addCircle(12f, 12f, 2.5f, Path.Direction.CW) } }
            Gadget.FIX -> { { moveTo(4.5f, 20f); lineTo(13f, 11.5f); moveTo(20f, 7f); lineTo(16.5f, 10.5f); lineTo(13.5f, 7.5f); lineTo(17f, 4f); cubicTo(12f, 1.5f, 8.5f, 6f, 10.5f, 10f); moveTo(20f, 7f); cubicTo(22f, 12f, 18f, 15.5f, 13.5f, 13.5f) } }
        })
    }
    fun of(gadget: Gadget) = gadgets.getValue(gadget)

    private val magnet = Glyph { moveTo(5f, 4f); lineTo(5f, 12f); cubicTo(5f, 22f, 19f, 22f, 19f, 12f); lineTo(19f, 4f); moveTo(5f, 8f); lineTo(9f, 8f); moveTo(15f, 8f); lineTo(19f, 8f); moveTo(9f, 4f); lineTo(9f, 12f); cubicTo(9f, 16f, 15f, 16f, 15f, 12f); lineTo(15f, 4f) }
    private val nut = Glyph { moveTo(12f, 2.5f); lineTo(20.5f, 7.2f); lineTo(20.5f, 16.8f); lineTo(12f, 21.5f); lineTo(3.5f, 16.8f); lineTo(3.5f, 7.2f); close(); addCircle(12f, 12f, 3.8f, Path.Direction.CW) }
    fun of(power: Power) = when (power) {
        Power.FIX -> of(Part.WELDER); Power.BITE -> of(Part.JAW); Power.SHIELD -> of(Part.ARMOUR)
        Power.TURBO -> of(Part.BOOST); Power.MAGNET -> magnet; Power.BOLTS -> nut
    }
    fun colorOf(power: Power) = when (power) {
        Power.FIX -> Metal.GREEN; Power.BITE -> 0xFFFF7A3C.toInt(); Power.SHIELD -> 0xFF8FF0E0.toInt()
        Power.TURBO -> Metal.YELLOW; Power.MAGNET -> 0xFF9DB4FF.toInt(); Power.BOLTS -> Metal.GLOW
    }
}

/** A golden gear, the thing to look for on every track. */
class GearIcon(/** How many pixels its radius takes; see [Sprite]. */ pixels: Float = 0f) {
    private val teeth = cog(1f, 9, 0.24f)
    private val edge = line(Metal.SOOT, 0.24f); private val gold = solid(Metal.YELLOW); private val light = solid(Metal.GLOW)
    private val hole = solid(Metal.SOOT); private val empty = solid(fade(Metal.STEEL, 0.4f))

    fun draw(c: Canvas, x: Float, y: Float, r: Float, turn: Float = 0f, found: Boolean = true) {
        c.save(); c.translate(x, y); c.scale(r, r); c.rotate(turn)
        (if (found) here else missing).draw(c)
        c.restore()
    }
    private val here = Sprite.round(1.2f, pixels) { paint(it, true) }
    private val missing = Sprite.round(1.2f, pixels) { paint(it, false) }

    private fun paint(c: Canvas, found: Boolean) {
        c.drawPath(teeth, edge); c.drawPath(teeth, if (found) gold else empty)
        if (found) c.drawCircle(0f, 0f, 0.56f, light)
        c.drawCircle(0f, 0f, 0.3f, hole)
    }
}
