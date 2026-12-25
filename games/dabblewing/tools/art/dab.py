"""Paints Dab the flying squirrel: every pose in every coat. `python dab.py ACORN` paints one coat."""
import random, sys
from wash import *

W, H = 300, 252  # 4.17 by 3.5 units, with the middle of Dab's body at (150, 132)

COATS = { # fur, belly, brush tip, second colour, pattern
    "acorn": (0xC58A5A, 0xF6E3C6, 0xE4572E, 0x8E5A3A, None), "moss": (0x8FA868, 0xF1EBCB, 0xF2B632, 0x5E7A45, None), "plum": (0xA982B8, 0xF3E3EE, 0x3E8FC4, 0x73508A, None),
    "river": (0x6FAFC6, 0xE9F4EF, 0xF07F5A, 0x3E7C9E, "waves"), "robin": (0x9A8470, 0xEE8A5C, 0xC23B3B, 0x6B5848, None), "speckle": (0xE6C98E, 0xFBF1DA, 0x4FA08B, 0x9C6B3C, "spots"),
    "tiger": (0xEFA04C, 0xFCEBD0, 0x5A4FA3, 0x7A3E2A, "stripes"), "storm": (0x7F8BA6, 0xDFE5EC, 0xF5D04A, 0x475270, "stripes"), "peach": (0xF4AC96, 0xFDEDDF, 0x6BB36A, 0xE2736F, "spots"),
    "koi": (0xFBEDE0, 0xFFF9F0, 0xE8542F, 0xEE6B3A, "patches"), "peacock": (0x3FA3A0, 0xD8F0DC, 0x7E4FB0, 0x2A5E9C, "spots"), "rainbow": (0xF08A8A, 0xFFF4DE, 0x5B7FD6, 0x4FB0A0, "rainbow"),
}

def fur(s, ring, coat, k=1.0, back=True, seed=5):
    """One part of the body: white underneath, a wash, a second colour let into it while wet, and its pattern."""
    main, _, _, second, pattern = COATS[coat]; m = s.mask(path(ring))
    if back: s.body(m, .8)
    xs = [p[0] for p in ring]; ys = [p[1] for p in ring]; x0, x1, y0, y1 = min(xs), max(xs), min(ys), max(ys)
    if pattern == "rainbow":
        for i, c in enumerate((0xF0605A, 0xF7A540, 0xF6DC5A, 0x74BF6A, 0x5AA7DC, 0xA07FD0)): cx = 32 + i * 46; yy, xx = np.mgrid[0:s.h, 0:s.w]; s.wash(m * np.exp(-((xx - cx) / 27.) ** 2).astype(np.float32), c, .95 * k, edge=.4, rough=0, vary=.3)
        s.wash(m, 0xF3E3D8, .5, edge=2)
    else: s.wash(m, main, k, edge=1.1, vary=.4, seed=seed)
    yy, xx = np.mgrid[0:s.h, 0:s.w]; low = smooth(yy.astype(np.float32), y0 + (y1 - y0) * .45, y1 + 4)
    if pattern not in ("koi", "patches", "rainbow"): s.wash(m * low, second, .38 * k, edge=0, rough=0, wet=5, seed=seed + 2)
    q = random.Random(seed)
    if pattern == "spots": pattern_on(s, m, [oval(q.uniform(x0, x1), q.uniform(y0, y1), q.uniform(3, 6.5), n=9, wob=.12, seed=i) for i in range(int((x1 - x0) * (y1 - y0) / 420))], second)
    if pattern == "stripes": pattern_on(s, m, [plume([(x, y0 - 4), (x + 5, (y0 + y1) / 2 - 6), (x - 2, y0 + (y1 - y0) * .62)], [9, 7, 1]) for x in np.arange(x0 + 10, x1, 21)], second)
    if pattern == "waves": pattern_on(s, m, [plume([(x0 + i * 8, y + 3.2 * math.sin(i * 1.5)) for i in range(int((x1 - x0) / 8) + 2)], [3.2]) for y in np.arange(y0 + 9, y1, 15)], second)
    if pattern == "patches": pattern_on(s, m, [oval(q.uniform(x0, x1), q.uniform(y0, y0 + (y1 - y0) * .7), q.uniform(9, 19), q.uniform(8, 14), n=11, wob=.25, seed=i) for i in range(max(2, int((x1 - x0) * (y1 - y0) / 2300)))], second)
