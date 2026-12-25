"""Cuts the bosses and everything that hangs, turns or lies about on the stage. Give it names to do only those."""
import sys
from shadow import *

def ring(x, y, r, w): return less(oval(x, y, r), oval(x, y, r - w))

# ---- Bosses, looking right, with their middle at (0, 0). Each is rolling along, and dazed.
def dizzy(h, x, y, r=.2):
    h.cut(oval(x, y, r * 1.35)).pane(oval(x, y, r), CREAM, 0)
    h.line(blob(*[(x + math.cos(a * .7) * r * .1 * a, y + math.sin(a * .7) * r * .1 * a) for a in range(9)], close=False), .035)
def look(h, x, y, r, mood, colour=CREAM, brow=.1):
    if mood: dizzy(h, x, y, r)
    else: h.eye(x, y, r, (.3, .1), colour); h.cut(poly((x - r * 1.5, y - r * 1.6), (x + r * 1.5, y - r * 1.6 + brow * 2.2), (x + r * 1.4, y - r * .6 + brow), (x - r * 1.5, y - r * 1.15)))

def magpie(h, m):
    h.cut(blob((-.6, .2), (-1.3, .25), (-1.95, .75, 0), (-1.5, .75), (-1.65, 1.0, 0), (-1.0, .75), (-.5, .7))); [h.pane(drop(x, y, .09, a, 2.8), c, .02) for x, y, a, c in ((-1.05, .42, 160, BLUE), (-1.0, .62, 155, TEAL))]
    h.cut(blob((.35, -.45), (-.2, -.5), (-.75, -.05), (-.8, .5), (-.3, .85), (.25, .75), (.55, .2))); h.pane(blob((.2, -.02), (.42, .25), (.22, .6), (-.05, .55), (-.02, .2)), CREAM); h.pane(blob((-.2, -.1), (-.6, .1), (-.95, .45), (-.55, .5), (-.2, .3)), BLUE); [h.cut(crescent(-.35 - i * .16, .18 + i * .06, .08, 200)) for i in range(3)]
    [h.line(blob((x, .75), (x + .04, 1.0), close=False), .06).cut(oval(x + .12, 1.01, .16, .045)) for x in (-.12, .15)]
    h.cut(blob((.0, -.35), (.02, -.85), (.4, -1.08), (.78, -.85), (.85, -.55), (1.35, -.4, 0), (.85, -.3), (.5, -.12))); look(h, .52, -.68, .17, m)
    h.cut(poly((.05, -1.0), (.72, -1.12), (.68, -1.28), (.5, -1.25), (.42, -1.55), (.12, -1.48), (.18, -1.18), (.02, -1.14))); h.pane(poly((.16, -1.2), (.46, -1.27), (.44, -1.36), (.15, -1.29)), RED, .02); h.pane(ring(.3, .02, .13, .05), AMBER, .015)
def stoat(h, m):
    h.cut(blob((-.7, .45), (-1.3, .3), (-1.75, -.1), (-2.0, -.2, 0), (-1.75, .3), (-1.3, .7), (-.6, .8))).pane(blob((-1.55, .08), (-1.9, -.12, 0), (-1.72, .22)), CREAM, .02)
    h.cut(blob((.75, -.35), (.25, -.5), (-.2, -.05), (-.75, .1), (-.95, .5), (-.6, .82), (.1, .8), (.7, .6), (1.0, .1))); h.pane(blob((.72, .0), (.6, .4), (.1, .62), (-.2, .55), (.3, .3)), CREAM); h.along(blob((.1, -.18), (-.3, .18), (-.7, .32), close=False), .17, .035, kind="comb")
    for x in (-.65, -.35, .35, .65): h.cut(blob((x - .1, .6), (x + .1, .6), (x + .1, .9), (x + .22, 1.0), (x - .1, 1.0)))
    h.cut(oval(.45, -.88, .16)).cut(oval(.82, -.92, .15)).pane(oval(.45, -.88, .08), ROSE, 0).pane(oval(.82, -.92, .07), ROSE, 0); h.cut(blob((.3, -.4), (.35, -.75), (.75, -.88), (1.15, -.65), (1.55, -.42), (1.5, -.3), (1.05, -.2), (.6, -.1))); look(h, .86, -.6, .15, m, LIME); h.cut(oval(1.52, -.38, .08)); h.pane(poly((1.2, -.26), (1.3, -.27), (1.26, -.14)), CREAM, .015)
    h.pane(blob((.34, -.3), (1.0, -.12), (.95, .02), (.3, -.14)), RED); h.cut(blob((.3, -.28), (-.1, -.42), (-.25, -.7, 0), (.0, -.62), (.12, -.75, 0), (.35, -.35)))
