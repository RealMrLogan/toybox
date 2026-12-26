package io.github.realmrlogan.pinchpot

import io.github.realmrlogan.bench.Bench
import io.github.realmrlogan.bench.FIRE_HD_10
import io.github.realmrlogan.bench.Player
import io.github.realmrlogan.pinchpot.play.Bot
import io.github.realmrlogan.pinchpot.play.Level
import io.github.realmrlogan.pinchpot.screens.PlayActivity
import io.github.realmrlogan.pinchpot.screens.PlayView
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** What the fullest tables ask of the tablet. The targets are in docs/performance.md. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = FIRE_HD_10)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class BenchTest {
    @Test fun `runs smoothly`() {
        val p = Player(PlayActivity::class.java) { for (i in 0..39) putInt("stars$i", 7); for (i in 0..13) putInt("made$i", 1) }
        p.settle(); val game = p.view<PlayView>(); val bench = Bench()
        fun play(level: String, name: String, wave: Int) {
            p.press("All levels"); p.press(level); p.press("Ready")
            var r = game.run!!; var bot = Bot(r, listens = false); var tries = 1
            fun again() { check(tries++ < 9) { "$name is never won" }; p.frames(300); p.press("Again"); p.press("Ready"); r = game.run!!; bot = Bot(r, listens = false) }
            while (r.wave < wave) if (r.over) again() else bot.step() // the bot loses now and then
            p.frames(4)
            bench.scene(name, 5, { bot.step(); !r.over }) { p.frame(); p.paint(it) }
            if (r.over) p.frames(300) else p.press("Pause")
            p.press("Home")
        }
        play("${Level.ALL[30].title},", "late level", 7); play("${Level.ALL[39].title},", "last boss", 5); play("The Long Table", "endless", 14)
        bench.finish()
    }
}
