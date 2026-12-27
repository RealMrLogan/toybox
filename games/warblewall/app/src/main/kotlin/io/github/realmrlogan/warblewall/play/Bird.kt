package io.github.realmrlogan.warblewall.play

/** The birds on the wall. Each wakes when its song is first played to the end. Pictures are named after them: see tools/art/birds.py. */
enum class Bird(val title: String) {
    WREN("Wren"), SPARROW("Sparrow"), ROBIN("Robin"), BLUETIT("Blue Tit"), GOLDFINCH("Goldfinch"),
    MAGPIE("Magpie"), PARROT("Parrot"), WAGTAIL("Wagtail"), BULLFINCH("Bullfinch"), FLAMINGO("Flamingo"),
    DUCK("Duck"), HERON("Heron"), GULL("Gull"), PELICAN("Pelican"), SWAN("Swan"),
    OWL("Owl"), NIGHTINGALE("Nightingale"), CRANE("Crane"), NIGHTJAR("Nightjar"), HUMMINGBIRD("Hummingbird"),
    CARDINAL("Cardinal"), DOVE("Dove"), LARK("Lark"), WAXWING("Waxwing"), ROOSTER("Rooster"),
    HOOPOE("Hoopoe"), TOUCAN("Toucan"), SWALLOW("Swallow"), PEACOCK("Peacock"), PHOENIX("Phoenix"),
}
