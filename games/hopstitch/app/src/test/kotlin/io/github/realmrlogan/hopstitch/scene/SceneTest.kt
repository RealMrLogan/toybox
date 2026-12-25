package io.github.realmrlogan.hopstitch.scene

import io.github.realmrlogan.gamekit.gl.Model
import io.github.realmrlogan.hopstitch.play.Blanket
import io.github.realmrlogan.hopstitch.play.Jumper
import io.github.realmrlogan.hopstitch.play.Pattern
import io.github.realmrlogan.hopstitch.play.SLIDER_LONG
import io.github.realmrlogan.hopstitch.play.Yarn
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.ByteBuffer

/** The art and the rules have to agree. */
class SceneTest {
    private val manifest = JSONObject(File("src/test/resources/manifest.json").readText())
    private fun long(name: String) = manifest.getJSONObject("lengths").getDouble(name).toFloat()
    private fun model(name: String) = Model.parse(File("src/main/assets/models/$name.glb").readBytes())

    @Test fun `cars are as long as they look`() {
        for (b in Blanket.entries) {
            assertEquals(b.title, b.small, long(lookOf(b).small), 0.001f)
            assertEquals(b.title, b.big, long(lookOf(b).big), 0.001f)
        }
        assertEquals(SLIDER_LONG, long("slider"), 0.001f)
    }

    @Test fun `every blanket has its models and its ground`() {
        for (b in Blanket.entries) {
            val n = b.name.lowercase()
            for (m in listOf("$n-tree", "$n-bush", "$n-bloom", "raft-$n-2", "raft-$n-3", lookOf(b).small, lookOf(b).big)) assertTrue(m, model(m).indexCount > 0)
            assertTrue(File("src/main/assets/art/ground-$n.webp").exists())
        }
    }

    @Test fun `every model is listed, light enough to draw many of, and knows its place on the wool`() {
        val listed = manifest.getJSONObject("triangles")
        val there = File("src/main/assets/models").list()!!.map { it.removeSuffix(".glb") }.toSet()
        assertEquals(listed.keys().asSequence().toSet(), there)
        for (name in there) model(name).run {
            assertEquals(name, listed.getInt(name), indexCount / 3)
            assertTrue("$name has ${indexCount / 3} triangles", indexCount / 3 <= 1500)
            assertTrue(name, texture)
            assertEquals(name, 0, vertices.remaining() % Model.TEXTURED_STRIDE)
        }
    }

    @Test fun `a jumper is knitted from its chart`() {
        val white = Picture(256, 256, ByteBuffer.allocateDirect(256 * 256 * 4).apply { while (hasRemaining()) put(-1); flip() })
        val p = knitted(Jumper(Pattern.HEARTS, Yarn.TEAL, Yarn.CREAM), white)
        fun at(stitch: Int, row: Int) = p.bytes.run { val i = ((row * 16 + 8) * p.wide + stitch * 16 + 8) * 4; (get(i).toInt() and 255 shl 16) or (get(i + 1).toInt() and 255 shl 8) or (get(i + 2).toInt() and 255) }
        for (y in 0 until 8) for (x in 0 until 24) assertEquals((if (Pattern.HEARTS.second(x, y)) Yarn.CREAM else Yarn.TEAL).color, at(x, y))
    }

    @Test fun `the camera sees Purl, and moves aside for a card`() {
        for ((w, h) in listOf(1280f to 800f, 800f to 360f, 360f to 640f, 800f to 1280f)) {
            val c = Camera()
            c.resize(w, h)
            c.follow(Shot.PLAY, 0f, 10f, 0f)
            fun on(x: Float, y: Float, z: Float) = c.matrix.let { m -> val k = m[3] * x + m[7] * y + m[11] * z + m[15]; (m[0] * x + m[4] * y + m[8] * z + m[12]) / k to (m[1] * x + m[5] * y + m[9] * z + m[13]) / k }
            val (x, y) = on(0f, 0.4f, -10f)
            assertTrue("$w x $h: $x, $y", x in -0.4f..0.4f && y in -0.8f..0f)
            assertTrue("four rows ahead are in sight", on(0f, 0f, -14f).second < 1f)
            c.toSide = -0.42f
            repeat(120) { c.follow(Shot.PLAY, 0f, 10f, 1 / 60f) }
            assertEquals(x - 0.42f, on(0f, 0.4f, -10f).first, 0.02f)
        }
    }
}
