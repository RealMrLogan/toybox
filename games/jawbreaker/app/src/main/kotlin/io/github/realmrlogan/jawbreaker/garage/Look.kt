package io.github.realmrlogan.jawbreaker.garage

import io.github.realmrlogan.jawbreaker.run.Worlds

/** Where something is worn. Choices are saved by the names in here and in the lists below, so none may be renamed. */
enum class Slot(val title: String) { PAINT("Paint"), MARK("Mark"), HAT("Hat"), WHEELS("Wheels"), FLAME("Flame"), TEETH("Teeth") }

/** What it takes to wear something. */
sealed interface Need {
    /** For everyone from the start. */
    data object Nothing : Need
    data class Bolts(val price: Int) : Need
    data class Gears(val count: Int) : Need
    data class Stars(val count: Int) : Need
    data class Crowns(val count: Int) : Need
    data class Metres(val count: Int) : Need
    /** A part fitted to its last level at least once. */
    data class Full(val part: Part) : Need
    /** The boss of a world, counted from 0. */
    data class Boss(val world: Int) : Need
    /** A tier of the scrap run. */
    data class Tier(val count: Int) : Need
    /** Daily and weekly runs won, and rebuilds. */
    data class Days(val count: Int) : Need
    data class Weeks(val count: Int) : Need
    data class Rank(val count: Int) : Need
}

/** Something to wear, just for looks. */
sealed interface Wear {
    val name: String
    val title: String
    val need: Need
    val slot: Slot
}

/** Paint, by its [light] and [dark]. */
enum class Coat(override val title: String, light: Long, dark: Long, override val need: Need) : Wear {
    YELLOW("Works yellow", 0xFFF7C11E, 0xFFB4760A, Need.Nothing),
    RED("Red lead", 0xFFE2503A, 0xFF7A1C14, Need.Gears(3)),
    BLUE("Blue steel", 0xFF4FA3E0, 0xFF1C4A78, Need.Gears(10)),
    GREEN("Machine green", 0xFF7CC24F, 0xFF2F6426, Need.Gears(20)),
    PINK("Bubblegum", 0xFFF07FB4, 0xFF8E2C60, Need.Gears(34)),
    CHROME("Chrome", 0xFFEAF1F6, 0xFF7C8B98, Need.Gears(50)),
    GOLD("Gold", 0xFFFFE27A, 0xFFC07A12, Need.Gears(80)),
    FROST("Frost", 0xFFA9F0FF, 0xFF2E7C9C, Need.Gears(120)),
    VIOLET("Violet", 0xFFB98CFF, 0xFF4A2590, Need.Gears(160)),
    MIDNIGHT("Midnight", 0xFF4C5A86, 0xFF141A33, Need.Bolts(600)),
    LAVA("Lava", 0xFFFF7A2E, 0xFF3A0D08, Need.Boss(1)),
    TOXIC("Toxic", 0xFFD2F03C, 0xFF3B5A08, Need.Boss(3)),
    BRASS("Brass plate", 0xFFE9B85A, 0xFF5E3A10, Need.Full(Part.ARMOUR)),
    SUNRISE("Sunrise", 0xFFFFB35C, 0xFFB3366B, Need.Days(3)),
    STEALTH("Stealth", 0xFF3B4047, 0xFF0C0E11, Need.Tier(2));

    val light = light.toInt(); val dark = dark.toInt()
    override val slot get() = Slot.PAINT
}

/** A pattern on the bodywork. */
enum class Mark(override val title: String, override val need: Need) : Wear {
    NONE("Plain", Need.Nothing),
    STRIPE("Racing stripe", Need.Bolts(150)),
    FIRE("Hot rod", Need.Bolts(400)),
    CHECKS("Chequers", Need.Stars(20)),
    BOLT("Lightning", Need.Stars(60)),
    STARS("Stars", Need.Stars(150)),
    RUST("Rust", Need.Boss(0)),
    SKULL("Skull", Need.Boss(2)),
    WAVES("Waves", Need.Boss(4)),
    SNOW("Snowflakes", Need.Boss(6)),
    HAZARD("Hazard", Need.Crowns(5)),
    PATCHES("Patchwork", Need.Full(Part.PADDING)),
    TALLY("Tally", Need.Tier(1)),
    SUNBURST("Sunburst", Need.Days(1)),
    COGS("Cogwork", Need.Rank(1));

    override val slot get() = Slot.MARK
}

