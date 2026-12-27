"""Draws Captain Fizzwhisker in every suit and pose."""
import sys
from dataclasses import dataclass, field
from ink import *

@dataclass
class Suit:
    fur: str = "#F08A34"; patch: str = "#7A3E22"; face: str = CREAM
    body: str = RED; trim: str = YELLOW; cape: str | None = TEAL; boots: str = YELLOW; mask: str | None = INK; hat: str | None = None; mark: str = "drop"

@dataclass
class Pose:
    lean: float = 0; legs: tuple = ((.05, .62), (-.25, .6)); knees: tuple = ((.12, .5), (-.12, .5)); arm: tuple = ((.3, .22), (.55, .12)); back: tuple = ((-.05, .3), (.1, .45))
    cape: float = 0; eyes: str = "open"; mouth: str = "grin"; ears: float = 0

POSES = {
    "fly0": Pose(lean=14, legs=((-.10, .66), (-.40, .60)), knees=((.08, .50), (-.16, .46)), arm=((.44, .24), (.76, .14)), back=((-.02, .34), (.02, .46)), cape=.2, mouth="yay"),
    "fly1": Pose(lean=14, legs=((-.14, .68), (-.36, .64)), knees=((.06, .52), (-.14, .48)), arm=((.44, .25), (.77, .16)), back=((-.02, .34), (.0, .47)), cape=.75, mouth="yay"),
    "fall0": Pose(lean=2, legs=((.20, .60), (-.26, .56)), knees=((.20, .44), (-.10, .44)), arm=((.46, .16), (.70, .10)), back=((-.30, .10), (-.44, -.10)), cape=1.2, mouth="oh", ears=18),
    "run0": Pose(lean=8, legs=((.34, .60), (-.38, .52)), knees=((.26, .42), (-.12, .52)), arm=((.18, .34), (.42, .24)), back=((.30, .22), (.46, .06)), cape=.1),
    "run1": Pose(lean=8, legs=((.14, .70), (-.34, .40)), knees=((.20, .48), (-.02, .56)), arm=((.24, .32), (.46, .20)), back=((.16, .32), (.30, .22)), cape=.5),
    "run2": Pose(lean=8, legs=((-.10, .70), (.04, .46)), knees=((.06, .52), (.22, .42)), arm=((.30, .28), (.52, .12)), back=((.02, .36), (.12, .34)), cape=.9),
    "run3": Pose(lean=8, legs=((-.38, .52), (.34, .60)), knees=((-.12, .52), (.26, .42)), arm=((.36, .20), (.54, .02)), back=((-.10, .34), (-.06, .46)), cape=.4),
    "run4": Pose(lean=8, legs=((-.34, .40), (.14, .70)), knees=((-.02, .56), (.20, .48)), arm=((.30, .28), (.52, .12)), back=((.02, .36), (.12, .34)), cape=.8),
    "run5": Pose(lean=8, legs=((.04, .46), (-.10, .70)), knees=((.22, .42), (.06, .52)), arm=((.24, .32), (.46, .20)), back=((.16, .32), (.30, .22)), cape=.2),
    "sit": Pose(lean=0, legs=((.46, .52), (.40, .54)), knees=((.30, .36), (.24, .38)), arm=((.34, .24), (.60, .20)), back=((.30, .26), (.54, .26)), cape=.6),
    "ouch": Pose(lean=-24, legs=((.42, .52), (-.02, .66)), knees=((.24, .40), (.0, .50)), arm=((.46, .14), (.76, .02)), back=((-.32, .04), (-.46, -.20)), cape=1.3, eyes="dizzy", mouth="ow", ears=30),
    "cheer": Pose(lean=-2, legs=((.16, .70), (-.22, .70)), knees=((.12, .52), (-.14, .52)), arm=((.50, .06), (.78, -.22)), back=((-.30, .16), (-.22, .34)), cape=.4, eyes="happy", mouth="yay"),
}

