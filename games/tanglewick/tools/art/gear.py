"""What Wick carries, wears on the back, walks with and leaves behind. Same cell as people.py for backs; small pictures for the rest."""
from px import Art, INK, dark, drawn, light, mix
from people import C, DIRS, GOLD, WHITE, cell

# ---- Backs: two frames each. Seen from the front only the edges show, because they go behind.

def cape(c, trim=None, mark=None, short=False):
    out = {}
    for f in range(2):
        end = 27 if short else 30
        for d in DIRS:
            a = cell()
            for y in range(22, end + 1):
                k = (y - 22) // 3
                if d == "side": a.rect(10 - k - (f if y > 25 else 0), y, 4 + k // 2, 1, c)
                else: a.rect(9 - min(k, 2) + (f if y > 27 else 0), y, 10 + 2 * min(k, 2) - (f if y > 27 else 0), 1, c)
            if trim:
                for x in range(28):
                    if a.on(x, end): a.put(x, end, trim)
            if mark and d == "up": mark(a)
            a.shade().outline(); out[d, f] = a
    return out

def wings(rows, colours, y=17, side=None, flap=1):
    out = {}; w = len(rows[0])
    for f in range(2):
        for d in DIRS:
            a = cell(); r = rows if f == 0 else [q[1:] + "." if i % 2 == 0 or True else q for i, q in enumerate(rows)]
            if d == "side": a.text(11 - w + f, y + f * flap, side or rows, colours)
            else: a.text(12 - w + f, y + f * flap, rows, colours).text(16 - f, y + f * flap, [q[::-1] for q in rows], colours)
            out[d, f] = a.shade(.1).outline()
    return out

def pack(up, side, colours, y=21, x=None):
    """Something on the back: seen whole from behind, from the side as a hump, and hardly at all from the front."""
    out = {}
    for f in range(2):
        for d in DIRS:
            a = cell()
            if d == "up": a.text(14 - len(up[0]) // 2, y - f, up, colours)
            elif d == "side": a.text(11 - len(side[0]) + 1, y - f, side, colours)
            else: a.text(14 - len(up[0]) // 2, y - f, [r if i < 2 else r[:1] + "." * (len(r) - 2) + r[-1:] for i, r in enumerate(up)], colours)
            out[d, f] = a.shade().outline()
    return out

def star(a): a.text(11, 23, ["..yy..", ".yyyy.", "yyyyyy", ".yyyy.", ".y..y."], C)
def rainbow(a): [a.rect(6, y, 16, 1, c) for y, c in zip(range(22, 31), ["#e8455a"] * 2 + ["#ff9a2e"] * 2 + [GOLD] * 2 + ["#5aa845"] + ["#4a6fd8"] * 2) if True] and [a.put(x, y, None) for x in () for y in ()]
def rainbow_cape():
    out = cape("#e8455a"); bands = ["#e8455a", "#e8455a", "#ff9a2e", "#ff9a2e", GOLD, GOLD, "#5aa845", "#4a6fd8", "#4a6fd8"]
    for a in out.values():
        for y in range(22, 31):
            for x in range(28):
                if a.on(x, y) and tuple(a.a[y, x, :3]) != INK: a.put(x, y, bands[y - 22])
    return out

BACKS = {
    "none": ("Nothing", None),
    "red": ("Red cape", cape("#d8404a", "#ffd76a")),
    "pack": ("Backpack", pack(["..nnnnnn..", ".nNNNNNNn.", ".nnnnnnnn.", "nnTTTTTTnn", "nnTyTTyTnn", "nnTTTTTTnn", ".nnnnnnnn."], [".nnnn", "nNNnn", "nnnnn", "nTTnn", "nTTnn", "nTTnn", ".nnnn"], C)),
    "blanket": ("Bedroll", pack(["rrrrrrrrrrrr", "rRryrrrryrRr", "rrryrrrryrrr", "RRRyRRRRyRRR"], [".rrr", "rRRr", "rRRr", ".rrr"], C, 22)),
    "leafcape": ("Leaf cape", cape("#5aa845", "#8fd05a", lambda a: [a.put(x, y, "#3f8a3a") for y in range(23, 30) for x in range(9 + y % 2, 20, 3)])),
    "scroll": ("Map case", pack(["......TT", ".....tTT", "....ttt.", "...rrr..", "..ttt...", ".ttt....", "TTt.....", "TT......"], ["..tt", ".ttt", ".rrr", "ttt.", "ttt.", "tt.."], C, 20)),
    "tail": ("Fox tail", pack(["..oo....", ".oooo...", ".ooooo..", "..oooooo", "...ooooo", "....www.", ".....w.."], ["....o", "..ooo", ".oooo", "oooo.", "wwo..", "ww..."], C, 24)),
    "butterfly": ("Butterfly wings", wings(["ooo.....", "oyyoo...", "oybyoo..", ".oyyyoo.", "..oooooo", "..oyyooo", ".oybyoo.", ".oyyoo..", "..oo...."], C)),
    "lute": ("Lute", pack([".......nn", "......nn.", ".....tt..", "..tttt...", ".tNNNt...", "tNkkNNt..", "tNkkNNt..", ".tNNNt...", "..ttt...."], ["...nn", "...nn", "..tt.", ".tNNt", "tNNNt", "tNNNt", ".ttt."], C, 19)),
    "fairy": ("Fairy wings", wings(["CC......", "CcCC....", "CcccCC..", ".CcccCCC", "..CCCCCC", "..CcccCC", ".CccCC..", ".CCC...."], C)),
    "turtle": ("Turtle shell", pack(["...gggg...", ".ggmGGmgg.", ".gmGGGGmg.", "gGGmmmmGGg", "gGGmGGmGGg", ".gmmGGmmg.", ".ggmmmmgg.", "...tttt..."], [".ggg.", "ggmgg", "gmGmg", "gGGmg", "gGGmg", "gmGmg", ".ggg."], C)),
    "bat": ("Bat wings", wings(["k.......", "kk...k..", "kvk..kk.", "kvvkkvkk", "kvvkvvkk", "kvkkvvkk", "k..kv.kk", "....k..."], {**C, "k": "#4b3a7e", "v": "#7a5fc8"})),
    "shield": ("Round shield", pack(["..ssssss..", ".sbbbbbbs.", "sbbbyybbbs", "sbbyyyybbs", "sbbyyyybbs", "sbbbyybbbs", ".sbbbbbbs.", "..ssssss.."], [".sss", "sbbs", "sbbs", "sbys", "sbys", "sbbs", "sbbs", ".sss"], C)),
    "stars": ("Starry cloak", cape("#27306e", "#9fd8ff", star)),
    "rainbow": ("Rainbow cape", rainbow_cape()),
    "bird": ("Bluebird wings", wings(["bb......", "BbbB....", "BBbbbb..", "BBBbbbbb", ".wBBbbbb", ".wwBBbbb", "..wwBBb.", "...ww..."], C)),
    "dragon": ("Dragon wings", wings(["r.......", "rr...r..", "ror..rr.", "roorrorr", "roororrr", "roooorrr", "ro.oo.rr", "o...o..."], C)),
    "sun": ("Sun shield", pack(["o..o..o..o", ".oyyyyyyo.", ".yyYYYYyy.", "oyYkYYkYyo", ".yYYYYYYy.", "oyYkkkkYyo", ".yyYYYYyy.", ".oyyyyyyo.", "o..o..o..o"], [".oyy", "oyYy", "oyYy", "oyYy", "oyYy", "oyYy", ".oyy"], {**C, "k": "#a05a1e"}, 20)),
    "cloud": ("Cloud wings", wings([".www....", "wwwwww..", "wCwwwww.", ".CCwwwww", "..wwwwww", ".wwwCwww", ".CwwwCw.", "..CCC..."], {**C, "C": "#bfe0ff"})),
}

# ---- Lanterns: the handle's top is the hand. Each has the colour of its light.

L = {**C, "f": "#fff6b0", "q": "#6a4a2a"}
def lamp(rows, colours=L): return drawn(len(max(rows, key=len)) + 2, len(rows) + 2, 1, 1, rows, colours, shade=.1)
LANTERNS = {
    "brass": ("Brass lantern", "#ffd27a", lamp(["..yy..", ".y..y.", ".yyyy.", "yYffYy", "yfffoy", "yfffoy", ".yyyy.", "yyyyyy"])),
    "candle": ("Candle", "#ffc46a", lamp(["..o..", ".oYo.", ".oYo.", "..w..", ".www.", ".www.", "yyyyy", ".yyy."])),
    "jar": ("Firefly jar", "#c8ff7a", lamp([".nnnn.", ".CCCC.", "CGcccC", "CccGcC", "CGcccC", "CccGcC", ".CCCC."])),
    "paper": ("Paper lantern", "#ff9a6a", lamp(["..n..", ".kkk.", "rorro", "RoRRo", "rorro", ".kkk.", "..y..", "..y.."])),
    "shroom": ("Glowing toadstool", "#8ff0ff", lamp([".cccc.", "ccCccc", "cCcccC", "bbbbbb", "..ww..", "..ww..", ".www.."])),
    "pumpkin": ("Pumpkin", "#ffa13a", lamp(["..mm...", "ooooooo", "ofoofoo", "ooooooo", "offfffo", ".ooooo."])),
    "heart": ("Heart lantern", "#ff9ac0", lamp(["..kk..", "pp..pp", "pwppfp", "pppppp", ".pppp.", "..pp..".replace(" ", "."), "..kk.."])),
    "moon": ("Little moon", "#dfe6ff", lamp(["..nn...", "..SSS..", ".SS..S.", "SSS....", "SSS...S", ".SSSSS.", "..SSS.."])),
    "rune": ("Rune torch", "#7ad8ff", lamp(["..c...", ".cCc..", "cCCCc.", "cCwCc.", ".ccc..", ".qnq..", ".qnq..", "..n..."])),
    "fish": ("Lantern fish", "#8fffe0", lamp(["....y..", "bbbb.y.", "bBBbbYy", "bBebb..", "bbbbbb.", ".b..b.."])),
    "star": ("Caught star", "#fff0a0", lamp(["...y...", "...y...", ".yyYyy.", "yyYfYyy", ".yYYYy.", ".yy.yy.", ".y...y."])),
    "crystal": ("Crystal lamp", "#d0a0ff", lamp(["..VV..", ".VwVv.", ".VVVv.", "VwVVvv", "VVVvvv", ".kkkk.", ".kkkk."])),
    "dragon": ("Dragon's breath", "#ff7a4a", lamp(["..r...", ".roo..", ".rofr.", "roffor", "rofffr", ".kkkk.", "..kk..", "..kk.."])),
    "prism": ("Rainbow prism", "#ffffff", lamp(["...w...", "..wwr..", "..worr.", ".wyyoo.", ".wggyy.", "wbbbbgg", "wvvvvvb"])),
    "wisp": ("Will-o'-the-wisp", "#a0ffb0", lamp(["...C...", "..CC...", ".CcCC..", ".CccCC.", "CCeceCC", "CCcccCC", ".CCCCC."], {**L, "C": "#d8ffd0", "c": "#7af09a"})),
}

# ---- Friends, facing right

F = {**C, "a": "#8a5a3a", "A": "#b98a5e", "u": "#8f8aa8", "U": "#c5c0d8", "x": "#3a2a35"}
def pal(rows): return drawn(16, 14, 1, 13 - len(rows), rows, F, shade=.12)
FRIENDS = {
    "none": ("No friend", None),
    "beetle": ("Beetle", pal(["..rrrr...", ".rerrer..", "rrrrrrxx.", "rerrerxwx", "rrrrrrxx.", ".x.x.x..."])),
    "chick": ("Chick", pal(["...yyy...", "...yyey..", "...yyyyoo", "yy.yyyy..", ".yyyyyy..", ".yyyyyy..", "..yyyy...", "...o.o..."])),
    "mouse": ("Mouse", pal(["......uu.", ".....upu.", "..uuuuuuu", ".uuuuueu.", "uuuuuuuup", "puUUUuu..", ".p.p..p.."])),
    "snail": ("Snail", pal(["......t.t", "..nnn.t.t", ".nNNNntet", ".nNnNnttt", ".nNNNnttt", "tttttttt.", ".ttttttt."])),
    "duckling": ("Duckling", pal(["....www..", "....wwew.", "....wwwoo", "ww..www..", "wwwwwww..", ".wwwwww..", "..o..o..."])),
    "kitten": ("Kitten", pal(["......o.o", "o.....ooo", "o....ooeo", "oo...ooow", ".ooooooo.", ".oRooRoo.", ".o.o.o.o."])),
    "puppy": ("Puppy", pal(["......aa..", ".....AAaa.", "A....AeAaA", "AA..AAAAAx", ".AAAAAAw..", ".AaAAAAw..", ".A.A..A.A."])),
    "hedgehog": ("Hedgehog", pal(["..aaaa...", ".axaxaa..", "axaxaxAA.", "aaxaxAeA.", "xaxaxAAAx", ".aaaAAA..", "..t..t..."])),
    "frog": ("Little frog", pal(["....GG...", "...GweG..", "..GGGGGG.", ".GGGGmmm.", "GGGGGttG.", "mGGmGGG..", "mm.mm.m.."])),
    "bunny": ("Bunny", pal([".....w.w.", ".....wpwp", ".....wwww", "....wwwew", "w.wwwwwwp", "wwwwwwww.", ".wwwwww..", ".ww..ww.."])),
    "owlet": ("Owlet", pal(["..n..n..", "..nNNn..", "..wewe..", "..woow..", ".nNNNNn.", ".nNtNtn.", "..NtNt..", "...oo..."])),
    "slime": ("Slime", pal(["...ccc...", "..cCccc..", ".cCccccc.", ".ccecce..", "cccccccc.", "ccckkccc.", "ccccccccc"])),
    "fairy": ("Fairy", pal(["C...oo.C.", "CC.ooooCC", ".CCttetC.", "..CpppC..", ".CCpppCC.", ".C.ppp.C.", "....t.t.."])),
    "ghostlet": ("Tiny ghost", pal(["..SSSS..", ".SSSSSS.", ".SeSSeS.", ".SeSSeS.", ".SSkkSS.", ".SSSSSS.", ".SSSSSS.", ".S.SS.S."])),
    "cloudlet": ("Little cloud", pal(["...www...", "..wwwwww.", ".wwwwwwww", "wwewwewww", "wpwkkwpww", ".CwwwwwC.", "..c..c..."])),
    "unicorn": ("Tiny unicorn", pal([".......y.", "....pp.y.", "...cpwww.", "c..vwwewp", "pc..www..", "vwwwwww..", ".wwwwww..", ".w.w.ww..", ".k.k.kk.."])),
    "drake": ("Baby dragon", pal(["......y..", "..o..rrr.", ".oo.rrer.", ".ooorrrrr", "r.oorrt..", "rr.rrrt..", ".rrrrrr..", "..r..r..."])),
    "crab": ("Coral crab", pal(["rr.....rr", "r.w.w.r.r", "r.e.e...r", ".rrrrrrr.", "rrpprpprr", ".rrrrrrr.", "r.r...r.r"])),
}

# ---- Footsteps: small things left behind

def bit(rows): return drawn(len(rows[0]) + 2, len(rows) + 2, 1, 1, rows, F, shade=0, ink=None)
STEPS = {
    "dust": ("Dust", bit([".tt.", "tttt", ".tt."])),
    "leaves": ("Leaves", bit(["..oo", ".ooy", "oor.", "r..."])),
    "petals": ("Petals", bit([".pp.", "pwpp", ".pp."])),
    "bubbles": ("Bubbles", bit([".cc.", "cC.c", "c..c", ".cc."])),
    "hearts": ("Hearts", bit(["r.r", "rrr", ".r."])),
    "paws": ("Paw prints", bit(["n.n.n", ".....", ".nnn.", ".nnn."])),
    "notes": ("Music notes", bit(["..vv", "..v.", "..v.", "vvv.", "vv.."])),
    "snow": ("Snowflakes", bit(["C.w.C", ".CwC.", "wwCww", ".CwC.", "C.w.C"])),
    "sparks": ("Sparkles", bit(["..Y..", "..y..", "YywyY", "..y..", "..Y.."])),
    "embers": ("Embers", bit([".r.", "roo", "oYo", ".o."])),
    "stars": ("Stars", bit(["..y..", "yyyyy", ".yyy.", ".y.y."])),
    "rainbow": ("Rainbow", bit(["rrr", "ooo", "yyy", "GGG", "bbb"])),
    "crystal": ("Crystals", bit([".C.", "CwV", "CVv", ".v."])),
}
