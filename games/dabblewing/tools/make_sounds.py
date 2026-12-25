"""Synthesises every sound effect into app/src/main/assets/sounds: brushes, water, wind and a small harp. Needs numpy."""
import pathlib, wave
import numpy as np

RATE = 22050
OUT = pathlib.Path(__file__).resolve().parent.parent / "app/src/main/assets/sounds"

def t(s): return np.arange(int(RATE * s)) / RATE
def ends(x, a=.003, r=.03): a, r = max(1, int(RATE * a)), max(1, int(RATE * r)); x = x.copy(); x[:a] *= np.linspace(0, 1, a); x[-r:] *= np.linspace(1, 0, r); return x
def shape(x, *points): n = len(x); return x * np.interp(np.arange(n), [n * p for p, _ in points], [v for _, v in points])
def glide(fs, s): return np.sin(2 * np.pi * np.cumsum(np.interp(t(s), np.linspace(0, s, len(fs)), fs)) / RATE)
def brush(s, fs, wide=.35, seed=1):
    """Bristles on wet paper: a hiss whose pitch moves through [fs]."""
    n = int(RATE * s); x = np.random.default_rng(seed).standard_normal(n + 1024); out = np.zeros(n + 1024); win = np.hanning(1024); k = np.fft.rfftfreq(1024, 1 / RATE)
    for i in range(0, n, 256): f = np.interp(i / n, np.linspace(0, 1, len(fs)), fs); out[i:i + 1024] += np.fft.irfft(np.fft.rfft(x[i:i + 1024] * win) * np.exp(-(np.log(np.maximum(k, 1) / f) / wide) ** 2)) * win
    out = out[:n]; return out / np.abs(out).max()
def harp(f, s): x = sum(a * np.sin(2 * np.pi * f * m * t(s)) * np.exp(-d * t(s)) for m, a, d in ((1, 1, 4.5), (2, .45, 7), (3, .2, 10), (4.02, .1, 15))); return ends(x / 1.5, .002, .05)
def drip(f, s=.12, up=1.9): return shape(glide([f, f * 1.05, f * up], s), (0, 0), (.06, 1), (1, 0))
def plus(*xs): y = np.zeros(max(map(len, xs))); [y.__setitem__(slice(0, len(x)), y[:len(x)] + x) for x in xs]; return y
def later(x, s): return np.concatenate([np.zeros(int(RATE * s)), x])
def run(notes, gap, s): return plus(*[later(harp(f, s), i * gap) for i, f in enumerate(notes)])