/** Something on the roof of the cab. */
enum class Hat(override val title: String, override val need: Need) : Wear {
    NONE("Bare roof", Need.Nothing),
    SIREN("Siren", Need.Bolts(250)),
    CONE("Traffic cone", Need.Bolts(500)),
    PROPELLER("Propeller", Need.Bolts(1500)),
    TOP_HAT("Top hat", Need.Stars(30)),
    HORNS("Bull horns", Need.Stars(90)),
    SPOTLIGHTS("Spotlights", Need.Boss(2)),
    ANCHOR("Anchor", Need.Boss(4)),
    CRYSTAL("Ice crystal", Need.Boss(6)),
    CROWN("Crown", Need.Crowns(20)),
    CHIMNEY("Chimney", Need.Full(Part.ENGINE)),
    MAGNET("Big magnet", Need.Full(Part.SCOOP)),
    DISH("Radar dish", Need.Full(Part.GADGET)),
    HALO("Halo", Need.Days(7)),
    SKULL("Skull", Need.Tier(3));

    override val slot get() = Slot.HAT
}

enum class Wheels(override val title: String, override val need: Need) : Wear {
    STEEL("Steel", Need.Nothing),
    SPOKES("Spokes", Need.Bolts(300)),
    SUNS("Suns", Need.Bolts(900)),
    WHITE("White walls", Need.Stars(45)),
    COGS("Cogs", Need.Gears(30)),
    GOLD("Gold rims", Need.Gears(60)),
    SAWS("Saw blades", Need.Boss(3)),
    MOONS("Moons", Need.Boss(5)),
    NEON("Neon", Need.Metres(2000)),
    CHECKS("Chequers", Need.Crowns(40)),
    MONSTER("Monster tyres", Need.Full(Part.TYRES)),
    SPIKED("Spiked hubs", Need.Full(Part.SPIKES)),
    RAINBOW("Rainbow", Need.Weeks(1)),
    RUBY("Ruby", Need.Tier(4)),
    ROYAL("Royal", Need.Rank(2));

    override val slot get() = Slot.WHEELS
}

/** The boost flame: its [outer] and [inner] colours, and [bits] that fly along in it. */
enum class Flame(override val title: String, outer: Long, inner: Long, val bits: Bits, override val need: Need) : Wear {
    ORANGE("Furnace", 0xFFFF6A1F, 0xFFFFD27A, Bits.NONE, Need.Nothing),
    SMOKY("Smoky", 0xFF5A5F66, 0xFFFF6A1F, Bits.PUFFS, Need.Bolts(200)),
    PINK("Candy", 0xFFFF5FA8, 0xFFFFE0F0, Bits.PUFFS, Need.Bolts(700)),
    ICE("Ice cold", 0xFF8FE4FF, 0xFFFFFFFF, Bits.PUFFS, Need.Stars(120)),
    GOLD("Gold dust", 0xFFF7C11E, 0xFFFFF3D0, Bits.STARS, Need.Gears(100)),
    GREEN("Refinery", 0xFF6BD13C, 0xFFE6FF9C, Bits.NONE, Need.Boss(3)),
    WATER("Water jet", 0xFF3F8FE0, 0xFFBFE6FF, Bits.PUFFS, Need.Boss(4)),
    THUNDER("Thunder", 0xFF6F7BFF, 0xFFE8F0FF, Bits.ZAPS, Need.Boss(7)),
    STARRY("Starlight", 0xFF7A4FD0, 0xFFFFE9A8, Bits.STARS, Need.Metres(3000)),
    RAINBOW("Rainbow", 0xFFFF4F4F, 0xFFFFFFFF, Bits.RAINBOW, Need.Crowns(60)),
    JET("Blue jet", 0xFF2F9BFF, 0xFFFFFFFF, Bits.NONE, Need.Full(Part.BOOST)),
    ARC("Welding arc", 0xFF9BE8FF, 0xFFFFFFFF, Bits.ZAPS, Need.Full(Part.WELDER)),
    COMET("Comet", 0xFF6FE3FF, 0xFFFFF6C8, Bits.STARS, Need.Weeks(2)),
    DRAGON("Dragon", 0xFFE0201A, 0xFFFFE14F, Bits.PUFFS, Need.Tier(5)),
    SUN("Sunfire", 0xFFFFB000, 0xFFFFFFFF, Bits.ZAPS, Need.Rank(3));

    enum class Bits { NONE, PUFFS, STARS, ZAPS, RAINBOW }
    val outer = outer.toInt(); val inner = inner.toInt()
    override val slot get() = Slot.FLAME
}

