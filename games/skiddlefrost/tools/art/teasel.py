"""Paints Teasel the hedgehog in every pose, the hats and everything to ride on."""
import math, random, sys
from glass import *

INK = "#3a2238"; FUR = "#ffe6c4"; FUR2 = "#e8b98a"; W = 300  # Teasel's seat is at (150, 222) and the middle of the head at (168, 112)

def spines(s, cx, cy, rx, ry, a0, a1, rows, long, seed=4, lean=0.0):
    s.fill(oval(cx, cy, rx * .97, ry * .97), "#7a4430")
    r = random.Random(seed)
    for row in range(rows):
        k = 1 - row / rows * .72; n = int(26 * k * (a1 - a0) / 200) + 4
        for i in range(n + 1):
            a = math.radians(a0 + (a1 - a0) * (i + (row % 2) * .5 + r.uniform(-.2, .2)) / n); L = long * r.uniform(.85, 1.15); wide = 7.5
            x, y = cx + rx * k * math.cos(a), cy + ry * k * math.sin(a); b = a + lean + r.uniform(-.12, .12); tx, ty = x + L * math.cos(b), y + L * math.sin(b); nx, ny = -math.sin(b) * wide, math.cos(b) * wide
            p = skia.Path(); p.moveTo(x - nx, y - ny); p.quadTo(x + (tx - x) * .5 - nx * .8, y + (ty - y) * .5 - ny * .8, tx, ty); p.quadTo(x + (tx - x) * .5 + nx * .8, y + (ty - y) * .5 + ny * .8, x + nx, y + ny); p.close()
            tone = mix("#7a4430", "#a8683c", row / rows)
            s.fill(p, INK, a=.55) if row == 0 else None
            s.c.drawPath(p, paint(shader=across(x, y, tx, ty, mix(tone, "#3a1c28", .45), tone, "#ffdca0")))

def face(s, x, y, mood, turn=0):
    c = s.c; c.save(); c.translate(x, y); c.rotate(turn)
    head = blob([(-38, -34), (0, -46), (34, -26), (52, -4), (78, 10), (74, 24), (44, 34), (6, 44), (-32, 34), (-46, 0)])
    s.solid(head, "#fff3dc", FUR2, INK, 3.5, shade=.35)
    ear = oval(-22, -34, 15, 17, -20); s.solid(ear, "#c98a5e", "#8d5038", INK, 3); s.fill(oval(-20, -31, 8, 10, -20), "#ffb7a0")
    s.fill(oval(14, 18, 14, 9), "#ff8a7a", a=.55, blur=5)
    s.solid(oval(79, 12, 11, 9.5), "#5a3a58", "#1d1024", None); s.shine(76, 8, 3.6, 2.4)
    def eye(ex, ey, r):
        s.fill(oval(ex, ey, r * .86, r), "#24142c"); s.fill(oval(ex - r * .28, ey - r * .34, r * .36), "#ffffff"); s.fill(oval(ex + r * .3, ey + r * .42, r * .17), "#ffffff", a=.8)
    mouth = skia.Path()
    if mood == "happy": eye(28, -8, 11); mouth.moveTo(60, 23); mouth.quadTo(48, 36, 34, 27)
    elif mood == "wow":
        s.fill(oval(28, -10, 15), "#ffffff"); s.line(oval(28, -10, 15), INK, 2.5); eye(31, -9, 8.5); m = oval(54, 29, 8, 10); s.fill(m, "#7a2340"); s.line(m, INK, 3)
    elif mood == "glee":
        q = skia.Path(); q.moveTo(17, -5); q.quadTo(28, -21, 39, -6); s.line(q, INK, 5.5); m = skia.Path(); m.moveTo(62, 21); m.quadTo(56, 48, 34, 25); m.close(); s.fill(m, "#a3304a"); s.line(m, INK, 3)
    elif mood == "dizzy":
        q = skia.Path(); [q.lineTo(28 + r * math.cos(r * 1.1), -8 + r * math.sin(r * 1.1)) if r > .5 else q.moveTo(28, -8) for r in [i * .25 for i in range(52)]]; s.line(q, INK, 3); mouth.moveTo(62, 26); mouth.quadTo(54, 20, 48, 28); mouth.quadTo(42, 35, 35, 28)
    elif mood == "calm":
        q = skia.Path(); q.moveTo(17, -9); q.quadTo(28, 2, 39, -9); s.line(q, INK, 5); mouth.moveTo(60, 23); mouth.quadTo(50, 32, 38, 26)
    s.line(mouth, INK, 3.8); c.restore()