def bottle(pg, x, y, turn, drink, cap):
    """A glass bottle, upside down, with the drink in it."""
    c = pg.c; c.save(); c.translate(x, y); c.rotate(turn)
    glass = curve([(-.13, -.34), (0, -.38), (.13, -.34), (.145, -.05), (.13, .10), (.06, .22), (.055, .32), (-.055, .32), (-.06, .22), (-.13, .10), (-.145, -.05)], tight=.9)
    pg.part(glass, drink, shade=.07, dots=False); c.save(); c.clipPath(glass, True); pg.fill(box(0, -.33, .4, .12, 0), light(drink, .75)); pg.fill(box(.065, -.08, .035, .36, .017), WHITE, .85)
    for bx, by, r in ((-.05, .0, .02), (-.02, -.12, .026), (-.07, -.2, .018), (.0, .1, .016)): pg.fill(oval(bx, by, r), light(drink, .7))
    c.restore(); pg.edge(glass, .04, .6); pg.part(box(0, -.05, .30, .11, .02), WHITE, shade=.03, line=.03, dots=False, shine=False); pg.fill(star(0, -.05, .045), RED)
    pg.part(box(0, .35, .16, .09, .02), cap, shade=.03, line=.035, dots=False); c.restore()

def tuft(pg, colour): pg.part(poly((-.12, -.60), (-.20, -.80), (-.05, -.72), (.02, -.92), (.09, -.72), (.24, -.80), (.18, -.60)), colour, shade=.05, dots=False)

W, H, OX, OY = 2.7, 2.7, 1.45, 1.62  # as in Art.kt

def bottles(pose, drink, cap):
    pg = Page(W, H, OX, OY); pg.c.rotate(pose.lean); bottle(pg, -.50, .06, 10, dark(drink, .15), cap); bottle(pg, -.36, .10, 6, drink, cap); return pg

def hero(suit, pose, layer=None):
    """[layer] is what is behind the bottles, or what is in front of them; without it the hero is whole."""
    if layer is None: a = hero(suit, pose, "back").image(); a.alpha_composite(bottles(pose, *JETS["cola"]).image()); a.alpha_composite(hero(suit, pose, "front").image()); return a
    pg = Page(W, H, OX, OY); c = pg.c; q = pose; c.rotate(q.lean)
    if layer == "back":
        # behind: cape, far arm and leg, bottles
        if suit.cape:
            f = q.cape; a, b = math.sin(f * 4) * .07, math.cos(f * 3) * .08
            cape = curve([(.06, -.16), (-.20, -.26), (-.56, -.20 + a), (-.92, -.12 - b), (-1.24, -.02 + a), (-1.17, .13), (-1.22, .27 + b), (-1.09, .37), (-1.10, .53 - a), (-.92, .53 + b), (-.62, .44 - a), (-.36, .42), (-.05, .30)])
            pg.part(cape, suit.cape, shade=.10)
            for x0, y0, x1, y1 in ((-.42, .0, -1.02, .13), (-.36, .16, -.94, .37)): pg.line(curve([(x0, y0), ((x0 + x1) / 2, (y0 + y1) / 2 - .05 + a), (x1, y1)], False), INK, .03)
        far = lambda col_: dark(col_, .22)
        pg.part(limb([(.05, .15), *q.back], .20, .17), far(suit.body), shade=.05, dots=False); pg.part(oval(*q.back[-1], .125), far(suit.trim), shade=.04, dots=False)
        leg(pg, (.04, .34), q.knees[1], q.legs[1], far(suit.body), far(suit.boots))
        return pg
    # the body, a bean
    body = curve([(-.32, .02), (-.36, .30), (-.24, .52), (.04, .57), (.28, .48), (.36, .24), (.30, .0), (0, -.14)], tight=.95)
    pg.part(body, suit.body, shade=.13); c.save(); c.clipPath(body, True); belly = oval(.14, .20, .20, .22); pg.fill(belly, suit.trim)
    if suit.mark == "drop": pg.fill(both(oval(.15, .23, .085), poly((.15, .05), (.075, .19), (.225, .19))), suit.body)
    elif suit.mark == "star": pg.fill(star(.15, .19, .14), suit.body)
    elif suit.mark == "bolt": pg.fill(poly((.20, .02), (.06, .22), (.14, .22), (.09, .38), (.25, .15), (.16, .15)), suit.body)
    elif suit.mark == "heart": pg.fill(both(both(oval(.10, .15, .062), oval(.20, .15, .062)), poly((.04, .17), (.26, .17), (.15, .31))), suit.body)
    elif suit.mark == "stripes":
        pg.fill(belly, suit.body)
        for i in range(4): pg.fill(box(0, .02 + i * .17, 1, .08, 0), suit.trim)
    elif suit.mark == "bow": pg.fill(belly, WHITE); pg.fill(both(poly((.15, .08), (.02, .0), (.02, .16)), poly((.15, .08), (.28, .0), (.28, .16))), INK)
    pg.fill(box(0, .43, 1.2, .10, 0), dark(suit.trim, .1)); c.restore(); pg.edge(body)
    pg.part(limb([(-.30, .08), (-.05, .12), (.06, -.08)], .09, .09, .09), suit.trim, shade=.03, line=.035, dots=False, shine=False)
    leg(pg, (-.02, .38), q.knees[0], q.legs[0], suit.body, suit.boots)
    head(pg, suit, q)
    pg.part(limb([(.10, .10), *q.arm], .22, .19, .17), suit.body, shade=.05, dots=False)
    gx, gy = q.arm[-1]; pg.part(oval(gx, gy, .145, .135), suit.trim, shade=.05, dots=False)
    ax, ay = q.arm[0]; a = math.atan2(gy - ay, gx - ax); pg.part(oval(gx - .02 + .06 * math.cos(a + 1.9), gy + .06 * math.sin(a - 1.9), .055, .075, math.degrees(a)), suit.trim, shade=.0, line=.035)
    return pg

