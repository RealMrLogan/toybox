"""Composes the music into app/src/main/assets/music. Needs numpy and ffmpeg.

A waltz that rocks in six, for felt piano, harp, flute and low strings. Every place has the same tune in other colours.
"""
import pathlib, subprocess, sys
import numpy as np

RATE = 32000
OUT = pathlib.Path(__file__).resolve().parent.parent / "app/src/main/assets/music"
rng = np.random.default_rng(3)

# Bars of six quavers, in steps of a seven-note scale; "." lets the last note ring, "-" is a rest.
A = ["4 . 5 4 . 2", "0 . . . 1 2", "3 . 4 5 . 7", "4 . . . - -", "5 . 6 7 . 5", "4 . 2 0 . 2", "1 . 2 3 . 1", "0 . . . - 2"]
B = ["7 . . 9 . 8", "7 . 5 4 . .", "5 . . 7 . 5", "4 . . 2 . .", "7 . . 9 . 11", "10 . 9 7 . .", "8 . 7 5 . 6", "7 . . . - -"]
C = ["- 2 4 7 . 4", "- 3 5 8 . 5", "- 2 4 9 . 7", "8 . 7 5 . .", "- 0 3 7 . 5", "- 2 4 6 . 4", "5 . 3 1 . 3", "2 . . 4 . ."]
CHORDS = {"A": [0, 5, 3, 0, 5, 0, 4, 0], "B": [0, 3, 3, 0, 0, 4, 1, 0], "C": [0, 1, 0, 4, 3, 0, 1, 4]}
PARTS = {"A": A, "B": B, "C": C}
MAJOR, DORIAN, LYDIAN, MIXO, MINOR, HIJAZ = [0, 2, 4, 5, 7, 9, 11], [0, 2, 3, 5, 7, 9, 10], [0, 2, 4, 6, 7, 9, 11], [0, 2, 4, 5, 7, 9, 10], [0, 2, 3, 5, 7, 8, 11], [0, 1, 4, 5, 7, 8, 10]

def secs(s): return np.arange(int(RATE * s)) / RATE
def ends(x, a, r): a, r = max(1, int(RATE * a)), max(1, int(RATE * r)); x[:a] *= np.linspace(0, 1, a); x[-r:] *= np.linspace(1, 0, r); return x
def sums(f, t, parts): return sum(a * np.sin(2 * np.pi * f * k * t) * np.exp(-d * t) for k, a, d in parts if f * k < 14000)
def piano(f, s): t = secs(s + .5); hit = rng.standard_normal(len(t)) * np.exp(-t * 160) * .10; return ends(sums(f, t, ((1, 1, 2.2), (2.001, .34, 3.4), (3.004, .12, 5), (4.01, .05, 8))) + hit, .004, .35) * .8
def harp(f, s): t = secs(max(.7, s)); return ends(sums(f, t, ((1, 1, 3.6), (2, .42, 6), (3, .2, 9), (5, .06, 15))), .002, .25) * .8
def flute(f, s): t = secs(s + .08); v = np.minimum(1, t * 3) * .006; ph = 2 * np.pi * f * t + v * f / 5 * np.sin(2 * np.pi * 5 * t); air = np.convolve(rng.standard_normal(len(t)), np.ones(5) / 5, "same") * .05; return ends(np.sin(ph) + .16 * np.sin(2 * ph) + .05 * np.sin(3 * ph) + air, .05, .10) * .6
def box(f, s): t = secs(1.0); return ends(sums(f * 2, t, ((1, 1, 5), (3.9, .25, 11), (8.2, .06, 20))), .002, .2) * .6
def viola(f, s): t = secs(s + .15); ph = 2 * np.pi * f * t + .05 * np.sin(2 * np.pi * 5.3 * t); return ends(sum(np.sin(ph * k) / k ** 1.5 for k in range(1, 9) if f * k < 9000), .09, .16) * .42
def low(f, s): t = secs(s); return ends(sum(np.sin(2 * np.pi * f * k * t) / k ** 1.7 for k in range(1, 6)) * np.exp(-1.5 * t), .02, .12)
def hiss(s, lo, hi): n = int(RATE * s); f = np.fft.rfft(rng.standard_normal(n)); k = np.fft.rfftfreq(n, 1 / RATE); f[(k < lo) | (k > hi)] = 0; x = np.fft.irfft(f, n); return x / np.abs(x).max()
KIT = {"b": ends(hiss(.20, 1800, 7000), .05, .13) * .20, "s": ends(hiss(.09, 3500, 11000) * np.exp(-30 * secs(.09)), .01, .03) * .24, "k": ends(np.sin(2 * np.pi * np.cumsum(48 + 60 * np.exp(-secs(.25) * 35)) / RATE) * np.exp(-11 * secs(.25)), .002, .05), "d": ends(np.sin(2 * np.pi * np.cumsum(150 + 60 * np.exp(-secs(.16) * 30)) / RATE) * np.exp(-20 * secs(.16)), .002, .03) * .7, "g": ends(sums(2600, secs(.3), ((1, 1, 14), (1.51, .6, 18))), .002, .1) * .2}
def place(track, at, x, g): np.add.at(track, np.arange(int(at * RATE), int(at * RATE) + len(x)) % len(track), x * g)

