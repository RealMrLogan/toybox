package io.github.realmrlogan.flapjack

import io.github.realmrlogan.bench.Bench
import io.github.realmrlogan.bench.FIRE_HD_10
import io.github.realmrlogan.bench.Player
import io.github.realmrlogan.bench.peek
import io.github.realmrlogan.flapjack.run.GameActivity
import io.github.realmrlogan.flapjack.run.GameView
import io.github.realmrlogan.flapjack.run.Phase
import io.github.realmrlogan.flapjack.run.Run
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** What a flight asks of the tablet, plain and dressed up. The targets are in docs/performance.md. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = FIRE_HD_10)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class BenchTest {
    @Test fun `runs smoothly`() {
        val bench = Bench()
        fun fly(name: String, wears: Map<String, String> = emptyMap()) {
            val p = Player(GameActivity::class.java, "profile") { putStringSet("owned", wears.values.toSet()); for ((slot, id) in wears) putString("equipped_$slot", id) }
            p.frames(4); val view = p.view<GameView>(); val r: Run = peek(view, "run"); r.tap(); view.invalidate()
            bench.scene(name, 8, {
                val next = (0 until r.n).filter { r.px[it] + r.pipeW > r.birdX - r.radius }.minBy { r.px[it] }
                if (r.birdY > r.gapTop[next] + r.gap[next] * 0.68f) r.tap()
                r.phase != Phase.DEAD
            }) { p.frame(); p.root.draw(it) }
        }
        fly("plain"); fly("dressed up", DRESSED)
        bench.finish()
    }
}

/** The dearest of everything, which is also the hardest to draw. The body's old name is still its key in the save. */
private val DRESSED = mapOf(
    "CHARACTER" to "char_galaxy", "EYE" to "eye_hero", "BEAK" to "beak_rainbow", "WING" to "wing_comet", "HAT" to "hat_cake",
    "BACKGROUND" to "bg_fireworks", "COIN" to "coin_rainbow", "OBSTACLE" to "obs_neon",
)
