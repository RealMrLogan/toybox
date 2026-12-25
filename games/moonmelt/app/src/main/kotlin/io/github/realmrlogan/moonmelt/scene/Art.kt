package io.github.realmrlogan.moonmelt.scene

import android.content.res.AssetManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import io.github.realmrlogan.moonmelt.play.Glim

/** How an animal feels. Same names as in tools/art/faces.py. */
enum class Mood { CALM, BLINK, HAPPY, WORRIED }

/** Each animal's picture is this much wider than the animal, all round. */
const val ROOM = 1.04f

fun AssetManager.picture(path: String): Bitmap = open("art/$path.webp").use(BitmapFactory::decodeStream)

/** Every small picture. Takes a moment to load, so make it away from the main thread. */
class Art(assets: AssetManager) {
    private fun small(assets: AssetManager, path: String) = assets.picture(path).apply { setHasMipMap(true); prepareToDraw() }
    private val animals = Array(Glim.ALL.size * Mood.entries.size) { small(assets, "glims/${name(Glim.ALL[it / 4])}-${Mood.entries[it % 4].name.lowercase()}") }
    private val marbles = Array(Glim.ALL.size) { small(assets, "glims/${name(Glim.ALL[it])}-marble") }
    val soot = small(assets, "glims/soot")
    val prism = small(assets, "glims/prism")
    val frost = small(assets, "glims/frost")
    val halo = small(assets, "glims/halo")
    /** The light round a marble, which is half as wide. */
    val aura = small(assets, "glims/aura")
    val gear = small(assets, "glims/gear")
    val peg = small(assets, "glims/peg")
    val wing = small(assets, "luna/wing")
    val luna = small(assets, "luna/body")

    fun animal(g: Glim, m: Mood) = animals[g.ordinal * 4 + m.ordinal]
    fun marble(g: Glim) = marbles[g.ordinal]

    private fun name(g: Glim) = g.name.lowercase()
}