def angler(h, m):
    h.cut(blob((-.9, .05), (-1.5, -.5, 0), (-1.75, -.4), (-1.6, .1), (-1.8, .6), (-1.5, .65, 0), (-.9, .3))); [h.pane(poly(*q), VIOLET, .03) for q in (((-1.2, -.05), (-1.6, -.38), (-1.5, .05)), ((-1.2, .2), (-1.62, .54), (-1.5, .16)))]
    h.cut(blob((1.05, -.35), (.5, -.85), (-.2, -.85), (-.95, -.3), (-1.05, .3), (-.5, .85), (.4, .95), (1.1, .6), (1.15, .35, 0), (.5, .3), (1.2, .05, 0))); h.pane(blob((1.02, .28), (.5, .32), (1.08, .1)), RED, 0)
    for i in range(6): x = .56 + i * .1; h.pane(poly((x, .0 + .13 - i * .02), (x + .09, .11 - i * .02), (x + .05, .27)), CREAM, .012).pane(poly((x, .56 - i * .02), (x + .09, .56 - i * .02), (x + .05, .38)), CREAM, .012)
    for x, y, r, c in ((-.6, -.1, .2, TEAL), (-.25, -.45, .14, VIOLET), (-.55, .35, .16, VIOLET), (-.15, .5, .14, TEAL), (-.15, .05, .1, TEAL)): h.pane(oval(x, y, r), c, .03)
    look(h, .45, -.38, .22, m, AMBER); h.line(blob((.1, -.8), (.25, -1.3), (.75, -1.42), (1.1, -1.15), close=False), .05); h.cut(oval(1.12, -1.05, .16)).pane(oval(1.12, -1.05, .11), AMBER, 0); h.cut(poly((-.1, -.8), (-.45, -1.15), (-.55, -.65))); h.cut(blob((-.3, .8), (-.6, 1.2, 0), (-.05, 1.0)))
def jackal(h, m):
    h.cut(blob((-.35, .3), (-.9, .2), (-1.25, .55), (-1.3, 1.0, 0), (-1.0, .75), (-.4, .6))); h.cut(blob((.3, -.4), (-.25, -.4), (-.55, .2), (-.7, 1.0, 0), (.6, 1.0, 0), (.5, .2))); h.pane(blob((-.15, .1), (-.38, .85), (.0, .85), (.05, .1)), ORANGE).pane(blob((.16, .1), (.1, .85), (.44, .85), (.34, .15)), VIOLET); [h.pane(star(-.2 + .03 * i, .3 + i * .2, .06, 4), CREAM, 0) for i in range(3)]
    h.pane(blob((-.4, -.25), (.35, -.3), (.42, -.12), (-.42, -.06)), AMBER); h.cut(poly((-.2, -.75), (-.35, -1.6), (.1, -1.0))).cut(poly((.12, -.9), (.18, -1.68), (.45, -.95))).pane(poly((-.14, -.95), (-.24, -1.32), (0, -1.03)), ORANGE, .02).pane(poly((.22, -1.02), (.24, -1.4), (.35, -1.0)), ORANGE, .02)
    h.cut(blob((-.3, -.35), (-.3, -.85), (.15, -1.05), (.6, -.85), (1.05, -.62), (1.05, -.5), (.6, -.4), (.2, -.25))); look(h, .38, -.76, .14, m, AMBER); h.cut(oval(1.04, -.6, .07)); h.line(blob((.25, .0), (.7, .05), (.85, -.2), close=False), .13)
