package io.github.realmrlogan.moonmelt

import io.github.realmrlogan.bench.Bench
import io.github.realmrlogan.bench.FIRE_HD_10
import io.github.realmrlogan.bench.Player
import io.github.realmrlogan.moonmelt.play.choose
import io.github.realmrlogan.moonmelt.screens.PlayActivity
import io.github.realmrlogan.moonmelt.screens.PlayView
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** What a full jar asks of the tablet. The targets are in docs/performance.md. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = FIRE_HD_10)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class BenchTest {
    @Test fun `runs smoothly`() {
        val p = Player(PlayActivity::class.java) { for (i in 0..29) putInt("stars$i", 7) }
        p.settle(); val game = p.view<PlayView>(); val bench = Bench()
        fun play(night: String, name: String, drops: Int) {
            p.press("All nights"); p.press(night); p.frames(160)
            val r = game.run!!; val turn = { if (r.ready) { r.aim(choose(r)); r.drop() }; !r.over }
            while (r.drops < drops) { turn(); p.frame() }
            bench.scene(name, 6, turn) { p.frame(); p.root.draw(it) }
            p.press("Pause"); p.press("Home")
        }
        play("Night 12,", "early night", 20); play("Night 30,", "last night", 15); play("The Long Night", "full jar", 60)
        bench.finish()
    }
}
