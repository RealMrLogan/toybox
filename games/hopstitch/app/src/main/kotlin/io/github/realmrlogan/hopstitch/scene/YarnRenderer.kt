package io.github.realmrlogan.hopstitch.scene

import android.opengl.GLES30.*
import io.github.realmrlogan.gamekit.gl.Model
import io.github.realmrlogan.gamekit.gl.Program
import io.github.realmrlogan.gamekit.gl.defining
import io.github.realmrlogan.hopstitch.play.Blanket
import io.github.realmrlogan.hopstitch.play.EDGE
import io.github.realmrlogan.hopstitch.play.Fate
import io.github.realmrlogan.hopstitch.play.Ground
import io.github.realmrlogan.hopstitch.play.HOME_BASKET
import io.github.realmrlogan.hopstitch.play.Hopper
import io.github.realmrlogan.hopstitch.play.Jumper
import io.github.realmrlogan.hopstitch.play.Knit
import io.github.realmrlogan.hopstitch.play.LOOSE_S
import io.github.realmrlogan.hopstitch.play.MENDED_S
import io.github.realmrlogan.hopstitch.play.Meadow
import io.github.realmrlogan.hopstitch.play.NOBODY
import io.github.realmrlogan.hopstitch.play.PAW_LANDS
import io.github.realmrlogan.hopstitch.play.PAW_LIFTS
import io.github.realmrlogan.hopstitch.play.PAW_SHOWS
import io.github.realmrlogan.hopstitch.play.Pattern
import io.github.realmrlogan.hopstitch.play.Phase
import io.github.realmrlogan.hopstitch.play.Prop
import io.github.realmrlogan.hopstitch.play.Row
import io.github.realmrlogan.hopstitch.play.Run
import io.github.realmrlogan.hopstitch.play.Yarn
import io.github.realmrlogan.hopstitch.play.scatter
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

private const val HALF = 12f                // the blanket's middle to its edge
private const val CIRCLE = 2 * PI.toFloat()
private const val SIZE = 1.02f              // Purl's
private const val SPARKS = 48
private const val LINKS = 4                 // straight pieces in the string from one to the next
private const val PIT = -0.62f              // what's under the loose squares
const val STRIP_ROAD = 2

/** How high things stand on a row of [g]. */
private fun levelOf(g: Ground) = when (g) { Ground.ROAD, Ground.ZIP -> -0.05f; else -> 0f }

/**
 * Draws a [Run], or the [Meadow] at home, with OpenGL ES 3. Every kind of thing is one draw call, and a row's pattern is a
 * strip of one picture. All calls must come from the thread that owns the OpenGL context.
 */
class YarnRenderer(read: (String) -> ByteArray, private val picture: (String) -> Picture) {
    private val cast = Cast(read)
    /** In the last picture, shadows and all. */
    @Volatile var triangles = 0; private set
    private lateinit var things: Program
    private lateinit var shadows: Program
    private lateinit var ground: Program
    private lateinit var stitches: Picture
    private var stitch = 0
    private var worn = 0
    private var wearing: Jumper? = null
    private val grounds = IntArray(Blanket.entries.size)
    private lateinit var strips: List<Copies>
    private lateinit var kits: List<Kit>
    private lateinit var body: Copies
    private lateinit var trim: Copies
    private lateinit var head: Copies
    private lateinit var ear: Copies
    private lateinit var foot: Copies
    private lateinit var arm: Copies
    private lateinit var baby: Copies
    private lateinit var babyEar: Copies
    private lateinit var ball: Copies
    private lateinit var strand: Copies
    private lateinit var button: Copies
    private lateinit var nest: Copies
    private lateinit var home: Copies
    private lateinit var slider: Copies
    private lateinit var tooth: Copies
    private lateinit var needle: Copies
    private lateinit var eyelet: Copies
    private lateinit var paw: Copies
    private lateinit var loose: Copies
    private lateinit var tassel: Copies
    private lateinit var spark: Copies
    private lateinit var blot: Copies

    private var clock = 0f
    private var jumper = Jumper(Pattern.STRIPES, Yarn.CHERRY, Yarn.CREAM)
    // The colours of the light, easing from one blanket's to the next.
    private val far = FloatArray(3)
    private val sun = FloatArray(3)
    private val shade = FloatArray(3)
    private val shadow = FloatArray(3)
    private var lit = false
    // What the camera sees of the blanket this frame.
    private var seenX = 0f
    private var seenWide = 9f