def leg(pg, hip, knee, foot, cloth, boot):
    pg.part(limb([hip, knee, foot], .26, .20, .17), cloth, shade=.05, dots=False)
    a = math.atan2(foot[1] - knee[1], foot[0] - knee[0]) - math.pi / 2; c = pg.c; c.save(); c.translate(*foot); c.rotate(math.degrees(a) * .8)
    pg.part(curve([(-.13, -.10), (.09, -.10), (.12, .0), (.24, .05), (.26, .14), (-.13, .14)], tight=.7), boot, shade=.05, dots=False); pg.part(box(-.02, -.10, .27, .08, .03), light(boot, .35), shade=0, line=.035); c.restore()

def head(pg, suit, q):
    c = pg.c; c.save(); c.translate(.10, -.36); c.rotate(-q.lean * .45)
    ear(pg, .02, -.36, -24 - q.ears, dark(suit.fur, .2))
    skull = curve([(-.44, .04), (-.38, -.26), (-.12, -.42), (.18, -.40), (.40, -.24), (.56, .0), (.60, .16), (.46, .31), (.12, .36), (-.26, .30)], tight=.95)
    pg.part(skull, suit.fur, shade=.12); c.save(); c.clipPath(skull, True)
    pg.fill(curve([(-.6, -.5), (-.05, -.5), (-.10, -.18), (-.24, .0), (-.24, .22), (-.6, .4)], tight=.9), suit.patch)
    blaze = curve([(.14, -.5), (.30, -.44), (.33, -.10), (.70, -.1), (.8, .5), (.05, .5), (.10, .22), (.20, .02), (.17, -.2)], tight=.8)
    pg.fill(blaze, suit.face); pg.dots(meet(blaze, box(.36, .34, 1, .24, 0)), mix(suit.face, ORANGE, .55), step=.06, fade=(.3, .40, .3, .16)); c.restore(); pg.edge(skull)
    fur = lambda x, y, a: pg.line(curve([(x, y), (x - .05, y + a), (x - .11, y + a * .4)], False), INK, .028)
    fur(-.14, .16, .05); fur(-.20, .06, .04)
    # cheeks, nose, mouth, teeth
    pg.fill(oval(.20, .17, .075, .05), PINK, .85)
    if q.mouth == "grin": m = curve([(.30, .18), (.42, .22), (.53, .15)], False); pg.line(m, INK, .035); teeth(pg, .455, .205)
    elif q.mouth == "yay": m = curve([(.27, .14), (.42, .165), (.55, .12), (.50, .27), (.38, .32), (.29, .26)], tight=.8); pg.part(m, "#8E1F3C", shade=0, line=.035); c.save(); c.clipPath(m, True); pg.fill(oval(.38, .31, .09, .06), PINK); c.restore(); teeth(pg, .46, .155)
    elif q.mouth == "oh": pg.part(oval(.44, .21, .055, .075), "#8E1F3C", shade=0, line=.035)
    elif q.mouth == "ow": pg.line(curve([(.30, .24), (.36, .18), (.42, .24), (.48, .17), (.54, .22)], False, .6), INK, .038)
    pg.part(curve([(.52, .01), (.63, .0), (.65, .06), (.58, .115), (.51, .07)], tight=1), PINK, shade=.02, line=.035, dots=False); pg.fill(oval(.565, .03, .018, .012), WHITE)
    for y0, y1 in ((.08, .02), (.13, .13), (.17, .23)): pg.line(curve([(.26, y0 + .02), (.10, (y0 + y1) / 2 + .01), (-.05, y1 + .02)], False), INK, .017)
    if suit.mask: pg.part(curve([(-.42, -.14), (-.10, -.22), (.12, -.25), (.30, -.22), (.47, -.13), (.49, -.02), (.40, .05), (.28, .03), (.18, .07), (.02, .04), (-.12, -.06), (-.43, -.04)], tight=.9), suit.mask, shade=0, line=.03)
    eye(pg, .13, -.08, .105, .125, q.eyes); eye(pg, .385, -.075, .075, .105, q.eyes)
    if suit.hat is None or suit.hat in OPEN: tuftat = c.save(); c.translate(-.02, .28); tuft(pg, suit.patch); c.restore()
    ear(pg, -.20, -.30, -44 - q.ears, suit.patch)
    if suit.hat: HATS[suit.hat](pg, suit)
    c.restore()