def piece(home, scale, bpm, lead, second, beat, order="AABA", up=12, pad=True, harpy=True, sway=.05):
    """[bpm] counts dotted beats, two to a bar."""
    q = 20 / bpm; bars = [(PARTS[p][i], CHORDS[p][i], p) for p in order for i in range(8)]; left, right, mid = (np.zeros(int(round(len(bars) * 6 * q * RATE))) for _ in range(3))
    def note(step, octave=0): return 440 * 2 ** ((home + octave + scale[step % 7] + 12 * (step // 7) - 69) / 12)
    lean = lambda i: (sway if i % 3 else 0) * q
    for b, (tune, root, part) in enumerate(bars):
        steps = tune.split(); at = b * 6 * q; voice = lead if part == "A" else second; r = root - 7 if root > 3 else root
        for i, s in enumerate(steps):
            if s in ".-": continue
            held = 1 + next((k for k, n in enumerate(steps[i + 1:]) if n != "."), 5 - i); x = voice(note(int(s), up), held * q * .96); w = at + i * q + lean(i) + rng.uniform(0, .006); place(left, w, x, .25); place(right, w + .009, x, .21)
        for i, k in enumerate((0, 4, 7, 9, 7, 4) if harpy else (0, 2, 4, 7, 4, 2)): x = (harp if harpy else piano)(note(r + k), q * 2); g = .12 * (1.15 if i % 3 == 0 else .85); w = at + i * q + lean(i); place(left, w, x, g * .7); place(right, w, x, g * 1.25)
        place(mid, at, low(note(r, -12), q * 3.2), .30); place(mid, at + 3 * q, low(note(r + (4 if r < 0 else -3), -12), q * 2.6), .20)
        if pad: [place(tr, at, viola(note(r + k), q * 5.9), .055) for k, tr in ((2, left), (4, right), (7, left))]
        for line in beat:
            for i, h in enumerate(line):
                if h != ".": place(mid, at + i * 6 / len(line) * q + lean(i * 6 // len(line)), KIT[h], .42)
    for d, g in ((.037, .22), (.079, .18), (.131, .14), (.211, .10), (.317, .07)): left += np.roll(right, int(d * RATE)) * g; right += np.roll(left, int(d * 1.17 * RATE)) * g * .9
    x = np.stack([left + mid, right + mid]); return np.tanh(x / np.abs(x).max() * 1.5) * .6

MUSIC = {
    "home": dict(home=58, scale=MAJOR, bpm=50, lead=piano, second=box, beat=[], order="AB", pad=True),
    "poppies": dict(home=62, scale=MAJOR, bpm=68, lead=flute, second=piano, beat=["k..b..", "s.ss.s"], order="AABA"),
    "lakes": dict(home=60, scale=LYDIAN, bpm=58, lead=piano, second=flute, beat=["k.....", "b..b.."], order="ACBA"),
    "wood": dict(home=57, scale=DORIAN, bpm=72, lead=viola, second=flute, beat=["k..d.d", "s.ss.s"], order="ABCA", harpy=False),
    "mills": dict(home=64, scale=MIXO, bpm=76, lead=flute, second=viola, beat=["k.dk.d", "ssssss"], order="ACAB"),
    "snow": dict(home=65, scale=MAJOR, bpm=60, lead=box, second=viola, beat=["g..g..", "s....."], order="CABA", up=0),
    "canyon": dict(home=57, scale=HIJAZ, bpm=78, lead=viola, second=flute, beat=["k.dd.d", "s.ss.s"], order="ABAC", harpy=True),
    "boss": dict(home=57, scale=MINOR, bpm=92, lead=viola, second=piano, beat=["k.kd.k", "ssssss", "...b.."], order="ACAB", harpy=False, sway=0),
}

if __name__ == "__main__":
    OUT.mkdir(parents=True, exist_ok=True)
    for name, how in MUSIC.items():
        if sys.argv[1:] and name not in sys.argv[1:]: continue
        x = piece(**how); subprocess.run(["ffmpeg", "-v", "error", "-y", "-f", "f32le", "-ar", str(RATE), "-ac", "2", "-i", "-", "-c:a", "libvorbis", "-q:a", "1", "-map_metadata", "-1", "-fflags", "+bitexact", "-flags:a", "+bitexact", str(OUT / f"{name}.ogg")], input=x.T.astype("<f4").tobytes(), check=True)
        print(f"{name}: {x.shape[1] / RATE:.0f} s, loudness {np.sqrt((x ** 2).mean()):.2f}")