    private class Kit(cast: Cast, b: Blanket) {
        private val name = b.name.lowercase()
        val look = lookOf(b)
        val props = arrayOf(null, cast.of("$name-tree"), cast.of("$name-bush"), cast.of("$name-bloom"))
        val small = cast.of(look.small)
        val big = cast.of(look.big)
        val rafts = arrayOf(cast.of("raft-1"), cast.of("raft-$name-2"), cast.of("raft-$name-3"))
    }

    private val sx = FloatArray(SPARKS); private val sy = FloatArray(SPARKS); private val sz = FloatArray(SPARKS)
    private val sdx = FloatArray(SPARKS); private val sdy = FloatArray(SPARKS); private val sdz = FloatArray(SPARKS)
    private val left = FloatArray(SPARKS); private val dye = IntArray(SPARKS)
    private var nextSpark = 0

    /** Call for every new context: after a lost one, nothing from before is left. */
    fun create() {
        things = Program(THING_VERTEX, THING_FRAGMENT)
        shadows = Program(THING_VERTEX.defining("SHADOW"), SHADOW_FRAGMENT)
        ground = Program(GROUND_VERTEX, GROUND_FRAGMENT)
        if (!::stitches.isInitialized) stitches = picture("knit")
        stitch = upload(stitches, round = true)
        wearing = null
        grounds.fill(0)
        cast.create()
        strips = Blanket.entries.map { cast.of("strip-${it.name}", Layer.FLAT, strip()) }
        body = cast.of("purl-body"); trim = cast.of("purl-trim"); head = cast.of("purl-head"); ear = cast.of("purl-ear")
        foot = cast.of("purl-foot"); arm = cast.of("purl-arm"); baby = cast.of("knit-body"); babyEar = cast.of("knit-ear")
        strand = cast.of("strand"); button = cast.of("button"); nest = cast.of("nest"); spark = cast.of("spark", Layer.LIGHT)
        tassel = cast.of("tassel", Layer.LIGHT); home = cast.of("home"); ball = cast.of("wool-ball")
        kits = Blanket.entries.map { Kit(cast, it) }
        slider = cast.of("slider"); tooth = cast.of("tooth", Layer.LIGHT); needle = cast.of("needle"); eyelet = cast.of("eyelet", Layer.LIGHT)
        paw = cast.of("paw"); loose = cast.of("loose", Layer.LIGHT); blot = cast.of("blot", Layer.SHADE)
        glEnable(GL_CULL_FACE)
    }

    fun resize(w: Int, h: Int) = glViewport(0, 0, w, h)

    fun wear(j: Jumper) { jumper = j }

    // ---- What is where

    fun draw(run: Run, camera: Camera, dt: Float) {
        clock = (clock + dt) % 1000f
        cast.clear()
        see(camera)
        val here = floor(camera.z).toInt()
        val t = run.time
        for (r in here - camera.nearRow..min(here + camera.farRow, run.rows.size - 1)) {
            val gone = if (run.journey == null) run.undone - r else -1f
            if (gone >= 1f) continue
            if (r < 0) { edgeRow(run.rows[0].blanket, r, gone) } else row(run.rows[r], r, t, gone, (r * 0.35f + clock) % 1000f)
            if (gone > 0f) loosened(run.rows[max(0, r)].blanket, r, gone)
        }
        if (run.journey != null) {
            val z = -(run.lastRow + HOME_BASKET).toFloat()
            home.add(0f, 0f, z, wide = 1f, tall = 1f + if (run.phase == Phase.HOME) 0.05f * sin(run.since * 14f) * max(0f, 1f - run.since / 2f) else 0f)
        }
        for (i in run.knits.indices) {
            val k = run.knits[i]
            if (k.z < here - camera.nearRow || k.z > here + camera.farRow) continue
            if (k.fate == Fate.TUCKED && k.resting && run.rows[min(k.spot.row, run.rows.size - 1)].ground != Ground.NEST && run.journey == null) continue
            if (k.fate == Fate.GONE && k.resting) continue
            knit(k, run, i)
        }
        purl(run)
        string(run)
        sparks(dt)
        show(run.rows[run.purl.spot.row].blanket, camera, dt)
    }

    fun draw(meadow: Meadow, camera: Camera, dt: Float) {
        clock = (clock + dt) % 1000f
        cast.clear()
        see(camera)
        for (r in -camera.nearRow..min(camera.farRow, meadow.rows.size - 1)) if (r < 0) lay(Blanket.MEADOW, r and 1, 0f, r, -1f, 1f, 0f) else row(meadow.rows[r], r, 0f, -1f, 0f)
        home.add(-3.3f, 0f, -8.2f, 0.25f, wide = 0.95f)
        for (i in meadow.knits.indices) {
            val k = meadow.knits[i]
            baby(k.x, k.y, -k.z, k.facing, woolOf(k.number), k, 0f, i, 0f)
        }
        val p = meadow.purl
        val wave = sin(clock * 1.7f)
        rabbit(p.x, p.y, -p.z, p.facing + 0.03f * sin(clock * 0.6f), p, 0f, 0.05f * wave, 1f)
        show(Blanket.MEADOW, camera, dt)
    }

