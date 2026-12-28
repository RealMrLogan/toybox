"""Brushes that all the pictures share. Needs skia-python, numpy and Pillow."""
import math, pathlib, random
import numpy as np, skia
from PIL import Image

APP = pathlib.Path(__file__).resolve().parents[2] / "app/src/main"
OUT = APP / "assets/art"
U = 90  # pixels to a unit in every small picture: the same as PIXELS in Art.kt

def rgb(s, a=1.0): s = s.lstrip("#"); return skia.Color(int(s[0:2], 16), int(s[2:4], 16), int(s[4:6], 16), int(255 * a))
def mix(a, b, t): a, b = a.lstrip("#"), b.lstrip("#"); return "#" + "".join(f"{round(int(a[i:i+2], 16) * (1 - t) + int(b[i:i+2], 16) * t):02x}" for i in (0, 2, 4))
def paint(c=None, a=1.0, blur=0, pen=0, shader=None, mode=None):
    p = skia.Paint(AntiAlias=True)
    if c: p.setColor(rgb(c, a))
    if shader: p.setShader(shader); p.setAlphaf(a)
    if blur: p.setMaskFilter(skia.MaskFilter.MakeBlur(skia.kNormal_BlurStyle, blur))
    if pen: p.setStyle(skia.Paint.kStroke_Style); p.setStrokeWidth(pen); p.setStrokeCap(skia.Paint.kRound_Cap); p.setStrokeJoin(skia.Paint.kRound_Join)
    if mode: p.setBlendMode(mode)
    return p
def down(y0, y1, *cs): return skia.GradientShader.MakeLinear([(0, y0), (0, y1)], [rgb(c) if isinstance(c, str) else c for c in cs])
def across(x0, y0, x1, y1, *cs): return skia.GradientShader.MakeLinear([(x0, y0), (x1, y1)], [rgb(c) if isinstance(c, str) else c for c in cs])
def glow(x, y, r, *cs): return skia.GradientShader.MakeRadial((x, y), r, [rgb(c) if isinstance(c, str) else c for c in cs])

def blob(pts, closed=True):
    """A smooth shape through points."""
    p = skia.Path(); n = len(pts); p.moveTo(*pts[0])
    for i in range(n if closed else n - 1):
        g = (lambda k: pts[k % n]) if closed else (lambda k: pts[max(0, min(n - 1, k))]); a, b, c, d = g(i - 1), g(i), g(i + 1), g(i + 2)
        p.cubicTo(b[0] + (c[0] - a[0]) / 6, b[1] + (c[1] - a[1]) / 6, c[0] - (d[0] - b[0]) / 6, c[1] - (d[1] - b[1]) / 6, c[0], c[1])
    if closed: p.close()
    return p
def poly(*pts): p = skia.Path(); p.addPoly([skia.Point(*q) for q in pts], True); return p
def oval(x, y, rx, ry=None, turn=0):
    p = skia.Path(); ry = ry or rx; p.addOval(skia.Rect.MakeLTRB(x - rx, y - ry, x + rx, y + ry))
    if turn: p.transform(skia.Matrix().preRotate(turn, x, y))
    return p

class Sheet:
    def __init__(self, w, h=None): self.w, self.h = w, h or w; self.s = skia.Surface(self.w, self.h); self.c = self.s.getCanvas()
    def fill(self, path, c, **k): self.c.drawPath(path, c if isinstance(c, skia.Paint) else paint(c, **k))
    def line(self, path, c, pen, **k): self.c.drawPath(path, paint(c, pen=pen, **k))
    def solid(self, path, light, dark, edge=None, pen=5, x=None, shade=0.42):
        """A plump shape: light from the top left, a dark lower edge, a soft shine and an outline."""
        b = path.computeTightBounds(); w, h = b.width(), b.height()
        if edge: self.line(path, edge, pen * 2)
        self.c.save(); self.c.clipPath(path, skia.ClipOp.kIntersect, True)
        self.c.drawPath(path, paint(shader=glow(b.left() + w * .35, b.top() + h * .25, max(w, h) * .95, light, light, dark)))
        k = max(3, min(w, h) * .10); self.c.translate(-k * .8, -k); self.c.drawPath(path, paint(mix(dark, "#1c1440", .45), shade, blur=k, pen=k * 1.6)); self.c.translate(k * 1.6, k * 1.9); self.c.drawPath(path, paint("#ffffff", .32, blur=k * .7, pen=k * .9)); self.c.restore()
    def shine(self, x, y, rx, ry, turn=0, a=.85): self.fill(oval(x, y, rx, ry, turn), "#ffffff", a=a, blur=max(.6, min(rx, ry) * .25))
    def array(self): return self.s.makeImageSnapshot().toarray(colorType=skia.kRGBA_8888_ColorType)
    def image(self): return Image.fromarray(self.array(), "RGBA")

def save(im, name, size=None, q=88):
    im = im.image() if isinstance(im, Sheet) else im
    if size: im = im.resize(size if isinstance(size, tuple) else (size, round(size * im.height / im.width)), Image.LANCZOS)
    f = OUT / f"{name}.webp"; f.parent.mkdir(parents=True, exist_ok=True); im.save(f, quality=q, method=6, alpha_quality=92); return im
