package io.github.realmrlogan.snackhorizon.play

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.hypot
import kotlin.random.Random

private const val DT = 1 / 60f

class RoundTest {
    private fun drift(stage: Stage = Stage.TOWN) = Round(stage, Mode.DRIFT, Random(1))

    /** Puts the player's hole right under [t] and lets a little time pass. */
    private fun Round.sitUnder(t: Thing, seconds: Float = 0.1f) {
        steer(0.001f, 0f)
        repeat((seconds / DT).toInt()) { player.x = t.x; player.z = t.z; step(DT) }
    }

    @Test fun `sizes follow the mass table`() {
        assertEquals(1, sizeFor(0))
        for (i in 1 until NEEDED.size) {
            assertEquals(i, sizeFor(NEEDED[i] - 1))
            assertEquals(i + 1, sizeFor(NEEDED[i]))
        }
    }

    @Test fun `a small thing falls in and counts`() {
        val r = drift()
        val cone = r.things.first { it.kind.id == "cone" }
        r.sitUnder(cone)
        assertEquals(State.FALLING, cone.state)
        assertTrue(r.player.mass >= cone.kind.mass)
        repeat(180) { r.step(DT) }
        assertEquals(State.GONE, cone.state)
    }

    @Test fun `a big thing shakes and stays until the hole has grown`() {
        val r = drift()
        val church = r.things.first { it.kind.id == "church" }
        r.sitUnder(church)
        assertEquals(State.STANDING, church.state)
        assertTrue(church.wobble > 0.3f)
        r.player.mass = NEEDED.last(); r.player.size = 6
        r.sitUnder(church, 1f)
        assertTrue(church.state != State.STANDING)
    }

    @Test fun `a bigger hole swallows a smaller one, which comes back lighter`() {
        val r = Round(Stage.CITY, Mode.JOURNEY, Random(1))
        val rival = r.holes[1]
        r.player.mass = 300; r.player.size = sizeFor(300)
        rival.mass = 50; rival.size = sizeFor(50)
        r.steer(0.001f, 0f)
        r.player.x = rival.x; r.player.z = rival.z; r.player.radius = 4f
        r.step(DT)
        assertFalse(rival.inPlay)
        assertTrue(rival.mass in 40..45)
        assertEquals(1, r.rivalsSwallowed)
        repeat(200) { r.step(DT) }
        assertTrue(rival.inPlay)
    }

    @Test fun `equal holes leave each other alone`() {
        val r = Round(Stage.CITY, Mode.JOURNEY, Random(1))
        assertFalse(r.player.canSwallow(r.holes[1]))
        assertFalse(r.holes[1].canSwallow(r.player))
    }

    @Test fun `the clock waits for the first drag, then runs out`() {
        val r = Round(Stage.TOWN, Mode.JOURNEY, Random(1))
        repeat(120) { r.step(DT) }
        assertEquals(STAGE_S, r.left)
        r.steer(0f, 0.001f)
        repeat((STAGE_S / DT).toInt() + 60) { r.step(DT) }
        assertEquals(Phase.TIME_UP, r.phase)
    }

    @Test fun `holes stay on the map`() {
        val r = drift()
        r.steer(1f, 1f)
        repeat(3000) { r.step(DT) }
        assertTrue(r.player.x <= MAP_HALF && r.player.z <= MAP_HALF)
    }

    @Test fun `outgrowing a stage swallows it whole and moves on`() {
        val j = Journey(Stage.TOWN, Mode.DRIFT, Random(1))
        j.steer(0.001f, 0f)
        j.round.player.mass = OUTGROWN; j.round.player.size = 6
        val town = j.round
        repeat(300) { j.step(DT) }
        assertTrue(town.things.none { it.state == State.STANDING })
        assertEquals(Stage.CITY, j.stage)
        assertEquals(town.swallowed, j.swallowed)
        assertFalse(j.over)
    }

    @Test fun `the galaxy is the end`() {
        val j = Journey(Stage.GALAXY, Mode.DRIFT, Random(1))
        j.steer(0.001f, 0f)
        j.round.player.mass = OUTGROWN; j.round.player.size = 6
        repeat(300) { j.step(DT) }
        assertTrue(j.won)
    }
}

class SideTripTest {
    @Test fun `a side trip is one stage long`() {
        val j = Journey(Stage.SEA, Mode.DRIFT, Random(1))
        j.steer(0.001f, 0f)
        j.round.player.mass = OUTGROWN; j.round.player.size = 6
        repeat(300) { j.step(DT) }
        assertTrue(j.won)
        assertEquals(Stage.SEA, j.stage)
    }

