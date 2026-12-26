package io.github.realmrlogan.parlantern.scene

import android.content.res.AssetManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import android.graphics.Shader
import android.os.Handler
import android.os.Looper
import android.util.LruCache
import io.github.realmrlogan.parlantern.Palette
import io.github.realmrlogan.parlantern.play.Stock
import io.github.realmrlogan.parlantern.play.Ware
import java.util.concurrent.Executors

/** The regulars, in the order they are saved. */
enum class Folk(val title: String) { FOX("Rena"), OWL("Ugo"), HEDGEHOG("Pico"), HERON("Alma"), CAT("Mika"), BEAR("Bruno"), RABBIT("Nina"), BADGER("Greta"), GOAT("Tobi"), TORTOISE("Selma"), RACCOON("Rocco"), OTTER("Luna") }
enum class Face { CALM, GLAD, PUZZLED }
val Enum<*>.file get() = name.lowercase()

/** The pictures. Reading one takes a moment, so [behind] does it away from the main thread; once read, it is kept while there's room. */
class Art(private val assets: AssetManager, private val stock: Stock) {
    private val loader = Executors.newSingleThreadExecutor()
    private val main = Handler(Looper.getMainLooper())
    private val kept = object : LruCache<String, Bitmap>(36 shl 20) { override fun sizeOf(key: String, b: Bitmap) = b.allocationByteCount }

    /** Does [work] on the loading thread, and [then] what comes after on the main one. */
    fun <T> behind(work: () -> T, then: (T) -> Unit) { if (!loader.isShutdown) loader.execute { val x = work(); main.post { then(x) } } }
    fun release() { loader.shutdownNow() }

    private fun read(path: String): Bitmap = assets.open("art/$path.webp").use { BitmapFactory.decodeStream(it)!! }
    fun picture(path: String): Bitmap = kept[path] ?: read(path).also { it.setHasMipMap(true); it.prepareToDraw(); kept.put(path, it) }
    /** Too big to keep. */
    fun poster(town: String): Bitmap = read("town/$town").also { it.setHasAlpha(false); it.prepareToDraw() }

    /** A good in its colour: the white print dyed, with the fixed inks over it. */
    fun ware(w: Ware): Bitmap {
        val good = stock.goods[w.good]!!; val dye = Palette.of(good, w.paint); val key = "${w.good} $dye"
        return kept[key] ?: read("goods/${w.good}-f").let { fixed ->
            val b = Bitmap.createBitmap(fixed.width, fixed.height, Bitmap.Config.ARGB_8888); val c = Canvas(b)
            c.drawBitmap(read("goods/${w.good}-t"), 0f, 0f, Paint().apply { colorFilter = PorterDuffColorFilter(dye, PorterDuff.Mode.MULTIPLY) }); c.drawBitmap(fixed, 0f, 0f, null)
            b.setHasMipMap(true); b.prepareToDraw(); kept.put(key, b); b
        }
    }
    fun folk(who: Folk, face: Face) = picture("folk/${who.file}-${face.file}")

    /** Somebody's head in a round frame, for the map. */
    fun badge(of: Bitmap, colour: Int): Bitmap {
        val n = 160; val b = Bitmap.createBitmap(n, n, Bitmap.Config.ARGB_8888); val c = Canvas(b); val p = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        p.color = Palette.INK; c.drawCircle(80f, 80f, 79f, p); p.color = colour; c.drawCircle(80f, 80f, 72f, p)
        p.shader = BitmapShader(of, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP).apply { setLocalMatrix(Matrix().apply { setScale(0.42f, 0.42f); postTranslate(80f - of.width * 0.21f, 4f) }) }
        c.drawCircle(80f, 80f, 72f, p); b.setHasMipMap(true); b.prepareToDraw(); return b
    }

    /** What stands for a word: the good, the colour, the number, the building. Null when only words will do. */
    fun ofWord(word: String): Bitmap? = when {
        word.startsWith("p.") -> picture("place/${word.drop(2)}")
        word.startsWith("sky.") -> picture("sky/${word.drop(4)}")
        word == "go.fountain" -> picture("place/fountain")
        '.' in word -> null
        else -> ware(Ware(word, null))
    }
}
