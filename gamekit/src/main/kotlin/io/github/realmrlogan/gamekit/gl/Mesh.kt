package io.github.realmrlogan.gamekit.gl

import android.opengl.GLES30.*

/**
 * A [Model] in the graphics card's memory. Columns 0 to 2 are the model's own: position, normal and colour.
 * The copies' columns come next, and after those the place on the texture, if the model has one.
 */
class Mesh private constructor(val vao: Int, private val vbo: Int, private val ibo: Int, val indexCount: Int, private val instanceColumns: Int) {
    /**
     * Draws [count] copies. Each takes [instanceColumns] groups of four floats from [buffer], from copy [first] on.
     * ES 3.0 has no "start at instance n", so the instance columns are pointed there instead.
     */
    fun drawMany(buffer: Int, first: Int, count: Int) {
        if (count <= 0) return
        glBindVertexArray(vao)
        glBindBuffer(GL_ARRAY_BUFFER, buffer)
        val stride = instanceColumns * 16
        for (i in 0 until instanceColumns) {
            glEnableVertexAttribArray(OWN_COLUMNS + i)
            glVertexAttribPointer(OWN_COLUMNS + i, 4, GL_FLOAT, false, stride, first * stride + 16 * i)
        }
        glDrawElementsInstanced(GL_TRIANGLES, indexCount, GL_UNSIGNED_SHORT, 0, count)
        glBindVertexArray(0)
    }

    fun delete() {
        glDeleteVertexArrays(1, intArrayOf(vao), 0)
        glDeleteBuffers(2, intArrayOf(vbo, ibo), 0)
    }

    companion object {
        private const val OWN_COLUMNS = 3

        /** [instanceColumns] is how many groups of four floats each copy gets in [drawMany]. */
        fun upload(m: Model, instanceColumns: Int): Mesh {
            val vao = IntArray(1)
            val buffers = IntArray(2)
            glGenVertexArrays(1, vao, 0)
            glGenBuffers(2, buffers, 0)
            glBindVertexArray(vao[0])
            glBindBuffer(GL_ARRAY_BUFFER, buffers[0])
            glBufferData(GL_ARRAY_BUFFER, m.vertices.remaining(), m.vertices, GL_STATIC_DRAW)
            glVertexAttribPointer(0, 3, GL_FLOAT, false, m.stride, 0)
            glVertexAttribPointer(1, 4, GL_BYTE, true, m.stride, 12)
            glVertexAttribPointer(2, 4, GL_UNSIGNED_BYTE, true, m.stride, 16)
            for (i in 0 until OWN_COLUMNS) glEnableVertexAttribArray(i)
            if (m.texture) {
                glVertexAttribPointer(OWN_COLUMNS + instanceColumns, 2, GL_FLOAT, false, m.stride, 20)
                glEnableVertexAttribArray(OWN_COLUMNS + instanceColumns)
            }
            for (i in 0 until instanceColumns) glVertexAttribDivisor(OWN_COLUMNS + i, 1)
            glBindBuffer(GL_ELEMENT_ARRAY_BUFFER, buffers[1])
            glBufferData(GL_ELEMENT_ARRAY_BUFFER, m.indices.remaining(), m.indices, GL_STATIC_DRAW)
            glBindVertexArray(0)
            return Mesh(vao[0], buffers[0], buffers[1], m.indexCount, instanceColumns)
        }
    }
}
