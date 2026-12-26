package io.github.realmrlogan.sandyclaws

import io.github.realmrlogan.bench.Bench
import io.github.realmrlogan.bench.FIRE_HD_10
import io.github.realmrlogan.bench.Player
import io.github.realmrlogan.bench.peek
import io.github.realmrlogan.sandyclaws.play.Phase
import io.github.realmrlogan.sandyclaws.play.Play
import io.github.realmrlogan.sandyclaws.play.PlayActivity
import io.github.realmrlogan.sandyclaws.play.PlayView
import io.github.realmrlogan.sandyclaws.play.Throw
import io.github.realmrlogan.sandyclaws.play.aim
import io.github.realmrlogan.sandyclaws.progress.LevelId
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** What the biggest castles ask of the tablet when they come down. The targets are in docs/performance.md. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = FIRE_HD_10)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class BenchTest {
    @Test fun `runs smoothly`() {
        // The physics library, dyn4j, makes this much for every step while a castle falls, all over its code. See docs/performance.md.
        val app = RuntimeEnvironment.getApplication(); val bench = Bench(garbage = 96 * 1024.0)
        fun play(beach: Int, name: String) {
            val p = Player(PlayActivity::class.java, "profile", PlayActivity.intent(app, LevelId(beach, 11))); p.frames(4); val view = p.view<PlayView>(); var n = 0
            bench.scene(name, 6, {
                val play: Play = peek(view, "play")
                if (play.phase == Phase.AIMING && n++ % 30 == 29) { play.aim(Throw(listOf(20.0, 35.0, 12.0, 45.0)[n / 30 % 4])); play.release(); view.invalidate() }
                if (play.phase == Phase.WON || play.phase == Phase.LOST) p.all().first { it.contentDescription == "Start again" }.performClick()
                true
            }) { p.frame(); p.paint(it) }
        }
        for (b in 0..4) play(b, "beach ${b + 1}, last castle")
        bench.finish()
    }
}
