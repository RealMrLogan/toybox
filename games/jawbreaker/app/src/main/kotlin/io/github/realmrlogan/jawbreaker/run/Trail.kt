package io.github.realmrlogan.jawbreaker.run

import io.github.realmrlogan.jawbreaker.run.Kind.BUFFER
import io.github.realmrlogan.jawbreaker.run.Kind.DRONE
import io.github.realmrlogan.jawbreaker.run.Kind.HAULER
import io.github.realmrlogan.jawbreaker.run.Kind.LEAPER
import io.github.realmrlogan.jawbreaker.run.Kind.MAGNET
import io.github.realmrlogan.jawbreaker.run.Kind.NIPPER
import io.github.realmrlogan.jawbreaker.run.Kind.PLOUGH
import io.github.realmrlogan.jawbreaker.run.Kind.RAM
import io.github.realmrlogan.jawbreaker.run.Kind.SAPPER
import io.github.realmrlogan.jawbreaker.run.Kind.TORCH
import io.github.realmrlogan.jawbreaker.run.Kind.ZAPPER
import kotlin.random.Random

private typealias Bit = Layout.() -> Unit

/** Puts tracks together out of pieces that the worlds taught, for any [Goal]: the back halves, scrap runs and challenges. */
internal object Trail {
    /** Who hunts in each world; the last one is new there. */
    private val crews = listOf(
        listOf(NIPPER, HAULER, RAM, MAGNET), listOf(NIPPER, RAM, HAULER, TORCH), listOf(NIPPER, RAM, MAGNET, BUFFER), listOf(NIPPER, BUFFER, TORCH, SAPPER),
        listOf(NIPPER, RAM, BUFFER, LEAPER), listOf(NIPPER, LEAPER, SAPPER, DRONE), listOf(NIPPER, LEAPER, RAM, PLOUGH), listOf(NIPPER, PLOUGH, LEAPER, ZAPPER),
    )
    private val giants = listOf(RAM, TORCH, BUFFER, MAGNET, LEAPER, NIPPER, RAM, ZAPPER)
    fun giant(theme: Theme) = giants[theme.ordinal]

    /** Company that never lets up has to be softer than company that is met now and then. */
    private val eased = mapOf(Goal.FINISH to 0.9f, Goal.RACE to 0.8f, Goal.HUNT to 0.5f, Goal.COLLECT to 0.6f, Goal.CLIMB to 0.7f, Goal.CHASE to 0.55f, Goal.STUNT to 0.9f, Goal.SURVIVE to 0.55f, Goal.DUEL to 0.6f)

    private val anywhere: List<Bit> = listOf(
        { fork(6f) }, { canyon(7f) }, { terraces(2, 3.4f) }, { plunge(8f) }, { loop() }, { hill(20f, 5f); hill(22f, 0f); flat(8f) }, { bumps(3, 9f, 1.9f); flat(8f) },
    )
    /** What makes each world itself. */
    private val own: List<List<Bit>> = listOf(
        listOf({ jump(4.4f); flat(34f) }, { ramp(10f, 2.6f); hill(5f, 0f); flat(24f) }),
        listOf({ jump(4f, slag = 8f); flat(28f) }, { ladle(); flat(28f) }, { fork(6.4f) { flat(8f); slag(6f); flat(14f) } }),
        listOf({ flatcars(36f, 6f); jump(4.4f); flat(30f) }, { crossing(); flat(28f) }, { flatcars(28f, -5f); flat(14f) }),
        listOf({ vent(); deck(24f, 4.4f, ahead = 6f); flat(38f) }, { drum(); flat(4f); drum(); flat(26f) }, { oil(24f); flat(16f) }),
        listOf({ tower { water(24f); flat(24f) } }, { gate(); flat(24f) }, { anchor(); flat(28f) }, { spring(); deck(30f, 3.2f, ahead = 3f); flat(42f) }),
        listOf({ rocket(); flat(30f) }, { tower() }, { fork(8f, gap = 9f) { flat(28f) } }, { jump(5f); flat(48f) }),
        listOf({ ice(28f); flat(16f) }, { icicle(); flat(14f); icicle(); flat(24f) }, { tower { ice(26f); flat(18f) } }, { canyon(9f) { ice(18f) } }),
        listOf({ coil(); flat(28f) }, { rail(24f); jump(5f, slag = 12f); flat(34f) }, { tower { rail(24f); flat(20f) } }, { canyon(9f) { rail(18f) } }),
    )
    private val stunts: List<Bit> = listOf(
        { loop() }, { jump(5f); flat(40f) }, { spring(); flat(26f) }, { hill(18f, 5f); ramp(9f, 7.4f); hill(16f, 0f); flat(20f) }, { loop(5.4f) }, { spring(); deck(26f, 3.4f, ahead = 3f); flat(40f) },
    )

