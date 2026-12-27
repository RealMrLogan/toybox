"""Turns flat shapes into tube-lined tiles: a raised line of clay round each colour, and shiny glaze that lies deeper along the lines.

Draw on a Slab in any units; finish() bakes it. The same drawing can be baked without glaze, as bare clay, for what is still asleep.
Needs skia-python, numpy, scipy and Pillow.
"""
import math
import numpy as np, skia
from PIL import Image
from scipy import ndimage as nd

CREAM, INK, GOLD = "#fff3d8", "#1d2a55", "#e9b23c"
CLAY, CLAY_LINE = "#d79a72", "#f0c9a4"

def rgb(h): return tuple(int(h[i:i + 2], 16) / 255 for i in (1, 3, 5))
def col(h, a=1.0): r, g, b = rgb(h); return skia.Color4f(r, g, b, a)
def mix(a, b, k): return "#" + "".join(f"{round(255 * (x + (y - x) * k)):02x}" for x, y in zip(rgb(a), rgb(b)))
def light(h, k): return mix(h, "#ffffff", k)
def dark(h, k): return mix(h, "#0a0f2e", k)

# ---- Shapes

def oval(x, y, rx, ry, turn=0):
    p = skia.Path(); p.addOval(skia.Rect(x - rx, y - ry, x + rx, y + ry))
    return moved(p, turn, x, y)
def disc(x, y, r): return oval(x, y, r, r)
def box(x, y, w, h, r=0): p = skia.Path(); p.addRoundRect(skia.Rect(x, y, x + w, y + h), r, r); return p
def moved(p, turn=0, x=0, y=0, dx=0, dy=0, sx=1, sy=None):
    if not (turn or dx or dy or sx != 1 or sy not in (None, 1)): return p
    m = skia.Matrix(); m.setTranslate(x + dx, y + dy); m.preRotate(turn); m.preScale(sx, sx if sy is None else sy); m.preTranslate(-x, -y); q = skia.Path(); p.transform(m, q); return q
def svg(d):
    """A path as in SVG: M L C Q Z, absolute."""
    p = skia.Path(); t = d.replace(",", " ").split(); i = 0; cmd = None
    def take(n): nonlocal i; v = [float(x) for x in t[i:i + n]]; i += n; return v
    while i < len(t):
        if t[i] in "MLCQZ": cmd = t[i]; i += 1
        if cmd == "M": p.moveTo(*take(2)); cmd = "L"
        elif cmd == "L": p.lineTo(*take(2))
        elif cmd == "C": p.cubicTo(*take(6))
        elif cmd == "Q": p.quadTo(*take(4))
        elif cmd == "Z": p.close(); cmd = None
    return p
def smooth(points, closed=True):
    """A soft curve through points."""
    p = skia.Path(); n = len(points); g = lambda i: points[i % n] if closed else points[max(0, min(n - 1, i))]
    p.moveTo(*points[0])
    for i in range(n if closed else n - 1):
        a, b, c, d = g(i - 1), g(i), g(i + 1), g(i + 2)
        p.cubicTo(b[0] + (c[0] - a[0]) / 6, b[1] + (c[1] - a[1]) / 6, c[0] - (d[0] - b[0]) / 6, c[1] - (d[1] - b[1]) / 6, *c)
    if closed: p.close()
    return p
def star(x, y, r, n=5, inner=.5, turn=-90):
    p = skia.Path()
    for i in range(2 * n):
        a = math.radians(turn + 180 * i / n); k = r if i % 2 == 0 else r * inner; q = (x + k * math.cos(a), y + k * math.sin(a)); p.moveTo(*q) if i == 0 else p.lineTo(*q)
    p.close(); return p
