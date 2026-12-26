"""Puts the words together into every sentence the game can say. Writes the game's books, app/src/main/assets/words/<language>.txt:
a line for each sentence, "name<tab>tile|tile|tile". The same name means the same thing in every language. goods.txt beside them lists the goods, and what is asked for,
and menus.txt has what the buttons say, a column for each language.

    python sentences.py            writes the books, and build/voice-<language>.txt with what needs a voice
"""
import pathlib, re, sys, zlib
from lexicon import *
from menus import MENUS
sys.path.append(str(pathlib.Path(__file__).resolve().parent.parent / "art")); from goods import GOODS

HERE = pathlib.Path(__file__).resolve().parent
OUT = HERE.parent.parent / "app/src/main/assets/words"
VOICE = HERE.parent.parent / "build"
FRUIT = list(NOUNS)[:10]; FOOD = list(NOUNS)[10:19]; ANIMALS = list(NOUNS)[27:37]
LIKED = FRUIT + FOOD + ANIMALS

def dice(*a): return zlib.crc32("/".join(map(str, a)).encode())
def col(lang): return LANGS.index(lang)
def cap(s): return s[0].upper() + s[1:]
def vowel(w): return w[0].lower() in "aeiouhéèêœyà"  # every French word here that starts with an h has a silent one

class Noun:
    def __init__(self, lang, key):
        self.key, self.lang = key, lang
        parts = NOUNS[key][1 + col(lang)].split("/")
        self.sg, self.pl = parts[0], parts[1]
        self.g = parts[2] if lang != "en" else "-"
        self.the_da = parts[3] if lang == "da" else None
        self.acc = parts[3] if lang == "de" and len(parts) > 3 else self.sg

class Place(Noun):
    def __init__(self, lang, key):
        self.key, self.lang = key, lang
        parts = PLACES[key][col(lang)].split("/")
        self.sg = self.acc = parts[0]; self.g = parts[1] if lang != "en" else "-"; self.the_da = parts[2] if lang == "da" else None

def adj(lang, a, n, many=False, case="acc", the=False):
    """The adjective as it is before or after the noun."""
    f = ADJS[a][col(lang)]
    if lang == "en": return f
    if lang in ("es", "fr"): return f.split()[(2 if many else 0) + (n.g == "f")]
    if lang == "da": c, neuter, pl, d = f.split(); return d if the else pl if many else neuter if n.g == "n" else c
    if the or many or n.g == "f": return f + "e"
    return f + ("es" if n.g == "n" else "en" if case == "acc" else "er")

def is_(lang, a, n):
    """The adjective in "the lamp is red"."""
    if lang == "de": return ADJS[a][col(lang)]
    return adj(lang, a, n)

def before(lang, a): return lang in ("en", "de", "da") or lang == "fr" and a in SIZES

def some(lang, count, a, n, case="acc"):
    """Tiles for "two red apples"."""
    many = count > 1
    word = n.pl if many else n.acc if case == "acc" else n.sg
    d = adj(lang, a, n, many, case) if a else None
    first = d if d and before(lang, a) else word
    if many: c = NUMBERS[lang][count - 2]
    elif lang == "en": c = "an" if first[0] in "aeiou" else "a"
    elif lang == "es": c = "una" if n.g == "f" else "un"
    elif lang == "fr": c = "une" if n.g == "f" else "un"
    elif lang == "de": c = "eine" if n.g == "f" else "einen" if n.g == "m" and case == "acc" else "ein"
    else: c = "et" if n.g == "n" else "en"
    return [c] + ([] if not d else [d]) + [word] if not d or before(lang, a) else [c, word, d]

def the(lang, n, a=None):
    """"the red lamp", as one tile."""
    d = adj(lang, a, n, the=True) if a else None
    if lang == "da": return f"{'det' if n.g == 'n' else 'den'} {d} {n.sg}" if d else n.the_da
    if lang == "en": art = "the"
    elif lang == "es": art = "la" if n.g == "f" else "el"
    elif lang == "de": art = {"m": "der", "f": "die", "n": "das"}[n.g]
    else:
        first = d if d and before(lang, a) else n.sg
        if vowel(first): return f"l'{first}" + (f" {n.sg}" if d and before(lang, a) else f" {d}" if d else "")
        art = "la" if n.g == "f" else "le"
    if not d: return f"{art} {n.sg}"
    return f"{art} {d} {n.sg}" if before(lang, a) else f"{art} {n.sg} {d}"

PLEASE = {"en": "please", "es": "por favor", "fr": "s'il te plaît", "de": "bitte", "da": "tak"}
WANT = {"en": "I would like", "es": "Quisiera", "fr": "Je voudrais", "de": "Ich möchte", "da": "Jeg vil gerne have"}
AND = {"en": "and", "es": "y", "fr": "et", "de": "und", "da": "og"}
IT_IS = {"en": "It is", "es": "Es", "fr": "C'est", "de": "Das ist", "da": "Det er"}
COSTS = {"en": ("How much is {}?", "It costs", "coins."), "es": ("¿Cuánto cuesta {}?", "Cuesta", "monedas."), "fr": ("Combien coûte {} ?", "Ça coûte", "pièces."),
         "de": ("Wie viel kostet {}?", "Das kostet", "Münzen."), "da": ("Hvad koster {}?", "Det koster", "mønter.")}
