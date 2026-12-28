"""Paints what sticks to the glass, the frost on it, the logo and the icon."""
import math, random, sys
from scipy import ndimage
from glass import *
import teasel as T

INK = T.INK

def mallow():
    s = Sheet(110); b = blob([(24, 38), (34, 24), (58, 20), (82, 28), (90, 44), (88, 76), (76, 90), (48, 92), (26, 82)]); s.solid(b, "#ffffff", "#ffc4d6", INK, 3.5, shade=.25); s.solid(oval(57, 36, 30, 13, 6), "#ffffff", "#ffe3ec", None, shade=.1)
    s.fill(oval(46, 62, 4, 5), INK); s.fill(oval(70, 62, 4, 5), INK); s.line(blob([(52, 71), (58, 75), (64, 71)], False), INK, 3); s.fill(oval(38, 70, 5, 3), "#ff8aa8", a=.7); s.fill(oval(78, 70, 5, 3), "#ff8aa8", a=.7); return s
def mug():
    """Stands on (130, 214)."""
    s = Sheet(260, 230); h = blob([(184, 116), (226, 112), (232, 156), (180, 176)], False); s.line(h, INK, 32); s.line(h, "#e8404e", 23); s.line(blob([(186, 111), (222, 110), (227, 134)], False), "#ffa3a0", 5)
    b = blob([(56, 90), (130, 98), (196, 90), (194, 160), (182, 204), (130, 214), (76, 204), (60, 160)]); s.solid(b, "#ff6a62", "#c21f42", INK, 4.5)
    s.c.save(); s.c.clipPath(b, skia.ClipOp.kIntersect, True); s.line(blob([(50, 178), (76, 164), (102, 178), (128, 166), (154, 178), (180, 164), (206, 176)], False), "#ffffff", 9); [s.fill(poly((x, 116), (x + 13, 131), (x, 146), (x - 13, 131)), "#ffe9b0") for x in (86, 126, 166)]; s.c.restore()
    s.solid(oval(126, 90, 73, 21), "#ffb0a6", "#d93a4c", INK, 4.5, shade=.2); s.solid(oval(126, 91, 60, 15), "#8a4a2c", "#5a2a1c", None); s.fill(blob([(86, 90), (110, 83), (140, 88), (164, 86), (150, 96), (112, 98)]), "#d9a06a", a=.8); return s
def steam():
    s = Sheet(70, 110); s.line(blob([(34, 100), (22, 78), (44, 54), (28, 30), (38, 10)], False), "#ffffff", 15, a=.9, blur=5); return s
def cup():
    s = Sheet(220); s.solid(oval(110, 110, 88), "#ff9c4a", "#d2432a", INK, 4.5); s.solid(oval(110, 110, 62), "#ffbf6a", "#ea6a2c", None); s.solid(oval(110, 110, 30), "#fff0c0", "#ff9438", INK, 3); s.shine(76, 70, 20, 9, -42); return s
def burr():
    s = Sheet(200); r = random.Random(5); n = 13
    pts = [(100 + (88 if i % 2 == 0 else 50) * r.uniform(.94, 1.06) * math.cos(math.pi * i / n), 100 + (88 if i % 2 == 0 else 50) * r.uniform(.94, 1.06) * math.sin(math.pi * i / n)) for i in range(2 * n)]
    s.solid(poly(*pts), "#6a78d8", "#231a5e", "#140c36", 4.5)
    for i in range(0, 2 * n, 2): s.line(blob([(100 + (pts[i][0] - 100) * .5, 100 + (pts[i][1] - 100) * .5), (100 + (pts[i][0] - 100) * .88, 100 + (pts[i][1] - 100) * .88)], False), "#c9d6ff", 4, a=.85)
    s.solid(oval(100, 100, 36), "#8f9cf0", "#3a2c86", None); [s.fill(poly((x - 12, 88), (x + 12, 88 + d * 7), (x + 8, 104), (x - 8, 104)), "#ffffff") for x, d in ((84, 1), (116, -1))]; [s.fill(oval(x, 98, 4.5), "#140c36") for x in (86, 114)]; s.line(blob([(84, 118), (92, 112), (100, 118), (108, 112), (116, 118)], False), "#140c36", 4); return s
