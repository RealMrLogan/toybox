"""Synthesises every sound effect into app/src/main/assets/sounds: struck, rubbed and blown glass. Needs numpy."""
import pathlib, wave
import numpy as np

RATE = 22050
OUT = pathlib.Path(__file__).resolve().parent.parent / "app/src/main/assets/sounds"

def t(s): return np.arange(int(RATE * s)) / RATE
def ends(x, a=0.002, r=0.02):
    a, r = max(1, int(RATE * a)), max(1, int(RATE * r)); x = x.copy(); x[:a] *= np.linspace(0, 1, a); x[-r:] *= np.linspace(1, 0, r); return x
def glass(f, s, dull=1.0, wet=0.0):
    """A struck glass: overtones far apart, the high ones dying first."""
    x = t(s); bend = 1 + wet * np.exp(-x * 18)
    return ends(sum(a * np.sin(2 * np.pi * np.cumsum(f * k * bend) / RATE) * np.exp(-d * dull * x) for k, a, d in ((1, 1, 5), (2.32, .5, 9), (4.25, .28, 15), (6.63, .14, 24), (9.38, .06, 34)) if f * k < RATE / 2.2))
def hum(f, s, swell=.4):
    """A wet finger round a rim."""
    x = t(s); return np.sin(2 * np.pi * f * x + .25 * np.sin(2 * np.pi * 5 * x)) * np.interp(x, [0, s * swell, s], [0, 1, 0]) ** 1.4
def noise(s, smooth, seed=1):
    x = np.random.default_rng(seed).standard_normal(int(RATE * s)); k = np.hanning(smooth + 2); y = np.convolve(x, k / k.sum(), "same"); return y / np.abs(y).max()
def shape(x, *points): n = len(x); return x * np.interp(np.arange(n), [n * p for p, _ in points], [v for _, v in points])
def slide(fs, s): return np.sin(2 * np.pi * np.cumsum(np.interp(t(s), np.linspace(0, s, len(fs)), fs)) / RATE)
def plus(*xs): y = np.zeros(max(map(len, xs))); [y.__setitem__(slice(0, len(x)), y[:len(x)] + x) for x in xs]; return y
def later(x, s): return np.concatenate([np.zeros(int(RATE * s)), x])
def run(notes, gap, s, **how): return plus(*[later(glass(f, s, **how), i * gap) for i, f in enumerate(notes)])

SOUNDS = {
    "drop": (plus(shape(noise(.12, 14), (0, 0), (.3, 1), (1, 0)) * .4, ends(slide([620, 480], .1), .004, .06) * .5), .22),
    "land": (glass(1320, .16, 3.2), .3),
    "melt": (plus(glass(660, .7, .9, .12), .35 * hum(330, .45, .15), .3 * later(glass(990, .5), .05)), .55),
    "streak": (run((880, 1108.7, 1318.5), .05, .5), .42),
    "thaw": (plus(shape(noise(.3, 2, 3) * (noise(.3, 60, 9) > .1), (0, 1), (1, 0)) * .5, run((1760, 2093, 2637), .06, .5)), .4),
    "burn": (plus(shape(noise(.5, 5, 4), (0, 0), (.08, 1), (1, 0)), ends(slide([240, 90], .3), .004, .2) * .8), .42),
    "prism": (run((784, 988, 1175, 1480, 1760, 2349), .06, .8), .45),
    "breath": (plus(shape(noise(.6, 26, 5), (0, 0), (.6, 1), (1, 0)) * .5, hum(587, .7), .6 * hum(880, .7, .6)), .4),
    "blow": (plus(shape(noise(1.0, 18, 6), (0, 0), (.12, 1), (.5, .5), (1, 0)), .4 * later(run((1047, 1319, 988, 1568, 1175, 1397), .07, .35, dull=2), .1)), .6),
    "moonburst": (plus(run((294, 440, 587, 740, 880, 1175, 1480, 1760), .09, 1.6, dull=.6), .8 * hum(147, 1.8, .2), .5 * hum(294, 2.0, .4)), .7),
    "warning": (plus(hum(311, .7, .2), hum(329.6, .7, .3)), .38),
    "goal": (plus(run((587, 740, 880, 1175), .11, 1.3, dull=.7), .5 * later(hum(294, 1.4, .3), .1), .4 * later(hum(440, 1.3, .4), .15)), .6),
    "over": (run((587, 494, 392), .17, 1.0, dull=.9), .42),
    "star": (plus(glass(1175, .8, .8), .6 * later(glass(1760, .7), .05)), .45),
    "tap": (glass(988, .12, 3), .3),
}

if __name__ == "__main__":
    OUT.mkdir(parents=True, exist_ok=True)
    for name, (x, level) in SOUNDS.items():
        x = ends(x / np.abs(x).max() * level, .001, .01)
        with wave.open(str(OUT / f"{name}.wav"), "wb") as w:
            w.setnchannels(1); w.setsampwidth(2); w.setframerate(RATE); w.writeframes((x * 32767).astype("<i2").tobytes())
