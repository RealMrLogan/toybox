package io.github.realmrlogan.snackhorizon.screens

import android.annotation.SuppressLint
import android.content.Context
import android.opengl.GLSurfaceView
import io.github.realmrlogan.snackhorizon.scene.StageRenderer
import javax.microedition.khronos.egl.EGL10
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.egl.EGLDisplay
import javax.microedition.khronos.opengles.GL10

private const val MOST_PIXELS_ACROSS = 1600f // drawn smaller and scaled up beyond this: big screens often come with slow graphics

/** Where the 3D happens. Runs [game] on its own drawing thread. */
@SuppressLint("ViewConstructor") // only ever made in code
class StageView(c: Context, private val game: Game) : GLSurfaceView(c) {
    /** For the debug read-out: frames in the last second, and the slowest one's work in milliseconds. */
    @Volatile var fps = 0; private set
    @Volatile var slowestMs = 0; private set

    init {
        setEGLContextClientVersion(3)
        setEGLConfigChooser(::chooseConfig)
        preserveEGLContextOnPause = true
        val stage = StageRenderer { name -> c.assets.open("models/$name.glb").use { it.readBytes() } }
        setRenderer(object : Renderer {
            private var last = 0L
            private var second = 0L
            private var frames = 0
            private var slowest = 0L

            override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) { stage.create(); last = 0L }

            override fun onSurfaceChanged(gl: GL10?, w: Int, h: Int) = stage.resize(w, h)

            override fun onDrawFrame(gl: GL10?) {
                val now = System.nanoTime()
                val dt = if (last == 0L) 0f else ((now - last) / 1e9f).coerceIn(0f, 1 / 20f) // no leaps after a stall
                last = now
                synchronized(game) {
                    game.step(dt)
                    stage.draw(game.journey, game.camera, game.skin, if (game.paused) 0f else dt)
                }
                frames++
                slowest = maxOf(slowest, System.nanoTime() - now)
                if (now - second > 1_000_000_000L) {
                    fps = frames; slowestMs = (slowest / 1_000_000).toInt()
                    second = now; frames = 0; slowest = 0
                }
            }
        })
    }

    override fun onSizeChanged(w: Int, h: Int, ow: Int, oh: Int) {
        super.onSizeChanged(w, h, ow, oh)
        synchronized(game) { game.camera.resize(w.toFloat(), h.toFloat()) }
        val shrink = MOST_PIXELS_ACROSS / maxOf(w, h)
        if (shrink < 1f) holder.setFixedSize((w * shrink).toInt(), (h * shrink).toInt())
    }

    /** Smooth edges if the device can, plain ones if not; a stencil either way, for the shadows. */
    private fun chooseConfig(egl: EGL10, display: EGLDisplay): EGLConfig {
        for (samples in intArrayOf(4, 2, 0)) {
            val want = intArrayOf(
                EGL10.EGL_RED_SIZE, 8, EGL10.EGL_GREEN_SIZE, 8, EGL10.EGL_BLUE_SIZE, 8,
                EGL10.EGL_DEPTH_SIZE, 24, EGL10.EGL_STENCIL_SIZE, 8,
                EGL10.EGL_RENDERABLE_TYPE, 0x40, // EGL_OPENGL_ES3_BIT
                EGL10.EGL_SAMPLE_BUFFERS, if (samples > 0) 1 else 0, EGL10.EGL_SAMPLES, samples,
                EGL10.EGL_NONE,
            )
            val found = arrayOfNulls<EGLConfig>(1)
            val count = IntArray(1)
            if (egl.eglChooseConfig(display, want, found, 1, count) && count[0] > 0) return found[0]!!
        }
        error("No OpenGL ES 3 screen format")
    }
}
