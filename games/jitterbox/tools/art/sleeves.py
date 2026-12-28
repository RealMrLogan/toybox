"""The sleeves of the songs: eighteen, plus the jam session's. 360 square, without words."""
from press import *
import skips
N = 360
def base(c): return Print(N, N).ink(c, rect(-9, -9, N + 18, N + 18))
def keys(p, x, y, w, h, n): p.ink(CREAM, *[rect(x + i * w / n + 2, y, w / n - 4, h, 3) for i in range(n)]); return p.ink(INK, *[rect(x + (i + .68) * w / n, y, w / n * .62, h * .58) for i in range(n - 1) if i % 7 not in (2, 6)])
def disc(p, x, y, r, c): return p.ink(INK, oval(x, y, r)).ink("#5a5278", *[line(oval(x, y, r * k), 2) for k in (.9, .8, .7, .6, .5)]).ink(c, oval(x, y, r * .36)).ink(CREAM, oval(x, y, r * .06))
def horn(p, x, y, s, turn, c): g = lambda q: move(q, x, y, turn, s); return p.ink(c, g(poly((0, -7), (150, -7), (225, -58), (225, 58), (150, 7), (0, 7))), g(line(oval(95, 26, 52, 20), 10)), *[g(rect(66 + i * 22, -42, 12, 74, 5)) for i in range(3)])
def d0(): return base(GOLD).ink("#ffe3a1", *[pie(180, 180, 300, i * 30, 15) for i in range(12)]).ink(RED, move(rect(96, 96, 168, 168), 0, 0, 12, 1, 180, 180)).ink(INK, move(rect(128, 128, 104, 104), 0, 0, 12, 1, 180, 180))
def d1(): p = base("#f59a4c"); r = np.random.default_rng(2); return p.ink("#d9573d", *[rect(i * 60 + 6, 360 - h, 50, h) for i, h in enumerate((150, 230, 120, 280, 190, 250))]).ink("#ffe9b0", *[rect(i * 60 + 14 + a * 18, 360 - h + 16 + b * 26, 10, 14) for i, h in enumerate((150, 230, 120, 280, 190, 250)) for a in range(2) for b in range(h // 26 - 1) if r.random() < .7]).ink(INK, oval(96, 84, 42))
def d2(): p = base(RED).ink(INK, poly((0, 360), (360, 0), (360, 360))); return p.ink(CREAM, *[seg(0, 300 - i * 60, 300 - i * 60, 0, 12) for i in range(4)]).ink(GOLD, oval(250, 250, 66)).ink(RED, oval(250, 250, 30))
def d3(): p = base("#7fd4d0").ink(CREAM, oval(180, 150, 96)); return p.ink("#1f7f95", *[line(curve(-20, y, (40, y - 40, 90, y), (140, y + 40, 200, y), (260, y - 40, 310, y), (340, y + 20, 390, y)), 20) for y in (220, 264, 308, 352)])
def d4(): p = base("#ff8a5c"); return p.ink("#17405e", *[move(oval(0, -86, 22, 90), 180, 200, a) for a in range(0, 360, 45)]).ink(GOLD, oval(180, 200, 44)).ink("#17405e", oval(168, 190, 7), oval(192, 190, 7), oval(180, 212, 7))
def d5(): p = base("#17405e"); return p.ink("#3fa9a8", *[line(oval(180, 380, 90 + i * 56), 26) for i in range(5)]).ink("#ff8a5c", oval(270, 76, 42)).ink(CREAM, poly((90, 230), (170, 60), (176, 230)), poly((186, 230), (190, 100), (250, 230)))
def d6(): p = base("#27306b"); return p.ink("#5a66ad", poly((0, 0), (190, 0), (0, 230))).ink("#ffd166", pie(230, 200, 100, 40, 270)).ink("#120f2e", rect(0, 296, 360, 70), *[rect(20 + i * 70, 240 + (i % 2) * 24, 44, 120) for i in range(5)])
def d7(): return disc(base("#ffd166"), 180, 190, 150, RED).ink("#27306b", seg(330, 20, 236, 138, 14), rect(212, 128, 36, 20, 4))
def d8(): p = base("#1f2659"); return p.ink("#ffd166", *[rect(30 + i * 80, 150, 60, 66, 8) for i in range(4)]).ink("#5a66ad", rect(0, 230, 360, 14), rect(0, 118, 360, 14)).ink("#ff7f8f", *[seg(0, 282 + i * 22, 360 - i * 60, 282 + i * 22, 8) for i in range(3)]).ink(CREAM, oval(290, 64, 30))
def d9(): p = base("#f0605c"); return p.ink("#4d1746", *[poly((40 + i * 100, 100), (120 + i * 100, 100), (106 + i * 100, 330), (54 + i * 100, 330)) for i in range(3)]).ink("#ffd24a", *[oval(80 + i * 100, 100, 42, 14) for i in range(3)], *[poly((56 + i * 100 + j * 17, 170), (71 + i * 100 + j * 17, 170), (63 + i * 100 + j * 17, 240)) for i in range(3) for j in range(3)])
def d10(): p = base("#ffd24a"); return p.ink("#b52f5a", *[pie(180, 130, 130, 180 + i * 36, 36) for i in (0, 2, 4)]).ink("#4d1746", *[pie(180, 130, 130, 180 + i * 36, 36) for i in (1, 3)]).ink(INK, *[seg(180 + d, 134, 180, 290, 5) for d in (-120, -60, 0, 60, 120)], rect(156, 270, 48, 48))
def d11(): p = base("#4d1746"); return p.ink("#f0605c", *[pie(180, 180, 150, i * 45, 22.5) for i in range(8)]).ink("#ffd24a", line(oval(180, 180, 156), 14), *[oval(180 + 156 * math.cos(i * .785), 180 + 156 * math.sin(i * .785), 20) for i in range(8)], oval(180, 180, 34))
def d12(): p = base("#3b2a6b"); return p.ink("#8a5cc4", oval(180, 330, 190)).ink("#7ff0d8", oval(250, 96, 46)).ink("#26164a", pie(130, 160, 56, 180, 180), rect(74, 156, 112, 16)).ink("#ff7f8f", *[oval(100 + i * 30, 184, 9) for i in range(3)])
def d13(): p = base("#c2559b"); [p.ink("#26164a", line(move(oval(180, 180, 150, 54), 0, 0, a, 1, 180, 180), 10)) for a in (0, 60, 120)]; return p.ink("#7ff0d8", oval(180, 180, 34), *[oval(180 + 150 * math.cos(math.radians(a)), 180 + 150 * math.sin(math.radians(a)), 17) for a in (0, 60, 120, 180, 240, 300)])
def d14(): p = base("#26164a"); return p.ink("#c2559b", poly((-10, 330), (240, 100), (270, 136), (20, 380))).ink("#ffd24a", poly((-10, 250), (236, 96), (262, 128), (-10, 340))).ink(CREAM, star(258, 104, 66, 5, .46))
def d15(): p = base("#e0873a"); return p.ink(CREAM, poly((20, 100), (340, 180), (130, 200)), poly((130, 200), (340, 180), (160, 290))).ink("#7a1f2e", *[seg(60 + i * 14, 118 + i * 12, 250 - i * 14, 164 + i * 4, 4) for i in range(5)]).ink("#5e1428", poly((130, 200), (230, 190), (148, 246)))
def d16(): p = base(CREAM); return keys(p, 0, 190, 360, 180, 8).ink(RED, rect(0, 40, 360, 26), rect(0, 90, 240, 26), rect(0, 140, 120, 26))
def d17(): p = base("#7a1f2e"); p.ink("#a8323a", *[pie(180, 200, 330, i * 24, 12) for i in range(15)]); disc(p, 180, 200, 130, GOLD); return p
def jam(): p = base(TEAL); horn(p, 70, 250, 1.1, -34, GOLD); return p.ink(INK, oval(80, 90, 40), oval(290, 290, 34)).ink(RED, move(rect(230, 60, 80, 80), 0, 0, 14, 1, 270, 100))
NAMES = ["square-one", "uptown-hop", "corner-cut", "sand-samba", "coconut-clave", "high-tide", "blue-corner", "midnight-spin", "last-train", "hot-pepper", "cha-cha-chute", "merry-go-bang", "moon-base", "orbit", "comet-tail", "paper-chase", "hot-type", "jitterbox", "jam"]
ALL = [d0, d1, d2, d3, d4, d5, d6, d7, d8, d9, d10, d11, d12, d13, d14, d15, d16, d17, jam]
WHO = {0: ("skip", 200, 96, 8), 17: ("skip", 150, 105, 125)}
def draw(i):
    im = ALL[i]().done(200 + i, clip=rect(0, 0, N, N)); out = Image.new("RGBA", (N, N), CREAM); out.alpha_composite(im)
    if i in WHO: n, s, x, y = WHO[i]; out.alpha_composite(skips.draw(n).resize((s, s), Image.LANCZOS), (x if i else 80, y if i else 78))
    return out
