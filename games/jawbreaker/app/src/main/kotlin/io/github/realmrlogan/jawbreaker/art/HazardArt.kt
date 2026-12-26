package io.github.realmrlogan.jawbreaker.art

import android.graphics.Canvas
import android.graphics.Path
import io.github.realmrlogan.jawbreaker.run.Drum
import io.github.realmrlogan.jawbreaker.run.Fixture
import io.github.realmrlogan.jawbreaker.run.Footing
import io.github.realmrlogan.jawbreaker.run.Patch
import io.github.realmrlogan.jawbreaker.run.Rig
import io.github.realmrlogan.jawbreaker.run.Shot
import io.github.realmrlogan.jawbreaker.run.Track
import kotlin.math.PI
import kotlin.math.atan
import kotlin.math.floor
import kotlin.math.sin

private const val STEP = 0.5f
private const val CAR = 7f // length of one flatcar with its gap

/** Fuel drums, sappers' charges and barrels. */
class DrumArt(/** See [Sprite]. */ scale: Float = 0f) {
    private val soot = solid(Metal.SOOT)
    private val red = solid(0xFFC8372B.toInt()); private val redLight = solid(0xFFE8604A.toInt())
    private val band = solid(Metal.STEEL); private val wood = solid(0xFF8A5A34.toInt()); private val woodLight = solid(0xFFB07B4B.toInt())
    private val spark = solid(Metal.GLOW); private val hot = solid(Metal.HOT)
    private val flame = polygon(0f, -0.3f, 0.2f, 0.1f, 0f, 0.26f, -0.2f, 0.1f)

    /** An upright fuel drum with a flame on its label. */
    fun drum(c: Canvas, x: Float, y: Float, lit: Boolean, time: Float) {
        c.save(); c.translate(x, y)
        if (lit) { val s = 1.06f + 0.06f * sin(time * 40); c.scale(s, s) }
        (if (lit && (time * 12).toInt() % 2 == 0) flashing else plain).draw(c)
        c.restore()
    }
    private val plain = Sprite.round(0.75f, scale) { can(it, red) }
    private val flashing = Sprite.round(0.75f, scale) { can(it, spark) }

    private fun can(c: Canvas, side: android.graphics.Paint) {
        c.drawRoundRect(-0.5f, -0.72f, 0.5f, 0.66f, 0.14f, 0.14f, soot)
        c.drawRoundRect(-0.42f, -0.64f, 0.42f, 0.58f, 0.1f, 0.1f, side)
        c.drawRect(-0.36f, -0.6f, -0.16f, 0.54f, redLight)
        c.drawRect(-0.46f, -0.3f, 0.46f, -0.22f, soot); c.drawRect(-0.46f, 0.26f, 0.46f, 0.34f, soot)
        c.drawPath(flame, spark)
    }

    fun charge(c: Canvas, x: Float, y: Float, time: Float) {
        c.save(); c.translate(x, y)
        for (k in -1..1) { c.drawRoundRect(k * 0.24f - 0.14f, -0.34f, k * 0.24f + 0.14f, 0.36f, 0.08f, 0.08f, soot); c.drawRect(k * 0.24f - 0.08f, -0.28f, k * 0.24f + 0.08f, 0.3f, red) }
        c.drawRect(-0.42f, -0.06f, 0.42f, 0.08f, band)
        c.drawCircle(0f, -0.5f, if ((time * 14).toInt() % 2 == 0) 0.2f else 0.1f, spark)
        c.restore()
    }

    fun barrel(c: Canvas, x: Float, y: Float, deg: Float) {
        c.save(); c.translate(x, y); c.rotate(deg)
        c.drawCircle(0f, 0f, 0.62f, soot); c.drawCircle(0f, 0f, 0.53f, wood)
        c.drawRect(-0.42f, -0.12f, 0.42f, 0.12f, woodLight); c.drawCircle(0f, 0f, 0.2f, band); c.drawCircle(0f, 0f, 0.1f, soot)
        c.restore()
    }

