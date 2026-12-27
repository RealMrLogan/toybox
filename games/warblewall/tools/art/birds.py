"""The thirty birds, all made from the same few parts. Names are the ones in Bird.kt."""
import math
from glaze import *

S = 256
W_, K_, O_ = "#fbf4e4", "#26305e", "#f0912f"

# shape, then colours. `kind` picks the body: song (round), tall (long neck and legs), or one of the special ones below.
BIRDS = {
    "wren": dict(body="#b0703a", belly="#efd3a0", wing="#8a4f27", bars="#e0b070", tail="up", beak="thin", bk="#d9a441", brow=W_),
    "sparrow": dict(body="#c79a6b", belly="#f3e6cd", wing="#8f5a33", bars="#f1ddb8", cap="#8c4a2c", bib=K_, beak="short", bk="#5a4a50"),
    "robin": dict(body="#8c6f4e", belly="#fbf0dc", wing="#6e5338", face="#ee5a2a", beak="thin", bk="#5a4a50"),
    "bluetit": dict(body="#5fae6a", belly="#ffd74a", wing="#2f7fd0", bars=W_, cap="#2f86dc", face=W_, mask=K_, beak="short", bk="#46507a"),
    "goldfinch": dict(body="#d9a866", belly="#fbeed2", wing=K_, bars="#ffd02e", face="#e23b3b", cap=K_, beak="short", bk="#f1cfa4", tail="fork"),
    "magpie": dict(body=K_, belly=W_, wing="#2a63c4", bars=W_, tail="long", tl="#1f8f86", beak="mid", bk="#46507a"),
    "parrot": dict(body="#2fae5c", belly="#8fd94a", wing="#1f8bd6", bars="#ffd02e", face="#e8433b", tail="long", tl="#2f6fd6", beak="hook", bk="#f6e2b8", upright=1),
    "wagtail": dict(body="#8595ad", belly=W_, wing="#4c5a7c", bars=W_, face=W_, cap=K_, bib=K_, tail="long", tl=K_, beak="thin", bk="#46507a"),
    "bullfinch": dict(body="#7c8db0", belly="#f0605c", wing=K_, bars=W_, cap=K_, beak="short", bk="#46507a", fat=1),
    "flamingo": dict(kind="tall", body="#ff8fa3", belly="#ffb9c2", wing="#f2637f", bars="#ffd0d4", neck="s", legs=74, lg="#f2637f", beak="bent", bk="#fbe3cf", tip=K_),
    "duck": dict(kind="swim", body="#e9dcc2", belly=W_, wing="#8a6a4d", bars="#2f7fd0", head="#1f8a63", ring=W_, chest="#8c4a2c", beak="flat", bk="#ffc12e"),
    "heron": dict(kind="tall", body="#8fa8c8", belly=W_, wing="#5876a6", bars="#c4d4e8", head=W_, neck="s", legs=66, lg="#c9a05c", plume=K_, mask=K_, beak="dagger", bk="#ffb52e"),
    "gull": dict(body=W_, belly=W_, wing="#93a9c8", bars="#dfe8f4", tail="short", tl=K_, beak="mid", bk="#ffc12e", tip="#e23b3b", legs=1),
    "pelican": dict(kind="swim", body=W_, belly="#ffe9c4", wing="#f3dcb4", bars="#46507a", head=W_, neckup=1, beak="pouch", bk="#ff9f3a"),
    "swan": dict(kind="swim", body=W_, belly="#eaf1f8", wing="#dfe9f5", bars="#b8cbe2", head=W_, long=1, beak="mid", bk="#ff8a2e", mask=K_),
    "owl": dict(kind="owl", body="#8f6a48", belly="#f1dcb4", wing="#6b4a30", bars="#c99a62", face="#fbecd0", bk="#ffb52e"),
    "nightingale": dict(body="#a8683f", belly="#f1dfc2", wing="#8a4f2e", bars="#c98a56", tail="short", tl="#c0532e", beak="thin", bk="#d9a441"),
    "crane": dict(kind="tall", body=W_, belly=W_, wing="#e8edf4", bars=K_, head=W_, neck="up", legs=70, lg="#46507a", cap="#e23b3b", throat=K_, beak="dagger", bk="#c9b98a", tailk=K_),
    "nightjar": dict(body="#7a6a8c", belly="#b7a2b8", wing="#574a70", bars="#d9c4b0", tail="long", tl="#4a3f63", beak="tiny", bk="#46507a", spots="#e6d2ba", flat=1),
    "hummingbird": dict(kind="hum", body="#1fae7c", belly="#e8fbef", wing="#7fd8e8", bars="#d6f6f8", bib="#e2356f", beak="needle", bk=K_),
    "cardinal": dict(body="#e5392f", belly="#ff6a4a", wing="#b3242e", bars="#ff8a66", mask=K_, crest="peak", tail="long", tl="#c22c30", beak="short", bk="#ff9f3a"),
    "dove": dict(body="#e9e3ee", belly=W_, wing="#c3bcd8", bars="#9a92bc", ring="#7ab8a8", tail="short", beak="tiny", bk="#e58a9a"),
    "lark": dict(body="#cf9f5e", belly="#fbeccb", wing="#a5713a", bars="#f0cf94", crest="soft", brow=W_, spots="#8a5a30", tail="short", beak="mid", bk="#a5713a"),
    "waxwing": dict(body="#cfa08a", belly="#f3dcae", wing="#6e6a84", bars="#e23b3b", crest="swept", mask=K_, tail="short", tl="#ffd02e", beak="short", bk="#46507a"),
    "rooster": dict(kind="rooster", body="#f0912f", belly="#ffcf5a", wing="#c2452e", bars="#ffd97a", beak="mid", bk="#ffd02e"),
    "hoopoe": dict(body="#f2a56c", belly="#fbe2c6", wing=K_, bars=W_, crest="fan", tail="short", tl=K_, beak="curve", bk="#46507a"),
    "toucan": dict(body=K_, belly=K_, wing="#1b2348", bars="#46507a", face=W_, tail="short", tl="#e23b3b", beak="huge", bk="#ff9f2e", tip="#e23b3b", eye="#39b6e8", upright=1),
    "swallow": dict(body="#2b4fae", belly="#fdeedd", wing="#1f3a8a", bars="#6f93e0", face="#d9532e", tail="streamers", tl="#2b4fae", beak="tiny", bk="#46507a"),
    "peacock": dict(kind="peacock", body="#1f6fd6", belly="#2f9be0", wing="#c79a52", bars="#f1d9a0", crest="pins", beak="short", bk="#f1d9a0"),
    "phoenix": dict(body="#ff7a1f", belly="#ffd23e", wing="#e2342f", bars="#ffc12e", crest="flame", tail="flame", tl="#ff9f2e", beak="hook", bk="#fff0b8", gold=1, upright=1),
}

