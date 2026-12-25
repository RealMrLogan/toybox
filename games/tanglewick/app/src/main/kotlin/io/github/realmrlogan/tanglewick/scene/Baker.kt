package io.github.realmrlogan.tanglewick.scene

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.Rect
import io.github.realmrlogan.tanglewick.play.Ground
import io.github.realmrlogan.tanglewick.play.Run
import io.github.realmrlogan.tanglewick.play.World
import io.github.realmrlogan.tanglewick.play.seedOf

private const val SHEET = 48     // a texture on a world's sheet is three tiles square
private const val FRONT = 6      // a wall stands this many pixels tall
private const val FLOOR = 5 * SHEET
private const val WHOLE = 0; private const val LEVEL = 1; private const val BESIDE = 2; private const val OUTER = 3; private const val INNER = 4

/**
 * A maze's ground and walls, put together once into one picture with [padX] and [padY] tiles of wall all round it.
 * [over] is only the parts of walls that stand in front of whoever walks behind them.
 */
class Baker(private val atlas: Atlas, private val tiles: Bitmap, private val run: Run, val padX: Int, val padY: Int) {
    private val maze = run.maze; private val world = run.level.world
    private val across = maze.w + 2 * padX; private val down = maze.h + 2 * padY
    val ground: Bitmap = Bitmap.createBitmap(across * TILE, down * TILE, Bitmap.Config.ARGB_8888)
    val over: Bitmap = Bitmap.createBitmap(across * TILE, down * TILE, Bitmap.Config.ARGB_8888)
    private val low = Canvas(ground); private val high = Canvas(over)
    private val src = Rect(); private val dst = Rect()
    private val plain = Paint().apply { isFilterBitmap = false }
    private val shade = Paint().apply { color = Color.argb(74, 42, 26, 74) }
    private val clear = Paint().apply { xfermode = PorterDuffXfermode(PorterDuff.Mode.CLEAR) }
    private val decoLow = Array(6) { atlas["deco/${world.ordinal}/$it"] }; private val decoHigh = Array(4) { atlas["top/${world.ordinal}/$it"] }
    private val quick = atlas["quick"]; private val ice = atlas["ice"]; private val wet = atlas["wet"]; private val rubble = atlas["rubble"]
    private var walls = run.walls

    init { ground.setHasAlpha(false); bake(0, 0, across, down) }

    /** Mends the picture where walls have fallen since it was last looked at. */
    fun keepUp() {
        if (walls == run.walls) return
        walls = run.walls
        for (i in 0 until maze.size) if (run.rubble[i] && !mended[i]) { mended[i] = true; bake(maze.x(i) + padX - 2, maze.y(i) + padY - 2, maze.x(i) + padX + 3, maze.y(i) + padY + 3) }
    }
    private val mended = BooleanArray(maze.size)

    private fun tile(x: Int, y: Int) = maze.at(x - padX, y - padY)
    private fun wall(x: Int, y: Int): Boolean { val a = x - padX; val b = y - padY; return a < 0 || b < 0 || a >= maze.w || b >= maze.h || !maze.open[maze.at(a, b)] }
    private fun copy(c: Canvas, sx: Int, sy: Int, w: Int, h: Int, x: Int, y: Int) { src.set(sx, sy, sx + w, sy + h); dst.set(x, y, x + w, y + h); c.drawBitmap(tiles, src, dst, plain) }

    private fun bake(x0: Int, y0: Int, x1: Int, y1: Int) {
        for (c in arrayOf(low, high)) { c.save(); c.clipRect(x0 * TILE, y0 * TILE, x1 * TILE, y1 * TILE) }
        high.drawPaint(clear)
        for (y in y0 - 1 until y1 + 1) for (x in x0 - 1 until x1 + 1) floor(x, y)
        for (y in y0 - 1 until y1 + 1) for (x in x0 - 1 until x1 + 1) if (wall(x, y)) block(x, y)
        // What stands above an open tile hides whoever is on it.
        for (y in y0 - 1 until y1 + 1) for (x in x0 until x1) if (wall(x, y) && !wall(x, y - 1)) { src.set(x * TILE, y * TILE - FRONT, (x + 1) * TILE, y * TILE); high.drawBitmap(ground, src, src, plain) }
        low.restore(); high.restore()
    }

    private fun floor(x: Int, y: Int) {
        val px = x * TILE; val py = y * TILE
        copy(low, FLOOR + Math.floorMod(x, 3) * TILE, Math.floorMod(y, 3) * TILE, TILE, TILE, px, py)
        if (wall(x, y)) return
        val i = tile(x, y)
        when (maze.ground[i]) { Ground.QUICK -> quick; Ground.ICE -> ice; Ground.TIDE -> wet; else -> null }?.let { atlas.put(low, it, px.toFloat(), py.toFloat()) }
        if (run.rubble[i]) atlas.middle(low, rubble, px + 8f, py + 9f)
        else if (maze.ground[i] == Ground.PLAIN && !maze.coin[i] && i != maze.gate && i != maze.start) {
            val r = seedOf(i, 31)
            if (r % 7 == 0L) atlas.stand(low, decoLow[(r / 7 % 6).toInt()], px + 4f + r / 50 % 9, py + 8f + r / 500 % 7)
        }
        if (wall(x, y - 1)) low.drawRect(px.toFloat(), py.toFloat(), px + 16f, py + 3f, shade)
        if (wall(x - 1, y)) low.drawRect(px.toFloat(), py + if (wall(x, y - 1)) 3f else 0f, px + 2f, py + 16f, shade)
    }

    private fun block(x: Int, y: Int) {
        val tx = Math.floorMod(x, 3) * TILE; val ty = Math.floorMod(y, 3) * TILE
        for (q in 0..3) {
            val right = q and 1; val low_ = q shr 1; val sx = if (right == 1) 1 else -1; val sy = if (low_ == 1) 1 else -1
            val v = wall(x, y + sy); val h = wall(x + sx, y); val d = wall(x + sx, y + sy)
            val s = if (!v && !h) OUTER else if (!v) LEVEL else if (!h) BESIDE else if (!d) INNER else WHOLE
            val px = x * TILE + right * 8; val py = y * TILE + low_ * 8
            if (!v && low_ == 1) copy(low, (if (h) 0 else if (right == 1) 2 else 1) * SHEET + tx + right * 8, SHEET + (if (h) 0 else if (right == 1) 2 else 1) * FRONT, 8, FRONT, px, (y + 1) * TILE - FRONT)
            copy(low, s * SHEET + tx + right * 8, ty + low_ * 8, 8, 8, px, py - FRONT)
        }
        val r = seedOf(x + 100, y + 100)
        if (r % 6 == 0L && wall(x, y + 1) && wall(x + 1, y) && wall(x - 1, y) || r % 13 == 0L) atlas.stand(low, decoHigh[(r / 7 % 4).toInt()], x * TILE + 8f, y * TILE + 6f)
    }
}
