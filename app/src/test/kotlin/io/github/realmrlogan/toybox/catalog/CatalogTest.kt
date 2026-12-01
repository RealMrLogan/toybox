package io.github.realmrlogan.toybox.catalog

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CatalogTest {
    private val url = "https://example.org/store/index.json"
    private val sha = "a".repeat(64)

    private fun app(extra: String = "", pkg: String = "io.example.game") = """
        {"packageName":"$pkg","name":"Game","versionCode":3,"versionName":"1.2",
         "apk":"apps/$pkg/game-3.apk","sha256":"$sha","size":10,"added":"2026-11-30",
         "icon":"apps/$pkg/icon.png","screenshots":["apps/$pkg/screenshots/1.png"]$extra}
    """

    private fun index(vararg apps: String) = """{"format":1,"apps":[${apps.joinToString(",")}]}"""

    @Test fun `parses an entry and resolves urls next to the index`() {
        val game = parseCatalog(index(app()), url).apps.single()
        assertEquals("io.example.game", game.packageName)
        assertEquals(3L, game.versionCode)
        assertEquals("https://example.org/store/apps/io.example.game/game-3.apk", game.apkUrl)
        assertEquals("https://example.org/store/apps/io.example.game/icon.png", game.iconUrl)
        assertEquals(listOf("https://example.org/store/apps/io.example.game/screenshots/1.png"), game.screenshotUrls)
        assertEquals("", game.summary)
    }

    @Test fun `null icon is allowed`() {
        val json = index(app().replace("\"icon\":\"apps/io.example.game/icon.png\"", "\"icon\":null"))
        assertNull(parseCatalog(json, url).apps.single().iconUrl)
    }

    @Test(expected = CatalogFormatException::class) fun `rejects unknown format`() {
        parseCatalog("""{"format":2,"apps":[]}""", url)
    }

    @Test(expected = CatalogFormatException::class) fun `rejects malformed json`() {
        parseCatalog("{", url)
    }

    @Test(expected = CatalogFormatException::class) fun `rejects a bad hash`() {
        parseCatalog(index(app().replace(sha, "XYZ")), url)
    }

    @Test(expected = CatalogFormatException::class) fun `rejects a path-like package name`() {
        parseCatalog(index(app(pkg = "../evil")), url)
    }

    @Test(expected = CatalogFormatException::class) fun `rejects non-http urls`() {
        parseCatalog(index(app().replace("\"apps/io.example.game/game-3.apk\"", "\"file:///sdcard/x.apk\"")), url)
    }

    @Test(expected = CatalogFormatException::class) fun `rejects duplicate packages`() {
        parseCatalog(index(app(), app()), url)
    }
}
