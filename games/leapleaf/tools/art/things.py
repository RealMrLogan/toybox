"""Cuts Tuck, the Drawer Gang, the ledges and what's to be picked up. Writes app/src/main/assets/art."""
import math, random, sys
from paper import *

DAY, NIGHT, BOTH = 0xFF7A4D, 0x4A4FC4, 0xFFF3DC
SIDES = {"day": DAY, "night": NIGHT, "both": BOTH}
INK, WHITE, STEEL = 0x2A1B47, 0xFFFFFF, 0xC4CEDD

# ---- Tuck

PAPERS = {
    "leaf": (0x5CC252, dots(0x8BDC6C, 21, 4)), "gingham": (0xFFF6EE, both(stripes(0xF0525F, 22, 11, 120, 0), stripes(0xF0525F, 22, 11, 120, 90))),
    "map": (0xF3E2B3, both(bits([0x9CCB86, 0x86BCD8], 14, 17, "bit", 5), stripes(0xD9705A, 60, 3, 220, 28), stripes(0xC9A86A, 30, 1.5, 160, 90))), "candy": (0xFFD1E3, stripes(0xFF6FA5, 24, 12, 255, 35)),
    "comic": (0xFFE14A, dots(0xF2553D, 12, 3.4)), "waves": (0x3AB5C9, stripes(0xD8F6F2, 17, 4, 255, 90)), "music": (0xFFFBEF, both(stripes(0x5A4A6E, 9, 1.3, 200, 90), bits([0x2A1B47], 12, 6, "bit", 3))),
    "blossom": (0xF7B7CB, bits([0xFFFFFF, 0xE8557F], 24, 9, "flower", 8)), "galaxy": (0x4B2A86, bits([0xFFE58A, 0xFFFFFF, 0x7FD8FF, 0xFF8FD0], 34, 6, "star", 2)), "gold": (0xF2BC3C, stripes(0xFFE48C, 26, 9, 230, 30)),
    "patchwork": (0xE9794A, None), "rainbow": (0xFF6B6B, None),
}
def patches(c, b):
    q = random.Random(6); s = 24; cols = [0xE9794A, 0x4FA9C9, 0xF4C24B, 0x7CBF67, 0xD66CA0, 0xF6EAD2]
    for i in range(9):
        for j in range(9): x, y = b.left() + i * s, b.top() + j * s; c.drawRect(skia.Rect(x, y, x + s, y + s), skia.Paint(Color=rgb(q.choice(cols)))); c.drawRect(skia.Rect(x + 2.5, y + 2.5, x + s - 2.5, y + s - 2.5), skia.Paint(Color=rgb(0xFFFFFF, 170), Style=skia.Paint.kStroke_Style, StrokeWidth=1.2, AntiAlias=True, PathEffect=skia.DashPathEffect.Make([4, 3], 0)))
def bands(c, b):
    for i, k in enumerate((0xF2545B, 0xFF9A3D, 0xFFD84A, 0x62C45B, 0x3FA7E0, 0x8A5FD3)): c.drawRect(skia.Rect(b.left(), b.top() + b.height() * i / 6, b.right(), b.top() + b.height() * (i + 1) / 6 + 1), skia.Paint(Color=rgb(k)))
PAPERS["patchwork"] = (0xE9794A, patches); PAPERS["rainbow"] = (0xFF6B6B, bands)

def tuck(name, pose, night):
    """Two units wide and two high, feet at 1.78. Poses: up (stretched), down (gathered)."""
    colour, print_ = PAPERS[name]
    if night: # his back: the same paper by moonlight, with stars
        base = print_; colour = mix(colour, 0x1E2468, .66)
        def print_(c, b, base=base):
            if base: base(c, b)
            c.drawRect(b, skia.Paint(Color=rgb(0x1E2468, 150))); bits([0xFFF2A8, 0xFFFFFF], 13, 5, "star", 4)(c, b)
    belly = mix(0xFFF4D2, 0x8F9BE8, .75) if night else 0xFFF4D2; foot = dark(colour, .12)
    def draw(s): figure(s, colour, print_, belly, foot, pose == "up", night)
    return backed(draw, 2 * U, "both", 4)

