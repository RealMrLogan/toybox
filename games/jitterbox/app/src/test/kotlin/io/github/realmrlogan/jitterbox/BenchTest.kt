package io.github.realmrlogan.jitterbox

import io.github.realmrlogan.bench.Bench
import io.github.realmrlogan.bench.FIRE_HD_10
import io.github.realmrlogan.bench.Player
import io.github.realmrlogan.jitterbox.play.Bot
import io.github.realmrlogan.jitterbox.play.State
import io.github.realmrlogan.jitterbox.screens.PlayActivity
import io.github.realmrlogan.jitterbox.screens.PlayView
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** What a busy song asks of the tablet. The targets are in docs/performance.md. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = FIRE_HD_10)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class BenchTest {
    @Test fun `runs smoothly`() {
        val bench = Bench()
        fun play(song: String, name: String, seconds: Int) {
            val p = Player(PlayActivity::class.java) { for (i in 0..17) putInt("stars$i", 7) }; p.settle(); val game = p.view<PlayView>()
            p.press("All songs"); p.press(song)
            val r = game.run!!; while (r.beat == 0f) { Thread.sleep(1); p.frame() } // the song waits for its pictures
            val bot = Bot(r); val turn = { bot.step(1 / 60f); r.state != State.WON }
            bench.scene(name, seconds, turn) { p.frame(); p.paint(it) }
            p.activity.finish()
        }
        play("Song 1,", "first song", 12); play("Song 12,", "Mambo Fair", 14); play("Song 18,", "last song", 14); play("Jam Session", "Jam Session", 14)
        bench.finish()
    }
}