    private fun see(c: Camera) { seenX = c.x; seenWide = c.wide }
    private fun seen(x: Float, spare: Float) = abs(x - seenX) < seenWide + spare

    /** A row before the first: only trees. */
    private fun edgeRow(b: Blanket, r: Int, gone: Float) {
        lay(b, if (r and 1 == 0) 0 else 1, 0f, r, gone, 1f, 0f)
        val kit = kits[b.ordinal]
        for (c in -9..9) if (scatter(r * 57 + c) % 100 < 55 && here(c.toFloat(), r, gone)) kit.props[1 + scatter(r * 31 + c) % 3]!!.add(c.toFloat(), 0f, -r.toFloat(), scatter(c + r) % 7 * 0.1f - 0.3f)
    }

    /** Lays a strip of ground. A row coming undone gets shorter from one side. */
    private fun lay(b: Blanket, strip: Int, y: Float, r: Int, gone: Float, bright: Float, slid: Float) {
        val f = gone.coerceIn(0f, 1f)
        val left = if (r and 1 == 0) -HALF + 2 * HALF * f else -HALF
        val right = if (r and 1 == 0) HALF else HALF - 2 * HALF * f
        strips[b.ordinal].strip(slid.mod(4f), y, -r.toFloat(), strip, left, right, bright)
        val fringe = lookOf(b).fringe
        if (left == -HALF && seen(-HALF, 1f)) tassel.add(-HALF, 0f, -r.toFloat(), HALF_TURN, fringe)
        if (right == HALF && seen(HALF, 1f)) tassel.add(HALF, 0f, -r.toFloat(), 0f, fringe)
    }

    /** Whether something at [x] is still on a row that is [gone] from 0 to 1. */
    private fun here(x: Float, r: Int, gone: Float): Boolean {
        if (!seen(x, 1.6f)) return false
        if (gone <= 0f) return true
        return if (r and 1 == 0) x > -HALF + 2 * HALF * gone + 0.4f else x < HALF - 2 * HALF * gone - 0.4f
    }

    private fun row(row: Row, r: Int, t: Float, gone: Float, wave: Float) {
        val b = row.blanket
        val kit = kits[b.ordinal]
        val z = -r.toFloat()
        when (row.ground) {
            Ground.GRASS -> { lay(b, if (scatter(r) % 3 == 0) 1 else 0, 0f, r, gone, if (r and 1 == 0) 1f else 0.955f, (scatter(r) % 4).toFloat()); plants(row, r, kit, gone) }
            Ground.NEST, Ground.HOME -> { lay(b, 7, 0f, r, gone, 1f, 0f); plants(row, r, kit, gone) }
            Ground.ROAD -> {
                lay(b, STRIP_ROAD, -0.05f, r, gone, 1f, r % 2 * 0.5f)
                for (i in row.starts.indices) {
                    val x = row.place(i, t)
                    if (!here(x, r, gone)) continue
                    val c = if (row.longs[i] == b.big) kit.big else kit.small
                    val shake = 0.014f * sin(clock * 23f + i * 2f)
                    c.add(x, -0.05f + abs(shake), z, if (row.speed > 0) 0f else HALF_TURN, kit.look.cars[row.looks[i] % kit.look.cars.size], roll = shake * 0.6f, floor = -0.05f)
                }
            }
            Ground.STREAM -> {
                lay(b, 3, -0.24f, r, gone, 1f, -row.speed * t * 1.0f)
                for (i in row.starts.indices) {
                    val x = row.place(i, t)
                    if (!here(x, r, gone)) continue
                    val long = row.longs[i].toInt()
                    kit.rafts[long - 1].add(x, 0.02f * sin(clock * 2.2f + i * 1.7f + r), z, tint = if (long == 1) BUTTONS[row.looks[i] % BUTTONS.size] else WHITE, roll = 0.012f * sin(clock * 1.6f + i), floor = -0.24f)
                }
            }
            Ground.ZIP -> zip(row, r, t, gone)
            Ground.NEEDLES -> {
                lay(b, 5, 0f, r, gone, 1f, 0.5f)
                for (c in -EDGE..EDGE) if (here(c.toFloat(), r, gone)) {
                    val up = row.needle(c, t)
                    eyelet.add(c.toFloat(), 0f, z)
                    if (up > 0f) needle.add(c.toFloat(), up * 1.25f - 1.02f, z, 0f, BUTTONS[(c + EDGE) % BUTTONS.size], tall = 1f)
                }
                verge(r, kit, gone)
            }
            Ground.CUSHION -> { lay(b, 6, 0f, r, gone, 1f, 0.5f); paw(row, r, t, gone); verge(r, kit, gone) }
            Ground.LOOSE -> {
                lay(b, STRIP_ROAD, PIT, r, gone, 0.42f, 0f)
                for (c in -EDGE..EDGE) if (here(c.toFloat(), r, gone)) square(row, c, z, t, b)
                verge(r, kit, gone)
                for (s in -1..1 step 2) for (c in EDGE + 1..11) if (here(s * c.toFloat(), r, gone)) loose.add(s * c.toFloat(), 0f, z, tint = LOOSE_WOOL[(c + r) and 1], floor = PIT)
            }
        }
        if (row.button != NOBODY && here(row.button.toFloat(), r, gone)) {
            button.add(row.button.toFloat(), levelOf(row.ground) + 0.04f * sin(clock * 3f + r), z, 0.7f * sin(clock * 2f + r), BUTTONS[r % BUTTONS.size], 1.2f)
        }
    }

