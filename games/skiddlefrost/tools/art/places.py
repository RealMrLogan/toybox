"""Paints what is outside each window, and the same as it looks through the frost."""
import math, random, sys
from scipy import ndimage
from glass import *

W, H = 1440, 900

class Scene(Sheet):
    def __init__(self, seed, *sky): super().__init__(W, H); self.r = random.Random(seed); self.c.drawRect(skia.Rect(W, H), paint(shader=down(0, H, *sky)))
    def light(self, x, y, r, c, a=.8): self.c.drawPath(oval(x, y, r), paint(shader=glow(x, y, r, rgb(c, a), rgb(c, a * .35), rgb(c, 0))))
    def stars(self, n, y1, big=2.6):
        for _ in range(n): x, y, k = self.r.uniform(0, W), self.r.uniform(0, y1), self.r.uniform(.8, big); self.fill(oval(x, y, k), "#ffffff", a=self.r.uniform(.4, 1))
    def ridge(self, y, rough, top, bottom, step=60, snow=None, seed=None):
        r = random.Random(seed or self.r.random()); pts = [(-80, y)]; x = -80
        while x < W + 80: x += r.uniform(.6, 1.4) * step; pts.append((x, y + r.uniform(-rough, rough)))
        p = skia.Path(); p.addPoly([skia.Point(*q) for q in [(-80, H + 9)] + pts + [(W + 99, H + 9)]], True); self.c.drawPath(p, paint(shader=down(y - rough, H, top, bottom)))
        if snow:
            for i in range(1, len(pts) - 1):
                (ax, ay), (bx, by), (cx, cy) = pts[i - 1], pts[i], pts[i + 1]
                if by < ay and by < cy: k = .5; self.fill(poly((bx, by), (bx + (ax - bx) * k, by + (ay - by) * k), (bx + (ax - bx) * k * .5, by + (ay - by) * k * .5 + 8), (bx - 4, by + 34), (bx + (cx - bx) * k * .5, by + (cy - by) * k * .5 + 6), (bx + (cx - bx) * k, by + (cy - by) * k)), snow, a=.92)
        return pts
    def hills(self, y, high, top, bottom, step=240):
        pts = [(x, y + high * math.sin(x / step + y) + high * .4 * math.sin(x / step * 2.3 + 1)) for x in range(-40, W + 80, 40)]; self.c.drawPath(blob([(-60, H + 60)] + pts + [(W + 60, H + 60)]), paint(shader=down(y - high, H, top, bottom))); return lambda x: y + high * math.sin(x / step + y) + high * .4 * math.sin(x / step * 2.3 + 1)
    def pine(self, x, y, h, c, snow=None):
        self.fill(poly((x - h * .04, y), (x + h * .04, y), (x + h * .03, y - h * .2), (x - h * .03, y - h * .2)), mix(c, "#2a1430", .6))
        for i in range(5):
            k = 1 - i / 5.6; yy = y - h * (.10 + .17 * i); w = h * .30 * k; hh = h * .32
            t = blob([(x - w, yy), (x - w * .4, yy - 4), (x, yy + 5), (x + w * .4, yy - 4), (x + w, yy), (x + w * .3, yy - hh * .62), (x, yy - hh), (x - w * .3, yy - hh * .62)]); self.c.drawPath(t, paint(shader=down(yy - hh, yy, mix(c, "#ffffff", .10), mix(c, "#0a0a30", .35))))
            if snow: self.fill(blob([(x - w * .5, yy - hh * .36), (x - w * .15, yy - hh * .30), (x + w * .1, yy - hh * .42), (x, yy - hh), (x - w * .22, yy - hh * .66)]), snow, a=.9)
    def windowlight(self, x, y, w, h, c="#ffd066"): self.light(x + w / 2, y + h / 2, max(w, h) * 2.2, c, .5); self.c.drawRect(skia.Rect.MakeXYWH(x, y, w, h), paint(shader=down(y, y + h, "#fff3b0", c))); self.c.drawLine(x + w / 2, y, x + w / 2, y + h, paint("#6a3422", pen=max(2, w * .09))); self.c.drawLine(x, y + h / 2, x + w, y + h / 2, paint("#6a3422", pen=max(2, w * .09)))
    def snowing(self, n):
        for _ in range(n): k = self.r.uniform(1.5, 5); self.fill(oval(self.r.uniform(0, W), self.r.uniform(0, H), k), "#ffffff", a=self.r.uniform(.4, .95), blur=k * .3)

