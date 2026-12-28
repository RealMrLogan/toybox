"""The printing press: shapes cut by hand, inks with a dry edge and paper showing through. Needs skia-python, numpy, scipy and Pillow."""
import math
import numpy as np, skia
from PIL import Image
from scipy import ndimage

INK, CREAM, RED, GOLD, TEAL, PINK, BLUE = "#1f1a33", "#fff3d9", "#e8452c", "#ffb81f", "#1f9e92", "#ff7f8f", "#2c6fd1"
def rgb(c): return tuple(int(c[i:i + 2], 16) for i in (1, 3, 5))
def col(c, a=1.0): return skia.Color(*rgb(c), int(a * 255))
def mix(a, b, k): return "#%02x%02x%02x" % tuple(round(p + (q - p) * k) for p, q in zip(rgb(a), rgb(b)))

# ---- Shapes
def poly(*p):
    q = skia.Path(); q.moveTo(*p[0]); [q.lineTo(*a) for a in p[1:]]; q.close(); return q
def rect(x, y, w, h, r=0): q = skia.Path(); q.addRoundRect(skia.Rect.MakeXYWH(x, y, w, h), r, r) if r else q.addRect(skia.Rect.MakeXYWH(x, y, w, h)); return q
def oval(x, y, a, b=None): q = skia.Path(); q.addOval(skia.Rect.MakeLTRB(x - a, y - (b or a), x + a, y + (b or a))); return q
def curve(x, y, *segs):
    """Starts at x, y; each segment is a point (a line), two (a quad) or three (a cubic)."""
    q = skia.Path(); q.moveTo(x, y)
    for s in segs: (q.lineTo if len(s) == 2 else q.quadTo if len(s) == 4 else q.cubicTo)(*s)
    return q
def line(q, w, round_=True):
    p = skia.Paint(Style=skia.Paint.kStroke_Style, StrokeWidth=w, StrokeCap=skia.Paint.kRound_Cap if round_ else skia.Paint.kButt_Cap, StrokeJoin=skia.Paint.kRound_Join); out = skia.Path(); p.getFillPath(q, out); return out
def seg(x0, y0, x1, y1, w, round_=True): return line(curve(x0, y0, (x1, y1)), w, round_)
def arc(x, y, r, a, sweep, w): q = skia.Path(); q.addArc(skia.Rect.MakeLTRB(x - r, y - r, x + r, y + r), a, sweep); return line(q, w)
def pie(x, y, r, a, sweep): q = skia.Path(); q.moveTo(x, y); q.arcTo(skia.Rect.MakeLTRB(x - r, y - r, x + r, y + r), a, sweep, False); q.close(); return q
def star(x, y, r, n=5, k=.45, a0=-90): return poly(*[(x + (r if i % 2 == 0 else r * k) * math.cos(math.radians(a0 + 180 / n * i)), y + (r if i % 2 == 0 else r * k) * math.sin(math.radians(a0 + 180 / n * i))) for i in range(2 * n)])
def move(q, dx=0, dy=0, turn=0, s=1.0, cx=0, cy=0): m = skia.Matrix(); m.preTranslate(dx + cx, dy + cy); m.preRotate(turn); m.preScale(s, s); m.preTranslate(-cx, -cy); out = skia.Path(); q.transform(m, out); return out
def cutbox(x, y, w, h, r, k=.03): # scissors never cut quite straight
    a = lambda s: r.uniform(-k, k) * s
    return poly((x + a(w), y + a(h)), (x + w + a(w), y + a(h)), (x + w + a(w), y + h + a(h)), (x + a(w), y + h + a(h)))
def both(a, b, op=skia.PathOp.kIntersect_PathOp): out = skia.Op(a, b, op); return out or skia.Path()

