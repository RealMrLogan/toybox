package io.github.realmrlogan.dabblewing

import io.github.realmrlogan.bench.Bench
import io.github.realmrlogan.bench.FIRE_HD_10
import io.github.realmrlogan.bench.Player
import io.github.realmrlogan.dabblewing.play.Bot
import io.github.realmrlogan.dabblewing.screens.PlayActivity
import io.github.realmrlogan.dabblewing.screens.PlayView
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** What the busiest hills ask of the tablet. The targets are in docs/performance.md. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = FIRE_HD_10)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class BenchTest {
    @Test fun `runs smoothly`() {
        val p = Player(PlayActivity::class.java) { for (i in 0..53) { putInt("stars$i", 7); putInt("moonstars$i", 7); putInt("tries$i", 8) } }
        p.settle(); val game = p.view<PlayView>(); val bench = Bench()
        fun play(hill: String, name: String) {
            p.press("All hills"); p.press(hill); val bot = Bot(game.run!!, 4)
            bench.scene(name, 6, { bot.step(); !game.run!!.over }) { p.frame(); p.root.draw(it) }
            p.press("Pause"); p.press("Home")
        }
        play("Hill 5,", "poppies"); play("Hill 42,", "late hill"); play("Hill 54,", "last boss"); play("Hill 50 by moonlight,", "moonlight")
        bench.finish()
    }
}
