"""The tiles that are played: ten glazes, each with a plate before and after it is tapped and four motifs, and the parts special tiles need."""
from glaze import *

P = 192  # a plate, with a rim that isn't stretched
W_, K_ = "#fff6e2", "#1b2550"
# Before, after, a second colour for the motif.
GLAZES = {
    "cobalt": ("#17328f", "#39a9ee", "#ffd34d"), "lemon": ("#1f6b4a", "#ffd42e", "#ff8a3a"), "poppy": ("#7c1c33", "#ff5a4a", "#ffd34d"), "fern": ("#14523f", "#7fd04a", "#fff0a0"),
    "tide": ("#0f4a66", "#3fd6cf", "#ff9f8a"), "plum": ("#4b1f6b", "#c77bf2", "#ffb3d1"), "copper": ("#5b2f1f", "#f2925a", "#7fe0cf"), "pixel": ("#232a5c", "#ff5fa8", "#5ff0ff"),
    "paws": ("#6b3a1c", "#ffb04d", "#ffe9c6"), "rainbow": ("#2a2350", "#ff7a6a", "#ffe14d"),
}
RAINBOW = ("#ff5a5a", "#ffb02e", "#4fc95a", "#3f9cf2")

def plate(colour, gold=False, edge="#fff3d8"):
    s = Slab(P, P, 1, 5); s.fill(box(5, 5, P - 10, P - 10, 30), light(colour, .10), dark(colour, .10), gold=gold); s.line(box(17, 17, P - 34, P - 34, 20), 3.4); im = s.finish(line=edge, seed=3)
    # The sky in the glaze: a soft band of light across the top left.
    g = skia.Surface(P * 2, P * 2); c = g.getCanvas(); c.scale(2, 2); c.clipPath(box(20, 20, P - 40, P - 40, 18), doAntiAlias=True)
    c.drawPath(svg("M 0 0 L 150 0 C 110 40 60 70 0 84 Z"), skia.Paint(AntiAlias=True, Shader=skia.GradientShader.MakeLinear([(20, 20), (80, 90)], [0x60FFFFFF, 0x12FFFFFF])))
    im.alpha_composite(Image.fromarray(g.toarray(colorType=skia.kRGBA_8888_ColorType)).resize((P, P), Image.LANCZOS)); return im

def bird(s, c, c2, turn=0):
    b = lambda p: moved(p, turn, 70, 70)
    s.fill(b(petal(66, 76, 50, 12, 158)), c2); s.fill(b(svg("M 34 72 C 40 38 74 34 92 48 L 112 54 L 96 64 C 94 96 62 108 44 92 C 36 86 33 80 34 72 Z")), c); s.fill(b(svg("M 48 66 C 58 56 78 62 80 74 C 70 90 52 86 48 66 Z")), c2); s.fill(b(disc(86, 56, 3.4)), K_, edge=False)