def paw(s, x, y, rx=17, ry=12, turn=0): s.solid(oval(x, y, rx, ry, turn), "#f3c79c", "#b9784e", INK, 3)

def teasel(pose):
    s = Sheet(W); c = s.c; lean = {"sit": 0, "fast": -13, "air": 6, "cheer": -4, "wait": 0}[pose]
    c.save(); c.rotate(lean, 150, 222)
    spines(s, 128, 150, 62, 70, 78, 292, 7, 30, lean=-.10 if pose != "fast" else -.45)
    body = blob([(112, 110), (160, 118), (188, 160), (190, 204), (164, 230), (122, 230), (100, 196), (98, 150)]); s.solid(body, FUR, FUR2, None, shade=.3)
    spines(s, 116, 158, 34, 58, 95, 268, 3, 24, 9, lean=-.1 if pose != "fast" else -.45)
    paw(s, 196, 226, 26, 13, -14); paw(s, 172, 233, 25, 12, -4)
    face(s, 166, 112, {"sit": "happy", "fast": "glee", "air": "wow", "cheer": "glee", "wait": "calm"}[pose], {"air": -6, "cheer": -16}.get(pose, 0))
    if pose == "cheer": [(s.line(blob([(150, 172), (186, 140 - d), (206, 100 - d)], False), INK, 25), s.line(blob([(150, 172), (186, 140 - d), (206, 100 - d)], False), "#f0c090", 18), paw(s, 208, 96 - d, 13, 14)) for d in (24, 0)]
    elif pose == "air": [(s.line(blob([(146, 168), (180, 168 + d), (222, 150 + d)], False), INK, 25), s.line(blob([(146, 168), (180, 168 + d), (222, 150 + d)], False), "#f0c090", 18), paw(s, 226, 149 + d, 14, 13)) for d in (-14, 22)]
    else: s.line(blob([(140, 170), (166, 190), (204, 188)], False), INK, 25); s.line(blob([(140, 170), (166, 190), (204, 188)], False), "#f0c090", 18); paw(s, 210, 188, 14, 13)
    c.restore(); return s

def ball(dizzy=False):
    """Rolled up. The middle of the ball is the middle of the picture."""
    s = Sheet(200); spines(s, 100, 100, 62, 62, 0, 360, 6, 27, 12, lean=.35)
    if dizzy: s.c.save(); s.c.scale(.62, .62); face(s, 158, 172, "dizzy"); s.c.restore()
    else: s.fill(oval(112, 112, 26, 22, 20), "#fff0d8"); s.solid(oval(132, 116, 9, 8), "#5a3a58", "#1d1024", None); s.line(blob([(104, 106), (110, 113), (118, 107)], False), INK, 4)
    return s

HATS = {"berry": ("#e8354f", "#ffd9dc"), "fir": ("#2f9e62", "#eaf7c9"), "honey": ("#ffb52e", "#a8541a"), "candy": ("#ffffff", "#e63a4e"), "ocean": ("#2f8fe0", "#a7f0f2"), "plum": ("#8a4bc4", "#ffc861"),
        "bumble": ("#ffd23a", "#40283a"), "snow": ("#d8ecfa", "#7fb1dc"), "dragon": ("#2fb58c", "#ff7a3c"), "galaxy": ("#3b3590", "#ff8fe0"), "rainbow": ("#ff5a5a", "#4ac6ff"), "gold": ("#ffc52e", "#fff1b0")}
BOW = ["#f4515a", "#ff9c3a", "#ffd83c", "#4fc46a", "#3f9fee", "#9a62dc"]

def hat(name):
    """The cap, which sits with its band's middle at (80, 96). The long tail is drawn by the game."""
    a, b = HATS[name]; s = Sheet(160, 140); cap = blob([(26, 92), (30, 52), (58, 24), (92, 26), (122, 54), (132, 92), (80, 100)]); s.solid(cap, mix(a, "#ffffff", .25), mix(a, "#38103c", .18), INK, 3.5)
    s.c.save(); s.c.clipPath(cap, skia.ClipOp.kIntersect, True)
    for i, y in enumerate((44, 66)): s.line(blob([(10, y + 14), (80, y - 4), (150, y + 14)], False), BOW[i * 2 + 1] if name == "rainbow" else b, 11, a=.9)
    s.c.restore(); band = blob([(18, 88), (80, 80), (142, 88), (146, 104), (138, 116), (80, 108), (22, 116), (14, 104)]); s.solid(band, "#ffffff" if name != "snow" else "#7fb1dc", mix(b, "#ffffff", .4), INK, 3.5)
    r = random.Random(2); [s.fill(oval(r.uniform(24, 136), r.uniform(90, 108), r.uniform(4, 8)), "#ffffff", a=.35, blur=2) for _ in range(26)]
    return s
