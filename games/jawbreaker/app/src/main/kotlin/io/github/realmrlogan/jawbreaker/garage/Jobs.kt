package io.github.realmrlogan.jawbreaker.garage

import io.github.realmrlogan.jawbreaker.run.Run

/** What a job counts. [text] has a % where the number goes. */
enum class Task(val text: String, private val start: Int, private val more: Int, private val of: (Run) -> Int) {
    EAT("Eat % hunters", 10, 5, { it.eaten }),
    BOLTS("Pick up % bolts", 150, 75, { it.bolts }),
    FLIP("Do % flips", 3, 2, { it.player.flips }),
    DRIVE("Drive % metres", 2000, 1000, { it.distance }),
    GADGET("Use your gadget % times", 8, 4, { it.gadgetsUsed }),
    SMASH("Smash % scrap heaps or snowballs", 4, 2, { it.smashed }),
    BOSS("Beat % bosses", 1, 1, { if (it.boss?.beaten == true) 1 else 0 });

    internal fun target(tier: Int) = start + more * minOf(tier, 8)
    internal fun count(run: Run) = of(run)
}

/** Job [number] of an endless list: each time round, the same tasks ask for more and pay more. */
class Job(val number: Int) {
    private val tier = number / Task.entries.size
    val task = Task.entries[number % Task.entries.size]
    val target = task.target(tier)
    val reward = 60 + 40 * minOf(tier, 11)
    val text = task.text.replace("%", "$target").let { if (target == 1) it.removeSuffix("es") else it }
}

/** Three small goals at a time, which any track counts towards. A finished one makes room for the next on the list. */
class Jobs(private val store: GarageStore) {
    fun at(place: Int) = Job(store.job(place).coerceAtLeast(0))
    fun done(place: Int) = store.jobDone(place).coerceIn(0, at(place).target)

    // What the current run had counted when it was last looked at, so that a pause doesn't count it twice.
    private var run: Run? = null
    private val seen = IntArray(Task.entries.size)

    /** Adds what [now] did since the last call. */
    fun count(now: Run) {
        if (run !== now) { run = now; seen.fill(0) }
        for (place in 0 until PLACES) {
            val job = at(place)
            val more = job.task.count(now) - seen[job.task.ordinal]
            if (more > 0) store.setJob(place, job.number, done(place) + more)
        }
        for (t in Task.entries) seen[t.ordinal] = t.count(now)
    }

    /** Takes finished jobs off the board and puts new ones up. The caller pays for them. */
    fun collect(): List<Job> = (0 until PLACES).filter { done(it) == at(it).target }.map { place ->
        at(place).also { store.setJob(place, (0 until PLACES).maxOf { p -> at(p).number } + 1, 0) }
    }

    companion object { const val PLACES = 3 }
}
