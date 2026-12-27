"""Draws traps, things to pick up, Flatbots, rides, words and bursts. The bosses are in bosses.py."""
import sys
from ink import *

MADE = {}
def thing(name, w, h, ox=None, oy=None):
    def wrap(f): MADE[name] = lambda: (lambda pg: (f(pg), pg)[1])(Page(w, h, ox, oy)); return f
    return wrap
def eyes(pg, x, y, r, gap, look=(-.3, .1), angry=0, lid=None):
    """Two white eyes. [angry] slants the brows, or the lids if there are any."""
    for s in (-1, 1):
        ex = x + s * gap / 2; e = oval(ex, y, r, r * 1.15); pg.part(e, WHITE, shade=0, line=.04)
        pg.fill(oval(ex + look[0] * r, y + look[1] * r, r * .48, r * .55), INK); pg.fill(oval(ex + look[0] * r + r * .16, y + look[1] * r - r * .22, r * .16), WHITE)
        if lid: brow = turned(box(ex, y - r * 1.15, r * 3, r * 1.3, 0), -s * angry, ex, y); pg.c.save(); pg.c.clipPath(e, True); pg.fill(brow, lid); pg.line(brow, INK, .04); pg.c.restore(); pg.line(e, INK, .04)
        elif angry: pg.line(turned(poly((ex - r, y - r * 1.25), (ex + r, y - r * 1.25)), -s * angry, ex, y - r * 1.25), INK, .10)
def bolts(pg, pts, r=.05, c=STEEL):
    for x, y in pts: pg.part(oval(x, y, r), c, shade=.02, line=.03, dots=False, shine=False)

# ---- Things to pick up

for i in range(6):
    def cap(pg, i=i):
        k = max(.16, abs(math.cos(math.pi * i / 6))); r = .235; flat = skia.Matrix.Scale(k, 1)
        p = curve([(math.cos(math.pi * j / 14) * r * (1 if j % 2 else .9), math.sin(math.pi * j / 14) * r * (1 if j % 2 else .9)) for j in range(28)]); p.transform(flat)
        pg.part(p, YELLOW, shade=.05, line=.045, dots=False); pg.fill(oval(0, 0, .15 * k, .15), "#FFF0A8"); s = star(0, .005, .125); s.transform(flat); pg.fill(s, RED)
    thing(f"pick/cap{i}", .62, .62)(cap)
@thing("pick/bubble", 1.3, 1.3)
def _(pg):
    b = oval(0, 0, .52); pg.fill(b, "#9FE3FF", .42); pg.fill(cut(b, oval(.07, -.08, .50)), "#FF9AD5", .7); pg.fill(cut(b, oval(-.05, .07, .50)), "#FFF6A8", .7); pg.line(b, INK, .05)
    pg.line(curve([(-.36, -.10), (-.27, -.28), (-.10, -.38)], False), WHITE, .09); s = curve([(-.22, -.22), (0, -.29), (.22, -.22), (.20, .06), (0, .28), (-.20, .06)], tight=.35); pg.part(s, BLUE, shade=.05, dots=False)
@thing("pick/magnet", 1.3, 1.3)
def _(pg):
    p = cut(both(oval(0, .02, .46), box(0, -.24, .92, .5, 0)), both(oval(0, .02, .20), box(0, -.30, .40, .64, 0))); turned(p, 20); pg.part(p, RED, shade=.08)
    for s in (-1, 1): pg.part(turned(box(s * .33, -.42, .26, .20, .02), 20), WHITE, shade=.04, dots=False)
@thing("pick/mint", 1.6, 1.6)
def _(pg):
    pg.part(star(0, 0, .74, 12, .74), YELLOW, shade=.06); b = oval(0, 0, .43); pg.part(b, WHITE, shade=0); pg.c.save(); pg.c.clipPath(b, True)
    for k in range(6): a = k * math.pi / 3; pg.fill(poly((0, 0), (.6 * math.cos(a), .6 * math.sin(a)), (.6 * math.cos(a + .5), .6 * math.sin(a + .5))), TEAL)
    pg.c.restore(); pg.edge(b); pg.fill(oval(0, 0, .15), WHITE); pg.line(oval(0, 0, .15), INK, .03); pg.line(curve([(-.30, -.12), (-.20, -.26), (-.06, -.33)], False), WHITE, .06)