    fun keg(c: Canvas, x: Float, y: Float, deg: Float, fuse: Float, time: Float) {
        c.save(); c.translate(x, y); c.rotate(deg)
        drum(c, 0f, 0f, fuse > 0.65f, time)
        c.drawCircle(0.2f, -0.86f, if ((time * 16).toInt() % 2 == 0) 0.2f else 0.12f, hot)
        c.restore()
    }
}

/** Paints special ground, everything that works on a clock, and what lies or flies about. World metres. */
class HazardArt(/** See [Sprite]. */ scale: Float = 0f) {
    private val drums = DrumArt(scale)
    private val soot = solid(Metal.SOOT); private val iron = solid(Metal.IRON); private val steel = solid(Metal.STEEL)
    private val hot = solid(Metal.HOT); private val glow = solid(Metal.GLOW); private val white = solid(0xFFFFF3D0.toInt())
    private val lampOff = solid(Metal.RUST_DARK)
    private val slag = solid(0xFFFF8A1F.toInt()); private val slagDeep = solid(0xFFB8300C.toInt())
    private val haze = solid(fade(Metal.GLOW, 0.18f))
    private val oil = solid(0xFF0B0C12.toInt()); private val sheen = line(0xFF7E8FD0.toInt(), 0.08f); private val sheen2 = line(0xFFB58AC8.toInt(), 0.06f)
    private val danger = solid(fade(Metal.HOT, 0.55f))
    private val cable = line(Metal.SOOT, 0.1f); private val girder = line(Metal.IRON, 0.3f); private val brace = line(Metal.GUN, 0.1f)
    private val deck = Plate(floatArrayOf(0.15f, 0f, CAR - 0.35f, 0f, CAR - 0.35f, 0.42f, 0.15f, 0.42f), 0xFFB07B4B.toInt(), 0xFF5A3A22.toInt(), 0.07f, 0.8f)
    private val wheel = cog(0.34f, 10, 0.06f)
    private val chevron = polygon(-0.45f, 0.1f, -0.1f, 0.1f, 0.2f, 0.24f, -0.1f, 0.38f, -0.45f, 0.38f, -0.15f, 0.24f)
    private val ladle = Plate(floatArrayOf(-1f, -0.9f, 1f, -0.9f, 0.75f, 0.8f, -0.75f, 0.8f), Metal.GUN_LIGHT, Metal.IRON, 0.09f, 0.4f)
    private val nose = Plate(floatArrayOf(-1.55f, -3.5f, 1.55f, -3.5f, 1.7f, -0.7f, -1.7f, -0.7f), 0xFFB8452F.toInt(), 0xFF4A1812.toInt(), 0.1f, 0.5f)
    private val plough = Plate(floatArrayOf(-1.8f, -0.9f, 1.8f, -0.9f, 1.5f, 0f, -1.5f, 0f), Metal.STEEL, Metal.GUN, 0.09f, 0.4f)
    private val pipe = Plate(floatArrayOf(-1.2f, -0.12f, 1.2f, -0.12f, 0.9f, 0.5f, -0.9f, 0.5f), Metal.STEEL, Metal.GUN, 0.08f, 0.4f)
    private val steam = solid(Metal.STEEL_LIGHT)
    private val water = solid(0xCC2F7E96.toInt()); private val deep = solid(0xFF123C4C.toInt()); private val foam = line(0xFFBFE6EA.toInt(), 0.1f)
    private val anchor = Path().apply { moveTo(0f, -1.4f); lineTo(0f, 0.7f); moveTo(-0.7f, -1f); lineTo(0.7f, -1f); addArc(-1.15f, -1.5f, 1.15f, 0.75f, 15f, 150f); moveTo(-1.4f, -0.4f); lineTo(-1.05f, -0.25f); moveTo(1.4f, -0.4f); lineTo(1.05f, -0.25f) }
    private val anchorEdge = line(Metal.SOOT, 0.6f); private val anchorSteel = line(Metal.STEEL, 0.36f)
    private val rocket = Plate(floatArrayOf(-0.75f, -2.9f, 0.75f, -2.9f, 0.85f, -0.6f, 1.35f, 0.1f, -1.35f, 0.1f, -0.85f, -0.6f), Metal.STEEL_LIGHT, Metal.GUN_LIGHT, 0.09f, 0.5f)
    private val cone = polygon(-0.8f, -2.85f, 0f, -4.2f, 0.8f, -2.85f)
    private val boulder = Plate(floatArrayOf(-0.75f, -0.2f, -0.35f, -0.75f, 0.4f, -0.65f, 0.8f, 0f, 0.45f, 0.65f, -0.4f, 0.7f), 0xFF8C8794.toInt(), 0xFF3B3746.toInt(), 0.1f, 0.9f)
    private val shape = Path()
    private val volt = Volt()
    private val ice = solid(0xFFBFEAF6.toInt()); private val iceDeep = solid(0xFF5E9DB8.toInt()); private val gleam = line(0xFFFFFFFF.toInt(), 0.09f)
    private val snow = solid(0xFFF1F8FC.toInt()); private val snowShade = solid(0xFFA9C6D6.toInt())
    private val icicle = polygon(-0.95f, -2.2f, 0.95f, -2.2f, 0.62f, -1.2f, 0.3f, -0.5f, 0f, 0f, -0.35f, -0.7f, -0.7f, -1.3f)
    private val icicleEdge = line(Metal.SOOT, 0.16f)
    private val live = solid(Metal.GLOW); private val copper = solid(0xFFC9772E.toInt()); private val liveHaze = solid(fade(Volt.BLUE, 0.22f)); private val blue = solid(Volt.BLUE)
    private val pylon = Plate(floatArrayOf(-0.3f, -3.2f, 0.3f, -3.2f, 0.55f, 0f, -0.55f, 0f), 0xFF8B7DD0.toInt(), 0xFF322A60.toInt(), 0.08f, 0.4f)
    private val ring = line(Metal.STEEL, 0.2f)
    private val saw = cog(0.85f, 14, 0.24f); private val sawEdge = line(Metal.SOOT, 0.16f)

