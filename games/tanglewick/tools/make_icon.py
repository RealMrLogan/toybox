"""Makes the launcher icon in app/src/main/res and the store's icon.png. Needs numpy and Pillow.

Wick with the lantern held up, in a corner of Greenhollow at dusk.
"""
import sys
from pathlib import Path
import numpy as np
from PIL import Image

HERE = Path(__file__).parent
sys.path.insert(0, str(HERE / "art"))
import gear, people, tiles  # noqa: E402
from px import Art  # noqa: E402

RES = HERE.parent / "app/src/main/res/drawable-nodpi"
STORE = HERE.parent / "fastlane/metadata/android/en-US/images/icon.png"
SIZE = 432          # 108 dp, of which a launcher shows the middle 72 at most
K = 8               # screen pixels to one of the art's

WALLS = ["####", "#..#", "#..#", "####"]


def back():
    a = tiles.bake(tiles.sheet(0), [[c == "#" for c in r] for r in WALLS])[5:59, 5:59, :3].astype(float)
    y, x = np.mgrid[0:54, 0:54]
    d = np.hypot(x - 20, y - 30) + ((x + y) % 2) * 1.2
    k = np.select([d < 13, d < 19, d < 26], [1.0, 0.82, 0.62], 0.42)[..., None]     # lantern light, in steps
    warm = np.where(k > 0.8, 1, 0) * np.array([255, 200, 110])
    out = a * k + np.array([30, 16, 70]) * (1 - k)
    out = np.where(k > 0.8, out * 0.72 + warm * 0.28, out)
    return Image.fromarray(np.clip(out, 0, 255).astype(np.uint8)).resize((SIZE, SIZE), 0)


def front():
    a = Art(54, 54)
    x, y = 13, 9
    a.paste(people.OUTFITS["blue"][1]["down", 0], x, y).paste(people.hands(people.FOLK["wick"][1], "down", 0), x, y).paste(people.FOLK["wick"][2]["down"], x, y)
    a.paste(gear.LANTERNS["brass"][2], x + 2, y + 21)
    return Image.fromarray(a.a).resize((SIZE, SIZE), 0)


def plain(img):
    """Wick's shape in one colour, for themed icons, with the outlines and eyes left out."""
    p = np.asarray(img).astype(int)
    on = (p[..., 3] > 0) & (p[..., :3].sum(2) > 190)
    return Image.fromarray(np.dstack([np.full((SIZE, SIZE, 3), 255), on * 255]).astype(np.uint8))


if __name__ == "__main__":
    behind, wick = back(), front()
    RES.mkdir(parents=True, exist_ok=True); STORE.parent.mkdir(parents=True, exist_ok=True)
    behind.save(RES / "ic_launcher_background.webp", lossless=True)
    wick.save(RES / "ic_launcher_foreground.webp", lossless=True)
    plain(wick).save(RES / "ic_launcher_monochrome.webp", lossless=True)
    whole = behind.convert("RGBA"); whole.alpha_composite(wick)
    edge = SIZE // 6    # what a launcher shows
    whole.crop((edge, edge, SIZE - edge, SIZE - edge)).convert("RGB").resize((512, 512), Image.LANCZOS).save(STORE)
