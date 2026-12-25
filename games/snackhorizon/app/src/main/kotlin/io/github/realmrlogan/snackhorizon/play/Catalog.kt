package io.github.realmrlogan.snackhorizon.play

/**
 * The places the black hole outgrows. The journey runs through the first five, smallest first; the rest are side trips
 * of one stage each, opened by [starsNeeded] stars.
 *
 * [level]: how good its rivals are. [streets]: things keep off a road grid, and traffic uses it.
 * [turns]: the whole stage circles its middle, like a solar system. [rains]: sweets keep falling from the sky.
 * [floats]: things drift above the ground. [music]: its tune.
 */
enum class Stage(
    val title: String,
    val level: Int,
    val streets: Boolean = false,
    val trafficSpeed: Float = 0f,
    val turns: Boolean = false,
    val rains: Boolean = false,
    val floats: Boolean = false,
    val starsNeeded: Int = 0,
    val music: String = "sunny",
) {
    TOWN("Town", 0, streets = true, trafficSpeed = 2.6f),
    CITY("City", 1, streets = true, trafficSpeed = 4.8f),
    WORLD("World", 2),
    SOLAR("Solar system", 3, turns = true, floats = true, music = "space"),
    GALAXY("Galaxy", 4, floats = true, music = "space"),
    // A player who only ever drifts can earn 5 stars on the journey and 1 on each side trip, so these all open for them too.
    PLAYROOM("Playroom", 1, starsNeeded = 3, music = "playful"),
    SEA("Sea", 2, starsNeeded = 5, music = "playful"),
    CANDY("Candy land", 5, rains = true, starsNeeded = 7, music = "playful"),
    ;

    val sideTrip get() = starsNeeded > 0
    val next get() = if (this < GALAXY) entries[ordinal + 1] else null
    val kinds by lazy { KINDS.filter { it.stage == this } }
}

/**
 * How a thing gets about: along the pavement, along the road, by running from holes that could swallow it, in short
 * wound-up bursts, in a shoal, or not at all.
 */
enum class Moves { NO, WALKS, DRIVES, FLEES, DASHES, SWIMS }

/**
 * One sort of thing to swallow; [id] is also its model's file name. [size] is the first hole size (1..6) it fits,
 * [radius] its footprint, and [count] how many a stage has. [fact] goes in the collection book.
 */
class Kind(
    val stage: Stage, val id: String, val title: String, val size: Int, val radius: Float, val height: Float, val count: Int,
    val fact: String, val moves: Moves = Moves.NO,
) {
    val mass = MASS[size - 1]

    /** Its place on the stage's page of the book, and its bit in what has been tasted. */
    val spot by lazy { stage.kinds.indexOf(this) }

    /** How far above the ground it stays until it is swallowed. */
    val hover get() = if (moves == Moves.SWIMS) 1.6f else 0f

    /** Sends out waves that push away holes too small to swallow it. */
    val pushes get() = id == "quasar"
}

/** Mass of one thing, by size. */
private val MASS = intArrayOf(1, 3, 7, 16, 34, 70)

