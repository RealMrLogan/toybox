package io.github.realmrlogan.jitterbox.scene

import android.content.res.AssetManager
import io.github.realmrlogan.jitterbox.play.Look
import io.github.realmrlogan.jitterbox.play.Place
import kotlin.math.min

private const val TALL = 11f      // blocks from the top of the screen to the bottom
private const val WIDE = 13f      // and at least so many across
private const val UNDER = 1.9f    // of them under the floor

/** Where things go on a screen of [w] by [h], with [safeLeft] and [safeRight] kept clear for a camera. [title] leaves room on the left for the buttons. */
class Layout(val w: Int, val h: Int, val dp: Float, val safeLeft: Float = 0f, val safeRight: Float = 0f, title: Boolean = false) {
    val unit = min(h / TALL, w / WIDE)
    val skipX = if (title) w * .70f else safeLeft + (w - safeLeft) * .30f
    val floor = h - unit * UNDER
}

/** Every picture for one place, one size of screen and one look. Slow to make, so not on the main thread. */
class Stage(assets: AssetManager, val layout: Layout, place: Place, look: Look, /** What was on before: whatever is the same is used again. */ had: Stage? = null) {
    private val same = had?.takeIf { it.layout.w == layout.w && it.layout.h == layout.h }
    val place: PlaceArt = same?.place?.takeIf { it.place == place } ?: PlaceArt(assets, place, layout.w, layout.h)
    val parts: PartArt = same?.parts?.takeIf { it.place == place } ?: PartArt(assets, place, layout.unit)
    val skip: SkipArt = same?.skip?.takeIf { it.look == look } ?: SkipArt(assets, look, layout.unit)
    val course = Course(parts)
}
