"""Shrinks the pictures of the clay models into the game, and paints the few flat ones.

Model the clay first (once, or after changing the models), then:
    python tools/art/folk.py build/folk
    python tools/art/places.py build/places
    python tools/art/sign.py build/sign
    python tools/make_art.py [folk|places|flat|sign]
Needs bpy (Blender as a module), numpy and Pillow.
"""
import pathlib, sys
import numpy as np
from PIL import Image

ROOT = pathlib.Path(__file__).resolve().parent.parent
RAW, MAIN = ROOT / "build", ROOT / "app/src/main"
ART = MAIN / "assets/art"

def save(im, name, q=88): p = ART / f"{name}.webp"; p.parent.mkdir(parents=True, exist_ok=True); im.save(p, quality=q, method=6, alpha_quality=90)

def folk():
    for f in sorted((RAW / "folk").glob("*.png")): save(Image.open(f).convert("RGBA"), f"folk/{f.stem}")

def places():
    for f in sorted((RAW / "places").glob("*.png")): im = Image.open(f); save(im.convert("RGBA" if f.stem == "disc" else "RGB"), f"places/{f.stem}", 84)

def flat():
    def grid(w, h): return np.meshgrid((np.arange(w) + .5) / w * 2 - 1, (np.arange(h) + .5) / h * 2 - 1)
    def paint(rgb, a): return Image.fromarray(np.dstack([np.full(a.shape, c) for c in rgb] + [(a * 255).clip(0, 255)]).astype("uint8"), "RGBA")
    x, y = grid(128, 64); save(paint((30, 16, 40), .42 * np.clip(1.15 - np.hypot(x, y) * 1.15, 0, 1) ** .8), "flat/shadow")
    x, y = grid(160, 160); box = np.maximum(abs(x), abs(y)); d = np.clip((1 - box) / .28, 0, 1); save(paint((255, 120, 20), np.where(box < 1, .30 + .7 * (1 - d) * np.clip((1 - box) / .06, 0, 1), 0)), "flat/hot")
    x, y = grid(160, 160); r = np.hypot(x, y); save(paint((255, 40, 50), np.clip(1 - abs(r - .8) / .1, 0, 1) + np.clip(1 - abs(r - .4) / .09, 0, 1) + np.clip(1 - r / .14, 0, 1)), "flat/mark")
    x, y = grid(128, 128); r = np.hypot(x, y); save(paint((255, 236, 150), np.clip(1 - r, 0, 1) ** 2), "flat/glow")
    # A gust: three long curls.
    x, y = grid(256, 128); a = np.zeros_like(x)
    for k, (h, w) in enumerate(((-.5, .9), (.05, 1), (.55, .8))): a = np.maximum(a, np.clip(1 - abs(y - h - .12 * np.sin(x * 5 + k * 2)) / .09, 0, 1) * np.clip((w - abs(x)) * 3, 0, 1))
    save(paint((255, 255, 255), a * .85), "flat/gust")

def sign():
    im = Image.open(RAW / "sign/logo.png").convert("RGBA"); save(im.crop(im.getbbox()), "logo", 90)
    back, front = Image.open(RAW / "sign/icon-back.png").convert("RGB"), Image.open(RAW / "sign/icon-front.png").convert("RGBA")
    b = front.getbbox(); k = 262 / max(b[2] - b[0], b[3] - b[1]); piece = front.crop(b); piece = piece.resize((round(piece.width * k), round(piece.height * k)), Image.LANCZOS)
    front = Image.new("RGBA", (432, 432)); front.alpha_composite(piece, ((432 - piece.width) // 2, (432 - piece.height) // 2 + 4))
    res = MAIN / "res/drawable-nodpi"; res.mkdir(parents=True, exist_ok=True)
    back.save(res / "ic_launcher_background.webp", quality=88, method=6); front.save(res / "ic_launcher_foreground.webp", quality=92, method=6)
    p = np.asarray(front).astype(float); white = np.clip((p[..., :3].min(-1) - 150) / 60, 0, 1) # one colour: the eyes and the mouth are holes
    dark = np.clip((90 - p[..., :3].max(-1)) / 30, 0, 1); a = p[..., 3] * (1 - np.maximum(white, dark)); Image.fromarray(np.dstack([np.zeros_like(p[..., :3]), a]).astype("uint8"), "RGBA").save(res / "ic_launcher_monochrome.webp", quality=90, method=6)
    whole = back.convert("RGBA"); whole.alpha_composite(front); store = ROOT / "fastlane/metadata/android/en-US/images"; store.mkdir(parents=True, exist_ok=True)
    whole.crop((72, 72, 360, 360)).resize((512, 512), Image.LANCZOS).convert("RGB").save(store / "icon.png")

if __name__ == "__main__":
    for job in (folk, places, flat, sign):
        if len(sys.argv) < 2 or job.__name__ in sys.argv[1:]: job()
