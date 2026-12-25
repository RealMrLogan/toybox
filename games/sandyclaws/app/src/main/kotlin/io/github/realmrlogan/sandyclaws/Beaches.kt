package io.github.realmrlogan.sandyclaws

import android.content.res.AssetManager
import io.github.realmrlogan.sandyclaws.play.Level
import io.github.realmrlogan.sandyclaws.play.parseLevels
import io.github.realmrlogan.sandyclaws.progress.LevelId

/** A beach: its pictures, and where its 12 stepping stones are on the map (1600×1000 units, y down). */
enum class Beach(val scene: Int, val map: Int, val says: String, val stones: List<Pair<Int, Int>>) {
    SANDY_SHORE(R.drawable.beach_1, R.drawable.map_1, "Sandy Shore", listOf(
        140 to 613, 260 to 685, 380 to 619, 500 to 470, 620 to 363, 740 to 387,
        860 to 523, 980 to 656, 1100 to 675, 1220 to 565, 1340 to 417, 1460 to 355,
    )),
    ROCK_POOLS(R.drawable.beach_2, R.drawable.map_2, "Rock Pools", listOf(
        140 to 478, 260 to 366, 380 to 383, 500 to 515, 620 to 651, 740 to 678,
        860 to 573, 980 to 423, 1100 to 355, 1220 to 425, 1340 to 574, 1460 to 678,
    )),
}

fun AssetManager.level(id: LevelId): Level =
    parseLevels(open("levels/${id.beach + 1}.txt").bufferedReader().use { it.readText() })[id.number]