def cuckoo(h, m):
    h.cut(poly((-.75, 1.0), (-.6, .2), (.6, .2), (.75, 1.0))); [h.pane(oval(0, y, .09), AMBER, .02) for y in (.42, .68)]; h.pane(poly((-.55, .35), (-.2, .3), (-.25, .9), (-.62, .9)), BLUE).pane(poly((.55, .35), (.2, .3), (.25, .9), (.62, .9)), BLUE)
    h.cut(blob((-.7, .1), (-.8, -.45), (-.35, -.85), (.35, -.85), (.8, -.45), (.7, .1), (0, .35))); look(h, -.32, -.38, .19, m); look(h, .32, -.38, .19, m, brow=-.1); h.pane(oval(0, -.1, .11), RED, .03); h.line(blob((-.3, .08), (0, .18), (.3, .08), close=False), .05, CREAM); [h.pane(oval(x, -.05, .1), ROSE, .015) for x in (-.52, .52)]
    h.cut(poly((-.55, -.75), (-.42, -1.5), (.42, -1.5), (.55, -.75))).pane(poly((-.4, -.92), (-.32, -1.36), (.32, -1.36), (.4, -.92)), BLUE); h.pane(oval(0, -1.13, .13), AMBER, .03).line(blob((0, -1.13), (0, -1.23), close=False), .03).line(blob((0, -1.13), (.07, -1.1), close=False), .03); h.cut(poly((.95, -.3), (1.15, -.3), (1.15, .3), (.95, .3))).cut(ring(1.05, -.48, .2, .08)); h.line(blob((.6, .4), (1.05, .2), close=False), .12); h.line(blob((-.6, .4), (-1.0, .55), close=False), .12)
def snuffer(h, m):
    h.cut(blob((-.35, -.6), (-.85, .2), (-1.35, .85), (-1.55, 1.05, 0), (-1.0, .92), (-.7, 1.1, 0), (-.3, .92), (0, 1.1, 0), (.35, .92), (.7, 1.1, 0), (1.0, .92), (1.45, 1.05, 0), (1.1, .55), (.8, .1), (.4, -.6)))
    for i, (x, w) in enumerate(((-.75, .16), (-.3, .18), (.2, .18), (.68, .16))): h.pane(blob((x * .55, -.1), (x + w, .75), (x, .9), (x - w, .75)), (VIOLET, BLUE, VIOLET, BLUE)[i], .03); h.cut(star(x, .55, .09, 4, .35))
    h.cut(blob((-.55, -.35), (-.6, -.85), (0, -1.08), (.6, -.85), (.55, -.35), (0, -.12))); look(h, -.24, -.66, .16, m, AMBER); look(h, .28, -.66, .16, m, AMBER, -.1); h.pane(blob((-.35, -.42), (0, -.32), (.35, -.42), (.18, -.22), (-.18, -.22)), AMBER, .02); [h.cut(poly((x, -.4), (x + .08, -.4), (x + .04, -.26))) for x in (-.22, -.04, .14)]
    h.cut(poly((-.85, -.88), (-.5, -1.02), (0, -1.75), (.5, -1.02), (.85, -.88), (0, -.78))).line(blob((0, -1.7), (.25, -1.72), (.3, -1.5), close=False), .06); h.pane(poly((-.36, -1.04), (0, -1.55), (.36, -1.04), (0, -.98)), VIOLET, .03); h.line(blob((.75, .1), (1.15, .0), (1.4, -.5), close=False), .11).cut(poly((1.2, -.5), (1.62, -.55), (1.44, -1.0))); h.line(blob((-.75, .1), (-1.2, .05), (-1.35, -.3), close=False), .11)

def boss(f, i):
    for m in (0, 1): h = Hide(-2.05, -1.8, 1.7, 1.15, seed=40 + i); f(h, m); h.save(f"boss/{f.__name__}-{m}")
