"""Paints the Smudges, their bosses, what helps Dab, and what grows on the hills. Give it parts of names to paint only those."""
import random, sys
from wash import *

GREY = 0x6C6A86; DEEP = 0x3F3D5C; MUD = 0x8A7560
THINGS = {}
def thing(name, w, h): return lambda f: THINGS.__setitem__(name, (w, h, f)) or f

def smudge(s, ring, colour=GREY, k=1.1, w=3.4): s.body(path(ring)); s.wash(ring, colour, k, edge=1.3, vary=.6); s.bloom(sum(p[0] for p in ring) / len(ring) - 12, sum(p[1] for p in ring) / len(ring) - 14, max(p[0] for p in ring) * .16, k=.45); s.outline(ring, w)
def brow(s, x, y, r, tilt): s.line([(x - r, y - r * tilt), (x, y - 1), (x + r, y + r * tilt)], 3.6)
def frown(s, x, y, w): s.line(curve([(x - w, y + w * .35), (x, y - w * .15), (x + w, y + w * .35)], False), 3.0)
def teeth(s, x, y, w, h, n=5):
    m = curve([(x - w, y - h * .3), (x, y - h * .55), (x + w, y - h * .3), (x + w * .8, y + h * .5), (x, y + h * .8), (x - w * .8, y + h * .5)]); s.body(path(m)); s.wash(m, 0x2A1C36, 1.3, rough=.6)
    s.white(path(*[[(x - w * .8 + i * w * 1.6 / n, y - h * .42), (x - w * .8 + (i + 1) * w * 1.6 / n, y - h * .42), (x - w * .8 + (i + .5) * w * 1.6 / n, y + h * .05)] for i in range(n)])); s.outline(m, 2.8)
def cross(s, x, y, r): s.line([(x - r, y - r), (x + r, y + r)], 5, taper=False); s.line([(x + r, y - r), (x - r, y + r)], 5, taper=False)

# ---- The Smudges

@thing("foe/blot", 150, 138)
def blot(s):
    ring = curve([(12, 116), (22, 84), (32, 40), (58, 20), (84, 16), (112, 30), (124, 66), (130, 96), (142, 118), (118, 128), (96, 120), (74, 130), (50, 121), (30, 129)]); smudge(s, ring); s.splatter(6, 6, 146, 40, 7, GREY)
    s.eye(60, 64, 14, (-.3, .1), white=True); s.eye(94, 64, 14, (-.3, .1), white=True); brow(s, 58, 42, 13, -.4 * -1); brow(s, 97, 42, 13, -.4); frown(s, 76, 95, 13)
@thing("foe/puff", 150, 144)
def puff(s):
    ring = curve([(18, 78), (20, 48), (40, 40), (52, 18), (84, 14), (102, 30), (126, 38), (132, 66), (136, 92), (114, 104), (98, 124), (68, 126), (50, 112), (26, 104)]); smudge(s, ring, 0x9A93B4, .95); [s.wash(oval(x, 88, 13, 10), 0xC9718A, .7, wet=3, edge=0) for x in (44, 108)]
    s.eye(58, 66, 13, (-.2, .1), white=True); s.eye(94, 66, 13, (-.2, .1), white=True); s.outline(oval(76, 94, 9, 11), 3); s.wash(oval(76, 94, 9, 11), DEEP, 1.2)
    for a in (-.5, 0, .5): s.line(curve([(20 - 2, 60 + a * 60), (8, 56 + a * 66), (4, 66 + a * 60)], False), 2.4, k=.6)
@thing("foe/puddle", 330, 74)
def puddle(s):
    ring = curve([(8, 50), (50, 34), (96, 38), (140, 24), (190, 34), (240, 28), (284, 40), (322, 52), (280, 64), (200, 66), (110, 68), (40, 64)]); smudge(s, ring, MUD, 1.2); s.lift(plume([(70, 46), (130, 40), (180, 44)], [2, 7, 2]), .7, 1.5); s.eye(150, 34, 11, (-.3, -.2), white=True); s.eye(180, 34, 11, (-.3, -.2), white=True); s.outline(oval(252, 46, 12, 5), 2, k=.6); s.outline(oval(80, 54, 9, 4), 2, k=.6)
