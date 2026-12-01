package io.github.realmrlogan.toybox.catalog

import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import java.net.URI

/** One game the store offers. URLs are absolute, resolved against the index's own URL. */
data class CatalogApp(
    val packageName: String,
    val name: String,
    val versionCode: Long,
    val versionName: String,
    val summary: String,
    val description: String,
    val iconUrl: String?,
    val screenshotUrls: List<String>,
    val apkUrl: String,
    val sha256: String,
    val size: Long,
    val added: String,
)

data class Catalog(val apps: List<CatalogApp>)

class CatalogFormatException(message: String, cause: Throwable? = null) : Exception(message, cause)

private val PACKAGE = Regex("^[a-zA-Z][a-zA-Z0-9_]*(\\.[a-zA-Z][a-zA-Z0-9_]*)+$")
private val SHA256 = Regex("^[0-9a-f]{64}$")
private val DATE = Regex("^\\d{4}-\\d{2}-\\d{2}$")

/**
 * Parses index.json fetched from [indexUrl]. This is a trust boundary: anything malformed throws,
 * so a broken catalog never replaces a good cached one. A bad single entry also rejects the whole
 * file; the publish tool should never produce one.
 */
fun parseCatalog(json: String, indexUrl: String): Catalog {
    try {
        val root = JSONObject(json)
        val format = root.getInt("format")
        if (format != 1) throw CatalogFormatException("unsupported catalog format $format")
        val base = URI(indexUrl)
        val apps = root.getJSONArray("apps")
        val parsed = (0 until apps.length()).map { parseApp(apps.getJSONObject(it), base) }
        val dupes = parsed.groupBy { it.packageName }.filterValues { it.size > 1 }.keys
        if (dupes.isNotEmpty()) throw CatalogFormatException("duplicate packages: $dupes")
        return Catalog(parsed)
    } catch (e: JSONException) {
        throw CatalogFormatException("bad catalog json: ${e.message}", e)
    } catch (e: IllegalArgumentException) {
        throw CatalogFormatException("bad catalog url: ${e.message}", e)
    }
}

private fun parseApp(o: JSONObject, base: URI): CatalogApp {
    val pkg = o.getString("packageName")
    if (!PACKAGE.matches(pkg)) throw CatalogFormatException("bad packageName '$pkg'")
    val sha = o.getString("sha256")
    if (!SHA256.matches(sha)) throw CatalogFormatException("bad sha256 for $pkg")
    val versionCode = o.getLong("versionCode")
    val size = o.getLong("size")
    if (versionCode < 1 || size < 1) throw CatalogFormatException("bad versionCode/size for $pkg")
    val added = o.getString("added")
    if (!DATE.matches(added)) throw CatalogFormatException("bad added date for $pkg")
    return CatalogApp(
        packageName = pkg,
        name = o.getString("name").ifBlank { throw CatalogFormatException("blank name for $pkg") },
        versionCode = versionCode,
        versionName = o.optString("versionName", ""),
        summary = o.optString("summary", ""),
        description = o.optString("description", ""),
        iconUrl = if (o.isNull("icon")) null else resolve(base, o.getString("icon")),
        screenshotUrls = o.optJSONArray("screenshots").strings().map { resolve(base, it) },
        apkUrl = resolve(base, o.getString("apk")),
        sha256 = sha,
        size = size,
        added = added,
    )
}

private fun JSONArray?.strings(): List<String> = if (this == null) emptyList() else (0 until length()).map { getString(it) }

/** Relative paths resolve next to the index; only http(s) results are allowed. */
private fun resolve(base: URI, ref: String): String {
    val uri = base.resolve(ref)
    if (uri.scheme != "https" && uri.scheme != "http") throw CatalogFormatException("bad url scheme in '$ref'")
    return uri.toString()
}
