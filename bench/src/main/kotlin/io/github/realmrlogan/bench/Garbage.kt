package io.github.realmrlogan.bench

import jdk.jfr.Recording
import jdk.jfr.consumer.RecordedEvent
import jdk.jfr.consumer.RecordingFile
import java.nio.file.Files

/**
 * Finds what a game throws away while it runs, and where. Java hands out memory in small slabs and notes who asked for each,
 * so with slabs of 2 KB (set in toybox-game.gradle.kts) enough of them add up to the truth. Only what the game's own code asked for
 * counts: the stand-in for Android makes garbage of its own.
 */
internal object Garbage {
    private val LIBRARIES = listOf("org.dyn4j.")

    class Found(val bytes: Long, /** The worst places, most first: where, and its share of the bytes. */ val places: List<Pair<String, Long>>)

    fun during(game: String, block: () -> Unit): Found {
        val file = Files.createTempFile("bench", ".jfr")
        try {
            Recording().use { r ->
                for (e in listOf("jdk.ObjectAllocationInNewTLAB", "jdk.ObjectAllocationOutsideTLAB")) r.enable(e).withStackTrace()
                r.start(); block(); r.stop(); r.dump(file)
            }
            val at = HashMap<String, Long>(); var all = 0L
            RecordingFile(file).use { f ->
                while (f.hasMoreEvents()) {
                    val e = f.readEvent(); val place = blame(e, game) ?: continue
                    val bytes = if (e.hasField("tlabSize")) e.getLong("tlabSize") else e.getLong("allocationSize")
                    all += bytes; at.merge(place, bytes, Long::plus)
                }
            }
            return Found(all, at.entries.sortedByDescending { it.value }.map { it.key to it.value })
        } finally { Files.delete(file) }
    }

    /** The line of the game that asked, or null if the test or the stand-in for Android did. */
    private fun blame(e: RecordedEvent, game: String): String? {
        val frames = e.stackTrace?.frames ?: return null
        if (e.thread?.javaName?.let { "main" in it.lowercase() || "worker" in it.lowercase() || "SDK" in it } != true) return null
        var android = false; var library = ""
        for (f in frames) {
            val type = f.method.type.name
            if (type.startsWith("android.")) { android = true; continue }
            // Below Android's own code these only pass the call on. Above it, they are what is making the garbage.
            if (type.startsWith("org.robolectric") || type.startsWith("java.lang.invoke") || type.startsWith("jdk.internal")) { if (android) continue else return null }
            if (type.startsWith("io.github.realmrlogan.bench")) return null
            if (library.isEmpty() && LIBRARIES.any(type::startsWith)) library = " in ${type.substringAfterLast('.')}.${f.method.name}:${f.lineNumber}"
            if (type.startsWith(game) || type.startsWith("io.github.realmrlogan.gamekit")) return if (isTest(type)) null else "${type.substringAfterLast('.')}.${f.method.name}:${f.lineNumber}$library (${e.getClass("objectClass").name.substringAfterLast('.')})"
        }
        return null
    }

    /** Scripted players and tests are in the game's package too. */
    private val tests = HashMap<String, Boolean>()
    private fun isTest(type: String) = tests.getOrPut(type) { "UnitTest" in javaClass.classLoader!!.getResource(type.replace('.', '/') + ".class")?.path.orEmpty() }
}
