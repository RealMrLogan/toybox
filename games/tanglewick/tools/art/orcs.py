"""The orcs: eight kinds and their wardens. They are grumpy and silly, not frightening."""
from px import Art, INK, dark, light, mix
W, H = 34, 32  # feet at (17, 30)
WW, WH = 48, 44  # a warden's: feet at (24, 42)
KINDS = ["grunt", "rammer", "tooter", "sniffer", "chucker", "lurker", "smasher", "glider"]
WHITE, GOLD, BLACK = "#fff3d6", "#f7c843", "#2a1a30"

LOOK = {  # skin, shirt, trousers
    "grunt": ("#7fae3f", "#8a5432", "#5a3d5a"), "rammer": ("#b98a3a", "#a8452e", "#5a3a34"), "tooter": ("#4fae8a", "#f0c24a", "#3a5a8a"),
    "sniffer": ("#93a04a", "#6b5a3e", "#4a4030"), "chucker": ("#8fc0c8", "#3f6fa8", "#3a4470"), "lurker": ("#7a62b8", "#3a2a5e", "#2a2048"),
    "smasher": ("#8a93a0", "#5a3a34", "#3a2a38"), "glider": ("#a8c84a", "#c8506a", "#4a3a7a"),
}
HEAD = ["....ssss", "..ssssss", ".sssssss", ".sssssss", ".sbbbbss", ".ssYkbss", "ssssssnn", "sswmmmmm", "sswsssss", ".sssssss", "..ssssss"]
SIDE = [".....ssssss.....", "...ssssssssss...", "..ssssssssssss..", "..sssssssssssss.", "..ssttssssbbbbb.", "..stttssssssYk..", "..sstsssssssssnn", "..ssssssssmmwmmm", "..ssssssssssws..", "...ssssssssssss.", "....sssssssss..."]

