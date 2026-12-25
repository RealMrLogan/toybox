package io.github.realmrlogan.pinchpot.scene

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import android.graphics.RectF
import io.github.realmrlogan.pinchpot.play.FoeKind
import io.github.realmrlogan.pinchpot.play.Kind
import kotlin.math.min
import kotlin.random.Random

/** Everything short-lived: crumbs that fly, splats that dry, and Crumbles squashed flat. A fixed number, used again. */
class Sparks(private val art: Art) {
    private enum class Sort { CRUMB, SPLAT, FLAT, RISE, GUST, STAR }
    private class Spark { var life = 0f; var long = 1f; var sort = Sort.CRUMB; var x = 0f; var y = 0f; var vx = 0f; var vy = 0f; var size = 0f; var turn = 0f; var ground = 0f; var picture: Bitmap? = null; var paint: Paint? = null }

    private val all = Array(120) { Spark() }; private var next = 0
    private val plain = Paint(Paint.FILTER_BITMAP_FLAG); private val at = RectF(); private val random = Random(7)
    private fun tint(colour: Int) = Paint(Paint.FILTER_BITMAP_FLAG).apply { colorFilter = PorterDuffColorFilter(colour, PorterDuff.Mode.MULTIPLY) }
    private val ofKind = Array(Kind.ALL.size) { tint(io.github.realmrlogan.pinchpot.Palette.of(Kind.ALL[it])) }
    private val ofFoe = Array(FoeKind.ALL.size) { tint(io.github.realmrlogan.pinchpot.Palette.of(FoeKind.ALL[it])) }
    private val ofBoss = tint(0xFFB88A5A.toInt()); private val white = tint(0xFFFFFFFF.toInt())

    fun clear() { for (s in all) s.life = 0f }
    private fun take(sort: Sort, long: Float, x: Float, y: Float, size: Float, picture: Bitmap?, paint: Paint?): Spark {
        val s = all[next]; next = (next + 1) % all.size
        s.sort = sort; s.long = long; s.life = long; s.x = x; s.y = y; s.size = size; s.picture = picture; s.paint = paint; s.vx = 0f; s.vy = 0f; s.turn = 0f; s.ground = y; return s
    }

    /** Distances here are in pixels; [u] is a tile. */
    private fun burst(n: Int, x: Float, y: Float, u: Float, paint: Paint, lively: Float = 1f) {
        repeat(n) { val s = take(Sort.CRUMB, 0.5f + random.nextFloat() * 0.35f, x, y - u * 0.35f, u * (0.10f + random.nextFloat() * 0.12f), art.crumbs, paint); s.vx = (random.nextFloat() - 0.5f) * 4.4f * u * lively; s.vy = -(1f + random.nextFloat() * 3f) * u * lively; s.ground = y + random.nextFloat() * u * 0.2f; s.turn = random.nextFloat() * 360 }
    }
    fun kind(k: Kind, n: Int, x: Float, y: Float, u: Float, lively: Float = 1f) = burst(n, x, y, u, ofKind[k.ordinal], lively)
    fun foe(k: Int, n: Int, x: Float, y: Float, u: Float) = burst(n, x, y, u, if (k < 0) ofBoss else ofFoe[k])
    fun splat(k: Kind, x: Float, y: Float, u: Float) { take(Sort.SPLAT, 1.1f, x, y, u, art.splat, ofKind[k.ordinal]); burst(5, x, y, u, ofKind[k.ordinal]) }
    fun dust(x: Float, y: Float, u: Float) { take(Sort.SPLAT, 1.3f, x, y, u * 1.2f, art.splat, ofBoss); burst(9, x, y, u, ofBoss, 1.2f) }
    fun flat(k: FoeKind, x: Float, y: Float, u: Float) { take(Sort.FLAT, 0.55f, x, y, u * 1.5f, art.foe(k, 4), null) }
    fun heart(x: Float, y: Float, u: Float) { val s = take(Sort.RISE, 0.9f, x, y - u * 0.7f, u * 0.3f, art.heart, null); s.vy = -0.5f * u }
    fun pick(x: Float, y: Float, u: Float) { val s = take(Sort.RISE, 0.35f, x, y, u * 0.5f, art.lump, null); s.vy = -3f * u; s.vx = -2f * u }
    fun gust(x: Float, y: Float, u: Float) { val s = take(Sort.GUST, 0.7f, x, y - u * 0.4f, u * 2.2f, art.gust, null); s.vx = 5.5f * u }
    fun stars(n: Int, x: Float, y: Float, u: Float) { repeat(n) { val s = take(Sort.STAR, 1.3f, x + (random.nextFloat() - 0.5f) * 8 * u, y, u * (0.2f + random.nextFloat() * 0.3f), art.star, null); s.vx = (random.nextFloat() - 0.5f) * 5 * u; s.vy = -(4f + random.nextFloat() * 4f) * u; s.turn = random.nextFloat() * 90 } }

