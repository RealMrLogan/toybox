package io.github.realmrlogan.skidderwink

import io.github.realmrlogan.bench.Bench
import io.github.realmrlogan.bench.FIRE_HD_10
import io.github.realmrlogan.bench.Player
import io.github.realmrlogan.bench.ShadowChip20
import io.github.realmrlogan.bench.ShadowChip30
import io.github.realmrlogan.bench.Surface
import io.github.realmrlogan.bench.peek
import io.github.realmrlogan.skidderwink.play.Body
import io.github.realmrlogan.skidderwink.play.Coat
import io.github.realmrlogan.skidderwink.play.Event
import io.github.realmrlogan.skidderwink.play.Ride
import io.github.realmrlogan.skidderwink.play.Rival
import io.github.realmrlogan.skidderwink.scene.Table
import io.github.realmrlogan.skidderwink.screens.Game
import io.github.realmrlogan.skidderwink.screens.PlayActivity
import io.github.realmrlogan.skidderwink.screens.TableView
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** What the busiest tables ask of the tablet. The targets are in docs/performance.md. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = FIRE_HD_10, shadows = [ShadowChip20::class, ShadowChip30::class])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class BenchTest {
    @Test fun `runs smoothly`() {
        val p = Player(PlayActivity::class.java); val view = p.view<TableView>(); val game: Game = peek(p.activity, "game"); val chip = Surface(view); val bench = Bench()
        p.press("Play")
        // The heaviest car, in every paint.
        fun race(e: Event, name: String, people: Int = 1) {
            val table = Table(e)
            fun go() = game.start(table, List(people) { Ride(Body.TUB, Coat.entries[it]) }, 5)
            go(); repeat(3) { chip.frame() }
            bench.scene(name, 6, { if (game.race.over) go(); for (i in 0 until people) game.hold(i, Rival.drive(game.race, game.race.cars[i], 0.94f)); true }) { p.frame(); chip.frame(); p.paint(it) }
        }
        race(Event.ALL[0], "first race"); race(Event.ALL[14], "railway"); race(Event.ALL[24], "two loops"); race(Event.ALL[29], "last race"); race(Event.ALL[29], "two players", people = 2)
        bench.finish()
    }
}