BEAKS = { # upper, lower half; the corner of the mouth is at 0, 0
    "short": ("M -2 -11 Q 16 -9 24 1 L -2 1 Z", "M -2 0 L 20 1 Q 12 9 -2 8 Z"), "tiny": ("M -2 -6 Q 10 -6 15 1 L -2 1 Z", "M -2 0 L 12 1 Q 8 5 -2 5 Z"),
    "thin": ("M -2 -7 Q 16 -6 28 0 L -2 2 Z", "M -2 0 L 23 0 Q 10 6 -2 6 Z"), "mid": ("M -2 -9 Q 24 -9 34 2 L -2 2 Z", "M -2 0 L 28 2 Q 14 9 -2 8 Z"),
    "hook": ("M -4 -18 C 22 -20 34 -2 24 18 Q 20 4 -4 4 Z", "M -4 2 Q 10 4 16 10 Q 8 17 -4 13 Z"), "dagger": ("M -2 -9 L 56 2 L -2 3 Z", "M -2 1 L 48 2 L -2 9 Z"),
    "bent": ("M -4 -12 C 14 -14 30 -4 32 22 Q 22 6 -4 4 Z", "M -4 2 Q 18 4 28 18 Q 12 16 -4 11 Z"), "flat": ("M -2 -10 Q 16 -2 36 -4 Q 42 2 34 5 L -2 3 Z", "M -2 1 L 32 3 Q 24 10 -2 9 Z"),
    "pouch": ("M -4 -10 Q 40 -6 74 2 L -4 4 Z", "M -4 1 L 66 3 C 48 34 8 36 -4 10 Z"), "curve": ("M -2 -8 Q 36 -10 54 12 Q 30 0 -2 3 Z", "M -2 0 Q 28 0 46 10 Q 22 8 -2 7 Z"),
    "huge": ("M -6 -26 C 34 -36 70 -18 74 20 Q 56 2 -6 4 Z", "M -6 1 Q 44 0 62 14 Q 36 22 -6 15 Z"), "needle": ("M -2 -5 L 58 -3 L -2 2 Z", "M -2 0 L 50 -1 L -2 5 Z"),
}
MOODS = ("calm", "sing", "asleep")

