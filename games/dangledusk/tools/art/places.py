"""Paints the lit cloth of the six acts with far scenery on it, the name, and the icon. Give it names to do only those."""
import sys
from shadow import *
import friends

W, H = 1600, 1000    # sixteen units by ten: the stage, and a bit more above it
ACTS = {  # light in the middle, at the edge, and the shade of far things
    "lanterns": ((255, 219, 146), (196, 84, 38), (150, 62, 38)), "bamboo": ((232, 240, 158), (62, 122, 74), (44, 92, 62)), "sea": ((190, 240, 232), (24, 98, 128), (18, 74, 106)),
    "dunes": ((255, 206, 150), (182, 62, 74), (132, 42, 66)), "clock": ((255, 214, 196), (140, 58, 120), (104, 40, 96)), "storm": ((206, 214, 250), (54, 52, 124), (38, 34, 92)),
}
def far(col, k): return tuple(int(v * k) for v in col)
def hills(dice, y, a, n=4): pts = [(-1, 11, 0), (-1, y)]; [pts.append((x, y - a * dice.random())) for x in [i * 18 / n for i in range(n + 1)]]; return blob(*pts, (18, 11, 0))
def box(x, y, w, h): return poly((x, y), (x + w, y), (x + w, y + h), (x, y + h))

def lanterns(f, n, d):
    for i in range(9):
        x = i * 1.95 - .6 + d.random() * .3; w = 1.5 + d.random() * .4; y = 6.6 + abs(i - 4) * -.35 + d.random() * .7; f.cut(box(x, y, w, 5)); f.cut(blob((x - .4, y + .15, 0), (x + .1, y - .1), (x + w / 2, y - .75, 0), (x + w - .1, y - .1), (x + w + .4, y + .15, 0))); [f.pane(box(x + .25 + k * .55, y + .55 + r * .95, .3, .42), AMBER, .02) for k in range(2) for r in range(3) if d.random() < .6]
    for s in range(2): q = blob((-1, 1.6 + s * .8), (5, 3.0 + s * .7), (11, 2.7 + s * .7), (17, 1.5 + s * .8), close=False); f.line(q, .03); m = skia.PathMeasure(q, False); [(f.cut(oval(p.x(), p.y() + .32, .2, .24)), f.pane(oval(p.x(), p.y() + .32, .14, .17), (RED, AMBER, ORANGE)[k % 3], 0)) for k in range(1, 12) for p in [m.getPosTan(m.getLength() * k / 12)[0]]]
    for x in [i * .8 for i in range(21)]: n.cut(blob((x, 10.1, 0), (x + .2, 9.75), (x + .4, 9.6, 0), (x + .6, 9.75), (x + .8, 10.1, 0)))
def bamboo(f, n, d):
    for i in range(17):
        x = i * 1.0 + d.random() * .5 - .3; w = .13 + d.random() * .16; lean = d.random() * .5 - .25
        if 5 < x < 10.5 and d.random() < .55: continue
        for k in range(8): y = k * 1.35; f.cut(poly((x + lean * y / 10 - w, y + .04), (x + lean * y / 10 + w, y + .04), (x + lean * (y + 1.3) / 10 + w * .9, y + 1.3), (x + lean * (y + 1.3) / 10 - w * .9, y + 1.3)))
        for k in range(5): y = d.random() * 7; s = d.choice((-1, 1)); [f.cut(moved(drop(0, 0, .085, 0, 7), x + lean * y / 10, y, (0 if s > 0 else 180) + s * (18 + 26 * t), 1)) for t in range(3)]
    f.cut(hills(d, 9.0, .8)); [n.cut(moved(drop(0, 0, .1, 0, 6), x * .42, 10.1, -90 + d.random() * 60 - 30, 1)) for x in range(40)]