@thing("foe/zap", 196, 138)
def zap(s):
    ring = curve([(12, 92), (18, 62), (46, 54), (58, 24), (98, 14), (128, 30), (152, 34), (166, 60), (186, 78), (176, 106), (140, 112), (96, 118), (48, 114)]); smudge(s, ring, 0x4E5274, 1.15); s.eye(80, 70, 14, (0, .3), white=True); s.eye(118, 70, 14, (0, .3), white=True); brow(s, 78, 48, 14, .45); brow(s, 121, 48, 14, -.45); frown(s, 100, 98, 11)
@thing("foe/bolt", 84, 420)
def bolt(s): ring = [(44, 2), (18, 120), (42, 116), (12, 236), (38, 230), (26, 416), (72, 196), (46, 204), (74, 92), (48, 98), (66, 2)]; s.body(path(ring), 1); s.wash(ring, 0xF8D23C, 1.1, edge=1.4, rough=1.1); [s.line([a, b], 3.6, taper=False) for a, b in zip(ring, ring[1:] + ring[:1])]

# ---- Bosses, each in three moods: running, hit and out of breath

def eyes(s, mood, a, b, r, look=(-.2, .1), tilt=.4):
    for i, (x, y) in enumerate((a, b)):
        if mood == 1: s.white(oval(x, y, r, r)); cross(s, x, y, r * .55)
        else: s.eye(x, y, r, look if mood == 0 else (0, .4), white=True); brow(s, x, y - r * 1.35, r * .95, (tilt if i == 0 else -tilt) * (1 if mood == 0 else -.7))
def mouth(s, mood, x, y, w, h):
    if mood == 0: teeth(s, x, y, w, h)
    elif mood == 1: s.line(curve([(x - w + i * w / 3, y + (6 if i % 2 else -6)) for i in range(7)], False), 4)
    else: m = curve([(x - w * .6, y - h * .2), (x + w * .6, y - h * .2), (x + w * .4, y + h * .4), (x - w * .4, y + h * .4)]); s.body(path(m)); s.wash(m, 0x2A1C36, 1.3); t = curve([(x - w * .25, y + h * .1), (x + w * .3, y + h * .1), (x + w * .28, y + h * .95), (x, y + h * 1.15), (x - w * .22, y + h * .9)]); s.body(path(t)); s.wash(t, 0xE77A8C, 1.1); s.outline(t, 2.6); s.outline(m, 2.8)
def legs(s, xs, y, colour, mood):
    for i, x in enumerate(xs): d = (14 if i % 2 else -10) if mood == 0 else 0; r = curve([(x - 9, y - 20), (x + 9, y - 20), (x + 10 + d * .6, y + 14), (x + 26 + d, y + 22), (x + 22 + d, y + 33), (x - 6 + d, y + 32), (x - 8 + d * .5, y + 10)]); s.body(path(r)); s.wash(r, colour, 1.3); s.outline(r, 3)
def boss(name):
    def keep(f):
        for m, q in enumerate(("run", "hit", "rest")): THINGS[f"boss/{name}-{q}"] = (340, 340, lambda s, m=m: f(s, m))
        return f
    return keep

@boss("thumb")
def thumb(s, mood):
    legs(s, (120, 208), 288, DEEP, mood); ring = curve([(64, 270), (52, 180), (66, 90), (112, 36), (170, 24), (228, 40), (268, 96), (282, 184), (268, 268), (218, 296), (164, 300), (108, 294)]); smudge(s, ring, 0x77738F, .95, 4)
    m = s.mask(path(ring))
    for i in range(9): q = 24 + i * 15; r = curve([(168 - q * .95, 260 + i * 2), (168 - q, 170 - i * 4), (168 - q * .6, 150 - q * .95), (168 + q * .1, 150 - q * 1.02), (168 + q * .75, 152 - q * .85), (168 + q * 1.02, 180 - i * 3), (168 + q * .92, 270)], False); s.wash(s.mask(path(plume(r[::6], [4, 7, 5, 7, 4]))) * m, DEEP, .75, rough=.9, edge=.4)
    f = oval(166, 176, 72, 66); s.lift(f, .75, 9); eyes(s, mood, (138, 150), (194, 150), 23); mouth(s, mood, 164, 208, 40, 26)
