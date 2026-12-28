"""Synthesises every sound effect into app/src/main/assets/sounds: crystal, stone, earth, ice and fire. Needs numpy.

What is tuned is in C, so that the game can play it in the key of the music.
"""
import pathlib, wave
import numpy as np

RATE = 32000
OUT = pathlib.Path(__file__).resolve().parent.parent / "app/src/main/assets/sounds"
C = 523.25

def t(s): return np.arange(int(RATE * s)) / RATE
def ends(x, a=.002, r=.02):
    a, r = max(1, int(RATE * a)), max(1, int(RATE * r)); x = x.copy(); x[:a] *= np.linspace(0, 1, a); x[-r:] *= np.linspace(1, 0, r); return x
def crystal(f, s, soft=1.0):
    """A small bar of stone, struck: like a celesta, with a glint on top."""
    x = t(s); return ends(sum(a * np.sin(2 * np.pi * f * k * x + p) * np.exp(-d * x) for k, a, d, p in ((1, 1, 6, 0), (2.0, .32, 9, .4), (3.93, .30 * soft, 17, 0), (6.8, .14 * soft, 30, 1), (9.6, .08 * soft, 45, 2)) if f * k < RATE / 2.3))
def noise(s, low=0.0, high=1.0, seed=1):
    """Noise between two parts of the spectrum, 1 being the highest there is."""
    n = int(RATE * s); f = np.fft.rfft(np.random.default_rng(seed).standard_normal(n)); k = np.linspace(0, 1, len(f)); f *= 1 / (1 + (k / max(high, 1e-4)) ** 6) * (1 - 1 / (1 + (k / max(low, 1e-4)) ** 6)); y = np.fft.irfft(f, n); return y / np.abs(y).max()
def shape(x, *points): n = len(x); return x * np.interp(np.arange(n), [n * p for p, _ in points], [v for _, v in points])
def slide(fs, s): return np.sin(2 * np.pi * np.cumsum(np.interp(t(s), np.linspace(0, s, len(fs)), fs)) / RATE)
def plus(*xs):
    y = np.zeros(max(map(len, xs)))
    for x in xs: y[:len(x)] += x
    return y
def later(x, s): return np.concatenate([np.zeros(int(RATE * s)), x])
def run(steps, gap, s, f=C, **how): return plus(*[later(crystal(f * 2 ** (k / 12), s, **how), i * gap) for i, k in enumerate(steps)])
def horn(f, s): x = t(s); return ends(sum(np.sin(2 * np.pi * f * k * x + .15 * np.sin(33 * x)) / k ** 1.5 for k in range(1, 8)) * np.interp(x, [0, .04, s * .6, s], [0, 1, .7, 0]), .01, .05)
def thud(f, s, d=14): x = t(s); return np.sin(2 * np.pi * np.cumsum(f * (1 + 1.6 * np.exp(-x * 34))) / RATE) * np.exp(-d * x)
def crumbs(s, n, low, high, seed, ring=60):
    """Many small knocks, one after another."""
    r = np.random.default_rng(seed); y = np.zeros(int(RATE * s))
    for _ in range(n):
        at = int(r.random() ** 1.6 * len(y) * .8); x = t(.05); f = r.uniform(low, high); k = np.sin(2 * np.pi * f * x) * np.exp(-ring * r.uniform(.7, 1.8) * x) * r.uniform(.3, 1) * (1 - at / len(y)); y[at:at + len(k)] += k[:len(y) - at]
    return y
def room(x, s=.5, wet=.22, seed=3):
    """The echo of a cave."""
    n = int(RATE * s); ir = np.random.default_rng(seed).standard_normal(n) * np.exp(-6 * np.linspace(0, 1, n)); ir /= np.sqrt((ir ** 2).sum()); m = len(x) + n; k = 2 ** int(np.ceil(np.log2(m)))
    y = np.fft.irfft(np.fft.rfft(x, k) * np.fft.rfft(ir, k), k)[:m]; return ends(plus(x, y * wet), .0005, .08)

