"""Models the six places in Blender: the ground with its road, the plywood scenery at the back, and what stands beside the road.

    python tools/art/places.py <folder> [names...]
"""
import math, pathlib, random, sys
sys.path.insert(0, str(pathlib.Path(__file__).parent))
import wood as W
from wood import ball, bare, block, cone, cutout, dowel, ink, paint, ring
from toys import BLUE, GREEN, ORANGE, PINK, PURPLE, RED, WHITE, YELLOW, cube

# As in scene/Art.kt. The ground is a picture that repeats every LONG units: BACK units behind the road, the road, and FRONT before it.
LONG, BACK, ROAD, FRONT, SQUASH = 16, 1.5, 6.0, 2.2, .78
GROUND_PX, HILL_PX, PROP_PX = 72, 64, 110
R = random.Random(4)

def circle(x, z, r, n=28, a0=0.0, a1=2 * math.pi): return [(x + r * math.cos(a0 + (a1 - a0) * i / n), z + r * math.sin(a0 + (a1 - a0) * i / n)) for i in range(n + (0 if a1 - a0 > 6.2 else 1))]
def star(x, z, r): return [(x + r * math.sin(i * math.pi / 5) * (1 if i % 2 == 0 else .48), z + r * math.cos(i * math.pi / 5) * (1 if i % 2 == 0 else .48)) for i in range(10)]

# ground, a second tone for its patches, the road's boards (two tones), the rail along it, and the studs in the rail
LOOKS = {
    "pond": ("#7fbf55", "#93cf66", "#e6bd84", "#d9ab6e", "#fbf4e4", RED), "town": ("#b9bfca", "#c9ced6", "#c9704c", "#bb6242", "#fbf4e4", YELLOW),
    "quay": ("#f0d48e", "#f7e0a6", "#8fc7d6", "#7db9cb", "#fbf4e4", ORANGE), "fair": ("#e98aa5", "#f29db4", "#f7dfae", "#efcf92", "#7a55b5", YELLOW),
    "frost": ("#dfeaf3", "#eff5fa", "#9fb6d6", "#8fa8cb", "#c9463c", WHITE), "rocket": ("#4a4580", "#575295", "#a9adc4", "#9a9eb8", "#f2a51e", "#4fd0c0"),
}

def ground(name, out):
    a, b, r1, r2, rail, stud = LOOKS[name]; tall = BACK + ROAD + FRONT; W.RNG.seed(name); R.seed(name); W.begin(LONG * GROUND_PX, LONG, tall / 2, samples=16, high=int(tall * GROUND_PX), see_through=False, lift=89.9)
    def tile(make):  # the same again on both sides, so that the picture's ends meet
        for k in (-1, 0, 1): st = R.getstate(), W.RNG.getstate(); make(k * LONG); (R.setstate(st[0]), W.RNG.setstate(st[1])) if k < 1 else None
    top, bottom = tall / 2 - BACK, -tall / 2 + FRONT; mid = (top + bottom) / 2; ma, mb = paint(a, 3), paint(b, 3)
    m1, m2, mr, ms = paint(r1, 1.6, "Y"), paint(r2, 1.6, "Y"), paint(rail, 2), paint(stud)
    def base(dx):
        for i in range(4):
            for y0, y1 in ((top, tall / 2 + .2), (-tall / 2 - .2, bottom)): block(ma, dx - LONG / 2 + 2 + i * 4, (y0 + y1) / 2, -.1, 3.99, y1 - y0, .2, soft=.02)
        block(paint("#6a4a34", worn=0), 0, mid, -.2, LONG, ROAD + .3, .1)
        for i in range(LONG): block(m1 if i % 2 else m2, dx - LONG / 2 + .5 + i, mid, -.12, .965, ROAD, .2, soft=.03); [cone(paint("#8a6a4a", worn=0), dx - LONG / 2 + .5 + i, mid + s * 2.6, -.03, .05, .05, .02, soft=0) for s in (-1, 1)]
        for y in (top + .06, bottom - .06):
            for i in range(4): block(mr, dx - LONG / 2 + 2 + i * 4, y, .06, 3.97, .22, .22, soft=.05); [cone(ms, dx - LONG / 2 + 1 + i * 4 + j * 2, y, .16, .08, .07, .05, soft=.02) for j in (0, 1)]
    def patches(dx):
        for i in range(9): x, y, r = R.uniform(-8, 8), R.choice((R.uniform(top + .3, tall / 2), R.uniform(-tall / 2, bottom - .8))), R.uniform(.25, .7); cone(mb, dx + x, y, -.02 + i * .004, r, r, .05, soft=.02)
    base(0); tile(patches); W.shoot(out / f"ground-{name}.png")