    private fun plants(row: Row, r: Int, kit: Kit, gone: Float) {
        val z = -r.toFloat()
        for (c in -EDGE..EDGE) {
            val p = row.props[c + EDGE]
            if (p == Prop.NONE || !here(c.toFloat(), r, gone)) continue
            kit.props[p.ordinal]!!.add(c.toFloat(), 0f, z, scatter(r * 13 + c) % 10 * 0.12f - 0.6f, wide = 0.92f, tall = 0.82f + scatter(c * 7 + r) % 5 * 0.03f)
        }
        if (row.basket != NOBODY && here(row.basket.toFloat(), r, gone)) nest.add(row.basket.toFloat(), 0f, z)
        verge(r, kit, gone)
    }

    /** What grows past the squares Purl can reach: a hedge right beside them, and a few things further out. */
    private fun verge(r: Int, kit: Kit, gone: Float) {
        for (s in -1..1 step 2) for (c in EDGE + 1..11) {
            val h = scatter(r * 131 + c * s)
            if (c > EDGE + 1 && h % 100 > 26) continue
            val x = s * (c + 0.05f)
            if (here(x, r, gone)) kit.props[if (c == EDGE + 1) 1 + h % 2 else 1 + h % 3]!!.add(x, 0f, -r.toFloat(), h % 10 * 0.12f - 0.6f, wide = 0.92f, tall = 0.82f + h % 4 * 0.04f)
        }
    }

    private fun zip(row: Row, r: Int, t: Float, gone: Float) {
        lay(row.blanket, 4, -0.05f, r, gone, 1f, 0f)
        val z = -r.toFloat()
        val warn = row.warning(t)
        val x = row.slider(t)
        val on = min(HALF, seenWide + 1f)
        var c = floor((seenX - on) * 2).toInt()
        while (c <= (seenX + on) * 2) {
            val at = c * 0.5f
            if (abs(at) < HALF && here(at, r, gone)) {
                val shake = if (warn > 0f && x == NOBODY.toFloat()) 0.05f * warn * sin(clock * 60f + c * 2f) else 0f
                val flash = warn > 0f && sin(clock * 16f) > 0f && x == NOBODY.toFloat()
                tooth.add(at, -0.03f + abs(shake), z + shake, tint = if (flash) 0xFFFFFF else 0xE9C46A, wide = if (flash) 1.35f else 1.15f)
                tooth.add(at + 0.25f, -0.03f + abs(shake), z - shake, tint = if (flash) 0xFFFFFF else 0xE9C46A, wide = if (flash) 1.35f else 1.15f)
            }
            c++
        }
        if (x != NOBODY.toFloat() && here(x, r, gone)) slider.add(x, -0.05f, z, if (row.speed > 0) 0f else HALF_TURN, floor = -0.05f)
    }

    private fun paw(row: Row, r: Int, t: Float, gone: Float) {
        val p = row.paw(t)
        if (p < PAW_SHOWS || gone > 0f) return
        val x = row.pawAt(t).toFloat()
        val z = -r.toFloat()
        val near = ((p - PAW_SHOWS) / (PAW_LANDS - PAW_SHOWS)).coerceIn(0f, 1f)
        val lift = ((p - PAW_LIFTS) / 0.14f).coerceIn(0f, 1f)
        val high = if (p < PAW_LANDS) { val f = ((PAW_LANDS - p) / 0.10f).coerceIn(0f, 1f); f * f * 7f } else lift * lift * 7f
        val squash = if (p in PAW_LANDS..PAW_LANDS + 0.06f) 0.86f else 1f
        if (high < 6.9f) paw.add(x, high, z, wide = 1f, tall = squash, floor = if (high > 1f) -9f else 0f)
        val size = if (p < PAW_LANDS) near else 1f - lift
        if (size > 0f && (high > 0.3f)) blot.add(x, 0.02f, z, wide = 0.25f + 0.75f * size + 0.04f * sin(clock * 20f) * near)
    }

