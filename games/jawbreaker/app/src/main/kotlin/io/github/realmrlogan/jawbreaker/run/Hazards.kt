package io.github.realmrlogan.jawbreaker.run

/** Ground that isn't plain steel: molten metal, a train of moving flatcars, oil, water that slows, ice, or a live rail that fills the boost. */
enum class Footing { SLAG, FLATCARS, OIL, WATER, ICE, RAIL }

/** A stretch of special ground. [speed] is how fast flatcars carry what stands on them. */
class Patch(val footing: Footing, val from: Float, val to: Float, val speed: Float = 0f)

/** Things beside the track that work on a clock. They rest, warn for [warnS], then act for [actS]. */
enum class Rig(val restS: Float, val warnS: Float, val actS: Float, val half: Float) {
    /** Pours molten metal from above. */
    LADLE(2.1f, 1f, 1f, 1.1f),
    /** A train crosses here. */
    CROSSING(2.4f, 1.2f, 1.4f, 1.7f),
    /** Blows steam from below, which throws machines into the air. */
    VENT(1.5f, 0.7f, 0.6f, 1.3f),
    /** An anchor swings through on its chain. */
    ANCHOR(1.2f, 0.9f, 0.6f, 1.6f),
    /** A rocket takes off from a silo under the track. */
    ROCKET(2f, 1.3f, 1f, 1.5f),
    /** An icicle shakes loose, and slows what it hits. */
    ICICLE(1.7f, 0.9f, 0.4f, 1.1f),
    /** An arc jumps between two coils. */
    COIL(1.7f, 1f, 1.1f, 1.4f);

    val cycleS get() = restS + warnS + actS
}

/** One [rig] at [x], [offset] seconds ahead of the clock so that neighbours don't act together. */
class Fixture(val rig: Rig, val x: Float, val offset: Float) {
    enum class Stage { REST, WARN, ACT }

    private fun clock(time: Float) = (time + offset) % rig.cycleS

    fun stage(time: Float): Stage {
        val t = clock(time)
        return if (t < rig.restS) Stage.REST else if (t < rig.restS + rig.warnS) Stage.WARN else Stage.ACT
    }

    /** How far through its stage it is, from 0 to 1. */
    fun through(time: Float): Float {
        val t = clock(time)
        return when (stage(time)) {
            Stage.REST -> t / rig.restS
            Stage.WARN -> (t - rig.restS) / rig.warnS
            Stage.ACT -> (t - rig.restS - rig.warnS) / rig.actS
        }
    }
}

/** A fuel drum on the track, or a charge dropped by a sapper. It blows up when [fuse] runs out; null until something lights it. */
class Drum(val x: Float, val y: Float, var fuse: Float? = null, val charge: Boolean = false)

/** Something in the air or rolling along the road. */
class Shot(val load: Load, var x: Float, var y: Float, var vx: Float, var vy: Float) {
    enum class Load {
        /** Splashes where it lands and burns there for a while. */
        SLAG,
        /** Hops along the track; drive under it. */
        BARREL,
        /** A falling rock. */
        ROCK,
        /** Lies with a lit fuse until something bats it back at the boss. */
        KEG,
        /** Rolls back down the road until a boosting jaw smashes it. */
        SNOWBALL,
        /** Ball lightning, which rolls like a snowball and takes boost as well. */
        SPARK,
        /** Lightning, which strikes its mark after [BOLT_S]. */
        BOLT,
        /** The player's own saw. */
        SAW;

        val rolls get() = this == SNOWBALL || this == SPARK
        /** Falls like a thrown thing. The others move in their own ways. */
        val flies get() = !rolls && this != BOLT && this != SAW
    }

    /** Where it will land, for the warning on the ground. */
    var mark = x
    var landed = false
    var batted = false
    var age = 0f

    companion object {
        const val GRAVITY = 16f
        const val KEG_FUSE_S = 2.6f
        const val BOLT_S = 1f
        const val BOLT_FADES_S = 0.2f

        /** A snowball grows as it rolls. */
        fun snowRadius(age: Float) = minOf(1.35f, 0.7f + 0.3f * age)

        /** Throws [load] so that it lands at [toX] after [seconds]. */
        fun lob(load: Load, x: Float, y: Float, toX: Float, seconds: Float, track: Track) =
            Shot(load, x, y, (toX - x) / seconds, (track.groundY(toX) - y) / seconds - GRAVITY * seconds / 2).apply { mark = toX }
    }
}