@thing("pick/shaken", 1.2, 1.7)
def _(pg):
    pg.c.rotate(14); g = curve([(-.09, -.52), (.09, -.52), (.10, -.30), (.25, -.05), (.25, .46), (.16, .56), (-.16, .56), (-.25, .46), (-.25, -.05), (-.10, -.30)], tight=.35); pg.part(g, "#2FB9E8", shade=.08)
    for x, y, r in ((-.06, .42, .05), (.10, -.02, .035), (-.10, .0, .04), (.02, -.14, .05), (-.02, -.28, .03)): pg.fill(oval(x, y, r), WHITE, .9)
    pg.part(box(0, .20, .52, .26, .02), WHITE, shade=.04, dots=False); pg.fill(star(0, .20, .11), RED); pg.part(box(0, -.56, .25, .14, .03), RED, shade=.03, dots=False)
    for x0, y0, x1, y1 in ((-.42, -.30, -.50, -.42), (-.44, .0, -.56, .0), (.42, -.30, .50, -.42), (.44, .0, .56, .0)): pg.line(poly((x0, y0), (x1, y1)), INK, .05)
@thing("pick/crate", 1.7, 1.7)
def _(pg): pg.part(star(0, 0, .80, 14, .80, jag=.05), PINK, shade=.06); pg.part(turned(box(0, .02, .92, .86, .05), -6), PURPLE, shade=.10); pg.part(turned(box(0, -.33, 1.02, .22, .04), -6), YELLOW, shade=.05, dots=False); pg.text("?", .02, .15, .74, WHITE, .12, turn=-6)

# ---- Traps

@thing("trap/bulb", 1.0, 1.0)
def _(pg):
    pg.part(oval(0, 0, .40), STEEL, shade=.09); pg.part(oval(0, 0, .25), YELLOW, shade=.05, dots=False); pg.fill(poly((.06, -.19), (-.12, .03), (-.01, .03), (-.06, .19), (.13, -.04), (.02, -.04)), INK); bolts(pg, [(.33 * math.cos(a), .33 * math.sin(a)) for a in (.5, 2.1, 3.7, 5.3)], .03)
for i in range(3):
    def zap(pg, i=i):
        g = np.random.default_rng(i + 4); xs = np.linspace(-1.5, 1.5, 9); p = skia.Path(); p.moveTo(-1.5, 0)
        for k in range(1, 9): p.lineTo(float(xs[k]), 0 if k == 8 else float((.15 if k % 2 else -.15) * g.uniform(.5, 1.25)))
        for c, w in ((INK, .34), (RED, .25), (YELLOW, .17), (WHITE, .06)): pg.c.drawPath(p, skia.Paint(AntiAlias=True, Color=col(c), Style=skia.Paint.kStroke_Style, StrokeWidth=w, StrokeJoin=skia.Paint.kMiter_Join))
    thing(f"trap/zap{i}", 3.0, .8)(zap)
@thing("trap/cork", 2.1, 1.1)
def _(pg):  # flies to the left
    pg.part(poly((.45, -.18), (.80, -.44), (.82, -.10), (.98, 0), (.82, .10), (.80, .44), (.45, .18)), RED, shade=.07, dots=False)
    pg.part(curve([(-.82, 0), (-.74, -.24), (-.46, -.34), (.05, -.31), (.50, -.25), (.56, 0), (.50, .25), (.05, .31), (-.46, .34), (-.74, .24)]), "#D9A066", shade=.10)
    for x, y in ((-.02, -.18), (.22, .10), (.05, .16), (.36, -.12), (-.14, .22)): pg.fill(oval(x, y, .035, .024, 20), BROWN)
    pg.part(box(.42, 0, .13, .60, .04), YELLOW, shade=.04, dots=False); eyes(pg, -.44, -.06, .14, .28, (-.4, .15), 24); pg.line(curve([(-.72, .13), (-.52, .20), (-.30, .14)], False), INK, .04)