def beak(s, b, x, y, turn, open_, size=1.0):
    up, low = (moved(svg(d), 0, 0, 0, sx=size) for d in BEAKS[b["beak"]]); gape = 26 if open_ else 0
    if open_: s.fill(moved(moved(svg("M -2 0 L 20 -8 L 18 12 Z"), 0, 0, 0, sx=size * (.5 if b["beak"] == "tiny" else 1)), turn, 0, 0, x, y), "#8f2340", edge=False)
    s.fill(moved(moved(low, gape * .75), turn, 0, 0, x, y), dark(b["bk"], .14))
    top = moved(moved(up, -gape * .55), turn, 0, 0, x, y); s.fill(top, b["bk"])
    if "tip" in b: r = top.computeTightBounds(); s.fill(within(top, box(r.right() - r.width() * .34, r.top() - 5, 99, 99)), b["tip"], width=2)

def eye(s, b, x, y, r, mood):
    if mood == "calm":
        s.fill(disc(x, y, r * 1.35), b.get("eye", W_), width=1.6); s.flat(disc(x + r * .18, y, r * .86), "#161a38"); s.flat(disc(x + r * .45, y - r * .32, r * .3), "#ffffff")
    else: # shut: a smile while singing, a frown of sleep
        up = mood == "sing"; q = skia.Path(); q.moveTo(x - r * 1.1, y + (r * .45 if up else -r * .2)); q.quadTo(x, y + (-r * 1.2 if up else r * 1.1), x + r * 1.1, y + (r * .45 if up else -r * .2)); s.fill(thick(q, r * .62), W_ if "mask" in b or b.get("body") == K_ and "face" not in b else "#161a38", edge=False)

def feathers(s, shape, colour, n, x, y, long, wide, turn0, turn1, width=None):
    for i in range(n): t = turn0 + (turn1 - turn0) * i / max(1, n - 1); s.fill(petal(x, y, long * (1 - .06 * i), wide, t), colour if i % 2 == 0 else light(colour, .16), width=width)

def wing(s, b, x, y, k=1.0, turn=0, up=False):
    """Three layers of feathers under a shoulder."""
    f = lambda p: moved(moved(p, 0, 0, 0, sx=k), turn, 0, 0, x, y)
    if up:
        for i in range(5): s.fill(f(petal(0, 0, 92 - i * 7, 15, -152 + i * 20)), b["wing"] if i % 2 == 0 else light(b["wing"], .14))
        s.fill(f(oval(-20, -12, 27, 19, 35)), b["bars"]); return
    for i in range(4): s.fill(f(petal(14 - i * 4, 2, 74 - i * 11, 15, 172 - i * 15)), b["wing"] if i % 2 == 0 else light(b["wing"], .12))
    s.fill(f(svg("M 26 -14 C 20 -32 -14 -30 -24 -8 C -26 4 -8 12 6 10 C 22 8 30 -2 26 -14 Z")), b["wing"], light(b["wing"], .25))
    s.fill(f(svg("M -22 -4 Q -2 14 22 0 Q 16 14 0 14 Q -16 12 -22 -4 Z")), b.get("bars", light(b["wing"], .3)), width=2.4)

