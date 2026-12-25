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

/**
 * The eight tracks behind each world's boss, where every one asks for something else (see [Goal]). They are put together from
 * the pieces that the world has already taught, always in the same way for the same track.
 */
internal object BackHalf {
    val goals = listOf(Goal.RACE, Goal.HUNT, Goal.COLLECT, Goal.CLIMB, Goal.CHASE, Goal.STUNT, Goal.SURVIVE, Goal.DUEL)

    private val names = listOf(
        listOf("Tick Tock Lot", "Rust Rampage", "Nuts and Bolts", "Slag Heap", "Gold Rush", "Junk Circus", "Pile Up", "Big Bertha"),
        listOf("Flash Point", "Heat Wave", "Hot Pockets", "Meltdown", "Molten Gold", "Ring of Fire", "Pressure Cooker", "Old Smokey"),
        listOf("Last Train", "Ticket Check", "Lost Luggage", "Boiler Burst", "Money Train", "Loop Line", "Rush Hour", "The Buffalo"),
        listOf("Short Fuse", "Crude Hunt", "Black Gold", "Overflow", "Pipe Dream", "Steam Show", "Powder Keg", "Iron Heart"),
        listOf("High Tide", "Shark Water", "Sunken Bolts", "Drowned Dock", "Treasure Ship", "Dock Tricks", "All Hands", "Jumping Jack"),
        listOf("Escape Speed", "Star Hunt", "Moon Dust", "Hot Core", "Shooting Star", "Zero G Show", "Airless", "Giant Leap"),
        listOf("Thin Ice", "Cold Snap", "Frozen Assets", "Hot Spring", "Snow Dash", "Ice Dance", "Blizzard", "Old Ironside"),
        listOf("Lightning Lap", "Power Hungry", "Loose Change", "Core Breach", "Gold Current", "Spark Show", "Brownout", "Thunderhead"),
    )
    fun name(world: Int, slot: Int) = names[world][slot]

    /** Who hunts in each world; the last one is new there. */
    private val crew = listOf(
        listOf(NIPPER, HAULER, RAM, MAGNET), listOf(NIPPER, RAM, HAULER, TORCH), listOf(NIPPER, RAM, MAGNET, BUFFER), listOf(NIPPER, BUFFER, TORCH, SAPPER),
        listOf(NIPPER, RAM, BUFFER, LEAPER), listOf(NIPPER, LEAPER, SAPPER, DRONE), listOf(NIPPER, LEAPER, RAM, PLOUGH), listOf(NIPPER, PLOUGH, LEAPER, ZAPPER),
    )
    private val giants = listOf(RAM, TORCH, BUFFER, MAGNET, LEAPER, NIPPER, RAM, ZAPPER)
    fun giant(theme: Theme) = giants[theme.ordinal]
    private val toughness = floatArrayOf(1.35f, 2.3f, 3.3f, 4.4f, 5f, 5.8f, 6.6f, 7.3f)

    /** Company that never lets up has to be softer than company that is met now and then. */
    val ease = mapOf(Goal.RACE to 0.8f, Goal.HUNT to 0.5f, Goal.COLLECT to 0.6f, Goal.CLIMB to 0.7f, Goal.CHASE to 0.55f, Goal.STUNT to 0.9f, Goal.SURVIVE to 0.55f, Goal.DUEL to 0.6f)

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

    fun track(world: Int, slot: Int): Track {
        val goal = goals[slot]
        val random = Random(1000 * world + slot)
        // Whatever is hard to bite is no fun where the point is something else.
        val hunters = if (goal == Goal.HUNT) crew[world] - setOf(TORCH, PLOUGH, SAPPER, HAULER) + RAM else if (goal.roams && goal != Goal.SURVIVE || goal == Goal.COLLECT) crew[world] - setOf(TORCH, PLOUGH) else crew[world]
        fun bag(bits: List<Bit>) = sequence { while (true) yieldAll(bits.shuffled(random)) }.iterator()
        val wild = bag(anywhere + own[world] + own[world]); val tricks = bag(stunts)
        fun Layout.pack(size: Int) = wave(*Array(size) { hunters[random.nextInt(hunters.size)] })
        val land = Layout()
        with(land) {
            if (world == 5 && goal == Goal.SURVIVE) meteors = true
            if (world == 6 && goal == Goal.RACE) wind = true
            if (world == 7 && goal == Goal.HUNT) dark = true
            flat(34f); hint(hints.getValue(goal)); flat(6f)
            when (goal) {
                Goal.CLIMB -> {
                    pack(1)
                    for (i in 1..13) {
                        hill(17f, i * 5.2f)
                        when (i % 4) { 0 -> { flat(14f); pack(2) } 1 -> { spring(); deck(22f, 3.4f, ahead = 3f); flat(30f) } 2 -> { flat(6f); jump(2.6f); flat(12f) } else -> { flat(8f); if (i == 7) gate(); flat(12f) } }
                    }
                    flat(66f)
                }
                Goal.STUNT -> { repeat(11) { i -> tricks.next()(this); if (i % 4 == 1) pack(1 + world / 4) }; flat(70f) }
                else -> {
                    val pieces = when (goal) { Goal.RACE -> 13; Goal.COLLECT -> 11; else -> 40 }
                    if (goal.roams) pack(2)
                    for (i in 0 until pieces) {
                        wild.next()(this); flat(8f)
                        if (i % 3 == if (goal == Goal.RACE) 1 else 2) { pack(if (goal == Goal.RACE) 1 else 2); if (!goal.roams) flat(20f) }
                    }
                    flat(76f)
                }
            }
        }
        val long = land.length
        val aim = when (goal) {
            Goal.RACE -> Aim(goal, clock = long / (10f + 0.55f * world))
            Goal.HUNT -> Aim(goal, 7 + world / 2, 85f)
            Goal.COLLECT -> Aim(goal, (long / 4f).toInt() / 5 * 5)
            Goal.CHASE -> Aim(goal, clock = 95f)
            Goal.STUNT -> Aim(goal, 5)
            Goal.SURVIVE -> Aim(goal, 6 + world / 2, 60f + 3 * world)
            Goal.DUEL -> Aim(goal, clock = 75f)
            else -> Aim(goal, 4)
        }
        return land.track(name(world, slot), Theme.entries[world], eat = if (goal == Goal.HUNT || goal == Goal.SURVIVE || goal == Goal.CLIMB) aim.need else 0, toughness = toughness[world] * ease.getValue(goal), aim = aim)
    }

    private val hints = mapOf(
        Goal.RACE to "Race! High roads are the fastest", Goal.HUNT to "They keep coming. Eat them quickly!",
        Goal.COLLECT to "Bolts everywhere! Take every road you can", Goal.CLIMB to "Up! Up! Don't let the slag catch you",
        Goal.CHASE to "Save your boost for the gold hauler", Goal.STUNT to "Flips and loops both count as tricks",
        Goal.SURVIVE to "Hold out until the clock stops", Goal.DUEL to "It's huge! Get behind it and bite",
    )
}
