"""The comic book itself: flat inks, a shadow side, dots where the two meet, and a black line that is heavier underneath.

Everything is drawn in units; one unit is a tenth of the screen's height, and becomes U pixels in the game (see Art.kt).
"""
import math, pathlib
import numpy as np, skia
from PIL import Image

U = 120
BIG = 2  # drawn this many times larger, then made smaller for clean edges
ROOT = pathlib.Path(__file__).resolve().parents[2]
ART = ROOT / "app/src/main/assets/art"
FONT = skia.Typeface.MakeFromFile(str(ROOT / "app/src/main/assets/fonts/Bangers.ttf"))

INK = "#1B1430"; PAPER = "#FFF6DF"; WHITE = "#FFFFFF"
RED = "#EE3A35"; YELLOW = "#FFD02B"; BLUE = "#2D8CEB"; TEAL = "#19B7A6"; PINK = "#FF7FAE"; ORANGE = "#FF8A2A"; PURPLE = "#7A4BD0"; GREEN = "#5CBF3A"; STEEL = "#AEB9CF"; CREAM = "#FFF1D0"; BROWN = "#8A4B2B"

def rgb(c): c = c.lstrip("#"); return tuple(int(c[i:i + 2], 16) for i in (0, 2, 4))
def hexa(t): return "#%02X%02X%02X" % tuple(int(max(0, min(255, round(v)))) for v in t)
def mix(a, b, k): return hexa(x + (y - x) * k for x, y in zip(rgb(a), rgb(b)))
def dark(c, k=.34): return mix(c, "#3A1C78", k)  # shadows lean to violet, as cheap print does
def light(c, k=.45): return mix(c, "#FFFFFF", k)
def col(c, a=1.0): r, g, b = rgb(c); return skia.Color(r, g, b, int(255 * a))

# ---- Shapes

def oval(x, y, rx, ry=None, turn=0):
    p = skia.Path(); ry = ry or rx; p.addOval(skia.Rect.MakeLTRB(x - rx, y - ry, x + rx, y + ry))
    return turned(p, turn, x, y)
def box(x, y, w, h, r=.05, turn=0):
    """By its middle."""
    p = skia.Path(); p.addRoundRect(skia.Rect.MakeLTRB(x - w / 2, y - h / 2, x + w / 2, y + h / 2), r, r); return turned(p, turn, x, y)
def turned(p, a, x=0, y=0):
    if a: p.transform(skia.Matrix().setRotate(a, x, y))
    return p
def moved(p, dx, dy): q = skia.Path(p); q.offset(dx, dy); return q
def poly(*pts):
    p = skia.Path(); p.moveTo(*pts[0])
    for q in pts[1:]: p.lineTo(*q)
    p.close(); return p
def curve(pts, shut=True, tight=.5):
    """A smooth line through [pts]. With [tight] low, the corners show."""
    n = len(pts); p = skia.Path(); p.moveTo(*pts[0]); at = (lambda i: pts[i % n]) if shut else (lambda i: pts[max(0, min(n - 1, i))])
    for i in range(n if shut else n - 1):
        a, b, c, d = at(i - 1), at(i), at(i + 1), at(i + 2); k = min(tight, .56) / 3
        p.cubicTo(b[0] + (c[0] - a[0]) * k, b[1] + (c[1] - a[1]) * k, c[0] - (d[0] - b[0]) * k, c[1] - (d[1] - b[1]) * k, *c)
    if shut: p.close()
    return p
def limb(pts, *widths):
    """A tube through [pts], as wide as [widths] on the way."""
    line = curve(pts, False, 1.0); m = skia.PathMeasure(line, False); L = m.getLength(); a, b = [], []
    for i in range(13):
        t = i / 12; pos, tan = m.getPosTan(L * t); w = float(np.interp(t, np.linspace(0, 1, len(widths)), widths)) / 2; tx, ty = tan.x(), tan.y()
        a.append((pos.x() - ty * w, pos.y() + tx * w)); b.append((pos.x() + ty * w, pos.y() - tx * w))
    e0, e1 = oval(*pts[0], widths[0] / 2), oval(*pts[-1], widths[-1] / 2)
    return both(both(poly(*(a + b[::-1])), e0), e1)
def both(a, b): return skia.Op(a, b, skia.PathOp.kUnion_PathOp)
def cut(a, b): return skia.Op(a, b, skia.PathOp.kDifference_PathOp)
def meet(a, b): return skia.Op(a, b, skia.PathOp.kIntersect_PathOp)
def star(x, y, r, n=5, deep=.5, turn=-90, jag=0, seed=1):
    g = np.random.default_rng(seed); pts = []
    for i in range(n * 2): a = math.radians(turn + 180 * i / n); k = (r if i % 2 == 0 else r * deep) * (1 + jag * g.uniform(-1, 1)); pts.append((x + k * math.cos(a), y + k * math.sin(a)))
    return poly(*pts)

# ---- The page