def motif(name, i, lit):
    dark_, bright, two = GLAZES[name]; c, d = (W_, two) if lit else (light(dark_, .72), light(dark_, .42)); s = Slab(140, 140, 1, 4)
    if name == "rainbow": c, d = (W_, RAINBOW[(i + 1) % 4]) if lit else (light(RAINBOW[i], .35), light(RAINBOW[(i + 1) % 4], .1))
    if name in ("cobalt", "rainbow") or name == "copper" and i % 2:
        if i == 0: bird(s, c, d)
        elif i == 1: [s.fill(petal(70, 70, 54, 17, a), c if k % 2 else d) for k, a in enumerate(range(0, 360, 45))]; s.fill(disc(70, 70, 12), d)
        elif i == 2: bird(s, c, d, -24)
        else: s.fill(star(70, 70, 56, 8, .62), d); s.fill(star(70, 70, 34, 8, .6), c)
    elif name == "lemon":
        if i % 2 == 0: s.fill(moved(svg("M 18 78 C 22 40 62 26 96 40 L 114 38 L 108 56 C 122 92 86 116 56 110 C 34 106 18 96 18 78 Z"), -6 * i, 70, 70), c); s.fill(petal(98, 38, 40, 13, -140 + 20 * i), d)
        else:
            s.fill(disc(70, 70, 50), c); s.fill(disc(70, 70, 39), d, width=2); [s.fill(petal(70, 70, 34, 8, a), c, width=2) for a in range(0, 360, 60)]
    elif name == "poppy":
        if i % 2 == 0: [s.fill(moved(oval(70, 44, 30, 30), a, 70, 70), c if k % 2 else light(d, .2)) for k, a in enumerate((0, 90, 180, 270))]; s.fill(disc(70, 70, 15), K_ if lit else d)
        else: s.line(svg("M 70 122 Q 60 92 70 66"), 6); s.fill(svg("M 34 54 Q 30 20 52 30 Q 70 10 88 30 Q 110 20 106 54 C 104 86 36 86 34 54 Z"), c); s.fill(petal(68, 110, 42, 11, -20), d); s.fill(petal(68, 110, 42, 11, 200), d)
    elif name == "fern":
        t = (0, 20, -20, 0)[i]; s.line(moved(svg("M 70 126 L 70 22"), t, 70, 70), 5)
        for k in range(5): [s.fill(moved(petal(70, 112 - k * 19, 46 - k * 6, 10, a), t, 70, 70), c if k % 2 else d) for a in (-32, 212)]
        s.fill(moved(petal(70, 34, 24, 8, -90), t, 70, 70), c)
    elif name == "tide":
        if i % 2 == 0: s.fill(svg("M 24 70 C 44 36 84 36 102 66 L 124 46 L 122 94 L 102 76 C 84 106 44 104 24 70 Z"), c); s.fill(svg("M 60 46 Q 78 70 60 96 Q 84 92 94 70 Q 84 50 60 46 Z"), d); s.fill(disc(44, 64, 5), K_, edge=False)
        else:
            for k in range(3): s.fill(thick(svg(f"M 20 {42+k*28} Q 36 {22+k*28} 53 {42+k*28} Q 70 {60+k*28} 87 {42+k*28} Q 104 {22+k*28} 120 {42+k*28}"), 10), c if k % 2 else d)
    elif name == "plum":
        if i % 2 == 0: [s.fill(petal(70, 70, 50, 20, a), c) for a in range(-90, 270, 72)]; [s.fill(petal(70, 70, 28, 8, a), d, width=2) for a in range(-54, 306, 72)]; s.fill(disc(70, 70, 8), K_ if lit else W_)
        else: s.fill(svg("M 96 26 C 50 20 26 54 36 84 C 46 116 86 124 108 98 C 74 100 58 60 96 26 Z"), c); s.fill(star(94, 62, 19), d)
    elif name == "copper": s.fill(svg("M 70 24 C 98 26 98 52 100 74 Q 102 92 116 100 L 24 100 Q 38 92 40 74 C 42 52 42 26 70 24 Z"), c); s.fill(disc(70, 110, 10), d); s.fill(box(34, 78, 72, 12, 5), d)
    elif name == "pixel":
        grid = ("0110110 1111111 1111111 0111110 0011100 0001000", "0001000 0101010 0011100 1110111 0011100 0101010", "0001000 0011100 1111111 0111110 0110110 1100011", "0000110 0000101 0000100 0011100 0111100 0011000")[i].split(); p = skia.Path()
        for y, row in enumerate(grid):
            for x, on in enumerate(row):
                if on == "1": p = both(p, box(14 + x * 16, 22 + y * 16, 16.2, 16.2))
        s.fill(p, c if i % 2 == 0 else d)
    elif name == "paws":
        if i % 2 == 0: s.fill(oval(70, 88, 32, 26), c); [s.fill(oval(x, y, 13, 17, t), c if lit else d) for x, y, t in ((28, 62, -24), (54, 40, -8), (86, 40, 8), (112, 62, 24))]
        else: s.fill(svg("M 20 70 C 40 40 78 42 94 66 L 120 48 L 118 92 L 94 76 C 78 98 40 100 20 70 Z"), c); [s.line(svg(f"M {x} 56 L {x} 86")) for x in (54, 66, 78)]; s.fill(disc(36, 66, 4), K_, edge=False)
    return s.finish(line=W_ if not lit else K_ if name != "cobalt" else W_, seed=i)

