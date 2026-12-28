"""What the tracks stand on: a rug, a tablecloth, a train table, garden slabs, a quilt and a cat's corner.

Each picture is one quarter of a table, with the middle of the table in its top left corner. The game mirrors it to all sides,
which keeps it sharp. Everything here is in the game's own units.
"""
import math

import numpy as np
from PIL import Image, ImageDraw, ImageFilter

WIDE, HIGH = 36, 24                     # units
SIZE = (2048, 1365)
OVER = 2                                # drawn this much larger, for smooth edges
K = SIZE[0] * OVER / WIDE


def rgb(c):
    return tuple(int(c[i:i + 2], 16) for i in (1, 3, 5))


def mix(a, b, t):
    return tuple(round(x + (y - x) * t) for x, y in zip(rgb(a), rgb(b)))


class Sheet:
    def __init__(self, color):
        self.img = Image.new('RGB', (SIZE[0] * OVER, SIZE[1] * OVER), color)
        self.d = ImageDraw.Draw(self.img)

    def box(self, x, y, w, h, color, r=0.0):
        self.d.rounded_rectangle([x * K, y * K, (x + w) * K, (y + h) * K], r * K, fill=color)

    def oval(self, x, y, rx, ry, color):
        self.d.ellipse([(x - rx) * K, (y - ry) * K, (x + rx) * K, (y + ry) * K], fill=color)

    def shape(self, points, color):
        self.d.polygon([(x * K, y * K) for x, y in points], fill=color)

    def line(self, points, wide, color):
        self.d.line([(x * K, y * K) for x, y in points], fill=color, width=max(1, round(wide * K)), joint='curve')

    def star(self, x, y, r, color, n=4, inner=0.3, turn=0.0):
        self.shape([(x + math.sin(turn + math.pi * i / n) * (r if i % 2 == 0 else r * inner), y - math.cos(turn + math.pi * i / n) * (r if i % 2 == 0 else r * inner)) for i in range(2 * n)], color)

    def leaf(self, x, y, long, wide, turn, color):
        pts = [(math.sin(math.pi * t / 12) * wide / 2 * s, -long * (t / 12)) for s, ts in ((1, range(13)), (-1, range(12, -1, -1))) for t in ts]
        c, n = math.cos(turn), math.sin(turn)
        self.shape([(x + px * c - py * n, y + px * n + py * c) for px, py in pts], color)

    def done(self, grain=None, dusk=0.10):
        """Down to its real size, with [grain] (a factor for each pixel) and darker away from the middle."""
        a = np.asarray(self.img.resize(SIZE, Image.BOX), np.float32)
        y, x = np.mgrid[0:SIZE[1], 0:SIZE[0]].astype(np.float32)
        x *= WIDE / SIZE[0]; y *= HIGH / SIZE[1]
        f = 1.03 - dusk * np.clip(np.hypot(x / 27, y / 18) - 0.35, 0, 1.2)
        if grain is not None:
            f = f * grain(x, y)
        return Image.fromarray(np.clip(a * f[..., None], 0, 255).astype(np.uint8))


def rough(seed, cells, amount):
    """Smooth noise, about 1."""
    def f(x, y):
        small = np.random.default_rng(seed).random((max(2, int(cells * HIGH / WIDE)), cells)) * 255
        big = np.asarray(Image.fromarray(small.astype(np.uint8)).resize(SIZE, Image.BICUBIC), np.float32) / 255
        return 1 + amount * (big - 0.5)
    return f


def weave(step, amount):
    """Threads over and under each other."""
    def f(x, y):
        i, j = np.floor(x / step), np.floor(y / step)
        u, v = x / step - i - 0.5, y / step - j - 0.5
        over = ((i + j) % 2) == 0
        return 1 + amount * (np.where(over, np.cos(u * 2.8), np.cos(v * 2.8)) - 0.75) + amount * 0.35 * np.where(over, 1, -1)
    return f


def both(*fs):
    def f(x, y):
        out = 1
        for g in fs:
            out = out * g(x, y)
        return out
    return f


