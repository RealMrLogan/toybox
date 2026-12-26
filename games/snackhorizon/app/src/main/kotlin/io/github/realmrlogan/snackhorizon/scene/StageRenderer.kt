package io.github.realmrlogan.snackhorizon.scene

import android.opengl.GLES30.*
import io.github.realmrlogan.gamekit.gl.Mesh
import io.github.realmrlogan.gamekit.gl.Model
import io.github.realmrlogan.gamekit.gl.Program
import io.github.realmrlogan.gamekit.gl.color
import io.github.realmrlogan.gamekit.gl.defining
import io.github.realmrlogan.snackhorizon.play.BLOCKS
import io.github.realmrlogan.snackhorizon.play.DARK_DEPTH
import io.github.realmrlogan.snackhorizon.play.Journey
import io.github.realmrlogan.snackhorizon.play.PITCH
import io.github.realmrlogan.snackhorizon.play.Phase
import io.github.realmrlogan.snackhorizon.play.Power
import io.github.realmrlogan.snackhorizon.play.Round
import io.github.realmrlogan.snackhorizon.play.Skin
import io.github.realmrlogan.snackhorizon.play.Stage
import io.github.realmrlogan.snackhorizon.play.State
import io.github.realmrlogan.snackhorizon.play.Thing
import io.github.realmrlogan.snackhorizon.play.WAVE_REACH
import io.github.realmrlogan.snackhorizon.play.WAVE_S
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import kotlin.math.PI
import kotlin.math.sin

private const val MAX_HOLES = 5
private const val COLUMNS = 3       // of four floats, per instance
private const val FLOATS = COLUMNS * 4
private const val MAX_INSTANCES = 1500
private const val EYE_TILT = 0.66f   // radians
private const val SPILL = 10        // ground tiles drawn past the map on stages without streets

/**
 * Draws a [Journey] with OpenGL ES 3. Every kind of thing is one instanced draw call.
 *
 * A hole is a real opening: the ground leaves out the pixels inside it, and nothing but black is behind them.
 * Things falling in are hidden by the ground around the opening, so they look swallowed.
 *
 * All calls must come from the thread that owns the OpenGL context.
 */
class StageRenderer(private val readModel: (name: String) -> ByteArray) {
    private lateinit var things: Program
    private lateinit var shadows: Program
    private lateinit var ground: Program
    private var instanceBuffer = 0
    private val instances: FloatBuffer =
        ByteBuffer.allocateDirect(MAX_INSTANCES * FLOATS * 4).order(ByteOrder.nativeOrder()).asFloatBuffer()

    private var shown: Round? = null
    private var stage: Stage? = null
    private val loaded = HashMap<String, Mesh>()
    private lateinit var tile: Mesh
    private lateinit var edge: Mesh
    private lateinit var rings: Map<Skin, Mesh>
    private lateinit var powers: Map<Power, Mesh>
    private lateinit var rivalRing: Mesh
    private lateinit var eyes: Map<Mood, Mesh>
    private var batches = arrayOf<Batch>()

    private val holes = FloatArray(MAX_HOLES * 4)
    private val holeColors = FloatArray(MAX_HOLES * 3)
    private var holeCount = 0
    private var ownRing = -1 // the player's place among them, if in play
    private var clock = 0f

    /** The look in the player's eyes. */
    private enum class Mood { CALM, HUNGRY, HAPPY, WORRIED }
    private var mood = Mood.CALM
    private var eyesAt = 0
    private var powerAt = 0
    private var powerCount = 0
    private var wavesAt = 0
    private var waveCount = 0

    /** One mesh's share of this frame's instances. */
    private class Batch(val mesh: Mesh, val things: List<Thing>) {
        var first = 0
        var standing = 0 // these come first, and are the ones with shadows
        var count = 0
    }

    /** Call for every new context: after a lost one, nothing from before is left. */
    fun create() {
        things = Program(THING_VERTEX, THING_FRAGMENT)
        shadows = Program(THING_VERTEX.defining("SHADOW"), SHADOW_FRAGMENT)
        ground = Program(GROUND_VERTEX, GROUND_FRAGMENT)
        val id = IntArray(1)
        glGenBuffers(1, id, 0)
        instanceBuffer = id[0]
        loaded.clear()
        stage = null
        shown = null
        rings = Skin.entries.associateWith { read(it.model) }
        powers = Power.entries.associateWith { read("pickup-${it.name.lowercase()}") }
        rivalRing = read("ring-rival")
        eyes = Mood.entries.associateWith { read("eyes-${it.name.lowercase()}") }
        edge = Mesh.upload(plainSquare(PITCH * (BLOCKS + 2 * SPILL)), COLUMNS)
        glEnable(GL_CULL_FACE)
        glClearColor(0f, 0f, 0f, 1f)
    }