    private fun square(row: Row, c: Int, z: Float, t: Float, b: Blanket) {
        val since = if (row.stepped[c + EDGE] < 0f) -1f else t - row.stepped[c + EDGE]
        val tint = LOOSE_WOOL[(c + EDGE + z.toInt()) and 1]
        when {
            since < 0f -> loose.add(c.toFloat(), 0f, z, tint = tint, floor = PIT)
            since < LOOSE_S -> { // sags, and shakes more and more
                val f = since / LOOSE_S
                loose.add(c.toFloat() + 0.03f * f * sin(clock * 50f), -0.05f - 0.07f * f, z, tint = tint, roll = 0.07f * f * sin(clock * 38f + c), floor = PIT)
            }
            since < LOOSE_S + 0.5f -> { val f = (since - LOOSE_S) / 0.5f; loose.add(c.toFloat(), -0.12f - 1.2f * f * f, z, f * 0.8f, tint, 1f - f * 0.7f, floor = -9f) }
            since > MENDED_S - 0.3f -> { val f = (since - MENDED_S + 0.3f) / 0.3f; loose.add(c.toFloat(), 0f, z, tint = tint, wide = f.coerceIn(0.1f, 1f), floor = PIT) }
        }
    }

    /** The loose end of a row coming undone, wriggling as it goes. */
    private fun loosened(b: Blanket, r: Int, gone: Float) {
        val f = gone.coerceIn(0f, 1f)
        val s = if (r and 1 == 0) -1 else 1
        val from = if (s < 0) -HALF + 2 * HALF * f else HALF - 2 * HALF * f
        if (!seen(from, 3f)) return
        var x = from; var y = 0.02f; var z = -r.toFloat()
        val wool = kits[b.ordinal].look.fringe
        for (k in 1..18) {
            val nx = from + s * k * 0.14f
            val loose = min(1f, k / 6f)
            val ny = 0.05f + (0.12f + 0.12f * sin(k * 0.62f + clock * 9f)) * loose
            val nz = -r + 0.22f * sin(k * 0.85f - clock * 7f) * loose
            link(x, y, z, nx, ny, nz, wool, 1.9f)
            x = nx; y = ny; z = nz
        }
    }

    /** A straight piece of wool from one place to another. */
    private fun link(x: Float, y: Float, z: Float, tx: Float, ty: Float, tz: Float, wool: Int, thick: Float = 1f) {
        val dx = tx - x; val dy = ty - y; val dz = tz - z
        val long = sqrt(dx * dx + dy * dy + dz * dz)
        if (long < 0.001f) return
        strand.add(x, y, z, atan2(dx, dz), wool, thick, long * 1.05f, pitch = acos((dy / long).coerceIn(-1f, 1f)))
    }

    // ---- Purl and the Knits

    private fun purl(run: Run) {
        val p = run.purl
        val row = run.rows[p.spot.row]
        if (run.safe > 0f && run.phase == Phase.PLAYING && sin(clock * 30f) < -0.2f) return
        val z = -p.z
        if (run.phase == Phase.ROLLING || (run.phase == Phase.OUT && run.since < 60f)) {
            val y = if (run.phase == Phase.OUT) max(0f, sin(min(1f, run.since / 0.6f) * PI.toFloat())) * 0.8f else p.y
            ball.add(p.x, y, z, clock * 3f % CIRCLE, jumper.main.color, 1f, pitch = if (run.phase == Phase.OUT) min(run.since, 0.6f) * 9f else clock * 14f % CIRCLE)
            return
        }
        val cheer = if (run.phase == Phase.HOME) abs(sin(run.since * 6f)) * 0.35f * max(0f, 1f - run.since / 4f) else 0f
        val facing = if (run.phase == Phase.HOME && p.resting) 0.5f else p.facing
        // Tries a shut way: leans that way and back.
        val n = if (run.nudged < 0.16f) sin(run.nudged / 0.16f * PI.toFloat()) * 0.14f else 0f
        rabbit(p.x + run.nudgedWay.dx * n, p.y + cheer + if (p.resting) levelOf(row.ground) + sag(run, p) else 0f, z - run.nudgedWay.dz * n, facing, p, floorOf(row), 0f, 1f)
    }

    private fun floorOf(row: Row) = if (row.ground == Ground.STREAM) 0f else levelOf(row.ground)