    @Test fun `wound-up toys dash about without leaving the map or running into anything solid`() {
        val r = Round(Stage.PLAYROOM, Mode.DRIFT, Random(1))
        r.steer(0.001f, 0f)
        val toys = r.things.filter { it.kind.moves == Moves.DASHES }
        val from = toys.map { it.x to it.z }
        repeat(1800) { r.step(DT) }
        assertTrue(toys.zip(from).count { (t, was) -> hypot(t.x - was.first, t.z - was.second) > 2f } > toys.size / 2)
        val solid = r.things.filter { it.kind.size >= 3 && it.kind.moves == Moves.NO && it.state == State.STANDING }
        for (t in toys) if (t.state == State.STANDING) {
            assertTrue(kotlin.math.abs(t.x) < MAP_HALF && kotlin.math.abs(t.z) < MAP_HALF)
            for (o in solid) if (o !== t) assertTrue("${t.kind.id} in ${o.kind.id}", hypot(t.x - o.x, t.z - o.z) >= t.kind.radius + o.kind.radius - 0.2f)
        }
    }

    @Test fun `a shoal keeps together`() {
        val r = Round(Stage.SEA, Mode.DRIFT, Random(1))
        val shoal = r.things.filter { it.kind.moves == Moves.SWIMS }.take(10)
        for (minute in 0..2) {
            for (a in shoal) for (b in shoal) assertTrue(hypot(a.x - b.x, a.z - b.z) < 12f)
            repeat(3600) { r.step(DT) } // the clock hasn't started, but fish don't wait
        }
    }

    @Test fun `it rains sweets that were swallowed before`() {
        val r = Round(Stage.CANDY, Mode.DRIFT, Random(1))
        r.steer(0.001f, 0f)
        val gone = r.things.filter { it.kind.size == 1 }.onEach { it.state = State.GONE }
        while (gone.none { it.state == State.LANDING }) r.step(DT)
        assertTrue(r.sinceRain < 0.1f)
        val falling = gone.filter { it.state == State.LANDING }
        repeat(240) { r.step(DT) }
        assertTrue(falling.any { it.state == State.STANDING && it.y == 0f })
    }
}

class StageTest {
    @Test fun `every stage has something for every size, and enough of it`() {
        for (s in Stage.entries) {
            val things = buildStage(s, Random(3))
            for (size in 1..6) assertTrue("$s size $size", things.any { it.kind.size == size })
            assertTrue("$s is too empty", things.sumOf { it.kind.mass } > 3 * OUTGROWN)
            // Enough small things that nobody gets stuck: each size can be reached on things that already fit.
            for (size in 1..5) assertTrue("$s size $size", things.filter { it.kind.size <= size }.sumOf { it.kind.mass } > 1.5 * NEEDED[size])
        }
    }

    @Test fun `every kind fits the hole size it is meant for`() {
        for (k in KINDS) assertTrue("${k.id} is too wide", k.radius < RADII[k.size - 1])
    }

    @Test fun `nothing starts on top of anything else`() {
        for (s in Stage.entries) for (moves in Moves.entries) {
            val things = buildStage(s, Random(3)).filter { it.kind.moves == moves }
            for (i in things.indices) for (j in 0 until i) {
                val a = things[i]; val b = things[j]
                // Traffic is long and thin, and passes closer than its radius says.
                val apart = if (moves == Moves.DRIVES) 2.4f else a.kind.radius + b.kind.radius
                assertTrue("${a.kind.id} on ${b.kind.id}", hypot(a.x - b.x, a.z - b.z) > apart)
            }
        }
    }

    /** The computer plays as an average player would, at four fifths speed: most stages must be winnable in time. */
    @Test fun `an average player usually outgrows a stage in time`() {
        for (s in Stage.entries) {
            val wins = (1..20).count { seed ->
                val r = Round(s, Mode.JOURNEY, Random(seed), autopilot = true)
                while (r.phase == Phase.PLAYING) r.step(DT)
                r.phase == Phase.COLLAPSING
            }
            assertTrue("$s: $wins of 20", wins >= 11)
        }
    }
}

class TwistTest {
    @Test fun `a rival ahead of the player grows at half speed`() {
        val r = Round(Stage.CITY, Mode.JOURNEY, Random(1))
        val rival = r.holes[1]
        rival.mass = 60; rival.size = sizeFor(60)
        val t = r.things.first { it.kind.id == "bus-stop" }
        r.steer(0.001f, 0f)
        rival.radius = 3f; rival.x = t.x; rival.z = t.z
        val before = rival.mass
        r.step(DT)
        val swallowed = r.things.filter { it.into === rival }
        assertTrue(t in swallowed)
        assertEquals(swallowed.sumOf { (it.kind.mass + 1) / 2 }, rival.mass - before)
    }