    private val car = Sprite(0f, -0.15f, CAR, 0.55f, scale) { deck.draw(it) }
    private val truck = Sprite.round(0.36f, scale) { it.drawPath(wheel, steel); it.drawCircle(0f, 0f, 0.12f, soot) }
    private val bucket = Sprite(-1.2f, -1.05f, 1.2f, 0.95f, scale) { ladle.draw(it) }
    private val rock = Sprite.round(1f, scale) { boulder.draw(it) }
    private val blade = Sprite.round(0.95f, scale) { c -> c.drawPath(saw, sawEdge); c.drawPath(saw, steel); c.drawCircle(0f, 0f, 0.42f, iron); c.drawCircle(0f, 0f, 0.16f, hot); c.drawCircle(0.28f, 0f, 0.07f, steel) }
    private val hook = Sprite(-1.8f, -2.4f, 1.8f, 1.2f, scale) { c -> c.drawPath(anchor, anchorEdge); c.drawPath(anchor, anchorSteel); c.drawCircle(0f, -1.75f, 0.3f, anchorEdge); c.drawCircle(0f, -1.75f, 0.3f, anchorSteel) }
    private val missile = Sprite(-1.5f, -4.4f, 1.5f, 0.3f, scale) { c -> rocket.draw(c); c.drawPath(cone, soot); c.scale(0.86f, 0.9f); c.drawPath(cone, hot); c.drawCircle(0f, -2f, 0.36f, soot); c.drawCircle(0f, -2f, 0.24f, glow) }
    private val spike = Sprite(-1.1f, -2.4f, 1.1f, 0.15f, scale) { c -> c.drawPath(icicle, icicleEdge); c.drawPath(icicle, ice); c.drawLine(-0.45f, -2f, -0.2f, -1f, gleam) }
    private val tower = Sprite(-0.7f, -3.35f, 0.7f, 0.15f, scale) { c -> pylon.draw(c); for (k in 0 until 4) c.drawLine(-0.46f, -0.7f - k * 0.6f, 0.46f, -0.7f - k * 0.6f, ring) }

