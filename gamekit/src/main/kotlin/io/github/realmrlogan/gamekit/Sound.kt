package io.github.realmrlogan.gamekit

import android.content.res.AssetManager
import android.media.AudioAttributes
import android.media.SoundPool

/** A pool for short effects, playing up to [streams] at once. */
fun gameSounds(streams: Int = 6): SoundPool = SoundPool.Builder().setMaxStreams(streams).setAudioAttributes(
    AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build()
).build()

/** Loads assets/sounds/[name].wav. */
fun SoundPool.load(assets: AssetManager, name: String): Int = assets.openFd("sounds/$name.wav").use { load(it, 1) }