def figure(s, colour, print_, belly, foot, up, night):
    x = U; hy = 62 if up else 78
    for q in (-1, 1): # legs, behind
        if up: s.cut(limb([(x + q * 22, 118), (x + q * 30, 140), (x + q * 25, 160)], 17, 12), foot, .7); s.cut(curve([(x + q * 16, 158), (x + q * 46, 160), (x + q * 50, 170), (x + q * 34, 169), (x + q * 25, 174), (x + q * 14, 169)], 7), foot, .7)
        else: s.cut(curve([(x + q * 16, 126), (x + q * 40, 112), (x + q * 57, 128), (x + q * 48, 152), (x + q * 26, 154)], 8), foot, .7, print_); s.cut(curve([(x + q * 14, 158), (x + q * 50, 156), (x + q * 60, 166), (x + q * 42, 168), (x + q * 30, 172), (x + q * 12, 168)], 7), foot, .7)
    s.cut(curve([(x - 32, hy + 22), (x + 32, hy + 22), (x + 37, hy + 60), (x + 22, hy + 82 - (0 if up else 4)), (x - 22, hy + 82 - (0 if up else 4)), (x - 37, hy + 60)], 9), colour, .8, print_)
    s.cut(ring(x, hy + 54, 22, 24), belly, .4)
    for q in (-1, 1): # arms
        s.cut(limb([(x + q * 31, hy + 36), (x + q * 52, hy + 26), (x + q * 62, hy + 2)] if up else [(x + q * 31, hy + 36), (x + q * 47, hy + 50), (x + q * 41, hy + 68)], 14, 10), foot, .7)
        hx, hyy = (x + q * 63, hy - 3) if up else (x + q * 40, hy + 71)
        s.cut(star(hx, hyy, 11, .62, 4, .4 * q), foot, .5)
    for q in (-1, 1): s.cut(ring(x + q * 27, hy - 27, 21, 21), colour, .8, print_)
    s.cut(curve([(x - 52, hy + 4), (x - 38, hy - 22), (x, hy - 27), (x + 38, hy - 22), (x + 52, hy + 4), (x + 36, hy + 28), (x, hy + 34), (x - 36, hy + 28)], 9), colour, .9, print_)
    for q in (-1, 1): # looking a little to the right
        s.cut(ring(x + q * 27, hy - 27, 15, 15.5, 14), 0xFFFFFF if not night else 0xFFF6CF, .4); s.ink(ring(x + q * 27 + 3.5, hy - 25 + (-4 if up else 3), 8, 9, 12), INK); s.ink(ring(x + q * 27 + 6.5, hy - 29 + (-4 if up else 3), 2.8, n=8), WHITE)
        s.ink(ring(x + q * 38 + 1, hy + 9, 7.5, 5.5, 10), 0xFF7E8E if not night else 0xC77BD8, 190)
    if up: s.cut(curve([(x - 15, hy + 7), (x + 19, hy + 7), (x + 14, hy + 21), (x + 2, hy + 26), (x - 10, hy + 21)], 6), 0x7A1F3D, 0, edge=0); s.ink(ring(x + 3, hy + 20, 7.5, 4.5, 9), 0xFF8296)
    else: s.line([(x - 16, hy + 10), (x - 8, hy + 16), (x + 2, hy + 18), (x + 12, hy + 16), (x + 20, hy + 10)], 0xF7C6D8 if night else INK, 3.6)

# ---- Ledges

GROUND = {"meadow": 0x7CC65A, "sea": 0xF2D9A6, "wood": 0xB9764A, "town": 0xC7625A, "peak": 0xEAF6FF, "clouds": 0xFFFFFF}
def frill(x0, x1, y, step, r, up=True, seed=1):
    q = random.Random(seed); n = max(2, round((x1 - x0) / step)); out = []
    for i in range(n): a = x0 + (x1 - x0) * i / n; b = x0 + (x1 - x0) * (i + 1) / n; k = r * (.8 + .4 * q.random()); out += [(a, y), ((a * 3 + b) / 4, y - k * .8), ((a + b) / 2, y - k), ((a + 3 * b) / 4, y - k * .8)]
    return out + [(x1, y)]
