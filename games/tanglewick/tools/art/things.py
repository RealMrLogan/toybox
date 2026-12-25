"""Everything in a maze that isn't Wick, an orc or the ground: what to find, what to beware of, and the bits of the screen."""
from px import Art, INK, dark, drawn, light, mix
from people import C, GOLD, WHITE

K = {**C, "f": "#fff6b0", "q": "#6a4a2a", "u": "#8f8aa8", "U": "#c5c0d8", "W": "#ffffff", "x": "#3a2a35", "d": "#c9b27a", "D": "#e8d5a0", "a": "#8a5a3a", "h": "#3f63c8", "l": "#ff5a2e", "i": "#5aa0d8", "I": "#a8dcf5", "z": "#2f4f6a"}
def pic(rows, shade=.12, ink=INK, colours=K): return drawn(max(map(len, rows)) + 2, len(rows) + 2, 1, 1, rows, colours, shade=shade, ink=ink)
def flat(rows, colours=K): return drawn(max(map(len, rows)), len(rows), 0, 0, rows, colours, shade=0, ink=None)

THINGS = {
    # to find
    "coin0": pic([".yyyy.", "yYyyyy", "yYyTyy", "yYyTyy", "yYyTyy", "yyyyyT", ".yyyT."]), "coin1": pic([".yyy.", "yYyyy", "yYTyy", "yYTyy", "yYTyy", "yyyyT", ".yyT."]),
    "coin2": pic([".y.", "yYy", "yYy", "yYy", "yYy", "yYT", ".T."]), "coin3": pic([".yyy.", "yyyyy", "yyTYy", "yyTYy", "yyTYy", "yyyyT", ".yyT."]),
    "chest": pic(["..nnnnnnnn..", ".nNNNNNNNNn.", "nNNNNNNNNNNn", "nnnnnnnnnnnn", "yyyyyYYyyyyy", "nNnnnYynnnNn", "nNnnnyynnnNn", "nNnnnnnnnnNn", "nnnnnnnnnnnn"]),
    "chest_open": pic([".nnnnnnnnnn.", "nxxxxxxxxxxn", "nxxxxxxxxxxn", "nyYyYyyYyyYn", "yyyYyyYyyYyy", "nNnnnYynnnNn", "nNnnnyynnnNn", "nNnnnnnnnnNn", "nnnnnnnnnnnn"]),
    "boots": pic(["..ggg..ggg", "..gGg..gGg", "..ggg..ggg", "..gggg.gggg", "..ggggggggg", "..SSSSSSSS.", "...ss..ss..", "..SSSSSSSS.", "...ss..ss..", "..SSSSSSSS."]),
    "cloak": pic(["....vv....", "...vVVv...", "..vVxxVv..", "..vxxxxv..", ".vVvxxvVv.", ".vVVvvVVv.", ".vVVVVVVv.", "vVVVVVVVVv", "vVvVVvVVvv", "v..vv..v.."]),
    "pie": pic(["...W..W...", "..W..W....", "...W..W...", "...NNNN...", ".NNrNNrNN.", "NNrNNNNrNN", "nnnnnnnnnn", ".SSSSSSSS.", "..ssssss.."]),
    "bell": pic([".....y....", "....yyy...", "...yYyy...", "..yYyyyy..", "..yYyyyy..", "..yYyyyy..", ".yYyyyyyy.", "yyyyyyyyyy", "TTTTTTTTTT", "....xx...."]),
    "feather": pic([".......CC", ".....CCWC", "....CWWWC", "...CWWcCC", "..CWWcCC.", "..CWcWC..", ".CWcCC...", ".Cc......", "cc......."]),
    "bubble": pic(["...IIII...", "..I....I..", ".I.WW...I.", "I.WW.....I", "I.W......I", "I........I", "I.......iI", ".I.....iI.", "..I..iiI..", "...IIII..."], shade=0, ink=None),
    "magnet": pic([".rrrrrr.", "rrRRRRrr", "rrR..Rrr", "rr....rr", "rr....rr", "rr....rr", "SS....SS", "WW....WW"]),
    "compass": pic(["...yyyy...", ".yyWWWWyy.", ".yWWWrrWy.", "yWWWrrWWWy", "yWWWrxWWWy", "yWWWxhWWWy", "yWWhhWWWWy", ".yWhhWWWy.", ".yyWWWWyy.", "...yyyy..."]),
    "heart": pic([".rr..rr.", "rWWrrrrr", "rWrrrrrr", "rrrrrrrr", ".rrrrrr.", "..rrrr..", "...rr..."]),
    # what orcs do
    "snowball": pic([".WWW.", "WWWWI", "WWWII", "WWIII", ".III."]), "alert": pic(["rr", "rr", "rr", "rr", "..", "rr"], shade=0, ink="#fff8ea"), "lost": pic([".hhh.", "hh.hh", "...hh", "..hh.", ".....", "..hh."], shade=0, ink="#fff8ea"),
    "zz": flat(["VVVV...", "..V....", ".V.....", "VVVV...", "....VVV", ".....V.", "....VVV"]), "dizzy0": flat([".Y.....Y.", "YyY...YyY", ".Y..Y..Y.", "...YyY...", "....Y...."]), "dizzy1": flat(["....Y....", "...YyY...", ".Y..Y..Y.", "YyY...YyY", ".Y.....Y."]),
    "note": flat(["..yyy", "..y.y", "..y.y", ".yy.y", "yyyyy", ".y.yy"]),
    "print": flat([".n.n", "....", "nn..", "nn.."]),
    "puff": flat(["..WW..", ".WWWW.", "WWWWWW", "WWWWUU", ".WWUU.", "..UU.."]), "shard": flat([".n", "nN", "nn"]), "arrow": pic(["...yy...", "..yYYy..", ".yYYYYy.", "yyyYYyyy", "..yYYy..", "..yyyy.."]),
    # the ground's own rules
    "grass0": flat([".....m......m...", "m...mG..m..mG..m", "mG..mG.mG..mG.mG", "mG.mgG.mG.mgG.mG", "mgGmgGmgG.mgGmgG", "mgGmgGmgGmgGmgGG", "mgGmggmgGmggmggG", "mggmggmggmggmggg", "mmgmmgmmgmmgmmgm", ".mmmmmmmmmmmmmm."]),
    "grass1": flat(["......m......m..", "m....mG.m...mG.m", "mG..mG..mG.mG.mG", "mG.mgG.mgG.mgGmG", "mgGmgGmgG.mgGmgG", "mgGmgGmgGmgGmgGG", "mgGmggmgGmggmggG", "mggmggmggmggmggg", "mmgmmgmmgmmgmmgm", ".mmmmmmmmmmmmmm."]),
    "pad": pic(["....ggggg.....", "..ggGGGGggg...", ".gGGGgGGGGgg..", "gGGGGgGGG...gg", "gGgGGgGG..ggGg", "gGGggggggggGGg", "gGGGgGGgGGGGgg", ".gGGgGGGgGGgg.", "..gggGGGGggg..", "....ggggg....."]),
    "vent": flat(["..xxxxxxxxxxxx..", ".xaaaaaaaaaaaax.", ".xaxxxxxxxxxxax.", "xaxxxxxxxxxxxxax", "xaxxxxxxxxxxxxax", "xaxxxxxxxxxxxxax", ".xaxxxxxxxxxxax.", ".xaaaaaaaaaaaax.", "..xxxxxxxxxxxx.."]),
    "vent_hot": flat(["..xxxxxxxxxxxx..", ".xaaaaaaaaaaaax.", ".xallooooooolax.", "xaloooyyyyoooxax".replace("xax", "lax"), "xalooyYYYYyoolax", "xaloooyyyyooolax", ".xallooooooolax.", ".xaaaaaaaaaaaax.", "..xxxxxxxxxxxx.."]),
    "flame0": pic(["......l.....", "..l..ll.....", "..ll.lol..l.", ".lol.looll..", ".loolloyol..", ".lyoooyyoll.", "looyyoyyyol.", "loyyyyyYyyol", "loyYYyyYYyol", "loyYYYYYYyol", ".loyYYYYyol.", "..llooooll.."], shade=0, ink=None),
    "flame1": pic([".....l......", ".....ll..l..", ".l..lol..ll.", ".ll.looll.l.", "..lolyoolol.", ".loooyyoyol.", ".loyyyoyyool", "loyyYyyyyyol", "loyYYyyYYyol", "loyYYYYYYyol", ".loyYYYYyol.", "..llooooll.."], shade=0, ink=None),
    "crystal": pic(["...u.....", "..uU..u..", "..uUu.uu.", ".uUUu.uUu", ".uUuuuuUu", ".uUuUuuUu", "..uuUuuu."]), "crystal_lit": pic(["...c.....", "..cW..c..", "..cWc.cc.", ".cWWc.cWc", ".cWccccWc", ".cWcWccWc", "..ccWccc."]),
    "cloud": flat(["....WWWWW.....", "..WWWWWWWWW...", ".WWWWWWWWWWWW.", "WWWWWWWWWWWWWW", "WWWWWWWWWWWWWW", "UWWWWWWWWWWWWU", ".UUWWWUUWWWUU.", "...UUU..UUU..."]),
    "whirl0": flat(["..BBBBBBBBBBBB..", ".BWWWWWWWWWWBBB.", "BBWBBBBBBBBWWWBB", ".BBWWWWWWWBBBBB.", "..BBBBBBWWWWBB..", "...BWWWWWBBBB...", "...BBBBBWWWB....", "....BWWWBBB.....", ".....BBBWWB.....", ".....BWWBB......", "......BBB......."], {"B": "#7f9cf0", "W": "#ffffff"}),
    "whirl1": flat(["..BBBBBBBBBBBB..", ".BBBWWWWWWWWWWB.", "BBWWWBBBBBBBWBB.", ".BBBBBWWWWWWWBB.", "..BBWWWWBBBBBB..", "...BBBBWWWWWB...", "....BWWWBBBBB...", ".....BBBWWWB....", ".....BWWBBB.....", "......BBWWB.....", ".......BBB......"], {"B": "#7f9cf0", "W": "#ffffff"}),
    "rubble": flat(["......uu....", "..uu.uUUu...", ".uUUuuuUxu..", ".uuUuxuuuUu.", "uUuuuuuUuuux"]),
    "shadow": flat(["..kkkkkkkk..", "kkkkkkkkkkkk", "kkkkkkkkkkkk", "..kkkkkkkk.."], {"k": "#1a1030"}),
    # the screen
    "h_full": pic([".rr...rr.", "rWWr.rrrr", "rWrrrrrrr", "rrrrrrrrr", ".rrrrrrr.", "..rrrrr..", "...rrr...", "....r...."]), "h_empty": pic([".xx...xx.", "xxxx.xxxx", "xxxxxxxxx", "xxxxxxxxx", ".xxxxxxx.", "..xxxxx..", "...xxx...", "....x...."], shade=0),
    "lock": pic(["..ssss..", ".ss..ss.", ".ss..ss.", "yyyyyyyy", "yYyxxyyy", "yYyxxyyy", "yYyyxyyy", "TTTTTTTT"]), "tick": pic([".......GG", "......GGG", "G....GGG.", "GG..GGG..", "GGGGGG...", ".GGGG....", "..GG....."]),
    "crown": pic(["y...y...y", "yy.yyy.yy", "yyyyyyyyy", "yrycycyry", "YYYYYYYYY"]),
    "hanger": pic(["....sss....", "....s.s....", "......s....", ".....s.....", "...sssss...", ".sss...sss.", "sssssssssss"], shade=0), "map": pic(["DD..DDD..DD", "DDDDDDDDDDD", "DgDDDDiDDDD", "DDDrDrDDiDD", "DDDDrDDDDgD", "DgDrDrDDDDD", "DDDDDDDDDDD", "DD..DDD..DD"]),
    "play": pic(["WW......", "WWWW....", "WWWWWW..", "WWWWWWWW", "WWWWWWWW", "WWWWWW..", "WWWW....", "WW......"], shade=0), "pause": pic(["WWW.WWW"] * 8, shade=0), "again": pic(["..WWWW.WW", ".WW..WWWW", "WW....WWW", "WW...WWWW", "WW.......", "WW.....WW", ".WW...WW.", "..WWWWW.."], shade=0),
    "home": pic(["....W....", "...WWW...", "..WWWWW..", ".WWWWWWW.", "WWWWWWWWW", ".WWWWWWW.", ".WWW.WWW.", ".WWW.WWW."], shade=0), "exit": pic(["WWWW.....", "W.....W..", "W.....WW.", "W..WWWWWW", "W..WWWWWW", "W.....WW.", "W.....W..", "WWWW....."], shade=0),
    "back": pic(["...W.....", "..WW.....", ".WWWWWWWW", "WWWWWWWWW", ".WWWWWWWW", "..WW.....", "...W....."], shade=0), "next": pic([".....W...", ".....WW..", "WWWWWWWW.", "WWWWWWWWW", "WWWWWWWW.", ".....WW..", ".....W..."], shade=0),
    "music": pic(["...WWWWWW", "...WWWWWW", "...W....W", "...W....W", ".WWW..WWW", "WWWW.WWWW", ".WW...WW."], shade=0), "sound": pic(["...W..W..", "..WW...W.", "WWWW.W.W.", "WWWW.W.W.", "WWWW.W.W.", "..WW...W.", "...W..W.."], shade=0), "silent": pic(["...W......", "..WW.W...W", "WWWW..W.W.", "WWWW...W..", "WWWW..W.W.", "..WW.W...W", "...W......"], shade=0),
    "endless": pic(["..mm...mm..", ".mGGm.mGGm.", "mGmmGmGmmGm", "mGm.mGm.mGm", "mGmmGmGmmGm", ".mGGm.mGGm.", "..mm...mm.."]),
    # slots in the wardrobe
    "s_hat": pic(["....WW...", "...WWWW..", "...WWWW..", "..WWWWW..", "WWWWWWWWW"], shade=0), "s_body": pic([".WW...WW.", "WWWWWWWWW", "WW.WWW.WW", "...WWW...", "..WWWWW..", "..WWWWW.."], shade=0), "s_folk": pic(["..WWWW..", ".WWWWWW.", ".W.WW.W.", ".WWWWWW.", "..W..W..", "..WWWW.."], shade=0),
    "s_back": pic(["WW.....WW", "WWWW.WWWW", "WWWWWWWWW", ".WWWWWWW.", ".WW.W.WW.", ".W.....W."], shade=0), "s_light": pic(["..WWW..", ".W...W.", ".WWWWW.", ".W.W.W.", ".W.W.W.", "WWWWWWW"], shade=0), "s_friend": pic([".W..W..W.", "WWW.W.WWW", ".W.WWW.W.", "..WWWWW..", "..WWWWW..", "...W.W..."], shade=0), "s_steps": pic(["WW.......", "WWW..WW..", "WWW..WWW.", "WW...WWW.", ".....WW..", "WW.......", "WW...WW.."], shade=0),
}

