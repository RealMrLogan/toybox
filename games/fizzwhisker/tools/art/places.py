"""Draws the six lairs: a wall that goes round and round, a floor, a ceiling, and three big things that stand in front of the wall."""
import sys
from ink import *

WU = 100  # pixels to a unit for walls, which are further away and need fewer
W, HIGH = 18, 8.3
INKS = {  # wall, its darker and lighter tone, what the props are made of, floor, trim
    "works": ("#3C86A8", "#2C6A8C", "#57A3C0", "#255B7C", "#F2C14E", "#C8553D"), "kitchen": ("#D08A56", "#B87043", "#E2A56F", "#9A5636", "#F4E3C1", "#B23A48"), "laundry": ("#8373BE", "#6B5CA6", "#9C8DD2", "#54478C", "#C9E4F2", "#E0709C"),
    "garden": ("#4E9A78", "#3C8264", "#6BB38F", "#2C6650", "#C99B5F", "#E8895A"), "press": ("#97528A", "#7D3F73", "#B06BA2", "#612E5C", "#E9DDCB", "#2FA7C4"), "moon": ("#33407F", "#273269", "#4353A0", "#1F2858", "#C9C4DE", "#F2C14E"),
}
class Wall(Page):
    def __init__(self, name): self.wall, self.deep, self.pale, self.prop, self.floor, self.trim = INKS[name]; super().__init__(W, HIGH, 0, 0, WU, back=self.wall)
    def flat(self, p, c, line=.035, dots=None, shade=0):
        self.fill(p, c)
        if shade: self.fill(cut(p, moved(p, shade, -shade * .6)), mix(c, self.deep, .6))
        if dots: self.dots(p, mix(c, self.deep, .55), step=.16, fade=dots)
        if line: self.line(p, mix(self.deep, INK, .45), line)
    def round(self, f):
        """Drawn once more where it goes over the edge, so that the wall has no seam."""
        for dx in (-W, 0, W): self.c.save(); self.c.translate(dx, 0); f(); self.c.restore()
def seg(x0, y0, x1, y1): p = skia.Path(); p.moveTo(x0, y0); p.lineTo(x1, y1); return p
def at(x, y, w, h, r=.05): return box(x + w / 2, y + h / 2, w, h, r)

def works(g):
    g.dots(at(0, 0, W, 4), g.deep, step=.24, fade=(0, 0, 0, 3.6)); [g.line(seg(0, y, W, y), g.deep, .03) for y in (5.6, 7.0)]; [g.line(seg(x + (.6 if k else 0), 5.6 + k * 1.4, x + (.6 if k else 0), 7.0 + k * 1.4), g.deep, .03) for k in (0, 1) for x in np.arange(0, W, 1.2).tolist()]
    for x in (1.2, 7.2, 13.2):  # windows on a row of bottles
        f = at(x, 1.1, 3.6, 3.2, .3); g.flat(f, "#9FD6E6", .07); g.c.save(); g.c.clipPath(f, True); g.fill(at(x, 3.5, 4, .2, 0), g.deep)
        for i in range(4): bx = x + .35 + i * .82; b = curve([(bx, 3.5), (bx, 2.5), (bx + .16, 2.2), (bx + .17, 1.75), (bx + .37, 1.75), (bx + .38, 2.2), (bx + .54, 2.5), (bx + .54, 3.5)], tight=.3); g.flat(b, ("#7FC4A8", "#D88A6A", "#8FB4E0", "#D9B56A")[i], .035); g.fill(at(bx + .1, 2.7, .1, .6), WHITE, .5)
        g.fill(poly((x + 2.2, 1), (x + 2.7, 1), (x + 1.1, 4.4), (x + .6, 4.4)), WHITE, .22); g.c.restore(); g.line(f, mix(g.deep, INK, .45), .07)
    for y, x0 in ((.45, 0), (4.85, 0)): g.flat(at(-1, y, W + 2, .34, 0), g.pale, .04); g.fill(at(-1, y + .2, W + 2, .12, 0), g.deep); [g.flat(at(x, y - .08, .26, .5), g.pale, .035) for x in (.4, 5.6, 11.5, 17.2)]
    for x in (6.0, 12.1): g.flat(at(x, .5, .34, 4.6, 0), g.pale, .04); g.flat(oval(x + .17, 2.7, .42), "#F2E9D0", .05); g.line(seg(x + .17, 2.7, x + .38, 2.5), "#C8553D", .06)