def cottage():
    s = Scene(1, "#141a5c", "#3f2f8f", "#a34a9c", "#ff8f7a", "#ffc37a"); s.stars(160, 420); s.light(1090, 190, 240, "#fff0c0", .55); s.fill(oval(1090, 190, 62), "#fff6d8"); s.fill(oval(1072, 178, 12), "#ecd8b0", a=.6); s.fill(oval(1108, 208, 17), "#ecd8b0", a=.5)
    s.ridge(500, 80, "#6a56b8", "#8a5cae", 110, "#e9dcff"); h1 = s.hills(590, 26, "#8f86dc", "#5a50a8"); [s.pine(x, h1(x) + 12, s.r.uniform(90, 150), "#2c5a86", "#c9d6ff") for x in range(20, W, 62)]; h2 = s.hills(680, 24, "#c5ccff", "#7f86d6", 200)
    for x, w, c in ((210, 190, "#b8405a"), (560, 230, "#8a4a9c"), (930, 200, "#c25a3a"), (1240, 170, "#7a4ab0")):
        y = h2(x + w / 2) + 26; hh = w * .52; s.c.drawRect(skia.Rect.MakeXYWH(x, y - hh, w, hh), paint(shader=down(y - hh, y, c, mix(c, "#1c1050", .5)))); s.fill(poly((x + w * .7, y - hh - w * .52), (x + w * .84, y - hh - w * .52), (x + w * .84, y - hh), (x + w * .7, y - hh)), mix(c, "#1c1050", .4)); s.solid(blob([(x - 26, y - hh + 10), (x + w * .5, y - hh - w * .50), (x + w + 26, y - hh + 10), (x + w * .8, y - hh - 4), (x + w * .5, y - hh + 8), (x + w * .2, y - hh - 4)]), "#ffffff", "#a9b4f4", None, shade=.3)
        for k in (.14, .62): s.windowlight(x + w * k, y - hh * .70, w * .22, hh * .42)
        for i in range(4): s.fill(oval(x + w * .77 + i * 17, y - hh - w * .58 - i * 38, 15 + i * 7), "#ffffff", a=.34 - i * .06, blur=8)
    s.hills(800, 20, "#eef1ff", "#9aa4ec", 260); [s.pine(x, 850 + s.r.uniform(0, 40), h, "#1e6a6a", "#ffffff") for x, h in ((60, 330), (170, 230), (1330, 350), (1210, 210), (780, 170))]; s.snowing(150); return s
def train():
    s = Scene(2, "#0d1247", "#3a2a92", "#c2468f", "#ff7f6a", "#ffd07a"); s.stars(120, 300); s.light(420, 560, 420, "#ffe9a0", .75); s.fill(oval(420, 560, 70), "#fff6cc"); s.ridge(470, 150, "#7a4ab4", "#c25a9c", 150, "#ffd9ec"); s.ridge(590, 110, "#51359a", "#87408f", 130, "#ffc2dc"); s.hills(690, 22, "#3a2a80", "#251a5c")
    for i in range(9): x = 60 + i * 170; s.c.save(); p = skia.Path(); p.addRect(skia.Rect.MakeXYWH(x - 85, 610, 170, 210)); q = skia.Path(); q.addRoundRect(skia.Rect.MakeXYWH(x - 62, 660, 124, 260), 62, 62); s.c.clipPath(q, skia.ClipOp.kDifference, True); s.c.drawPath(p, paint(shader=down(600, 820, "#e88a6a", "#7a3a7a"))); [s.c.drawLine(x - 85, y, x + 85, y, paint("#6a2f6a", .35, pen=3)) for y in range(630, 820, 24)]; s.c.restore()
    s.c.drawRect(skia.Rect.MakeXYWH(0, 596, W, 20), paint("#ffb48a"))
    for i in range(6): x = 560 + i * 150; s.solid(blob([(x, 536), (x + 70, 530), (x + 140, 536), (x + 142, 590), (x + 70, 594), (x, 590)]), "#e8404e", "#8a1c4c", "#2a1040", 3); [s.windowlight(x + 14 + j * 42, 546, 28, 22) for j in range(3)]; [s.fill(oval(x + k, 596, 11), "#2a1040") for k in (26, 114)]
    s.solid(blob([(440, 548), (520, 540), (552, 536), (552, 592), (440, 592), (430, 572)]), "#3f66d8", "#1c2470", "#160c36", 3); s.solid(oval(462, 530, 13, 24), "#3f66d8", "#1c2470", "#160c36", 3); [s.fill(oval(440 - i * -34, 480 - i * 20, 20 + i * 11), "#ffffff", a=.75 - i * .1, blur=6) for i in range(7)]
    f = s.hills(810, 24, "#1f8a86", "#123a62", 210); [s.pine(x, f(x) + 30, s.r.uniform(120, 260), "#17686e", "#ffd9ec") for x in range(-10, W, 95)]; return s
