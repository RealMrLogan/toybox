package io.github.realmrlogan.pinchpot.scene

import android.content.res.AssetManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import io.github.realmrlogan.pinchpot.play.BossKind
import io.github.realmrlogan.pinchpot.play.Clay
import io.github.realmrlogan.pinchpot.play.FoeKind
import io.github.realmrlogan.pinchpot.play.Kind

fun AssetManager.picture(path: String): Bitmap = open("art/$path.webp").use(BitmapFactory::decodeStream)

/** Everybody in every pose. Each is modelled a few times over, so that the clay is never quite still. Takes a moment to load, so make it away from the main thread. */
class Art(private val assets: AssetManager) {
    private val byName = HashMap<String, Bitmap>()
    private fun small(path: String) = assets.picture(path).apply { setHasMipMap(true); prepareToDraw() }.also { byName[path] = it }
    private val pieces = Array(Kind.ALL.size) { k -> Array(TAKES.size) { small("folk/${Kind.ALL[k].name.lowercase()}-${TAKES[it]}") } }
    private val worn = Array(Kind.ALL.size) { k -> if (Kind.ALL[k] in WORN) Array(2) { small("folk/${Kind.ALL[k].name.lowercase()}-${if (it == 0) "worn" else "torn"}") } else null }
    private val foes = Array(FoeKind.ALL.size) { k -> Array(STEPS.size) { small("folk/${FoeKind.ALL[k].name.lowercase()}-${STEPS[it]}") } }
    val tubs = Array(4) { small("folk/tub-${Clay.entries[it].name.lowercase()}") }
    val pins = Array(3) { small("folk/pin-$it") }
    val lump = small("folk/lump"); val pellet = small("folk/pellet"); val lob = small("folk/lob"); val mallet = small("folk/mallet"); val scraper = small("folk/scraper")
    val goo = small("folk/goo"); val splat = small("folk/splat"); val crumbs = small("folk/crumbs"); val heart = small("folk/heart"); val star = small("folk/star")
    val shadow = small("flat/shadow"); val hot = small("flat/hot"); val mark = small("flat/mark"); val glow = small("flat/glow"); val gust = small("flat/gust")

    init { for (b in BossKind.entries) small("folk/${face(b)}") } // for the cards
    /** For the cards: loading a picture while a card opens makes the screen wait. */
    fun named(name: String) = byName["folk/$name"]

    fun piece(k: Kind, take: Int) = pieces[k.ordinal][take]
    /** Bitten into: once or twice. */
    fun worn(k: Kind, much: Int) = worn[k.ordinal]?.get(much - 1)
    fun foe(k: FoeKind, step: Int) = foes[k.ordinal][step]

    /** Only the boss that is wanted is kept: they are big. */
    @Volatile var boss: Array<Bitmap>? = null; private set
    private var whose: BossKind? = null
    fun loadBoss(k: BossKind?) { if (k == whose && boss != null || k == null) return; whose = k; boss = Array(MOODS.size) { if (it == 0) named(face(k))!! else assets.picture("folk/boss-${k.name.lowercase()}-${MOODS[it]}").apply { setHasMipMap(true); prepareToDraw() } } }

    companion object {
        fun face(b: BossKind) = "boss-${b.name.lowercase()}-0"
        const val BLINK = 2; const val READY = 3; const val DOES = 4
        const val BITE = 4
        private val TAKES = arrayOf("0", "1", "blink", "a", "b"); private val STEPS = arrayOf("w0", "w1", "w2", "w3", "b0", "b1"); private val MOODS = arrayOf("0", "1", "a", "b")
        private val WORN = setOf(Kind.SLAB, Kind.CASTLE, Kind.THUMPER)
    }
}
