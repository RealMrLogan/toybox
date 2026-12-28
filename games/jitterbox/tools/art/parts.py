"""Everything on a course, what Skip rides on, the name and the icon. A block is 160 across."""
from press import *
import skips
import pathlib
FONT = pathlib.Path(__file__).resolve().parent.parent.parent / "app/src/main/assets/fonts/Boogaloo.ttf"
B = 160

def spike(small=False):
    """In two plates: the body, and the light on it."""
    h = 62 if small else 132; w = 62 if small else 74; out = []
    body = poly((B / 2 - w, B), (B / 2 - 7, B - h - 8), (B / 2 + 5, B - h - 8), (B / 2 + w, B)); lit = poly((B / 2 - w * .62, B - 8), (B / 2 - 2, B - h * .78), (B / 2 - w * .08, B - 8))
    p = Plate(B, B); p.ink(body); out.append(p.done(3, wrap=False)); p = Plate(B, B); p.ink(lit); out.append(p.done(4, wrap=False)); return out

def motifs():
    """What is printed on the ground of each place, a block at a time."""
    m = {}; p = Plate(B, B); [p.ink(rect(x + 14, y + 14, 52, 26), rect(x - 26 + (y // 40 % 2) * 40, y + 14, 52, 26)) for x in (0, 80) for y in range(0, 0)]
    for y in range(3): [p.ink(rect((x * 80 + (40 if y % 2 else 0)) + 6, 12 + y * 50, 66, 36, 4)) for x in range(-1, 3)]
    m["city"] = p; p = Plate(B, B)
    for y in range(3): p.ink(line(curve(-20, 40 + y * 50, (0, 10 + y * 50, 40, 10 + y * 50), (80, 10 + y * 50, 80, 34 + y * 50), (80, 58 + y * 50, 120, 50 + y * 50), (150, 44 + y * 50, 180, 20 + y * 50)), 15))
    m["beach"] = p; p = Plate(B, B); p.ink(seg(0, 0, B, B, 13), seg(B, 0, 0, B, 13), rect(0, 0, B, 12), rect(0, B - 12, B, 12)); m["night"] = p
    p = Plate(B, B); p.ink(poly((B / 2, 14), (B - 26, B / 2), (B / 2, B - 14), (26, B / 2)), *[poly((x, B / 2 - 34), (x + 24, B / 2), (x, B / 2 + 34), (x - 24, B / 2)) for x in (0, B)]); p.cut(oval(B / 2, B / 2, 17)); m["fair"] = p
    p = Plate(B, B); p.ink(line(curve(26, 104, (24, 40, 66, 50), (92, 58, 84, 96)), 21), oval(124, 44, 12), star(120, 118, 24, 4, .2)); m["space"] = p
    p = Plate(B, B); p.ink(*[rect(i * 40 + 3, 10, 34, B - 20, 4) for i in range(4)]); p.cut(*[rect(i * 40 + 27, 6, 26, 84) for i in (0, 1, 3)]); m["hall"] = p
    return {f"motif-{k}": v.done(5, wrap=True) for k, v in m.items()}

def drum(): # its skin is at the top edge
    p = Print(200, 110); p.ink(INK, poly((22, 26), (178, 26), (164, 108), (36, 108))).ink(RED, poly((30, 34), (170, 34), (157, 102), (43, 102))).ink(GOLD, *[poly((34 + i * 27, 40), (56 + i * 27, 40), (45 + i * 26, 92)) for i in range(5)]).ink(CREAM, oval(100, 22, 84, 17)).ink(INK, line(oval(100, 22, 82, 16), 6)).ink(mix(CREAM, GOLD, .4), oval(100, 21, 44, 8)); return p.done(6)
def bell():
    p = Print(200, 200); b = curve(38, 150, (58, 132, 58, 92), (60, 36, 100, 34), (140, 36, 142, 92), (142, 132, 162, 150)); b.close()
    p.ink(INK, line(b, 16), b, oval(100, 164, 21), oval(100, 28, 15)).ink(GOLD, b, oval(100, 28, 7)).ink("#ffe08a", curve(74, 126, (70, 60, 98, 50), (84, 78, 88, 128))).ink("#d9791f", rect(50, 134, 102, 12, 5), oval(100, 166, 13)); return p.done(7)
def note():
    p = Print(200, 200); d = oval(100, 100, 84); p.ink(INK, oval(100, 100, 92)).ink(GOLD, d).ink("#fff0b0", *[both(pie(100, 100, 82, a, 30), d) for a in (-70, 110)]).ink("#d9791f", line(oval(100, 100, 66), 4), line(oval(100, 100, 54), 3)).ink(INK, move(oval(78, 128, 20, 15), 0, 0, -18, 1, 78, 128), seg(94, 124, 94, 58, 9), curve(90, 54, (134, 62, 128, 104), (118, 80, 90, 82))); return p.done(8)
def nonote(): p = Print(200, 200); p.ink("#ffffff", line(oval(100, 100, 80), 14), move(oval(78, 128, 20, 15), 0, 0, -18, 1, 78, 128), seg(94, 124, 94, 58, 9), curve(90, 54, (134, 62, 128, 104), (118, 80, 90, 82)), a=.55); return p.done(8)
def turn(): # where up becomes down
    p = Print(200, 520); p.ink(INK, rect(66, 6, 68, 508, 34)).ink(PINK, rect(76, 16, 48, 488, 24)).ink(CREAM, *[poly((100, 60 + i * 104), (122, 96 + i * 104), (78, 96 + i * 104)) for i in range(2)], *[poly((100, 460 - i * 104), (122, 424 - i * 104), (78, 424 - i * 104)) for i in range(2)], oval(100, 260, 16)); return p.done(9)
def flag(up):
    p = Print(170, 330); p.ink(INK, rect(20, 8, 14, 322, 6), oval(27, 12, 15)); c = GOLD if up else "#c9b8c9"; q = curve(34, 26, (88, 6, 104, 30), (126, 50, 160, 34), (150, 74, 160, 116), (122, 130, 100, 112), (80, 94, 34, 112)); q.close(); p.ink(INK, line(q, 8), q).ink(c, q).ink(INK if up else "#8d7f92", move(oval(80, 86, 12, 9), 0, 0, -18, 1, 80, 86), move(oval(118, 88, 12, 9), 0, 0, -18, 1, 118, 88), seg(90, 82, 90, 44, 6), seg(128, 84, 128, 46, 6), seg(90, 44, 128, 46, 11)); return p.done(10)
def record(): # Skip sits in the middle of it
    p = Print(260, 260); d = oval(130, 130, 124); p.ink(INK, d).ink("#4a4266", *[line(oval(130, 130, r), 2.4) for r in (112, 102, 92, 82)]).ink("#8f86b0", *[both(line(oval(130, 130, r), 9), poly((130, 130), (130 + 200 * math.cos(a), 130 + 200 * math.sin(a)), (130 + 200 * math.cos(a + .5), 130 + 200 * math.sin(a + .5)))) for r in (107, 87) for a in (-1.1, 2.04)]).ink(RED, oval(130, 130, 72)); return p.done(11)
def cymbal(): p = Print(300, 80); p.ink(INK, curve(4, 62, (60, 44, 122, 34), (150, 4, 178, 34), (240, 44, 296, 62), (150, 80, 4, 62))).ink(GOLD, curve(18, 58, (70, 46, 128, 38), (150, 14, 172, 38), (230, 46, 282, 58), (150, 70, 18, 58))).ink("#fff0b0", curve(60, 52, (100, 44, 132, 42), (124, 52, 60, 56))).ink("#d9791f", curve(170, 52, (220, 52, 262, 57), (210, 64, 168, 63))); return p.done(12)
def trumpet(): # flies to the right, bell first
    p = Print(380, 200); b = curve(20, 104, (230, 104), (290, 100, 344, 40), (356, 100, 344, 176), (290, 128, 230, 124), (20, 124)); b.close(); loop = line(curve(120, 132, (96, 134, 96, 156), (96, 178, 120, 178), (226, 178), (250, 178, 250, 156), (250, 134, 226, 132)), 17); v = [rect(142 + i * 32, 74, 20, 92, 7) for i in range(3)]; fin = [curve(60, 104, (30, 60), (72, 64, 106, 104)), curve(60, 124, (30, 172), (72, 166, 106, 124))]
    p.ink(INK, line(b, 14), b, line(curve(120, 132, (96, 134, 96, 156), (96, 178, 120, 178), (226, 178), (250, 178, 250, 156), (250, 134, 226, 132)), 29), *[line(q, 12) for q in v], *v, *[line(q, 12) for q in fin], *fin, rect(4, 92, 28, 44, 8)).ink(RED, *fin).ink(GOLD, b, loop, *v).ink("#fff0b0", curve(60, 109, (230, 109), (290, 104, 336, 62), (300, 114, 230, 115), (60, 115)), *[rect(145 + i * 32, 78, 6, 80, 3) for i in range(3)]).ink("#d9791f", oval(345, 108, 11, 66)); return p.done(13)
def dart(): # a page of music, folded
    p = Print(330, 190); top = poly((10, 40), (320, 96), (96, 104)); under = poly((96, 104), (320, 96), (120, 170)); p.ink(INK, line(top, 14), top, line(under, 14), under).ink(CREAM, top).ink("#e6c9a0", under).ink(INK, *[seg(46 + i * 12, 54 + i * 9, 240 - i * 16, 88 + i * 2.2, 2.4) for i in range(5)], *[oval(x, y, 7, 5) for x, y in ((92, 70), (134, 80), (170, 84))], *[seg(x + 6, y, x + 6, y - 22 + i * 4, 3) for i, (x, y) in enumerate(((92, 76), (134, 82), (170, 86)))]).ink(RED, poly((96, 104), (150, 102), (108, 130))); return p.done(14)
def ray(): p = Print(200, 200); p.ink("#ffffff", star(100, 100, 94, 8, .42)); return p.done(15)
def confetti(): return {"bit-square": Print(48, 48).ink("#ffffff", rect(6, 6, 36, 36, 3)).done(16), "bit-tri": Print(48, 48).ink("#ffffff", poly((24, 4), (45, 43), (3, 43))).done(17), "bit-note": Print(64, 64).ink("#ffffff", move(oval(22, 48, 14, 10), 0, 0, -18, 1, 22, 48), seg(33, 46, 33, 10, 6), curve(31, 8, (56, 14, 52, 38), (46, 26, 31, 26))).done(18)}
def paper():
    """The wall of the record shop: boomerangs and stars on teal, all the way round."""
    w = 480; p = Plate(w, w); r = np.random.default_rng(4)
    for i in range(3):
        for j in range(3):
            x, y = i * 160 + 80 + (j % 2) * 60, j * 160 + 80; k = (i + j) % 3
            for dy in (-w, 0, w): p.ink(move(line(curve(-40, 34, (-44, -36, 4, -26), (36, -18, 26, 26)), 17), x, y + dy, 40 * i + 70 * j) if k == 0 else star(x, y + dy, 30, 4, .18) if k == 1 else line(oval(x, y + dy, 24), 7))
    a = np.asarray(p.done(19)).astype(np.float32)[..., 3:] / 255 * .55; base = np.array(rgb("#176f78"), np.float32); ink = np.array(rgb("#1f8a8c"), np.float32); return Image.fromarray((base * (1 - a) + ink * a).astype(np.uint8))

def every():
    out = {}; a, b = spike(); out["spike"], out["spike-lit"] = a, b; a, b = spike(True); out["small"], out["small-lit"] = a, b
    out |= motifs() | confetti() | dict(drum=drum(), bell=bell(), note=note(), nonote=nonote(), turn=turn(), flag=flag(True), flagdown=flag(False), record=record(), cymbal=cymbal(), trumpet=trumpet(), dart=dart(), ray=ray(), paper=paper()); return out

def logo():
    """The name, a letter to a box, none of them quite straight."""
    n = 178; W = n * 9 + 60; H = 330; out = Image.new("RGBA", (W, H)); inks = [RED, GOLD, TEAL, PINK, BLUE, RED, GOLD, TEAL, PINK]; r = np.random.default_rng(3)
    for i, c in enumerate("Jitterbox"):
        p = Print(n + 60, n + 90); b = cutbox(34, 40, n - 8, n - 4, r, .035); q = words(c, 212, FONT); t = q.computeTightBounds(); q = move(q, 30 + n / 2 - t.centerX(), 40 + n / 2 - t.centerY())
        if c == "o": q = oval(30 + n / 2, 38 + n / 2, 62)
        p.ink(INK, move(b, 7, 9), line(b, 9)).ink(inks[i], b).ink(INK if c == "o" else INK, *([q] if c == "o" else [move(q, 5, 6)])).ink(CREAM, *([] if c == "o" else [q]))
        if c == "o": x, y = 30 + n / 2, 38 + n / 2; p.ink("#6a6288", *[line(oval(x, y, s), 2.6) for s in (54, 46, 38)]).ink(CREAM, oval(x, y, 27)).ink(INK, oval(x, y, 6))
        out.alpha_composite(p.done(40 + i).rotate((-6, 4, -3, 5, -4, 3, -5, 6, -3)[i], Image.BICUBIC, center=((n + 60) / 2, (n + 90) / 2)), (i * n, 20 + (14, -14, 10, -10, 16, -8, 12, -16, 8)[i]))
    return out.crop(out.getbbox())

def icon():
    U = 432; p = Print(U, U); c = U / 2; p.ink(GOLD, rect(-9, -9, U + 18, U + 18)).ink("#ffe3a1", *[pie(c, c, 420, i * 30, 15) for i in range(12)]).ink(RED, oval(c, c, 146)); back = p.done(50, clip=None); full = Image.new("RGBA", (U, U), GOLD); full.alpha_composite(back)
    front = Image.new("RGBA", (U, U)); s = skips.draw("skip").resize((258, 258), Image.LANCZOS).rotate(-12, Image.BICUBIC); front.alpha_composite(s, (87, 60)); q = Print(U, U); q.ink(INK, *[poly((x - 27, 350), (x, 302), (x + 27, 350)) for x in (162, 216, 270)]).ink(CREAM, *[poly((x - 14, 345), (x - 1, 318), (x + 1, 345)) for x in (162, 216, 270)]); front.alpha_composite(q.done(51)); return full, front
