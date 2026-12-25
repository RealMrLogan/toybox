"""Paints the five places at night: soft and dark in the middle, so that the glass is the brightest thing there."""
import math
import numpy as np
from PIL import Image, ImageChops, ImageDraw, ImageFilter

W, H = 1600, 1000


def rgb(h): return tuple(int(h[i:i + 2], 16) for i in (1, 3, 5))

def sky(*stops):
    """Colours from top to bottom, evenly spaced, with a little noise against banding."""
    at = np.linspace(0, 1, len(stops)); y = np.linspace(0, 1, H)
    a = np.stack([np.interp(y, at, [rgb(s)[k] for s in stops]) for k in range(3)], 1)[:, None, :].repeat(W, 1)
    return Image.fromarray((a + np.random.default_rng(1).uniform(-.8, .8, a.shape)).clip(0, 255).astype("uint8"))

def light(im, layer, strength=1.0):
    """Adds a layer of light, as if both were lamps."""
    return ImageChops.screen(im, layer if strength == 1 else layer.point(lambda v: int(v * strength)))

def black(): return Image.new("RGB", (W, H))

def soft(layer, r):
    """A wide blur, done at a quarter of the size."""
    return layer.resize((W // 4, H // 4), Image.BILINEAR).filter(ImageFilter.GaussianBlur(r / 4)).resize((W, H), Image.BICUBIC)

def stars(im, n, seed, low=.6):
    l = black(); d = ImageDraw.Draw(l); rng = np.random.default_rng(seed)
    for _ in range(n):
        x, y, r = rng.uniform(0, W), rng.uniform(0, H * low) , rng.choice([1, 1, 1.6, 2.4]); v = int(rng.uniform(90, 230) * (1 - y / H))
        d.ellipse([x - r, y - r, x + r, y + r], fill=(v, v, min(255, v + 25)))
    return light(light(im, l), soft(l, 8), 1.0)

def bokeh(im, spots, strength=.5):
    """Lights out of focus: flat discs with a brighter rim, like drops of glass."""
    l = black()
    for x, y, r, c in spots:
        s = Image.new("RGB", (W, H)); d = ImageDraw.Draw(s); q = rgb(c)
        d.ellipse([x - r, y - r, x + r, y + r], fill=tuple(int(v * .55) for v in q), outline=q, width=max(2, int(r * .08)))
        l = ImageChops.screen(l, s)
    return light(im, l.filter(ImageFilter.GaussianBlur(3)), strength)

def shapes(im, colour, draw, blur=0):
    """Fills what draw makes with a colour; blurred for far away."""
    m = Image.new("L", (W, H)); draw(ImageDraw.Draw(m))
    if blur: m = m.filter(ImageFilter.GaussianBlur(blur))
    im = im.copy(); im.paste(Image.new("RGB", (W, H), rgb(colour)), (0, 0), m); return im

def glow(im, spots, wide=60, strength=1.0):
    l = black(); d = ImageDraw.Draw(l)
    for x, y, r, c in spots: d.ellipse([x - r, y - r, x + r, y + r], fill=rgb(c))
    return light(im, soft(l, wide), strength)

def dim_middle(im, tint, amount):
    """Sinks the middle, where the jar stands, into a dark colour."""
    y, x = np.mgrid[0:H, 0:W]; k = amount * np.exp(-(((x - W / 2) / (W * .3)) ** 4 + ((y - H * .52) / (H * .62)) ** 4))[..., None]
    return Image.fromarray((np.asarray(im) * (1 - k) + np.array(rgb(tint)) * k).clip(0, 255).astype("uint8"))


def rooftops():
    rng = np.random.default_rng(7)
    im = stars(sky("#141039", "#2a1a63", "#5a2a80", "#a8487e", "#e07a68"), 260, 2)
    for row, (base, colour, blur, size) in enumerate(((560, "#4a2a76", 4, 90), (680, "#33205f", 2, 130), (830, "#1d1442", 0, 190))):
        windows = []
        def town(d):
            x = -40
            while x < W + 40:
                w = size * rng.uniform(.8, 1.4); h = size * rng.uniform(.4, 1.1); top = base - h
                d.rectangle([x, top, x + w, H], fill=255)
                kind = rng.integers(3)
                if kind == 0: d.polygon([(x - size * .1, top), (x + w / 2, top - size * .55), (x + w + size * .1, top)], fill=255)
                elif kind == 1: d.polygon([(x - size * .08, top), (x + w * .2, top - size * .4), (x + w * .8, top - size * .4), (x + w + size * .08, top)], fill=255)
                else: d.pieslice([x, top - w / 2, x + w, top + w / 2], 180, 360, fill=255); d.rectangle([x + w / 2 - 3, top - w * .7, x + w / 2 + 3, top], fill=255)
                if rng.random() < .6: cx = x + w * rng.uniform(.65, .8); d.rectangle([cx, top - size * .6, cx + size * .13, top], fill=255)
                for wy in np.arange(top + size * .22, H - 30, size * .42):
                    for wx in np.arange(x + size * .16, x + w - size * .25, size * .34):
                        if rng.random() < .42: windows.append((wx, wy, size * .15, size * .22, rng.choice(["#ffcf6a", "#ffb04a", "#ffe3a0", "#ff9a5a"])))
                x += w + size * .06
        im = shapes(im, colour, town, blur)
        l = black(); d = ImageDraw.Draw(l)
        for x, y, w, h, c in windows: d.rounded_rectangle([x, y, x + w, y + h], w / 2.2, fill=tuple(int(v * (.5 + row * .2)) for v in rgb(c)))
        im = light(light(im, l.filter(ImageFilter.GaussianBlur(max(.6, blur)))), soft(l, 26), .8)
    # Paper-lantern strings, near and out of focus.
    spots = []
    for x0, x1, y, sag in ((-60, 620, 90, 130), (980, 1660, 70, 150)):
        pts = [(x0 + (x1 - x0) * t, y + sag * 4 * t * (1 - t)) for t in np.linspace(0, 1, 40)]
        im = shapes(im, "#1d1442", lambda d: d.line(pts, fill=255, width=4), 1)
        spots += [(*pts[i], 24, c) for i, c in zip(range(4, 38, 6), ["#ffc24a", "#ff7a6a", "#7ae0d0", "#ffd98a", "#c88aff", "#ff9a5a"])]
    return bokeh(glow(im, spots, 50, .9), spots, .95)

def pond():
    rng = np.random.default_rng(5)
    im = stars(sky("#071b3d", "#0d3560", "#1a5f86", "#4fa3b4", "#1c5d80"), 240, 4, .5)
    # Northern lights.
    x = np.arange(W); y = np.arange(H)[:, None]; add = np.zeros((H, W, 3))
    for mid, amp, c, ph in ((250, 60, (60, 255, 190), 0), (330, 80, (90, 170, 255), 1.7), (190, 50, (190, 110, 255), 3.1)):
        line = mid + amp * np.sin(x / 210 + ph) + amp * .5 * np.sin(x / 83 + ph * 2)
        up = np.clip(line - y, 0, None); a = np.exp(-up / 150) * (y < line) + np.exp(-((y - line) / 14) ** 2) * (y >= line)
        a *= .55 + .45 * np.sin(x / 13 + np.sin(x / 47) * 3) * .4 + .1
        add += a[..., None] * np.array(c) * .38
    im = light(im, Image.fromarray(add.clip(0, 255).astype("uint8")).filter(ImageFilter.GaussianBlur(3)))
    ice = 640
    im = shapes(im, "#2b6c92", lambda d: d.polygon([(0, ice), (0, 560), (220, 450), (420, 560), (640, 480), (900, 590), (1130, 440), (1380, 560), (1600, 470), (1600, ice)], fill=255), 3)
    im = shapes(im, "#b9e4f2", lambda d: [d.polygon([(px, py), (px - 60, py + 46), (px - 18, py + 32), (px + 14, py + 50), (px + 70, py + 48)], fill=255) for px, py in ((220, 450), (640, 480), (1130, 440))], 3)
    def pines(d, seed, base, size, gap):
        r = np.random.default_rng(seed); px = -20
        while px < W + 40:
            if abs(px - W / 2) > gap:
                h = size * r.uniform(.7, 1.3)
                for k in range(4): w = h * (.12 + .085 * k); t = base - h + h * .2 * k; d.polygon([(px, t), (px - w, t + h * .34), (px + w, t + h * .34)], fill=255)
                d.rectangle([px - 5, base - h * .2, px + 5, base], fill=255)
            px += size * r.uniform(.25, .6)
    im = shapes(im, "#134768", lambda d: pines(d, 1, ice + 6, 150, 60), 1.5)
    # The pond doubles what stands over it.
    up = im.crop((0, ice - (H - ice), W, ice)).transpose(Image.FLIP_TOP_BOTTOM).filter(ImageFilter.GaussianBlur(7))
    im.paste(Image.blend(up, Image.new("RGB", up.size, rgb("#0f4a70")), .45), (0, ice))
    im = shapes(im, "#d8f4ff", lambda d: d.line([(0, ice), (W, ice)], fill=150, width=4), 2)
    l = black(); d = ImageDraw.Draw(l)
    for _ in range(26): a, b = rng.uniform(0, W), rng.uniform(ice + 20, H); w = rng.uniform(60, 240); d.line([(a, b), (a + w, b + rng.uniform(-8, 8))], fill=(70, 120, 140), width=2)
    im = light(im, l.filter(ImageFilter.GaussianBlur(1.5)))
    im = shapes(im, "#dff4ff", lambda d: [d.ellipse([-300, 890, 480, 1200], fill=255), d.ellipse([1130, 880, 1950, 1200], fill=255)], 3)
    im = shapes(im, "#08304f", lambda d: pines(d, 3, 960, 420, 520), 1)
    return bokeh(im, [(rng.uniform(0, W), rng.uniform(0, H), rng.uniform(5, 20), "#cfefff") for _ in range(46)], .45)

def tower():
    rng = np.random.default_rng(9)
    im = sky("#1c0d2e", "#3a1846", "#6b2a4e", "#a34a3e", "#5a2438")
    im = glow(im, [(W * .5, H * .4, 330, "#ff9a3a")], 170, .55)
    def cog(d, x, y, r, teeth, hole=.62, turn=0, spokes=5):
        for i in range(teeth):
            a = turn + 2 * math.pi * i / teeth; b = math.pi / teeth * .55
            d.polygon([(x + math.cos(a + s * b * (1 if q < 1.05 else .7)) * r * q, y + math.sin(a + s * b * (1 if q < 1.05 else .7)) * r * q) for s, q in ((-1, .95), (-1, 1.13), (1, 1.13), (1, .95))], fill=255)
        d.ellipse([x - r, y - r, x + r, y + r], fill=255); h = r * hole; d.ellipse([x - h * 1.25, y - h * 1.25, x + h * 1.25, y + h * 1.25], fill=0)
        for i in range(spokes): a = turn + 2 * math.pi * i / spokes; d.line([x, y, x + math.cos(a) * r * .9, y + math.sin(a) * r * .9], fill=255, width=int(r * .13))
        d.ellipse([x - r * .24, y - r * .24, x + r * .24, y + r * .24], fill=255); d.ellipse([x - r * .1, y - r * .1, x + r * .1, y + r * .1], fill=0)
    im = shapes(im, "#7c3850", lambda d: [cog(d, 330, 190, 190, 16), ], 7); im = shapes(im, "#7c3850", lambda d: cog(d, 1330, 760, 240, 18, turn=.1), 7)
    im = shapes(im, "#5a2648", lambda d: cog(d, 1290, 220, 230, 18, turn=.2), 4); im = shapes(im, "#5a2648", lambda d: cog(d, 240, 640, 260, 20), 4)
    # The clock's face, seen from behind, with the evening coming through.
    x, y, r = W / 2, 420, 340
    im = shapes(im, "#e88a4a", lambda d: d.ellipse([x - r, y - r, x + r, y + r], fill=70), 5)
    im = shapes(im, "#46203f", lambda d: d.ellipse([x - r, y - r, x + r, y + r], outline=255, width=26), 2)
    im = shapes(im, "#46203f", lambda d: [d.line([x + math.cos(a) * r * .8, y + math.sin(a) * r * .8, x + math.cos(a) * r * .95, y + math.sin(a) * r * .95], fill=255, width=20) for a in np.arange(12) * math.pi / 6], 2)
    im = shapes(im, "#2b1233", lambda d: [cog(d, 40, 900, 270, 18), ], 1); im = shapes(im, "#2b1233", lambda d: cog(d, 1580, 930, 300, 20, turn=.1), 1); im = shapes(im, "#2b1233", lambda d: cog(d, 1530, 40, 150, 14, turn=.1), 1); im = shapes(im, "#2b1233", lambda d: cog(d, 60, 60, 130, 12), 1)
    im = shapes(im, "#2b1233", lambda d: [d.rectangle([0, 965, W, H], fill=255)] + [d.line([(k, 0), (k, h)], fill=255, width=5) for k, h in ((470, 300), (1120, 380), (1010, 160))] + [d.rounded_rectangle([k - 17, h, k + 17, h + 80], 12, fill=255) for k, h in ((470, 300), (1120, 380), (1010, 160))], 1)
    return bokeh(im, [(rng.uniform(0, W), rng.uniform(0, H), rng.uniform(4, 22), rng.choice(["#ffc46a", "#ff9a4a", "#ffe0a0"])) for _ in range(40)], .5)

def lagoon():
    rng = np.random.default_rng(3)
    im = sky("#1f9fb0", "#0f6f98", "#0b4a80", "#0a2f66", "#0a1c47")
    rays = black(); d = ImageDraw.Draw(rays)
    for x, w, v in ((120, 90, 70), (380, 60, 90), (560, 130, 60), (860, 70, 95), (1050, 150, 60), (1330, 80, 85), (1500, 60, 60)): d.polygon([(x, -20), (x + w, -20), (x + w * 2.6 - 260 + (x - 800) * .25, H * .95), (x - w * .8 - 260 + (x - 800) * .25, H * .95)], fill=(v, int(v * 1.5), int(v * 1.4)))
    fall = Image.fromarray((np.linspace(255, 0, H)[:, None].repeat(W, 1)).astype("uint8")); rays = ImageChops.multiply(soft(rays, 24), Image.merge("RGB", [fall] * 3))
    im = light(im, rays)
    def rocks(d, seed, base, tall, gap):
        r = np.random.default_rng(seed)
        for x in np.arange(-60, W + 60, tall * .55):
            k = min(1, abs(x - W / 2) / gap); h = tall * k * r.uniform(.6, 1.1) + 20; w = tall * r.uniform(.5, .8); d.ellipse([x - w, base - h, x + w, base + h * 2], fill=255)
    def branch(d, x, y, a, l, w, deep):
        ex, ey = x + math.cos(a) * l, y + math.sin(a) * l; d.line([x, y, ex, ey], fill=255, width=int(w)); q = w * .62; d.ellipse([ex - q, ey - q, ex + q, ey + q], fill=255)
        if deep: [branch(d, ex, ey, a + s, l * .74, w * .8, deep - 1) for s in (-.5, .38)]
    def weed(d, x, tall, seed):
        pts = [(x + math.sin(t * 7 + seed) * 22 * t, H - tall * t) for t in np.linspace(0, 1, 30)]
        for i, (a, b) in enumerate(pts[::2]): r = 17 * (1 - i / 17) + 4; d.ellipse([a - r, b - r * 2.1, a + r, b + r * 2.1], fill=255)
    im = shapes(im, "#0d5a86", lambda d: rocks(d, 1, 860, 260, 500), 7)
    im = shapes(im, "#0e4676", lambda d: [branch(d, 360, 900, -1.5, 120, 34, 3), branch(d, 1260, 880, -1.65, 130, 34, 3)], 4)
    im = shapes(im, "#0a2f60", lambda d: rocks(d, 2, 980, 260, 700), 2)
    im = shapes(im, "#7a3f9a", lambda d: [branch(d, 170, 960, -1.45, 110, 32, 3)], 1.5); im = shapes(im, "#b04a86", lambda d: [branch(d, 1440, 960, -1.7, 105, 32, 3)], 1.5)
    im = shapes(im, "#06224a", lambda d: [weed(d, x, t, i) for i, (x, t) in enumerate(((40, 520), (95, 380), (285, 260), (1560, 560), (1500, 400), (1330, 240)))], 1)
    lamps = [(170, 640, 7, "#ffb0f0"), (260, 560, 6, "#a0ffe8"), (1440, 660, 8, "#a0ffe8"), (1340, 600, 6, "#ffd0f8"), (80, 760, 6, "#a0ffe8"), (1530, 780, 7, "#ffb0f0")]
    im = glow(glow(im, lamps, 5), lamps, 46, 1)
    return bokeh(im, [(rng.uniform(0, W), rng.uniform(0, H), rng.uniform(5, 26), "#a8f4ff") for _ in range(44)], .42)

def harbour():
    rng = np.random.default_rng(12)
    im = stars(sky("#231a5c", "#4a3a9a", "#8a5ab8", "#e08ab4", "#ffc0a0"), 180, 6, .5)
    im = glow(im, [(W * .5, H * .86, 260, "#ffd0a0")], 150, .5)
    def cloud(d, x, y, s, seed):
        r = np.random.default_rng(seed)
        for i in range(11): k = (i - 5) / 5; q = s * (.42 * (1 - k * k) + .16) * r.uniform(.8, 1.15); d.ellipse([x + k * s * 1.25 - q, y - q, x + k * s * 1.25 + q, y + q * .8], fill=255)
    im = shapes(im, "#b07ac8", lambda d: [cloud(d, x, y, s, i) for i, (x, y, s) in enumerate(((180, 420, 130), (1420, 360, 150), (760, 300, 90)))], 10)
    def ship(d, x, y, s):
        d.pieslice([x - s, y - s * .8, x + s, y + s * .5], 0, 180, fill=255)
        d.rectangle([x - 3, y - s * 1.7, x + 3, y - s * .1], fill=255); d.polygon([(x + 8, y - s * 1.6), (x + 8, y - s * .3), (x + s * .8, y - s * .3)], fill=255); d.polygon([(x - 8, y - s * 1.35), (x - 8, y - s * .3), (x - s * .6, y - s * .3)], fill=255)
    def balloon(d, x, y, s): d.ellipse([x - s, y - s, x + s, y + s], fill=255); d.polygon([(x - s * .8, y + s * .55), (x + s * .8, y + s * .55), (x + s * .2, y + s * 1.4), (x - s * .2, y + s * 1.4)], fill=255); d.rectangle([x - s * .2, y + s * 1.55, x + s * .2, y + s * 1.85], fill=255)
    im = shapes(im, "#6a4aa8", lambda d: [ship(d, 1240, 560, 90), balloon(d, 330, 250, 58), balloon(d, 1180, 170, 38)], 2.5)
    im = shapes(im, "#d890c4", lambda d: [cloud(d, x, y, s, 20 + i) for i, (x, y, s) in enumerate(((60, 700, 230), (560, 790, 210), (1080, 760, 230), (1560, 700, 250)))], 7)
    im = shapes(im, "#46318c", lambda d: [ship(d, 230, 640, 150)], 1)
    lamps = [(230 - 120, 660, 9, "#ffd27a"), (230 + 120, 660, 9, "#ffd27a"), (1240, 580, 7, "#ffd27a"), (330, 330, 8, "#ffb06a")]
    im = glow(glow(im, lamps, 5), lamps, 44, 1)
    im = shapes(im, "#f4b4cc", lambda d: [cloud(d, x, y, s, 40 + i) for i, (x, y, s) in enumerate(((-30, 930, 290), (420, 1000, 230), (820, 1040, 230), (1230, 990, 250), (1640, 920, 300)))], 5)
    return bokeh(im, [(rng.uniform(0, W), rng.uniform(0, H), rng.uniform(5, 24), rng.choice(["#ffd8b0", "#ffc0e0", "#c8b0ff"])) for _ in range(40)], .4)


def every():
    for f, tint, dark in ((rooftops, "#130c38", .4), (pond, "#06203f", .5), (tower, "#24102e", .62), (lagoon, "#072350", .4), (harbour, "#2b1d66", .72)):
        yield f.__name__, dim_middle(f(), tint, dark)