    private fun sag(run: Run, h: Hopper): Float {
        val row = run.rows[min(h.spot.row, run.rows.size - 1)]
        if (row.ground != Ground.LOOSE) return 0f
        val c = Math.round(h.spot.at)
        val s = if (c in -EDGE..EDGE) row.stepped[c + EDGE] else -1f
        return if (s < 0f) 0f else -0.05f - 0.07f * ((run.time - s) / LOOSE_S).coerceIn(0f, 1f)
    }

    /** Purl, all her parts. [facing] is in circles. [f] of her hop squashes and stretches her. */
    private fun rabbit(x: Float, y: Float, z: Float, facing: Float, h: Hopper, floor: Float, sway: Float, size: Float) {
        val yaw = facing * CIRCLE
        val f = h.hop
        val up = if (f in 0f..1f) sin(f * PI.toFloat()) else 0f
        val land = if (f in 1f..1.9f) (1.9f - f) / 0.9f else 0f
        val breath = if (h.resting) 0.012f * sin(clock * 3.2f) else 0f
        val tall = (1f + 0.13f * up - 0.20f * land * land + breath) * SIZE * size
        val wide = (1f - 0.06f * up + 0.11f * land * land) * SIZE * size
        val c = cos(yaw); val s = sin(yaw)
        val lean = -0.22f * up
        body.add(x, y + 0.05f * tall, z, yaw, WHITE, wide, tall, lean, floor = floor)
        trim.add(x, y + 0.05f * tall, z, yaw, jumper.second.color, wide, tall, lean, floor = floor)
        val hy = y + 0.40f * tall; val hz = -0.02f - 0.07f * up
        head.add(x + s * hz, hy, z + c * hz, yaw + sway, WHITE, wide, tall, lean * 0.5f + 0.03f * sin(clock * 1.3f), sway, floor)
        val flop = 0.12f - 0.75f * up * (if (f < 0.5f) 1f else -0.6f) + 0.30f * land
        for (k in -1..1 step 2) {
            val ex = k * 0.115f * wide; val ez = 0.0f + hz
            val twitch = if ((clock + k).mod(4.3f) < 0.16f) 0.22f else 0f
            ear.add(x + c * ex + s * ez, hy + 0.355f * tall, z - s * ex + c * ez, yaw + sway, WHITE, wide, tall, flop + twitch * k, -k * (0.17f + 0.10f * land), floor)
            val step = 0.09f * up * k
            val fx = k * 0.105f * wide; val fz = -0.02f + step + 0.10f * up
            foot.add(x + c * fx + s * fz, y + 0.02f * up, z - s * fx + c * fz, yaw, WHITE, wide, tall, 0.7f * up, floor = floor)
            val ax = k * 0.185f * wide
            arm.add(x + c * ax, y + 0.355f * tall, z - s * ax, yaw + if (k < 0) HALF_TURN else 0f, jumper.main.color, wide, tall, (if (k < 0) 1f else -1f) * (0.1f - 0.5f * up), 0.25f + 1.5f * up + if (size < 0f) 1f else 0f, floor)
        }
    }

    private fun knit(k: Knit, run: Run, i: Int) {
        val row = run.rows[k.spot.row.coerceIn(0, run.rows.size - 1)]
        var dx = 0f; var dz = 0f
        if (k.fate == Fate.FOLLOWING && k.behind == 0) { // round Purl's feet
            val place = run.string.indexOf(k)
            dx = GATHER_X[place % GATHER_X.size]; dz = GATHER_Z[place % GATHER_Z.size]
            val near = k.hop.coerceIn(0f, 1f); dx *= near; dz *= near
        }
        val basket = k.fate == Fate.TUCKED && k.resting
        val atHome = basket && run.journey != null && k.spot.row > run.lastRow
        val y = if (atHome) 0.52f else if (basket) 0.18f else k.y + if (k.resting) levelOf(row.ground) + sag(run, k) else 0f
        if (basket) { dx += (k.number % 3 - 1) * if (atHome) 0.42f else 0.15f; dz += (k.number % 2) * if (atHome) 0.2f else 0.1f }
        // One that waits jumps up and down to be seen.
        val call = if (k.fate == Fate.WAITING && k.resting) max(0f, sin(clock * 5f + i * 2f)) * 0.22f * (if ((clock + i).mod(2.2f) < 1.3f) 1f else 0f) else 0f
        val facing = if (basket || k.fate == Fate.WAITING) 0.5f + 0.05f * sin(clock + i) else k.facing
        baby(k.x + dx, y + call, -k.z + dz, facing, woolOf(k.number), k, call, i, floorOf(row))
    }

