package io.github.realmrlogan.swishtail.scene

import android.content.res.AssetManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import io.github.realmrlogan.swishtail.play.Kind

fun AssetManager.picture(path: String): Bitmap = open("art/$path.webp").use(BitmapFactory::decodeStream)

/** The small pictures every run needs. Things to cut are loaded when a picture first uses them. */
class Art(private val assets: AssetManager) {
    val sealOn = assets.picture("ui/seal-on")
    val sealOff = assets.picture("ui/seal-off")
    val trail = assets.picture("ui/trail")
    val splashes = Array(3) { assets.picture("ui/splash-$it") }
    val dab = assets.picture("ui/dab")
    val smudge = Mood.entries.map { assets.picture("ui/smudge-${it.name.lowercase()}") }
    val bigBlot by lazy { assets.picture("things/bigblot") }

    private val outside = arrayOfNulls<Bitmap>(Kind.entries.size)
    private val inside = arrayOfNulls<Bitmap>(Kind.entries.size)

    /** Loads what isn't here yet. Safe to call away from the main thread, before the run that needs it starts. */
    fun need(kinds: Collection<Kind>) {
        for (k in kinds) if (outside[k.ordinal] == null) {
            val name = k.name.lowercase()
            if (k != Kind.BLOT) inside[k.ordinal] = assets.picture("things/$name-inside")
            outside[k.ordinal] = assets.picture(if (k == Kind.BLOT) "things/blot" else "things/$name-outside")
            inside[k.ordinal]?.prepareToDraw(); outside[k.ordinal]?.prepareToDraw()
        }
    }

    fun outside(k: Kind) = outside[k.ordinal]
    fun inside(k: Kind) = inside[k.ordinal]
}

enum class Mood { CALM, HAPPY, WOW, SHY }
