package io.github.realmrlogan.wigglewatt.play

/** What happens, for the sounds and the sparks that fly. Each has a sound of the same name. */
enum class What { SPARK, BIG, RING, SIGN, CATCH, MOTH, POP, OUCH, BACK, BULB, BUMP, HURRY, CROWN, WARN, TRAIN, PUFF, DASH, INHALE, BOSS_HIT, BOSS_SAFE, BOSS_OUT, DARK, WON, LOST }

/** The things that happened since they were last looked at. Kept in one place, so that nothing is made during a round. */
class Events {
    val what = Array(MOST) { What.SPARK }
    val x = FloatArray(MOST); val y = FloatArray(MOST)
    /** Whose, or how many. */
    val n = IntArray(MOST)
    var count = 0; private set

    fun add(w: What, x: Float, y: Float, n: Int = 0) { if (count == MOST) return; what[count] = w; this.x[count] = x; this.y[count] = y; this.n[count] = n; count++ }
    fun clear() { count = 0 }

    private companion object { const val MOST = 96 }
}
