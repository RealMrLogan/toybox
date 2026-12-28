"""The instruments of the house band, all worked out from sine waves, noise and strings. Needs numpy and scipy."""
from functools import lru_cache
import numpy as np
from scipy import signal

RATE = 44100
def freq(p): return 440 * 2 ** ((p - 69) / 12)
def time(s): return np.arange(int(RATE * s)) / RATE
def noise(seed, n): return np.random.default_rng(seed).standard_normal(n)
def low(x, hz, order=2): return signal.sosfilt(signal.butter(order, min(hz, RATE * .45), "low", fs=RATE, output="sos"), x)
def high(x, hz): return signal.sosfilt(signal.butter(2, hz, "high", fs=RATE, output="sos"), x)
def band(x, a, b): return signal.sosfilt(signal.butter(2, [a, min(b, RATE * .45)], "band", fs=RATE, output="sos"), x)
def partials(f, t, rows): return sum(a * np.sin(2 * np.pi * f * k * t + i) * np.exp(-d * t) for i, (k, a, d) in enumerate(rows) if f * k < 16000)
def ends(x, up=.004, down=.05):
    a, b = int(RATE * up), min(len(x), int(RATE * down)); x = x.copy(); x[:a] *= np.linspace(0, 1, a); x[-b:] *= np.linspace(1, 0, b); return x
def pluck(f, t, seed, bright, keep):
    """A plucked string: a burst that goes round and round and loses its edge."""
    n = RATE / f - .5; m = int(n); r = n - m; burst = low(noise(seed, m + 2), bright); burst -= burst.mean(); x = np.zeros(len(t)); x[:min(len(t), len(burst))] = burst[:len(t)]
    b = np.zeros(m + 3); b[m] += (1 - r) * .5; b[m + 1] += .5; b[m + 2] += r * .5; return signal.lfilter([1.0], np.concatenate([[1.0], -keep * b[1:]]), x)
def loud(x, to): return x * to / (np.sqrt((x[:int(RATE * .25)] ** 2).mean()) + 1e-9)

# ---- With a pitch and a length in seconds
def bass(p, s): t = time(max(s, .3) + .12); f = freq(p); x = low(pluck(f, t, p, 900, .994), 1500) * 1.2 + partials(f, t, [(1, .5, 2.4), (2, .35, 4), (3, .12, 7)]) + band(noise(p, len(t)), 500, 1800) * np.exp(-120 * t) * .10; return loud(ends(x, .003, .10), .20)
def piano(p, s):
    t = time(s + .25); f = freq(p); rows = [(k * np.sqrt(1 + .0002 * k * k), abs(np.sin(np.pi * k / 7.5)) / k ** 1.3, .8 + .02 * (p - 40) + k * .4) for k in range(1, 14)]
    return loud(ends(partials(f, t, rows) + partials(f * 1.0012, t, rows[:6]) * .6 + low(noise(p, len(t)), 900) * np.exp(-90 * t) * .4, .002, .2), .13)
def vibes(p, s): t = time(s + .9); f = freq(p); return loud(ends(partials(f, t, [(1, 1, 1.6), (4, .22, 5), (10, .08, 20)]) * (1 + .28 * np.sin(2 * np.pi * 5.6 * t)) + band(noise(p, len(t)), 1500, 5000) * np.exp(-200 * t) * .1, .001, .4), .12)
def guitar(p, s): t = time(s + .3); x = pluck(freq(p), t, p, 2800, .9955); return loud(ends(x + band(x, 90, 240) * .8, .002, .2), .13)
def wind(p, s, rows, breath, vib, up, bend=.03):
    t = time(s); f = freq(p) * (1 - bend * np.exp(-t * 34)) * (1 + vib * np.sin(2 * np.pi * 5.3 * t) * np.clip((t - .16) * 5, 0, 1)); ph = 2 * np.pi * np.cumsum(f) / RATE; shine = np.clip(t * 14, .25, 1)
    x = sum(a * np.sin(k * ph) * (shine if k > 2 else 1) for k, a in rows if freq(p) * k < 14000) + band(noise(p, len(t)), 1200, 6000) * breath; return ends(x, up, min(.07, s * .4))