SOUNDS = {
    "swoop": (plus(shape(brush(.42, [900, 2600, 4200], .4), (0, 0), (.3, 1), (1, 0)), .7 * later(run((784, 1175), .05, .4), .05)), .42),
    "flow": (plus(run((587, 784, 988, 1175, 1568), .055, .9), .5 * shape(brush(.9, [700, 2400, 5200], .5, 2), (0, 0), (.4, 1), (1, 0))), .55),
    "flowends": (plus(run((988, 784), .09, .4), .4 * shape(brush(.3, [2600, 900], .4, 3), (0, 1), (1, 0))), .3),
    "thud": (plus(shape(glide([170, 80], .2), (0, 1), (1, 0)), .5 * shape(brush(.18, [700, 300], .7, 4), (0, 1), (1, 0))), .5),
    "launch": (shape(brush(.38, [500, 1500, 2600], .45, 5), (0, 0), (.4, 1), (1, 0)), .24),
    "drop": (plus(drip(900, .1), .5 * harp(1568, .18)), .24), "sun": (plus(run((784, 988, 1319, 1568, 1976), .06, .9), .3 * shape(brush(.6, [3000, 6000], .3, 6), (0, 0), (.3, 1), (1, 0))), .5),
    "kite": (plus(shape(brush(1.1, [500, 1600, 1100, 2200], .4, 7), (0, 0), (.2, 1), (1, 0)), .5 * run((659, 880, 1109, 1319), .09, .6)), .48), "beam": (run((523, 659, 784, 1047, 1319, 1568), .07, 1.1), .5),
    "shroom": (shape(glide([190, 420, 330, 760], .34), (0, 1), (.3, .7), (1, 0)), .44), "skim": (plus(shape(brush(.34, [1800, 3600, 2400], .5, 8), (0, 1), (.4, .5), (1, 0)), .6 * drip(700), .5 * later(drip(980), .1)), .36),
    "splash": (plus(shape(brush(.55, [1400, 900, 500], .8, 9), (0, 1), (.2, .6), (1, 0)), *[.5 * later(drip(f, .1), d) for f, d in ((420, .08), (640, .19), (520, .3))]), .5),
    "pop": (plus(shape(glide([300, 900], .07), (0, 1), (1, 0)), .8 * later(shape(brush(.22, [2600, 1000], .7, 10), (0, 1), (1, 0)), .03), .4 * later(drip(1100, .09), .08)), .46),
    "bump": (plus(shape(glide([420, 260, 170], .26), (0, 1), (1, 0)), .6 * shape(brush(.2, [900, 400], .7, 11), (0, 1), (1, 0))), .5),
    "zap": (shape(brush(.4, [4200, 1500, 500], .9, 12) * (.5 + .5 * np.sign(np.sin(2 * np.pi * 47 * t(.4)))), (0, 1), (.4, .5), (1, 0)), .44), "whoops": (plus(shape(glide([820, 560, 300, 760], .75), (0, .8), (.6, .7), (1, 0)), .4 * shape(brush(.75, [900, 500, 1900], .5, 13), (0, 0), (.7, 1), (1, 0))), .42),
    "rainnear": (plus(shape(brush(.9, [260, 170, 120], .7, 14), (0, .4), (.15, 1), (1, 0)), *[.3 * later(drip(f, .08), d) for f, d in ((700, .1), (560, .22), (820, .3), (640, .45))]), .5),
    "bosscomes": (plus(shape(glide([110, 98, 123, 82], 1.1), (0, 0), (.1, 1), (1, 0)), .5 * shape(brush(1.1, [300, 200, 500], .7, 15), (0, 0), (.3, 1), (1, 0)), .5 * run((220, 233, 208), .22, .6)), .55),
    "bosshit": (plus(shape(glide([520, 180], .2), (0, 1), (1, 0)), shape(brush(.35, [2400, 700], .8, 16), (0, 1), (1, 0)), .6 * later(run((784, 988), .06, .4), .06)), .55), "bossbeaten": (plus(run((523, 659, 784, 1047, 784, 1047, 1319, 1568), .1, 1.2), .5 * shape(brush(1.3, [600, 2400, 5000], .6, 17), (0, 1), (.5, .7), (1, 0))), .6),
    "won": (run((523, 659, 784, 1047, 1319), .1, 1.2), .52), "lost": (plus(run((523, 440, 392, 330), .19, .8), .4 * shape(brush(1.1, [1400, 2600, 1800], .7, 18), (0, 0), (.4, 1), (1, 0))), .42),
    "tap": (plus(drip(520, .07, 1.5), .4 * shape(brush(.06, [2500, 1500], .5, 19), (0, 1), (1, 0))), .32), "star": (plus(harp(1047, .5), .6 * later(harp(1568, .45), .05)), .42),
}

if __name__ == "__main__":
    OUT.mkdir(parents=True, exist_ok=True)
    for name, (x, loud) in SOUNDS.items():
        x = ends(x); x = x / np.abs(x).max() * loud
        with wave.open(str(OUT / f"{name}.wav"), "wb") as f: f.setnchannels(1); f.setsampwidth(2); f.setframerate(RATE); f.writeframes((x * 32767).astype("<i2").tobytes())
    print(len(SOUNDS), "sounds")
