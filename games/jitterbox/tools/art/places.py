"""The six places, each as plates of one ink: far, mid, near and glow. They repeat after 2400, and stand on the bottom edge."""
from press import *

W = 2400; FAR, MID, NEAR = 470, 440, 400
def rnd(seed): return np.random.default_rng(seed)
def windows(x, y, w, h, nx, ny, r=None, keep=1.0, k=.55):
    cw, ch = w / nx, h / ny; return [rect(x + (i + .5 - k / 2) * cw, y + (j + .5 - k / 2) * ch, cw * k, ch * k) for i in range(nx) for j in range(ny) if r is None or r.random() < keep]
def along(r, a, b, first=0): # one thing after another, all the way round
    x = first; out = []
    while x < W - a * .6: w = r.uniform(a, b); w = W - x if W - x - w < a * .6 else w; out.append((x, w)); x += w
    return out

def city(p):
    r = rnd(3)
    for x, w in along(r, 90, 190):
        h = r.uniform(170, 400); p.far.ink(cutbox(x + 6, FAR - h, w - 12, h + 40, r, .02)); k = r.integers(4)
        if k == 0: p.far.ink(rect(x + w * .25, FAR - h - 34, w * .5, 40), rect(x + w * .4, FAR - h - 58, w * .2, 30))
        if k == 1: p.far.ink(seg(x + w / 2, FAR - h, x + w / 2, FAR - h - 64, 5))
        if k == 2: p.far.ink(poly((x + 8, FAR - h + 4), (x + w - 8, FAR - h + 4), (x + w - 8, FAR - h - 44)))
        for i in range(int(w // 26)): p.far.cut(seg(x + 24 + i * 26, FAR - h + 26, x + 24 + i * 26, FAR - 20, 4, False), a=.35)
    for x, w in along(r, 130, 240, 0):
        h = r.uniform(120, 300); y = MID - h; p.mid.ink(cutbox(x + 10, y, w - 26, h + 40, r, .015)); k = r.integers(4); nx = max(2, int(w // 40)); ny = max(3, int(h // 44))
        p.mid.cut(*(windows(x + 22, y + 20, w - 50, h - 30, nx, ny) if k < 2 else windows(x + 22, y + 20, w - 50, h - 30, nx, max(2, ny // 2), k=.72) if k == 2 else [seg(x + 28, y + 30 + i * 30, x + w - 34, y + 30 + i * 30, 9, False) for i in range(int(h // 30) - 1)]))
        if k == 1: # a water tower
            q = x + w * .5; p.mid.ink(rect(q - 24, y - 62, 48, 40), poly((q - 30, y - 60), (q + 30, y - 60), (q, y - 88)), seg(q - 18, y - 24, q - 22, y + 4, 5), seg(q + 18, y - 24, q + 22, y + 4, 5))
    for x, w in along(r, 250, 380, 0):
        h = r.uniform(120, 200); y = NEAR - h; p.near.ink(cutbox(x + 14, y, w - 60, h + 40, r, .012)); p.near.ink(rect(x + 6, y - 12, w - 44, 18)); nx = int(w // 80)
        win = windows(x + 24, y + 14, w - 80, h - 84, nx, 1, k=.62); p.near.cut(*win); p.glow.ink(*[q for q in win if r.random() < .75])
        a0 = x + 30; a1 = x + w - 66; n = 7; p.glow.ink(*[poly((a0 + (a1 - a0) * i / n, NEAR - 66), (a0 + (a1 - a0) * (i + 1) / n, NEAR - 66), (a0 - 10 + (a1 - a0 + 20) * (i + 1) / n, NEAR - 40), (a0 - 10 + (a1 - a0 + 20) * i / n, NEAR - 40)) for i in range(0, n, 2)])
        q = x + w - 14; p.near.ink(seg(q, NEAR, q, NEAR - 236, 9), rect(q - 13, NEAR - 26, 26, 30), oval(q, NEAR - 236, 9)); p.glow.ink(oval(q, NEAR - 262, 23)); p.glow.ink(oval(q, NEAR - 262, 46), a=.25)

def beach(p):
    r = rnd(8)
    for x, w, h in ((120, 560, 330), (560, 420, 220), (1150, 700, 260), (1500, 380, 400), (1950, 620, 240)):
        q = curve(x - w / 2, FAR + 10, (x - w * .22, FAR - h * .15, x - w * .22, FAR - h, x, FAR - h), (x + w * .25, FAR - h, x + w * .26, FAR - h * .2, x + w / 2, FAR + 10)); p.far.ink(q)
        for i in range(5): p.far.cut(both(line(curve(x - w * .4 + i * 30, FAR + 10, (x - w * .1 + i * 26, FAR - h * .3, x - w * .08 + i * 24, FAR - h * .9)), 5), q), a=.35)
    for i in range(6): y = MID - 120 + i * 24; p.mid.ink(*[curve(k * 200 - 20 + (i % 2) * 100, y + 14, (k * 200 + 40 + (i % 2) * 100, y - 26, k * 200 + 100 + (i % 2) * 100, y + 6), (k * 200 + 130 + (i % 2) * 100, y + 18, k * 200 + 200 + (i % 2) * 100, y + 14), (k * 200 + 200 + (i % 2) * 100, y + 26), (k * 200 - 20 + (i % 2) * 100, y + 26)) for k in range(12)])
    for x in (330, 980, 1720, 2160): # hotels with round corners
        h = r.uniform(170, 290); w = r.uniform(110, 170); y = MID - 90 - h; b = rect(x, y, w, h + 30, 34); p.mid.ink(b); p.mid.cut(*[rect(x + 12, y + 30 + i * 34, w - 24, 13, 6) for i in range(int(h // 34) - 1)])
    p.mid.ink(rect(0, MID - 100, W, 12), a=.8)
    def palm(x, h, lean, k=1.0):
        t = (x + lean, NEAR - h); q = curve(x - 14 * k, NEAR + 10, (x + lean * .2 - 8 * k, NEAR - h * .5, t[0] - 5, t[1]), (t[0] + 5, t[1]), (x + lean * .2 + 12 * k, NEAR - h * .5, x + 14 * k, NEAR + 10)); q.close(); p.near.ink(q)
        p.near.cut(*[seg(x + lean * u ** 1.6 - 9, NEAR - h * u, x + lean * u ** 1.6 + 9, NEAR - h * u - 5, 3) for u in np.arange(.1, .92, .09)], a=.6)
        for a in (-172, -140, -105, -70, -38, -6, 22, 200): c, s = math.cos(math.radians(a)), math.sin(math.radians(a)); L = 118 * k; e = (t[0] + c * L, t[1] + s * L * .72 + 34 * k); m = (t[0] + c * L * .55, t[1] + s * L * .9 - 14 * k); m2 = (t[0] + c * L * .5, t[1] + s * L * .62 + 16 * k); q = curve(*t, (*m, *e), (*m2, *t)); p.near.ink(q)
        p.glow.ink(oval(t[0] - 9, t[1] + 14, 10 * k), oval(t[0] + 10, t[1] + 16, 10 * k))
    for x, h, l, k in ((150, 300, 60, 1.05), (230, 220, -50, .85), (820, 330, -70, 1.1), (1420, 270, 70, 1), (1500, 200, 40, .8), (2050, 320, -40, 1.1)): palm(x, h, l, k)
    for x in (480, 1130, 1790, 2290): # parasols
        y = NEAR - 128; p.near.ink(seg(x, NEAR, x + 14, y - 20, 7)); q = move(pie(0, 0, 92, 180, 180), x + 14, y + 6, 8); p.near.ink(q)
        for i in range(0, 6, 2): p.glow.ink(move(curve(0, -92, (-92 + i * 30.6, -70, -92 + i * 30.6, 0), (-92 + (i + 1) * 30.6, 0), (-92 + (i + 1) * 30.6, -70, 0, -92)), x + 14, y + 6, 8))
        p.near.ink(seg(x + 70, NEAR - 6, x + 150, NEAR - 34, 12), seg(x + 60, NEAR - 6, x + 120, NEAR - 6, 10)); p.glow.ink(oval(x - 74, NEAR - 22, 20))
    p.near.ink(rect(0, NEAR - 10, W, 20))

def night(p):
    r = rnd(12)
    for x in (300, 1100, 1900): # a long bridge
        p.far.ink(cutbox(x - 46, FAR - 400, 92, 420, r, .02), rect(x - 58, FAR - 412, 116, 22)); [p.far.cut(both(rect(x + d - 13, y, 26, 96, 13), rect(0, 0, W, FAR))) for d in (-20, 20) for y in (FAR - 372, FAR - 250)]
        q = curve(x, FAR - 396, (x + 400, FAR + 40, x + 800, FAR - 396)); p.far.ink(line(q, 9))
        for i in range(1, 20): u = i / 20; y = (1 - u) ** 2 * (FAR - 396) + 2 * u * (1 - u) * (FAR + 40) + u * u * (FAR - 396); p.far.ink(seg(x + 800 * u, y, x + 800 * u, FAR - 110, 3))
    p.far.ink(rect(0, FAR - 118, W, 22)); p.far.ink(*[seg(i * 60, FAR - 98, i * 60 + 60, FAR - 74, 5) for i in range(40)], rect(0, FAR - 78, W, 7))
    for x, w in along(r, 130, 230):
        h = r.uniform(80, 210); y = MID - h; p.mid.ink(cutbox(x + 4, y, w - 6, h + 40, r, .015)); p.mid.ink(rect(x, y - 10, w, 16)); k = r.integers(3)
        win = windows(x + 14, y + 16, w - 28, h - 10, max(2, int(w // 48)), max(1, int(h // 60)), k=.46); p.mid.cut(*win)
        if k == 0: p.mid.ink(rect(x + w * .3, y - 56, 26, 52), rect(x + w * .3 - 5, y - 62, 36, 12)); [p.mid.ink(oval(x + w * .3 + 24 + i * 24, y - 84 - i * 22, 13 + i * 6), a=.45) for i in range(3)]
        if k == 1: q = x + w * .55; p.mid.ink(rect(q - 26, y - 74, 52, 48), poly((q - 32, y - 72), (q + 32, y - 72), (q, y - 104)), *[seg(q + d, y - 28, q + d * 1.2, y, 5) for d in (-20, 0, 20)])
        if k == 2: p.mid.ink(seg(x + w / 2, y, x + w / 2, y - 60, 4), *[seg(x + w / 2 - s, y - 56 + i * 12, x + w / 2 + s, y - 56 + i * 12, 4) for i, s in enumerate((26, 20, 14))])
    p.near.ink(rect(0, NEAR - 176, W, 26), rect(0, NEAR - 142, W, 8)) # the elevated line, and a train on it
    for i in range(12): x = 100 + i * 200; p.near.ink(rect(x - 13, NEAR - 150, 26, 160), poly((x - 60, NEAR - 144), (x + 60, NEAR - 144), (x + 10, NEAR - 84), (x - 10, NEAR - 84))); p.near.cut(poly((x - 34, NEAR - 134), (x - 8, NEAR - 134), (x - 8, NEAR - 106)), poly((x + 34, NEAR - 134), (x + 8, NEAR - 134), (x + 8, NEAR - 106)))
    for c in range(4):
        x = 420 + c * 292; p.near.ink(rect(x, NEAR - 290, 276, 104, 16), *[oval(x + d, NEAR - 184, 13) for d in (48, 82, 194, 228)], rect(x + 270, NEAR - 210, 30, 9)); w = [rect(x + 18 + i * 50, NEAR - 272, 38, 42, 5) for i in range(5)]; p.near.cut(*w); p.glow.ink(*w); p.glow.ink(rect(x + 6, NEAR - 216, 264, 8))
    for x in (120, 1800, 2130): p.near.ink(rect(x - 6, NEAR - 300, 11, 130)); p.near.ink(poly((x - 34, NEAR - 292), (x + 34, NEAR - 292), (x + 12, NEAR - 322), (x - 12, NEAR - 322))); p.glow.ink(oval(x, NEAR - 288, 15)); p.glow.ink(poly((x - 22, NEAR - 280), (x + 22, NEAR - 280), (x + 80, NEAR - 176), (x - 80, NEAR - 176)), a=.28)

def fair(p):
    r = rnd(15)
    for x, R in ((420, 192), (1560, 196)): # big wheels
        y = FAR - R - 40; p.far.ink(arc(x, y, R, 0, 359.9, 13), arc(x, y, R * .72, 0, 359.9, 6), oval(x, y, 24), poly((x - 14, y), (x + 14, y), (x + 96, FAR + 10), (x + 62, FAR + 10)), poly((x - 14, y), (x + 14, y), (x - 62, FAR + 10), (x - 96, FAR + 10)))
        for i in range(12): a = math.radians(i * 30 + 8); cx, cy = x + R * math.cos(a), y + R * math.sin(a); p.far.ink(seg(x, y, cx, cy, 5), pie(cx, cy + 12, 27, 0, 180), pie(cx, cy - 2, 27, 180, 180))
    for x, w, h in ((900, 330, 250), (1150, 260, 180), (2020, 360, 270), (2250, 240, 170), (60, 260, 190)): p.far.ink(poly((x - w / 2, FAR + 10), (x - w * .42, FAR - h * .5), (x, FAR - h), (x + w * .42, FAR - h * .5), (x + w / 2, FAR + 10)), seg(x, FAR - h, x, FAR - h - 40, 5), poly((x, FAR - h - 42), (x + 40, FAR - h - 30), (x, FAR - h - 16)))
    for x, w, h in ((180, 420, 300), (700, 340, 230), (1180, 460, 320), (1700, 360, 250), (2140, 400, 280)): # striped tents
        y = MID - h; e = MID - h * .52; roof = curve(x, y, (x + w * .12, e - 34, x + w / 2, e), (x - w / 2, e), (x - w * .12, e - 34, x, y)); wall = poly((x - w * .44, e), (x + w * .44, e), (x + w * .48, MID + 10), (x - w * .48, MID + 10)); p.mid.ink(roof, wall)
        for i in range(-3, 4, 2): p.mid.cut(both(poly((x, y), (x + (i - .5) * w / 7, e), (x + (i + .5) * w / 7, e)), roof), poly((x + (i - .5) * w / 7.6, e + 16), (x + (i + .5) * w / 7.6, e + 16), (x + (i + .5) * w / 7.2, MID + 10), (x + (i - .5) * w / 7.2, MID + 10)))
        p.mid.ink(*[pie(x - w / 2 + (i + .5) * w / 9, e - 1, w / 18, 0, 180) for i in range(9)], oval(x, y - 6, 11))
    for x in np.arange(0, W, 400): # flags and lamps on strings
        q = lambda u: (x + 400 * u, NEAR - 330 + 210 * u * (1 - u) * 1.6); p.near.ink(seg(x, NEAR, x, NEAR - 336, 10), oval(x, NEAR - 342, 13)); s = skia.Path(); s.moveTo(*q(0)); [s.lineTo(*q(u)) for u in np.linspace(0, 1, 20)]; p.near.ink(line(s, 4))
        for i in range(8): a, b = q((i + .15) / 8), q((i + .85) / 8); (p.glow if i % 2 else p.near).ink(poly(a, b, ((a[0] + b[0]) / 2, a[1] + 46)))
    for x in (200, 1000, 1800): # stalls
        p.near.ink(rect(x - 110, NEAR - 74, 220, 90), seg(x - 100, NEAR, x - 100, NEAR - 170, 9), seg(x + 100, NEAR, x + 100, NEAR - 170, 9), rect(x - 126, NEAR - 190, 252, 30)); p.glow.ink(*[pie(x - 126 + 21 + i * 42, NEAR - 161, 21, 0, 180) for i in range(6)], *[oval(x - 70 + i * 46, NEAR - 90, 15) for i in range(4)]); p.near.cut(*[star(x - 66 + i * 66, NEAR - 34, 20) for i in range(3)])
    for x in (600, 660, 1400, 2200, 2262): h = 100 if x % 100 else 128; p.near.ink(poly((x - 28, NEAR - h), (x + 28, NEAR - h), (x + 18, NEAR + 4), (x - 18, NEAR + 4)), oval(x, NEAR - h, 30, 8)); p.glow.ink(oval(x, NEAR - h - 2, 24, 5), *[poly((x - 22 + i * 15, NEAR - h * .72), (x - 7 + i * 15, NEAR - h * .72), (x - 14 + i * 15, NEAR - h * .5)) for i in range(3)])

def space(p):
    r = rnd(21)
    for x, y, R in ((330, 150, 96), (1420, 130, 128), (2100, 210, 60)): # ringed worlds
        p.far.ink(oval(x, y, R)); p.far.cut(*[both(rect(x - R, y - R + (i + .5) * R * .42, 2 * R, R * .10), oval(x, y, R)) for i in range(5)], a=.4); ring = skia.Path(); ring.addOval(skia.Rect.MakeLTRB(x - R * 1.7, y - R * .34, x + R * 1.7, y + R * .34)); ring = move(line(ring, R * .13), 0, 0, -16, 1, x, y); p.far.cut(move(line(ring, 7), 0, 0)); p.far.ink(ring); p.far.ink(both(oval(x, y, R), move(rect(x - R * 2, y - R * 2, R * 4, R * 2 - 1), 0, 0, -16, 1, x, y)))
    for i in range(26): x, y = r.uniform(0, W), r.uniform(20, 340); s = r.uniform(9, 26); p.far.ink(star(x, y, s, 4, .16)) if i % 3 else p.far.ink(*[seg(x - s * math.cos(a), y - s * math.sin(a), x + s * math.cos(a), y + s * math.sin(a), 2.4) for a in (0, .785, 1.571, 2.356)], *[oval(x + s * math.cos(a), y + s * math.sin(a), 3.4) for a in np.arange(0, 6.2, .785)])
    p.far.ink(curve(-10, FAR + 10, (300, FAR - 130, 620, FAR - 40), (900, FAR + 10, 1220, FAR - 70), (1600, FAR - 160, 1900, FAR - 40), (2200, FAR + 30, W + 10, FAR - 20), (W + 10, FAR + 10)))
    for x, w, h in ((220, 220, 150), (760, 280, 190), (1330, 200, 230), (1840, 300, 160), (2240, 180, 210)): # houses on stilts
        y = MID - h; p.mid.ink(oval(x, y - 26, w / 2, 40), pie(x, y - 32, w * .30, 180, 180), poly((x - 16, y), (x + 16, y), (x + 9, MID + 10), (x - 9, MID + 10)), seg(x - w * .3, y, x - w * .16, MID, 8), seg(x + w * .3, y, x + w * .16, MID, 8), seg(x, y - 32 - w * .3, x, y - 74 - w * .3, 4), oval(x, y - 80 - w * .3, 8)); p.mid.cut(*[oval(x - w * .36 + i * w * .18, y - 24, w * .045) for i in range(5)], pie(x, y - 38, w * .20, 180, 180))
    for x in (500, 1080, 1600, 2080): # atoms
        y = MID - 150; p.mid.ink(seg(x, MID, x, y, 6)); [p.mid.ink(move(line(oval(x, y, 74, 24), 5), 0, 0, a, 1, x, y)) for a in (0, 60, 120)]; p.mid.ink(oval(x, y, 14), *[oval(x + 74 * math.cos(math.radians(a)), y + 74 * math.sin(math.radians(a)), 8) for a in (0, 60, 120, 180, 240, 300)])
    p.mid.ink(rect(0, MID - 16, W, 30))
    ground = curve(-10, NEAR + 10, (-10, NEAR - 30), *[(100 + i * 200, NEAR - 60 - 30 * (i % 3 == 0), 200 + i * 200 if i < 11 else W + 10, NEAR - 30) for i in range(12)], (W + 10, NEAR + 10)); p.near.ink(ground); p.near.cut(*[oval(130 + i * 310, NEAR - 22, 40, 9) for i in range(8)], a=.55)
    for x, k in ((420, 1.15), (1260, .9), (1960, 1.3)): # rockets
        g = lambda q: move(q, x, NEAR - 40, 0, k); p.near.ink(g(curve(0, -230, (48, -160, 34, -30), (-34, -30), (-48, -160, 0, -230))), g(curve(28, -90, (74, -50, 70, 0), (30, -34))), g(curve(-28, -90, (-74, -50, -70, 0), (-30, -34))), g(rect(-6, -40, 12, 44))); p.glow.ink(g(oval(0, -140, 16)), g(rect(-33, -72, 66, 10)), g(rect(-31, -52, 62, 7))); p.glow.ink(g(poly((-20, 6), (20, 6), (0, 44))), a=.8)
    for x in (180, 860, 1620, 2260): y = NEAR - 190; p.near.ink(seg(x, NEAR - 30, x, y, 8), move(pie(0, 0, 60, 0, 180), x, y - 6, -38), seg(x, y - 6, x + 38, y - 52, 5)); p.glow.ink(oval(x + 40, y - 56, 10), *[arc(x + 40, y - 56, d, -80, 70, 5) for d in (26, 42)])
    for x in (640, 1500, 2130): p.near.ink(oval(x, NEAR - 50, 78, 34), pie(x, NEAR - 60, 46, 180, 180)); p.glow.ink(pie(x, NEAR - 62, 33, 180, 180), *[oval(x - 48 + i * 32, NEAR - 42, 7) for i in range(4)])

def hall(p):
    r = rnd(26)
    for i in range(20): # a curtain of many folds
        x = i * 120; p.far.ink(curve(x + 8, -10, (x + 112, -10), (x + 104, 200, x + 116, FAR + 10), (x + 4, FAR + 10), (x + 18, 200, x + 8, -10)), a=1 if i % 2 else .82); p.far.cut(line(curve(x + 40, -10, (x + 48, 200, x + 36, FAR + 10)), 6), line(curve(x + 78, -10, (x + 70, 200, x + 82, FAR + 10)), 4), a=.4)
    p.far.cut(rect(0, 0, W, 30)); p.far.ink(rect(0, 14, W, 15), *[oval(i * 60 + 30, 30, 11) for i in range(40)]) # its rail
    for j in range(8): q = curve(j * 300, 30, (j * 300 + 150, 190, j * 300 + 300, 30)); p.far.ink(q); p.far.cut(line(curve(j * 300, 30, (j * 300 + 150, 190, j * 300 + 300, 30)), 7), line(curve(j * 300 + 40, 30, (j * 300 + 150, 120, j * 300 + 260, 30)), 4), a=.6)
    def bass(x, k): # a double bass
        g = lambda q: move(q, x, MID, 0, k); b = curve(0, -210, (44, -208, 62, -176, 44, -140), (30, -118, 40, -106, 60, -82), (86, -40, 60, 0, 0, 0), (-60, 0, -86, -40, -60, -82), (-40, -106, -30, -118, -44, -140), (-62, -176, -44, -208, 0, -210)); p.mid.ink(g(b), g(rect(-8, -370, 16, 170)), g(oval(0, -374, 17, 13)), g(seg(-22, -352, 22, -352, 6)), g(seg(-20, -338, 20, -338, 6))); p.mid.cut(g(line(curve(-30, -112, (-18, -92, -30, -72)), 6)), g(line(curve(30, -112, (18, -92, 30, -72)), 6)), g(rect(-6, -205, 12, 110)), g(rect(-22, -66, 44, 6)))
    def horn(x, y, k, turn): g = lambda q: move(q, x, y, turn, k); p.mid.ink(g(curve(0, -8, (150, -8), (200, -10, 230, -56), (230, 56), (200, 10, 150, 8), (0, 8))), g(rect(40, -34, 74, 68, 30)), g(oval(-4, 0, 9, 13)), *[g(rect(52 + i * 20, -52, 11, 60, 4)) for i in range(3)]); p.mid.cut(g(rect(52, -18, 50, 36, 16)))
    def saxo(x, k):
        g = lambda q: move(q, x, MID - 6, 0, k); body = curve(-34, -286, (-8, -290), (10, -180, 22, -74), (30, -42, 58, -44), (84, -48, 78, -100), (74, -140, 40, -176), (160, -196), (130, -150, 134, -90), (138, 6, 56, 6), (-14, 4, -20, -70), (-24, -180, -34, -286))
        p.mid.ink(g(body), g(line(curve(-20, -284, (-22, -326, -62, -318), (-84, -312)), 15)), g(seg(-84, -312, -104, -300, 20)), *[g(seg(-18 + i * 5, -250 + i * 38, 24 + i * 5, -256 + i * 38, 9)) for i in range(5)], *[g(oval(30 + i * 5, -257 + i * 38, 9)) for i in range(5)])
    bass(180, 1.0); saxo(470, 1.05); horn(620, MID - 210, 1.0, -22); bass(1080, .9); saxo(1330, .95); horn(1500, MID - 170, 1.1, -30); bass(1960, 1.05); horn(2060, MID - 260, .9, -14); saxo(2290, 1.0)
    x = 780; p.mid.ink(rect(x - 20, MID - 126, 230, 24), poly((x, MID - 130), (x + 200, MID - 130), (x + 190, MID - 270), (x + 60, MID - 220)), rect(x, MID - 110, 14, 120), rect(x + 180, MID - 110, 14, 120)); x = 1700; p.mid.ink(oval(x, MID - 66, 76), oval(x + 90, MID - 150, 50, 12), seg(x + 90, MID, x + 90, MID - 150, 6), oval(x - 100, MID - 170, 56, 12), seg(x - 100, MID, x - 100, MID - 170, 6), rect(x - 60, MID - 170, 54, 44, 8), rect(x + 6, MID - 166, 48, 40, 8)); p.mid.cut(oval(x, MID - 66, 54), a=.5)
    for x, w in along(r, 110, 150): # the audience: boxes, every one
        h = r.uniform(70, 120); y = NEAR - h; b = move(cutbox(x + 10, y, w - 24, h + 30, r, .05), 0, 0, r.uniform(-5, 5), 1, x + w / 2, NEAR); p.near.ink(b); k = r.integers(5); cx = x + w / 2
        if k == 0: p.near.ink(rect(x + 4, y - 8, w - 12, 12, 5), rect(x + 24, y - 42, w - 54, 40, 6)); p.glow.ink(rect(x + 24, y - 18, w - 54, 9))
        if k == 1: p.near.ink(oval(x + 26, y - 8, 17), oval(x + w - 30, y - 8, 17))
        if k == 2: p.near.ink(poly((x + 14, y + 6), (x + 28, y - 36), (x + 48, y + 4)), poly((x + w - 18, y + 6), (x + w - 30, y - 36), (x + w - 50, y + 4)))
        if k == 3: p.glow.ink(poly((cx, y - 4), (cx - 30, y - 24), (cx - 30, y + 14)), poly((cx, y - 4), (cx + 30, y - 24), (cx + 30, y + 14)))
    for i in range(12): x = 60 + i * 200; y = NEAR - 250 - 50 * (i % 3); (p.glow.ink(oval(x, y, 17, 13), seg(x + 15, y - 2, x + 15, y - 66, 6), curve(x + 13, y - 68, (x + 40, y - 56, x + 38, y - 30), (x + 30, y - 46, x + 13, y - 46))) if i % 2 else p.glow.ink(star(x, y, 20, 4, .2)))

PLACES = dict(city=city, beach=beach, night=night, fair=fair, space=space, hall=hall)
class Plates:
    def __init__(self): self.far, self.mid, self.near, self.glow = Plate(W, FAR), Plate(W, MID), Plate(W, NEAR), Plate(W, NEAR)
def draw(name): p = Plates(); PLACES[name](p); s = sorted(PLACES).index(name) * 40; return {k: getattr(p, k).done(s + i * 7) for i, k in enumerate(("far", "mid", "near", "glow"))}

def sky(name):
    """What hangs behind everything, 1600 by 660 and see-through."""
    p = Plate(1600, 660); r = rnd(5)
    if name == "city": p.ink(*[pie(1060, 330, 1300, i * 15, 7.5) for i in range(24)], a=.45); p.cut(oval(1060, 330, 190)); p.ink(oval(1060, 330, 170))
    if name == "beach": p.ink(oval(1040, 300, 210)); p.cut(*[rect(780, 300 + i * 34, 520, 5 + i * 3.4) for i in range(6)]); p.ink(*[rect(x, y, w, 22, 11) for x, y, w in ((120, 130, 330), (210, 164, 180), (520, 250, 260), (1300, 110, 240), (1380, 144, 280))], a=.55)
    if name == "night": p.ink(oval(1080, 230, 150)); p.cut(oval(1140, 195, 135)); p.ink(*[star(r.uniform(0, 1600), r.uniform(0, 480), r.uniform(7, 20), 4, .2) for _ in range(46)], a=.8)
    if name == "fair":
        for x, y, R in ((330, 200, 150), (1130, 230, 200), (770, 110, 90)): p.ink(*[seg(x + R * .35 * math.cos(a), y + R * .35 * math.sin(a), x + R * math.cos(a), y + R * math.sin(a), 7) for a in np.arange(0, 6.28, 6.28 / 18)], *[oval(x + R * 1.12 * math.cos(a), y + R * 1.12 * math.sin(a), 9) for a in np.arange(0, 6.28, 6.28 / 18)], a=.7)
    if name == "space": p.ink(*[line(oval(860, 330, 180 + i * 130), 26) for i in range(6)], a=.42); p.ink(oval(860, 330, 110))
    if name == "hall": p.ink(*[poly((x, -10), (x + 46, -10), (x + d + 260, 670), (x + d - 60, 670)) for x, d in ((160, 260), (640, -60), (1060, 60), (1420, -320))], a=.5)
    return p.done(9, wrap=False)