def kitchen(g):
    for i in range(int(W / .75)):
        for j in range(4): g.fill(at(i * .75, 5.3 + j * .75, .75, .75, 0), g.pale if (i + j) % 2 else g.deep, .7)
    g.flat(at(-1, 5.08, W + 2, .26, 0), "#8E4F33", .04); g.dots(at(0, 0, W, 3), g.deep, step=.24, fade=(0, 0, 0, 2.6))
    for x in (.8, 9.8):  # shelves of plates, and a stack of pancakes
        g.flat(at(x, 3.6, 7.2, .22), "#8E4F33", .04); [g.flat(oval(x + .9 + k * 1.25, 2.95, .58), ("#F0DDBB", "#C7DDE0")[k % 2], .04) or g.line(oval(x + .9 + k * 1.25, 2.95, .36), g.deep, .03) for k in range(3)]
        for k in range(6): g.flat(at(x + 4.6 + .06 * (k % 2), 3.36 - k * .24, 1.9, .26, .13), "#E9BC74" if k % 2 else "#DDA65A", .035)
        g.flat(at(x + 5.3, 1.95, .5, .24, .05), "#F6E08A", .035)
        g.flat(at(x, .75, 7.2, .14), "#7D452E", .03)
        for k in range(5): px = x + .7 + k * 1.4; g.line(seg(px, .85, px, 1.15), "#7D452E", .07); (g.flat(oval(px, 1.55, .42), "#A9684A", .04), g.line(oval(px, 1.55, .28), g.deep, .03)) if k % 2 else g.flat(curve([(px - .10, 1.1), (px + .10, 1.1), (px + .22, 1.9), (px - .22, 1.9)], tight=.3), "#C98F6A", .04)
def laundry(g):
    for x in np.arange(0, W, 1.5).tolist(): g.fill(at(x, 0, .75, HIGH, 0), g.deep, .28)
    g.dots(at(0, 5, W, 3.4), g.deep, step=.24, fade=(0, 8.4, 0, 5))
    for y, x0 in ((.7, 0), (3.9, 1.5)):
        g.line(curve([(k * 3 + x0 - 3, y + (.16 if k % 2 else 0)) for k in range(9)], False), mix(g.deep, INK, .45), .05)
        for k in range(6):
            x = x0 + k * 3 + .5; c = ("#E9E4F4", "#F0A8C0", "#A9D6E8", "#F3D58A", "#B8DDB4", "#E9E4F4")[(k + int(y)) % 6]
            def shirt(x=x, y=y, c=c): p = poly((x, y + .2), (x + .55, y + .06), (x + 1.35, y + .06), (x + 1.9, y + .2), (x + 2.2, y + .95), (x + 1.8, y + 1.15), (x + 1.6, y + .8), (x + 1.6, y + 2.3), (x + .3, y + 2.3), (x + .3, y + .8), (x + .1, y + 1.15), (x - .3, y + .95)); g.flat(p, mix(c, g.wall, .35), .04, dots=(x, y + 2.3, x + .6, y + .9)); g.line(curve([(x + .6, y + .08), (x + .95, y + .3), (x + 1.3, y + .08)], False), mix(g.deep, INK, .45), .035); [g.flat(at(x + s, y - .06, .09, .26, .02), "#E8C27A", .02) for s in (.3, 1.5)]
            g.round(shirt)
