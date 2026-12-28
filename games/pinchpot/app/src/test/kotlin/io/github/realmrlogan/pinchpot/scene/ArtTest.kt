package io.github.realmrlogan.pinchpot.scene

import io.github.realmrlogan.pinchpot.play.BossKind
import io.github.realmrlogan.pinchpot.play.FoeKind
import io.github.realmrlogan.pinchpot.play.Kind
import io.github.realmrlogan.pinchpot.play.Level
import io.github.realmrlogan.pinchpot.play.Tool
import io.github.realmrlogan.pinchpot.screens.CardArt
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ArtTest {
    private val app = RuntimeEnvironment.getApplication()

    @Test fun `the cards have to load no pictures of their own`() {
        val art = Art(app.assets); val cards = CardArt(app) { art }
        val shown = Level.ALL.map(cards::of) + Kind.ALL.map(cards::of) + FoeKind.ALL.map(cards::of) + Tool.entries.map(cards::of)
        val again = CardArt(app) { art }
        assertTrue(shown.zip(Level.ALL.map(again::of) + Kind.ALL.map(again::of) + FoeKind.ALL.map(again::of) + Tool.entries.map(again::of)).all { (a, b) -> a === b })
    }

    @Test fun `every boss has all its poses`() {
        val art = Art(app.assets)
        for (b in BossKind.entries) { art.loadBoss(b); assertSame(art.named(Art.face(b)), art.boss!![0]); art.boss!!.forEach(::assertNotNull) }
    }
}