def parasol():
    h = Hide(-1.75, -1.0, 1.75, 1.6); h.line(blob((0, -.85), (0, 1.5), close=False), .08)
    h.cut(blob((-1.65, .15, 0), (-1.3, -.45), (0, -.85), (1.3, -.45), (1.65, .15, 0), (1.1, -.02), (.55, .15, 0), (0, -.02), (-.55, .15, 0), (-1.1, -.02))); ribs = ((-1.55, .02), (-.52, .02), (.52, .02), (1.55, .02))
    for k, c in enumerate((RED, AMBER, RED)): a, b = ribs[k], ribs[k + 1]; h.pane(blob((a[0] * .98 + .06, a[1] - .06, 0), ((a[0] + b[0]) / 2, -.1), (b[0] * .98 - .06, b[1] - .06, 0), (b[0] * .3, -.68), (a[0] * .3, -.68)), c, .04)
    h.cut(oval(0, -.88, .09)).save("boss/parasol")
    h = Hide(-.4, -1.0, .4, 1.6); h.line(blob((0, -.85), (0, 1.5), close=False), .08); h.cut(blob((0, -.85, 0), (.22, .1), (.12, .75, 0), (0, .65), (-.12, .75, 0), (-.22, .1))).pane(blob((-.03, -.5, 0), (-.03, .5, 0), (-.13, .1)), RED, .02).pane(blob((.03, -.5, 0), (.03, .5, 0), (.13, .1)), AMBER, .02).save("boss/folded")
def window():
    h = Hide(-1.35, -1.75, 1.35, 1.3); o = blob((-1.2, 1.05, 0), (-1.2, -.7), (0, -1.6, 0), (1.2, -.7), (1.2, 1.05, 0)); i = blob((-.98, .95, 0), (-.98, -.62), (0, -1.32, 0), (.98, -.62), (.98, .95, 0)); h.cut(less(o, i)).along(blob((-1.09, 1.0), (-1.09, -.65), (0, -1.46), (1.09, -.65), (1.09, 1.0), close=False), .19, .035); h.cut(poly((-1.3, .95), (1.3, .95), (1.2, 1.2), (-1.2, 1.2))).save("boss/window")

# ---- What hangs and what holds
def spark():
    n = 300; y, x = np.mgrid[0:n, 0:n].astype(np.float32); d = np.hypot(x - n / 2 + .5, y - n / 2 + .5) / (n / 2); a = np.clip(1 - d, 0, 1) ** 2.2; Image.fromarray(np.dstack([np.full_like(a, 255), 190 + 50 * a, 90 + 120 * a, a * 255]).astype(np.uint8), "RGBA").save(OUT / "thing/glow.webp", quality=80, method=6)
    h = Hide(-.5, -.5, .5, .5, px=180); p = oval(0, 0, .36); h.c.drawPath(p, skia.Paint(AntiAlias=True, Shader=skia.GradientShader.MakeRadial((-.06, -.08), .42, [rgb("#ffffff"), rgb("#fff3b0"), rgb("#ffc02e"), rgb("#ff6a1c")], [0, .35, .75, 1])))
    h.line(p, .05); [h.line(blob((math.cos(a) * .35, math.sin(a) * .35), (math.cos(a + .55) * .22, math.sin(a + .55) * .22), (math.cos(a + 1.3) * .17, math.sin(a + 1.3) * .17), close=False), .035) for a in [k * math.tau / 5 for k in range(5)]]; h.save("thing/spark", ghost=0)
def firefly():
    h = Hide(-.45, -.45, .45, .45, px=140); [h.pane(drop(sx * .08, -.08, .1, a, 2.4), CREAM, .02) for sx, a in ((-1, -150), (1, -30))]; h.pane(oval(0, .12, .15, .2), LIME, .03); h.cut(oval(0, -.1, .11)); h.eye(-.05, -.11, .035, (0, 0)).eye(.06, -.11, .035, (0, 0)); h.save("thing/firefly", ghost=0)
