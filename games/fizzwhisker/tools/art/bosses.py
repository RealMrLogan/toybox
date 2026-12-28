"""Draws Doctor Flatt and his machines. They look to the left, and each is calm, attacking (bite) and hurt."""
import things
from things import *

MADE.clear()
def boss(name, w, h):
    def wrap(f):
        for how in ("calm", "bite", "hurt"): thing(f"boss/{name}-{how}", w, h)(lambda pg, how=how: f(pg, how))
        return f
    return wrap
def stare(pg, x, y, r, gap, how, lid, angry=22):
    if how != "hurt": return eyes(pg, x, y, r, gap, (-.4, .15), angry, lid)
    for s in (-1, 1):
        ex = x + s * gap / 2; pg.part(oval(ex, y, r, r * 1.15), WHITE, shade=0, line=.05)
        for d in (-1, 1): pg.line(poly((ex - r * .5, y - r * .5 * d), (ex + r * .5, y + r * .5 * d)), INK, .07)
def fangs(pg, x, y, w, h, n):
    """An open mouth with teeth above and below."""
    m = box(x, y, w, h, h * .3); pg.fill(m, "#5A1030"); pg.c.save(); pg.c.clipPath(m, True); s = w / n; pg.fill(oval(x, y + h * .5, w * .3, h * .28), PINK)
    for i in range(n): x0 = x - w / 2 + i * s; pg.fill(poly((x0, y - h / 2), (x0 + s, y - h / 2), (x0 + s / 2, y - h * .14)), WHITE); pg.fill(poly((x0, y + h / 2), (x0 + s, y + h / 2), (x0 + s / 2, y + h * .20)), WHITE)
    pg.c.restore(); pg.line(m, INK, .06)

@boss("crimper", 4.2, 4.6)
def _(pg, how):  # presses caps on bottles, and on anything else
    pg.c.translate(0, -.15)
    for x in (-.9, 0, .9): pg.part(box(x, -1.72, .34, .7, .05), STEEL, shade=.05, dots=False)
    for s in (-1, 1): pg.part(limb([(s * 1.55, -.4), (s * 1.92, .0), (s * 1.80, .5)], .26, .24, .3), PURPLE, shade=.05, line=.055)
    drop = {"calm": 0, "bite": .5, "hurt": .2}[how]; n = 10; gap = box(-.05, 1.05, 2.3, .95, .1)
    if drop: pg.fill(gap, "#5A1030"); pg.line(gap, INK, .06)
    pg.part(poly((-1.2, 1.62 + drop), *[p for i in range(n) for p in ((-1.2 + 2.4 * i / n, 1.28 + drop), (-1.2 + 2.4 * (i + .5) / n, 1.06 + drop))], (1.2, 1.28 + drop), (1.2, 1.62 + drop)), STEEL, shade=.07, line=.06, dots=False)
    pg.part(poly((-1.35, .55), *[p for i in range(n) for p in ((-1.35 + 2.7 * i / n, .90), (-1.35 + 2.7 * (i + .5) / n, 1.14))], (1.35, .90), (1.35, .55)), YELLOW, shade=.07, line=.06, dots=False)
    pg.part(curve([(-1.55, -1.30), (0, -1.36), (1.55, -1.30), (1.75, .30), (1.30, .80), (0, .86), (-1.30, .80), (-1.75, .30)], tight=.4), RED, shade=.20, line=.075); pg.part(box(0, -1.36, 3.4, .34, .08), YELLOW, shade=.06, line=.06, dots=False); bolts(pg, [(x, -1.36) for x in (-1.4, -.7, 0, .7, 1.4)], .07)
    stare(pg, -.25, -.45, .38, .96, how, dark(RED)); pg.fill(star(1.25, .1, .22), YELLOW); pg.line(star(1.25, .1, .22), INK, .04)