def bell():
    s = Sheet(200); s.solid(oval(100, 166, 17), "#c96a24", "#7c3414", INK, 4); b = blob([(100, 24), (136, 44), (148, 100), (172, 146), (100, 158), (28, 146), (52, 100), (64, 44)]); s.solid(b, "#ffe26a", "#e08a14", INK, 4.5); s.line(blob([(38, 134), (100, 144), (162, 134)], False), "#a85a10", 6); s.shine(72, 78, 8, 26, 14); s.line(oval(100, 22, 11), INK, 14); s.line(oval(100, 22, 11), "#ff5a62", 7); return s
def hole(open_):
    s = Sheet(240); s.solid(oval(120, 120, 104), "#ffe08a", "#b0641c", INK, 4.5); s.line(oval(120, 120, 84), "#8a4614", 4)
    k = oval(120, 96, 34); k.addPath(poly((104, 112), (136, 112), (152, 184), (88, 184))); s.line(k, INK, 9); s.c.drawPath(k, paint(shader=glow(120, 120, 80, "#ffffff", "#8ff0ff", "#6a4be0") if open_ else glow(120, 120, 80, "#fff0c0", "#ff9ce0", "#7a2cc0"))); [s.fill(oval(120 + 94 * math.cos(a), 120 + 94 * math.sin(a), 6), "#8a4614") for a in (.78, 2.35, 3.93, 5.5)]; s.shine(66, 62, 16, 8, -45); return s
def wisp():
    s = Sheet(200, 90); [s.line(blob(p, False), "#ffffff", w, a=a, blur=1.5) for p, w, a in (([(12, 60), (80, 44), (140, 56), (176, 40), (168, 18), (146, 26)], 9, .95), ([(34, 78), (100, 66), (160, 74)], 6, .7))]; return s
def star():
    s = Sheet(90); p = []
    for i in range(8): a = math.pi * i / 4 - math.pi / 2; k = 40 if i % 2 == 0 else 12; p.append((45 + k * math.cos(a), 45 + k * math.sin(a)))
    s.fill(poly(*p), "#ffffff", blur=4, a=.6); s.fill(poly(*p), "#ffffff"); return s
def drop():
    s = Sheet(50, 70); s.solid(blob([(25, 6), (38, 34), (40, 50), (25, 63), (10, 50), (12, 34)]), "#ffffff", "#8fc6f0", None, shade=.3); return s
def flake():
    s = Sheet(100); c = s.c
    for i in range(6): c.save(); c.rotate(60 * i, 50, 50); s.line(blob([(50, 50), (50, 8)], False), "#ffffff", 6); [s.line(blob([(50 - d * 11, y - 9), (50, y), (50 + d * 11, y - 9)], False), "#ffffff", 5) for y in (24, 36) for d in (1,)]; c.restore()
    return s

# ---- Frost

def fern(s, x, y, a, long, wide, r, depth=0):
    """One frond: a stem that curls, with smaller ones on both sides."""
    n = max(4, int(long / (9 if depth == 0 else 6))); px, py = x, y; curl = r.uniform(-.045, .045)
    for i in range(n):
        q = i / n; a += curl; nx, ny = px + math.cos(a) * long / n, py + math.sin(a) * long / n
        s.c.drawLine(px, py, nx, ny, paint("#ffffff", (.95 - .5 * q) * (1 if depth == 0 else .75), pen=wide * (1 - q * .8)))
        if depth < 2 and i > 0: [fern(s, nx, ny, a + d * r.uniform(.75, .95), long * (1 - q) * (.42 if depth == 0 else .36), wide * .55, r, depth + 1) for d in (-1, 1)]
        px, py = nx, ny

def frost(size=1024):
    """A sheet of frost that goes on over every edge: white, with more and less of it."""
    r = random.Random(8); s = Sheet(size); c = s.c
    for _ in range(46):
        x, y, a, long = r.uniform(0, size), r.uniform(0, size), r.uniform(0, 6.3), r.uniform(120, 300); seed = r.random()
        for ox in (-size, 0, size):
            for oy in (-size, 0, size):
                if -320 < x + ox < size + 320 and -320 < y + oy < size + 320: fern(s, x + ox, y + oy, a, long, 3.6, random.Random(seed))
    ferns = s.array()[..., 3] / 255.0; g = np.random.default_rng(4)
    def noise(sig): n = ndimage.gaussian_filter(g.standard_normal((size, size)), sig, mode="wrap"); return (n - n.min()) / (n.max() - n.min())
    grain = noise(1.1); cloud = noise(70); soft = ndimage.gaussian_filter(ferns, 7, mode="wrap"); al = .10 + .20 * cloud + .10 * grain + .42 * ferns + .22 * soft
    out = np.zeros((size, size, 4), np.uint8); out[..., :3] = 255; out[..., 3] = (np.clip(al, 0, .92) * 255).astype(np.uint8); return Image.fromarray(out, "RGBA")
