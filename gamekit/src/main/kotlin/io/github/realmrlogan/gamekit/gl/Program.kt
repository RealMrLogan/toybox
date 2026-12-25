package io.github.realmrlogan.gamekit.gl

import android.opengl.GLES30.*

/** A compiled pair of shaders. Create it on the thread that owns the OpenGL context. */
class Program(vertex: String, fragment: String) {
    val id = glCreateProgram()
    init {
        for ((type, source) in listOf(GL_VERTEX_SHADER to vertex, GL_FRAGMENT_SHADER to fragment)) {
            val s = glCreateShader(type)
            glShaderSource(s, source)
            glCompileShader(s)
            val ok = IntArray(1)
            glGetShaderiv(s, GL_COMPILE_STATUS, ok, 0)
            check(ok[0] != 0) { glGetShaderInfoLog(s) }
            glAttachShader(id, s)
        }
        glLinkProgram(id)
        val ok = IntArray(1)
        glGetProgramiv(id, GL_LINK_STATUS, ok, 0)
        check(ok[0] != 0) { glGetProgramInfoLog(id) }
    }
    private val places = HashMap<String, Int>()
    fun at(name: String) = places.getOrPut(name) { glGetUniformLocation(id, name) }
}

/** Sets the uniform at [at] to a colour: three numbers, or four with an [alpha]. */
fun color(at: Int, rgb: Int, alpha: Float = -1f) {
    val r = (rgb shr 16 and 255) / 255f
    val g = (rgb shr 8 and 255) / 255f
    val b = (rgb and 255) / 255f
    if (alpha < 0f) glUniform3f(at, r, g, b) else glUniform4f(at, r, g, b, alpha)
}

/** This shader with [name] defined. `#version` has to stay the first line, before any `#define`. */
fun String.defining(name: String): String = "#define $name\n$this".lines().sortedBy { !it.startsWith("#version") }.joinToString("\n")
