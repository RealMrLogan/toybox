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
    WINDY_DUNES(R.drawable.beach_3, R.drawable.map_3, "Windy Dunes", listOf(
        140 to 356, 260 to 410, 380 to 555, 500 to 672, 620 to 661, 740 to 532,
        860 to 393, 980 to 360, 1100 to 461, 1220 to 611, 1340 to 685, 1460 to 621,
    )),
    BOARDWALK(R.drawable.beach_4, R.drawable.map_4, "The Boardwalk", listOf(
        140 to 684, 260 to 598, 380 to 447, 500 to 357, 620 to 404, 740 to 547,
        860 to 668, 980 to 665, 1100 to 541, 1220 to 399, 1340 to 358, 1460 to 453,
    )),
    TIDES_EDGE(R.drawable.beach_5, R.drawable.map_5, "Tide’s Edge", listOf(
        140 to 404, 260 to 547, 380 to 668, 500 to 665, 620 to 541, 740 to 399,
        860 to 358, 980 to 453, 1100 to 604, 1220 to 684, 1340 to 627, 1460 to 480,
    )),
}

fun AssetManager.level(id: LevelId): Level =
    parseLevels(open("levels/${id.beach + 1}.txt").bufferedReader().use { it.readText() })[id.number]
