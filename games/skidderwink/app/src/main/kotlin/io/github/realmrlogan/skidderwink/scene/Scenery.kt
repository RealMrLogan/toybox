package io.github.realmrlogan.skidderwink.scene

import io.github.realmrlogan.skidderwink.play.Track
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max

const val LIFT = 0.25f              // the road's surface above the table
private const val HALF_X = 25f      // how far out things lie
private const val BACK_Z = -16f
private const val FRONT_Z = 14f
private const val MOST = 11
private const val HIDES = 0.62f     // of its height: how far behind itself a thing covers up the road

/** One thing and where it lies. */
class Lying(val prop: Prop, val x: Float, val z: Float, val yaw: Float)

/** A tower under a bridge. */
class Tower(val x: Float, val z: Float, val high: Float, val yaw: Float)

/** What lies about beside a track. The same track always looks the same. */
class Scenery(track: Track, look: Look) {
    val things: List<Lying>
    val towers: List<Tower>

    init {
        var seed = track.plan.name.hashCode() or 1
        fun any(): Float { seed = seed * 1664525 + 1013904223; return (seed ushr 8 and 0xFFFF) / 65536f }
        val out = ArrayList<Lying>()
        val half = track.wide / 2
        for (k in 0 until look.props.size * 2) {
            if (out.size == MOST) break
            val p = look.props[k % look.props.size]
            for (attempt in 0 until 260) {
                val x = (any() * 2 - 1) * HALF_X; val z = BACK_Z + any() * (FRONT_Z - BACK_Z)
                if (track.railsAcrossX != null && abs((if (track.railsAcrossX) x else z) - track.railsAt) < p.reach + 1.1f) continue
                if (out.any { hypot(it.x - x, it.z - z) < it.prop.reach + p.reach + 0.6f }) continue
                if ((0 until track.size step 2).any { i ->
                        val dx = abs(track.x[i] - x); val dz = z - track.z[i]
                        hypot(dx, dz) < half + p.reach + 0.3f || dz > 0f && dx < half * 0.4f + p.reach && dz < half + p.reach + p.high * HIDES
                    }) continue
                out += Lying(p, x, z, (any() - 0.5f) * 1.2f)
                break
            }
        }
        things = out

        val up = ArrayList<Tower>()
        var last = -10f
        for (i in 0 until track.size) {
            val s = i * track.whole / track.size
            if (track.y[i] < 1.2f || track.upY[i] < 0.9f || track.bridges.none { track.apart(it, s) < 14f } || s - last < 3.6f) continue
            var stood = false
            for (side in -1..1 step 2) {
                val x = track.x[i] + track.rightX[i] * side * (half - 0.5f); val z = track.z[i] + track.rightZ[i] * side * (half - 0.5f)
                if ((0 until track.size step 2).any { track.y[it] < track.y[i] - 0.9f && track.apart(it * track.whole / track.size, s) > 5f && hypot(track.x[it] - x, track.z[it] - z) < half + 0.75f }) continue
                if (track.railsAcrossX != null && abs((if (track.railsAcrossX) x else z) - track.railsAt) < 1.6f) continue
                up += Tower(x, z, max(0.3f, track.y[i] + LIFT - 0.3f), kotlin.math.atan2(track.aheadX[i], track.aheadZ[i]))
                stood = true
            }
            if (stood) last = s
        }
        towers = up
    }
}