@thing("trap/warn", 1.3, 1.3)
def _(pg): pg.part(star(0, 0, .60, 11, .72), RED, shade=.07); pg.text("!", 0, 0, .78, WHITE, .11)
@thing("trap/warnhot", 1.3, 1.3)
def _(pg): pg.part(star(0, 0, .60, 11, .72, turn=-74), YELLOW, shade=.07); pg.text("!", 0, 0, .86, RED, .11)
@thing("trap/lamp", 1.3, 1.1)
def _(pg):  # on the left edge; the right one is its mirror
    pg.part(box(-.42, 0, .5, .84, .08), PURPLE, shade=.08); pg.part(curve([(-.24, -.28), (.10, -.40), (.32, -.40), (.32, .40), (.10, .40), (-.24, .28)], tight=.3), STEEL, shade=.08); pg.part(oval(.32, 0, .13, .37), RED, shade=.04, dots=False); bolts(pg, [(-.52, -.28), (-.52, .28)])
@thing("trap/beam", 2.0, .9)
def _(pg):  # goes on from side to side
    for c, h in ((INK, .74), (RED, .62), (ORANGE, .44), (YELLOW, .30), (WHITE, .13)): pg.fill(box(0, 0, 4, h, 0), c)
    for x in (-1, 0, 1): pg.fill(curve([(x - .1, -.18), (x + .15, -.23), (x + .32, -.18), (x + .15, -.14)]), WHITE, .7); pg.fill(curve([(x + .4, .20), (x + .58, .16), (x + .72, .20), (x + .58, .24)]), WHITE, .6)
@thing("trap/aim", 2.0, .3)
def _(pg): [pg.fill(box(x, 0, .26, .10, .05), RED) for x in (-.75, -.25, .25, .75)]
@thing("trap/rod", 1.0, 2.0)  # goes on and on
def _(pg):
    b = box(0, 0, .46, 3, 0); pg.fill(b, STEEL); pg.fill(box(-.15, 0, .16, 3, 0), dark(STEEL)); pg.fill(box(.13, 0, .06, 3, 0), WHITE); pg.line(b, INK, .05)
    for y in (-.75, -.25, .25, .75): pg.line(poly((-.23, y), (.23, y)), INK, .035)
@thing("trap/press", 2.3, 1.3)  # hangs down; upside down it stands
def _(pg):
    pg.part(box(0, -.42, .84, .36, .05), PURPLE, shade=.06); b = box(0, .10, 1.96, .84, .08); pg.part(b, YELLOW, shade=.10); pg.c.save(); pg.c.clipPath(b, True); pg.fill(box(0, .43, 2.2, .20, 0), WHITE)
    for x in np.arange(-1.6, 1.8, .36): x = float(x); pg.fill(poly((x + .1, .33), (x + .28, .33), (x + .14, .60), (x - .04, .60)), INK)
    pg.line(poly((-1.2, .32), (1.2, .32)), INK, .04); pg.c.restore(); pg.edge(b); eyes(pg, 0, .02, .14, .46, (-.2, .3), 22)
def balloon(pg, c): pg.line(poly((0, -.45), (0, -.02)), INK, .04); pg.part(curve([(0, -.40), (-.24, -.60), (-.20, -.84), (0, -.92), (.20, -.84), (.24, -.60)]), c, shade=.07); pg.line(curve([(.08, -.80), (.14, -.74), (.15, -.66)], False), WHITE, .05)
def heavy(n, c):
    def wrap(f): thing(f"trap/heavy{n}", 1.7, 1.9)(lambda pg: (balloon(pg, c), f(pg))); return f
    return wrap