    @Test fun `dogs run, but a hole is faster`() {
        val r = Round(Stage.TOWN, Mode.DRIFT, Random(1))
        val dog = r.things.first { it.kind.id == "dog" }
        r.steer(0.001f, 0f)
        r.player.x = dog.x + 3f; r.player.z = dog.z
        val x = dog.x
        repeat(20) { r.step(DT) }
        assertTrue(dog.x < x)
        repeat(240) {
            r.steer(dog.x - r.player.x, dog.z - r.player.z)
            r.step(DT)
        }
        assertTrue(dog.state != State.STANDING)
    }

    @Test fun `the solar system turns without anything drifting off`() {
        val r = Round(Stage.SOLAR, Mode.DRIFT, Random(1))
        val sun = r.things.first { it.kind.id == "sun" }
        val out = hypot(sun.x, sun.z)
        val x = sun.x
        repeat(3600) { r.step(DT) }
        assertTrue(kotlin.math.abs(sun.x - x) > 1f)
        assertEquals(out, hypot(sun.x, sun.z), 0.1f)
    }

    @Test fun `quasars push small holes away and leave big ones be`() {
        for (size in listOf(1, 6)) {
            val r = Round(Stage.GALAXY, Mode.DRIFT, Random(1))
            val quasar = r.things.first { it.kind.pushes }
            r.steer(1e-6f, 0f)
            r.player.mass = NEEDED[size - 1]; r.player.size = size
            r.player.x = quasar.x + 7f; r.player.z = quasar.z
            repeat(60) { r.step(DT) }
            val moved = hypot(r.player.x - quasar.x, r.player.z - quasar.z) - 7f
            if (size == 1) assertTrue("$moved", moved > 0.5f) else assertEquals(0f, moved, 0.1f)
        }
    }

    @Test fun `power-ups do what they say`() {
        val r = Round(Stage.TOWN, Mode.JOURNEY, Random(1))
        val left = r.left
        r.take(Power.CLOCK)
        assertEquals(left + CLOCK_S, r.left)
        r.take(Power.STARDUST)
        assertEquals(DUST_PER_PICKUP, r.dustFound)
        r.take(Power.BOOST); r.take(Power.MAGNET)
        assertTrue(r.boost > 0f && r.magnet > 0f)
        r.steer(0.001f, 0f)
        repeat(600) { r.step(DT) }
        assertTrue(r.boost == 0f && r.magnet == 0f)
    }

    @Test fun `a power-up turns up within reach, and is taken by touching it`() {
        val r = Round(Stage.WORLD, Mode.DRIFT, Random(1))
        r.steer(0.001f, 0f)
        while (r.pickups.left <= 0f) r.step(DT)
        assertTrue(kotlin.math.abs(r.pickups.x) < MAP_HALF && kotlin.math.abs(r.pickups.z) < MAP_HALF)
        r.player.x = r.pickups.x; r.player.z = r.pickups.z
        r.step(DT)
        assertEquals(1, r.powersTaken)
    }

    @Test fun `showdown runs its two minutes, however big the player gets`() {
        val j = Journey(Stage.TOWN, Mode.SHOWDOWN, Random(1))
        j.steer(0.001f, 0f)
        j.round.player.mass = 5000; j.round.player.size = 6
        repeat(60) { j.step(DT) }
        assertEquals(Phase.PLAYING, j.round.phase)
        assertEquals(1, j.round.place)
        repeat((SHOWDOWN_S / DT).toInt()) { j.step(DT) }
        assertTrue(j.over)
    }

    @Test fun `stars are for outgrowing, being quick, and a big bite`() {
        val r = Round(Stage.TOWN, Mode.JOURNEY, Random(1))
        r.steer(0.001f, 0f)
        r.step(DT)
        assertEquals(0, r.stars)
        r.player.mass = OUTGROWN; r.player.size = 6
        r.step(DT)
        assertEquals(Star.OUTGREW or Star.QUICK, r.stars)
    }