def garden(g):
    g.fill(at(0, 0, W, 5.6, 0), "#A9DCC6"); g.dots(at(0, 0, W, 5.6), "#8CCBB0", step=.24, fade=(0, 5.6, 0, 1.5))
    for x in (1.0, 6.9, 13.4): g.fill(both(oval(x + 1, 5.6, 2.1, 1.7), oval(x + 3.2, 5.8, 1.9, 1.2)), "#7DBE9C")
    for x in np.arange(0, W, 3).tolist(): g.line(seg(x, 0, x, 5.6), g.deep, .14); g.line(curve([(x, 2.2), (x + 1.5, .8), (x + 3, 2.2)], False), g.deep, .10); g.fill(poly((x + 1.7, 2.6), (x + 2.2, 2.6), (x + 1.3, 5.2), (x + .8, 5.2)), WHITE, .22)
    g.line(seg(0, 3.4, W, 3.4), g.deep, .10); g.flat(at(-1, 5.5, W + 2, 3, 0), g.wall, .07); [g.line(seg(x, 5.6, x, 8.4), g.deep, .04) for x in np.arange(0, W, 1).tolist()]
    for k, x in enumerate((1.6, 5.0, 8.3, 11.6, 14.9)):  # pressed flowers in frames
        g.flat(at(x, 5.95, 1.7, 1.9, .08), "#EADFC0", .06, dots=(x, 7.8, x + 1, 6.4)); c = ("#D9776A", "#D8B24E", "#A886C9", "#7FB0D8", "#E39A5A")[k]; g.line(curve([(x + .85, 7.6), (x + .8, 7.1), (x + .85, 6.7)], False), "#5E8F56", .06); g.fill(oval(x + .62, 7.2, .2, .09, 30), "#5E8F56"); [g.flat(oval(x + .85 + .24 * math.cos(a), 6.6 + .24 * math.sin(a), .15), c, .025) for a in np.arange(0, 6.2, 1.257).tolist()]; g.flat(oval(x + .85, 6.6, .11), "#F2DB8A", .025)
def press(g):
    for i in range(24):
        for j in range(11): x, y = i * .75 + (.375 if j % 2 else 0), j * .75 + .3; g.fill(oval(x, y, .05 + .16 * abs(math.sin(i * math.pi / 12)) * (1 - j / 14)), g.deep, .55)
    sheets = ((.7, "#EFE6D6"), (4.3, "#8FC9D9"), (7.9, "#EFE6D6"), (11.5, "#E8CF7E"), (15.1, "#EFE6D6"))
    g.line(seg(0, 1.0, W, 1.0), mix(g.deep, INK, .45), .05)
    for k, (x, c) in enumerate(sheets):  # wet pages, hung up to dry
        p = turned(at(x, 1.05, 2.4, 3.3, .02), (-2, 1.5, 2, -1.5, 1)[k], x + 1.2, 1); g.flat(p, mix(c, g.wall, .18), .05); d = mix(g.deep, INK, .3); [g.flat(at(x + s, .9, .12, .32, .02), "#E8C27A", .02) for s in (.4, 1.9)]
        if k % 2: g.dots(at(x + .25, 1.45, 1.9, 1.9, 0), mix(c, g.deep, .6), step=.22, fade=(x, 3.4, x + 1.6, 1.4)); g.line(at(x + .25, 1.45, 1.9, 1.9, 0), d, .04); g.fill(star(x + 1.2, 2.4, .62, 9, .6), WHITE, .8)
        else: g.fill(at(x + .3, 1.4, 1.8, .4, 0), d, .8); g.flat(at(x + .3, 2.0, .85, .9, 0), "#C9BFD0", .03)
        for y in ((3.65, 3.9) if k % 2 else (2.05, 2.3, 2.55, 2.8)): g.fill(at(x + (.3 if k % 2 else 1.3), y, 1.8 if k % 2 else .8, .09, 0), d, .5)
        if k % 2 == 0: [g.fill(at(x + .3, y, 1.8, .09, 0), d, .5) for y in (3.1, 3.35, 3.6, 3.85)]
    g.flat(at(-1, 5.5, W + 2, .2, 0), g.pale, .04); g.flat(at(-1, 5.7, W + 2, 3, 0), g.deep, 0)
    for k, x in enumerate((1.0, 4.6, 8.2, 11.8, 15.2)): c = ("#3FB4D0", "#D9569A", "#E8C54A", "#4A3F6B", "#EFE6D6")[k]; g.flat(at(x, 6.2, 1.5, 2.2, .1), mix(c, g.deep, .15), .05, shade=.18); g.flat(oval(x + .75, 6.2, .75, .2), mix(c, WHITE, .25), .05)
