"""Prints all the art and shrinks it into the game and the store listing.

    python tools/make_art.py [build/art]      needs numpy, Pillow, Node and Playwright's Chromium
"""
import pathlib, subprocess, sys
import numpy as np
from PIL import Image

HERE = pathlib.Path(__file__).resolve().parent; GAME = HERE.parent
SRC = pathlib.Path(sys.argv[1]) if len(sys.argv) > 1 else GAME / "build/art"
ART = GAME / "app/src/main/assets/art"; RES = GAME / "app/src/main/res/drawable-nodpi"

def put(src, to, size, quality=88):
    im = Image.open(src); to.parent.mkdir(parents=True, exist_ok=True)
    if im.size != size: im = im.resize(size, Image.LANCZOS)
    im.save(to, "WEBP", quality=quality, method=6, alpha_quality=90)

if __name__ == "__main__":
    subprocess.run([sys.executable, str(HERE / "art/press.py"), "all", str(SRC)], check=True)
    for p in sorted((SRC / "goods").glob("*.png")): put(p, ART / "goods" / f"{p.stem}.webp", (256, 256))
    for d in ("sky", "place"):
        for p in sorted((SRC / d).glob("*.png")): put(p, ART / d / f"{p.stem}.webp", (256, 256))
    for p in sorted((SRC / "folk").glob("*.png")): put(p, ART / "folk" / f"{p.stem}.webp", (240, 240) if p.stem.startswith("pet") else (400, 468))
    for p in sorted((SRC / "town").glob("*.png")):
        if p.stem.startswith("icon"): continue
        if p.stem == "logo": put(p, ART / "logo.webp", (1200, 270), 90)
        else: put(p.with_suffix(".png"), ART / "town" / f"{p.stem}.webp", (1600, 1000), 82); put(p, ART / "town" / f"{p.stem}-small.webp", (400, 250), 82)
    back, front = (Image.open(SRC / "town" / f"icon-{n}.png").convert("RGBA") for n in ("back", "front"))
    # A launcher may cut the picture down to a circle of 66/108, so the lantern sits well inside.
    small = Image.new("RGBA", (864, 864)); f = front.resize((620, 620), Image.LANCZOS); small.alpha_composite(f, (122, 118))
    mono = np.asarray(small).copy(); grey = mono[..., :3].mean(2); mono[..., 3] = np.where(grey < 70, 0, mono[..., 3]); mono[..., :3] = 255
    for n, im in (("background", back.convert("RGB")), ("foreground", small), ("monochrome", Image.fromarray(mono))):
        RES.mkdir(parents=True, exist_ok=True); im.resize((432, 432), Image.LANCZOS).save(RES / f"ic_launcher_{n}.webp", "WEBP", quality=90, method=6)
    icon = back.copy(); icon.alpha_composite(front.resize((800, 800), Image.LANCZOS), (32, 26)); store = GAME / "fastlane/metadata/android/en-US/images"; store.mkdir(parents=True, exist_ok=True)
    icon.convert("RGB").resize((512, 512), Image.LANCZOS).save(store / "icon.png")