@heavy(0, RED)
def _(pg): pg.line(oval(0, -.06, .14), INK, .09); pg.part(poly((-.38, .02), (.38, .02), (.62, .82), (-.62, .82)), "#6E6796", shade=.12); pg.text("FLAT", 0, .46, .38, WHITE, .08)
@heavy(1, BLUE)
def _(pg):
    pg.part(limb([(.36, .40), (.74, .54)], .15, .15), RED, shade=.03, dots=False); pg.part(oval(-.05, .38, .52), "#6E6796", shade=.10); m = oval(-.05, .38, .39); pg.part(m, "#E8A23C", shade=.06); pg.c.save(); pg.c.clipPath(m, True)
    for d in (-.22, 0, .22): pg.line(poly((-.05 + d, -.1), (-.05 + d, .85)), "#9A5A1E", .06); pg.line(poly((-.6, .38 + d), (.5, .38 + d)), "#9A5A1E", .06)
    pg.c.restore(); pg.line(m, INK, .04)
@heavy(2, TEAL)
def _(pg): pg.part(limb([(-.34, .30), (-.26, .04), (.26, .04), (.38, .28)], .13, .13), PURPLE, shade=.03, dots=False); pg.part(curve([(-.76, .66), (-.62, .42), (-.30, .28), (.20, .24), (.58, .28), (.62, .66)], tight=.4), PINK, shade=.09); pg.part(box(-.06, .73, 1.40, .17, .05), STEEL, shade=.04, dots=False); eyes(pg, -.12, .47, .10, .24, (-.3, .1), 20)
@heavy(3, GREEN)
def _(pg):
    for x, y, w, h, a, c in ((0, .66, 1.24, .30, 3, BLUE), (-.02, .36, 1.10, .32, -4, RED), (.04, .10, .92, .24, 5, ORANGE)): pg.part(turned(box(x, y, w, h, .04), a, x, y), c, shade=.06, dots=False); pg.fill(turned(box(x + .12, y, w * .82, h * .48, 0), a, x, y), CREAM)
@heavy(4, YELLOW)
def _(pg):
    pg.line(curve([(0, -.10), (.0, .06), (-.62, .10), (-.66, .30), (-.60, .46)], False, .4), INK, .10); pg.part(box(0, .46, 1.10, .58, .14), BLUE, shade=.10)
    for x, y, r in ((-.30, .84, .07), (.12, .82, .10), (.36, .86, .05)): pg.part(oval(x, y, r), BLUE, shade=0, line=.03)
    pg.part(box(.60, .46, .12, .30, .03), STEEL, shade=.02, dots=False)
@heavy(5, PINK)
def _(pg):
    pg.part(curve([(-.60, .38), (-.42, .06), (.05, -.04), (.48, .10), (.62, .46), (.38, .80), (-.12, .86), (-.50, .72)]), "#B9B2D6", shade=.12)
    for x, y, r in ((-.18, .28, .15), (.26, .52, .11), (-.16, .64, .08)): pg.part(oval(x, y, r, r * .8), "#8E84B8", shade=.02, line=.03, dots=False, shine=False)

# ---- Flatbots

def bot(pg, how, k):
    f = 1 if how.endswith("1") else 0; scared = how != "foam" and how.startswith("run"); up = scared or how == "foam"; body, trim = (("#7FA6D9", RED), ("#F2A65A", TEAL))[k]; w, h = ((.62, .74), (.80, .54))[k]; y = .34 - h / 2
    for s in (-1, 1):
        d = -.02 if how == "foam" else .13 if (f == 0) == (s > 0) else -.04; pg.line(poly((s * .15, .30), (s * .15 + d, .56)), INK, .08); pg.part(curve([(s * .15 + d + a, b) for a, b in ((-.12, .62), (-.10, .52), (.10, .52), (.12, .62))], tight=.3), INK, shade=0)
        a = [(s * w * .48, y + .04), (s * (w * .48 + .16), y - .12), (s * (w * .48 + .12), y - .41 - .05 * f)] if up else [(s * w * .48, y + .04), (s * (w * .48 + .11), y + .16), (s * (w * .48 + .02) + .05, y + .26)]
        pg.line(curve(a, False), INK, .08); pg.part(oval(*a[-1], .075), trim, shade=.02, line=.035, dots=False)
    pg.part(box(0, y, w, h, .07), body, shade=.09); pg.line(poly((0, y - h / 2), (0, y - h / 2 - .14)), INK, .05); pg.part(oval(0, y - h / 2 - .18, .06), RED, shade=0, line=.035)
    if how == "foam":
        for x in (-.12, .12): pg.line(curve([(x - .06, y - .08), (x, y - .15), (x + .06, y - .08)], False), INK, .04)
        foam = skia.Path()
        for x, d, r in ((-.28, .10, .15), (-.10, .18, .18), (.12, .18, .18), (.30, .10, .15), (0, .06, .14)): foam = both(foam, oval(x, y + d, r))
        pg.part(foam, WHITE, shade=.05, shadow="#C9DDF5"); pg.line(curve([(-.08, y + .06), (0, y + .12), (.08, y + .06)], False), INK, .04); return
    eyes(pg, .04, y - .10, .10, .22, (.4, -.1) if scared else (.35, 0))
    if scared: pg.part(oval(.04, y + .10, .06, .075), "#8E1F3C", shade=0, line=.03)
    else: pg.line(curve([(-.06, y + .09), (.05, y + .07), (.15, y + .09)], False), INK, .035)
    b = y + h / 2; pg.part(poly((.04, y + .16), (-.05, y + .20), (.0, y + .23), (-.05, b), (.04, b + .06), (.12, b), (.08, y + .23), (.13, y + .20)), trim, shade=0, line=.03)
