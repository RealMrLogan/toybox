"""The stuff that everything in Dangledusk is made of: dark hide with holes punched in it and panes of dyed skin, lit from behind.

Shapes are in units, y down, around the point (0, 0) that the game puts them by. PX pixels make a unit.
"""
import math, pathlib, random
import numpy as np, skia
from PIL import Image, ImageFilter

PX = 120
OUT = pathlib.Path(__file__).resolve().parent.parent.parent / "app/src/main/assets/art"
HIDE = (0x22, 0x10, 0x16)
AMBER, RED, JADE, TEAL, VIOLET, ROSE, LIME, CREAM, BLUE, ORANGE = "#ffb52e", "#ee4a2c", "#35b588", "#25a5bd", "#8f5fd0", "#ea5a92", "#b6cf45", "#fff0c4", "#4a7fe0", "#ff8a2b"

def rgb(h, a=1.0): h = h.lstrip("#"); return skia.Color(int(h[:2], 16), int(h[2:4], 16), int(h[4:6], 16), int(a * 255))
def poly(*pts):
    p = skia.Path(); p.moveTo(*pts[0]); [p.lineTo(*q) for q in pts[1:]]; p.close(); return p
def blob(*pts, close=True, tight=1.0):
    """A smooth line through the points. One with a third number of 0 is a sharp corner."""
    n = len(pts); p = skia.Path(); p.moveTo(pts[0][0], pts[0][1]); g = lambda i: pts[i % n] if close else pts[max(0, min(n - 1, i))]; soft = lambda q: q[2] if len(q) > 2 else 1
    for i in range(n if close else n - 1):
        a, b, c, d = g(i - 1), g(i), g(i + 1), g(i + 2); k = tight / 6
        p.cubicTo(b[0] + (c[0] - a[0]) * k * soft(b), b[1] + (c[1] - a[1]) * k * soft(b), c[0] - (d[0] - b[0]) * k * soft(c), c[1] - (d[1] - b[1]) * k * soft(c), c[0], c[1])
    if close: p.close()
    return p
def oval(x, y, rx, ry=None, turn=0):
    p = skia.Path(); p.addOval(skia.Rect(-rx, -(ry or rx), rx, ry or rx)); m = skia.Matrix(); m.setRotate(turn); m.postTranslate(x, y); p.transform(m); return p
def drop(x, y, r, turn=0, long=2.2):
    """A tear with its tip pointing along turn, in degrees."""
    p = skia.Path(); p.moveTo(r * long, 0); p.cubicTo(r * .9, r * .9, r * .3, r, 0, r); p.cubicTo(-r * 1.35, r, -r * 1.35, -r, 0, -r); p.cubicTo(r * .3, -r, r * .9, -r * .9, r * long, 0); m = skia.Matrix(); m.setRotate(turn); m.postTranslate(x, y); p.transform(m); return p
def crescent(x, y, r, turn=0): p = skia.Op(oval(0, 0, r), oval(r * .5, 0, r * .85), skia.PathOp.kDifference_PathOp); m = skia.Matrix(); m.setRotate(turn); m.postTranslate(x, y); p.transform(m); return p
def moved(p, x=0, y=0, turn=0, k=1.0, flip=False): q = skia.Path(p); m = skia.Matrix(); m.setScale(-k if flip else k, k); m.postRotate(turn); m.postTranslate(x, y); q.transform(m); return q
def star(x, y, r, n=5, inner=.45, turn=-90): return poly(*[(x + math.cos(math.radians(turn + 180 * i / n)) * (r if i % 2 == 0 else r * inner), y + math.sin(math.radians(turn + 180 * i / n)) * (r if i % 2 == 0 else r * inner)) for i in range(2 * n)])
def both(a, b): return skia.Op(a, b, skia.PathOp.kUnion_PathOp)
def within(a, b): return skia.Op(a, b, skia.PathOp.kIntersect_PathOp)
def less(a, b): return skia.Op(a, b, skia.PathOp.kDifference_PathOp)

