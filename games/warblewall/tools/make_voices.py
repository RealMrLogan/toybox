"""Plays every note of every instrument into app/src/main/assets/voices/<glaze>/<pitch>.ogg. Needs numpy, scipy and ffmpeg.

Each semitone has its own file at 48 kHz, so that Android can play it as it is, which is the quickest it can.
"""
import pathlib, subprocess, sys
from concurrent.futures import ProcessPoolExecutor
import numpy as np
from scipy import signal

RATE = 48000
OUT = pathlib.Path(__file__).resolve().parent.parent / "app/src/main/assets/voices"
LOW, HIGH = 36, 91 # as in Chart.kt

def freq(p): return 440 * 2 ** ((p - 69) / 12)
def time(s): return np.arange(int(RATE * s)) / RATE
def long(p): return float(np.interp(p, [36, 60, 91], [2.3, 1.7, 1.0]))
def partials(f, t, rows, bend=0.0): return sum(a * np.sin(2 * np.pi * f * k * np.sqrt(1 + bend * k * k) * t + i) * np.exp(-d * t) for i, (k, a, d) in enumerate(rows) if f * k * np.sqrt(1 + bend * k * k) < 17000)
def low(x, hz, order=2): return signal.sosfilt(signal.butter(order, min(hz, RATE * .45), "low", fs=RATE, output="sos"), x)
def band(x, a, b): return signal.sosfilt(signal.butter(2, [a, min(b, RATE * .45)], "band", fs=RATE, output="sos"), x)
def noise(p, n): return np.random.default_rng(p).standard_normal(n)
def pluck(f, t, p, bright, keep):
    """A plucked string: a burst that goes round and round and loses its edge."""
    n = RATE / f; m = int(n); burst = low(noise(p, m + 2), bright); burst -= burst.mean(); x = np.zeros(len(t)); x[:len(burst)] = burst[:len(t)]
    b = np.zeros(m + 3); frac = n - .5 - m + (1 if n - .5 < m else 0); m2 = m if n - .5 >= m else m - 1; frac = n - .5 - m2
    b[m2] += (1 - frac) * .5; b[m2 + 1] += .5; b[m2 + 2] += frac * .5; return signal.lfilter([1.0], np.concatenate([[1.0], -keep * b[1:]]), x)

def cobalt(p, f, t): # piano
    k = np.arange(1, 22); rows = [(i, (1 / i ** 1.35) * abs(np.sin(np.pi * i / 7.5)) * np.exp(-i * max(0, p - 60) / 90), .55 + .012 * (p - 36) + i * .30 * (1 + (p - 36) / 40)) for i in k]
    x = partials(f, t, rows, .00016 + .000004 * (p - 36)) + .6 * partials(f * 1.0009, t, rows[:8], .0002); thump = low(noise(p, len(t)), 900) * np.exp(-90 * t) * .5; return x + thump