SOUNDS = {
    "swap": (plus(shape(noise(.13, .05, .3), (0, 0), (.4, 1), (1, 0)) * .5, .5 * crystal(C * 2, .12)), .24),
    "nope": (plus(thud(190, .12, 30), later(thud(150, .14, 28), .09)), .4),
    "match": (room(plus(crystal(C, .6), .5 * crystal(C * 2, .5), .12 * shape(noise(.1, .3, .9), (0, 1), (1, 0)))), .5),
    "made": (room(run((0, 7, 12, 16, 19), .045, .6), .7, .3), .42),
    "beam": (room(plus(shape(noise(.45, .08, .55, 4), (0, 0), (.06, 1), (1, 0)) * .5, ends(slide([C * 3, C * 1.5, C], .4), .003, .2) * .4, .5 * crystal(C * 2, .5)), .6, .3), .5),
    "burst": (room(plus(thud(62, .7, 7) * 1.1, shape(noise(.6, .0, .12, 5), (0, 1), (.2, .5), (1, 0)) * .8, .35 * crumbs(.6, 40, 1500, 5200, 6)), .8, .35), .75),
    "prism": (room(run((0, 4, 7, 11, 12, 16, 19, 23, 24), .055, .8), 1.0, .4), .5),
    "crack": (room(plus(crumbs(.35, 34, 2200, 7200, 7, 110), .5 * shape(noise(.12, .4, 1, 8), (0, 1), (1, 0)))), .42),
    "dig": (plus(shape(noise(.22, .01, .13, 9), (0, 0), (.12, 1), (1, 0)) * .8, .35 * crumbs(.24, 16, 300, 1300, 10, 90)), .38),
    "chip": (room(plus(thud(240, .1, 40), .6 * crumbs(.16, 10, 900, 2800, 11, 100))), .45),
    "break": (room(plus(thud(110, .3, 16), .9 * crumbs(.5, 50, 350, 1900, 12, 60), .5 * shape(noise(.3, .0, .2, 13), (0, 1), (1, 0)))), .55),
    "douse": (shape(noise(.6, .12, .8, 14), (0, 0), (.05, 1), (.3, .5), (1, 0)), .3),
    "spread": (shape(noise(.6, .0, .07, 15) * (1 + .5 * np.sin(2 * np.pi * 17 * t(.6))), (0, 0), (.4, 1), (1, 0)), .5),
    "land": (plus(.8 * crystal(C * 3, .07), .5 * thud(300, .05, 60)), .16),
    "geode": (room(plus(run((0, 7, 12, 16, 19, 24), .07, 1.0), .5 * horn(C / 2, .9), .4 * crumbs(.3, 24, 1800, 5000, 16)), 1.0, .4), .55),
    "treasure": (room(plus(horn(C / 2, .16), later(horn(C / 2, .16), .17), later(horn(C / 2 * 1.3348, .16), .34), later(horn(C * .75, .8), .51), .4 * later(horn(C / 2, .8), .51), .6 * later(run((12, 16, 19, 24, 28), .06, .8), .55)), 1.0, .35), .6),
    "loot": (room(plus(crystal(C * 2.378, .1), later(crystal(C * 3.175, .5), .07))), .38),
    "shuffle": (plus(crumbs(.6, 60, 1400, 4200, 17, 80), .3 * shape(noise(.6, .1, .5, 18), (0, 0), (.5, 1), (1, 0))), .4),
    "charged": (room(plus(ends(slide([260, 420, 380], .16), .02, .05) * .7, later(ends(slide([340, 620, 560], .2), .02, .08), .17) * .7, later(crystal(C * 2, .5), .34))), .42),
    "thump": (room(plus(thud(52, .8, 6) * 1.2, later(thud(85, .4, 12), .06), .7 * crumbs(.7, 60, 250, 1500, 19, 50), .6 * shape(noise(.6, .0, .10, 20), (0, 1), (1, 0))), .8, .3), .8),
    "deeper": (room(plus(shape(noise(.6, .0, .05, 21), (0, 0), (.3, 1), (1, 0)), later(run((0, 7), .09, .5), .1) * .5, .3 * crumbs(.5, 26, 300, 900, 22))), .5),
    "cash": (crystal(C * 2, .3), .3),
    "goal": (room(plus(horn(C / 2, .2), later(horn(C * .63, .2), .15), later(horn(C * .75, .2), .30), later(plus(horn(C, 1.0), .7 * horn(C * .63, 1.0), .6 * horn(C * .75, 1.0)), .46), .6 * later(run((0, 4, 7, 12, 16, 19, 24), .06, .9), .5)), 1.2, .35), .6),
    "over": (room(plus(horn(C * .75, .3), later(horn(C * .667, .3), .26), later(horn(C / 2, .8), .52)), .9, .3), .42),
    "star": (room(plus(crystal(C * 2, .8), .6 * later(crystal(C * 3, .7), .05), .4 * later(crystal(C * 4, .6), .1)), .8, .3), .45),
    "tap": (plus(.6 * crystal(C * 1.5, .09), thud(320, .05, 70)), .28),
}

if __name__ == "__main__":
    OUT.mkdir(parents=True, exist_ok=True)
    for name, (x, level) in SOUNDS.items():
        x = ends(x / np.abs(x).max() * level, .0005, .01)
        with wave.open(str(OUT / f"{name}.wav"), "wb") as w:
            w.setnchannels(1); w.setsampwidth(2); w.setframerate(RATE); w.writeframes((x * 32767).astype("<i2").tobytes())