def crest(s, b, x, y):
    c = b.get("crest"); col_ = b.get("cap", b["body"])
    if c == "peak": s.fill(svg(f"M {x-26} {y+4} Q {x-20} {y-40} {x-34} {y-62} Q {x+8} {y-46} {x+24} {y-8} Z"), b["body"])
    if c == "soft": s.fill(svg(f"M {x-28} {y+2} Q {x-26} {y-22} {x-40} {y-36} Q {x+2} {y-38} {x+20} {y-14} Z"), b["wing"])
    if c == "swept": s.fill(svg(f"M {x-18} {y+8} Q {x-36} {y-14} {x-66} {y-20} Q {x-30} {y-50} {x+20} {y-20} Z"), light(b["body"], .1))
    if c == "fan":
        for i in range(6): t = -160 + i * 22; s.fill(petal(x - 4, y - 4, 66, 11, t), b["body"]); s.fill(within(petal(x - 4, y - 4, 66, 11, t), disc(x - 4 + 66 * math.cos(math.radians(t)), y - 4 + 66 * math.sin(math.radians(t)), 17)), K_, width=2)
    if c == "pins":
        for t in (-122, -104, -86, -68): q = (x + 56 * math.cos(math.radians(t)), y + 56 * math.sin(math.radians(t))); s.line(svg(f"M {x} {y} L {q[0]} {q[1]}"), 3); s.fill(disc(*q, 7), "#35c9b0")
    if c == "flame":
        for t, l, q in ((-150, 56, "#e2342f"), (-122, 70, "#ff9f2e"), (-94, 58, "#ffd23e")): s.fill(petal(x, y, l, 13, t), q, gold=True)

def tail(s, b, x, y):
    t = b.get("tail", "short"); c = b.get("tl", b["wing"])
    if t == "up": feathers(s, None, c, 3, x + 8, y + 4, 62, 11, -140, -112)
    if t == "short": feathers(s, None, c, 3, x + 10, y, 62, 13, 176, 152)
    if t == "fork": s.fill(petal(x + 10, y, 72, 11, 172), c); s.fill(petal(x + 10, y, 66, 11, 146), light(c, .14))
    if t == "long": feathers(s, None, c, 3, x + 12, y, 102, 13, 166, 146)
    if t == "streamers": s.fill(svg(f"M {x+14} {y-10} Q {x-40} {y} {x-88} {y+30} Q {x-40} {y+18} {x+10} {y+14} Z"), c); s.fill(svg(f"M {x+14} {y-4} Q {x-20} {y+24} {x-52} {y+70} Q {x-14} {y+42} {x+20} {y+16} Z"), light(c, .15))
    if t == "flame":
        for a, l, q in ((190, 92, "#e2342f"), (170, 112, "#ff9f2e"), (150, 116, "#ffd23e"), (131, 96, "#e2342f")): s.fill(petal(x + 14, y, l, 16, a), q, gold=True); s.fill(petal(x + 14 + (l - 26) * math.cos(math.radians(a)), y + (l - 26) * math.sin(math.radians(a)), 16, 7, a), "#35c9b0", width=2)

def leg(s, x0, y0, x1, y1, c): s.fill(thick(svg(f"M {x0} {y0} L {x1} {y1}"), 5), c, edge=False); s.fill(thick(svg(f"M {x1-9} {y1+3} L {x1} {y1} L {x1+12} {y1+3}"), 5), c, edge=False)

def marks(s, b, whole, hx, hy, hr, sing):
    """What is on a head: cap, face, mask, brow, bib. Kept inside the bird."""
    def put(p, c, w=2.6): s.fill(within(p, whole), c, width=w)
    if "bib" in b: put(oval(hx + hr * .55, hy + hr * 1.05, hr * .62, hr * .5, 20), b["bib"])
    if "face" in b: put(oval(hx + hr * .42, hy + hr * .22, hr * .84, hr * .82), b["face"])
    if "cap" in b: put(oval(hx - hr * .1, hy - hr * .82, hr * 1.1, hr * .62, 6), b["cap"])
    if "mask" in b: put(moved(oval(hx + hr * .45, hy - hr * .06, hr * .78, hr * .24), 4, hx, hy), b["mask"])
    if "brow" in b: put(moved(oval(hx + hr * .1, hy - hr * .42, hr * .8, hr * .16), 8, hx, hy), b["brow"], 1.8)