def pattern_on(s, m, rings, c):
    if rings: s.wash(s.mask(path(*rings)) * m, c, .85, edge=.7, rim=2.5, rough=.8)

def tail(s, spine, widths, coat):
    """A brush: fluffy, and dipped in paint."""
    ring = plume(spine, widths); q = random.Random(3); ragged = [(x + q.uniform(-1.8, 1.8), y + q.uniform(-1.8, 1.8)) for x, y in ring[::3]]; ring = curve(ragged, step=4); fur(s, ring, coat, .95, seed=11)
    sp = curve(spine, False, 6); n = len(sp); a = int(n * .60); tip = plume(sp[a::4] + [sp[-1]], [np.interp(t, np.linspace(0, 1, len(widths)), widths) + 1 for t in np.linspace(.6, 1, 6)]); m = s.mask(path(ring)) * s.mask(path(tip)); s.body(blur(m, 1.5), 0, .92); s.wash(m, COATS[coat][2], 1.15, edge=1.1, rough=1.2); s.outline(ring, 3.2)
    for i in (.30, .45): p = sp[int(n * i)]; r = sp[int(n * i) + 4]; d = math.dist(p, r) or 1; nx, ny = -(r[1] - p[1]) / d, (r[0] - p[0]) / d; w = np.interp(i, np.linspace(0, 1, len(widths)), widths) * .22; s.line(curve([(p[0] + nx * w, p[1] + ny * w), ((p[0] + r[0]) / 2 + nx * w * .4, (p[1] + r[1]) / 2 + ny * w * .4), (r[0] + nx * w * 1.2, r[1] + ny * w * 1.2)], False), 2.0, k=.7)

def head(s, x, y, coat, turn=0.0, eye="open", k=1.0):
    t = lambda pts: moved(moved(pts, x, y), k=k, turn=turn, ox=x, oy=y); fx = lambda a, b: t([(a, b)])[0]; belly = COATS[coat][1]
    far = t(curve([(-6, -30), (-9, -50), (3, -53), (12, -34)])); fur(s, far, coat, 1.15, seed=21); s.outline(far, 2.6)
    ring = t(curve([(-38, 2), (-34, -22), (-14, -38), (12, -37), (31, -20), (45, -2), (47, 9), (34, 21), (10, 31), (-18, 29), (-34, 18)])); fur(s, ring, coat, .95, seed=23)
    cheek = t(curve([(8, 8), (26, 0), (45, 4), (44, 12), (32, 20), (12, 29), (-4, 24)])); m = s.mask(path(cheek)) * s.mask(path(ring)); s.body(blur(m, 2), 0, .95); s.wash(m, belly, .9, edge=.3, wet=1.5)
    if s.paint: a = fx(8, 14); s.wash(oval(*a, 9 * k, 7 * k), 0xF08A80, .75, wet=3, edge=0)
    s.outline(ring, 3.3); near = t(curve([(-27, -20), (-36, -44), (-24, -52), (-8, -35), (-10, -24)])); fur(s, near, coat, 1.0, seed=25); s.outline(near, 3.0); inner = t(curve([(-24, -26), (-29, -41), (-22, -44), (-13, -33)])); s.wash(inner, 0xE99A8C, .8, rough=.8)
    n = fx(46, 1); s.dot(*n, 5.4 * k, 0x3A2430, 1.2, 4.4 * k); s.white(oval(n[0] - 1, n[1] - 2, 1.5), .8)
    e = fx(17, -9)
    if eye == "open": s.eye(*e, 10.5 * k); s.line(t(curve([(5, -26), (13, -29), (21, -27)], False)), 2.2 * k, k=.8)
    elif eye == "glee": s.line(t(curve([(7, -6), (12, -15), (20, -15), (26, -6)], False)), 3.8 * k)
    elif eye == "tight": s.line(t([(9, -16), (22, -9), (9, -3)]), 3.4 * k)
    elif eye == "dizzy": s.line([(e[0] + a * 1.05 * k * math.cos(a), e[1] + a * 1.05 * k * math.sin(a)) for a in np.arange(.5, 11, .35)], 2.3 * k)
    mouth = {"open": [(27, 14), (32, 18), (39, 13)], "glee": None, "tight": [(26, 15), (33, 16), (39, 12)], "dizzy": [(24, 17), (28, 14), (32, 17), (37, 14)]}[eye]
    if mouth: s.line(t(curve(mouth, False)), 2.5 * k)
    else: g = t(curve([(22, 10), (30, 13), (40, 9), (36, 20), (28, 22)])); s.white(path(g)); s.wash(g, 0xB4344A, 1.3, rough=.6, edge=.3); s.outline(g, 2.4)
    for a, b in ((-3, 2), (3, 6)): s.line([fx(30, 6 + a), fx(12, 6 + b - 1 + a)], 1.2, k=.45)

