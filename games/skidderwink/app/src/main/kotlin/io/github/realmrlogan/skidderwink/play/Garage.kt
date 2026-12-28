package io.github.realmrlogan.skidderwink.play

/** The cars. Saved by their place here, so only ever add at the end. So many [stars] open one. They all drive the same. */
enum class Body(val title: String, val stars: Int) {
    BEAN("Jellybean", 0), BUG("Beetle", 0), TRUCK("Orange Truck", 6), DUCK("Quack", 12), SHOE("Sneaker", 20),
    BANANA("Banana Split", 28), CHEESE("Big Cheese", 37), BUS("Double Decker", 46), TUB("Rub-a-Dub", 56), ROCKET("Moonshot", 66),
    ;

    val model = "car-" + name.lowercase()
}

/** Paints. Saved by their place here, so only ever add at the end. */
enum class Coat(val title: String, val first: Int, val second: Int) {
    CHERRY("Cherry", 0xE8463A, 0xFFF1D6), SKY("Sky", 0x3F8FD6, 0xFFD24A), LIME("Lime", 0x6DB84A, 0xFFF1D6), SUNNY("Sunny", 0xFFC93C, 0xE8463A),
    GRAPE("Grape", 0x8A5CC2, 0xFFB65C), MINT("Mint", 0x46BFA6, 0xF46F6F), BUBBLEGUM("Bubblegum", 0xF288B4, 0x5B6FD0), MIDNIGHT("Midnight", 0x37427A, 0x7FE0D0),
}

data class Ride(val body: Body, val coat: Coat)

/** What the rivals drive in a race: nothing that a player has. */
fun rivals(mine: List<Ride>, seed: Int): List<Ride> {
    val bodies = Body.entries.filter { b -> mine.none { it.body == b } }
    val coats = Coat.entries.filter { c -> mine.none { it.coat == c } }
    return List(3) { Ride(bodies[(seed * 3 + it * 2) % bodies.size], coats[(seed + it * 2) % coats.size]) }
}