def petal(x, y, long, wide, turn=0):
    """A drop with its point at x, y, that lies along `turn` (0 is to the right)."""
    p = skia.Path(); p.moveTo(x, y); p.cubicTo(x + long * .3, y - wide, x + long, y - wide * .8, x + long, y); p.cubicTo(x + long, y + wide * .8, x + long * .3, y + wide, x, y); p.close(); return moved(p, turn, x, y)
def both(a, b): return skia.Op(a, b, skia.kUnion_PathOp)
def within(a, b): return skia.Op(a, b, skia.kIntersect_PathOp)
def without(a, b): return skia.Op(a, b, skia.kDifference_PathOp)
def thick(p, w):
    q = skia.Path(); skia.Paint(Style=skia.Paint.kStroke_Style, StrokeWidth=w, StrokeCap=skia.Paint.kRound_Cap, StrokeJoin=skia.Paint.kRound_Join).getFillPath(p, q); return q

class Slab:
    def __init__(self, w, h, unit=1.0, line=3.2, over=2):
        """w and h in units, `unit` pixels to a unit in the finished picture, `line` the clay line's width in units."""
        self.w, self.h, self.unit, self.line_w, self.over = w, h, unit, line, over
        self.W, self.H = round(w * unit) * over, round(h * unit) * over
        self.s = [skia.Surface(self.W, self.H) for _ in range(4)] # colour, clay line, everything, gold
        self.c = [x.getCanvas() for x in self.s]
        for c in self.c: c.scale(self.W / w, self.H / h)
        self.line_colours = None

    def fill(self, path, colour, to=None, edge=True, across=(0, 1), width=None, gold=False):
        """One field of glaze with a line round it. With `to` it runs from one colour into another, along `across`."""
        p = skia.Paint(AntiAlias=True)
        if to:
            b = path.computeTightBounds(); p.setShader(skia.GradientShader.MakeLinear([(b.left(), b.top()), (b.left() + b.width() * across[0], b.top() + b.height() * across[1])], [col(colour).toColor(), col(to).toColor()]))
        else: p.setColor4f(col(colour))
        self.c[0].drawPath(path, p)
        self.c[1].drawPath(path, skia.Paint(AntiAlias=True, BlendMode=skia.BlendMode.kDstOut)); self.c[2].drawPath(path, skia.Paint(AntiAlias=True))
        self.c[3].drawPath(path, skia.Paint(AntiAlias=True, BlendMode=skia.BlendMode.kSrcOver if gold else skia.BlendMode.kDstOut))
        if edge: self.line(path, width)
        return self

    def line(self, path, width=None):
        p = skia.Paint(AntiAlias=True, Style=skia.Paint.kStroke_Style, StrokeWidth=width or self.line_w, StrokeCap=skia.Paint.kRound_Cap, StrokeJoin=skia.Paint.kRound_Join)
        self.c[1].drawPath(path, p); self.c[2].drawPath(path, p); return self

    def flat(self, path, colour):
        """Paint on top of the glaze, with no line: a pupil, a blush."""
        a = 1.0
        if isinstance(colour, tuple): colour, a = colour
        self.c[0].drawPath(path, skia.Paint(AntiAlias=True, Color4f=col(colour, a))); self.c[1].drawPath(path, skia.Paint(AntiAlias=True, BlendMode=skia.BlendMode.kDstOut)); return self

    def finish(self, line=CREAM, bare=False, grid=None, seed=1, gloss=1.0, grout="#e9dcc3"):
        a = [np.asarray(x.toarray(colorType=skia.kRGBA_8888_ColorType)).astype(np.float32) / 255 for x in self.s]
        img = a[0][..., :3]; ln = a[1][..., 3]; al = a[2][..., 3]; metal = a[3][..., 3:4] * (0 if bare else 1)
        px = self.unit * self.over; H, W = ln.shape; rng = np.random.default_rng(seed)
        def cloud(cell): z = rng.standard_normal((max(2, int(H / cell) + 2), max(2, int(W / cell) + 2))).astype(np.float32); return nd.zoom(z, (H / z.shape[0], W / z.shape[1]), order=3)[:H, :W]
        inside = np.minimum(1 - ln, al)
        far = nd.distance_transform_edt(inside > .5).astype(np.float32) / px
        tube = nd.distance_transform_edt(ln > .5).astype(np.float32) / px; half = self.line_w / 2
        pool = np.exp(-far / (self.line_w * 1.1))
        height = np.where(ln > .5, half * np.sqrt(np.clip(1 - (1 - np.clip(tube / half, 0, 1)) ** 2, 0, 1)) * 1.25, 0) + pool * half * .75 * (ln <= .5)
        if bare: cl = np.array(rgb(CLAY), np.float32); base = cl * (.9 + .1 * cloud(6 * px)[..., None] * .35) * (.86 + .28 * img.mean(-1, keepdims=True)); shine = 0.10
        else:
            depth = pool[..., None]
            base = img * (1 - .34 * depth) + img * img * .16 * depth + .035 * cloud(26 * px)[..., None] * (.4 + img) + .012 * cloud(3 * px)[..., None]
            shine = .55 * gloss
        lc = np.array(rgb(CLAY_LINE if bare else line), np.float32)
        base = base * (1 - ln[..., None]) + lc * ln[..., None]
        joint = None
        if grid:
            n = grid * px; yy, xx = np.mgrid[0:H, 0:W].astype(np.float32)
            dx = np.minimum(xx % n, n - xx % n) / px; dy = np.minimum(yy % n, n - yy % n) / px; e = np.minimum(dx, dy)
            joint = np.clip((e - 1.6) * 1.2, 0, 1)[..., None]; height = height + np.clip(e - 1.6, 0, 3.2) * .8
            tone = rng.normal(0, .022, (int(H / n) + 1, int(W / n) + 1)).astype(np.float32); base = base * (1 + tone[(yy // n).astype(int), (xx // n).astype(int)])[..., None]
        height = nd.gaussian_filter(height, .32 * px)
        gy, gx = np.gradient(height); k = 1.0 if not bare else .8
        nx, ny = -gx * k, -gy * k; nz = 1 / np.sqrt(nx * nx + ny * ny + 1); nx *= nz; ny *= nz
        lx, ly, lz = -.46, -.62, .636
        diff = nx * lx + ny * ly + nz * lz
        hz = math.sqrt((1 + lz) / 2); hx, hy = lx / (2 * hz), ly / (2 * hz)
        s = np.clip(nx * hx + ny * hy + nz * hz, 0, 1); spec = s ** 60 * shine + s ** 9 * shine * .16
        flat = hz ** 60 * shine + hz ** 9 * shine * .16
        out = base * (.42 + .92 * diff)[..., None] + (np.clip(spec - flat, 0, 1))[..., None]
        if metal.any(): g = np.array(rgb("#ffe08a"), np.float32); sheen = .5 + .5 * np.sin(nd.gaussian_filter(cloud(30 * px), 4 * px) * 5 + np.linspace(0, 9, H)[:, None]); m = out * .74 + g * (.36 * sheen + 1.5 * np.clip(diff - .62, 0, 1))[..., None]; out = out * (1 - metal) + m * metal
        if joint is not None: out = out * joint + np.array(rgb(grout if not bare else "#c9a081"), np.float32) * (1 - joint) * .86
        out = np.dstack([np.clip(out, 0, 1), al]); im = Image.fromarray((out * 255 + .5).astype(np.uint8), "RGBA")
        # Shrink with the edges' colours kept clean.
        p = np.asarray(im).astype(np.float32); p[..., :3] *= p[..., 3:] / 255; n = self.over
        p = p.reshape(H // n, n, W // n, n, 4).mean((1, 3)); p[..., :3] /= np.maximum(p[..., 3:] / 255, 1e-3); return Image.fromarray(np.clip(p + .5, 0, 255).astype(np.uint8), "RGBA")
