package io.github.realmrlogan.scamper.scene

import android.opengl.GLES30.*
import io.github.realmrlogan.scamper.play.Floor
import io.github.realmrlogan.scamper.play.Kind
import io.github.realmrlogan.scamper.play.LANES
import io.github.realmrlogan.scamper.play.LANE_W
import io.github.realmrlogan.scamper.play.Obstacle
import io.github.realmrlogan.scamper.play.Phase
import io.github.realmrlogan.scamper.play.Power
import io.github.realmrlogan.scamper.play.Run
import io.github.realmrlogan.scamper.play.Runner
import io.github.realmrlogan.scamper.play.TILE
import io.github.realmrlogan.scamper.play.WALL_H
import io.github.realmrlogan.scamper.play.Zone
import io.github.realmrlogan.scamper.play.laneX
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin

private const val FLOATS = 8          // per instance
private const val MAX_INSTANCES = 1200
private const val AHEAD = 92f         // metres drawn
private const val BEHIND = 8f
private const val MIST = 88f
private const val SIDE = 12f          // length of a bank tile
private const val PROP_GAP = 4.5f     // metres between props on one side
private const val HALF_TURN = PI.toFloat()

/**
 * Draws a [Run] with OpenGL ES 3. Every kind of thing is one instanced draw call; the runner is drawn part by part.
 * The world is moved past the runner, who stays at z = 0. All calls must come from the thread that owns the OpenGL context.
 */
class TrailRenderer(private val readModel: (name: String) -> ByteArray) {
    private lateinit var things: Program
    private lateinit var shadows: Program
    private lateinit var body: Program
    private lateinit var sky: Program
    private var skyVao = 0
    private var instanceBuffer = 0
    private val instances: FloatBuffer =
        ByteBuffer.allocateDirect(MAX_INSTANCES * FLOATS * 4).order(ByteOrder.nativeOrder()).asFloatBuffer()

    private val batches = LinkedHashMap<String, Batch>()
    private var animal: Animal? = null
    private var clock = 0f
    private val whole = FloatArray(16)
    private val part = FloatArray(16)

    private class Mesh(val vao: Int, val indexCount: Int)

    /** How a batch is painted: the ground catches shadows, things cast them, and pickups do neither. */
    private enum class Layer { GROUND, UNDER, THING, FLOATING }

    /** This frame's instances of one mesh. */
    private class Batch(val mesh: Mesh, val layer: Layer) {
        var data = FloatArray(32 * FLOATS)
        var count = 0
        var first = 0
    }

    private class Animal(val runner: Runner, rig: Rig, val meshes: List<Mesh?>) { val pose = Pose(rig) }

    private class Program(vertex: String, fragment: String) {
        val id = glCreateProgram()
        init {
            for ((type, source) in listOf(GL_VERTEX_SHADER to vertex, GL_FRAGMENT_SHADER to fragment)) {
                val s = glCreateShader(type)
                glShaderSource(s, source)
                glCompileShader(s)
                val ok = IntArray(1)
                glGetShaderiv(s, GL_COMPILE_STATUS, ok, 0)
                check(ok[0] != 0) { glGetShaderInfoLog(s) }
                glAttachShader(id, s)
            }
            glLinkProgram(id)
            val ok = IntArray(1)
            glGetProgramiv(id, GL_LINK_STATUS, ok, 0)
            check(ok[0] != 0) { glGetProgramInfoLog(id) }
        }
        private val places = HashMap<String, Int>()
        fun at(name: String) = places.getOrPut(name) { glGetUniformLocation(id, name) }
    }

    /** Call for every new context: after a lost one, nothing from before is left. */
    fun create() {
        things = Program(THING_VERTEX, PAINT_FRAGMENT)
        shadows = Program("#define SHADOW\n$THING_VERTEX".hoistVersion(), SHADOW_FRAGMENT)
        body = Program(BODY_VERTEX, PAINT_FRAGMENT)
        sky = Program(SKY_VERTEX, SKY_FRAGMENT)
        val id = IntArray(1)
        glGenBuffers(1, id, 0); instanceBuffer = id[0]
        glGenVertexArrays(1, id, 0); skyVao = id[0]
        batches.clear()
        animal = null
        glEnable(GL_CULL_FACE)
    }

    fun resize(w: Int, h: Int) = glViewport(0, 0, w, h)