def teeth(pg, x, y): pg.part(box(x, y + .035, .10, .075, .015), WHITE, shade=0, line=.024); pg.line(poly((x, y + .01), (x, y + .07)), INK, .014)
def ear(pg, x, y, a, colour):
    c = pg.c; c.save(); c.translate(x, y); c.rotate(a); p = curve([(-.10, .05), (-.15, -.10), (-.05, -.24), (.09, -.20), (.13, -.04), (.08, .06)], tight=.95); pg.part(p, colour, shade=.05, dots=False); pg.fill(curve([(-.04, .0), (-.07, -.09), (-.01, -.17), (.06, -.13), (.06, -.02)], tight=.95), PINK, .9); c.restore()
def eye(pg, x, y, rx, ry, how):
    if how == "happy": arc = curve([(x - rx, y + .03), (x - rx * .6, y - .05), (x, y - .08), (x + rx * .6, y - .05), (x + rx, y + .03)], False); pg.line(arc, INK, .12); pg.line(arc, WHITE, .045); return
    pg.part(oval(x, y, rx, ry), WHITE, shade=0, line=.034)
    if how == "dizzy":
        pts = [(x + math.cos(t) * t * .0115, y + math.sin(t) * t * .0115) for t in np.linspace(0, 7.6, 22)]; pg.line(curve([tuple(p) for p in pts], False), INK, .024); return
    pg.fill(oval(x + rx * .28, y + ry * .1, rx * .62, ry * .66), INK); pg.fill(oval(x + rx * .48, y - ry * .22, rx * .24, ry * .22), WHITE); pg.fill(oval(x + rx * .10, y + ry * .40, rx * .12, ry * .10), WHITE)

