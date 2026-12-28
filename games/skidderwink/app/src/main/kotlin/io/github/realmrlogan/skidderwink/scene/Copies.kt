package io.github.realmrlogan.skidderwink.scene

import android.opengl.GLES30.*
import io.github.realmrlogan.gamekit.gl.Mesh
import io.github.realmrlogan.gamekit.gl.Model
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import kotlin.math.cos
import kotlin.math.sin

private const val COLUMNS = 5           // of four floats for each copy: a matrix by its rows, and two paints
private const val FLOATS = COLUMNS * 4
private const val MOST = 420            // copies at once, of everything together

/** Everything that shares a model, gathered for one draw call. Only for the thread that owns the OpenGL context. */
class Batch(val mesh: Mesh, val casts: Boolean) {
    internal var data = FloatArray(4 * FLOATS)
    var count = 0; internal set
    internal var first = 0
}

/** All the copies in one picture. */
class Copies(private val read: (String) -> ByteArray) {
    private val batches = HashMap<String, Batch>()
    val all = ArrayList<Batch>()
    private var buffer = 0
    private val floats: FloatBuffer = ByteBuffer.allocateDirect(MOST * FLOATS * 4).order(ByteOrder.nativeOrder()).asFloatBuffer()
    /** The matrix that [put] uses, by its rows. */
    val at = FloatArray(12)
    var triangles = 0; private set

    /** For every new context: after a lost one, nothing from before is left. */
    fun create() {
        batches.clear(); all.clear()
        val id = IntArray(1); glGenBuffers(1, id, 0); buffer = id[0]
    }

    fun clear() { for (i in all.indices) all[i].count = 0; triangles = 0 }

    fun batch(name: String, casts: Boolean = true) = batches.getOrPut(name) { Batch(Mesh.upload(Model.parse(read(name)), COLUMNS), casts).also { all += it } }

    /** Upright at x, y, z, turned by [yaw] and [size] times as big. */
    fun stand(x: Float, y: Float, z: Float, yaw: Float = 0f, size: Float = 1f, high: Float = size, long: Float = size) {
        val c = cos(yaw); val s = sin(yaw); val m = at
        m[0] = c * size; m[1] = 0f; m[2] = s * long; m[3] = x
        m[4] = 0f; m[5] = high; m[6] = 0f; m[7] = y
        m[8] = -s * size; m[9] = 0f; m[10] = c * long; m[11] = z
    }

    /** One more copy, where [at] says. */
    fun put(b: Batch, first: Int = 0xFFFFFF, second: Int = 0xFFFFFF, glow: Float = 0f) {
        if ((b.count + 1) * FLOATS > b.data.size) b.data = b.data.copyOf(b.data.size * 2)
        val f = b.data; val o = b.count++ * FLOATS
        for (i in 0 until 12) f[o + i] = at[i]
        f[o + 12] = (first shr 16 and 255) / 255f; f[o + 13] = (first shr 8 and 255) / 255f; f[o + 14] = (first and 255) / 255f; f[o + 15] = glow
        f[o + 16] = (second shr 16 and 255) / 255f; f[o + 17] = (second shr 8 and 255) / 255f; f[o + 18] = (second and 255) / 255f; f[o + 19] = 0f
    }

    fun send() {
        floats.clear()
        var n = 0
        for (i in all.indices) {
            val b = all[i]
            b.count = minOf(b.count, MOST - n); b.first = n
            floats.put(b.data, 0, b.count * FLOATS)
            n += b.count
        }
        floats.flip()
        glBindBuffer(GL_ARRAY_BUFFER, buffer)
        glBufferData(GL_ARRAY_BUFFER, MOST * FLOATS * 4, null, GL_STREAM_DRAW) // a fresh block, so the GPU never waits
        glBufferSubData(GL_ARRAY_BUFFER, 0, floats.remaining() * 4, floats)
    }

    fun draw(b: Batch) { if (b.count == 0) return; triangles += b.mesh.indexCount / 3 * b.count; b.mesh.drawMany(buffer, b.first, b.count) }
}
