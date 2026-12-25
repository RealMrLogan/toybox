package io.github.realmrlogan.dangledusk.scene

import android.content.res.AssetManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import io.github.realmrlogan.dangledusk.play.Act
import io.github.realmrlogan.dangledusk.play.BossKind
import io.github.realmrlogan.dangledusk.play.Friend

fun AssetManager.picture(path: String): Bitmap = open("art/$path.webp").use(BitmapFactory::decodeStream)
val Enum<*>.file get() = name.lowercase()

/** A picture that knows how big it is in units, and which point of it goes where it's put. As in tools/art: x0 and y0 are the left and the top of its sheet, with y down. */
class Sprite(assets: AssetManager, path: String, val x0: Float, val y0: Float, px: Float = 120f) {
    val bitmap = assets.picture(path).apply { setHasMipMap(true); prepareToDraw() }
    val wide = bitmap.width / px; val tall = bitmap.height / px
}

/** A friend is four sheets on top of each other, which turn on the pins that hold them together. */
class FriendArt(assets: AssetManager, val friend: Friend) {
    private fun part(assets: AssetManager, name: String) = Sprite(assets, "friend/${friend.file}-$name", -2.35f, -1.55f)
    val body = part(assets, "body"); val tail = part(assets, "tail"); val head = part(assets, "head"); val jaw = part(assets, "jaw")
    companion object { const val NECK_X = -0.72f; const val NECK_Y = 0.22f; const val JAW_X = -0.52f; const val JAW_Y = 0.06f; const val TAIL_X = -1.5f; const val TAIL_Y = 0.95f }
}

/** The pictures that every scene needs. Takes a moment to load, so make it away from the main thread. */
class Art(a: AssetManager) {
    val spark = Sprite(a, "thing/spark", -0.5f, -0.5f, 180f); val glow = a.picture("thing/glow").apply { prepareToDraw() }
    val firefly = Sprite(a, "thing/firefly", -0.45f, -0.45f, 140f)
    val pin = Sprite(a, "thing/pin", -0.42f, -0.42f, 150f); val runner = Sprite(a, "thing/runner", -0.55f, -0.42f, 140f); val reel = Sprite(a, "thing/reel", -0.75f, -0.75f); val spool = Sprite(a, "thing/spool", -0.55f, -0.55f, 130f)
    val board = Array(2) { Sprite(a, if (it == 0) "thing/board" else "thing/board-deep", -3.2f, -0.24f) }; val drum = Array(2) { Sprite(a, if (it == 0) "thing/drum" else "thing/drum-deep", -3.2f, -0.3f) }; val hub = Sprite(a, "thing/hub", -0.42f, -0.42f, 140f)
    val jelly = Array(2) { Sprite(a, "thing/jelly-$it", -0.95f, -0.95f, 130f) }; val fan = Sprite(a, "thing/fan", -0.75f, -0.75f, 140f); val door = Array(2) { Sprite(a, if (it == 0) "thing/door-a" else "thing/door-b", -0.5f, -1.05f) }
    val moth = Array(2) { Sprite(a, "thing/moth-$it", -0.75f, -0.65f, 130f) }; val bag = Sprite(a, "thing/bag", -0.6f, -0.8f, 130f); val lamp = Sprite(a, "thing/lamp", -0.75f, -0.8f, 140f)
    val perch = Sprite(a, "thing/perch", -1.6f, -0.1f); val hand = Sprite(a, "thing/hand", -0.1f, -0.15f, 130f); val scrap = a.picture("thing/scrap")
    val valance = a.picture("frame/valance"); val curtain = a.picture("frame/curtain"); val floor = a.picture("frame/floor")
}

/** What one scene needs: the cloth of its act, its boss, and who is waiting. */
class SceneArt(a: AssetManager, val act: Act, val boss: BossKind?, val friend: FriendArt) {
    val cloth = a.picture("place/${act.file}-cloth").apply { setHasAlpha(false); prepareToDraw() }
    val far = a.picture("place/${act.file}-far").apply { prepareToDraw() }; val near = a.picture("place/${act.file}-near").apply { prepareToDraw() }
    private val prickly = when (act) { Act.LANTERNS, Act.BAMBOO, Act.STORM -> "bramble"; Act.SEA -> "urchin"; Act.DUNES -> "burr"; Act.CLOCK -> "cog" }
    val thorn = Array(2) { Sprite(a, "thorn/$prickly" + if (it == 0) "" else "-deep", -1f, -1f, 130f) }
    val bosses = if (boss == null) emptyArray() else Array(2) { Sprite(a, "boss/${boss.file}-$it", -2.05f, -1.8f) }
    val parasol = if (boss == BossKind.JACKAL || boss == BossKind.SNUFFER) Sprite(a, "boss/parasol", -1.75f, -1f) else null
    val folded = if (parasol != null) Sprite(a, "boss/folded", -0.4f, -1f) else null
    val window = if (boss == BossKind.CUCKOO || boss == BossKind.SNUFFER) Sprite(a, "boss/window", -1.35f, -1.75f) else null
}
