package io.github.realmrlogan.jitterbox.screens

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import kotlin.math.abs

private const val LOOK = 6            // frames between two looks at where the music is
private const val FAR_MS = 220f       // so far off, it jumps to where it should be
private const val NEAR_MS = 10f       // and so little nobody hears
private const val MOST = .05f         // how much faster or slower the game goes to catch up
private const val SETTLE_MS = 1200L   // after a jump, before the next one
private const val RETRY_MS = 400L     // between two looks whether other music has stopped

/**
 * All of the game's music: the tune at home, and the song under a run. It is one player for both, because Android can't tell the game's own music from another
 * app's: a second player would wait for the first one to be quiet.
 *
 * The course is laid out on its beats, so here the music leads: [pace] says how much faster or slower the game has to go to stay on it.
 * Unlike gamekit's Music it can start at any flag. It keeps quiet while the player's own music is on. For the main thread only.
 */
class Track(private val context: Context) {
    var muted = false; set(v) { field = v; update() }
    private val audio = context.getSystemService(AudioManager::class.java)
    private val sort = AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build()
    private val main = Handler(Looper.getMainLooper()); private val retry = Runnable { update() }
    private val request = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN).setAudioAttributes(sort).setOnAudioFocusChangeListener({ change ->
        if (change == AudioManager.AUDIOFOCUS_GAIN) { focused = true; update() } else if (change != AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK) { focused = false; player?.takeIf { prepared }?.pause() }
    }, main).build()

    private var player: MediaPlayer? = null
    var name: String? = null; private set
    private var prepared = false; private var seeking = false; private var going = false; private var focused = false; private var shown = false
    private var length = 0; private var loops = false
    private var off = 0f; private var frames = 0; private var jumped = 0L
    /** False while a song is being opened, so that the run can wait for it. */
    val ready get() = name == null || prepared

    /** Gets assets/music/[song].ogg ready, at its start. */
    fun open(song: String, loop: Boolean, loudness: Float = .85f) {
        going = false
        if (song == name) { if (prepared) seek(0); return }
        drop(); name = song; loops = loop
        player = MediaPlayer().apply {
            setAudioAttributes(sort); context.assets.openFd("music/$song.ogg").use { setDataSource(it) }
            isLooping = loop; setVolume(loudness, loudness)
            setOnPreparedListener { prepared = true; length = it.duration; update() }
            setOnSeekCompleteListener { seeking = false; update() }
            prepareAsync()
        }
    }

    /** Stops, and waits at [ms] for [go]. */
    fun wait(ms: Float) { going = false; if (prepared) { player?.pause(); seek(place(ms)) } }

    /** Plays. If it isn't at [ms] already it goes there first. */
    fun go(ms: Float) { going = true; if (prepared && !seeking && abs(player!!.currentPosition - place(ms)) > 40) { player!!.pause(); seek(place(ms)) }; jumped = SystemClock.uptimeMillis(); off = 0f; update() }
    fun hold() { going = false; if (prepared) player?.pause() }
    private fun place(ms: Float) = if (loops && length > 0) (ms % length).toInt() else ms.toInt()
    private fun seek(ms: Int) { seeking = true; off = 0f; jumped = SystemClock.uptimeMillis(); player?.seekTo(ms.toLong(), MediaPlayer.SEEK_CLOSEST) }

    private fun update() {
        main.removeCallbacks(retry)
        if (muted || !going || !shown) { if (prepared && player!!.isPlaying) player!!.pause(); return }
        if (!focused && !audio.isMusicActive) focused = audio.requestAudioFocus(request) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
        if (!focused) main.postDelayed(retry, RETRY_MS)
        if (focused && prepared && !seeking && !player!!.isPlaying) player!!.start()
    }

    /** Call it every frame with where the game is. Returns how fast the game should go: 1, or a little off it until the two are together again. */
    fun pace(ms: Float): Float {
        val p = player
        if (p == null || !prepared || seeking || !going || !p.isPlaying) return 1f
        if (++frames % LOOK == 0) {
            var d = p.currentPosition - ms; if (loops && length > 0) { d = (d % length + length) % length; if (d > length / 2) d -= length } else if (ms > length) return 1f
            off += (d - off) * .4f
            if (abs(off) > FAR_MS && SystemClock.uptimeMillis() - jumped > SETTLE_MS) seek(place(ms))
        }
        return if (abs(off) < NEAR_MS || abs(off) > FAR_MS) 1f else 1f + (off / 1500f).coerceIn(-MOST, MOST)
    }

    fun pause() { shown = false; main.removeCallbacks(retry); if (prepared) player?.pause(); audio.abandonAudioFocusRequest(request); focused = false }
    fun resume() { shown = true; update() }
    fun release() { pause(); drop() }
    private fun drop() { player?.release(); player = null; name = null; prepared = false; seeking = false; off = 0f }
}