    fun resize(w: Int, h: Int) = glViewport(0, 0, w, h)

    fun draw(journey: Journey, camera: Camera, skin: Skin, dt: Float) {
        clock = (clock + dt) % 1000f
        val round = journey.round
        if (round !== shown) open(round)
        gatherHoles(journey, skin)
        fillInstances(journey, camera)

        glClear(GL_COLOR_BUFFER_BIT or GL_DEPTH_BUFFER_BIT or GL_STENCIL_BUFFER_BIT)
        val look = lookOf(round.stage)
        drawGround(round.stage, look, camera)
        // While everything falls in, the ground is almost gone and shadows would only flicker.
        if (round.phase != Phase.COLLAPSING && round.phase != Phase.OUTGROWN) drawShadows(look, camera)
        drawThings(round, look, camera, rings.getValue(skin))
    }

    /** Loads a stage's models and lets the last stage's go. */
    private fun open(round: Round) {
        shown = round
        if (stage != round.stage) {
            loaded.values.forEach(Mesh::delete)
            loaded.clear()
            stage = round.stage
            tile = mesh("ground-${round.stage.name.lowercase()}")
        }
        batches = round.things.groupBy { it.kind }.map { (kind, all) -> Batch(mesh(kind.id), all) }.toTypedArray()
    }

    private fun mesh(name: String) = loaded.getOrPut(name) { read(name) }
    private fun read(name: String) = Mesh.upload(Model.parse(readModel(name)), COLUMNS)

    private fun gatherHoles(journey: Journey, skin: Skin) {
        holeCount = 0
        ownRing = -1
        for (at in journey.round.holes.indices) { val h = journey.round.holes[at]
            if (!h.inPlay || holeCount == MAX_HOLES) continue
            val i = holeCount++
            if (h === journey.round.player) ownRing = i
            holes[4 * i] = h.x; holes[4 * i + 1] = h.z; holes[4 * i + 2] = h.radius
            // A hole that has just come back blinks: nobody can swallow it yet.
            holes[4 * i + 3] = if (h.safe > 0f) 0.4f + 0.3f * sin(clock * 18f) else 1f
            val color = if (i == ownRing) skin.glow else h.color
            holeColors[3 * i] = (color shr 16 and 255) / 255f
            holeColors[3 * i + 1] = (color shr 8 and 255) / 255f
            holeColors[3 * i + 2] = (color and 255) / 255f
        }
    }

    // ---- Instances: every moving part of the frame, written once and sent in one go.

    private var ringsAt = 0
    private var tilesAt = 0
    private var tileCount = 0

