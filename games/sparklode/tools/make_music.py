"""Composes the music into app/src/main/assets/music. Needs numpy and ffmpeg.

One tune, Mudge's, which every place turns its own way, played by a small band in a cave: celesta, marimba, harp, low strings, bass and hand drums.
The key of each piece is in screens/Sounds.kt too, because matches ring in it.
"""
import pathlib, subprocess
from concurrent.futures import ProcessPoolExecutor
import numpy as np

RATE = 32000
OUT = pathlib.Path(__file__).resolve().parent.parent / "app/src/main/assets/music"
MAJOR, MINOR, DORIAN, LYDIAN, MIXO = [0, 2, 4, 5, 7, 9, 11], [0, 2, 3, 5, 7, 8, 10], [0, 2, 3, 5, 7, 9, 10], [0, 2, 4, 6, 7, 9, 11], [0, 2, 4, 5, 7, 9, 10]

# Eight bars of eight half beats, in steps of the scale; "." rings on, "-" is a rest.
A = ["4 . 2 4 . 7 6 4", "5 . 4 2 . . - 1", "2 . 1 2 . 4 5 4", "2 . . . - . 2 3", "4 . 2 4 . 7 8 9", "7 . 5 4 . . - 4", "5 4 2 1 . 2 -1 .", "0 . . . - . . ."]
B = ["9 . . 8 7 . 5 .", "8 . . 7 5 . 4 .", "7 . 5 4 . 5 7 5", "4 . . . - 4 5 7", "9 . . 11 9 . 7 .", "8 . 7 5 . . 4 5", "7 . 5 4 2 . 1 2", "4 . . . . . - ."]
C = ["- . 4 . - . 4 5", "- . 2 . . . - .", "- . 4 . - . 5 7", "- . 4 . . . - .", "- . 9 . - . 7 .", "5 . 4 . 2 . - .", "- . 1 2 . 4 . 1", "2 . . . . . - ."]
CHORDS = {"A": [0, 3, 1, 5, 0, 3, 4, 0], "B": [5, 3, 0, 4, 5, 3, 1, 4], "C": [0, 5, 3, 0, 5, 3, 1, 4]}
PARTS = {"A": A, "B": B, "C": C}
rng = np.random.default_rng(12)

def secs(s): return np.arange(int(RATE * s)) / RATE
def ends(x, a, r): a, r = max(1, int(RATE * a)), max(1, min(len(x) - 1, int(RATE * r))); x = x.copy(); x[:a] *= np.linspace(0, 1, a); x[-r:] *= np.linspace(1, 0, r); return x
def bars(f, s, parts): t = secs(s); return ends(sum(a * np.sin(2 * np.pi * f * k * t) * np.exp(-d * t) for k, a, d in parts if f * k < 14000), .002, .1)
def celesta(f, s): return bars(f, 1.8, ((1, 1, 2.8), (2, .24, 4.5), (4, .22, 9), (6.9, .06, 20)))
def marimba(f, s): return bars(f, .9, ((1, 1, 6.5), (3.93, .28, 18), (9.2, .10, 40)))
def glass(f, s): return bars(f, 2.2, ((1, .9, 2.2), (2.76, .34, 4), (5.4, .16, 7), (8.9, .06, 14)))
def harp(f, s, bright=.5):
    """A plucked string: a burst of noise going round, losing its edge."""
    n = int(RATE / f); m = int(RATE * 1.6); y = np.zeros(m + n); y[:n] = np.convolve(rng.uniform(-1, 1, n), np.ones(3) / 3, "same")
    for i in range(n, m, n): e = min(i + n, m); w = y[i - n:e - n + 1] if e - n + 1 <= i else np.append(y[i - n:e - n], y[i - n]); y[i:e] = .996 * ((1 - bright * .5) * w[:e - i] + bright * .5 * w[1:e - i + 1])
    return ends(y[:m], .001, .4) * 1.3