COLOUR = {"en": ("What color is {}?", "is"), "es": ("¿De qué color es {}?", "es"), "fr": ("De quelle couleur est {} ?", "est"), "de": ("Welche Farbe hat {}?", "ist"), "da": ("Hvilken farve har {}?", "er")}
WHERE = {"en": "Where is {}?", "es": "¿Dónde está {}?", "fr": "Où est {} ?", "de": "Wo ist {}?", "da": "Hvor er {}?"}
THERE = {"en": "There is {}! Thank you!", "es": "¡Ahí está {}! ¡Gracias!", "fr": "Voilà {} ! Merci !", "de": "Da ist {}! Danke!", "da": "Der er {}! Tak!"}

def here(lang, p):
    return {"en": "Oh! This is {}.", "es": "¡Oh! Esta es {}." if p.g == "f" else "¡Oh! Este es {}.", "fr": "Oh ! C'est {}.", "de": "Oh! Das ist {}.", "da": "Åh! Det er {}."}[lang].format(the(lang, p))

def please(lang, tiles): return tiles[:-1] + [tiles[-1] + ",", PLEASE[lang] + "."]

def have(lang, n):
    p = n.pl
    if lang == "en": return f"Do you have any {p}?", ["Yes,", "I have", p + "."], ["No,", "I don't have", "any", p + "."]
    if lang == "es": return f"¿Tienes {p}?", ["Sí,", "tengo", p + "."], ["No,", "no tengo", p + "."]
    if lang == "fr": return f"Tu as des {p} ?", ["Oui,", "j'ai", "des", p + "."], ["Non,", "je n'ai pas", f"d'{p}."] if vowel(p) else ["Non,", "je n'ai pas", "de", p + "."]
    if lang == "de": return f"Hast du {p}?", ["Ja,", "ich habe", p + "."], ["Nein,", "ich habe", "keine", p + "."]
    return f"Har du {p}?", ["Ja,", "jeg har", p + "."], ["Nej,", "jeg har", "ingen", p + "."]

def like(lang, n):
    p = n.pl
    if lang == "en": return f"Do you like {p}?", ["Yes,", "I like", p + "."], ["No,", "I don't like", p + "."]
    if lang == "es": l = ("las " if n.g == "f" else "los ") + p; return f"¿Te gustan {l}?", ["Sí,", "me gustan", l + "."], ["No,", "no me gustan", l + "."]
    if lang == "fr": return f"Tu aimes les {p} ?", ["Oui,", "j'aime", f"les {p}."], ["Non,", "je n'aime pas", f"les {p}."]
    if lang == "de": return f"Magst du {p}?", ["Ja,", "ich mag", p + "."], ["Nein,", "ich mag", "keine", p + "."]
    return f"Kan du lide {p}?", ["Ja,", "jeg kan lide", p + "."], ["Nej,", "jeg kan ikke lide", p + "."]

def asked():
    """What customers ask for: (count, adjective, noun, how). The same in every language. Only these have a voice."""
    for at, (k, (paint, *_)) in enumerate(NOUNS.items()):
        # The first towns teach the numbers, so their goods are asked for in all of them.
        more = 4 + at % 2 if k in FRUIT else 6 + (at - 10) % 5 if k in FOOD else 4 + dice(k) % 7
        for i, c in enumerate([1, 2, 3, more]): yield c, None, k, "want" if (i + dice(k, "how")) % 2 else "ask"
        for i, a in enumerate(paint): yield 1 + dice(k, a) % 3, a, k, "want" if (i + dice(k, "how2")) % 2 else "ask"

def pairs():
    """Two things in one breath. Neighbours in the list are sold in the same town."""
    keys = list(NOUNS)
    for a, b in zip(keys, keys[2:]): yield 1 + dice(a, b) % 3, a, 1 + dice(b, a) % 3, b