@boss("jar")
def jar(s, mood):
    legs(s, (116, 220), 290, 0x7A8FA0, mood); g = curve([(66, 92), (58, 130), (56, 250), (72, 296), (168, 306), (264, 296), (282, 250), (278, 130), (268, 92)]); s.body(path(g)); s.wash(g, 0xBFD6DC, .6, edge=1.2); water = curve([(62, 138), (110, 148), (170, 136), (230, 148), (274, 138), (278, 250), (262, 290), (168, 299), (76, 290), (60, 250)]); s.wash(water, MUD, 1.35, vary=.7); s.bloom(106, 262, 30); s.bloom(240, 250, 24); s.wash(oval(112, 236, 26, 20), 0x8A4F7C, .8, wet=9, edge=0); s.wash(oval(234, 212, 28, 20), 0x4F7A6A, .8, wet=9, edge=0)
    neck = curve([(74, 66), (76, 96), (168, 104), (262, 96), (264, 66), (168, 58)]); s.body(path(neck)); s.wash(neck, 0xD3E3E6, .8, edge=1.2); [s.line(curve([(76, y), (168, y + 8), (262, y)], False), 2.4, k=.7) for y in (74, 86)]
    for x0, y0, x1, y1, c in ((128, 70, 90, 6, 0xE4572E), (206, 70, 252, 12, 0x3E8FC4)): h = plume([(x0, y0), (x1, y1)], [13, 11]); s.body(path(h)); s.wash(h, 0xD9A35E, 1); s.outline(h, 3); b = plume([(x0 + (x1 - x0) * .72, y0 + (y1 - y0) * .72), (x1, y1), (x1 + (x1 - x0) * .2, y1 - 2)], [14, 20, 4]); s.body(path(b)); s.wash(b, c, 1.2); s.outline(b, 2.6)
    s.outline(g, 4); s.lift(plume([(84, 130), (78, 190), (84, 240)], [3, 12, 3]), .8, 2); f = oval(170, 196, 66, 52); s.lift(f, .55, 9); eyes(s, mood, (142, 180), (200, 180), 23); mouth(s, mood, 170, 236, 40, 25)
@boss("ring")
def ring(s, mood):
    o, i = oval(170, 170, 146, 142, wob=.02, seed=4), oval(174, 166, 92, 90, wob=.03, seed=5); band = s.mask(path(o)) - s.mask(path(i)); s.body(np.clip(band, 0, 1)); s.wash(np.clip(band, 0, 1), 0x9A6238, 1.15, edge=2.0, vary=.8); s.bloom(66, 90, 34, k=.6); s.bloom(256, 250, 30, k=.6); s.splatter(8, 8, 332, 332, 16, 0x9A6238, (2, 7)); s.outline(o, 4); s.outline(i, 3.4)
    face = oval(172, 172, 84, 80); s.body(path(face)); s.wash(face, 0xD9B48C, .8, edge=.5); eyes(s, mood, (142, 152), (202, 152), 24, tilt=.5); mouth(s, mood, 172, 208, 40, 26)
