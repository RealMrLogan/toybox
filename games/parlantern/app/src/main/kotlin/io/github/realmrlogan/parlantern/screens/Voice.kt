package io.github.realmrlogan.parlantern.screens

import android.content.res.AssetFileDescriptor
import android.content.res.AssetManager
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.PlaybackParams
import io.github.realmrlogan.parlantern.play.Book
import io.github.realmrlogan.parlantern.play.Lang

/** Everything that can be said in one language: where each clip begins in the one big file. Made by tools/voice.py. */
class Clips(private val assets: AssetManager, val lang: Lang) {
    private val at = HashMap<String, Long>(4000)
    val known: Set<String> get() = at.keys
    init { assets.open("voice/${lang.code}.txt").bufferedReader().useLines { l -> for (s in l) { val a = s.indexOf('\t'); val b = s.indexOf('\t', a + 1); at[s.substring(0, a)] = s.substring(a + 1, b).toLong() shl 24 or s.substring(b + 1).toLong() } } }
    fun find(text: String): Long = at[text] ?: -1L
    fun open(): AssetFileDescriptor = assets.openFd("voice/${lang.code}.ogg")
}

/** Says sentences aloud, one after another. [busy] lasts as long with the sound off, so the game keeps its pace. */
class Voice {
    var muted = false; set(v) { field = v; if (v) player?.setVolume(0f, 0f) else player?.setVolume(1f, 1f) }
    var clips: Clips? = null; set(v) { if (field !== v) { hush(); file?.close(); file = v?.open(); field = v } }
    private var file: AssetFileDescriptor? = null
    private var player: MediaPlayer? = null
    private val line = ArrayDeque<String>()
    /** Seconds until the clip must be over, come what may. */
    private var left = 0f
    private var speed = 1f; private var pitch = 1f
    /** How many of the texts have begun. */
    var said = 0; private set
    val busy get() = left > 0f || line.isNotEmpty()

    fun can(text: String) = clips.let { it != null && it.find(Book.spoken(text)) >= 0 }

    fun say(vararg texts: String, slow: Boolean = false, pitch: Float = 1f) { hush(); for (t in texts) line += t; speed = if (slow) 0.72f else 1f; this.pitch = pitch; said = 0; next() }

    fun step(dt: Float) { if (left > 0f) { left -= dt; if (left <= 0f) { left = 0f; next() } } }

    private fun next() {
        val text = Book.spoken(line.removeFirstOrNull() ?: return); said++
        left = (0.5f + text.length * 0.075f) / speed
        val c = clips ?: return; val f = file ?: return; val at = c.find(text); if (at < 0) return
        val m = player ?: MediaPlayer().also { player = it }
        try {
            m.reset(); m.setAudioAttributes(SPEECH); m.setDataSource(f.fileDescriptor, f.startOffset + (at shr 24), at and 0xFFFFFF)
            val v = speed; val p = pitch
            m.setOnPreparedListener { it.setVolume(if (muted) 0f else 1f, if (muted) 0f else 1f); if (v != 1f || p != 1f) it.playbackParams = PlaybackParams().setSpeed(v).setPitch(p); it.start(); left = it.duration / 1000f / v + 0.25f }
            m.setOnCompletionListener { left = 0.12f }
            m.setOnErrorListener { _, _, _ -> true }
            left += 1.5f; m.prepareAsync()
        } catch (e: java.io.IOException) { left = 0.5f } catch (e: IllegalStateException) { left = 0.5f }
    }

    fun hush() { line.clear(); left = 0f; player?.run { setOnCompletionListener(null); setOnPreparedListener(null); try { reset() } catch (_: IllegalStateException) { } } }
    fun release() { hush(); player?.release(); player = null; clips = null }

    private companion object { val SPEECH: AudioAttributes = AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME).setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build() }
}
