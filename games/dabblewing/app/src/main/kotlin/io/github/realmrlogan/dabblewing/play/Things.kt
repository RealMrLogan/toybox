package io.github.realmrlogan.dabblewing.play

/** What happened, for the drawing and the sounds. Every name has a sound, so a new one needs a wav too. */
enum class What { SWOOP, FLOW, FLOW_ENDS, THUD, LAUNCH, DROP, SUN, KITE, BEAM, SHROOM, SKIM, SPLASH, POP, BUMP, ZAP, WHOOPS, RAIN_NEAR, BOSS_COMES, BOSS_HIT, BOSS_BEATEN, WON, LOST }

class Event { var what = What.DROP; var x = 0f; var y = 0f; var n = 0 }

/** Saved by its place in the list, so only add at the end. */
enum class ItemKind { DROP, SUN, KITE, BEAM }
class Item(val kind: ItemKind, val x: Float, val y: Float, val n: Int = 0) { var taken = false }

/** The Smudges. Saved by their place in the list, so only add at the end. */
enum class FoeKind(val title: String, val how: String) {
    BLOT("Blot", "Dive on it"), PUFF("Puff", "Dive through it"), PUDDLE("Slick", "Fly over it"), ZAP("Crackle", "Wait, then dash")
}
/** [x] and [y] are its middle; a puddle lies on the ground. */
class Foe(val kind: FoeKind, val x: Float, val y: Float, val phase: Float = 0f) { var gone = false; var goneAt = 0f }

const val ZAP_EVERY_S = 2.8f
const val ZAP_WARN_S = 0.8f
const val ZAP_S = 0.45f
/** Where a crackle is in its round: it warns first, then strikes. */
fun Foe.beat(time: Float) = (time + phase) % ZAP_EVERY_S
fun Foe.strikes(time: Float) = beat(time) > ZAP_EVERY_S - ZAP_S
fun Foe.warns(time: Float) = beat(time).let { it > ZAP_EVERY_S - ZAP_S - ZAP_WARN_S && it <= ZAP_EVERY_S - ZAP_S }

/** A stretch of something from [from] to [to]: a gap, deep snow, a pond with its [top], or rising air. */
class Stretch(val from: Float, val to: Float, val top: Float = 0f)
