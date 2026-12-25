"""Paints the six places: sky by day and by moonlight, two rows of far hills, and what the near hills are filled with. Also the rain, the name and the icon.

Give it parts of names to paint only those.
"""
import random, sys
from wash import *

P = 64  # near hills: pixels to a unit
TOP = 48  # and this many over the line that Dab slides on

# sky high and low, sky by moonlight, far row, nearer row, and near hills from the top down
PLACES = {
    "poppies": dict(sky=(0x8CC4E0, 0xFBE3C0), moon=(0x26356B, 0x7C86B8), far=0xA9C6C4, mid=0x9CBF7E, hill=(0x5F9440, 0x8DBB58, 0xD9DB86), dots=(0xE2402E, 0xF2B632)),
    "lakes": dict(sky=(0x86CFCB, 0xFDF0CF), moon=(0x1F3F63, 0x6C9DB0), far=0x9FC7D2, mid=0x78B7A8, hill=(0x2F8E86, 0x5DB7A0, 0xC4E3B4), dots=(0xF3B7CF, 0xFFF3DC)),
    "wood": dict(sky=(0xE9C58E, 0xFBEBD0), moon=(0x3A2F5E, 0x9A7C9C), far=0xCDB49A, mid=0xD0935A, hill=(0xA85A2A, 0xD98B3C, 0xF3CF86), dots=(0xDE4A3A, 0x8E5A3A)),
    "mills": dict(sky=(0x6FB2E2, 0xFCE0DC), moon=(0x2B2F6E, 0x8D7FBC), far=0x8FB6D6, mid=0xB79CC8, hill=(0x8C62A8, 0xBE86BE, 0xF0C6D0), dots=(0xE48AB4, 0xFFF3DC)),
    "snow": dict(sky=(0xA6C3E6, 0xF6E7F0), moon=(0x1B2C5C, 0x6F8FC4), far=0xB4C6E0, mid=0x8FB2CC, hill=(0x7FA8D0, 0xB4D0E8, 0xE6F0F8), dots=(0xD8404A, 0xFFFFFF)),
    "canyon": dict(sky=(0xF2A06A, 0xFCE3A8), moon=(0x3B2458, 0xB0688A), far=0xDDA08C, mid=0xC97560, hill=(0xB5402F, 0xE0784A, 0xF6C685), dots=(0x7FA35A, 0xF2B632)),
}

def down(s, a, b): yy = np.mgrid[0:s.h, 0:s.w][0].astype(np.float32); return smooth(yy, a, b)
def save(a, name, q=84, **k): f = ASSETS / f"art/{name}.webp"; f.parent.mkdir(parents=True, exist_ok=True); Image.fromarray(a).save(f, quality=q, method=6, **k); return Image.fromarray(a)

def sky(name, moon):
    s = Sheet(1600, 1000); c = PLACES[name]; high, low = c["moon"] if moon else c["sky"]; f = down(s, -100, 760); r = random.Random(name)
    wob = .10 * lumps(s.h, s.w, 420, 5) + .05 * lumps(s.h, s.w, 90, 8)
    s.wash(np.clip(1 - f + wob, 0, 1), high, 1.05, edge=0, rough=0, vary=.3, size=260); s.wash(np.clip(f + wob, 0, 1), low, 1, edge=0, rough=0, vary=.35, size=300)
    if moon: # a round of bare paper, and stars where the paint was kept off
        s.lift(oval(1180, 230, 170), .45, 70); s.lift(oval(1180, 230, 74), 1, 2); s.wash(oval(1180, 230, 74), 0xFBEFC4, .9, edge=.6, rough=1.2); [s.wash(oval(1180 + x, 230 + y, q), 0xD9C48C, .5, rough=.8) for x, y, q in ((-24, -18, 15), (22, 14, 20), (-8, 34, 9))]
        for _ in range(110): s.lift(oval(r.uniform(0, 1600), r.uniform(0, 620), r.uniform(1.4, 3.6), n=8), .95, .7)
    else: s.lift(oval(1180, 250, 210), .5, 90); s.lift(oval(1180, 250, 78, wob=.02), 1, 1); s.wash(oval(1180, 250, 78, wob=.02), 0xF9C846 if name != "snow" else 0xF6DFA0, .85, edge=.7); s.wash(oval(1180, 250, 130), 0xFBD98A, .5, wet=36, edge=0)
    for i in range(6): # clouds, lifted out while it was wet
        x, y, k = r.uniform(0, 1600), r.uniform(90, 480), r.uniform(.7, 1.5); lump = [oval(x + dx * k, y + dy * k, rx * k, ry * k, wob=.08, seed=i) for dx, dy, rx, ry in ((-90, 12, 70, 30), (-30, -16, 66, 44), (46, -8, 74, 40), (110, 14, 60, 26))]; m = np.clip(sum(s.mask(l) for l in lump), 0, 1); s.lift(m, .62 if moon else .85, 9); s.wash(np.roll(m, int(20 * k), 0) * m, mix(high, 0x8A86A8, .5), .28, edge=0, wet=9)
    return save(s.rgba(paper=True), f"place/{name}-{'moon' if moon else 'day'}", 80)