def ledge(kind, w):
    """[w] units wide, with half a unit of room all round but the top. The top edge is 0.3 down."""
    W, H = (w + .5) * U, 1.25 * U; s = Sheet(W, H); a, b, t = .25 * U, (w + .25) * U, .3 * U; q = random.Random(int(w * 10))
    if kind in ("day", "night"):
        day = kind == "day"; c = DAY if day else NIGHT; lip = 0xFFC94D if day else 0x8FB4FF
        s.cut([(a + 5, t + 12)] + [(b - 5, t + 12)] + [p for i in range(8) for p in ((b - 5 - (b - a - 10) * (i + .5) / 8, t + 50 + (8 if day else 0)), (b - 5 - (b - a - 10) * (i + 1) / 8, t + (36 if day else 50)))], dark(c, .22), 1)
        s.cut(box(a, t, b, t + 32, 15 if day else 7), c, .9, dots(light(c, .35), 19, 4.5) if day else stripes(light(c, .28), 17, 6, 255, 32))
        s.cut(box(a + 2, t - 2, b - 2, t + 8, 5), lip, .4)
        x, y = (a + b) / 2, t + 26 # a sun or a moon, so that nobody needs the colour
        if day: s.cut(star(x, y, 21, .66, 9), 0xFFD84D, .8); s.cut(ring(x, y, 11), 0xFFF1A8, .3)
        else: s.cut([(x + 18 * math.cos(math.radians(v)), y + 18 * math.sin(math.radians(v))) for v in range(-60, 241, 20)][::1] + [(x + 7 + 13.5 * math.cos(math.radians(v)), y - 4 + 13.5 * math.sin(math.radians(v))) for v in range(215, -76, -20)], 0xFFF3C4, .8)
    elif kind == "finish":
        s.cut(box(a + 20, t + 10, b - 20, t + 60, 4), 0xB8862B, 1); s.cut(box(a, t, b, t + 34, 10), 0xFFCB45, 1, stripes(0xFFE58E, 40, 18, 255, 30))
        for i in range(9): x = a + 26 + (b - a - 52) * i / 8; s.cut([(x - 20, t + 30), (x + 20, t + 30), (x, t + 66)], [0xF2545B, 0x4FA9E0, 0x62C45B, 0xFFFFFF, 0x8A5FD3][i % 5], .7)
        s.cut(star((a + b) / 2, t + 14, 26, .5), 0xFFFFFF, .9)
    else:
        c = GROUND[kind]
        if kind == "meadow":
            s.cut(curve([(a + 6, t + 8), (b - 6, t + 8), (b - 16, t + 40), ((a + b) / 2 + 14, t + 54), (a + 18, t + 42)], 13), 0xA8693F, 1, dots(0x8A5230, 24, 4)); s.cut(frill(a, b, t + 9, 17, 11) + [(b - 3, t + 24)] + [p for i in range(int(w * 5)) for p in ((b - 6 - (b - a - 12) * (i + .5) / int(w * 5), t + 33), (b - 6 - (b - a - 12) * (i + 1) / int(w * 5), t + 22))], c, .9)
            for _ in range(int(w * 1.5)): x = q.uniform(a + 14, b - 14); k = q.choice([0xFFFFFF, 0xFFD54A, 0xFF8FB8]); s.cut(star(x, t + 9, 9, .6), k, .5); s.ink(ring(x, t + 9, 3, n=7), 0xF29A2E)
        elif kind == "sea":
            s.cut(curve([(a + 4, t + 6), (b - 4, t + 6), (b - 10, t + 34), ((a + b) / 2, t + 52), (a + 12, t + 36)], 13), 0xE58F7B, 1, dots(0xF7B7A3, 20, 4)); s.cut(box(a, t, b, t + 22, 11), c, .8, dots(0xDDBB7D, 13, 1.8))
            x = q.uniform(a + 24, b - 24); s.cut(star(x, t + 12, 13, .5, 5, .3), 0xF76C5E, .6)
        elif kind == "wood":
            s.cut(box(a, t + 1, b, t + 34, 12), c, 1, stripes(0x9C5E37, 11, 3, 200, 90)); s.cut(ring(b - 12, t + 17, 11, 15), 0xF1D0A0, .5); s.ink(ring(b - 12, t + 17, 5, 7), 0xC99460)
            for i in range(int(w * 2.4)): x = q.uniform(a + 6, b - 30); s.cut(turned([(x - 13, t), (x, t - 8), (x + 13, t), (x, t + 8)], x, t, q.uniform(-.5, .5)), q.choice([0xF08A2C, 0xE2503A, 0xF7C23D]), .5)
        elif kind == "town":
            s.cut(box(a + 10, t + 14, b - 10, t + 50, 3), 0x7C5A86, 1); n = max(2, int(w * 1.6))
            for i in range(n): x = a + 22 + (b - a - 44) * (i + .5) / n; s.cut(box(x - 9, t + 26, x + 9, t + 43, 3), 0xFFE08A, .3)
            n = int(w * 4.5); r = (b - a) / n / 2; s.cut([(a, t), (b, t)] + [p for i in range(n) for p in ((b - i * 2 * r, t + 16), (b - (i * 2 + .4) * r, t + 23), (b - (i * 2 + 1) * r, t + 26), (b - (i * 2 + 1.6) * r, t + 23))] + [(a, t + 16)], c, .9, stripes(0xDE8276, 14, 5, 255, 90))
        elif kind == "peak":
            s.cut([(a + 8, t + 8), (b - 8, t + 8)] + [p for i in range(6) for p in ((b - 10 - (b - a - 20) * (i + .5) / 6, t + 34 + 20 * q.random()), (b - 10 - (b - a - 20) * (i + 1) / 6, t + 26))], 0x9CCBEE, 1); s.cut(frill(a, b, t + 7, 34, 9, seed=3) + [(b - 2, t + 20)] + [((b * (5 - i) + a * i) / 5 , t + (28 if i % 2 else 21)) for i in range(1, 5)] + [(a + 2, t + 20)], c, .9)
        else:
            s.cut(curve([(a + 2, t + 18), (a + 14, t + 4), ((a + b) / 2, t + 1), (b - 14, t + 4), (b - 2, t + 18), (b - 22, t + 40), ((a + b) / 2, t + 36), (a + 22, t + 42)], 11), 0xBFD3F5, 1); s.cut(curve([(a + 2, t + 12), (a + 16, t + 1), ((a + b) / 2, t), (b - 16, t + 1), (b - 2, t + 12), (b - 30, t + 27), ((a + b) / 2, t + 20), (a + 26, t + 28)], 11), c, .7)
    return s
