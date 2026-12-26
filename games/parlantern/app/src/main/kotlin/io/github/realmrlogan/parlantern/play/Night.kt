package io.github.realmrlogan.parlantern.play

/** What a customer may want. */
enum class Kind { SERVE, PAIR, ORDER, GUIDE, PLACE, HOW, NAME, BYE, THANKS, WHAT, PRICE, HAVE, LIKE, COLOUR, WHERE, SKY }

enum class Town(val file: String) { ORCHARD("orchard"), BAKERS("bakers"), HARBOUR("harbour"), MENAGERIE("menagerie"), MOUNTAIN("mountain"), LANTERNS("lanterns") }

const val PER_TOWN = 8

/** One night at the market: the words it brings, and what its customers want. */
class Night(val index: Int, val teaches: List<String>, val wants: List<Kind>) {
    val town = Town.entries[index / PER_TOWN]; val number = index % PER_TOWN + 1; val feast = number == PER_TOWN

    companion object {
        private fun wants(s: String): List<Kind> = s.split(' ').flatMap { w -> val n = w.takeWhile(Char::isDigit).ifEmpty { "1" }.toInt(); val k = Kind.valueOf(w.dropWhile(Char::isDigit)); List(n) { k } }
        private var made = 0
        private fun night(teaches: String, wants: String) = Night(made++, teaches.split(' ').filter { it.isNotEmpty() }, wants(wants))

        /** In the order they are saved. */
        val ALL: List<Night> = listOf(
            night("apple pear banana", "HOW 7SERVE"),
            night("lemon orange c.2", "7SERVE 2WHAT"),
            night("strawberry cherry c.3", "7SERVE NAME WHAT"),
            night("a.red a.green a.yellow", "7SERVE 2WHAT"),
            night("plum c.4", "4SERVE 4ORDER BYE"),
            night("pineapple c.5", "4SERVE 4ORDER WHAT"),
            night("watermelon", "3SERVE 3ORDER 2LIKE THANKS"),
            night("", "HOW 4SERVE 4ORDER WHAT LIKE THANKS"),

            night("egg cake cookie", "HOW 6SERVE 2WHAT"),
            night("tomato c.6", "4SERVE 2ORDER 3PRICE"),
            night("carrot onion c.7", "5SERVE 2ORDER 2PRICE"),
            night("c.8", "3SERVE 2ORDER 4HAVE"),
            night("pumpkin c.9", "2SERVE 3PAIR 2ORDER 2PRICE"),
            night("pizza c.10", "2SERVE 2PAIR 2ORDER 2HAVE PRICE"),
            night("sausage", "3SERVE 2PAIR 2ORDER 2LIKE BYE"),
            night("", "NAME 2SERVE 3PAIR 3ORDER 2PRICE HAVE THANKS"),

            night("key map p.bakery p.school go.straight go.left go.right", "5SERVE 4GUIDE"),
            night("bag umbrella a.blue p.station go.bridge", "4SERVE 4GUIDE WHAT"),
            night("flag a.black a.white p.park", "4SERVE 3GUIDE 2ORDER"),
            night("boat p.museum go.fountain", "3SERVE 4GUIDE 2COLOUR"),
            night("bell p.tower", "2SERVE 3GUIDE 2ORDER PRICE HAVE"),
            night("ball p.library", "2SERVE PAIR 3GUIDE 2ORDER COLOUR"),
            night("p.castle", "3SERVE 3GUIDE 2COLOUR 2ORDER"),
            night("", "HOW 3SERVE 4GUIDE 3ORDER COLOUR PRICE"),

            night("cat dog", "5SERVE 2LIKE 2WHAT"),
            night("bird fish", "4SERVE 2LIKE 2ORDER GUIDE"),
            night("horse rabbit a.big a.small", "6SERVE 2ORDER WHAT"),
            night("mouse", "3SERVE 2ORDER 2COLOUR 2HAVE"),
            night("cow", "3SERVE 2PAIR 2ORDER GUIDE LIKE"),
            night("duck", "3SERVE 3ORDER 2COLOUR PRICE"),
            night("bear", "3SERVE 2ORDER 2HAVE GUIDE LIKE"),
            night("", "NAME 3SERVE 2PAIR 3ORDER GUIDE LIKE COLOUR"),

            night("hat scarf sky.cold sky.snow", "5SERVE 3SKY WHAT"),
            night("coat glove sky.wind", "4SERVE 2SKY 2ORDER HAVE"),
            night("shoe boot sky.rain", "4SERVE 2SKY 2ORDER COLOUR"),
            night("sock sky.sun s.on_table s.under_table", "3SERVE 2SKY 4PLACE"),
            night("dress", "2SERVE PAIR 3PLACE 2ORDER SKY"),
            night("shirt", "3SERVE 2PLACE 2COLOUR 2ORDER"),
            night("s.by_table", "2SERVE 3PLACE GUIDE 2ORDER 2SKY"),
            night("", "HOW 2SERVE 2PAIR 3PLACE 3ORDER SKY COLOUR"),

            night("lamp candle s.in_box", "4SERVE 3PLACE 2WHERE"),
            night("book cup", "4SERVE 2PLACE 2ORDER WHERE"),
            night("box chair s.on_chair s.under_chair", "3SERVE 3PLACE 3WHERE"),
            night("clock", "2SERVE 2PLACE 2WHERE 2ORDER GUIDE"),
            night("table guitar", "3SERVE PAIR 2ORDER 2COLOUR 2GUIDE"),
            night("flower", "2SERVE 2PLACE 2WHERE 3ORDER SKY"),
            night("", "2SERVE 2PAIR 2PLACE GUIDE 2ORDER PRICE HAVE"),
            night("", "HOW 2SERVE 2PAIR 2PLACE 2GUIDE 3ORDER WHERE BYE"),
        )

        /** Every word taught up to and with a night. */
        fun taughtBy(index: Int): List<String> = ALL.take(index + 1).flatMap { it.teaches }
    }
}
