package io.github.realmrlogan.wigglewatt.scene

/** One picture on a sheet. [reach] is how far it goes from its middle to its side, in its own units. */
class Sprite(val x: Int, val y: Int, val w: Int, val h: Int, val reach: Float, sheetW: Int, sheetH: Int) {
    val u0 = (x + 0.5f) / sheetW; val u1 = (x + w - 0.5f) / sheetW; val v0 = (y + 0.5f) / sheetH; val v1 = (y + h - 0.5f) / sheetH
    val tall = h.toFloat() / w
}

/** Where everything is on a sheet of pictures, from the list that tools/art/sheets.py writes next to it. */
class Sheet(list: String, w: Int, h: Int) {
    private val all = list.trim().lines().associate { l -> val p = l.split(" "); p[0] to Sprite(p[1].toInt(), p[2].toInt(), p[3].toInt(), p[4].toInt(), p[5].toFloat(), w, h) }
    operator fun get(name: String): Sprite = all.getValue(name)
    fun find(name: String): Sprite? = all[name]
}
