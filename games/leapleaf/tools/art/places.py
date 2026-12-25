"""Cuts the six chapters, each by day and by night, and what drifts past in them. Also the logo, the icon and the page's edges."""
import math, random, sys
from paper import *
import things

N = 1280  # the sides of a place. Screens show the bottom of it, from the middle

# far to near by day, then by night: the paper rings round the sky, the disc, the ground from back to front
LOOKS = {
    "meadow": ((0xFFF6D6, 0xDDF3EC, 0xBFE7EA, 0xA3D9E6, 0x8ACBE0), 0xFFD65C, (0xB9DFA4, 0x9BD08A, 0x7DBE74)),
    "sea": ((0xE9FBF4, 0xC4EFEA, 0x9FE0E2, 0x7ECFD9, 0x62BCCF), 0xFFF3B8, (0x7CC7C9, 0x5BB0BE, 0xF0D7A8)),
    "wood": ((0xFFF1CF, 0xFFDFAE, 0xF9CB92, 0xF0B57C, 0xE5A06C), 0xFFFAE0, (0xD98E5A, 0xC27549, 0xA45F40)),
    "town": ((0xFFEBDD, 0xFFD3C9, 0xF9BABB, 0xEDA3B1, 0xDE90AB), 0xFFF6C9, (0xC98BB0, 0xAE78AA, 0x90659C)),
    "peak": ((0xFFFFFF, 0xEAF3FF, 0xD2E5FA, 0xBAD5F2, 0xA3C4E8), 0xFFE9A8, (0xC2D8F0, 0xA5C3E6, 0xF6FBFF)),
    "clouds": ((0xFFFBEA, 0xFFE9E4, 0xFBD5E2, 0xEBC3E4, 0xD5B3E4), 0xFFE07A, (0xF3DDF2, 0xFAEAF6, 0xFFFFFF)),
}
NIGHTS = {
    "meadow": (0x4A6FA5, 0x20264F), "sea": (0x2F8A9E, 0x12294F), "wood": (0x7D5A8C, 0x2A1C48), "town": (0x5A5AA8, 0x1D1B4B), "peak": (0x6C93C8, 0x1C2C5E), "clouds": (0x8A74C6, 0x2A2160),
}

