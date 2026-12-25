"""Draws faces on the glass animals, and wraps each in its own clear marble. Units are the animal's: -1 to 1, y up."""
import math
import numpy as np
from PIL import Image, ImageChops, ImageDraw, ImageFilter

DARK = (44, 18, 58)
MOODS = ["calm", "blink", "happy", "worried"]
# Where the eyes are (a list of centres), how big, where the mouth is and how wide (None for none), and where the cheeks are.
FACES = {
    "spark": ([(-.17, .06), (.17, .06)], .105, (0, -.1, .1), [(-.32, -.09), (.32, -.09)]),
    "firefly": ([(-.2, .12), (.2, .12)], .115, (0, -.07, .1), [(-.36, -.06), (.36, -.06)]),
    "ladybird": ([(-.25, -.2), (.25, -.2)], .115, (0, -.4, .1), [(-.42, -.38), (.42, -.38)]),
    "snail": ([(-.57, -.2), (-.27, -.2)], .085, (-.42, -.36, .08), [(-.69, -.33), (-.15, -.33)]),
    "bat": ([(-.22, .04), (.22, .04)], .125, (0, -.16, .11), [(-.4, -.14), (.4, -.14)]),
    "frog": ([(-.42, .47), (.42, .47)], .145, (0, -.02, .3), [(-.58, -.02), (.58, -.02)]),
    "fish": ([(-.42, .1)], .15, (-.6, -.17, .09), [(-.3, -.16)]),
    "bunny": ([(-.26, -.14), (.26, -.14)], .115, (0, -.32, .09), [(-.45, -.32), (.45, -.32)]),
    "owl": ([(-.28, .21), (.28, .21)], .165, None, [(-.5, -.08), (.5, -.08)]),
    "cat": ([(-.33, -.02), (.33, -.02)], .13, (0, -.36, .1), [(-.55, -.22), (.55, -.22)]),
    "moon": ([(-.3, .08), (.3, .08)], .12, (0, -.16, .16), [(-.52, -.1), (.52, -.1)]),
    "soot": ([(-.22, .05), (.22, .05)], .1, (0, -.2, .1), []),
}


def draw_face(im, name, mood):
    """Paints on a copy four times the size, so that the lines come out smooth."""
    eyes, r, mouth, cheeks = FACES[name]
    S = im.width; k = 3
    big = Image.new("RGBA", (S * k, S * k)); d = ImageDraw.Draw(big)
    u = S * k / 2.08
    def P(x, y): return S * k / 2 + x * u, S * k / 2 - y * u
    def oval(x, y, rx, ry, c): a, b = P(x, y); d.ellipse([a - rx * u, b - ry * u, a + rx * u, b + ry * u], fill=c)
    def arc(x, y, rx, ry, a0, a1, w, c=DARK):
        pts = [P(x + rx * math.cos(t), y + ry * math.sin(t)) for t in np.linspace(math.radians(a0), math.radians(a1), 40)]
        d.line(pts, fill=c, width=int(w * u), joint="curve")
        for q in (pts[0], pts[-1]): h = w * u / 2; d.ellipse([q[0] - h, q[1] - h, q[0] + h, q[1] + h], fill=c)
    for x, y in cheeks: oval(x, y, r * .8, r * .5, (255, 90, 130, 95))
    fish = name == "fish"; soot = name == "soot"
    if fish and mood in ("calm", "worried"): oval(*eyes[0], r * 1.35, r * 1.35, (255, 252, 240, 255))
    for i, (x, y) in enumerate(eyes):
        side = -1 if x < sum(e[0] for e in eyes) / len(eyes) else 1
        if mood == "blink": arc(x, y + r * .1, r * .95, r * .55, 200, 340, r * .34)
        elif mood == "happy": arc(x, y - r * .45, r * .95, r * 1.0, 20, 160, r * .36)
        else:
            q = .82 if mood == "worried" else 1
            oval(x, y, r * .86 * q, r * 1.08 * q, DARK + (255,))
            oval(x, y - r * .5 * q, r * .5 * q, r * .4 * q, (120, 70, 160, 255))
            oval(x - r * .26, y + r * .42, r * .34, r * .36, (255, 255, 255, 255)); oval(x + r * .3, y - r * .3, r * .15, r * .15, (255, 255, 255, 235))
            if mood == "worried" and len(eyes) > 1:
                a, b = P(x + side * r * 1.0, y + r * 1.3); c, e = P(x - side * r * .5, y + r * 1.85); d.line([a, b, c, e], fill=DARK + (255,), width=int(r * .3 * u))
            if soot: a, b = P(x + side * r * 1.1, y + r * 1.5); c, e = P(x - side * r * .9, y + r * .75); d.line([a, b, c, e], fill=(20, 12, 30, 255), width=int(r * .4 * u))
    if mouth:
        x, y, w = mouth
        if soot: arc(x, y - w * .6, w, w * .6, 25, 155, .035)
        elif mood == "worried": arc(x, y - w * .5, w * .7, w * .5, 25, 155, .032)
        elif mood == "happy":
            pts = [P(x + w * math.cos(t), y + w * .35 + w * 1.25 * math.sin(t)) for t in np.linspace(math.pi, 2 * math.pi, 40)]
            d.polygon(pts, fill=(120, 20, 60, 255)); oval(x, y - w * .55, w * .5, w * .3, (255, 120, 140, 255)); d.line(pts + [pts[0]], fill=DARK, width=int(.022 * u), joint="curve")
        elif name in ("cat", "bunny"):
            for s in (-1, 1): arc(x + s * w * .5, y, w * .5, w * .55, 180, 360, .03)
            oval(x, y + w * .35, w * .34, w * .24, (255, 90, 140, 255))
        else: arc(x, y + w * .3, w, w * .75, 205, 335, .034)
    out = im.copy(); out.alpha_composite(big.resize((S, S), Image.LANCZOS)); return out


