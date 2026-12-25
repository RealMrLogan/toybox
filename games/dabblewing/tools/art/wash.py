"""Watercolour: thin washes that soak up light one over another, dry darker at their edges, and settle in the grain of the paper."""
import math, pathlib, random
import numpy as np
import skia
from PIL import Image
from scipy import ndimage as nd

HERE = pathlib.Path(__file__).resolve().parent.parent.parent
ASSETS = HERE / "app/src/main/assets"
FACE = skia.Typeface.MakeFromFile(str(ASSETS / "fonts/ChelseaMarket.ttf"))
U = 72  # pixels to one unit of the game

INK = 0x2B2740; PENCIL = 0x8A8794

def resized(x, h, w, how=Image.BILINEAR): return np.asarray(Image.fromarray(x.astype(np.float32), "F").resize((w, h), how))
def blur(x, r, wrap=False):
    """Soft by [r] pixels. A wide one is done on a smaller copy, which looks the same."""
    how = ("nearest", "wrap" if wrap else "constant"); k = int(r / 3)
    if k < 2: return nd.gaussian_filter(x, r, mode=how, truncate=3)
    p = int(r * 3 / k + 1) * k; h, w = x.shape; big = np.pad(np.pad(x, ((p, p + -h % k), (0, 0)), mode="edge"), ((0, 0), (p, p + -w % k)), mode="wrap" if wrap else "constant"); H, W = big.shape
    return resized(nd.gaussian_filter(resized(big, H // k, W // k, Image.BOX), r / k, mode="nearest", truncate=3), H, W)[p:p + h, p:p + w]

# ---- Noise. It wraps round, so that anything made with it can be tiled.

_kept = {}
def noise(h, w, size, seed=0):
    """Soft lumps about [size] pixels across, mostly between -1 and 1."""
    key = (h, w, size, seed)
    if key not in _kept:
        ch, cw = max(2, round(h / size * 2)), max(2, round(w / size * 2)); g = np.random.default_rng(seed).standard_normal((ch, cw)).astype(np.float32)
        x = resized(np.pad(g, 3, mode="wrap"), h * (ch + 6) // ch + 1, w * (cw + 6) // cw + 1, Image.BICUBIC)[3 * h // ch:, 3 * w // cw:][:h, :w]; x = x / (x.std() * 1.6)
        if h * w > 200_000: return x
        _kept[key] = x
    return _kept[key]
def lumps(h, w, size, seed=0): return .6 * noise(h, w, size, seed) + .3 * noise(h, w, size / 2.1, seed + 1) + .2 * noise(h, w, size / 4.7, seed + 2)
def grain(h, w): return .6 * noise(h, w, 4.5, 90) + .5 * noise(h, w, 2.4, 91) + .25 * noise(h, w, 17, 92)

def smooth(x, a, b): t = np.clip((x - a) / (b - a), 0, 1); return t * t * (3 - 2 * t)
def soak(c): return -np.log(np.clip(np.array([c >> 16 & 255, c >> 8 & 255, c & 255], np.float32) / 255, .02, .995))
def mix(a, b, k): return sum(int((a >> s & 255) + ((b >> s & 255) - (a >> s & 255)) * k) << s for s in (16, 8, 0))

# ---- Shapes: skia paths from points

def path(*rings):
    p = skia.PathBuilder()
    for r in rings:
        p.moveTo(*r[0]); [p.lineTo(*q) for q in r[1:]]; p.close()
    return p.detach()
def curve(pts, closed=True, step=4):
    """A smooth line through points."""
    n = len(pts); out = []
    for i in range(n if closed else n - 1):
        p0, p1, p2, p3 = (pts[(i + k) % n] for k in (-1, 0, 1, 2)) if closed else (pts[max(0, i - 1)], pts[i], pts[i + 1], pts[min(n - 1, i + 2)]); m = max(1, int(math.dist(p1, p2) / step))
        for j in range(m): t = j / m; out.append(tuple(.5 * (2 * p1[q] + (p2[q] - p0[q]) * t + (2 * p0[q] - 5 * p1[q] + 4 * p2[q] - p3[q]) * t * t + (3 * p1[q] - p0[q] - 3 * p2[q] + p3[q]) * t ** 3) for q in (0, 1)))
    return out if closed else out + [pts[-1]]
def oval(x, y, rx, ry=None, turn=0.0, wob=0.0, seed=0, n=28):
    ry = ry or rx; r = random.Random(seed); c, s = math.cos(turn), math.sin(turn); out = []
    for i in range(n): a = 2 * math.pi * i / n; k = 1 + wob * (r.random() * 2 - 1); px, py = rx * k * math.cos(a), ry * k * math.sin(a); out.append((x + px * c - py * s, y + px * s + py * c))
    return curve(out, step=max(1.5, min(6, (rx + ry) * .12)))
def moved(p, dx=0, dy=0, k=1.0, turn=0.0, ox=0, oy=0): c, s = math.cos(turn) * k, math.sin(turn) * k; return [(ox + dx + (x - ox) * c - (y - oy) * s, oy + dy + (x - ox) * s + (y - oy) * c) for x, y in p]
def plume(spine, widths):
    """A closed shape round a line, as wide as [widths] says along it."""
    sp = curve(spine, False, 6); a, b = [], []; n = len(sp)
    for i, (x, y) in enumerate(sp):
        q, r = sp[max(0, i - 1)], sp[min(n - 1, i + 1)]; d = math.dist(q, r) or 1; nx, ny = -(r[1] - q[1]) / d, (r[0] - q[0]) / d; w = np.interp(i / (n - 1), np.linspace(0, 1, len(widths)), widths) / 2; a.append((x + nx * w, y + ny * w)); b.append((x - nx * w, y - ny * w))
    return a + b[::-1]

class Sheet:
    """A piece of paper. What isn't painted stays clear, unless it's backed with [body]."""
    def __init__(self, w, h, paint=True, wrap=False):
        self.w, self.h = int(w), int(h); self.soaked = np.zeros((self.h, self.w, 3), np.float32); self.back = np.zeros((self.h, self.w), np.float32); self.paint = paint; self.seed = 0; self.wrap = wrap

    def mask(self, *shapes, stroke=0.0):
        """How much of each pixel the shapes cover. With [wrap], what goes over one side comes in at the other."""
        a = np.zeros((self.h, self.w), np.uint8); s = skia.Surface(self.w, self.h); c = s.getCanvas(); p = skia.Paint(AntiAlias=True, Color=skia.ColorBLACK)
        if stroke: p.setStyle(skia.Paint.kStroke_Style); p.setStrokeWidth(stroke); p.setStrokeCap(skia.Paint.kRound_Cap); p.setStrokeJoin(skia.Paint.kRound_Join)
        for q in shapes:
            q = q if isinstance(q, skia.Path) else path(q)
            for o in ((-self.w, 0, self.w) if self.wrap else (0,)): c.save(); c.translate(o, 0); c.drawPath(q, p); c.restore()
        return s.makeImageSnapshot().toarray()[:, :, 3].astype(np.float32) / 255

    def _m(self, m): return m if isinstance(m, np.ndarray) else self.mask(*(m if isinstance(m, tuple) else (m,)))
    def _next(self): self.seed += 7; return self.seed

    def body(self, m, soft=1.0, white=1.0):
        """White paint underneath: keeps what's behind from showing, and covers what was there."""
        m = np.clip(self._m(m), 0, 1); m = blur(m, soft) if soft else m; self.back = np.maximum(self.back, m * white); self.soaked *= (1 - m * white)[:, :, None]

    def wash(self, m, colour, k=1.0, edge=.9, vary=.45, rough=1.6, size=46, wet=0.0, rim=5.0, seed=None, fade=None):
        """One wash, thinned by [fade]. [edge] is how dark it dries at the rim, [rough] how unsteady the brush, [wet] how far it runs into wet paper."""
        if not self.paint: return
        m = self._m(m); seed = seed or self._next(); h, w = self.h, self.w
        if rough: m = smooth(blur(m, max(.7, rough), self.wrap) + .10 * min(rough, 3) / 1.6 * noise(h, w, 13, seed) + .05 * noise(h, w, 5, seed + 1) * (rough > .8), .36, .64) * (blur(m, rough * 2 + 1, self.wrap) > .02)
        if wet: m = blur(m, wet, self.wrap); m = np.clip(m * (1 + .5 * lumps(h, w, wet * 5, seed + 3)), 0, 1.1)
        dry = np.clip(m - blur(m, rim, self.wrap), 0, 1) * (0 if wet else 1)
        d = m * (.80 + .72 * vary * lumps(h, w, size, seed + 5) + .13 * grain(h, w)) + edge * dry * 1.1; d = d if fade is None else d * fade
        self.soaked += (np.clip(d, 0, None) * k)[:, :, None] * soak(colour)

    def bloom(self, x, y, r, m=None, k=.5, seed=None):
        """A drop of clean water pushes the paint out to a crinkled ring."""
        if not self.paint: return
        seed = seed or self._next(); yy, xx = np.mgrid[0:self.h, 0:self.w].astype(np.float32); dx = np.abs(xx - x); dx = np.minimum(dx, self.w - dx) if self.wrap else dx
        d = np.hypot(dx, yy - y) / r + .22 * noise(self.h, self.w, max(6, r * .5), seed) + .10 * noise(self.h, self.w, max(4, r * .16), seed + 1)
        f = 1 - k * (1 - smooth(d, .55, .95)) + k * .55 * np.exp(-((d - 1) / .07) ** 2); self.soaked *= f[:, :, None]

    def lift(self, m, k=.8, soft=4):
        """Takes paint off again with a clean brush."""
        self.soaked *= (1 - k * blur(self._m(m), soft, self.wrap))[:, :, None]

    def line(self, pts, w=3.0, colour=INK, k=1.0, taper=True, closed=False, wob=.5, seed=None):
        """A pen line that swells and thins, or a pencil one on a sheet that isn't painted."""
        seed = seed or self._next(); r = random.Random(seed); pts = list(pts) + ([pts[0]] if closed else []); n = len(pts); rings = []; ph = r.random() * 6
        if n < 2: return
        if not self.paint: colour = PENCIL; k *= .8; w = max(1.6, w * .62)
        s = skia.Surface(self.w, self.h); c = s.getCanvas(); p = skia.Paint(AntiAlias=True, Color=skia.ColorBLACK); p.setStrokeCap(skia.Paint.kRound_Cap); jx = jy = 0
        for i in range(n - 1):
            t = i / max(1, n - 2); jx += (r.random() - .5) * wob - jx * .2; jy += (r.random() - .5) * wob - jy * .2; ww = w * (.72 + .38 * math.sin(t * 7 + ph)) * (min(1, .35 + 3 * min(t, 1 - t)) if taper and not closed else 1); p.setStrokeWidth(max(.8, ww))
            for o in ((-self.w, 0, self.w) if self.wrap else (0,)): c.drawLine(pts[i][0] + jx + o, pts[i][1] + jy, pts[i + 1][0] + jx + o, pts[i + 1][1] + jy, p)
        m = s.makeImageSnapshot().toarray()[:, :, 3].astype(np.float32) / 255
        if not self.paint: m = m * np.clip(.72 + .5 * grain(self.h, self.w), .12, 1)
        self.soaked += (m * np.clip(.9 + .12 * grain(self.h, self.w), 0, 1) * k)[:, :, None] * soak(colour)
    def outline(self, ring, w=3.0, colour=INK, k=1.0, **how): self.line(curve(ring, step=4) if len(ring) < 24 else ring, w, colour, k, closed=True, **how)

    def dot(self, x, y, r, colour=INK, k=1.0, ry=None): self.soaked = self.soaked + (self.mask(oval(x, y, r, ry)) * k)[:, :, None] * soak(colour)
    def white(self, m, k=1.0): m = np.clip(self._m(m) * k, 0, 1); self.soaked *= (1 - m)[:, :, None]; self.back = np.maximum(self.back, m)
    def splatter(self, x0, y0, x1, y1, n, colour, r=(1.2, 4), k=.8, seed=None):
        q = random.Random(seed or self._next()); self.wash(tuple(oval(q.uniform(x0, x1), q.uniform(y0, y1), z := q.uniform(*r) * q.random() + r[0] * .6, z * q.uniform(.8, 1.2), n=8) for _ in range(n)), colour, k, rough=.7, rim=2)

    def eye(self, x, y, r, look=(.25, -.1), lid=0.0, white=False):
        """A dark shining eye; [white] gives it a white round it, [lid] lowers a lid over it."""
        if white: self.white(oval(x, y, r, r * 1.08)); self.line(oval(x, y, r, r * 1.08), max(1.6, r * .16), closed=True, wob=.2); q = r * .55; x, y = x + look[0] * r * 1.4, y + look[1] * r * 1.4
        else: q = r
        self.dot(x, y, q, 0x1D1930, 1.3); self.white(oval(x + q * .32, y - q * .36, q * .34)); self.white(oval(x - q * .34, y + q * .36, q * .17), .8)
        if lid: pass

    # ---- Off the paper

    def rgba(self, paper=False):
        t = np.exp(-np.clip(self.soaked, 0, 6))
        if paper: t = t * (np.array([1, .992, .97], np.float32) * (1 + .012 * grain(self.h, self.w))[:, :, None]); return (np.clip(t, 0, 1) * 255 + .5).astype(np.uint8)
        a = np.clip(1 - t.min(2), 0, 1); a = self.back + (1 - self.back) * a; rgb = np.where(a[:, :, None] > .004, (t - (1 - a[:, :, None])) / np.maximum(a, .004)[:, :, None], 0)
        return (np.clip(np.dstack([rgb, a]), 0, 1) * 255 + .5).astype(np.uint8)
    def save(self, name, paper=False, q=86, size=None, crop=None):
        im = Image.fromarray(self.rgba(paper))
        if crop: im = im.crop(crop)
        if size: im = im.resize(size, Image.LANCZOS)
        f = ASSETS / f"art/{name}.webp"; f.parent.mkdir(parents=True, exist_ok=True); im.save(f, quality=q, method=6, **({} if paper else {"alpha_quality": 90})); return im

def sheet(images, out, cols=4, back=(236, 226, 208), cell=300):
    """Puts pictures side by side, to look at."""
    rows = -(-len(images) // cols); im = Image.new("RGB", (cols * cell, rows * cell), back)
    for i, x in enumerate(images): x = x.convert("RGBA"); k = min(cell / x.width, cell / x.height, 1); x = x.resize((max(1, int(x.width * k)), max(1, int(x.height * k)))); im.paste(x, (i % cols * cell + (cell - x.width) // 2, i // cols * cell + (cell - x.height) // 2), x)
    im.save(out)