def greenhouse():
    s = Scene(3, "#0b4a5c", "#0f7a6c", "#4ab868", "#f4e07a"); s.light(980, 220, 560, "#fff7a8", .85)
    for i in range(8): x = 980 + (i - 3.5) * 60; s.fill(poly((980, 160), (x + (i - 3.5) * 190, 960), (x + (i - 3.5) * 190 + 90, 960)), "#fffbd0", a=.13, blur=10)
    def leaf(x, y, a, L, w, c):
        s.c.save(); s.c.translate(x, y); s.c.rotate(a); p = blob([(0, 0), (L * .3, -w), (L * .75, -w * .6), (L, 0), (L * .75, w * .6), (L * .3, w)]); s.solid(p, mix(c, "#d8ff8a", .35), mix(c, "#04263a", .45), None, shade=.4); s.line(blob([(0, 0), (L * .5, -3), (L * .94, 0)], False), mix(c, "#eaffb0", .55), 4, a=.8); [s.line(blob([(L * k, 0), (L * (k + .13), d * w * .66)], False), mix(c, "#eaffb0", .5), 2.5, a=.6) for k in (.2, .36, .52, .68) for d in (-1, 1)]; s.c.restore()
    r = s.r; cols = ["#0f7a5a", "#1a9a5c", "#0c6a6c", "#3cae4a"]
    for y0, k in ((940, .75), (980, 1.0)):
        for x in range(-40, W + 60, 70): [leaf(x + r.uniform(-30, 30), y0, r.uniform(-150, -30), r.uniform(240, 460) * k, r.uniform(30, 58) * k, r.choice(cols)) for _ in range(2)]
    for x in range(0, W, 120): leaf(x + r.uniform(-40, 40), -30, r.uniform(40, 140), r.uniform(150, 300), r.uniform(26, 46), r.choice(cols[:3]))
    for x, y, k, c1, c2 in ((180, 560, 1.3, "#ff5a8a", "#a81c6a"), (420, 700, 1.0, "#ffb02e", "#d4501c"), (720, 620, 1.2, "#b86aff", "#4c2ab0"), (1010, 720, 1.1, "#ff6a4a", "#b01c4a"), (1260, 580, 1.4, "#ff86d0", "#b02a90"), (580, 470, .8, "#fff07a", "#e8901c"), (1130, 470, .7, "#7ad0ff", "#2a5ac8"), (320, 390, .7, "#ff7a5a", "#b8304a")):
        s.light(x, y, 130 * k, c1, .35)
        for i in range(8): s.solid(oval(x + 44 * k * math.cos(i * .785), y + 44 * k * math.sin(i * .785), 38 * k, 20 * k, math.degrees(i * .785)), c1, c2, None, shade=.3)
        s.solid(oval(x, y, 21 * k), "#fff3a0", "#e89a1c", None)
    for x, y, c in ((840, 330, "#ff9c2e"), (520, 250, "#4ad0ff"), (240, 240, "#ff6ab8")): [s.solid(oval(x + d * 20, y - 6 + 18 * j, 22 - 5 * j, 16 - 3 * j, d * -30), c, mix(c, "#4a1060", .5), "#2a1030", 2.5) for d in (-1, 1) for j in (0, 1)]; s.line(blob([(x, y - 14), (x, y + 22)], False), "#2a1030", 6)
    return s