@boss("waffler", 4.6, 4.4)
def _(pg, how):
    c = pg.c; c.translate(-.3, .35); up = {"calm": 5, "bite": 32, "hurt": 15}[how]; pg.part(limb([(1.2, .75), (2.05, .95)], .34, .30), RED, shade=.05, line=.06)
    pg.part(curve([(-1.75, .40), (0, .36), (1.45, .40), (1.40, 1.05), (.9, 1.42), (-1.1, 1.42), (-1.65, 1.05)], tight=.45), "#5A5478", shade=.18, line=.075); pg.part(curve([(-1.72, .34), (-1.55, .14), (1.3, .14), (1.44, .34), (1.3, .56), (-1.6, .56)], tight=.45), "#E8A23C", shade=.07, line=.06)
    for x in np.arange(-1.4, 1.3, .36): pg.line(poly((float(x), .17), (float(x) - .06, .52)), "#9A5A1E", .06)
    c.save(); c.translate(1.3, .15); c.rotate(up); c.translate(-1.3, -.15); pg.part(limb([(1.2, -.35), (2.05, -.55)], .34, .30), RED, shade=.05, line=.06)
    if how != "calm": pg.fill(poly((-1.5, .1), (1.3, .1), (1.3, .5)), "#5A1030")
    for x in np.arange(-1.45, 1.0, .40): pg.part(poly((float(x) - .17, .0), (float(x) + .17, .0), (float(x), .38)), WHITE, shade=.03, line=.045, dots=False)
    pg.part(curve([(-1.75, .10), (0, .12), (1.45, .10), (1.42, -.55), (.9, -1.15), (-1.1, -1.15), (-1.65, -.6)], tight=.45), "#6E6796", shade=.20, line=.075); stare(pg, -.55, -.42, .34, .86, how, "#5A5478"); bolts(pg, [(.75, -.75), (1.05, -.35), (.75, -.1)], .08, YELLOW); c.restore()
    if how != "calm": [pg.part(both(oval(x, y, r), oval(x + r, y + r * .3, r * .8)), WHITE, shade=.04, line=.045, dots=False) for x, y, r in ((-2.0, -.25, .16), (1.75, -1.35, .18))]
@boss("steamer", 4.8, 4.0)
def _(pg, how):
    pg.line(curve([(1.5, -.2), (2.1, -.4), (1.9, -1.2), (2.2, -1.8)], False), INK, .14); pg.part(limb([(-.75, -.35), (-.62, -1.25), (.70, -1.25), (1.05, -.35)], .34, .36, .36, .34), PURPLE, shade=.08, line=.07)
    pg.part(curve([(-2.10, 1.0), (-1.95, .55), (-1.45, .05), (-.70, -.38), (.60, -.52), (1.48, -.38), (1.66, .3), (1.70, 1.0)], tight=.5), PINK, shade=.20, line=.075); pg.part(box(-.18, 1.20, 4.0, .42, .12), STEEL, shade=.09, line=.07); [pg.fill(oval(x, 1.22, .06), INK) for x in (-1.6, -1.2, -.8, -.4, 0, .4, .8, 1.2)]
    stare(pg, -.55, .02, .33, .84, how, "#C24F86", 12)
    if how != "hurt": [pg.line(curve([(x, -.30), (x - .10, -.42), (x - .22, -.46)], False), INK, .06) for x in (-1.16, -1.02, -.30, -.16)]
    if how == "calm": pg.line(curve([(-1.15, .70), (-.75, .58), (-.35, .72)], False), INK, .075)
    else: fangs(pg, -.75, .67, .95, .44, 5)
    pg.fill(oval(.20, .52, .20, .13), RED, .6); pg.part(oval(1.05, .25, .28), CREAM, shade=.05, line=.05, dots=False); pg.line(poly((1.05, .25), (1.18, .10)), RED, .07)
