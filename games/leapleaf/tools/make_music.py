"""Composes the music into app/src/main/assets/music. Needs numpy and ffmpeg.

A skipping tune in four, for ukulele, whistle, clarinet and shuffled paper. Every chapter dresses the same tune differently.
"""
import pathlib, subprocess, sys
import numpy as np

RATE = 32000
OUT = pathlib.Path(__file__).resolve().parent.parent / "app/src/main/assets/music"
rng = np.random.default_rng(12)

# Bars of eight half beats, in steps of a seven-note scale; "." lets the last note ring, "-" is a rest.
A = ["0 . 2 4 . 2 4 7", ". 6 5 . 4 . - -", "3 . 5 7 . 5 3 5", ". 4 . 2 . - - -", "0 . 2 4 . 2 4 7", ". 8 7 . 9 . 7 .", "8 7 5 . 6 . 4 .", "7 . . . - - 4 5"]
B = ["9 . 9 8 7 . 5 .", "7 . 5 4 . . - 4", "5 . 5 7 . 9 8 .", "7 . 8 . 6 . - -", "9 . 9 8 7 . 5 .", "7 . 9 11 . . - 9", "10 . 8 . 6 . 8 .", "7 . . . - - - -"]
C = ["- 4 4 . 2 . 4 .", "- 5 5 . 3 . 5 .", "- 4 4 . 7 . 4 .", "6 . 5 . 4 . . .", "- 2 2 . 0 . 2 .", "- 3 3 . 5 . 7 .", "9 . 7 . 5 . 3 .", "4 . . . 6 . . ."]
CHORDS = {"A": [0, 4, 3, 0, 0, 5, 4, 0], "B": [3, 0, 3, 4, 3, 0, 4, 0], "C": [0, 3, 0, 4, 5, 3, 3, 4]}
PARTS = {"A": A, "B": B, "C": C}
MAJOR, DORIAN, LYDIAN, MIXO, MINOR = [0, 2, 4, 5, 7, 9, 11], [0, 2, 3, 5, 7, 9, 10], [0, 2, 4, 6, 7, 9, 11], [0, 2, 4, 5, 7, 9, 10], [0, 2, 3, 5, 7, 8, 11]

def secs(s): return np.arange(int(RATE * s)) / RATE
def ends(x, a, r): a, r = max(1, int(RATE * a)), max(1, int(RATE * r)); x[:a] *= np.linspace(0, 1, a); x[-r:] *= np.linspace(1, 0, r); return x
STRINGS = {}
def uke(f, s):
    if f not in STRINGS:
        n = RATE / f; m = int(n); b = np.convolve(rng.uniform(-1, 1, m), np.ones(7) / 7, "same"); out = np.zeros(int(RATE * 1.1))
        for i in range(0, len(out), m): k = min(m, len(out) - i); out[i:i + k] = b[:k]; b = .496 * (b + np.roll(b, 1))
        out = np.interp(np.arange(len(out)) * (m + .5) / n, np.arange(len(out)), out); STRINGS[f] = out / np.abs(out).max() # in tune, though the loop is whole and the softening adds half a step
    return ends(STRINGS[f][:int(RATE * min(1.1, s + .25))].copy(), .001, .08)
def whistle(f, s): t = secs(s + .06); v = np.minimum(1, t * 4) * .011; ph = 2 * np.pi * f * t + v * f / 5.4 * np.sin(2 * np.pi * 5.4 * t); return ends(np.sin(ph) + .06 * np.sin(2 * ph) + .025 * rng.standard_normal(len(t)), .035, .07) * .75
def reed(f, s): t = secs(s + .05); return ends(sum(a * np.sin(2 * np.pi * f * k * t) for k, a in ((1, 1), (3, .42), (5, .2), (7, .09), (2, .06)) if f * k < 13000) * (1 - .25 * np.exp(-t * 9)), .025, .06) * .55
def bell(f, s): t = secs(max(.9, s)); return ends(sum(a * np.sin(2 * np.pi * f * k * t) * np.exp(-d * t) for k, a, d in ((1, 1, 3.4), (3, .3, 7), (6.2, .1, 14)) if f * k < 14000), .002, .2)
def bass(f, s): t = secs(s); return ends((np.sin(2 * np.pi * f * t) + .4 * np.sin(4 * np.pi * f * t) + .12 * np.sin(6 * np.pi * f * t)) * np.exp(-2.6 * t), .006, .08)
def hiss(s, low, high): n = int(RATE * s); f = np.fft.rfft(rng.standard_normal(n)); k = np.fft.rfftfreq(n, 1 / RATE); f[(k < low) | (k > high)] = 0; x = np.fft.irfft(f, n); return x / np.abs(x).max()
KIT = {"s": ends(hiss(.07, 3000, 11000) * np.exp(-40 * secs(.07)), .008, .02) * .30, "S": ends(hiss(.13, 1500, 9000) * np.exp(-20 * secs(.13)), .012, .03) * .42, "c": ends(hiss(.11, 900, 4500) * np.exp(-42 * secs(.11)), .001, .02) * .75,
       "k": ends(np.sin(2 * np.pi * np.cumsum(52 + 90 * np.exp(-secs(.2) * 40)) / RATE) * np.exp(-14 * secs(.2)), .001, .03) * 1.1, "t": ends(np.sin(2 * np.pi * 1250 * secs(.05)) * np.exp(-80 * secs(.05)), .001, .01) * .35}