def flat(kind, w):
    """Folded away: only its outline is left on the page."""
    W, H = (w + .5) * U, 1.25 * U; s = Sheet(W, H); a, b, t = .25 * U, (w + .25) * U, .3 * U; c = DAY if kind == "day" else NIGHT
    r = path(box(a + 3, t + 3, b - 3, t + 30, 14 if kind == "day" else 6)); s.c.drawPath(r, skia.Paint(AntiAlias=True, Color=rgb(light(c, .2), 60)))
    for k, wd in ((0xFFFFFF, 6.5), (c, 3.6)): s.c.drawPath(r, skia.Paint(AntiAlias=True, Color=rgb(k, 235), Style=skia.Paint.kStroke_Style, StrokeWidth=wd, StrokeCap=skia.Paint.kRound_Cap, PathEffect=skia.DashPathEffect.Make([13, 10], 0)))
    x, y = (a + b) / 2, t + 16
    s.ink(star(x, y, 13, .62, 8) if kind == "day" else [(x + 12 * math.cos(math.radians(v)), y + 12 * math.sin(math.radians(v))) for v in range(-60, 241, 20)] + [(x + 5 + 9 * math.cos(math.radians(v)), y - 3 + 9 * math.sin(math.radians(v))) for v in range(215, -76, -20)], c, 235)
    return s

def badge(kind):
    s = Sheet(.8 * U, .8 * U); m = .4 * U; s.cut(ring(m, m - 2, 26, n=16), 0xFFFFFF, .8); k = 0x5A4A7A
    if kind == "swing":
        for q in (-1, 1): s.ink([(m + q * 4, m - 12), (m + q * 19, m - 2), (m + q * 4, m + 8)], k)
    if kind == "lift":
        for q in (-1, 1): s.ink([(m - 10, m - 2 + q * 4), (m, m - 2 + q * 19), (m + 10, m - 2 + q * 4)], k)
    if kind == "tear": s.line([(m - 16, m - 2), (m - 8, m - 9), (m - 2, m + 4), (m + 6, m - 8), (m + 16, m - 1)], 0xE2503A, 5)
    if kind == "shutter": s.line([(m, m - 14), (m, m - 2), (m + 9, m + 4)], k, 5)
    return s
def spring():
    s = Sheet(1.2 * U, 1.1 * U)
    for i in range(5): y = 14 + i * 16; s.cut([(16, y), (.6 * U, y + 8), (1.2 * U - 16, y), (1.2 * U - 16, y + 9), (.6 * U, y + 17), (16, y + 9)], [0xF2545B, 0xFFD84D][i % 2], .7)
    return s

# ---- The Drawer Gang. A backing in the colour of its side goes round each.

def eyes(s, x, y, gap=11, r=8, cross=True, look=(2, 1)):
    for q in (-1, 1):
        s.cut(ring(x + q * gap, y, r, n=11), WHITE, .3); s.ink(ring(x + q * gap + look[0], y + look[1], r * .5, n=9), INK)
        if cross: s.line([(x + q * (gap + r * .9), y - r * 1.25), (x + q * (gap - r * .7), y - r * .55)], INK, r * .42)
def backed(draw, size, side, grow=7):
    """Draws a thing, then the same outline a little bigger behind it in the colour of its side."""
    s = Sheet(size, size); draw(s); im = s.image(); out = Sheet(size, size); c = SIDES[side]
    f = skia.ImageFilters.Dilate(grow, grow); tint = skia.ImageFilters.ColorFilter(skia.ColorFilters.Blend(rgb(c), skia.BlendMode.kSrcIn), f)
    out.c.saveLayer(None, skia.Paint(ImageFilter=skia.ImageFilters.DropShadow(1.5, 4, 3, 3, skia.Color(24, 12, 48, 110)))); t = Sheet(size, size); t.c.drawImage(im, 0, 0, skia.SamplingOptions(), skia.Paint(ImageFilter=tint)); a = t.image().toarray(colorType=skia.kRGBA_8888_ColorType)
    k = a[..., 3] > 150; a[..., 3] = np.where(k, 255, 0); a[..., :3] = [c >> 16 & 255, c >> 8 & 255, c & 255]; big = skia.Image.fromarray(a.copy(), colorType=skia.kRGBA_8888_ColorType)
    out.c.drawImage(big, 0, 0, skia.SamplingOptions(), skia.Paint(ImageFilter=skia.ImageFilters.Blur(.7, .7))); out.c.restore()
    out.c.drawImage(im, 0, 0); return out

def clip(f):
    def d(s):
        x, y = .75 * U, .8 * U; h = 14 * f # an inchworm: flat, then humped
        wire = lambda p, c, w: s.line([(a + 0, b) for a, b in p], c, w)
        body = [(x - 40, y + 26), (x - 40, y + 4 - h), (x - 28, y - 10 - h), (x + 22, y - 10 - h), (x + 36, y + 2 - h), (x + 36, y + 14), (x + 26, y + 24), (x - 20, y + 24), (x - 28, y + 14), (x - 20, y + 5), (x + 18, y + 5)]
        q = curve(body, 6)[:-14]; wire([(a + 1, b + 3) for a, b in q], 0x1F5E93, 11); wire(q, 0x4FA6E8, 10); wire([(a - 1, b - 2) for a, b in q], 0xBFE3FF, 3)
        s.cut(ring(x + 32, y - 6 - h, 17, 16), 0x4FA6E8, .6); eyes(s, x + 34, y - 8 - h, 8, 7)
    return d
