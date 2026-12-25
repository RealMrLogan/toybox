package io.github.realmrlogan.scamper.scene

import io.github.realmrlogan.gamekit.gl.Model
import io.github.realmrlogan.gamekit.gl.Rig
import io.github.realmrlogan.scamper.play.Hat
import io.github.realmrlogan.scamper.play.LANE_W
import io.github.realmrlogan.scamper.play.Route
import io.github.realmrlogan.scamper.play.Run
import io.github.realmrlogan.scamper.play.Runner
import io.github.realmrlogan.scamper.play.TILE
import io.github.realmrlogan.scamper.play.Trail
import io.github.realmrlogan.scamper.play.WALL_H
import io.github.realmrlogan.scamper.play.Zone
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** The art and the rules have to agree. */
class SceneTest {
    private val manifest = JSONObject(File("src/test/resources/manifest.json").readText())
    private val models = manifest.getJSONArray("models").let { a -> (0 until a.length()).map { a.getJSONObject(it) } }.associateBy { it.getString("id") }

    private fun file(name: String) = File("src/main/assets/models/$name.glb").readBytes()
    private fun points(name: String) = Model.parse(file(name)).run { (0 until vertices.limit() / Model.STRIDE).map { i -> FloatArray(3) { vertices.getFloat(i * Model.STRIDE + 4 * it) } } }

    @Test fun `every zone has all its models`() {
        for (z in Zone.entries.map { it.name.lowercase() }) {
            for (kind in listOf("path", "under", "side", "low", "high", "tall", "wide-low", "wide-high")) Model.parse(file("$kind-$z"))
        }
        for (name in listOf("wall", "wall-ramp", "boulder", "finish-arch", "coin", "heart", "magnet", "shield", "stampede", "penguin", "bounce")) Model.parse(file(name))
    }

    @Test fun `obstacles look like what they do`() {
        for (z in Zone.entries.map { it.name.lowercase() }) for (wide in listOf("", "wide-")) {
            assertTrue("low $z", points("${wide}low-$z").maxOf { it[1] } < 1f)
            assertTrue("tall $z", points("tall-$z").maxOf { it[1] } > 2.4f)
            // The middle of the lane is open for a slide.
            assertTrue("high $z", points("${wide}high-$z").filter { kotlin.math.abs(it[0]) < 0.6f }.all { it[1] > 0.95f })
        }
    }

    @Test fun `the path fits together`() {
        for (z in Zone.entries.map { it.name.lowercase() }) {
            val p = points("path-$z")
            assertEquals(LANE_W, p.maxOf { it[0] } - p.minOf { it[0] }, 0.02f)
            assertEquals(TILE, p.maxOf { it[2] } - p.minOf { it[2] }, 0.02f)
            assertEquals(0f, p.maxOf { it[1] }, 0.02f)
        }
        assertEquals(WALL_H, points("wall").maxOf { it[1] }, 0.02f)
        val ramp = points("wall-ramp")
        assertEquals("climbs away from the player", WALL_H, ramp.filter { it[2] < -1.9f }.maxOf { it[1] }, 0.05f)
        assertTrue(ramp.filter { it[2] > 1.9f }.maxOf { it[1] } < 0.2f)
    }

    @Test fun `every animal has the moves it needs`() {
        for (r in Runner.entries) {
            val rig = Rig.parse(file(r.name.lowercase()))
            assertTrue(r.title, rig.clips.keys.containsAll(listOf("idle", "run", "jump", "slide", "hit", "cheer")))
            rig.parts.forEachIndexed { i, p -> assertTrue("${r.title}'s ${p.name} comes after its parent", p.parent < i) }
        }
    }

    @Test fun `a pose moves the parts, and stays in one piece`() {
        val rig = Rig.parse(file("fox"))
        val pose = Pose(rig)
        pose.play("run", 0.1f, loop = true)
        val before = pose.matrices.map { it.copyOf() }
        repeat(20) { pose.play("run", 0.02f, loop = true) }
        assertTrue(pose.matrices.indices.any { i -> pose.matrices[i].indices.any { kotlin.math.abs(pose.matrices[i][it] - before[i][it]) > 0.05f } })
        for (m in pose.matrices) assertTrue("within reach of the body", m[13] in -0.2f..2f && kotlin.math.abs(m[12]) < 1f && kotlin.math.abs(m[14]) < 1f)
    }

    @Test fun `the light and scenery match the art set`() {
        val zones = manifest.getJSONArray("zones")
        for (z in Zone.entries) {
            val art = zones.getJSONObject(z.ordinal)
            val look = lookOf(z)
            assertEquals(z.name.lowercase(), art.getString("id"))
            fun rgb(name: String) = art.getString(name).drop(1).toInt(16)
            assertEquals(listOf(rgb("skyTop"), rgb("fog"), rgb("light"), rgb("shade"), rgb("shadow")), listOf(look.sky, look.fog, look.light, look.shade, look.shadow))
            assertEquals(art.getDouble("bankY").toFloat(), look.bankY)
            for (p in look.props) models.getValue(p.model).run { assertEquals(p.model, maxOf(getDouble("width"), getDouble("depth")) / 2, p.reach.toDouble(), 0.1) }
        }
    }

    @Test fun `every hat fits every head`() {
        for (h in Hat.entries) assertTrue(h.title, points(h.name.lowercase()).all { it[1] in -0.1f..0.6f })
        val seats = manifest.getJSONObject("seats")
        assertEquals(Runner.entries.size, seats.length())
        for (r in Runner.entries) {
            val art = seats.getJSONObject(r.name.lowercase())
            val seat = seatOf(r)
            val at = art.getJSONArray("at")
            assertEquals(r.title, listOf(at.getDouble(0), at.getDouble(1), at.getDouble(2), art.getDouble("tip"), art.getDouble("scale")).map { it.toFloat() }, listOf(seat.x, seat.y, seat.z, seat.tip, seat.scale))
            assertTrue(r.title, Rig.parse(file(r.name.lowercase())).parts.any { it.name == "head" })
        }
    }

    @Test fun `the runner and all three lanes are in view on any screen`() {
        for ((w, h) in listOf(1280f to 800f, 720f to 1600f, 2400f to 1080f)) {
            val m = Camera().apply { resize(w, h); follow(Run(Route(Trail.ALL[0]), Runner.FOX), Shot.CHASE, 0f) }.matrix
            for (x in listOf(-3f, 0f, 3f)) for (z in listOf(0f, -20f)) {
                fun row(r: Int) = m[r] * x + m[8 + r] * z + m[12 + r]
                assertTrue("$w x $h: $x, $z", kotlin.math.abs(row(0) / row(3)) < 1f && kotlin.math.abs(row(1) / row(3)) < 1f)
            }
        }
    }
}
