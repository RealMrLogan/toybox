package io.github.realmrlogan.flapjack

/** The things a player can customise, in wardrobe tab order (character parts first). Saved by name, so order is free. */
enum class Slot(val title: String) {
    BODY("Body"), EYE("Eyes"), BEAK("Beaks"), WING("Wings"), HAT("Hats"), BACKGROUND("Background"), COIN("Coins"), OBSTACLE("Obstacles")
}

/**
 * One cosmetic. Colours by slot: body fill/eye, eye/wing/beak: free for the style to use, hat fill/trim, background sky/ground, coin fill/rim,
 * obstacle body/cap; [extra] is an optional third colour for patterns and decorations.
 * Each slot reads only its own shape field ([hat], [pattern], [scenery], [coinShape], [pillar], [eye], [wing], [beak]).
 */
class Cosmetic(
    val id: String, val slot: Slot, val name: String, val price: Int,
    val color: Int, val accent: Int, val extra: Int = 0,
    val hat: Hat = Hat.NONE,
    val pattern: BodyPattern = BodyPattern.PLAIN,
    val scenery: Scenery = Scenery.MOON,
    val coinShape: CoinShape = CoinShape.ROUND,
    val pillar: PillarPattern = PillarPattern.PLAIN,
    val eye: EyeStyle = EyeStyle.CLASSIC,
    val wing: WingShape = WingShape.CLASSIC,
    val beak: BeakShape = BeakShape.CLASSIC,
)

/** What the character wears; [hat] null = bare head. */
class Outfit(val body: Cosmetic, val eye: Cosmetic, val wing: Cosmetic, val beak: Cosmetic, val hat: Cosmetic?) {
    /** The outfit [look] gives for each character slot. */
    constructor(look: (Slot) -> Cosmetic) : this(look(Slot.BODY), look(Slot.EYE), look(Slot.WING), look(Slot.BEAK), look(Slot.HAT))
}

/** Gold coin for prices (tile badges, the Buy button), which stay gold whatever coin is worn. The coin total shows the worn coin. */
val GOLD_COIN = Cosmetic("icon_gold", Slot.COIN, "Gold", 0, Palette.SUN, Palette.SUN_DEEP)