FAR = {"poppies": (3, 60, "tree"), "lakes": (4, 40, "willow"), "wood": (4, 70, "tree"), "mills": (3, 44, "mill"), "snow": (6, 150, "peak"), "canyon": (4, 130, "mesa")}
def far(name, near):
    """A row of hills that fits onto itself from side to side."""
    s = Sheet(1536, 460, wrap=True); c = PLACES[name]; n, high, kind = FAR[name]; r = random.Random(name + str(near)); colour = c["mid"] if near else c["far"]; w = s.w; x = np.arange(w); line = np.zeros(w)
    if kind == "peak" and not near:
        pts = [(i * w / 12, 150 + (-1) ** i * 75 + r.uniform(-30, 30)) for i in range(12)]; line = np.interp(x, [p[0] for p in pts] + [w], [p[1] for p in pts] + [pts[0][1]])
    elif kind == "mesa": line = np.full(w, 250.); [np.minimum.at(line, (int(a) + np.arange(int(b))) % w, h + 8 * np.sin(np.arange(int(b)) / 23)) for a, b, h in ((r.uniform(0, w), r.uniform(150, 330), r.uniform(70, 190)) for _ in range(7 if near else 9))]; line = nd.gaussian_filter1d(line, 7, mode="wrap")
    else: line = 170 + sum(a * np.sin(2 * np.pi * k * x / w + r.uniform(0, 6)) for k, a in ((n, high * .55), (n + 2, high * .35), (2 * n + 3, high * .16)))
    line = line + (20 if near else 0); m = path([(0, s.h), *[(i, line[i]) for i in range(0, w, 3)], (w, line[0]), (w, s.h)]); fade = 1 - .78 * down(s, 130, 440); mm = s.mask(m); s.body(mm, 1)
    if near: # what stands on it goes behind it
        for i in range(9 if kind in ("tree", "willow") else 4 if kind != "peak" else 12):
            tx = r.uniform(0, w); ty = line[int(tx) % w] + 6; k = r.uniform(.8, 1.35)
            if kind in ("tree", "willow"): q = (oval(tx, ty - 34 * k, 24 * k, 27 * k, wob=.08, seed=i), plume([(tx, ty + 4), (tx, ty - 24 * k)], [6, 5]))
            elif kind == "mill": q = ([(tx - 13 * k, ty + 4), (tx - 8 * k, ty - 54 * k), (tx + 8 * k, ty - 54 * k), (tx + 13 * k, ty + 4)], *[plume([(tx, ty - 54 * k), (tx + 38 * k * math.cos(a), ty - 54 * k + 38 * k * math.sin(a))], [4, 9]) for a in (.4, 1.97, 3.54, 5.1)])
            elif kind == "peak": q = ([(tx - 17 * k, ty + 4), (tx, ty - 62 * k), (tx + 17 * k, ty + 4)],)
            else: q = (plume([(tx, ty + 3), (tx, ty - 46 * k)], [12, 13]), plume([(tx, ty - 16), (tx + 18 * k, ty - 20), (tx + 18 * k, ty - 38 * k)], [8, 8]), plume([(tx, ty - 10), (tx - 16 * k, ty - 14), (tx - 16 * k, ty - 30 * k)], [8, 8]))
            z = np.clip(sum(s.mask(t) for t in q), 0, 1) * (1 - mm); s.body(z, .6); s.wash(z, mix(colour, 0x3F4A6E, .25), 1, edge=.7, rough=.8)
    s.wash(mm, colour, fade=fade, k=.95 if near else .8, edge=.6, vary=.4, size=120, rough=1.4); lower = [(0, s.h), *[(i, line[i] + 52 + 14 * math.sin(2 * math.pi * 5 * i / w + 1)) for i in range(0, w, 6)], (w, line[0] + 52 + 14 * math.sin(1)), (w, s.h)]; s.wash(s.mask(path(lower)), colour, .35, edge=.4, fade=fade)
    if kind == "peak" and not near: snow = np.clip(mm - np.roll(mm, 1, 0), 0, 1); [s.lift(np.roll(mm, d, 0) * 0 + mm * (np.mgrid[0:s.h, 0:w][0] < line[None, :] + 34 + 14 * np.sin(x / 9.)[None, :]) * (line < 190)[None, :], .75, 2) for d in (0,)]
    if kind == "mesa": yy = np.mgrid[0:s.h, 0:w][0]; [s.wash(mm * np.exp(-((yy - y - 5 * np.sin(x / 60.)[None, :]) / 6.) ** 2).astype(np.float32), 0x9C3F3A, .3, edge=0, rough=0) for y in (180, 222, 262)]
    return s.save(f"far/{name}-{int(near)}", q=82)