@boss("crumple")
def crumple(s, mood):
    q = random.Random(8); ring = [(170 + (132 + q.uniform(-16, 14)) * math.cos(a), 172 + (128 + q.uniform(-16, 14)) * math.sin(a)) for a in np.linspace(0, 2 * math.pi, 19)[:-1]]; s.body(path(ring)); s.wash(ring, 0xD8D3DE, .7, edge=1)
    pts = [(170 + q.uniform(20, 118) * math.cos(a), 172 + q.uniform(20, 118) * math.sin(a)) for a in np.linspace(0, 6.1, 15)]; near = lambda p, n: sorted(ring + pts, key=lambda z: math.dist(p, z))[1:n]
    for i, p in enumerate(pts): t = near(p, 5); s.wash(s.mask(path([p, t[1], t[3]])) * s.mask(path(ring)), (0x8E8AA4, 0xB9B0C4, 0xA3A9BE)[i % 3], .75, rough=.7, edge=.5); [s.line([p, z], 2.2, k=.6) for z in t[:3]]
    [s.line([a, b], 4, taper=False) for a, b in zip(ring, ring[1:] + ring[:1])]; s.line(curve([(80, 252), (120, 262), (150, 250), (196, 266)], False), 3, 0x5A6CB0); s.wash(oval(236, 86, 18, 14), 0xE4572E, .8)
    f = oval(168, 172, 74, 60); s.body(blur(s.mask(path(f)), 6), 0, .9); s.wash(f, 0xE9E4EA, .5, wet=5, edge=0); eyes(s, mood, (138, 152), (200, 152), 24); mouth(s, mood, 168, 206, 42, 26)
@boss("whiteout")
def whiteout(s, mood):
    drip = curve([(54, 210), (44, 130), (78, 62), (132, 34), (200, 32), (262, 66), (292, 134), (286, 214), (290, 276), (272, 300), (256, 270), (246, 250), (232, 290), (220, 318), (204, 292), (194, 262), (172, 268), (158, 304), (142, 312), (130, 280), (118, 256), (100, 268), (92, 298), (74, 300), (64, 262)]); s.body(path(drip)); s.wash(drip, 0xC4D6E8, .75, edge=1.5, vary=.8); s.wash(curve([(60, 200), (110, 226), (180, 222), (284, 196), (286, 280), (60, 280)]), 0x8FA9C9, .5, wet=16, edge=0); s.outline(drip, 4)
    [s.line(curve([(x, y), (x + 5, y + 22), (x + 1, y + 40)], False), 2.4, k=.5) for x, y in ((84, 214), (182, 224), (254, 208))]; eyes(s, mood, (138, 124), (206, 124), 27); mouth(s, mood, 172, 186, 44, 28); s.lift(plume([(80, 118), (92, 84), (122, 62)], [3, 13, 3]), .9, 2)
@boss("grey")
def grey(s, mood):
    ring_ = curve([(16, 206), (22, 158), (58, 140), (66, 92), (112, 78), (136, 38), (196, 30), (232, 62), (276, 72), (292, 118), (326, 146), (330, 200), (300, 232), (250, 238), (170, 244), (82, 240), (34, 236)]); s.body(path(ring_)); s.wash(ring_, 0x545A7A, 1.05, edge=1.3, vary=.7); s.wash(curve([(20, 200), (100, 190), (240, 196), (330, 186), (320, 236), (170, 250), (40, 244)]), 0x2F3150, .7, wet=14, edge=0, fade=s.mask(path(ring_))); s.bloom(100, 120, 36); s.bloom(252, 112, 34); s.outline(ring_, 4.2)
    for i, x in enumerate((60, 98, 140, 186, 230, 276)): y = 254 + (i * 37 % 26); d = curve([(x, y), (x + 9, y + 24), (x, y + 36), (x - 9, y + 24)]); s.body(path(d)); s.wash(d, 0x7F9CC6, 1.1); s.outline(d, 2.4)
    eyes(s, mood, (138, 136), (206, 136), 27, tilt=.55); mouth(s, mood, 172, 200, 46, 26)

# ---- What helps

for i, c in enumerate((0xE4572E, 0xF2B632, 0x3E8FC4, 0x5FA85A, 0xA05FB8)):
    @thing(f"item/drop{i}", 66, 84)
    def drop(s, c=c): r = curve([(33, 6), (46, 32), (57, 52), (50, 72), (33, 79), (16, 72), (9, 52), (20, 32)]); s.body(path(r)); s.wash(r, c, 1.1, edge=1.3, rim=4); s.white(plume([(20, 58), (22, 46), (28, 38)], [2, 6, 2]), .85); s.outline(r, 2.8)