def corner(size=512):
    """Thick frost for a corner of the window: it grows out of the top left."""
    r = random.Random(3); s = Sheet(size)
    for i in range(17): t = i / 16; x, y = (0, (1 - t * 2) * size * .8) if t < .5 else ((t * 2 - 1) * size * .8, 0); d = math.hypot(x, y) / size; fern(s, x, y, .1 + (math.pi / 2 - .2) * t if d < .1 else (r.uniform(-.3, .8) if t < .5 else r.uniform(.8, 1.9)), size * r.uniform(.45, .62) * (1 - d * .6), 5, r)
    a = s.array()[..., 3] / 255.0; yy, xx = np.mgrid[0:size, 0:size] / size; edge = np.clip(1 - np.minimum(np.hypot(xx, yy) * 1.05, 1), 0, 1) ** 1.4; rim = np.clip(1 - np.minimum(xx, yy) * 9, 0, 1) * np.clip(1.0 - np.maximum(xx, yy), 0, 1)
    al = np.clip(a * .95 * np.clip(1.25 - np.hypot(xx, yy), 0, 1) + edge * .62 + rim * .35, 0, .97); out = np.zeros((size, size, 4), np.uint8); out[..., :3] = 255; out[..., 3] = (al * 255).astype(np.uint8); return Image.fromarray(out, "RGBA")
def thaw():
    """The edge of the thaw: warm light to the left, a wet rim, and drops. Stretched to the height of the screen."""
    w, h = 300, 800; s = Sheet(w, h); r = random.Random(6); pts = [(190 + r.uniform(-34, 34), y) for y in range(-60, h + 80, 46)]; p = blob([(-60, -80)] + pts + [(-60, h + 80)])
    s.c.drawPath(p, paint(shader=across(0, 0, 230, 0, rgb("#ff8a3c", .92), rgb("#ffb35a", .80), rgb("#ffe2a0", .55)))); s.line(blob(pts, False), "#ffffff", 15, a=.95); s.line(blob([(x - 9, y) for x, y in pts], False), "#ffcf70", 6)
    for _ in range(26): x, y = r.uniform(30, 170), r.uniform(0, h); k = r.uniform(5, 13); s.fill(oval(x, y, k, k * 1.3), "#ffffff", a=.35); s.shine(x - k * .3, y - k * .4, k * .3, k * .4)
    return s

# ---- Logo and icon

FONT = str(APP / "assets/fonts/Grandstander.ttf")
def word(text, size):
    f = skia.Font(skia.Typeface.MakeFromFile(FONT), size); p = skia.Path(); x = 0
    for i, (g, wd) in enumerate(zip(f.textToGlyphs(text), f.getWidths(f.textToGlyphs(text)))):
        q = skia.Path(f.getPath(g)); q.transform(skia.Matrix().preTranslate(x, 9 * math.sin(i * 1.1)).preRotate(4 * math.sin(i * 1.7 + 1))); p.addPath(q); x += wd * .97
    return p, x
def logo():
    s = Sheet(1240, 430); p, wd = word("Skiddlefrost", 206); p.transform(skia.Matrix.Translate((1240 - wd) / 2, 262)); view = Image.open(OUT / "place/train.webp").convert("RGBA").resize((1720, 1075)).crop((240, 150, 1480, 580)); sh = skia.Image.fromarray(np.array(view), colorType=skia.kRGBA_8888_ColorType).makeShader(skia.TileMode.kClamp, skia.TileMode.kClamp, skia.SamplingOptions())
    s.line(p, "#12305e", 50, a=.35, blur=9); s.line(p, "#ffffff", 40); s.line(p, "#1d4a86", 15); s.c.drawPath(p, paint(shader=sh)); s.c.save(); s.c.clipPath(p, skia.ClipOp.kIntersect, True); s.c.translate(-4, -5); s.line(p, "#ffffff", 7, a=.55, blur=2); s.c.restore()
    b = p.computeTightBounds(); under = blob([(b.left() + 20, 338), (b.left() + 280, 362), (620, 340), (b.right() - 300, 360), (b.right() - 20, 318)], False); s.line(under, "#ffffff", 30); s.line(under, "#1d4a86", 15); s.c.drawPath(under, paint(shader=sh, pen=10)); return s
