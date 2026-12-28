"""Little instruments, made of sums and noise, for the sounds and the music."""
import numpy as np
RATE = 32000
rng = np.random.default_rng(8)

def secs(s): return np.arange(int(RATE * s)) / RATE
def ends(x, a=.002, r=.05): x = x.copy(); a, r = max(1, int(RATE * a)), max(1, min(len(x), int(RATE * r))); x[:a] *= np.linspace(0, 1, a); x[-r:] *= np.linspace(1, 0, r); return x
def freq(p): return 440 * 2 ** ((p - 69) / 12)
def parts(f, t, ks): return sum(a * np.sin(2 * np.pi * f * k * t) * np.exp(-d * t) for k, a, d in ks if f * k < RATE * .45)
def low(x, f): from_ = np.fft.rfft(x); w = np.fft.rfftfreq(len(x), 1 / RATE); return np.fft.irfft(from_ / (1 + (w / f) ** 4) ** .5, len(x))
def high(x, f): return x - low(x, f)
def hiss(s): return rng.standard_normal(int(RATE * s))
def slide(a, b, s, curve=1): t = secs(s); k = (t / s) ** curve; return np.sin(2 * np.pi * np.cumsum(a * (b / a) ** k) / RATE)
def mix(*at): n = max(int(a * RATE) + len(x) for a, x in at); y = np.zeros(n); [np.add.at(y, np.arange(int(a * RATE), int(a * RATE) + len(x)), x) for a, x in at]; return y

def accordion(f, s):
    t = secs(s + .06); w = 1 + .003 * np.sin(2 * np.pi * 5.5 * t); return ends(sum(np.sin(2 * np.pi * np.cumsum(f * k * d * w) / RATE) / k ** 1.05 * (1.3 if k in (2, 3, 5) else .8) for k in range(1, 11) for d in (.9965, 1.0035) if f * k < 9000), .035, .07) * .14
def pluck(f, s): t = secs(.55); return ends(parts(f, t, [(1, 1, 7), (2, .5, 10), (3, .28, 13), (4, .12, 18), (5, .07, 24)]) + high(hiss(.55), 1500) * np.exp(-t * 160) * .22, .002, .08) * .5
def bells(f, s): t = secs(1.2); return ends(parts(f, t, [(1, 1, 4.5), (3, .22, 9), (5.8, .10, 16), (9.2, .05, 24)]), .001, .2) * .42
def whistle(f, s): t = secs(s + .05); v = 1 + np.minimum(1, t * 3) * .008 * np.sin(2 * np.pi * 5.8 * t); return ends(np.sin(2 * np.pi * np.cumsum(f * v * (1 - .05 * np.exp(-t * 35))) / RATE) + low(high(hiss(s + .05), 1800), 5000) * .06, .03, .06) * .34
def tuba(f, s): t = secs(min(s, .5) + .05); return ends(sum(np.sin(2 * np.pi * f * k * t) / k ** 1.4 for k in range(1, 7)) * np.exp(-t * 2.2), .012, .07) * .5
def clarinet(f, s): t = secs(s + .05); return ends(sum(np.sin(2 * np.pi * f * k * t + .1 * np.sin(2 * np.pi * 5 * t)) / k for k in (1, 3, 5, 7, 9) if f * k < 9000), .025, .06) * .26
def spoon(d=70, f=2100): t = secs(.12); return ends(parts(f, t, [(1, 1, d), (1.48, .7, d), (2.6, .4, d * 1.4)]), .001, .03) * .3
def brush(): t = secs(.13); return ends(high(hiss(.13), 4500) * np.sin(np.pi * t / .13) ** 1.5, .01, .03) * .12
def thump(): t = secs(.25); return ends(np.sin(2 * np.pi * np.cumsum(62 + 70 * np.exp(-t * 45)) / RATE) * np.exp(-t * 14), .002, .05) * .8
def snap(): t = secs(.14); return ends(high(hiss(.14), 1200) * np.exp(-t * 34) + np.sin(2 * np.pi * 210 * t) * np.exp(-t * 40) * .6, .001, .03) * .22
