"""What stands on the hills. Each is drawn once in pencil and once in paint, line for line the same."""
import random
from wash import *

THINGS = {}
def stands(name, w, h):
    def keep(f): THINGS[f"scenery/{name}"] = (w, h, f); THINGS[f"scenery/{name}-pencil"] = (w, h, f); return f
    return keep

def part(s, ring, colour, k=1.0, w=3.0, **how): s.body(path(ring)); s.wash(ring, colour, k, **how); s.outline(ring, w)
def stem(s, pts, colour, w=4): s.line(curve(pts, False), w, colour if s.paint else PENCIL)
def grass(s, x0, x1, y, colour, n=9, high=26, seed=1):
    q = random.Random(seed)
    for i in range(n): x = x0 + (x1 - x0) * (i + q.random()) / n; h = high * q.uniform(.6, 1.15); stem(s, [(x, y), (x + q.uniform(-3, 3), y - h * .6), (x + q.uniform(-10, 10), y - h)], colour, 3.4)
def tree(s, x, y, w, h, colour, trunk=0x8E6A4A, seed=0): t = plume([(x, y), (x + 3, y - h * .4)], [w * .16, w * .10]); part(s, t, trunk); c = oval(x, y - h * .64, w / 2, h * .36, wob=.07, seed=seed, n=15); part(s, c, colour, edge=1.2, vary=.7); s.bloom(x - w * .12, y - h * .72, w * .2); [s.line(curve([(x + a, y - h * .6 + b), (x + a + 7, y - h * .6 + b + 6), (x + a + 14, y - h * .6 + b)], False), 2, k=.5) for a, b in ((-w * .22, 8), (w * .06, 14), (w * .02, -h * .14))]
def fir(s, x, y, w, h, colour, snow=False):
    part(s, plume([(x, y), (x, y - h * .25)], [w * .14, w * .12]), 0x7A5C46)
    for i in range(3): b, t, q = y - h * (.12 + .25 * i), y - h * (.52 + .24 * i), w * (.5 - .12 * i); r = curve([(x - q, b), (x - q * .4, (b + t) / 2), (x, t), (x + q * .4, (b + t) / 2), (x + q, b), (x + q * .4, b + 6), (x, b + 2), (x - q * .4, b + 7)]); part(s, r, colour, edge=1.2); (s.white(curve([(x - q * .4, (b + t) / 2), (x, t), (x + q * .4, (b + t) / 2), (x + q * .1, (b + t) / 2 - 3), (x - q * .1, (b + t) / 2 + 5)]), .9) if snow else None)

@stands("poppies-0", 170, 130)
def _(s):
    grass(s, 20, 150, 126, 0x5E8F45, 10)
    for i, (x, y) in enumerate(((42, 44), (86, 28), (130, 52))): stem(s, [(x + 4, 126), (x + 2, 86), (x, y)], 0x5E8F45); part(s, oval(x, y, 24, 18, wob=.14, seed=i + 3, n=9), 0xE2402E, 1.1); s.dot(x, y + 2, 6, 0x2A2030 if s.paint else PENCIL)
