"""Prints every picture in the game: places, courses, characters, sleeves, the name and the icon.

    python tools/make_art.py [places|parts|skips|sleeves|ui|icon]

Needs skia-python, numpy, scipy and Pillow. What things look like is in tools/art; press.py is the ink and the paper.
"""
import pathlib, sys
from concurrent.futures import ProcessPoolExecutor
sys.path.insert(0, str(pathlib.Path(__file__).parent / "art"))
import parts, places, skips, sleeves
from press import *

ROOT = pathlib.Path(__file__).resolve().parent.parent
MAIN = ROOT / "app/src/main"; ART = MAIN / "assets/art"; STORE = ROOT / "fastlane/metadata/android/en-US/images"

def save(im, name, q=86): p = ART / f"{name}.webp"; p.parent.mkdir(parents=True, exist_ok=True); im.save(p, quality=q, method=6, alpha_quality=q)
def trim(im): return im.crop((0, max(0, im.getchannel("A").point(lambda a: 255 * (a > 8)).getbbox()[1] - 2), im.width, im.height)) # what is empty at the top would still be painted
def place(name): [save(trim(im), f"place/{name}-{k}", 70) for k, im in places.draw(name).items()]; save(places.sky(name), f"place/{name}-sky", 70)
def places_(pool): list(pool.map(place, places.PLACES))
def parts_(pool): [save(im, f"part/{n}") for n, im in parts.every().items()]
def skip(name): save(skips.draw(name), f"skip/{name}")
def skips_(pool): list(pool.map(skip, skips.SKIPS))
def sleeve(i): save(sleeves.draw(i).convert("RGB"), f"sleeve/{sleeves.NAMES[i]}", 80)
def sleeves_(pool): list(pool.map(sleeve, range(len(sleeves.NAMES))))
def ui(pool): save(parts.logo(), "logo", 90)

def icon(pool):
    back, front = parts.icon(); res = MAIN / "res/drawable-nodpi"; res.mkdir(parents=True, exist_ok=True)
    back.convert("RGB").save(res / "ic_launcher_background.webp", quality=90, method=6); front.save(res / "ic_launcher_foreground.webp", quality=92, method=6)
    a = np.asarray(front).astype(float); mono = np.zeros_like(a, np.uint8); mono[..., :3] = 255; mono[..., 3] = np.clip(a[..., 3] * (1 - .8 * np.clip((a[..., :3].min(-1) - 150) / 70, 0, 1)), 0, 255); Image.fromarray(mono).save(res / "ic_launcher_monochrome.webp", quality=90, method=6)
    whole = back.convert("RGBA"); whole.alpha_composite(front); STORE.mkdir(parents=True, exist_ok=True); n = whole.width; whole.crop((n // 6, n // 6, n - n // 6, n - n // 6)).resize((512, 512), Image.LANCZOS).convert("RGB").save(STORE / "icon.png")

if __name__ == "__main__":
    with ProcessPoolExecutor(4) as pool:
        for name, job in {"places": places_, "parts": parts_, "skips": skips_, "sleeves": sleeves_, "ui": ui, "icon": icon}.items():
            if len(sys.argv) < 2 or name in sys.argv[1:]: job(pool)