/** Teeth: their [color], how much longer they are, and how [bent] back. */
enum class Teeth(override val title: String, color: Long, val longer: Float, val bent: Float, override val need: Need) : Wear {
    STEEL("Steel", 0, 0f, 0f, Need.Nothing),
    RUSTY("Rusty", 0xFFC07848, 0f, 0f, Need.Bolts(120)),
    CANDY("Candy", 0xFFFF9CCB, 0f, 0f, Need.Bolts(1000)),
    CRYSTAL("Crystal", 0xFFA6F1FF, 0.05f, 0f, Need.Stars(75)),
    LIME("Lime", 0xFFC6F54A, 0f, 0f, Need.Stars(180)),
    GOLD("Gold", 0xFFFFCB3D, 0f, 0f, Need.Gears(45)),
    EMBER("Ember", 0xFFFF8A3C, 0f, 0f, Need.Boss(1)),
    MOLARS("Moon rock", 0xFFCFC8E8, -0.04f, -0.3f, Need.Boss(5)),
    THUNDER("Thunder", 0xFF9DB0FF, 0.06f, 0.2f, Need.Boss(7)),
    COAL("Coal", 0xFF4A4F58, 0.02f, 0f, Need.Crowns(10)),
    SHARK("Shark", 0xFFFFFFFF, 0.09f, 0.45f, Need.Full(Part.JAW)),
    SUN("Sunny", 0xFFFFE96B, 0.03f, 0.1f, Need.Days(14)),
    BONE("Old bones", 0xFFEFE3BF, 0.07f, -0.2f, Need.Tier(6)),
    DIAMOND("Diamond", 0xFFD8FBFF, 0.1f, 0f, Need.Rank(4));

    val color = color.toInt()
    override val slot get() = Slot.TEETH
}

/** Everything a machine has on. */
data class Look(
    val coat: Coat = Coat.YELLOW, val mark: Mark = Mark.NONE, val hat: Hat = Hat.NONE,
    val wheels: Wheels = Wheels.STEEL, val flame: Flame = Flame.ORANGE, val teeth: Teeth = Teeth.STEEL,
) {
    /** The same with [wear] on. */
    fun with(wear: Wear) = when (wear) {
        is Coat -> copy(coat = wear); is Mark -> copy(mark = wear); is Hat -> copy(hat = wear)
        is Wheels -> copy(wheels = wear); is Flame -> copy(flame = wear); is Teeth -> copy(teeth = wear)
    }
    fun at(slot: Slot): Wear = when (slot) {
        Slot.PAINT -> coat; Slot.MARK -> mark; Slot.HAT -> hat; Slot.WHEELS -> wheels; Slot.FLAME -> flame; Slot.TEETH -> teeth
    }
}

/** What the player owns to wear, and has on. */
class Wardrobe(private val store: GarageStore, private val garage: Garage, private val career: Career) {
    fun owns(wear: Wear) = when (val need = wear.need) {
        Need.Nothing -> true
        is Need.Bolts -> store.bought(wear.slot, wear.name)
        else -> progress(need).let { (have, want) -> have >= want }
    }

    /** How far along a [need] is, and how far it goes. */
    fun progress(need: Need): Pair<Int, Int> = when (need) {
        Need.Nothing -> 1 to 1
        is Need.Bolts -> garage.bolts to need.price
        is Need.Gears -> career.totalGears to need.count
        is Need.Stars -> career.totalStars to need.count
        is Need.Crowns -> career.totalCrowns to need.count
        is Need.Metres -> career.farthest to need.count
        is Need.Full -> (if (garage.wasFull(need.part)) need.part.levels else garage.level(need.part)) to need.part.levels
        is Need.Boss -> (if (career.stars(Worlds.number(need.world, Worlds.TRACKS - 1)) > 0) 1 else 0) to 1
        is Need.Tier -> store.scrapTier to need.count
        is Need.Days -> store.wins(weekly = false) to need.count
        is Need.Weeks -> store.wins(weekly = true) to need.count
        is Need.Rank -> store.rank to need.count
    }

    val owned get() = all.filter(::owns)

    val look get() = Slot.entries.fold(Look()) { look, slot ->
        val name = store.worn(slot)
        of(slot).firstOrNull { it.name == name && owns(it) }?.let(look::with) ?: look
    }
    fun wear(wear: Wear) { if (owns(wear)) store.setWorn(wear.slot, wear.name) }

    fun canBuy(wear: Wear) = !owns(wear) && wear.need.let { it is Need.Bolts && it.price <= garage.bolts }
    /** Pays for [wear] and puts it on. */
    fun buy(wear: Wear): Boolean {
        if (!canBuy(wear)) return false
        garage.earn(-(wear.need as Need.Bolts).price)
        store.setBought(wear.slot, wear.name)
        wear(wear)
        return true
    }

    /** Whether something in [slot] was earned since the player last looked there. */
    fun hasNew(slot: Slot) = of(slot).count(::owns) > store.seen(slot)
    fun look(slot: Slot) = store.setSeen(slot, of(slot).count(::owns))

    companion object {
        fun of(slot: Slot): List<Wear> = when (slot) {
            Slot.PAINT -> Coat.entries; Slot.MARK -> Mark.entries; Slot.HAT -> Hat.entries
            Slot.WHEELS -> Wheels.entries; Slot.FLAME -> Flame.entries; Slot.TEETH -> Teeth.entries
        }
        val all: List<Wear> = Slot.entries.flatMap(::of)
        /** What filling [part] opens. */
        fun of(part: Part): Wear = all.first { it.need == Need.Full(part) }
    }
}