@stands("poppies-1", 210, 260)
def _(s): tree(s, 105, 254, 170, 250, 0x7FB04E, seed=2)
@stands("poppies-2", 200, 110)
def _(s): part(s, curve([(8, 104), (14, 62), (48, 40), (84, 24), (124, 30), (160, 48), (190, 72), (194, 104)]), 0x6FA24A, edge=1.2, vary=.7); [part(s, oval(x, y, 8, wob=.1, seed=x, n=8), 0xFFF3DC if x % 2 else 0xF2B632, w=2) for x, y in ((49, 66), (90, 48), (133, 62), (164, 84), (75, 84))]
@stands("poppies-3", 230, 150)
def _(s): [part(s, plume([(x, 146), (x, 58)], [15, 13]), 0xD9B98C) for x in (28, 114, 200)]; [part(s, plume([(6, y), (115, y - 3), (224, y + 2)], [12, 13, 12]), 0xE3C79C) for y in (80, 112)]; grass(s, 10, 220, 148, 0x5E8F45, 12, 22)
@stands("lakes-0", 150, 210)
def _(s): grass(s, 20, 130, 206, 0x4F9A7A, 9, 90, 3); [(stem(s, [(x, 206), (x + 4, 130), (x + 2, y + 20)], 0x4F9A7A), part(s, plume([(x + 2, y + 34), (x + 3, y - 18)], [15, 17, 13]), 0x8E5A3A, 1.2)) for x, y in ((46, 60), (84, 34), (112, 78))]
@stands("lakes-1", 240, 250)
def _(s): part(s, plume([(120, 246), (112, 170), (124, 100)], [30, 22, 16]), 0x8E6A4A); part(s, oval(122, 78, 92, 60, wob=.06, seed=3, n=16), 0x9CC46A, edge=1.1); [stem(s, [(x, 90 + abs(x - 122) * .1), (x + (x - 122) * .12, 150), (x + (x - 122) * .1, 190 + (x * 7 % 30))], 0x7FAE5A, 6) for x in range(38, 212, 15)]
@stands("lakes-2", 190, 120)
def _(s): stem(s, [(96, 118), (98, 96), (95, 70)], 0x4F9A7A, 6); [part(s, moved(curve([(95, 82), (77, 54), (95, 14), (113, 54)]), turn=a, ox=95, oy=84), c, .9) for a, c in ((-1.15, 0xF3B7CF), (1.15, 0xF3B7CF), (-.6, 0xEE94B8), (.6, 0xEE94B8), (0, 0xF7C8DA))]; grass(s, 30, 160, 118, 0x4F9A7A, 7, 22)
@stands("lakes-3", 220, 150)
def _(s): part(s, curve([(8, 144), (20, 100), (60, 84), (92, 104), (100, 144)]), 0xA9B4BC); part(s, curve([(80, 146), (92, 70), (142, 48), (190, 78), (212, 144)]), 0xB9C2C4); s.wash(curve([(96, 80), (140, 52), (184, 78), (150, 84)]), 0x7FB08A, .9); grass(s, 30, 200, 146, 0x4F9A7A, 7, 20)
@stands("wood-0", 210, 270)
def _(s): tree(s, 105, 264, 178, 258, 0xDE8A3A, 0x6E4E3C, 5)
@stands("wood-1", 130, 120)
def _(s): [(part(s, plume([(x, 116), (x + 2, y + 10)], [15, 11]), 0xEFE0C6), part(s, curve([(x - r, y + 12), (x - r * .6, y - r * .6), (x, y - r * .95), (x + r * .7, y - r * .55), (x + r, y + 12), (x, y + 17)]), 0xB9764A, 1.1)) for x, y, r in ((44, 56, 36), (92, 82, 24))]
@stands("wood-2", 190, 130)
def _(s): part(s, curve([(10, 124), (18, 78), (30, 48), (92, 40), (160, 46), (174, 80), (182, 124)]), 0x8E6A4A, edge=1.2); part(s, oval(96, 48, 68, 17), 0xE2C49A); s.outline(oval(96, 48, 42, 10), 2, k=.6); s.outline(oval(96, 48, 18, 5), 2, k=.6); grass(s, 6, 186, 126, 0xA9803A, 8, 24)
@stands("wood-3", 170, 120)
def _(s): [(stem(s, [(85 + d * .2, 118), (85 + d * .6, 80), (85 + d, 44 + abs(d) * .4)], 0x9C6B2E, 4), [part(s, oval(85 + d * k + e * 8, 118 - (74 - abs(d) * .4) * k, 11, 5.5, .5 * e), 0xC9803A, w=1.8) for k in (.5, .7, .9) for e in (-1, 1)]) for d in (-54, -20, 22, 56)]
@stands("mills-0", 280, 430)
def _(s):
    part(s, curve([(84, 424), (104, 250), (112, 172), (168, 172), (178, 250), (198, 424), (140, 428)]), 0xF4E6D2, .9); part(s, curve([(100, 178), (118, 138), (140, 124), (164, 138), (182, 178), (140, 186)]), 0xD8574A, 1.1); part(s, curve([(120, 424), (120, 372), (141, 356), (162, 372), (162, 424)]), 0x4A7FA8, 1.1); part(s, oval(141, 270, 14, 17), 0x8FC0D6)
