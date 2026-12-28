"""Synthesises every sound effect into app/src/main/assets/sounds: glass, ice, wind and small bells. Needs numpy."""
import pathlib, wave
import numpy as np

RATE = 22050
OUT = pathlib.Path(__file__).resolve().parent.parent / "app/src/main/assets/sounds"

def t(s): return np.arange(int(RATE * s)) / RATE
def ends(x, a=.003, r=.03): a, r = max(1, int(RATE * a)), max(1, int(RATE * r)); x = x.copy(); x[:a] *= np.linspace(0, 1, a); x[-r:] *= np.linspace(1, 0, r); return x
def shape(x, *points): n = len(x); return x * np.interp(np.arange(n), [n * p for p, _ in points], [v for _, v in points])
def glide(fs, s): return np.sin(2 * np.pi * np.cumsum(np.interp(t(s), np.linspace(0, s, len(fs)), fs)) / RATE)
def air(s, fs, wide=.35, seed=1):
    """Wind, snow and squeaks: a hiss whose pitch moves through [fs]."""
    n = int(RATE * s); x = np.random.default_rng(seed).standard_normal(n + 1024); out = np.zeros(n + 1024); win = np.hanning(1024); k = np.fft.rfftfreq(1024, 1 / RATE)
    for i in range(0, n, 256): f = np.interp(i / n, np.linspace(0, 1, len(fs)), fs); out[i:i + 1024] += np.fft.irfft(np.fft.rfft(x[i:i + 1024] * win) * np.exp(-(np.log(np.maximum(k, 1) / f) / wide) ** 2)) * win
    out = out[:n]; return out / np.abs(out).max()
def chime(f, s): x = sum(a * np.sin(2 * np.pi * f * m * t(s)) * np.exp(-d * t(s)) for m, a, d in ((1, 1, 5), (2.76, .35, 9), (5.4, .14, 16))); return ends(x / 1.4, .001, .05)
def plus(*xs): y = np.zeros(max(map(len, xs))); [y.__setitem__(slice(0, len(x)), y[:len(x)] + x) for x in xs]; return y
def later(x, s): return np.concatenate([np.zeros(int(RATE * s)), x])
def run(notes, gap, s): return plus(*[later(chime(f, s), i * gap) for i, f in enumerate(notes)])
def loop(x, s):
    """Its end runs into its beginning."""
    n = int(RATE * s); k = len(x) - n; y = x[:n].copy(); w = np.linspace(0, 1, k); y[:k] = y[:k] * np.sqrt(w) + x[n:n + k] * np.sqrt(1 - w); return y

SOUNDS = {
    "ride": (plus(shape(air(.5, [500, 1400, 2600], .5), (0, 0), (.3, 1), (1, 0)), .6 * run((784, 1047), .08, .4)), .45), "land": (plus(shape(glide([210, 110], .13), (0, 1), (1, 0)), .6 * shape(air(.16, [2600, 1200], .7, 2), (0, 1), (1, 0))), .38),
    "mallow": (plus(shape(glide([500, 980], .09), (0, .6), (.3, 1), (1, 0)), .6 * later(chime(1568, .4), .05)), .42), "cup": (shape(glide([170, 520, 300, 690], .3), (0, 1), (.4, .7), (1, 0)), .5),
    "bounce": (shape(glide([240, 760, 420], .24) + .3 * glide([480, 1520, 840], .24), (0, 1), (1, 0)), .42), "zip": (plus(shape(air(.55, [900, 3200, 5200], .35, 3), (0, 0), (.3, 1), (1, 0)), .4 * shape(glide([300, 900], .4), (0, 0), (.4, 1), (1, 0))), .36),
    "tumble": (plus(shape(glide([700, 420, 520, 260], .42), (0, .8), (1, 0)), .7 * shape(air(.3, [1200, 500], .8, 4), (0, 1), (1, 0))), .5), "bell": (run((1319, 1319, 1760), .14, 1.1), .5), "hole": (plus(shape(glide([300, 1300, 700, 1800], .5), (0, 0), (.3, 1), (1, 0)), .5 * run((988, 1319, 1976), .07, .6)), .4),
    "flip": (run((784, 988, 1175, 1568), .05, .6), .46), "air": (plus(shape(air(.7, [700, 2200, 1200], .4, 5), (0, 0), (.5, 1), (1, 0)), .5 * run((988, 1480), .1, .5)), .42), "won": (plus(run((523, 659, 784, 1047, 1319, 1568), .09, 1.2), .3 * shape(air(1.0, [3000, 6000], .4, 6), (0, 0), (.4, 1), (1, 0))), .55),
    "lost": (run((494, 440, 370), .15, .6), .36), "thawnear": (plus(shape(air(.9, [350, 200, 300], .6, 7), (0, .3), (.2, 1), (1, 0)), .5 * run((392, 370, 392), .16, .5)), .5), "tap": (plus(chime(1760, .08), .4 * shape(air(.05, [3000, 2000], .5, 8), (0, 1), (1, 0))), .30), "star": (plus(chime(1047, .6), .6 * later(chime(1568, .5), .05)), .42),
    "undo": (shape(glide([900, 500], .12), (0, 1), (1, 0)), .26), "stick": (plus(shape(glide([240, 420], .07), (0, 1), (1, 0)), .5 * chime(1175, .2)), .36), "prize": (run((659, 784, 988, 1319, 1568, 1976), .06, 1.0), .5),
    "finger": (loop(air(1.3, [1900, 2500, 2100, 2700, 1900], .16, 9) * (1 + .3 * np.sin(2 * np.pi * 9 * t(1.3))), 1.0), .16), "slide": (loop(air(1.5, [900, 1100, 950, 900], .6, 10), 1.2), .22), "wind": (loop(air(1.8, [500, 800, 600, 500], .4, 11), 1.5), .20),
}

if __name__ == "__main__":
    OUT.mkdir(parents=True, exist_ok=True)
    for name, (x, loud) in SOUNDS.items():
        if name not in ("finger", "slide", "wind"): x = ends(x)
        x = x / np.abs(x).max() * loud
        with wave.open(str(OUT / f"{name}.wav"), "wb") as f: f.setnchannels(1); f.setsampwidth(2); f.setframerate(RATE); f.writeframes((x * 32767).astype("<i2").tobytes())
    print(len(SOUNDS), "sounds")
