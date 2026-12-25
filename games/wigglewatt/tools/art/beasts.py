"""The wigglers' heads, seen from above and looking right, and the six bosses. A head's own size is 1, with room round it."""
from neon import *

HEAD_PX, HEAD_REACH = 152, 1.9

def eyes(s, x=.30, y=.44, r=.34):
    for k in (-1, 1): s.dot(x, k * y, r * 1.22, NIGHT); s.dot(x, k * y, r, WHITE)

def twice(*strokes): return [t for p, *c in strokes for t in ((p, *c), (flip(p), *c))]
def flip(p):
    q = skia.Path(path(p)); m = skia.Matrix(); m.setScale(1, -1); q.transform(m); return q

SKULL = "M1.0 0C1.0 -.62 .5 -.92 -.05 -.92C-.7 -.92 -1.0 -.5 -1.0 0C-1.0 .5 -.7 .92 -.05 .92C.5 .92 1.0 .62 1.0 0Z"
WIDE = "M.92 0C.98 -.8 .5 -1.1 0 -1.02C-.7 -.95 -.95 -.5 -.95 0C-.95 .5 -.7 .95 0 1.02C.5 1.1 .98 .8 .92 0Z"
SNOUT = "M1.32 0C1.25 -.3 .75 -.8 .1 -.88C-.6 -.92 -1.0 -.5 -1.0 0C-1.0 .5 -.6 .92 .1 .88C.75 .8 1.25 .3 1.32 0Z"
BOX = "M.95 -.6L.95 .6Q.95 .88 .67 .88L-.67 .88Q-.95 .88 -.95 .6L-.95 -.6Q-.95 -.88 -.67 -.88L.67 -.88Q.95 -.88 .95 -.6Z"

def heads(skins):
    """skins: name -> (main, second)"""
    a = lambda *t: twice(*t)
    how = {
        "WATT": lambda m, c: (SKULL, a(("M-.1 -.95Q-.2 -1.5 .35 -1.55", c)), [], [("M-.72 -.12L-.45 -.12L-.6 .18L-.3 .14", c, .1)]),
        "ZUZU": lambda m, c: (SKULL, a(("M-.15 -.86L-.62 -1.62L-.82 -.6", m), ("M.86 -.46L1.35 -.72", c, .07), ("M.95 -.3L1.5 -.36", c, .07)), [], a(("M-.75 -.3L-.45 -.22", c, .1))),
        "PIP": lambda m, c: (WIDE, [], a(("O.22 -.62 .5", m)), a(("O-.52 -.26 .1", c, .09))),
        "OHM": lambda m, c: (SKULL, a(("M-.1 -.9C-.3 -1.75 -1.35 -1.5 -1.12 -.98C-.95 -.72 -.62 -.98 -.85 -1.18", c, .19)), [], []),
        "VOLTA": lambda m, c: (WIDE, a(("M-.3 -.95L-.55 -1.7", c, .17), ("M-.6 -.8L-1.2 -1.4", c, .17), ("M-.85 -.5L-1.62 -.85", c, .17)), [], a(("O.72 -.72 .06", c, .1))),
        "FUSE": lambda m, c: (SNOUT, a(("M-.05 -.85L-.75 -1.62L-.9 -.6", c)), [], [("O1.18 0 .1", RED, .12)] + a(("M-.85 -.2Q-.5 -.3 -.3 -.1", c, .1))),
        "DOT": lambda m, c: (SKULL, a(("A-.62 -.98 .42 120 270", m)), [], a(("O-.5 -.3 .13", c, .11), ("O-.12 0 .05", c, .09))),
        "RELAY": lambda m, c: (BOX, a(("M-.3 -.9L-.3 -1.35", c), ("O-.3 -1.5 .12", c, .12)), [], [("M-.72 -.45L-.72 .45", c, .1), ("M-.5 -.3L-.5 .3", c, .1)]),
        "GLIM": lambda m, c: (SKULL, a(("M-.2 -.8C-.6 -1.35 -1.75 -1.35 -1.72 -.88C-1.6 -.55 -1.1 -.55 -.88 -.5", m)), [], a(("M-.75 -.85Q-1.2 -1.02 -1.45 -.9", c, .1))),
        "BUZZ": lambda m, c: (SKULL, a(("M.55 -.72Q.75 -1.35 1.35 -1.3", m, .1), ("O1.42 -1.3 .09", m, .13)), [], [("M-.42 -.78Q-.3 0 -.42 .78", ORANGE, .15), ("M-.75 -.52Q-.66 0 -.75 .52", ORANGE, .15)]),
        "PRISM": lambda m, c: (SNOUT, [("M-.2 0L.55 0", YELLOW, .2)] + a(("M-.35 -.88L-.8 -1.5L-.95 -.68", m), ("M-1.0 -.25Q-1.45 -.3 -1.7 -.05", c, .13)), [], [("M-.8 0L-.5 0", LIME, .13)]),
        "HALO": lambda m, c: (SKULL, a(("M-.5 -.85C-.7 -1.75 -1.75 -1.6 -1.7 -1.05C-1.4 -1.1 -1.3 -.8 -1.5 -.6C-1.2 -.6 -1.0 -.6 -.9 -.45", c)), [], [("O-.42 0 .3 .44", YELLOW, .1)]),
    }
    out = {}
    for name, (m, c) in skins.items():
        skull, behind, over, marks = how[name](m, c); s = Sheet(HEAD_PX, HEAD_REACH)
        s.lit(behind, .14, .8); s.stroke(skull, NIGHT, .36); s.fill(skull, mix(m, NIGHT, .62)); s.lit([(skull, m, .15)], .15, .9)
        for p, q, *w in over: s.fill(p, mix(q, NIGHT, .6)); s.lit([(p, q)], .12, .5)
        s.lit(marks, .1, .5, back=False); eyes(s); out[name] = s.image()
    return out

