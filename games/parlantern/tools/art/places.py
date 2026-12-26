"""The six towns as travel posters, 1600 x 1000, and the name and the icon of the game."""
import base64, pathlib
import numpy as np
from goods import *

W, H = 1600, 1000
def hill(y, amp, waves, f, seed=0, bottom=H):
    r = np.random.default_rng(seed); ph = r.random(3) * 6.28; xs = np.linspace(0, W, 41)
    ys = y - amp * (np.sin(xs / W * waves * 6.28 + ph[0]) * .6 + np.sin(xs / W * waves * 14 + ph[1]) * .25 + np.sin(xs / W * waves * 25 + ph[2]) * .15)
    return P(f"M0 {bottom} " + " ".join(f"L{x:.0f} {v:.0f}" for x, v in zip(xs, ys)) + f" L{W} {bottom}Z", f)
def sky(*bands):
    """Bands of ink, darkest at the top, with wavy edges."""
    out = [R(0, 0, W, H, 0, bands[0])]
    for i, f in enumerate(bands[1:]): out.append(hill(130 + 118 * i, 16, 1.5 + i * .3, f, 40 + i))
    return out
def stars(n, seed, f=CREAM, low=420):
    r = np.random.default_rng(seed); return [C(round(r.random() * W), round(r.random() ** 1.4 * low), round(1.6 + 2.6 * r.random(), 1), f) for _ in range(n)]
def moon(x, y, r, f="#fff0c2", halo="#ffffff18"): return [C(x, y, r * 1.9, halo), C(x, y, r * 1.42, halo), C(x, y, r, f), *[C(x + a * r, y + b * r, c * r, "#e8d49a66") for a, b, c in ((-.35, -.2, .2), (.3, .3, .26), (.1, -.5, .12))]]
def lights(x0, y0, x1, y1, sag, n, fs, r=11):
    out = [L(f"M{x0} {y0} Q{(x0 + x1) / 2} {(y0 + y1) / 2 + sag * 2} {x1} {y1}", "#1a1f38", 3)]
    for i in range(1, n):
        t = i / n; x = (1 - t) ** 2 * x0 + 2 * t * (1 - t) * (x0 + x1) / 2 + t * t * x1; y = (1 - t) ** 2 * y0 + 2 * t * (1 - t) * ((y0 + y1) / 2 + sag * 2) + t * t * y1; f = fs[i % len(fs)]
        out += [C(round(x), round(y + r + 4), r * 2.1, f + "2c"), E(round(x), round(y + r + 4), r, r * 1.2, f), E(round(x), round(y + r + 4), r * .45, r * .7, "#fff6cf")]
    return out
def tent(x, y, w, h, a, b, wall="#2c3050"):
    n = 6; s = w / n; out = [R(x + w * .06, y, w * .88, h, 0, wall), R(x + w * .12, y + h * .30, w * .76, h * .34, 0, "#ffcf6b"), R(x, y + h * .62, w, h * .12, 0, BROWN)]
    for i in range(n): out.append(P(f"M{x + w * .5 + (i - n / 2) * s * .55:.1f} {y - h * .55:.1f} L{x + w * .5 + (i + 1 - n / 2) * s * .55:.1f} {y - h * .55:.1f} L{x + (i + 1) * s:.1f} {y + h * .10:.1f} a{s / 2:.1f} {s / 2:.1f} 0 0 1 {-s:.1f} 0Z", a if i % 2 else b))
    return out
def tree(x, y, k, f, fruit=None, seed=0):
    r = np.random.default_rng(seed); out = [R(x - 7 * k, y - 60 * k, 14 * k, 62 * k, 3, "#4a3040"), C(x, y - 104 * k, 58 * k, f), C(x - 42 * k, y - 76 * k, 38 * k, f), C(x + 42 * k, y - 76 * k, 38 * k, f)]
    if fruit: out += [C(round(x + (r.random() - .5) * 120 * k), round(y - (62 + 84 * r.random()) * k), 7 * k, fruit) for _ in range(11)]
    return out
