package io.github.realmrlogan.toybox.device

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Handler
import android.os.Looper
import android.util.LruCache
import io.github.realmrlogan.toybox.store.Artwork
import java.io.File
import java.util.concurrent.Executors

/** Icons and screenshots, kept in app storage (not the cache dir) so they show offline. */
class ImageCache(private val dir: File) : Artwork {
    init { dir.mkdirs() }

    /** Decodes for screens. Its own thread, so pictures already on the device never wait for the network. */
    val decoding = Executors.newSingleThreadExecutor()
    private val fetching = Executors.newSingleThreadExecutor()
    private val main = Handler(Looper.getMainLooper())

    /** Decoded images, so redrawing a screen doesn't flicker or decode again. */
    private val memory = object : LruCache<String, Bitmap>(32 shl 20) {
        override fun sizeOf(key: String, value: Bitmap) = value.byteCount
    }

    /** An already-decoded image, safe to call on the main thread. */
    fun inMemory(url: String, maxWidthPx: Int): Bitmap? = memory.get("$maxWidthPx@$url")

    private fun fileFor(url: String) = File(dir, sha256Hex(url))

    /**
     * Gives [onLoaded] the image on the main thread: straight away if it's decoded already, else once it is.
     * With [fetch], an image that isn't on the device is downloaded first. Null when there is none to show.
     */
    fun show(url: String, maxWidthPx: Int, fetch: Boolean = false, onLoaded: (Bitmap?) -> Unit) {
        inMemory(url, maxWidthPx)?.let { return onLoaded(it) }
        decoding.execute {
            val bitmap = load(url, maxWidthPx)
            if (bitmap != null || !fetch) main.post { onLoaded(bitmap) }
            else fetching.execute {
                runCatching { fetch(url) }
                val fetched = load(url, maxWidthPx)
                main.post { onLoaded(fetched) }
            }
        }
    }

    /** Decodes the cached image scaled down to about [maxWidthPx], or null if it isn't cached. */
    private fun load(url: String, maxWidthPx: Int): Bitmap? {
        inMemory(url, maxWidthPx)?.let { return it }
        val f = fileFor(url)
        if (!f.exists()) return null
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(f.path, bounds)
        var sample = 1
        while (bounds.outWidth / (sample * 2) >= maxWidthPx) sample *= 2
        val bitmap = BitmapFactory.decodeFile(f.path, BitmapFactory.Options().apply { inSampleSize = sample }) ?: return null
        memory.put("$maxWidthPx@$url", bitmap)
        return bitmap
    }

    /** Downloads [url] if missing; a file that isn't an image is thrown away. Network errors propagate. */
    override fun fetch(url: String) {
        val f = fileFor(url)
        if (f.exists()) return
        download(url, f, maxBytes = 8L shl 20)
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(f.path, bounds)
        if (bounds.outWidth <= 0) f.delete()
    }

    /** Deletes images no longer referenced by the catalog. */
    override fun keepOnly(urls: Collection<String>) {
        val keep = urls.map { sha256Hex(it) }.toSet()
        dir.listFiles()?.filter { it.name !in keep && it.extension != "part" }?.forEach { it.delete() }
    }
}
