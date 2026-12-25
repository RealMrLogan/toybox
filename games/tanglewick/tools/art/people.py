"""Wick and everything there is to wear. Every layer is drawn in the same 28 x 34 cell, feet at (14, 32), so layers just stack.

A cell is one direction (down, up, side; left is the side one flipped) and one step (standing, one foot, the other foot).
"""
from px import Art, INK, dark, drawn, light, mix

W, H = 28, 34
DIRS = ["down", "up", "side"]
HX, HY, LOW = 8, 10, 2  # the top left of the head inside its outline; heads and hats are drawn, then lowered onto the shoulders
WHITE, GOLD, STEEL, WOOD, BLACK = "#fff8ea", "#f7c843", "#b9c4d8", "#9a6238", "#2f2440"


def cell(): return Art(W, H)

# ---- Who Wick is: a head and two hands

FACE = ["..ssss", ".sssss", "ssssss", "ssssss", "ssssss", "sssess", "sssess", "sscsss", "sssssm", ".sssss"]
SIDE = ["..ssssssss..", ".ssssssssss.", "ssssssssssss", "ssssssssssss", "ssssssssssss", "sssttsssssess"[:12], "sssttssssess", "sssssssscsss", "ssssssssssms", ".ssssssssss."]
SIDE[5] = "sssttssssess"

