package io.github.realmrlogan.gamekit.gl

import android.content.Context
import android.opengl.GLSurfaceView
import io.github.realmrlogan.gamekit.speed.Meter
import javax.microedition.khronos.egl.EGL10
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.egl.EGLDisplay
import javax.microedition.khronos.opengles.GL10

private const val MOST_PIXELS_ACROSS = 1600f // drawn smaller and scaled up beyond this: big screens often come with slow graphics

/** Where a game's 3D happens: OpenGL ES 3 on its own drawing thread, which also runs the game. */
abstract class GameSurface(c: Context) : GLSurfaceView(c) {
    /** For the debug read-out: frames in the last second, and the slowest one's work in milliseconds. */
    @Volatile var fps = 0; private set
    @Volatile var slowestMs = 0; private set

    /** On the drawing thread, for every new context: after a lost one, nothing from before is left. */
    protected abstract fun createScene()

    /** On the drawing thread: the picture is now [w] by [h], which can be less than the view. */
    protected abstract fun resizeScene(w: Int, h: Int)

    /** On the drawing thread: moves the game on by [dt] seconds and draws it. */
    protected abstract fun frame(dt: Float)

    /** On the main thread: the view is now [w] by [h]. */
    protected abstract fun resizeView(w: Float, h: Float)

    /** Starts the drawing thread. Call it last in the subclass's init, once everything the scene needs is there. */
    protected fun start() {
        setEGLContextClientVersion(3)
        setEGLConfigChooser(::chooseConfig)
        preserveEGLContextOnPause = true
        setRenderer(object : Renderer {
            private var last = 0L
            private var second = 0L
            private var frames = 0
            private var slowest = 0L

            override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) { createScene(); last = 0L }

            override fun onSurfaceChanged(gl: GL10?, w: Int, h: Int) = resizeScene(w, h)

            override fun onDrawFrame(gl: GL10?) {
                Meter.pictureIn3D()
                val now = System.nanoTime()
                val dt = if (last == 0L) 0f else ((now - last) / 1e9f).coerceIn(0f, 1 / 20f) // no leaps after a stall
                last = now
                frame(dt)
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
        resizeView(w.toFloat(), h.toFloat())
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