@boss("bookworm", 4.4, 4.6)
def _(pg, how):
    pg.c.translate(0, .1)
    for x, y, r, k in ((1.62, 1.36, .44, 1), (1.12, 1.56, .52, 0), (.52, 1.42, .58, 1), (.30, .84, .62, 0), (.30, .20, .68, 1)): pg.part(oval(x, y, r), "#9CD43F" if k else "#7DBB2B", shade=.12, line=.065)
    pg.part(curve([(-1.25, -.72), (-.95, -1.42), (-.10, -1.70), (.80, -1.36), (1.06, -.60), (.70, .05), (-.20, .22), (-.98, -.05)]), "#9CD43F", shade=.18, line=.075)
    for x in (-.35, .45): pg.line(curve([(x, -1.62), (x - .08, -1.90), (x - .28, -2.02)], False), INK, .08); pg.part(oval(x - .30, -2.02, .11), RED, shade=.02, line=.05, dots=False)
    stare(pg, -.42, -.72, .32, .92, how, "#7DBB2B", 18); [pg.line(oval(-.42 + s * .46, -.72, .43, .45), c, w) for s in (-1, 1) for c, w in ((INK, .15), (RED, .08))]; pg.line(poly((.50, -.76), (.98, -.90)), INK, .10)
    if how == "calm": pg.line(curve([(-.80, .00), (-.45, -.10), (-.10, .00)], False), INK, .07)
    else: fangs(pg, -.45, -.02, .82, .34, 5)
    c = pg.c; c.save(); c.translate(-.75, .95 if how == "calm" else .78); c.rotate({"calm": -4, "bite": -20, "hurt": 12}[how]); pg.part(box(0, 0, 2.2, .78, .06), BLUE, shade=.10, line=.07); pg.fill(box(.10, .14, 1.92, .30, 0), CREAM); [pg.line(poly((-.8, y), (1.0, y)), "#C9A36A", .025) for y in (.07, .14, .21)]; pg.text("HOW TO BE FLAT", .05, -.18, .27, YELLOW, .05); c.restore()
    for x, y in ((-.05, .72), (.12, .90)): pg.part(oval(x, y, .17, .13), "#7DBB2B", shade=.03, line=.05, dots=False)
@boss("roller", 4.8, 4.4)
def _(pg, how):
    pg.c.translate(.1, 0); pg.part(box(.95, -.35, 1.9, 2.5, .15), TEAL, shade=.18, line=.075); pg.part(box(.95, -1.62, 2.1, .30, .08), YELLOW, shade=.05, line=.06, dots=False); stare(pg, .55, -.95, .30, .76, how, dark(TEAL))
    if how == "calm": pg.line(curve([(.15, -.28), (.55, -.40), (.95, -.26)], False), INK, .075)
    else: fangs(pg, .55, -.30, .95, .42, 5)
    for i, c_ in enumerate((RED, YELLOW, BLUE)): pg.part(box(1.55, .15 + i * .26, .42, .20, .04), c_, shade=.03, line=.04, dots=False)
    pg.part(limb([(.2, .5), (-.9, .9)], .30, .30), STEEL, shade=.05, line=.06); wheel(pg, 1.35, 1.20, .52); pg.part(oval(-1.10, .85, 1.02), "#3D3560", shade=.16, line=.075, shadow=INK); pg.fill(curve([(-1.82, .50), (-1.50, .10), (-1.0, .0), (-1.40, .28), (-1.66, .62)]), "#8B7CC8")
    a0 = {"calm": 0, "bite": .5, "hurt": 1}[how]; pg.part(oval(-1.10, .85, .34), STEEL, shade=.05, line=.05, dots=False); [pg.fill(oval(-1.10 + .2 * math.cos(a0 + k * 2.09), .85 + .2 * math.sin(a0 + k * 2.09), .05), INK) for k in range(3)]
    [pg.part(oval(x, y, q), "#3D3560", shade=0, line=.04) for x, y, q in ((-2.06, 1.66, .13), (-1.62, 1.90, .16), (-.72, 1.93, .11))]