RUNES = ["#ff6a6a", "#ffc23a", "#6ad86a", "#5ab4ff", "#c07aff"]
SIGNS = [["..W..", ".W.W.", "W.W.W", "..W..", "..W.."], ["WWWWW", "..W..", ".WWW.", "..W..", "WWWWW"], ["W...W", ".W.W.", "..W..", ".WWW.", "W...W"], [".WWW.", "W...W", "W.W.W", "W....", ".WWW."], ["..W..", ".WW..", "..WW.", ".WW..", "..W.."]]
def rune(i, lit=True):
    c = RUNES[i] if lit else "#6a6278"; a = Art(13, 15)
    a.text(1, 1, ["...ccccc...", "..ccccccc..", ".ccccccccc.", "ccccccccccc", "ccccccccccc", "ccccccccccc", "ccccccccccc", "ccccccccccc", ".ccccccccc.", ".ccccccccc.", "..ccccccc..", "...ccccc..."], {"c": c}).shade(.22).outline()
    return a.text(4, 5, SIGNS[i], {"W": "#ffffff" if lit else "#8f88a0"})

def gate(open_):
    """A stone arch, 32 x 34, its foot at the bottom."""
    a = Art(32, 34); stone = "#a8a2b8"
    for y in range(34):
        for x in range(32):
            r = ((x + .5 - 16) / 14) ** 2 + ((y + .5 - 15) / 14) ** 2 if y < 15 else ((x + .5 - 16) / 14) ** 2
            q = ((x + .5 - 16) / 8.6) ** 2 + ((y + .5 - 15.5) / 9) ** 2 if y < 15 else ((x + .5 - 16) / 8.6) ** 2
            if r <= 1 and 1 < y < 33:
                if q > 1: a.put(x, y, stone)
                else: a.put(x, y, ["#fff8d0", "#ffe07a", "#8ff0e0", "#5ac8f0"][min(3, int(abs((x - 16) * .22 + (y - 17) * .1) + (x * 3 + y * 5) % 4 * .28))] if open_ else ["#3a2a50", "#2a1c3e"][(x // 3 + y // 3) % 2])
    for y in range(6, 33, 6): [a.put(x, y, dark(stone, .4)) for x in [*range(2, 8), *range(24, 30)] if a.on(x, y)]
    a.shade(.2).outline()
    for x, y in ((3, 28), (4, 22), (26, 17), (27, 30), (5, 12), (24, 8)): a.rect(x, y, 3, 2, "#5aa845").put(x + 1, y, "#8fd05a")
    if not open_:
        for i in range(-1, 2): a.line(8, 16 + i * 6, 23, 22 + i * 6, "#5a8a3a"); a.line(8, 22 + i * 6, 23, 16 + i * 6, "#7a5a3a")
        for x, y in ((12, 16), (18, 21), (11, 26), (20, 28)): a.put(x, y, "#ff8fb5")
    return a

# ---- Bits of scenery: six for the ground and four for the tops of walls, a world

def deco():
    p = lambda *r, **k: pic(list(r), **k); f = lambda *r: flat(list(r))
    flower = lambda c: flat([".c.", "cyc", ".c.", ".g."], {"c": c, "y": GOLD, "g": "#3f8a3a"})
    tuft = lambda c, d: flat(["c..c.", ".cd.c", ".ddcd"], {"c": c, "d": d})
    peb = lambda c: flat([".LL.", "LccL", "cccd", ".dd."], {"L": light(c, .3), "c": c, "d": dark(c, .3)})
    shroom = lambda c: p(".rrr.", "rWrrr", "rrrWr", "..W..", "..W..", colours={"r": c, "W": WHITE})
    return [
        ([flower("#ff8fb5"), flower("#ffffff"), tuft("#5aa845", "#3f8a3a"), tuft("#5aa845", "#3f8a3a"), peb("#b8b4a0"), shroom("#e2443f")], [flower("#ff8fb5"), flower("#fff0a0"), p("rr", "rr"), flower("#b0a0ff")]),
        ([peb("#d8a060"), peb("#c88a50"), f("..W..W", ".WWWW.", "W.W..."), tuft("#b0a040", "#8a7a30"), p("..g..", "g.g.g", "ggggg", "..g..", "..g.."), f("DdD", "dDd")], [p(".g.g", "gggg", ".gg."), p("..G..", "G.g..", "gggG.", "..gg.", "..g.."), flower("#ff6fa0"), peb("#f0b070")]),
        ([p(".p.p.", "pWpWp", "ppppp", ".ppp."), p("..o..", ".ooo.", "ooooo", ".o.o."), f("W.W", ".W.", "W.W"), peb("#c8b8a8"), tuft("#5ac8a0", "#2f9a7a"), p(".ii.", "iWii", "iiii")], [p("r.r.r", "r.r.r", ".rrr.", "..r.."), p("o.o", "ooo", ".o."), tuft("#5ac8a0", "#2f9a7a"), p("v.v", "vvv", ".v.")]),
        ([shroom("#8a6ac8"), tuft("#6a8a3a", "#4a6a2a"), tuft("#6a8a3a", "#4a6a2a"), f(".zzzz.", "zziizz", ".zzzz."), peb("#7a7a60"), shroom("#c8a050")], [flower("#c080ff"), p("a", "a", "g", "g"), shroom("#e07050"), flower("#ffe07a")]),
        ([f("W.W", ".W.", "W.W"), peb("#7a9ac8"), f(".WWWW.", "WWWWWW"), p(".I.", "IWI", "IIi", ".i."), peb("#8aa8d0"), f(".W.", "W.W", ".W.")], [p("..I..", ".IWI.", ".IIi.", "IIiii"), f("W.W", ".W.", "W.W"), p(".g.", "ggg", "WgW", "ggg", ".a."), p("I.I", "III")]),
        ([p(".c.", "cWc", ".c."), peb("#7a68a0"), peb("#8a78b0"), shroom("#5ac8d8"), p("v..", "vV.", "vvv"), f("u..u", ".uu.")], [p("..V..", ".VWv.", ".VVv.", "vVvvv"), p(".c.", "cWc", "ccc"), shroom("#5ac8d8"), p("V.v", "VVv")]),
        ([peb("#6a5a60"), peb("#5a4a50"), f("..l.", ".lol", "ll.."), f("x..x.", ".xx.x"), p("xx.", "xax", ".xx"), tuft("#7a5a40", "#5a4030")], [p(".x.", "xxx", "xlx", "xox"), peb("#8a7a80"), p("..x.", "xx..", ".xxx", "..x."), f(".l.", "lol", ".l.")]),
        ([f("..y..", "yyYyy", ".yyy.", ".y.y."), f("W.W", ".W.", "W.W"), f(".WWW.", "WWWWW"), flower("#ffffff"), f("..W.", ".WWW"), f(".Y.", "YYY", ".Y.")], [p("..y..", "yyyyy", ".yyy."), flower("#ffb0d8"), flower("#a0c0ff"), p("rr..", "oorr", "yyoo", "ggyy")]),
    ]

# ---- Frames that stretch: 24 px square, 8 px corners

def frame(face, edge, lit, shadow, lip=0, ink=INK):
    a = Art(24, 24)
    for y in range(24):
        for x in range(24):
            i, j = min(x, 23 - x), min(y, 23 - y)
            if i + j < 2 : continue
            if i == 0 or j == 0 or i + j == 2: a.put(x, y, ink); continue
            c = face
            if i == 1 or j == 1 or (i == 2 and j == 2): c = lit if (y < 12 and j <= i) or (x < 12 and i < j) else shadow
            if edge and (i in (3,) and j >= 3 or j in (3,) and i >= 3): c = edge
            a.put(x, y, c)
    if lip:
        for y in range(23 - lip, 23):
            for x in range(1, 23):
                if a.on(x, y) and tuple(a.a[y, x, :3]) != ink: a.put(x, y, dark(shadow, .25))
        a.rect(2, 22 - lip, 20, 1, ink)
    return a
FRAMES = {
    "parchment": frame("#f6e6bd", "#e3c88f", "#fff6da", "#d9bb80"), "wood": frame("#8a5a38", "#73482c", "#b07a4c", "#5f3a24"), "dark": frame("#3a2a4e", "#4c3a66", "#5c4a78", "#2a1c3c"),
    "gold": frame("#f2b632", None, "#ffe07a", "#cf8f22", 3), "gold_down": frame("#d99a26", None, "#c08420", "#e8b040"),
    "green": frame("#4fa04a", None, "#8fd06a", "#35793a", 3), "green_down": frame("#3f8a42", None, "#2f6a34", "#5aa850"),
    "plum": frame("#6b4d96", None, "#9a7ac8", "#4a3272", 3), "plum_down": frame("#553c7c", None, "#402c60", "#6b4d96"),
    "grey": frame("#9a93a8", None, "#c0bacc", "#77708a", 3), "tile": frame("#e9d3a0", None, "#fbedc8", "#c8a86a"), "tile_on": frame("#ffe9a8", "#f2b632", "#fff6da", "#e0a83a"), "tile_off": frame("#cbbfae", None, "#ddd3c4", "#a89a88"),
}