for k in (0, 1):
    for how in ("walk0", "walk1", "run0", "run1", "foam"): thing(f"bot/{k}-{how}", 1.4, 1.5, oy=.84)(lambda pg, how=how, k=k: bot(pg, how, k))

# ---- Rides: what is behind the captain, and what is in front

def wheel(pg, x, y, r, c=INK, hub=YELLOW): pg.part(oval(x, y, r), c, shade=.04, dots=False, shadow="#000000"); pg.part(oval(x, y, r * .52), hub, shade=.03, dots=False); pg.fill(oval(x, y, r * .16), INK)
@thing("ride/ball-back", 2.7, 2.7)
def _(pg): b = oval(0, 0, 1.22); pg.fill(b, "#BFF0FF", .35); pg.dots(b, WHITE, step=.16, a=.6, fade=(-1, 1, .3, -.3))
@thing("ride/ball", 2.7, 2.7)
def _(pg):  # rolls, so nothing on it says which way is up
    b = oval(0, 0, 1.22)
    for a in range(0, 180, 60): pg.line(oval(0, 0, .42, 1.22, a), TEAL, .06, .85)
    for a in range(0, 360, 60): t = math.radians(a + 30); pg.fill(oval(1.02 * math.cos(t), 1.02 * math.sin(t), .07), INK)
    pg.line(b, INK, .17); pg.line(b, YELLOW, .085)
@thing("ride/ball-shine", 2.7, 2.7)
def _(pg): pg.fill(cut(oval(0, 0, 1.14), oval(.10, -.13, 1.12)), "#6A4BD0", .25); pg.line(curve([(-.86, -.40), (-.62, -.72), (-.30, -.90)], False), WHITE, .15); pg.fill(oval(-.93, -.18, .075), WHITE)
def boot(pg, near):  # of the stomper, a big tin walker
    c = STEEL if near else dark(STEEL); pg.part(limb([(.0, .0), (.22, .32), (.0, .60)], .24, .22, .20), c, shade=.05, dots=False); bolts(pg, [(.20, .32)], .08, YELLOW)
    pg.part(curve([(-.36, .98), (-.34, .74), (-.06, .60), (.24, .70), (.52, .82), (.56, .98)], tight=.4), RED if near else dark(RED), shade=.07, dots=near)
for i in range(2): thing(f"ride/leg{i}", 1.4, 1.5, ox=.6, oy=.3)(lambda pg, i=i: boot(pg, i == 1))
@thing("ride/stomp-back", 3.0, 3.0)
def _(pg): pg.part(limb([(-.72, .05), (-.86, -.30), (-.80, -.66)], .20, .20, .24), STEEL, shade=.05, dots=False)
@thing("ride/stomp", 3.0, 3.0)
def _(pg):
    pg.part(curve([(-.86, -.05), (-.70, .40), (-.20, .56), (.42, .50), (.80, .20), (.86, -.08), (.40, .02), (-.30, .04)], tight=.45), YELLOW, shade=.11); pg.fill(star(.10, .27, .17), RED); pg.line(star(.10, .27, .17), INK, .035); bolts(pg, [(-.62, .20), (-.45, .37), (.56, .30), (.70, .10)]); pg.part(oval(.90, .06, .15, .20), CREAM, shade=.04, dots=False)
