"""The guests: twelve balls of fluff with an odd mouth. The game draws the mouth, because its shape is the puzzle, and the eyes, because they move."""
import pathlib, sys
from icing import *

def fluff(w, shape, colour, to, up, middle, length=60, n=9000, seed=1, spread=.5, patch=None, wide=7.):
    """Fur that grows away from [middle], in strands. The ones further in lie over the ones further out. [patch]: a shape with a colour of its own."""
    m = raster(shape); d = ndimage.distance_transform_edt(m > .5); g = np.random.default_rng(seed); dome = d.max()
    w.put(shape, colour, up, dome, rough=.8)
    pts = [(x, y) for x, y in g.random((n * 4, 2)) * (SIZE - 1) if d[int(y), int(x)] > 4][:n]; pts.sort(key=lambda p: -math.hypot(p[0] - middle[0], p[1] - middle[1]))
    ink = skia.Surface(SIZE, SIZE); c = ink.getCanvas(); c.clear(0); lift = skia.Surface(SIZE, SIZE); k = lift.getCanvas(); k.clear(0)
    a, b = rgb(colour), rgb(to); patch_m = raster(patch[0]) if patch else None; pc = rgb(patch[1]) if patch else None; far = max(math.hypot(x - middle[0], y - middle[1]) for x, y in pts)
    wave = noise(160, seed + 5)
    for x, y in pts:
        dx, dy = x - middle[0], y - middle[1]; r = math.hypot(dx, dy) + 1e-3; an = math.atan2(dy, dx) + (wave[int(y), int(x)] - .5) * 2.2 * spread + g.normal() * .22 * spread; l = length * (.6 + .6 * g.random()) * min(1, .45 + r / 260)
        ex, ey = x + math.cos(an) * l, y + math.sin(an) * l + l * .12; nx, ny = -math.sin(an) * wide / 2, math.cos(an) * wide / 2; bend = g.normal() * l * .12
        s = skia.Path(); s.moveTo(x - nx, y - ny); s.quadTo((x + ex) / 2 - nx * 1.3 + ny * bend / 4, (y + ey) / 2 - ny * 1.3 - nx * bend / 4, ex, ey); s.quadTo((x + ex) / 2 + nx * 1.3 + ny * bend / 4, (y + ey) / 2 + ny * 1.3 - nx * bend / 4, x + nx, y + ny); s.close()
        t = r / far; own = a * (1 - t) + b * t
        if patch is not None and patch_m[int(y), int(x)] > .5: own = pc
        own = np.clip(own * (.84 + .3 * g.random()), 0, 1); h = int(70 + 185 * g.random())
        c.drawPath(s, skia.Paint(AntiAlias=True, Color=skia.Color(*(int(v * 255) for v in own))))
        k.drawPath(s, skia.Paint(AntiAlias=True, Shader=skia.GradientShader.MakeLinear([(x, y), (ex, ey)], [skia.Color(h // 3, 0, 0), skia.Color(h, 0, 0)])))
    ia = ink.toarray(colorType=skia.kRGBA_8888_ColorType).astype(np.float32) / 255; la = lift.toarray(colorType=skia.kRGBA_8888_ColorType).astype(np.float32) / 255
    al = ia[..., 3]; w.colour = np.where(al[..., None] > .02, ia[..., :3], w.colour); w.mask = np.maximum(w.mask, al)
    # Tips past the edge of the body lie on the table.
    reach = ndimage.distance_transform_edt(m <= .5); w.h = np.where((m <= .5) & (al > .02), np.maximum(w.h, 14 - reach * .1), w.h); w.h += la[..., 0] * 17; w.shine = np.where(al > .02, .72, w.shine)

HEAD = smooth((500, 130), (740, 190), (880, 400), (890, 640), (770, 850), (500, 910), (230, 850), (110, 640), (120, 400), (260, 190))
MIDDLE = (500, 470)
GUESTS = {}
def guest(f): GUESTS[f.__name__] = f; return f
def pair(f): f(-1); f(1)
def at(s, x): return 500 + s * x

def ball(w, a, b, belly=None, seed=1, **k): fluff(w, HEAD, a, b, 210, MIDDLE, seed=seed, patch=(oval(500, 610, 270, 230), belly) if belly else None, **k)

@guest
def mooch(w):  # the café: pink, with round ears
    pair(lambda s: (fluff(w, oval(at(s, 270), 190, 120), "#ff8fb4", "#f06a9a", 60, (at(s, 270), 190), 40, 1600, 3), w.put(oval(at(s, 270), 196, 58), "#ffd3df", 10, 40, rough=.7)))
    ball(w, "#ffa3c0", "#ef6d9d", "#ffd9e2", 2)
@guest
def crumble(w):  # the café: caramel, with a biscuit on top
    pair(lambda s: w.put(rod([(at(s, 180), 230), (at(s, 280), 130), (at(s, 260), 50)], 56), "#fff0cf", 34, 30, to="#e8b873", rough=.3))
    ball(w, "#ffc46b", "#e08a35", "#ffeac2", 3)
@guest
def zib(w):  # toys: blue, two bobbles
    pair(lambda s: (w.put(rod([(at(s, 120), 220), (at(s, 170), 90)], 26), "#2f5fb0", 20, 14), w.put(oval(at(s, 175), 80, 62), "#ffd54a", 60, 62, rough=.15)))
    ball(w, "#6fb6ff", "#2f74d6", None, 4)
@guest
def bongo(w):  # toys: green, long ears
    pair(lambda s: (fluff(w, smooth((at(s, 90), 250), (at(s, 110), 60), (at(s, 180), 20), (at(s, 240), 90), (at(s, 220), 270)), "#8fdc6a", "#57b545", 60, (at(s, 160), 250), 40, 1800, 5), w.put(smooth((at(s, 140), 240), (at(s, 150), 90), (at(s, 180), 62), (at(s, 206), 100), (at(s, 190), 240)), "#ffc6d0", 8, 30, rough=.7)))
    ball(w, "#9be574", "#4daa45", "#e2f8c2", 5)
@guest
def mulch(w):  # the shed: brown, leaves on its head
    ball(w, "#a9744a", "#6d4526", "#e3bd90", 6, length=74)
    for x, y, a, c in ((430, 130, -44, "#6cc04f"), (560, 124, 36, "#4fa03f"), (500, 96, -4, "#86d45f")): q = moved(smooth((0, 60), (-52, 0), (0, -92), (52, 0)), x, y, a); w.put(q, c, 26, 34, rough=.35); w.groove([(x, y + 40), (x + 70 * math.sin(math.radians(a)), y - 70 * math.cos(math.radians(a)))], 6, 8, "#2f6a2a")
@guest
def nettle(w):  # the shed: purple, with spikes
    for i, a in enumerate(range(-62, 63, 31)): x, y = 500 + 400 * math.sin(math.radians(a)), 520 - 400 * math.cos(math.radians(a)); w.put(moved(path((-46, 60), (0, -100), (46, 60)), x, y, a), "#ffe08a", 34, 34, to="#f0a84a", rough=.3)
    ball(w, "#c08af0", "#8a4fc8", "#ead4ff", 7)
@guest
def brine(w):  # the beach: turquoise, with a fin
    w.put(smooth((400, 240), (430, 60), (560, 20), (640, 60), (580, 130), (600, 240)), "#ff8f6b", 40, 46, to="#f0603f", rough=.25); pair(lambda s: w.put(smooth((at(s, 370), 420), (at(s, 480), 360), (at(s, 470), 470), (at(s, 490), 560), (at(s, 380), 540)), "#ff8f6b", 30, 30, to="#f0603f", rough=.25))
    ball(w, "#5fe0d2", "#1fa6a8", "#d2fbf2", 8)
@guest
def dune(w):  # the beach: sandy, a shell for a hat
    ball(w, "#ffe2a0", "#e6b45e", None, 9)
    w.put(smooth((360, 180), (400, 70), (500, 30), (600, 70), (640, 180), (500, 220)), "#ff9fb0", 40, 60, to="#f47a94", rough=.2); [w.groove([(500 + k * 14, 200), (500 + k * 52, 56 + abs(k) * 18)], 8, 10, "#b8466a") for k in (-2, -1, 0, 1, 2)]
@guest
def sprocket(w):  # the attic: grey, bat ears and goggles pushed up
    pair(lambda s: (fluff(w, path((at(s, 130), 260), (at(s, 300), 20), (at(s, 370), 330)), "#9aa3b5", "#6a7388", 60, (at(s, 250), 260), 36, 1500, 11), w.put(path((at(s, 210), 230), (at(s, 290), 90), (at(s, 325), 270)), "#f2b8a0", 8, 24, rough=.7)))
    ball(w, "#b4bccb", "#6f7890", "#e8ebf2", 10); w.put(rod([(240, 210), (500, 150), (760, 210)], 34), "#7a4b2c", 16, 14, rough=.7); pair(lambda s: (w.put(oval(at(s, 84), 160, 76, 62), "#d9a441", 34, 26, metal=.7, rough=.25), w.put(oval(at(s, 84), 160, 50, 40), "#8fe0f0", -8, 20, rough=.05)))
@guest
def rust(w):  # the attic: red, with a key in its head
    w.put(rod([(500, 220), (500, 90)], 34), "#d9a441", 24, 18, metal=.7, rough=.25); pair(lambda s: w.put(minus(oval(at(s, 54), 62, 62, 46), oval(at(s, 54), 62, 26, 18)), "#d9a441", 26, 22, metal=.7, rough=.25))
    ball(w, "#ff7d5e", "#c43a34", "#ffd0b8", 12)
@guest
def gloam(w):  # the camp: midnight blue, freckled with stars
    pair(lambda s: w.put(smooth((at(s, 160), 230), (at(s, 330), 170), (at(s, 330), 30), (at(s, 260), 110), (at(s, 120), 170)), "#ffe9a8", 36, 34, rough=.3)); ball(w, "#5a62c8", "#2c2f86", None, 13)
    for x, y, r in ((250, 420, 22), (770, 380, 26), (200, 620, 16), (800, 640, 20), (330, 250, 15), (690, 240, 13), (720, 800, 16), (290, 790, 18)): w.put(star(x, y, r), "#ffe9a8", 14, 8, rough=.3)
@guest
def yeti(w):  # the camp: white and very shaggy
    pair(lambda s: w.put(rod([(at(s, 250), 260), (at(s, 380), 210), (at(s, 420), 90)], 66), "#a8d4ee", 38, 36, to="#6fb0dc", rough=.2)); ball(w, "#ffffff", "#bcd3ea", "#cfe4f5", 14, length=96, wide=9.)

if __name__ == "__main__":
    out = pathlib.Path(__file__).resolve().parents[2] / "app/src/main/assets/art/guest"; out.mkdir(parents=True, exist_ok=True); quick = "quick" in sys.argv; names = [n for n in sys.argv[1:] if n != "quick"]
    for n in names or GUESTS:
        w = Work(); GUESTS[n](w); w.h = ndimage.gaussian_filter(w.h, .7) + 4
        w.bake(f"/tmp/a/g-{n}.png" if quick else out / f"{n}.webp", 320 if quick else 600, 12 if quick else 40); print(n, flush=True)