    private fun fillInstances(journey: Journey, camera: Camera) {
        val floats = instances
        floats.clear()
        var n = 0
        val floating = journey.stage.floats
        for (at in batches.indices) { val b = batches[at]
            b.first = n
            for (pass in 0..1) {
                for (at in b.things.indices) { val t = b.things[at]
                    if (t.state == State.GONE || (t.state == State.FALLING) != (pass == 1) || n >= MAX_INSTANCES - 600) continue
                    if (!camera.sees(t.x, t.z, t.kind.radius + t.kind.height)) continue
                    put(t, floating)
                    n++
                }
                if (pass == 0) b.standing = n - b.first
            }
            b.count = n - b.first
        }
        ringsAt = n
        for (h in 0 until holeCount) {
            val i = 4 * h
            val own = h == ownRing
            val grown = journey.round.player.sinceGrowth
            val swell = if (own && grown < 0.5f) 1f + 0.18f * sin(grown / 0.5f * PI.toFloat()) else 1f
            instance(holes[i], 0.03f, holes[i + 1], clock * (if (own) 0.9f else -0.7f), 0f, 1f, 0f, holes[i + 2] * swell)
            val bright = holes[i + 3]
            if (own) floats.put(bright).put(bright).put(bright)
            else for (k in 0..2) floats.put(holeColors[3 * h + k] * bright)
            floats.put(1f)
            n++
        }
        powerAt = n
        val pickup = journey.round.pickups
        powerCount = if (pickup.left > 0f) 1 else 0
        if (powerCount > 0) {
            // Blinks for its last three seconds.
            val scale = if (pickup.left < 3f && sin(clock * 16f) < 0f) 1.3f else 1.7f
            instance(pickup.x, 0.6f + 0.3f * sin(clock * 3f), pickup.z, clock * 2f, 0f, 1f, 0f, scale)
            floats.put(1f).put(1f).put(1f).put(1f)
            n++
        }
        wavesAt = n
        if (journey.round.wave < WAVE_S) for (b in batches) if (b.things[0].kind.pushes) for (t in b.things) {
            if (t.state != State.STANDING || !camera.sees(t.x, t.z, WAVE_REACH)) continue
            val spread = journey.round.wave / WAVE_S
            instance(t.x, 0.1f, t.z, 0f, 0f, 1f, 0f, 0.5f + (WAVE_REACH - 0.5f) * spread / 1.2f)
            val light = 1f - spread
            floats.put(0.45f * light).put(0.85f * light).put(light).put(1f)
            n++
        }
        waveCount = n - wavesAt
        eyesAt = n
        if (ownRing >= 0) {
            val me = journey.round.player
            mood = when {
                me.sinceGrowth < 1.2f || journey.round.phase == Phase.COLLAPSING -> Mood.HAPPY
                journey.round.danger -> Mood.WORRIED
                me.sinceBite < 0.5f -> Mood.HUNGRY
                else -> Mood.CALM
            }
            // Floating in the black near the far rim, tipped back to face the camera.
            instance(me.x, 0.02f, me.z - me.radius * 0.5f, 0f, 0f, -1f, EYE_TILT, me.radius * 0.95f)
            floats.put(1f).put(1f).put(1f).put(1f)
            n++
        }
        tilesAt = n
        val spill = if (journey.stage.streets) 0 else SPILL
        for (i in -spill until BLOCKS + spill) for (j in -spill until BLOCKS + spill) {
            val x = (i - (BLOCKS - 1) / 2f) * PITCH
            val z = (j - (BLOCKS - 1) / 2f) * PITCH
            if (n >= MAX_INSTANCES || !camera.sees(x, z, PITCH * 0.71f)) continue
            instance(x, 0f, z, 0f, 0f, 1f, 0f, 1f)
            floats.put(1f).put(1f).put(1f).put(1f)
            n++
        }
        tileCount = n - tilesAt
        floats.flip()
        glBindBuffer(GL_ARRAY_BUFFER, instanceBuffer)
        glBufferData(GL_ARRAY_BUFFER, MAX_INSTANCES * FLOATS * 4, null, GL_STREAM_DRAW) // a fresh block, so the GPU never waits
        glBufferSubData(GL_ARRAY_BUFFER, 0, floats.remaining() * 4, floats)
    }

    private fun put(t: Thing, floating: Boolean) {
        var yaw = t.yaw
        var y = t.y
        if (floating && t.state == State.STANDING) { // drifting in space
            yaw += clock * 0.4f
            y += 0.25f + 0.2f * sin(clock * 1.3f + t.x)
        }
        val shake = if (t.wobble > 0.01f) sin(clock * 34f + t.x) * 0.06f * t.wobble else 0f
        val deep = (-t.y / DARK_DEPTH).coerceIn(0f, 1f)
        instance(t.x, y, t.z, yaw, t.leanX, t.leanZ, t.lean + shake, 1f - 0.35f * deep)
        instances.put(1f).put(1f).put(1f).put(1f + 0.9f * deep) // pulled out long, like everything near a black hole
    }

    private fun instance(x: Float, y: Float, z: Float, yaw: Float, leanX: Float, leanZ: Float, lean: Float, scale: Float) {
        instances.put(x).put(y).put(z).put(yaw).put(leanX).put(leanZ).put(lean).put(scale)
    }

    // ---- Drawing

