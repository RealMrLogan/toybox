package io.github.realmrlogan.skidderwink.scene

import io.github.realmrlogan.gamekit.gl.Model
import io.github.realmrlogan.skidderwink.play.Body
import io.github.realmrlogan.skidderwink.play.Event
import io.github.realmrlogan.skidderwink.play.Place
import io.github.realmrlogan.skidderwink.play.Track
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import kotlin.math.abs
import kotlin.math.hypot

/** The art and the rules have to agree. */
class SceneTest {
    private val manifest = JSONObject(File("src/test/resources/manifest.json").readText())
    private val tracks by lazy { Event.ALL.map { it to Track(it.plan) } }

    @Test fun `every model is listed, used, and light enough`() {
        val there = File("src/main/assets/models").list()!!.map { it.removeSuffix(".glb") }.toSet()
        assertEquals(manifest.keys().asSequence().toSet(), there)
        val used = Body.entries.map { it.model } + Place.entries.flatMap { p -> lookOf(p).props.map { it.model } } + FIXED
        assertEquals(used.toSet(), there)
        for (name in there) {
            val m = Model.parse(File("src/main/assets/models/$name.glb").readBytes())
            assertEquals(name, manifest.getJSONObject(name).getInt("triangles"), m.indexCount / 3)
            assertTrue("$name has ${m.indexCount / 3} triangles", m.indexCount / 3 <= 2200)
        }
    }

    @Test fun `things are as large as the game thinks`() {
        for (p in Place.entries) for (q in lookOf(p).props) manifest.getJSONObject(q.model).run {
            assertTrue(q.model, q.reach - getDouble("reach") in 0.0..0.1)
            assertEquals(q.model, getDouble("high").toFloat(), q.high, 0.06f)
        }
    }

    @Test fun `nothing lies on a road or on the rails, and enough lies beside them`() {
        for ((e, t) in tracks) {
            val s = Scenery(t, lookOf(e.place))
            assertTrue("${e.plan.name}: only ${s.things.size} things", s.things.size >= 4)
            for (l in s.things) {
                for (i in 0 until t.size) assertTrue("${e.plan.name}: ${l.prop.model}", hypot(t.x[i] - l.x, t.z[i] - l.z) > t.wide / 2 + l.prop.reach)
                t.railsAcrossX?.let { assertTrue(abs((if (it) l.x else l.z) - t.railsAt) > l.prop.reach + 0.8f) }
            }
            assertEquals("${e.plan.name} has towers where it has bridges", t.bridges.isNotEmpty(), s.towers.isNotEmpty())
        }
    }

    @Test fun `every road can be drawn in one piece`() {
        for ((e, t) in tracks) Road(t, lookOf(e.place)).model.run {
            assertTrue("${e.plan.name}: ${indexCount / 3} triangles", indexCount / 3 < 20_000)
            assertEquals(0, vertices.remaining() % Model.TEXTURED_STRIDE)
            assertTrue("${e.plan.name}: too many corners for short indices", vertices.remaining() / Model.TEXTURED_STRIDE <= 65_536)
        }
    }

    @Test fun `the camera sees the whole table for two, and always the car for one`() {
        for ((w, h) in listOf(1280f to 800f, 800f to 360f, 640f to 360f, 360f to 640f, 800f to 1280f)) {
            val c = Camera(); c.resize(w, h)
            fun on(x: Float, z: Float) = c.matrix.let { m -> val k = m[3] * x + m[11] * z + m[15]; (m[0] * x + m[8] * z + m[12]) / k to (m[1] * x + m[9] * z + m[13]) / k }
            c.follow(Shot.TABLE, 0f, 0f, 0f)
            for (x in floatArrayOf(-20.5f, 20.5f)) for (z in floatArrayOf(-13f, 13f)) on(x, z).let { (a, b) -> assertTrue("$w x $h, $x $z: $a, $b", abs(a) <= 1f && abs(b) <= 1f) }
            for (x in floatArrayOf(-20f, 0f, 20f)) for (z in floatArrayOf(-12.5f, 12.5f)) {
                c.follow(Shot.TITLE, 0f, 0f, 0f); c.follow(Shot.RACE, x, z, 0f)
                on(x, z).let { (a, b) -> assertTrue("$w x $h, car at $x $z: $a, $b", abs(a) <= 0.95f && b in -0.95f..0.9f) }
            }
        }
    }

    private companion object {
        val FIXED = "gantry-2 gantry-3 gantry-4 pillar lamp rail signal loco wagon paw stand pointer puff spark".split(" ")
    }
}