def paw(s, x, y, coat, r=10, turn=0.0): ring = oval(x, y, r * 1.25, r, turn, .04); s.body(path(ring)); s.wash(ring, mix(COATS[coat][1], 0xE9A08C, .35), .9, rough=.8); s.outline(ring, 2.6); [s.line([(x + r * .6 * math.cos(turn + a), y + r * .6 * math.sin(turn + a)), (x + r * 1.2 * math.cos(turn + a), y + r * 1.2 * math.sin(turn + a))], 1.8, k=.8) for a in (-.35, .35)]

def flap(s, ring, coat, k, stretch):
    """Skin stretched from paw to paw: thinner paint, and the folds show."""
    fur(s, ring, coat, k * .72, seed=31); s.wash(ring, COATS[coat][1], .5, edge=0); s.outline(ring, 3.0)
    for a, b in stretch: s.line(curve([a, ((a[0] + b[0]) / 2, (a[1] + b[1]) / 2 + 3), b], False), 1.8, k=.5)

def glide(s, coat, up=0):
    """Wings out. [up] lifts the paws, for the flutter."""
    d = up * 15
    flap(s, curve([(178, 108), (208, 58 + d), (199, 50 + d), (150, 74 + d * .6), (92, 62 + d), (84, 70 + d), (96, 112)]), coat, 1.25, [((170, 104), (196, 60 + d)), ((106, 106), (94, 72 + d))])
    tail(s, [(98, 128), (72, 116 - d * .3), (42, 122), (6, 98 + d * .4)], [18, 44, 54, 36, 4], coat)
    body = curve([(78, 132), (92, 104), (130, 92), (172, 94), (196, 112), (190, 144), (150, 160), (104, 156)]); fur(s, body, coat); under = s.mask(path(curve([(96, 148), (140, 142), (196, 128), (194, 150), (150, 166), (104, 162)]))) * s.mask(path(body)); s.body(blur(under, 2), 0, .9); s.wash(under, COATS[coat][1], .9, edge=.2, wet=1.5); s.outline(body, 3.3)
    flap(s, curve([(182, 130), (222, 184 - d), (210, 194 - d), (150, 176 - d * .5), (84, 204 - d), (74, 192 - d), (92, 142)]), coat, 1.0, [((176, 138), (208, 184 - d)), ((104, 146), (86, 192 - d)), ((140, 150), (148, 172 - d * .5))])
    paw(s, 220, 189 - d, coat, 10, .7); paw(s, 77, 199 - d, coat, 10.5, 2.3); head(s, 214, 112, coat, -.06, "glee" if up else "open")

def tuck(s, coat):
    """A ball, with the tail wrapped round it."""
    tail(s, [(108, 100), (70, 112), (58, 150), (88, 190), (140, 204), (188, 194)], [20, 38, 42, 38, 28, 4], coat)
    body = oval(142, 134, 58, 54, .1, .02, n=16); fur(s, body, coat); s.outline(body, 3.4); s.line(curve([(104, 158), (118, 142), (138, 148), (140, 168)], False), 2.8, k=.85); paw(s, 128, 176, coat, 11, .2); head(s, 180, 134, coat, .42, "tight", .98); paw(s, 170, 170, coat, 9.5, .5)

