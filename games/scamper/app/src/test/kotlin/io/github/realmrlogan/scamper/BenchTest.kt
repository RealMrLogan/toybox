package io.github.realmrlogan.scamper

import io.github.realmrlogan.bench.Bench
import io.github.realmrlogan.bench.FIRE_HD_10
import io.github.realmrlogan.bench.Player
import io.github.realmrlogan.bench.ShadowChip20
import io.github.realmrlogan.bench.ShadowChip30
import io.github.realmrlogan.bench.Surface
import io.github.realmrlogan.bench.peek
import io.github.realmrlogan.scamper.play.Autopilot
import io.github.realmrlogan.scamper.play.Runner
import io.github.realmrlogan.scamper.play.Trail
import io.github.realmrlogan.scamper.screens.Game
import io.github.realmrlogan.scamper.screens.PlayActivity
import io.github.realmrlogan.scamper.screens.TrailView
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** What the busiest trails ask of the tablet. The targets are in docs/performance.md. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = FIRE_HD_10, shadows = [ShadowChip20::class, ShadowChip30::class])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class BenchTest {
    @Test fun `runs smoothly`() {
        val p = Player(PlayActivity::class.java); val view = p.view<TrailView>(); val game: Game = peek(p.activity, "game"); val chip = Surface(view); val bench = Bench()
        p.press("Play")
        fun run(trail: Trail?, name: String) {
            game.start(trail, Runner.FOX, gentle = false, seed = 3, helped = false); val pilot = Autopilot()
            bench.scene(name, 6, { pilot.steer(game.run); true }) { p.frame(); chip.frame(); p.root.draw(it) }
        }
        run(Trail.ALL[2], "first zone"); run(Trail.ALL[Trail.ALL.size / 2], "middle zone"); run(Trail.ALL.last(), "last trail"); run(null, "Wild Run")
        bench.finish()
    }
}