def pins():
    h = Hide(-.42, -.42, .42, .42, px=150); h.cut(moved(star(0, 0, .38, 8, .72), 0, 0)); h.pane(oval(0, 0, .2), AMBER).cut(oval(0, 0, .09)); h.save("thing/pin")
    h = Hide(-.55, -.42, .55, .5, px=140); h.cut(blob((-.48, -.1), (-.3, -.34), (.3, -.34), (.48, -.1), (.3, .16), (-.3, .16))); h.pane(blob((-.36, -.1), (-.24, -.24), (.24, -.24), (.36, -.1), (.24, .06), (-.24, .06)), TEAL); h.cut(poly((-.2, -.1), (-.06, -.2), (-.06, 0))).cut(poly((.2, -.1), (.06, -.2), (.06, 0))); h.cut(ring(0, .27, .14, .06)); h.save("thing/runner")
    h = Hide(-.75, -.75, .75, .75, px=120); h.cut(oval(0, 0, .6)); [h.pane(within(oval(0, 0, .5), poly((0, 0), (math.cos(a) * 2, math.sin(a) * 2), (math.cos(a + .85) * 2, math.sin(a + .85) * 2))), (RED, AMBER)[k % 2], .05) for k, a in enumerate([i * math.tau / 6 + .1 for i in range(6)])]; h.cut(oval(0, 0, .16)); h.line(blob((0, 0), (.45, -.45), close=False), .1).cut(oval(.5, -.5, .13)).pane(oval(.5, -.5, .07), CREAM, 0); h.save("thing/reel")
    h = Hide(-.55, -.55, .55, .55, px=130); h.cut(oval(0, 0, .47)); h.pane(oval(0, 0, .37), JADE); [h.line(oval(0, 0, r), .022) for r in (.3, .24, .18)]; h.cut(oval(0, 0, .12)); h.pane(oval(0, 0, .06), CREAM, 0); h.save("thing/spool")
def boards():
    L = 6.4
    for name, deep in (("board", 0), ("board-deep", 1)):
        h = Hide(-L / 2, -.24, L / 2, .24, tint=(0x33, 0x1c, 0x52) if deep else HIDE); r = skia.Path(); r.addRoundRect(skia.Rect(-L / 2 + .04, -.15, L / 2 - .04, .15), .13, .13); h.cut(r); n = 14
        for i in range(n): x = (i + .5 - n / 2) * .44; h.pane(poly((x - .13, 0), (x, -.075), (x + .13, 0), (x, .075)), "#b9a2ff" if deep else ORANGE, .015); h.dots([(x + .22, 0)], .026)
        h.save(f"thing/{name}", soft=1.6 if deep else .55, fringe=.2 if deep else .6)
    for name, deep in (("drum", 0), ("drum-deep", 1)):
        h = Hide(-L / 2, -.3, L / 2, .42, tint=(0x33, 0x1c, 0x52) if deep else HIDE); h.cut(poly((-L / 2 + .05, -.1), (L / 2 - .05, -.1), (L / 2 - .2, .36), (-L / 2 + .2, .36))); n = 20
        for i in range(n): x = (i + .5 - n / 2) * .3; h.pane(poly((x - .12, .0), (x + .12, .0), (x, .28)), "#b9a2ff" if deep else RED, .02)
        r = skia.Path(); r.addRoundRect(skia.Rect(-L / 2 + .02, -.2, L / 2 - .02, -.03), .08, .08); h.cut(r); r = skia.Path(); r.addRoundRect(skia.Rect(-L / 2 + .06, -.165, L / 2 - .06, -.085), .04, .04); h.pane(r, CREAM, 0); h.save(f"thing/{name}", soft=1.6 if deep else .55, fringe=.2 if deep else .6)
    h = Hide(-.42, -.42, .42, .42, px=140); h.cut(star(0, 0, .4, 10, .78)).pane(oval(0, 0, .22), TEAL); h.cut(oval(0, 0, .08)); h.save("thing/hub")