def planks(s, x0, y0, colors, high=2.6, seed=5):
    """A wooden floor from (x0, y0) on, under what is drawn after it."""
    rnd = np.random.default_rng(seed)
    y = y0
    while y < HIGH:
        x = x0 - rnd.random() * 6
        while x < WIDE:
            w = 7 + rnd.random() * 6
            c = colors[rnd.integers(len(colors))]
            s.box(x, y, w, high, c)
            for _ in range(5):
                gy = y + 0.2 + rnd.random() * (high - 0.4); gx = x + rnd.random() * w * 0.5
                s.line([(gx + t * w * 0.09, gy + 0.05 * math.sin(t * 1.3 + gx)) for t in range(6)], 0.035, tuple(int(v * 0.93) for v in c))
            s.box(x + w - 0.06, y, 0.06, high, tuple(int(v * 0.72) for v in c))
            x += w
        s.box(x0, y + high - 0.06, WIDE, 0.06, tuple(int(v * 0.72) for v in colors[0]))
        y += high


def soft(s, draw, strength=70, blur=0.35):
    """A shadow round the edge of a cloth, drawn at a quarter of the size."""
    q = 8
    m = Image.new('L', (s.img.width // q, s.img.height // q), 0)
    draw(ImageDraw.Draw(m), K / q)
    m = m.filter(ImageFilter.GaussianBlur(blur * K / q)).resize(s.img.size, Image.BILINEAR).point(lambda v: v * strength // 255)
    s.img.paste(Image.new('RGB', s.img.size, (40, 20, 25)), (0, 0), m)
    s.d = ImageDraw.Draw(s.img)


def rug():
    s = Sheet(rgb('#B98357'))
    planks(s, 0, 0, [rgb(c) for c in ('#BC875A', '#B47D50', '#C49063')])
    ex, ey = 27.5, 17.2
    soft(s, lambda d, k: d.rectangle([-9, -9, (ex + 0.6) * k, (ey + 0.35) * k], fill=255), 110)
    for i in range(70):                 # its fringe
        y = 0.12 + i * 0.25
        if y < ey:
            s.line([(ex - 0.2, y), (ex + 0.9, y + 0.09 * math.sin(i * 2.1))], 0.1, rgb('#F3E3C3'))
    bands = [(0, '#2F6E73'), (0.55, '#F3E3C3'), (0.9, '#E2A33A'), (2.3, '#F3E3C3'), (2.6, '#E9C9A0')]
    for inset, c in bands:
        s.box(-3, -3, ex - inset + 3, ey - inset + 3, rgb(c), 0.0)
    for i in range(20):                 # triangles in the border
        x = i * 1.4
        if x < ex - 2.6:
            s.shape([(x, ey - 2.15), (x + 0.7, ey - 1.05), (x + 1.4, ey - 2.15)], rgb('#C9553F'))
        if x < ey - 2.6:
            s.shape([(ex - 2.15, x), (ex - 1.05, x + 0.7), (ex - 2.15, x + 1.4)], rgb('#C9553F'))
    a, b = '#E9C9A0', '#DFB98B'
    for i in range(6):                  # big quiet diamonds
        for j in range(4):
            x, y = i * 4.9, j * 4.9
            if x < ex - 5 and y < ey - 4.5:
                s.shape([(x, y - 2.45), (x + 2.45, y), (x, y + 2.45), (x - 2.45, y)], rgb(b))
                s.shape([(x, y - 1.25), (x + 1.25, y), (x, y + 1.25), (x - 1.25, y)], rgb('#C9553F' if (i + j) % 2 == 0 else '#2F6E73'))
                s.shape([(x, y - 0.55), (x + 0.55, y), (x, y + 0.55), (x - 0.55, y)], rgb('#F3E3C3'))
            if x + 2.45 < ex - 4 and y + 2.45 < ey - 4:
                s.star(x + 2.45, y + 2.45, 0.62, rgb('#E2A33A'), 4, 0.25)
    inside = lambda x, y: (x < ex) & (y < ey)
    w = weave(0.17, 0.13)
    return s.done(lambda x, y: np.where(inside(x, y), w(x, y), 1) * rough(1, 90, 0.05)(x, y))


def breakfast():
    s = Sheet(rgb('#F7F1E2'))
    n = 1.5
    for i in range(25):                 # gingham
        for j in range(17):
            k = (i % 2) + (j % 2)
            c = ['#F8F3E6', '#C3DDE8', '#8FBDD3'][k]
            s.box(i * n - n / 2, j * n - n / 2, n, n, rgb(c))
    x0, y0 = 26.2, 16.4                 # and a hem with lemons on it
    s.box(x0, -1, 3.2, y0 + 4.2, rgb('#FBF6EA')); s.box(-1, y0, x0 + 4.2, 3.2, rgb('#FBF6EA'))
    for a in (0.25, 2.75):
        s.box(x0 + a, -1, 0.2, y0 + a + 1.2, rgb('#F2B632')); s.box(-1, y0 + a, x0 + a + 1.2, 0.2, rgb('#F2B632'))
    def lemon(x, y, t):
        s.leaf(x, y, 1.0, 0.45, t + 0.9, rgb('#5FA05C')); s.leaf(x, y, 1.0, 0.45, t - 0.9, rgb('#7DB86A'))
        s.leaf(x + 0.72 * math.sin(t), y - 0.72 * math.cos(t), -1.5, 1.35, t, rgb('#F7C93E'))
    for i in range(10):
        if i * 2.9 + 1.4 < x0:
            lemon(i * 2.9 + 1.4, y0 + 1.6, math.pi / 2 if i % 2 else -math.pi / 2)
        if i * 2.9 + 1.4 < y0:
            lemon(x0 + 1.6, i * 2.9 + 1.4, 0 if i % 2 else math.pi)
    s.star(x0 + 1.6, y0 + 1.6, 1.0, rgb('#F08A35'), 6, 0.5)
    s.box(x0 + 3.2, -1, 20, 40, rgb('#E7DCC4')); s.box(-1, y0 + 3.2, 60, 20, rgb('#E7DCC4'))
    return s.done(both(weave(0.11, 0.09), rough(2, 60, 0.05)), 0.07)


def railway():
    s = Sheet(rgb('#8CBF63'))
    rnd = np.random.default_rng(3)
    def hill(x, y, rx, ry, colors):
        for k, c in enumerate(colors):
            f = 1 - k * 0.27
            s.shape([(x + rx * f * math.cos(a) * (1 + 0.05 * math.sin(3 * a + x)), y + ry * f * math.sin(a) * (1 + 0.06 * math.cos(2 * a + y))) for a in np.linspace(0, 2 * math.pi, 90)], rgb(c))
    hill(0, 0, 11.5, 7.5, ['#9ACB70', '#A8D57E'])
    hill(18.5, 4.0, 6.0, 4.0, ['#7FB458', '#73A94F'])
    hill(8.0, 14.5, 6.0, 3.6, ['#A8D57E', '#B8DF90'])
    for (x, y, w, h, t, a, b) in ((13.2, 9.2, 6.4, 4.4, 0, '#E6C766', '#DBB850'), (21.0, 12.3, 5.4, 4.0, 1, '#C98F5B', '#BD8250'), (22.6, 4.9, 3.6, 3.4, 0, '#E6C766', '#DBB850')):
        s.box(x, y, w, h, rgb(a), 0.5)  # fields with their furrows
        for k in range(1, int((h if t == 0 else w) / 0.7)):
            if t == 0: s.box(x + 0.3, y + k * 0.7, w - 0.6, 0.22, rgb(b), 0.1)
            else: s.box(x + k * 0.7, y + 0.3, 0.22, h - 0.6, rgb(b), 0.1)
    river = [(2 + t * 0.7, 18.4 + 0.9 * math.sin(t * 0.33)) for t in range(33)]
    s.line(river, 1.9, rgb('#F2E7B8')); s.line(river, 1.45, rgb('#5DB4D6'))
    for t in range(1, 32, 4):
        x, y = river[t]
        s.line([(x - 0.5, y), (x, y - 0.14), (x + 0.5, y)], 0.09, rgb('#BFE6F2'))
    for _ in range(150):
        x, y = rnd.random() * 27, rnd.random() * 17
        if rnd.random() < 0.6:
            s.leaf(x, y, 0.42, 0.16, -0.4, rgb('#78AE51')); s.leaf(x, y, 0.42, 0.16, 0.4, rgb('#78AE51'))
        else:
            for a in range(5): s.oval(x + 0.13 * math.cos(a * 1.256), y + 0.13 * math.sin(a * 1.256), 0.09, 0.09, rgb('#FFFBEA'))
            s.oval(x, y, 0.08, 0.08, rgb('#F7C23C'))
    ex, ey = 27.6, 20.2                 # the wooden rim, and the floor
    s.box(ex, -1, 30, 40, rgb('#7A5A48')); s.box(-1, ey, 60, 20, rgb('#7A5A48'))
    s.box(ex, -1, 2.0, ey + 3, rgb('#D9A066')); s.box(-1, ey, ex + 3, 2.0, rgb('#D9A066'))
    s.box(ex, -1, 0.2, ey + 1.2, rgb('#A97845')); s.box(-1, ey, ex + 1.2, 0.2, rgb('#A97845'))
    s.line([(ex, ey), (ex + 2, ey + 2)], 0.08, rgb('#A97845'))
    return s.done(rough(4, 40, 0.07))


def garden():
    s = Sheet(rgb('#8DA25A'))
    rnd = np.random.default_rng(12)
    cols = ['#E3C59A', '#D9B98C', '#E9D0A8', '#DDBB93', '#D3B183']
    y = 0; r = 0
    while y < 16.5:                     # big slabs with moss between them
        h = 4.1; x = -2.6 if r % 2 else 0
        while x < 26:
            w = 5.2
            j = [rnd.random() * 0.16 for _ in range(4)]
            c = cols[rnd.integers(5)]
            s.box(x + 0.16 + j[0], y + 0.16 + j[1], w - 0.32 - j[0] - j[2], h - 0.32 - j[1] - j[3], tuple(int(v * 0.84) for v in rgb(c)), 0.45)
            s.box(x + 0.16 + j[0], y + 0.12 + j[1], w - 0.36 - j[0] - j[2], h - 0.40 - j[1] - j[3], rgb(c), 0.45)
            for _ in range(9):
                a, b = x + 0.6 + rnd.random() * (w - 1.2), y + 0.6 + rnd.random() * (h - 1.2)
                s.oval(a, b, 0.05 + 0.06 * rnd.random(), 0.05, tuple(int(v * 0.90) for v in rgb(c)))
            x += w
        y += h; r += 1
    for _ in range(2600):               # the lawn round it
        x, y = rnd.random() * WIDE, rnd.random() * HIGH
        edge = max((x - 26.2) / 1.0, (y - 16.6) / 1.0)
        if edge > rnd.random() * 0.8 - 0.3:
            s.leaf(x, y + 0.3, 0.75, 0.2, (rnd.random() - 0.5) * 1.2, rgb(['#6E9A45', '#7DAA4E', '#8FBB5B', '#5F8A3C'][rnd.integers(4)]))
    for _ in range(26):
        x, y = rnd.random() * 27, rnd.random() * 17.5
        for k in range(3):
            a = k * 2.09 + x; s.leaf(x, y, 0.5, 0.32, a, rgb('#6E9A45'))
    return s.done(both(rough(6, 200, 0.07), rough(7, 24, 0.09)))


def bedtime():
    s = Sheet(rgb('#26306E'))
    n = 5.2
    colors = ['#2C3880', '#38449A', '#4A3F92', '#2A5088']
    def moon(x, y, r, c, back):
        s.oval(x, y, r, r, rgb(c)); s.oval(x + r * 0.45, y - r * 0.25, r * 0.85, r * 0.85, rgb(back))
    for i in range(6):
        for j in range(4):
            x, y = i * n - n / 2, j * n - n / 2; c = colors[(i * 2 + j * 3 + i * j) % 4]
            s.box(x, y, n, n, rgb(c))
            cx, cy = x + n / 2, y + n / 2; k = (i + 2 * j) % 4 if i and j else (i + j) % 2  # those on the fold have to look the same mirrored
            if k == 0:
                s.star(cx, cy, 1.5, rgb('#F2D06B'), 5, 0.48); s.star(cx, cy, 0.8, rgb('#FBE7A6'), 5, 0.48)
            elif k == 1:
                for a, b in ((-1, -1), (1, 1), (1, -1), (-1, 1)): s.oval(cx + a * 1.1, cy + b * 1.1, 0.42, 0.42, rgb('#7D8BE0'))
                s.oval(cx, cy, 0.42, 0.42, rgb('#F0A3D0'))
            elif k == 2:
                moon(cx, cy, 1.45, '#C9D3FF', c)
            else:
                for a in range(4): s.shape([(cx, cy), (cx + 1.7 * math.cos(a * math.pi / 2), cy + 1.7 * math.sin(a * math.pi / 2)), (cx + 1.7 * math.cos(a * math.pi / 2 + 0.785) * 0.72, cy + 1.7 * math.sin(a * math.pi / 2 + 0.785) * 0.72)], rgb('#7FE0D0' if a % 2 else '#5AA9C4'))
    for i in range(7):                  # stitches
        for t in range(120):
            a = t * 0.42
            for e in (0.22, -0.22):
                if a < 26: s.box(a, i * n - n / 2 + e - 0.03, 0.24, 0.06, rgb('#98A6F0'))
                if a < 18: s.box(i * n - n / 2 + e - 0.03, a, 0.06, 0.24, rgb('#98A6F0'))
    ex, ey = 5.5 * n - 0.0, 3.5 * n
    s.box(ex, -1, 1.4, ey + 2.4, rgb('#F0A3D0')); s.box(-1, ey, ex + 2.4, 1.4, rgb('#F0A3D0'))
    s.box(ex + 1.4, -1, 20, 40, rgb('#1D2458')); s.box(-1, ey + 1.4, 60, 20, rgb('#1D2458'))
    def puffy(x, y):
        u, v = ((x + n / 2) / n) % 1, ((y + n / 2) / n) % 1
        e = np.minimum(np.minimum(u, 1 - u), np.minimum(v, 1 - v)) * n
        lit = np.where(u < 0.5, 1, -1) * np.clip(1 - np.minimum(u, 1 - u) * n / 0.8, 0, 1) * 0.10
        return (1 - 0.30 * np.exp(-(e / 0.28) ** 2)) * (1 + lit)
    return s.done(both(puffy, rough(8, 30, 0.08)), 0.22)


def basket():
    s = Sheet(rgb('#C99A66'))
    planks(s, 0, 0, [rgb(c) for c in ('#CFA06B', '#C69560', '#D8AC78')], seed=9)
    soft(s, lambda d, k: d.ellipse([-26.3 * k, -16.9 * k, 26.3 * k, 16.9 * k], fill=255), 110)
    rings = ['#2E7D78', '#F4E6C8', '#E8A838', '#F4E6C8', '#D4604A', '#F4E6C8', '#2E7D78', '#89B9A6', '#F4E6C8', '#E8A838', '#D4604A', '#F4E6C8', '#89B9A6']
    for k in range(26):                 # a braided rug, round after round
        c = rgb(rings[k // 2 % len(rings)])
        s.oval(0, 0, 26 - k, max(0.1, 16.6 - k * 0.64), c)
    def braid(x, y):
        inside = (x / 26) ** 2 + (y / 16.6) ** 2 < 1
        r = 26 * (1 - np.hypot(x / 26, y / 16.6)); a = np.arctan2(y / 16.6, x / 26)
        f = r % 1
        lob = np.cos(a * 150 + np.where(np.floor(r) % 2 == 0, 1, -1) * f * 3.0)
        return np.where(inside, (1 - 0.22 * np.exp(-(np.minimum(f, 1 - f) / 0.10) ** 2)) * (0.97 + 0.055 * lob), 1)
    return s.done(both(braid, rough(10, 80, 0.05)))


def road():
    """Beside each other: plastic, a slot with its two metal strips, kerb stripes, and white. It repeats downwards."""
    w, h = 512, 256
    rnd = np.random.default_rng(1)
    a = np.ones((h, w, 3), np.float32) * 255
    grit = rnd.random((h, w // 2, 1)) * 14
    a[:, :w // 2] = 232 + grit
    y = np.arange(h)[:, None, None]
    a[:, :w // 2] *= np.where((y < 3) | (y > h - 3), 0.80, 1)       # where two pieces click together
    for cx in (0.09, 0.41):
        for cy in (14, h - 14):
            yy, xx = np.mgrid[0:h, 0:w // 2]
            a[:, :w // 2][np.hypot(xx - cx * w, (yy - cy)) < 5] *= 0.86
    x0, x1 = int(w * 0.5), int(w * 0.7)
    u = (np.arange(x0, x1) - w * 0.515) / (w * 0.17)                # 0 to 1 across the slot
    col = np.where(np.abs(u - 0.5) < 0.13, 26, np.where(np.abs(u - 0.5) < 0.40, 214, 120)).astype(np.float32)
    col = np.where(np.abs(np.abs(u - 0.5) - 0.30) < 0.04, 246, col)
    a[:, x0:x1] = col[None, :, None] * np.array([1.0, 0.985, 0.95])
    x2 = int(w * 0.85)
    stripe = (np.arange(h) // (h // 8)) % 2 == 0
    a[:, x1:x2] = np.where(stripe[:, None, None], 255, np.array([255, 250, 240]))
    a[stripe, x1:x2] = [255, 255, 255]
    img = np.clip(a, 0, 255).astype(np.uint8)
    # Kerbs take their colour from the game, except the light stripes: those are marked with alpha.
    alpha = np.full((h, w), 255, np.uint8)
    alpha[~stripe, x1:x2] = 0
    return Image.fromarray(np.dstack([img, alpha]), 'RGBA')


TABLES = [rug, breakfast, railway, garden, bedtime, basket]
