package io.github.realmrlogan.sandyclaws

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool

enum class Sound(val file: Int) {
    FLING(R.raw.fling), POWER(R.raw.power), THUD(R.raw.thud), SAND(R.raw.sand), WOOD(R.raw.wood), GLASS(R.raw.glass),
    SPLASH(R.raw.splash), POP(R.raw.pop), STAR(R.raw.star), WIN(R.raw.win), AGAIN(R.raw.again),
}

/** Short effects. Never needed to play: everything they say is also on screen. */
class Sounds(context: Context, var muted: Boolean) {
    private val pool = SoundPool.Builder().setMaxStreams(6).setAudioAttributes(
        AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build()
    ).build()
    private val ids = Sound.entries.associateWith { pool.load(context, it.file, 1) }
    private val lastNs = LongArray(Sound.entries.size)

    /** Plays [sound] at [volume] 0..1. The same sound twice at once is just louder, so repeats within 50 ms are dropped. */
    fun play(sound: Sound, volume: Float = 1f) {
        if (muted) return
        val now = System.nanoTime()
        if (now - lastNs[sound.ordinal] < 50_000_000) return
        lastNs[sound.ordinal] = now
        pool.play(ids.getValue(sound), volume, volume, 0, 0, 1f)
    }

    fun release() = pool.release()
}
