package io.github.realmrlogan.wigglewatt.scene

import io.github.realmrlogan.wigglewatt.play.Arena
import io.github.realmrlogan.wigglewatt.play.Events
import io.github.realmrlogan.wigglewatt.play.What
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/** Splinters of light and rings that spread, for whatever has just happened. */
class Bits {
    val x = FloatArray(MOST); val y = FloatArray(MOST); val dx = FloatArray(MOST); val dy = FloatArray(MOST); val left = FloatArray(MOST); val life = FloatArray(MOST); val size = FloatArray(MOST); val colour = IntArray(MOST)
    val waveX = FloatArray(WAVES); val waveY = FloatArray(WAVES); val waveSize = FloatArray(WAVES); val waveLeft = FloatArray(WAVES); val waveColour = IntArray(WAVES)
    private var next = 0; private var wave = 0
    private val random = Random(5)

    fun clear() { left.fill(0f); waveLeft.fill(0f) }

    private fun fly(n: Int, px: Float, py: Float, rgb: Int, fast: Float, big: Float = 0.3f, long: Float = 0.7f) = repeat(n) {
        val i = next; next = (i + 1) % MOST; val a = random.nextFloat() * 6.28f; val v = fast * (0.3f + random.nextFloat())
        x[i] = px; y[i] = py; dx[i] = cos(a) * v; dy[i] = sin(a) * v; life[i] = long * (0.6f + 0.6f * random.nextFloat()); left[i] = life[i]; size[i] = big * (0.6f + 0.7f * random.nextFloat()); colour[i] = rgb
    }
    private fun spread(px: Float, py: Float, big: Float, rgb: Int) { val i = wave; wave = (i + 1) % WAVES; waveX[i] = px; waveY[i] = py; waveSize[i] = big; waveLeft[i] = 1f; waveColour[i] = rgb }

    /** Returns how much the camera should shake. */
    fun see(e: Events, a: Arena): Float {
        var shake = 0f
        for (i in 0 until e.count) {
            val px = e.x[i]; val py = e.y[i]; val n = e.n[i]
            when (e.what[i]) {
                What.SPARK, What.BIG -> fly(2, px, py, n, 4f, 0.2f, 0.35f)
                What.RING -> if (n > 0) fly(10, px, py, a.player.skin.main, 9f)
                What.SIGN -> { fly(34, px, py, 0xFFE04A, 13f, 0.4f, 1f); spread(px, py, 7f, 0xFFE04A); shake = 0.6f }
                What.CATCH -> { val s = a.wigglers[n].skin; fly(30, px, py, s.main, 12f, 0.42f, 0.9f); spread(px, py, 5f, s.main); shake = 0.7f }
                What.POP -> { val c = if (n in a.wigglers.indices) a.wigglers[n].skin.main else 0x8C86C8; fly(16, px, py, c, 9f); spread(px, py, 3.5f, c) }
                What.OUCH -> { fly(44, px, py, a.player.skin.main, 14f, 0.45f, 1.1f); spread(px, py, 7f, 0xFFFFFF); shake = 1.6f }
                What.BACK, What.BULB -> { spread(px, py, 4f, 0x19E3FF); fly(12, px, py, 0x19E3FF, 7f) }
                What.MOTH -> { fly(20, px, py, 0xB6FF2E, 9f); spread(px, py, 4f, 0xB6FF2E) }
                What.BUMP -> { fly(10, px, py, 0xFF2E88, 11f); spread(px, py, 3f, 0xFF2E88); if (n == 0) shake = 0.5f }
                What.CROWN -> { fly(14, px, py, 0xFFE04A, 8f); spread(px, py, 4f, 0xFFE04A) }
                What.PUFF, What.DASH -> spread(px, py, 5f, 0xFF3B4E)
                What.BOSS_HIT -> { fly(50, px, py, 0xFFB03A, 16f, 0.5f, 1.1f); spread(px, py, 9f, 0xFFB03A); shake = 1.6f }
                What.BOSS_SAFE -> { fly(8, px, py, 0xF4FBFF, 8f); spread(px, py, 4f, 0xF4FBFF) }
                What.BOSS_OUT -> { for (c in Arena.COLOURS) fly(26, px, py, c, 19f, 0.55f, 1.6f); spread(px, py, 16f, 0xFFFFFF); shake = 2.4f }
                What.WON -> { for (c in Arena.COLOURS) fly(16, px, py, c, 14f, 0.45f, 1.5f); spread(px, py, 9f, 0xFFE04A) }
                else -> {}
            }
        }
        return shake
    }

    fun step(dt: Float) {
        val slow = 1f - 2.6f * dt
        for (i in 0 until MOST) if (left[i] > 0f) { left[i] -= dt; x[i] += dx[i] * dt; y[i] += dy[i] * dt; dx[i] *= slow; dy[i] *= slow }
        for (i in 0 until WAVES) if (waveLeft[i] > 0f) waveLeft[i] -= dt * 1.7f
    }

    companion object { const val MOST = 420; const val WAVES = 14 }
}
