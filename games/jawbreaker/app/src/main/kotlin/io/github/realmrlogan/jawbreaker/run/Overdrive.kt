package io.github.realmrlogan.jawbreaker.run

/** A second go at any finished track, for players who find it easy: tougher hunters, and one more in every pack where the goal is just to get through. */
object Overdrive {
    const val TITLE = "Overdrive"
    private const val LEAST = 6.2f
    private const val TOUGHER = 1.06f
    private val extra = listOf(Kind.NIPPER, Kind.RAM, Kind.LEAPER, Kind.NIPPER, Kind.TORCH, Kind.BUFFER)

    fun of(track: Track): Track {
        if (track.aim.goal != Goal.FINISH) return track.overdriven(track.waves, track.eatTarget, maxOf(LEAST * minOf(1f, 1.5f * BackHalf.ease.getValue(track.aim.goal)), track.toughness * TOUGHER))
        val waves = track.waves.mapIndexed { i, w -> Wave(w.x, *w.kinds, extra[i % extra.size]) }
        return track.overdriven(waves, track.eatTarget + if (track.boss == null) waves.size / 2 else 1, maxOf(LEAST, track.toughness * TOUGHER))
    }

    /** The armour of each of a boss's parts, when an early one meets a finished machine. */
    fun heartArmour(kind: BossKind, armour: Float) =
        if (kind == BossKind.OVERLORD || kind == BossKind.CLAW) armour * 1.3f else maxOf(armour * 1.25f, 850f)
}