    /** Special ground, painted over the plain steel between [left] and [right]. */
    fun patches(c: Canvas, track: Track, left: Float, right: Float, time: Float) {
        for (at in track.patches.indices) { val p = track.patches[at]
            if (p.to < left || p.from > right) continue
            when (p.footing) {
                Footing.SLAG -> {
                    strip(c, track, p, -0.02f, 1.5f, soot); strip(c, track, p, 0.1f, 1.35f, slagDeep); strip(c, track, p, -0.02f, 0.6f, slag)
                    for (k in 1..3) strip(c, track, p, -0.22f * k, 0f, haze)
                    var x = floor(p.from) + 0.5f
                    while (x < p.to) { // bubbles
                        val t = (time * 0.8f + (x * 7.3f) % 1f) % 1f
                        if (x > p.from + 0.4f && x < p.to - 0.4f) c.drawCircle(x + 0.3f * sin(x * 5), track.groundY(x) - 0.02f - t * 0.25f, 0.07f + 0.17f * t, if (t > 0.8f) white else glow)
                        x += 0.9f
                    }
                }
                Footing.OIL -> {
                    strip(c, track, p, -0.05f, 0.6f, oil)
                    var x = p.from + 0.8f
                    while (x < p.to - 1.6f) { c.drawLine(x, track.groundY(x) + 0.06f, x + 1.1f, track.groundY(x + 1.1f) + 0.06f, sheen); c.drawLine(x + 0.4f, track.groundY(x + 0.4f) + 0.22f, x + 1.4f, track.groundY(x + 1.4f) + 0.22f, sheen2); x += 2.6f }
                }
                Footing.WATER -> {
                    strip(c, track, p, -0.55f, 1.4f, water); strip(c, track, p, 0.3f, 1.4f, deep)
                    var x = p.from + 0.4f
                    while (x < p.to - 1.4f) { val y = track.groundY(x) - 0.52f + 0.07f * sin(time * 3 + x); c.drawLine(x, y, x + 0.9f, y + 0.05f * sin(time * 2 + x * 2), foam); x += 1.9f }
                }
                Footing.ICE -> {
                    strip(c, track, p, -0.06f, 0.8f, iceDeep); strip(c, track, p, -0.08f, 0.34f, ice)
                    var x = p.from + 0.7f
                    while (x < p.to - 1.4f) { c.drawLine(x, track.groundY(x) + 0.03f, x + 0.9f, track.groundY(x + 0.9f) + 0.03f, gleam); x += 2.3f }
                }
                Footing.RAIL -> {
                    strip(c, track, p, -0.03f, 0.55f, soot); strip(c, track, p, 0.02f, 0.3f, copper); strip(c, track, p, -0.5f, 0f, liveHaze)
                    val slide = (time * 9f) % 3f; var x = p.from + slide
                    while (x < p.to - 0.9f) { c.drawLine(x, track.groundY(x) + 0.12f, x + 0.9f, track.groundY(x + 0.9f) + 0.12f, gleam); x += 3f }
                    x = p.from + 1f
                    while (x < p.to) { c.drawCircle(x, track.groundY(x) + 0.42f, 0.11f, live); x += 1.5f }
                }
                Footing.FLATCARS -> {
                    strip(c, track, p, -0.02f, 1.35f, soot)
                    c.save(); c.clipRect(p.from, -60f, p.to, 60f)
                    val slide = (time * p.speed / CAR); var x = p.from + (slide - floor(slide)) * CAR - CAR
                    while (x < p.to) {
                        c.save(); c.translate(x, track.groundY(x + CAR / 2)); c.rotate(atan(track.slope(x + CAR / 2)) * 180 / PI.toFloat())
                        for (wx in floatArrayOf(1.4f, CAR - 1.7f)) { c.save(); c.translate(wx, 0.75f); c.rotate(time * p.speed * 160); truck.draw(c); c.restore() }
                        car.draw(c)
                        for (k in 0 until 3) { c.save(); c.translate(2.2f + k * 1.2f, -0.03f); if (p.speed < 0) c.scale(-1f, 1f); c.drawPath(chevron, if (p.speed > 0) glow else hot); c.restore() }
                        c.restore()
                        x += CAR
                    }
                    c.restore()
                }
            }
        }
    }