def trumpet(p, s): return loud(wind(p, s, [(1, .6), (2, .8), (3, 1), (4, .8), (5, .6), (6, .42), (7, .3), (8, .2), (10, .1)], .015, .006, .012), .12)
def mute(p, s): return loud(band(wind(p, s, [(k, 1 / k ** .3) for k in range(1, 15)], .02, .007, .012), 900, 3200) + .1 * wind(p, s, [(1, 1)], 0, .007, .012), .10)
def sax(p, s): return loud(low(wind(p, s, [(1, 1), (2, .75), (3, .6), (4, .42), (5, .36), (6, .22), (7, .16), (9, .1)], .05, .008, .018, .05), 4200), .12)
def clarinet(p, s): return loud(wind(p, s, [(1, 1), (3, .55), (5, .28), (7, .14), (2, .06), (9, .06)], .012, .004, .02), .11)
def flute(p, s): return loud(wind(p, s, [(1, 1), (2, .28), (3, .10)], .09, .007, .03), .10)
def organ(p, s): t = time(s + .03); w = 1 + .16 * np.sin(2 * np.pi * 6.4 * t); return loud(ends(sum(a * np.sin(2 * np.pi * freq(p) * k * t + .12 * k * np.sin(2 * np.pi * 6.4 * t)) for k, a in ((.5, .5), (1, 1), (1.5, .5), (2, .6), (3, .3), (4, .3))) * w, .006, .04), .10)
def theremin(p, s): return loud(wind(p, s, [(1, 1), (2, .22), (3, .06)], .004, .014, .06, .10), .10)
def stab(p, s): t = time(s); return loud(ends(low(sum(signal.sawtooth(2 * np.pi * freq(p) * d * t) for d in (.996, 1, 1.0045)), 3400) * np.exp(-1.5 * t), .010, .05), .12)
def bell(p, s): t = time(1.2); return loud(ends(partials(freq(p), t, [(1, 1, 3), (2.76, .5, 6), (5.4, .25, 11)]), .001, .3), .10)

# ---- Drums: no pitch
def ride(k=0): t = time(.7); return high(sum(np.sin(2 * np.pi * f * t + i) for i, f in enumerate((3180, 4270, 5130, 6790, 8340, 9610))) * np.exp(-6 * t) * .10 + noise(11, len(t)) * np.exp(-22 * t) * .16, 2600) * (.9 if k == 0 else .55)
def hat(k=0): t = time(.05 if k == 0 else .28); return high(noise(5, len(t)), 7000) * np.exp(-(70 if k == 0 else 13) * t) * .30
def kick(k=0): t = time(.26); return np.sin(2 * np.pi * np.cumsum(46 + 90 * np.exp(-36 * t)) / RATE) * np.exp(-13 * t) * .85
def snare(k=0): t = time(.2); return (band(noise(7, len(t)), 900, 7500) * .5 + np.sin(2 * np.pi * 196 * t) * .5) * np.exp(-24 * t) * .75
def brush(k=0): t = time(.24); return band(noise(8, len(t)), 1800, 7000) * np.sin(np.pi * t / .24) ** 1.6 * .24
def rim(k=0): t = time(.07); return (np.sin(2 * np.pi * 1720 * t) + .6 * np.sin(2 * np.pi * 2650 * t)) * np.exp(-85 * t) * .55
def clave(k=0): t = time(.12); return np.sin(2 * np.pi * 2480 * t) * np.exp(-46 * t) * .5
def conga(k=0): f = (196, 262, 330)[k]; t = time(.3); return (np.sin(2 * np.pi * np.cumsum(f * (1 + .10 * np.exp(-60 * t))) / RATE) * np.exp(-(12, 15, 34)[k] * t) + band(noise(9, len(t)), 900, 5000) * np.exp(-110 * t) * (.3, .3, 1.2)[k]) * .6
def cowbell(k=0): t = time(.16); return band(signal.square(2 * np.pi * 562 * t) + signal.square(2 * np.pi * 845 * t), 500, 4200) * np.exp(-20 * t) * .22
def shaker(k=0): t = time(.08); return high(noise(3, len(t)), 5200) * np.sin(np.pi * t / .08) ** 1.4 * (.26 if k == 0 else .14)
def tom(k=0): t = time(.4); return np.sin(2 * np.pi * np.cumsum((96, 128, 164)[k] * (1 + .4 * np.exp(-30 * t))) / RATE) * np.exp(-9 * t) * .75
def crash(k=0): t = time(1.8); return high(noise(21, len(t)), 3200) * np.exp(-2.8 * t) * .30

@lru_cache(None)
def play(name, p, ms): x = globals()[name](p, ms / 1000); return x.astype(np.float32)
@lru_cache(None)
def hit(name, k): return globals()[name](k).astype(np.float32)