# ---- Hats and heads

def ink_line(pg, *pts, w=.03): pg.line(curve(list(pts), False), INK, w)
def ninja(pg, s):
    pg.part(curve([(-.44, .0), (-.40, -.28), (-.12, -.45), (.18, -.43), (.40, -.27), (.46, -.17), (.0, -.23)], tight=.9), s.trim, shade=.06, dots=False)
    pg.part(poly((-.42, -.10), (-.74, -.22), (-.62, -.08), (-.78, .04), (-.40, -.02)), s.trim, shade=.04, dots=False)
def helmet(pg, s):
    pg.fill(oval(.10, -.05, .66, .60), "#BFE6FF", .28); pg.line(oval(.10, -.05, .66, .60), INK, .05); pg.line(oval(.10, -.05, .63, .57), WHITE, .025, .8)
    pg.line(curve([(.42, -.44), (.58, -.28), (.64, -.08)], False), WHITE, .07); pg.part(oval(-.46, .02, .13, .17), s.trim, shade=.05, dots=False); pg.part(box(.05, .47, .80, .12, .06), WHITE, shade=.04, dots=False)
def pirate(pg, s):
    pg.part(curve([(-.62, -.24), (-.46, -.56), (.02, -.80), (.44, -.60), (.66, -.30), (.34, -.34), (.02, -.38), (-.34, -.32)], tight=.85), s.trim, shade=.08, dots=False); pg.line(curve([(-.50, -.32), (-.36, -.52), (.02, -.70), (.38, -.54), (.54, -.36)], False), YELLOW, .035)
    pg.fill(oval(.04, -.55, .08, .075), WHITE); pg.fill(box(.04, -.475, .08, .06, .015), WHITE); [pg.fill(oval(x, -.55, .02), INK) for x in (.01, .07)]
def wizard(pg, s):
    pg.part(curve([(-.30, -.32), (-.18, -.70), (-.16, -1.02), (-.42, -1.06), (-.02, -1.18), (.14, -.86), (.36, -.32)], tight=.7), s.trim, shade=.09); [pg.fill(star(x, y, r), YELLOW) for x, y, r in ((.03, -.56, .08), (-.06, -.84, .06), (.16, -.42, .05))]
    pg.part(oval(.02, -.31, .56, .10, 2), s.trim, shade=.04, dots=False)
def chef(pg, s):
    pg.part(both(both(oval(-.16, -.66, .20), oval(.10, -.72, .23)), oval(.30, -.60, .17)), WHITE, shade=.08, shadow="#C6D3EE"); pg.part(curve([(-.26, -.32), (-.27, -.54), (.08, -.58), (.36, -.50), (.36, -.29), (.05, -.36)], tight=.5), WHITE, shade=.05, dots=False, shadow="#C6D3EE")
def knight(pg, s):
    p = curve([(-.48, .22), (-.46, -.20), (-.20, -.47), (.16, -.48), (.42, -.32), (.48, -.18), (.10, -.24), (-.14, -.10), (-.12, .26)], tight=.85); pg.part(p, STEEL, shade=.10); pg.part(curve([(-.12, -.46), (-.30, -.80), (-.66, -.82), (-.80, -.56), (-.58, -.62), (-.40, -.40)], tight=.9), RED, shade=.07)
    pg.part(limb([(-.16, -.10), (.12, -.24), (.48, -.18)], .07, .07), YELLOW, shade=0, line=.03); [pg.fill(oval(x, y, .02), INK) for x, y in ((-.36, .08), (-.36, -.06), (-.28, -.2))]
