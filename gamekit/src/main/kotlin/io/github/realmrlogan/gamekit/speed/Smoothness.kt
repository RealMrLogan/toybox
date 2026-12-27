package io.github.realmrlogan.gamekit.speed

/** A pause this long is somebody not playing, not a stutter. */
private const val AWAY_NS = 1_000_000_000L

/**
 * Works out how smooth a stretch of play was from when each picture was ready. A screen shows a new picture every [periodNs], and
 * whenever none is ready it shows the old one again: that is the stutter one sees. Counts only, so it adds no work to speak of.
 */
class Smoothness(private val periodNs: Long) {
    private val hz = (1_000_000_000L / periodNs).toInt()

    /** Pictures shown. */
    var frames = 0L; private set
    /** Times the screen could have shown a new one meanwhile. */
    var turns = 0L; private set
    /** Pictures that kept the one before on screen for 50 ms or more, which is what Google calls a slow frame in a game. */
    var slow = 0L; private set
    /** The most turns in a row that showed the same picture. */
    var longest = 0L; private set
    /** How long the game itself worked on the picture that ended the longest pause; the rest went into drawing it. Not known in 3D. */
    var longestWorkMs = 0L; private set
    /** How far into the play that was, counting only time in which something moved. */
    var longestAtS = 0L; private set
    /** The fewest pictures in any one second of moving. */
    var worstSecond = hz; private set

    private var shown = -1L // the turn of the picture on screen, or -1 when nothing was moving
    private var readyNs = 0L
    private var began = 0L
    private val recent = LongArray(hz + 1) // the turns of the pictures of the last second, round and round
    private var next = 0
    private var held = 0

    val seconds get() = turns * periodNs / 1e9
    val longestMs get() = longest * periodNs / 1_000_000

    /** Android was to start on this picture at [dueNs], and it was ready for the screen [tookNs] later. The game's own part of that was [workNs]. */
    @Synchronized fun picture(dueNs: Long, tookNs: Long, workNs: Long = 0) {
        if (dueNs > readyNs + periodNs * 3 / 2) shown = -1 // nothing had asked for a picture in between: a menu that stands still
        readyNs = dueNs + tookNs
        val due = (dueNs + periodNs / 2) / periodNs
        val before = longest
        show(due + maxOf(1, (tookNs + periodNs - 1) / periodNs))
        if (longest > before) { longestWorkMs = workNs / 1_000_000; longestAtS = seconds.toLong() }
    }

    /** The 3D way: the drawing thread has just started on a picture, which it only can when the screen took the one before. */
    @Synchronized fun turn(nowNs: Long) {
        val since = nowNs - readyNs
        if (since > AWAY_NS) shown = -1
        readyNs = nowNs
        if (shown < 0) show((nowNs + periodNs / 2) / periodNs) else show(shown + (since + periodNs / 2) / periodNs)
    }

    private fun show(at: Long) {
        if (shown < 0) { shown = at; began = at; next = 0; held = 0; note(at); return }
        val turn = maxOf(at, shown + 1)
        val gap = turn - shown
        shown = turn
        frames++; turns += gap
        if (gap * periodNs >= 49_000_000L) slow++
        longest = maxOf(longest, gap)
        note(turn)
        if (turn - began >= hz) worstSecond = minOf(worstSecond, held)
    }

    private fun note(turn: Long) {
        recent[next] = turn; next = (next + 1) % recent.size
        if (held < recent.size) held++
        while (held > 0 && recent[(next - held + recent.size) % recent.size] <= turn - hz) held--
    }

    /** What Toybox gets to know, one name=value a line. Only ever add lines: installed games and Toyboxes know these. */
    @Synchronized fun report(about: Map<String, Any>) = (about + mapOf(
        "hz" to hz, "frames" to frames, "turns" to turns, "slow" to slow, "worstSecond" to worstSecond, "longestMs" to longestMs, "longestWorkMs" to longestWorkMs, "longestAtS" to longestAtS,
    )).entries.joinToString("\n") { "${it.key}=${it.value}" }
}
