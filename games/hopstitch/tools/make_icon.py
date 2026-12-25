"""Makes the launcher icon in app/src/main/res and the store's icon.png. Needs numpy and Pillow.

`art/purl.webp` is the game's own Purl, drawn by YarnRenderer on nothing. The wool behind her is knitted here.
"""
import sys
from pathlib import Path
import numpy as np
from PIL import Image, ImageFilter

HERE = Path(__file__).parent
sys.path.insert(0, str(HERE / "art"))
import yarn  # noqa: E402
from flat import chart  # noqa: E402

RES = HERE.parent / "app/src/main/res/drawable-nodpi"
STORE = HERE.parent / "fastlane/metadata/android/en-US/images/icon.png"
SIZE = 432          # 108 dp, of which a launcher shows the middle 72 at most

ROWS = "aaaaaaaa aaaaaaaa aaabaaaa aabbbaaa aaabaaaa aaaaaaaa aaaaaaaa baaaaaaa bbaaaaab baaaaaaa"


def back():
    wool = Image.fromarray((np.clip(yarn.knit(np.tile(chart(ROWS, "#3FA7D0", "#D9F3FB")[:, :16], (2, 1, 1)), 32, seed=21), 0, 1) * 255).astype(np.uint8)).convert("RGB")
    s = max(SIZE / wool.width, SIZE / wool.height)
    return wool.resize((round(wool.width * s), round(wool.height * s)), Image.LANCZOS).crop((0, 0, SIZE, SIZE))


def front():
    """Purl from her ears to her jumper, well inside what a round icon shows."""
    purl = Image.open(HERE / "art/purl.webp")
    s = SIZE * 0.70 / purl.height
    purl = purl.resize((round(purl.width * s), round(purl.height * s)), Image.LANCZOS)
    out = Image.new("RGBA", (SIZE, SIZE))
    at = ((SIZE - purl.width) // 2, round(SIZE * 0.185))
    shade = Image.new("RGBA", purl.size, "#1D3C6B")
    shade.putalpha(purl.getchannel("A").point(lambda v: v * 0.45))
    out.paste(shade, (at[0] + 7, at[1] + 9), shade)
    out = out.filter(ImageFilter.GaussianBlur(5))
    out.alpha_composite(purl, at)
    return out


def plain(img):
    """Her shape in one colour, for themed icons, with holes for her eyes."""
    a = np.asarray(img.getchannel("A")).astype(float) / 255
    ink = img.convert("L").point(lambda v: 255 if v < 75 else 0)
    dark = np.asarray(ink.filter(ImageFilter.MinFilter(3)).filter(ImageFilter.MaxFilter(3))) > 0    # her eyes, and not the holes between stitches
    a = np.where(a > 0.9, 1.0, 0.0) * ~dark
    return Image.fromarray(np.dstack([np.full((SIZE, SIZE, 3), 255), a * 255]).astype(np.uint8)).filter(ImageFilter.GaussianBlur(0.7))


if __name__ == "__main__":
    behind, purl = back(), front()
    behind.save(RES / "ic_launcher_background.webp", quality=90, method=6)
    purl.save(RES / "ic_launcher_foreground.webp", quality=92, method=6)
    plain(purl).save(RES / "ic_launcher_monochrome.webp", quality=90, method=6)
    whole = behind.convert("RGBA")
    whole.alpha_composite(purl)
    edge = SIZE // 6    # what a launcher shows
    whole.crop((edge, edge, SIZE - edge, SIZE - edge)).convert("RGB").resize((512, 512), Image.LANCZOS).save(STORE)
