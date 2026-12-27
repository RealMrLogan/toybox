"""The six halls, each one picture across a wall of 16 by 10 tiles, painted and as bare clay. Busy at the sides, as the song hides the middle."""
import math, random
from glaze import *

W, H, T = 1600, 1000, 100

def ground(s, a, b): s.fill(box(-20, -20, W + 40, H + 40), a, b, edge=False)
def frieze(s, a, b, c, kind=0):
    """A row of patterned tiles along the foot of the wall."""
    s.fill(box(-20, H - T, W + 40, T + 20), a, width=6)
    for i in range(16):
        x, y = i * T + 50, H - 50
        if kind == 0: s.fill(star(x, y, 40, 8, .58), b); s.fill(disc(x, y, 14), c)
        elif kind == 1: s.fill(svg(f"M {x} {y-40} L {x+40} {y} L {x} {y+40} L {x-40} {y} Z"), b if i % 2 else c); s.fill(disc(x, y, 13), a)
        elif kind == 2: [s.fill(within(disc(x + d, y + 44, r), box(x - 50, H - T + 4, 100, 92)), q, width=3.4) for d in (-50, 50, 0) for r, q in ((48, b), (30, c), (13, a))]
        elif kind == 3: [s.fill(petal(x, y, 40, 14, t), b if t % 90 == 0 else c, width=3.4) for t in range(0, 360, 45)]
        elif kind == 4: s.fill(svg(f"M {x-46} {H-6} L {x} {y-42} L {x+46} {H-6} Z"), b if i % 2 else c); s.fill(disc(x, y + 18, 10), a)
        else: s.fill(disc(x, y, 38), b, gold=True); s.fill(star(x, y, 28, 4, .45, 0), c)

def tree(s, x, y, r, leaf, fruit, trunk="#8a5636", seed=1):
    s.fill(svg(f"M {x-14} {y} Q {x-8} {y-r} {x-20} {y-r*1.6} L {x+20} {y-r*1.6} Q {x+8} {y-r} {x+14} {y} Z"), trunk)
    k = random.Random(seed); cy = y - r * 2.1; blob = disc(x, cy, r * .86)
    for a in range(0, 360, 45): blob = both(blob, disc(x + r * .72 * math.cos(math.radians(a)), cy + r * .66 * math.sin(math.radians(a)), r * .42))
    s.fill(blob, light(leaf, .12), dark(leaf, .12))
    for i in range(13): a, d = i * 137.5, r * .95 * math.sqrt(i / 13); s.fill(petal(x + d * math.cos(math.radians(a)), cy + d * math.sin(math.radians(a)), r * .34, r * .11, a + 40), light(leaf, .28), width=3)
    for i in range(7): a, d = i * 137.5 + 60, r * .88 * math.sqrt((i + .6) / 7); s.fill(disc(x + d * math.cos(math.radians(a)), cy + d * math.sin(math.radians(a)), r * .13), fruit, width=4)
def cypress(s, x, y, h, c): s.fill(svg(f"M {x} {y-h} C {x+h*.2} {y-h*.5} {x+h*.16} {y-h*.1} {x} {y} C {x-h*.16} {y-h*.1} {x-h*.2} {y-h*.5} {x} {y-h} Z"), light(c, .1), dark(c, .14)); [s.line(svg(f"M {x} {y-h*k} Q {x+h*.05*m} {y-h*k-14} {x+h*.09*m} {y-h*k-34}"), 4) for k in (.12, .3, .48, .64) for m in (1, -1)]
def cloud(s, x, y, k, c="#ffffff"): p = svg(f"M {x-90*k} {y} C {x-120*k} {y-46*k} {x-60*k} {y-66*k} {x-40*k} {y-44*k} C {x-24*k} {y-92*k} {x+44*k} {y-86*k} {x+46*k} {y-46*k} C {x+92*k} {y-66*k} {x+122*k} {y-14*k} {x+88*k} {y} Z"); s.fill(p, c, mix(c, "#9fc6e6", .35)); s.line(svg(f"M {x-34*k} {y-14*k} Q {x-6*k} {y-44*k} {x+16*k} {y-16*k}"), 4)
def sun(s, x, y, r, a, b, rays=16):
    for i in range(rays): s.fill(petal(x + r * .95 * math.cos(2 * math.pi * i / rays), y + r * .95 * math.sin(2 * math.pi * i / rays), r * (.62 if i % 2 else .42), r * .13, 360 * i / rays), b if i % 2 else light(b, .3))
    s.fill(disc(x, y, r), a, light(a, .3)); s.line(disc(x, y, r * .76), 4)
