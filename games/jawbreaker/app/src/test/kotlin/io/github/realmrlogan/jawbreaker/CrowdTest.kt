package io.github.realmrlogan.jawbreaker

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Typeface
import io.github.realmrlogan.jawbreaker.art.Fonts
import io.github.realmrlogan.jawbreaker.run.Effect
import io.github.realmrlogan.jawbreaker.run.Event
import io.github.realmrlogan.jawbreaker.run.Kind
import io.github.realmrlogan.jawbreaker.run.Run
import io.github.realmrlogan.jawbreaker.run.RunScene
import io.github.realmrlogan.jawbreaker.run.Track
import io.github.realmrlogan.jawbreaker.run.Wave
import io.github.realmrlogan.jawbreaker.run.flat
import io.github.realmrlogan.jawbreaker.run.specOf
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Paths are the slowest thing to draw, and a tablet can only manage so many before it drops frames. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class CrowdTest {
    private class Counting(b: Bitmap) : Canvas(b) {
        var paths = 0
        override fun drawPath(path: Path, paint: Paint) { paths++; super.drawPath(path, paint) }
    }

    @Test fun `a crowd with scrap flying about needs few paths`() {
        Fonts.stencil = Typeface.DEFAULT
        val crowd = arrayOf(Kind.NIPPER, Kind.RAM, Kind.HAULER, Kind.MAGNET, Kind.TORCH, Kind.BUFFER, Kind.LEAPER, Kind.PLOUGH)
        val run = Run(Track.of(listOf(flat(400f)), listOf(Wave(1f, *crowd))), specOf(Kind.BREAKER))
        val scene = RunScene(run, emptyMap(), 1280, 800, 1f)
        run.start(); run.controls.gas = true
        repeat(60) { run.step(1f / 120) }
        for (e in run.enemies) { e.x = run.player.x + (run.enemies.indexOf(e) - 3) * 1.5f }
        for (e in run.enemies.take(3)) run.events += Event(Effect.EATEN, e.x, e.y, 14, e.kind)
        scene.advance(1f / 60)
        val canvas = Counting(Bitmap.createBitmap(1280, 800, Bitmap.Config.ARGB_8888))
        scene.draw(canvas)
        canvas.paths = 0
        val began = System.nanoTime()
        repeat(20) { scene.advance(1f / 60); scene.draw(canvas) }
        println("lv crowd: ${canvas.paths / 20} paths a frame, ${(System.nanoTime() - began) / 20_000_000f} ms")
        assertTrue("${canvas.paths / 20} paths a frame", canvas.paths / 20 < 60)
    }
}