def scene(size, back=True, front=True):
    s = Sheet(512); c = s.c
    if back:
        v = Image.open(OUT / "place/lighthouse.webp").convert("RGBA"); q = v.resize((820, 512)).crop((250, 0, 762, 512)); fr = Image.open(OUT / "place/lighthouse-frost.webp").convert("RGBA").resize((820, 512), Image.BICUBIC).crop((250, 0, 762, 512)); fr.alpha_composite(Image.open(OUT / "glass/frost.webp").convert("RGBA").crop((0, 0, 640, 640)).resize((512, 512))); c.drawImage(skia.Image.fromarray(np.array(fr), colorType=skia.kRGBA_8888_ColorType), 0, 0)
        sh = skia.Image.fromarray(np.array(q), colorType=skia.kRGBA_8888_ColorType).makeShader(skia.TileMode.kClamp, skia.TileMode.kClamp, skia.SamplingOptions()); ln = blob([(-30, 210), (90, 330), (230, 396), (380, 372), (545, 250)], False); s.line(ln, "#ffffff", 84); s.line(ln, "#1d4a86", 60); c.drawPath(ln, paint(shader=sh, pen=52))
    if front:
        c.save(); c.translate(280, 356); c.rotate(-7); c.scale(1.28, 1.28); draw(c, T.sled("spoon"), -130, -112); draw(c, T.teasel("fast"), -150, -252)
        tail = blob([(-18, -202), (-58, -226), (-104, -206), (-142, -226)], False); c.save(); c.rotate(-13); s.line(tail, INK, 30); s.line(tail, "#e8354f", 23)
        for x, y in ((-44, -221), (-84, -211), (-120, -215)): s.line(blob([(x, y - 3), (x - 5, y + 3)], False), "#ffd9dc", 16)
        draw(c, T.bobble("berry"), -180, -264); c.translate(6, -172); c.rotate(-12); c.scale(.74, .74); draw(c, T.hat("berry"), -80, -96); c.restore(); c.restore()
    return s.image().resize((size, size), Image.LANCZOS)
def draw(c, sh, x, y): c.drawImage(sh.s.makeImageSnapshot(), x, y, skia.SamplingOptions(skia.CubicResampler.Mitchell()))

def icons():
    res = APP / "res/drawable-nodpi"; res.mkdir(parents=True, exist_ok=True); full = scene(512); shop = APP.parents[2] / "fastlane/metadata/android/en-US/images"; shop.mkdir(parents=True, exist_ok=True); full.convert("RGB").save(shop / "icon.png", optimize=True)
    scene(432, front=False).convert("RGB").save(res / "ic_launcher_background.webp", quality=90); f = scene(330, back=False); pad = Image.new("RGBA", (432, 432)); pad.alpha_composite(f, (50, 52)); pad.save(res / "ic_launcher_foreground.webp", quality=90)
    a = np.array(pad); lum = a[..., :3].mean(-1) / 255; m = np.zeros_like(a); m[..., :3] = 255; m[..., 3] = (a[..., 3] * np.clip(lum * 1.5 - .1, 0, 1)).astype(np.uint8); Image.fromarray(m).save(res / "ic_launcher_monochrome.webp", quality=90)

if __name__ == "__main__":
    want = set(sys.argv[1:]) or {"things", "frost", "logo", "icon"}
    if "things" in want:
        for f in (mallow, mug, steam, cup, burr, bell, wisp, star, drop, flake): save(f(), f"thing/{f.__name__}")
        save(hole(True), "thing/hole"); save(hole(False), "thing/hole2"); save(thaw(), "thing/thaw")
    if "frost" in want: save(frost(), "glass/frost", q=80); save(corner(), "glass/corner", q=80)
    if "logo" in want: save(logo(), "logo", 1000)
    if "icon" in want: icons()