    /** A band of ground from [top] to [bottom] metres below its surface. */
    private fun strip(c: Canvas, track: Track, p: Patch, top: Float, bottom: Float, paint: android.graphics.Paint) {
        shape.rewind()
        shape.moveTo(p.from, track.groundY(p.from) + top)
        var x = p.from
        while (x < p.to) { x = minOf(p.to, x + STEP); shape.lineTo(x, track.groundY(x) + top) }
        while (x > p.from) { shape.lineTo(x, track.groundY(x) + bottom); x = maxOf(p.from, x - STEP) }
        shape.lineTo(p.from, track.groundY(p.from) + bottom); shape.close()
        c.drawPath(shape, paint)
    }

    /** What stands behind the machines. */
    fun behind(c: Canvas, f: Fixture, track: Track, time: Float) {
        val y = track.groundY(f.x); val stage = f.stage(time); val t = f.through(time)
        val blink = stage == Fixture.Stage.WARN && (time * 8).toInt() % 2 == 0
        c.save(); c.translate(f.x, y)
        when (f.rig) {
            Rig.LADLE -> {
                for (side in floatArrayOf(-2.6f, 2.6f)) { c.drawLine(side, 0f, side, -6.1f, girder); c.drawLine(side, -4.9f, side * 0.4f, -6.1f, brace) }
                c.drawLine(-3.1f, -6.1f, 3.1f, -6.1f, girder)
                if (blink) c.drawRect(-f.rig.half, -0.25f, f.rig.half, 0f, danger)
                c.drawLine(-0.8f, -6.1f, -0.8f, -4.6f, cable); c.drawLine(0.8f, -6.1f, 0.8f, -4.6f, cable)
                c.drawCircle(-2.6f, -6.45f, 0.24f, soot); c.drawCircle(-2.6f, -6.45f, 0.17f, if (blink) hot else lampOff)
            }
            Rig.CROSSING -> {
                c.drawRect(-2f, -0.08f, 2f, 0.16f, soot); c.drawRect(-1.3f, -0.12f, -1f, 0.1f, steel); c.drawRect(1f, -0.12f, 1.3f, 0.1f, steel)
                for (side in floatArrayOf(-2.7f, 2.7f)) {
                    c.drawLine(side, 0f, side, -4.2f, girder)
                    c.save(); c.translate(side, -4.2f)
                    for (a in floatArrayOf(38f, -76f)) { c.rotate(a); c.drawRect(-0.95f, -0.16f, 0.95f, 0.16f, soot); c.drawRect(-0.87f, -0.09f, 0.87f, 0.09f, white) }
                    c.restore()
                    val on = stage != Fixture.Stage.REST; val beat = (time * 5).toInt() % 2
                    for (k in 0..1) { c.drawCircle(side - 0.36f + k * 0.72f, -3.1f, 0.3f, soot); c.drawCircle(side - 0.36f + k * 0.72f, -3.1f, 0.21f, if (on && k == beat) hot else lampOff) }
                }
                if (stage == Fixture.Stage.WARN) c.drawCircle(0f, -1.9f, 0.3f + 0.9f * t, haze) // the headlamp coming closer
                if (stage == Fixture.Stage.WARN) c.drawCircle(0f, -1.9f, 0.1f + 0.35f * t, glow)
            }
            Rig.ANCHOR -> {
                for (side in floatArrayOf(-3.4f, 3.4f)) { c.drawLine(side, 0f, side * 0.8f, -8f, girder); c.drawLine(side * 0.9f, -4f, side * 0.4f, -8f, brace) }
                c.drawLine(-3f, -8f, 3f, -8f, girder)
                if (blink) c.drawRect(-f.rig.half, -0.25f, f.rig.half, 0f, danger)
                c.drawCircle(-2.7f, -8.4f, 0.24f, soot); c.drawCircle(-2.7f, -8.4f, 0.17f, if (blink) hot else lampOff)
            }
            Rig.ROCKET -> {
                val up = when (stage) { Fixture.Stage.REST -> -3.2f + 1.2f * t; Fixture.Stage.WARN -> -2f + 0.6f * t; Fixture.Stage.ACT -> -1.4f + 16f * t * t }
                c.save(); c.clipRect(-3f, -30f, 3f, 0f)
                c.translate(if (stage == Fixture.Stage.WARN) sin(time * 60) * 0.05f else 0f, -up)
                if (stage == Fixture.Stage.ACT) for (k in 0 until 6) { val s = (time * 4 + k / 6f) % 1f; c.drawCircle(sin(k * 7f) * 0.3f, 0.2f + s * 2.6f, 0.55f * (1.1f - s), if (s < 0.4f) glow else hot) }
                missile.draw(c)
                c.restore()
                if (blink) c.drawRect(-f.rig.half, -0.25f, f.rig.half, 0f, danger)
                c.drawRect(-1.5f, -0.06f, 1.5f, 0.5f, soot)
                for (k in 0 until 5) c.drawRect(-1.35f + k * 0.56f, 0.04f, -1.07f + k * 0.56f, 0.34f, if (k % 2 == 0) glow else steel)
            }
            Rig.ICICLE -> {
                for (side in floatArrayOf(-2.4f, 2.4f)) { c.drawLine(side, 0f, side, -7f, girder); c.drawLine(side, -5.6f, side * 0.4f, -7f, brace) }
                c.drawLine(-2.9f, -7f, 2.9f, -7f, girder)
                for (k in 0 until 6) c.drawRect(-2.6f + k * 0.95f, -7.35f, -1.9f + k * 0.95f, -7.12f, snow)
                if (blink) c.drawRect(-f.rig.half, -0.25f, f.rig.half, 0f, danger)
            }
            Rig.COIL -> for (side in floatArrayOf(-1.9f, 1.9f)) {
                c.save(); c.translate(side, 0f)
                tower.draw(c)
                val on = stage == Fixture.Stage.ACT || stage == Fixture.Stage.WARN
                if (on) c.drawCircle(0f, -3.5f, 0.6f + 0.5f * if (stage == Fixture.Stage.WARN) t else 1f, liveHaze)
                c.drawCircle(0f, -3.5f, 0.56f, soot); c.drawCircle(0f, -3.5f, 0.45f, if (on) blue else steel)
                c.restore()
            }
            Rig.VENT -> {
                if (stage != Fixture.Stage.REST) for (k in 0 until 7) {
                    val s = (time * 2.6f + k / 7f) % 1f
                    val tall = if (stage == Fixture.Stage.ACT) 6.5f else 0.9f
                    steam.alpha = ((if (stage == Fixture.Stage.ACT) 190 else 120) * (1 - s)).toInt()
                    c.drawCircle(sin(k * 9f + time * 3) * 0.3f * (1 + s * 2), -s * tall, 0.3f + s * (if (stage == Fixture.Stage.ACT) 1.1f else 0.3f), steam)
                }
                pipe.draw(c)
                c.drawRect(-0.85f, -0.02f, 0.85f, 0.1f, soot)
                c.drawCircle(0f, 0.32f, 0.17f, soot); c.drawCircle(0f, 0.32f, 0.12f, if (blink) hot else lampOff)
            }
        }
        c.restore()
    }