# ---- The scenery at the back: fretsawn boards, one behind another, that repeat every WIDE units
WIDE, HIGH = 20, 5.2
def ridge(base, bumps):
    n = 160; return [(-WIDE / 2 - .5, -1.2)] + [(x, base + sum(h * math.cos(2 * math.pi * (k * x / WIDE + p)) for h, k, p in bumps)) for x in [-WIDE / 2 - .5 + i * (WIDE + 1) / n for i in range(n + 1)]] + [(WIDE / 2 + .5, -1.2)]
def back(name, layer, out):
    W.RNG.seed(name + str(layer)); R.seed(name + str(layer)); W.begin(WIDE * HILL_PX, WIDE, .0, samples=16, high=int(HIGH * HILL_PX), lift=0); BACKS[name](layer); W.shoot(out / f"back-{name}-{layer}.png")
def wrap(make, x):
    for k in (-WIDE, 0, WIDE):
        if -WIDE / 2 - 4 < x + k < WIDE / 2 + 4: make(x + k)
def tree(x, z, k, leaf, y): cutout(bare("#a86f38", "Y"), [(-.08 * k, 0), (.08 * k, 0), (.08 * k, .9 * k), (-.08 * k, .9 * k)], x, y, z); cutout(paint(leaf, 2), circle(0, 1.25 * k, .62 * k), x, y - .1, z)
def fir(x, z, k, leaf, y, snow=True):
    cutout(bare("#a86f38", "Y"), [(-.08 * k, 0), (.08 * k, 0), (.08 * k, .6 * k), (-.08 * k, .6 * k)], x, y, z)
    for i in range(3): w = (.75 - i * .17) * k; b = (.45 + i * .5) * k; cutout(paint(leaf, 2), [(-w, b), (w, b), (0, b + .85 * k)], x, y - .05 - i * .08, z); snow and cutout(paint(WHITE), [(-w * .34, b + .56 * k), (w * .34, b + .56 * k), (0, b + .87 * k)], x, y - .14 - i * .08, z, .06, .015)

def pond(l):
    if l == 0: cutout(paint("#a9d68a", 4), ridge(2.3, ((.5, 1, 0), (.35, 2, .3), (.2, 3, .1))), 0, 1, 0); [wrap(lambda x: tree(x, 1.75, .8, "#8fc46e", 1.3), x) for x in (-7, -2.4, 4.6)]
    else: cutout(paint("#5fa64a", 4), ridge(1.1, ((.35, 1, .5), (.3, 3, .2))), 0, 0, 0); [wrap(lambda x: tree(x, z - .35, k, c, .35), x) for x, z, k, c in ((-8.2, .9, 1.4, "#3f8a3c"), (-6.4, .8, 1.0, "#e8932f"), (-.4, 1.0, 1.3, "#4c9a44"), (5.2, .8, 1.1, "#3f8a3c"), (7.0, .7, 1.4, "#e0b02f"))]; wrap(lambda x: mill(x, .45, .5), 2.4)
def mill(x, z, y):
    cutout(paint("#fbf4e4", 2, "Y"), [(-.6, 0), (.6, 0), (.4, 2.0), (-.4, 2.0)], x, y, z); cutout(paint(RED), [(-.55, 2.0), (.55, 2.0), (0, 2.7)], x, y - .05, z); m = paint(BLUE)
    for i in range(4): a = i * 90 + 20; o = cutout(m, [(-.07, .1), (.32, .1), (.32, 1.35), (-.07, 1.35)], x, y - .22, z + 1.95, .05, .012); o.rotation_euler = (math.pi / 2, math.radians(a), 0)
