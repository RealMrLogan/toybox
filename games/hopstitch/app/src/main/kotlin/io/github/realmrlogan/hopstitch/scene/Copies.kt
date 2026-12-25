package io.github.realmrlogan.hopstitch.scene

import android.opengl.GLES30.*
import io.github.realmrlogan.gamekit.gl.Mesh
import io.github.realmrlogan.gamekit.gl.Model
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer

internal const val COLUMNS = 3          // of four floats, for each copy
private const val FLOATS = COLUMNS * 4
private const val MOST = 1400           // copies in one frame, of everything together
private const val WHITE = 0xFFFFFF

/** What a thing is: the ground, something with a shadow, something without one, or only a shadow. */
enum class Layer { FLAT, SOLID, LIGHT, SHADE }

/** One model, and where its copies stand this frame. */
class Copies(val name: String, val layer: Layer) {
    var mesh: Mesh? = null
    internal var data = FloatArray(16 * FLOATS)
    var count = 0; internal set
    internal var first = 0

    /** Adds a copy. [floor] is the height of the ground its shadow falls on. */
    fun add(
        x: Float, y: Float, z: Float, yaw: Float = 0f, tint: Int = WHITE, wide: Float = 1f, tall: Float = wide,
        pitch: Float = 0f, roll: Float = 0f, floor: Float = 0f,
    ) {
        if ((count + 1) * FLOATS > data.size) data = data.copyOf(data.size * 2)
        val f = data
        var i = count++ * FLOATS
        f[i++] = x; f[i++] = y; f[i++] = z; f[i++] = yaw
        f[i++] = pitch; f[i++] = roll; f[i++] = wide; f[i++] = tall
        f[i++] = (tint shr 16 and 255) / 255f; f[i++] = (tint shr 8 and 255) / 255f; f[i++] = (tint and 255) / 255f; f[i] = floor
    }

    /** Adds a row of the ground, with the numbers GROUND_VERTEX wants. */
    fun strip(slid: Float, y: Float, z: Float, strip: Int, left: Float, right: Float, bright: Float) {
        if ((count + 1) * FLOATS > data.size) data = data.copyOf(data.size * 2)
        val f = data
        var i = count++ * FLOATS
        f[i++] = slid; f[i++] = y; f[i++] = z; f[i++] = strip.toFloat()
        f[i++] = left; f[i++] = right; f[i++] = bright; f[i++] = 0f
        f[i++] = 1f; f[i++] = 1f; f[i++] = 1f; f[i] = 0f
    }
}

/** Every model there is, each drawn with one call however many copies it has. */
class Cast(private val read: (String) -> ByteArray) {
    val all = ArrayList<Copies>()
    private val named = HashMap<String, Copies>()
    private val floats: FloatBuffer = ByteBuffer.allocateDirect(MOST * FLOATS * 4).order(ByteOrder.nativeOrder()).asFloatBuffer()
    private var buffer = 0

    fun of(name: String, layer: Layer = Layer.SOLID, model: Model? = null) = named.getOrPut(name) {
        Copies(name, layer).also { all += it; if (model != null) it.mesh = Mesh.upload(model, COLUMNS) }
    }

    /** For a new OpenGL context: nothing from before is left. */
    fun create() {
        all.clear(); named.clear()
        val id = IntArray(1)
        glGenBuffers(1, id, 0); buffer = id[0]
    }

    /** Loads [c] now if it isn't yet. */
    fun load(c: Copies) { if (c.mesh == null) c.mesh = Mesh.upload(Model.parse(read(c.name)), COLUMNS) }

    /** Loads one more model, so that a new blanket never has to wait for its own. False once all are there. */
    fun loadOne(): Boolean {
        for (i in all.indices) if (all[i].mesh == null) { load(all[i]); return true }
        return false
    }

    fun clear() { for (i in all.indices) all[i].count = 0 }

    /** Hands this frame's copies to the graphics card. */
    fun send() {
        floats.clear()
        var n = 0
        for (i in all.indices) {
            val c = all[i]
            c.count = minOf(c.count, MOST - n)
            if (c.count > 0) load(c)
            c.first = n
            floats.put(c.data, 0, c.count * FLOATS)
            n += c.count
        }
        floats.flip()
        glBindBuffer(GL_ARRAY_BUFFER, buffer)
        glBufferData(GL_ARRAY_BUFFER, MOST * FLOATS * 4, null, GL_STREAM_DRAW) // a fresh block, so the card never waits
        glBufferSubData(GL_ARRAY_BUFFER, 0, floats.remaining() * 4, floats)
    }

    fun draw(layer: Layer) { for (i in all.indices) if (all[i].layer == layer) draw(all[i]) }

    fun draw(c: Copies) { if (c.count > 0) c.mesh!!.drawMany(buffer, c.first, c.count) }

    /** For the debug read-out and the tests. */
    val triangles: Int get() {
        var n = 0
        for (i in all.indices) all[i].let { n += (it.mesh?.indexCount ?: 0) / 3 * it.count * if (it.layer == Layer.SOLID) 2 else 1 }
        return n
    }
}
