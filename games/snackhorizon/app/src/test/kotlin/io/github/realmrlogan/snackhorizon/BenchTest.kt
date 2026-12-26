package io.github.realmrlogan.snackhorizon

import io.github.realmrlogan.bench.Bench
import io.github.realmrlogan.bench.FIRE_HD_10
import io.github.realmrlogan.bench.Player
import io.github.realmrlogan.bench.ShadowChip20
import io.github.realmrlogan.bench.ShadowChip30
import io.github.realmrlogan.bench.Surface
import io.github.realmrlogan.bench.peek
import io.github.realmrlogan.snackhorizon.play.Mode
import io.github.realmrlogan.snackhorizon.play.Stage
import io.github.realmrlogan.snackhorizon.screens.Game
import io.github.realmrlogan.snackhorizon.screens.PlayActivity
import io.github.realmrlogan.snackhorizon.screens.StageView
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** What the fullest stages ask of the tablet. The targets are in docs/performance.md. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = FIRE_HD_10, shadows = [ShadowChip20::class, ShadowChip30::class])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class BenchTest {
    @Test fun `runs smoothly`() {
        val p = Player(PlayActivity::class.java); val view = p.view<StageView>(); val game: Game = peek(p.activity, "game"); val chip = Surface(view); val bench = Bench()
        p.press("Journey")
        for (s in listOf(Stage.entries.first(), Stage.entries[Stage.entries.size / 2], Stage.entries.last())) {
            game.start(s, Mode.JOURNEY); var n = 0
            bench.scene(s.title, 6, { val a = n++ / 90f; game.journey.steer(kotlin.math.cos(a), kotlin.math.sin(a)); true }) { p.frame(); chip.frame(); p.root.draw(it) }
        }
        bench.finish()
    }
}