def sea(f, n, d):
    f.pane(oval(12.6, 2.5, 1.25), CREAM, .03); [f.line(blob((12.6 - w, 4.35 + i * .33), (12.6, 4.31 + i * .33), (12.6 + w, 4.35 + i * .33), close=False), .05, CREAM) for i, w in enumerate((1.3, .9, 1.1, .6, .8))]
    for r in range(3): y = 7.0 + r * .95; pts = [(-1, 11, 0)]; [pts.extend([(x * 1.3 - 1 + r * .5, y + .12, 0), (x * 1.3 - .3 + r * .5, y - .3)]) for x in range(15)]; f.cut(blob(*pts, (18, 11, 0)), 1 - r * .12)
    f.cut(blob((2.2, 6.9, 0), (2.9, 7.5), (4.7, 7.5), (5.6, 6.8, 0))); f.line(blob((3.8, 7), (3.8, 4.2), close=False), .07); f.cut(blob((3.9, 4.3, 0), (5.3, 5.6), (5.2, 6.5, 0), (3.9, 6.6, 0))).pane(blob((4.05, 4.8, 0), (4.95, 5.7), (4.9, 6.3, 0), (4.05, 6.4, 0)), RED, .03); f.cut(poly((3.7, 4.6), (3.7, 6.5), (2.5, 6.4)))
    for x in range(26): n.line(blob((x * .65, 10.1), (x * .65 + .12, 9.85), (x * .65 - .08, 9.6 + d.random() * .15), close=False), .1)
def dunes(f, n, d):
    f.pane(oval(4.0, 2.7, 1.1), "#ffcf6a", .03); f.cut(blob((-1, 11, 0), (-1, 7.2), (3, 6.4), (7, 7.6), (11, 6.7), (17, 7.8), (18, 11, 0)), .85); f.cut(blob((-1, 11, 0), (-1, 8.6), (5, 8.2), (10, 9.0), (15, 8.0), (18, 8.6), (18, 11, 0)))
    for i in range(4): x = 8.2 + i * 1.7; y = 6.95 + (i - 1) * .1; f.cut(blob((x - .5, y - .25), (x - .25, y - .6), (x, y - .4), (x + .22, y - .62), (x + .45, y - .3), (x + .62, y - .7), (x + .85, y - .72), (x + .84, y - .58), (x + .7, y - .5), (x + .55, y - .05), (x - .45, y))); [f.line(blob((x + k, y - .1), (x + k + .03, y + .42), close=False), .06) for k in (-.4, -.2, .2, .4)]
    f.cut(oval(14.4, 5.6, .8, .75)).cut(box(13.7, 5.8, 1.4, 2.4)).line(blob((14.4, 5), (14.4, 4.5), close=False), .06); f.pane(blob((14.15, 7.8, 0), (14.15, 6.9), (14.4, 6.6, 0), (14.65, 6.9), (14.65, 7.8, 0)), AMBER, .02); [n.cut(moved(drop(0, 0, .07, 0, 5), x * .5, 10.1, -90 + d.random() * 50 - 25, 1)) for x in range(34) if d.random() < .6]
def clock(f, n, d):
    def gear(x, y, r, t): f.cut(less(both(oval(x, y, r * .86), moved(star(0, 0, r, t, .82), x, y)), oval(x, y, r * .62))); [f.line(blob((x, y), (x + math.cos(a) * r * .7, y + math.sin(a) * r * .7), close=False), r * .11) for a in [k * math.tau / 6 for k in range(6)]]; f.cut(oval(x, y, r * .2))
    gear(2.2, 3.0, 1.7, 14); gear(4.6, 5.2, 1.2, 11); gear(14.2, 3.2, 1.5, 13); gear(12.2, 5.0, 1.1, 10)
    for x, h, w in ((-.2, 6.6, 1.5), (1.7, 7.6, 1.4), (4.1, 7.0, 1.2), (6.6, 6.0, 2.8), (10.6, 7.0, 1.2), (12.8, 7.5, 1.5), (14.9, 6.4, 1.5)): f.cut(box(x, h, w, 5)); f.cut(blob((x - .12, h + .1, 0), (x - .1, h - .4), (x + w / 2, h - w * .75, 0), (x + w + .1, h - .4), (x + w + .12, h + .1, 0))); [f.pane(blob((x + w * q - .13, h + 1.2 + r, 0), (x + w * q - .13, h + .8 + r), (x + w * q, h + .6 + r, 0), (x + w * q + .13, h + .8 + r), (x + w * q + .13, h + 1.2 + r, 0)), AMBER, .02) for q in (.3, .7) for r in (0, 1.1, 2.2) if d.random() < .75]
    f.pane(oval(8, 7.0, .7), CREAM, .06).line(blob((8, 7), (8, 6.5), close=False), .06).line(blob((8, 7), (8.35, 7.15), close=False), .06); [n.cut(box(x * .5, 9.72, .3, .5)) for x in range(33)]
