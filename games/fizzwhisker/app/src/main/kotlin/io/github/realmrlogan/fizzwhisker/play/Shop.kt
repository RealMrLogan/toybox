package io.github.realmrlogan.fizzwhisker.play

/** How a suit or a jet is come by when it isn't bought. */
enum class Won(val line: String) { BALL("Tune the Hamster Ball"), STOMPER("Tune the Stomper"), COPTER("Tune the Pedal Copter"), SCOOTER("Tune the Scooter"), BOOTH("Tune the Zip Booth"), WHALE("Tune the Whale"), FLATT("Beat Doctor Flatt"), ISSUE10("Reach issue 10"), VOLUME2("Reach volume 2"), DAYS("Win 10 daily stars") }

/** Something to wear. Only for looks. Saved by its place in the list, so only add at the end. */
interface Wear { val title: String; val price: Int; val won: Won? }

enum class Suit(override val title: String, override val price: Int, override val won: Won? = null) : Wear {
    CAPTAIN("The Captain", 0), MIDNIGHT("Midnight", 300), BANDIT("Bandit", 450), BEE("Bumble", 0, Won.COPTER), CHEF("Chef Whiskers", 700), NINJA("Ninja", 1000), DIVER("Deep Diver", 1300),
    PIRATE("Pirate", 0, Won.WHALE), DJ("DJ Squeak", 0, Won.SCOOTER), WIZARD("Wizard", 0, Won.BOOTH), SLEUTH("Sleuth", 1700), DISCO("Disco", 0, Won.BALL), SHARK("Shark", 2200), DINO("Dino", 2800), KNIGHT("Knight", 3400),
    ASTRO("Astronaut", 4000), ROBOT("Robot", 0, Won.STOMPER), ROYAL("Royal", 6000), GOLDEN("Golden", 0, Won.FLATT), INKLING("Ink Sketch", 0, Won.VOLUME2),
}

enum class Jet(override val title: String, override val price: Int, override val won: Won? = null) : Wear {
    COLA("Cola", 0), ORANGE("Orange", 150), LIME("Lime", 250), GRAPE("Grape", 400), CHERRY("Cherry", 600), LAGOON("Blue Lagoon", 850), BUBBLEGUM("Bubblegum", 1200), COCOA("Hot Cocoa", 1600),
    FROST("Frost", 2100), INK("Ink", 2700), RAINBOW("Rainbow", 0, Won.ISSUE10), GOLD("Liquid Gold", 0, Won.DAYS),
}

/** Helps on every run. Two can be worn at a time. Saved by its place in the list. */
enum class Gadget(val title: String, val line: String, val price: Int) {
    MAGNET("Cap Magnet", "Caps close by come to you.", 250),
    BUBBLE("Big Bubble", "Every place starts with a bubble.", 500),
    CORKS("Slow Corks", "Corks take their time.", 350),
    LUCKY("Lucky Crates", "Twice as many crates.", 600),
    FOAM("Foam Friends", "5 caps for each robot you foam.", 400),
    SHAKE("Spare Bottle", "Start with a shaken bottle.", 700),
    HEADSTART("Head Start", "Take off with FIZZ TIME.", 900),
    LONG("Extra Fizzy", "FIZZ TIME lasts half as long again.", 1000),
    WHISKERS("Long Whiskers", "More close shaves, and more caps for them.", 800),
    SOFT("Big Bang", "Losing a bubble or ride pops every trap.", 1200),
}

/** What the three steps of tuning do to every ride, and what they cost. */
val TUNING = arrayOf("Caps close by come to you", "Takes one extra knock", "Double caps, and pops every trap when it comes")
val TUNE_PRICE = intArrayOf(200, 500, 1000)