val KINDS: List<Kind> = listOf(
    Kind(Stage.TOWN, "cone", "Traffic cone", 1, 0.36f, 0.7f, 60, "Orange, so nobody misses it."),
    Kind(Stage.TOWN, "person", "Person", 1, 0.52f, 1.4f, 90, "Mostly water, and very wobbly.", Moves.WALKS),
    Kind(Stage.TOWN, "dog", "Dog", 1, 0.48f, 0.6f, 40, "Can hear sounds that people can't.", Moves.FLEES),
    Kind(Stage.TOWN, "mailbox", "Mailbox", 1, 0.42f, 1.3f, 50, "Full of birthday cards."),
    Kind(Stage.TOWN, "bush", "Flower bush", 2, 1.00f, 1.3f, 32, "Bees love it."),
    Kind(Stage.TOWN, "bench", "Park bench", 2, 1.10f, 1.2f, 32, "The best seat in town."),
    Kind(Stage.TOWN, "tree", "Tree", 2, 1.20f, 3.1f, 32, "Breathes in what you breathe out."),
    Kind(Stage.TOWN, "pine", "Pine tree", 2, 1.05f, 3.1f, 32, "Stays green all winter."),
    Kind(Stage.TOWN, "car", "Car", 3, 1.75f, 1.4f, 34, "Has about 30,000 parts.", Moves.DRIVES),
    Kind(Stage.TOWN, "tractor", "Tractor", 3, 1.85f, 2.4f, 22, "Slow, strong and muddy."),
    Kind(Stage.TOWN, "shed", "Garden shed", 3, 1.80f, 2.8f, 22, "Smells of old flowerpots."),
    Kind(Stage.TOWN, "house", "House", 4, 2.60f, 3.9f, 17, "Someone left a light on."),
    Kind(Stage.TOWN, "cottage", "Blue cottage", 4, 2.50f, 3.8f, 17, "A small house with a big garden."),
    Kind(Stage.TOWN, "barn", "Barn", 5, 3.60f, 5.0f, 8, "The hay is the best bit."),
    Kind(Stage.TOWN, "windmill", "Windmill", 5, 3.50f, 7.6f, 8, "Wind turns it, and it grinds the flour."),
    Kind(Stage.TOWN, "church", "Clock tower hall", 6, 4.80f, 11.1f, 4, "You can hear its bell all over town."),
    Kind(Stage.TOWN, "water-tower", "Water tower", 6, 4.40f, 14.1f, 4, "Up high, so water runs down to every tap."),

    Kind(Stage.CITY, "hydrant", "Fire hydrant", 1, 0.50f, 1.4f, 130, "Firefighters plug their hoses in here."),
    Kind(Stage.CITY, "traffic-light", "Traffic light", 1, 0.60f, 2.1f, 110, "Red at the top, green at the bottom."),
    Kind(Stage.CITY, "bus-stop", "Bus stop", 2, 1.15f, 1.7f, 80, "Wait here. It won't be long."),
    Kind(Stage.CITY, "taxi", "Taxi", 2, 1.30f, 1.2f, 50, "Many cities paint theirs yellow.", Moves.DRIVES),
    Kind(Stage.CITY, "bus", "Bus", 3, 1.90f, 1.6f, 25, "Carries as many people as 40 cars or so.", Moves.DRIVES),
    Kind(Stage.CITY, "fire-engine", "Fire engine", 3, 1.90f, 1.5f, 25, "Its ladder reaches the seventh floor.", Moves.DRIVES),
    Kind(Stage.CITY, "shop", "Corner shop", 4, 2.60f, 4.2f, 17, "Open late. Closed now."),
    Kind(Stage.CITY, "apartments", "Apartments", 4, 2.70f, 7.0f, 17, "Lots of homes in one stack."),
    Kind(Stage.CITY, "crane", "Building crane", 5, 3.70f, 10.5f, 8, "Lifts whole pieces of buildings."),
    Kind(Stage.CITY, "office", "Office tower", 5, 3.50f, 10.1f, 8, "Every window has a desk behind it."),
    Kind(Stage.CITY, "stadium", "Stadium", 6, 4.90f, 3.8f, 4, "Room for a whole town of fans."),
    Kind(Stage.CITY, "skyscraper", "Skyscraper", 6, 4.80f, 14.4f, 4, "The top sways a little in the wind."),

    Kind(Stage.WORLD, "sailboat", "Sailing boat", 1, 0.65f, 1.4f, 120, "Goes anywhere, as long as there's wind."),
    Kind(Stage.WORLD, "whale", "Whale", 1, 0.85f, 1.0f, 120, "Comes up to breathe, just like you.", Moves.FLEES),
    Kind(Stage.WORLD, "forest", "Forest", 2, 1.20f, 1.4f, 65, "Home to most kinds of land animals."),
    Kind(Stage.WORLD, "iceberg", "Iceberg", 2, 1.30f, 1.2f, 65, "Most of it hides under the water."),
    Kind(Stage.WORLD, "village", "Village", 3, 1.90f, 0.9f, 33, "Everyone here knows everyone."),
    Kind(Stage.WORLD, "volcano", "Volcano", 3, 1.90f, 3.6f, 33, "A mountain with hot melted rock inside."),
    Kind(Stage.WORLD, "mountain", "Mountain", 4, 2.60f, 2.9f, 17, "The higher you go, the colder it gets."),
    Kind(Stage.WORLD, "island", "Treasure island", 4, 2.70f, 1.3f, 17, "Water on every side."),
    Kind(Stage.WORLD, "metropolis", "Whole city", 5, 3.70f, 3.3f, 8, "A city that kept growing."),
    Kind(Stage.WORLD, "desert", "Desert", 5, 3.70f, 1.7f, 8, "Hot by day, cold by night."),
    Kind(Stage.WORLD, "polar-cap", "Frozen north", 6, 4.80f, 2.4f, 4, "Ice that is thousands of years old."),
    Kind(Stage.WORLD, "continent", "Continent", 6, 4.90f, 1.6f, 4, "Earth has seven. Well, six now."),

    Kind(Stage.SOLAR, "satellite", "Satellite", 1, 0.75f, 0.5f, 120, "Sends phone calls and maps round the world."),
    Kind(Stage.SOLAR, "rocket", "Rocket", 1, 0.80f, 1.7f, 120, "Needs 11 km a second to leave Earth."),
    Kind(Stage.SOLAR, "asteroid", "Asteroid", 2, 1.10f, 1.4f, 65, "A rock left over from making planets."),
    Kind(Stage.SOLAR, "comet", "Comet", 2, 1.30f, 0.8f, 65, "A dirty snowball with a long bright tail."),
    Kind(Stage.SOLAR, "space-station", "Space station", 3, 1.90f, 1.8f, 33, "People live here and float to breakfast."),
    Kind(Stage.SOLAR, "moon", "Moon", 3, 1.70f, 3.4f, 33, "Pulls on the sea and makes the tides."),
    Kind(Stage.SOLAR, "red-planet", "Rusty planet", 4, 2.30f, 4.5f, 11, "Mars is red because it's rusty."),
    Kind(Stage.SOLAR, "ice-planet", "Ice planet", 4, 2.50f, 4.8f, 11, "Freezing cold and very windy."),
    Kind(Stage.SOLAR, "home-planet", "Home planet", 4, 2.70f, 4.0f, 11, "The only place we know with snacks."),
    Kind(Stage.SOLAR, "ringed-planet", "Ringed planet", 5, 3.70f, 3.4f, 8, "Its rings are bits of ice and rock."),
    Kind(Stage.SOLAR, "gas-giant", "Gas giant", 5, 3.40f, 6.7f, 8, "All cloud. There's nowhere to stand."),
    Kind(Stage.SOLAR, "twin-suns", "Twin suns", 6, 4.80f, 5.5f, 4, "Two stars that circle each other."),
    Kind(Stage.SOLAR, "sun", "Sun", 6, 4.90f, 8.9f, 4, "A million Earths would fit inside."),

    Kind(Stage.GALAXY, "red-dwarf", "Little red star", 1, 0.60f, 0.9f, 120, "Small, cool, and the most common star."),
    Kind(Stage.GALAXY, "blue-star", "Big blue star", 1, 0.85f, 1.1f, 120, "The hottest stars are blue, not red."),
    Kind(Stage.GALAXY, "pulsar", "Pulsar", 2, 1.20f, 3.6f, 65, "Spins as it flashes, like a lighthouse."),
    Kind(Stage.GALAXY, "planet-family", "Solar system", 2, 1.30f, 0.5f, 65, "Planets that all share one star."),
    Kind(Stage.GALAXY, "star-cluster", "Star cluster", 3, 1.80f, 2.1f, 33, "Stars that were born together."),
    Kind(Stage.GALAXY, "nebula", "Nebula", 3, 1.90f, 2.2f, 33, "A cloud where new stars are made."),
    Kind(Stage.GALAXY, "dwarf-galaxy", "Baby galaxy", 4, 2.50f, 0.6f, 17, "A little galaxy with fewer stars than ours."),
    Kind(Stage.GALAXY, "ring-galaxy", "Ring galaxy", 4, 2.70f, 0.9f, 17, "A hoop of stars with a gap inside."),
    Kind(Stage.GALAXY, "spiral-galaxy", "Spiral galaxy", 5, 3.60f, 0.9f, 8, "We live in one, called the Milky Way."),
    Kind(Stage.GALAXY, "quasar", "Quasar", 5, 3.70f, 9.3f, 8, "A giant black hole having its dinner."),
    Kind(Stage.GALAXY, "galaxy-crash", "Colliding galaxies", 6, 4.70f, 2.4f, 4, "Galaxies can crash, and their stars miss."),
    Kind(Stage.GALAXY, "universe", "The whole universe", 6, 4.90f, 10.8f, 4, "Everything there is. You ate it."),

    Kind(Stage.PLAYROOM, "marble", "Marble", 1, 0.50f, 1.0f, 80, "A swirl of colour, frozen in glass."),
    Kind(Stage.PLAYROOM, "toy-block", "Toy block", 1, 0.60f, 0.9f, 80, "Hurts the most when you step on it."),
    Kind(Stage.PLAYROOM, "windup-mouse", "Wind-up mouse", 1, 0.60f, 0.6f, 80, "A spring inside makes it run.", Moves.DASHES),
    Kind(Stage.PLAYROOM, "rubber-duck", "Rubber duck", 2, 1.10f, 1.8f, 65, "Thousands once fell off a ship and floated away."),
    Kind(Stage.PLAYROOM, "spinning-top", "Spinning top", 2, 1.20f, 2.6f, 65, "Stands up only while it spins."),
    Kind(Stage.PLAYROOM, "toy-robot", "Toy robot", 3, 1.80f, 4.9f, 33, "Beep. Boop. Bye.", Moves.DASHES),
    Kind(Stage.PLAYROOM, "drum", "Drum", 3, 1.80f, 2.5f, 33, "The grown-ups won't miss it."),
    Kind(Stage.PLAYROOM, "teddy", "Teddy bear", 4, 2.60f, 5.7f, 17, "Named after a president, Teddy Roosevelt."),
    Kind(Stage.PLAYROOM, "toy-boat", "Toy boat", 4, 2.60f, 3.1f, 17, "Captain of the bath."),
    Kind(Stage.PLAYROOM, "rocking-horse", "Rocking horse", 5, 3.60f, 5.0f, 8, "Gallops all day and gets nowhere."),
    Kind(Stage.PLAYROOM, "toy-train", "Toy train", 5, 3.70f, 3.2f, 8, "All aboard for the black hole."),
    Kind(Stage.PLAYROOM, "toy-castle", "Toy castle", 6, 4.90f, 7.6f, 4, "The knights are only this big."),
    Kind(Stage.PLAYROOM, "dollhouse", "Dollhouse", 6, 4.80f, 9.0f, 4, "A house inside a house."),

    Kind(Stage.SEA, "small-fish", "Little fish", 1, 0.55f, 0.8f, 120, "Swims in a shoal, so it's hard to catch.", Moves.SWIMS),
    Kind(Stage.SEA, "shell", "Shell", 1, 0.50f, 0.6f, 60, "Somebody small used to live here."),
    Kind(Stage.SEA, "starfish", "Starfish", 1, 0.65f, 0.3f, 60, "Can grow a new arm."),
    Kind(Stage.SEA, "crab", "Crab", 2, 1.10f, 1.3f, 65, "Walks sideways, and fast.", Moves.FLEES),
    Kind(Stage.SEA, "coral", "Coral", 2, 1.20f, 2.3f, 65, "Looks like a plant, but it's animals."),
    Kind(Stage.SEA, "turtle", "Sea turtle", 3, 1.80f, 1.4f, 33, "Can live as long as you can.", Moves.FLEES),
    Kind(Stage.SEA, "clam", "Giant clam", 3, 1.80f, 1.9f, 33, "Too heavy for a person to lift."),
    Kind(Stage.SEA, "dolphin", "Dolphin", 4, 2.60f, 3.2f, 17, "Sleeps with half its brain awake."),
    Kind(Stage.SEA, "treasure-chest", "Treasure chest", 4, 2.50f, 3.2f, 17, "The pirates aren't coming back for it."),
    Kind(Stage.SEA, "octopus", "Octopus", 5, 3.60f, 3.6f, 8, "Has three hearts and blue blood."),
    Kind(Stage.SEA, "submarine", "Submarine", 5, 3.70f, 5.5f, 8, "A boat that sinks on purpose."),
    Kind(Stage.SEA, "shipwreck", "Shipwreck", 6, 4.90f, 7.2f, 4, "Fish live in it now."),
    Kind(Stage.SEA, "blue-whale", "Blue whale", 6, 4.80f, 4.3f, 4, "The biggest animal that has ever lived."),

    Kind(Stage.CANDY, "jelly-bean", "Jelly bean", 1, 0.50f, 0.6f, 80, "It takes a week or more to make one."),
    Kind(Stage.CANDY, "gumdrop", "Gumdrop", 1, 0.60f, 0.8f, 80, "Soft in the middle, sugar all over."),
    Kind(Stage.CANDY, "strawberry", "Strawberry", 1, 0.60f, 1.3f, 80, "Wears its seeds on the outside."),
    Kind(Stage.CANDY, "cupcake", "Cupcake", 2, 1.10f, 2.6f, 65, "A cake just for you."),
    Kind(Stage.CANDY, "lollipop", "Lollipop", 2, 1.10f, 3.4f, 65, "Hundreds of licks long."),
    Kind(Stage.CANDY, "doughnut", "Doughnut", 3, 1.80f, 1.2f, 33, "Already has a hole."),
    Kind(Stage.CANDY, "ice-cream", "Ice cream", 3, 1.80f, 3.7f, 33, "Eat it before it melts."),
    Kind(Stage.CANDY, "cake", "Birthday cake", 4, 2.60f, 3.4f, 17, "Make a wish first."),
    Kind(Stage.CANDY, "gingerbread-house", "Gingerbread house", 4, 2.70f, 3.4f, 17, "Nobody home but the icing."),
    Kind(Stage.CANDY, "jelly", "Jelly", 5, 3.60f, 5.6f, 8, "Wobbles before you even touch it."),
    Kind(Stage.CANDY, "chocolate-fountain", "Chocolate fountain", 5, 3.60f, 7.1f, 8, "Goes round and round for ever."),
    Kind(Stage.CANDY, "candy-castle", "Candy castle", 6, 4.90f, 7.8f, 4, "The king has a toothache."),
    Kind(Stage.CANDY, "wedding-cake", "Wedding cake", 6, 4.70f, 8.5f, 4, "Save a slice for the guests."),
)
