package io.github.realmrlogan.jawbreaker

import io.github.realmrlogan.bench.Bench
import io.github.realmrlogan.bench.FIRE_HD_10
import io.github.realmrlogan.bench.Player
import io.github.realmrlogan.bench.peek
import io.github.realmrlogan.jawbreaker.art.Fonts
import io.github.realmrlogan.jawbreaker.garage.Part
import io.github.realmrlogan.jawbreaker.run.Effect
import io.github.realmrlogan.jawbreaker.run.Event
import io.github.realmrlogan.jawbreaker.run.Kind
import io.github.realmrlogan.jawbreaker.run.Run
import io.github.realmrlogan.jawbreaker.run.RunActivity
import io.github.realmrlogan.jawbreaker.run.RunScene
import io.github.realmrlogan.jawbreaker.run.RunView
import io.github.realmrlogan.jawbreaker.run.Track
import io.github.realmrlogan.jawbreaker.run.Wave
import io.github.realmrlogan.jawbreaker.run.flat
import io.github.realmrlogan.jawbreaker.run.goodDriver
import io.github.realmrlogan.jawbreaker.run.specOf
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** What the worst crowds ask of the tablet. A crowd with scrap flying about is where it once stuttered. The targets are in docs/performance.md. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = FIRE_HD_10)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class BenchTest {
    @Test fun `runs smoothly`() {
        val app = RuntimeEnvironment.getApplication(); val bench = Bench()
        fun drive(track: Int, name: String) {
            val p = Player(RunActivity::class.java, "garage", RunActivity.intent(app, track)) { for (part in Part.entries) putInt("level_${part.name}", part.levels); for (i in 0 until 80) putInt("stars_$i", 3) }
            val view = p.view<RunView>(); p.frames(5); val r: Run = peek(view, "run"); r.start()
            bench.scene(name, 5, { r.goodDriver(); !r.over }) { p.frame(); p.paint(it) }
            p.activity.finish()
        }
        drive(14, "first world"); drive(46, "third world"); drive(78, "last world")

        // The crowd is put back on its wheels round the player all the time, and something is always being eaten.
        val kinds = arrayOf(Kind.NIPPER, Kind.RAM, Kind.HAULER, Kind.MAGNET, Kind.TORCH, Kind.BUFFER, Kind.LEAPER, Kind.PLOUGH)
        fun crowd() = Run(Track.of(listOf(flat(4000f)), listOf(Wave(1f, *kinds))), specOf(Kind.BREAKER)).also { r -> r.start(); r.controls.gas = true; repeat(60) { _ -> r.step(1f / 120) } }
        var run = crowd(); var scene = RunScene(run, emptyMap(), 1920, 1200, 1.5f); var n = 0
        bench.scene("crowd and scrap", 5, {
            if (run.over || run.enemies.size < 6) { run = crowd(); scene = RunScene(run, emptyMap(), 1920, 1200, 1.5f) }
            for (e in run.enemies) e.armour = e.spec.armour
            run.player.armour = run.player.spec.armour
            if (n++ % 20 == 0) for ((i, e) in run.enemies.withIndex()) { e.x = run.player.x + (i - 3) * 1.5f; if (i == n / 20 % 6) run.events += Event(Effect.EATEN, e.x, e.y, 14, e.kind) }
            true
        }) { repeat(2) { run.step(1f / 120) }; scene.advance(1f / 60); scene.draw(it) }
        bench.finish()
    }
}
