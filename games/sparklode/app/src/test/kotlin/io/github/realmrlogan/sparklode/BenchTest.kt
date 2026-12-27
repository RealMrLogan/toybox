package io.github.realmrlogan.sparklode

import io.github.realmrlogan.bench.Bench
import io.github.realmrlogan.bench.FIRE_HD_10
import io.github.realmrlogan.bench.Player
import io.github.realmrlogan.sparklode.play.CELLS
import io.github.realmrlogan.sparklode.play.Eye
import io.github.realmrlogan.sparklode.play.PRISM
import io.github.realmrlogan.sparklode.play.Power
import io.github.realmrlogan.sparklode.screens.PlayActivity
import io.github.realmrlogan.sparklode.screens.PlayView
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** What a wall coming down asks of the tablet. The targets are in docs/performance.md. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = FIRE_HD_10)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class BenchTest {
    @Test fun `runs smoothly`() {
        val bench = Bench()
        /** With [wild], the wall is full of powers, and every one goes off. */
        fun play(level: String, name: String, wild: Boolean = false, seconds: Int = 4) {
            val p = Player(PlayActivity::class.java) { for (i in 0..47) putInt("stars$i", 7) }; p.settle(); val game = p.view<PlayView>()
            p.press("All levels"); p.press(level)
            val r = game.run!!; val eye = Eye(); while (!r.ready) { Thread.sleep(1); p.frame() }
            if (wild) { val b = r.board; for (i in 0 until CELLS) if (b.what[i] in 0 until PRISM) { if (i % 9 == 4) b.what[i] = PRISM else if (i % 2 == 0) b.power[i] = Power.entries[1 + i / 2 % 3] } }
            val turn = { if (r.ready && eye.look(r)) r.swap(eye.from, eye.to); !r.over }
            bench.scene(name, seconds, turn) { p.frame(); p.paint(it) }
            p.activity.finish()
        }
        play("Level 1,", "first level"); play("Level 48,", "last level"); play("Level 40,", "every power at once", wild = true); play("The Deep", "The Deep")
        bench.finish()
    }
}
