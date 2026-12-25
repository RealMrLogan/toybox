"""Cut paper: every shape is snipped into short straight cuts, given a grain, a pale edge and a soft shadow, and laid on the last."""
import math, pathlib, random
import numpy as np
import skia

HERE = pathlib.Path(__file__).resolve().parent.parent.parent
ASSETS = HERE / "app/src/main/assets"
FACE = skia.Typeface.MakeFromFile(str(ASSETS / "fonts/LondrinaSolid.ttf"))
U = 96  # pixels to one unit of the game

def _grain():
    r = np.random.default_rng(4); n = 512
    f = np.fft.rfft2(r.standard_normal((n, n))); y, x = np.meshgrid(np.fft.fftfreq(n), np.fft.rfftfreq(n), indexing="ij"); k = np.hypot(x, y)
    def band(lo, hi): g = np.fft.irfft2(f * ((k > lo) & (k < hi)), (n, n)); return g / g.std()
    g = .55 * band(.12, .45) + .5 * band(.02, .08) + .35 * band(.003, .015)
    v = np.clip(128 + g * 15, 0, 255).astype(np.uint8)
    return skia.Image.fromarray(np.dstack([v, v, v, np.full_like(v, 255)]).copy(), colorType=skia.kRGBA_8888_ColorType)
GRAIN = _grain()

def rgb(h, a=255): return skia.Color(h >> 16 & 255, h >> 8 & 255, h & 255, a)
def mix(a, b, k): return sum(int((a >> s & 255) + ((b >> s & 255) - (a >> s & 255)) * k) << s for s in (16, 8, 0))
def light(c, k): return mix(c, 0xFFFFFF, k)
def dark(c, k): return mix(c, 0x1A1030, k)

# ---- Shapes. All give a list of closed rings of points.

def ring(x, y, rx, ry=None, n=None, turn=0.0, wob=0.0, seed=0):
    ry = ry or rx; n = n or max(9, int((rx + ry) * .35)); r = random.Random(seed); out = []
    for i in range(n):
        a = 2 * math.pi * i / n; k = 1 + wob * (r.random() * 2 - 1); px, py = rx * k * math.cos(a), ry * k * math.sin(a)
        out.append((x + px * math.cos(turn) - py * math.sin(turn), y + px * math.sin(turn) + py * math.cos(turn)))
    return out
def box(x0, y0, x1, y1, r=0, tilt=0.0):
    if r <= 0: p = [(x0, y0), (x1, y0), (x1, y1), (x0, y1)]
    else:
        r = min(r, (x1 - x0) / 2, (y1 - y0) / 2); p = []
        for cx, cy, a0 in ((x1 - r, y0 + r, -90), (x1 - r, y1 - r, 0), (x0 + r, y1 - r, 90), (x0 + r, y0 + r, 180)):
            n = max(2, int(r / 5)); p += [(cx + r * math.cos(math.radians(a0 + 90 * i / n)), cy + r * math.sin(math.radians(a0 + 90 * i / n))) for i in range(n + 1)]
    return turned(p, (x0 + x1) / 2, (y0 + y1) / 2, tilt) if tilt else p
def star(x, y, r, inner=.5, n=5, turn=0.0): return [(x + (r if i % 2 == 0 else r * inner) * math.sin(math.pi * i / n + turn), y - (r if i % 2 == 0 else r * inner) * math.cos(math.pi * i / n + turn)) for i in range(2 * n)]
def turned(p, cx, cy, a): c, s = math.cos(a), math.sin(a); return [(cx + (x - cx) * c - (y - cy) * s, cy + (x - cx) * s + (y - cy) * c) for x, y in p]
def moved(p, dx, dy, k=1.0, kx=None): kx = k if kx is None else kx; return [(x * kx + dx, y * k + dy) for x, y in p]
def curve(pts, step=9):
    """A smooth closed line through points, snipped into short cuts."""
    n = len(pts); out = []
    for i in range(n):
        p0, p1, p2, p3 = pts[i - 1], pts[i], pts[(i + 1) % n], pts[(i + 2) % n]; m = max(1, int(math.dist(p1, p2) / step))
        for j in range(m):
            t = j / m; out.append(tuple(.5 * (2 * p1[q] + (p2[q] - p0[q]) * t + (2 * p0[q] - 5 * p1[q] + 4 * p2[q] - p3[q]) * t * t + (3 * p1[q] - p0[q] - 3 * p2[q] + p3[q]) * t ** 3) for q in (0, 1)))
    return out
def limb(pts, w0, w1=None):
    """A strip along a line, from [w0] wide to [w1]."""
    w1 = w0 if w1 is None else w1; a, b = [], []
    for i, (x, y) in enumerate(pts):
        q, r = pts[max(0, i - 1)], pts[min(len(pts) - 1, i + 1)]; d = math.dist(q, r) or 1; nx, ny = -(r[1] - q[1]) / d, (r[0] - q[0]) / d; w = (w0 + (w1 - w0) * i / max(1, len(pts) - 1)) / 2
        a.append((x + nx * w, y + ny * w)); b.append((x - nx * w, y - ny * w))
    e = pts[-1]; q = pts[-2]; t = math.atan2(e[1] - q[1], e[0] - q[0]); cap = [(e[0] + w1 / 2 * math.cos(t + math.pi / 2 - math.pi * i / 4), e[1] + w1 / 2 * math.sin(t + math.pi / 2 - math.pi * i / 4)) for i in range(1, 4)]
    return a + cap + b[::-1]
def path(*rings):
    p = skia.PathBuilder(); p.setFillType(skia.PathFillType.kEvenOdd)
    for q in rings: p.addPolygon([skia.Point(*xy) for xy in q], True)
    return p.detach()

