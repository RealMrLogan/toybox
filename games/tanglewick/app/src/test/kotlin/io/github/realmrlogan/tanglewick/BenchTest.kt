package io.github.realmrlogan.tanglewick

import io.github.realmrlogan.bench.Bench
import io.github.realmrlogan.bench.FIRE_HD_10
import io.github.realmrlogan.bench.Player
import io.github.realmrlogan.tanglewick.play.Steersman
import io.github.realmrlogan.tanglewick.play.World
import io.github.realmrlogan.tanglewick.screens.PlayActivity
import io.github.realmrlogan.tanglewick.screens.PlayView
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** What the busiest mazes ask of the tablet. The targets are in docs/performance.md. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = FIRE_HD_10)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class BenchTest {
    @Test fun `runs smoothly`() {
        val p = Player(PlayActivity::class.java) { for (w in World.entries) putString("percent_${w.name}", if (w.ordinal < 7) "100" else "95") }
        p.settle(); val game = p.view<PlayView>(); val bench = Bench()
        fun play(world: String, name: String) {
            p.press("Map"); p.press(world); p.frames(30)
            var r = game.run!!; var guide = Steersman(r); var again = 0
            bench.scene(name, 5, {
                if (r.over && again++ > 90) { again = 0; (p.all().firstOrNull { it.isShown && it.isClickable && it.contentDescription in listOf("Again", "Next") })?.performClick(); r = game.run!!; guide = Steersman(r) }
                if (!r.over) r.steer(guide.way()); true
            }) { p.frame(); p.root.draw(it) }
            if (game.run!!.over) p.frames(120) else p.press("Pause"); p.press("Home")
        }
        play(World.entries[0].title, "first world"); play(World.entries[4].title, "middle world"); play(World.entries[7].title, "last warden"); play("Everwild", "endless")
        bench.finish()
    }
}
