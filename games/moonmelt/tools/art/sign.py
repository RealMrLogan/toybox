"""The logo, the launcher icon and Luna's face."""
import math
import numpy as np
from PIL import Image, ImageChops, ImageDraw, ImageFilter, ImageFont


def logo(font):
    """The name in blown glass: a clear tube with light inside."""
    W, H = 1240, 330; f = ImageFont.truetype(str(font), 214)
    m = Image.new("L", (W, H)); ImageDraw.Draw(m).text((W / 2, H / 2 - 8), "Moonmelt", 255, f, anchor="mm", stroke_width=9)
    a = np.asarray(m, float) / 255
    def blur(r): return np.asarray(m.filter(ImageFilter.GaussianBlur(r)), float) / 255
    deep = blur(9); x = np.linspace(0, 1, W)[None, :]; y = np.linspace(0, 1, H)[:, None]
    stops = np.array([[255, 196, 74], [255, 122, 90], [255, 111, 181], [160, 100, 255], [74, 150, 255], [60, 226, 210]], float); at = np.linspace(.04, .96, len(stops))
    c = np.stack([np.interp(x[0], at, stops[:, k]) for k in range(3)], -1)[None].repeat(H, 0)
    core = np.clip((deep - .55) / .4, 0, 1)[..., None]
    gy, gx = np.gradient(blur(5)); lit = np.clip((gx * .5 + gy) * 26, 0, 1)[..., None]; under = np.clip(-(gx * .5 + gy) * 22, 0, 1)[..., None]
    col = c * (.62 + .5 * core) + 255 * .22 * core
    col = col + (255 - col) * lit ** 2 * .95; col = col * (1 - .3 * under) + (c * .4 + 153) * .3 * under
    edge = np.clip((a - .5) * 2, 0, 1); light = blur(16) * .75
    alpha = np.maximum(a, light * .8); out = col * a[..., None] + c * (1 - a[..., None])
    return Image.fromarray(np.dstack([out.clip(0, 255), (alpha * 255).clip(0, 255)]).astype("uint8"), "RGBA")


def luna_face(im):
    k = 2; big = Image.new("RGBA", (im.width * k,) * 2); d = ImageDraw.Draw(big); u = big.width / 2.08; h = big.width / 2
    def oval(x, y, rx, ry, c): d.ellipse([h + (x - rx) * u, h - (y + ry) * u, h + (x + rx) * u, h - (y - ry) * u], fill=c)
    for s in (-1, 1):
        oval(s * .28, .04, .09, .05, (255, 90, 130, 110)); oval(s * .17, .19, .1, .13, (44, 18, 58, 255)); oval(s * .17 - .03, .24, .04, .045, (255, 255, 255, 255)); oval(s * .17 + .03, .14, .018, .018, (255, 255, 255, 230))
    pts = [(h + .08 * math.cos(t) * u, h - (.05 + .06 * math.sin(t)) * u) for t in np.linspace(math.radians(205), math.radians(335), 24)]
    d.line(pts, fill=(44, 18, 58), width=int(.03 * u), joint="curve")
    out = im.copy(); out.alpha_composite(big.resize(im.size, Image.LANCZOS)); return out


def icon(moon, cat, spark, faces, rgb):
    """The Moon and a cat, melting together out of the dark. 432 px, of which the middle 288 always show."""
    S = 432; y, x = np.mgrid[0:S, 0:S] / S
    a = np.stack([np.interp(y * .8 + x * .2, [0, .5, 1], [v[k] for v in (rgb("#20124f"), rgb("#5b2a9a"), rgb("#ff7a8a"))]) for k in range(3)], -1)
    g = np.exp(-(((x - .5) ** 2 + (y - .46) ** 2) / .05)); a = 255 - (255 - a) * (1 - g[..., None] * np.array([.55, .42, .3]))
    back = Image.fromarray(a.clip(0, 255).astype("uint8")); front = Image.new("RGBA", (S, S))
    def put(im, tint, cx, cy, r, fill):
        n = round(r * 2.08); q = Image.new("RGBA", (n, n)); m = round(n * fill); q.alpha_composite(im.resize((m, m), Image.LANCZOS), ((n - m) // 2, (n - m) // 2)); q.alpha_composite(faces.marble(n, rgb(tint)))
        front.alpha_composite(q, (round(cx - n / 2), round(cy - n / 2)))
    put(moon, "#ffe9a8", 216, 184, 88, 1.0); put(cat, "#b84dff", 168, 290, 50, .93); put(spark, "#ffb81f", 268, 290, 40, .97)
    return back, front

def mono(front):
    """One colour, for themed icons: dark parts become holes."""
    p = np.asarray(front).astype(float); l = p[..., :3].mean(-1); a = p[..., 3] * np.clip((l - 70) / 90, 0, 1)
    return Image.fromarray(np.dstack([np.zeros_like(p[..., :3]), a]).astype("uint8"), "RGBA")
