package io.github.realmrlogan.wigglewatt

import io.github.realmrlogan.bench.Bench
import io.github.realmrlogan.bench.FIRE_HD_10
import io.github.realmrlogan.bench.Player
import io.github.realmrlogan.bench.ShadowChip20
import io.github.realmrlogan.bench.ShadowChip30
import io.github.realmrlogan.bench.Surface
import io.github.realmrlogan.bench.peek
import io.github.realmrlogan.wigglewatt.play.Autopilot
import io.github.realmrlogan.wigglewatt.play.Level
import io.github.realmrlogan.wigglewatt.play.Phase
import io.github.realmrlogan.wigglewatt.play.Skin
import io.github.realmrlogan.wigglewatt.screens.ArenaView
import io.github.realmrlogan.wigglewatt.screens.Game
import io.github.realmrlogan.wigglewatt.screens.PlayActivity
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** What the fullest arenas ask of the tablet. The targets are in docs/performance.md. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = FIRE_HD_10, shadows = [ShadowChip20::class, ShadowChip30::class])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class BenchTest {
    @Test fun `runs smoothly`() {
        val p = Player(PlayActivity::class.java); val view = p.view<ArenaView>(); val game: Game = peek(p.activity, "game"); val chip = Surface(view); val bench = Bench()
        p.press("Play")
        fun round(l: Level, name: String) {
            fun start(): Autopilot { game.start(l, Skin.entries.last(), 3, 0); repeat(1500) { if (game.arena.phase == Phase.PLAYING) game.arena.step(); game.arena.events.clear() }; return Autopilot(game.arena, 1f) }
            var pilot = start()
            bench.scene(name, 6, { if (game.arena.phase != Phase.PLAYING) pilot = start(); pilot.step(); true }) { p.frame(); chip.frame(); p.root.draw(it) }
        }
        round(Level.ALL[14], "early round"); round(Level.ALL[52], "fullest round"); round(Level.ALL[53], "last boss")
        bench.finish()
    }
}