def orc(kind, d, step):
    skin, shirt, legs = LOOK[kind]; a = Art(W, H); up = 1 if step else 0; cx = 17; y = 12 - up  # y: the top of the head
    c = {"s": skin, "b": dark(skin, .45), "Y": "#ffe36b", "k": BLACK, "n": dark(skin, .5), "m": "#5a2438", "w": WHITE, "t": dark(skin, .25)}
    if kind == "smasher": big = 1
    else: big = 0
    # legs and body
    if d == "side":
        for x, lift in {0: ((14, 0), (17, 0)), 1: ((12, 1), (19, 0)), 2: ((14, 0), (17, 1))}[step]: a.rect(x, 26, 3, 4 - lift, legs).rect(x, 28 - lift, 4, 2, dark(legs, .4))
        a.rect(12 - big, 21 - up, 10 + big, 7, shirt)
    else:
        for x, lift in ((11, step == 1), (19, step == 2)): a.rect(x + (x < 15), 26, 3, 4 - lift, legs).rect(x, 28 - lift, 4, 2, dark(legs, .4))
        a.rect(10 - big, 21 - up, 14 + 2 * big, 7, shirt)
    a.rect(10 if d != "side" else 12, 26 - up, 14 if d != "side" else 10, 1, dark(shirt, .5))
    if d == "down": a.rect(16, 26 - up, 2, 1, GOLD)
    if kind == "tooter": [a.rect(10 if d != "side" else 12, k - up, 14 if d != "side" else 10, 1, "#d8404a") for k in (22, 24)]
    a.shade().outline()
    if kind == "lurker":
        cloak = Art(W, H); [cloak.rect(9 - (k > 24), k - up, 16 + 2 * (k > 24), 1, shirt) if d != "side" else cloak.rect(10 - (k > 24), k - up, 13, 1, shirt) for k in range(20, 29)]; a.paste(cloak.shade().outline())
    # arms
    hand = "#d8404a" if kind == "chucker" else "#6f7684" if kind == "smasher" else skin
    if d == "side":
        x = {0: 16, 1: 19, 2: 13}[step]; a.paste(Art(W, H).rect(15, 21 - up, 3, 3, skin).rect(x, 24 - up, 3 + big, 3 + big, hand).shade().outline(dark(skin, .6)))
    else:
        for x, k in ((7 - big, {1: 1, 2: -1}.get(step, 0)), (24, {1: -1, 2: 1}.get(step, 0))): a.paste(Art(W, H).rect(x, 21 - up, 3 + big, 3, skin).rect(x, 24 - up + k, 3 + big, 3 + big, hand).shade().outline())
    # head
    h = Art(W, H)
    if d == "side": h.text(9, y, SIDE, c)
    else:
        rows = HEAD if d == "down" else ["".join("s" if ch not in ". " else ch for ch in r) for r in HEAD]
        h.text(9, y, rows, c, mirror=True)
        for x, s in ((8, -1), (25, 1)):
            for i, (k, n) in enumerate(((5, 3), (4, 3), (4, 2), (3, 1))): h.rect(x + s * i, y + k, 1, n, skin)
            if d == "down": h.put(x, y + 6, "#e88a9a").put(x + s, y + 5, "#e88a9a")
    if kind == "sniffer" and d != "up":
        if d == "down": h.oval(17, y + 7, 4, 2.6, "#d98a6a").put(15, y + 7, BLACK).put(18, y + 7, BLACK)
        else: h.oval(24, y + 6.5, 4, 2.6, "#d98a6a").put(26, y + 7, BLACK)
    h.shade(.13)
    top = Art(W, H); X = cx
    if kind == "grunt": top.rect(X - 1, y - 4, 2, 4, "#3a2430").rect(X - 2, y - 5, 4, 2, "#3a2430").rect(X - 1, y - 1, 2, 1, "#d8404a")
    if kind == "rammer":
        top.rect(11 if d != "side" else 11, y - 1, 12 if d != "side" else 11, 4, "#9aa3b5")
        horn = ["..www..", ".wwwww.", "ww..ww.", "w...ww.", "ww.ww..", ".www..."]
        if d == "side": top.text(11, y, horn, {"w": "#f0dcae"})
        else: top.text(5, y, horn, {"w": "#f0dcae"}).text(22, y, [r[::-1] for r in horn], {"w": "#f0dcae"})
    if kind == "tooter":
        top.rect(10 if d != "side" else 11, y, 14 if d != "side" else 12, 3, "#d8404a").put(13, y + 1, WHITE).put(17, y + 1, WHITE).put(21, y + 1, WHITE)
        if d == "side": top.rect(9, y + 2, 3, 2, "#d8404a")
    if kind == "sniffer":
        top.text(9, y - 2, ["......mmmm......", "...mmmmmmmmmm...", "..mmmmmmmmmmmm..", ".mmmmmmmmmmmmmm.", ".mm..........mm."] if d != "up" else ["......mmmm......", "...mmmmmmmmmm...", "..mmmmmmmmmmmm.."] + [".mmmmmmmmmmmmmm."] * 7, {"m": "#7a6a48"})
    if kind == "chucker":
        top.rect(10, y - 2, 14, 4, "#a83a4a").rect(9, y + 1, 16, 3, "#f4ece2")
        for x in ((8, 23) if d != "side" else (13,)): top.rect(x, y + 3, 3, 5, "#f4ece2")
    if kind == "lurker":
        full = ["......vvvv......", "....vvvvvvvv....", "..vvvvvvvvvvvv..", ".vvvvvvvvvvvvvv.", "vvvvvvvvvvvvvvvv"]
        top.text(9, y - 3, full + (["vvv..........vvv"] * 6 if d == "down" else ["vvvvvvv........."] * 6 if d == "side" else ["vvvvvvvvvvvvvvvv"] * 9), {"v": "#4a3578"})
        if d == "down": top.paste(Art(W, H))
    if kind == "smasher":
        top.text(10, y - 2, ["....gggggg....", "..ggGGgggggg..", ".gGGggggggggg.", ".ggggggggGggg.", "ggggGggggggggg"], {"g": "#6f7684", "G": "#a5adbb"})
    if kind == "glider":
        w = ["r...........", "rr....r.....", "rorr..rr....", "roorrroorr..", "rooorrooorrr", "roooorooorrr", "ro..oo.oo.rr", "o....o..o.r."]; wc = {"r": "#7a3a5e", "o": "#e8729a"}
        wing = Art(W, H)
        if d == "side": wing.text(2, y + 5 + step % 2, w, wc)
        else: wing.text(1, y + 6 + (step == 1), w, wc).text(21, y + 6 + (step == 1), [r[::-1] for r in w], wc)
        b = wing.shade(.1).outline(); a = b.paste(a) if d != "up" else a.paste(b)
        g = ["bbbbbbbbbbbb", "bCCbbbbCCbbb"] if d == "up" else ["bbbbbbbbbbbb", "bCCCbbCCCbbb"[:12]]
        top.rect(10, y + 1, 14, 2, "#5a3a34")
        if d == "down": top.rect(12, y + 1, 4, 3, "#9fe8ff").rect(18, y + 1, 4, 3, "#9fe8ff")
        if d == "side": top.rect(18, y + 1, 5, 3, "#9fe8ff")
    h.outline(); a.paste(h); a.paste(top.shade().outline())
    if kind == "lurker" and d != "up":  # only the eyes show
        e = [(12, 4), (19, 4)] if d == "down" else [(20, 4)]
        a.rect(12 if d == "down" else 16, y + 2, 10 if d == "down" else 8, 6, "#1a1030")
        for x, w in ((13, 3), (18, 3)) if d == "down" else ((20, 3),): a.rect(x, y + 4, w, 2, "#ffe36b").put(x + 1, y + 5, "#ff6a3a")
    if kind == "tooter": # the horn
        t = ["......yy", ".....yYy", "y..yyyYy", "yyyyyyyy", ".yyyy.yy"]
        horn = Art(W, H).text(23 if d == "side" else 21, 21 - up, t, {"y": "#e0a83a", "Y": BLACK}).shade().outline(); a.paste(horn) if d != "up" else None
    return a


