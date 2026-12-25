package io.github.realmrlogan.tanglewick.play

/** What can be changed about Wick, in the order of the wardrobe's tabs. Saved by name. */
enum class Slot(val title: String) { FOLK("People"), HAT("Hats"), OUTFIT("Clothes"), BACK("Backs"), LIGHT("Lanterns"), FRIEND("Friends"), STEPS("Footsteps") }

/** One thing to wear. [id] names its pictures and is saved in players' progress: never change or reuse one. A price of -1 is a warden's prize. */
class Item(val slot: Slot, val id: String, val title: String, val price: Int, val glow: Int = 0, val from: World? = null) {
    val key get() = "${slot.name}/$id"
}

/**
 * Everything there is to wear. The first in each slot is free. Prices climb the same way in every slot: the first few are a couple of
 * mazes' coins each, and a maze well played brings 40 to 60.
 */
object Wardrobe {
    val all: List<Item> = buildList {
        slot(Slot.FOLK) {
            item("wick", "Wick", 0)
            item("rowan", "Rowan", 30)
            item("juniper", "Juniper", 45)
            item("hazel", "Hazel", 80)
            item("sorrel", "Sorrel", 100)
            item("elf", "Elf", 125)
            item("dwarf", "Dwarf", 180)
            item("fox", "Fox", 210)
            item("cat", "Cat", 240)
            item("rabbit", "Rabbit", 310)
            item("bear", "Bear", 350)
            item("panda", "Panda", 390)
            item("frog", "Frog", 435)
            item("owl", "Owl", 530)
            item("toadstool", "Toadstool", 590)
            item("golem", "Mossy golem", 660)
            item("ghost", "Friendly ghost", 820)
            item("drake", "Dragonling", 900)
        }
        slot(Slot.HAT) {
            item("none", "No hat", 0)
            item("leaf", "Leaf", 30)
            item("acorn", "Acorn cap", 45)
            item("feather", "Feather cap", 60)
            item("flowers", "Flower wreath", 80)
            item("straw", "Straw hat", 100)
            item("nest", "Bird's nest", 150)
            item("hood", "Forest hood", 180)
            item("pot", "Soup pot", 210)
            item("candle", "Candle hat", 240)
            item("witch", "Witch's hat", 275)
            item("knight", "Knight's helm", 310)
            item("antlers", "Antlers", 350)
            item("jester", "Jester's cap", 390)
            item("frog", "Frog hat", 435)
            item("owl", "Owl mask", 480)
            item("wizard", "Wizard's hat", 590)
            item("crown", "Golden crown", 660)
            item("moon", "Moon circlet", 740)
            item("unicorn", "Unicorn", 820)
            item("dragon", "Dragon helm", 900)
            prize("thorn", "Thornwood crown", World.GREENHOLLOW)
            prize("ice", "Ice crown", World.FROSTFALL)
        }
        slot(Slot.OUTFIT) {
            item("blue", "Blue tunic", 0)
            item("berry", "Berry tunic", 30)
            item("farm", "Farmhand", 45)
            item("stripes", "Sailor stripes", 60)
            item("patches", "Patchwork", 100)
            item("leaves", "Leaf suit", 125)
            item("baker", "Baker", 150)
            item("scout", "Woodland scout", 180)
            item("monk", "Monk's robe", 240)
            item("snow", "Snow coat", 275)
            item("berries", "Spotty dress", 310)
            item("chain", "Chain mail", 350)
            item("wizard", "Wizard's robe", 435)
            item("jester", "Jester", 480)
            item("bones", "Bony pyjamas", 530)
            item("knight", "Shining armour", 590)
            item("dragon", "Dragon scales", 740)
            item("royal", "Royal robes", 820)
            item("stars", "Starry night", 900)
            prize("ember", "Ember mail", World.EMBERPEAK)
        }
        slot(Slot.BACK) {
            item("none", "Nothing", 0)
            item("red", "Red cape", 30)
            item("pack", "Backpack", 45)
            item("blanket", "Bedroll", 80)
            item("leafcape", "Leaf cape", 100)
            item("scroll", "Map case", 150)
            item("tail", "Fox tail", 180)
            item("butterfly", "Butterfly wings", 210)
            item("lute", "Lute", 275)
            item("fairy", "Fairy wings", 310)
            item("turtle", "Turtle shell", 390)
            item("bat", "Bat wings", 435)
            item("shield", "Round shield", 480)
            item("stars", "Starry cloak", 590)
            item("rainbow", "Rainbow cape", 660)
            item("bird", "Bluebird wings", 820)
            item("dragon", "Dragon wings", 900)
            prize("sun", "Sun shield", World.AMBER_DUNES)
            prize("cloud", "Cloud wings", World.CLOUDCROWN)
        }
        slot(Slot.LIGHT) {
            item("brass", "Brass lantern", 0, 0xFFFFD27A)
            item("candle", "Candle", 30, 0xFFFFC46A)
            item("jar", "Firefly jar", 60, 0xFFC8FF7A)
            item("paper", "Paper lantern", 80, 0xFFFF9A6A)
            item("shroom", "Glowing toadstool", 125, 0xFF8FF0FF)
            item("pumpkin", "Pumpkin", 180, 0xFFFFA13A)
            item("heart", "Heart lantern", 240, 0xFFFF9AC0)
            item("moon", "Little moon", 310, 0xFFDFE6FF)
            item("rune", "Rune torch", 350, 0xFF7AD8FF)
            item("fish", "Lantern fish", 435, 0xFF8FFFE0)
            item("star", "Caught star", 530, 0xFFFFF0A0)
            item("crystal", "Crystal lamp", 590, 0xFFD0A0FF)
            item("dragon", "Dragon's breath", 740, 0xFFFF7A4A)
            item("prism", "Rainbow prism", 900, 0xFFFFFFFF)
            prize("wisp", "Will-o'-the-wisp", World.MISTMARSH, 0xFFA0FFB0)
        }
        slot(Slot.FRIEND) {
            item("none", "No friend", 0)
            item("beetle", "Beetle", 30)
            item("chick", "Chick", 45)
            item("mouse", "Mouse", 80)
            item("snail", "Snail", 100)
            item("duckling", "Duckling", 125)
            item("kitten", "Kitten", 180)
            item("puppy", "Puppy", 210)
            item("hedgehog", "Hedgehog", 240)
            item("frog", "Little frog", 310)
            item("bunny", "Bunny", 350)
            item("owlet", "Owlet", 390)
            item("slime", "Slime", 435)
            item("fairy", "Fairy", 530)
            item("ghostlet", "Tiny ghost", 590)
            item("cloudlet", "Little cloud", 660)
            item("unicorn", "Tiny unicorn", 820)
            item("drake", "Baby dragon", 900)
            prize("crab", "Coral crab", World.CORAL_COAST)
        }
        slot(Slot.STEPS) {
            item("dust", "Dust", 0)
            item("leaves", "Leaves", 30)
            item("petals", "Petals", 60)
            item("bubbles", "Bubbles", 100)
            item("hearts", "Hearts", 150)
            item("paws", "Paw prints", 210)
            item("notes", "Music notes", 310)
            item("snow", "Snowflakes", 390)
            item("sparks", "Sparkles", 480)
            item("embers", "Embers", 590)
            item("stars", "Stars", 740)
            item("rainbow", "Rainbow", 900)
            prize("crystal", "Crystals", World.GLIMMER_CAVES)
        }
    }

    private val bySlot = Slot.entries.map { s -> all.filter { it.slot == s } }
    fun of(s: Slot) = bySlot[s.ordinal]
    fun prize(w: World) = all.firstOrNull { it.from == w }

    private class Rack(val slot: Slot, val out: MutableList<Item>) {
        fun item(id: String, title: String, price: Int, glow: Long = 0) { out += Item(slot, id, title, price, glow.toInt()) }
        fun prize(id: String, title: String, from: World, glow: Long = 0) { out += Item(slot, id, title, -1, glow.toInt(), from) }
    }
    private fun MutableList<Item>.slot(s: Slot, fill: Rack.() -> Unit) = Rack(s, this).fill()
}