def face(s, x, y, r, dizzy, look=YELLOW, gap=.5):
    for k in (-1, 1):
        s.dot(x + k * gap, y, r * 1.2, NIGHT); s.dot(x + k * gap, y, r, WHITE)
        if dizzy: q = skia.Path(); q.moveTo(x + k * gap, y); [q.lineTo(x + k * gap + np.cos(a) * r * .8 * a / 13, y + np.sin(a) * r * .8 * a / 13) for a in np.linspace(0, 13, 60)]; s.stroke(q, NIGHT, r * .17)
        else: s.dot(x + k * gap + r * .15 * -k, y + r * .18, r * .55, NIGHT); s.dot(x + k * gap + r * .15 * -k + r * .2, y - r * .08, r * .18, WHITE); s.stroke(f"M{x + k * gap - r * 1.2 * k * -1} {y - r * 1.35}L{x + k * gap - r * .9 * k} {y - r * .85}", look, r * .3)

BOSS_PX, BOSS_REACH = 320, 1.7
def shell(s, p, c, dark=.72, w=.11): s.stroke(p, NIGHT, .3); s.fill(p, mix(c, NIGHT, dark)); s.lit([(p, c, w)], w, .9)

def boss(kind, dizzy):
    s = Sheet(BOSS_PX, BOSS_REACH)
    lr = lambda *t: [x for p, *c in t for x in ((p, *c), (mirror(p), *c))]
    if kind == "SLURP":
        s.lit(lr(("M-.75 .35Q-1.2 .2 -1.5 .6", YELLOW), ("M-.7 .55Q-1.1 .7 -1.25 1.15", YELLOW), ("M-.95 -.2Q-1.5 -.6 -1.45 -.9Q-1.1 -.9 -.8 -.65", PINK)), .1)
        shell(s, "M0 -1.05C-.75 -1.05 -1.12 -.5 -1.1 .1C-1.05 .85 -.5 1.1 0 1.1C.5 1.1 1.05 .85 1.1 .1C1.12 -.5 .75 -1.05 0 -1.05Z", RED)
        s.lit([("M-.34 -1.3Q0 -1.02 .34 -1.3", ORANGE), ("M0 -1.05L0 -1.42", ORANGE)], .09)
        s.fill("O0 .52 .62 .36", 0x2A0712); s.lit([("O0 .52 .62 .36", PINK)], .1); s.lit([("M-.3 .4Q-.36 .7 -.28 1.35", YELLOW), ("M0 .36Q.06 .8 -.02 1.45", YELLOW), ("M.3 .4Q.36 .7 .28 1.3", YELLOW)], .08); face(s, 0, -.35, .29, dizzy)
    elif kind == "TILT":
        s.lit(lr(("M-.95 .1L-1.35 -.25", CYAN), ("M-1.0 .5L-1.5 .55", CYAN), ("M-.85 .8L-1.25 1.2", CYAN)), .1)
        s.lit(lr(("M-1.3 -.4Q-1.65 -.95 -1.15 -1.2L-1.12 -.85L-.85 -.95Q-.85 -.45 -1.3 -.4", ORANGE)), .11)
        shell(s, "M0 -.95C-.8 -.95 -1.15 -.4 -1.12 .2C-1.05 .85 -.5 1.05 0 1.05C.5 1.05 1.05 .85 1.12 .2C1.15 -.4 .8 -.95 0 -.95Z", BLUE)
        s.lit([("M-.5 .5L-.1 .78", RED, .16), ("M.5 .5L.1 .78", RED, .16), ("O-.62 .15 .13", YELLOW), ("O.62 .15 .13", YELLOW), ("O0 .22 .15", LIME)], .07); face(s, 0, -.38, .27, dizzy, CYAN)
    elif kind in ("FIZZ", "FIZZBIG"):
        big = kind == "FIZZBIG"
        if big: s.lit([(f"M{np.cos(a) * .95} {np.sin(a) * .95}L{np.cos(a) * 1.45} {np.sin(a) * 1.45}", YELLOW) for a in np.arange(16) * np.pi / 8 + .2], .09)
        else: s.lit([(f"M{np.cos(a) * .95} {np.sin(a) * .95}L{np.cos(a) * 1.15} {np.sin(a) * 1.15}", YELLOW) for a in np.arange(12) * np.pi / 6 + .26], .09); s.lit(lr(("M-1.0 -.05Q-1.45 -.5 -1.5 0Q-1.45 .4 -1.0 .3", PINK)), .1)
        shell(s, "O0 0 1.0", CYAN); s.lit([("O-.6 .3 .08", MINT), ("O.6 .3 .08", MINT), ("O-.3 .75 .07", MINT), ("O.3 .75 .07", MINT)], .06)
        s.fill("O0 .4 .24 .2" if big else "O0 .4 .16 .13", 0x061A2A); s.lit([("O0 .4 .24 .2" if big else "O0 .4 .16 .13", PINK)], .09); face(s, 0, -.25, .33, dizzy, ORANGE)
    elif kind == "WHIRL":
        s.lit(lr(("M-.95 -.2Q-1.5 0 -1.3 .5Q-1.2 .95 -.8 .8", VIOLET)), .1)
        shell(s, "O0 .25 .95 .88", PINK)
        top = "M-1.25 -.42Q-1.2 -1.3 0 -1.34Q1.2 -1.3 1.25 -.42Q0 -.02 -1.25 -.42Z"
        s.fill(top, 0x3A0E3A); s.lit([(top, YELLOW), ("M0 -1.3Q-.6 -1.0 -.62 -.28", RED), ("M0 -1.3Q.6 -1.0 .62 -.28", RED), ("M0 -1.3L0 -.2", RED), ("M0 -1.34L0 -1.62L.34 -1.52L0 -1.42", LIME, .07)], .1)
        s.lit([(f"O{x} {-.36 + .17 * (1 - x * x)} .05", WHITE) for x in (-1, -.66, -.33, 0, .33, .66, 1)], .05); face(s, 0, .12, .27, dizzy, CYAN); s.lit([("M-.3 .62Q0 .95 .3 .62Q0 .74 -.3 .62", RED)], .09)
    elif kind == "EXPRESS":
        s.lit([("M-.3 -1.0L-.36 -1.5L.36 -1.5L.3 -1.0", ORANGE)], .11); shell(s, "O0 0 1.05", ORANGE); s.lit([("O0 0 .86", RED, .06), ("O0 -.72 .13", YELLOW, .1)], .08)
        s.lit([("M-.95 .8L.95 .8L1.25 1.35L-1.25 1.35Z", CYAN), ("M-.45 .85L-.6 1.3", CYAN), ("M0 .85L0 1.3", CYAN), ("M.45 .85L.6 1.3", CYAN)], .09); face(s, 0, -.15, .3, dizzy, RED); s.lit([("M-.35 .5Q0 .3 .35 .5" if not dizzy else "O0 .48 .14", WHITE)], .09)
    else: # The Big Dim, an owl of worn-out tubes
        g = 0x8C86C8 if kind == "DIM" else 0x5A5886
        s.lit(lr(("M-.85 -.3Q-1.55 -.55 -1.6 .3Q-1.35 .15 -1.25 .5Q-1.05 .35 -.95 .75", g), ("M-.55 -.85L-.95 -1.55L-.15 -1.02", VIOLET)), .11, .5)
        shell(s, "M0 -1.0C-.75 -1.0 -1.05 -.5 -1.02 .15C-.98 .85 -.5 1.2 0 1.2C.5 1.2 .98 .85 1.02 .15C1.05 -.5 .75 -1.0 0 -1.0Z", g, .84)
        s.lit([("M-.5 .55Q-.38 .75 -.25 .55Q-.12 .75 0 .55Q.12 .75 .25 .55Q.38 .75 .5 .55", VIOLET), ("M-.36 .82Q-.24 1.0 -.12 .82Q0 1.0 .12 .82Q.24 1.0 .36 .82", VIOLET)], .07, .5)
        if kind == "DIM": s.lit([("O-.42 -.22 .42", YELLOW), ("O.42 -.22 .42", YELLOW)], .1); face(s, 0, -.22, .3, dizzy, VIOLET, .42)
        else: s.stroke("O-.42 -.22 .36", 0x3A3860, .08); s.stroke("O.42 -.22 .36", 0x3A3860, .08); s.dot(-.42, -.22, .12, 0x77789C); s.dot(.42, -.22, .12, 0x77789C)
        s.fill("M-.12 .02L.12 .02L0 .34Z", ORANGE if kind == "DIM" else 0x55557A)
    return s.image()

def mirror(p):
    q = skia.Path(path(p)); m = skia.Matrix(); m.setScale(-1, 1); q.transform(m); return q