def parts():
    out = []
    def add(name, w, h, draw, **how): s = Slab(w, h, 1, 4.6); draw(s); out.append((name, s.finish(**how)))
    add("part/bell", 160, 160, lambda s: (s.fill(disc(80, 24, 12), GOLD, gold=True), s.fill(disc(80, 136, 15), "#c98a1f", gold=True), s.fill(svg("M 80 22 C 120 24 122 60 126 92 Q 130 116 148 128 L 12 128 Q 30 116 34 92 C 38 60 40 24 80 22 Z"), "#ffc93a", "#e89a1f", gold=True), s.fill(box(27, 98, 106, 14, 6), "#ffe08a", gold=True)))
    add("part/bud", 140, 140, lambda s: (s.fill(petal(70, 118, 62, 16, -30), "#7fbf8a"), s.fill(petal(70, 118, 62, 16, 210), "#7fbf8a"), s.fill(svg("M 70 16 C 108 48 104 104 70 114 C 36 104 32 48 70 16 Z"), "#c9d6f2", "#a9b9e6"), s.fill(svg("M 70 40 C 90 62 88 100 70 114 C 52 100 50 62 70 40 Z"), "#e6ecfb")))
    add("part/open", 140, 140, lambda s: ([s.fill(petal(70, 74, 58, 19, a), "#fff0f6" if k % 2 else "#ffc4dc") for k, a in enumerate(range(0, 360, 45))], s.fill(disc(70, 74, 16), "#ffd34d")))
    add("part/slide", 120, 120, lambda s: [s.fill(svg(f"M {14+d} 26 L {52+d} 60 L {14+d} 94 L {36+d} 94 L {76+d} 60 L {36+d} 26 Z"), "#fff6e2") for d in (0, 34)])
    add("part/float", 170, 80, lambda s: s.fill(svg("M 4 40 Q 24 10 45 40 Q 65 66 86 40 Q 106 10 126 40 Q 146 66 166 40 L 166 74 L 4 74 Z"), "#3aa7d8", "#1f7cc0"))
    add("part/heart", 96, 96, lambda s: (s.fill(petal(16, 82, 88, 26, -46), "#ff6a5a", "#ffb04d"), s.line(svg("M 12 86 L 66 30"), 3.4), s.line(svg("M 38 60 L 30 42")), s.line(svg("M 50 48 L 70 50"))))
    add("part/noheart", 96, 96, lambda s: (s.fill(petal(16, 82, 88, 26, -46), "#c9b49a"), s.line(svg("M 12 86 L 66 30"), 3.4)), bare=True)
    add("part/note", 72, 90, lambda s: (s.fill(oval(24, 70, 17, 13, -18), "#ffd34d", gold=True), s.fill(svg("M 34 66 L 34 10 Q 60 18 60 44 Q 52 30 42 32 L 42 68 Z"), "#ffd34d", gold=True)))
    add("part/drop", 40, 40, lambda s: s.fill(disc(20, 20, 13), "#ffffff"))
    add("part/chip", 48, 48, lambda s: s.fill(svg("M 8 14 L 34 6 L 42 30 L 18 42 Z"), "#f3e7cc"))
    add("part/leaf", 48, 48, lambda s: s.fill(petal(8, 40, 46, 13, -45), "#ffd34d", gold=True))
    add("part/star", 100, 100, lambda s: (s.fill(star(50, 53, 45, 5, .52), "#ffd34d", "#f2a92e", gold=True)))
    add("part/nostar", 100, 100, lambda s: (s.fill(star(50, 53, 45, 5, .52), "#cbb79a")), bare=True)
    # The gold line that tiles are tapped on: a twisted cord of gold, repeated across.
    def cord(s): s.fill(box(-10, 8, 340, 26), "#ffd34d", gold=True); [s.fill(svg(f"M {x} 8 L {x+20} 8 L {x+4} 34 L {x-16} 34 Z"), "#ff9f3a", width=3) for x in range(0, 341, 40)]
    add("part/cord", 320, 42, cord)
    add("part/perch", 420, 60, lambda s: (s.fill(box(6, 22, 408, 20, 10), "#9a5a34", "#7a4226"), s.fill(disc(22, 32, 17), GOLD, gold=True), s.fill(disc(398, 32, 17), GOLD, gold=True)))
    # One square of the plain wall behind the tiles: cream glaze with a faint pattern.
    def plain(s): s.fill(box(-20, -20, 240, 240), "#fbf3df", edge=False); [s.fill(within(disc(x, y, 34), box(-20, -20, 240, 240)), "#e4ecea", width=2) for x in (0, 200) for y in (0, 200)]; s.fill(star(100, 100, 26, 4, .42, 0), "#e4ecea", width=2)
    s = Slab(200, 200, 1, 4); plain(s); out.append(("part/wall", s.finish(line="#efe3c8", grid=200, gloss=.7)))
    return out

def every():
    out = parts()
    for name, (a, b, _) in GLAZES.items():
        out += [(f"tile/{name}-off", plate(a)), (f"tile/{name}-on", plate(b, edge="#ffffff"))]
        out += [(f"tile/{name}-{i}{'-on' if lit else ''}", motif(name, i, lit)) for i in range(4) for lit in (False, True)]
    out.append(("tile/gold", plate("#f6b92e", gold=True))); out.append(("tile/bud", plate("#dfe6f5", edge="#ffffff"))); out.append(("tile/cat", plate("#f7dfb4", edge="#ffffff")))
    return out