def grid(S):
    y, x = np.mgrid[0:S, 0:S]; h = S / 2
    return (x + .5 - h) / h * 1.04, -(y + .5 - h) / h * 1.04

def smooth(a, b, x): t = np.clip((x - a) / (b - a), 0, 1); return t * t * (3 - 2 * t)


def marble(S, tint):
    """The clear shell: see-through in the middle, bright at the rim, with a window's light on it and a gleam gathered opposite."""
    x, y = grid(S); r = np.hypot(x, y); t = np.array(tint, float) / 255
    edge = 1 - smooth(1 - 3.2 / S, 1.0, r)
    rim = smooth(.72, 1.0, r) ** 1.7
    ang = np.arctan2(y, x)
    light = .5 + .5 * np.cos(ang - math.radians(130)); gather = .5 + .5 * np.cos(ang - math.radians(-50))
    a = .10 + rim * (.30 + .30 * gather); c = t[None, None] * (1 - .45 * rim[..., None] * (1 - gather[..., None])) + .35 * rim[..., None] * gather[..., None]
    crescent = np.exp(-((r - .86) / .05) ** 2) * gather ** 5 * .8
    line = np.exp(-((r - .965) / .018) ** 2) * (.25 + .55 * light ** 2)
    # The window: a bent four-pane patch at the top left.
    wa = np.degrees(np.angle(np.exp(1j * (ang - math.radians(128)))))
    pane = smooth(.60, .635, r) * (1 - smooth(.83, .865, r)) * (1 - smooth(23, 26, np.abs(wa))) * (1 - .85 * np.exp(-(wa / 1.8) ** 2))
    dot = np.exp(-(((x - .70 * math.cos(math.radians(88))) ** 2 + (y - .74 * math.sin(math.radians(88))) ** 2) / .0022))
    w = np.clip(crescent + line + pane * (.55 + .3 * smooth(.6, .85, r)) + dot * .8, 0, 1)
    alpha = a + (1 - a) * w
    col = (c * (a * (1 - w))[..., None] + w[..., None]) / np.maximum(alpha, 1e-4)[..., None]
    return Image.fromarray((np.clip(np.dstack([col, alpha * edge]), 0, 1) * 255).astype("uint8"), "RGBA")


def frost(S, seed=4):
    """Ice over a marble: a white rim that creeps inwards in needles."""
    x, y = grid(S); r = np.hypot(x, y); edge = 1 - smooth(1 - 3 / S, 1.0, r)
    base = .30 + .5 * smooth(.45, 1, r)
    im = Image.fromarray((base * edge * 255).astype("uint8")); k = 3
    big = Image.new("L", (S * k, S * k)); d = ImageDraw.Draw(big); rng = np.random.default_rng(seed); u = S * k / 2.08; h = S * k / 2
    def needle(x, y, a, l, w, deep):
        ex, ey = x + l * math.cos(a), y + l * math.sin(a)
        d.line([h + x * u, h + y * u, h + ex * u, h + ey * u], fill=235, width=max(1, int(w * u)))
        if deep:
            for f in (.35, .6, .8):
                for s in (-1, 1): needle(x + (ex - x) * f, y + (ey - y) * f, a + s * .9, l * .36 * (1.2 - f), w * .7, deep - 1)
    for i in range(13): a = i * 2 * math.pi / 13 + rng.uniform(-.15, .15); needle(math.cos(a), math.sin(a), a + math.pi + rng.uniform(-.25, .25), rng.uniform(.38, .7), .022, 2)
    ice = ImageChops.multiply(big.resize((S, S), Image.LANCZOS), Image.fromarray((edge * 255).astype("uint8")))
    im = ImageChops.lighter(im, ice)
    out = Image.new("RGBA", (S, S), (222, 243, 255, 0)); out.putalpha(im); return out


def aura(S=192):
    """The light round a marble, half as wide as this picture: brightest at the glass, then dying away."""
    y, x = np.mgrid[0:S, 0:S]; r = np.hypot(x + .5 - S / 2, y + .5 - S / 2) / (S / 2)
    a = np.where(r < .5, .55 + .45 * (r / .5) ** 3, np.exp(-(r - .5) / .15) * smooth(1, .7, r))
    out = np.full((S, S, 4), 255, "uint8"); out[..., 3] = (np.clip(a, 0, 1) * 255).astype("uint8"); return Image.fromarray(out, "RGBA")


def halo(S=128):
    """Light in the air: white, to be tinted and added to the picture."""
    y, x = np.mgrid[0:S, 0:S]; r = np.hypot(x + .5 - S / 2, y + .5 - S / 2) / (S / 2)
    a = np.clip(1 - r, 0, 1) ** 2 * (.35 + .65 * np.exp(-(r / .5) ** 2))
    out = np.full((S, S, 4), 255, "uint8"); out[..., 3] = (np.clip(a, 0, 1) * 255).astype("uint8"); return Image.fromarray(out, "RGBA")