@thing("item/sun", 150, 150)
def sun(s):
    q = random.Random(2)
    for i in range(12): a = i * math.pi / 6 + .1; r = plume([(75 + 47 * math.cos(a), 75 + 47 * math.sin(a)), (75 + (64 + 6 * (i % 2)) * math.cos(a), 75 + (64 + 6 * (i % 2)) * math.sin(a))], [13, 4]); s.body(path(r)); s.wash(r, 0xF29A2E, 1.1); s.outline(r, 2.2, k=.8)
    d = oval(75, 75, 42, wob=.02, seed=3); s.body(path(d)); s.wash(d, 0xFAC934, 1.15, edge=.5); s.wash(oval(82, 88, 34, 26), 0xF08A2A, .5, wet=8, edge=0); s.outline(d, 3.2); s.eye(62, 70, 6); s.eye(89, 70, 6); s.line(curve([(63, 86), (76, 95), (89, 86)], False), 3); [s.wash(oval(x, 83, 7, 5), 0xE8604A, .7, wet=2, edge=0) for x in (52, 99)]
@thing("item/kite", 170, 190)
def kite(s):
    a, b, c, d, m = (92, 6), (150, 66), (74, 134), (30, 52), (90, 62)
    for tri, col in (((a, b, m), 0xF2B632), ((b, c, m), 0xE4572E), ((c, d, m), 0x3E8FC4), ((d, a, m), 0x5FA85A)): s.body(path(tri)); s.wash(list(tri), col, 1.05, rough=1)
    [s.line([p, q], 3.4, taper=False) for p, q in ((a, b), (b, c), (c, d), (d, a))]; s.line([a, c], 2.4); s.line([d, b], 2.4); t = curve([c, (58, 152), (78, 168), (52, 186)], False); s.line(t, 2.8)
    for (x, y), col in (((62, 150), 0xE4572E), ((70, 170), 0xF2B632)): r = path([(x - 11, y - 6), (x, y), (x - 11, y + 7)], [(x + 11, y - 6), (x, y), (x + 11, y + 7)]); s.body(r); s.wash(r, col, 1.2, rough=.7)
@thing("item/beam", 170, 150)
def beam(s):
    for i in range(9): a = -math.pi + i * math.pi / 8; r = plume([(85 + 44 * math.cos(a), 78 + 44 * math.sin(a)), (85 + 68 * math.cos(a), 78 + 68 * math.sin(a))], [12, 4]); s.body(path(r)); s.wash(r, 0xF7B733, 1.1); s.outline(r, 2.2, k=.7)
    d = oval(85, 78, 38); s.body(path(d)); s.wash(d, 0xFAC934, 1.1); s.outline(d, 3); s.eye(73, 66, 5); s.eye(98, 66, 5); cl = curve([(18, 120), (24, 96), (50, 94), (66, 78), (96, 82), (112, 94), (142, 92), (154, 116), (138, 134), (84, 138), (34, 136)]); s.body(path(cl)); s.wash(cl, 0xBFE0EE, .7, edge=1.4); s.outline(cl, 3.2)
@thing("item/shroom", 216, 150)
def shroom(s):
    st = curve([(86, 78), (130, 78), (140, 142), (76, 142)]); s.body(path(st)); s.wash(st, 0xF0DFC0, .9); s.outline(st, 3.2); cap = curve([(10, 82), (28, 38), (74, 10), (140, 10), (186, 36), (206, 80), (160, 94), (108, 97), (54, 94)]); s.body(path(cap)); s.wash(cap, 0xDE4A3A, 1.15, edge=1.2); [s.white(oval(x, y, r, r * .8, wob=.05, seed=int(x)), .93) for x, y, r in ((62, 44, 13), (112, 30, 16), (158, 52, 13), (92, 72, 9), (36, 72, 8), (184, 76, 7))]; s.outline(cap, 3.6); s.eye(98, 114, 5); s.eye(119, 114, 5); s.line(curve([(102, 126), (109, 130), (116, 126)], False), 2.4)
@thing("item/wisp", 260, 120)
def wisp(s):
    for y, a, l in ((26, 16, 200), (62, 6, 240), (96, 40, 210)): t = [(a, y + 8), (a + l * .3, y), (a + l * .62, y + 10), (a + l * .84, y - 2), (a + l * .82, y - 20), (a + l * .68, y - 14)]; s.wash(plume(t, [2, 9, 8, 6, 5, 2]), 0x7FB4CF, .8, rough=.9, edge=.7)
