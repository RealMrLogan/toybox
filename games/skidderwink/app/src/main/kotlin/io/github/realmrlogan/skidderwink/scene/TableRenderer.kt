package io.github.realmrlogan.skidderwink.scene

import android.opengl.GLES30.*
import io.github.realmrlogan.gamekit.gl.Mesh
import io.github.realmrlogan.gamekit.gl.Model
import io.github.realmrlogan.gamekit.gl.Program
import io.github.realmrlogan.gamekit.gl.color
import io.github.realmrlogan.gamekit.gl.defining
import io.github.realmrlogan.skidderwink.play.Body
import io.github.realmrlogan.skidderwink.play.Car
import io.github.realmrlogan.skidderwink.play.FASTEST
import io.github.realmrlogan.skidderwink.play.Place
import io.github.realmrlogan.skidderwink.play.RAILS_LONG
import io.github.realmrlogan.skidderwink.play.Race
import io.github.realmrlogan.skidderwink.play.Ride
import io.github.realmrlogan.skidderwink.play.Spot
import io.github.realmrlogan.skidderwink.play.Thing
import io.github.realmrlogan.skidderwink.play.Track
import io.github.realmrlogan.skidderwink.play.WARN_S
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

/** A picture as it goes to the graphics chip: four bytes for each pixel. */
class Picture(val wide: Int, val high: Int, val bytes: ByteBuffer)

private const val TABLE_X = 36f         // half of the table's picture
private const val TABLE_Z = 24f
private const val CAR = 1.32f           // how much larger than its model a car is
private const val PIN = 0.56f * CAR     // from the middle of a car to its pin in the slot, which its tail swings about
private const val HOVER = 3.2f        // how high the paw waits
private const val AWAY = 17f          // and how high it is out of sight
private const val BITS = 90
private const val HALF_TURN = PI.toFloat()

/**
 * Draws a [Race] with OpenGL ES 3: the table and the shadows on it, the road, and then every kind of thing in one draw call each.
 * All calls must come from the thread that owns the OpenGL context.
 */
class TableRenderer(read: (String) -> ByteArray, private val picture: (String) -> Picture) {
    private lateinit var things: Program
    private lateinit var thingShadows: Program
    private lateinit var roads: Program
    private lateinit var roadShadows: Program
    private lateinit var table: Program
    private lateinit var blobs: Program
    private var tableVao = 0
    private var tablePicture = 0
    private var roadPicture = 0
    private val copies = Copies(read)
    private var blob: Batch? = null
    private var road: Mesh? = null
    private var roadTriangles = 0
    private var shownTrack: Track? = null
    private var shownPlace: Place? = null
    private var scenery: Scenery? = null
    private var clock = 0f
    /** Triangles in the last picture, for the debug read-out. */
    var triangles = 0; private set

    // The models of a race, looked up once.
    private lateinit var gantry: Batch
    private lateinit var lamp: Batch
    private lateinit var rail: Batch
    private lateinit var signal: Batch
    private lateinit var loco: Batch
    private lateinit var wagon: Batch
    private lateinit var paw: Batch
    private lateinit var pillar: Batch
    private lateinit var puff: Batch
    private lateinit var spark: Batch
    private lateinit var stand: Batch
    private lateinit var pointer: Batch
    private var lying: List<Batch> = emptyList()
    private lateinit var bodies: List<Batch?>

    // Puffs of smoke and sparks. A fixed number, used again and again.
    private val bitX = FloatArray(BITS); private val bitY = FloatArray(BITS); private val bitZ = FloatArray(BITS)
    private val bitVx = FloatArray(BITS); private val bitVy = FloatArray(BITS); private val bitVz = FloatArray(BITS)
    private val bitAge = FloatArray(BITS) { 9f }; private val bitLife = FloatArray(BITS) { 1f }; private val bitSize = FloatArray(BITS)
    private val bitColor = IntArray(BITS); private val bitStar = BooleanArray(BITS)
    private var nextBit = 0
    private var luck = 7