def book(lang):
    """Every sentence by name, and the names of those that need a voice."""
    rows, spoken = {}, set()
    def add(name, tiles, voice=False):
        tiles = [tiles] if isinstance(tiles, str) else list(tiles)
        tiles[0] = cap(tiles[0]) if tiles[0][0] not in "¿¡" else tiles[0]
        rows[name] = tiles
        if voice: spoken.add(name)
    pool = {(c, a, k): how for c, a, k, how in asked()}
    for k, (paint, *_) in NOUNS.items():
        n = Noun(lang, k)
        rows[f"n.{k}"] = [some(lang, 1, None, n, "nom")[0] + " " + n.sg]; spoken.add(f"n.{k}")
        for a in [None] + paint:
            for c in range(1, 11):
                how = pool.get((c, a, k)); np = some(lang, c, a, n)
                if how == "ask": add(f"ask.{c}.{a or '-'}.{k}", please(lang, np), True)
                add(f"want.{c}.{a or '-'}.{k}", please(lang, [WANT[lang]] + np), how == "want")
            one = some(lang, 1, a, n, "nom")
            add(f"is.{a or '-'}.{k}", [IT_IS[lang]] + one[:-1] + [one[-1] + "."], not a)
        t = the(lang, n)
        add(f"q.price.{k}", COSTS[lang][0].format(t), True)
        q, yes, no = have(lang, n); add(f"q.have.{k}", q, True); add(f"yes.have.{k}", yes, True); add(f"no.have.{k}", no, True)
        if k in LIKED: q, yes, no = like(lang, n); add(f"q.like.{k}", q, True); add(f"yes.like.{k}", yes, True); add(f"no.like.{k}", no, True)
        hues = [a for a in paint if a not in SIZES]
        if len(hues) > 2:
            add(f"q.colour.{k}", COLOUR[lang][0].format(t), True)
            for a in hues: add(f"colour.{a}.{k}", [t, COLOUR[lang][1], is_(lang, a, n) + "."], True)
    for ca, a, cb, b in pairs():
        two = some(lang, ca, None, Noun(lang, a)) + [AND[lang]] + some(lang, cb, None, Noun(lang, b))
        add(f"pair.{ca}.{a}.{cb}.{b}", please(lang, two), True)
    for c in range(2, 11): add(f"costs.{c}", [COSTS[lang][1], NUMBERS[lang][c - 2], COSTS[lang][2]], True)
    for k in STANDING:
        n = Noun(lang, k); add(f"q.where.{k}", WHERE[lang].format(the(lang, n)), True)
        hues = [a for a in NOUNS[k][0] if a not in SIZES]
        for spot, forms in SPOTS.items():
            goes, stands = (forms[i * 5 + col(lang)].split("|") for i in (0, 1))
            for a in [None] + hues: add(f"put.{a or '-'}.{k}.{spot}", [the(lang, n, a)] + goes[:-1] + [goes[-1] + "."], a is None or hues.index(a) == dice(k, spot) % len(hues))
            add(f"at.{k}.{spot}", [the(lang, n) + " " + stands[0]] + stands[1:-1] + [stands[-1] + "."], True)
    for k in PLACES:
        p = Place(lang, k); t = the(lang, p); rows[f"p.{k}"] = [t]; spoken.add(f"p.{k}")
        add(f"q.way.{k}", WHERE[lang].format(t), True); add(f"there.{k}", THERE[lang].format(t), True); add(f"here.{k}", here(lang, p), True)
    for name, forms in FIXED.items(): add(name, forms[col(lang)].split("|"), True)
    for a in ADJS: rows[f"a.{a}"] = [ADJS[a][col(lang)].split()[0]]; spoken.add(f"a.{a}")
    for c in range(1, 11): rows[f"c.{c}"] = [ONE[lang] if c == 1 else NUMBERS[lang][c - 2]]; spoken.add(f"c.{c}")
    for s, forms in SPOTS.items(): rows[f"s.{s}"] = [" ".join(forms[5 + col(lang)].split("|")[1:])]; spoken.add(f"s.{s}")
    return rows, spoken

def bare(tile): return tile.strip(".,!?¡¿ \u202f").strip()

def built(name): return name.split(".")[0] in ("want", "is", "costs", "yes", "no", "colour", "at", "go", "sky", "a") and not re.fullmatch(r"a\.(red|green|yellow|blue|black|white|big|small)", name)

def tiles_spoken(rows, spoken):
    """Every tile the player can tap says itself."""
    out = set()
    for name, tiles in rows.items():
        if built(name) and len(tiles) > 1: out.update(bare(t) for t in tiles)
    return out

def spaced(lang, s): return re.sub(r" ([!?])", "\u202f\\1", s) if lang == "fr" else s

if __name__ == "__main__":
    OUT.mkdir(parents=True, exist_ok=True); goods = [f"good {k} {','.join(v[0]) or '-'} {int(k in LIKED)} {int(k in STANDING)} {GOODS[k][0]}" for k, v in NOUNS.items()]
    goods += [f"{how}.{c}.{a or '-'}.{k}" for c, a, k, how in asked()] + ["pair.%d.%s.%d.%s" % p for p in pairs()]
    for k, forms in MENUS.items(): assert len(forms) == len(LANGS), k
    (OUT / "menus.txt").write_text("".join(k + "\t" + "\t".join(re.sub(r" (?=[!?:;])", "\u202f", f) for f in forms) + "\n" for k, forms in MENUS.items()))
    (OUT / "goods.txt").write_text("\n".join(goods) + "\n"); VOICE.mkdir(parents=True, exist_ok=True); names = None
    for lang in LANGS:
        rows, spoken = book(lang)
        assert names in (None, list(rows)), "every language has the same sentences"; names = list(rows)
        (OUT / f"{lang}.txt").write_text("".join(f"{k}\t{spaced(lang, '|'.join(v))}\n" for k, v in rows.items()))
        said = {" ".join(rows[k]) for k in spoken}; tiles = tiles_spoken(rows, spoken) - said
        (VOICE / f"voice-{lang}.txt").write_text("".join(f"{s}\n" for s in sorted(said) + sorted(tiles)))
        print(lang, len(rows), "sentences,", len(said), "said whole,", len(tiles), "tiles")