def town(l):
    if l == 0:
        m = [paint(c, 2, "Y") for c in ("#b4c6de", "#c3b8dc", "#a6cfd2")]
        for i in range(10): x = -9 + i * 2; h = R.uniform(1.8, 3.4); cutout(m[i % 3], [(-.98, -1), (.98, -1), (.98, h), (0, h + R.choice((.2, .9))), (-.98, h)], x, 1 + (i % 2) * .1, 0)
        cutout(paint("#b4c6de", 2), [(-.5, -1), (.5, -1), (.5, 3.7), (0, 4.8), (-.5, 3.7)], 3, .8, 0); cone(paint(WHITE), 3, .68, 3.3, .33, .33, .08, turn=(90, 0, 0)); block(ink(), 3, .55, 3.42, .05, .05, .24); block(ink(), 3.08, .55, 3.3, .18, .05, .05)
    else:
        cs = (RED, YELLOW, BLUE, GREEN, ORANGE, "#e98aa5", PURPLE)
        for i, x in enumerate((-8.6, -6.5, -4.3, -1.6, .5, 2.6, 5.4, 7.6)):
            h = R.uniform(1.1, 1.9); w = .95; cutout(paint(cs[i % 7], 2, "Y"), [(-w, -1), (w, -1), (w, h), (-w, h)], x, 0, 0); cutout(paint(cs[(i + 3) % 7], 2), [(-w - .15, h), (w + .15, h), (0, h + .85)], x, -.1, 0); [block(paint(WHITE), x + s * .42, -.12, h - .45, .42, .08, .46, soft=.03) for s in (-1, 1)]; [block(paint("#5a7fb0", worn=0), x + s * .42, -.17, h - .45, .28, .05, .32, soft=.02) for s in (-1, 1)]
def quay(l):
    if l == 0:
        for i, (c, z) in enumerate((("#7fc3dc", 1.9), ("#5fb0d0", 1.35))): cutout(paint(c, 4), [(-WIDE / 2 - .5, -1)] + [(-WIDE / 2 - .5 + j * .1, z + .16 * abs(math.sin((j * .1 - .5) * math.pi / 1.25 + i))) for j in range(0, WIDE * 10 + 11)] + [(WIDE / 2 + .5, -1)], 0, 1 - i * .3, 0)
        for x, c in ((-5, RED), (3.6, YELLOW)): cutout(paint(c), [(-.8, 0), (.8, 0), (1.1, .5), (-1.1, .5)], x, .85, 1.75); cutout(paint(WHITE), [(0, .6), (1.0, .7), (0, 2.3)], x, .85, 1.75); cutout(paint(c), [(-.1, .7), (-.1, 1.9), (-.75, .7)], x, .85, 1.75)
    else:
        cutout(paint("#f2d58c", 4), ridge(.75, ((.25, 1, .1), (.18, 2, .4))), 0, 0, 0); x = -6.4
        for i in range(5): cutout(paint((WHITE, RED)[i % 2], 2, "Y"), [(-.6 + i * .06, i * .6), (.6 - i * .06, i * .6), (.54 - i * .06, i * .6 + .6), (-.54 + i * .06, i * .6 + .6)], x, -.1, .6)
        cutout(paint(YELLOW, glow=.3), [(-.3, 3), (.3, 3), (.3, 3.5), (-.3, 3.5)], x, -.1, .6); cutout(paint(BLUE), [(-.5, 3.5), (.5, 3.5), (0, 4.0)], x, -.15, .6)
        for x, c in ((-1, GREEN), (6.2, GREEN)): dowel(bare(), [(x, -.1, .5), (x + .15, -.1, 1.6), (x + .5, -.1, 2.5)], .10); [cutout(paint(c, 1.5), [(0, -.12), (.6, .12), (1.15, -.3), (.55, -.12)], x + .5, -.2 - i * .02, 2.5).__setattr__("rotation_euler", (math.pi / 2, math.radians(a), 0)) for i, a in enumerate((-25, 20, 75, 140, 190))]
        for x, w in ((2.8, 1.5),): cutout(paint("#e0b45a", 3), [(-w, 0), (w, 0), (w, 1.1), (w - .3, 1.1), (w - .3, 1.35), (.7, 1.35), (.7, 1.1), (.45, 1.1), (.45, 2.0), (.2, 2.0), (.2, 1.8), (-.2, 1.8), (-.2, 2.0), (-.45, 2.0), (-.45, 1.1), (-.7, 1.1), (-.7, 1.35), (-w + .3, 1.35), (-w + .3, 1.1), (-w, 1.1)], x, -.1, .55); cutout(ink("#7a5226"), circle(0, .35, .3, 14, 0, math.pi) + [(-.3, 0), (.3, 0)], x, -.2, .55); cutout(paint(RED), [(0, 2.0), (.0, 2.8), (.6, 2.6), (.06, 2.4), (.06, 2.0)], x, -.1, .55, .05, .012)