    /** What passes in front of the machines. */
    fun front(c: Canvas, f: Fixture, track: Track, time: Float) {
        val stage = f.stage(time); val t = f.through(time)
        c.save(); c.translate(f.x, track.groundY(f.x))
        if (f.rig == Rig.ANCHOR) {
            // Hangs high between swings, comes down on the left as a warning, then sweeps across.
            val long = when (stage) { Fixture.Stage.REST -> maxOf(3.4f, 7f - 9f * t); Fixture.Stage.WARN -> 3.4f + 3.6f * minOf(1f, t * 2); Fixture.Stage.ACT -> 7f }
            val lean = when (stage) { Fixture.Stage.REST -> -62f + 124f * minOf(1f, t * 1.6f); Fixture.Stage.WARN -> 62f + sin(time * 30) * 2; Fixture.Stage.ACT -> 62f - 124f * t }
            c.translate(0f, -8f); c.rotate(lean)
            c.drawLine(0f, 0f, 0f, long - 1.8f, cable)
            c.translate(0f, long)
            hook.draw(c)
        }
        if (f.rig == Rig.ICICLE) {
            // Grows back while it rests, shakes, then drops and bursts.
            val y = if (stage == Fixture.Stage.ACT) -4.6f + 4.6f * minOf(1f, t * 3).let { it * it } else -4.6f
            if (stage == Fixture.Stage.ACT && t > 0.34f) for (k in 0 until 7) c.drawRect(-1.5f + k * 0.45f, -0.3f - (k * 5 % 4) * 0.4f * t, -1.25f + k * 0.45f, -0.05f - (k * 5 % 4) * 0.4f * t, ice)
            else {
                c.save(); c.translate(if (stage == Fixture.Stage.WARN) sin(time * 45) * 0.08f else 0f, y)
                if (stage == Fixture.Stage.REST) { c.translate(0f, -2.2f); c.scale(0.4f + 0.6f * t, t); c.translate(0f, 2.2f) }
                spike.draw(c)
                c.restore()
            }
        }
        if (f.rig == Rig.COIL) {
            if (stage == Fixture.Stage.WARN) for (side in 0..1) volt.draw(c, -1.9f + side * 3.8f, -3.5f, -1.4f + side * 2.8f, -3.5f + 0.8f * t, time + side, 0.2f)
            if (stage == Fixture.Stage.ACT) for (k in 0 until 3) volt.draw(c, -1.9f, -3.5f + k * 1.3f, 1.9f, -3.5f + k * 1.3f, time + k * 3, 0.45f)
        }
        if (f.rig == Rig.LADLE) {
            if (stage == Fixture.Stage.ACT) {
                val head = minOf(1f, t * 5); val tail = maxOf(0f, (t - 0.8f) * 5)
                val from = -4f + 4f * tail; val to = -4f + 4f * head
                c.drawRect(-0.55f, from, 0.55f, to, slagDeep); c.drawRect(-0.42f, from, 0.42f, to, slag); c.drawRect(-0.18f, from, 0.18f, to, glow)
                if (head == 1f) for (k in 0 until 5) c.drawCircle(-1f + k * 0.5f, -0.15f - 0.35f * maxOf(0f, sin(time * 17 + k * 2)), 0.24f, if (k % 2 == 0) slag else glow)
            }
            val tip = when (stage) { Fixture.Stage.REST -> 0f; Fixture.Stage.WARN -> t; Fixture.Stage.ACT -> if (t < 0.8f) 1f else (1 - t) * 5 }
            c.translate(0f, -4.1f); c.rotate(sin(time * 1.4f + f.x) * 4 * (1 - tip) - 38 * tip)
            c.drawOval(-0.9f, -1.2f, 0.9f, -0.6f, slag); c.drawOval(-0.6f, -1.12f, 0.6f, -0.7f, glow)
            bucket.draw(c)
        }
        if (f.rig == Rig.CROSSING && stage == Fixture.Stage.ACT) { // an engine comes straight out of the picture and goes again
            val s = minOf(1f, t * 8, (1 - t) * 8)
            c.scale(0.4f + 0.6f * s, 0.4f + 0.6f * s)
            for (k in 0..1) c.drawRoundRect(-1.3f + k * 1.9f, -0.8f, -0.6f + k * 1.9f, 0.1f, 0.1f, 0.1f, iron)
            nose.draw(c)
            c.drawCircle(0f, -1.95f, 1.5f, haze)
            c.drawCircle(0f, -1.95f, 0.62f, soot); c.drawCircle(0f, -1.95f, 0.5f, glow); c.drawCircle(0f, -1.95f, 0.28f, white)
            for (side in floatArrayOf(-1.05f, 1.05f)) { c.drawRect(side - 0.42f, -3.15f, side + 0.42f, -2.6f, soot); c.drawCircle(side, -2.85f, 0.15f, hot) }
            plough.draw(c)
        }
        c.restore()
    }

