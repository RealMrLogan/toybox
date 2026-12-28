package io.github.realmrlogan.fizzwhisker

import io.github.realmrlogan.bench.Bench
import io.github.realmrlogan.bench.FIRE_HD_10
import io.github.realmrlogan.bench.Player
import io.github.realmrlogan.fizzwhisker.play.Bot
import io.github.realmrlogan.fizzwhisker.play.Kind
import io.github.realmrlogan.fizzwhisker.play.Place
import io.github.realmrlogan.fizzwhisker.play.Ride
import io.github.realmrlogan.fizzwhisker.play.Run
import io.github.realmrlogan.fizzwhisker.screens.PlayActivity
import io.github.realmrlogan.fizzwhisker.screens.PlayView
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** What the busiest flights ask of the tablet. The targets are in docs/performance.md. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = FIRE_HD_10)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class BenchTest {
    @Test fun `runs smoothly`() {
        val p = Player(PlayActivity::class.java) { for ((k, v) in listOf("seenStrip" to 1, "runs" to 60, "beaten" to 63, "best" to 99_999, "gadgets" to 1023, "worn" to 1)) putInt(k, v) }
        p.settle(); val game = p.view<PlayView>(); val bench = Bench()
        /** The scripted player is kept from harm, so that there's always something to measure. */
        fun play(place: Place, name: String, first: (Run) -> Boolean, each: (Run) -> Unit = {}) {
            p.press("Choose where"); p.press(place.title); p.press("Fly from"); val r = game.run!!; val bot = Bot(r, 4)
            fun go() { bot.think(); if (!r.bubble) r.put(Kind.BUBBLE, r.x, r.body.y) }
            while (!first(r)) { go(); p.frame() }
            bench.scene(name, 6, { go(); each(r); !r.over }) { p.frame(); p.paint(it) }
            p.press("Pause"); p.press("Home")
        }
        play(Place.WORKS, "the works", { it.x > 100 })
        play(Place.PRESS, "printing house", { it.x > 150 })
        play(Place.GARDEN, "a ride in the garden", { it.x > 100 }, { if (it.body.ride == null) it.body.mount(Ride.COPTER) })
        play(Place.LAUNDRY, "fizz time", { it.x > 100 }, { if (it.fizz < 1f) it.put(Kind.MINT, it.x, it.body.y) })
        play(Place.MOON, "last boss", { it.boss != null && it.boss!!.time > 3f })
        bench.finish()
    }
}
