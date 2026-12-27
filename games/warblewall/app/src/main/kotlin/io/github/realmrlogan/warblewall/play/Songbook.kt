package io.github.realmrlogan.warblewall.play

/**
 * The songs, in the order they are played. All are old enough to belong to everybody; the arrangements are ours.
 * Progress is saved by a song's place in this list, so only add at the end.
 */
internal fun songbook(): List<Song> {
    val all = ArrayList<Song>()
    fun song(title: String, by: String, bird: Bird, bar: Int, pace: Double, gap: Double, look: Double, under: Under, form: String, vararg parts: Triple<String, String, String>, hurry: Double = 0.16) {
        all += Song(all.size, title, by, bird, bar, pace.toFloat(), gap.toFloat(), look.toFloat(), hurry.toFloat(), under, form, parts.associate { it.first to (it.second to it.third) })
    }

    // ---- Fountain Court

    song("Twinkle, Twinkle", "French tune", Bird.WREN, 16, 7.0, 0.40, 2.5, Under.ALBERTI, "A B A V B A",
        Triple("A", "c'4 c' g' g' | a' a' g'8 | f'4 f' e' e' | d' d' c'8", "C | F C | F C | G C"),
        Triple("B", "g'4 g' f' f' | e' e' d'8 | g'4 g' f' f' | e' e' d'8", "C F | C G | C F | C G"),
        Triple("V", "c'2 e' c' e' g' e' g' e' | a' c'' a' f' g'8 | f'2 a' f' d' e' g' e' c' | d' f' d' b c'8", "C | F C | F C | G C"))
    song("Frère Jacques", "French round", Bird.SPARROW, 16, 7.8, 0.40, 2.4, Under.MARCH, "A B A V B",
        Triple("A", "c'4 d' e' c' | c' d' e' c' | e' f' g'8 | e'4 f' g'8", "C | C | C | C"),
        Triple("B", "g'2 a' g' f' e'4 c' | g'2 a' g' f' e'4 c' | c' g c'8 | c'4 g c'8", "C | C | C | C"),
        Triple("V", "c'2 e' d' f' e' g' e' c' | c' e' d' f' e' g' e' c' | e'4 f' g'8 | e'4 f' g'8", "C | C | C | C"))
    song("By the Moonlight", "French tune", Bird.ROBIN, 16, 8.2, 0.40, 2.3, Under.ROLL, "A A B A V B A",
        Triple("A", "c'4 c' c' d' | e'8 d' | c'4 e' d' d' | c'16", "C | C G | C G | C"),
        Triple("B", "d'4 d' d' d' | a8 a | d'4 c' b a | g16", "Dm | Am | D | G"),
        Triple("V", "c'2 e' c' e' g' e' d' f' | e'4 g' d'8 | c'2 g' e' c' d' f' d' b | c'16", "C | C G | C G | C"))
    song("London Bridge", "English tune", Bird.BLUETIT, 16, 9.4, 0.38, 2.2, Under.MARCH, "A V A V",
        Triple("A", "g'6 a'2 g'4 f' | e' f' g'8 | d'4 e' f'8 | e'4 f' g'8 | g'6 a'2 g'4 f' | e' f' g'8 | d'8 g' | e'4 c'12", "C | C | G | C | C | C | G | C"),
        Triple("V", "g'2 e' g' a' g' e' f' d' | e' c' f' d' g'8 | d'2 b d' e' f'8 | e'2 c' e' f' g'8 | g'2 e' g' a' g' e' f' d' | e' c' f' d' g'8 | d'2 g' b' g' f' d' b d' | c'4 e' c'8", "C | C | G | C | C | C | G | C"))
    song("Ode to Joy", "Beethoven", Bird.GOLDFINCH, 16, 9.8, 0.34, 2.1, Under.ALBERTI, "A B Z B Z",
        Triple("A", "e'4 e' f' g' | g' f' e' d' | c' c' d' e' | e'6 d'2 d'8 | e'4 e' f' g' | g' f' e' d' | c' c' d' e' | d'6 c'2 c'8", "C | G | C | G | C | G | C | G C"),
        Triple("B", "d'4 d' e' c' | d' e'2 f' e'4 c' | d' e'2 f' e'4 d' | c' d' g8", "G C | G C | G E | Am G"),
        Triple("Z", "e'4 e' f' g' | g' f' e' d' | c' c' d' e' | d'6 c'2 c'8", "C | G | C | G C"))

    // ---- Market Steps

    song("Pop Goes the Weasel", "English tune", Bird.MAGPIE, 12, 10.4, 0.30, 2.1, Under.JIG, "A V A V A",
        Triple("A", "c'4 c'2 d'4 d'2 | e'2 g' e' c'4 g2 | c'4 c'2 d'4 d'2 | e'6 c'4 g2 | c'4 c'2 d'4 d'2 | e'2 g' e' c'4 r2 | a'6 d'4 f'2 | e'6 c'4 r2", "C G | C | C G | C | C G | C | F G | C"),
        Triple("V", "c'2 e' c' d' f' d' | e' g' e' c'4 g2 | c'2 e' c' d' f' d' | e' c' e' c'4 g2 | c'2 e' c' d' f' d' | e' g' e' c'4 e'2 | a'6 d'2 e' f' | e'6 c'4 r2", "C G | C | C G | C | C G | C | F G | C"))
    song("La Cucaracha", "Mexican tune", Bird.PARROT, 16, 10.0, 0.30, 2.0, Under.MARCH, "A B A B",
        Triple("A", "r10 g2 g g | c'6 e'4 g2 g g | c'6 e'10 | c'4 c'2 b4 b2 a a | g10 g2 g g | b6 d'4 g2 g g | b6 d'10 | g'4 a'2 g'4 f'2 e' d' | c'16", "C | C | C | C | G | G | G | G | C"),
        Triple("B", "r2 g2 c' c' e' e' g' e' | f' g' f' e' d'8 | r2 g2 b b d' d' f' d' | e' f' e' d' c'8", "C | G | G | C"))
    song("The Washerwoman's Jig", "Irish tune", Bird.WAGTAIL, 12, 11.0, 0.30, 2.0, Under.JIG, "A B A B A",
        Triple("A", "b2 g g d g g | b g b d' c' b | c' a a e a a | c' a c' e' d' c' | b g g d g g | b g b d' c' b | c' b c' a d' c' | b g g g4 r2", "G | G | Am | Am | G | G | C D | G"),
        Triple("B", "g'2 d' g' g' d' g' | g' d' g' b' a' g' | f#' d' f#' f#' d' f#' | f#' d' f#' a' g' f#' | e' g' g' d' g' g' | c' g' g' b g' g' | c' b c' a d' c' | b g g g4 r2", "G | G | D | D | C G | Am G | C D | G"))
    song("Korobeiniki", "Russian tune", Bird.BULLFINCH, 16, 10.8, 0.28, 1.95, Under.MARCH, "A B A B A",
        Triple("A", "e'4 b2 c' d'4 c'2 b | a4 a2 c' e'4 d'2 c' | b6 c'2 d'4 e' | c' a a8 | d'6 f'2 a'4 g'2 f' | e'6 c'2 e'4 d'2 c' | b4 b2 c' d'4 e' | c' a a8", "E | Am | E | Am | Dm | C | E | Am"),
        Triple("B", "e'8 c' | d' b | c' a | g# b | e' c' | d' b | c'4 e' a'8 | g#'16", "Am | E | Am | E | Am | E | Am | E"))
    song("The Can-Can", "Offenbach", Bird.FLAMINGO, 16, 12.2, 0.28, 1.9, Under.MARCH, "A A A+5 A",
        Triple("A", "c'8 d'2 f' e' d' | g'4 g' g'2 a' e' f' | d'4 d' d'2 f' e' d' | c' c'' b' a' g' f' e' d' | c'8 d'2 f' e' d' | g'4 g' g'2 a' e' f' | d'4 d' d'2 f' e' d' | c' g' d' e' c'8", "C G | C | G | C G | C G | C | G | G C"), hurry = 0.22)

    // ---- Harbour Wall

    song("Row Your Boat", "American round", Bird.DUCK, 12, 9.0, 0.30, 2.0, Under.JIG, "A V A V",
        Triple("A", "c'6 c' | c'4 d'2 e'6 | e'4 d'2 e'4 f'2 | g'12 | c''2 c'' c'' g' g' g' | e' e' e' c' c' c' | g'4 f'2 e'4 d'2 | c'12", "C | C | C | C | C | C | G | C"),
        Triple("V", "c'2 e' g' c' e' g' | c'4 d'2 e'2 g' e' | e'4 d'2 e'4 f'2 | g'6 e'2 f' g' | c''2 b' a' g' a' b' | c'' g' e' c' e' g' | g'4 f'2 e'4 d'2 | c'12", "C | C | C | C | C | C | G | C"))
    song("On the Bridge", "French tune", Bird.HERON, 16, 10.4, 0.29, 1.95, Under.MARCH, "A V A V A",
        Triple("A", "c'4 c' c'8 | d'4 d' d'8 | e'4 f' g' c' | b c' d' g | c'4 c' c'8 | d'4 d' d'8 | e'4 f' g' c' | d' b c'8", "C | G | C | G | C | G | C | G C"),
        Triple("V", "c'2 e' g' e' c'8 | d'2 f' a' f' d'8 | e'2 d' f' e' g' f' e' c' | b a c' b d'4 g | c'2 e' g' e' c'8 | d'2 f' a' f' d'8 | e'2 d' f' e' g' e' c' e' | d' f' d' b c'8", "C | Dm | C | G | C | Dm | C | G C"))
    song("My Bonnie", "Scottish tune", Bird.GULL, 12, 13.2, 0.29, 1.9, Under.WALTZ, "A B A B",
        Triple("A", "r8 g4 | e'6 d'2 c'4 | d' c' a | g e8 | r8 g4 | e'6 d'2 c'4 | c' b c' | d'12 | r8 g4 | e'6 d'2 c'4 | d' c' a | g e8 | r8 g4 | a d' c' | b a b | c'12", "C | C | F | C | C | C | D | G | G | C | F | C | C | F | G | C"),
        Triple("B", "g12 | c' | a | d'8 c'4 | b b b | b a b | c'8 d'4 | e'12 | g12 | c' | a | d'8 c'4 | b b b | b a b | c'12 | r12", "C | C | F | F | G | G | C | C | C | C | F | F | G | G | C | C"))
    song("Early in the Morning", "Sea shanty", Bird.PELICAN, 16, 11.4, 0.28, 1.9, Under.MARCH, "A B A B",
        Triple("A", "d'4 d'2 d' d'4 d'2 d' | d'4 g bb d' | c' c'2 c' c'4 c'2 c' | c'4 f a c' | d' d'2 d' d'4 d'2 d' | d'4 e' f' g' | f' d' c' a | g8 g", "Gm | Gm | F | F | Gm | Gm | F | Gm"),
        Triple("B", "d'8 d'4 d' | d' g bb d' | c'8 c'4 c' | c' f a c' | d'8 d'4 d' | d' e' f' g' | f'2 g' f' d' c' d' c' a | g8 g", "Gm | Gm | F | F | Gm | Gm | F | Gm"))
    song("The Blue Danube", "Johann Strauss", Bird.SWAN, 12, 13.4, 0.27, 1.8, Under.WALTZ, "A B A B",
        Triple("A", "r8 c4 | c e g | g8 g'4 | g'8 e'4 | e'8 c4 | c e g | g8 g'4 | g'8 f'4 | f'8 b,4 | b, d a | a8 a'4 | a'8 f'4 | f'8 b,4 | b, d a | a8 a'4 | a'8 e'4", "C | C | C | C | C | C | C | G | G | G | G | G | G | G | G | C"),
        Triple("B", "e'8 c4 | c e g | c'8 c''4 | c''8 g'4 | g'8 c4 | c e g | c'8 c''4 | c''8 a'4 | a'8 d4 | d f a | a12 | r4 f# g | e'12 | c'8 e4 | e8 d4 | a8 g4 | c12", "C | C | C | C | C | C | C | F | F | Dm | Dm | C | C | C | G | G | C"), hurry = 0.24)

    // ---- Moonlit Garden

    song("Brahms' Lullaby", "Brahms", Bird.OWL, 12, 8.0, 0.30, 2.1, Under.WALTZ, "A A",
        Triple("A", "r8 e'2 e' | g'8 e'2 e' | g'8 e'2 g' | c''4 b'6 a'2 | a'4 g' d'2 e' | f'8 d'2 e' | f'8 d'2 f' | b' a' g'4 b' | c''8 c'2 c' | c''8 a'2 f' | g'8 e'2 c' | f'4 g' a' | g'8 c'2 c' | c''8 a'2 f' | g'8 e'2 c' | f'4 e' d' | c'12", "C | C | C | C | C | G | G | G | C | F | C | F | C | F | C | G | C"))
    song("Greensleeves", "English tune", Bird.NIGHTINGALE, 12, 9.6, 0.27, 1.95, Under.JIG, "I A B I A B",
        Triple("I", "r10 a2", "Am"),
        Triple("A", "c'4 d'2 e'3 f'1 e'2 | d'4 b2 g3 a1 b2 | c'4 a2 a3 g#1 a2 | b4 g#2 e4 a2 | c'4 d'2 e'3 f'1 e'2 | d'4 b2 g3 a1 b2 | c'3 b1 a2 g#3 f#1 g#2 | a6 a", "Am | G | Am | E | Am | G | Am E | Am"),
        Triple("B", "g'6 g'3 f#'1 e'2 | d'4 b2 g3 a1 b2 | c'4 a2 a3 g#1 a2 | b4 g#2 e6 | g'6 g'3 f#'1 e'2 | d'4 b2 g3 a1 b2 | c'3 b1 a2 g#3 f#1 g#2 | a12", "C | G | Am | E | C | G | Am E | Am"))
    song("Swan Lake", "Tchaikovsky", Bird.CRANE, 16, 9.0, 0.21, 1.9, Under.ROLL, "A A A+3 A",
        Triple("A", "e'8 a2 b c' d' | e'6 c'2 e'6 c'2 | e'6 a2 c' a f c' | a8 r2 d' c' b | e'8 a2 b c' d' | e'6 c'2 e'6 c'2 | e'6 a2 c' a f c' | a16", "Am | Am | Am F | Dm E | Am | Am | Am F | Am"))
    song("Moonlight Sonata", "Beethoven", Bird.NIGHTJAR, 24, 6.6, 0.27, 1.9, Under.STILL, "A B A B",
        Triple("A", "e2 a c' e a c' e a c' e a c' | e a c' e a c' e a c' e a c' | f a c' f a c' f bb d' f bb d' | e g# d' e a c' e a b d g# b", "Am | Am | F Bb | E"),
        Triple("B", "c2 e a e a c' e a c' e a c' | e b d' e b d' e b d' e b d' | f a d' f a d' e a c' e a c' | e g# b e g# d' e g# b e g# b | a24", "Am | E | Dm Am | E | Am"))
    song("Sugar Plum Fairy", "Tchaikovsky", Bird.HUMMINGBIRD, 16, 11.0, 0.25, 1.8, Under.MARCH, "A A A+5 A A A+5 A",
        Triple("A", "r4 g'2 e' g'4 f#' | d#' e' d'2 d' d'4 | c#'2 c#' c#'4 c'2 c' c'4 | b2 e' c' e' b8", "Em | Em G | A Am | Em"), hurry = 0.24)

    // ---- Bell Tower

    song("Jingle Bells", "Pierpont", Bird.CARDINAL, 16, 12.0, 0.28, 1.85, Under.MARCH, "V A V A",
        Triple("V", "g4 e' d' c' | g12 g2 g | g4 e' d' c' | a16 | a4 f' e' d' | b16 | g'4 g' f' d' | e'16", "C | C | C | F | F | G | G | C"),
        Triple("A", "e'4 e' e'8 | e'4 e' e'8 | e'4 g' c'6 d'2 | e'16 | f'4 f' f'6 f'2 | f'4 e' e' e'2 e' | e'4 d' d' e' | d'8 g' | e'4 e' e'8 | e'4 e' e'8 | e'4 g' c'6 d'2 | e'16 | f'4 f' f'6 f'2 | f'4 e' e' e'2 e' | g'4 g' f' d' | c'16", "C | C | C | C | F | C | D | G | C | C | C | C | F | C | G | C"))
    song("Minuet in G", "Petzold", Bird.DOVE, 12, 11.4, 0.25, 1.85, Under.WALTZ, "A Z B A Z",
        Triple("A", "d'4 g2 a b c' | d'4 g g | e' c'2 d' e' f#' | g'4 g g | c' d'2 c' b a | b4 c'2 b a g | f#4 g2 a b g | a12", "G | G | C | G | C | G | D | D"),
        Triple("Z", "d'4 g2 a b c' | d'4 g g | e' c'2 d' e' f#' | g'4 g g | c' d'2 c' b a | b4 c'2 b a g | a4 b2 a g f# | g12", "G | G | C | G | C | G | D | G"),
        Triple("B", "b'4 g'2 a' b' g' | a'4 d'2 e' f#' d' | g'4 e'2 f#' g' d' | c#'4 b2 c#' a4 | a2 b c#' d' e' f#' | g'4 f#' e' | f#' a c#' | d'12", "G | D | Em | A | A | A | A | D"))
    song("Canon in D", "Pachelbel", Bird.LARK, 16, 7.6, 0.25, 1.8, Under.BELL, "A B C B C",
        Triple("A", "e'8 d' | c' b | a g | a b", "C G | Am Em | F C | F G"),
        Triple("B", "c'4 e' g' f' | e' c' e' d' | c' a c' g' | f' a' g' f'", "C G | Am Em | F C | F G"),
        Triple("C", "g'2 e'1 f' g'2 e'1 f' g' g a b c' d' e' f' | e'2 c'1 d' e'2 e1 f g a g f g e f g | f2 a1 g f2 e1 d e d c d e f g a | f2 a1 g a2 b1 c' g a b c' d' e' f' g'", "C G | Am Em | F C | F G"))
    song("Carol of the Bells", "Leontovych", Bird.WAXWING, 12, 12.4, 0.24, 1.75, Under.BELL, "A B C D A B C D A B",
        Triple("A", "c'4 b2 c' a4 | c' b2 c' a4 | c' b2 c' a4 | c' b2 c' a4", "Am | Em | F | C"),
        Triple("B", "e'4 d'2 e' c'4 | e' d'2 e' c'4 | e' d'2 e' c'4 | e' d'2 e' c'4", "Am | Em | F | C"),
        Triple("C", "a'4 a' g'2 f' | e'4 e' d'2 c' | d'4 d' e'2 d' | a12", "F | C | G | Am"),
        Triple("D", "e2 f# g# a b c' | d'4 c' a | e2 f# g# a b c' | d'4 c' a", "E | Am | E | Am"))
    song("The Mountain King", "Grieg", Bird.ROOSTER, 16, 9.2, 0.22, 1.75, Under.MARCH, "A A A+7 A+7 A A A",
        Triple("A", "a2 b c' d' e' c' e'4 | d#'2 b d#'4 d'2 bb d'4 | a2 b c' d' e' c' e' a' | g' e' c' e' g'8", "Am | B Bb | Am | C"), hurry = 1.0)

    // ---- Golden Gallery

    song("Für Elise", "Beethoven", Bird.HOOPOE, 12, 8.4, 0.23, 1.8, Under.STILL, "I A B A B A",
        Triple("I", "r8 e'2 d#'", "Am"),
        Triple("A", "e'2 d#' e' b d' c' | a4 r2 c e a | b4 r2 e g# b | c'4 r2 e e' d#' | e' d#' e' b d' c' | a4 r2 c e a | b4 r2 e c' b | a12", "E | Am | E | Am | E | Am | E | Am"),
        Triple("B", "r6 b2 c' d' | e'6 g2 f' e' | d'6 f2 e' d' | c'6 e2 d' c' | b4 e2 e' r4 | e'2 d#' e' d#' e' d#'", "Am | C | G | Am | E | E"))
    song("Habanera", "Bizet", Bird.TOUCAN, 16, 11.6, 0.24, 1.75, Under.HABANERA, "A A A+5 A",
        Triple("A", "r4 d' c#' c'2 c' | b4 bb a a | ab g f2 g a g | f4 e8 r4 | r4 d' c#' c'2 c' | b4 bb a a | g f e2 f g f | e4 d8 r4", "Dm | Dm | Dm | A | Dm | Dm | Gm A | Dm"))
    song("Spring", "Vivaldi", Bird.SWALLOW, 16, 11.6, 0.23, 1.7, Under.ALBERTI, "I A B A B",
        Triple("I", "r12 c'4", "C"),
        Triple("A", "e'4 e' e' d'2 c' | g'12 g'2 f' | e'4 e' e' d'2 c' | g'12 g'2 f' | e'4 f'2 g' f'4 e' | d' b g c' | e' e' e' d'2 c' | g'12 g'2 f' | e'4 e' e' d'2 c' | g'12 g'2 f' | e'4 f'2 g' f'4 e' | d'6 c'2 c'8", "C | C | C | C | C F | G | C | C | C | C | C F | G C"),
        Triple("B", "g'4 a'2 g' f'4 g' | a' b'2 c'' g'8 | g'4 a'2 g' f'4 e' | d'6 c'2 c'4 c'", "C F | F C | C F | G C"))
    song("Turkish March", "Mozart", Bird.PEACOCK, 16, 14.4, 0.22, 1.65, Under.MARCH, "I A B I A B I A",
        Triple("I", "r8 b2 a g# a", "Am"),
        Triple("A", "c'8 d'2 c' b c' | e'8 f'2 e' d#' e' | b' a' g#' a' b' a' g#' a' | c''8 a'4 c'' | b' a' g' a' | b' a' g' a' | b' a' g' f#' | e'16", "Am | Am | Am | Am | Em | Em | Em B | Em"),
        Triple("B", "e'4 f' g' g' | a'2 g' f' e' d'8 | e'4 f' g' g' | a'2 g' f' e' d'8 | c'4 d' e' e' | f'2 e' d' c' b8 | c'4 d' e' e' | f'2 e' d' c' b8", "C | G | C | G | Am | E | Am | E"))
    song("William Tell", "Rossini", Bird.PHOENIX, 16, 8.0, 0.24, 1.7, Under.MARCH, "I A A A+5 A A+5 A",
        Triple("I", "r14 g1 g", "C"),
        Triple("A", "g2 g1 g g2 g1 g c'2 d' e' g1 g | g2 g1 g g2 c'1 e' d'2 b g g1 g | g2 g1 g g2 g1 g c'2 d' e' c'1 e' | g'5 f'1 e' d' c'2 e' c' g1 g", "C | C G | C | G C"), hurry = 0.1)
    return all
}
