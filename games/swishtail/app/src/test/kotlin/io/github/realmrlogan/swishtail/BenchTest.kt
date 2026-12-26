package io.github.realmrlogan.swishtail

import io.github.realmrlogan.bench.Bench
import io.github.realmrlogan.bench.FIRE_HD_10
import io.github.realmrlogan.bench.Player
import io.github.realmrlogan.swishtail.play.Hand
import io.github.realmrlogan.swishtail.screens.PlayActivity
import io.github.realmrlogan.swishtail.screens.PlayView
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** What the busiest pictures ask of the tablet. The targets are in docs/performance.md. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = FIRE_HD_10)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class BenchTest {
    @Test fun `runs smoothly`() {
        val p = Player(PlayActivity::class.java) { for (i in 0..29) putInt("seals$i", 7) }
        p.settle(); val game = p.view<PlayView>(); val bench = Bench()
        fun play(picture: String, name: String) {
            p.press("All pictures"); p.press(picture); p.frames(120)
            val r = game.run!!; val hand = Hand(r, 0.25f, careful = true)
            bench.scene(name, 5, { repeat(2) { hand.step() }; !r.over }) { p.frame(); p.root.draw(it) }
            if (!r.over) p.press("Pause"); p.press("Home")
        }
        play("Blossom Hill 5", "early picture"); play("Moon Garden 5", "late picture"); play("Moon Garden 6", "boss"); play("Long Scroll", "endless")
        bench.finish()
    }
}