def moon(g):
    r = np.random.default_rng(4); g.dots(at(0, 0, W, 5), g.deep, step=.26, fade=(0, 0, 0, 4.6))
    for _ in range(70): x, y = r.uniform(.2, W - .2), r.uniform(.2, 5.6); g.fill(star(x, y, float(r.choice([.05, .07, .13])), 4, .35), "#F6EFC8", .85)
    f = oval(4.2, 2.6, 1.5); g.flat(f, "#5FB0D0", .06); g.c.save(); g.c.clipPath(f, True); [g.fill(curve(q), "#7CC48A") for q in ([(3.0, 2.0), (3.8, 1.5), (4.5, 2.0), (4.2, 2.6), (3.5, 2.8)], [(4.4, 3.0), (5.2, 2.6), (5.6, 3.2), (4.9, 3.8)])]; g.c.restore(); g.line(f, mix(g.deep, INK, .45), .06); g.line(seg(4.2, 0, 4.2, 1.1), "#C9C4DE", .035)  # the Earth hangs from a string
    f = oval(13.4, 2.2, 1.0); g.flat(f, "#D9A25F", .05, dots=(12.6, 3.1, 13.8, 1.6)); g.line(oval(13.4, 2.25, 1.75, .36, -14), "#E8CF9A", .12); g.line(seg(13.4, 0, 13.4, 1.2), "#C9C4DE", .035)
    for x, h in ((-.5, 1.5), (3.4, 1.0), (6.8, 1.9), (10.8, 1.2), (14.6, 1.6)):
        def hill(x=x, h=h): g.flat(curve([(x, 8.6), (x + .3, 7.2 - h * .4), (x + 1.6, 6.8 - h), (x + 3.2, 7.0 - h * .7), (x + 4.4, 8.6)]), g.pale, .05, dots=(x, 8.2, x + 1.2, 6.2)); g.flat(oval(x + 1.9, 7.5 - h * .5, .5, .2), g.deep, .03)
        g.round(hill)
WALLS = dict(works=works, kitchen=kitchen, laundry=laundry, garden=garden, press=press, moon=moon)

# ---- Props, with their foot on the floor or hanging from the ceiling. Each is 4 units wide, and as high as it needs to be.

class Prop(Page):
    def __init__(self, name): self.tones = INKS[name]; self.base, self.trim, self.edge_ = INKS[name][3], INKS[name][5], mix(INKS[name][3], INK, .6); super().__init__(4, 8.3, 2, 8.25, WU); self.c.scale(.95, .95)
    def b(self, p, c=None, shade=.14, line=.055): self.fill(p, c or self.base); c = c or self.base; d = mix(c, INK, .3); self.dots(cut(p, moved(p, shade * 2.4, -shade * 2)), d, step=.13); self.fill(cut(p, moved(p, shade, -shade * .7)), d); self.fill(cut(p, moved(p, -shade * .4, shade * .4)), light(c, .22)); self.line(p, self.edge_, line)
def tank(g): g.b(at(-1.4, -4.4, 2.8, 3.8, .9)); g.b(at(-1.7, -.6, .5, .6, .05)); g.b(at(1.2, -.6, .5, .6, .05)); f = oval(0, -2.7, .8); g.fill(f, "#7FD0E0"); g.c.save(); g.c.clipPath(f, True); g.fill(at(-1, -2.7, 2, 2, 0), g.trim); [g.fill(oval(x, y, r), WHITE, .6) for x, y, r in ((-.3, -2.4, .09), (.2, -2.2, .13), (.35, -2.75, .07))]; g.c.restore(); g.line(f, g.edge_, .09); g.b(at(-.2, -5.6, .4, 1.3, .05))
def crates(g):
    for x, y in ((-1.7, -1.5), (.1, -1.5), (-.85, -3.0)):
        g.b(at(x, y, 1.6, 1.5, .06), g.trim); [g.fill(at(x + .15 + i * .46, y + .2, .3, .5, .1), light(g.tones[0], .5)) for i in range(3)]; g.line(seg(x, y + .85, x + 1.6, y + .85), g.edge_, .05)