def fair(l):
    if l == 0:
        cutout(paint("#f3b3c6", 4), ridge(1.2, ((.3, 1, .2), (.2, 2, 0))), 0, 1, 0); m, x = paint("#8f79c9", 2), -4.5; ring(m, x, .9, 2.9, 1.75, .09, turn=(90, 0, 0))
        for i in range(8): a = i * math.pi / 4; dowel(m, [(x, .9, 2.9), (x + 1.75 * math.cos(a), .9, 2.9 + 1.75 * math.sin(a))], .05); cutout(paint((RED, YELLOW, BLUE, GREEN)[i % 4]), [(-.28, .1), (.28, .1), (.2, -.32), (-.2, -.32)], x + 1.75 * math.cos(a), .75, 2.9 + 1.75 * math.sin(a))
        [dowel(m, [(x + s * 1.1, .95, 0), (x, .95, 2.9)], .08) for s in (-1, 1)]; pts = [(1 + i * .25, 1.9 + 1.5 * abs(math.sin(i * .25)) * (.6 + .4 * math.cos(i * .1))) for i in range(33)]; dowel(paint("#8f79c9"), [(a, .9, b) for a, b in pts], .08); [dowel(paint("#c7b9e6"), [(a, .95, 0), (a, .95, b)], .045) for a, b in pts[::3]]
    else:
        for x, w, h, c in ((-7.4, 2.0, 1.5, RED), (0.2, 2.4, 1.8, BLUE), (6.6, 1.8, 1.3, PURPLE)):
            for i in range(6): a, b = -w + i * w / 3, -w + (i + 1) * w / 3; cutout(paint((c, WHITE)[i % 2], 2, "Y"), [(a, -1), (b, -1), (b, h), (a, h)], x, 0, 0); cutout(paint((WHITE, c)[i % 2], 2, "Y"), [(a * 1.1, h), (b * 1.1, h), (0, h + 1.5)], x, -.12, 0, .1); cutout(paint((WHITE, c)[i % 2]), circle((a + b) * .55, h, w / 6 * 1.08, 12, math.pi, 2 * math.pi), x, -.18, 0, .08)
            cutout(paint(YELLOW), [(0, 0), (.7, .22), (0, .45)], x, -.1, h + 1.6, .06, .015); dowel(bare(), [(x, -.1, h + 1.4), (x, -.1, h + 2.1)], .035)
        for x, c in ((-3.9, YELLOW), (3.6, PINK)): [ball(paint((c, RED, BLUE)[i]), x + (i - 1) * .4, -.1, 2.0 + (.45 if i == 1 else 0), .30, .12, .37) for i in range(3)]; [dowel(ink(), [(x + (i - 1) * .4, -.05, 1.7 + (.4 if i == 1 else 0)), (x, -.05, .2)], .014) for i in range(3)]
        cutout(paint("#d9708f", 4), ridge(.45, ((.12, 2, .1),)), 0, -.3, 0)
def frost(l):
    if l == 0:
        for x, w, h, c in ((-7, 3.4, 3.2, "#a9bfe0"), (-1.6, 3.0, 4.2, "#9ab3d8"), (3.6, 3.4, 3.4, "#a9bfe0"), (8.2, 3.0, 2.9, "#9ab3d8")): wrap(lambda x: (cutout(paint(c, 3), [(-w, -1), (w, -1), (0, h)], x, 1 + x * .01, 0), cutout(paint(WHITE, 2), [(-w * .30, h * .62), (-w * .12, h * .52), (0, h * .64), (w * .13, h * .5), (w * .30, h * .62), (0, h + .04)], x, .9 + x * .01, 0, .06, .015)), x)
    else: cutout(paint("#f3f7fb", 4), ridge(.8, ((.3, 1, .3), (.2, 2, 0))), 0, 0, 0); [wrap(lambda x: fir(x, z - .3, k, c, .9 - k * .2), x) for x, z, k, c in ((-8.8, .7, 1.4, "#2f7f6a"), (-7.2, .5, 1.0, "#3f957a"), (-3.4, .8, 1.5, "#2f7f6a"), (1.4, .5, 1.1, "#3f957a"), (3.0, .6, 1.5, "#2a6f66"), (7.4, .7, 1.2, "#3f957a"))]; x = -.9; cutout(paint("#b5723a", 2), [(-.9, 0), (.9, 0), (.9, 1.0), (-.9, 1.0)], x, .3, .4); cutout(paint(WHITE, 2), [(-1.2, .95), (1.2, .95), (0, 2.0)], x, .2, .4); block(paint(YELLOW, glow=.8), x, .15, 1.05, .4, .05, .4)