class Page:
    """Something to draw on, [w] by [h] units, with 0, 0 at [ox], [oy]."""
    def __init__(self, w, h, ox=None, oy=None, u=U, back=None):
        self.w, self.h, self.u = w, h, u; self.k = u * BIG
        self.surface = skia.Surface(int(round(w * self.k)), int(round(h * self.k))); self.c = self.surface.getCanvas()
        if back: self.c.clear(col(back))
        self.c.scale(self.k, self.k); self.c.translate(w / 2 if ox is None else ox, h / 2 if oy is None else oy)

    def fill(self, p, c, a=1.0): self.c.drawPath(p, skia.Paint(AntiAlias=True, Color=col(c, a)))
    def line(self, p, c=INK, w=.045, a=1.0): self.c.drawPath(p, skia.Paint(AntiAlias=True, Color=col(c, a), Style=skia.Paint.kStroke_Style, StrokeWidth=w, StrokeJoin=skia.Paint.kRound_Join, StrokeCap=skia.Paint.kRound_Cap))
    def dots(self, p, c, step=.085, r=.38, a=1.0, fade=None):
        """Print dots inside [p]. [fade] = (x0, y0, x1, y1): from full size at the first point to nothing at the second."""
        self.c.save(); self.c.clipPath(p, True); b = p.computeTightBounds(); paint = skia.Paint(AntiAlias=True, Color=col(c, a)); s = step / math.sqrt(2)
        for j in range(math.floor(b.top() / s), math.ceil(b.bottom() / s) + 1):
            for i in range(math.floor(b.left() / s), math.ceil(b.right() / s) + 1):
                if (i + j) % 2: continue
                x, y = i * s, j * s; k = 1.0
                if fade: x0, y0, x1, y1 = fade; k = 1 - ((x - x0) * (x1 - x0) + (y - y0) * (y1 - y0)) / ((x1 - x0) ** 2 + (y1 - y0) ** 2)
                if k > .08: self.c.drawCircle(x, y, step * r * min(1.35, math.sqrt(max(0, k)) * 1.15), paint)
        self.c.restore()

    def part(self, p, c, shade=.12, line=.045, dots=True, shine=True, sx=.8, sy=-1.0, heavy=1.0, shadow=None):
        """One inked shape. [shade] is how far the shadow reaches in, from the side away from ([sx], [sy])."""
        d = shadow or dark(c); n = math.hypot(sx, sy); dx, dy = sx / n * shade, sy / n * shade
        self.fill(p, c)
        if shade:
            near = cut(p, moved(p, dx, dy))
            if dots: self.dots(cut(p, moved(p, dx * 2.1, dy * 2.1)), d, step=min(.085, shade * .8))
            self.fill(near, d)
            if shine: self.fill(cut(cut(p, moved(p, -dx * .45, -dy * .45)), near), light(c, .55), .9)
        if line: self.edge(p, line, heavy)
    def edge(self, p, w=.045, heavy=1.0):
        """The black line, thicker below and behind."""
        self.line(p, INK, w)
        if heavy: self.line(cut(moved(p, -w * .35 * heavy, w * .5 * heavy), p), INK, w * .55)

    def text(self, s, x, y, size, c=WHITE, line=.12, edge=INK, spread=0, turn=0, font=None):
        """Lettering, by its middle; returns the shape."""
        f = skia.Font(font or FONT, 100); total = 0; p = skia.Path(); glyphs = f.textToGlyphs(s); widths = f.getWidths(glyphs)
        for g, w in zip(glyphs, widths):
            q = f.getPath(g)
            if q: q.offset(total, 0); p.addPath(q)
            total += w + spread * 100 / size
        p.transform(skia.Matrix.Scale(size / 100, size / 100)); b = p.computeTightBounds(); p.offset(x - (b.left() + b.right()) / 2, y - (b.top() + b.bottom()) / 2); turned(p, turn, x, y)
        if line: self.line(p, edge, line)
        self.fill(p, c); return p

    def image(self): return Image.fromarray(np.array(self.surface.makeImageSnapshot().toarray(colorType=skia.kRGBA_8888_ColorType)), "RGBA")
    def small(self): i = self.image(); return i.resize((max(1, round(i.width / BIG)), max(1, round(i.height / BIG))), Image.LANCZOS)
    def save(self, name, quality=90): return keep(self.small(), name, quality)

def many(jobs):
    """Runs (function, arguments) pairs on every core."""
    from multiprocessing import get_context
    with get_context("fork").Pool() as pool: return pool.starmap(_one, jobs, chunksize=4)
def _one(f, args): return f(*args)

def keep(i, name, quality=90):
    f = ART / f"{name}.webp"; f.parent.mkdir(parents=True, exist_ok=True); i.save(f, quality=quality, method=4); return i
def shrink(i): return i.resize((round(i.width / BIG), round(i.height / BIG)), Image.LANCZOS)
def sheet(images, across, back="#8FA7C8", pad=10):
    w = max(i.width for i in images) + pad; h = max(i.height for i in images) + pad; s = Image.new("RGB", (w * across, h * math.ceil(len(images) / across)), rgb(back))
    for n, i in enumerate(images): s.paste(i, (n % across * w + pad // 2, n // across * h + pad // 2), i if i.mode == "RGBA" else None)
    return s