def song(s, b, mood):
    sing = mood == "sing"; up = b.get("upright", 0); fat = b.get("fat", 0) * 6; flat = b.get("flat", 0)
    hx, hy, hr = (150, 84, 40) if up else (160, 100, 40); bx, by, rx, ry, turn = (118, 152, 48, 62, 24) if up else (112, 148, 64 + fat, 50 + fat, -22)
    if flat: hx, hy, bx, by, rx, ry, turn = 164, 122, 112, 150, 72, 42, -12
    if sing: hy -= 7; hx -= 3
    if b.get("legs"): leg(s, 108, 190, 104, 226, "#ffb52e"); leg(s, 130, 190, 130, 226, "#ffb52e")
    else: leg(s, 110, 192, 108, 222, "#c98a56"); leg(s, 130, 190, 132, 222, "#c98a56")
    tail(s, b, (72 if not up else 88), (172 if not up else 196) - flat * 10); crest(s, b, hx, hy)
    body = moved(oval(bx, by, rx, ry), turn, bx, by); whole = both(both(body, disc(hx, hy, hr)), smooth([(hx - hr * .92, hy + 8), (bx - rx * .35, by - ry * .72), (bx + 10, by), (hx + hr * .55, by - 2), (hx + hr * .93, hy + 10), (hx, hy)]))
    s.fill(whole, light(b["body"], .08), dark(b["body"], .06), gold=bool(b.get("gold")))
    s.fill(within(moved(oval(bx + rx * .42, by + ry * .34, rx * .78, ry * .82), turn, bx, by), whole), b["belly"], width=2.8, gold=bool(b.get("gold")))
    if "spots" in b:
        for i in range(7): s.fill(petal(bx + 18 + i % 3 * 15 - i // 3 * 5, by - 14 + i // 3 * 17, 9, 3.4, 100), b["spots"], edge=False)
    if "ring" in b: s.fill(within(thick(svg(f"M {hx-hr*1.1} {hy+hr*.8} Q {hx+4} {hy+hr*1.35} {hx+hr*1.1} {hy+hr*.7}"), 9), whole), b["ring"], width=2)
    beak(s, b, hx + hr * (.80 if b["beak"] not in ("huge", "hook") else .62), hy + 4, -20 if sing else 0, sing)
    marks(s, b, whole, hx, hy, hr, sing); wing(s, b, bx - 8, by - 2, .98, 6 if not up else -26)
    eye(s, b, hx + hr * .32, hy - hr * .1, 8.4, mood)

def tall(s, b, mood):
    sing = mood == "sing"; lift = 8 if sing else 0; by = 146; L = b["legs"]
    leg(s, 96, by + 24, 92, by + 24 + L, b["lg"]); leg(s, 116, by + 24, 120, by + 24 + L, b["lg"])
    hx, hy = 164, 46 - lift + 6
    n = svg(f"M 128 {by} C 176 {by-20} 172 {by-52} 146 {by-62} C 122 {by-76} 132 {hy} {hx-6} {hy}") if b["neck"] == "s" else svg(f"M 122 {by} C 150 {by-30} 138 {hy+40} {hx-8} {hy}")
    if "tailk" in b: feathers(s, None, b["tailk"], 3, 78, by - 2, 58, 13, 168, 128)
    else: feathers(s, None, b["wing"], 3, 74, by, 48, 12, 178, 150)
    if "plume" in b: s.fill(petal(hx - 4, hy - 6, 62, 6, 166), b["plume"])
    whole = both(both(thick(n, 19), oval(98, by, 56, 36, -8)), disc(hx, hy, 21)); s.fill(whole, light(b["body"], .10), b["body"])
    if "head" in b: s.fill(within(both(disc(hx, hy, 40), thick(n, 40)), without(whole, oval(98, by, 56, 36, -8))), b["head"], width=2.4)
    if "throat" in b: s.fill(within(thick(svg(f"M {hx-14} {hy+12} C {hx-30} {hy+30} 144 {by-50} 136 {by-28}"), 15), whole), b["throat"], width=2)
    if "cap" in b: s.fill(within(oval(hx - 2, hy - 18, 18, 11), whole), b["cap"], width=2)
    if "mask" in b: s.fill(within(oval(hx + 2, hy - 8, 26, 5, -8), whole), b["mask"], width=1.6)
    beak(s, b, hx + 16, hy + 4, -16 if sing else 4, sing, .92); wing(s, b, 92, by - 4, 1.0, 4); eye(s, b, hx + 5, hy - 2, 6, mood)

def swim(s, b, mood):
    sing = mood == "sing"; long = b.get("long"); high = long or b.get("neckup"); hx, hy, hr = (160, 62, 25) if high else (164, 98, 31)
    if sing: hy -= 6
    feathers(s, None, b["wing"], 3, 60, 158, 44, 13, -166, -128); base = svg("M 34 150 C 40 214 178 222 200 172 C 206 148 176 132 150 138 C 110 128 70 132 34 150 Z")
    n = svg(f"M 176 172 C 206 130 {128 if long else 146} 118 {hx-6} {hy}") if high else svg(f"M 168 160 L {hx} {hy}")
    whole = both(both(base, thick(n, 26 if high else 44)), disc(hx, hy, hr)); s.fill(whole, b["body"], b["belly"])
    if "chest" in b: s.fill(within(oval(182, 160, 36, 30), whole), b["chest"], width=2.6)
    if "head" in b and "ring" in b: s.fill(within(box(110, 40, 110, hy - 40 + hr + 3), whole), b["head"], light(b["head"], .2), width=2.6); s.fill(within(box(110, hy + hr - 1, 110, 9), whole), b["ring"], width=2)
    if "mask" in b: s.fill(within(oval(hx + 20, hy - 2, 13, 10), whole), b["mask"], width=1.8)
    beak(s, b, hx + hr * .8, hy + 5, -14 if sing else 5, sing, .95); wing(s, b, 98, 160, 1.12, 8); eye(s, b, hx + hr * .25, hy - hr * .15, 6.6, mood)
    for i in range(3): s.fill(svg(f"M {20+i*74} 214 Q {38+i*74} 196 {57+i*74} 212 Q {76+i*74} 226 {94+i*74} 210 L {94+i*74} 226 Q {57+i*74} 244 {20+i*74} 228 Z"), "#3aa7d8" if i % 2 else "#2583c4")

def owl(s, b, mood):
    s.fill(svg("M 84 74 L 78 34 L 122 58 Z"), b["wing"]); s.fill(svg("M 172 74 L 178 34 L 134 58 Z"), b["wing"])
    body = svg("M 128 46 C 190 46 200 100 196 150 C 194 204 166 222 128 222 C 90 222 62 204 60 150 C 56 100 66 46 128 46 Z"); s.fill(body, light(b["body"], .08), b["body"])
    s.fill(within(oval(128, 176, 48, 50), body), b["belly"])
    for r in range(3):
        for i in range(4 - r % 2): s.fill(petal(98 + r % 2 * 10 + i * 20, 146 + r * 20, 15, 6, 90), b["bars"], width=1.8)
    for m in (1, -1):
        w = svg("M 62 112 C 40 146 44 190 72 214 C 84 180 82 140 62 112 Z"); w = w if m == 1 else moved(w, 0, 128, 0, sx=-1, sy=1); s.fill(w, b["wing"], light(b["wing"], .2))
        s.fill(disc(128 - m * 29, 96, 33), b["face"]); eye(s, dict(eye="#ffd23e"), 128 - m * 27, 98, 13, mood)
    if mood == "sing": s.fill(oval(128, 124, 10, 13), "#8f2340", width=2); s.fill(svg("M 116 114 Q 128 104 140 114 L 128 126 Z"), b["bk"])
    else: s.fill(svg("M 117 110 Q 128 102 139 110 L 128 132 Z"), b["bk"])
    for x in (108, 148): feathers(s, None, "#ffb52e", 3, x, 214, 18, 5, 60, 120, 2)

def hum(s, b, mood):
    sing = mood == "sing"; hx, hy = 158, 92
    feathers(s, None, "#17805c", 3, 92, 166, 58, 11, 150, 112); wing(s, b, 118, 116, 1.05, 4, up=True)
    whole = both(smooth([(88, 176), (84, 150), (108, 112), (138, 84), (172, 100), (170, 128), (138, 162), (106, 180)]), disc(hx, hy, 28)); s.fill(whole, light(b["body"], .12), dark(b["body"], .12), gold=True)
    s.fill(within(oval(138, 146, 38, 26, -44), whole), b["belly"], width=2.6); s.fill(within(oval(168, 114, 24, 15, -10), whole), b["bib"], width=2.2, gold=True)
    beak(s, b, hx + 24, hy + 2, -22 if sing else -8, sing, 1.0); eye(s, b, hx + 6, hy - 3, 7, mood)

def rooster(s, b, mood):
    sing = mood == "sing"; hy = 74 if sing else 82
    for i, (a, l, c) in enumerate(((232, 96, "#1f8a63"), (214, 108, "#2f6fd6"), (196, 104, "#1f8a63"), (178, 86, "#c2452e"))): s.fill(moved(svg(f"M 0 0 C 30 -34 {l} -40 {l} 14 C {l*.7} -12 30 4 0 14 Z"), a, 0, 0, 84, 150), c)
    leg(s, 112, 192, 108, 226, "#ffd02e"); leg(s, 134, 192, 138, 226, "#ffd02e")
    for dx, dy, r in ((-16, -30, 11), (0, -38, 13), (16, -30, 11)): s.fill(disc(158 + dx, hy + dy, r), "#e2342f")
    whole = both(both(oval(116, 158, 56, 44, -12), disc(158, hy, 27)), svg(f"M 134 {hy} C 118 120 96 130 84 150 L 168 168 C 178 140 184 110 184 {hy} Z")); s.fill(whole, b["belly"], b["body"], gold=False)
    for i in range(4): s.fill(within(petal(148 + i * 9 - 10, hy + 20, 52, 9, 118 - i * 12), whole), light(b["body"], .25) if i % 2 else "#ffcf5a", width=2)
    s.fill(oval(178, hy + 32, 8, 14), "#e2342f"); beak(s, b, 180, hy + 2, -26 if sing else 0, sing, .95); wing(s, b, 108, 156, .95, 4); eye(s, b, 165, hy - 3, 7.4, mood)

def peacock(s, b, mood):
    sing = mood == "sing"
    for ring, (l, n) in enumerate(((112, 11), (84, 9))):
        for i in range(n):
            a = 180 + 180 * (i + .5) / n; c = (math.cos(math.radians(a)), math.sin(math.radians(a))); x, y = 122 + c[0] * 10, 172 + c[1] * 10
            s.fill(petal(x, y, l, 17 if ring == 0 else 15, a), "#1fa07a" if (i + ring) % 2 else "#35b98a"); e = (x + c[0] * (l - 19), y + c[1] * (l - 19)); s.fill(disc(*e, 11), "#ffc93a", width=2, gold=True); s.fill(disc(e[0] + c[0], e[1] + c[1], 5.6), "#1f3fae", width=1.6)
    leg(s, 112, 204, 110, 228, "#c9a05c"); leg(s, 134, 204, 136, 228, "#c9a05c"); hx, hy = 142, 98 - (5 if sing else 0); crest(s, b, hx, hy - 8)
    whole = both(both(oval(122, 178, 36, 36), thick(svg(f"M 126 170 C 150 144 126 124 {hx-2} {hy}"), 27)), disc(hx, hy, 20)); s.fill(whole, b["belly"], b["body"])
    s.fill(within(oval(hx + 8, hy + 1, 13, 10), whole), W_, width=1.8); beak(s, b, hx + 16, hy + 3, -18 if sing else 0, sing, .8); wing(s, b, 112, 180, .7, 6); eye(s, b, hx + 6, hy - 1, 5.6, mood)

def draw(name, mood, size=S):
    b = BIRDS[name]; s = Slab(S, S, size / S, 4.0)
    if b.get("tail") in ("long", "streamers", "flame") or name in ("rooster", "phoenix"): [c.translate(30, 12) or c.scale(.9, .9) for c in s.c]
    {"song": song, "tall": tall, "swim": swim, "owl": owl, "hum": hum, "rooster": rooster, "peacock": peacock}[b.get("kind", "song")](s, b, mood)
    return s.finish(line=CREAM if mood != "asleep" else CREAM, bare=mood == "asleep", seed=len(name))
