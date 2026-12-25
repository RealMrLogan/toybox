"""Finishes every picture in the game: faces, marbles, places, the logo and the icon.

Blow the glass first (once, or after changing glass.py), then finish it:
    python tools/art/glass.py build/glass
    python tools/make_art.py [glims|places|ui|icon]
Needs bpy (Blender as a module), numpy and Pillow.
"""
import pathlib, sys
from PIL import Image
sys.path.insert(0, str(pathlib.Path(__file__).parent / "art"))
import faces, places, sign

ROOT = pathlib.Path(__file__).resolve().parent.parent
RAW = ROOT / "build/glass"
MAIN = ROOT / "app/src/main"
ART = MAIN / "assets/art"
PER_UNIT = 80  # pixels to one unit of the jar: sharp up to a screen 1200 high

# Radius in the game, how much of its marble the animal fills, and the colour of its light. As in Glim.kt and Art.kt.
GLIMS = {
    "spark": (.42, 1.0, "#ffb81f"), "firefly": (.56, .97, "#a6f04a"), "ladybird": (.74, .88, "#ff3b4a"), "snail": (.92, .95, "#2fe0d0"),
    "bat": (1.12, .96, "#8b4dff"), "frog": (1.34, .9, "#2fd878"), "fish": (1.60, .94, "#ff7a1f"), "bunny": (1.88, .92, "#ff6fb5"),
    "owl": (2.18, .9, "#3f86ff"), "cat": (2.50, .93, "#b84dff"), "moon": (2.85, 1.0, "#ffe9a8"),
}

def rgb(h): return tuple(int(h[i:i + 2], 16) for i in (1, 3, 5))
def save(im, name, q=88): p = ART / f"{name}.webp"; p.parent.mkdir(parents=True, exist_ok=True); im.save(p, quality=q, method=6, alpha_quality=92)
def raw(name): return Image.open(RAW / f"{name}.png").convert("RGBA")
def fit(im, S, fill=1.0):
    n = round(S * fill); out = Image.new("RGBA", (S, S)); out.alpha_composite(im.resize((n, n), Image.LANCZOS), ((S - n) // 2, (S - n) // 2)); return out

def glims():
    for name, (r, fill, tint) in GLIMS.items():
        S = max(96, round(r * 2.08 * PER_UNIT / 2) * 2)
        for mood in faces.MOODS: save(fit(faces.draw_face(raw(name), name, mood), S, fill), f"glims/{name}-{mood}")
        save(faces.marble(S, rgb(tint)), f"glims/{name}-marble")
    save(fit(faces.draw_face(raw("soot"), "soot", "calm"), 132), "glims/soot")
    save(fit(raw("prism"), 120), "glims/prism")
    save(faces.frost(256), "glims/frost"); save(faces.halo(), "glims/halo", 95); save(faces.aura(), "glims/aura", 95)
    save(fit(raw("gear"), 288), "glims/gear"); save(fit(raw("peg"), 96), "glims/peg")
    save(raw("luna").resize((256, 256), Image.LANCZOS), "luna/wing")
    save(sign.luna_face(raw("lunabody")).resize((256, 256), Image.LANCZOS), "luna/body")

def places_(): [save(im, f"places/{name}", 80) for name, im in places.every()]
def ui(): save(sign.logo(MAIN / "assets/fonts/Comfortaa.ttf"), "logo", 90)

def icon():
    back, front = sign.icon(faces.draw_face(raw("moon"), "moon", "happy"), faces.draw_face(raw("cat"), "cat", "calm"), faces.draw_face(raw("spark"), "spark", "happy"), faces, rgb)
    res = MAIN / "res/drawable-nodpi"; res.mkdir(parents=True, exist_ok=True)
    back.convert("RGB").save(res / "ic_launcher_background.webp", quality=90, method=6); front.save(res / "ic_launcher_foreground.webp", quality=92, method=6)
    sign.mono(front).save(res / "ic_launcher_monochrome.webp", quality=90, method=6)
    whole = back.convert("RGBA"); whole.alpha_composite(front); store = ROOT / "fastlane/metadata/android/en-US/images"; store.mkdir(parents=True, exist_ok=True)
    whole.crop((72, 72, 360, 360)).resize((512, 512), Image.LANCZOS).convert("RGB").save(store / "icon.png")

if __name__ == "__main__":
    for name, job in {"glims": glims, "places": places_, "ui": ui, "icon": icon}.items():
        if len(sys.argv) < 2 or name in sys.argv[1:]: job()
