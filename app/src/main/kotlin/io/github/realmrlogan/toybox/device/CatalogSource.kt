package io.github.realmrlogan.toybox.device

import io.github.realmrlogan.toybox.catalog.Catalog
import io.github.realmrlogan.toybox.catalog.parseCatalog
import io.github.realmrlogan.toybox.store.CatalogFeed
import java.io.File

/** The catalog from [url], with the last good copy kept on disk so the store works offline. */
class CatalogSource(private val url: String, dir: File) : CatalogFeed {
    private val file = File(dir, "catalog.json")

    /** The last catalog that downloaded and parsed, or null before the first one. */
    override fun cached(): Catalog? =
        if (!file.exists()) null else runCatching { parseCatalog(file.readText(), url) }.getOrNull()

    /** Downloads a fresh catalog; throws when offline or when the file is bad, leaving the cache alone. */
    override fun refresh(): Catalog {
        val text = fetchText(url)
        val catalog = parseCatalog(text, url)
        writeAtomically(file, text)
        return catalog
    }
}
