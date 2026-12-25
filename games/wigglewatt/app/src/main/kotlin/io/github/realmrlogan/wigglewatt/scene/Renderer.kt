package io.github.realmrlogan.wigglewatt.scene

import android.opengl.GLES30.*
import io.github.realmrlogan.gamekit.gl.Program
import java.nio.ByteBuffer
import java.nio.ByteOrder

/** A picture's bytes, red first. */
class Picture(val w: Int, val h: Int, val bytes: ByteBuffer)

private const val SMALLER = 6     // the light is painted this much smaller than the screen, since it's blurred anyway

/** Puts what [Painter] has made on the screen: the light into a small picture, the ground lit by it, and the glass on top. Two textures and three or four draw calls. */
class Renderer {
    private lateinit var glass: Program; private lateinit var ground: Program
    private val sheets = IntArray(2); private var tile = 0; private var light = 0; private var lightFrame = 0
    private var vao = 0; private var empty = 0; private val buffers = IntArray(2)
    private var w = 1; private var h = 1; private var lw = 1; private var lh = 1
    private val corners = ByteBuffer.allocateDirect(24000 * 16).order(ByteOrder.nativeOrder()).asIntBuffer()
    private val order = ByteBuffer.allocateDirect(24000 * 3).order(ByteOrder.nativeOrder()).asShortBuffer()

    fun create(common: Picture) {
        glass = Program(GLASS_VERTEX, GLASS_FRAGMENT); ground = Program(GROUND_VERTEX, GROUND_FRAGMENT)
        val ids = IntArray(5); glGenTextures(5, ids, 0); sheets[0] = ids[0]; sheets[1] = ids[1]; tile = ids[2]; light = ids[3]
        load(sheets[0], common, false)
        glGenBuffers(2, buffers, 0)
        val v = IntArray(2); glGenVertexArrays(2, v, 0); vao = v[0]; empty = v[1]
        glBindVertexArray(vao)
        glBindBuffer(GL_ARRAY_BUFFER, buffers[0]); glBindBuffer(GL_ELEMENT_ARRAY_BUFFER, buffers[1])
        glVertexAttribPointer(0, 2, GL_FLOAT, false, 16, 0); glVertexAttribPointer(1, 2, GL_UNSIGNED_SHORT, true, 16, 8); glVertexAttribPointer(2, 4, GL_UNSIGNED_BYTE, true, 16, 12)
        for (i in 0..2) glEnableVertexAttribArray(i)
        glBindVertexArray(0)
        val f = IntArray(1); glGenFramebuffers(1, f, 0); lightFrame = f[0]
        glDisable(GL_DEPTH_TEST); glDisable(GL_STENCIL_TEST); glDisable(GL_CULL_FACE); glDisable(GL_DITHER)
    }

    fun enter(local: Picture, floor: Picture) { load(sheets[1], local, false); load(tile, floor, true) }

    private fun load(id: Int, p: Picture, again: Boolean) {
        glBindTexture(GL_TEXTURE_2D, id)
        glTexImage2D(GL_TEXTURE_2D, 0, GL_RGBA, p.w, p.h, 0, GL_RGBA, GL_UNSIGNED_BYTE, p.bytes)
        glGenerateMipmap(GL_TEXTURE_2D)
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, GL_LINEAR_MIPMAP_NEAREST); glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, GL_LINEAR)
        if (!again) glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAX_LEVEL, 2) // further down, neighbours would run into each other
        val wrap = if (again) GL_REPEAT else GL_CLAMP_TO_EDGE; glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_S, wrap); glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_T, wrap)
    }

    fun resize(w: Int, h: Int) {
        this.w = w; this.h = h; lw = maxOf(1, w / SMALLER); lh = maxOf(1, h / SMALLER)
        glBindTexture(GL_TEXTURE_2D, light); glTexImage2D(GL_TEXTURE_2D, 0, GL_RGBA, lw, lh, 0, GL_RGBA, GL_UNSIGNED_BYTE, null)
        for (k in intArrayOf(GL_TEXTURE_MIN_FILTER, GL_TEXTURE_MAG_FILTER)) glTexParameteri(GL_TEXTURE_2D, k, GL_LINEAR)
        for (k in intArrayOf(GL_TEXTURE_WRAP_S, GL_TEXTURE_WRAP_T)) glTexParameteri(GL_TEXTURE_2D, k, GL_CLAMP_TO_EDGE)
        glBindFramebuffer(GL_FRAMEBUFFER, lightFrame); glFramebufferTexture2D(GL_FRAMEBUFFER, GL_COLOR_ATTACHMENT0, GL_TEXTURE_2D, light, 0); glBindFramebuffer(GL_FRAMEBUFFER, 0)
    }

    fun draw(p: Painter, c: Camera, size: Float, dusk: Int, dark: Float) {
        glBindFramebuffer(GL_FRAMEBUFFER, lightFrame); glViewport(0, 0, lw, lh); glClearColor(0f, 0f, 0f, 1f); glClear(GL_COLOR_BUFFER_BIT)
        batch(p.glow, c)
        glBindFramebuffer(GL_FRAMEBUFFER, 0); glViewport(0, 0, w, h); glClear(GL_COLOR_BUFFER_BIT or GL_DEPTH_BUFFER_BIT or GL_STENCIL_BUFFER_BIT)
        glDisable(GL_BLEND); glUseProgram(ground.id)
        glActiveTexture(GL_TEXTURE1); glBindTexture(GL_TEXTURE_2D, light); glActiveTexture(GL_TEXTURE0); glBindTexture(GL_TEXTURE_2D, tile)
        glUniform1i(ground.at("ground"), 0); glUniform1i(ground.at("light"), 1); view(ground, c); glUniform1f(ground.at("size"), size)
        val k = (1f - 0.8f * dark) / 255f; glUniform3f(ground.at("dusk"), (dusk shr 16 and 255) * k, (dusk shr 8 and 255) * k, (dusk and 255) * k)
        glBindVertexArray(empty); glDrawArrays(GL_TRIANGLES, 0, 3)
        batch(p.glass, c)
        glBindVertexArray(0)
    }

    private fun view(p: Program, c: Camera) = glUniform4f(p.at("view"), c.x, c.y, 1f / c.halfW, 1f / c.halfH)

    private fun batch(b: Batch, c: Camera) {
        glEnable(GL_BLEND); glBlendFunc(GL_ONE, GL_ONE_MINUS_SRC_ALPHA)
        glUseProgram(glass.id); view(glass, c); glUniform1i(glass.at("sheet"), 0); glActiveTexture(GL_TEXTURE0)
        corners.clear(); corners.put(b.corners, 0, b.cornerCount * 4).flip(); order.clear(); order.put(b.order, 0, b.orderCount).flip()
        glBindVertexArray(vao); glBindBuffer(GL_ARRAY_BUFFER, buffers[0])
        glBufferData(GL_ARRAY_BUFFER, b.cornerCount * 16, corners, GL_STREAM_DRAW); glBufferData(GL_ELEMENT_ARRAY_BUFFER, b.orderCount * 2, order, GL_STREAM_DRAW)
        var from = 0
        for (i in 0 until b.runs) { val n = b.runEnd[i] - from; if (n > 0) { glBindTexture(GL_TEXTURE_2D, sheets[b.runSheet[i]]); glDrawElements(GL_TRIANGLES, n, GL_UNSIGNED_SHORT, from * 2) }; from = b.runEnd[i] }
    }
}