    @Test fun `drifting earns the first star, and extra time doesn't make a round quick`() {
        fun outgrown(mode: Mode, help: Float, seconds: Int): Int {
            val r = Round(Stage.TOWN, mode, Random(1), help = help)
            r.steer(0.001f, 0f)
            repeat((seconds / DT).toInt()) { r.player.mass = 0; r.player.size = 1; r.step(DT) }
            r.player.mass = OUTGROWN; r.player.size = 6
            r.step(DT)
            return r.stars and (Star.OUTGREW or Star.QUICK)
        }
        assertEquals(Star.OUTGREW, outgrown(Mode.DRIFT, 0f, 1))
        assertEquals(Star.OUTGREW, outgrown(Mode.JOURNEY, 30f, 70))
        assertEquals(Star.OUTGREW or Star.QUICK, outgrown(Mode.JOURNEY, 30f, 60))
    }

    @Test fun `only what the player bites goes in the book, not what the zoom out takes`() {
        val r = Round(Stage.TOWN, Mode.DRIFT, Random(1))
        val cone = r.things.first { it.kind.id == "cone" }
        r.steer(0.001f, 0f)
        r.player.x = cone.x; r.player.z = cone.z
        r.step(DT)
        assertTrue(r.tasted shr cone.kind.spot and 1 == 1)
        r.player.mass = OUTGROWN; r.player.size = 6
        repeat(300) { r.step(DT) }
        assertEquals(Phase.OUTGROWN, r.phase)
        assertTrue(Integer.bitCount(r.tasted) < Stage.TOWN.kinds.size)
    }
}

class ProgressTest {
    private val kept = HashMap<String, Int>()
    private val progress = Progress(object : ProgressStore {
        override fun get(name: String) = kept[name] ?: 0
        override fun set(name: String, value: Int) { kept[name] = value }
    })

    @Test fun `stages unlock in order and stay unlocked`() {
        assertFalse(progress.unlocked(Stage.CITY))
        progress.reach(Stage.WORLD); progress.reach(Stage.TOWN)
        assertTrue(progress.unlocked(Stage.CITY) && progress.unlocked(Stage.WORLD))
        assertFalse(progress.unlocked(Stage.SOLAR))
    }

    @Test fun `side trips open with stars, and drifting alone earns enough for all of them`() {
        assertFalse(progress.unlocked(Stage.PLAYROOM))
        for (s in Stage.entries) {
            if (s.sideTrip) assertTrue("$s", progress.unlocked(s)) else progress.reach(s)
            progress.award(s, Star.OUTGREW)
        }
        assertEquals(Stage.GALAXY, progress.reached)
    }

    @Test fun `running out of time again and again buys more of it, until the stage is outgrown`() {
        assertEquals(0f, progress.help(Stage.CITY))
        progress.miss(Stage.CITY)
        assertEquals(0f, progress.help(Stage.CITY))
        progress.miss(Stage.CITY)
        assertEquals(10f, progress.help(Stage.CITY))
        repeat(9) { progress.miss(Stage.CITY) }
        assertEquals(30f, progress.help(Stage.CITY))
        assertEquals(0f, progress.help(Stage.TOWN))
        progress.award(Stage.CITY, Star.OUTGREW)
        assertEquals(0f, progress.help(Stage.CITY))
    }

    @Test fun `a full page wins its ring, which no stardust can buy`() {
        for (s in Stage.entries) assertTrue("$s has one ring", Skin.entries.count { it.page == s } == 1)
        val ring = Skin.prizeOf(Stage.SEA)
        progress.earn(10_000)
        assertFalse(progress.wear(ring))
        assertEquals(1, progress.taste(Stage.SEA, 1))
        assertEquals(0, progress.taste(Stage.SEA, 1))
        assertEquals(1, progress.found(Stage.SEA))
        progress.taste(Stage.SEA, (1 shl Stage.SEA.kinds.size) - 1)
        assertTrue(progress.wear(ring))
        assertEquals(ring, progress.skin)
        assertEquals(10_000, progress.dust)
    }

    @Test fun `stars add up over several tries`() {
        progress.award(Stage.TOWN, Star.OUTGREW)
        progress.award(Stage.TOWN, Star.OUTGREW or Star.BIG_BITE)
        assertEquals(2, progress.stars(Stage.TOWN))
    }

    @Test fun `a ring is paid for once, and only with enough stardust`() {
        assertFalse(progress.wear(Skin.FROST))
        assertEquals(Skin.EMBER, progress.skin)
        progress.earn(Skin.FROST.price + 5)
        assertTrue(progress.wear(Skin.FROST) && progress.wear(Skin.EMBER) && progress.wear(Skin.FROST))
        assertEquals(5, progress.dust)
        assertEquals(Skin.FROST, progress.skin)
    }
}
