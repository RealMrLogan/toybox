package io.github.realmrlogan.wigglewatt.scene

import io.github.realmrlogan.wigglewatt.play.Arena
import kotlin.math.max
import kotlin.math.min

/** What part of the arena is on the screen. It stands a little ahead of the player, and higher up the longer they get. */
class Camera {
    var x = 0f; private set
    var y = 0f; private set
    /** Half of what fits on the screen, in units. */
    var halfW = 16f; private set
    var halfH = 10f; private set
    /** Set to go straight to where it should be. */
    var cut = true
    /** How much it shakes. */
    var shake = 0f
    private var w = 1280f; private var h = 800f; private var tall = 10f; private var time = 0f

    fun resize(w: Float, h: Float) { this.w = max(1f, w); this.h = max(1f, h); fit() }
    private fun fit() { // the same area on every shape of screen, near enough
        val k = min(1.35f, max(0.62f, kotlin.math.sqrt(1.6f / (w / h)))); halfH = tall * k; halfW = halfH * w / h
    }

    fun follow(a: Arena, dt: Float) {
        val p = a.player; time += dt
        val k = if (cut) 1f else min(1f, dt * 5f)
        if (a.show) { val t = if (p.alive) 1f else 0f; x += (p.x - x) * k * 0.4f * t; y += (p.y - y) * k * 0.4f * t }
        else if (p.alive) { x += (p.ahead(2.2f) - x) * k; y += (p.aheadY(2.2f) - y) * k }
        val want = if (a.show) 9.5f else 9.2f + 4.6f * min(1f, p.long / 110f) + if (a.boss != null) 1.6f else 0f
        tall += (want - tall) * if (cut) 1f else min(1f, dt * 1.5f)
        cut = false; fit()
        shake = max(0f, shake - dt * 2.5f)
        if (shake > 0f) { x += kotlin.math.sin(time * 71f) * shake * 0.12f; y += kotlin.math.cos(time * 83f) * shake * 0.12f }
    }

    fun sees(px: Float, py: Float, r: Float) = px > x - halfW - r && px < x + halfW + r && py > y - halfH - r && py < y + halfH + r
}