    private val closing = line(Volt.BLUE, 0.16f)

    fun drum(c: Canvas, d: Drum, time: Float) { if (d.charge) drums.charge(c, d.x, d.y, time) else drums.drum(c, d.x, d.y, d.fuse != null, time) }

    fun shot(c: Canvas, s: Shot, track: Track, time: Float) {
        if (s.load != Shot.Load.BARREL && !s.load.rolls && s.load != Shot.Load.SAW && !s.landed && !s.batted && (time * 8).toInt() % 2 == 0) {
            val y = track.groundY(s.mark)
            c.drawRect(s.mark - 1.4f, y - 0.25f, s.mark + 1.4f, y, danger)
        }
        when (s.load) {
            Shot.Load.SLAG -> if (s.landed) {
                val y = track.groundY(s.x)
                c.drawOval(s.x - 1.6f, y - 0.2f, s.x + 1.6f, y + 0.25f, slagDeep); c.drawOval(s.x - 1.3f, y - 0.16f, s.x + 1.3f, y + 0.12f, slag)
                for (k in 0 until 4) c.drawCircle(s.x - 0.9f + k * 0.6f, y - 0.2f - 0.4f * maxOf(0f, sin(time * 11 + k * 2)), 0.16f, glow)
            } else {
                c.drawCircle(s.x - s.vx * 0.05f, s.y - s.vy * 0.05f, 0.42f, slagDeep)
                c.drawCircle(s.x, s.y, 0.6f, slagDeep); c.drawCircle(s.x, s.y, 0.48f, slag); c.drawCircle(s.x - 0.1f, s.y - 0.1f, 0.24f, glow)
            }
            Shot.Load.ROCK -> { c.save(); c.translate(s.x, s.y); c.rotate(s.age * 200); rock.draw(c); c.restore() }
            Shot.Load.SNOWBALL -> {
                val r = Shot.snowRadius(s.age)
                c.save(); c.translate(s.x, s.y); c.rotate(-s.age * 190)
                c.drawCircle(0f, 0f, r + 0.1f, soot); c.drawCircle(0f, 0f, r, snowShade); c.drawCircle(-0.08f * r, -0.1f * r, r * 0.86f, snow)
                c.drawCircle(r * 0.4f, r * 0.2f, r * 0.17f, snowShade); c.drawCircle(-r * 0.35f, r * 0.4f, r * 0.13f, snowShade); c.drawRect(-r * 0.4f, -r * 0.5f, -r * 0.05f, -r * 0.34f, steel)
                c.restore()
            }
            Shot.Load.SPARK -> {
                val r = Shot.snowRadius(s.age)
                c.drawCircle(s.x, s.y, r * 1.35f, liveHaze); c.drawCircle(s.x, s.y, r * 0.8f, blue); c.drawCircle(s.x, s.y, r * 0.45f, white)
                for (k in 0 until 4) { val a = time * 3 + k * 1.57f; volt.draw(c, s.x, s.y, s.x + r * 1.2f * sin(a), s.y + r * 1.2f * sin(a + 1.57f), time + k, 0.2f) }
            }
            Shot.Load.BOLT -> if (s.landed) {
                c.drawCircle(s.x, s.y - 0.3f, 1.6f, liveHaze)
                volt.draw(c, s.x + 1.5f, s.y - 14f, s.x, s.y, time, 0.8f)
            } else if (s.age > 0f) { // a ring that closes on the mark
                closing.alpha = (90 + 160 * s.age / Shot.BOLT_S).toInt()
                val r = 0.4f + 1.8f * (1 - s.age / Shot.BOLT_S)
                c.drawOval(s.x - r, s.y - 0.22f * r - 0.1f, s.x + r, s.y + 0.22f * r - 0.1f, closing)
            }
            Shot.Load.SAW -> {
                c.save(); c.translate(s.x, s.y); c.rotate(s.age * 1300)
                blade.draw(c)
                c.restore()
            }
            Shot.Load.BARREL -> drums.barrel(c, s.x, s.y, -s.age * 420)
            Shot.Load.KEG -> drums.keg(c, s.x, s.y, if (s.landed) 0f else s.age * 500, if (s.landed) s.age / Shot.KEG_FUSE_S else 0f, time)
        }
    }
}