def place(name, night):
    s = Sheet(N, N, 1.6); sky, disc, land = LOOKS[name]; q = random.Random(name)
    if night: a, b = NIGHTS[name]; sky = [mix(a, b, i / 4 * .85) for i in range(5)]; disc = 0xFFF6D0; land = [mix(b, [a, a, a][i], .34 - .15 * i) for i in range(3)]
    s.c.clear(rgb(sky[0])); cx, cy = N * .5, N * .60
    s.cut(ring(cx, cy, 150, n=44), disc, 1.6)
    if night: # a moon with a few holes punched
        for x, y, r in ((-50, -40, 26), (40, 30, 34), (-20, 62, 16), (62, -50, 13)): s.cut(ring(cx + x, cy + y, r), dark(disc, .1), 0, edge=.6)
    else: [s.ink(ring(cx, cy, 120 - 40 * i, n=30), light(disc, .3 + .2 * i)) for i in range(2)]
    for i in range(1, 5): # window after window
        r = 210 + i * 118; pts = []
        for k in range(15): a = 2 * math.pi * k / 15; m = 1 + .13 * math.sin(3 * a + i) + .09 * q.uniform(-1, 1); pts.append((cx + r * m * math.cos(a), cy + r * 1.05 * m * math.sin(a)))
        s.cut([[(-60, -60), (N + 60, -60), (N + 60, N + 60), (-60, N + 60)], curve(pts, 26)], sky[i], 2.0, None, .8)
        if night:
            for _ in range(9): a = q.uniform(math.pi, 2 * math.pi); s.ink(star(cx + (r + 70) * math.cos(a), cy + (r + 70) * math.sin(a) * 1.05, q.uniform(4, 9), .45), 0xFFF3C4, 190)
    far, mid, near = land; glow = 0xFFD977 if night else None
    def hills(y, amp, n, c, seed, spike=False, print_=None):
        z = random.Random(seed); pts = [(-80, N + 60), (-80, y)]
        for i in range(n + 1): pts.append((-60 + (N + 120) * i / n, y - amp * (1 if i % 2 else .1) * z.uniform(.6, 1)))
        pts += [(N + 80, y), (N + 80, N + 60)]; s.cut(pts if spike else [pts[0]] + curve(pts[1:-1] + [(N + 400, N + 400), (-400, N + 400)], 24)[: -8] + [pts[-1]], c, 1.8, print_, .8)
    if name == "meadow":
        hills(N - 300, 120, 6, far, 1); [tree(s, x, N - 270 + d, k, mix(mid, far, .4), night) for x, d, k in ((250, 0, .8), (1020, -20, .9), (840, 10, .6))]
        hills(N - 180, 90, 5, mid, 2, print_=dots(light(mid, .12), 44, 6)); house(s, 380, N - 180, .9, mid, glow); [tree(s, x, N - 140, k, near, night) for x, k in ((130, 1.2), (560, .9), (1150, 1.3), (930, .8))]
        hills(N - 60, 70, 7, near, 3); [flower(s, 60 + i * 105 + q.uniform(-20, 20), N - 50, q.uniform(.8, 1.2), near, night, q) for i in range(12)]
    if name == "sea":
        hills(N - 280, 70, 8, far, 1); [reef(s, x, N - 240, k, mix(far, mid, .5), q) for x, k in ((180, 1), (620, .8), (1080, 1.1))]
        hills(N - 170, 80, 7, mid, 2); [reef(s, x, N - 120, k, c, q) for x, k, c in ((90, 1.3, mix(0xF28C7A, mid, .5 if night else .15)), (420, 1, mix(0xF7B65C, mid, .5 if night else .2)), (860, 1.1, mix(0xE77BA0, mid, .5 if night else .2)), (1190, 1.4, mix(0xF28C7A, mid, .5 if night else .15)))]
        hills(N - 50, 40, 6, near if night else 0xF0D7A8, 3, print_=dots(mix(near, 0xC9A86A, .3), 26, 3))
    if name == "wood":
        for i, (c, y) in enumerate(((far, 300), (mid, 190), (near, 70))):
            hills(N - y, 60, 6 - i, c, i + 1)
            for k in range(7 - i): x = (k + .5) * N / (7 - i) + q.uniform(-50, 50); fir(s, x, N - y + 30, (.9 + .35 * i) * q.uniform(.8, 1.2), dark(c, .06) if i else c, night)
    if name == "town":
        for i, (c, y) in enumerate(((far, 420), (mid, 300), (near, 170))):
            x = -30
            while x < N: w = q.uniform(90, 160); h = y * q.uniform(.7, 1.15); block(s, x, w, h, c, glow or light(c, .45), q, i); x += w + q.uniform(-14, 8)
    if name == "peak":
        hills(N - 300, 330, 6, far, 4, True); peaks(s, N - 300, 330, 6, 4, light(far, .5)); hills(N - 170, 260, 5, mid, 9, True); peaks(s, N - 170, 260, 5, 9, light(mid, .55)); hills(N - 60, 70, 5, near if not night else 0x7E9BCB, 3); [fir(s, x, N - 20, k, mix(0x3E8E86, near, .3 if not night else .0) if not night else 0x2A4C7A, night, True) for x, k in ((120, 1.1), (270, .8), (1010, .9), (1180, 1.25))]
    if name == "clouds":
        castle(s, 640, N - 210, mix(0xE9A6CF, far, .35) if not night else mix(NIGHTS[name][0], NIGHTS[name][1], .3), glow or 0xFFF0A8)
        for i, c in enumerate((far, mid, near)): puff(s, N - 210 + i * 80, c if not night else mix(NIGHTS[name][0], 0xFFFFFF, .02 + .12 * i), i)
    return s