@thing("ride/copter-back", 3.2, 3.2)
def _(pg): pg.line(poly((-.10, -1.18), (-.10, .10)), INK, .15); pg.line(poly((-.10, -1.18), (-.10, .10)), STEEL, .07); pg.part(limb([(-.5, .30), (-1.05, .12), (-1.32, -.10)], .30, .18, .12), ORANGE, shade=.05); pg.part(curve([(-1.44, -.34), (-1.20, -.24), (-1.24, .10), (-1.42, .14)]), RED, shade=.05, dots=False)
@thing("ride/copter", 3.2, 3.2)
def _(pg):
    b = curve([(-.82, .16), (-.74, .56), (-.24, .82), (.42, .78), (.88, .46), (.92, .16), (.40, .30), (-.30, .32)], tight=.5); pg.part(b, ORANGE, shade=.11); pg.c.save(); pg.c.clipPath(b, True); [pg.fill(box(x, .6, .14, 1.4, 0, 12), CREAM) for x in (-.55, -.15, .25, .65)]; pg.c.restore(); pg.edge(b)
    for s in (-1, 1): pg.line(poly((s * .4, .78), (s * .45, 1.08)), INK, .08)
    pg.part(limb([(-.72, 1.10), (.72, 1.10), (.92, 1.02)], .11, .11, .09), BROWN, shade=.03, dots=False)
def blade(pg, i):
    pg.fill(oval(0, 0, 1.40, .14), WHITE, .45)
    for s in (-1, 1): pg.part(limb([(0, 0), (s * (1.36, .9, .42)[i], (.02, .06, .09)[i] * s)], .10, .20), RED, shade=.03, dots=False)
    pg.part(oval(0, 0, .15, .12), YELLOW, shade=.03, dots=False)
for i in range(3): thing(f"ride/blade{i}", 3.0, .7)(lambda pg, i=i: blade(pg, i))
@thing("ride/scoot", 3.2, 2.4)
def _(pg):  # its wheels are apart
    pg.part(limb([(-1.05, .30), (-1.36, .22)], .24, .32), STEEL, shade=.05, dots=False); pg.part(curve([(-1.02, .10), (-.80, -.10), (-.20, .02), (.10, .36), (.62, .36), (.70, .54), (.10, .60), (-.90, .58)], tight=.4), RED, shade=.10); pg.part(curve([(-1.00, -.04), (-.80, -.18), (-.16, -.06), (-.18, .10), (-.92, .08)], tight=.4), PURPLE, shade=.03, dots=False)
    pg.part(limb([(.98, .50), (.80, -.20), (.66, -.56)], .20, .17, .12), RED, shade=.05, dots=False); pg.part(curve([(.62, -.10), (.84, -.40), (1.06, -.12), (1.02, .30), (.80, .36)]), YELLOW, shade=.07); pg.part(oval(1.05, -.14, .13, .16), WHITE, shade=.03, dots=False); pg.line(curve([(.50, -.60), (.66, -.58), (.84, -.70)], False), INK, .13); pg.fill(star(-.55, .34, .15), YELLOW); pg.line(star(-.55, .34, .15), INK, .03)