def bobble(name):
    a, b = HATS[name]; s = Sheet(72); r = random.Random(3); col = b if name not in ("berry", "snow") else "#ffffff"
    for i in range(130): t = r.uniform(0, 6.3); k = r.uniform(12, 27); s.line(blob([(36, 36), (36 + k * math.cos(t), 36 + k * math.sin(t))], False), mix(col, INK, .55 if i < 40 else r.uniform(0, .25)) if name != "rainbow" else BOW[i % 6], 5)
    s.shine(29, 27, 8, 6, -30, .5); return s

def sled(name):
    """Runners at y = 118 from (32) to (228); the seat is at (130, 92)."""
    s = Sheet(290, 170); c = s.c; Y = 112
    if name == "spoon":
        h = blob([(14, 84), (40, 96), (90, 100), (150, 98)], False); s.line(h, INK, 21); s.line(h, "#b9c6de", 14); s.line(blob([(16, 81), (42, 92), (90, 96), (150, 94)], False), "#ffffff", 4)
        bowl = blob([(118, 92), (170, 84), (236, 76), (262, 62), (266, 84), (240, 112), (180, 121), (120, 116), (60, 112), (60, 100)]); s.solid(bowl, "#f4f8ff", "#8b9cc4", INK, 4); s.line(blob([(130, 98), (190, 98), (246, 82)], False), "#ffffff", 6, a=.9)
    elif name == "leaf":
        lf = blob([(20, 92), (60, 84), (78, 98), (112, 84), (134, 98), (170, 84), (194, 94), (234, 66), (262, 54), (256, 88), (222, 116), (180, 118), (150, 124), (110, 117), (76, 122), (44, 112)]); s.solid(lf, "#ffb648", "#c8541e", INK, 4); s.line(blob([(18, 100), (120, 106), (210, 100), (264, 50)], False), "#8d3518", 5); [s.line(blob([(x, 105), (x + 18, 92)], False), "#8d3518", 3) for x in (60, 100, 140, 180)]
    elif name == "sardine":
        t = blob([(30, 76), (34, 116), (120, 121), (212, 116), (250, 86), (236, 78), (130, 84)]); s.solid(t, "#ffd95e", "#d4862a", INK, 4); s.line(blob([(240, 80), (270, 60), (264, 34), (240, 34), (236, 54)], False), INK, 17); s.line(blob([(240, 80), (270, 60), (264, 34), (240, 34), (236, 54)], False), "#cdd8ea", 10)
        f = blob([(80, 102), (110, 92), (150, 102), (110, 111)]); s.fill(f, "#2e7fc0"); s.fill(poly((84, 102), (66, 92), (66, 112)), "#2e7fc0"); s.fill(oval(134, 99, 3), "#ffffff")
    elif name == "banana":
        b = blob([(14, 62), (34, 58), (60, 84), (130, 98), (210, 86), (250, 50), (270, 48), (262, 82), (214, 114), (136, 124), (60, 112), (24, 84)]); s.solid(b, "#fff07a", "#e8a51e", INK, 4); s.line(blob([(34, 76), (80, 100), (140, 108), (214, 98), (258, 62)], False), "#d99a1c", 4); s.fill(poly((10, 50), (30, 46), (36, 62), (16, 68)), "#7a5230")
    elif name == "slipper":
        b = blob([(24, 88), (40, 68), (64, 84), (140, 92), (170, 52), (222, 46), (262, 76), (260, 108), (230, 119), (130, 121), (40, 118)]); s.solid(b, "#ff8fae", "#c23c72", INK, 4); s.line(blob([(150, 88), (170, 54), (196, 47)], False), "#ffffff", 13); [s.fill(oval(218 + 11 * math.cos(a), 78 + 11 * math.sin(a), 8), "#fff3c4") for a in (0, 1.26, 2.5, 3.77, 5.03)]; s.fill(oval(218, 78, 6), "#ffb52e")
    elif name == "walnut":
        b = blob([(28, 84), (130, 80), (246, 74), (264, 66), (254, 98), (206, 119), (130, 124), (62, 118), (34, 104)]); s.solid(b, "#d99a5c", "#7c4524", INK, 4); r = random.Random(1); [s.line(blob([(x, 90), (x + r.uniform(-14, 14), 101), (x + r.uniform(-8, 20), 114)], False), "#6d3a20", 3.5, a=.7) for x in range(56, 236, 22)]
    elif name == "pencil":
        b = poly((22, 88), (206, 88), (206, 119), (22, 119)); s.solid(b, "#6ad0ff", "#2272c8", INK, 4); s.fill(poly((36, 88), (62, 88), (62, 119), (36, 119)), "#163e7a"); s.fill(poly((172, 88), (192, 88), (192, 119), (172, 119)), "#163e7a"); t = blob([(206, 88), (244, 84), (268, 72), (262, 100), (236, 114), (206, 119)]); s.solid(t, "#8fe0ff", "#2b84d8", INK, 4)
    elif name == "teacup":
        b = blob([(36, 74), (130, 80), (232, 74), (250, 62), (246, 92), (212, 117), (130, 122), (64, 116)]); s.line(blob([(42, 84), (12, 78), (16, 106), (54, 108)], False), INK, 19); s.line(blob([(42, 84), (12, 78), (16, 106), (54, 108)], False), "#ffffff", 11); s.solid(b, "#ffffff", "#a9c2e6", INK, 4); [(s.fill(oval(x, 98, 8), "#ff7f9c"), s.fill(oval(x, 98, 3), "#ffe08a"), s.line(blob([(x + 12, 104), (x + 22, 98)], False), "#4fae74", 5)) for x in (90, 140, 190)]
    elif name == "melon":
        b = blob([(20, 74), (130, 84), (240, 68), (266, 54), (258, 88), (212, 116), (130, 124), (52, 114)]); s.solid(b, "#6fcf62", "#257a42", INK, 4); m = blob([(34, 80), (130, 88), (244, 74), (206, 104), (130, 111), (64, 102)]); s.fill(m, "#ffffff"); m = blob([(48, 83), (130, 90), (232, 79), (200, 99), (130, 105), (72, 98)]); s.fill(m, "#ff5a62"); [s.fill(oval(x, 95, 3, 5), INK) for x in range(76, 212, 24)]
    elif name == "shark":
        s.fill(poly((96, 92), (74, 40), (130, 88)), INK); b = blob([(12, 58), (40, 82), (120, 84), (220, 72), (268, 74), (262, 100), (214, 118), (120, 121), (50, 108), (22, 112), (30, 90)]); s.solid(b, "#8fc4e8", "#3b6ea8", INK, 4); s.fill(blob([(80, 110), (180, 106), (256, 94), (214, 116), (130, 119)]), "#ffffff"); s.fill(oval(226, 84, 6), INK); s.fill(oval(224, 82, 2), "#ffffff"); [s.line(blob([(x, 88), (x - 5, 102)], False), "#2c5688", 3.5) for x in (172, 184, 196)]
    elif name == "moon":
        b = blob([(18, 40), (44, 76), (130, 92), (214, 78), (262, 34), (264, 76), (214, 114), (136, 124), (56, 110), (22, 76)]); s.solid(b, "#fff6c0", "#e0a848", INK, 4); [s.fill(oval(x, y, r), "#d99c40", a=.45) for x, y, r in ((70, 98, 8), (110, 108, 6), (180, 104, 9), (226, 86, 6))]
    else:
        b = blob([(28, 88), (130, 94), (236, 84), (262, 66), (256, 100), (214, 118), (130, 122), (50, 116)]); s.solid(poly((24, 92), (20, 50), (56, 78), (74, 44), (96, 86), (224, 86), (226, 50), (250, 70), (272, 40), (262, 92)), "#ffe066", "#d98f1c", INK, 4); s.solid(b, "#ffe98a", "#dd9420", INK, 4); [s.solid(oval(x, 104, 8), c1, c2, INK, 2) for x, c1, c2 in ((80, "#ff8a9c", "#c22448"), (130, "#8fdcff", "#2472c8"), (180, "#a6f0a0", "#2c9a50"))]
    return s

if __name__ == "__main__":
    for p in ("sit", "fast", "air", "cheer", "wait"): save(teasel(p), f"teasel/{p}")
    save(ball(), "teasel/ball", 180); save(ball(True), "teasel/dizzy", 180)
    for h in HATS: save(hat(h), f"hat/{h}"); save(bobble(h), f"hat/{h}-bobble", 60)
    for k in ("spoon", "leaf", "sardine", "banana", "slipper", "walnut", "pencil", "teacup", "melon", "shark", "moon", "crown"): save(sled(k), f"ride/{k}")