def hill(name):
    """What a near hill is filled with. Across it fits onto itself; down it goes from the line Dab slides on to bare paper."""
    s = Sheet(1024, 768, wrap=True); c = PLACES[name]; w, h = s.w, s.h; r = random.Random(name); x = np.arange(0, w + 1, 4); wave = lambda k, a, p: a * np.sin(2 * np.pi * k * x / w + p)
    def under(y, amp, seed): q = random.Random(seed); l = y + sum(wave(k, amp / k ** .6, q.uniform(0, 6)) for k in (2, 3, 5, 9)); return path([(0, h + 9), *zip(x.tolist(), l.tolist()), (w, h + 9)])
    top = under(TOP, 1.2, 1); q = random.Random(4)
    if name in ("poppies", "lakes", "mills"): tufts = [plume([(gx, TOP + 6), (gx + q.uniform(-2, 3), TOP - 8), (gx + q.uniform(-7, 9), TOP - q.uniform(14, 28))], [6, 4, 1]) for gx in (q.uniform(0, w) for _ in range(64))]
    elif name == "wood": tufts = [plume([(gx, TOP + 5), (gx + q.uniform(-6, 6), TOP - q.uniform(6, 13))], [11, 2]) for gx in (q.uniform(0, w) for _ in range(46))]
    else: tufts = []
    m = np.clip(s.mask(top) + (s.mask(*tufts) if tufts else 0), 0, 1); s.back = np.maximum(s.back, blur(m, .8)); fade = lambda a, b, k: 1 - k * down(s, a, b); a, b, d = c["hill"]
    s.wash(m, d, 1.0, fade=fade(150, 700, .9), edge=.2, vary=.4, size=150); s.wash(s.mask(top), b, .95, fade=fade(60, 470, 1), edge=0, vary=.4, size=130, rough=0)
    band = np.clip(m - s.mask(under(TOP + 58, 13, 3)), 0, 1); s.wash(band, a, .85, edge=1.0, vary=.5, rough=1.8, rim=6); s.wash(np.clip(s.mask(under(TOP + 118, 16, 5)) - s.mask(under(TOP + 190, 20, 6)), 0, 1), b, .55, edge=1.0, rough=2); s.wash(np.clip(s.mask(under(TOP + 260, 24, 7)) - s.mask(under(TOP + 330, 26, 8)), 0, 1), d, .55, edge=1.0, rough=2)
    s.wash(np.clip(m - np.roll(m, 7, 0), 0, 1), a, 1.0, edge=0, rough=.6)
    for i in range(7): s.bloom(r.uniform(0, w), r.uniform(150, 520), r.uniform(40, 95), k=.35)
    for i in range(38): # dabs of a brush, thinner further down
        gx, gy = r.uniform(0, w), TOP + 26 + 420 * r.random() ** 1.7; k = 1 - gy / 640; z = r.uniform(5, 10); col = c["dots"][i % 2]
        if name in ("wood", "canyon"): s.wash(plume([(gx - z * 2, gy + r.uniform(-3, 3)), (gx, gy), (gx + z * 2, gy + r.uniform(-3, 3))], [2, z * .7, 2]), mix(a, 0x5A2A2A, .3), .7 * k, rim=2.5, rough=1)
        elif name == "snow": s.lift(oval(gx, gy, z * .8, n=9), .8 * k, 1.5)
        else: s.lift(oval(gx, gy, z, z * .85, n=9), .9 * k, .8); s.wash(oval(gx, gy, z, z * .85, wob=.12, seed=i, n=9), col, 1.0 * k + .1, rim=2.5, rough=.9)
    if name == "snow": cap = np.clip(m - s.mask(under(TOP + 20, 7, 9)), 0, 1); s.lift(cap, .93, 1); s.wash(np.clip(m - np.roll(m, 3, 0), 0, 1), 0x6F8FC4, .9, rough=.5, edge=0)
    a_ = s.rgba(); a_[TOP + 6:, :, 3] = 255; return save(a_, f"hill/{name}", 86)