def lighthouse():
    s = Scene(4, "#070f3e", "#10357c", "#14749a", "#4ac2b0"); s.stars(240, 520, 3)
    for j, (c, y) in enumerate((("#4affb0", 210), ("#58e0ff", 150), ("#c070ff", 250))):
        for i in range(0, W, 9): yy = y + 60 * math.sin(i / 170 + j) + 26 * math.sin(i / 61 + j * 2); L = 170 + 60 * math.sin(i / 43 + j) + 40 * math.sin(i / 17); s.c.drawRect(skia.Rect.MakeXYWH(i, yy - L, 10, L + 26), paint(shader=skia.GradientShader.MakeLinear([(0, yy - L), (0, yy + 26)], [rgb(c, 0), rgb(c, .42), rgb(c, 0)], [0, .82, 1])))
    s.ridge(560, 26, "#1a4a86", "#12386e", 150); s.fill(poly((1090, 316), (-60, 130), (-60, 420)), "#fff4b0", a=.34, blur=16); s.fill(poly((1090, 316), (W + 60, 230), (W + 60, 420)), "#fff4b0", a=.34, blur=12)
    s.c.drawRect(skia.Rect.MakeXYWH(0, 590, W, 320), paint(shader=down(590, 900, "#1f8aa8", "#0c2a6a"))); r = s.r
    for y in range(600, 900, 13): [s.line(blob([(x, y), (x + 20 + (y - 600) * .12, y - 3 - (y - 600) * .02), (x + 46 + (y - 600) * .2, y)], False), r.choice(["#8ff0e0", "#4ac0d8", "#ffffff", "#ffe9a0"]), 1.5 + (y - 600) * .014, a=r.uniform(.25, .8)) for x in [r.uniform(-40, W) for _ in range(16)]]
    s.solid(blob([(860, 660), (930, 590), (1010, 560), (1110, 548), (1210, 566), (1290, 610), (1360, 670), (1100, 690)]), "#5a6ab8", "#1c1c58", None); t = poly((1046, 560), (1062, 344), (1118, 344), (1134, 560)); s.solid(t, "#ffffff", "#b0a8e0", None); s.c.save(); s.c.clipPath(t, skia.ClipOp.kIntersect, True); [s.fill(poly((1030, y), (1150, y - 16), (1150, y + 26), (1030, y + 42)), "#ea3a50") for y in (380, 464, 548)]; s.c.restore()
    s.c.drawRect(skia.Rect.MakeXYWH(1052, 334, 76, 12), paint("#2a1c50")); s.light(1090, 316, 180, "#fff6b0", 1); s.c.drawRect(skia.Rect.MakeXYWH(1070, 296, 40, 38), paint("#fffbe0")); s.solid(poly((1058, 298), (1090, 262), (1122, 298)), "#ea3a50", "#8a1c40", None); s.windowlight(1190, 560, 24, 24); s.solid(poly((1170, 556), (1206, 526), (1242, 556)), "#c25a3a", "#702a3a", None)
    s.solid(blob([(330, 700), (440, 712), (560, 696), (530, 744), (370, 746)]), "#e8604a", "#7a2040", None); s.solid(poly((440, 700), (440, 540), (560, 690)), "#fff3d8", "#d0b0c8", None); s.solid(poly((428, 700), (428, 570), (350, 692)), "#ffd06a", "#d47a3a", None); return s