def valves(g): g.b(at(-.35, -9, .7, 9, 0)); g.b(at(-1.9, -2.6, 3.8, .6, 0)); [g.b(at(x, -2.75, .3, .9)) for x in (-1.3, .95)]; g.line(oval(0, -4.0, .62), g.edge_, .22); g.line(oval(0, -4.0, .62), g.trim, .12); [g.line(seg(0, -4.0, .6 * math.cos(a), -4.0 + .6 * math.sin(a)), g.trim, .10) for a in (0, 1.05, 2.09, 3.14, 4.19, 5.24)]
def stove(g): g.b(at(-1.7, -2.6, 3.4, 2.6, .1)); g.b(at(-1.25, -1.8, 2.5, 1.3, .1), "#F0A24A"); g.line(seg(-1.1, -2.2, 1.1, -2.2), light(g.base, .5), .09); g.b(at(-1.3, -3.2, 2.6, .5, .15), "#5A5478"); g.b(at(1.2, -3.1, .8, .2, .1), g.trim); g.b(oval(0, -3.75, 1.0, .22), "#E9BC74")
def hood(g): g.b(poly((-.6, -9), (.6, -9), (.6, -5.6), (1.8, -4.5), (-1.8, -4.5), (-.6, -5.6)), g.trim); g.b(at(-1.9, -4.6, 3.8, .35))
def mixer(g): g.b(at(-1.3, -.5, 2.6, .5, .15)); g.b(at(.6, -3.6, .7, 3.2, .2)); g.b(at(-1.4, -4.2, 2.8, 1.1, .5), g.trim); g.line(seg(-.7, -3.1, -.7, -2.0), g.edge_, .1); g.b(curve([(-1.5, -2.3), (.2, -2.3), (0, -.9), (-.3, -.55), (-1.1, -.55), (-1.3, -.9)], tight=.4), light(g.base, .35))
def washer(g):
    g.b(at(-1.5, -3.4, 3, 3.4, .2)); f = oval(0, -1.5, 1.0); g.b(f, "#A9D6E8"); g.c.save(); g.c.clipPath(f, True); g.fill(curve([(-1.2, -1.4), (-.4, -1.7), (.3, -1.2), (1.2, -1.6), (1.2, 0), (-1.2, 0)]), g.trim); [g.fill(oval(x, y, r), WHITE, .8) for x, y, r in ((-.4, -1.8, .14), (.1, -2.0, .1), (.4, -1.6, .17))]; g.c.restore(); g.line(f, g.edge_, .12); [g.b(oval(x, -3.0, .16), g.trim, .04) for x in (.6, 1.1)]; g.fill(at(-1.2, -3.15, 1.1, .3), light(g.base, .4))
