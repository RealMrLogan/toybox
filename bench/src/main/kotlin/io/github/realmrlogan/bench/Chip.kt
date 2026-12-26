package io.github.realmrlogan.bench

import android.opengl.GLES20
import android.opengl.GLES30
import org.robolectric.annotation.Implementation
import org.robolectric.annotation.Implements
import java.nio.Buffer

/** What the last frame sent to a graphics chip that isn't there. Every shader compiles, and nothing is drawn. */
object Chip {
    var draws = 0; var triangles = 0L; var sent = 0L
    private var names = 0
    fun clear() { draws = 0; triangles = 0; sent = 0 }
    internal fun drew(mode: Int, count: Int, copies: Int = 1) { draws++; triangles += (if (mode == GLES20.GL_TRIANGLES) count / 3 else maxOf(0, count - 2)).toLong() * copies }
    internal fun fresh(into: IntArray, from: Int, n: Int) { for (i in 0 until n) into[from + i] = ++names }
    internal fun name() = ++names
}

@Implements(GLES20::class)
open class ShadowChip20 {
    companion object {
        @Implementation @JvmStatic fun glCreateProgram() = Chip.name()
        @Implementation @JvmStatic fun glCreateShader(type: Int) = Chip.name()
        @Implementation @JvmStatic fun glGetShaderiv(shader: Int, what: Int, out: IntArray, at: Int) { out[at] = 1 }
        @Implementation @JvmStatic fun glGetProgramiv(program: Int, what: Int, out: IntArray, at: Int) { out[at] = 1 }
        @Implementation @JvmStatic fun glGetUniformLocation(program: Int, name: String) = 1
        @Implementation @JvmStatic fun glGetAttribLocation(program: Int, name: String) = 1
        @Implementation @JvmStatic fun glCheckFramebufferStatus(target: Int) = GLES20.GL_FRAMEBUFFER_COMPLETE
        @Implementation @JvmStatic fun glGenBuffers(n: Int, out: IntArray, at: Int) = Chip.fresh(out, at, n)
        @Implementation @JvmStatic fun glGenTextures(n: Int, out: IntArray, at: Int) = Chip.fresh(out, at, n)
        @Implementation @JvmStatic fun glGenFramebuffers(n: Int, out: IntArray, at: Int) = Chip.fresh(out, at, n)
        @Implementation @JvmStatic fun glGenRenderbuffers(n: Int, out: IntArray, at: Int) = Chip.fresh(out, at, n)
        @Implementation @JvmStatic fun glDrawArrays(mode: Int, first: Int, count: Int) = Chip.drew(mode, count)
        @Implementation @JvmStatic fun glDrawElements(mode: Int, count: Int, type: Int, offset: Int) = Chip.drew(mode, count)
        @Implementation @JvmStatic fun glDrawElements(mode: Int, count: Int, type: Int, indices: Buffer?) = Chip.drew(mode, count)
        @Implementation @JvmStatic fun glBufferData(target: Int, size: Int, data: Buffer?, usage: Int) { if (data != null) Chip.sent += size }
        @Implementation @JvmStatic fun glBufferSubData(target: Int, offset: Int, size: Int, data: Buffer?) { Chip.sent += size }
    }
}

@Implements(GLES30::class)
class ShadowChip30 : ShadowChip20() {
    companion object {
        @Implementation @JvmStatic fun glGenVertexArrays(n: Int, out: IntArray, at: Int) = Chip.fresh(out, at, n)
        @Implementation @JvmStatic fun glDrawArraysInstanced(mode: Int, first: Int, count: Int, copies: Int) = Chip.drew(mode, count, copies)
        @Implementation @JvmStatic fun glDrawElementsInstanced(mode: Int, count: Int, type: Int, offset: Int, copies: Int) = Chip.drew(mode, count, copies)
        @Implementation @JvmStatic fun glDrawElementsInstanced(mode: Int, count: Int, type: Int, indices: Buffer?, copies: Int) = Chip.drew(mode, count, copies)
        @Implementation @JvmStatic fun glDrawRangeElements(mode: Int, start: Int, end: Int, count: Int, type: Int, offset: Int) = Chip.drew(mode, count)
    }
}