    private fun drawGround(stage: Stage, look: Look, camera: Camera) {
        use(ground, camera)
        glEnable(GL_DEPTH_TEST)
        glDepthFunc(GL_ALWAYS) // all of it is at height 0, painted in order
        color(ground.at("uTint"), look.edge)
        drawOne(edge)
        glUniform3f(ground.at("uTint"), 1f, 1f, 1f)
        drawMany(tile, tilesAt, tileCount)
    }

    private fun drawShadows(look: Look, camera: Camera) {
        use(shadows, camera)
        color(shadows.at("uShadow"), look.shadow, look.shadowStrength)
        glDisable(GL_DEPTH_TEST) // nothing but ground so far
        glEnable(GL_BLEND)
        glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA)
        glEnable(GL_STENCIL_TEST) // each pixel darkens once, however many shadows cross it
        glStencilFunc(GL_EQUAL, 0, 0xFF)
        glStencilOp(GL_KEEP, GL_KEEP, GL_INCR)
        glDisable(GL_CULL_FACE)
        for (at in batches.indices) { val b = batches[at]; drawMany(b.mesh, b.first, b.standing) }
        glEnable(GL_CULL_FACE)
        glDisable(GL_STENCIL_TEST)
        glDisable(GL_BLEND)
    }

    private fun drawThings(round: Round, look: Look, camera: Camera, ring: Mesh) {
        glEnable(GL_DEPTH_TEST)
        glDepthFunc(GL_LEQUAL)
        use(things, camera)
        glUniform1f(things.at("uAlpha"), 1f)
        color(things.at("uSky"), look.sky)
        color(things.at("uBounce"), look.edge)
        for (at in batches.indices) { val b = batches[at]; drawMany(b.mesh, b.first, b.count) }
        glDisable(GL_CULL_FACE)
        if (powerCount > 0) drawMany(powers.getValue(round.pickups.power), powerAt, 1)
        drawMany(rivalRing, wavesAt, waveCount)
        if (ownRing >= 0) drawMany(eyes.getValue(mood), eyesAt, 1)
        for (h in 0 until holeCount) drawMany(if (h == ownRing) ring else rivalRing, ringsAt + h, 1)
        if (ownRing >= 0) { // once more, faintly, where a building hides it: never lose yourself
            glDepthFunc(GL_GREATER)
            glDepthMask(false)
            glEnable(GL_BLEND)
            glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA)
            glUniform1f(things.at("uAlpha"), 0.55f)
            drawMany(ring, ringsAt + ownRing, 1)
            glDisable(GL_BLEND)
            glDepthMask(true)
        }
        glEnable(GL_CULL_FACE)
    }

    private fun use(p: Program, camera: Camera) {
        glUseProgram(p.id)
        glUniformMatrix4fv(p.at("uView"), 1, false, camera.matrix, 0)
        if (p === things) return
        glUniform1i(p.at("uHoleCount"), holeCount)
        glUniform4fv(p.at("uHole"), MAX_HOLES, holes, 0)
        if (p === ground) glUniform3fv(p.at("uHoleColor"), MAX_HOLES, holeColors, 0)
    }

    private fun drawMany(m: Mesh, first: Int, count: Int) = m.drawMany(instanceBuffer, first, count)

    /** One square under everything, in the middle of the map. */
    private fun drawOne(m: Mesh) {
        glBindVertexArray(m.vao)
        glVertexAttrib4f(3, 0f, 0f, 0f, 0f)
        glVertexAttrib4f(4, 0f, 1f, 0f, 1f)
        glVertexAttrib4f(5, 1f, 1f, 1f, 1f)
        glDrawElements(GL_TRIANGLES, m.indexCount, GL_UNSIGNED_SHORT, 0)
        glBindVertexArray(0)
    }
}

private fun plainSquare(size: Float): Model {
    val v = ByteBuffer.allocateDirect(4 * Model.STRIDE).order(ByteOrder.nativeOrder())
    for ((x, z) in listOf(-1f to -1f, -1f to 1f, 1f to 1f, 1f to -1f)) {
        v.putFloat(x * size / 2).putFloat(0f).putFloat(z * size / 2)
        v.put(0).put(127).put(0).put(0)
        v.put(-1).put(-1).put(-1).put(0)
    }
    val i = ByteBuffer.allocateDirect(12).order(ByteOrder.nativeOrder())
    for (k in listOf(0, 1, 2, 0, 2, 3)) i.putShort(k.toShort())
    v.flip(); i.flip()
    return Model(v, i, 6)
}
