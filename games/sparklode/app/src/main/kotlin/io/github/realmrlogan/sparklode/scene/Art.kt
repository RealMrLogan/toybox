package io.github.realmrlogan.sparklode.scene

import android.content.res.AssetManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Rect
import io.github.realmrlogan.sparklode.play.Cut
import io.github.realmrlogan.sparklode.play.Gem
import io.github.realmrlogan.sparklode.play.Treasure

/** Pictures of a stone in one turn. */
const val TURNS = 24
private const val STONE = 144
private const val WALL = 160

fun AssetManager.picture(path: String, smaller: Int = 1): Bitmap = open("art/$path.webp").use { BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = smaller })!! }

/** The small pictures on assets/art/wall.webp, eight to a row, in the order of tools/make_art.py. */
enum class Bit { ROCK1, ROCK2, ROCK3, NUGGET, EMBER, GEODE, PRISM, ICE1, ICE2, CART, BEAM, FLARE, HALO, RING, SHARD, STAR, DUST, PICK, GLEAM, EARTH1, EARTH2, RAY;

    val from = Rect(ordinal % 8 * WALL, ordinal / 8 * WALL, (ordinal % 8 + 1) * WALL, (ordinal / 8 + 1) * WALL)
}

/** How Mudge looks. Same names as in tools/art/things.py. */
enum class Mood { IDLE, BLINK, CHEER, WOW, SAD, SLEEP, DIG }

/** Every small picture of the game. Takes a moment to load, so make it away from the main thread. */
class Art(private val assets: AssetManager) {
    private fun small(path: String) = assets.picture(path).apply { setHasMipMap(true); prepareToDraw() }
    val wall = small("wall")
    private val moods = Array(Mood.entries.size) { small("mudge/${Mood.entries[it].name.lowercase()}") }
    /** All seven stones in one cut, a row each, turning from left to right. */
    @Volatile var stones = small("stones/brilliant"); private set
    private var cut = Cut.BRILLIANT

    fun mudge(m: Mood) = moods[m.ordinal]
    fun use(c: Cut) { if (c != cut) { stones = small("stones/${c.name.lowercase()}"); cut = c } }
    fun treasure(t: Treasure) = small("treasures/${t.name.lowercase()}")

    companion object {
        private val STONES = Array(Gem.ALL.size * TURNS) { val x = it % TURNS * STONE; val y = it / TURNS * STONE; Rect(x, y, x + STONE, y + STONE) }
        /** Where stone [kind] is in [stones], after [turn] of its 24 steps. */
        fun stone(kind: Int, turn: Int = 0) = STONES[kind * TURNS + turn]
    }
}
