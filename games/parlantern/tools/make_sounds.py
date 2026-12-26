"""Synthesises every sound effect into app/src/main/assets/sounds: paper, wood, coins and small glass bells. Needs numpy."""
import pathlib, wave
import numpy as np

RATE = 22050
OUT = pathlib.Path(__file__).resolve().parent.parent / "app/src/main/assets/sounds"

def t(s): return np.arange(int(RATE * s)) / RATE
def ends(x, a=.002, r=.03): a, r = max(1, int(RATE * a)), max(1, int(RATE * r)); x = x.copy(); x[:a] *= np.linspace(0, 1, a); x[-r:] *= np.linspace(1, 0, r); return x
def noise(s, lo, hi, seed=1): n = int(RATE * s); f = np.fft.rfft(np.random.default_rng(seed).standard_normal(n)); k = np.fft.rfftfreq(n, 1 / RATE); f[(k < lo) | (k > hi)] = 0; x = np.fft.irfft(f, n); return x / np.abs(x).max()
def bell(f, s=.7, d=6): x = sum(a * np.sin(2 * np.pi * f * m * t(s)) * np.exp(-d * e * t(s)) for m, a, e in ((1, 1, 1), (2.76, .35, 1.9), (5.4, .14, 3.6)) if f * m < RATE / 2); return ends(x, .001, .1)
def wood(f, s=.10, seed=2): x = sum(a * np.sin(2 * np.pi * f * m * t(s)) for m, a in ((1, 1), (1.7, .5), (2.6, .25))) * np.exp(-t(s) * 45); return ends(x + noise(s, 400, 4000, seed) * np.exp(-t(s) * 140) * .4, .0005, .02)
def paper(s=.12, lo=1800, hi=9000, seed=3): x = noise(s, lo, hi, seed); return ends(x * np.interp(t(s), [0, s * .25, s], [.2, 1, 0]) * (1 + .5 * np.sin(2 * np.pi * 38 * t(s))), .004, .03)
def chink(f, s=.32): x = sum(a * np.sin(2 * np.pi * f * m * t(s)) * np.exp(-d * t(s)) for m, a, d in ((1, 1, 15), (1.52, .8, 19), (2.31, .5, 26))); return ends(x, .0005, .05)
def glide(fs, s): return np.sin(2 * np.pi * np.cumsum(np.interp(t(s), np.linspace(0, s, len(fs)), fs)) / RATE)
def plus(*xs): y = np.zeros(max(map(len, xs))); [y.__setitem__(slice(0, len(x)), y[:len(x)] + x) for x in xs]; return y
def later(x, s): return np.concatenate([np.zeros(int(RATE * s)), x])
def run(notes, gap, s=.7, d=6): return plus(*[later(bell(f, s, d), i * gap) for i, f in enumerate(notes)])
C, D, E, F, G, A = 523, 587, 659, 698, 784, 880

SOUNDS = {
    "tap": (wood(620, .08), .34), "pick": (plus(paper(.09), wood(500, .07) * .4), .30), "drop": (plus(wood(330, .12), paper(.07) * .25), .40), "tile": (plus(paper(.08, seed=5), .6 * later(wood(760, .06), .03)), .32),
    "back": (paper(.14, 900, 6000, 7), .24), "good": (run((E, G), .10), .34), "first": (run((G, C * 2), .09), .36), "wrong": (plus(wood(260, .14), later(wood(215, .16), .14)), .40),
    "coin": (plus(chink(2100), .8 * later(chink(2480), .07), .6 * later(chink(2250), .13)), .26), "step": (plus(wood(300, .08), .7 * later(wood(260, .08), .16)), .28), "hint": (run((D, A, D * 2), .06, .8, 5), .26),
    "bell": (bell(C * 2, 1.1, 3.4), .34), "star": (run((C * 2, G * 2), .05), .34), "buy": (plus(chink(1900), .7 * later(chink(2300), .06), later(run((C, E, G, C * 2), .08), .12)), .42),
    "open": (plus(.6 * paper(.35, 700, 5000, 9), later(run((G, C * 2, E * 2), .11, 1.0, 4), .18)), .38), "close": (plus(run((E * 2, C * 2, G, C), .13, 1.1, 3.6), .5 * later(paper(.4, 600, 4000, 11), .35)), .40),
}

if __name__ == "__main__":
    OUT.mkdir(parents=True, exist_ok=True)
    for name, (x, loud) in SOUNDS.items():
        x = ends(x); x = x / np.abs(x).max() * loud
        with wave.open(str(OUT / f"{name}.wav"), "wb") as f: f.setnchannels(1); f.setsampwidth(2); f.setframerate(RATE); f.writeframes((x * 32767).astype("<i2").tobytes())
    print(len(SOUNDS), "sounds")