class Sheet:
    """A see-through sheet to lay paper on. [s] scales every shape and shadow."""
    def __init__(self, w, h, s=1.0):
        self.w, self.h = int(w), int(h); self.surface = skia.Surface(self.w, self.h); self.c = self.surface.getCanvas(); self.c.clear(0); self.s = s
    def cut(self, shape, colour, shadow=1.0, print_=None, edge=1.0, to=None, grain=1.0):
        """[shape] is a ring, or a list of rings where later ones are holes. [print_] draws a pattern, clipped to it. [to] fades down to a second colour."""
        rings = shape if isinstance(shape[0][0], (tuple, list)) else [shape]; p = path(*rings); c, s = self.c, self.s
        if shadow:
            q = skia.Paint(AntiAlias=True, Color=skia.Color(24, 12, 48, int(105 * min(1, shadow)))); q.setMaskFilter(skia.MaskFilter.MakeBlur(skia.kNormal_BlurStyle, 3.4 * s * shadow)); c.save(); c.translate(1.6 * s * shadow, 4.2 * s * shadow); c.drawPath(p, q); c.restore()
        if edge: # the thickness of the card: a dark lip below, a white one above
            c.save(); c.translate(.5 * s, 1.5 * s * edge); c.drawPath(p, skia.Paint(AntiAlias=True, Color=rgb(dark(colour, .32)))); c.restore()
            c.save(); c.translate(-.4 * s, -1.1 * s * edge); c.drawPath(p, skia.Paint(AntiAlias=True, Color=rgb(light(colour, .62)))); c.restore()
        f = skia.Paint(AntiAlias=True, Color=rgb(colour)); b = p.getBounds()
        if to is not None: f.setShader(skia.GradientShader.MakeLinear([skia.Point(0, b.top()), skia.Point(0, b.bottom())], [rgb(colour), rgb(to)]))
        c.drawPath(p, f); c.save(); c.clipPath(p, skia.ClipOp.kIntersect, True)
        if print_: print_(c, b)
        g = skia.Paint(Shader=GRAIN.makeShader(skia.TileMode.kRepeat, skia.TileMode.kRepeat, skia.SamplingOptions(skia.FilterMode.kLinear)), BlendMode=skia.BlendMode.kSoftLight, Alphaf=.85 * grain); c.drawRect(b, g); c.restore()
        return self
    def ink(self, shape, colour, a=255): self.c.drawPath(path(*(shape if isinstance(shape[0][0], (tuple, list)) else [shape])), skia.Paint(AntiAlias=True, Color=rgb(colour, a))); return self
    def line(self, pts, colour, w, a=255):
        p = skia.PathBuilder(); p.moveTo(*pts[0]); [p.lineTo(*q) for q in pts[1:]]
        self.c.drawPath(p.detach(), skia.Paint(AntiAlias=True, Color=rgb(colour, a), Style=skia.Paint.kStroke_Style, StrokeWidth=w, StrokeCap=skia.Paint.kRound_Cap, StrokeJoin=skia.Paint.kRound_Join)); return self
    def image(self): return self.surface.makeImageSnapshot()
    def lay(self, other, x=0, y=0, k=1.0, turn=0.0, alpha=1.0):
        self.c.save(); self.c.translate(x, y); self.c.rotate(turn); self.c.scale(k, k); self.c.drawImage(other.image() if isinstance(other, Sheet) else other, 0, 0, skia.SamplingOptions(skia.CubicResampler.Mitchell()), skia.Paint(Alphaf=alpha)); self.c.restore(); return self
    def pil(self):
        from PIL import Image
        a = self.image().toarray(colorType=skia.kRGBA_8888_ColorType, alphaType=skia.kUnpremul_AlphaType) if False else self.image().toarray(colorType=skia.kRGBA_8888_ColorType); return Image.fromarray(a, "RGBA")
    def save(self, name, quality=88, size=None):
        f = ASSETS / "art" / f"{name}.webp"; f.parent.mkdir(parents=True, exist_ok=True); im = self.pil()
        if size: im = im.resize(size, 1)
        if im.getextrema()[3][0] == 255: im = im.convert("RGB")
        im.save(f, "WEBP", quality=quality, method=6); return self

# ---- Things printed on paper

def dots(colour, gap, r, a=255):
    def f(c, b):
        p = skia.Paint(AntiAlias=True, Color=rgb(colour, a)); j = 0; y = b.top()
        while y < b.bottom() + gap:
            x = b.left() + (gap / 2 if j % 2 else 0)
            while x < b.right() + gap: c.drawCircle(x, y, r, p); x += gap
            y += gap * .82; j += 1
    return f
def stripes(colour, gap, w, a=255, angle=45):
    def f(c, b):
        p = skia.Paint(AntiAlias=True, Color=rgb(colour, a)); c.save(); c.translate(b.centerX(), b.centerY()); c.rotate(angle); d = math.hypot(b.width(), b.height()); x = -d
        while x < d: c.drawRect(skia.Rect(x, -d, x + w, d), p); x += gap
        c.restore()
    return f
def both(*fs): return lambda c, b: [f(c, b) for f in fs]
def bits(colours, n, r, shape="star", seed=1):
    def f(c, b):
        q = random.Random(seed)
        for i in range(n):
            x, y, k = b.left() + b.width() * q.random(), b.top() + b.height() * q.random(), r * (.6 + .8 * q.random()); p = skia.Paint(AntiAlias=True, Color=rgb(q.choice(colours)))
            c.drawPath(path(star(x, y, k, .45, 5, q.random()) if shape == "star" else ring(x, y, k, n=5, turn=q.random()) if shape == "bit" else star(x, y, k, .62, 5, q.random())), p)
    return f