def board(g): [g.line(seg(a, -2.6, -a, 0), g.edge_, .22) or g.line(seg(a, -2.6, -a, 0), light(g.base, .4), .10) for a in (-1.0, 1.0)]; g.b(curve([(-1.9, -2.75), (1.4, -2.9), (1.9, -2.7), (1.4, -2.5), (-1.9, -2.5)], tight=.3), g.trim); g.b(curve([(-.7, -2.9), (-.5, -3.4), (.3, -3.6), (.5, -2.9)], tight=.4), light(g.base, .3)); g.line(curve([(-.3, -3.5), (-.1, -3.95), (.3, -3.65)], False), g.edge_, .16)
def soap(g): g.b(at(-1.2, -3.6, 2.4, 3.6, .08), g.trim); g.fill(star(0, -1.9, 1.0, 12, .8), WHITE, .9); g.text("FLAT!", 0, -1.9, .62, g.trim, 0, turn=-8); g.b(at(-1.2, -3.9, 2.4, .5, .05), light(g.base, .4)); [g.fill(oval(x, y, r), WHITE, .7) for x, y, r in ((-.9, -4.3, .2), (-.3, -4.7, .28), (.6, -4.4, .18), (.2, -5.3, .14))]
def cactus(g): g.b(poly((-.9, -1.2), (.9, -1.2), (.65, 0), (-.65, 0)), g.trim); g.b(limb([(-.4, -2.4), (-1.3, -2.6), (-1.3, -3.6)], .55, .55)); g.b(limb([(.4, -2.0), (1.3, -2.2), (1.3, -3.0)], .5, .5)); g.b(limb([(0, -1.2), (0, -4.6)], 1.2, 1.1)); [g.line(seg(x, -4.4, x, -1.5), light(g.base, .25), .05) for x in (-.25, .1, .4)]; g.b(oval(0, -5.2, .35), "#E8895A", .06)
def bookpress(g): g.b(at(-1.7, -.6, 3.4, .6)); [g.b(at(x, -5.2, .4, 4.7, .05)) for x in (-1.6, 1.2)]; g.b(at(-1.8, -5.5, 3.6, .6)); g.line(seg(0, -5.6, 0, -3.0), g.edge_, .34); g.line(seg(0, -5.6, 0, -3.0), light(g.base, .5), .20); g.b(at(-1.1, -3.2, 2.2, .4), g.trim); [g.b(at(-.95 + i * .06, -2.75 + i * .55, 1.9, .5, .05), c, .06) for i, c in enumerate(("#D9776A", "#D8B24E", "#7FB0D8", "#A886C9"))]
def fern(g): g.b(poly((-1.0, -1.5), (1.0, -1.5), (.75, 0), (-.75, 0)), "#C99B5F"); [g.b(curve([(0, -1.4), (math.cos(a) * r * .5 - .3 * math.sin(a), -1.4 - math.sin(a) * r * .62), (math.cos(a) * r, -1.4 - math.sin(a) * r), (math.cos(a) * r * .5 + .3 * math.sin(a), -1.4 - math.sin(a) * r * .38)]), light(g.base, k), .06) for a, r, k in ((2.8, 1.9, 0), (.34, 1.9, 0), (2.35, 2.5, .12), (.8, 2.5, .12), (1.9, 3.1, .05), (1.25, 3.1, .05), (1.57, 3.5, .18))]
def paper(g): [(g.b(oval(x, y, .95), "#E9DDCB"), g.b(oval(x, y, .3), g.base), g.line(oval(x, y, .6), mix("#E9DDCB", g.base, .4), .035)) for x, y in ((-1.0, -.97), (.98, -.97), (0, -2.62))]
def machine(g): g.b(at(-1.8, -4.0, 3.6, 4.0, .12)); [g.b(oval(x, y, r), c) for x, y, r, c in ((-.8, -3.0, .6, g.trim), (.6, -2.7, .75, light(g.base, .3)), (-.5, -1.4, .75, light(g.base, .3)), (.9, -1.1, .5, g.trim))]; g.line(curve([(-1.8, -3.6), (-.7, -3.65), (0, -2.6), (1.3, -2.9), (.4, -1.8), (.4, -.9), (1.8, -.5)], False), "#EFE6D6", .10); g.b(at(-1.5, -4.6, .5, .7, .05), g.trim); g.b(at(-.7, -4.6, .5, .7, .05), "#E8C54A")
def letters(g): [(g.b(at(x, y, 1.5, 1.5, .1), c), g.text(s, x + .75, y + .75, 1.0, g.edge_, 0)) for x, y, c, s in ((-1.7, -1.5, g.trim, "A"), (.1, -1.5, "#E8C54A", "Z"), (-.8, -3.0, "#D9569A", "K"))]
def rocket(g): g.b(poly((-.6, -1.6), (-1.5, -.2), (-.5, -.5)), g.trim); g.b(poly((.6, -1.6), (1.5, -.2), (.5, -.5)), g.trim); g.b(curve([(-.7, -.5), (-.85, -2.6), (-.5, -4.2), (0, -5.0), (.5, -4.2), (.85, -2.6), (.7, -.5)]), "#D6D0EA"); g.b(oval(0, -3.1, .42), "#7FD0E0"); g.b(at(-.8, -1.7, 1.6, .35, .02), g.trim); g.line(seg(0, -9, 0, -5.0), "#C9C4DE", .04)
def flag(g): g.line(seg(-.6, 0, -.6, -4.4), g.edge_, .18); g.line(seg(-.6, 0, -.6, -4.4), "#C9C4DE", .09); g.b(at(-.55, -4.4, 2.3, 1.5, .03), g.trim); g.text("FLAT", .6, -3.65, .72, g.edge_, 0); g.b(curve([(-1.8, 0), (-1.2, -.6), (-.2, -.7), (.9, -.4), (1.3, 0)]), light(g.base, .25))
def dome(g): f = curve([(-1.8, -.2), (-1.7, -1.6), (-.9, -2.7), (.9, -2.7), (1.7, -1.6), (1.8, -.2)]); g.fill(f, "#7FD0E0", .4); g.line(f, g.edge_, .07); g.b(at(-1.9, -.4, 3.8, .4)); g.b(limb([(-.6, -.4), (-.6, -1.5)], .2, .2), "#6BB38F", .05); g.b(oval(-.6, -1.7, .5), "#6BB38F"); g.b(at(.3, -1.2, .9, .8), g.trim); g.line(curve([(-1.3, -1.5), (-.9, -2.2), (-.4, -2.45)], False), WHITE, .1)
PROPS = dict(works=(tank, crates, valves), kitchen=(stove, hood, mixer), laundry=(washer, board, soap), garden=(cactus, bookpress, fern), press=(paper, machine, letters), moon=(rocket, flag, dome))