    fun ease(goal: Goal) = eased.getValue(goal)
    /** The same for scrap runs and challenges, where every goal should be about as hard as the next. */
    fun even(goal: Goal) = when (goal) { Goal.HUNT -> 0.85f; Goal.RACE -> 1.2f; Goal.COLLECT -> 0.8f; Goal.CHASE -> 0.42f; Goal.FINISH -> 0.7f; Goal.STUNT -> 0.85f; else -> 0.7f }
    fun crew(world: Int) = crews[world]

    /**
     * Lays [pieces] pieces of [world], picked by [random], for [goal]. [toughness] is what it is once the track is driven, [pace] the
     * metres a second that a race asks for, and [long] asks for as much as a track of a world does. [crowd] doubles the packs, [loops]
     * puts one after every other piece, and [setup] can change the weather.
     */
    fun lay(world: Int, goal: Goal, random: Random, toughness: Float, name: String, pieces: Int, crew: List<Kind>, pace: Float = 10f, long: Boolean = false, crowd: Boolean = false, loops: Boolean = false, setup: Layout.() -> Unit = {}): Track {
        // Whatever is hard to bite is no fun where the point is something else.
        val hunters = if (goal == Goal.HUNT) crew - setOf(TORCH, PLOUGH, SAPPER, HAULER) + RAM else if (goal.roams && goal != Goal.SURVIVE || goal == Goal.COLLECT) crew - setOf(TORCH, PLOUGH) else crew
        fun bag(bits: List<Bit>) = sequence { while (true) yieldAll(bits.shuffled(random)) }.iterator()
        val wild = bag(anywhere + own[world] + own[world]); val tricks = bag(stunts)
        fun Layout.pack(size: Int) = wave(*Array(if (crowd) size * 2 else size) { hunters[random.nextInt(hunters.size)] })
        val land = Layout()
        with(land) {
            setup()
            flat(34f); hint(hints.getValue(goal)); flat(6f)
            when (goal) {
                Goal.CLIMB -> {
                    pack(1)
                    for (i in 1..minOf(13, pieces + 2)) {
                        hill(17f, i * 5.2f)
                        when (i % 4) { 0 -> { flat(14f); pack(2) } 1 -> { spring(); deck(22f, 3.4f, ahead = 3f); flat(30f) } 2 -> { flat(6f); jump(2.6f); flat(12f) } else -> { flat(8f); if (i == 7) gate(); flat(12f) } }
                    }
                    flat(66f)
                }
                Goal.STUNT -> { repeat(pieces) { i -> tricks.next()(this); if (i % 4 == 1) pack(if (long) 1 + world / 4 else 1) }; flat(70f) }
                else -> {
                    if (goal.roams) pack(2)
                    for (i in 0 until if (goal.roams) 40 else pieces) {
                        if (loops && i % 2 == 1) { loop(); flat(8f) }
                        wild.next()(this); flat(8f)
                        if (if (goal == Goal.FINISH) i % 2 == 0 else i % 3 == if (goal == Goal.RACE) 1 else 2) { pack(if (goal == Goal.RACE) 1 else 2); if (!goal.roams) flat(20f) }
                    }
                    flat(76f)
                }
            }
        }
        val road = land.length
        val more = if (long) world else 0
        val aim = when (goal) {
            Goal.RACE -> Aim(goal, clock = road / pace)
            Goal.HUNT -> Aim(goal, if (long) 7 + world / 2 else 5, 85f)
            Goal.COLLECT -> Aim(goal, (road / 4f).toInt() / 5 * 5)
            Goal.CHASE -> Aim(goal, clock = 95f)
            Goal.STUNT -> Aim(goal, if (long) 5 else 3)
            Goal.SURVIVE -> Aim(goal, if (long) 6 + world / 2 else 4, (if (long) 60f else 40f) + 3 * more)
            Goal.DUEL -> Aim(goal, clock = 75f)
            Goal.FINISH -> Aim()
            else -> Aim(goal, if (long) 4 else 3)
        }
        return land.track(name, Theme.entries[world], eat = if (goal == Goal.HUNT || goal == Goal.SURVIVE || goal == Goal.CLIMB) aim.need else if (goal == Goal.FINISH) pieces * 3 / 5 else 0, toughness = toughness / HARDER, gearless = !long, aim = aim)
    }

    private val hints = mapOf(
        Goal.FINISH to "Get to the end in one piece",
        Goal.RACE to "Race! High roads are the fastest", Goal.HUNT to "They keep coming. Eat them quickly!",
        Goal.COLLECT to "Bolts everywhere! Take every road you can", Goal.CLIMB to "Up! Up! Don't let the slag catch you",
        Goal.CHASE to "Save your boost for the gold hauler", Goal.STUNT to "Flips and loops both count as tricks",
        Goal.SURVIVE to "Hold out until the clock stops", Goal.DUEL to "It's huge! Get behind it and bite",
    )
}
