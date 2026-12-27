package io.github.realmrlogan.warblewall.screens

import android.content.res.AssetManager
import io.github.realmrlogan.gamekit.gameSounds
import io.github.realmrlogan.gamekit.load
import io.github.realmrlogan.warblewall.play.Event
import io.github.realmrlogan.warblewall.play.Glaze
import io.github.realmrlogan.warblewall.play.HIGHEST
import io.github.realmrlogan.warblewall.play.Kind
import io.github.realmrlogan.warblewall.play.LOWEST
import io.github.realmrlogan.warblewall.play.Sound
import io.github.realmrlogan.warblewall.play.What

/** Plays the songs' notes and the other sounds. Nothing depends on hearing them: each has a match on the screen. */
class Sounds(private val assets: AssetManager) {
    var muted = false
    private val pool = gameSounds(streams = 6)
    private val effects = arrayOf("tap", "star", "wrong", "missed", "cat", "swat", "choir", "bloom", "held", "bell", "wake", "won", "lost").associateWith { pool.load(assets, it) }
    private val tap = effects.getValue("tap"); private val star = effects.getValue("star"); private val swat = effects.getValue("swat"); private val bell = effects.getValue("bell"); private val wake = effects.getValue("wake")
    private val ofEvent = IntArray(What.entries.size) { i ->
        when (What.entries[i]) { What.WRONG -> "wrong"; What.CAT -> "cat"; What.MISSED -> "missed"; What.CHOIR -> "choir"; What.BLOOM -> "bloom"; What.HELD -> "held"; What.WON -> "won"; What.LOST -> "lost"; else -> null }?.let(effects::getValue) ?: 0
    }

    fun play(e: Event) {
        if (e.what == What.RUNG && e.row?.kind == Kind.RING) play(bell, .3f)
        val s = ofEvent[e.what.ordinal]; if (s != 0) play(s, when (e.what) { What.HELD, What.BLOOM -> .35f; What.CHOIR -> .5f; What.WRONG, What.MISSED -> .7f; else -> .9f })
    }
    fun tap() = play(tap, .7f)
    fun star(n: Int) = play(star, .8f, 1f + n * .12f)
    fun swat() = play(swat, .5f)
    fun wake() = play(wake, .8f)
    private fun play(sound: Int, volume: Float, rate: Float = 1f) { if (!muted) pool.play(sound, volume, volume, 1, 0, rate) }

    // ---- The instrument: a recording of each note, at the speed it was made, which Android starts quickest

    private var notes = gameSounds(streams = 24)
    private var glaze: Glaze? = null
    private val ids = IntArray(HIGHEST + 1)

    /** Loads every note of a set's instrument in the background. */
    fun tune(g: Glaze) { use(g); for (p in LOWEST..HIGHEST) need(p) }

    /** Loads the few notes that [taste] plays. */
    fun taste(g: Glaze) { use(g); for (p in TASTE) need(p) }
    fun tasteNote(i: Int) = note(TASTE[i], .9f)

    private fun use(g: Glaze) {
        if (g == glaze) return
        for (p in LOWEST..HIGHEST) if (ids[p] != 0) { notes.unload(ids[p]); ids[p] = 0 }
        glaze = g
    }
    private fun need(pitch: Int) { if (ids[pitch] == 0) ids[pitch] = assets.openFd("voices/${glaze!!.name.lowercase()}/$pitch.ogg").use { notes.load(it, 1) } }

    fun note(s: Sound) = note(s.pitch, s.volume, if (s.layer == 0) 2 else 1)
    fun note(pitch: Int, volume: Float, priority: Int = 1) { if (!muted && ids[pitch] != 0) notes.play(ids[pitch], volume * ROOM, volume * ROOM, priority, 0, 1f) }

    fun pause() { pool.autoPause(); notes.autoPause() }
    fun resume() { pool.autoResume(); notes.autoResume() }
    fun release() { pool.release(); notes.release() }

    companion object {
        /** Notes are played this much below their full loudness, so that a whole chord still fits. */
        private const val ROOM = .62f
        private val TASTE = intArrayOf(60, 64, 67, 72)
        val TASTES = TASTE.size
    }
}
