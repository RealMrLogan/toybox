package io.github.realmrlogan.dangledusk.play

import kotlin.random.Random

/** Scripted players for what can't be written down as a list of touches: the bosses and the Long Swing. */
object Bots {
    /** Looks at the boss five times a second and drops a sandbag that is going to hit, up to [late] seconds too early or too late. [wild] is how often it drops one just because. */
    fun boss(l: Level, late: Float, wild: Float = 0.05f, easier: Int = 0, seed: Int = 1): Stage {
        val s = Stage(l, easier = easier); val dice = Random(seed); var look = 1f; var drop = -1; var at = 0f
        while (!s.over) {
            if (drop >= 0) { if (s.time >= at) { cut(s, drop); drop = -1; look = s.time + 0.35f } }
            else if (s.time >= look) {
                look = s.time + 0.2f; val hung = l.parts.indices.filter { l.parts[it] is Bag && s.tied(it) }
                if (hung.isNotEmpty() && dice.nextFloat() < wild * 0.2f) cut(s, hung.random(dice))
                else if (s.boss!!.dazed <= 0f && s.bodies.none { b -> b.bag && b.live && s.threads.none { !it.cut && s.bodies[it.body] === b } }) hung.shuffled(dice).firstOrNull { would(s, it) }?.let { drop = it; at = s.time + dice.nextFloat() * late * 2 - late + 0.05f }
            }
            s.step()
        }
        return s
    }
    /** Drops whatever hangs, every now and then, without looking. */
    fun blind(l: Level, easier: Int = 0, seed: Int = 1): Stage {
        val s = Stage(l, easier = easier); val dice = Random(seed); var next = 1f
        while (!s.over) { if (s.time >= next) { l.parts.indices.filter { l.parts[it] is Bag && s.tied(it) }.randomOrNull(dice)?.let { cut(s, it) }; next = s.time + 0.3f + dice.nextFloat() * 0.9f }; s.step() }
        return s
    }
    private fun cut(s: Stage, bag: Int) = s.touch(Touch(s.time, Touch.Kind.SNIP, bag))
    fun would(s: Stage, bag: Int): Boolean { val hp = s.boss!!.hp; val c = s.copy(); if (!cut(c, bag)) return false; repeat(150) { c.step(); if (c.boss!!.hp < hp) return true }; return false }

    /** Lets go of each spool at the moment that takes it furthest, up to [late] seconds off, for at most [most] seconds. */
    fun swing(seed: Int, late: Float, most: Float = 240f): Stage {
        val s = Stage(Level(0, "spark 2.6 5.4", endless = true)); s.startSwing(seed); val dice = Random(seed); var look = 0.3f; var at = -1f
        while (!s.over && s.time < most) {
            if (at >= 0f) { if (s.time >= at) { for (i in s.threads.indices) if (!s.threads[i].cut) s.cut(i); at = -1f; look = s.time + 0.1f } }
            else if (s.held >= 0 && s.time >= look) { look = s.time + 0.05f; if (reaches(s)) at = s.time + (dice.nextFloat() * 2 - 1) * late + late * 0.3f }
            s.step()
        }
        return s
    }
    private fun reaches(s: Stage): Boolean { val c = s.copy(); val had = c.caught; for (i in c.threads.indices) if (!c.threads[i].cut) c.cut(i); repeat(240) { c.step(); if (c.caught > had) return true; if (c.over) return false }; return false }
}

/** Prints how the bosses and the Long Swing go, for tuning. */
object Tune {
    @JvmStatic fun main(a: Array<String>) {
        for (i in 11..71 step 12) { val l = Level.ALL[i]; val out = StringBuilder("${l.boss} ${l.bossHp} hits, ${l.candle.toInt()} s: ")
            for ((name, late, easier) in listOf(Triple("sharp", 0.05f, 0), Triple("good", 0.2f, 0), Triple("fair", 0.4f, 0), Triple("poor", 0.6f, 0), Triple("poor+6", 0.6f, 6), Triple("poor+12", 0.6f, 12))) {
                val r = (1..60).toList().parallelStream().map { Bots.boss(l, late, if (late > 0.3f) 0.3f else 0.05f, easier, it) }.toList(); val w = r.filter { it.fed }
                out.append("$name ${w.size * 100 / 60}%"); if (w.isNotEmpty()) out.append(" (${w.map { it.time }.average().toInt()} s, ${"%.1f".format(w.map { it.touches }.average())} bags, half ${w.count { it.boss!!.candle >= it.boss!!.burn / 2 } * 100 / w.size}%, few ${w.count { it.touches <= it.boss!!.most + 2 } * 100 / w.size}%)"); out.append("; ")
            }
            println(out.append("blind ${(1..60).count { Bots.blind(l, 0, it).fed } * 100 / 60}%, +12 ${(1..60).count { Bots.blind(l, 12, it).fed } * 100 / 60}%"))
        }
        for (late in listOf(0f, 0.08f, 0.15f, 0.25f)) { val r = (1..24).toList().parallelStream().map { Bots.swing(it, late) }.toList(); println("swing $late: ${r.map { it.time }.average().toInt()} s, spools ${r.map { it.caught }.sorted()}, score ${r.map { it.score }.average().toInt()}") }
    }
}