def storm(f, n, d):
    for x, y, s in ((2.4, 2.0, 1.2), (6.5, 1.3, .9), (11.2, 1.7, 1.1), (14.6, 2.6, 1.2)): f.cut(both(both(oval(x, y, s * .8), oval(x - s, y + s * .3, s * .55)), both(oval(x + s, y + s * .25, s * .6), oval(x, y + s * .5, s * 1.5, s * .38))), .9)
    for x, y in ((3.2, 3.3), (13.6, 3.9)): f.pane(poly((x, y), (x + .5, y), (x + .2, y + .8), (x + .6, y + .8), (x - .2, y + 2.1), (x + .02, y + 1.15), (x - .3, y + 1.15)), AMBER, .03)
    f.cut(poly((-1, 11), (-1, 7.4), (1.2, 5.6), (2.2, 6.5), (3.8, 4.9), (6, 8.2), (7.8, 7.0), (9.6, 8.4), (12.2, 5.2), (13.4, 6.5), (14.6, 5.7), (18, 8.6), (18, 11))); [f.pane(poly((x, y + .15), (x + .55, y + .85), (x + .1, y + .7), (x - .2, y + 1.0), (x - .5, y + .8)), CREAM, .02) for x, y in ((3.8, 4.95), (12.2, 5.25), (1.2, 5.65))]
    f.cut(poly((-1, 11), (0, 8.4), (3, 9.3), (5, 8.7), (8, 9.5), (11, 8.6), (14, 9.3), (18, 8.3), (18, 11)), .8); [n.cut(poly((x * .7, 10.1), (x * .7 + .35, 9.55 + d.random() * .3), (x * .7 + .7, 10.1))) for x in range(24)]

def place(name):
    a, b, c = ACTS[name]; back = cloth(W, H, a, b, .5, .52, .72, seed=len(name)); back.save(OUT / f"place/{name}-cloth.webp", quality=80, method=6)
    d = random.Random(name); f = Hide(-.4, 0, 16.4, 10, px=80, tint=c); n = Hide(-.4, 0, 16.4, 10, px=80, tint=far(c, .42)); globals()[name](f, n, d)
    # Far from the cloth, so its shadow is pale and blurred, and the lower the paler.
    im = f.picture(soft=3.2, fringe=.25, ghost=0); al = np.asarray(im.getchannel("A")).astype(np.float32) * .50; im.putalpha(Image.fromarray(al.astype(np.uint8))); im.save(OUT / f"place/{name}-far.webp", quality=70, method=6)
    n.picture(soft=1.0, fringe=.3, ghost=0).crop((0, 9 * 80 + 24, n.w, n.h)).save(OUT / f"place/{name}-near.webp", quality=75, method=6)

FONT = OUT.parent / "fonts/Aladin.ttf"
def letter(h, ch, x, y, size, colour, turn=0):
    t = skia.Font(skia.Typeface.MakeFromFile(str(FONT)), size); p = t.getPath(t.textToGlyphs(ch)[0]); b = p.getBounds(); m = skia.Matrix(); m.setScale(1, 1); m.postTranslate(-b.centerX(), 0); m.postRotate(turn); m.postTranslate(x, y); q = skia.Path(p); q.transform(m)
    fat = skia.Path(); skia.Paint(Style=skia.Paint.kStrokeAndFill_Style, StrokeWidth=size * .17, StrokeJoin=skia.Paint.kRound_Join).getFillPath(q, fat); h.cut(fat); h.pane(q, colour, 0); return q.getBounds()
