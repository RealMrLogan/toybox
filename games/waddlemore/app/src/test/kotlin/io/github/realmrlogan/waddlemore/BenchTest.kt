package io.github.realmrlogan.waddlemore

import io.github.realmrlogan.bench.Bench
import io.github.realmrlogan.bench.FIRE_HD_10
import io.github.realmrlogan.bench.Player
import io.github.realmrlogan.waddlemore.play.Bot
import io.github.realmrlogan.waddlemore.screens.PlayActivity
import io.github.realmrlogan.waddlemore.screens.PlayView
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** What the busiest roads ask of the tablet. The targets are in docs/performance.md. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = FIRE_HD_10)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class BenchTest {
    @Test fun `runs smoothly`() {
        val p = Player(PlayActivity::class.java) { for (i in 0..47) { putInt("stars$i", 7); putInt("p0stars$i", 7); putInt("p0tries$i", 8) }; putInt("p0stage", 4) }
        p.settle(); val game = p.view<PlayView>(); val bench = Bench()
        fun play(road: String, name: String, seconds: Int = 6) {
            p.press("All roads"); p.press(road); val r = game.run!!; val bot = Bot(r, 4, 1f)
            repeat(600) { if (!r.over) { bot.look(); p.frame() } }
            bench.scene(name, seconds, { bot.look(); !r.over }) { p.frame(); p.root.draw(it) }
            p.press("Pause"); p.press("Home")
        }
        play("Road 29,", "middle road"); play("Road 46,", "late road"); play("Road 48,", "last boss"); play("The Long Parade", "endless")
        bench.finish()
    }
}
