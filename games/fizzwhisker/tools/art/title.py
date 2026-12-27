"""Draws the name, the icon, the sheet behind the menus and the opening strip."""
import sys
from hero import *
from places import scene, wall, INKS
import things
MADE_THINGS = dict(things.MADE)
import bosses  # empties things.MADE and fills it with its own
BOSSES = bosses.MADE

def paste(pg, i, x, y, k=1.0, turn=0):
    """Puts a picture on the page, with its middle at x, y."""
    a = skia.Image.fromarray(np.asarray(i.convert("RGBA")).copy(), colorType=skia.kRGBA_8888_ColorType); c = pg.c; c.save(); c.translate(x, y); c.rotate(turn); s = k / (U * BIG); c.scale(s, s); c.drawImage(a, -i.width / 2, -i.height / 2, skia.SamplingOptions(skia.CubicResampler.Mitchell())); c.restore()
def rays(pg, x, y, a, b, n=18, r=20):
    pg.fill(box(0, 0, 99, 99, 0), a)
    for k in range(n): t = 2 * math.pi * k / n; pg.fill(poly((x, y), (x + r * math.cos(t), y + r * math.sin(t)), (x + r * math.cos(t + math.pi / n), y + r * math.sin(t + math.pi / n))), b)

def logo():
    pg = Page(9.6, 4.3); foam = skia.Path(); g = np.random.default_rng(3)
    for k in range(34): t = 2 * math.pi * k / 34; foam = both(foam, oval(4.0 * math.cos(t) * (1 + .03 * g.uniform(-1, 1)), 1.42 * math.sin(t), g.uniform(.38, .56)))
    foam = both(foam, oval(0, 0, 4.1, 1.5)); pg.part(foam, TEAL, shade=.16, line=.10)
    for x, y, r in ((-3.9, -1.0, .13), (-3.4, 1.25, .16), (3.7, 1.0, .15), (3.95, -.7, .10), (3.1, -1.4, .12), (-2.5, -1.62, .10)): pg.fill(oval(x, y, r), light(TEAL, .6)); pg.line(oval(x, y, r), INK, .035)
    def lettering(s, x, y, size, turn, c0, c1):
        for d in (.22, .15, .08): pg.text(s, x + d * .5, y + d, size, INK, .30, turn=turn, spread=.04)
        p = pg.text(s, x, y, size, c0, .26, turn=turn, spread=.04); b = p.computeTightBounds(); pg.dots(p, c1, step=.13, fade=(0, b.bottom(), 0, b.top() + .2)); pg.c.save(); pg.c.clipPath(p, True); pg.fill(cut(p, moved(p, -.04, .06)), WHITE, .9); pg.c.restore()
    lettering("FIZZ", -1.55, -.62, 2.0, -5, YELLOW, ORANGE); lettering("WHISKER", .25, .72, 1.95, -5, WHITE, "#9FE3F0")
    pg.part(star(3.05, -.72, .55, 9, .68), RED, shade=.07, line=.06); pg.text("POP!", 3.05, -.72, .44, WHITE, .09, turn=10); return pg

def icon_art(back):
    """Fits a circle of 66 in 108, as Android's icons do."""
    pg = Page(4, 4, u=128)
    if back: rays(pg, -.3, .3, "#FFD02B", "#FFB92E", 14); pg.dots(box(0, 0, 4, 4, 0), "#FF8A2A", step=.17, fade=(-2, 2.4, 1.2, -1))
    else:
        c = pg.c; c.save(); c.translate(-.28, .52); c.scale(1.22, 1.22); c.rotate(-8); s = SUITS["captain"]; q = POSES["fly0"]
        for i in (hero(s, q, "back").image(), bottles(q, *JETS["cola"]).image(), hero(s, q, "front").image()): paste(pg, i, W / 2 - OX, H / 2 - OY)
        c.restore()
    return pg

def menu(): pg = Page(16, 10, u=80); rays(pg, 0, 6, "#F5B72E", "#F9C44A", 26); pg.dots(box(0, 0, 16, 10, 0), "#EE8E2B", step=.3, fade=(0, 6.5, 0, -2)); return pg

def balloon_says(pg, s, x, y, w, h, tail, size=.42):
    bx = min(max(tail[0], x - w / 2 + .8), x + w / 2 - .8) if tail else x
    b = both(box(x, y, w, h, .3), poly((bx - .3, y + h / 2 - .1), (bx + .3, y + h / 2 - .1), tail)) if tail else box(x, y, w, h, .04); pg.fill(moved(b, .08, .10), INK); pg.fill(b, WHITE if tail else YELLOW); pg.line(b, INK, .06)
    lines = s.split("|")
    for i, l in enumerate(lines): pg.text(l, x, y + (i - (len(lines) - 1) / 2) * size * 1.12, size, INK, 0)