@thing("item/home", 560, 640)
def home(s):
    trunk = curve([(168, 630), (196, 540), (190, 420), (160, 330), (240, 300), (330, 310), (400, 340), (372, 430), (374, 540), (408, 630), (330, 618), (240, 620)]); s.body(path(trunk)); s.wash(trunk, 0x9C7450, 1.05, edge=1.3, vary=.7); [s.line(curve([(x, 600), (x + 6, 520), (x - 5, 440), (x + 4, 370)], False), 2.6, k=.5) for x in (212, 236, 338, 358)]; s.outline(trunk, 4.5)
    for i, (x, y, r, c) in enumerate(((150, 250, 118, 0x6E9E4C), (410, 256, 116, 0x5F9450), (210, 140, 112, 0x86B254), (350, 132, 112, 0x7AAA50), (282, 214, 128, 0x95BD5A))): b = oval(x, y, r, r * .84, wob=.06, seed=i, n=18); s.body(path(b)); s.wash(b, c, .95, edge=1.1, vary=.7); s.bloom(x - 30, y - 26, r * .4, k=.4); s.outline(b, 3.2, k=.85); [s.line(curve([(x + dx, y + dy), (x + dx + 9, y + dy + 9), (x + dx + 19, y + dy)], False), 2.2, k=.5) for dx, dy in ((-60, 10), (20, 40), (30, -40), (-30, -50))]
    door = curve([(238, 604), (236, 500), (252, 458), (284, 444), (316, 458), (332, 500), (330, 604)]); s.body(path(door)); s.wash(door, 0xE4572E, 1.1); [s.line([(x, 470 if x == 284 else 486), (x, 600)], 2.2, k=.6) for x in (260, 284, 308)]; s.outline(door, 4.2); s.dot(318, 540, 6, 0xF2B632); w = oval(284, 388, 30, 30); s.body(path(w)); s.wash(w, 0xFAD45A, 1.1); s.outline(w, 4); s.line([(284, 360), (284, 416)], 3); s.line([(256, 388), (312, 388)], 3)
    lamp = oval(398, 452, 18, 24); s.line(curve([(366, 418), (388, 412), (398, 428)], False), 4); s.body(path(lamp)); s.wash(lamp, 0xFAC934, 1.2); s.outline(lamp, 3.2)
    for i, (x, c) in enumerate(((60, 0xE4572E), (110, 0xF2B632), (456, 0x3E8FC4), (506, 0xE4572E))): s.line(curve([(x, 636), (x + 4, 600), (x, 572)], False), 3, 0x5F8A40); f = oval(x, 562, 16, 14, wob=.15, seed=i, n=9); s.body(path(f)); s.wash(f, c, 1.1); s.outline(f, 2.4)
for i in range(4):
    @thing(f"bit/splat{i}", 96, 96)
    def splat(s, i=i): q = random.Random(i + 3); s.wash(path(oval(48, 48, 20 + 3 * i, 19, wob=.28, seed=i, n=13), *[oval(48 + d * math.cos(a), 48 + d * math.sin(a), r, n=8) for d, a, r in ((q.uniform(24, 40), q.uniform(0, 6.3), q.uniform(2, 5.5)) for _ in range(9))]), 0x101010, 1.0, edge=1.2, vary=.5)

if __name__ == "__main__":
    import scenery; THINGS.update(scenery.THINGS)
    from multiprocessing import Pool
    names = [n for n in THINGS if not sys.argv[1:] or any(a in n for a in sys.argv[1:])]
    def paint(n): w, h, f = THINGS[n]; s = Sheet(w, h, paint=not n.endswith("-pencil")); s.seed = sum(map(ord, n.replace("-pencil", ""))); f(s); return s.save(n)
    globals()["paint"] = paint
    import multiprocessing as mp
    with mp.get_context("fork").Pool(4) as p: made = p.map(paint, names)
    sheet(made, "/tmp/things.png", 8, cell=200)