    fun create() {
        things = Program(THING_VERTEX, THING_FRAGMENT); thingShadows = Program(THING_VERTEX.defining("SHADOW"), SHADOW_FRAGMENT)
        roads = Program(ROAD_VERTEX, ROAD_FRAGMENT); roadShadows = Program(ROAD_VERTEX.defining("SHADOW"), SHADOW_FRAGMENT)
        table = Program(TABLE_VERTEX, TABLE_FRAGMENT); blobs = Program(BLOB_VERTEX, BLOB_FRAGMENT)
        val id = IntArray(1); glGenVertexArrays(1, id, 0); tableVao = id[0]
        copies.create()
        road = null; shownTrack = null; shownPlace = null; tablePicture = 0
        roadPicture = upload(picture("road"), GL_CLAMP_TO_EDGE, GL_REPEAT)
        bodies = Body.entries.map { copies.batch(it.model) }
        lamp = copies.batch("lamp"); puff = copies.batch("puff", casts = false); spark = copies.batch("spark", casts = false)
        pillar = copies.batch("pillar"); paw = copies.batch("paw"); rail = copies.batch("rail", casts = false); signal = copies.batch("signal")
        loco = copies.batch("loco"); wagon = copies.batch("wagon"); stand = copies.batch("stand"); pointer = copies.batch("pointer", casts = false)
        blob = Batch(Mesh.upload(blobModel(), 5), casts = false).also { copies.all += it }
        glEnable(GL_CULL_FACE)
    }

    fun resize(w: Int, h: Int) = glViewport(0, 0, w, h)