def rocket(l):
    if l == 0:
        cutout(paint("#6f68ad", 4), ridge(1.0, ((.25, 1, .1), (.18, 3, .4))), 0, 1, 0); cutout(paint("#f2a86a", 3), circle(0, 0, 1.0), -6.5, .8, 3.6); o = ring(paint("#fbe0a8"), -6.5, .6, 3.6, 1.5, .09, turn=(72, 18, 0)); cutout(paint("#7fd0c8", 3), circle(0, 0, .6), 5.8, .8, 4.1)
        [cutout(paint("#fbe27a", glow=.3), star(0, 0, r), x, .8, z, .08, .02) for x, z, r in ((-3, 4.5, .22), (-.6, 3.4, .16), (2.2, 4.4, .24), (8.4, 3.2, .2), (3.6, 2.8, .14), (-9, 4.6, .16))]
    else:
        cutout(paint("#5b5499", 4), ridge(.6, ((.2, 1, .6), (.14, 2, .2))), 0, 0, 0)
        for x, k, c in ((-5.2, 1.0, RED), (6.4, .8, BLUE)):
            cutout(paint(WHITE, 2, "Y"), [(-.55 * k, .5 * k), (.55 * k, .5 * k), (.62 * k, 1.6 * k), (.45 * k, 2.7 * k), (0, 3.7 * k), (-.45 * k, 2.7 * k), (-.62 * k, 1.6 * k)], x, -.2, .6); cutout(paint(c), [(.45 * k, 2.7 * k), (0, 3.72 * k), (-.45 * k, 2.7 * k)], x, -.27, .6); [cutout(paint(c), [(s * .5 * k, .4 * k), (s * 1.1 * k, .1 * k), (s * 1.05 * k, .8 * k), (s * .58 * k, 1.5 * k)][::s], x, -.25, .6) for s in (-1, 1)]
            cone(paint(c), x, -.3, .6 + 1.9 * k, .3 * k, .3 * k, .06, turn=(90, 0, 0)); cone(paint("#7fd0e8", worn=0), x, -.37, .6 + 1.9 * k, .2 * k, .2 * k, .04, turn=(90, 0, 0))
        for x in (0.6,): cutout(paint("#c9ccd6", 2), circle(0, 1.0, 1.0, 20, 0, math.pi) + [(-1.0, 0), (1.0, 0)], x, -.2, .5); cutout(paint("#4fd0c0", glow=.3), circle(0, 1.15, .28), x, -.3, .5); dowel(paint(ORANGE), [(x + .3, -.2, 2.3), (x + .7, -.2, 3.0)], .07); ball(paint(RED, glow=.5), x + .7, -.2, 3.05, .16)
BACKS = {"pond": pond, "town": town, "quay": quay, "fair": fair, "frost": frost, "rocket": rocket}

# ---- What stands on the ground beside the road: four things for each place
def bush(c, k=1.0): [ball(paint(c, 1.5), x * k, y * k, .28 * k, r * k) for x, y, r in ((-.3, 0, .3), (.28, .05, .33), (0, -.1, .38))]
def turned_tree(c): cone(bare("#a86f38", "Z"), 0, 0, 0, .12, .09, .7); [ball(paint(c, 2), 0, 0, z, r, r, r * .8) for z, r in ((.95, .52), (1.4, .38))]
def flower(x, y, c, k=1.0):
    cone(paint("#3f8f3a", along="Z"), x, y, 0, .03, .03, .42 * k); m = paint(c)
    for i in range(6): a = i * math.pi / 3; ball(m, x + .13 * k * math.cos(a), y, .5 * k + .13 * k * math.sin(a), .085 * k, .05, .085 * k)
    ball(paint(YELLOW), x, y - .04, .5 * k, .08 * k)
