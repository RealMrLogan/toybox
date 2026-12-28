"""Makes the game's name on the title, the launcher icon and the store's icon.png. Needs numpy and Pillow."""
import math
import sys
from pathlib import Path

from PIL import Image, ImageChops, ImageDraw, ImageFilter, ImageFont

HERE = Path(__file__).parent
sys.path.insert(0, str(HERE / 'art'))
from models import MODELS  # noqa: E402
from render import draw  # noqa: E402

APP = HERE.parent / 'app/src/main'
RES = APP / 'res/drawable-nodpi'
STORE = HERE.parent / 'fastlane/metadata/android/en-US/images/icon.png'
FONT = APP / 'assets/fonts/Shrikhand.ttf'
SIZE = 432              # 108 dp, of which a launcher shows the middle 72 at most
INK, CREAM, RED, SUNNY, SLATE, TEAL = '#24304E', '#FFF4DC', '#E4483B', '#F9C440', '#59657F', '#2F8F8A'
CHERRY = ((232, 70, 58), (255, 241, 214))


def road(d, x, y, r, wide, k):
    """A bend with its kerb and two slots, round (x, y)."""
    def ring(rr, w, color):
        d.ellipse([x - rr - w / 2, y - rr - w / 2, x + rr + w / 2, y + rr + w / 2], outline=color, width=round(w))
    ring(r, wide * 1.20, CREAM)
    for side in (-1, 1):
        rr = r + side * wide * 0.55
        n = round(2 * math.pi * rr / (30 * k))
        for i in range(0, n, 2):
            d.arc([x - rr - wide * .05, y - rr - wide * .05, x + rr + wide * .05, y + rr + wide * .05], 360 * i / n, 360 * (i + 1) / n, RED, round(wide * 0.10))
    ring(r, wide, SLATE)
    for side in (-1, 1):
        ring(r + side * wide * 0.25, 15 * k, CREAM)
        ring(r + side * wide * 0.25, 6 * k, INK)


def back():
    s = SIZE * 3
    img = Image.new('RGB', (s, s), SUNNY)
    d = ImageDraw.Draw(img)
    for i in range(-6, 7):              # rays, as on an old toy's box
        a = math.radians(i * 15 * 2 + 8)
        x, y = s * 0.80, s * 0.98
        d.polygon([(x, y), (x + 2 * s * math.cos(a), y + 2 * s * math.sin(a)), (x + 2 * s * math.cos(a + 0.262), y + 2 * s * math.sin(a + 0.262))], fill='#F6B42C')
    road(d, s * 0.86, s * 1.02, s * 0.60, s * 0.36, s / 432)
    return img.resize((SIZE, SIZE), Image.LANCZOS)


def front():
    car = draw(MODELS['car-bean'](), SIZE, *CHERRY, yaw=-42, tilt=42, scale=0.305, at=(0.50, 0.565))
    shade = Image.new('RGBA', car.size, '#2A2440')
    shade.putalpha(car.getchannel('A').point(lambda v: v * 0.42))
    out = Image.new('RGBA', car.size)
    out.paste(shade, (9, 13), shade)
    out = out.filter(ImageFilter.GaussianBlur(3))
    out.alpha_composite(car)
    return out


def plain(img):
    """The car's shape in one colour, for themed icons, with a gap where its dark parts begin."""
    dark = img.convert('L').point(lambda v: 255 if v < 70 else 0).filter(ImageFilter.MedianFilter(9))
    gap = ImageChops.subtract(dark.filter(ImageFilter.MaxFilter(7)), dark)
    out = Image.new('RGBA', img.size, 'white')
    out.putalpha(ImageChops.subtract(img.getchannel('A').point(lambda v: 255 if v > 200 else 0), gap).filter(ImageFilter.GaussianBlur(0.8)))
    return out


def logo():
    """The name, skidding uphill, with the car that got away from it."""
    k = 2
    w, h = 1720 * k, 430 * k
    font = ImageFont.truetype(str(FONT), 226 * k)
    face, edge = Image.new('L', (w, h)), Image.new('L', (w, h))
    x = 36 * k
    word = 'Skidderwink'
    for i, ch in enumerate(word):
        f = i / (len(word) - 1)
        y = h * 0.60 - h * 0.15 * f + 26 * k * math.sin(f * math.pi * 2)
        tile = Image.new('L', (420 * k, 420 * k))
        ImageDraw.Draw(tile).text((90 * k, 290 * k), ch, font=font, fill=255, anchor='ls')
        a = 6 - 9 * math.cos(f * math.pi * 2)
        tile = tile.rotate(a, Image.BICUBIC, center=(140 * k, 230 * k))
        face.paste(255, (round(x - 90 * k), round(y - 290 * k + 60 * k)), tile)
        x += font.getlength(ch) * 0.965
    small = face.resize((w // 2, h // 2), Image.BOX)
    edge = small.filter(ImageFilter.MaxFilter(23)).filter(ImageFilter.GaussianBlur(3)).point(lambda v: min(255, max(0, (v - 90) * 4))).resize((w, h), Image.BICUBIC)
    out = Image.new('RGBA', (w, h))
    for dy in range(16 * k, 0, -k):     # as thick as a board
        out.paste(Image.new('RGBA', (w, h), '#141B30'), (0, dy), edge)
    out.paste(Image.new('RGBA', (w, h), INK), (0, 0), edge)
    paint = Image.new('RGBA', (w, h), CREAM)
    d = ImageDraw.Draw(paint)
    d.polygon([(0, h * 0.62), (w, h * 0.44), (w, h), (0, h)], fill=SUNNY)
    out.paste(paint, (0, 0), face)
    out = out.convert('RGBa').resize((w // k, h // k), Image.LANCZOS).convert('RGBA')
    car = draw(MODELS['car-bean'](), 290, *CHERRY, yaw=-62, tilt=30, scale=0.46, at=(0.5, 0.66))
    end = out.getbbox()[2]
    canvas = Image.new('RGBA', (end + 260, h // k))
    canvas.alpha_composite(out)
    d = ImageDraw.Draw(canvas)
    for px, py, r in ((44, 236, 15), (18, 252, 21), (-14, 262, 13)):
        d.ellipse([end + px - r, py - r, end + px + r, py + r], fill=CREAM)
    canvas.alpha_composite(car, (end - 48, 20))
    return canvas.crop(canvas.getbbox())


if __name__ == '__main__':
    name = logo()
    name.resize((1200, round(name.height * 1200 / name.width)), Image.LANCZOS).save(APP / 'assets/pictures/logo.webp', quality=90, method=6)
    behind, car = back(), front()
    behind.save(RES / 'ic_launcher_background.webp', quality=90, method=6)
    car.save(RES / 'ic_launcher_foreground.webp', quality=92, method=6)
    plain(car).save(RES / 'ic_launcher_monochrome.webp', quality=90, method=6)
    whole = behind.convert('RGBA')
    whole.alpha_composite(car)
    edge = SIZE // 6    # what a launcher shows
    STORE.parent.mkdir(parents=True, exist_ok=True)
    whole.crop((edge, edge, SIZE - edge, SIZE - edge)).convert('RGB').resize((512, 512), Image.LANCZOS).save(STORE)
