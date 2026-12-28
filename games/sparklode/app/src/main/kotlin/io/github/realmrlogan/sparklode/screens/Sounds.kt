package io.github.realmrlogan.sparklode.screens

import android.content.res.AssetManager
import io.github.realmrlogan.gamekit.gameSounds
import io.github.realmrlogan.gamekit.load
import io.github.realmrlogan.sparklode.play.Event
import io.github.realmrlogan.sparklode.play.PRISM
import io.github.realmrlogan.sparklode.play.Place
import io.github.realmrlogan.sparklode.play.Power
import io.github.realmrlogan.sparklode.play.Run
import io.github.realmrlogan.sparklode.play.What
import kotlin.math.min
import kotlin.math.pow

/** Plays the game's sounds. Nothing depends on hearing them: each has a match on the screen. */
class Sounds(assets: AssetManager) {
    var muted = false
    private val pool = gameSounds(streams = 10)
    private fun load(assets: AssetManager, name: String) = pool.load(assets, name)
    private val tap = load(assets, "tap"); private val star = load(assets, "star"); private val swap = load(assets, "swap"); private val nope = load(assets, "nope"); private val match = load(assets, "match"); private val made = load(assets, "made")
    private val beam = load(assets, "beam"); private val burst = load(assets, "burst"); private val prism = load(assets, "prism"); private val crack = load(assets, "crack"); private val dig = load(assets, "dig"); private val chip = load(assets, "chip"); private val broken = load(assets, "break")
    private val douse = load(assets, "douse"); private val spread = load(assets, "spread"); private val land = load(assets, "land"); private val geode = load(assets, "geode"); private val treasure = load(assets, "treasure"); private val loot = load(assets, "loot"); private val shuffle = load(assets, "shuffle")
    private val charged = load(assets, "charged"); private val thump = load(assets, "thump"); private val deeper = load(assets, "deeper"); private val cash = load(assets, "cash"); private val goal = load(assets, "goal"); private val over = load(assets, "over")

    /** Seconds until each kind may sound again, or a wall coming down would rattle. */
    private val quiet = FloatArray(What.entries.size)
    private var cashed = 0

    fun step(dt: Float) { for (i in quiet.indices) quiet[i] -= dt }
    fun begin() { cashed = 0 }

    fun play(e: Event, run: Run) {
        val i = e.what.ordinal; if (quiet[i] > 0f) return
        quiet[i] = when (e.what) { What.LAND -> 0.07f; What.POP -> 0f; What.MATCH -> 0.03f; else -> 0.05f }
        val key = KEYS[run.level.place.ordinal]
        when (e.what) {
            What.NOPE -> play(nope); What.SWAP -> play(swap)
            // A match rings in the key of the music, and climbs with every fall in a row.
            What.MATCH -> play(match, 0.9f, note(run.combo - 1 + (if (e.n > 3) 1 else 0), key))
            What.MADE -> if (run.won) play(cash, 0.8f, note(cashed++ / 2, key)) else play(made, 1f, note(0, key))
            What.FIRE -> if (e.kind == PRISM) play(prism, 1f, note(0, key)) else if (e.power == Power.BURST) play(burst, if (e.n == 2) 1f else 0.85f, if (e.n == 2) 0.8f else 1f) else play(beam, 0.8f, note(0, key))
            What.CRACK -> play(crack); What.DIG -> play(dig, 0.8f, 0.9f + 0.05f * (e.cell % 5)); What.CHIP -> play(chip); What.BREAK -> play(broken, 0.9f, 0.9f + 0.05f * (e.cell % 5)); What.DOUSE -> play(douse); What.SPREAD -> play(spread)
            What.LAND -> play(land, min(1f, e.n / 16f), 0.9f + 0.06f * (e.cell % 4))
            What.GEODE -> play(geode, 1f, note(0, key)); What.TREASURE -> play(treasure, 1f, note(0, key)); What.LOOT -> play(loot); What.SHUFFLE -> play(shuffle); What.CHARGED -> play(charged); What.THUMP -> play(thump); What.DEEPER -> play(deeper)
            What.GOAL -> play(goal, 1f, note(0, key)); What.OVER -> if (e.n == 0) play(over, 1f, note(0, key))
            What.POP, What.FINALE -> Unit
        }
    }

    /** Steps of a scale of five in a piece's [key]. The sounds are recorded in C. */
    private fun note(step: Int, key: Int): Float { val k = step.coerceIn(0, 10); return 2f.pow((key + FIVE[k % 5] + 12 * (k / 5)) / 12f).coerceIn(0.5f, 2f) }

    fun star(n: Int) = play(star, 1f, 1f + n * 0.12f)
    fun tap() = play(tap, 0.8f)

    private fun play(sound: Int, volume: Float = 1f, rate: Float = 1f) { if (!muted) pool.play(sound, volume, volume, 1, 0, rate) }

    fun pause() = pool.autoPause()
    fun resume() = pool.autoResume()
    fun release() = pool.release()

    private companion object {
        val FIVE = intArrayOf(0, 2, 4, 7, 9)
        /** What each place's music is in, as half steps from C: see tools/make_music.py. Minor pieces take the major that shares their notes. */
        val KEYS = IntArray(Place.entries.size) { when (Place.entries[it]) { Place.LANTERNS -> 0; Place.BONES -> -5; Place.FROST -> 2; Place.LODESTONE -> -2; Place.EMBERS -> -2; Place.HEART -> 4 } }
    }
}