def tack(f):
    def d(s):
        x, y = .75 * U, .75 * U; s.cut([(x - 6, y + 6), (x + 6, y + 6), (x + 1, y - 40), (x - 1, y - 40)], STEEL, .5); s.cut(curve([(x - 15, y + 2), (x + 15, y + 2), (x + 19, y + 20), (x - 19, y + 20)], 7), 0xF2545B, .7); s.cut(box(x - 30, y + 17, x + 30, y + 32, 7), 0xD63A48, .7); eyes(s, x, y + 14, 8, 6.5)
    return d
def snip(f):
    def d(s):
        x, y = .8 * U, .75 * U; a = .5 if f == 0 else .16
        for q in (-1, 1): s.cut(turned([(x - 4, y - 5), (x + 52, y - 3), (x + 58, y + 1), (x + 50, y + 5), (x - 4, y + 6)], x, y, q * a), STEEL, .6)
        for q in (-1, 1): p = turned(ring(x - 30, y, 17, 14), x, y, q * (a + .28)); h = turned(ring(x - 30, y, 8, 6), x, y, q * (a + .28)); s.cut([p, h], 0xF29A2E if q < 0 else 0xE57A1C, .7)
        s.cut(ring(x - 1, y - 2, 15), 0xF7B23B, .7); eyes(s, x + 1, y - 4, 7, 6.5)
    return d
def blot(f):
    def d(s):
        x, y = .75 * U, .72 * U; k = 4 if f else 0; s.cut(curve([(x, y - 50 - k), (x + 12, y - 22), (x + 31, y + 2), (x + 28, y + 26), (x, y + 38 - k), (x - 28, y + 26), (x - 31, y + 2), (x - 12, y - 22)], 8), 0x2D2350, .7); s.cut(curve([(x - 17, y - 2), (x - 11, y - 14), (x - 7, y - 4), (x - 14, y + 8)], 6), 0x7C6BC4, 0, edge=0); eyes(s, x + 1, y + 8, 11, 9)
        s.line([(x - 8, y + 26), (x, y + 22), (x + 9, y + 26)], 0xF7C6D8, 3.5)
    return d
def punch(f):
    def d(s):
        x, y = .8 * U, .8 * U; o = 20 if f else 8 # the jaw
        s.cut(box(x - 38, y + 18, x + 38, y + 33, 5), 0x3C3558, .7); s.cut(box(x - 26, y + 18 - o * .5, x - 12, y + 20, 0), STEEL, .4); s.cut(box(x + 12, y + 18 - o * .5, x + 26, y + 20, 0), STEEL, .4)
        s.cut(curve([(x - 40, y + 12 - o * .5), (x - 34, y - 20 - o * .5), (x, y - 36 - o * .5), (x + 34, y - 20 - o * .5), (x + 40, y + 12 - o * .5)], 9), 0x9A5BD0, .8); eyes(s, x, y - 11 - o * .5, 13, 10)
    return d
def rubber(f):
    def d(s):
        x, y = .8 * U, .75 * U; s.cut(box(x - 46, y - 24, x + 46, y + 26, 9), 0xFF9DB8, .8); s.cut(box(x + 4, y - 24, x + 46, y + 26, 9), 0x5B8FE0, .5); s.cut(box(x - 8, y - 26, x + 12, y + 28, 2), 0xFFFDF4, .5); eyes(s, x - 24, y - 4, 10, 8, False)
        s.line([(x - 34, y + 11), (x - 24, y + 16), (x - 14, y + 11)], INK, 3.4)
    return d
FOES = {"clip": clip, "tack": tack, "snip": snip, "blot": blot, "punch": punch, "rubber": rubber}

# ---- Bosses: 3.6 units square, middle at the middle

def stapler(s, hurt):
    x, y = 173, 178; o = 26 if hurt else 0
    s.cut(box(x - 112, y + 62, x + 112, y + 88, 10), 0x43405E, 1.4); s.cut(box(x - 98, y + 38, x + 100, y + 62, 4), STEEL, 1)
    s.cut(curve([(x - 116, y + 40 - o), (x - 112, y - 20 - o), (x - 60, y - 70 - o), (x + 50, y - 74 - o), (x + 112, y - 36 - o), (x + 118, y + 36 - o)], 16), 0xE5484D, 1.6, stripes(0xF26A66, 40, 14, 255, 20)); s.cut(box(x - 70, y - 92 - o, x + 40, y - 68 - o, 10), 0x43405E, 1)
    s.cut(curve([(x - 26, y - 96 - o), (x - 36, y - 134 - o), (x - 16, y - 116 - o), (x - 4, y - 142 - o), (x + 8, y - 116 - o), (x + 28, y - 134 - o), (x + 18, y - 96 - o)], 60), 0xFFCB45, 1); eyes(s, x + 10, y - 22 - o, 34, 26, look=(5, 3)); s.line([(x - 26, y + 22 - o), (x + 8, y + 14 - o), (x + 44, y + 22 - o)], INK, 8)