def pine(x, y, k, f, snow=None):
    out = [R(x - 5 * k, y - 16 * k, 10 * k, 18 * k, 0, "#3b2c3a")]
    for i in range(3):
        t = y - (14 + 42 * i) * k; w = (52 - 12 * i) * k; out.append(P(f"M{x - w:.0f} {t:.0f} L{x} {t - 70 * k:.0f} L{x + w:.0f} {t:.0f}Z", f))
        if snow: out.append(P(f"M{x - w * .42:.0f} {t - 40 * k:.0f} L{x} {t - 70 * k:.0f} L{x + w * .42:.0f} {t - 40 * k:.0f} L{x + w * .16:.0f} {t - 34 * k:.0f} L{x} {t - 44 * k:.0f} L{x - w * .18:.0f} {t - 34 * k:.0f}Z", snow))
    return out
def house(x, y, w, h, f, roof, lit=GOLD, seed=0, steep=.7):
    r = np.random.default_rng(seed + int(abs(x))); out = [R(x, y - h, w, h, 0, f), P(f"M{x - w * .08:.0f} {y - h} L{x + w / 2:.0f} {y - h - w * steep:.0f} L{x + w * 1.08:.0f} {y - h}Z", roof)]
    nx, ny = max(1, int(w // 42)), max(1, int(h // 62)); gx = w / nx; gy = h / ny
    for i in range(nx):
        for j in range(ny): out.append(R(round(x + gx * (i + .5) - 9), round(y - h + gy * (j + .5) - 15), 18, 28, 3, lit if r.random() < .68 else "#0003"))
    out.append(C(round(x + w / 2), round(y - h - w * steep * .32), 8, lit)); return out
def path(f): return [P(f"M560 {H} C640 800 700 720 740 640 H860 C900 720 960 800 1040 {H}Z", f)]

def orchard():
    out = sky("#1c2650", "#26376b", "#35538a", "#5478a6") + stars(70, 1) + moon(1240, 190, 84)
    out += [hill(520, 60, 1.1, "#3b6c86", 3), hill(590, 50, 1.6, "#2f6b62", 5), hill(655, 30, 1.2, "#3d8558", 8)]
    for i, (x, y, k) in enumerate(((70, 660, 1.15), (235, 640, .9), (380, 648, .75), (1230, 645, .8), (1390, 650, 1), (1540, 665, 1.2), (500, 612, .5), (1110, 610, .5), (590, 604, .42), (1020, 604, .42))): out += tree(x, y, k, ("#2b6b45", "#357a4a", "#24603f")[i % 3], (RED, GOLD, ORANGE)[i % 3], i)
    out += [P("M120 560 L150 470 H190 L220 560Z", "#c9b48c"), L("M170 480 L110 400 M170 480 L250 420 M170 480 L230 552 M170 480 L92 530", CREAM, 7), C(170, 480, 9, INK)]
    return out + path("#d8b878") + tent(290, 690, 210, 130, RED, CREAM) + tent(1090, 690, 210, 130, GOLD, CREAM) + lights(-20, 420, 560, 500, 50, 9, [GOLD, ORANGE, RED]) + lights(1040, 500, 1620, 400, 50, 9, [GOLD, ORANGE, RED])
def bakers():
    out = sky("#3a1f45", "#5a2d57", "#86425f", "#c06a62") + stars(50, 2) + moon(330, 180, 76)
    out += [hill(560, 26, 1.4, "#7a4560", 2)]
    r = np.random.default_rng(3); x = -30
    while x < W: w = int(80 + r.random() * 50); out += house(x, 640, w, int(110 + r.random() * 90), "#8a4a5c", "#5b2c48", "#f7b55a", 5); x += w + 6
    x = -40
    for i in range(12):
        w = int(118 + r.random() * 46); h = int(150 + r.random() * 90)
        if not 500 < x + w / 2 < 1080: out += house(x, 740, w, h, ("#d98a5a", "#e8b070", "#c96a52", "#b95a5e")[i % 4], ("#6b2f42", "#8b3b3f", "#4f2a45")[i % 3], "#ffe08a", i, .8)
        x += w + 4
    for cx, cy in ((180, 400), (1420, 380)): out += [E(cx + 10 * i, cy - 38 * i, 16 + 7 * i, 14 + 5 * i, "#f7ecd2" + ("66", "50", "38", "22")[i]) for i in range(4)]
    out += [R(0, 738, W, 270, 0, "#a65f55")]
    return out + path("#e2a878") + tent(330, 770, 200, 120, TEAL, CREAM) + tent(1080, 770, 200, 120, RED, CREAM) + lights(-20, 300, 760, 470, 80, 12, [GOLD, CREAM, ORANGE]) + lights(800, 470, 1620, 290, 80, 12, [GOLD, CREAM, ORANGE])
def harbour():
    out = sky("#0f2f4a", "#154a62", "#1f6b7a", "#3f9490") + stars(70, 3) + moon(980, 170, 70)
    out += [hill(520, 40, .9, "#1c566a", 6), R(0, 540, W, 250, 0, "#1a5a72")]
    r = np.random.default_rng(4); out += [R(round(r.random() * W), round(556 + r.random() * 160), round(40 + r.random() * 90), 4, 2, "#8fd0c866") for _ in range(46)]; out += [R(930 + round(20 * r.random()), 552 + 20 * i, 100 - 6 * i, 6, 3, "#fff0c2aa") for i in range(8)]
    out += [P("M1330 640 L1350 300 H1420 L1440 640Z", CREAM), P("M1347 360 H1423 L1427 430 H1343Z M1339 500 H1431 L1435 570 H1335Z", RED), R(1335, 268, 100, 34, 4, INK), R(1352, 226, 66, 44, 4, GOLD), P("M1340 228 L1385 180 L1430 228Z", RED), P("M1352 240 L700 120 V250Z", "#ffe9a826"), P("M1250 650 C1290 600 1500 600 1600 640 V800 H1220Z", "#2b3f55")]
    def ship(x, y, k, f, s): return [R(x - 4 * k, y - 170 * k, 8 * k, 170 * k, 2, BROWN), P(f"M{x + 8 * k} {y - 165 * k} C{x + 90 * k} {y - 120 * k} {x + 96 * k} {y - 60 * k} {x + 92 * k} {y - 26 * k} H{x + 8 * k}Z", s), P(f"M{x - 8 * k} {y - 140 * k} C{x - 60 * k} {y - 100 * k} {x - 76 * k} {y - 60 * k} {x - 78 * k} {y - 26 * k} H{x - 8 * k}Z", CREAM), P(f"M{x - 105 * k} {y - 14 * k} H{x + 110 * k} C{x + 96 * k} {y + 30 * k} {x + 70 * k} {y + 40 * k} {x + 40 * k} {y + 40 * k} H{x - 50 * k} C{x - 80 * k} {y + 38 * k} {x - 98 * k} {y + 16 * k} {x - 105 * k} {y - 14 * k}Z", f)]
    out += ship(250, 620, 1.1, RED, GOLD) + ship(560, 590, .6, "#e8b070", RED) + ship(1130, 600, .7, TEAL, ORANGE)
    out += [R(0, 760, W, 260, 0, "#7a5643"), *[R(0, 760 + 34 * i, W, 5, 0, "#5e3f36") for i in range(8)]]
    return out + tent(300, 770, 200, 120, BLUE, CREAM) + tent(1100, 770, 200, 120, GOLD, CREAM) + lights(-20, 360, 660, 470, 60, 11, [GOLD, "#7fd6cf", RED]) + lights(920, 470, 1360, 340, 40, 8, [GOLD, "#7fd6cf", RED])
def menagerie():
    out = sky("#2a1a4d", "#46266b", "#6f3580", "#a34d8a") + stars(80, 5) + moon(300, 170, 70) + [hill(560, 40, 1.3, "#5b2f72", 5), hill(640, 24, 1.1, "#3f2a63", 9)]
    cx, cy, r = 1330, 360, 210
    out += [L(f"M{cx} {cy} L{cx - 90} 690 M{cx} {cy} L{cx + 90} 690", "#24183f", 14), L(f"M{cx - r} {cy} a{r} {r} 0 1 0 {2 * r} 0 a{r} {r} 0 1 0 {-2 * r} 0", GOLD, 10), C(cx, cy, 20, RED)]
    for i in range(10): a = i * .6283 + .2; x, y = cx + r * np.cos(a), cy + r * np.sin(a); out += [L(f"M{cx} {cy} L{x:.0f} {y:.0f}", "#f2b63288", 4), P(f"M{x - 24:.0f} {y + 8:.0f} h48 l-7 34 h-34z", (RED, TEAL, CREAM, PINK, BLUE)[i % 5]), P(f"M{x - 28:.0f} {y + 8:.0f} q28 -34 56 0z", INK)]
    out += [P("M60 690 V470 H470 V690Z", "#e9d9b8"), *[P(f"M{60 + 68.3 * i:.0f} 690 V470 h34 V690Z", RED) for i in range(6)], P("M30 480 L265 270 L500 480Z", RED), *[P(f"M265 270 L{30 + 78 * i} 480 h39Z", CREAM) for i in range(6)], P("M225 690 V600 a40 40 0 0 1 80 0 V690Z", "#2a1a4d"), L("M265 272 V220", INK, 6), P("M268 220 h60 l-16 16 16 16 h-60z", GOLD)]
    out += [R(0, 686, W, 320, 0, "#5d4079")] + path("#c48bb0")
    return out + tent(560 - 60, 740, 170, 110, TEAL, CREAM) + tent(960, 740, 170, 110, ORANGE, CREAM) + lights(500, 480, 1140, 400, 70, 11, [GOLD, PINK, "#7fd6cf"]) + lights(-20, 330, 260, 300, 30, 5, [GOLD, PINK])
def mountain():
    out = sky("#16315c", "#23497c", "#3c6ea3", "#79a5cb") + stars(90, 6, "#ffffff") + moon(420, 170, 66, "#fdf6dd")
    def peak(x, y, w, h, f, s): return [P(f"M{x - w} {y} L{x} {y - h} L{x + w} {y}Z", f), P(f"M{x} {y - h} L{x - w * .36:.0f} {y - h * .64:.0f} L{x - w * .2:.0f} {y - h * .70:.0f} L{x - w * .08:.0f} {y - h * .58:.0f} L{x + w * .06:.0f} {y - h * .69:.0f} L{x + w * .2:.0f} {y - h * .60:.0f} L{x + w * .36:.0f} {y - h * .64:.0f}Z", s), P(f"M{x} {y - h} L{x + w} {y} H{x + w * .2:.0f}Z", "#14285018")]
    out += peak(820, 660, 420, 360, "#4a78ab", "#dcebf7") + peak(180, 680, 420, 420, "#3a6496", "#f2f8fd") + peak(1360, 690, 480, 500, "#335a8c", "#f7fbff")
    out += [L("M-20 330 L1620 500", "#122548", 5)] + [s for x in (520, 1040) for y in (330 + (x + 20) * .1037,) for s in (L(f"M{x} {y:.0f} v34", "#122548", 5), R(x - 44, round(y + 34), 88, 58, 12, RED), R(x - 34, round(y + 42), 30, 24, 4, GOLD), R(x + 4, round(y + 42), 30, 24, 4, GOLD))]
    out += [hill(690, 26, 1.3, "#c6dced", 4)]
    for i, (x, y, k) in enumerate(((60, 740, 1.5), (190, 720, 1.1), (320, 708, .8), (1290, 712, .9), (1420, 724, 1.2), (1550, 744, 1.6), (430, 700, .55), (1190, 700, .6))): out += pine(x, y, k, ("#1f5a5c", "#2a6b64")[i % 2], "#eef6fb")
    out += house(560, 715, 110, 60, "#8a5231", "#eef6fb", "#ffd76a", 1, .5) + house(960, 715, 120, 64, "#74452c", "#eef6fb", "#ffd76a", 2, .5) + [hill(756, 16, 1.1, "#e4f0f8", 7)]
    r = np.random.default_rng(8); out += [C(round(r.random() * W), round(r.random() * 700), round(2 + 3.4 * r.random(), 1), "#ffffffcc") for _ in range(120)]
    return out + tent(330, 780, 190, 116, RED, CREAM) + tent(1080, 780, 190, 116, BLUE, CREAM) + lights(-20, 520, 600, 600, 40, 10, [GOLD, RED, "#9fd4ef"]) + lights(1000, 600, 1620, 520, 40, 10, [GOLD, RED, "#9fd4ef"])
def lanterns():
    out = sky("#141a3c", "#232457", "#3d2f70", "#6d4183") + stars(60, 7) + moon(800, 190, 100, "#ffe7a6")
    def pagoda(x, y, k, f, roof):
        s = []
        for i in range(4):
            w = (150 - 26 * i) * k; t = y - 105 * k * (i + 1); s += [R(round(x - w * .38), round(t + 26 * k), round(w * .76), round(82 * k), 0, f), *[R(round(x + (j - 1) * w * .22 - 8 * k), round(t + 46 * k), round(16 * k), round(36 * k), 3, "#ffd76a") for j in range(3)], P(f"M{x - w * .72:.0f} {t + 34 * k:.0f} Q{x - w * .4:.0f} {t + 24 * k:.0f} {x - w * .3:.0f} {t - 6 * k:.0f} H{x + w * .3:.0f} Q{x + w * .4:.0f} {t + 24 * k:.0f} {x + w * .72:.0f} {t + 34 * k:.0f}Z", roof)]
        return s + [L(f"M{x} {y - 425 * k:.0f} v{-44 * k:.0f}", GOLD, 6 * k)]
    r = np.random.default_rng(9); x = -20
    while x < W: w = int(70 + r.random() * 60); out += house(x, 680, w, int(80 + r.random() * 120), "#332a5e", "#241f4a", "#f7b55a", 3, .3); x += w + 4
    out += pagoda(230, 730, 1.05, "#8f3b4a", "#1f2a52") + pagoda(1390, 730, 1.2, "#7a3354", "#1f2a52")
    out += [P("M520 740 C620 600 980 600 1080 740 H1010 C930 660 670 660 590 740Z", "#b5453a"), L("M530 716 C630 584 970 584 1070 716", GOLD, 6)] + [R(0, 726, W, 290, 0, "#3a3066")] + path("#a06a8c")
    for i in range(26): x, y, k = r.random() * W, 60 + r.random() * 430, .5 + r.random() * .9; f = (GOLD, ORANGE, "#ff9d7a")[i % 3]; out += [C(round(x), round(y), round(26 * k), f + "30"), P(f"M{x - 13 * k:.0f} {y - 16 * k:.0f} h{26 * k:.0f} l{-4 * k:.0f} {32 * k:.0f} h{-18 * k:.0f}z", f), E(round(x), round(y + 6 * k), round(6 * k), round(8 * k), "#fff6cf")]
    return out + tent(380, 780, 180, 112, PINK, CREAM) + tent(1040, 780, 180, 112, GOLD, CREAM) + lights(-20, 560, 540, 640, 40, 9, [RED, GOLD]) + lights(1060, 640, 1620, 560, 40, 9, [RED, GOLD])

TOWNS = {f.__name__: f for f in (orchard, bakers, harbour, menagerie, mountain, lanterns)}

FONT = pathlib.Path(__file__).resolve().parents[2] / "app/src/main/assets/fonts/Jost-800.ttf"
def logo():
    """Every letter is a paper lantern on one string."""
    face = f"<style>@font-face{{font-family:J;src:url(data:font/ttf;base64,{base64.b64encode(FONT.read_bytes()).decode()})}}text{{font:800 104px J;text-anchor:middle}}</style>"
    out = [("f", face), L("M10 30 Q600 118 1190 30", "#1a1f38", 7)]
    for i, ch in enumerate("PARLANTERN"):
        x = 78 + i * 116; t = (x - 10) / 1180; y = 30 + 176 * t * (1 - t) + 6; turn = (-3, 2, -1, 3, -2, 2, -3, 1, 3, -2)[i]; f = (RED, GOLD, TEAL, ORANGE, "#e9779a", BLUE, GOLD, RED, "#6fa84a", ORANGE)[i]
        d = "M-38 18 C-60 40 -60 132 -38 154 H38 C60 132 60 40 38 18Z"
        out.append(("f", f'<g transform="translate({x} {y:.0f}) rotate({turn})"><path d="M0 -6 V10" stroke="#1a1f38" stroke-width="6"/><rect x="-26" y="6" width="52" height="14" rx="4" fill="#1a1f38"/><rect x="-26" y="152" width="52" height="12" rx="4" fill="#1a1f38"/><path d="M0 164 v20" stroke="{f}" stroke-width="7" stroke-linecap="round"/><path d="{d}" fill="{f}"/><path d="M-52 52 Q0 62 52 52 M-54 86 Q0 96 54 86 M-52 120 Q0 130 52 120" fill="none" stroke="#0002" stroke-width="3"/><text x="0" y="123" fill="#1a1f3866" transform="translate(4 4)">{ch}</text><text x="0" y="123" fill="#fff8e4">{ch}</text></g>'))
    return out

def face():
    """The icon: a lantern that is a speech bubble as well."""
    return [L("M216 96 V60", "#141a3c", 14), R(166, 92, 100, 28, 9, "#141a3c"), P("M150 116 C78 160 78 300 150 344 H170 L150 398 L216 344 H282 C354 300 354 160 282 116Z", GOLD), P("M176 116 C128 160 128 300 176 344 H256 C304 300 304 160 256 116Z", "#ffcf5e"), L("M100 176 Q216 200 332 176 M100 284 Q216 308 332 284", "#c9791f", 7),
            C(172, 222, 15, INK), C(260, 222, 15, INK), C(177, 217, 5, WHITE), C(265, 217, 5, WHITE), P("M184 252 H248 C248 290 184 290 184 252Z", "#7d2030"), E(216, 272, 16, 8, PINK), E(142, 250, 14, 9, "#ea7d2c88"), E(290, 250, 14, 9, "#ea7d2c88")]
def night():
    return [R(0, 0, 432, 432, 0, "#22306a"), C(216, 226, 190, "#2f4687"), C(216, 226, 140, "#4a5fa0"), *[C(x, y, r, CREAM) for x, y, r in ((60, 80, 5), (110, 46, 3), (372, 70, 5), (330, 36, 3), (398, 160, 4), (30, 190, 4), (52, 330, 5), (388, 330, 5))], P("M0 432 V372 C80 340 150 372 216 362 S360 340 432 372 V432Z", "#1c6b62")]

def places(out):
    from press import draw, ink, save, svg
    from PIL import Image
    seen = draw([(k, svg(f(), W, H), 1920, 1200) for k, f in TOWNS.items()] + [("logo", svg(logo(), 1200, 270), 1200, 270), ("icon-front", svg(face(), 432, 432), 864, 864), ("icon-back", svg(night(), 432, 432), 864, 864)])
    for i, (n, im) in enumerate(seen.items()):
        if n in TOWNS: im = grain(im, 500 + i)
        elif n != "icon-back": im = ink(im, 500 + i, deep=.22, k=.35 if n == "logo" else .6)
        else: im = grain(im, 77)
        save(im, out / "town" / f"{n}.png")
def grain(im, seed):
    """A poster has no one shadow: every edge between two inks gets a little of it, and the paper shows through."""
    from press import blur, noise
    h, w, _ = im.shape; g = noise(h, w, seed); g2 = noise(h, w, seed + 1, 3); grey = im[..., :3].astype(np.float32).mean(2) / 255
    near = blur(grey, 26); d = np.clip((grey - near) * 2.2, -.5, .5); rgb = im[..., :3].astype(np.float32)
    rgb *= (1 + .16 * np.where(np.abs(d) > g * .5, np.sign(d), 0))[..., None]; rgb *= (1 - .07 * (g2 - .5))[..., None]; rgb = np.where((g2 > .975)[..., None], rgb * .86 + 34, rgb)
    out = im.copy(); out[..., :3] = np.clip(rgb, 0, 255); return out
