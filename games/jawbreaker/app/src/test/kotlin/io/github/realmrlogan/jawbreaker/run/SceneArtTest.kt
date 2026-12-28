package io.github.realmrlogan.jawbreaker.run

import android.graphics.Bitmap
import android.graphics.Canvas
import io.github.realmrlogan.jawbreaker.art.Fonts
import io.github.realmrlogan.jawbreaker.garage.Coat
import io.github.realmrlogan.jawbreaker.garage.Look
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

private const val W = 960; private const val H = 600

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class SceneArtTest {
    @Before fun fonts() { Fonts.stencil = android.graphics.Typeface.DEFAULT }

    private fun run(track: Int) = Run(Worlds.track(track), specOf(Kind.BREAKER))
    private fun art(run: Run, before: SceneArt? = null, look: Look = Look()) = SceneArt(run, emptyMap(), look, W, H, before)

    /** A few seconds in, with hunters about. */
    private fun picture(track: Int, before: SceneArt?): Bitmap {
        val run = run(track); val scene = RunScene(run, emptyMap(), W, H, 1.5f, art = art(run, before))
        run.start()
        repeat(240) { run.goodDriver(); repeat(2) { run.step(1f / 120) }; scene.advance(1f / 60) }
        return Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888).also { scene.draw(Canvas(it)) }
    }

    @Test fun `driving again paints nothing anew`() {
        val first = art(run(5)); val again = art(run(5), first)
        assertSame(first.scenery, again.scenery); assertSame(first.hazards, again.hazards); assertSame(first.track, again.track)
        assertTrue(first.machines.all { (kind, art) -> again.machines[kind] === art }); assertSame(first.prize, again.prize)
    }

    @Test fun `what is ready for the next run is used when it starts`() {
        val now = art(run(Worlds.TRACKS - 1)); val ready = art(run(Worlds.TRACKS), now); val next = art(run(Worlds.TRACKS), ready)
        assertNotSame(now.scenery, ready.scenery); assertSame(ready.scenery, next.scenery)
        assertTrue(ready.machines.all { (kind, art) -> next.machines[kind] === art })
    }

    @Test fun `another coat of paint is painted`() {
        val plain = art(run(5)); val red = art(run(5), plain, Look(coat = Coat.entries.first { it != Look().coat }))
        assertNotSame(plain.machines[Kind.BREAKER], red.machines[Kind.BREAKER])
    }

    @Test fun `looks the same with what was taken over`() {
        for ((track, from) in listOf(5 to 5, 12 to 5, 12 to 11, Worlds.TRACKS to 5)) assertTrue("track $track after $from", picture(track, null).sameAs(picture(track, art(run(from)))))
    }
}
