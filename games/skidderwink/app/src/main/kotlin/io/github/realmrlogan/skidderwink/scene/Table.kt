package io.github.realmrlogan.skidderwink.scene

import io.github.realmrlogan.skidderwink.play.Event
import io.github.realmrlogan.skidderwink.play.Track

/** A race's track with everything round it, worked out. That takes a moment, so make it away from the main thread. */
class Table(val event: Event) {
    val track = Track(event.plan)
    val road = Road(track, lookOf(event.place)).model
    val scenery = Scenery(track, lookOf(event.place))
}