def flatt(pg, how):
    """Doctor Flatt, a flounder with both eyes on one side."""
    pg.part(curve([(.70, -.02), (1.02, -.34), (1.26, -.36), (1.14, .02), (1.24, .40), (1.0, .32)]), "#A87B3C", shade=.05, line=.05, dots=False); pg.part(curve([(-.42, -.38), (-.10, -.72), (.36, -.64), (.60, -.26), (.0, -.40)]), "#A87B3C", shade=.04, line=.045, dots=False)
    pg.part(curve([(-.88, .02), (-.54, -.36), (.0, -.48), (.52, -.34), (.86, .0), (.50, .38), (-.06, .50), (-.56, .36)]), "#D9AE63", shade=.10, line=.055); [pg.fill(oval(x, y, r, r * .7), "#A87B3C") for x, y, r in ((.20, .10, .08), (.42, -.08, .06), (.10, .30, .06), (.52, .14, .05))]
    if how == "hurt": stare(pg, -.34, -.16, .15, .34, how, None)
    else: eyes(pg, -.34, -.16, .17, .37, (-.35, .1), 20, "#A87B3C")
    if how == "calm": pg.line(curve([(-.76, .20), (-.52, .13), (-.32, .24)], False), INK, .05)
    else: pg.part(curve([(-.74, .14), (-.50, .10), (-.30, .18), (-.42, .36), (-.64, .34)]), "#5A1030", shade=0, line=.045)
    pg.line(curve([(-.62, .06), (-.80, .12), (-.98, .0)], False), INK, .05); pg.line(curve([(-.50, .06), (-.38, .13), (-.20, .03)], False), INK, .05)
@boss("flatt", 5.2, 4.8)
def _(pg, how):
    pg.c.translate(0, .1); pg.part(limb([(1.5, -.2), (2.05, -.55), (2.0, -1.1)], .30, .28, .36), STEEL, shade=.05, line=.06); pg.part(both(oval(2.05, -1.50, .2), oval(2.2, -1.80, .16)), WHITE, shade=.04, line=.045, dots=False)
    glass = oval(.15, -.95, 1.18, 1.05); pg.fill(glass, "#BFF0FF", .7); c = pg.c; c.save(); c.translate(.02, -.88); c.scale(.92, .92); flatt(pg, how); c.restore(); pg.line(glass, INK, .07); pg.line(curve([(-.80, -1.28), (-.58, -1.62), (-.22, -1.82)], False), WHITE, .11); [pg.line(oval(x, y, r), WHITE, .03) for x, y, r in ((.75, -1.5, .07), (.62, -1.7, .05))]
    pg.part(curve([(-1.05, .00), (.3, -.04), (1.55, -.06), (1.95, .60), (1.70, 1.05), (.4, 1.10), (-.90, 1.05), (-1.25, .50)], tight=.45), PURPLE, shade=.17, line=.075); pg.part(box(.25, .02, 2.7, .26, .08), YELLOW, shade=.05, line=.06, dots=False); pg.text("FLATT", .55, .56, .56, YELLOW, .10); wheel(pg, 1.35, 1.36, .56)
    pg.part(limb([(-.6, .7), (-1.35, 1.0)], .26, .26), STEEL, shade=.05, line=.06); pg.part(oval(-1.42, 1.02, .98), "#6E6796", shade=.17, line=.075); pg.part(oval(-1.42, 1.02, .44), YELLOW, shade=.07, line=.055, dots=False); a0 = {"calm": 0, "bite": .5, "hurt": 1}[how]; [pg.fill(oval(-1.42 + .68 * math.cos(a0 + k * 1.047), 1.02 + .68 * math.sin(a0 + k * 1.047), .075), INK) for k in range(6)]
thing("boss/shot", 1.1, 1.1)(lambda pg: (pg.part(star(0, 0, .46, 9, .66, jag=.1), WHITE, shade=.06, shadow="#9FD8FF"), pg.fill(oval(0, 0, .18), "#9FD8FF")))
thing("boss/blot", 1.3, 1.3)(lambda pg: (pg.part(star(0, 0, .56, 9, .72, jag=.12, seed=5), "#3D3560", shade=.07, shadow=INK), eyes(pg, -.04, .0, .13, .28, (-.4, .1), 20)))

if __name__ == "__main__": main()