def bee(pg, s):
    for x in (-.02, .22): ink_line(pg, (x, -.36), (x + .02, -.58), (x + .12, -.70), w=.04); pg.part(oval(x + .13, -.72, .06), YELLOW, shade=.02, line=.035, dots=False)
    pg.part(limb([(-.36, -.24), (.04, -.44), (.36, -.24)], .11, .13, .11), s.trim, shade=0, line=.035)
def shark(pg, s):
    pg.part(poly((-.30, -.36), (-.46, -.84), (.10, -.46)), s.trim, shade=.07, dots=False)
    p = cut(curve([(-.52, .34), (-.54, -.10), (-.34, -.42), (.06, -.54), (.44, -.40), (.66, -.16), (.40, -.22), (.08, -.28), (-.16, -.14), (-.22, .10), (-.16, .38)], tight=.85), skia.Path()); pg.part(p, s.trim, shade=.09)
    for x, y, a in ((.52, -.20, 20), (.36, -.245, 8), (.18, -.265, 0), (.02, -.24, -14), (-.12, -.15, -34)): pg.part(turned(poly((x - .06, y - .02), (x + .06, y - .02), (x, y + .11)), a, x, y), WHITE, shade=0, line=.026)
    pg.fill(oval(.32, -.36, .045), INK)
def dino(pg, s):
    for x, y, a in ((-.46, -.18, -62), (-.34, -.40, -40), (-.10, -.52, -14), (.16, -.52, 10)): pg.part(turned(poly((x - .12, y + .06), (x + .12, y + .06), (x, y - .22)), a, x, y), s.boots, shade=.04, dots=False)
    pg.part(curve([(-.50, .34), (-.52, -.10), (-.34, -.40), (.06, -.52), (.42, -.40), (.56, -.22), (.38, -.20), (.08, -.28), (-.16, -.14), (-.22, .10), (-.16, .38)], tight=.85), s.trim, shade=.09); [pg.part(oval(x, -.44, .07), WHITE, shade=0, line=.03) or pg.fill(oval(x + .02, -.44, .03), INK) for x in (.10, .30)]
def crown(pg, s):
    pg.part(poly((-.22, -.34), (-.32, -.72), (-.10, -.54), (.06, -.82), (.20, -.55), (.42, -.70), (.34, -.32)), YELLOW, shade=.07, dots=False); [pg.fill(oval(x, y, .035), k) for x, y, k in ((-.1, -.42, RED), (.07, -.44, BLUE), (.24, -.42, RED))]
def detective(pg, s):
    pg.part(curve([(-.30, -.34), (-.24, -.68), (.02, -.62), (.28, -.68), (.36, -.34)], tight=.7), s.trim, shade=.08); pg.part(limb([(-.28, -.38), (.04, -.44), (.36, -.38)], .09, .09), INK, shade=0, line=.02); pg.part(curve([(-.58, -.28), (-.20, -.40), (.30, -.40), (.70, -.26), (.30, -.27), (-.20, -.27)], tight=.8), s.trim, shade=.04, dots=False)
def diver(pg, s):
    pg.part(both(cut(oval(.24, -.08, .40, .24), oval(.24, -.08, .31, .165)), skia.Path()), s.trim, shade=0, line=.035); pg.fill(oval(.24, -.08, .31, .165), "#BFE6FF", .25); pg.line(curve([(.36, -.20), (.44, -.14), (.47, -.06)], False), WHITE, .035)
    pg.part(limb([(-.30, .20), (-.46, -.10), (-.40, -.62)], .08, .08), s.trim, shade=.02, line=.035, dots=False); pg.part(box(-.39, -.62, .11, .14, .03), ORANGE, shade=.02, line=.035, dots=False)
def disco(pg, s):
    hair = both(both(both(oval(-.24, -.38, .30), oval(.06, -.52, .32)), oval(.32, -.36, .20)), oval(-.40, -.10, .22)); hair = cut(hair, curve([(-.20, .3), (-.16, -.10), (.04, -.24), (.40, -.22), (.7, -.2), (.7, .4)], tight=.7)); pg.part(hair, s.trim, shade=.12)
    for x, y in ((-.30, -.45), (-.02, -.62), (.12, -.42), (-.42, -.15), (-.14, -.32)): pg.line(curve([(x, y), (x + .06, y - .05), (x + .10, y + .02), (x + .05, y + .05)], False, 1), INK, .024)
