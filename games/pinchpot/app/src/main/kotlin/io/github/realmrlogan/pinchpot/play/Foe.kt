package io.github.realmrlogan.pinchpot.play

/** The dried-out Crumbles. Saved by its place in the list, so only add at the end. [cost] is what it takes from a wave's budget. */
enum class FoeKind(val title: String, val hp: Float, val armour: Float, val speed: Float, val cost: Float, val about: String) {
    CRUMB("Crumb", 10f, 0f, 0.21f, 1f, "Dry and peckish"),
    THIMBLE("Thimble", 10f, 19f, 0.21f, 2f, "Hides under a hat"),
    SCUTTLE("Scuttle", 6f, 0f, 0.52f, 1.5f, "Runs"),
    BUTTON("Buttons", 11f, 26f, 0.19f, 3f, "Its shield stops pellets"),
    SPRING("Spring", 13f, 0f, 0.36f, 2.5f, "Hops over the first thing it meets"),
    BRICK("Brick", 78f, 0f, 0.14f, 6f, "Slow. Flattens things"),
    TWOLUMP("Twolump", 22f, 0f, 0.20f, 3.5f, "Falls into two Crumbs"),
    FLUTTER("Flutter", 9f, 0f, 0.23f, 2.5f, "Flies over everything"),
    DRUMMER("Drummer", 18f, 0f, 0.19f, 4f, "Hurries the others along");

    companion object { val ALL = entries.toTypedArray() }
}

/** One Crumble. They live in a fixed array and are used again. */
class Foe {
    var live = false
    var kind = FoeKind.CRUMB; var row = 0
    /** In tiles, along the row: 0 is the middle of the first tile. It walks towards 0. */
    var x = 0f
    var hp = 0f; var armour = 0f
    var slow = 0f; var hurry = 0f
    /** Tiles still to be blown back. */
    var pushed = 0f
    var biting = false; var bite = 0f
    /** A Spring's hop: from 1 to 0, or -1 once it has landed. */
    var hop = 0f; var hopFrom = 0f; var hopTo = 0f
    var hurt = 9f; var age = 0f

    fun set(k: FoeKind, r: Int, at: Float, tough: Float) {
        live = true; kind = k; row = r; x = at; hp = k.hp * tough; armour = k.armour * tough
        slow = 0f; hurry = 0f; pushed = 0f; biting = false; bite = 0f; hop = 0f; hurt = 9f; age = 0f
    }
    val health get() = hp + armour
    val flies get() = kind == FoeKind.FLUTTER
}

enum class ShotKind { PELLET, LOB, MARBLE, BOULDER }

class Shot {
    var live = false; var kind = ShotKind.PELLET; var row = 0; var x = 0f
    /** Where a lob comes from and lands, and how far along it is, from 0 to 1. */
    var from = 0f; var to = 0f; var t = 0f
    /** Who a rolling ball has bowled over already: one bit for each place in the array of foes. */
    var hitA = 0L; var hitB = 0L; var hitBoss = false
}

/** A lump of clay to pick up. It comes to the player by itself after a while. */
class Lump { var live = false; var x = 0f; var y = 0f; var age = 0f; var worth = 1 }