def place(track, at, x, g): np.add.at(track, np.arange(int(at * RATE), int(at * RATE) + len(x)) % len(track), x * g)

def piece(home, scale, bpm, lead, second, beat, order="AABA", strum="x.xx.xx.", swing=.06, up=12, deep=0):
    half = 30 / bpm; bars = [(PARTS[p][i], CHORDS[p][i], p) for p in order for i in range(8)]; left, right, mid = (np.zeros(int(round(len(bars) * 8 * half * RATE))) for _ in range(3))
    def note(step, octave=0): return 440 * 2 ** ((home + octave + scale[step % 7] + 12 * (step // 7) - 69) / 12)
    for b, (tune, root, part) in enumerate(bars):
        steps = tune.split(); at = b * 8 * half; voice = second if part != "A" else lead
        for i, s in enumerate(steps):
            if s in ".-": continue
            held = 1 + next((k for k, n in enumerate(steps[i + 1:]) if n != "."), 7 - i); x = voice(note(int(s), up), held * half * .94); w = at + (i + (swing if i % 2 else 0)) * half; place(left, w, x, .23); place(right, w + .007, x, .27)
        r = root - 7 if root > 3 else root
        for i, h in enumerate(strum):
            if h == ".": continue
            for j, k in enumerate((0, 2, 4, 7) if i % 4 == 0 else (7, 4, 2)): x = uke(note(r + k + 7 * (r < -1), 0), half); g = .085 * (1.25 if i % 4 == 0 else .9); place(left, at + (i + (swing if i % 2 else 0)) * half + j * .011, x, g * 1.25); place(right, at + (i + (swing if i % 2 else 0)) * half + j * .011, x, g * .8)
        for i, k in ((0, 0), (4, 4 - 7 if r > 0 else 4)) + (((6, 2),) if b % 2 else ()): place(mid, at + i * half, bass(note(r + k, -12 + deep), half * 2.4), .33)
        for line in beat:
            for i, h in enumerate(line):
                if h != ".": place(mid, at + (i * 8 / len(line) + (swing if i * 8 // len(line) % 2 else 0)) * half, KIT[h], .42)
    for d, g in ((.031, .2), (.067, .15), (.109, .11), (.171, .08)): left += np.roll(right, int(d * RATE)) * g; right += np.roll(left, int(d * 1.13 * RATE)) * g * .9
    x = np.stack([left + mid, right + mid]); return np.tanh(x / np.abs(x).max() * 1.6) * .6

MUSIC = {
    "home": dict(home=60, scale=MAJOR, bpm=104, lead=whistle, second=bell, beat=["s.s.s.s."], order="AB", strum="x..x..x."),
    "meadow": dict(home=60, scale=MAJOR, bpm=126, lead=whistle, second=reed, beat=["k...c...", "s.sss.ss"]),
    "sea": dict(home=57, scale=LYDIAN, bpm=112, lead=bell, second=whistle, beat=["k.....k.", "S...S..."], order="ACBA", strum="x..x..x."),
    "wood": dict(home=62, scale=DORIAN, bpm=132, lead=reed, second=whistle, beat=["k..kc...", "t.t.t.tt"], order="ABCA", up=0),
    "town": dict(home=57, scale=MIXO, bpm=138, lead=reed, second=bell, beat=["k.k.c..k", "s.ss.ss."], order="ACBC", swing=.22, strum="..x...x.", up=12),
    "peak": dict(home=64, scale=MAJOR, bpm=120, lead=bell, second=reed, beat=["k...k...", "s.s.s.s.", "....t..."], order="CABA", up=12),
    "clouds": dict(home=61, scale=LYDIAN, bpm=140, lead=whistle, second=bell, beat=["k..kc.k.", "ssssssss"], order="ABCB"),
    "boss": dict(home=57, scale=MINOR, bpm=158, lead=reed, second=reed, beat=["k.k.c.kk", "s.s.s.s.", "t..t..t."], order="ACAB", swing=0, strum="x.x.x.xx", up=0, deep=0),
}

if __name__ == "__main__":
    OUT.mkdir(parents=True, exist_ok=True)
    for name, how in MUSIC.items():
        if sys.argv[1:] and name not in sys.argv[1:]: continue
        x = piece(**how); subprocess.run(["ffmpeg", "-v", "error", "-y", "-f", "f32le", "-ar", str(RATE), "-ac", "2", "-i", "-", "-c:a", "libvorbis", "-q:a", "1", "-map_metadata", "-1", "-fflags", "+bitexact", "-flags:a", "+bitexact", str(OUT / f"{name}.ogg")], input=x.T.astype("<f4").tobytes(), check=True)
        print(f"{name}: {x.shape[1] / RATE:.0f} s, loudness {np.sqrt((x ** 2).mean()):.2f}")