    fun draw(run: Run, camera: Camera, shot: Shot, best: Int, dt: Float) {
        clock = (clock + dt) % 1000f
        gather(run, best, shot == Shot.CHASE)
        send()
        glClear(GL_COLOR_BUFFER_BIT or GL_DEPTH_BUFFER_BIT or GL_STENCIL_BUFFER_BIT)
        val look = lookOf(run.zone)
        drawSky(look)
        glEnable(GL_DEPTH_TEST)
        drawGround(look, camera)
        drawShadows(look, camera)
        world(things, look, camera)
        for (b in batches.values) if (b.layer == Layer.THING || b.layer == Layer.FLOATING) drawMany(b)
        drawRunner(run, shot, look, camera, dt)
    }

    // ---- What is where

    /** Without [things], the trail is bare: nothing sticks out from behind a posing runner's head. */
    private fun gather(run: Run, best: Int, things: Boolean) {
        for (b in batches.values) b.count = 0
        val here = run.distance
        ground(run, here)
        props(run, here)
        if (!things) return
        for (o in run.course.obstacles) {
            if (o.at < here - 14f) continue
            if (o.at > here + AHEAD) break
            obstacle(run, o, here)
        }
        for (c in run.course.coins) {
            if (c.at < here - BEHIND) continue
            if (c.at > here + AHEAD * 0.8f) break
            if (c.taken) continue
            val t = c.pull * c.pull
            put("coin", Layer.FLOATING,
                laneX(c.lane) * (1 - t) + run.x * t, c.y * (1 - t) + (run.y + 0.7f) * t, -(c.at - here) * (1 - t),
                clock * 3f - c.at * 0.3f)
        }
        for (p in run.course.pickups) {
            if (p.at < here - BEHIND) continue
            if (p.at > here + AHEAD) break
            if (p.taken || !run.offered(p)) continue
            put(modelOf(p.power), Layer.FLOATING, laneX(p.lane), p.y + 0.12f * sin(clock * 4f), -(p.at - here), clock * 2f, scale = 1.25f)
        }
        val flag = run.route.length
        if (flag < here + AHEAD && flag > here - 14f) put("finish-arch", Layer.THING, 0f, 0f, -(flag - here), 0f)
        if (run.route.trail == null && best > 0 && best > here - BEHIND && best < here + AHEAD) {
            for (side in -1..1 step 2) put("finish-arch", Layer.THING, side * 5.2f, 0f, -(best - here), 0f, scale = 0.3f)
        }
    }

    private fun ground(run: Run, here: Float) {
        var k = floor((here - BEHIND) / TILE).toInt()
        while (k * TILE < here + AHEAD) {
            val d = (k + 0.5f) * TILE
            val zone = run.route.zone(d).name.lowercase()
            val z = -(d - here)
            var gap = false
            for (lane in 0 until LANES) when (run.course.tile(lane, d)) {
                Floor.PATH -> put("path-$zone", Layer.GROUND, laneX(lane), 0f, z)
                Floor.GAP -> gap = true
                Floor.RAMP -> put("wall-ramp", Layer.UNDER, laneX(lane), 0f, z)
                Floor.WALL -> put("wall", Layer.UNDER, laneX(lane), 0f, z)
            }
            if (gap) put("under-$zone", Layer.UNDER, 0f, 0f, z)
            k++
        }
        k = floor((here - BEHIND) / SIDE).toInt()
        while (k * SIDE < here + AHEAD) {
            val d = (k + 0.5f) * SIDE
            val name = "side-${run.route.zone(d).name.lowercase()}"
            put(name, Layer.GROUND, 0f, 0f, -(d - here))
            put(name, Layer.GROUND, 0f, 0f, -(d - here), HALF_TURN)
            k++
        }
    }

    /** Scenery is never stored: each spot always works out to the same prop. */
    private fun props(run: Run, here: Float) {
        var k = floor((here - BEHIND) / PROP_GAP).toInt()
        while (k * PROP_GAP < here + AHEAD) {
            for (side in 0..1) {
                val h = scatter(2 * k + side)
                val d = k * PROP_GAP + (h and 7) * 0.4f
                val look = lookOf(run.route.zone(d))
                val prop = look.props[(h shr 8 and 255) % look.props.size]
                val out = 3.7f + prop.reach + (h shr 3 and 15) * 0.2f
                put(prop.model, Layer.THING, if (side == 0) -out else out, look.bankY, -(d - here), (h shr 16 and 63) * 0.1f, 0.85f + (h shr 22 and 3) * 0.05f)
            }
            k++
        }
    }

