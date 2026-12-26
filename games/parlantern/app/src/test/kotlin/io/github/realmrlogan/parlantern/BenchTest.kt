package io.github.realmrlogan.parlantern

import io.github.realmrlogan.bench.Bench
import io.github.realmrlogan.bench.FIRE_HD_10
import io.github.realmrlogan.bench.Player
import io.github.realmrlogan.parlantern.play.Guide
import io.github.realmrlogan.parlantern.play.Kind
import io.github.realmrlogan.parlantern.play.Night
import io.github.realmrlogan.parlantern.play.Put
import io.github.realmrlogan.parlantern.play.Say
import io.github.realmrlogan.parlantern.play.Serve
import io.github.realmrlogan.parlantern.play.Ware
import io.github.realmrlogan.parlantern.screens.PlayActivity
import io.github.realmrlogan.parlantern.screens.StallView
import io.github.realmrlogan.parlantern.screens.StallView.Id
import io.github.realmrlogan.parlantern.screens.StallView.Phase
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowMediaPlayer

/** What the busiest customers ask of the tablet. The targets are in docs/performance.md. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = FIRE_HD_10)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class BenchTest {
    @Test fun `runs smoothly`() {
        val p = Player(PlayActivity::class.java) {
            putString("p0base", "EN"); putString("p0learns", "DE"); for (i in 0..47) putInt("p0.de.stars$i", 3); for ((k, v) in listOf("AWNING" to "GOLDEN", "LANTERN" to "CROWN", "PET" to "DRAGON")) putString("p0wears$k", v)
            putString("p0.de.words", Night.taughtBy(47).joinToString(";") { "$it:2:60:3" })
        }
        ShadowMediaPlayer.setMediaInfoProvider { ShadowMediaPlayer.MediaInfo(if (Thread.currentThread().stackTrace.any { it.className.endsWith(".Voice") }) 500 else 60_000, 0) } // a clip, or the music
        p.settle(); val game = p.view<StallView>(); val bench = Bench(); val seen = HashSet<Kind>()
        fun frames(until: () -> Boolean) { var n = 0; while (!until()) { p.frame(); if (n % 20 == 0) Thread.sleep(3); check(n++ < 2000) { "stuck at ${game.phase}" } } }
        fun tap(id: Id, n: Int = 0) { game.touch(id, n); p.frame() }
        bench.scene("first screen", 2) { p.frame(); p.paint(it) }
        for (page in listOf("Harbour Town, Night 8,", "City of Lanterns, Night 8,", "Baker Street, Night 6,", "Baker Street, Night 8,")) {
            p.press("Towns"); p.press(page); p.press("Open the stall"); p.settle(); val shop = game.shift!!.shop; val book = game.shift!!.book
            while (game.phase != Phase.OVER) {
                frames { game.phase == Phase.ASK }; val v = shop.visit
                fun tile(t: String) { val bank = if (v is Say) v.bank else (v as Guide).bank; tap(Id.BANK, bank.indices.first { bank[it] == t && game.hit(Id.BANK, it) != null }) }
                when (v) {
                    is Serve -> for (w in v.wants) repeat(w.count) { tap(Id.WARE, v.shelf.indexOf(Ware(w.good, w.paint))) }
                    is Put -> tap(Id.THING, v.things.indexOf(v.thing))
                    is Say -> for (t in book.tiles(v.answers[0]).drop(v.given.size)) tile(t)
                    is Guide -> for (s in v.steps) for (t in if (v.whole) listOf(book.text(s.file)) else book.tiles(s.file)) tile(t)
                }
                if (seen.add(v.kind)) bench.scene(v.kind.name.lowercase(), 1) { p.frame(); p.paint(it) }
                if (v is Put) tap(Id.SPOT, StallView.SPOTS.indexOf(v.spot)) else tap(Id.GIVE)
                frames { game.phase != Phase.ASK && game.phase != Phase.SPEAK && game.phase != Phase.WALK }; frames { game.phase == Phase.ASK || game.phase == Phase.OVER }
            }
            p.settle(); p.press("Home")
        }
        bench.finish()
    }
}
