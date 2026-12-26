package io.github.realmrlogan.leapleaf

import io.github.realmrlogan.bench.Bench
import io.github.realmrlogan.bench.FIRE_HD_10
import io.github.realmrlogan.bench.Player
import io.github.realmrlogan.leapleaf.play.Bot
import io.github.realmrlogan.leapleaf.screens.PlayActivity
import io.github.realmrlogan.leapleaf.screens.PlayView
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** What the busiest pages ask of the tablet. The targets are in docs/performance.md. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = FIRE_HD_10)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class BenchTest {
    @Test fun `runs smoothly`() {
        val p = Player(PlayActivity::class.java) { for (i in 0..59) { putInt("stars$i", 7); putInt("tries$i", 8) } }
        p.settle(); val game = p.view<PlayView>(); val bench = Bench()
        fun play(page: String, name: String, seconds: Int = 6) {
            p.press("All pages"); p.press(page); val bot = Bot(game.run!!, 4)
            bench.scene(name, seconds, { bot.step(); !game.run!!.over }) { p.frame(); p.root.draw(it) }
            p.press("Pause"); p.press("Home")
        }
        play("Page 22,", "wind"); play("Page 45,", "late page"); play("Page 60,", "last boss", 5); play("The Endless Scroll", "endless")
        bench.finish()
    }
}