def strings(f, s):
    t = secs(s + .5); y = sum(np.sin(2 * np.pi * f * d * k * t + p + .012 * k * np.sin(2 * np.pi * 5.1 * t + p)) / k ** 1.9 for d, p in ((1, 0), (1.004, 2), (.9965, 4)) for k in range(1, 7) if f * k < 5000); return ends(y / 3, .28, .5)
def flute(f, s): t = secs(s + .12); v = np.minimum(1, t * 3) * .10; y = np.sin(2 * np.pi * f * t + v * np.sin(2 * np.pi * 5.3 * t)) + .16 * np.sin(4 * np.pi * f * t) + .05 * np.sin(6 * np.pi * f * t); return ends(y + .015 * rng.standard_normal(len(t)), .05, .12) * .8
def bass(f, s): t = secs(s); return ends((np.sin(2 * np.pi * f * t) + .4 * np.sin(4 * np.pi * f * t) + .12 * np.sin(6 * np.pi * f * t)) * np.exp(-1.7 * t), .008, .08)
def hush(s, d, lo): x = rng.standard_normal(int(RATE * s)); x = np.diff(x, prepend=0) if lo else np.convolve(x, np.ones(6) / 6, "same"); return ends(x * np.exp(-d * secs(s)), .002, .02)
def skin(f, s, d): t = secs(s); return ends(np.sin(2 * np.pi * np.cumsum(f * (1 + .9 * np.exp(-t * 40))) / RATE) * np.exp(-d * t), .001, .03)
KIT = {"o": skin(58, .5, 9) * .95, "d": skin(150, .22, 18) * .5, "D": skin(205, .18, 24) * .42, "s": hush(.09, 50, True) * .10, "S": hush(.16, 26, True) * .13, "k": bars(1150, .1, ((1, 1, 60), (1.5, .6, 80))) * .24, "c": bars(1760, .3, ((1, 1, 26), (2.4, .7, 30), (3.8, .4, 40))) * .16, "b": hush(.22, 16, False) * .30}

def put(track, at, x, level): np.add.at(track, np.arange(int(at * RATE), int(at * RATE) + len(x)) % track.shape[0], x * level)

def cave(x, s, wet):
    """Rolls round the loop, so that the end rings into the beginning."""
    n = x.shape[0]; out = []
    for ch in range(2):
        m = int(RATE * s); ir = np.random.default_rng(40 + ch).standard_normal(m) * np.exp(-5.5 * np.linspace(0, 1, m)); ir = np.convolve(ir, np.ones(5) / 5, "same"); ir[:int(.012 * RATE)] = 0; ir /= np.sqrt((ir ** 2).sum()); out.append(np.fft.irfft(np.fft.rfft(x[:, ch]) * np.fft.rfft(ir, n), n))
    return x + wet * np.stack(out, 1)