    private fun baby(x: Float, y: Float, z: Float, facing: Float, wool: Int, h: Hopper, call: Float, i: Int, floor: Float) {
        val yaw = facing * CIRCLE
        val f = h.hop
        val up = if (f in 0f..1f) sin(f * PI.toFloat()) else call * 2f
        val land = if (f in 1f..1.9f) (1.9f - f) / 0.9f else 0f
        val tall = (1f + 0.14f * up - 0.18f * land + 0.02f * sin(clock * 4f + i)) * BABY; val wide = (1f - 0.05f * up + 0.1f * land) * BABY
        baby.add(x, y, z, yaw, wool, wide, tall, floor = floor)
        val c = cos(yaw)
        val s = sin(yaw)
        for (k in -1..1 step 2) {
            val ex = k * 0.09f * wide
            babyEar.add(x + c * ex, y + 0.36f * tall, z - s * ex, yaw, wool, wide, tall, 0.1f - 0.5f * up + 0.3f * land, -k * 0.2f, floor)
        }
    }

    /** The string that ties the Knits on, hanging a little between one and the next. */
    private fun string(run: Run) {
        if (run.phase == Phase.OUT) return
        var x = run.purl.x; var y = run.purl.y + 0.24f; var z = -run.purl.z + 0.12f
        for (i in run.string.indices) {
            val k = run.string[i]
            if (k.behind == 0 && k.resting) continue
            val tx = k.x; val ty = k.y + 0.2f; val tz = -k.z
            val long = abs(tx - x) + abs(tz - z)
            var px = x; var py = y; var pz = z
            for (n in 1..LINKS) {
                val f = n / LINKS.toFloat()
                val nx = x + (tx - x) * f; val nz = z + (tz - z) * f
                val ny = max(0.04f, y + (ty - y) * f - (1f - (2 * f - 1) * (2 * f - 1)) * 0.22f / max(0.8f, long))
                link(px, py, pz, nx, ny, nz, jumper.main.color)
                px = nx; py = ny; pz = nz
            }
            x = tx; y = ty; z = tz
        }
    }

    // ---- Fluff

    /** Lets [count] tufts fly from a place, [row]s up the blanket. */
    fun fluff(count: Int, x: Float, row: Float, wool: Int, wild: Float) {
        repeat(count) {
            val k = nextSpark; nextSpark = (nextSpark + 1) % SPARKS
            val a = scatter(nextSpark * 7 + it + (clock * 100).toInt()) % 628 / 100f
            val v = wild * (0.6f + scatter(k * 13 + it) % 50 / 100f)
            sx[k] = x; sy[k] = 0.1f; sz[k] = -row
            sdx[k] = cos(a) * v; sdz[k] = sin(a) * v * 0.7f; sdy[k] = wild * 1.1f + scatter(k + it * 5) % 100 / 80f
            left[k] = 0.55f; dye[k] = wool
        }
    }

    private fun sparks(dt: Float) {
        for (k in 0 until SPARKS) {
            if (left[k] <= 0f) continue
            left[k] -= dt
            sdy[k] -= 9f * dt
            sx[k] += sdx[k] * dt; sy[k] = max(0f, sy[k] + sdy[k] * dt); sz[k] += sdz[k] * dt
            val size = (left[k] / 0.55f).coerceIn(0f, 1f)
            spark.add(sx[k], sy[k], sz[k], k.toFloat(), dye[k], 0.35f + 0.75f * size * size, pitch = left[k] * 9f)
        }
    }

    // ---- Drawing

    private fun show(b: Blanket, camera: Camera, dt: Float) {
        light(b, dt)
        // Only what a blanket needs is loaded before it's first seen; the rest follows, one a frame.
        for (i in strips.indices) if (strips[i].count > 0 && grounds[i] == 0) loadGround(i)
        if (!cast.loadOne()) for (i in grounds.indices) if (grounds[i] == 0) { loadGround(i); break }
        cast.send()
        triangles = cast.triangles
        glClearColor(far[0], far[1], far[2], 1f)
        glClear(GL_COLOR_BUFFER_BIT or GL_DEPTH_BUFFER_BIT or GL_STENCIL_BUFFER_BIT)
        glEnable(GL_DEPTH_TEST)
        world(ground, camera)
        for (i in strips.indices) if (strips[i].count > 0) { glBindTexture(GL_TEXTURE_2D, grounds[i]); cast.draw(strips[i]) }
        shadows(camera)
        world(things, camera)
        glUniform1f(things.at("uAlpha"), 1f)
        if (wearing != jumper) { if (worn != 0) { gone[0] = worn; glDeleteTextures(1, gone, 0) }; worn = upload(knitted(jumper, stitches), round = false); wearing = jumper }
        glBindTexture(GL_TEXTURE_2D, worn)
        cast.draw(body)
        glBindTexture(GL_TEXTURE_2D, stitch)
        for (i in cast.all.indices) { val c = cast.all[i]; if (c !== body && (c.layer == Layer.SOLID || c.layer == Layer.LIGHT)) cast.draw(c) }
    }

