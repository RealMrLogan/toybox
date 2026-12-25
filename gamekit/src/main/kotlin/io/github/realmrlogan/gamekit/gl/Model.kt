package io.github.realmrlogan.gamekit.gl

import org.json.JSONObject
import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * One mesh, ready for OpenGL. Each vertex is [STRIDE] bytes: position (3 floats), normal (4 signed bytes),
 * colour (4 bytes; alpha is how much it glows, unless the game's shaders say otherwise).
 * With a [texture], a place on it comes last (2 floats), and each vertex is [TEXTURED_STRIDE] bytes.
 */
class Model(val vertices: ByteBuffer, val indices: ByteBuffer, val indexCount: Int, val texture: Boolean = false) {
    val stride get() = if (texture) TEXTURED_STRIDE else STRIDE

    companion object {
        const val STRIDE = 20
        const val TEXTURED_STRIDE = 28

        /** Reads a file with a single mesh, and its places on a texture if it has them. */
        fun parse(file: ByteArray): Model = Glb(file).mesh(0)
    }
}

/** A body part. It turns about its [pivot], and moves with its [parent]: an index into [Rig.parts], or -1. */
class Part(val name: String, val parent: Int, val pivot: FloatArray, val model: Model?)

/** Moves some parts through [seconds]. */
class Clip(val name: String, val seconds: Float, val tracks: List<Track>)

/** One part's turn (as a quaternion) or shift over time. [values] holds 4 or 3 numbers for each of [times]. */
class Track(val part: Int, val turns: Boolean, val times: FloatArray, val values: FloatArray)

/** A figure: parts that move, and the ways they move. Parents always come before their children. */
class Rig(val parts: List<Part>, val clips: Map<String, Clip>) {
    companion object {
        fun parse(file: ByteArray): Rig = Glb(file).rig()
    }
}

/** Reads only what our own .glb files use: float positions and normals, byte colours, short indices, and moves with even steps. */
private class Glb(private val file: ByteArray) {
    private val b = ByteBuffer.wrap(file).order(ByteOrder.LITTLE_ENDIAN).also { require(it.getInt(0) == MAGIC) { "Not a .glb file" } }
    private val jsonSize = b.getInt(12)
    private val json = JSONObject(String(file, 20, jsonSize, Charsets.UTF_8))
    private val data = 20 + jsonSize + 8 // the binary chunk, after its own 8-byte header
    private val accessors = json.getJSONArray("accessors")
    private val views = json.getJSONArray("bufferViews")

    private inner class Column(index: Int, type: Int, tight: Int) {
        private val a = accessors.getJSONObject(index).also { require(it.getInt("componentType") == type) { "Unexpected type for accessor $index" } }
        private val v = views.getJSONObject(a.getInt("bufferView"))
        val count = a.getInt("count")
        private val start = data + v.optInt("byteOffset") + a.optInt("byteOffset")
        private val stride = v.optInt("byteStride", tight).let { if (it == 0) tight else it }
        fun at(i: Int) = start + i * stride
    }

    fun mesh(index: Int): Model {
        val primitive = json.getJSONArray("meshes").getJSONObject(index).getJSONArray("primitives").getJSONObject(0)
        val attributes = primitive.getJSONObject("attributes")
        val position = Column(attributes.getInt("POSITION"), FLOAT, 12)
        val normal = Column(attributes.getInt("NORMAL"), FLOAT, 12)
        val colour = Column(attributes.getInt("COLOR_0"), UBYTE, 4)
        val texture = if (attributes.has("TEXCOORD_0")) Column(attributes.getInt("TEXCOORD_0"), FLOAT, 8) else null
        val order = Column(primitive.getInt("indices"), USHORT, 2)

        val out = direct(position.count * if (texture != null) Model.TEXTURED_STRIDE else Model.STRIDE)
        for (i in 0 until position.count) {
            for (k in 0..2) out.putFloat(b.getFloat(position.at(i) + 4 * k))
            for (k in 0..2) out.put((b.getFloat(normal.at(i) + 4 * k) * 127).toInt().toByte())
            out.put(0)
            for (k in 0..3) out.put(b.get(colour.at(i) + k))
            if (texture != null) for (k in 0..1) out.putFloat(b.getFloat(texture.at(i) + 4 * k))
        }
        val indices = direct(order.count * 2)
        for (i in 0 until order.count) indices.putShort(b.getShort(order.at(i)))
        out.flip(); indices.flip()
        return Model(out, indices, order.count, texture != null)
    }

    fun rig(): Rig {
        val nodes = json.getJSONArray("nodes")
        val parentOf = IntArray(nodes.length()) { -1 }
        for (i in parentOf.indices) nodes.getJSONObject(i).optJSONArray("children")?.let { c -> for (k in 0 until c.length()) parentOf[c.getInt(k)] = i }
        val sorted = parentOf.indices.sortedBy { i -> generateSequence(i) { parentOf[it].takeIf { p -> p >= 0 } }.count() }
        val place = IntArray(parentOf.size).also { p -> sorted.forEachIndexed { at, node -> p[node] = at } }
        val parts = sorted.map { i ->
            val n = nodes.getJSONObject(i)
            val t = n.optJSONArray("translation")
            Part(
                n.optString("name"), if (parentOf[i] < 0) -1 else place[parentOf[i]],
                FloatArray(3) { t?.getDouble(it)?.toFloat() ?: 0f },
                if (n.has("mesh")) mesh(n.getInt("mesh")) else null,
            )
        }
        val animations = json.optJSONArray("animations")
        val clips = (0 until (animations?.length() ?: 0)).map { clip(animations!!.getJSONObject(it), place) }
        return Rig(parts, clips.associateBy { it.name })
    }

    private fun clip(a: JSONObject, place: IntArray): Clip {
        val channels = a.getJSONArray("channels")
        val samplers = a.getJSONArray("samplers")
        val tracks = (0 until channels.length()).mapNotNull { i ->
            val target = channels.getJSONObject(i).getJSONObject("target")
            val turns = when (target.getString("path")) { "rotation" -> true; "translation" -> false; else -> return@mapNotNull null }
            val s = samplers.getJSONObject(channels.getJSONObject(i).getInt("sampler"))
            Track(place[target.getInt("node")], turns, floats(s.getInt("input"), 1), floats(s.getInt("output"), if (turns) 4 else 3))
        }
        return Clip(a.getString("name"), tracks.maxOf { it.times.last() }, tracks)
    }

    private fun floats(index: Int, size: Int): FloatArray {
        val c = Column(index, FLOAT, size * 4)
        return FloatArray(c.count * size) { b.getFloat(c.at(it / size) + 4 * (it % size)) }
    }

    private companion object {
        const val MAGIC = 0x46546C67 // "glTF"
        const val FLOAT = 5126
        const val UBYTE = 5121
        const val USHORT = 5123
        fun direct(bytes: Int): ByteBuffer = ByteBuffer.allocateDirect(bytes).order(ByteOrder.nativeOrder())
    }
}