def folk(skin, hair=None, front=(), side=(), back=(), top=0, eye=BLACK, cheek=None, extra=None, ears=True):
    """[front], [side] and [back] are hair in letters, starting [top] rows above the head."""
    c = {"s": skin, "t": dark(skin, .2), "e": eye, "c": cheek or mix(skin, "#ff5a6a", .38), "m": mix(skin, "#8a2436", .6)}
    if hair: c |= {"h": hair, "H": light(hair, .3), "g": dark(hair, .25), "y": "#ffe36b", "o": "#ff9a2e", "r": "#e8522a", "w": WHITE, "k": BLACK, "p": "#ff9db5"}
    out = {}
    for d in DIRS:
        a = cell()
        if d == "down": a.text(HX, HY, FACE, c, mirror=True)
        elif d == "side": a.text(HX, HY, SIDE if ears else [r.replace("t", "s") for r in SIDE], c)
        else: a.text(HX, HY, [r.replace("e", "s").replace("c", "s").replace("m", "s") for r in FACE], c, mirror=True)
        a.shade(.12)
        locks = {"down": front, "side": side, "up": back}[d]
        if locks: a.paste(cell().text(HX + (12 - len(locks[0])) // 2 if d != "side" else HX - (len(locks[0]) - 12), HY - top, locks, c).shade(.12))
        if d == "down": [a.put(x, HY + 5, eye) and a.put(x, HY + 6, eye) for x in (HX + 3, HX + 8)] if front and eye else None
        if extra: extra(a, d, c)
        out[d] = a.moved(0, LOW).outline()
    return out


def hands(skin, d, step):
    a = cell(); s = {0: (0, 0), 1: (1, -1), 2: (-1, 1)}[step]; up = 1 if step else 0
    if d == "side": x = {0: 13, 1: 16, 2: 11}[step]; a.rect(x, 26 - up, 2, 2, skin)
    else: a.rect(8, 26 - up + s[0], 2, 2, skin).rect(18, 26 - up + s[1], 2, 2, skin)
    return a.shade(.1).outline()


FLAME_F = ["......y.....", ".....yy.....", "..y..yyo.y..", "..yy.yoo.yy.", ".yyoyooooyo.", ".yoooooooooo", ".oooooooooo.", "oooooooooooo", "ooroooorooro", "oor.oor..roo", "or........ro", "o..........o", "r..........r"]
FLAME_S = [".....y......", "....yy......", ".y..yyo..y..", ".yy.yoo.yy..", "yyoyooooyo..", "yooooooooooo", "ooooooooooo.", "oooooooooooo", "ooooooooroor", "oorooor..r..", "orroor......", "orrr........", "rrrr........", "rrr.........", ".r.........."]
FLAME_B = ["......y.....", ".....yy.....", "..y..yyo.y..", "..yy.yoo.yy.", ".yyoyooooyo.", ".yoooooooooo", ".oooooooooo.", "oooooooooooo", "oooorooooroo", "oorooorooroo", "oorooorooroo", "oororoorrooo", "rorroorrooor", "rrrroorrrrrr", "rrrrrrrrrrrr", ".rr.rrrr.rr."]

CURLS_F = ["..hh.hh.hh..", ".hHhhHhhHhh.", "hhhhhhhhhhhh", "hHhhHhhhHhhh", "hhhhhhhhhhhh", "hhghhghhghhh", "hh........hh", "gh........hg", "hh........hh", ".g........g."]
CURLS_S = ["..hh.hh.hh..", ".hHhhHhhHhh.", "hhhhhhhhhhhh", "hHhhHhhhHhhh", "hhhhhhhhhhhh", "hhhhghhghhg.", "hhhgh.......", "hghh........", "hhhg........", ".hh........."]
CURLS_B = ["..hh.hh.hh..", ".hHhhHhhHhh.", "hhhhhhhhhhhh", "hHhhHhhhHhhh", "hhhhhhhhhhhh", "hhghhghhghhh", "hHhhhHhhhHhh", "ghhghhghhghg", "hhhhhhhhhhhh", ".gghhgghhgg."]
BRAIDS_F = ["...hhhhhh...", ".hHHhhhHHhh.", ".hhhhhhhhhh.", "hhhhhhhhhhhh", "hhhh....hhhh", "hh........hh", "h..........h", "h..........h", "h..........h"]
def braids(a, d, c):
    for x in ((7, 20) if d != "side" else (9,)):
        for i in range(7): a.rect(x - (x < 12), 18 + i, 2, 1, c["h"] if i % 2 else c["H"])
        a.rect(x - (x < 12), 25, 2, 1, "#e8455a")
BOB_F = ["...hhhhhh...", ".hhHHHhhhhh.", ".hHHhhhhhhh.", "hhhhhhhhhhhh", "hhhhhhhhhhhh", "hhghhh..ghhh", "hh........hh", "hh........hh", "hh........hh", "hh........hh", "gg........gg"]
BOB_S = ["...hhhhhh...", ".hhHHHhhhhh.", ".hHHhhhhhhh.", "hhhhhhhhhhhh", "hhhhhhhhhhhh", "hhhhhhhhg...", "hhhhhhh.....", "hhhhhhg.....", "hhhhhh......", "hhhhhg......", "ggggg......."]
SOLID = ["...hhhhhh...", ".hhHHHhhhhh.", ".hHHhhhhhhh.", "hhhhhhhhhhhh", "hhhhhhhhhhhh", "hhhhhhhhhhhh", "hhghhhhhghhh", "hhhhhghhhhhh", "hhghhghhghhh", "hhhhhhhhhhhh", "gghgghgghggg"]
def pointed(a, d, c):
    if d == "side": a.rect(11, 14, 1, 1, c["s"]).rect(10, 15, 3, 1, c["s"]).rect(11, 16, 2, 1, c["t"])
    else:
        for x, s in ((7, -1), (20, 1)): a.rect(x, 15, 1, 3, c["s"]).put(x + s, 14, c["s"]).put(x + s, 15, c["s"]).put(x + 2 * s, 13, c["s"])
def beard(a, d, c):
    if d == "down": a.text(8, 17, ["hhh......hhh", "hhhhHhhhhhhh", "hhhhhhhhhhhh", ".hhhhhhhhhh.", "..hhhhhhhh..", "...hghhgh..."], c).put(13, 18, c["m"]).put(14, 18, c["m"])
    if d == "side": a.text(12, 17, ["hhhh..hhh", "hhhhhhhhh", ".hhhhhhhh", "..hhhhhh.", "...hghh.."], c)

def beast(ears, muzzle=None, mask=None):
    """Ears are (x, y, rows) for the left one, seen from the front; the muzzle and mask are colours."""
    def paint(a, d, c):
        x0, y0, rows, colours = ears; w = len(rows[0]); k = {**c, **colours}
        flat = [r.replace("p", "f") for r in rows] if d == "up" else rows
        if d == "side": a.text(x0 + 2, y0, rows, k)
        else: a.text(x0, y0, flat, k).text(28 - x0 - w, y0, [r[::-1] for r in flat], k)
        if mask and d != "up": a.rect(*((9, 14, 4, 4) if d == "down" else (15, 14, 5, 4)), mask)
        if mask and d == "down": a.rect(15, 14, 4, 4, mask)
        if muzzle:
            if d == "down": a.rect(11, 17, 6, 3, muzzle).rect(13, 17, 2, 1, BLACK)
            if d == "side": a.rect(17, 17, 4, 2, muzzle).put(20, 17, BLACK).rect(16, 19, 3, 1, muzzle)
        if d == "down": a.rect(11, 15, 1, 2, BLACK).rect(16, 15, 1, 2, BLACK)
        if d == "side": a.rect(17, 15, 1, 2, BLACK)
    return paint

def owl(a, d, c):
    for x in ((8, 18) if d != "side" else (10,)): a.rect(x, 8, 2, 2, c["t"]).put(x if x < 14 else x + 1, 7, c["t"])
    if d == "down": a.oval(11, 15.5, 2.6, 2.6, WHITE).oval(17, 15.5, 2.6, 2.6, WHITE).rect(11, 15, 1, 2, BLACK).rect(16, 15, 1, 2, BLACK).rect(13, 17, 2, 2, "#f7a23b")
    if d == "side": a.oval(16, 15.5, 2.6, 2.6, WHITE).rect(16, 15, 1, 2, BLACK).rect(20, 16, 2, 2, "#f7a23b")
def frog(a, d, c):
    for x in ((10, 18) if d != "side" else (15,)):
        a.oval(x, 10, 2.6, 2.6, c["s"])
        if d != "up": a.oval(x, 10, 1.6, 1.6, WHITE).rect(x - (x < 14), 9, 1, 2, BLACK)
    if d == "down": a.rect(10, 17, 8, 1, c["m"]).rect(10, 18, 8, 2, "#e9f7a8")
    if d == "side": a.rect(15, 17, 5, 1, c["m"]).rect(14, 18, 5, 2, "#e9f7a8")
def toadstool(a, d, c):
    a.text(5, 4, ["......rrrrrr......", "....rrrrwwrrrr....", "..rrwwrrwwrrrrrr..", ".rrrwwrrrrrrwwrrr.", ".rrrrrrrrrrrwwrrr.", "rrwwrrrrwwrrrrrrrr", "rrwwrrrrwwrrrrwwrr", "rrrrrrrrrrrrrrwwrr", ".gggggggggggggggg."], {"r": "#e2443f", "w": WHITE, "g": "#f3d9b0"})
    if d == "down": a.rect(11, 15, 1, 2, BLACK).rect(16, 15, 1, 2, BLACK)
def golem(a, d, c):
    a.rect(9, 9, 5, 2, "#7fae52").rect(12, 8, 3, 1, "#a4cf62").rect(16, 10, 3, 1, "#7fae52")
    if d != "up":
        for x in ((10, 16) if d == "down" else (16,)): a.rect(x, 15, 2, 2, "#66f0e6")
        a.line(9 if d == "down" else 10, 18, 12, 19, c["t"])
    else: a.line(11, 13, 14, 16, c["t"]).line(14, 16, 13, 18, c["t"])
def ghost(a, d, c):
    a.rect(13, 8, 3, 2, c["s"]).rect(15, 7, 2, 2, c["s"])
    if d == "down": a.rect(11, 15, 1, 3, BLACK).rect(16, 15, 1, 3, BLACK).rect(13, 18, 2, 1, BLACK)
    if d == "side": a.rect(17, 15, 1, 3, BLACK)
def drake(a, d, c):
    horn = "#ffe9b0"
    for x, s in (((9, -1), (18, 1)) if d != "side" else ((11, -1),)): a.rect(x, 8, 2, 2, horn).put(x if s < 0 else x + 1, 7, horn)
    for y in (8, 10, 12) if d == "up" else (8,): a.rect(13, y, 2, 1, "#ffb13d")
    if d == "down": a.rect(11, 17, 6, 3, light(c["s"], .3)).put(12, 17, BLACK).put(15, 17, BLACK)
    if d == "side": a.rect(17, 17, 5, 2, light(c["s"], .3)).put(20, 17, BLACK); a.rect(8, 12, 1, 5, "#ffb13d")

TRI = ["f..", "ff.", "fpf", "fpp", "fpp"]
FOLK = {  # id: (title, skin of the hands, heads)
    "wick": ("Wick", "#ffd2a6", folk("#ffd2a6", "#ff9a2e", FLAME_F, FLAME_S, FLAME_B, top=6)),
    "rowan": ("Rowan", "#a9673f", folk("#a9673f", "#4a2a35", CURLS_F, CURLS_S, CURLS_B, top=1)),
    "juniper": ("Juniper", "#e8b184", folk("#e8b184", "#3d3a6b", BRAIDS_F, [r[:12] for r in BOB_S[:8]], SOLID[:9], extra=braids)),
    "hazel": ("Hazel", "#ffdcb8", folk("#ffdcb8", "#f2cf63", BOB_F, BOB_S, SOLID)),
    "sorrel": ("Sorrel", "#7c4a34", folk("#7c4a34", "#e9e4f2", BOB_F[:6], BOB_S[:7], SOLID[:9])),
    "elf": ("Elf", "#f6d8b4", folk("#f6d8b4", "#7fd0a2", BOB_F[:9], BOB_S, SOLID, extra=pointed)),
    "dwarf": ("Dwarf", "#f0ad86", folk("#f0ad86", "#c9532c", BOB_F[:5], BOB_S[:6], SOLID[:9], extra=beard)),
    "fox": ("Fox", "#3a2a35", folk("#ef8136", extra=beast((8, 6, TRI, {"f": "#ef8136", "p": "#3a2a35"}), WHITE), eye=None, ears=False)),
    "cat": ("Cat", "#8f8aa8", folk("#8f8aa8", extra=beast((8, 6, TRI, {"f": "#8f8aa8", "p": "#ffadc0"}), "#e9e4f2"), eye=None, ears=False)),
    "rabbit": ("Rabbit", "#f4ece2", folk("#f4ece2", extra=beast((9, 2, ["ff.", "fpf", "fpf", "fpf", "fpf", "fpf", "fpf", "fff"], {"f": "#f4ece2", "p": "#ffadc0"}), "#ffffff"), eye=None, ears=False)),
    "bear": ("Bear", "#8a5a3a", folk("#8a5a3a", extra=beast((8, 7, ["fff", "fpf", "fff"], {"f": "#8a5a3a", "p": "#d9a26c"}), "#d9a26c"), eye=None, ears=False)),
    "panda": ("Panda", "#4b4a5e", folk("#f4efe6", extra=beast((8, 7, ["fff", "fff", "fff"], {"f": "#4b4a5e"}), "#ffffff", "#4b4a5e"), eye=None, ears=False)),
    "frog": ("Frog", "#79c24d", folk("#79c24d", extra=frog, eye=None, ears=False)),
    "owl": ("Owl", "#b98a5e", folk("#b98a5e", extra=owl, eye=None, ears=False)),
    "toadstool": ("Toadstool", "#f8ead2", folk("#f8ead2", extra=toadstool, ears=False)),
    "golem": ("Mossy golem", "#9aa0a8", folk("#9aa0a8", extra=golem, eye=None, ears=False)),
    "ghost": ("Friendly ghost", "#dff2ff", folk("#dff2ff", extra=ghost, eye=None, ears=False)),
    "drake": ("Dragonling", "#c8405a", folk("#c8405a", extra=drake, ears=False)),
}

# ---- Outfits

def outfit(main, trim=GOLD, belt="#6b4226", leg="#5b4a6e", boot="#6b4226", sleeve=None, robe=False, mark=None):
    """[mark] paints on the front, given the picture, direction and the row of the shoulders."""
    out = {}
    for d in DIRS:
        for step in range(3):
            a = cell(); up = 1 if step else 0; y = 22 - up; sl = sleeve or main
            tall = 8 if robe else 6
            if d == "side":
                f = {0: ((12, 0), (14, 0)), 1: ((10, 1), (16, 0)), 2: ((12, 0), (14, 1))}[step]
                for x, lift in f: a.rect(x, 27, 2, 4 - lift, leg).rect(x, 30 - lift, 3, 2, boot)
                a.rect(11, y, 6, tall, main).rect(10, y + tall - 2, 8, 2, main)
                if belt: a.rect(11, y + 3, 6, 1, belt)
                a.rect(10, y + tall - 1, 8, 1, trim)
                if mark: mark(a, d, y)
                x = {0: 13, 1: 15, 2: 11}[step]
                a.shade().outline().paste(cell().rect(13, y + 1, 2, 2, sl).rect(x, y + 3, 2, 1, sl).shade().outline(dark(sl, .5)))
            else:
                l, r = {0: (0, 0), 1: (1, 0), 2: (0, 1)}[step]
                a.rect(11, 27, 2, 4 - l, leg).rect(15, 27, 2, 4 - r, leg).rect(10, 30 - l, 3, 2, boot).rect(15, 30 - r, 3, 2, boot)
                a.rect(10, y, 8, tall, main).rect(9, y + tall - 2, 10, 2, main)
                if belt: a.rect(10, y + 3, 8, 1, belt)
                if belt and d == "down": a.rect(13, y + 3, 2, 1, trim)
                a.rect(9, y + tall - 1, 10, 1, trim)
                if mark: mark(a, d, y)
                s = {0: (0, 0), 1: (1, -1), 2: (-1, 1)}[step]
                a.shade().outline()
                for x, k in ((8, s[0]), (18, s[1])): a.paste(cell().rect(x, y + 1, 2, 3 + k, sl).shade().outline(dark(sl, .6)))
            out[d, step] = a
    return out


def stripes(c): return lambda a, d, y: [a.rect(10 if d != "side" else 11, y + k, 8 if d != "side" else 6, 1, c) for k in (1, 3)]
def chest(rows, colours, x=12): return lambda a, d, y: a.text(x if d == "down" else 14, y, rows, colours) if d != "up" else None
def dots(c): return lambda a, d, y: [a.put(x, y + j, c) for x, j in ((11, 1), (14, 2), (16, 1), (12, 4), (15, 5), (10, 6), (17, 4))]
def buttons(c): return lambda a, d, y: a.rect(13, y, 2, 6, light(c, .1)).put(13, y + 1, GOLD).put(13, y + 3, GOLD) if d == "down" else None
def leaves(a, d, y): [a.rect(x, y + j, 2, 1, "#8fd05a" if (x + j) % 2 else "#3f8a3a") for j in range(5) for x in range(10 + j % 2, 18, 2) if d != "side" or 11 <= x < 16]
def scales(c): return lambda a, d, y: [a.put(x, y + j, c) for j in range(5) for x in range(10 + j % 2, 18, 2) if d != "side" or 11 <= x < 17]
def patch(a, d, y): a.rect(11, y + 3, 2, 2, "#e8b84a").rect(15, y + 1, 2, 2, "#7fb3d9")
def bones(a, d, y): [a.rect(11, y + k, 6, 1, WHITE) for k in (0, 2, 4)] and a.rect(13, y, 2, 5, WHITE)
def fur(c): return lambda a, d, y: a.rect(10 if d != "side" else 11, y, 8 if d != "side" else 6, 2, c)
def moons(a, d, y): a.text(11, y + 1, [".yy...", "y....y", "y.....", ".yy.y."], {"y": "#ffe9a0"}).put(16, y + 6, "#ffe9a0")

OUTFITS = {
    "blue": ("Blue tunic", outfit("#4a6fd8", "#ffd76a")),
    "berry": ("Berry tunic", outfit("#c43f6d", "#ffd0a6", leg="#4d3a5e")),
    "farm": ("Farmhand", outfit("#5a86b8", "#456c98", None, "#5a86b8", "#7a4f2c", sleeve="#f0e2c0", mark=chest(["ww..ww", "bb..bb", "bbbbbb"], {"w": "#f0e2c0", "b": "#6f9bcc"}, 11))),
    "stripes": ("Sailor stripes", outfit(WHITE, "#3a5ba8", None, "#3a5ba8", BLACK, mark=stripes("#3a5ba8"))),
    "patches": ("Patchwork", outfit("#b06a3c", "#e3bb84", mark=patch)),
    "leaves": ("Leaf suit", outfit("#57a744", "#8fd05a", "#7a4f2c", "#7a5a3a", "#5a3d28", mark=leaves)),
    "baker": ("Baker", outfit("#fff4dd", "#f0c9a0", None, "#8a6a5a", "#5a3d28", mark=chest(["w....w", "wwwwww", "wrrrrw", "wwwwww"], {"w": "#ffffff", "r": "#ffb3a0"}, 11))),
    "scout": ("Woodland scout", outfit("#6d7d3c", "#d9c27a", mark=chest(["k....k", ".k..k.", "..kk..", "..kk.."], {"k": "#c9543a"}, 11))),
    "monk": ("Monk's robe", outfit("#8a5a34", "#6b4226", "#e9d6a0", robe=True)),
    "snow": ("Snow coat", outfit("#6fb7e0", WHITE, "#3a6a98", mark=fur(WHITE))),
    "berries": ("Spotty dress", outfit("#ef5d74", WHITE, None, "#ffd2a6", "#b83048", mark=dots(WHITE))),
    "chain": ("Chain mail", outfit("#9aa7bd", "#c43f4f", "#5a3d28", "#6f7890", "#4b4a5e", mark=scales("#c9d3e4"))),
    "wizard": ("Wizard's robe", outfit("#5c3fae", "#ffd76a", "#ffd76a", robe=True, mark=moons)),
    "jester": ("Jester", outfit("#e2443f", GOLD, None, "#3f9f5a", GOLD, sleeve="#3f9f5a", mark=lambda a, d, y: a.rect(14, y, 4, 5, "#3f9f5a") if d != "side" else None)),
    "bones": ("Bony pyjamas", outfit("#3a3350", "#3a3350", None, "#3a3350", WHITE, mark=bones)),
    "knight": ("Shining armour", outfit("#dfe7f3", GOLD, "#8c98b4", "#aab6cc", "#8c98b4", mark=chest(["......", ".bbbb.", ".byyb.", "..bb.."], {"b": "#3f63c8", "y": GOLD}, 11))),
    "dragon": ("Dragon scales", outfit("#2f8f62", "#ffb13d", "#1f5f4a", "#226a4c", "#1f5f4a", mark=scales("#6fd68a"))),
    "royal": ("Royal robes", outfit("#a02848", GOLD, GOLD, robe=True, mark=lambda a, d, y: (fur(WHITE)(a, d, y), a.rect(13, y + 2, 2, 5, WHITE) if d == "down" else None))),
    "stars": ("Starry night", outfit("#27306e", "#9fd8ff", "#9fd8ff", "#27306e", "#141a44", robe=True, mark=dots("#fff0a8"))),
    "ember": ("Ember mail", outfit("#3a2a38", "#ff8a2e", "#ff5a2e", "#3a2a38", "#251a28", mark=scales("#ff7a2e"))),
}

# ---- Hats: letters, with the row of the head they start at. The back is the front without its badge.

def hat(top, front, colours, side=None, back=None, shade=.16, x=None):
    out = {}
    for d, rows in (("down", front), ("side", side or front), ("up", back or front)):
        w = max(map(len, rows)); left = (14 - w // 2) if x is None or d != "side" else x
        out[d] = drawn(W, H, left, HY + LOW + top, rows, colours, shade=shade)
    return out

C = {"r": "#d8404a", "R": "#a82c3c", "y": GOLD, "Y": "#fff0a0", "g": "#5aa845", "G": "#8fd05a", "b": "#4a6fd8", "B": "#8fb0ff", "w": WHITE, "k": "#4b3a5e", "n": "#a06a3a", "N": "#d9a865",
     "s": "#aab6cc", "S": "#e6edf8", "p": "#ff8fb5", "v": "#6a48b8", "V": "#a88af0", "o": "#ff9a2e", "c": "#7fe0ea", "C": "#d8fbff", "t": "#e3c27a", "T": "#c49a4e", "e": "#2f2440", "m": "#3f8a3a"}
HATS = {
    "none": ("No hat", None),
    "leaf": ("Leaf", hat(-4, ["......m.", "...GGm..", "..GGgG..", ".GgGG...", "..gG...."], C)),
    "acorn": ("Acorn cap", hat(-4, [".....nn.....", "....NnnN....", "..NnNnNnNn..", ".NnNnNnNnNn.", "nNnNnNnNnNnN", "nnnnnnnnnnnn"], C)),
    "feather": ("Feather cap", hat(-4, ["...........w", "..........ww", "....rrrr.wr.", "..rrrrrrrw..", ".rrrrrrrrrr.", "rrrrrrrrrrrr", "RRRRRRRRRRRR"], C, side=["ww..........", ".ww.........", "..wrrrrr....", "..rwrrrrrr..", ".rrrrrrrrrr.", "rrrrrrrrrrrrr", "RRRRRRRRRRRRRRR"], x=8)),
    "flowers": ("Flower wreath", hat(0, [".pp.ww.yy.pp", "ppyppwwyypyp", "mppmwwmyymmp", "g.mm.mm.mm.g"], C, shade=.06)),
    "straw": ("Straw hat", hat(-3, ["......tttttt......", ".....tTttTttt.....", ".....ttTttTtt.....", ".....rrrrrrrr.....", "..tttTttTttTtttt..", ".ttTttTttTttTttTt."], C)),
    "nest": ("Bird's nest", hat(-5, [".......bb...", "......bebo..", "..ww..bbb...", ".NwwwNbbbNN.", "NnNwNnNbNnNN", "nNnNnNnNnNnN", ".nnNnnNnnNn."], C)),
    "hood": ("Forest hood", hat(-3, ["......mm......", "....mggggm....", "..mggggggggm..", ".mggggggggggm.", ".ggggggggggggg"[:14], "mggggggggggggm", "mgg........ggm", "mg..........gm", "mg..........gm", "mg..........gm", "mgg........ggm", ".mg........gm."], C,
                            side=["...mm.........", "..mggggm......", ".mggggggggm...", "mgggggggggggm.", "ggggggggggggg.", "gggggggggggggm", "gggggggg....m.", "ggggggg.......", "gggggg........", "gggggg........", "ggggggg.......", ".gggggg......."],
                            back=["......mm......", "....mggggm....", "..mggggggggm..", ".mggggggggggm.", ".gggggggggggg.", "mggggggggggggm", "mggggggggggggm", "gggggggggggggg", "gggggggggggggg", "mggggggggggggm", "mggggggggggggm", ".mggggggggggm."], x=7)),
    "pot": ("Soup pot", hat(-3, ["....ssssss....", "...sSSssssss..", "...sSssssssk..", ".kksSssssssskk", ".k.sssssssss.k", ".kkssssssssskk", "...kkkkkkkkk.."], C)),
    "candle": ("Candle hat", hat(-9, ["....o...", "...oYo..", "...oYo..", "....o...", "...ww...", "...www..", "...www..", "..wwwww.", ".TTTTTT.", "TyyyyyyT"], C)),
    "witch": ("Witch's hat", hat(-9, [".......vv.....", ".....vvv......", ".....vvvv.....", "....vvvvv.....", "....vvvvvv....", "...vvvvvvvv...", "...ooooyyoo...", ".vvvvvvvvvvvv.", "vvvvvvvvvvvvvv"], C)),
    "knight": ("Knight's helm", hat(-5, ["......rr....", ".....rrrr...", ".....rrr....", "..sssSSsss..", ".sSSssssss s".replace(" ", "s"), "sSSsssssssss", "sSssssssssss", "ssssssssssss", "seeeeeeeeees", "seeeeeeeeees", "sss.ssss.sss", "ss...ss...ss"], C,
                                 side=["rrrr........", ".rrrrr......", "..rrrr......", "..sssSSsss..", ".sSSsssssss.", "sSSsssssssss", "sSssssssssss", "ssssssssssss", "sssssseeeeee", "sssssseeeeee", "ssssssss.sss", "sssssss...ss"], back=["......rr....", ".....rrrr...", ".....rrrr...", "..sssrrsss..", ".sSSsrrssss.", "sSSssssssSss", "sSssssssssss", "ssssssssssss", "ssssssssssss", "ssssssssssss", "ssssssssssss", "ssssssssssss"])),
    "antlers": ("Antlers", hat(-7, ["N..N......N..N", "NN.N......N.NN", ".NNN......NNN.", "..NN......NN..", "...NN....NN...", "...NN....NN...", "..nnnnnnnnnn..", ".nnnnnnnnnnnn."], C)),
    "jester": ("Jester's cap", hat(-5, ["..rrr....mmm..", ".rrrrr..mmmmm.", "rrrrrrrmmmmmmm", "rr.rrrrmmmm.mm", "y..rrrrmmmm..y", "...yyyyyyyy...", "..yyyyyyyyyy.."], C)),
    "frog": ("Frog hat", hat(-5, ["..GGG....GGG..", ".GwwGG..GwwGG.", ".GweGG..GweGG.", ".GGGGGGGGGGGG.", ".GGGGGGGGGGGG.", "GGGmmmmmmmmGGG", "GGGGGGGGGGGGGG"], C, back=["..GGG....GGG..", ".GGGGG..GGGGG.", ".GGGGG..GGGGG.", ".GGGGGGGGGGGG.", ".GGGGGGGGGGGG.", "GGGGGGGGGGGGGG", "GGGGGGGGGGGGGG"])),
    "owl": ("Owl mask", hat(-3, ["n..........n", "nn........nn", "nNNNNNNNNNNn", "NNNNNNNNNNNN", "NNwwwNNwwwNN", "NwwwwNNwwwwN", "nwwewoowewwn", "nNwewoowewNn"], C, side=["n...n.......", "nn..nn......", "nNNNNNNNNNN.", "NNNNNNNNNNNN", "NNNNNNNwwwNN", "NNNNNNwwwwNN", "nnNNNNwwewwoo", "nnnNNNwwewwoo"], back=["n..........n", "nn........nn", "nNNNNNNNNNNn", "NNnNNnNNnNNN", "NNNNNNNNNNNN", "NnNNnNNnNNnN", "nNNNNNNNNNNn", "nNnNNnNNnNNn"], x=8)),
    "wizard": ("Wizard's hat", hat(-10, ["......bb....", ".....bbb....", ".....bbbb...", "....bybbb...", "....bbbbb...", "...bbbbybb..", "...bbybbbb..", "..bbbbbbbbb.", "..yyyyyyyyy.", "bbbbbbbbbbbb", ".bbbbbbbbbb."], C)),
    "crown": ("Golden crown", hat(-4, ["y....yy....y", "yy..yyyy..yy", "yyyyyyyyyyyy", "yyryyccyyryy", "YYYYYYYYYYYY"], C)),
    "moon": ("Moon circlet", hat(-5, ["....SS......", "...SS....Y..", "...SS.......", "...SSS..S...", "....SSSS....", "SSSSScSSSSSS", "S..........S"], C)),
    "unicorn": ("Unicorn", hat(-9, [".....Y......", ".....Yy.....", ".....yY.....", "....yYyp....", "....Yyyc....", "..wwyyypcv..", ".wwwwwwpcvv.", "wwwwwwwwpcvv", "ww......wpcv"], C)),
    "dragon": ("Dragon helm", hat(-6, ["Y..........Y", "YY..o.....YY", ".YY.oo.oYYY.", "..rrrooorr..", ".rrrrrrrrrr.", "rrRrrRrrRrrr", "rYYrrrrrrYYr", "rYerrrrrreYr", "RRRRRRRRRRRR"], C)),
    "thorn": ("Thornwood crown", hat(-6, ["g.....g....g", "gg..G.gg..gg", ".g.gG.g.G.g.", "nggnGgngGgnn", "nNnrnNnnrNnn", ".nnnNnnnNnn."], C)),
    "ice": ("Ice crown", hat(-6, ["..C...CC...C", "..C...CC..CC", "C.CC.CccC.CC", "CcCcCCccCCcC", "cccCccbbccCc", "bccccccccccb"], C)),
}
