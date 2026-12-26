package io.github.realmrlogan.scamper.scene

import io.github.realmrlogan.gamekit.gl.Rig
import io.github.realmrlogan.gamekit.gl.Track
import kotlin.math.abs
import kotlin.math.sqrt

private const val BLEND_S = 0.1f

/** How an animal stands right now: plays its clips, easing from one to the next. */
class Pose(private val rig: Rig) {
    /** One 4 x 4 matrix for each part, column by column. */
    val matrices = Array(rig.parts.size) { FloatArray(16) }
    private val now = FloatArray(rig.parts.size * SIZE)
    private val was = FloatArray(rig.parts.size * SIZE)
    private var playing = ""
    private var time = 0f
    private var blend = 1f

    /** Moves on by [dt] in clip [name]. A [loop] starts over at its end; others hold their last pose. */
    fun play(name: String, dt: Float, loop: Boolean) {
        if (name != playing) {
            now.copyInto(was)
            blend = if (playing.isEmpty()) 1f else 0f
            playing = name
            time = 0f
        }
        time += dt
        blend = minOf(1f, blend + dt / BLEND_S)
        rest()
        val clip = rig.clips[name]
        if (clip != null) {
            if (loop && time > clip.seconds) time %= clip.seconds
            for (t in clip.tracks) sample(t, minOf(time, clip.seconds))
        }
        if (blend < 1f) for (p in rig.parts.indices) ease(p * SIZE)
        for (p in rig.parts.indices) build(p)
    }

    private fun rest() {
        for (i in rig.parts.indices) {
            val at = i * SIZE
            rig.parts[i].pivot.copyInto(now, at)
            now[at + 3] = 0f; now[at + 4] = 0f; now[at + 5] = 0f; now[at + 6] = 1f
        }
    }

    private fun sample(t: Track, time: Float) {
        val size = if (t.turns) 4 else 3
        val at = t.part * SIZE + if (t.turns) 3 else 0
        var i = 0
        while (i < t.times.size - 2 && t.times[i + 1] <= time) i++
        val j = minOf(i + 1, t.times.size - 1)
        val span = t.times[j] - t.times[i]
        val f = if (span <= 0f) 0f else ((time - t.times[i]) / span).coerceIn(0f, 1f)
        mix(t.values, i * size, t.values, j * size, f, now, at, size)
    }

    private fun ease(at: Int) {
        mix(was, at, now, at, blend, now, at, 3)
        mix(was, at + 3, now, at + 3, blend, now, at + 3, 4)
    }

    private fun build(p: Int) {
        val at = p * SIZE
        val x = now[at + 3]; val y = now[at + 4]; val z = now[at + 5]; val w = now[at + 6]
        val m = matrices[p]
        m[0] = 1 - 2 * (y * y + z * z); m[1] = 2 * (x * y + z * w); m[2] = 2 * (x * z - y * w); m[3] = 0f
        m[4] = 2 * (x * y - z * w); m[5] = 1 - 2 * (x * x + z * z); m[6] = 2 * (y * z + x * w); m[7] = 0f
        m[8] = 2 * (x * z + y * w); m[9] = 2 * (y * z - x * w); m[10] = 1 - 2 * (x * x + y * y); m[11] = 0f
        m[12] = now[at]; m[13] = now[at + 1]; m[14] = now[at + 2]; m[15] = 1f
        val parent = rig.parts[p].parent
        if (parent >= 0) multiply(matrices[parent], m, m)
    }

    companion object {
        private const val SIZE = 7 // shift x, y, z, then turn x, y, z, w

        /** Between two shifts, or two turns by the short way round. */
        private fun mix(a: FloatArray, ai: Int, b: FloatArray, bi: Int, f: Float, out: FloatArray, at: Int, size: Int) {
            var same = 0f
            for (k in 0 until size) same += a[ai + k] * b[bi + k]
            val sign = if (size == 4 && same < 0f) -1f else 1f
            var length = 0f
            for (k in 0 until size) {
                out[at + k] = a[ai + k] * (1 - f) + b[bi + k] * f * sign
                length += out[at + k] * out[at + k]
            }
            if (size == 4 && abs(length) > 1e-6f) { length = sqrt(length); for (k in 0 until 4) out[at + k] /= length }
        }

        private val temp = FloatArray(16)

        /** [out] = [a] x [b]. [out] may be either of them. For the drawing thread only. */
        fun multiply(a: FloatArray, b: FloatArray, out: FloatArray) {
            for (c in 0..3) for (r in 0..3) {
                temp[4 * c + r] = a[r] * b[4 * c] + a[4 + r] * b[4 * c + 1] + a[8 + r] * b[4 * c + 2] + a[12 + r] * b[4 * c + 3]
            }
            temp.copyInto(out)
        }
    }
}
