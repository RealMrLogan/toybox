package io.github.realmrlogan.skiddlefrost

import io.github.realmrlogan.bench.Bench
import io.github.realmrlogan.bench.FIRE_HD_10
import io.github.realmrlogan.bench.Player
import io.github.realmrlogan.skiddlefrost.play.Dasher
import io.github.realmrlogan.skiddlefrost.play.Ink
import io.github.realmrlogan.skiddlefrost.play.lay
import io.github.realmrlogan.skiddlefrost.screens.PlayActivity
import io.github.realmrlogan.skiddlefrost.screens.PlayView
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.math.sin

/** What the busiest windows ask of the tablet. The targets are in docs/performance.md. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = FIRE_HD_10)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class BenchTest {
    @Test fun `runs smoothly`() {
        val p = Player(PlayActivity::class.java) { for (i in 0..47) putInt("stars$i", 7) }
        p.settle(); val game = p.view<PlayView>(); val bench = Bench()
        fun home() { p.press("Pause"); p.press("Home") }
        for ((n, name) in listOf(8 to "cottage", 48 to "last window")) {
            p.press("All windows"); p.press("Window $n,"); val run = game.run!!; lay(run, run.level.way)
            bench.scene(name, 6, { if (!run.riding || run.over) { run.halt(); run.ride() }; true }) { p.frame(); p.paint(it) }; home()
        }
        // An own window with thousands of pieces, most of them in sight.
        p.press("My own windows"); p.press("Empty window 1"); val own = game.run!!
        for (k in 0 until 26) { own.pen.ink = Ink.entries[1 + k % 3]; own.pen.start(4f, 9f + k * 1.6f); for (i in 1..200) own.pen.move(4f + i * 0.4f, 9f + k * 1.6f + 0.5f * sin(i * 0.2f)); own.pen.lift() }
        bench.scene("full window", 6, { if (!own.riding || own.over) { own.halt(); own.ride() }; true }) { p.frame(); p.paint(it) }; home()
        p.press("The big thaw"); val dash = game.run!!; val bot = Dasher(dash); dash.ride()
        bench.scene("the big thaw", 6, { bot.step(); !dash.over }) { p.frame(); p.paint(it) }
        bench.finish()
    }
}
