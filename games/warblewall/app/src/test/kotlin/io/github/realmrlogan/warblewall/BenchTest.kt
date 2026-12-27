package io.github.realmrlogan.warblewall

import io.github.realmrlogan.bench.Bench
import io.github.realmrlogan.bench.FIRE_HD_10
import io.github.realmrlogan.bench.Player
import io.github.realmrlogan.warblewall.play.Bot
import io.github.realmrlogan.warblewall.screens.PlayActivity
import io.github.realmrlogan.warblewall.screens.PlayView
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
        fun play(song: String, name: String, tiles: Int, seconds: Int) {
            val p = Player(PlayActivity::class.java) { for (i in 0..29) putInt("stars$i", 7) }; p.settle(); val game = p.view<PlayView>()
            p.press("All songs"); p.press(song)
            val r = game.run!!; val was = r.clock; while (r.clock == was) { Thread.sleep(1); p.frame() } // the song waits for its pictures
            val bot = Bot(); val turn = { bot.step(r); !r.over }
            while (r.next < tiles) { turn(); p.frame() }
            bench.scene(name, seconds, turn) { p.frame(); p.paint(it) }
            p.activity.finish()
        }
        play("Song 1,", "first song", 6, 6); play("Song 30,", "last song", 20, 8); play("The Long Song", "Long Song", 60, 8)
        bench.finish()
    }
}