def thorns():
    def base(tint=HIDE): return Hide(-1.0, -1.0, 1.0, 1.0, px=130, tint=tint)
    def bramble(h, c):
        for k in range(3): a = k * 2.1; h.line(oval(math.cos(a) * .17, math.sin(a) * .17, .55, .5, k * 40), .13)
        for i in range(13): a = i * math.tau / 13; h.cut(moved(poly((0, -.09), (.36, 0), (0, .09)), math.cos(a) * .6, math.sin(a) * .6, math.degrees(a) + (14 if i % 2 else -14)))
        h.cut(oval(0, 0, .42)); [h.pane(oval(math.cos(a) * .2, math.sin(a) * .2, .12), c, .03) for a in (0, 2.1, 4.2)]
    def urchin(h, c):
        for i in range(18): a = i * math.tau / 18; h.cut(moved(poly((0, -.06), (.52 if i % 2 else .4, 0), (0, .06)), math.cos(a) * .45, math.sin(a) * .45, math.degrees(a)))
        h.cut(oval(0, 0, .58)); [h.pane(drop(math.cos(a) * .28, math.sin(a) * .28, .09, math.degrees(a), 2.0), c, .02) for a in [k * math.tau / 7 for k in range(7)]]; h.pane(oval(0, 0, .12), c, .02)
    def burr(h, c):
        h.cut(oval(0, 0, .66)); [h.pane(blob((x, -.5 + abs(x) * .4), (x + .1 + abs(x) * .05, 0), (x, .5 - abs(x) * .4), (x - .1 - abs(x) * .05, 0)), c, .03) for x in (-.42, -.14, .14, .42)]
        for i in range(16): a = i * math.tau / 16; h.cut(moved(poly((0, -.07), (.32, 0), (0, .07)), math.cos(a) * .62, math.sin(a) * .62, math.degrees(a)))
    def cog(h, c):
        for i in range(11): a = i * math.tau / 11; h.cut(moved(poly((0, -.15), (.36, .02), (0, .1)), math.cos(a) * .58, math.sin(a) * .58, math.degrees(a)))
        h.cut(oval(0, 0, .66)).punch(*[oval(math.cos(a) * .4, math.sin(a) * .4, .1) for a in [k * math.tau / 6 for k in range(6)]]).pane(oval(0, 0, .2), c).cut(oval(0, 0, .07))
    for n, f, c in (("bramble", bramble, RED), ("urchin", urchin, ROSE), ("burr", burr, RED), ("cog", cog, RED)):
        h = base(); f(h, c); h.save(f"thorn/{n}"); h = base((0x33, 0x1c, 0x52)); f(h, "#b9a2ff"); h.save(f"thorn/{n}-deep", soft=1.6, fringe=.2)
def jelly():
    for k in (0, 1):
        w = .74 - k * .1; t = .62 + k * .1; h = Hide(-.95, -.95, .95, 1.15, px=130); [h.line(blob((x, .1), (x + s * .1, .4), (x - s * .06, .7), (x + s * .06, t + .3), close=False), .05) for x, s in ((-.42, 1), (-.15, -1), (.15, 1), (.42, -1))]
        h.cut(blob((-w - .06, .2, 0), (-w, -.4), (0, -.82 - k * .06), (w, -.4), (w + .06, .2, 0), (.3, .1), (0, .22), (-.3, .1))); h.pane(blob((-w + .08, .06, 0), (-w + .12, -.36), (0, -.7 - k * .06), (w - .12, -.36), (w - .08, .06, 0), (.3, -.02), (0, .09), (-.3, -.02)), ROSE, .03); a = h.s; h.c.drawPath(oval(0, -.3, .42, .3), skia.Paint(AntiAlias=True, Color=rgb("#ffd0e0", .35))); h.eye(-.18, -.22, .075, (0, .2)).eye(.18, -.22, .075, (0, .2)); h.save(f"thing/jelly-{k}")
def fan():
    h = Hide(-.75, -.75, .75, .75, px=140); h.cut(moved(poly((-.62, -.07), (.0, -.05), (.0, .05), (-.62, .07)), 0, 0)).cut(oval(-.62, 0, .09)); n = 7
    for i in range(n): a = -66 + 132 * i / n; b = -66 + 132 * (i + 1) / n; p = lambda t, r: (-.18 + math.cos(math.radians(t)) * r, math.sin(math.radians(t)) * r); h.cut(poly((-.18, 0), p(a, .8), p((a + b) / 2, .88), p(b, .8))); h.pane(poly(p(a + 2, .3), p(a + 2, .72), p((a + b) / 2, .79), p(b - 2, .72), p(b - 2, .3)), (TEAL, CREAM)[i % 2], .03)
    h.save("thing/fan")
