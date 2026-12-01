package io.github.realmrlogan.toybox.device

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import io.github.realmrlogan.toybox.store.Artwork
import java.io.File

/** Icons and screenshots, kept in app storage (not the cache dir) so they show offline. */
class ImageCache(private val dir: File) : Artwork {
    init { dir.mkdirs() }

    /** Decoded images, so redrawing a screen doesn't flicker or decode again. */
    private val memory = object : LruCache<String, Bitmap>(16 shl 20) {
        override fun sizeOf(key: String, value: Bitmap) = value.byteCount
    }

    /** An already-decoded image, safe to call on the main thread. */
    fun inMemory(url: String, maxWidthPx: Int): Bitmap? = memory.get("$maxWidthPx@$url")

    private fun fileFor(url: String) = File(dir, sha256Hex(url))

    fun has(url: String) = fileFor(url).exists()

    /** Decodes the cached image scaled down to about [maxWidthPx], or null if it isn't cached. */
    fun load(url: String, maxWidthPx: Int): Bitmap? {
        memory.get("$maxWidthPx@$url")?.let { return it }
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
        dir.listFiles()?.filter { it.name !in keep }?.forEach { it.delete() }
    }
}