def turned_fir(c): cone(bare("#a86f38", "Z"), 0, 0, 0, .1, .09, .3); [(cone(paint(c, 1.5), 0, 0, .25 + i * .38, .55 - i * .13, .08, .55), cone(paint(WHITE), 0, 0, .57 + i * .38, .29 - i * .07, .07, .24)) for i in range(3)]
def car(c): block(paint(c, 1.5), 0, 0, .34, 1.2, .5, .28, soft=.10); block(paint(c, 1.5), -.05, 0, .58, .6, .44, .28, soft=.10); block(paint("#bfe3f2", worn=0), -.05, -.2, .60, .46, .08, .17, soft=.03); [cone(ink(), x, -.24, .18, .17, .17, .1, turn=(90, 0, 0)) for x in (-.36, .36)]; [cone(paint(YELLOW), x, -.33, .18, .08, .08, .03, turn=(90, 0, 0)) for x in (-.36, .36)]
def lamp(c): cone(paint(c, along="Z"), 0, 0, 0, .16, .12, .14); cone(paint(c, along="Z"), 0, 0, .1, .05, .04, 1.4); ball(paint("#fff0b0", glow=.6), 0, 0, 1.62, .18); cone(paint(c), 0, 0, 1.74, .2, .03, .14)
def bucket(): cone(paint(RED), 0, 0, 0, .28, .38, .56); ring(paint(YELLOW), 0, 0, .55, .38, .04); dowel(paint(WHITE), [(-.36, 0, .56), (0, -.1, 1.05), (.36, 0, .56)], .03); dowel(paint(BLUE), [(.1, 0, .3), (.22, 0, 1.1)], .05); ball(paint(BLUE), .24, 0, 1.16, .13, .06, .18)
def shells(): [ball(paint(c), x, y, .10, r, r, r * .55) for x, y, r, c in ((-.3, 0, .2, PINK), (.2, -.1, .16, WHITE), (.42, .1, .13, ORANGE))]; cutout(paint(ORANGE), star(0, 0, .3), -.02, .12, .14, .08, .02, turn=(-60, 0, 0))
def rider(): cone(paint(YELLOW, along="Z"), 0, 0, 0, .3, .24, .12); cone(paint(WHITE, along="Z"), 0, 0, .1, .05, .05, 1.75); m = paint("#8fc9e8"); ball(m, 0, -.05, .82, .42, .20, .22); dowel(m, [(.28, -.05, .9), (.46, -.05, 1.12), (.5, -.05, 1.3)], .13); ball(m, .60, -.05, 1.32, .18, .10, .10, turn=(0, 22, 0)); [dowel(m, [(x, -.05, .7), (x + .1 * s, -.05, .42), (x - .04, -.05, .3)], .055) for x, s in ((-.28, -1), (.26, 1))]; ball(paint(RED), 0, -.06, 1.02, .19, .21, .07); dowel(paint(PINK), [(-.4, -.05, .88), (-.6, -.05, .8), (-.62, -.05, .5)], .07, taper=.5)
def sweets(): cone(paint(WHITE, along="Z"), 0, 0, 0, .04, .04, .95); cone(paint(PINK, 1.5), 0, .06, 1.2, .4, .4, .12, turn=(90, 0, 0)); [ring(paint(RED), 0, -.07, 1.2, r, .035, turn=(90, 0, 0)) for r in (.11, .22, .33)]; cone(paint(YELLOW), 0, 0, 0, .2, .16, .1)
def snowman(): w = paint("#f6f8fb", 1.5); ball(w, 0, 0, .36, .40, .38, .36); ball(w, 0, 0, .90, .28); cone(paint(ORANGE), 0, -.24, .92, .05, .01, .2, turn=(90, 0, 0), soft=0); [ball(ink(), s * .1, -.25, 1.0, .035) for s in (-1, 1)]; [ball(ink(), 0, -.37, z, .035) for z in (.3, .46)]; ring(paint(RED), 0, 0, .68, .23, .07); cone(ink("#3a3550"), 0, 0, 1.12, .30, .30, .05); cone(ink("#3a3550"), 0, 0, 1.14, .19, .18, .28)
def sled(): [dowel(paint(YELLOW), [(-.6, y, .06), (.45, y, .06), (.7, y, .3)], .04) for y in (-.18, .18)]; block(paint(RED), 0, 0, .26, 1.1, .48, .08); [block(paint(WHITE), x, 0, .16, .08, .4, .14, soft=.02) for x in (-.35, .3)]
def moonrock(): [ball(paint(c, 1.2), x, y, .2 * r * 3, r) for x, y, r, c in ((-.25, 0, .36, "#8f88c4"), (.3, -.05, .26, "#7a73b0"))]; [ring(paint("#6a63a0"), -.25 + x, -.29, z, .07, .02, turn=(75, 0, 0)) for x, z in ((-.08, .32), (.12, .2))]
def dish(): cone(paint("#c9ccd6", along="Z"), 0, 0, 0, .25, .1, .5); o = cone(paint(WHITE, 1.5), 0, 0, .5, .08, .52, .26, turn=(35, -20, 0)); dowel(paint(RED), [(.08, -.12, .72), (.24, -.38, 1.05)], .03); ball(paint(RED, glow=.5), .25, -.4, 1.08, .08)
def crystal(): [cone(paint(c, glow=.25), x, y, 0, r, .02, h, turn=(0, t, 0), soft=.01, sides=6) for x, y, r, h, t, c in ((0, 0, .2, 1.0, 4, "#4fd0c0"), (-.24, -.05, .14, .6, -16, "#7fe0d0"), (.24, -.05, .15, .7, 18, "#f28ac0"))]
PROPS = {
    "pond": (lambda: turned_tree("#3f8f3c"), lambda: bush("#4c9a44"), lambda: [flower(x, y, c) for x, y, c in ((-.35, 0, RED), (0, -.12, WHITE), (.35, 0, PINK))], lambda: [(cone(paint("#e9dcc0", along="Z"), x, y, 0, .10 * k, .08 * k, .3 * k), ball(paint(RED), x, y, .34 * k, .26 * k, .26 * k, .17 * k), [ball(paint(WHITE), x + dx * k, y - .2 * k, (.38 + dz) * k, .04 * k) for dx, dz in ((-.1, .02), (.08, .05))]) for x, y, k in ((-.2, 0, 1.2), (.28, -.05, .8))]),
    "town": (lambda: lamp("#2c3f6b"), lambda: car(YELLOW), lambda: (cube(BLUE, 0, RED), None), lambda: turned_tree("#e8932f")),
    "quay": (bucket, shells, lambda: (block(bare("#c98f4e"), 0, 0, .3, .9, .6, .6), [block(bare("#a86f38"), 0, -.31, z, .94, .04, .1, soft=.01) for z in (.1, .3, .5)]), lambda: (cone(paint(WHITE, along="Z"), 0, 0, 0, .05, .05, 1.3), cone(paint(RED, 1.5), 0, 0, 1.1, .72, .04, .42, sides=12), ball(paint(YELLOW), 0, 0, 1.56, .07))),
    "fair": (rider, sweets, lambda: (cone(paint(PURPLE), 0, 0, 0, .42, .36, .4), ring(paint(YELLOW), 0, 0, .40, .36, .05), ball(paint(RED), 0, 0, .62, .32)), lambda: lamp(PURPLE)),
    "frost": (lambda: turned_fir("#2f7f6a"), snowman, sled, lambda: (block(paint(RED), 0, 0, .3, .6, .5, .6), block(paint(YELLOW), 0, 0, .3, .12, .52, .62, soft=.02), block(paint(YELLOW), 0, 0, .3, .62, .12, .62, soft=.02), [ring(paint(YELLOW), s * .1, 0, .68, .1, .035, turn=(90, 0, s * 20)) for s in (-1, 1)])),
    "rocket": (moonrock, dish, crystal, lambda: lamp("#c9ccd6")),
}
def props(name, out):
    for i, make in enumerate(PROPS[name]):
        f = f"prop-{name}-{i}"; W.RNG.seed(f); W.begin(int(PROP_PX * 2.0), 2.0, .5, samples=24, high=int(PROP_PX * 2.4)); make(); W.pose(turn=-14 if i != 0 else 8); W.shoot(out / f"{f}.png")

def cloud(out):
    W.begin(300, 3.0, .5, samples=16, high=170, lift=0); cutout(paint(WHITE, 2), circle(-.75, .05, .42, 14, math.pi * .5, math.pi * 1.5) + circle(.8, .02, .39, 14, -math.pi / 2, math.pi / 2) + circle(.35, .45, .38, 10, .2, 2.2) + circle(-.3, .5, .48, 12, .7, 2.9), 0, 0, 0); W.shoot(out / "cloud.png")

if __name__ == "__main__":
    out = pathlib.Path(sys.argv[1]).resolve(); out.mkdir(parents=True, exist_ok=True); only = sys.argv[2:]
    for n in LOOKS:
        if only and n not in only: continue
        ground(n, out); back(n, 0, out); back(n, 1, out); props(n, out)
    if not only or "cloud" in only: cloud(out)
