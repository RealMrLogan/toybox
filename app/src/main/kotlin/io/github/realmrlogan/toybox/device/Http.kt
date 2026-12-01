package io.github.realmrlogan.toybox.device

import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

private fun get(url: String): HttpURLConnection {
    val c = URL(url).openConnection() as HttpURLConnection
    c.connectTimeout = 15_000
    c.readTimeout = 30_000
    if (c.responseCode != HttpURLConnection.HTTP_OK) {
        c.disconnect()
        throw IOException("HTTP ${c.responseCode} for $url")
    }
    return c
}

/** Reads a small text resource, refusing anything over [maxBytes]. */
fun fetchText(url: String, maxBytes: Int = 2 shl 20): String {
    val c = get(url)
    try {
        val bytes = c.inputStream.use { input ->
            val out = ByteArrayOutputStream()
            val buf = ByteArray(8192)
            while (out.size() <= maxBytes) {
                val n = input.read(buf)
                if (n < 0) break
                out.write(buf, 0, n)
            }
            out.toByteArray()
        }
        if (bytes.size > maxBytes) throw IOException("$url is over $maxBytes bytes")
        return bytes.toString(Charsets.UTF_8)
    } finally {
        c.disconnect()
    }
}

/**
 * Downloads [url] to [dest], replacing it only when the whole file arrived.
 * With [sha256] set, the bytes must hash to it and be exactly [maxBytes] long; otherwise [maxBytes] is a cap.
 */
fun download(url: String, dest: File, maxBytes: Long, sha256: String? = null, onProgress: (Long) -> Unit = {}) {
    val tmp = File(dest.parentFile, dest.name + ".part")
    val digest = MessageDigest.getInstance("SHA-256")
    val c = get(url)
    try {
        var total = 0L
        c.inputStream.use { input ->
            tmp.outputStream().use { out ->
                val buf = ByteArray(64 shl 10)
                while (true) {
                    val n = input.read(buf)
                    if (n < 0) break
                    total += n
                    if (total > maxBytes) throw IOException("$url is over $maxBytes bytes")
                    digest.update(buf, 0, n)
                    out.write(buf, 0, n)
                    onProgress(total)
                }
            }
        }
        if (sha256 != null) {
            if (total != maxBytes) throw IOException("$url: got $total bytes, expected $maxBytes")
            val got = digest.digest().joinToString("") { "%02x".format(it) }
            if (got != sha256) throw IOException("$url: checksum mismatch")
        }
        if (!tmp.renameTo(dest)) throw IOException("could not save $dest")
    } finally {
        c.disconnect()
        tmp.delete()
    }
}

fun sha256Hex(text: String): String =
    MessageDigest.getInstance("SHA-256").digest(text.toByteArray()).joinToString("") { "%02x".format(it) }

/** Writes [text] to [file] through a temp file so a crash never leaves half a file. */
fun writeAtomically(file: File, text: String) {
    val tmp = File(file.parentFile, file.name + ".tmp")
    tmp.writeText(text)
    if (!tmp.renameTo(file)) {
        tmp.delete()
        throw IOException("could not save $file")
    }
}
