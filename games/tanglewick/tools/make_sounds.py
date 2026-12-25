"""Synthesises every sound effect into app/src/main/assets/sounds. Needs numpy.

The chirps of an old games console, kept soft. Each file is named after its Event in play/Run.kt; tap, buy and no are the buttons'.
"""
import pathlib, wave
import numpy as np

RATE = 22050
OUT = pathlib.Path(__file__).resolve().parent.parent / "app/src/main/assets/sounds"

def t(s): return np.arange(int(RATE * s)) / RATE
def ends(x, a=.002, r=.015): a, r = max(1, int(RATE * a)), max(1, int(RATE * r)); x = x.copy(); x[:a] *= np.linspace(0, 1, a); x[-r:] *= np.linspace(1, 0, r); return x
def pulse(f, s, fall=6, duty=.25):
    """[f] is a pitch, or several to slide through."""
    x = t(s); f = np.interp(x, np.linspace(0, s, np.size(f)), np.atleast_1d(f)); p = 2 * np.pi * np.cumsum(f) / RATE; y = np.zeros(len(x))
    for n in range(1, min(20, int(9500 / f.max())) + 1): y += np.sin(np.pi * n * duty) / n * np.cos(n * p) * np.exp(-n * .05)
    return ends(y * np.exp(-fall * x))
def tone(f, s, fall=6): x = t(s); return ends(np.sin(2 * np.pi * np.cumsum(np.interp(x, np.linspace(0, s, np.size(f)), np.atleast_1d(f))) / RATE) * np.exp(-fall * x))
def noise(s, hold=1, fall=10, seed=1): return ends(np.repeat(np.random.default_rng(seed).uniform(-1, 1, int(RATE * s) // hold + 1), hold)[:int(RATE * s)] * np.exp(-fall * t(s)))
def swell(s, hold, seed=1): return noise(s, hold, 0, seed) * np.hanning(int(RATE * s))
def mix(*parts):
    y = np.zeros(max(int(RATE * w) + len(x) for w, x, _ in parts))
    for w, x, k in parts: i = int(RATE * w); y[i:i + len(x)] += x * k
    return y
def tune(notes, gap, s=.3, fall=7, duty=.25): return mix(*[(i * gap, pulse(f, s, fall, duty), 1) for i, f in enumerate(notes)])

C, D, E, F, G, A, B, C2, D2, E2, G2, C3 = 523, 587, 659, 698, 784, 880, 988, 1047, 1175, 1319, 1568, 2093
SOUNDS = {
    "coin": (mix((0, pulse(G, .05, 4), .8), (.045, pulse(C2, .16, 14), 1)), .26),
    "rune": (mix((0, tune([C, E, G, C2, E2, G2], .06, .4, 5), 1), (.36, tone(C3, .5, 6), .4)), .46),
    "gate": (mix((0, noise(.5, 9, 4, 3), .35), (0, tone([70, 120], .5, 3), .7), (.25, tune([G, C2, E2, G2, C3], .09, .6, 4), .9)), .5),
    "chest": (mix((0, tone([190, 330], .1, 4), .5), (.1, tune([F, A, C2, F * 2], .08, .4), 1)), .46),
    "special": (tune([E, G, B, E2], .055, .3), .4),
    "boost": (mix((0, pulse([400, 1400], .28, 2), .8), (.24, pulse(G2, .25, 9), .8)), .38),
    "heart": (mix((0, tone(G, .25), 1), (.12, tone(C2, .25), 1), (.24, tone(E2, .5), 1)), .46),
    "jump": (pulse([260, 900], .24, 3, .5), .36),
    "cloak": (mix((0, swell(.55, 5, 4), .6), (0, tone([900, 420], .5, 2), .4)), .36),
    "pie": (mix((0, noise(.1, 6, 30, 5), .8), (0, tone([240, 110], .16, 10), 1), (.12, tone([500, 760], .12, 6), .35)), .44),
    "bell": (mix(*[(w, tone(f, 1.1, 3), k) for w in (0, .22) for f, k in ((E2, 1), (E2 * 2.76, .3), (E2 * 5.4, .1))]), .42),
    "bump": (mix((0, pulse([520, 120], .3, 5, .5), .8), (0, noise(.2, 8, 14, 6), .7)), .5),
    "pop": (mix((0, tone([420, 1500], .07, 2), 1), (.05, noise(.06, 2, 40, 7), .4)), .42),
    "spotted": (mix((0, pulse(B, .07, 2, .5), 1), (.09, pulse(E2, .2, 9, .5), 1)), .34),
    "ram": (mix(*[(i * .09, noise(.07, 7, 30, 8 + i), .8) for i in range(5)], (0, tone([95, 160], .5, 1), .7)), .46),
    "crash": (mix((0, noise(.4, 10, 9, 9), 1), (0, tone([150, 45], .35, 7), 1), (.25, tune([E2, C2, G2, D2], .07, .1, 12, .5), .25)), .5),
    "horn": (mix((0, pulse([196, 220, 220], .28, .5, .5), 1), (.3, pulse([262, 294, 294, 280], .6, 1.5, .5), 1)), .44),
    "throw": (tone([700, 260], .16, 5), .34),
    "splat": (mix((0, noise(.12, 5, 26, 11), 1), (0, tone([300, 140], .1, 12), .6)), .4),
    "smash": (mix((0, noise(.5, 14, 7, 12), 1), (0, tone([120, 38], .4, 6), 1.1), (.12, noise(.35, 5, 12, 13), .5)), .56),
    "burst": (mix((0, swell(.6, 4, 14), 1), (0, tone([90, 60], .5, 3), .6)), .4),
    "whirl": (mix((0, swell(.6, 2, 15), .5), (0, tone([300, 1200, 500, 1500], .6, 1.5), .6)), .4),
    "sink": (mix((0, tone([260, 120], .2, 8), 1), (.1, tone([400, 640], .08, 8), .5)), .34),
    "wake": (mix((0, pulse([82, 98, 73], .9, 1, .5), 1), (0, noise(.8, 16, 3, 16), .35)), .52),
    "clear": (mix((0, tune([C, E, G], .1, .2), .9), (.3, tune([C2, G, C2, E2], .12, .4, 5), 1), (.78, pulse(G2, .8, 3), .8), (.78, pulse(C2, .8, 3), .7), (.78, tone(C / 2, .8, 3), .8)), .5),
    "lost": (mix((0, tune([G, E, D], .18, .4, 5, .5), .8), (.54, pulse([C, 494, C], .8, 3, .5), .8), (.54, tone(C / 2, .8, 3), .7)), .42),
    "tap": (mix((0, pulse(E2, .04, 20), 1), (.03, pulse(A, .08, 24), .6)), .28),
    "buy": (mix((0, tune([C2, E2], .07, .2), .8), (.16, tune([G, C2, E2, G2, C3], .055, .4, 6), 1)), .44),
    "no": (mix((0, pulse(220, .1, 4, .5), 1), (.12, pulse(196, .16, 8, .5), 1)), .3),
}

OUT.mkdir(parents=True, exist_ok=True)
for name, (x, level) in SOUNDS.items():
    x = ends(x / np.abs(x).max() * level, .0005, .01)
    with wave.open(str(OUT / f"{name}.wav"), "wb") as w:
        w.setnchannels(1); w.setsampwidth(2); w.setframerate(RATE)
        w.writeframes((x * 32767).astype("<i2").tobytes())