WARDENS = [  # skin, armour, cape, trim, helmet style
    ("#6f9a38", "#6b4a2e", "#3f7a34", "#8fd05a", "antler"), ("#c08a3a", "#8a3a28", "#c8553a", "#ffd76a", "ram"), ("#4a9aa0", "#d8604a", "#2f6fa8", "#ffe0b0", "coral"), ("#8a9a4a", "#4a4a34", "#5a4a7a", "#a8d86a", "moss"),
    ("#8fbcd0", "#4a6aa8", "#e8f4ff", "#bfe8ff", "ice"), ("#8a6ac8", "#3a2a5e", "#5a2f8a", "#7ff0e8", "crystal"), ("#7a6a78", "#3a2430", "#b83a2a", "#ff9a2e", "flame"), ("#a8b8d8", "#e8e0f4", "#6a5ad0", "#ffd76a", "crown"),
]
BIG = ["......ssssss", "...sssssssss", "..ssssssssss", ".sssssssssss", ".sssssssssss", ".ssbbbbbbsss", ".sssYYYkbsss", ".sssYYkkssss", "ssssssssssnn", "ssssssssssss", "sswwmmmmmmmm", "sswwmmmmmmmm", "sswwssssssss", ".sssssssssss", ".sssssssssss", "...sssssssss"]
BIGSIDE = [".......ssssssssss.......", "....ssssssssssssssss....", "...ssssssssssssssssss...", "..ssssssssssssssssssss..", "..sssssssssssssssssssss.", "..sssttssssssssbbbbbbb..", "..ssttttsssssssssYYYk...", "..ssttttsssssssssYYkk...", "..sssttsssssssssssssssnn", "..ssssssssssssssssssssss", "..ssssssssssssmmmmwwmmm.", "..ssssssssssssmmmmwwmmm.", "..ssssssssssssssssww....", "...ssssssssssssssssss...", "...sssssssssssssssss....", ".....sssssssssssss......"]
HELM = {
    "antler": ["n.n........", "nn.n.......", ".nnn..n....", "..nnnnn....", "...nnnnn...", "....ggggggg", "..ggggggggg"], "ram": ["...wwww....", "..wwwwww...", ".www..www..", ".ww....www.", ".www...yyyy", "..wwwyyyyyy", "...yyyyyyyy"],
    "coral": ["r..r..r....", "rr.rr.rr..r", ".rrr.rr..rr", "..rrrrrrrrr", "..yyyyyyyyy", "..yyyyyyyyy"], "moss": [".....gg....", "..ggggggggg", ".gggGGggggg", "gggggggGGgg", "gg.ggggg.gg", "g...gg....g"],
    "ice": ["c....c....c", "cc..ccc..cc", "ccc.ccc.ccc", "cCccccCcccc", "cCCccCCcccC", ".cccccccccc"], "crystal": [".v...c...vv", ".vv.ccc..vv", "vVv.cCc.vVv", "vVvvcCcvvVv", "kkkkkkkkkkk", ".kkkkkkkkkk"],
    "flame": ["..o....o..y", ".oo.o.oo.yy", ".oyoo.oyoyy", "ooyyoooyyyy", "kkkkkkkkkkk", ".kkkkkkkkkk"], "crown": ["y....y....y", "yy..yyy..yy", "yyyyyyyyyyy", "yyryyybyyyr", "yyyyyyyyyyy", "YYYYYYYYYYY"],
}
HC = {"n": "#a8794a", "g": "#5a8a3a", "G": "#8fd05a", "w": "#f0dcae", "y": GOLD, "Y": "#fff0a0", "r": "#e8556a", "c": "#bfeaff", "C": "#ffffff", "v": "#a070e8", "V": "#e0c0ff", "k": "#3a3048", "o": "#ff7a2e", "b": "#4a6fd8"}