def strip():
    """How it all began, in three panels."""
    pg = Page(16, 9, 0, 0, u=96, back=PAPER); c = pg.c
    def panel(p, f): c.save(); c.clipPath(p, True); f(); c.restore(); pg.line(p, INK, .12)
    def lair(name, x, y, k): i = scene(name); paste(pg, i, x, y, k * U * BIG / 100)
    def one():
        lair("works", 5.0, 3.0, .62); paste(pg, BOSSES["boss/flatt-bite"]().image(), 6.7, 2.75, .80); [paste(pg, MADE_THINGS["bot/0-walk0"]().image(), x, 3.62, .72) for x in (1.0, 2.1)]; balloon_says(pg, "I WILL MAKE THE|WHOLE WORLD FLAT!", 3.0, 1.25, 4.4, 1.3, (5.35, 2.5))
    def two():
        rays(pg, 12.6, 3, "#8373BE", "#9C8DD2", 16); g = moved(curve([(-.09, -.52), (.09, -.52), (.10, -.30), (.25, -.05), (.25, .46), (.16, .56), (-.16, .56), (-.25, .46), (-.25, -.05), (-.10, -.30)], tight=.35), 0, 0)
        for x, col_, a in ((11.2, "#9FA8B8", -8), (12.6, "#B0A79A", 0), (14.0, "#A8B0A2", 9)): q = skia.Path(g); q.transform(skia.Matrix.Scale(2.4, 2.4)); q.offset(x, 2.9); pg.part(turned(q, a, x, 2.9), col_, shade=.14, line=.07); pg.part(turned(box(x, 3.4, 1.2, .55, .04), a, x, 2.9), WHITE, shade=.05, dots=False); pg.line(curve([(x - .2, 3.5), (x, 3.32), (x + .2, 3.5)], False), INK, .06); [pg.fill(oval(x + s, 3.28, .05), INK) for s in (-.2, .2)]
        balloon_says(pg, "HE TOOK THE FIZZ OUT OF EVERY DRINK.", 12.6, .72, 5.6, .66, None, .36)
    def three():
        rays(pg, 6.0, 7.2, RED, "#F4615A", 22); pg.dots(box(8, 7, 17, 5, 0), "#C2242E", step=.24, fade=(8, 9, 8, 5.4)); paste(pg, MADE_THINGS["bit/blast"]().image(), 3.2, 7.35, 1.05, -8); paste(pg, hero(SUITS["captain"], POSES["fly0"]), 6.3, 6.95, 1.55, -8); balloon_says(pg, "NOT ON MY WATCH!", 11.3, 6.0, 5.4, 1.0, (8.15, 7.2), .66); balloon_says(pg, "HOLD TO FLY.  LET GO TO FALL.", 12.2, 8.05, 5.8, .8, None, .46)
    panel(poly((.3, .3), (9.4, .3), (8.9, 4.75), (.3, 4.75)), one); panel(poly((9.75, .3), (15.7, .3), (15.7, 4.75), (9.25, 4.75)), two); panel(poly((.3, 5.05), (15.7, 5.05), (15.7, 8.7), (.3, 8.7)), three); return pg

if __name__ == "__main__":
    only = sys.argv[1:]
    if not only or "logo" in only: logo().save("title/logo", 92)
    if not only or "menu" in only: keep(menu().small().convert("RGB"), "title/menu", 88)
    if not only or "strip" in only: keep(strip().small().convert("RGB"), "title/strip", 90)
    if not only or "icon" in only:
        res = ROOT / "app/src/main/res/drawable-nodpi"; res.mkdir(parents=True, exist_ok=True); b, f = icon_art(True).small().convert("RGB"), icon_art(False).small()
        big = Image.new("RGBA", (512, 512)); big.paste(b); big.alpha_composite(f); m = 512 * 18 // 108; whole = big.crop((m, m, 512 - m, 512 - m)).resize((512, 512), Image.LANCZOS).convert("RGB"); whole.save(ROOT / "fastlane/metadata/android/en-US/images/icon.png", optimize=True)
        b.resize((432, 432), Image.LANCZOS).save(res / "ic_launcher_background.webp", quality=90); f.resize((432, 432), Image.LANCZOS).save(res / "ic_launcher_foreground.webp", quality=92); a = np.asarray(f.resize((432, 432), Image.LANCZOS)).copy(); dim = a[..., :3].mean(-1); a[..., 3] = np.where(dim < 60, a[..., 3], a[..., 3] * .45).astype(np.uint8); a[..., :3] = 255; Image.fromarray(a, "RGBA").save(res / "ic_launcher_monochrome.webp", quality=90)
