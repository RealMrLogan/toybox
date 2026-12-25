package io.github.realmrlogan.gamekit

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.os.Handler
import android.os.Looper

private const val TICK_MS = 40L
private const val FADE = 0.08f // of full volume, each tick

/**
 * Background music: loops assets/music/<name>.ogg and fades from one piece to the next.
 * It keeps quiet while the player's own music or audiobook is on, and stops when another app takes the sound.
 * For the main thread only. Call [resume] and [pause] with the activity, and [release] at its end.
 */
class Music(private val context: Context, private val loudness: Float = 0.5f) {
    var muted = false
        set(value) { field = value; update() }

    private val audio = context.getSystemService(AudioManager::class.java)
    private val sort = AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build()
    private val main = Handler(Looper.getMainLooper())
    private val request = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN).setAudioAttributes(sort).setOnAudioFocusChangeListener({ change ->
        when (change) {
            AudioManager.AUDIOFOCUS_GAIN -> { focused = true; update() }
            AudioManager.AUDIOFOCUS_LOSS, AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> { focused = false; hush() }
        }
    }, main).build()

    private var wanted: String? = null
    private var shown = false
    private var focused = false
    private var player: MediaPlayer? = null
    private var loaded: String? = null
    private var ready = false
    private var volume = 0f
    private val tick = Runnable(::fade)

    /** Moves on to assets/music/[name].ogg, or to silence. Asking again for the same piece changes nothing. */
    fun play(name: String?) {
        if (name == wanted) return
        wanted = name
        update()
    }

    fun resume() { shown = true; update() }

    fun pause() {
        shown = false
        hush()
        audio.abandonAudioFocusRequest(request)
        focused = false
    }

    fun release() {
        pause()
        drop()
    }

    private fun update() {
        if (shown && !muted && wanted != null && !focused && !audio.isMusicActive) {
            focused = audio.requestAudioFocus(request) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
        }
        main.removeCallbacks(tick)
        tick.run()
    }

    /** One step towards the piece and volume wanted. Runs again until it gets there. */
    private fun fade() {
        if (!shown) return
        val on = !muted && focused && wanted != null
        val right = loaded == wanted
        volume = (volume + if (on && right && ready) FADE else -FADE).coerceIn(0f, 1f)
        player?.setVolume(volume * loudness, volume * loudness)
        when {
            on && !right && volume == 0f -> open(wanted!!)
            on && right && ready -> { player?.start(); if (volume == 1f) return }
            !on && volume == 0f -> { if (ready) player?.pause(); return }
        }
        main.postDelayed(tick, TICK_MS)
    }

    private fun open(name: String) {
        drop()
        loaded = name
        player = MediaPlayer().apply {
            setAudioAttributes(sort)
            context.assets.openFd("music/$name.ogg").use { setDataSource(it) }
            isLooping = true
            setVolume(0f, 0f)
            setOnPreparedListener { ready = true }
            prepareAsync()
        }
    }

    /** Silent at once, but still at the same place in the piece. */
    private fun hush() {
        main.removeCallbacks(tick)
        volume = 0f
        if (ready) player?.pause()
    }

    private fun drop() {
        player?.release()
        player = null; loaded = null; ready = false; volume = 0f
    }
}
