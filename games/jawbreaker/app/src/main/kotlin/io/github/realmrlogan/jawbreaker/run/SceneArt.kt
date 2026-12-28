package io.github.realmrlogan.jawbreaker.run

import io.github.realmrlogan.jawbreaker.art.BoltIcon
import io.github.realmrlogan.jawbreaker.art.GearIcon
import io.github.realmrlogan.jawbreaker.art.HazardArt
import io.github.realmrlogan.jawbreaker.art.MachineArt
import io.github.realmrlogan.jawbreaker.art.Scenery
import io.github.realmrlogan.jawbreaker.art.TrackArt
import io.github.realmrlogan.jawbreaker.garage.Look
import io.github.realmrlogan.jawbreaker.garage.Part

/**
 * The pictures one [run] is drawn with. Painting them takes a tablet longer than a few frames, so whatever [before] has is taken over from it.
 * With a [before] of the same size it can be made away from the main thread, even while [before] is being drawn.
 */
class SceneArt(run: Run, private val levels: Map<Part, Int>, private val look: Look, val w: Int, val h: Int, before: SceneArt? = null) {
    private data class Drawn(val kind: Kind, val spec: Spec, val size: Float, val gilded: Boolean)

    private val scale = h / VIEW_H
    private val kin = before?.takeIf { it.w == w && it.h == h && it.look == look && it.levels == levels }
    val scenery: Scenery = kin?.scenery?.takeIf { it.theme == run.track.theme } ?: Scenery(w, h, run.track.theme, scale)
    val hazards: HazardArt = kin?.hazards ?: HazardArt(scale)
    val track: TrackArt = kin?.track ?: TrackArt(scale)
    val gear: GearIcon = kin?.gear ?: GearIcon(0.62f * scale)
    val bolt: BoltIcon = kin?.bolt ?: BoltIcon(0.34f * scale)

    /** Everything met in this world so far. The next world starts afresh, or they would pile up. */
    private val made: HashMap<Drawn, MachineArt> = HashMap(kin?.takeIf { it.scenery === scenery }?.made.orEmpty())
    private fun machine(kind: Kind, spec: Spec = specOf(kind), size: Float = 1f, gilded: Boolean = false) =
        made.getOrPut(Drawn(kind, spec, size, gilded)) { MachineArt(kind, spec, if (kind.isPlayers) levels else emptyMap(), look, size * scale, gilded) }

    val machines: Map<Kind, MachineArt> = (run.track.waves.flatMap { it.kinds.toList() } + run.player.kind + if (run.rivalX < Float.MAX_VALUE) listOf(Trail.giant(run.track.theme)) else emptyList()).distinct()
        .associateWith { machine(it, if (it.isPlayers) run.player.spec else specOf(it)) }
    /** What is chased or dragged to the finish, if anything. */
    val prize: MachineArt? = run.track.aim.goal.let { goal ->
        if (!goal.hasPrize) null else if (goal == Goal.CHASE) machine(Kind.HAULER, gilded = true) else machine(Trail.giant(run.track.theme), size = 1.75f)
    }
}
