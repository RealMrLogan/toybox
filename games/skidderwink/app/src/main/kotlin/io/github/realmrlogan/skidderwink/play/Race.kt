package io.github.realmrlogan.skidderwink.play

import kotlin.math.abs
import kotlin.math.sin

const val COUNT_S = 2.7f            // three lights
private const val TRAIN_SPEED = 11f
const val TRAIN_LONG = 9.5f
const val RAILS_LONG = 34f          // how far each way from the middle the train goes before it turns up on the other side
private const val PAW_EVERY = 4.6f
private const val PAW_DOWN = 0.75f
const val WARN_S = 1.3f

/** Something that happened to [car], or to nobody. */
class News(val what: Happening, val car: Int)

/** One race. The first [people] cars are steered by [hold], and the others by themselves. [skill] is how much of the limit rivals dare. */
class Race(val track: Track, val people: Int = 1, private val skill: Float = 0.8f, private val seed: Int = 1) {
    val cars: List<Car> = seats(track.lanes, people).mapIndexed { i, lane -> Car(track, i, lane) }
    private val rivals = cars.drop(people).mapIndexed { i, c -> Rival(c, skill - 0.022f * i, seed * 7 + i) }
    /** Counts down to 0 before the start, and up from there. */
    var time = -COUNT_S; private set
    val running get() = time >= 0f
    /** What happened since somebody last looked. Whoever reads it empties it. */
    val news = ArrayList<News>()
    var finished = 0; private set
    /** Everybody who plays has finished, or the last one has had long enough. */
    val over: Boolean get() {
        var left = 0; var first = Float.MAX_VALUE
        for (i in 0 until people) { val d = cars[i].done; if (d < 0f) left++ else if (d < first) first = d }
        return left == 0 || left < people && time > first + 15f
    }

    fun hold(player: Int, on: Boolean) { if (player < people) cars[player].holding = on }

    fun step(dt: Float) {
        val before = time
        time += dt
        if (time < 0f) { val beat = COUNT_S / 3; if ((-before / beat).toInt() != (-time / beat).toInt()) tell(Happening.TICK, null); return }
        if (before < 0f) { tell(Happening.TICK, null); tell(Happening.GO, null) }
        for (i in rivals.indices) rivals[i].think(this)
        for (i in cars.indices) {
            val c = cars[i]
            if (c.done >= 0f) c.holding = c.speed < 7f && c.limit(1f) > c.speed // a lap of honour
            if (i < people) c.help = 1f + 0.07f * minOf(3, c.falls)
            c.step(dt, this)
        }
    }

    internal fun tell(what: Happening, car: Car?) { news += News(what, car?.number ?: -1) }

    internal fun lapped(c: Car) {
        if (c.done >= 0f) return
        val took = time - c.lapFrom
        if (c.bestLap == 0f || took < c.bestLap) c.bestLap = took
        c.lapFrom = time
        when (c.lap) {
            c.laps -> { c.done = time; finished++; tell(if (finished == 1) Happening.WIN else Happening.FINISH, c) }
            c.laps - 1 -> tell(Happening.LAST_LAP, c)
            else -> tell(Happening.LAP, c)
        }
    }

    /** From 1. Whoever has finished stays where they were. */
    fun place(c: Car): Int {
        var p = 1
        for (i in cars.indices) { val o = cars[i]; if (o !== c && (if (c.done >= 0f) o.done in 0f..c.done && (o.done < c.done || o.number < c.number) else o.done >= 0f || o.gone > c.gone)) p++ }
        return p
    }

    // ---- The train and the paw. Where they are only depends on the time.

    /** Where the front of the train is on its rails at [t]. It goes from -[RAILS_LONG] on. */
    fun train(t: Float): Float { val round = 2 * RAILS_LONG + TRAIN_LONG + 6f; return ((maxOf(0f, t) * TRAIN_SPEED + round * 0.35f + seed * 13) % round) - RAILS_LONG }

    /** 0 while the paw is up, 1 while it's down, and in between while it swings. */
    fun paw(p: Spot, t: Float): Float {
        val at = (t + p.beat + seed) % PAW_EVERY
        return when { at < PAW_EVERY - PAW_DOWN - 0.14f -> 0f; at < PAW_EVERY - PAW_DOWN -> (at - PAW_EVERY + PAW_DOWN + 0.14f) / 0.14f; else -> 1f }
    }

    /** How many seconds until the paw comes down, or less than 0 when it just did. */
    fun pawIn(p: Spot, t: Float): Float = ((t + p.beat + seed) % PAW_EVERY).let { if (it < 0.6f) -it - 0.001f else PAW_EVERY - PAW_DOWN - it }

    /** Whether something is in the way at [p] at time [t]. */
    fun shut(p: Spot, t: Float): Boolean = if (p.thing == Thing.TRAIN) train(t).let { it > p.along - track.wide / 2 && it - TRAIN_LONG < p.along + track.wide / 2 } else p.thing == Thing.PAW && t > 0f && paw(p, t) > 0.6f

    /** Whether it's about to be: lights and a shadow give fair warning. */
    fun warns(p: Spot): Boolean = shut(p, time) || shut(p, time + WARN_S * 0.5f) || shut(p, time + WARN_S)

    companion object {
        /** Which lane each car starts in. Players come first, from the side nearest to them, and nobody has the best lane twice. */
        fun seats(lanes: Int, people: Int): List<Int> = if (people == 1) listOf(lanes / 2) + (0 until lanes).filter { it != lanes / 2 } else (0 until lanes).toList()
    }
}

/** Holds and lets go for one car. */
class Rival(private val car: Car, private val skill: Float, private val seed: Int) {
    fun think(race: Race) {
        if (!car.ready || car.done >= 0f) return
        val lead = race.cars[0].gone - car.gone
        val nerve = skill + (lead * 0.0013f).coerceIn(-0.045f, 0.045f) + 0.03f * sin(car.gone * 0.09f + seed)
        car.holding = drive(race, car, nerve.coerceAtMost(0.985f))
    }

    companion object {
        /** Whether to hold now, for a car that dares [nerve] of what is possible and never gets in the way of a train or a paw. */
        fun drive(race: Race, car: Car, nerve: Float): Boolean {
            val t = car.track
            for (i in t.spots.indices) {
                val p = t.spots[i]
                if (p.thing != Thing.TRAIN && p.thing != Thing.PAW) continue
                var d = p.mid - 1.3f - car.s; if (d < -t.whole / 2) d += t.whole
                val stop = car.speed * car.speed / (2 * BRAKES)
                if (d < -0.1f || d > stop + 3.5f) continue
                val there = d / maxOf(car.speed, 5f)
                var clear = true
                for (k in 0..5) if (race.shut(p, race.time + there - 0.1f + k * 0.13f)) clear = false
                if (!clear) return car.speed < 3f && d > 1.2f
            }
            return car.speed < car.limit(car.speed * 0.03f) * nerve || abs(car.speed) < 1f
        }
    }
}
