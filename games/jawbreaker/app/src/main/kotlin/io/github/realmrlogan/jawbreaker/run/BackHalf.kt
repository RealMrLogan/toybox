package io.github.realmrlogan.jawbreaker.run

import kotlin.random.Random

/**
 * The eight tracks behind each world's boss, where every one asks for something else (see [Goal]). They are laid by
 * [Trail], always in the same way for the same track.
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

    private val toughness = floatArrayOf(1.35f, 2.3f, 3.3f, 4.4f, 5f, 5.8f, 6.6f, 7.3f)

    fun track(world: Int, slot: Int): Track {
        val goal = goals[slot]
        return Trail.lay(world, goal, Random(1000 * world + slot), toughness[world] * HARDER * Trail.ease(goal), name(world, slot), when (goal) { Goal.RACE -> 13; else -> 11 }, Trail.crew(world), pace = 10f + 0.55f * world, long = true) {
            if (world == 5 && goal == Goal.SURVIVE) meteors = true
            if (world == 6 && goal == Goal.RACE) wind = true
            if (world == 7 && goal == Goal.HUNT) dark = true
        }
    }
}