def doors():
    for n, c in (("a", VIOLET), ("b", LIME)): # seen from the side: the front looks right
        h = Hide(-.5, -1.05, .5, 1.05); h.cut(blob((-.3, -.95, 0), (.12, -.95), (.2, -.8, 0), (.05, -.72), (.05, .72), (.2, .8, 0), (.12, .95), (-.3, .95, 0))); h.pane(blob((-.18, -.72), (-.02, -.6), (-.02, .6), (-.18, .72)), c); [h.cut(crescent(-.1, y, .07, 180)) for y in (-.45, -.15, .15, .45)]; h.pane(oval(-.05, -.84, .06), AMBER, 0).pane(oval(-.05, .84, .06), AMBER, 0); h.save(f"thing/door-{n}")
def moth():
    for k in (0, 1):
        h = Hide(-.75, -.65, .75, .65, px=130)
        for s in (-1, 1): q = lambda pts: blob(*[(p[0] * s * (1 if k == 0 else .62), p[1] - (0 if k == 0 else .1), *p[2:]) for p in pts]); h.cut(q([(0, -.1), (.35, -.52), (.7, -.45, 0), (.6, -.02), (.42, .1), (.45, .45, 0), (.12, .3)])); h.pane(q([(.14, -.12), (.36, -.38), (.56, -.36), (.46, -.06), (.25, .0)]), VIOLET, .025); h.pane(oval(s * (.4 if k == 0 else .25), -.2 - k * .1, .07), RED, .02)
        h.cut(blob((0, -.3), (.1, -.1), (.07, .3), (0, .42), (-.07, .3), (-.1, -.1))); h.eye(-.07, -.2, .055, (0, 0)).eye(.07, -.2, .055, (0, 0)); [h.line(blob((s * .03, -.28), (s * .1, -.45), (s * .2, -.5), close=False), .025) for s in (-1, 1)]; h.save(f"thing/moth-{k}")
def bag():
    h = Hide(-.6, -.8, .6, .6, px=130); h.cut(blob((0, -.48), (.16, -.36), (.42, -.05), (.44, .3), (.2, .48), (-.2, .48), (-.44, .3), (-.42, -.05), (-.16, -.36))); h.cut(poly((-.17, -.44), (-.24, -.68), (0, -.58), (.24, -.68), (.17, -.44))); h.pane(blob((-.14, -.4), (.14, -.4), (.14, -.32), (-.14, -.32)), RED, .015); h.pane(oval(0, .1, .24), ORANGE).cut(star(0, .1, .16, 5)); h.save("thing/bag")
def lamp():
    h = Hide(-.75, -.8, .75, .55, px=140); h.cut(blob((-.62, -.05), (-.3, .3), (.25, .3), (.62, -.12, 0), (.3, -.02), (-.2, -.12))).cut(poly((-.25, .25), (.2, .25), (.32, .45), (-.37, .45))).cut(ring(-.58, .0, .17, .06)); h.pane(blob((-.38, .02), (-.2, .2), (.15, .2), (.32, .06), (-.1, .0)), AMBER, .02); h.pane(blob((.6, -.18), (.72, -.42), (.58, -.76, 0), (.46, -.42)), "#ffe27a", .03); h.save("thing/lamp")