def lemon(p, f, t): return partials(f, t, [(1, 1, 2.4), (2, .16, 4), (3.01, .34, 6), (5.42, .15, 11), (8.3, .08, 19)]) + band(noise(p, len(t)), 3000, 9000) * np.exp(-260 * t) * .2
def poppy(p, f, t): x = pluck(f, t, p, 3200, .996); return x + band(x, 90, 240) * .8 + band(x, 380, 520) * .4
def fern(p, f, t): return partials(f, t, [(1, 1, 3.4 + p * .02), (3.93, .34, 12), (9.6, .10, 32)]) + low(noise(p, len(t)), 1500) * np.exp(-160 * t) * .5
def tide(p, f, t): return low(pluck(f, t, p, 1900, .9985), 5200) + .35 * partials(f, t, [(1, 1, 1.6), (2, .3, 2.6)]) * 3
def plum(p, f, t): v = 1 + .10 * np.sin(2 * np.pi * 5.2 * t); return (partials(f, t, [(1, 1, 1.5), (2, .18, 2.2), (4.02, .12, 5), (6.7, .04, 9)])) * v * np.minimum(1, t * 120)
def copper(p, f, t): return partials(f, t, [(.5, .30, .9), (1, 1, 1.5), (1.19, .30, 2.2), (1.5, .18, 2.6), (2, .55, 2.4), (2.74, .22, 4), (3.76, .14, 6), (5.4, .07, 9)])
def pixel(p, f, t): sq = sum(np.sin(2 * np.pi * f * k * t) / k for k in range(1, 26, 2) if f * k < 12000); hop = np.where(t < .035, 0, 1.0); return (sq * hop + sum(np.sin(2 * np.pi * 2 * f * k * t) / k for k in range(1, 13, 2) if 2 * f * k < 12000) * (1 - hop)) * np.exp(-3.2 * t)
def paws(p, f, t):
    """Me-ow: a buzzing voice through a mouth that opens and shuts."""
    s = min(t[-1], .52 + (91 - p) * .006); u = np.clip(t / s, 0, 1); g = f * (1 - .05 * np.exp(-u * 16) - .02 * u ** 3); ph = 2 * np.pi * np.cumsum(g * (1 + .006 * np.sin(2 * np.pi * 6 * t))) / RATE; mouth = np.sin(np.pi * np.clip(u, 0, 1)) ** .7; f1 = 420 + 620 * mouth; f2 = 1100 + 1300 * mouth
    x = sum(np.sin(k * ph) * (1 / k ** .7) * (np.exp(-((k * g - f1) / 260) ** 2) + .7 * np.exp(-((k * g - f2) / 420) ** 2) + .10 / k + (.5 if k == 1 else 0)) for k in range(1, 30) if np.max(f) * k < 9000); return x * np.minimum(1, t * 45) * np.clip((1 - u) * 5, 0, 1)
def rainbow(p, f, t):
    """Strings, a harp and a glockenspiel together."""
    s = sum(sum(np.sin(2 * np.pi * f * d * k * t + 2 * d * 999 + .15 / d * np.sin(2 * np.pi * (4.8 + 9 * (d - 1)) * t)) / k ** 1.25 for k in range(1, 12) if f * k < 11000) for d in (.9975, 1, 1.0026)); return low(s, 4200) * .3 * np.minimum(1, t * 26) * np.exp(-1.3 * t) + pluck(f, t, p, 2600, .997) * .5 + partials(f * (2 if p < 80 else 1), t, [(1, .30, 3), (2.76, .1, 7)])

VOICES = dict(cobalt=cobalt, lemon=lemon, poppy=poppy, fern=fern, tide=tide, plum=plum, copper=copper, pixel=pixel, paws=paws, rainbow=rainbow)

def note(name, p):
    t = time(long(p)); x = VOICES[name](p, freq(p), t); x = x - x.mean()
    loud = np.sqrt((x[:int(RATE * .35)] ** 2).mean()); x = x / loud * .15 * float(np.interp(p, [36, 55, 72, 91], [1.25, 1.05, .95, .62])) # high notes sound louder than they are
    x[:48] *= np.linspace(0, 1, 48); n = int(RATE * .18); x[-n:] *= np.linspace(1, 0, n) ** 1.5; return np.tanh(x * 1.1) * .82

def bake(job):
    name, p = job; (OUT / name).mkdir(parents=True, exist_ok=True)
    subprocess.run(["ffmpeg", "-v", "error", "-y", "-f", "f32le", "-ar", str(RATE), "-ac", "1", "-i", "-", "-c:a", "libvorbis", "-q:a", "2", "-map_metadata", "-1", "-fflags", "+bitexact", "-flags:a", "+bitexact", str(OUT / name / f"{p}.ogg")], input=note(name, p).astype("<f4").tobytes(), check=True)

if __name__ == "__main__":
    with ProcessPoolExecutor(4) as pool: list(pool.map(bake, [(n, p) for n in (sys.argv[1:] or VOICES) for p in range(LOW, HIGH + 1)], chunksize=8))