thing("ride/wheel", .9, .9)(lambda pg: (wheel(pg, 0, 0, .36), [pg.line(poly((0, 0), (.2 * math.cos(a), .2 * math.sin(a))), INK, .04) for a in (0, 2.1, 4.2)]))
@thing("ride/booth-back", 2.4, 3.0)
def _(pg): b = box(0, .06, 1.80, 2.36, .06); pg.part(b, dark(BLUE, .5), shade=0); pg.dots(b, "#62B6FF", step=.2, fade=(0, 1.2, 0, -1.2))
@thing("ride/booth", 2.4, 3.0)
def _(pg):
    glass = box(0, -.08, 1.46, 1.62, .04); pg.part(cut(box(0, .06, 1.92, 2.46, .08), glass), BLUE, shade=.07, dots=False); pg.fill(glass, "#BFF0FF", .16); pg.line(glass, INK, .05); pg.line(poly((-.5, -.5), (-.2, -.82)), WHITE, .07); pg.line(poly((-.5, -.25), (-.05, -.74)), WHITE, .04)
    pg.part(box(0, -1.12, 2.06, .34, .06), YELLOW, shade=.05, dots=False); pg.text("ZIP!", 0, -1.11, .30, RED, 0); pg.part(box(0, 1.24, 2.10, .20, .05), INK, shade=0); pg.part(oval(0, -1.36, .13, .10), RED, shade=.03, dots=False)
@thing("ride/whale", 3.6, 3.2)
def _(pg):  # a balloon; the captain sits in the basket under it
    pg.part(curve([(-1.10, -.55), (-1.50, -1.02), (-1.64, -.70), (-1.74, -.48), (-1.52, -.42), (-1.44, -.18), (-1.06, -.34)]), BLUE, shade=.07)
    b = curve([(1.44, -.60), (1.20, -1.12), (.40, -1.42), (-.50, -1.28), (-1.14, -.72), (-1.12, -.36), (-.60, -.08), (.40, .02), (1.20, -.18)]); pg.part(b, BLUE, shade=.13); pg.c.save(); pg.c.clipPath(b, True)
    pg.fill(curve([(1.7, -.52), (.9, -.42), (.2, -.30), (-.6, -.28), (-1.2, -.30), (-.8, .3), (1.4, .3)]), CREAM); [pg.line(curve([(x, -.36), (x - .12, -.10), (x - .16, .2)], False), INK, .03) for x in (1.1, .8, .5, .2, -.1)]; pg.c.restore(); pg.edge(b)
    pg.part(curve([(-.10, -.40), (-.52, -.30), (-.66, -.06), (-.34, -.12), (.10, -.30)]), BLUE, shade=.05, dots=False); pg.part(oval(.92, -.72, .13, .15), WHITE, shade=0, line=.04); pg.fill(oval(.96, -.70, .07, .09), INK); pg.fill(oval(.98, -.74, .025), WHITE); pg.line(curve([(1.36, -.46), (1.12, -.42), (.96, -.48)], False), INK, .045); pg.fill(oval(.78, -.50, .10, .06), PINK)
    for s in (-1, 1): pg.line(poly((s * .50, .0), (s * .56, .86)), INK, .04)
@thing("ride/basket", 1.8, 1.0)
def _(pg): b = curve([(-.70, -.30), (.70, -.30), (.58, .36), (-.58, .36)], tight=.2); pg.part(b, "#D9A066", shade=.09); [pg.line(curve([(-.62, y), (0, y + .05), (.62, y)], False), BROWN, .035) for y in (-.06, .14)]; pg.edge(b); pg.part(box(0, -.31, 1.52, .16, .07), RED, shade=.03, dots=False)

# ---- Words and bursts

def burst(w, h, n, seed):
    g = np.random.default_rng(seed); return poly(*[(float((w / 2 - .1) * k * math.cos(math.pi * i / n)), float((h / 2 - .1) * k * math.sin(math.pi * i / n))) for i in range(n * 2) for k in ((1 if i % 2 == 0 else .74) * g.uniform(.90, 1),)])
