package io.github.realmrlogan.hopstitch

import io.github.realmrlogan.bench.Bench
import io.github.realmrlogan.bench.FIRE_HD_10
import io.github.realmrlogan.bench.Player
import io.github.realmrlogan.bench.ShadowChip20
import io.github.realmrlogan.bench.ShadowChip30
import io.github.realmrlogan.bench.Surface
import io.github.realmrlogan.bench.peek
import io.github.realmrlogan.hopstitch.play.Autopilot
import io.github.realmrlogan.hopstitch.play.Journey
import io.github.realmrlogan.hopstitch.screens.Game
import io.github.realmrlogan.hopstitch.screens.PlayActivity
import io.github.realmrlogan.hopstitch.screens.YarnView
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** What the busiest blankets ask of the tablet. The targets are in docs/performance.md. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = FIRE_HD_10, shadows = [ShadowChip20::class, ShadowChip30::class])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class BenchTest {
    @Test fun `runs smoothly`() {
        val p = Player(PlayActivity::class.java); val view = p.view<YarnView>(); val game: Game = peek(p.activity, "game"); val chip = Surface(view); val bench = Bench()
        p.press("Play")
        fun hop(journey: Journey?, name: String) {
            game.start(journey, journey?.seed ?: 3); val run = game.run
            repeat(3) { chip.frame() }; Autopilot(run).play(6f)
            // Purl waits where she got to, with everything on the move round her. A run that ends begins again.
            bench.scene(name, 6, { if (!game.live) { game.start(journey, journey?.seed ?: 3) }; true }) { p.frame(); chip.frame(); p.root.draw(it) }
        }
        hop(Journey.ALL[4], "early journey"); hop(Journey.ALL[Journey.ALL.size * 2 / 3], "late journey"); hop(Journey.ALL.last(), "last journey"); hop(null, "Long Blanket")
        bench.finish()
    }
}