def furniture():
    h = Hide(-1.6, -.1, 1.6, 1.6); h.cut(blob((-1.5, .0, 0), (1.5, .0, 0), (1.35, .16), (.5, .3), (.16, .7), (.14, 1.6, 0), (-.14, 1.6, 0), (-.16, .7), (-.5, .3), (-1.35, .16))); [h.pane(poly((x - .12, .09), (x, .03), (x + .12, .09), (x, .15)), AMBER, .01) for x in (-1.0, -.5, 0, .5, 1.0)]; h.dots([(0, .35), (0, .5), (0, .65)], .035); h.save("thing/perch")
    h = Hide(-.35, -.5, .35, 1.6, px=130); h.cut(poly((-.2, .0), (.2, .0), (.2, 1.4), (-.2, 1.4))).pane(poly((-.14, .06), (.14, .06), (.14, 1.35), (-.14, 1.35)), CREAM, .02).pane(blob((0, -.02), (.1, -.18), (0, -.46, 0), (-.1, -.18)), "#ffd34a", .025); h.save("thing/candle", ghost=0)
    h = Hide(-.5, -.15, .85, 1.5, px=130); h.cut(blob((-.02, -.08), (.12, .0), (.2, .5), (.42, .5), (.66, .6), (.78, .85), (.62, 1.45, 0), (.02, 1.45, 0), (-.18, 1.05), (-.42, .72), (-.32, .6), (-.1, .72), (-.14, .05))); [h.line(blob((x, .62), (x + .02, .86), close=False), .025, AMBER) for x in (.2, .4, .58)]; h.pane(poly((.0, 1.28), (.66, 1.28), (.63, 1.4), (.0, 1.4)), RED, .02); h.save("thing/hand", ghost=0)
    h = Hide(0, 0, 3.0, 1.0, px=100); f = blob((0, 0, 0), (3.0, 0, 0), (3.0, .5, 0), (2.62, .78), (2.25, .55, 0), (1.87, .78), (1.5, .55, 0), (1.12, .78), (.75, .55, 0), (.38, .78), (0, .5, 0)); h.cut(f); [h.pane(blob((x - .22, .12), (x + .22, .12), (x + .16, .48), (x, .58), (x - .16, .48)), c, .04) for x, c in ((.38, RED), (1.12, "#a02038"), (1.87, RED), (2.62, "#a02038"))]; [h.pane(oval(x, .62, .05), AMBER, 0) for x in (.75, 1.5, 2.25)]; h.save("frame/valance", ghost=0)
    h = Hide(0, 0, 2.4, 9.6, px=70); h.cut(blob((0, 0, 0), (2.2, 0, 0), (2.1, 2.5), (1.4, 5.2), (.95, 6.0, 0), (1.5, 6.6), (1.75, 9.6, 0), (0, 9.6, 0)))
    for i in range(4): x = .25 + i * .5; h.pane(blob((x - .14, .1, 0), (x + .16, .1, 0), (x * .92 + .1, 3), (x * .42 + .12, 5.7, 0), (x * .42 + .0, 5.7, 0), (x * .92 - .12, 3)), "#a5202f" if i % 2 else "#c8322f", .05); h.pane(blob((x * .42 + .0, 6.3, 0), (x * .42 + .14, 6.3, 0), (x * .72 + .14, 9.5, 0), (x * .72 - .1, 9.5, 0)), "#a5202f" if i % 2 else "#c8322f", .05)
    h.pane(blob((0, 5.85), (.95, 5.85), (1.0, 6.0), (.95, 6.15), (0, 6.15)), AMBER, .04); h.save("frame/curtain", ghost=0)
    h = Hide(0, 0, 3.0, .5, px=90); h.cut(poly((0, .06), (3, .06), (3, .5), (0, .5))); [h.pane(poly((x - .3, .3), (x, .16), (x + .3, .3), (x, .44)), ORANGE, .02) for x in (.375, 1.125, 1.875, 2.625)]; h.dots([(x, .3) for x in (.75, 1.5, 2.25, 2.98)], .04); h.save("frame/floor", ghost=0)
    h = Hide(-.3, -.3, .3, .3, px=100); h.pane(poly((-.2, -.04), (.04, -.2), (.22, .06), (-.06, .2)), CREAM, 0); h.save("thing/scrap", ghost=0, fringe=0)

THINGS = [spark, firefly, pins, boards, thorns, jelly, fan, doors, moth, bag, lamp, furniture, parasol, window]
BOSSES = [magpie, stoat, angler, jackal, cuckoo, snuffer]
if __name__ == "__main__":
    (OUT / "thing").mkdir(parents=True, exist_ok=True); want = sys.argv[1:]
    for i, f in enumerate(BOSSES):
        if not want or f.__name__ in want: boss(f, i)
    for f in THINGS:
        if not want or f.__name__ in want: f()