def sketch():
    """A hill before any paint: pencil on paper."""
    s = Sheet(1024, 768, wrap=True); w = s.w; q = random.Random(3); m = s.mask(path([(0, TOP), (w, TOP), (w, 800), (0, 800)])); s.back = m.copy(); s.wash(m, 0xD9D6DE, .6, fade=1 - .7 * down(s, 60, 400), edge=0, rough=0, vary=.6, size=160); s.paint = False
    for k in range(2): s.line([(i, TOP + 1 + k * 3 + 1.6 * math.sin(2 * math.pi * i / w * (3 + k) + k)) for i in range(0, w + 1, 8)], 4.2 - k, taper=False, wob=.4)
    for i in range(70): gx, gy = q.uniform(0, w), TOP + 14 + 330 * q.random() ** 1.6; l = q.uniform(16, 44); s.line([(gx, gy), (gx + l * .5, gy + l * .42), (gx + l, gy + l * .75)], 2.6, k=.8 * (1 - gy / 480), wob=.3)
    a = s.rgba(); a[TOP + 6:, :, 3] = 255; return save(a, "hill/sketch", 84)

def strips():
    s = Sheet(512, 128, wrap=True); x = np.arange(0, 513, 4); top = lambda y, a, k: path([(0, 140), *[(float(i), y + a * math.sin(2 * math.pi * k * i / 512)) for i in x], (512, 140)]); m = s.mask(top(30, 5, 5)) * (1 - down(s, 84, 126)); s.body(m, 1.5); s.wash(m, 0xC9DCF0, .8, edge=1.0); s.save("hill/drift") # deep snow
    s = Sheet(1024, 256, wrap=True); m = s.mask(path([(0, 14 + 0), *[(float(i), 14 + 3 * math.sin(2 * math.pi * 9 * i / 1024)) for i in range(0, 1025, 4)], (1024, 260), (0, 260)])); s.back = m * .55; s.wash(m, 0x4FB0C6, .95, edge=1.2, vary=.6, size=90); q = random.Random(1); [s.lift(plume([(gx, gy), (gx + l / 2, gy - 3), (gx + l, gy)], [1, 5, 1]), .8, 1) for gx, gy, l in ((q.uniform(0, 1024), q.uniform(24, 170), q.uniform(30, 90)) for _ in range(26))]; s.save("hill/water")
    s = Sheet(256, 96, wrap=False); m = np.repeat(np.sin(np.linspace(0, np.pi, 96))[:, None] ** .55, 256, 1).astype(np.float32); m = m * np.clip(.62 + .5 * nd.zoom(np.random.default_rng(2).random((24, 3)).astype(np.float32), (4, 256 / 3), order=1) + .1 * grain(96, 256), 0, 1); a = np.full((96, 256, 4), 255, np.uint8); a[:, :, 3] = (m * 255).astype(np.uint8); save(a, "bit/trail", 90) # tinted in the game