def clock():
    s = Scene(5, "#3a1c6a", "#a33a7a", "#ff7a4a", "#ffc04a", "#fff0a0"); s.light(380, 470, 520, "#fff6b0", .8); s.fill(oval(380, 470, 84), "#fffbe0")
    for x, y, k in ((160, 170, 1), (700, 120, 1.3), (1180, 230, 1.1), (900, 330, .8)): [s.fill(oval(x + dx * k, y + dy * k, rx * k, ry * k), c, a=.75, blur=6) for dx, dy, rx, ry, c in ((0, 10, 120, 20, "#ff9c8a"), (-30, 0, 60, 26, "#ffc09a"), (34, -8, 54, 30, "#ffd8a8"))]
    r = s.r
    for y, c, k in ((620, "#c2557a", .7), (720, "#8a3a80", .9), (830, "#4a2470", 1.2)):
        x = -40
        while x < W: w = r.uniform(80, 150) * k; h = r.uniform(60, 190) * k; s.c.drawRect(skia.Rect.MakeXYWH(x, y - h, w, H), paint(shader=down(y - h, y + 140, mix(c, "#ffd08a", .2), mix(c, "#1c0c40", .35)))); roof = r.choice([poly((x - 8, y - h), (x + w / 2, y - h - w * .6), (x + w + 8, y - h)), blob([(x, y - h + 4), (x + w * .1, y - h - w * .3), (x + w / 2, y - h - w * .52), (x + w * .9, y - h - w * .3), (x + w, y - h + 4)])]); s.c.drawPath(roof, paint(shader=down(y - h - w * .6, y - h, mix(c, "#3adac0", .35), mix(c, "#1c0c40", .4)))); [s.c.drawRect(skia.Rect.MakeXYWH(x + w * q, y - h + 22 + j * 36, w * .16, 18), paint("#ffe07a", r.choice([.95, .95, .25]))) for q in (.16, .42, .68) for j in range(6)]; x += w + r.uniform(-6, 16)
    x, w = 960, 190; s.c.drawRect(skia.Rect.MakeXYWH(x, 300, w, H), paint(shader=down(300, 900, "#e08a5a", "#5a2470"))); s.c.drawRect(skia.Rect.MakeXYWH(x - 14, 290, w + 28, 24), paint("#ffce8a")); s.c.drawRect(skia.Rect.MakeXYWH(x - 14, 530, w + 28, 20), paint("#ffb06a")); s.solid(poly((x - 20, 292), (x + w / 2, 90), (x + w + 20, 292)), "#3ac0a8", "#1c4a7a", None); s.light(x + w / 2, 420, 170, "#fff3b0", .8); s.solid(oval(x + w / 2, 420, 80), "#fffdf0", "#ffdc8a", "#5a2440", 5); [s.line(blob([(x + w / 2 + 64 * math.cos(a * .5236), 420 + 64 * math.sin(a * .5236)), (x + w / 2 + 72 * math.cos(a * .5236), 420 + 72 * math.sin(a * .5236))], False), "#5a2440", 5) for a in range(12)]; s.line(blob([(x + w / 2, 420), (x + w / 2 - 24, 384)], False), "#5a2440", 9); s.line(blob([(x + w / 2, 420), (x + w / 2 + 34, 372)], False), "#5a2440", 6); s.solid(oval(x + w / 2, 420, 8), "#ff6a5a", "#a81c4a", None); [s.windowlight(x + 30 + 80 * i, 590 + 110 * j, 40, 60) for i in (0, 1) for j in (0, 1, 2)]
    for bx, by, k, c in ((560, 250, 1, "#ea4a5a"), (250, 210, .6, "#4a8ae8"), (1310, 180, .8, "#ffb02e")): b = blob([(bx, by - 80 * k), (bx + 62 * k, by - 30 * k), (bx + 40 * k, by + 36 * k), (bx, by + 62 * k), (bx - 40 * k, by + 36 * k), (bx - 62 * k, by - 30 * k)]); s.solid(b, c, mix(c, "#4a1060", .5), None); s.line(blob([(bx, by - 78 * k), (bx - 24 * k, by - 10 * k), (bx - 10 * k, by + 56 * k)], False), "#fff0c0", 7 * k, a=.7); [s.c.drawLine(bx + d * 22 * k, by + 50 * k, bx + d * 12 * k, by + 88 * k, paint("#5a2440", pen=2)) for d in (-1, 1)]; s.solid(blob([(bx - 16 * k, by + 86 * k), (bx + 16 * k, by + 86 * k), (bx + 12 * k, by + 108 * k), (bx - 12 * k, by + 108 * k)]), "#c98a4a", "#6a3424", None)
    return s
