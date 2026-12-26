package io.github.realmrlogan.toybox.device

import io.github.realmrlogan.toybox.library.PlayReport
import io.github.realmrlogan.toybox.library.Speed
import java.io.File

private const val PLAYS = 5
private const val LONGEST = 4_000 // characters; a report has a few hundred
private const val BETWEEN = "\n\n"

/** The last few reports of how smoothly each game ran, one file for each game. They stay on this device. */
class PlayReports(private val dir: File) {
    /** Leaves out what isn't a report. */
    @Synchronized fun add(pkg: String, report: String) {
        if (report.length > LONGEST || BETWEEN in report || PlayReport.from(report) == null) return
        dir.mkdirs()
        val fresh = File(dir, "$pkg.new")
        fresh.writeText((read(pkg) + report).takeLast(PLAYS).joinToString(BETWEEN))
        fresh.renameTo(File(dir, pkg))
    }

    private fun read(pkg: String) = File(dir, pkg).takeIf { it.exists() }?.readText()?.split(BETWEEN).orEmpty()

    /** By package name. */
    @Synchronized fun all(): Map<String, Speed> = dir.list().orEmpty().filterNot { it.endsWith(".new") }
        .associateWith { read(it).mapNotNull(PlayReport::from) }.filterValues { it.isNotEmpty() }.mapValues { Speed(it.value) }
}