# ---- Texture
def wrapnoise(h, w, size, seed): n = ndimage.gaussian_filter(np.random.default_rng(seed).standard_normal((h, w)), size, mode="wrap"); return (n / n.std()).astype(np.float32)
def worn(a, seed, rough=1.1, specks=1.0):
    """Ink on paper: an uneven edge, a few bare specks and a little less ink here and there."""
    h, w = a.shape; dy, dx = wrapnoise(h, w, 2.2, seed) * rough, wrapnoise(h, w, 2.2, seed + 1) * rough; yy, xx = np.mgrid[0:h, 0:w].astype(np.float32)
    a = ndimage.map_coordinates(a.astype(np.float32), [np.clip(yy + dy, 0, h - 1), (xx + dx) % w], order=1, mode="grid-wrap")
    fine = wrapnoise(h, w, .8, seed + 2); wide = wrapnoise(h, w, 24, seed + 3); bare = np.clip((fine + wide * .55 - 2.75) * 1.6, 0, 1) * specks
    return a * (1 - bare * .85) * (1 - .05 * np.clip(wide, 0, 2) * specks)

class Plate:
    """One ink, which the game mixes: only how much of it there is. What goes over the side comes in at the other."""
    def __init__(self, w, h): self.w, self.h, self.ops = w, h, []
    def ink(self, *q, a=1.0): self.ops += [(p, a, False) for p in q]; return self
    def cut(self, *q, a=1.0): self.ops += [(p, a, True) for p in q]; return self
    def done(self, seed=1, wrap=True, rough=.75, specks=1.0):
        s = skia.Surface(self.w, self.h); c = s.getCanvas(); c.clear(0)
        for dx in ((-self.w, 0, self.w) if wrap else (0,)):
            c.save(); c.translate(dx, 0)
            for p, a, out in self.ops: c.drawPath(p, skia.Paint(AntiAlias=True, Color=skia.Color(255, 255, 255, int(255 * a)), BlendMode=skia.BlendMode.kDstOut if out else skia.BlendMode.kSrcOver))
            c.restore()
        a = worn(s.toarray()[..., 3], seed, rough, specks); out = np.full((self.h, self.w, 4), 255, np.uint8); out[..., 3] = np.clip(a, 0, 255); return Image.fromarray(out)

class Print:
    """A picture in several inks, one over the other. Every colour is a hair out of line with the one before."""
    def __init__(self, w, h, scale=1.0): self.w, self.h, self.k = w, h, scale; self.layers = []
    def ink(self, colour, *q, a=1.0): self.layers.append((colour, [p for p in q if p is not None], a)); return self
    def done(self, seed=1, rough=.5, slip=1.2, specks=.8, clip=None):
        W, H = round(self.w * self.k), round(self.h * self.k); out = np.zeros((H, W, 4), np.float32); r = np.random.default_rng(seed)
        for i, (colour, paths, a) in enumerate(self.layers):
            s = skia.Surface(W, H); c = s.getCanvas(); c.clear(0); c.scale(self.k, self.k); c.translate(*(r.uniform(-slip, slip, 2) if i else (0, 0)))
            if clip is not None: c.clipPath(clip, True)
            for p in paths: c.drawPath(p, skia.Paint(AntiAlias=True, Color=skia.ColorWHITE))
            m = worn(s.toarray()[..., 3], seed * 31 + i * 5, rough, specks)[..., None] / 255 * a; rgb_ = np.array(rgb(colour), np.float32)
            alpha = out[..., 3:] ; new = m + alpha * (1 - m); out[..., :3] = np.where(new > 0, (rgb_ * m + out[..., :3] * alpha * (1 - m)) / np.maximum(new, 1e-6), 0); out[..., 3:] = new
        out[..., 3] *= 255; return Image.fromarray(np.clip(out, 0, 255).astype(np.uint8))

def words(text, size, font): f = skia.Font(skia.Typeface.MakeFromFile(str(font)), size); g = f.textToGlyphs(text); x = 0; out = skia.Path(); [out.addPath(p, dx, 0) for p, dx in zip([f.getPath(i) or skia.Path() for i in g], np.concatenate([[0], np.cumsum(f.getWidths(g))[:-1]]))]; return out
