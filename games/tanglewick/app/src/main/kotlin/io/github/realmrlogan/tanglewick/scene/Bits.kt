package io.github.realmrlogan.tanglewick.scene

import android.graphics.Canvas
import kotlin.math.cos
import kotlin.math.sin

/** Puffs, footprints and sparkles. A fixed number, the oldest reused first. */
class Bits(private val atlas: Atlas) {
    private class Bit { var s: Sprite? = null; var x = 0f; var y = 0f; var vx = 0f; var vy = 0f; var g = 0f; var age = 0f; var life = 0f; var wait = 0f }
    private val all = Array(96) { Bit() }
    private var next = 0
    private var turn = 0f

    fun clear() { for (b in all) b.s = null }

    fun add(s: Sprite, x: Float, y: Float, vx: Float = 0f, vy: Float = 0f, life: Float = 0.5f, g: Float = 0f, wait: Float = 0f) {
        val b = all[next]; next = (next + 1) % all.size
        b.s = s; b.x = x; b.y = y; b.vx = vx; b.vy = vy; b.life = life; b.g = g; b.age = 0f; b.wait = wait
    }

    /** [n] flying out in a ring. */
    fun ring(s: Sprite, x: Float, y: Float, n: Int, speed: Float, life: Float = 0.5f, g: Float = 0f) {
        turn += 0.7f
        for (i in 0 until n) { val a = turn + i * 6.2832f / n; add(s, x, y, cos(a) * speed, sin(a) * speed * 0.8f, life * (0.8f + i % 3 * 0.15f), g) }
    }

    fun step(dt: Float) {
        for (b in all) {
            if (b.s == null) continue
            if (b.wait > 0) { b.wait -= dt; continue }
            b.age += dt; b.vy += b.g * dt; b.x += b.vx * dt; b.y += b.vy * dt
            if (b.age >= b.life) b.s = null
        }
    }

    fun draw(c: Canvas) {
        for (b in all) {
            val s = b.s ?: continue
            if (b.wait > 0 || b.age > b.life * 0.7f && (b.age * 24).toInt() % 2 == 0) continue // flickers out
            atlas.middle(c, s, b.x, b.y)
        }
    }
}