def inkpot(s, hurt):
    x, y = 173, 185; s.cut(curve([(x - 100, y + 84), (x - 112, y + 10), (x - 66, y - 46), (x + 66, y - 46), (x + 112, y + 10), (x + 100, y + 84)], 16), 0x7FC4DE, 1.6); s.cut(curve([(x - 88, y + 76), (x - 98, y + 16), (x - 50, y - 8), (x, y + 4), (x + 50, y - 10), (x + 98, y + 16), (x + 88, y + 76)], 14), 0x2D2350, .6)
    s.cut(box(x - 58, y - 78, x + 58, y - 42, 8), 0x4B7C96, 1); s.cut(curve([(x - 46, y - 78), (x - 40, y - 112 - (18 if hurt else 0)), (x, y - 128 - (18 if hurt else 0)), (x + 40, y - 112 - (18 if hurt else 0)), (x + 46, y - 78)], 10), 0x2D2350, 1)
    for q in (-1, 1): s.cut(limb(curve([(x + q * 84, y + 40), (x + q * 132, y + 20), (x + q * 142, y - 30)], 9)[:22], 22, 10), 0x2D2350, 1)
    eyes(s, x, y + 22, 34, 27, look=(3, 4)); s.line([(x - 30, y + 62), (x, y + 54), (x + 30, y + 62)], 0xF7C6D8, 8)
def tape(s, hurt):
    x, y = 173, 173; s.cut([ring(x, y, 122, n=40), ring(x, y, 60, n=26)], 0xE9BE6B, 1.6, stripes(0xF6D793, 26, 10, 160, 60)); s.cut([ring(x, y, 78, n=30), ring(x, y, 60, n=26)], 0xA9784A, .8)
    s.cut(curve([(x + 64, y + 96), (x + 150, y + 92), (x + 156, y + 126), (x + 142, y + 118), (x + 128, y + 130), (x + 40, y + 122)], 60), 0xF3D08A, 1); s.cut(ring(x, y, 57, n=26), 0x5A3A57, .5)
    eyes(s, x, y - 8, 25, 21, look=(4, 3)); s.line([(x - 22, y + 28), (x, y + (36 if hurt else 20)), (x + 22, y + 28)], 0xF7C6D8, 7)
def puncher(s, hurt):
    x, y = 173, 178; o = 30 if hurt else 10; s.cut(box(x - 120, y + 56, x + 120, y + 92, 12), 0x3C3558, 1.5)
    for q in (-1, 1): s.cut(box(x + q * 62 - 20, y + 60 - o - 20, x + q * 62 + 20, y + 62, 0), STEEL, .8)
    s.cut(curve([(x - 122, y + 40 - o), (x - 106, y - 44 - o), (x - 40, y - 84 - o), (x + 40, y - 84 - o), (x + 106, y - 44 - o), (x + 122, y + 40 - o)], 17), 0x9A5BD0, 1.6, dots(0xB27BE0, 34, 8)); s.cut(curve([(x - 64, y - 74 - o), (x - 78, y - 122 - o), (x - 30, y - 104 - o), (x, y - 136 - o), (x + 30, y - 104 - o), (x + 78, y - 122 - o), (x + 64, y - 74 - o)], 12), 0xFF8FB8, 1)
    eyes(s, x, y - 14 - o, 40, 29, look=(3, 4)); s.cut(curve([(x - 24, y + 24 - o), (x, y + 17 - o), (x + 24, y + 24 - o), (x, y + 36 - o)], 7), 0xE5386B, .5)
def snipper(s, hurt):
    x, y = 173, 196; a = .55 if hurt else .26
    for q in (-1, 1): s.cut(turned([(x - 13, y - 6), (x - 15, y - 150), (x, y - 184), (x + 15, y - 150), (x + 13, y - 6)], x, y - 26, q * a), STEEL if q < 0 else 0xE3E9F2, 1.4)
    for q in (-1, 1): p = turned(ring(x, y + 70, 44, 54, 26), x, y - 26, q * (a + .42)); h = turned(ring(x, y + 72, 22, 30, 18), x, y - 26, q * (a + .42)); s.cut([p, h], 0x2FA58E if q < 0 else 0x3CC2A7, 1.4)
    s.cut(ring(x, y - 20, 62, 56, 26), 0x3CC2A7, 1.2, dots(0x66D8C2, 26, 6)); eyes(s, x, y - 30, 26, 22, look=(3, 3)); s.line([(x - 26, y + 10), (x - 12, y + 4), (x, y + 10), (x + 12, y + 4), (x + 26, y + 10)], INK, 6)