def logo():
    word = "Dangledusk"; px = 130; t = skia.Font(skia.Typeface.MakeFromFile(str(FONT)), 2.1); wide = [t.getPath(t.textToGlyphs(c)[0]).getBounds().width() + .44 for c in word]; total = sum(wide); h = Hide(-.5, -3.3, total + .5, .95, px=px); x = 0
    d = random.Random(4); cols = [RED, ORANGE, AMBER, JADE, TEAL, AMBER, VIOLET, ROSE, RED, ORANGE]
    for i, c in enumerate(word):
        cx = x + wide[i] / 2; y = math.sin(i * 1.9) * .13; top = {"D": 1.45, "l": 1.5, "d": 1.5, "k": 1.5}.get(c, 1.05); h.line(blob((cx, -3.3), (cx + .02, y - top), close=False), .045); letter(h, c, cx, y, 2.1, cols[i], d.uniform(-5, 5)); h.brad(cx, y - top + .02, .075); x += wide[i]
    h.save("logo", soft=.5)
def icon():
    n = 512; bg = cloth(n * 2, n * 2, (255, 226, 150), (206, 74, 34), .56, .42, .8, seed=9).resize((n, n), Image.LANCZOS); k = 262
    parts = [Hide(*friends.BOX, px=k, seed=i) for i in range(4)]; friends.dragon(*parts); b, t, h, j = [p.picture() for p in parts]; rot = lambda im, p, a: im.rotate(a, Image.BICUBIC, center=((p[0] - friends.BOX[0]) * k, (p[1] - friends.BOX[1]) * k))
    head = rot(Image.alpha_composite(rot(j, friends.JAW, -30), h), friends.NECK, 14); pup = Image.alpha_composite(Image.alpha_composite(t, b), head)
    fg = Image.new("RGBA", (n * 2, n * 2)); fg.alpha_composite(pup, (118, 300)); g = Image.open(OUT / "thing/glow.webp").convert("RGBA").resize((560, 560)); sp = Image.open(OUT / "thing/spark.webp").convert("RGBA").resize((250, 250), Image.LANCZOS)
    top = Image.new("RGBA", (n * 2, n * 2)); from PIL import ImageDraw; ImageDraw.Draw(top).line([(790, -10), (790, 330)], fill=(*HIDE, 255), width=13); top.alpha_composite(g, (790 - 280, 400 - 280)); top.alpha_composite(sp, (790 - 125, 420 - 125)); fg = Image.alpha_composite(fg, top)
    fg = fg.resize((n, n), Image.LANCZOS); store = bg.convert("RGBA"); store.alpha_composite(fg); root = OUT.parent.parent.parent.parent.parent; f = root / "fastlane/metadata/android/en-US/images/icon.png"; f.parent.mkdir(parents=True, exist_ok=True); store.convert("RGB").save(f)
    # Adaptive: 108 dp of which the middle 72 are sure to be seen.
    res = root / "app/src/main/res/drawable-nodpi"; res.mkdir(parents=True, exist_ok=True); size = 432; bg.resize((size, size), Image.LANCZOS).save(res / "ic_launcher_background.webp", quality=88, method=6); s = Image.new("RGBA", (size, size)); small = fg.resize((292, 292), Image.LANCZOS); s.alpha_composite(small, (66, 74)); ImageDraw.Draw(s).line([(66 + 790 * 292 / 1024, 0), (66 + 790 * 292 / 1024, 100)], fill=(*HIDE, 255), width=4); s.save(res / "ic_launcher_foreground.webp", quality=90, method=6)
    a = np.asarray(s).astype(np.float32); lum = a[..., :3].mean(-1); mono = np.where(lum < 150, a[..., 3], 0) + np.where((lum >= 150) & (a[..., 3] > 235) & (lum < 215), 60, 0); Image.fromarray(np.dstack([np.zeros_like(mono)] * 3 + [np.clip(mono, 0, 255)]).astype(np.uint8), "RGBA").save(res / "ic_launcher_monochrome.webp", quality=90, method=6)

if __name__ == "__main__":
    (OUT / "place").mkdir(parents=True, exist_ok=True); want = sys.argv[1:]
    for n in ACTS:
        if not want or n in want: place(n)
    if not want or "logo" in want: logo()
    if not want or "icon" in want: icon()