for name, s, size, c, back, w, h in (("zap", "ZAP!", .86, YELLOW, RED, 3.0, 2.0), ("pow", "POW!", .86, WHITE, RED, 3.0, 2.0), ("clonk", "CLONK!", .74, WHITE, PURPLE, 3.6, 2.0), ("splat", "SPLAT!", .74, WHITE, TEAL, 3.6, 2.0), ("boom", "BOOM!", .90, YELLOW, RED, 3.5, 2.2), ("minty", "FIZZ TIME!", .80, WHITE, TEAL, 4.6, 2.2),
        ("whisker", "BY A WHISKER!", .50, WHITE, ORANGE, 4.2, 1.7), ("pop", "POP!", .70, WHITE, BLUE, 2.4, 1.6), ("hit", "SPLOOSH!", .74, WHITE, BLUE, 4.2, 2.1), ("yes", "HOORAY!", .84, YELLOW, PURPLE, 4.2, 2.1)):
    thing("word/" + name, w, h)(lambda pg, s=s, size=size, c=c, back=back, w=w, h=h: (pg.part(burst(w, h, 16, len(s)), back, shade=.07, line=.055), pg.text(s, 0, 0, size, c, .13, turn=-6)))
thing("bit/puff", .7, .7)(lambda pg: pg.part(both(both(oval(-.10, .04, .17), oval(.11, .05, .16)), oval(.01, -.10, .16)), WHITE, shade=.05, line=.035, dots=False, shadow="#D5DDF2"))
thing("bit/star", .5, .5)(lambda pg: pg.part(star(0, 0, .20), YELLOW, shade=.03, line=.035, dots=False))
thing("bit/drop", .4, .4)(lambda pg: pg.part(oval(0, 0, .13), WHITE, shade=.03, line=.03, dots=False))
thing("bit/bubble", .4, .4)(lambda pg: (pg.fill(oval(0, 0, .14), WHITE, .35), pg.line(oval(0, 0, .14), WHITE, .035), pg.fill(oval(-.05, -.05, .03), WHITE)))
thing("bit/heart", .5, .5)(lambda pg: pg.part(both(both(oval(-.075, -.05, .09), oval(.075, -.05, .09)), poly((-.155, -.01), (.155, -.01), (0, .18))), WHITE, shade=.03, line=.03, dots=False, shadow="#D5DDF2"))
thing("bit/flake", .5, .5)(lambda pg: [pg.line(poly((0, 0), (.19 * math.cos(a), .19 * math.sin(a))), c, w) for c, w in ((INK, .10), (WHITE, .05)) for a in (0, 1.047, 2.094, 3.142, 4.189, 5.236)])
thing("bit/scrap", .5, .4)(lambda pg: pg.part(poly((-.18, -.06), (.02, -.14), (.18, .02), (.04, .13), (-.12, .10)), STEEL, shade=.03, line=.03, dots=False))
@thing("bit/shield", 2.8, 2.8)
def _(pg): b = oval(0, 0, 1.28); pg.fill(b, "#9FE3FF", .18); pg.fill(cut(b, oval(.12, -.14, 1.28)), "#FF9AD5", .55); pg.fill(cut(b, oval(-.10, .12, 1.28)), "#FFF6A8", .5); pg.line(b, WHITE, .06); pg.line(curve([(-.96, -.36), (-.72, -.72), (-.34, -.96)], False), WHITE, .13)
@thing("bit/blast", 5.6, 2.2, ox=4.2)
def _(pg):
    pg.part(poly((1.2, 0), (.5, -.85), (-.6, -.72), (-1.6, -1.0), (-2.2, -.52), (-3.6, -.62), (-2.9, -.08), (-4.0, .22), (-2.3, .40), (-2.0, .95), (-.8, .66), (.5, .85)), TEAL, shade=.10, line=.07); pg.part(poly((.95, 0), (.4, -.60), (-.8, -.42), (-1.5, -.58), (-1.7, -.10), (-2.7, .10), (-1.6, .28), (-1.0, .52), (.4, .60)), WHITE, shade=.06, line=0, shadow="#B5F2E6")

def paint(name, store): i = MADE[name]().small(); return keep(i, name) if store else i
def main():
    only = sys.argv[1:]; look = only[:1] == ["look"]; only = only[look:]
    names = [n for n in MADE if not only or any(n.startswith(o) for o in only)]
    out = many([(paint, (n, not look)) for n in names]); sheet(out, 6 if max(i.width for i in out) < 340 else 4).save("/tmp/things.png"); print(len(out))
if __name__ == "__main__": main()
