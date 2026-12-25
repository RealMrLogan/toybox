"""Synthesises every sound effect into app/src/main/assets/sounds: humming tubes, zaps and little glass bells. Needs numpy."""
import pathlib, wave
import numpy as np

RATE = 22050
OUT = pathlib.Path(__file__).resolve().parent.parent / "app/src/main/assets/sounds"

def t(s): return np.arange(int(RATE * s)) / RATE
def ends(x, a=.002, r=.03): a, r = max(1, int(RATE * a)), max(1, int(RATE * r)); x = x.copy(); x[:a] *= np.linspace(0, 1, a); x[-r:] *= np.linspace(1, 0, r); return x
def shape(x, *points): n = len(x); return x * np.interp(np.arange(n), [n * p for p, _ in points], [v for _, v in points])
def way(fs, s): return np.cumsum(np.interp(t(s), np.linspace(0, s, len(fs)), fs)) / RATE
def sine(fs, s): return np.sin(2 * np.pi * way(fs, s))
def saw(fs, s, bright=8): p = way(fs, s); top = max(fs); return sum(np.sin(2 * np.pi * p * k) / k for k in range(1, bright + 1) if top * k < RATE / 2)
def noise(s, lo, hi, seed=1): n = int(RATE * s); f = np.fft.rfft(np.random.default_rng(seed).standard_normal(n)); k = np.fft.rfftfreq(n, 1 / RATE); f[(k < lo) | (k > hi)] = 0; x = np.fft.irfft(f, n); return x / np.abs(x).max()
def bell(f, s=.5, d=8): return ends(sum(a * np.sin(2 * np.pi * f * m * t(s)) * np.exp(-e * t(s)) for m, a, e in ((1, 1, d), (2.0, .35, d * 1.6), (3.01, .18, d * 2.6), (5.4, .1, d * 4)) if f * m < RATE / 2), .001, .06)
def buzz(f, s, wild=18): return saw([f, f * 1.02, f * .98], s, 14) * (.6 + .4 * np.sign(np.sin(2 * np.pi * wild * t(s))))
def plus(*xs): y = np.zeros(max(map(len, xs))); [y.__setitem__(slice(0, len(x)), y[:len(x)] + x) for x in xs]; return y
def later(x, s): return np.concatenate([np.zeros(int(RATE * s)), x])
def run(notes, gap, s=.5, how=bell): return plus(*[later(how(f, s), i * gap) for i, f in enumerate(notes)])
A, C, D, E, G = 440, 523, 587, 659, 784

SOUNDS = {
    "spark": (bell(A * 2, .16, 26), .26), "big": (plus(bell(A, .3, 13), .5 * bell(E * 2, .25, 18)), .36),
    "ring": (plus(shape(sine([300, 900, 1500], .30), (0, 0), (.6, 1), (1, 0)), .6 * later(run((A * 2, E * 2), .05, .4), .16)), .46),
    "sign": (plus(shape(buzz(120, .55, 27), (0, 1), (.2, .1), (.3, .9), (.42, .1), (.55, .8), (1, 0)) * .5, later(run((A, C, E, A * 2, E * 2), .06, .8), .26)), .58),
    "catch": (plus(shape(noise(.16, 600, 6000, 3), (0, 1), (1, 0)), later(run((E, G, C * 2), .055, .5), .05)), .54), "moth": (run((E * 2, G * 2, C * 4), .05, .4), .40),
    "pop": (plus(shape(noise(.22, 500, 5000, 4), (0, 1), (1, 0)), shape(sine([500, 90], .24), (0, 1), (1, 0))), .40),
    "ouch": (plus(shape(noise(.5, 300, 6000, 5), (0, 1), (.3, .4), (1, 0)), 1.1 * shape(saw([420, 260, 110, 60], .65, 6), (0, .9), (1, 0))), .56), "back": (shape(saw([110, 220, 440, 660], .4, 5), (0, 0), (.5, 1), (1, 0)), .34),
    "bulb": (run((C, E, G, C * 2), .05, .5), .48), "bump": (plus(sine([190, 320, 210], .16) * np.exp(-t(.16) * 12), .6 * bell(G, .3, 14)), .50),
    "hurry": (shape(plus(saw([140, 260], .26, 6), noise(.26, 800, 5000, 6) * .5), (0, 0), (.3, 1), (1, 0)), .26), "crown": (run((G, C * 2, E * 2), .08, .6), .44),
    "warn": (plus(*[later(plus(bell(E, .2, 12), bell(E * 1.19, .2, 12)), i * .24) for i in range(4)]), .40), "train": (plus(shape(plus(saw([311, 311], .7, 5), saw([370, 370], .7, 5), saw([466, 466], .7, 5)), (0, 0), (.08, 1), (.8, .8), (1, 0)), 1.2 * shape(noise(1.0, 60, 700, 7), (0, 0), (.4, 1), (1, 0))), .46),
    "puff": (shape(noise(.4, 300, 3000, 8), (0, 0), (.2, 1), (1, 0)), .44), "dash": (shape(plus(saw([90, 300], .3, 8), noise(.3, 500, 4000, 9) * .5), (0, 0), (.25, 1), (1, 0)), .46), "inhale": (shape(noise(1.5, 200, 1500, 10), (0, 0), (.8, 1), (1, 0)) + .3 * shape(sine([120, 260], 1.5), (0, 0), (.8, 1), (1, 0)), .46),
    "bosshit": (plus(shape(noise(.3, 200, 5000, 11), (0, 1), (1, 0)), sine([160, 60], .4) * np.exp(-t(.4) * 6) * 1.4, later(run((C, G, C * 2), .06, .6), .08)), .64), "bosssafe": (plus(buzz(150, .2, 40), bell(300, .2, 16)), .34),
    "bossout": (plus(*[later(shape(noise(.35, 200, 6000, 20 + i), (0, 1), (1, 0)), i * .13) for i in range(5)], later(run((C, E, G, C * 2, E * 2, G * 2, C * 4), .075, 1.0), .45)), .64),
    "dark": (shape(saw([220, 160, 70, 40], .9, 7), (0, 1), (.7, .6), (1, 0)), .42), "won": (plus(run((A, C * 2 / 2, E, A * 2, C * 2, E * 2), .085, 1.1), .4 * later(run((A * 2, E * 2, A * 4), .05, .9), .5)), .56), "lost": (plus(shape(saw([330, 294, 262, 196], .8, 4), (0, .8), (1, 0)), .5 * later(bell(196, .6, 5), .4)), .38),
    "tap": (bell(E, .12, 34), .34), "star": (plus(bell(A * 2, .8, 6), .5 * bell(E * 4, .5, 9)), .48),
}

if __name__ == "__main__":
    OUT.mkdir(parents=True, exist_ok=True)
    for name, (x, loud) in SOUNDS.items():
        x = ends(x); x = x / np.abs(x).max() * loud
        with wave.open(str(OUT / f"{name}.wav"), "wb") as f: f.setnchannels(1); f.setsampwidth(2); f.setframerate(RATE); f.writeframes((x * 32767).astype("<i2").tobytes())
    print(len(SOUNDS), "sounds")