@stands("mills-1", 180, 140)
def _(s): q = random.Random(4); grass(s, 14, 166, 136, 0x7A9A58, 12, 40, 6); [part(s, oval(q.uniform(20, 160), q.uniform(52, 108), 9, 8, wob=.12, seed=i, n=8), (0xC06FB8, 0xE48AB4)[i % 2], 1, 1.9) for i in range(17)]
@stands("mills-2", 170, 200)
def _(s): [(stem(s, [(x, 196), (x + 6, 120), (x + 14, y)], 0x9A9A5A), part(s, plume([(x + 10, y + 34), (x + 18, y), (x + 34, y - 24)], [6, 22, 3]), 0xEBD7A8)) for x, y in ((40, 70), (78, 40), (112, 84))]; grass(s, 20, 150, 196, 0x9A9A5A, 9, 60, 8)
@stands("mills-3", 200, 210)
def _(s): part(s, plume([(100, 206), (98, 60)], [15, 11]), 0xB9895C); part(s, curve([(104, 56), (170, 44), (192, 62), (170, 84), (104, 80)]), 0xE8704A, 1.1); [s.white(plume([(x, 47), (x + 2, 82)], [9, 9]), .85) for x in (128, 158)]; grass(s, 50, 150, 206, 0x7A9A58, 6, 24)
@stands("snow-0", 210, 290)
def _(s): fir(s, 105, 284, 190, 280, 0x4F8A8E, True)
@stands("snow-1", 170, 220)
def _(s): part(s, oval(85, 170, 58, 48, wob=.03, seed=1), 0xDCE9F4, .8, edge=1.3); part(s, oval(85, 94, 40, 36, wob=.03, seed=2), 0xE4EEF7, .8, edge=1.3); part(s, curve([(50, 64), (54, 58), (118, 58), (122, 64), (86, 68)]), 0x3F4A6E); part(s, [(62, 60), (64, 22), (108, 22), (110, 60)], 0x3F4A6E); s.dot(72, 88, 4.5, INK if s.paint else PENCIL); s.dot(99, 88, 4.5, INK if s.paint else PENCIL); part(s, [(84, 96), (120, 102), (84, 106)], 0xEE8A3A, w=2.4); part(s, plume([(48, 124), (86, 134), (124, 122)], [13, 15, 13]), 0xD8484A); part(s, plume([(110, 126), (120, 164)], [14, 16]), 0xD8484A)
@stands("snow-2", 200, 120)
def _(s): part(s, curve([(8, 114), (24, 66), (66, 42), (104, 58), (150, 34), (186, 70), (194, 114)]), 0xA9BAD0, edge=1.1); s.white(curve([(22, 72), (66, 38), (104, 54), (150, 30), (188, 72), (150, 58), (110, 76), (70, 60)]), .92); s.line(curve([(22, 72), (66, 40), (104, 56), (150, 32), (188, 72)], False), 3)
@stands("snow-3", 150, 170)
def _(s): stem(s, [(76, 166), (72, 110), (80, 50)], 0x6A5A6E, 7); [stem(s, [(76, y), (76 + d * .6, y - 18), (76 + d, y - 30)], 0x6A5A6E, 4.5) for y, d in ((120, 44), (104, -48), (84, 36), (74, -30))]; [part(s, oval(x, y, 8, n=9), 0xD8404A, 1.1, 2) for x, y in ((120, 88), (28, 72), (112, 52), (46, 42), (80, 44), (98, 104))]
@stands("canyon-0", 180, 270)
def _(s): part(s, plume([(90, 266), (92, 150), (90, 24)], [46, 48, 50, 40]), 0x7FA35A, 1.05, edge=1.2); part(s, plume([(112, 170), (150, 166), (152, 100)], [22, 30, 26]), 0x7FA35A); part(s, plume([(70, 200), (32, 194), (32, 136)], [20, 28, 24]), 0x7FA35A); [s.line([(x, 60), (x + 1, 250)], 2, k=.5) for x in (78, 92, 105)]; part(s, oval(92, 22, 14, 11, wob=.15, n=9), 0xE8508A, 1.1)
@stands("canyon-1", 250, 190)
def _(s): part(s, curve([(10, 184), (34, 120), (40, 60), (92, 40), (150, 48), (196, 34), (214, 96), (240, 184)]), 0xD8744A, 1.05, edge=1.3); [s.wash(plume([(28, y), (120, y - 6), (228, y + 3)], [9, 12, 8]), c, .7) for y, c in ((84, 0x9C3F3A), (116, 0xE8A05A), (146, 0x9C3F3A))]
@stands("canyon-2", 170, 120)
def _(s): [part(s, moved(plume([(85, 116), (85, 70), (85, 26)], [16, 26, 3]), turn=a, ox=85, oy=118), 0x6FA08A, 1) for a in (-1.15, 1.15, -.75, .75, -.36, .36, 0)]
@stands("canyon-3", 190, 230)
def _(s): part(s, plume([(96, 226), (84, 150), (112, 84)], [28, 20, 12]), 0x8A5240); [part(s, plume([(98, 120), (98 + d * .5, 92 - abs(d) * .1), (98 + d, 60 + abs(d) * .2)], [12, 9, 5]), 0x8A5240) for d in (-60, 58)]; [part(s, oval(x, y, 36, 21, wob=.08, seed=x, n=11), 0xC9A23E, .95) for x, y in ((42, 58), (148, 60), (100, 34))]
@stands("sails", 330, 330)
def _(s):
    for k in range(4): f = lambda p: moved(p, turn=k * math.pi / 2 + .3, ox=165, oy=165); part(s, f([(161, 160), (161, 14), (169, 14), (169, 160)]), 0x9C6B46); part(s, f([(171, 136), (171, 18), (208, 24), (206, 130)]), 0xFBF0DC, .8); [s.line(f([(171, y), (207, y + 2)]), 2, k=.6) for y in (46, 76, 106)]
    part(s, oval(165, 165, 13), 0xD8574A, 1.2)
THINGS.pop("scenery/sails-pencil")