def shredder(s, hurt):
    x, y = 173, 176; s.cut(box(x - 132, y - 88, x + 132, y + 58, 22), 0x4C5470, 1.8, stripes(0x57607F, 30, 12, 255, 90)); s.cut(box(x - 112, y - 116, x + 112, y - 76, 10), 0x353B52, 1.2); s.cut(box(x - 92, y - 104, x + 92, y - 94, 4), 0x12142A, 0, edge=0)
    s.cut([(x - 96, y - 98)] + [(x + 96, y - 98), (x + 88, y - 146), (x + 40, y - 138), (x - 20, y - 150), (x - 88, y - 140)], 0xFFFDF4, .8, stripes(0xB9C6E8, 13, 2, 255, 90))
    n = 9; o = 16 if hurt else 0; s.cut([(x - 118, y + 26), (x + 118, y + 26)] + [p for i in range(n) for p in ((x + 118 - 236 * (i + .5) / n, y + 96 - o), (x + 118 - 236 * (i + 1) / n, y + 44))], 0xEEF2F8, 1.2); s.cut(box(x - 124, y + 12, x + 124, y + 38, 6), 0xE5484D, 1)
    eyes(s, x, y - 30, 50, 33, look=(3, 5))
    for i in range(3): s.cut(ring(x + 88 + i * 0, y - 56 + i * 24, 7, n=9), [0xF2545B, 0xFFD84D, 0x62C45B][i], .5)
BOSSES = {"stapler": stapler, "inkpot": inkpot, "tape": tape, "puncher": puncher, "snipper": snipper, "shredder": shredder}

def shot(kind):
    def d(s):
        x = y = .5 * U
        if kind == "stapler": s.cut([(x - 20, y + 18), (x - 20, y - 16), (x + 20, y - 16), (x + 20, y + 18), (x + 12, y + 14), (x + 12, y - 7), (x - 12, y - 7), (x - 12, y + 14)], STEEL, .5)
        if kind == "inkpot": s.cut(curve([(x, y - 24), (x + 17, y + 4), (x, y + 20), (x - 17, y + 4)], 7), 0x2D2350, .5)
        if kind == "tape": s.cut([ring(x, y, 20), ring(x, y, 9)], 0xE9BE6B, .5)
        if kind == "puncher": s.cut(ring(x, y, 18), 0xFFFDF4, .5, dots(0x9A5BD0, 11, 3))
        if kind == "snipper": s.cut([(x - 20, y + 16), (x + 2, y - 22), (x + 20, y + 16)], 0xE3E9F2, .5)
        if kind == "shredder": s.cut(curve([(x - 9, y - 22), (x + 9, y - 22), (x + 2, y - 4), (x + 12, y + 20), (x - 6, y + 22), (x - 12, y + 2)], 8), 0xFFFDF4, .5, stripes(0x8FA4D8, 9, 2, 255, 0))
    return d

# ---- To pick up

def item(kind):
    if kind.startswith("bit"): s = Sheet(.5 * U, .5 * U); m = .25 * U; i = int(kind[3:]); c = [0xF2545B, 0xFFC83D, 0x4FA9E0, 0x62C45B, 0xB06CE0, 0xFF8FB8][i]; s.cut([ring(m, m - 1, 14, n=6, turn=.3), star(m, m, 17, .5), box(m - 12, m - 13, m + 12, m + 11, 0, .3), [(m, m - 16), (m + 15, m + 11), (m - 15, m + 11)], star(m, m, 17, .62, 4), ring(m, m, 14, n=12)][i], c, .8); return s
    if kind == "sun": s = Sheet(.5 * U, .5 * U); s.cut(star(24, 23, 18, .62, 8), 0xFFB02E, .8); s.cut(ring(24, 23, 8), 0xFFF1A8, .3); return s
    if kind == "moon": s = Sheet(.5 * U, .5 * U); s.cut([(24 + 16 * math.cos(math.radians(v)), 23 + 16 * math.sin(math.radians(v))) for v in range(-60, 241, 25)] + [(30 + 12 * math.cos(math.radians(v)), 19 + 12 * math.sin(math.radians(v))) for v in range(215, -76, -25)], 0xB9C8FF, .8); return s
    if kind.startswith("scrap"):
        def d(s): m = .65 * U; s.cut(star(m, m, 44, .52), 0xFFC21F, .8, stripes(0xFFE17A, 26, 11, 255, 30)); s.cut(star(m, m, 22, .52), 0xFFF3B8, .5)
        return backed(d, 1.3 * U, kind[6:], 6)
    if kind == "plane":
        s = Sheet(2.6 * U, 1.3 * U); s.cut([(14, 62), (236, 26), (120, 92)], 0xE4EAF6, 1.2); s.cut([(236, 26), (92, 74), (104, 112), (128, 88)], 0xA9B8D8, 1); s.cut([(14, 62), (236, 26), (92, 76)], 0xFFFFFF, .8, stripes(0xF2545B, 90, 9, 255, 100)); return s
    if kind == "crane":
        s = Sheet(1.6 * U, 1.4 * U); s.cut([(16, 58), (58, 74), (48, 90)], 0xE8557F, .8); s.cut([(136, 30), (92, 76), (104, 92)], 0xF27CA0, .8); s.cut([(136, 30), (149, 42), (130, 42)], 0xD63A68, .6); s.cut([(48, 74), (108, 74), (78, 112)], 0xF27CA0, .9); s.cut([(78, 100), (40, 12), (102, 70)], 0xFFB7CC, 1, dots(0xFFFFFF, 18, 3.4)); s.cut([(78, 100), (96, 24), (106, 72)], 0xF798B6, .8); return s
    if kind == "heart" or kind == "noheart":
        s = Sheet(.9 * U, .9 * U); m = .45 * U; p = curve([(m, m - 14), (m + 16, m - 28), (m + 33, m - 12), (m + 18, m + 14), (m, m + 31), (m - 18, m + 14), (m - 33, m - 12), (m - 16, m - 28)], 7)
        if kind == "heart": s.cut(p, 0xF2405B, 1, dots(0xFF6F85, 17, 4))
        else: s.ink(p, 0x2A1B47, 90)
        return s
    if kind == "bubble":
        s = Sheet(2.2 * U, 2.2 * U); m = 1.1 * U; q = path(ring(m, m, 88, n=40)); s.c.drawPath(q, skia.Paint(AntiAlias=True, Color=rgb(0xBDF0FF, 95))); s.cut([ring(m, m, 90, n=42), ring(m, m, 80, n=40)], 0xE9FBFF, .8); s.cut(curve([(m - 58, m - 6), (m - 42, m - 48), (m - 22, m - 58), (m - 34, m - 36), (m - 46, m - 2)], 8), WHITE, .3); s.cut(ring(m + 40, m + 42, 9), WHITE, .3); return s