    private val gone = IntArray(1)

    private fun loadGround(i: Int) { grounds[i] = upload(picture("ground-${Blanket.entries[i].name.lowercase()}"), round = false) }

    private fun light(b: Blanket, dt: Float) {
        val l = lookOf(b)
        val k = if (lit) min(1f, dt * 1.6f) else 1f
        lit = true
        ease(far, l.far, k); ease(sun, l.sun, k); ease(shade, l.shade, k); ease(shadow, l.shadow, k)
    }

    /** The next picture starts in its own light, without easing from the last. */
    fun cut() { lit = false; left.fill(0f) }

    private fun ease(c: FloatArray, to: Int, k: Float) { for (i in 0..2) c[i] += ((to shr 16 - 8 * i and 255) / 255f - c[i]) * k }

    private fun world(p: Program, camera: Camera) {
        glUseProgram(p.id)
        glUniformMatrix4fv(p.at("uView"), 1, false, camera.matrix, 0)
        glUniform3fv(p.at("uSun"), 1, sun, 0)
        glUniform3fv(p.at("uShade"), 1, shade, 0)
        glUniform3fv(p.at("uFar"), 1, far, 0)
        glUniform2f(p.at("uFade"), -camera.z - camera.farRow * 0.62f, -camera.z - camera.farRow - 0.3f)
    }

    private fun shadows(camera: Camera) {
        world(shadows, camera)
        glUniform4f(shadows.at("uShadow"), shadow[0], shadow[1], shadow[2], 0.34f)
        glEnable(GL_BLEND)
        glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA)
        glEnable(GL_STENCIL_TEST)
        glStencilFunc(GL_EQUAL, 0, 0xFF) // each pixel darkens once, however many shadows cross it
        glStencilOp(GL_KEEP, GL_KEEP, GL_INCR)
        glDepthMask(false)
        glDisable(GL_CULL_FACE)
        cast.draw(Layer.SOLID)
        cast.draw(Layer.SHADE)
        glEnable(GL_CULL_FACE)
        glDepthMask(true)
        glDisable(GL_STENCIL_TEST)
        glDisable(GL_BLEND)
    }

    /** One hop of ground, a square from x 0 to 1: a soft ridge, so that the rows show. */
    private fun strip(): Model {
        val shape = floatArrayOf(-0.5f, -0.62f, -0.5f, -0.07f, -0.43f, 0f, 0.43f, 0f, 0.5f, -0.07f, 0.5f, -0.62f)
        val v = ByteBuffer.allocateDirect(5 * 4 * Model.STRIDE).order(ByteOrder.nativeOrder())
        val n = ByteBuffer.allocateDirect(5 * 6 * 2).order(ByteOrder.nativeOrder())
        for (k in 0 until 5) {
            val z0 = shape[2 * k]; val y0 = shape[2 * k + 1]; val z1 = shape[2 * k + 2]; val y1 = shape[2 * k + 3]
            val long = sqrt((z1 - z0) * (z1 - z0) + (y1 - y0) * (y1 - y0))
            val ny = (z1 - z0) / long; val nz = -(y1 - y0) / long
            for (i in 0..3) {
                v.putFloat((i and 1).toFloat()); v.putFloat(if (i < 2) y0 else y1); v.putFloat(if (i < 2) z0 else z1)
                v.put(0); v.put((ny * 127).toInt().toByte()); v.put((nz * 127).toInt().toByte()); v.put(0)
                repeat(4) { v.put(-1) }
            }
            for (i in intArrayOf(0, 2, 1, 1, 2, 3)) n.putShort((4 * k + i).toShort())
        }
        v.flip(); n.flip()
        return Model(v, n, 30)
    }

    private companion object {
        const val WHITE = 0xFFFFFF
        const val HALF_TURN = PI.toFloat()
        const val BABY = 1.02f
        val LOOSE_WOOL = intArrayOf(0xFFF6E0, 0xCFE9F2)
        // Where the Knits stand round Purl.
        val GATHER_X = floatArrayOf(-0.34f, 0.34f, 0f, -0.42f, 0.42f, -0.2f, 0.2f, 0f)
        val GATHER_Z = floatArrayOf(0.22f, 0.24f, 0.40f, -0.12f, -0.10f, 0.46f, 0.48f, -0.34f)
    }
}