def tree(s, x, y, k, c, night): s.cut(box(x - 8 * k, y - 50 * k, x + 8 * k, y + 30), dark(mix(c, 0x8A5A3A, .6), .2), 1.2, edge=.6); s.cut(ring(x, y - 95 * k, 58 * k, 66 * k, 15, wob=.06, seed=int(x)), dark(c, .08), 1.6, dots(light(c, .12), 30 * k, 5 * k), .8)
def fir(s, x, y, k, c, night, snow=False):
    s.cut(box(x - 9 * k, y - 40 * k, x + 9 * k, y + 60), dark(c, .35), 1.2, edge=.6)
    for i in range(3): w, t = (88 - i * 20) * k, y - (30 + i * 62) * k; p = [(x - w, t), (x, t - 118 * k), (x + w, t), (x + w * .5, t - 9 * k), (x, t + 3 * k), (x - w * .5, t - 9 * k)]; s.cut(p, light(c, .05 * i), 1.5, None, .8); snow and s.cut([(x - w * .36, t - 76 * k), (x, t - 118 * k), (x + w * .36, t - 76 * k), (x + w * .12, t - 84 * k), (x - w * .1, t - 72 * k)], 0xFFFFFF if not night else 0xC9DBF5, .5, edge=.4)
def house(s, x, y, k, c, glow):
    s.cut(box(x - 60 * k, y - 70 * k, x + 60 * k, y + 30), mix(0xFFF3DC, c, .25 if not glow else .75), 1.6, edge=.8); s.cut([(x - 80 * k, y - 66 * k), (x, y - 138 * k), (x + 80 * k, y - 66 * k)], mix(0xE86A5A, c, .2 if not glow else .55), 1.4, edge=.8); s.cut(box(x - 16 * k, y - 48 * k, x + 16 * k, y - 16 * k), glow or 0x8CC8DC, .4, edge=.5)
def flower(s, x, y, k, c, night, q): s.cut(limb([(x, y + 60), (x + 4, y - 20 * k), (x, y - 60 * k)], 8, 6), dark(c, .2), .8, edge=.5); f = q.choice([0xFFFFFF, 0xFFCB45, 0xF77B8E, 0xB48AE8]); s.cut(star(x, y - 62 * k, 25 * k, .6, 6, q.random()), mix(f, c, .1 if not night else .6), 1.2, edge=.6); s.cut(ring(x, y - 62 * k, 8 * k), 0xFFB02E if not night else 0xC79A5A, .4, edge=.4)
def reef(s, x, y, k, c, q):
    for i in range(-2, 3): a = i * .33; h = (150 - abs(i) * 26) * k; s.cut(limb([(x + i * 9, y + 60), (x + i * 16 * k + math.sin(a) * h * .5, y - h * .45), (x + i * 20 * k + math.sin(a) * h, y - h)], 30 * k, 18 * k), light(c, .05 * (i % 2)), 1.3, None, .7)
