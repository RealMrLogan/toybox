package io.github.realmrlogan.hopstitch.scene

import android.opengl.GLES30.*
import io.github.realmrlogan.hopstitch.play.CHART_HIGH
import io.github.realmrlogan.hopstitch.play.CHART_WIDE
import io.github.realmrlogan.hopstitch.play.Jumper
import java.nio.ByteBuffer
import java.nio.ByteOrder

/** A picture as rows of red, green, blue and alpha bytes. */
class Picture(val wide: Int, val high: Int, val bytes: ByteBuffer)

private const val STITCH = 16   // pixels of the jumper's picture for each stitch
private const val TILE = 8      // stitches across the plain picture

/** Knits [j]: its chart, in the light of the plain [stitches]. */
fun knitted(j: Jumper, stitches: Picture): Picture {
    val w = CHART_WIDE * STITCH; val h = CHART_HIGH * STITCH
    val out = ByteBuffer.allocateDirect(w * h * 4).order(ByteOrder.nativeOrder())
    val step = stitches.wide / (TILE * STITCH)
    for (y in 0 until h) for (x in 0 until w) {
        val color = if (j.pattern.second(x / STITCH, y / STITCH)) j.second.color else j.main.color
        val light = stitches.bytes.get((y * step % stitches.high * stitches.wide + x * step % stitches.wide) * 4).toInt() and 255
        for (k in 2 downTo 0) out.put(((color shr 8 * k and 255) * light / 255).toByte())
        out.put(-1)
    }
    out.flip()
    return Picture(w, h, out)
}

/** Puts [p] on the graphics card and returns its number there. [round] says whether it repeats up and down as well as across. */
fun upload(p: Picture, round: Boolean): Int {
    val id = IntArray(1)
    glGenTextures(1, id, 0)
    glBindTexture(GL_TEXTURE_2D, id[0])
    glTexImage2D(GL_TEXTURE_2D, 0, GL_RGBA8, p.wide, p.high, 0, GL_RGBA, GL_UNSIGNED_BYTE, p.bytes)
    glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_S, GL_REPEAT)
    glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_T, if (round) GL_REPEAT else GL_CLAMP_TO_EDGE)
    glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, GL_LINEAR_MIPMAP_LINEAR)
    glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, GL_LINEAR)
    glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAX_LEVEL, 4) // smaller ones would mix the strips of a ground picture
    glGenerateMipmap(GL_TEXTURE_2D)
    return id[0]
}