    private fun scatter(n: Int): Int { var h = n * 374761393 + 668265263; h = (h xor (h ushr 13)) * 1274126177; return h xor (h ushr 16) }

    private fun obstacle(run: Run, o: Obstacle, here: Float) {
        val zone = run.route.zone(o.at).name.lowercase()
        val name = when (o.kind) {
            Kind.LOW -> if (o.wide) "wide-low-$zone" else "low-$zone"
            Kind.HIGH -> if (o.wide) "wide-high-$zone" else "high-$zone"
            Kind.TALL -> "tall-$zone"
            Kind.BOULDER -> "boulder"
        }
        var x = laneX(o.lane)
        var y = 0f
        var d = o.place(here)
        var roll = 0f
        var scale = 1f
        if (o.kind == Kind.BOULDER) { y = BOULDER_R; roll = (d - o.at) / -BOULDER_R }
        if (o.smashed) { // sent flying, up and ahead
            val t = (here - o.at + 1f) / 8f
            if (t !in 0f..1f) return
            d = o.at + t * 16f; y += 5f * t * (1.6f - t); x += (if (x < 0f) -5f else 5f) * t
            roll -= 9f * t; scale = 1f - t * t
        }
        put(name, Layer.THING, x, y, -(d - here), 0f, scale, roll)
    }

    private fun modelOf(p: Power) = when (p) { Power.MAGNET -> "magnet"; Power.SHIELD -> "shield"; Power.STAMPEDE -> "stampede"; Power.HEART -> "heart" }

    private fun put(name: String, layer: Layer, x: Float, y: Float, z: Float, yaw: Float = 0f, scale: Float = 1f, roll: Float = 0f) {
        val b = batches.getOrPut(name) { Batch(upload(Model.parse(readModel(name))), layer) }
        if ((b.count + 1) * FLOATS > b.data.size) b.data = b.data.copyOf(b.data.size * 2)
        val f = b.data
        var i = b.count++ * FLOATS
        f[i++] = x; f[i++] = y; f[i++] = z; f[i++] = yaw
        f[i++] = scale; f[i++] = roll; f[i++] = 1f; f[i] = 0f
    }

    private fun send() {
        val floats = instances
        floats.clear()
        var n = 0
        for (b in batches.values) {
            b.count = minOf(b.count, MAX_INSTANCES - n)
            b.first = n
            floats.put(b.data, 0, b.count * FLOATS)
            n += b.count
        }
        floats.flip()
        glBindBuffer(GL_ARRAY_BUFFER, instanceBuffer)
        glBufferData(GL_ARRAY_BUFFER, MAX_INSTANCES * FLOATS * 4, null, GL_STREAM_DRAW) // a fresh block, so the GPU never waits
        glBufferSubData(GL_ARRAY_BUFFER, 0, floats.remaining() * 4, floats)
    }

    private fun upload(m: Model): Mesh {
        val vao = IntArray(1)
        val buffers = IntArray(2)
        glGenVertexArrays(1, vao, 0)
        glGenBuffers(2, buffers, 0)
        glBindVertexArray(vao[0])
        glBindBuffer(GL_ARRAY_BUFFER, buffers[0])
        glBufferData(GL_ARRAY_BUFFER, m.vertices.remaining(), m.vertices, GL_STATIC_DRAW)
        glVertexAttribPointer(0, 3, GL_FLOAT, false, Model.STRIDE, 0)
        glVertexAttribPointer(1, 4, GL_BYTE, true, Model.STRIDE, 12)
        glVertexAttribPointer(2, 4, GL_UNSIGNED_BYTE, true, Model.STRIDE, 16)
        for (i in 0..2) glEnableVertexAttribArray(i)
        for (i in 3..4) glVertexAttribDivisor(i, 1)
        glBindBuffer(GL_ELEMENT_ARRAY_BUFFER, buffers[1])
        glBufferData(GL_ELEMENT_ARRAY_BUFFER, m.indices.remaining(), m.indices, GL_STATIC_DRAW)
        glBindVertexArray(0)
        return Mesh(vao[0], m.indexCount)
    }

    // ---- Drawing

    private fun drawSky(look: Look) {
        glUseProgram(sky.id)
        color(sky.at("uFog"), look.fog)
        color(sky.at("uTop"), look.sky)
        glUniform1f(sky.at("uHorizon"), 0.15f)
        glDisable(GL_DEPTH_TEST)
        glBindVertexArray(skyVao)
        glDrawArrays(GL_TRIANGLES, 0, 3)
    }