def block(s, x, w, h, c, lit, q, i):
    y = N - h; top = q.choice(["flat", "gable", "step"]); s.cut([(x, N + 40), (x, y)] + {"flat": [], "gable": [(x + w / 2, y - w * .45)], "step": [(x + w * .25, y), (x + w * .25, y - 34), (x + w * .75, y - 34), (x + w * .75, y)]}[top] + [(x + w, y), (x + w, N + 40)], c, 1.8, None, .8)
    for r in range(int(h // 58)):
        for k in (.28, .72): q.random() < .62 and s.cut(box(x + w * k - 12, y + 22 + r * 58, x + w * k + 12, y + 52 + r * 58, 3), mix(lit, c, .15), .3, edge=.4)
def peaks(s, y, amp, n, seed, c):
    z = random.Random(seed)
    for i in range(n + 1):
        k = z.uniform(.6, 1); x = -60 + (N + 120) * i / n; t = y - amp * (1 if i % 2 else .1) * k
        if i % 2: d = (N + 120) / n * .3; e = amp * k * .29; s.cut([(x, t), (x + d, t + e), (x + d * .5, t + e * .8), (x + d * .2, t + e * 1.2), (x - d * .25, t + e * .8), (x - d * .6, t + e * 1.15), (x - d, t + e)], c, .8, edge=.6)
def castle(s, x, y, c, lit):
    for dx, w, h, r in ((-150, 70, 210, 1), (150, 70, 230, 1), (-70, 90, 300, 1), (75, 80, 270, 1), (0, 130, 210, 0)):
        s.cut(box(x + dx - w / 2, y - h, x + dx + w / 2, y + 120), light(c, .12 if dx else .2), 1.7, None, .8)
        if r: s.cut([(x + dx - w * .66, y - h + 4), (x + dx, y - h - w * 1.35), (x + dx + w * .66, y - h + 4)], dark(c, .14), 1.4, edge=.8); s.cut(box(x + dx - 11, y - h + 32, x + dx + 11, y - h + 66, 11), lit, .4, edge=.5)
        else: s.cut(box(x - 30, y - 90, x + 30, y + 40, 30), dark(c, .25), .6, edge=.5)
def puff(s, y, c, seed):
    q = random.Random(seed + 5); pts = []; n = 8
    for i in range(-1, n + 1): x = N * i / n + q.uniform(-15, 15); k = q.uniform(46, 84); w = N / n; pts += [(x, y), (x + w * .16, y - k * .8), (x + w * .5, y - k), (x + w * .84, y - k * .8)]
    s.cut(pts + [(N + 200, y), (N + 200, N + 60), (-200, N + 60)], c, 1.8, None, .8)

# ---- What drifts past, half way between the sky and Tuck

def drift(name, i):
    s = Sheet(300, 200, 1.3); x, y = 150, 100; q = random.Random(i)
    def cloud(c): s.cut(curve([(x - 110, y + 30), (x - 104, y - 6), (x - 62, y - 18), (x - 34, y - 52), (x + 18, y - 54), (x + 46, y - 22), (x + 94, y - 16), (x + 112, y + 28), (x, y + 38)], 13), c, 1.6)
    if name == "meadow": cloud(0xFFFFFF) if i < 2 else (s.cut([(x, y), (x - 70, y - 50), (x - 78, y + 10)], 0xFFB84D, 1), s.cut([(x, y), (x + 70, y - 50), (x + 78, y + 10)], 0xFFB84D, 1), s.cut([(x, y), (x - 46, y + 50), (x - 8, y + 34)], 0xF58A3C, 1), s.cut([(x, y), (x + 46, y + 50), (x + 8, y + 34)], 0xF58A3C, 1), s.cut(limb([(x, y - 34), (x, y + 38)], 12, 8), 0x5A3A57, .8))
    if name == "sea":
        c = [0xFFC24D, 0xF58C8C, 0x8FD5C8][i]; s.cut([(x - 60, y), (x - 112, y - 38), (x - 98, y), (x - 112, y + 38)], dark(c, .12), 1.2); s.cut(curve([(x - 72, y), (x - 20, y - 44), (x + 50, y - 34), (x + 88, y), (x + 50, y + 34), (x - 20, y + 44)], 12), c, 1.4, stripes(light(c, .3), 34, 13, 255, 0)); s.cut(ring(x + 54, y - 8, 11), 0xFFFFFF, .5); s.ink(ring(x + 57, y - 8, 5.5), 0x2A1B47)
    if name == "wood": c = [0xE2503A, 0xF08A2C, 0xF7C23D][i]; p = turned([(x, y - 72), (x + 26, y - 30), (x + 62, y - 26), (x + 40, y + 10), (x + 46, y + 44), (x, y + 32), (x - 46, y + 44), (x - 40, y + 10), (x - 62, y - 26), (x - 26, y - 30)], x, y, .4 * i - .3); s.cut(p, c, 1.4); s.line(turned([(x, y - 50), (x, y + 78)], x, y, .4 * i - .3), dark(c, .3), 5)
    if name == "town": c = [0xF2545B, 0xFFC24D, 0xEF7FB0][i]; s.cut(limb([(x, y - 90), (x, y - 50)], 4, 4), 0x5A3A57, .4, edge=0); s.cut(curve([(x - 22, y - 54), (x + 22, y - 54), (x + 58, y - 10), (x + 48, y + 34), (x + 20, y + 54), (x - 20, y + 54), (x - 48, y + 34), (x - 58, y - 10)], 11), c, 1.4, stripes(light(c, .3), 30, 10, 255, 0)); s.cut(box(x - 24, y + 48, x + 24, y + 60, 3), 0x5A3A57, .7)
    if name == "peak":
        p = [star(x, y, 62 - 8 * i, .2, 6)]; s.cut(p[0], 0xFFFFFF, 1.2); s.cut(star(x, y, 40 - 6 * i, .55, 6, math.pi / 6), 0xFFFFFF, .9); s.cut(ring(x, y, 11, n=6), 0xA9D0F2, .5)
    if name == "clouds": cloud([0xFFFFFF, 0xFFF0F7][i]) if i < 2 else (s.cut(curve([(x, y - 84), (x + 52, y - 40), (x + 30, y + 22), (x - 30, y + 22), (x - 52, y - 40)], 11), 0xF77B8E, 1.4, stripes(0xFFD977, 36, 16, 255, 0)), s.cut(box(x - 17, y + 46, x + 17, y + 72, 4), 0xB9764A, .9), s.line([(x - 26, y + 18), (x - 15, y + 48)], 0x7A5A4A, 3), s.line([(x + 26, y + 18), (x + 15, y + 48)], 0x7A5A4A, 3))
    return s

def edge(): # the side of the page: torn, with the next leaf under it. Joined top to bottom
    s = Sheet(72, 512, 1.4); q = random.Random(3); xs = [44 + q.uniform(-7, 7) for _ in range(24)]; ys = [i * 512 / 24 for i in range(-4, 29)]
    s.cut([(-60, -90), (-60, 602)] + [(xs[i % 24] + 13, ys[i + 4]) for i in range(28, -5, -1)], 0xE7D9C2, 1.4); s.cut([(-60, -90), (-60, 602)] + [(xs[(i + 7) % 24] - 4, ys[i + 4]) for i in range(28, -5, -1)], 0xFFF8EA, 1.2); return s

def word(s, text, x, y, size, fills, night=()):
    f = skia.Font(things.FACE, size); q = random.Random(5)
    for i, ch in enumerate(text):
        w = f.measureText(ch); g = f.textToGlyphs(ch)[0]; p = f.getPath(g); s.c.save(); s.c.translate(x + w / 2, y + q.uniform(-.035, .035) * size); s.c.rotate(q.uniform(-6, 6)); s.c.translate(-w / 2, 0)
        for d, blur, a in ((size * .05, size * .035, 120),): s.c.save(); s.c.translate(size * .012, d); s.c.drawPath(p, skia.Paint(AntiAlias=True, Color=skia.Color(24, 12, 48, a), Style=skia.Paint.kStrokeAndFill_Style, StrokeWidth=size * .12, StrokeJoin=skia.Paint.kMiter_Join, MaskFilter=skia.MaskFilter.MakeBlur(skia.kNormal_BlurStyle, blur))); s.c.restore()
        s.c.drawPath(p, skia.Paint(AntiAlias=True, Color=rgb(0xFFFBF0), Style=skia.Paint.kStrokeAndFill_Style, StrokeWidth=size * .12, StrokeJoin=skia.Paint.kBevel_Join)); c = fills[i % len(fills)]
        s.c.save(); s.c.translate(0, size * .016); s.c.drawPath(p, skia.Paint(AntiAlias=True, Color=rgb(dark(c, .35)))); s.c.restore(); s.c.drawPath(p, skia.Paint(AntiAlias=True, Color=rgb(c))); s.c.save(); s.c.clipPath(p, skia.ClipOp.kIntersect, True); b = p.getBounds()
        (stripes(light(c, .22), size * .1, size * .035, 255, 32) if i in night else dots(light(c, .28), size * .1, size * .022))(s.c, b); s.c.drawRect(b, skia.Paint(Shader=GRAIN.makeShader(skia.TileMode.kRepeat, skia.TileMode.kRepeat, skia.SamplingOptions()), BlendMode=skia.BlendMode.kSoftLight)); s.c.restore(); s.c.restore(); x += w * 1.03
    return x
def logo():
    s = Sheet(1000, 330, 2); word(s, "Leapleaf", 40, 250, 268, [0xF2703D, 0xF2703D, 0xF2703D, 0xF2703D, 0x4A4FC4, 0x4A4FC4, 0x4A4FC4, 0x4A4FC4], (4, 5, 6, 7)); return s

def frog(night=False): return things.tuck("leaf", "up", night)
def cover(n):
    """The icon's picture: Tuck leaps where day turns into night."""
    back = Sheet(n, n, n / 300); a, b = place("meadow", False), place("meadow", True); k = n / 760
    back.lay(a, -N * k / 2 + n / 2, -(N * .60) * k + n * .50, k); back.c.save(); back.c.clipPath(path([(n * .62, -5), (n + 5, -5), (n + 5, n + 5), (n * .38, n + 5)]), skia.ClipOp.kIntersect, True); back.lay(b, -N * k / 2 + n / 2, -(N * .60) * k + n * .50, k); back.c.restore()
    back.cut([(n * .62 - n * .012, -9), (n * .62 + n * .014, -9), (n * .38 + n * .014, n + 9), (n * .38 - n * .012, n + 9)], 0xFFFBF0, 1.2); return back
def front(n, k=.62):
    s = Sheet(n, n); big = big_tuck(); w = big.width(); s.c.save(); s.lay(big, n / 2 - w * (n * k / w) / 2, n / 2 - w * (n * k / w) * .50, n * k / w); s.c.restore(); return s
def big_tuck():
    """Tuck, five times the size, half of him by day and half by night."""
    K = 4; out = Sheet(2 * U * K, 2 * U * K); old = things.Sheet
    def make(night):
        surf = skia.Surface(int(2 * U * K), int(2 * U * K)); s = Sheet(10, 10); s.surface, s.c, s.w, s.h = surf, surf.getCanvas(), 2 * U * K, 2 * U * K; s.c.clear(0); s.c.scale(K, K)
        colour, print_ = things.PAPERS["leaf"]; belly = 0xFFF4D2
        if night:
            base = print_; colour = mix(colour, 0x1E2468, .66); belly = mix(belly, 0x8F9BE8, .75)
            def print_(c, b, base=base): base(c, b); c.drawRect(b, skia.Paint(Color=rgb(0x1E2468, 150))); bits([0xFFF2A8, 0xFFFFFF], 13, 5, "star", 4)(c, b)
        things.figure(s, colour, print_, belly, dark(colour, .12), True, night); return s.image()
    def rim(im): t = Sheet(out.w, out.h); f = skia.ImageFilters.ColorFilter(skia.ColorFilters.Blend(rgb(0xFFFBF0), skia.BlendMode.kSrcIn), skia.ImageFilters.Dilate(18, 18)); t.c.drawImage(im, 0, 0, skia.SamplingOptions(), skia.Paint(ImageFilter=skia.ImageFilters.DropShadow(6, 16, 12, 12, skia.Color(24, 12, 48, 130), f))); return t.image()
    d, m = make(False), make(True); out.c.drawImage(rim(d), 0, 0); out.c.drawImage(d, 0, 0); w = out.w
    out.c.save(); out.c.clipPath(path([(w * .56, 0), (w, 0), (w, w), (w * .44, w)]), skia.ClipOp.kIntersect, True); out.c.drawImage(m, 0, 0); out.c.restore(); return out.image()

def main(what):
    for n in LOOKS:
        if "places" in what or n in what:
            for night in (False, True): place(n, night).save(f"place/{n}-{'night' if night else 'day'}", 80)
        if "drifts" in what: [drift(n, i).save(f"drift/{n}-{i}", size=(225, 150)) for i in range(3)]
    if "sign" in what:
        from PIL import Image
        edge().save("page/edge"); logo().save("logo", 90); res = HERE / "app/src/main/res/drawable-nodpi"; n = 432
        back = cover(n).pil().convert("RGB"); back.save(res / "ic_launcher_background.webp", "WEBP", quality=90, method=6); fg = front(n, .54).pil(); fg.save(res / "ic_launcher_foreground.webp", "WEBP", quality=90, method=6)
        flat = front(n, .54); a = np.array(fg); mono = np.zeros_like(a); g = a[..., :3].mean(2); mono[..., :3] = 255; mono[..., 3] = np.where(a[..., 3] > 128, np.where(g > 60, 255, 60), 0); Image.fromarray(mono, "RGBA").resize((n, n)).save(res / "ic_launcher_monochrome.webp", "WEBP", quality=90)
        big = cover(1024).pil(); big.alpha_composite(front(1024, .84).pil()); icon = HERE / "fastlane/metadata/android/en-US/images/icon.png"; icon.parent.mkdir(parents=True, exist_ok=True); big.convert("RGB").resize((512, 512), Image.LANCZOS).save(icon, optimize=True)

if __name__ == "__main__": main(sys.argv[1:] or ["places", "drifts", "sign"])
