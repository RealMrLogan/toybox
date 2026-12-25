package io.github.realmrlogan.snackhorizon.scene

import io.github.realmrlogan.gamekit.gl.Model
import io.github.realmrlogan.snackhorizon.play.Journey
import io.github.realmrlogan.snackhorizon.play.KINDS
import io.github.realmrlogan.snackhorizon.play.Mode
import io.github.realmrlogan.snackhorizon.play.PITCH
import io.github.realmrlogan.snackhorizon.play.Skin
import io.github.realmrlogan.snackhorizon.play.Stage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.random.Random

class SceneTest {
    private fun model(name: String) = Model.parse(File("src/main/assets/models/$name.glb").readBytes())
    private fun Model.points() = (0 until vertices.limit() / Model.STRIDE).map { i -> FloatArray(3) { vertices.getFloat(i * Model.STRIDE + 4 * it) } }

    @Test fun `every kind has a model as wide as the rules say`() {
        for (k in KINDS) {
            val reach = model(k.id).points().maxOf { hypot(it[0], it[2]) }
            assertTrue("${k.id}: $reach, not ${k.radius}", abs(reach - k.radius) < 0.35f)
        }
    }

    @Test fun `every stage has a flat ground tile of the right size`() {
        for (s in Stage.entries) for (p in model("ground-${s.name.lowercase()}").points()) {
            assertEquals(0f, p[1], 0.001f)
            assertTrue(abs(p[0]) <= PITCH / 2 + 0.01f && abs(p[2]) <= PITCH / 2 + 0.01f)
        }
    }

    @Test fun `a portrait shows the whole model, solid in the middle and clear at the corners`() {
        for (k in KINDS) {
            val size = 48
            val p = portrait(model(k.id), size)
            assertEquals(k.id, 0, p[0])
            assertTrue(k.id, p.count { it ushr 24 > 200 } > size * size / 30)
        }
    }

    @Test fun `every ring has a model`() {
        for (s in Skin.entries) assertTrue(s.model, model(s.model).indexCount > 0)
    }

    @Test fun `the camera keeps the player in the middle, on any screen`() {
        for ((w, h) in listOf(1280f to 800f, 720f to 1600f, 2400f to 1080f)) {
            val j = Journey(Stage.TOWN, Mode.DRIFT, Random(1))
            val c = Camera().apply { resize(w, h); follow(j, 0f, snap = true) }
            val p = j.round.player
            assertTrue(c.project(p.x, 0f, p.z))
            assertEquals(w / 2, c.screenX, 1f)
            assertEquals(h / 2, c.screenY, 1f)
            assertTrue(c.sees(p.x, p.z, 0f))
            assertTrue(!c.sees(p.x + 500f, p.z, 5f))
            c.project(p.x, 0f, p.z + 3f)
            assertTrue("towards the viewer is down the screen", c.screenY > h / 2)
        }
    }
}