    private fun upload(p: Picture, across: Int, along: Int): Int {
        val id = IntArray(1); glGenTextures(1, id, 0)
        glBindTexture(GL_TEXTURE_2D, id[0])
        glTexImage2D(GL_TEXTURE_2D, 0, GL_RGBA, p.wide, p.high, 0, GL_RGBA, GL_UNSIGNED_BYTE, p.bytes)
        glGenerateMipmap(GL_TEXTURE_2D)
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, GL_LINEAR_MIPMAP_LINEAR); glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, GL_LINEAR)
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_S, across)
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_T, along)
        return id[0]
    }

    /** A disc that is dark in its middle. */
    private fun blobModel(): Model {
        val n = 14
        val p = ByteBuffer.allocateDirect((n + 1) * Model.STRIDE).order(ByteOrder.nativeOrder()); val o = ByteBuffer.allocateDirect(n * 6).order(ByteOrder.nativeOrder())
        for (i in 0..n) {
            val a = 2 * HALF_TURN * i / n; val r = if (i == n) 0f else 1f
            p.putFloat(cos(a) * r); p.putFloat(0f); p.putFloat(sin(a) * r)
            p.put(0); p.put(126); p.put(0); p.put(0); p.put(0); p.put(0); p.put(0); p.put(if (i == n) -1 else 0)
        }
        for (i in 0 until n) { o.putShort(n.toShort()); o.putShort(((i + 1) % n).toShort()); o.putShort(i.toShort()) }
        p.flip(); o.flip()
        return Model(p, o, n * 3)
    }

    /** Builds what belongs to a track, once. */
    private fun show(track: Track, place: Place) {
        val look = lookOf(place)
        if (place != shownPlace) {
            if (tablePicture != 0) glDeleteTextures(1, intArrayOf(tablePicture), 0)
            tablePicture = upload(picture(place.name.lowercase()), GL_MIRRORED_REPEAT, GL_MIRRORED_REPEAT)
            shownPlace = place
        }
        if (track === shownTrack) return
        shownTrack = track
        road?.delete()
        val m = Road(track, look).model
        road = Mesh.upload(m, 0); roadTriangles = m.indexCount / 3
        scenery = Scenery(track, look).also { s -> lying = s.things.map { copies.batch(it.prop.model) } }
        gantry = copies.batch(GANTRIES[track.lanes])
        bitAge.fill(9f)
    }

    // ---- A race

    /** [rides] are the cars in the order of [Race.cars]. */
    fun draw(race: Race, place: Place, rides: List<Ride>, camera: Camera, dt: Float) {
        show(race.track, place)
        clock = (clock + dt) % 1000f
        copies.clear()
        val look = lookOf(place)
        gather(race, look, rides, dt)
        paint(look, camera, withRoad = true)
    }

    private fun gather(race: Race, look: Look, rides: List<Ride>, dt: Float) {
        val t = race.track; val s = scenery!!
        for (i in s.things.indices) { val l = s.things[i]; copies.stand(l.x, 0f, l.z, l.yaw); copies.put(lying[i]) }
        for (i in s.towers.indices) {
            val w = s.towers[i]; val n = (w.high / 0.8f + 0.5f).toInt().coerceAtLeast(1); val h = w.high / n
            for (k in 0 until n) { copies.stand(w.x, h * (k + 0.5f), w.z, w.yaw + 0.12f * (k % 2), 0.85f, h); copies.put(pillar, look.bricks[(i + k) % look.bricks.size]) }
        }
        start(race)
        if (t.railsAcrossX != null) train(race)
        for (i in t.spots.indices) if (t.spots[i].thing == Thing.PAW) paw(race, t.spots[i])
        for (i in race.cars.indices) car(race, race.cars[i], rides[i], dt)
        for (i in 0 until race.people) pointer(race, race.cars[i], rides[i])
        bits(dt)
    }

    /** Puts the matrix of something [side] to the right of the road at [s] and [up] from it in [Copies.at], facing along it. */
    private fun onRoad(t: Track, s: Float, side: Float, up: Float, size: Float = 1f, long: Float = size) {
        val i = t.index(s); val m = copies.at
        m[0] = t.rightX[i] * size; m[1] = t.upX[i]; m[2] = -t.aheadX[i] * long; m[3] = t.x[i] + t.rightX[i] * side + t.upX[i] * up
        m[4] = t.rightY[i] * size; m[5] = t.upY[i]; m[6] = -t.aheadY[i] * long; m[7] = t.y[i] + t.rightY[i] * side + t.upY[i] * up + LIFT
        m[8] = t.rightZ[i] * size; m[9] = t.upZ[i]; m[10] = -t.aheadZ[i] * long; m[11] = t.z[i] + t.rightZ[i] * side + t.upZ[i] * up
    }

    /** The gantry, with lamps that go on one by one, and all turn green. */
    private fun start(race: Race) {
        val t = race.track
        onRoad(t, t.line, 0f, -LIFT); copies.put(gantry)
        val lit = if (race.running) 3 else ((race.time + 2.7f) / 0.9f).toInt()
        for (k in 0..2) {
            val c = if (race.running && race.time < 2.5f) 0x5CF06A else if (!race.running && k <= lit) 0xFF4A38 else 0x5A3A3A
            onRoad(t, t.line, (k - 1) * 0.85f, 3.62f); copies.put(lamp, c, glow = if (c == 0x5A3A3A) 0f else 0.85f)
        }
    }

    private fun train(race: Race) {
        val t = race.track; val across = t.railsAcrossX!!; val at = t.railsAt; val yaw = if (across) HALF_TURN else -HALF_TURN / 2
        fun place(along: Float, y: Float, aside: Float = 0f, turned: Float = yaw) = if (across) copies.stand(at + aside, y, along, turned) else copies.stand(along, y, at + aside, turned)
        var d = -RAILS_LONG + 1f
        while (d < RAILS_LONG) { place(d, 0.02f); copies.put(rail); d += 2f }
        val front = race.train(race.time)
        place(front - 1.6f, 0.17f); copies.put(loco)
        for (k in 0..1) { place(front - 4.7f - 3f * k, 0.17f); copies.put(wagon, if (k == 0) 0x3E7FC4 else 0xE4483B) }
        if (race.running && (clock * 7).toInt() != ((clock - 0.017f) * 7).toInt()) bit(if (across) at else front - 0.8f, 2.6f, if (across) front - 0.8f else at, 0f, 2.2f, 0f, 0xFFFFFF, 0.9f, 1.1f, false)
        for (i in t.spots.indices) {
            val p = t.spots[i]; if (p.thing != Thing.TRAIN) continue
            val warns = race.running && race.warns(p); val on = (clock * 5).toInt() % 2
            for (side in -1..1 step 2) {
                onRoad(t, p.mid - 1.7f, side * (t.wide / 2 + 0.55f), -LIFT)
                val x = copies.at[3]; val z = copies.at[11]; val i2 = t.index(p.mid); val turned = atan2(-t.aheadX[i2], -t.aheadZ[i2])
                copies.stand(x, 0f, z, turned); copies.put(signal)
                for (k in 0..1) {
                    val c = if (warns && k == on) 0xFF3B2A else 0x6A2A2A; val o = (k - 0.5f) * 0.44f
                    copies.stand(x + o * cos(turned) + 0.1f * sin(turned), 1.15f, z - o * sin(turned) + 0.1f * cos(turned), 0f, 0.42f); copies.put(lamp, c, glow = if (warns && k == on) 1f else 0f)
                }
            }
        }
    }

    /** It swings in over the table, waits above the road for a moment, and comes down. */
    private fun paw(race: Race, p: Spot) {
        val t = race.track; val i = t.index(p.mid); val down = race.paw(p, race.time); val comes = race.pawIn(p, race.time)
        val up = when {
            down > 0f -> HOVER * (1 - down)
            comes < 0f -> -comes / 0.6f * AWAY
            comes > WARN_S -> return
            else -> HOVER + (AWAY - HOVER) * ((comes - 0.7f) / 0.6f).coerceIn(0f, 1f) + 0.25f * sin(clock * 14f)
        }
        copies.stand(t.x[i], t.y[i] + LIFT + up, t.z[i], 0.25f, 1.15f); copies.put(paw)
        val near = (1 - up / AWAY).coerceIn(0f, 1f)
        copies.stand(t.x[i], t.y[i] + LIFT + 0.14f, t.z[i], 0f, 1.3f + 0.7f * near); copies.put(blob!!, glow = 0.8f * near)
        if (down > 0f && down < 0.6f) for (k in 0..2) bit(t.x[i] + rnd() * 2f, 0.4f, t.z[i] + rnd() * 2f, rnd() * 5f, 1.5f, rnd() * 5f, 0xF2E6D2, 0.7f, 0.5f, false)
    }

    /** Shows whose car it is. */
    private fun pointer(race: Race, c: Car, ride: Ride) {
        val t = race.track; val i = t.index(c.s); val o = t.offset(c.lane, c.s); val up = 2.5f + 0.18f * sin(clock * 6f)
        if (c.ready) copies.stand(t.x[i] + t.rightX[i] * o + t.upX[i] * up, t.y[i] + t.rightY[i] * o + t.upY[i] * up + LIFT, t.z[i] + t.rightZ[i] * o + t.upZ[i] * up, clock * 2f)
        else copies.stand(c.x, c.y + LIFT + up, c.z, clock * 2f)
        copies.put(pointer, ride.coat.first, glow = 0.35f)
    }

    private fun larger() { val m = copies.at; for (r in 0..8 step 4) for (k in 0..2) m[r + k] *= CAR }

    private fun car(race: Race, c: Car, ride: Ride, dt: Float) {
        if (c.safe > 0f && (c.safe * 9).toInt() % 2 == 0 && c.speed < FASTEST * 0.9f) return
        val b = bodies[ride.body.ordinal]!!; val m = copies.at; val t = race.track
        if (!c.ready) {
            val i = t.index(c.s); val head = atan2(-t.aheadX[i], -t.aheadZ[i]) + c.yaw
            copies.stand(c.x, LIFT + 0.05f, c.z, 0f, 0.8f); copies.put(blob!!, glow = 0.45f / (1f + c.y))
            // Rolls about its own length, a little above its wheels.
            val cy = cos(head); val sy = sin(head); val cr = cos(c.roll); val sr = sin(c.roll); val h = 0.42f
            m[0] = cy * cr; m[1] = -cy * sr; m[2] = sy; m[4] = sr; m[5] = cr; m[6] = 0f; m[8] = -sy * cr; m[9] = sy * sr; m[10] = cy
            m[3] = c.x - m[1] * h; m[7] = c.y + LIFT + h - m[5] * h; m[11] = c.z - m[9] * h
            larger()
            copies.put(b, ride.coat.first, ride.coat.second)
            return
        }
        val i = t.index(c.s); val j = (i + 1) % t.size; val f = Track.part(c.s, t.whole, t.size); val o = t.offset(c.lane, c.s)
        // A swap turns the car across the road; a slide swings its tail out.
        val across = (t.offset(c.lane, minOf(c.s + 0.3f, t.whole - 0.01f)) - o) / 0.3f
        val turn = c.tail - if (abs(across) < 2f) across * 0.8f else 0f
        val ca = cos(turn); val sa = sin(turn)
        val ax = t.aheadX[i] * ca - t.rightX[i] * sa; val ay = t.aheadY[i] * ca - t.rightY[i] * sa; val az = t.aheadZ[i] * ca - t.rightZ[i] * sa
        m[0] = t.rightX[i] * ca + t.aheadX[i] * sa; m[4] = t.rightY[i] * ca + t.aheadY[i] * sa; m[8] = t.rightZ[i] * ca + t.aheadZ[i] * sa
        m[1] = t.upX[i]; m[5] = t.upY[i]; m[9] = t.upZ[i]
        m[2] = -ax; m[6] = -ay; m[10] = -az
        val px = t.x[i] + (t.x[j] - t.x[i]) * f + t.rightX[i] * o + t.aheadX[i] * PIN - ax * PIN
        val py = t.y[i] + (t.y[j] - t.y[i]) * f + t.rightY[i] * o + t.aheadY[i] * PIN - ay * PIN + LIFT
        val pz = t.z[i] + (t.z[j] - t.z[i]) * f + t.rightZ[i] * o + t.aheadZ[i] * PIN - az * PIN
        m[3] = px + t.upX[i] * 0.05f; m[7] = py + t.upY[i] * 0.05f; m[11] = pz + t.upZ[i] * 0.05f
        larger()
        copies.put(b, ride.coat.first, ride.coat.second)
        if (t.solid[i]) {
            m[0] *= 0.68f; m[4] *= 0.68f; m[8] *= 0.68f; m[2] *= 1.12f; m[6] *= 1.12f; m[10] *= 1.12f
            m[3] = px + t.upX[i] * 0.045f; m[7] = py + t.upY[i] * 0.045f; m[11] = pz + t.upZ[i] * 0.045f
            copies.put(blob!!, glow = 0.62f)
        }
        val bx = px - ax * 0.9f; val by = py + 0.2f; val bz = pz - az * 0.8f
        if (c.load > 0.72f && t.bend[i] != 0f && rnd() + 0.5f < 28f * dt * minOf(2f, c.load)) bit(bx + rnd() * 0.5f, by, bz + rnd() * 0.5f, -ax * 2f + rnd(), 1.3f, -az * 2f + rnd(), if (c.load > 1f) 0xFFC9A0 else 0xF4F1EA, 0.55f + 0.2f * minOf(1.5f, c.load), 0.5f, false)
        if (c.zip > 0f && rnd() + 0.5f < 40f * dt) bit(bx, by, bz, -ax * 7f + rnd() * 3f, 2f + rnd() * 3f, -az * 7f + rnd() * 3f, if (luck % 2 == 0) 0xFFD23F else 0xFF8A3C, 0.6f, 0.45f, true)
    }

    // ---- Smoke and sparks

    private fun rnd(): Float { luck = luck * 1103515245 + 12345; return (luck ushr 16 and 0x7FFF) / 32768f - 0.5f }

    private fun bit(x: Float, y: Float, z: Float, vx: Float, vy: Float, vz: Float, color: Int, size: Float, life: Float, star: Boolean) {
        val i = nextBit; nextBit = (nextBit + 1) % BITS
        bitX[i] = x; bitY[i] = y; bitZ[i] = z; bitVx[i] = vx; bitVy[i] = vy; bitVz[i] = vz; bitColor[i] = color; bitSize[i] = size; bitLife[i] = life; bitAge[i] = 0f; bitStar[i] = star
    }

    /** A cloud or a shower of stars, [n] of them, from where car [c] is. */
    fun burst(race: Race, c: Car, n: Int, color: Int, speed: Float, star: Boolean) {
        val t = race.track; val i = t.index(c.s); val o = t.offset(c.lane, c.s)
        val x = if (c.ready) t.x[i] + t.rightX[i] * o else c.x; val y = (if (c.ready) t.y[i] else c.y) + 0.6f; val z = if (c.ready) t.z[i] + t.rightZ[i] * o else c.z
        for (k in 0 until n) bit(x, y, z, rnd() * 2 * speed, (0.4f + abs(rnd())) * speed, rnd() * 2 * speed, color, if (star) 0.75f else 0.9f, 0.7f + rnd() * 0.3f, star)
    }

    /** Confetti over the finish line. */
    fun confetti(race: Race) {
        val t = race.track; val i = t.index(t.line)
        for (k in 0 until 40) bit(t.x[i] + rnd() * 8f, t.y[i] + 3.5f, t.z[i] + rnd() * 8f, rnd() * 9f, 4f + 6f * abs(rnd()), rnd() * 9f, CONFETTI[k % CONFETTI.size], 0.7f, 1.5f + rnd() * 0.6f, true)
    }

    private fun bits(dt: Float) {
        for (i in 0 until BITS) {
            if (bitAge[i] >= bitLife[i]) continue
            bitAge[i] += dt
            val k = 1 - bitAge[i] / bitLife[i]; if (k <= 0f) continue
            bitVy[i] += (if (bitStar[i]) -9f else 0.4f) * dt
            bitX[i] += bitVx[i] * dt; bitY[i] = maxOf(0.1f, bitY[i] + bitVy[i] * dt); bitZ[i] += bitVz[i] * dt
            val size = bitSize[i] * if (bitStar[i]) minOf(1f, k * 3) else (0.4f + 0.9f * (1 - k)) * minOf(1f, k * 2.2f)
            copies.stand(bitX[i], bitY[i], bitZ[i], if (bitStar[i]) i + bitAge[i] * 9f else i * 1f, size)
            copies.put(if (bitStar[i]) spark else puff, bitColor[i], glow = if (bitStar[i]) 0.7f else 0.35f)
        }
    }

    // ---- The garage

    fun drawGarage(ride: Ride, camera: Camera, dt: Float) {
        if (shownPlace == null) { tablePicture = upload(picture("rug"), GL_MIRRORED_REPEAT, GL_MIRRORED_REPEAT); shownPlace = Place.RUG }
        clock = (clock + dt) % 1000f
        copies.clear()
        copies.stand(0f, 0f, 0f, camera.turn * 0.6f); copies.put(stand)
        copies.stand(0f, 0.4f, 0f, camera.turn * 0.6f + 0.6f, 1.45f); copies.put(bodies[ride.body.ordinal]!!, ride.coat.first, ride.coat.second)
        paint(lookOf(shownPlace!!), camera, withRoad = false)
    }

    // ---- Painting

    private fun paint(look: Look, camera: Camera, withRoad: Boolean) {
        copies.send()
        glClearColor((look.beyond shr 16 and 255) / 255f, (look.beyond shr 8 and 255) / 255f, (look.beyond and 255) / 255f, 1f)
        glClear(GL_COLOR_BUFFER_BIT or GL_DEPTH_BUFFER_BIT or GL_STENCIL_BUFFER_BIT)
        glDisable(GL_DEPTH_TEST); glDisable(GL_CULL_FACE); glDisable(GL_BLEND)

        glUseProgram(table.id)
        glUniformMatrix4fv(table.at("uView"), 1, false, camera.matrix, 0)
        glUniform2f(table.at("uSize"), TABLE_X, TABLE_Z)
        color(table.at("uTint"), look.tint)
        glActiveTexture(GL_TEXTURE0); glBindTexture(GL_TEXTURE_2D, tablePicture); glUniform1i(table.at("uPicture"), 0)
        glBindVertexArray(tableVao); glDrawArrays(GL_TRIANGLE_STRIP, 0, 4)

        // Each pixel of the table darkens once, however many shadows cross it.
        glEnable(GL_BLEND); glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA)
        glEnable(GL_STENCIL_TEST); glStencilFunc(GL_EQUAL, 0, 0xFF); glStencilOp(GL_KEEP, GL_KEEP, GL_INCR)
        world(thingShadows, look, camera); color(thingShadows.at("uShadow"), look.shadow, 0.36f)
        for (i in copies.all.indices) { val b = copies.all[i]; if (b.casts) copies.draw(b) }
        if (withRoad) { world(roadShadows, look, camera); color(roadShadows.at("uShadow"), look.shadow, 0.36f); road!!.drawMany(0, 0, 1) }
        glDisable(GL_STENCIL_TEST); glDisable(GL_BLEND)

        glEnable(GL_DEPTH_TEST); glEnable(GL_CULL_FACE)
        world(things, look, camera); glUniform3fv(things.at("uGleam"), 1, camera.gleam, 0)
        for (i in copies.all.indices) { val b = copies.all[i]; if (b !== blob) copies.draw(b) }
        if (withRoad) {
            world(roads, look, camera); glUniform3fv(roads.at("uGleam"), 1, camera.gleam, 0)
            glBindTexture(GL_TEXTURE_2D, roadPicture); glUniform1i(roads.at("uPicture"), 0)
            road!!.drawMany(0, 0, 1)
        }

        glEnable(GL_BLEND); glDepthMask(false); glDisable(GL_CULL_FACE)
        world(blobs, look, camera); color(blobs.at("uShadow"), look.shadow, 1f)
        copies.draw(blob!!)
        glDepthMask(true); glDisable(GL_BLEND)
        triangles = copies.triangles + if (withRoad) 2 * roadTriangles else 0
    }

    private fun world(p: Program, look: Look, camera: Camera) {
        glUseProgram(p.id)
        glUniformMatrix4fv(p.at("uView"), 1, false, camera.matrix, 0)
        color(p.at("uLight"), look.light); color(p.at("uShade"), look.shade)
    }

    private companion object {
        val GANTRIES = arrayOf("", "", "gantry-2", "gantry-3", "gantry-4")
        val CONFETTI = intArrayOf(0xE4483B, 0xFFD23F, 0x4FB0E8, 0x7BD06A, 0xF288B4)
    }
}
