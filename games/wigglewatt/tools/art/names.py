"""Makes the name for the first screen, the launcher's icon and the store's. Run it after sheets.py's drawings change."""
from PIL import ImageFilter
from neon import *
import beasts, signs
from sheets import SKINS

GAME = HERE.parent.parent
FONT = skia.Typeface.MakeFromFile(str(ASSETS / "fonts/TiltNeon.ttf"))

def tube_body(s, p, main, core=.5):
    """A wiggler's body along a path."""
    s.stroke(p, NIGHT, core * 2.1, .7); s.stroke(p, main, core * 2.4, .40, core * 1.2); s.stroke(p, main, core * 1.35); s.stroke(p, mix(main, WHITE, .5), core * .72); s.stroke(p, WHITE, core * .26)

def head(s, x, y, size, turn, name="WATT", pupils=(.12, 0)):
    a = big_head(name)
    pic = skia.Image.fromarray(np.ascontiguousarray(a), colorType=skia.kRGBA_8888_ColorType)
    s.c.save(); s.c.translate(x, y); s.c.rotate(turn); s.c.scale(size, size); r = beasts.HEAD_REACH; s.c.drawImageRect(pic, skia.Rect.MakeLTRB(-r, -r, r, r), skia.SamplingOptions(skia.FilterMode.kLinear, skia.MipmapMode.kLinear))
    for k in (-1, 1): s.dot(.30 + pupils[0], k * .44 + pupils[1], .2, 0x14122B); s.dot(.30 + pupils[0] + .07, k * .44 + pupils[1] - .07, .06, WHITE)
    s.c.restore()
def big_head(name):
    was = beasts.HEAD_PX; beasts.HEAD_PX = 760; a = np.asarray(beasts.heads({name: SKINS[name]})[name]); beasts.HEAD_PX = was; return a

def logo():
    w, h = 1290, 480; s = Sheet(w, w / 2, h, h / 2); font = skia.Font(FONT, 232); word = "Wigglewatt"; wide = font.measureText(word); x = -wide / 2; y = 10
    layers = []
    for i, ch in enumerate(word):
        g = font.textToGlyphs(ch); q = skia.Path(font.getPath(g[0])); q.offset(x, y); x += font.getWidths(g)[0]; layers.append((q, PINK if i < 6 else CYAN))
    for q, c in layers: s.stroke(q, NIGHT, 26, .8); s.fill(q, NIGHT, .8)
    for q, c in layers: s.stroke(q, c, 24, .30, 13); s.stroke(q, c, 8, .6, 4)
    for q, c in layers: s.fill(q, c); s.stroke(q, c, 5)
    im = s.image()
    for shrink, k in ((11, .5), (17, 1.0)): # the hot middle, by wearing the letters thin
        m = Sheet(w, w / 2, h, h / 2); [m.fill(q, WHITE) or m.stroke(q, WHITE, 5) for q, _ in layers]; a = m.image().getchannel("A").filter(ImageFilter.MinFilter(shrink)).filter(ImageFilter.GaussianBlur(1.2)); a = a.point(lambda v: int(v * k)); im.alpha_composite(Image.composite(Image.new("RGBA", im.size, (244, 251, 255, 255)), Image.new("RGBA", im.size, (244, 251, 255, 0)), a))
    return im.crop(im.getbbox())

def night(px):
    y, x = np.mgrid[0:px, 0:px] / px; r = np.hypot(x - .5, y - .5); a = np.zeros((px, px, 3)); a[:] = (22, 17, 58); a *= (1.25 - r)[..., None]
    row = np.floor(y * 9); u = (x * 6 + (row % 2) * .5) % 1; v = (y * 9) % 1; a *= np.where((u < .035) | (v < .055), .62, 1)[..., None]
    a += np.exp(-(r / .33) ** 2)[..., None] * np.array([92, 14, 62]); return Image.fromarray(np.clip(a, 0, 255).astype(np.uint8)).convert("RGBA")

def icon(px, reach, colour=True):
    s = Sheet(px, reach); s.c.translate(-.22, .20); ring = skia.Path(); ring.addArc(skia.Rect.MakeLTRB(-1.42, -1.42, 1.42, 1.42), -28, 322)
    if colour: s.lit([("M.27 -.88L-.62 .16L-.06 .16L-.3 .92L.6 -.24L.08 -.24Z", YELLOW)], .16); tube_body(s, ring, PINK, .40); head(s, 1.13, -1.02, .88, -128 + 180 - 75, pupils=(.1, 0))
    else: s.stroke(ring, WHITE, .4); s.stroke("M.27 -.88L-.62 .16L-.06 .16L-.3 .92L.6 -.24L.08 -.24Z", WHITE, .16); s.dot(1.13, -1.02, .8, WHITE)
    return s.image()

if __name__ == "__main__":
    im = logo(); save(im, "logo", 92); print("logo", im.size)
    res = GAME / "app/src/main/res/drawable-nodpi"; res.mkdir(parents=True, exist_ok=True)
    night(432).convert("RGB").save(res / "ic_launcher_background.webp", quality=90); icon(432, 3.75).save(res / "ic_launcher_foreground.webp", quality=92, exact=True); icon(432, 3.75, False).save(res / "ic_launcher_monochrome.webp", quality=92, exact=True)
    store = GAME / "fastlane/metadata/android/en-US/images"; store.mkdir(parents=True, exist_ok=True); b = night(512); b.alpha_composite(icon(512, 2.55)); b.convert("RGB").save(store / "icon.png")