    /** Marks the path and banks, so shadows fall there and not in mid-air over a gap. */
    private fun drawGround(look: Look, camera: Camera) {
        world(things, look, camera)
        glEnable(GL_STENCIL_TEST)
        glStencilFunc(GL_ALWAYS, 1, 0xFF)
        glStencilOp(GL_KEEP, GL_KEEP, GL_REPLACE)
        for (b in batches.values) if (b.layer == Layer.GROUND) drawMany(b)
        glStencilFunc(GL_ALWAYS, 0, 0xFF)
        for (b in batches.values) if (b.layer == Layer.UNDER) drawMany(b)
    }

    private fun drawShadows(look: Look, camera: Camera) {
        world(shadows, look, camera)
        color(shadows.at("uShadow"), look.shadow, 0.42f)
        glEnable(GL_BLEND)
        glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA)
        glStencilFunc(GL_EQUAL, 1, 0xFF) // each pixel darkens once, however many shadows cross it
        glStencilOp(GL_KEEP, GL_KEEP, GL_INCR)
        glDepthMask(false)
        glEnable(GL_POLYGON_OFFSET_FILL)
        glPolygonOffset(-2f, -4f)
        glDisable(GL_CULL_FACE)
        for (b in batches.values) if (b.layer == Layer.THING) drawMany(b)
        glEnable(GL_CULL_FACE)
        glDisable(GL_POLYGON_OFFSET_FILL)
        glDepthMask(true)
        glDisable(GL_STENCIL_TEST)
        glDisable(GL_BLEND)
    }

    private fun drawRunner(run: Run, shot: Shot, look: Look, camera: Camera, dt: Float) {
        val a = animal?.takeIf { it.runner == run.runner } ?: load(run.runner).also { animal = it }
        val chase = shot == Shot.CHASE
        val (clip, loop) = when {
            !chase -> IDLE
            run.phase == Phase.OUT -> HIT
            run.phase == Phase.FINISHED -> if (run.speed > 0.5f) RUN else CHEER
            run.slide > 0f -> SLIDE
            run.airborne -> JUMP
            else -> RUN
        }
        a.pose.play(clip, if (clip == "run") dt * run.speed / RUN_PACE else dt, loop)
        blob(run, look, camera)
        if (run.safe > 0f && run.phase == Phase.RUNNING && sin(run.safe * 26f) < -0.2f) return // blinking after a hit

        val turned = !chase || (run.phase == Phase.FINISHED && run.speed <= 0.5f)
        stand(run.x, run.y, if (turned) 0f else HALF_TURN - run.leaning * 0.16f, if (run.stampede > 0f) 1.25f else 1f)
        world(body, look, camera)
        val ending = run.stampede in 0f..1.2f && sin(run.stampede * 24f) < 0f
        glUniform1f(body.at("uWarm"), if (run.stampede > 0f && !ending) 0.6f else 0f)
        for ((i, m) in a.meshes.withIndex()) {
            if (m == null) continue
            Pose.multiply(whole, a.pose.matrices[i], part)
            glUniformMatrix4fv(body.at("uModel"), 1, false, part, 0)
            glBindVertexArray(m.vao)
            glDrawElements(GL_TRIANGLES, m.indexCount, GL_UNSIGNED_SHORT, 0)
        }
        if (run.shield && chase) bubble(run, look, camera)
        glBindVertexArray(0)
    }

    private fun load(runner: Runner): Animal {
        val rig = Rig.parse(readModel(runner.name.lowercase()))
        return Animal(runner, rig, rig.parts.map { p -> p.model?.let(::upload) })
    }

    private fun stand(x: Float, y: Float, yaw: Float, scale: Float) {
        val c = cos(yaw) * scale; val s = sin(yaw) * scale
        whole.fill(0f)
        whole[0] = c; whole[2] = -s; whole[5] = scale; whole[8] = s; whole[10] = c
        whole[12] = x; whole[13] = y; whole[15] = 1f
    }

    private var disc: Mesh? = null
    private var discFor = 0

    /** A round shadow right under the runner: it shows where a jump will land. */
    private fun blob(run: Run, look: Look, camera: Camera) {
        if (discFor != skyVao) { disc = upload(roundShadow()); discFor = skyVao }
        val lane = (run.x / LANE_W + 1.5f).toInt().coerceIn(0, LANES - 1)
        val floor = run.course.height(lane, run.distance) ?: return
        stand(run.x, minOf(floor, WALL_H) + 0.03f, 0f, 0.55f - 0.1f * minOf(2f, run.y - floor))
        world(body, look, camera)
        glUniformMatrix4fv(body.at("uModel"), 1, false, whole, 0)
        glUniform1f(body.at("uWarm"), 0f)
        glUniform1f(body.at("uAlpha"), 0.38f)
        seeThrough { val d = disc!!; glBindVertexArray(d.vao); glDrawElements(GL_TRIANGLES, d.indexCount, GL_UNSIGNED_SHORT, 0) }
    }

    private fun bubble(run: Run, look: Look, camera: Camera) {
        val m = batches.getOrPut("shield") { Batch(upload(Model.parse(readModel("shield"))), Layer.FLOATING) }.mesh
        world(body, look, camera)
        stand(run.x, run.y + if (run.slide > 0f) 0.45f else 0.7f, clock, 2.3f + 0.08f * sin(clock * 5f))
        glUniformMatrix4fv(body.at("uModel"), 1, false, whole, 0)
        glUniform1f(body.at("uWarm"), 0f)
        glUniform1f(body.at("uAlpha"), 0.35f)
        seeThrough { glBindVertexArray(m.vao); glDrawElements(GL_TRIANGLES, m.indexCount, GL_UNSIGNED_SHORT, 0) }
    }

    private inline fun seeThrough(draw: () -> Unit) {
        glEnable(GL_BLEND)
        glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA)
        glDepthMask(false)
        draw()
        glDepthMask(true)
        glDisable(GL_BLEND)
        glUniform1f(body.at("uAlpha"), 1f)
    }

    private fun world(p: Program, look: Look, camera: Camera) {
        glUseProgram(p.id)
        glUniformMatrix4fv(p.at("uView"), 1, false, camera.matrix, 0)
        color(p.at("uSky"), look.light)
        color(p.at("uShade"), look.shade)
        color(p.at("uFog"), look.fog)
        glUniform1f(p.at("uMist"), MIST)
        glUniform1f(p.at("uAlpha"), 1f)
    }

    private fun color(at: Int, rgb: Int, alpha: Float = -1f) {
        val r = (rgb shr 16 and 255) / 255f
        val g = (rgb shr 8 and 255) / 255f
        val b = (rgb and 255) / 255f
        if (alpha < 0f) glUniform3f(at, r, g, b) else glUniform4f(at, r, g, b, alpha)
    }

    /** ES 3.0 has no "start at instance n", so the instance columns are pointed there instead. */
    private fun drawMany(b: Batch) {
        if (b.count <= 0) return
        glBindVertexArray(b.mesh.vao)
        glBindBuffer(GL_ARRAY_BUFFER, instanceBuffer)
        for (i in 0..1) {
            glEnableVertexAttribArray(3 + i)
            glVertexAttribPointer(3 + i, 4, GL_FLOAT, false, FLOATS * 4, (b.first * FLOATS + 4 * i) * 4)
        }
        glDrawElementsInstanced(GL_TRIANGLES, b.mesh.indexCount, GL_UNSIGNED_SHORT, 0, b.count)
        glBindVertexArray(0)
    }

    private companion object {
        const val BOULDER_R = 0.95f
        const val RUN_PACE = 10f // metres a second at which the run clip looks right
        val IDLE = "idle" to true
        val RUN = "run" to true
        val CHEER = "cheer" to true
        val JUMP = "jump" to false
        val SLIDE = "slide" to false
        val HIT = "hit" to false
    }
}

/** A black disc, one metre in radius. */
private fun roundShadow(): Model {
    val n = 20
    val v = ByteBuffer.allocateDirect((n + 1) * Model.STRIDE).order(ByteOrder.nativeOrder())
    for (i in 0..n) {
        val a = 2 * PI * i / n
        val r = if (i == n) 0.0 else 1.0
        v.putFloat((r * cos(a)).toFloat()).putFloat(0f).putFloat((r * sin(a)).toFloat())
        v.put(0).put(127).put(0).put(0)
        v.put(0).put(0).put(0).put(-1)
    }
    val order = ByteBuffer.allocateDirect(n * 6).order(ByteOrder.nativeOrder())
    for (i in 0 until n) { order.putShort(n.toShort()); order.putShort(((i + 1) % n).toShort()); order.putShort(i.toShort()) }
    v.flip(); order.flip()
    return Model(v, order, n * 3)
}