def robot(pg, s):
    pg.part(curve([(-.50, .22), (-.48, -.30), (-.40, -.46), (.36, -.46), (.48, -.30), (.48, -.20), (.02, -.26), (-.16, -.14), (-.18, .26)], tight=.4), STEEL, shade=.09); pg.line(poly((.0, -.46), (.0, -.66)), INK, .05); pg.part(oval(0, -.72, .075), RED, shade=.03, dots=False); [pg.fill(oval(x, y, .024), INK) for x, y in ((-.38, -.34), (-.40, .10), (.34, -.36))]
def bandana(pg, s):
    pg.part(curve([(-.42, -.06), (-.38, -.28), (-.12, -.45), (.18, -.43), (.38, -.28), (.42, -.20), (0, -.26)], tight=.9), s.trim, shade=.06, dots=False); [pg.fill(oval(x, y, .028), WHITE) for x, y in ((-.24, -.26), (-.04, -.36), (.16, -.34), (.30, -.28), (-.34, -.14))]
def phones(pg, s):
    pg.line(curve([(-.24, -.10), (-.22, -.50), (.06, -.60), (.30, -.44)], False, 1), INK, .13); pg.line(curve([(-.24, -.10), (-.22, -.50), (.06, -.60), (.30, -.44)], False, 1), s.trim, .07); pg.part(oval(-.24, -.02, .15, .19), s.trim, shade=.05, dots=False); pg.part(oval(-.22, -.02, .08, .11), INK, shade=0, line=.02)
def bow(pg, s): pg.part(both(poly((.0, -.44), (-.26, -.64), (-.24, -.28)), poly((.0, -.44), (.26, -.66), (.26, -.30))), s.trim, shade=.05, dots=False); pg.part(oval(0, -.45, .08), s.trim, shade=.02, dots=False)
HATS = {k: globals()[k] for k in "ninja helmet pirate wizard chef knight bee shark dino crown detective diver disco robot bandana phones bow".split()}
OPEN = {"helmet", "bee", "diver", "phones", "bow"}