def warden(world, d, step):
    skin, arm, cape, trim, helm = WARDENS[world]; a = Art(WW, WH); up = 1 if step else 0; y = 13 - up
    c = {"s": skin, "b": dark(skin, .5), "Y": "#ffe36b", "k": BLACK, "n": dark(skin, .5), "m": "#5a2438", "w": WHITE, "t": dark(skin, .25)}
    if d == "side":
        for x, lift in {0: ((19, 0), (24, 0)), 1: ((17, 2), (27, 0)), 2: ((19, 0), (25, 2))}[step]: a.rect(x, 36, 5, 6 - lift, dark(arm, .3)).rect(x, 39 - lift, 6, 3, "#3a2a34")
        a.rect(16, 28 - up, 16, 10, arm)
    else:
        for x, lift in ((15, 2 * (step == 1)), (27, 2 * (step == 2))): a.rect(x, 36, 5, 6 - lift, dark(arm, .3)).rect(x - (x < 20), 39 - lift, 6, 3, "#3a2a34")
        a.rect(13, 28 - up, 22, 10, arm)
    x0, w0 = (16, 16) if d == "side" else (13, 22)
    a.rect(x0, 35 - up, w0, 2, trim)
    if d == "down": a.rect(22, 34 - up, 4, 4, GOLD).rect(18, 30 - up, 12, 1, trim).rect(20, 31 - up, 8, 1, trim)
    a.shade().outline()
    cloak = Art(WW, WH)
    if d == "up": [cloak.rect(13 - (k > 33), k - up, 22 + 2 * (k > 33), 1, cape) for k in range(28, 41)]; cloak.rect(12, 40 - up, 24, 1, trim)
    elif d == "side": [cloak.rect(11 - (k - 28) // 4 - (step == 1 and k > 34), k - up, 8, 1, cape) for k in range(28, 41)]
    else: [cloak.rect(8 - (k > 34), k - up, 32 + 2 * (k > 34), 1, cape) for k in range(29, 41)]
    cloak.shade().outline(); a = a.paste(cloak) if d == "up" else cloak.paste(a)
    if d == "side":
        x = {0: 22, 1: 27, 2: 18}[step]; a.paste(Art(WW, WH).rect(21, 28 - up, 6, 4, trim).rect(22, 31 - up, 4, 3, skin).rect(x, 33 - up, 5, 5, skin).shade().outline())
    else:
        for x, k in ((7, {1: 1, 2: -1}.get(step, 0)), (36, {1: -1, 2: 1}.get(step, 0))): a.paste(Art(WW, WH).rect(x - (x > 20), 27 - up, 6, 4, trim).rect(x, 30 - up, 5, 3, skin).rect(x, 33 - up + k, 5, 5, skin).shade().outline())
    h = Art(WW, WH)
    if d == "side": h.text(12, y, BIGSIDE, c)
    else:
        h.text(12, y, BIG if d == "down" else ["".join("s" if ch != "." else ch for ch in r) for r in BIG], c, mirror=True)
        for x, s in ((11, -1), (36, 1)):
            for i, (k, n) in enumerate(((7, 5), (6, 5), (6, 4), (5, 3), (4, 2))): h.rect(x + s * i, y + k, 1, n, skin)
            if d == "down": h.rect(min(x, x + 2 * s), y + 8, 3, 2, "#e88a9a")
    if world == 3 and d == "down": h.oval(24, y + 9, 5, 3, "#d98a6a").put(22, y + 9, BLACK).put(25, y + 9, BLACK)
    a.paste(h.shade(.12).outline())
    rows = HELM[helm]; a.paste(Art(WW, WH).text(13, y + 3 - len(rows), rows, HC, mirror=True).shade().outline())
    return a