def rain():
    """The front of the rain: a grey wash with a ragged edge, that has run."""
    s = Sheet(512, 1024); y = np.arange(0, 1025, 8); edge = 372 + 46 * np.sin(y / 71.) + 26 * np.sin(y / 29. + 1); m = s.mask(path([(-9, -9), *[(float(e), float(q)) for e, q in zip(edge, y)], (-9, 1033)])); s.wash(m, 0x6A7294, 1.0, edge=1.3, vary=.55, size=150, rough=3, rim=12); s.wash(m, 0x4A5078, .5, wet=40, edge=0); q = random.Random(4)
    for _ in range(60): gx, gy, l = q.uniform(0, 400), q.uniform(-60, 980), q.uniform(50, 170); s.lift(plume([(gx, gy), (gx - l * .16, gy + l)], [2, 4, 2]), .42, 1)
    s.save("place/rain", q=80)
    s = Sheet(720, 330); r = curve([(20, 230), (30, 150), (96, 130), (120, 60), (210, 34), (290, 66), (350, 30), (450, 32), (500, 90), (580, 96), (612, 150), (690, 176), (700, 250), (640, 292), (500, 286), (380, 306), (240, 290), (110, 300), (40, 280)]); s.body(path(r)); s.wash(r, 0x5C6286, 1, edge=1.2, vary=.7, size=90); s.wash(curve([(20, 220), (360, 200), (700, 210), (660, 300), (360, 316), (50, 296)]), 0x343858, .6, wet=20, edge=0, fade=s.mask(path(r))); s.bloom(200, 110, 50); s.bloom(470, 110, 56); s.outline(r, 4); s.save("place/cloud")

NAME = "Dabblewing"; RUN = (0xE4572E, 0xF08A2E, 0xF2B632, 0x9DBB3C, 0x4FA85A, 0x3AA39A, 0x3E8FC4, 0x5B6FC4, 0x8A5FC0, 0xC0559A)
def letters(size, x, y):
    f = skia.Font(FACE, size); out = []; q = random.Random(6)
    for i, ch in enumerate(NAME): g = f.textToGlyphs(ch)[0]; p = f.getPath(g); k = skia.Matrix(); k.setRotate(q.uniform(-4, 4)); k.postTranslate(x, y + (-1) ** i * size * .025); p = p.makeTransform(k) if hasattr(p, "makeTransform") else (p.transform(k) or p); out.append(p); x += f.measureText(ch) * 1.0
    return out, x
def logo():
    _, end = letters(210, 0, 0); s = Sheet(int(end) + 90, 330); ps, _ = letters(210, 46, 222); s.wash(plume([(20, 262), (s.w * .3, 246), (s.w * .7, 262), (s.w - 24, 240)], [8, 40, 34, 40, 6]), 0x8CC4E0, .7, edge=1.2, rough=2.4)
    for i, p in enumerate(ps): m = s.mask(p); fat = np.clip(m + s.mask(p, stroke=13), 0, 1); s.body(fat, .8)
    for i, p in enumerate(ps): m = np.clip(s.mask(p) + s.mask(p, stroke=3), 0, 1); s.wash(m, RUN[i], 1.15, edge=1.2, vary=.5, rough=.9); s.wash(m, RUN[(i + 1) % 10], .6, fade=down(s, 150, 235), edge=0, rough=0)
    for i, p in enumerate(ps): m = nd.binary_dilation(s.mask(p) > .5, iterations=4).astype(np.float32) - nd.binary_dilation(s.mask(p) > .5, iterations=1); s.soaked += (np.clip(blur(m, .7) * (.85 + .1 * grain(s.h, s.w)), 0, 1))[:, :, None] * soak(INK)
    for i in range(8): s.splatter(40 + i * s.w / 8, 16, 90 + i * s.w / 8, 66, 2, RUN[i], (2, 7))
    return s.save("logo", q=90)