SUITS = {  # in the order of Suit in play/Shop.kt
    "captain": Suit(),
    "midnight": Suit(fur="#5B6184", patch="#2B2E4E", face="#D9DDF0", body="#2E3263", trim=YELLOW, cape=PURPLE, boots=PURPLE, mark="bolt"),
    "bandit": Suit(fur="#C9824A", patch="#5A3420", body=BLUE, trim=RED, cape=None, boots=BROWN, mask=None, hat="bandana", mark="stripes"),
    "bee": Suit(fur="#FFC93A", patch="#4A2F22", body=YELLOW, trim=INK, cape="#DDF3FF", boots=INK, mask=None, hat="bee", mark="stripes"),
    "chef": Suit(fur="#E9D2B0", patch="#A4622F", body=WHITE, trim=RED, cape=RED, boots=INK, mask=None, hat="chef", mark="heart"),
    "ninja": Suit(fur="#F08A34", patch="#2B2433", body="#33304A", trim=RED, cape=None, boots="#33304A", hat="ninja", mark="star"),
    "diver": Suit(fur="#8A5A3A", patch="#4B2C1E", body="#1F2E57", trim=TEAL, cape=None, boots=TEAL, mask=None, hat="diver", mark="drop"),
    "pirate": Suit(fur="#D9702E", patch="#6B2D1B", body="#B23A48", trim="#2F2A44", cape="#2F2A44", boots="#5A3420", mask=None, hat="pirate", mark="star"),
    "dj": Suit(fur="#F7A6C4", patch="#A84A86", body=PURPLE, trim="#36E0D0", cape=None, boots=PINK, mask=None, hat="phones", mark="bolt"),
    "wizard": Suit(fur="#D8D3E6", patch="#8E86B4", body=PURPLE, trim="#3C49C4", cape="#3C49C4", boots=YELLOW, mask=None, hat="wizard", mark="star"),
    "sleuth": Suit(fur="#B98455", patch="#5C3A24", body="#C9A36A", trim="#8D6A3E", cape="#C9A36A", boots="#4B3524", mask=None, hat="detective", mark="bow"),
    "disco": Suit(fur="#F2B07A", patch="#7B3F22", body=WHITE, trim="#E0409A", cape="#FFD02B", boots=WHITE, mask=None, hat="disco", mark="star"),
    "shark": Suit(fur="#EFC08A", patch="#8A5A3A", body="#5E8FB8", trim="#5E8FB8", cape=None, boots="#5E8FB8", mask=None, hat="shark", mark="none"),
    "dino": Suit(fur="#F08A34", patch="#7A3E22", body=GREEN, trim=GREEN, cape=None, boots=ORANGE, mask=None, hat="dino", mark="none"),
    "knight": Suit(fur="#E4A15A", patch="#7A4A2A", body=STEEL, trim=BLUE, cape=RED, boots="#7F8BA6", mask=None, hat="knight", mark="heart"),
    "astro": Suit(fur="#F08A34", patch="#7A3E22", body=WHITE, trim=ORANGE, cape=None, boots="#C6D3EE", mask=None, hat="helmet", mark="bolt"),
    "robot": Suit(fur="#9FB2C8", patch="#5F718C", face="#E6EEF7", body="#8093AE", trim=RED, cape=None, boots="#5F718C", mask=INK, hat="robot", mark="bolt"),
    "royal": Suit(fur="#FFDCA8", patch="#D08A3C", body="#8E2A6E", trim=YELLOW, cape="#C22F4E", boots=YELLOW, mask=None, hat="crown", mark="heart"),
    "golden": Suit(fur="#FFD65A", patch="#D9982A", face="#FFF3C4", body="#E9A820", trim="#FFF0A8", cape="#FFC21F", boots="#D9982A", mask="#8A5410", mark="star"),
    "inkling": Suit(fur="#FFFFFF", patch=INK, face="#FFFFFF", body="#FFFFFF", trim=INK, cape="#FFFFFF", boots=INK, mark="bolt"),
}

JETS = {  # drink and cap, in the order of Jet in play/Shop.kt
    "cola": ("#B4472A", YELLOW), "orange": ("#FF8A2A", "#FFFFFF"), "lime": ("#8AD63A", RED), "grape": ("#8B4BD8", "#F7A6C4"), "cherry": ("#E8285A", "#FFFFFF"), "lagoon": ("#2FB9E8", ORANGE),
    "bubblegum": ("#FF7FC2", TEAL), "cocoa": ("#6E3B22", CREAM), "frost": ("#CDEBFF", BLUE), "ink": (INK, RED), "rainbow": ("#FF5D5D", "#5CBF3A"), "gold": ("#FFD02B", "#FFF3C4"),
}

def paint(name, pose, layer): hero(SUITS[name], POSES[pose], layer).save(f"hero/{name}-{pose}-{layer}", 88)

if __name__ == "__main__":
    only = sys.argv[1:]
    if only == ["look"]:
        ims = [shrink(hero(SUITS["captain"], POSES[p])) for p in POSES]; sheet(ims, 4).save("/tmp/hero.png")
        sheet([shrink(hero(s, POSES["fly0"])) for s in SUITS.values()], 5).save("/tmp/suits.png"); sys.exit()
    many([(paint, (name, pose, layer)) for name in SUITS if not only or name in only for pose in POSES for layer in ("back", "front")])
    if not only or only == ["jets"]:
        for name, (drink, cap) in JETS.items(): bottles(Pose(), drink, cap).save(f"jet/{name}", 90)