def pot(s, x, y, k, c, plant): 
    for i, a in enumerate(range(-160, -19, 20)): s.fill(petal(x, y - 70 * k, 88 * k * (1 if i % 2 else .8), 13 * k, a), plant if i % 2 else light(plant, .2))
    s.fill(svg(f"M {x-46*k} {y-78*k} L {x+46*k} {y-78*k} L {x+32*k} {y} L {x-32*k} {y} Z"), light(c, .12), dark(c, .1)); s.fill(box(x - 54 * k, y - 92 * k, 108 * k, 24 * k, 8 * k), c)
def flower(s, x, y, r, a, b, n=8, stem=None):
    if stem: s.fill(thick(svg(f"M {x} {y} Q {x+stem*.08} {y+stem*.5} {x} {y+stem}"), r * .16), "#2f8f6b"); s.fill(petal(x + stem * .03, y + stem * .62, r * 1.1, r * .3, -32), "#3fae7c"); s.fill(petal(x + stem * .03, y + stem * .74, r * 1.1, r * .3, 212), "#3fae7c")
    for i in range(n): s.fill(petal(x, y, r, r * .36, 360 * i / n), a if i % 2 else light(a, .22))
    s.fill(disc(x, y, r * .28), b)
def house(s, x, y, w, h, wall, roof, door=None, k=0):
    s.fill(box(x, y - h, w, h), light(wall, .1), wall); s.fill(svg(f"M {x-16} {y-h+6} L {x+w*.5} {y-h-w*.42} L {x+w+16} {y-h+6} Z"), roof, dark(roof, .1))
    [s.line(svg(f"M {x+w*q} {y-h+4} L {x+w*.5} {y-h-w*.36}"), 3.4) for q in (.12, .31, .5, .69, .88)]
    for r in range(int((h - 60) // 95)):
        for c in range(max(1, int(w // 90))): q = x + w * (c + .5) / max(1, int(w // 90)); s.fill(svg(f"M {q-19} {y-h+92+r*95} L {q-19} {y-h+48+r*95} Q {q} {y-h+20+r*95} {q+19} {y-h+48+r*95} L {q+19} {y-h+92+r*95} Z"), "#2c4a86" if (r + c + k) % 3 else "#ffd86a", width=4.4)
    if door: s.fill(svg(f"M {x+w*.5-26} {y} L {x+w*.5-26} {y-64} Q {x+w*.5} {y-104} {x+w*.5+26} {y-64} L {x+w*.5+26} {y} Z"), door)

def fountain(s):
    ground(s, "#8fdcf0", "#e9f8f0"); sun(s, 800, 210, 84, "#ffd34d", "#ffb02e"); cloud(s, 470, 200, 1.0); cloud(s, 1150, 260, .9); cloud(s, 790, 420, .8)
    s.fill(smooth([(-60, 640), (200, 540), (480, 600), (800, 530), (1120, 600), (1420, 540), (1700, 640), (1700, 1100), (-60, 1100)]), "#8ccf6a", "#5fae5a"); [cypress(s, x, y, h, "#2f7f5c") for x, y, h in ((560, 700, 220), (640, 690, 170), (960, 690, 170), (1040, 700, 220))]
    s.fill(box(-20, 740, W + 40, 200), "#f3d9a4", "#e6bd7c"); [s.line(svg(f"M {i*160-40} 740 L {i*160-130+i*10} 900"), 3.6) for i in range(12)]; s.line(svg("M -20 806 L 1620 806"), 3.6)
    for m in (0, 1): # arcades either side
        f = (lambda p: moved(p, 0, 800, 0, sx=-1, sy=1)) if m else (lambda p: p)
        s.fill(f(both(box(-30, 120, 420, 180), box(-30, 90, 440, 46, 8))), "#fff3d8", "#f6d9a8")
        for i in range(2): x = -8 + i * 200; s.fill(f(without(box(x - 20, 230, 200, 120), oval(x + 80, 350, 74, 96))), "#fff0d0"); [s.fill(f(within(petal(x + 80, 350, 124, 13, a), without(box(x - 20, 230, 200, 120), oval(x + 80, 350, 76, 98)))), "#e8694a" if (a // 18) % 2 else "#2f86c9", width=3) for a in range(-180, 1, 18)]
        for x in (-30, 168, 368): s.fill(f(box(x, 340, 38, 440)), "#fffaf0", "#eed9b4"); s.fill(f(box(x - 12, 322, 62, 30, 6)), "#2f86c9"); s.fill(f(box(x - 12, 760, 62, 34, 6)), "#2f86c9")
        s.fill(f(box(-30, 60, 450, 40, 8)), "#e8694a"); [s.fill(f(svg(f"M {i*52-20} 60 Q {i*52+6} 16 {i*52+32} 60 Z")), "#e8694a" if i % 2 else "#f08a5a") for i in range(8)]
    tree(s, 100, 830, 92, "#3f9f5a", "#ff9a2e", seed=2); tree(s, 1500, 830, 92, "#3f9f5a", "#ff9a2e", seed=5); pot(s, 300, 872, .95, "#2f86c9", "#5fae5a"); pot(s, 1300, 872, .95, "#2f86c9", "#5fae5a")
    for m in (-1, 1): [s.line(svg(f"M 800 560 C {800+m*w} {520-w*.5} {800+m*w*1.7} 620 {800+m*w*1.8} {760 if w > 60 else 680}"), 6) for w in (40, 80, 120)]
    s.fill(svg("M 700 690 L 900 690 Q 880 740 830 744 L 830 800 L 770 800 L 770 744 Q 720 740 700 690 Z"), "#fff3d8", "#e9cfa0"); s.fill(oval(800, 690, 104, 18), "#4fb8e8"); s.fill(svg("M 560 790 L 1040 790 Q 1020 890 940 892 L 660 892 Q 580 890 560 790 Z"), "#fff3d8", "#e9cfa0"); s.fill(oval(800, 790, 244, 30), "#4fb8e8", "#2f86c9")
    [s.fill(star(640 + i * 80, 846, 24, 8, .6), "#2f86c9" if i % 2 else "#e8694a", width=3.6) for i in range(5)]; frieze(s, "#fff3d8", "#2f86c9", "#ffc93a", 0)

def market(s):
    ground(s, "#ffd97a", "#ffb56a"); sun(s, 760, 190, 90, "#ff7a4a", "#ffe08a", 20); cloud(s, 1010, 170, .9, "#fff0d6"); cloud(s, 540, 300, .7, "#fff0d6")
    walls = ["#f28a6a", "#fff0d6", "#5fb8b0", "#ffcf5a", "#e8658a", "#f7e2c0", "#6a9fd8"]; roofs = ["#c2452e", "#2f7f8f", "#a8483a"]
    for i, (x, y, w, h) in enumerate(((560, 640, 120, 160), (690, 640, 110, 210), (810, 640, 130, 170), (930, 640, 110, 220), (420, 700, 150, 330), (1040, 700, 150, 320), (270, 760, 160, 420), (1180, 760, 160, 430), (-30, 840, 170, 560), (140, 830, 140, 470), (1330, 830, 140, 480), (1460, 840, 170, 570))): house(s, x, y, w, h, walls[i % 7], roofs[i % 3], ["#2c4a86", "#c2452e", "#2f7f5c"][i % 3], i)
    for i in range(6): y = 640 + i * 46; w = 150 + i * 46; s.fill(box(800 - w, y, 2 * w, 52), "#f7e2c0" if i % 2 else "#eecb96"); [s.fill(svg(f"M {800-w+30+k*60} {y+44} L {800-w+48+k*60} {y+22} L {800-w+66+k*60} {y+44} Z"), ["#2f7f8f", "#e8658a", "#ffb02e"][(k + i) % 3], width=3) for k in range(int((2 * w - 40) // 60))]
    for x0, a in ((60, "#e23b3b"), (1240, "#2f86c9")):
        s.fill(box(x0 + 8, 770, 14, 140), "#8a5636"); s.fill(box(x0 + 278, 770, 14, 140), "#8a5636"); s.fill(box(x0 - 10, 846, 320, 62, 6), "#b9763f", "#8a5636")
        for i in range(6): s.fill(svg(f"M {x0-10+i*54} 680 L {x0+44+i*54} 680 L {x0+50+i*56-6} 766 Q {x0+22+i*55} 796 {x0-14+i*55} 766 Z"), a if i % 2 else "#fff3d8")
        for i in range(8): s.fill(disc(x0 + 22 + i * 38, 838, 20), ["#ff9a2e", "#e23b3b", "#7fbf4a", "#8f4fae"][i % 4]); 
    pot(s, 440, 900, 1.1, "#e8658a", "#3f9f5a"); pot(s, 1160, 900, 1.1, "#5fb8b0", "#3f9f5a")
    s.line(svg("M 280 380 Q 800 560 1320 380"), 5); [s.fill(svg(f"M {x-20} {y} L {x+20} {y} L {x} {y+46} Z"), ["#e23b3b", "#2f86c9", "#ffd34d", "#3f9f5a"][i % 4]) for i, (x, y) in enumerate((340 + i * 92, 398 + 86 * (1 - ((i * 92 - 460) / 460) ** 2)) for i in range(11))]
    frieze(s, "#ffb02e", "#c2452e", "#2f7f8f", 1)

def harbour(s):
    ground(s, "#ffc9a0", "#ffe9c0"); sun(s, 800, 330, 120, "#ff8a4a", "#ffc93a", 24); cloud(s, 420, 180, 1.1); cloud(s, 1190, 200, 1.1); cloud(s, 1010, 90, .6)
    s.fill(smooth([(-60, 520), (120, 400), (300, 470), (420, 540), (520, 580), (-60, 640)]), "#6fae8a", "#4b8f7a"); s.fill(smooth([(1080, 580), (1240, 500), (1420, 420), (1660, 500), (1660, 640)]), "#6fae8a", "#4b8f7a")
    for i, (x, w, h, c) in enumerate(((20, 90, 120, "#fff3d8"), (120, 80, 90, "#f28a6a"), (210, 84, 110, "#ffd97a"))): house(s, x, 520, w, h, c, "#c2452e", None, i)
    s.fill(svg("M 1380 560 L 1400 210 L 1490 210 L 1510 560 Z"), "#fffaf0"); [s.fill(within(svg("M 1380 560 L 1400 210 L 1490 210 L 1510 560 Z"), box(1360, y, 170, 58)), "#e23b3b") for y in (262, 378, 494)]
    s.fill(box(1384, 188, 122, 26, 6), "#26305e"); s.fill(box(1410, 126, 70, 64), "#ffe98a"); s.fill(svg("M 1396 128 L 1445 78 L 1494 128 Z"), "#26305e"); [s.fill(svg(d), "#fff3b0", width=4) for d in ("M 1406 144 L 1230 110 L 1230 190 Z",)]
    seas = ["#7fd3e0", "#4fb8d8", "#2f9ac9", "#1f7cb4", "#17609a"]
    def waves(j, y):
        for row in range(2):
            for i in range(-1, 18): x = i * 96 + (48 if (row + j) % 2 else 0); yy = y + row * 44; s.fill(within(disc(x, yy + 48, 54), box(-20, yy - 10, 1640, 300)), seas[j]); s.line(within(disc(x, yy + 48, 34), box(-20, yy - 10, 1640, 300)), 4)
    def boat(x, y, k, hull, sail, sail2):
        q = lambda d: moved(svg(d), 0, 0, 0, x, y, k)
        s.fill(q("M -8 0 L -8 -250 L 8 -250 L 8 0 Z"), "#8a5636"); s.fill(q("M 16 -240 C 120 -190 140 -90 130 -34 L 16 -34 Z"), sail, light(sail, .3)); s.fill(q("M -16 -220 C -90 -160 -110 -90 -104 -34 L -16 -34 Z"), sail2); s.fill(q("M 16 -120 L 134 -92 L 136 -62 L 16 -84 Z"), sail2, width=4); s.fill(q("M -140 -16 L 150 -16 Q 130 60 70 64 L -80 64 Q -128 54 -140 -16 Z"), hull, dark(hull, .15)); s.line(q("M -130 12 L 142 12"), 5); s.fill(q("M -6 -250 L 60 -270 L -6 -290 Z"), "#e23b3b"); [s.fill(moved(disc(d, 34, 9), 0, 0, 0, x, y, k), "#ffe98a", width=4) for d in (-70, -20, 30, 80)]
    waves(0, 540); boat(620, 610, .55, "#5f6fb8", "#fff3d8", "#ffb02e"); boat(1010, 620, .5, "#c2452e", "#fff3d8", "#5fb8b0"); waves(1, 610); waves(2, 690); boat(210, 790, 1.12, "#e8694a", "#fff3d8", "#ffc93a"); boat(1370, 800, 1.05, "#2f6fb8", "#ffe9c0", "#e8658a"); waves(3, 780); waves(4, 850)
    for x, y, c, m in ((520, 850, "#ff9a5a", 1), (1080, 880, "#ffd34d", -1), (800, 830, "#ff7a8a", 1)): s.fill(moved(svg(f"M {x-50} {y} C {x-20} {y-34} {x+30} {y-30} {x+46} {y} L {x+80} {y-26} L {x+78} {y+26} L {x+46} {y} C {x+30} {y+30} {x-20} {y+34} {x-50} {y} Z"), 0, x, y, sx=m, sy=1), c, light(c, .3)); s.fill(disc(x - 26 * m, y - 4, 5), "#26305e", edge=False)
    frieze(s, "#fff3d8", "#2f9ac9", "#7fd3e0", 2)

def garden(s):
    ground(s, "#142463", "#3a3f9a"); r = random.Random(4)
    for i in range(46): x, y = r.uniform(0, W), r.uniform(20, 520); s.fill(star(x, y, r.choice((10, 14, 22)), 4, .36, 0), "#ffe9a8", width=2.4)
    for q, c in ((210, "#2a3a8c"), (170, "#3d50ac")): s.fill(disc(800, 260, q), c, width=4)
    s.fill(disc(800, 260, 128), "#fff0b8", "#ffd98a"); s.fill(disc(768, 236, 22), "#f1d08a", width=4); s.fill(disc(842, 290, 30), "#f1d08a", width=4); s.fill(disc(826, 210, 13), "#f1d08a", width=4)
    for x, y, k in ((430, 190, 1.0), (1180, 330, 1.0), (560, 420, .7)): cloud(s, x, y, k, "#6f7fd0")
    s.fill(smooth([(-60, 640), (220, 540), (520, 640), (820, 570), (1130, 640), (1420, 550), (1700, 650), (1700, 1100), (-60, 1100)]), "#26608a", "#1d4a78"); [cypress(s, x, 720, h, "#1f5f6e") for x, h in ((500, 250), (590, 190), (1010, 190), (1100, 250))]
    s.fill(smooth([(-60, 800), (300, 720), (800, 780), (1300, 720), (1700, 800), (1700, 1100), (-60, 1100)]), "#2f8f7f", "#1f6f6a")
    for x, y, q, a, b, n, st in ((110, 480, 104, "#e86aa8", "#ffd34d", 10, 440), (300, 620, 76, "#8f7ff0", "#ffe98a", 8, 300), (1490, 470, 108, "#ff8a6a", "#ffe98a", 10, 450), (1300, 620, 78, "#5fb8f0", "#ffd34d", 8, 300), (420, 780, 46, "#ffb0d0", "#ffd34d", 6, 140), (1180, 780, 46, "#c9a0ff", "#ffd34d", 6, 140), (660, 830, 38, "#ffe98a", "#ff9a5a", 6, 90), (930, 830, 38, "#ffb0d0", "#ffd34d", 6, 90)): flower(s, x, y, q, a, b, n, st)
    for i in range(12): x = 40 + i * 140; [s.fill(petal(x, 905, 90, 13, a), "#3fae8a" if a % 2 else "#2f8f7f") for a in (-120, -91, -62)]
    for x, y in ((250, 330), (400, 560), (1340, 360), (1210, 520), (700, 640), (900, 690)): s.fill(disc(x, y, 20), "#6f86d8", width=3); s.fill(disc(x, y, 9), "#fff3a0", width=2.4, gold=True)
    frieze(s, "#26306e", "#8f7ff0", "#ffd34d", 3)

def tower(s):
    ground(s, "#ff9f8a", "#ffe0a8"); r = random.Random(2)
    for x, y, q, m in ((560, 160, 70, 1), (1050, 240, 80, -1), (800, 90, 50, 1), (700, 380, 54, -1)): # curling wind
        s.fill(thick(moved(svg(f"M {x-q*2.6} {y+q} C {x-q} {y+q*1.2} {x+q*1.4} {y+q} {x+q*1.1} {y-q*.1} C {x+q*.9} {y-q*.9} {x-q*.4} {y-q*.8} {x-q*.3} {y} C {x-q*.2} {y+q*.5} {x+q*.5} {y+q*.4} {x+q*.4} {y-q*.05}"), 0, x, y, sx=m, sy=1), 22), "#fff0d6", "#ffc9a8", across=(1, 0))
    def bell(x, y, k): f = lambda d: moved(svg(d), 0, 0, 0, x, y, k); s.fill(moved(disc(0, 62, 12), 0, 0, 0, x, y, k), "#c98a1f", gold=True); s.fill(f("M 0 -52 C 34 -50 36 -16 40 14 Q 44 38 60 52 L -60 52 Q -44 38 -40 14 C -36 -16 -34 -50 0 -52 Z"), "#ffc93a", "#e89a1f", gold=True); s.fill(f("M -47 24 L 47 24 L 50 38 L -50 38 Z"), "#ffe08a", gold=True)
    def spire(x, w, top, wall, roof, bells):
        s.fill(box(x, top, w, 1000 - top), light(wall, .14), wall)
        for i in range(bells): y = top + 40 + i * 200; s.fill(svg(f"M {x+w*.16} {y+150} L {x+w*.16} {y+56} Q {x+w*.5} {y-30} {x+w*.84} {y+56} L {x+w*.84} {y+150} Z"), "#3a2f6e", "#5a4a9a"); bell(x + w / 2, y + 84, w / 230); s.fill(box(x - 10, y + 156, w + 20, 24, 5), roof)
        s.fill(svg(f"M {x-22} {top+10} Q {x+w*.36} {top-w*.4} {x+w*.5} {top-w*1.05} Q {x+w*.64} {top-w*.4} {x+w+22} {top+10} Z"), roof, dark(roof, .16)); [s.line(svg(f"M {x+w*q} {top+6} Q {x+w*(.5+(q-.5)*.5)} {top-w*.4} {x+w*.5} {top-w*.96}"), 4) for q in (.2, .4, .6, .8)]; s.fill(disc(x + w / 2, top - w * 1.05 - 10, 13), "#ffd34d", gold=True)
    for i, (x, y, w, h) in enumerate(((330, 900, 130, 200), (440, 900, 120, 270), (560, 900, 140, 190), (690, 900, 120, 250), (800, 900, 140, 200), (930, 900, 130, 260), (1050, 900, 120, 190), (1160, 900, 130, 250))): house(s, x, y, w, h, ["#d86a8a", "#f7c98a", "#8f7fc8", "#f28a6a", "#6a9fc8"][i % 5], ["#5a3f8a", "#a83a5a", "#2f6f8f"][i % 3], None, i)
    spire(60, 230, 300, "#f7d9b0", "#5a3f8a", 3); spire(1310, 230, 280, "#f7d9b0", "#a83a5a", 3); spire(-60, 120, 520, "#e88a7a", "#2f6f8f", 2); spire(1550, 120, 500, "#e88a7a", "#2f6f8f", 2)
    frieze(s, "#fff0d6", "#a83a5a", "#5a3f8a", 4)

def palace(s):
    ground(s, "#157a72", "#0f5560")
    for y in range(6): # damask
        for x in range(9): q = (x * 200 + (100 if y % 2 else 0), 90 + y * 140); [s.fill(petal(q[0], q[1] + 30, 58, 15, a), "#1f938a" if a != -90 else "#2aa89a", width=3) for a in (-150, -30, -90)]; s.fill(disc(q[0], q[1] + 34, 10), "#ffd34d", width=3, gold=True)
    for m in (0, 1):
        f = (lambda p: moved(p, 0, 800, 0, sx=-1, sy=1)) if m else (lambda p: p)
        s.fill(f(svg("M 60 900 L 60 420 Q 60 200 210 170 Q 360 200 360 420 L 360 900 Z")), "#ffc93a", "#e89a1f", gold=True, width=6); inner = svg("M 92 900 L 92 426 Q 92 236 210 206 Q 328 236 328 426 L 328 900 Z"); s.fill(f(inner), "#7fd0f0", "#ffe9c0"); s.fill(f(within(oval(210, 900, 190, 150), inner)), "#5fae6a"); [s.fill(f(within(petal(210, 800, 250 - abs(a + 90) * 1.4, 30, a), inner)), "#2fa87a" if i % 2 else "#4fc08a") for i, a in enumerate((-150, -30, -130, -50, -110, -70, -90))]; [s.fill(f(within(disc(210 + 170 * math.cos(math.radians(a)), 790 + 210 * math.sin(math.radians(a)), 21), inner)), "#ff8a5a") for a in (-140, -115, -90, -65, -40)]
        s.line(f(svg("M 92 426 L 328 426")), 6); s.line(f(svg("M 210 206 L 210 900")), 6)
        c = "#d8365a"; s.fill(f(svg("M -30 40 L 150 40 C 140 300 80 420 40 520 C 70 640 60 800 80 900 L -30 900 Z")), c, dark(c, .2)); [s.line(f(svg(f"M {x} 40 C {x} 280 {x*.6} 400 {x*.3+6} 520 C {x*.5+6} 660 {x*.4+6} 800 {x*.5+6} 900")), 4) for x in (30, 70, 110)]; s.fill(f(moved(box(-40, 500, 110, 34, 12), 0)), "#ffd34d", gold=True)
        s.fill(f(box(410, 330, 50, 570)), "#fff3d8", "#f1d9a0"); [s.fill(f(within(moved(box(400, y, 80, 22), -24, 435, y), box(410, 330, 50, 570))), "#d8365a", width=3.6) for y in range(350, 900, 74)]; s.fill(f(box(396, 300, 78, 40, 8)), "#ffd34d", gold=True)
    for i in range(11): x = -20 + i * 164; s.fill(svg(f"M {x} -10 L {x+164} -10 L {x+164} 30 Q {x+82} 150 {x} 30 Z"), "#d8365a", "#a8264a"); s.fill(disc(x + 164, 40, 15), "#ffd34d", gold=True)
    s.line(svg("M 800 60 L 800 230"), 6)
    for i, (x, y) in enumerate(((620, 330), (710, 370), (800, 384), (890, 370), (980, 330))): s.line(svg(f"M 800 260 Q {x} {y+70} {x} {y}"), 7); s.fill(box(x - 11, y - 46, 22, 50, 4), "#fff3d8"); s.fill(petal(x, y - 44, 42, 13, -90), "#ffb02e"); s.fill(oval(x, y + 6, 24, 9), "#ffd34d", gold=True)
    s.fill(disc(800, 246, 28), "#ffd34d", gold=True); [s.fill(petal(800 + d, 410, 46, 11, 90), "#7fe0f0") for d in (-60, 0, 60)]
    s.fill(box(-20, 820, W + 40, 90), "#fff3d8"); [s.fill(svg(f"M {i*100-50} 905 L {i*100} 825 L {i*100+50} 905 Z"), "#157a72" if i % 2 else "#d8365a", width=4) for i in range(18)]; frieze(s, "#0f5560", "#ffc93a", "#d8365a", 5)

HALLS = {"fountain": fountain, "market": market, "harbour": harbour, "garden": garden, "tower": tower, "palace": palace}
def draw(name, bare):
    s = Slab(W, H, 1, 5.2, over=2); HALLS[name](s); return s.finish(line="#fff6e0" if name != "garden" else "#e9ddff", bare=bare, grid=T, seed=len(name), grout="#d9cdb8")
