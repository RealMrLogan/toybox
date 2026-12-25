package io.github.realmrlogan.snackhorizon.scene

import org.json.JSONObject
import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * One 3D model from a .glb file, ready for OpenGL. Each vertex is [STRIDE] bytes: position (3 floats),
 * normal (4 signed bytes), colour (4 bytes; alpha is how much it glows).
 */
class Model(val vertices: ByteBuffer, val indices: ByteBuffer, val indexCount: Int) {
    companion object {
        const val STRIDE = 20
        private const val GLB = 0x46546C67 // "glTF"
        private const val FLOAT = 5126
        private const val UBYTE = 5121
        private const val USHORT = 5123

        /** Reads only what our own models use: one mesh, one primitive, float positions and normals, byte colours, short indices. */
        fun parse(file: ByteArray): Model {
            val b = ByteBuffer.wrap(file).order(ByteOrder.LITTLE_ENDIAN)
            require(b.getInt(0) == GLB) { "Not a .glb file" }
            val jsonSize = b.getInt(12)
            val json = JSONObject(String(file, 20, jsonSize, Charsets.UTF_8))
            val data = 20 + jsonSize + 8 // the binary chunk, after its own 8-byte header

            val accessors = json.getJSONArray("accessors")
            val views = json.getJSONArray("bufferViews")
            val primitive = json.getJSONArray("meshes").getJSONObject(0).getJSONArray("primitives").getJSONObject(0)
            val attributes = primitive.getJSONObject("attributes")

            class Column(index: Int, type: Int, tight: Int) {
                private val a = accessors.getJSONObject(index).also { require(it.getInt("componentType") == type) { "Unexpected type for accessor $index" } }
                private val v = views.getJSONObject(a.getInt("bufferView"))
                val count = a.getInt("count")
                private val start = data + v.optInt("byteOffset") + a.optInt("byteOffset")
                private val stride = v.optInt("byteStride", tight).let { if (it == 0) tight else it }
                fun at(i: Int) = start + i * stride
            }
            val position = Column(attributes.getInt("POSITION"), FLOAT, 12)
            val normal = Column(attributes.getInt("NORMAL"), FLOAT, 12)
            val colour = Column(attributes.getInt("COLOR_0"), UBYTE, 4)
            val index = Column(primitive.getInt("indices"), USHORT, 2)

            val out = direct(position.count * STRIDE)
            for (i in 0 until position.count) {
                for (k in 0..2) out.putFloat(b.getFloat(position.at(i) + 4 * k))
                for (k in 0..2) out.put((b.getFloat(normal.at(i) + 4 * k) * 127).toInt().toByte())
                out.put(0)
                for (k in 0..3) out.put(b.get(colour.at(i) + k))
            }
            val order = direct(index.count * 2)
            for (i in 0 until index.count) order.putShort(b.getShort(index.at(i)))
            out.flip(); order.flip()
            return Model(out, order, index.count)
        }

        private fun direct(bytes: Int) = ByteBuffer.allocateDirect(bytes).order(ByteOrder.nativeOrder())
    }
}