    fun step(dt: Float, u: Float) {
        for (s in all) if (s.life > 0f) {
            s.life -= dt; s.x += s.vx * dt; s.y += s.vy * dt
            when (s.sort) {
                Sort.CRUMB -> { s.vy += 13f * u * dt; s.turn += s.vx / u * 130 * dt; if (s.y > s.ground && s.vy > 0f) { s.y = s.ground; s.vy = -s.vy * 0.3f; s.vx *= 0.5f } }
                Sort.STAR -> { s.vy += 9f * u * dt; s.turn += 120 * dt }
                Sort.GUST -> s.vx *= 1f - 1.8f * dt
                else -> Unit
            }
        }
    }

    /** What lies on the ground goes under everybody, and the rest over them. */
    fun draw(c: Canvas, ground: Boolean) {
        for (s in all) {
            if (s.life <= 0f || (s.sort == Sort.SPLAT) != ground) continue
            val b = s.picture ?: continue; val k = s.life / s.long; val p = s.paint ?: if (s.sort == Sort.GUST || s.sort == Sort.RISE) plain else white
            when (s.sort) {
                Sort.SPLAT -> { p.alpha = (min(1f, k * 2f) * 235).toInt(); val g = min(1f, (1 - k) * 9f); val w = s.size * 0.75f * g; at.set(s.x - w, s.y - w * 0.95f, s.x + w, s.y + w * 0.95f); c.drawBitmap(b, null, at, p); p.alpha = 255 }
                Sort.FLAT -> { val h = s.size * if (k > 0.75f) 0.2f + 0.8f * (k - 0.75f) * 4 else 0.2f; val w = s.size * (0.5f + 0.16f * min(1f, (1 - k) * 4)); p.alpha = (min(1f, k * 3f) * 255).toInt(); at.set(s.x - w, s.y + s.size * 0.2f - h, s.x + w, s.y + s.size * 0.2f); c.drawBitmap(b, null, at, p); p.alpha = 255 }
                Sort.GUST -> { p.alpha = (min(1f, k * 2f) * 220).toInt(); at.set(s.x - s.size / 2, s.y - s.size / 4, s.x + s.size / 2, s.y + s.size / 4); c.drawBitmap(b, null, at, p); p.alpha = 255 }
                Sort.RISE -> { p.alpha = (min(1f, k * 2.5f) * 255).toInt(); val r = s.size / 2; at.set(s.x - r, s.y - r, s.x + r, s.y + r); c.drawBitmap(b, null, at, p); p.alpha = 255 }
                else -> { val r = s.size / 2 * min(1f, k * 3f); c.save(); c.rotate(s.turn, s.x, s.y); at.set(s.x - r, s.y - r, s.x + r, s.y + r); c.drawBitmap(b, null, at, p); c.restore() }
            }
        }
    }
}
