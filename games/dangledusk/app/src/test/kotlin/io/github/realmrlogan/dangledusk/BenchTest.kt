package io.github.realmrlogan.dangledusk

import io.github.realmrlogan.bench.Bench
import io.github.realmrlogan.bench.FIRE_HD_10
import io.github.realmrlogan.bench.Player
import io.github.realmrlogan.dangledusk.play.Bots
import io.github.realmrlogan.dangledusk.play.NODES
import io.github.realmrlogan.dangledusk.screens.PlayActivity
import io.github.realmrlogan.dangledusk.screens.PlayView
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** What the fullest scenes ask of the tablet. The targets are in docs/performance.md. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = FIRE_HD_10)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class BenchTest {
    @Test fun `runs smoothly`() {
        val p = Player(PlayActivity::class.java) { for (i in 0..71) putInt("stars$i", 7) }
        p.settle(); val game = p.view<PlayView>(); val bench = Bench()
        fun play(scene: String, name: String) {
            p.press("All scenes"); p.press(scene); var n = 0
            bench.scene(name, 4, {
                val s = game.stage!!
                if (n++ % 90 == 89 && s.boss != null) s.parts.indices.firstOrNull { s.tied(it) && Bots.would(s, it) }?.let { part -> val t = s.threads.indexOfFirst { it.part == part && !it.cut }; s.cut(t); s.strands[t].snip(NODES / 2) }
                !s.over
            }) { p.frame(); p.root.draw(it) }
            p.press("Pause"); p.press("Home")
        }
        play("Scene 45,", "middle act"); play("Scene 70,", "last act"); play("Scene 36,", "third boss"); play("Scene 72,", "last boss")
        bench.finish()
    }
}