class Hide:
    """A sheet from (x0, y0) to (x1, y1) to cut something out of."""
    def __init__(self, x0, y0, x1, y1, px=PX, seed=1, tint=HIDE):
        self.box = (x0, y0, x1, y1); self.px = px; self.w, self.h = round((x1 - x0) * px), round((y1 - y0) * px); self.dice = random.Random(seed); self.tint = tint
        self.s = skia.Surface(self.w * 2, self.h * 2); self.c = self.s.getCanvas(); self.c.clear(0); self.c.scale(px * 2, px * 2); self.c.translate(-x0, -y0)
    def cut(self, path, k=1.0):
        """The dark part."""
        t = self.tint; self.c.drawPath(path, skia.Paint(Color=skia.Color(*[int(v * k) for v in t], 255), AntiAlias=True)); return self
    def line(self, path, w=.05, colour=None): self.c.drawPath(path, skia.Paint(Color=rgb(colour) if colour else skia.Color(*self.tint, 255), AntiAlias=True, Style=skia.Paint.kStroke_Style, StrokeWidth=w, StrokeCap=skia.Paint.kRound_Cap, StrokeJoin=skia.Paint.kRound_Join)); return self
    def pane(self, path, colour, lead=.035, glow=None):
        """Dyed skin with the light behind it, brighter in the middle, in a dark border."""
        b = path.getBounds(); r = max(b.width(), b.height()) * .62 + .001; c = skia.Color4f(rgb(colour)); f = lambda k, a=1.0: skia.Color4f(min(1, c.fR * k + (k - 1) * .35 if k > 1 else c.fR * k), min(1, c.fG * k + (k - 1) * .30 if k > 1 else c.fG * k), min(1, c.fB * k + (k - 1) * .12 if k > 1 else c.fB * k), a).toColor()
        self.c.drawPath(path, skia.Paint(AntiAlias=True, BlendMode=skia.BlendMode.kSrc, Shader=skia.GradientShader.MakeRadial((b.centerX() - r * .15, b.centerY() - r * .2), r, [f(1.35), f(1.0), f(.72)], [0, .55, 1])))
        if lead: self.line(path, lead)
        return self
    def punch(self, *paths):
        for p in paths: self.c.drawPath(p, skia.Paint(AntiAlias=True, BlendMode=skia.BlendMode.kClear))
        return self
    def dots(self, pts, r=.035): return self.punch(*[oval(x, y, r) for x, y in pts])
    def along(self, path, step=.16, r=.028, inset=0, kind="dot"):
        """Holes all the way round, as a puppet maker punches them."""
        m = skia.PathMeasure(path, False); n = max(1, int(m.getLength() / step))
        for i in range(n):
            q, t = m.getPosTan(m.getLength() * (i + .5) / n); x, y = q.x() - t.y() * inset, q.y() + t.x() * inset
            self.punch(oval(x, y, r) if kind == "dot" else drop(x, y, r, math.degrees(math.atan2(t.y(), t.x())) + (90 if kind == "comb" else 0)))
        return self
    def eye(self, x, y, r=.13, look=(.25, 0), colour=CREAM):
        self.cut(oval(x, y, r * 1.35)); self.pane(oval(x, y, r), colour, 0); self.cut(oval(x + r * look[0], y + r * look[1], r * .52)); self.pane(oval(x + r * (look[0] - .2), y + r * (look[1] - .22), r * .16), "#ffffff", 0); return self
    def brad(self, x, y, r=.07): self.cut(oval(x, y, r * 1.3)); self.pane(oval(x, y, r * .62), AMBER, 0); return self

    def picture(self, soft=.55, fringe=.6, ghost=.22):
        """What it looks like on the cloth: a little warm light creeps round the edges, and the edges are soft."""
        a = self.s.makeImageSnapshot().toarray(colorType=skia.kRGBA_8888_ColorType)
        im = Image.fromarray(a, "RGBA").convert("RGBa").resize((self.w, self.h), Image.LANCZOS).convert("RGBA")
        x = np.asarray(im).astype(np.float32); al = x[..., 3] / 255
        A = Image.fromarray((al * 255).astype(np.uint8)); near = np.asarray(A.filter(ImageFilter.GaussianBlur(self.px * .022))).astype(np.float32) / 255
        edge = np.clip((1 - near) * 2, 0, 1) * al * fringe; warm = np.array([255, 128, 48], np.float32)
        rgbp = x[..., :3] * (1 - edge[..., None]) + warm * edge[..., None]
        grain = np.random.default_rng(self.w * 7 + self.h).integers(0, 255, (self.h, self.w), np.uint8); grain = np.asarray(Image.fromarray(grain).filter(ImageFilter.GaussianBlur(1.2))).astype(np.float32) / 127 - 1; rgbp = np.clip(rgbp * (1 + grain[..., None] * .32), 0, 255)
        out = Image.fromarray(np.dstack([rgbp, x[..., 3]]).astype(np.uint8), "RGBA")
        if soft: out = out.convert("RGBa").filter(ImageFilter.GaussianBlur(soft)).convert("RGBA")
        if ghost:
            g = Image.new("RGBA", out.size, (*HIDE, 0)); g.putalpha(Image.fromarray((np.asarray(A.filter(ImageFilter.GaussianBlur(self.px * .05))) * ghost).astype(np.uint8))); g = g.transform(g.size, Image.AFFINE, (1, 0, -self.px * .03, 0, 1, -self.px * .035)); g.alpha_composite(out); out = g
        return out
    def save(self, name, quality=86, **how):
        f = OUT / f"{name}.webp"; f.parent.mkdir(parents=True, exist_ok=True); self.picture(**how).save(f, quality=quality, method=6)

def cloth(w, h, inner, outer, cx=.5, cy=.5, reach=.75, seed=3):
    """The lit screen itself: a lamp behind a sheet of old cotton."""
    y, x = np.mgrid[0:h, 0:w].astype(np.float32); d = np.sqrt(((x / w - cx) * 1.0) ** 2 + ((y / h - cy) * h / w) ** 2) / reach; d = np.clip(d * 1.6, 0, 1)
    t = d * d * (3 - 2 * d); lerp = lambda a, b: np.array(a, np.float32) * (1 - t[..., None]) + np.array(b, np.float32) * t[..., None]
    mid = [(a * .55 + b * .45) for a, b in zip(inner, outer)]; im = np.where(t[..., None] < .5, np.array(inner, np.float32) * (1 - 2 * t[..., None]) + np.array(mid, np.float32) * 2 * t[..., None], np.array(mid, np.float32) * (2 - 2 * t[..., None]) + np.array(outer, np.float32) * (2 * t[..., None] - 1))
    r = np.random.default_rng(seed); weave = np.repeat(r.normal(0, 1, (h, 1)), w, 1) + np.repeat(r.normal(0, 1, (1, w)), h, 0) + r.normal(0, .8, (h, w))
    cloud = np.asarray(Image.fromarray(r.normal(0, 1, (h // 40 + 2, w // 40 + 2)).astype(np.float32)).resize((w, h), Image.BICUBIC)); im = im * (1 + weave[..., None].astype(np.float32) * .008 + cloud[..., None] * .022)
    return Image.fromarray(np.clip(im, 0, 255).astype(np.uint8), "RGB")