def flood(kind):
    """What climbs after you. Ten units wide and joined at the ends; its top is one unit down."""
    W, H = 10 * U, 3.2 * U; s = Sheet(W, H)
    def band(y, amp, n, c, spike=False, sh=1.2, print_=None, seed=0):
        q = random.Random(seed); ks = [q.uniform(.6, 1) for _ in range(n)]; p = []
        for i in range(-1, n + 1):
            x = W * i / n; w = W / n; k = amp * ks[i % n]
            p += [(x, y), (x + w / 2, y - k)] if spike else [(x, y), (x + w * .2, y - k * .8), (x + w * .5, y - k), (x + w * .8, y - k * .8)]
        s.cut(p + [(W + 60, y), (W + 60, H + 30), (-60, H + 30)], c, sh, print_)
    if kind == "tide":
        for i, c in enumerate((0x2F86B8, 0x3EA3CC, 0x62BFDC)): band(U + 10 + i * 62, 34, 9 - i, c, seed=i, print_=None if i else dots(0x3F96C6, 46, 6))
    if kind == "bramble":
        for i, c in enumerate((0x4B2A44, 0x6B3652, 0x3A5A3C)): band(U + 26 + i * 58, 62 - i * 14, 15 - i * 2, c, True, seed=i + 3)
    if kind == "ink":
        for i, c in enumerate((0x3A2D68, 0x2D2350, 0x211A3E)): band(U + 14 + i * 60, 42, 8 + i, c, seed=i + 7)
    if kind == "snow":
        for i, c in enumerate((0xBFDDF4, 0xDCEFFC, 0xFFFFFF)): band(U + 26 + i * 54, 58 - i * 8, 7 + i, c, seed=i + 11)
    if kind == "teeth":
        band(U + 60, 88, 14, 0xD5DDEA, True, seed=2); band(U + 86, 70, 13, 0xEEF2F8, True, seed=5); s.cut(box(-30, U + 78, W + 30, U + 118, 0), 0xE5484D, 1.2, stripes(0xF77B74, 60, 26, 255, 45)); s.cut(box(-30, U + 112, W + 30, H + 30, 0), 0x4C5470, 1.2, stripes(0x57607F, 40, 16, 255, 90))
    return s

def main(what):
    if "tuck" in what:
        for n in PAPERS:
            for pose in ("up", "down"):
                for night in (False, True): tuck(n, pose, night).save(f"tuck/{n}-{'night' if night else 'day'}-{pose}")
    if "ledges" in what:
        for i, w in enumerate((1.5, 2.1, 2.9)):
            for k in ("day", "night", *GROUND): ledge(k, w).save(f"ledge/{k}-{i}")
            for k in ("day", "night"): flat(k, w).save(f"ledge/{k}-flat-{i}")
        ledge("finish", 5.2).save("ledge/finish"); spring().save("ledge/spring")
        for k in ("swing", "lift", "tear", "shutter"): badge(k).save(f"ledge/badge-{k}")
    if "foes" in what:
        for n, f in FOES.items():
            for i in (0, 1):
                for side in SIDES: backed(f(i), int(1.6 * U), side).save(f"foe/{n}-{side}-{i}")
    if "bosses" in what:
        for n, f in BOSSES.items():
            for side in ("day", "night"):
                for i in (0, 1): backed(lambda s: f(s, i == 1), 346, side, 9).save(f"boss/{n}-{side}-{i}")
            for side in SIDES: backed(shot(n), U, side, 5).save(f"boss/{n}-shot-{side}")
    if "items" in what:
        for k in (*[f"bit{i}" for i in range(6)], "sun", "moon", "scrap-day", "scrap-night", "plane", "crane", "heart", "noheart", "bubble"): item(k).save(f"item/{k}")
        for k in ("tide", "bramble", "ink", "snow", "teeth"): flood(k).save(f"flood/{k}", 84)

if __name__ == "__main__": main(sys.argv[1:] or ["tuck", "ledges", "foes", "bosses", "items"])
