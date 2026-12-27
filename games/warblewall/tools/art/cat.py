"""Marmalade, the cat who can't leave a wall of singing birds alone."""
from glaze import *

FUR, STRIPE, PALE, PINK, K_ = "#f39a3d", "#d8702a", "#ffe9c6", "#f2899a", "#26305e"

def face(s, x, y, k=1.0, mood="cross"):
    f = lambda d: moved(svg(d), 0, 0, 0, x, y, k)
    for m in (1, -1):
        s.fill(moved(f("M 20 -44 L 58 -84 L 68 -20 Z"), 0, x, y, sx=m, sy=1), FUR); s.fill(moved(f("M 34 -46 L 54 -66 L 58 -32 Z"), 0, x, y, sx=m, sy=1), PINK, width=2)
    head = f("M 0 -56 C 50 -58 82 -30 80 6 C 78 44 40 58 0 58 C -40 58 -78 44 -80 6 C -82 -30 -50 -58 0 -56 Z"); s.fill(head, light(FUR, .12), FUR)
    for d in ("M -9 -60 L 9 -60 L 5 -28 L -5 -28 Z", "M -34 -58 L -20 -60 L -16 -34 L -24 -32 Z", "M 34 -58 L 20 -60 L 16 -34 L 24 -32 Z", "M -90 -4 L -56 2 L -56 10 L -90 10 Z", "M 90 -4 L 56 2 L 56 10 L 90 10 Z"): s.fill(within(f(d), head), STRIPE, width=2)
    s.fill(within(both(moved(oval(-17, 26, 24, 19), 0, 0, 0, x, y, k), moved(oval(17, 26, 24, 19), 0, 0, 0, x, y, k)), head), PALE, width=2.4)
    if mood == "asleep":
        for m in (1, -1): s.fill(thick(moved(f("M 20 -4 Q 34 10 50 -4"), 0, x, y, sx=m, sy=1), 5 * k), K_, edge=False)
    else:
        for m in (1, -1):
            e = moved(f("M 18 -2 Q 32 -26 56 -14 Q 54 10 34 12 Q 20 10 18 -2 Z") if mood != "wide" else moved(oval(36, -4, 20, 21), 0, 0, 0, x, y, k), 0, x, y, sx=m, sy=1); s.fill(e, "#c9ef5a", "#7fc93a", width=2.4)
            s.flat(within(moved(oval(33 * m, -4, 5 if mood != "wide" else 12, 15), 0, 0, 0, x, y, k), e), K_); s.flat(moved(disc(33 * m + 3, -10, 3), 0, 0, 0, x, y, k), "#ffffff")
    s.fill(f("M -8 10 Q 0 6 8 10 L 0 19 Z"), PINK, width=2)
    if mood == "wide": s.fill(moved(oval(0, 36, 9, 11), 0, 0, 0, x, y, k), "#8f2340", width=2)
    else:
        mouth = "M -15 27 Q -7 36 0 26 Q 7 36 15 27" if mood == "asleep" else "M -14 36 Q 0 24 14 36"
        s.fill(thick(f(mouth), 3.4 * k), K_, edge=False)

def paw(s, x, y, k=1.0, turn=0):
    p = lambda q: moved(moved(q, 0, 0, 0, sx=k), turn, 0, 0, x, y)
    for i in (-1, 0, 1): s.fill(p(oval(i * 21, 0, 14, 19)), PALE)

def loaf():
    """Asleep across two lanes, 560 by 250."""
    s = Slab(560, 250, 1, 5)
    s.fill(thick(svg("M 470 190 C 560 200 560 110 500 96"), 34), FUR); s.fill(within(thick(svg("M 470 190 C 560 200 560 110 500 96"), 34), box(488, 70, 60, 42)), STRIPE)
    b = svg("M 60 214 C 40 120 130 74 270 74 C 420 70 520 120 512 214 C 420 236 160 236 60 214 Z"); s.fill(b, light(FUR, .1), FUR)
    for x in (270, 326, 382, 436): s.fill(within(svg(f"M {x} 60 L {x+26} 60 Q {x+34} 110 {x+16} 140 Q {x+10} 110 {x} 60 Z"), b), STRIPE)
    face(s, 142, 128, 1.12, "asleep"); paw(s, 196, 214, .9); paw(s, 270, 216, .9); return s.finish()

def swipe():
    """An arm that comes in from the left, 460 by 150. Its paw ends at the right."""
    s = Slab(460, 150, 1, 5); a = svg("M -40 40 C 120 30 260 34 380 36 C 440 38 450 112 380 114 C 260 118 120 124 -40 116 Z"); s.fill(a, FUR, light(FUR, .1), across=(1, 0))
    for x in (40, 110, 180, 250): s.fill(within(svg(f"M {x} 20 L {x+30} 20 Q {x+44} 76 {x+30} 130 L {x} 130 Q {x+16} 76 {x} 20 Z"), a), STRIPE)
    s.fill(within(box(350, 20, 110, 110), a), PALE); [s.fill(thick(svg(f"M {404} {58+i*17} L 432 {58+i*17}"), 3), K_, edge=False) for i in (0, 1, 2)]
    return s.finish()

def curl():
    """Curled up on a tile, 200 square."""
    s = Slab(200, 200, 1, 4.6); s.fill(disc(100, 106, 76), light(FUR, .08), FUR); b = disc(100, 106, 76)
    for a in (-100, -70, -40, -10): s.fill(within(petal(100, 106, 84, 9, a), b), STRIPE, width=2.6)
    s.fill(thick(svg("M 172 118 C 168 178 84 200 40 160"), 24), FUR); s.fill(within(thick(svg("M 172 118 C 168 178 84 200 40 160"), 24), box(20, 130, 50, 60)), PALE)
    face(s, 82, 104, .66, "asleep"); return s.finish()

def head(mood):
    s = Slab(200, 180, 1, 4.6); face(s, 100, 104, 1.08, mood); return s.finish()

def every(): return [("cat/loaf", loaf()), ("cat/swipe", swipe()), ("cat/curl", curl()), ("cat/cross", head("cross")), ("cat/wide", head("wide")), ("cat/asleep", head("asleep"))]