def icon():
    import dab
    K = 432; big = Sheet(648, 648); y = down(big, 0, 520); big.wash(1 - y * .8, 0x74BEE0, 1.1, edge=0, rough=0, size=220); big.wash(y, 0xFCE0B0, 1, edge=0, rough=0); big.lift(oval(430, 210, 130), .6, 40); big.lift(oval(430, 206, 70, wob=.02), 1, 1); big.wash(oval(430, 206, 70, wob=.02), 0xFAC934, 1.1, edge=1); big.wash(oval(430, 206, 120), 0xFBD98A, .5, wet=26, edge=0)
    for pts, c in (([(-20, 470), (90, 420), (220, 440), (360, 510), (500, 460), (680, 400), (680, 700), (-20, 700)], 0x9CC3B0), ([(-20, 420), (60, 430), (200, 540), (330, 570), (470, 520), (680, 440), (680, 700), (-20, 700)], 0x6FA848)): p = path(curve(pts)); m = big.mask(p); big.body(m); big.wash(m, c, 1.05, edge=1.3, size=140); big.wash(np.clip(m - np.roll(m, 26, 0), 0, 1), mix(c, 0x2F5A30, .45), .8, edge=.7)
    for i, x in enumerate((120, 210, 330, 440, 530)): f = oval(x, 590 + (i % 2) * 22 - (abs(x - 330) // 9) + 20, 13, 11, wob=.12, seed=i, n=9); big.lift(f, .95, .6); big.wash(f, 0xE2402E if i % 2 else 0xF2B632, 1.1)
    for i, c in enumerate((0xE4572E, 0xF2B632, 0x5FA85A, 0x3E8FC4)): big.wash(plume([(-20, 268 + i * 27 + 40), (90, 300 + i * 25), (190, 296 + i * 18), (270, 300 + i * 10)], [22, 25, 21, 9]), c, .95, edge=1.1, rough=1.8)
    back = Image.fromarray(big.rgba(paper=True)); d = Sheet(dab.W, dab.H); dab.glide(d, "acorn"); art = Image.fromarray(d.rgba()); art = art.crop(art.getbbox()); w = 392; art = art.resize((w, int(art.height * w / art.width)), Image.LANCZOS).rotate(9, Image.BICUBIC, expand=True); front = Image.new("RGBA", (648, 648)); front.paste(art, (324 - art.width // 2 + 6, 318 - art.height // 2), art)
    res = HERE / "app/src/main/res/drawable-nodpi"; res.mkdir(parents=True, exist_ok=True); lo = lambda im: im.resize((K, K), Image.LANCZOS); lo(back.convert("RGB")).save(res / "ic_launcher_background.webp", quality=88, method=6); lo(front).save(res / "ic_launcher_foreground.webp", quality=90, method=6)
    al = np.asarray(front).astype(np.float32); lum = al[:, :, :3].mean(2); mono = np.zeros((648, 648, 4), np.uint8); mono[:, :, :3] = 255; mono[:, :, 3] = np.clip(al[:, :, 3] * np.clip((lum - 40) / 130, .0, 1), 0, 255); lo(Image.fromarray(mono)).save(res / "ic_launcher_monochrome.webp", quality=90, method=6)
    full = back.convert("RGBA"); full.alpha_composite(front); f = HERE / "fastlane/metadata/android/en-US/images"; f.mkdir(parents=True, exist_ok=True); out = full.crop((84, 84, 564, 564)).resize((512, 512), Image.LANCZOS).convert("RGB"); out.save(f / "icon.png"); return out

JOBS = {f"sky-{n}-{'moon' if m else 'day'}": (sky, n, m) for n in PLACES for m in (0, 1)} | {f"far-{n}-{i}": (far, n, i) for n in PLACES for i in (0, 1)} | {f"hill-{n}": (hill, n) for n in PLACES} | {"sketch": (sketch,), "strips": (strips,), "rain": (rain,), "logo": (logo,), "icon": (icon,)}
def do(n): f, *a = JOBS[n]; return f(*a)
if __name__ == "__main__":
    from multiprocessing import Pool
    names = [n for n in JOBS if not sys.argv[1:] or any(a in n for a in sys.argv[1:])]
    with Pool(4) as p: made = p.map(do, names, chunksize=1)
    sheet([m for m in made if m], "/tmp/places.png", 4, cell=400)
