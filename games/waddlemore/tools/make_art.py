"""Shrinks the pictures of the wooden toys into the game, and paints the few flat ones.

Model the toys first (once, or after changing the models), then:
    python tools/art/toys.py build/toys
    python tools/art/places.py build/places
    python tools/art/sign.py build/sign
    python tools/make_art.py [toys|places|flat|sign]
Needs bpy (Blender as a module), numpy and Pillow.
"""
import pathlib, sys
import numpy as np
from PIL import Image

ROOT = pathlib.Path(__file__).resolve().parent.parent
RAW, MAIN = ROOT / "build", ROOT / "app/src/main"
ART = MAIN / "assets/art"

def save(im, name, q=88): p = ART / f"{name}.webp"; p.parent.mkdir(parents=True, exist_ok=True); im.save(p, quality=q, method=6, alpha_quality=90)

def toys():
    for f in sorted((RAW / "toys").glob("*.png")): kind, _, rest = f.stem.partition("-"); save(Image.open(f).convert("RGBA"), f"flock/{rest}" if kind == "flock" else f"boss/{rest}" if kind == "boss" else f"road/{f.stem}")

def places():
    for f in sorted((RAW / "places").glob("*.png")):
        im = Image.open(f).convert("RGB" if f.stem.startswith("ground") else "RGBA")
        if f.stem.startswith("ground"): # seen from the height the game looks from
            im = im.resize((im.width, round(im.height * .78)), Image.LANCZOS)
        save(im, f"place/{f.stem}", 84)

def flat():
    def grid(w, h): return np.meshgrid((np.arange(w) + .5) / w * 2 - 1, (np.arange(h) + .5) / h * 2 - 1)
    def paint(rgb, a): return Image.fromarray(np.dstack([np.full(a.shape, c) for c in rgb] + [(a * 255).clip(0, 255)]).astype("uint8"), "RGBA")
    x, y = grid(96, 48); save(paint((40, 20, 30), .40 * np.clip(1.15 - np.hypot(x, y) * 1.15, 0, 1) ** .8), "flat/shadow")
    x, y = grid(128, 128); save(paint((255, 236, 150), np.clip(1 - np.hypot(x, y), 0, 1) ** 1.6), "flat/glow")
    # A curl of wood shaving, white so that it can be tinted.
    x, y = grid(48, 48); r, a = np.hypot(x, y), np.arctan2(y, x); k = .30 + .55 * ((a + np.pi) / (2 * np.pi)); shade = .72 + .28 * np.clip((r - k) * 5 + .5, 0, 1); al = np.clip((.17 - abs(r - k)) * 14, 0, 1); save(Image.fromarray((np.dstack([shade, shade, shade, al]) * 255).astype("uint8"), "RGBA"), "flat/shaving")

def sign():
    im = Image.open(RAW / "sign/logo.png").convert("RGBA"); save(im.crop(im.getbbox()), "logo", 90)
    back, front = Image.open(RAW / "sign/icon-back.png").convert("RGB"), Image.open(RAW / "sign/icon-front.png").convert("RGBA")
    b = front.getbbox(); k = 262 / max(b[2] - b[0], b[3] - b[1]); piece = front.crop(b); piece = piece.resize((round(piece.width * k), round(piece.height * k)), Image.LANCZOS)
    front = Image.new("RGBA", (432, 432)); front.alpha_composite(piece, ((432 - piece.width) // 2, (432 - piece.height) // 2 - 2))
    res = MAIN / "res/drawable-nodpi"; res.mkdir(parents=True, exist_ok=True)
    back.save(res / "ic_launcher_background.webp", quality=88, method=6); front.save(res / "ic_launcher_foreground.webp", quality=92, method=6)
    p = np.asarray(front).astype(float); dark = np.clip((90 - p[..., :3].max(-1)) / 30, 0, 1); a = p[..., 3] * (1 - dark) # one colour: the eye is a hole
    Image.fromarray(np.dstack([np.zeros_like(p[..., :3]), a]).astype("uint8"), "RGBA").save(res / "ic_launcher_monochrome.webp", quality=90, method=6)
    whole = back.convert("RGBA"); whole.alpha_composite(front); store = ROOT / "fastlane/metadata/android/en-US/images"; store.mkdir(parents=True, exist_ok=True)
    whole.crop((72, 72, 360, 360)).resize((512, 512), Image.LANCZOS).convert("RGB").save(store / "icon.png")

if __name__ == "__main__":
    for job in (toys, places, flat, sign):
        if len(sys.argv) < 2 or job.__name__ in sys.argv[1:]: job()