def dome():
    s = Scene(6, "#060420", "#1c0c56", "#4a1c86", "#a83a9c"); r = s.r
    for _ in range(90): t = r.uniform(-.2, 1.2); x, y = W * t, 700 - 560 * t + r.gauss(0, 80); s.light(x, y, r.uniform(70, 210), r.choice(["#ff6ac0", "#7a6aff", "#4ad0ff", "#ffb06a", "#c04aff"]), .22)
    s.stars(700, H, 2.6)
    for _ in range(260): t = r.uniform(-.1, 1.1); s.fill(oval(W * t, 700 - 560 * t + r.gauss(0, 60), r.uniform(1, 3)), "#ffffff", a=r.uniform(.4, 1))
    for _ in range(16): x, y, k = r.uniform(0, W), r.uniform(0, H), r.uniform(8, 20); s.light(x, y, k * 2, "#ffffff", .5); [s.line(blob([(x - dx * k, y - dy * k), (x + dx * k, y + dy * k)], False), "#ffffff", 2) for dx, dy in ((1, 0), (0, 1))]
    s.light(1050, 330, 330, "#ffb06a", .4); s.c.save(); s.c.clipRect(skia.Rect(W, 330)); s.line(oval(1050, 330, 250, 56, -16), "#ffe0a0", 26, a=.8); s.c.restore(); p = oval(1050, 330, 140); s.solid(p, "#ffcf7a", "#d4508a", None); s.c.save(); s.c.clipPath(p, skia.ClipOp.kIntersect, True); [s.line(blob([(890, y + 40), (1050, y + 12), (1210, y - 40)], False), c, w, a=.55) for y, c, w in ((250, "#ff8a6a", 26), (310, "#fff0b0", 16), (370, "#e85a8a", 30), (430, "#ffb06a", 18))]; s.c.restore()
    s.c.save(); q = skia.Path(); q.addRect(skia.Rect.MakeLTRB(700, 330, W, 700)); s.c.clipPath(q); s.line(oval(1050, 330, 250, 56, -16), "#ffe0a0", 26, a=.95); s.line(oval(1050, 330, 224, 46, -16), "#ff9c8a", 9, a=.8); s.c.restore()
    s.light(300, 260, 170, "#4affd0", .4); s.solid(oval(300, 260, 74), "#8affe0", "#1c5aa8", None); [s.fill(oval(x, y, a, b, -14), "#2aa89a", a=.5) for x, y, a, b in ((276, 240, 30, 13), (326, 284, 26, 10), (300, 212, 18, 7))]; s.solid(oval(640, 160, 34), "#ff9cc8", "#7a2a9c", None); s.solid(oval(520, 600, 46), "#8ab0ff", "#3a2a9c", None)
    s.fill(poly((760, 560), (380, 800), (440, 830)), "#9cf0ff", a=.5, blur=9); s.fill(oval(762, 560, 20), "#ffffff"); s.light(762, 560, 80, "#9cf0ff", .8); s.hills(830, 20, "#3a1c7a", "#140a3c", 220)
    for x, k in ((180, 1), (1240, 1.2)): s.solid(blob([(x - 70 * k, 850), (x - 66 * k, 790), (x, 750 - 10 * k), (x + 66 * k, 790), (x + 70 * k, 850)]), "#7a6ad8", "#2a1c70", None); s.fill(poly((x - 12, 756), (x + 18, 748), (x + 58 * k, 690), (x + 34 * k, 676)), "#c0b0ff")
    return s

def frosted(im):
    """Seen through a frosted pane: soft, pale and cold, but still its own colours."""
    a = np.asarray(im.convert("RGB").resize((360, 225), Image.LANCZOS)).astype(np.float32); a = ndimage.gaussian_filter(a, (9, 9, 0), mode="nearest"); g = a.mean(-1, keepdims=True); a = g + (a - g) * 1.25; a = np.clip(a, 0, 255)
    pale = np.array([226, 238, 252], np.float32); out = a * .40 + pale * .60; return Image.fromarray(np.clip(out, 0, 255).astype(np.uint8), "RGB")

if __name__ == "__main__":
    for f in (cottage, train, greenhouse, lighthouse, clock, dome):
        if sys.argv[1:] and f.__name__ not in sys.argv[1:]: continue
        im = f().image().convert("RGB"); save(im, f"place/{f.__name__}", q=84); save(frosted(im), f"place/{f.__name__}-frost", q=92)
