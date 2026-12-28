package io.github.realmrlogan.fibbercake

import android.widget.Button
import io.github.realmrlogan.bench.Bench
import io.github.realmrlogan.bench.FIRE_HD_10
import io.github.realmrlogan.bench.Player
import io.github.realmrlogan.fibbercake.screens.PlayActivity
import io.github.realmrlogan.fibbercake.screens.PlayView
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** What busy tables ask of the tablet. The targets are in docs/performance.md. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = FIRE_HD_10)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class BenchTest {
    @Test fun `runs smoothly`() {
        val bench = Bench()
        fun play(level: String, name: String, cards: Boolean = true) {
            val p = Player(PlayActivity::class.java) { for (i in 0..70) putInt("stars$i", 7) }; p.settle(); val game = p.view<PlayView>()
            if (cards) p.press("All cakes"); p.press(level); p.frames(30)
            // One movement of a finger for each frame, as on a real screen. After the end it starts again.
            val hand = Hand(game)
            val turns = generateSequence(0) { it + 1 }.flatMap {
                if (game.hunt != null) hand.find() + sequence { repeat(150) { yield(Unit) }; p.press("Again") }
                else if (game.stage?.over == false) sequence { val was = game.stage; yieldAll(hand.carve()); yieldAll(hand.feed()); if (was!!.level.spin != 0f && !was.over) p.press("A new cake") } else sequence { yield(Unit); p.all().firstOrNull { it.isShown && it is Button && it.text == "Again" }?.let { p.press("Again") } }
            }.iterator()
            bench.scene(name, 8, { turns.next(); true }) { p.frame(); p.paint(it) }
            p.activity.finish()
        }
        play("Level 1,", "first cake"); play("Level 71,", "last cakes, turning"); play("Level 72,", "last big guest"); play("Level 69,", "Spot the Fibber"); play("The Late Rush", "Late Rush", cards = false)
        bench.finish()
    }
}
