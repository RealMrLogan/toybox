"""The printing press: turns flat shapes into pictures that look screen-printed, with a hard shadow, grain and flecks of paper.

    python press.py goods|folk|places|all <out>      out holds full-size pictures; ../make_art.py shrinks them into the game
Needs numpy and Pillow, and Chromium with Playwright for Node to draw the shapes.
"""
import io, json, pathlib, subprocess, sys, tempfile
import numpy as np
from PIL import Image, ImageFilter

HERE = pathlib.Path(__file__).resolve().parent

def draw(jobs):
    """jobs: (name, svg, width, height). Draws them all in one go, on nothing."""
    with tempfile.TemporaryDirectory() as d:
        d = pathlib.Path(d); (d / "jobs.json").write_text(json.dumps([dict(name=str(i), svg=s, w=w, h=h) for i, (_, s, w, h) in enumerate(jobs)]))
        subprocess.run(["node", str(HERE / "draw.mjs"), str(d)], check=True)
        return {n: np.asarray(Image.open(d / f"{i}.png").convert("RGBA")) for i, (n, *_) in enumerate(jobs)}

def noise(h, w, seed, size=1):
    r = np.random.default_rng(seed)
    if size == 1: return r.random((h, w), dtype=np.float32)
    return np.asarray(Image.fromarray(r.integers(0, 256, (h // size + 1, w // size + 1), dtype=np.uint8)).resize((w, h), Image.BICUBIC), np.float32) / 255

def shift(m, dx, dy):
    out = np.zeros_like(m); h, w = m.shape; dx, dy = int(dx), int(dy)
    out[max(0, dy):h + min(0, dy), max(0, dx):w + min(0, dx)] = m[max(0, -dy):h - max(0, dy), max(0, -dx):w - max(0, dx)]; return out

def blur(m, r): return np.asarray(Image.fromarray((np.clip(m, 0, 1) * 255).astype(np.uint8)).filter(ImageFilter.GaussianBlur(r)), np.float32) / 255

def ink(img, seed, body=None, deep=.30, k=1.0):
    """The shadow falls away from the moon, at the upper left; its edge is grain, not blur. [body] is the outline to shade, if not the picture's own."""
    h, w, _ = img.shape; a = img[..., 3].astype(np.float32) / 255; b = a if body is None else body
    d = w * .11 * k; lit = blur(shift(b, -d, -d * .8), w * .035); g = noise(h, w, seed); g2 = noise(h, w, seed + 1, 2)
    dark = ((1 - lit) * b > .25 + .5 * (g * .6 + g2 * .4)).astype(np.float32); top = blur(shift(b, d * .55, d * .45), w * .02); light = ((1 - top) * b > .35 + .6 * g).astype(np.float32)
    dark = blur(dark, .6); light = blur(light, .6); rgb = img[..., :3].astype(np.float32)
    rgb *= (1 - deep * dark)[..., None] * np.where(dark[..., None] > 0, np.array([.97, .97, 1.04], np.float32), 1); rgb += (255 - rgb) * (.20 * light)[..., None]
    fleck = (g2 > .985)[..., None]; rgb = np.where(fleck, rgb * .8 + 50, rgb); rgb *= (1 - .05 * (g2 - .5))[..., None]
    out = img.copy(); out[..., :3] = np.clip(rgb, 0, 255); return out

def svg(shapes, w=100, h=100, layer=None):
    return f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 {w} {h}">' + "".join(s for kind, s in shapes if layer in (None, kind)) + "</svg>"

def save(img, path): path.parent.mkdir(parents=True, exist_ok=True); Image.fromarray(img).save(path)

def goods(out):
    from goods import GOODS, SKY, PLACES
    S = 360; jobs = []; pad = lambda s: s.replace('viewBox="0 0 100 100"', 'viewBox="-3 -3 106 106"')
    for k, (_, shapes) in GOODS.items(): jobs += [(k + "-t", pad(svg(shapes, layer="t")), S, S), (k + "-f", pad(svg(shapes, layer="f")), S, S)]
    for k, shapes in SKY.items(): jobs.append(("sky-" + k, pad(svg(shapes)), S, S))
    for k, shapes in PLACES.items(): jobs.append(("place-" + k, pad(svg(shapes)), S, S))
    seen = draw(jobs)
    for i, k in enumerate(GOODS):
        t, f = seen[k + "-t"], seen[k + "-f"]; body = 1 - (1 - t[..., 3] / 255.) * (1 - f[..., 3] / 255.)
        save(ink(t, i, body.astype(np.float32)), out / "goods" / f"{k}-t.png"); save(ink(f, i, body.astype(np.float32)), out / "goods" / f"{k}-f.png")
    for i, k in enumerate(SKY): save(ink(seen["sky-" + k], 100 + i, deep=.15), out / "sky" / f"{k}.png")
    for i, k in enumerate(PLACES): save(ink(seen["place-" + k], 200 + i, deep=.22), out / "place" / f"{k}.png")

if __name__ == "__main__":
    what, out = sys.argv[1], pathlib.Path(sys.argv[2])
    if what in ("goods", "all"): goods(out)
    if what in ("folk", "all"): from folk import folk; folk(out)
    if what in ("places", "all"): from places import places; places(out)
