"""Bent glass tubes with light in them: how everything in the game is drawn. Needs skia-python, numpy and Pillow.

A drawing is a list of strokes on a grid where the middle is (0, 0) and y goes down: (SVG path, colour) or (SVG path, colour, thickness).
"""
import pathlib, re
import numpy as np, skia
from PIL import Image

HERE = pathlib.Path(__file__).resolve().parent
ASSETS = HERE.parent.parent / "app/src/main/assets"
NIGHT = 0x0B0A1E
PINK, CYAN, LIME, ORANGE, VIOLET, YELLOW, RED, WHITE, MINT, BLUE = 0xFF2E88, 0x19E3FF, 0xB6FF2E, 0xFF8A1F, 0xB45CFF, 0xFFE04A, 0xFF3B4E, 0xF4FBFF, 0x3AF5B5, 0x3F7BFF

def mix(a, b, k): return sum(int((a >> s & 255) * (1 - k) + (b >> s & 255) * k) << s for s in (16, 8, 0))
def col(c, a=1.0): return skia.Color(c >> 16 & 255, c >> 8 & 255, c & 255, int(255 * a))
def path(p):
    """Reads M, L, Q, C and Z as in an SVG path, always from the middle of the grid; and "O x y rx ry" for a whole oval, "A x y r from sweep" for part of a ring."""
    if not isinstance(p, str): return p
    out = skia.Path()
    for name, rest in re.findall(r"([MLQCZOA])([^MLQCZOA]*)", p):
        n = [float(v) for v in re.findall(r"-?[\d.]+", rest)]
        if name == "M": out.moveTo(*n[:2]); n = n[2:]; name = "L"
        if name == "L": [out.lineTo(*n[i:i + 2]) for i in range(0, len(n), 2)]
        elif name == "Q": [out.quadTo(*n[i:i + 4]) for i in range(0, len(n), 4)]
        elif name == "C": [out.cubicTo(*n[i:i + 6]) for i in range(0, len(n), 6)]
        elif name == "O": x, y, a, b = (n + n[2:])[:4]; out.addOval(skia.Rect.MakeLTRB(x - a, y - b, x + a, y + b))
        elif name == "A": x, y, r, a, d = n; out.addArc(skia.Rect.MakeLTRB(x - r, y - r, x + r, y + r), a, d)
        elif name == "Z": out.close()
    return out

class Sheet:
    """A see-through picture, [px] across, that shows from -reach to reach."""
    def __init__(self, px, reach, tall=None, reach_y=None):
        self.w, self.h = px, tall or px; self.s = skia.Surface(self.w, self.h); self.c = self.s.getCanvas(); self.c.clear(0)
        self.k = px / 2 / reach; self.c.translate(self.w / 2, self.h / 2); self.c.scale(self.k, self.k)
    def stroke(self, p, c, w, a=1.0, blur=0, fill=False):
        paint = skia.Paint(Color=col(c, a), AntiAlias=True, StrokeWidth=w, Style=skia.Paint.kFill_Style if fill else skia.Paint.kStroke_Style, StrokeCap=skia.Paint.kRound_Cap, StrokeJoin=skia.Paint.kRound_Join)
        if blur: paint.setMaskFilter(skia.MaskFilter.MakeBlur(skia.kNormal_BlurStyle, blur))
        self.c.drawPath(path(p), paint)
    def fill(self, p, c, a=1.0, blur=0): self.stroke(p, c, 0, a, blur, True)
    def dot(self, x, y, r, c, a=1.0, blur=0): q = skia.Path(); q.addCircle(x, y, r); self.fill(q, c, a, blur)
    def lit(self, strokes, w, glow=1.0, back=True):
        """Tubes with the light on: the glow of all of them, then the glass, then the hot middle."""
        s = [(path(x[0]), x[1], x[2] if len(x) > 2 else w) for x in strokes]
        if back:
            for p, c, t in s: self.stroke(p, NIGHT, t * 2.0, .55)
        for p, c, t in s: self.stroke(p, c, t * 2.6, .42 * glow, t * 1.5)
        for p, c, t in s: self.stroke(p, c, t * 1.4, .6 * glow, t * .5)
        for p, c, t in s: self.stroke(p, c, t); self.stroke(p, mix(c, WHITE, .55), t * .58); self.stroke(p, WHITE, t * .26)
        return self
    def dead(self, strokes, w):
        """The same tubes with the light off: grey glass, a shine along it, and the clips that hold it."""
        for x in strokes:
            p = path(x[0]); t = x[2] if len(x) > 2 else w
            self.stroke(p, 0x05040F, t * 1.7, .55); self.stroke(p, mix(0x4A4A70, x[1], .22), t); self.stroke(p, 0x77789C, t * .5, .8); self.stroke(p, 0xC9CBE8, t * .16, .8)
            m = skia.PathMeasure(p, False); long = m.getLength(); at = long * .15
            while at < long and long > t * 8: q = m.getPosTan(at)[0]; self.dot(q.x(), q.y(), t * .75, 0x23223F); at += max(long * .35, t * 9)
        return self
    def image(self):
        return Image.fromarray(np.asarray(self.s.toarray(colorType=skia.kRGBA_8888_ColorType)).copy(), "RGBA")

def save(im, name, q=90):
    f = ASSETS / f"art/{name}.webp"; f.parent.mkdir(parents=True, exist_ok=True); im.save(f, quality=q, method=6, exact=True); return f