def slide(s, coat, wag=0):
    """On the belly down a hill, tail in the air."""
    tail(s, [(92, 142), (62, 124 - wag), (48, 92 - wag), (20, 56 + wag * 2)], [18, 42, 50, 34, 4], coat)
    body = curve([(70, 154), (82, 124), (124, 108), (170, 112), (196, 134), (190, 164), (140, 174), (90, 173)]); fur(s, body, coat); under = s.mask(path(curve([(80, 166), (140, 158), (200, 146), (196, 170), (140, 180), (84, 180)]))) * s.mask(path(body)); s.body(blur(under, 2), 0, .9); s.wash(under, COATS[coat][1], .9, edge=.2, wet=1.5); s.outline(body, 3.3)
    arm = curve([(172, 142), (206, 156), (232, 162), (230, 176), (200, 176), (166, 164)]); fur(s, arm, coat, seed=41); s.outline(arm, 3.0); paw(s, 233, 169, coat, 9.5, .1); leg = curve([(100, 146), (82, 160), (62, 164), (62, 177), (96, 178), (118, 166)]); fur(s, leg, coat, seed=43); s.outline(leg, 3.0); paw(s, 60, 172, coat, 9.5, 3.0); head(s, 206, 122, coat, -.10, "glee" if wag else "open")

def dizzy(s, coat): tail(s, [(98, 140), (70, 160), (50, 152), (24, 176)], [16, 32, 34, 22, 3], coat); body = oval(138, 140, 56, 42, .05, .02, n=14); fur(s, body, coat); s.outline(body, 3.3); paw(s, 120, 184, coat, 10, 1.5); paw(s, 172, 182, coat, 10, 1.4); head(s, 196, 116, coat, .1, "dizzy")

def cheer(s, coat):
    """Sitting up, paws in the air."""
    tail(s, [(108, 194), (72, 190), (54, 146), (72, 104), (46, 72)], [18, 38, 44, 32, 3], coat); far = curve([(160, 128), (196, 98), (208, 84), (218, 92), (204, 116), (176, 146)]); fur(s, far, coat, 1.1, seed=51); s.outline(far, 3.0); paw(s, 213, 84, coat, 9.5, -.9)
    body = curve([(104, 206), (96, 170), (112, 128), (146, 112), (178, 130), (188, 170), (180, 206), (142, 216)]); fur(s, body, coat); under = s.mask(path(oval(160, 176, 26, 36))) * s.mask(path(body)); s.body(blur(under, 2), 0, .92); s.wash(under, COATS[coat][1], .9, edge=.3, wet=1.2); s.outline(body, 3.3); paw(s, 122, 212, coat, 12, .1); paw(s, 172, 213, coat, 12, .1)
    near = curve([(122, 140), (98, 108), (92, 88), (104, 82), (118, 100), (144, 134)]); head(s, 152, 86, coat, -.12, "glee"); fur(s, near, coat, seed=53); s.outline(near, 3.0); paw(s, 97, 82, coat, 9.5, -2.0)

POSES = {"glide0": lambda s, c: glide(s, c), "glide1": lambda s, c: glide(s, c, 1), "tuck": tuck, "slide0": lambda s, c: slide(s, c), "slide1": lambda s, c: slide(s, c, 5), "dizzy": dizzy, "cheer": cheer}

def paint(coat, pose): s = Sheet(W, H); POSES[pose](s, coat); return s.save(f"dab/{coat}-{pose}", q=88)

if __name__ == "__main__":
    from multiprocessing import Pool
    want = [c.lower() for c in sys.argv[1:]] or list(COATS)
    with Pool(4) as p: made = p.starmap(paint, [(c, q) for c in want for q in POSES])
    sheet(made, "/tmp/dab.png", 7, cell=250)