def piece(home, scale, bpm, lead, second, under, order, beat, swing=.0, up=12, pad=.05, fifths=False, echo=1.4, wet=.30, answer=None):
    half = 30 / bpm; plan = [(PARTS[p][i], CHORDS[p][i], p, r) for r, p in enumerate(order) for i in range(8)]; total = int(round(len(plan) * 8 * half * RATE)); x = np.zeros((total, 2))
    def note(step, octave=0): return 440 * 2 ** ((home + octave + scale[step % 7] + 12 * (step // 7) - 69) / 12)
    def play(at, y, level, pan): put(x[:, 0], at, y, level * (1 - max(0, pan))); put(x[:, 1], at + .0004, y, level * (1 + min(0, pan)))
    def when(b, i): return (b * 8 + i + (swing if i % 2 else 0)) * half
    for b, (tune, root, part, round_) in enumerate(plan):
        steps = tune.split(); voice = lead if part == "A" else second if part == "B" else lead; low = root - 7 if root > 3 else root; first = b < 8 and len(order) > 2
        for i, s in enumerate(steps):
            if s in ".-": continue
            held = 1 + next((k for k, n in enumerate(steps[i + 1:]) if n != "."), 7 - i)
            play(when(b, i), voice(note(int(s), up), held * half * .95), .30, -.15)
            if round_ >= 2 and part == "A" and i % 2 == 0: play(when(b, i), celesta(note(int(s) + 2, up), half), .09, .5)
            if answer and held >= 3: play(when(b, i + 1.5), answer(note(int(s) + 4, up), half), .10, .6); play(when(b, i + 2.5), answer(note(int(s) + 2, up), half), .07, -.6)
        for i, k in enumerate((0, 4, 7, 4, 9, 7, 4, 7) if not first else (0, 0, 7, 0, 4, 0, 7, 0)):
            if first and i % 2: continue
            play(when(b, i), under(note(low + k), half * 2), .15 if i % 4 == 0 else .10, .35 if i % 2 else -.35)
        play(when(b, 0), bass(note(low, -12), half * 3.5), .36, 0); play(when(b, 5 if part != "C" else 4), bass(note(low + (4 if fifths else 0), -12), half * 2.2), .26, 0)
        for j, k in enumerate((0, 2, 4)): y = strings(note(low + k), half * 8); play(when(b, 0), y, pad, (j - 1) * .7)
        for line in beat if not first else beat[:1]:
            for i, hit in enumerate(line):
                if hit != "." and not (part == "C" and i % 4 and hit in "oD"): play(when(b, i * 8 / len(line)), KIT[hit] * rng.uniform(.8, 1.1), .55, .3 if hit in "sSck" else 0)
    x = cave(x, echo, wet); return np.tanh(x / np.abs(x).max() * 1.7) * .62

MUSIC = {
    "home": dict(home=60, scale=MAJOR, bpm=100, lead=celesta, second=flute, under=harp, order="AB", beat=["o...d...", "s.s.s.s."], swing=.16),
    "lanterns": dict(home=60, scale=MAJOR, bpm=116, lead=marimba, second=flute, under=harp, order="ABAC", beat=["o..do.d.", "s.sSs.sS", "..k...k."], swing=.22, fifths=True),
    "bones": dict(home=57, scale=DORIAN, bpm=108, lead=marimba, second=marimba, under=marimba, order="ABAC", beat=["o.do..dD", "k..k..k.k..k.k..", "....S..."], fifths=True, answer=celesta),
    "frost": dict(home=62, scale=LYDIAN, bpm=88, lead=glass, second=celesta, under=celesta, order="ACB", beat=["......c.", "s...s..."], pad=.09, echo=2.4, wet=.45),
    "lodestone": dict(home=58, scale=MIXO, bpm=104, lead=glass, second=flute, under=harp, order="ACBA", beat=["o.....d.", "s.ss.ss.", "...c...."], pad=.08, echo=2.0, wet=.38),
    "embers": dict(home=55, scale=MINOR, bpm=126, lead=marimba, second=flute, under=harp, order="ABAC", beat=["o.do.odD", "s.sSs.sSs.sSsSsS", "....b..."], fifths=True, pad=.07, up=12),
    "heart": dict(home=64, scale=MAJOR, bpm=96, lead=celesta, second=strings, under=harp, order="ABCB", beat=["o...d..d", "s.s.s.sc"], pad=.09, echo=2.4, wet=.42, answer=glass),
}

def make(name):
    x = piece(**MUSIC[name])
    subprocess.run(["ffmpeg", "-v", "error", "-y", "-f", "f32le", "-ar", str(RATE), "-ac", "2", "-i", "-", "-c:a", "libvorbis", "-q:a", "2", "-map_metadata", "-1", "-fflags", "+bitexact", "-flags:a", "+bitexact", str(OUT / f"{name}.ogg")], input=x.astype("<f4").tobytes(), check=True)
    return f"{name}: {len(x) / RATE:.0f} s, loudness {np.sqrt((x ** 2).mean()):.2f}, {(OUT / f'{name}.ogg').stat().st_size // 1024} KB"

if __name__ == "__main__":
    OUT.mkdir(parents=True, exist_ok=True)
    with ProcessPoolExecutor(4) as pool: print(*pool.map(make, MUSIC), sep="\n")