# ---- Floors and ceilings: 6 units, over and over

def floor(name):
    wall, deep, pale, prop, c, trim = INKS[name]; g = Page(6, 1.4, 0, 0, U, back=dark(c, .5)); g.dots(at(0, .3, 6, 1.2, 0), dark(c, .68), step=.15, fade=(0, 1.4, 0, .2))
    g.fill(at(-1, 0, 8, .36, 0), c); g.fill(at(-1, .05, 8, .07, 0), light(c, .5)); g.fill(at(-1, .28, 8, .08, 0), dark(c, .3))
    if name in ("works", "press"): [g.fill(poly((x, .14), (x + .35, .14), (x + .2, .28), (x - .15, .28)), dark(c, .55)) for x in np.arange(0, 6, .75).tolist()]
    elif name == "moon": [g.fill(oval(x, .2, .3, .06), dark(c, .35)) for x in (.8, 2.9, 4.8)]
    else: [g.line(seg(x, .1, x, .3), dark(c, .4), .03) for x in np.arange(0, 6, .75).tolist()]
    [g.fill(oval(x, .85, .10), dark(c, .68)) or g.line(seg(x - .06, .85, x + .06, .85), dark(c, .4), .025) for x in (.75, 2.25, 3.75, 5.25)]; g.line(seg(-1, 0, 7, 0), INK, .11); g.line(seg(-1, .37, 7, .37), INK, .05); return g
def ceiling(name):
    wall, deep, pale, prop, c, trim = INKS[name]; k = mix(prop, INK, .35); g = Page(6, 1.0, 0, 0, U, back=k); g.dots(at(0, 0, 6, .8, 0), mix(prop, INK, .6), step=.15, fade=(0, 0, 0, .9)); g.fill(at(-1, .74, 8, .22, 0), trim); g.fill(at(-1, .74, 8, .06, 0), light(trim, .4))
    [g.fill(oval(x, .86, .05), INK) for x in np.arange(.375, 6, .75).tolist()]; [g.line(at(x, .12, 1.7, .42, .06), mix(prop, INK, .6), .04) for x in (.65, 3.65)]; g.line(seg(-1, .97, 7, .97), INK, .10); g.line(seg(-1, .72, 7, .72), INK, .045); return g

def wall(name): g = Wall(name); WALLS[name](g); return shrink(g.image()).convert("RGB")
def prop(name, k):
    """Washed out a little, so that nobody takes it for a trap."""
    g = Prop(name); PROPS[name][k](g); a = np.asarray(shrink(g.image())).copy(); a[..., :3] = (a[..., :3] * .66 + np.array(rgb(INKS[name][0])) * .34).round(); top = int(np.argmax(a[..., 3].any(1))); return Image.fromarray(a[top:], "RGBA")
def scene(name):
    """All of it together, to look at."""
    k = .8; s = Image.new("RGB", (1600, 1000)); w = wall(name); s.paste(w, (0, 80)); s.paste(w, (1800, 80))
    for i in range(3): p = prop(name, i); s.paste(p, (90 + i * 520, 890 - p.height), p)
    f, c = (shrink(x.image()).resize((600, round(h * 100))) for x, h in ((floor(name), 1.4), (ceiling(name), 1.0)))
    for x in range(0, 1600, 600): s.paste(f, (x, 890)); s.paste(c, (x, -20))
    return s
def make(what, name, k=0): return keep(shrink(floor(name).image()).convert("RGB") if what == "floor" else shrink(ceiling(name).image()).convert("RGB") if what == "ceiling" else wall(name) if what == "wall" else prop(name, k), f"place/{name}-{what}{k if what == 'prop' else ''}", 88)

if __name__ == "__main__":
    if sys.argv[1:2] == ["look"]:
        s = [i.resize((800, 500), Image.LANCZOS) for i in many([(scene, (n,)) for n in sys.argv[2:] or WALLS])]; sheet(s, 2).save("/tmp/places.png")
    else: many([(make, (w, n)) for n in WALLS for w in ("wall", "floor", "ceiling")] + [(make, ("prop", n, k)) for n in WALLS for k in range(3)])
