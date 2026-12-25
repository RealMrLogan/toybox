"""Composes the music into app/src/main/assets/music. Needs numpy and ffmpeg.

A march for a toy band: marimba, xylophone, recorder, clarinet, a plucked bass and wood blocks. Every place has the same tune in other clothes.
"""
import pathlib, subprocess, sys
import numpy as np

RATE = 32000
OUT = pathlib.Path(__file__).resolve().parent.parent / "app/src/main/assets/music"
rng = np.random.default_rng(8)

# Bars of eight quavers, in steps of a seven-note scale; "." lets the last note ring, "-" is a rest.
A = ["0 . 2 4 5 4 2 .", "3 . 2 1 0 . - .", "1 . 3 5 6 5 3 .", "4 . 3 2 1 . - .", "0 . 2 4 5 4 2 4", "7 . 5 4 5 . 3 .", "4 2 0 2 3 1 -1 1", "0 . 0 . 0 . - ."]
B = ["7 . 7 6 5 . 4 .", "5 . 5 4 3 . - .", "6 . 6 5 4 . 3 .", "4 . 4 3 2 . - .", "3 4 5 . 4 5 6 .", "7 . 9 . 8 . 6 .", "7 5 4 2 3 1 4 1", "0 . 4 . 0 . - ."]
C = ["- 4 - 4 7 . 4 .", "- 5 - 5 8 . 5 .", "- 4 - 4 9 . 7 .", "8 7 6 5 4 . - .", "- 2 - 2 5 . 2 .", "- 3 - 3 7 . 5 .", "4 5 6 7 8 . 6 .", "7 . . . - . - ."]
CHORDS = {"A": [0, 0, 1, 4, 0, 3, 4, 0], "B": [0, 3, 1, 0, 3, 4, 4, 0], "C": [0, 3, 0, 4, 5, 3, 4, 0]}
PARTS = {"A": A, "B": B, "C": C}
MAJOR, DORIAN, LYDIAN, MIXO, MINOR = [0, 2, 4, 5, 7, 9, 11], [0, 2, 3, 5, 7, 9, 10], [0, 2, 4, 6, 7, 9, 11], [0, 2, 4, 5, 7, 9, 10], [0, 2, 3, 5, 7, 8, 11]

def secs(s): return np.arange(int(RATE * s)) / RATE
def ends(x, a, r): a, r = max(1, int(RATE * a)), max(1, int(RATE * r)); x[:a] *= np.linspace(0, 1, a); x[-r:] *= np.linspace(1, 0, r); return x
def sums(f, t, parts): return sum(a * np.sin(2 * np.pi * f * k * t) * np.exp(-d * t) for k, a, d in parts if f * k < 14000)
def thump(t, g, d=300): return rng.standard_normal(len(t)) * np.exp(-t * d) * g
def marimba(f, s): t = secs(.8); return ends(sums(f, t, ((1, 1, 6), (3.95, .22, 18), (9.8, .05, 40))) + thump(t, .06), .002, .2) * .9
def xylo(f, s): t = secs(.5); return ends(sums(f, t, ((1, 1, 11), (3, .4, 20), (6.1, .15, 40))) + thump(t, .10), .001, .1) * .7
def box(f, s): t = secs(1.0); return ends(sums(f * 2, t, ((1, 1, 5), (3.9, .25, 11), (8.2, .06, 20))), .002, .2) * .5
def recorder(f, s): t = secs(s + .05); ph = 2 * np.pi * f * t + np.minimum(1, t * 4) * .05 * np.sin(2 * np.pi * 5 * t); return ends(np.sin(ph) + .10 * np.sin(2 * ph) + .12 * np.sin(3 * ph) + thump(t, .10, 60), .025, .05) * .55
def clarinet(f, s): t = secs(s + .05); ph = 2 * np.pi * f * t + np.minimum(1, t * 3) * .04 * np.sin(2 * np.pi * 5 * t); return ends(sum(np.sin(ph * k) / k ** 1.25 for k in (1, 3, 5, 7) if f * k < 9000), .03, .06) * .48
def bass(f, s): t = secs(.6); return ends(sum(np.sin(2 * np.pi * f * k * t) / k ** 1.5 * np.exp(-(4 + k) * t) for k in range(1, 7)), .004, .1)
def tuba(f, s): t = secs(s); return ends(sum(np.sin(2 * np.pi * f * k * t) / k ** 1.4 for k in range(1, 7)), .02, .05) * .6
def hiss(s, lo, hi): n = int(RATE * s); f = np.fft.rfft(rng.standard_normal(n)); k = np.fft.rfftfreq(n, 1 / RATE); f[(k < lo) | (k > hi)] = 0; x = np.fft.irfft(f, n); return x / np.abs(x).max()
def wood(f): t = secs(.09); return ends(sums(f, t, ((1, 1, 50), (1.6, .5, 70))) , .001, .02)
KIT = {"w": wood(820) * .42, "o": wood(560) * .42, "k": ends(np.sin(2 * np.pi * np.cumsum(52 + 70 * np.exp(-secs(.22) * 35)) / RATE) * np.exp(-12 * secs(.22)), .002, .05), "s": ends(hiss(.12, 1500, 9000) * np.exp(-26 * secs(.12)), .001, .03) * .30, "h": ends(hiss(.05, 5000, 14000) * np.exp(-60 * secs(.05)), .001, .02) * .16, "j": ends(hiss(.12, 6000, 15000) * np.exp(-22 * secs(.12)), .004, .04) * .20, "c": ends(hiss(.7, 3000, 14000) * np.exp(-6 * secs(.7)), .002, .2) * .22}
def place(track, at, x, g): np.add.at(track, np.arange(int(at * RATE), int(at * RATE) + len(x)) % len(track), x * g)

def piece(home, scale, bpm, lead, second, beat, order="AABA", up=12, low=bass, chop=marimba, swing=.10):
    q = 30 / bpm; bars = [(PARTS[p][i], CHORDS[p][i], p) for p in order for i in range(8)]; left, right, mid = (np.zeros(int(round(len(bars) * 8 * q * RATE))) for _ in range(3))
    def note(step, octave=0): return 440 * 2 ** ((home + octave + scale[step % 7] + 12 * (step // 7) - 69) / 12)
    late = lambda i: swing * q if i % 2 else 0
    for b, (tune, root, part) in enumerate(bars):
        steps = tune.split(); at = b * 8 * q; voice = lead if part == "A" else second; r = root - 7 if root > 3 else root
        for i, s in enumerate(steps):
            if s in ".-": continue
            held = 1 + next((k for k, n in enumerate(steps[i + 1:]) if n != "."), 7 - i); x = voice(note(int(s), up), held * q * .85); w = at + i * q + late(i) + rng.uniform(0, .005); place(left, w, x, .25); place(right, w + .008, x, .21)
        for i in (0, 4): place(mid, at + i * q, low(note(r if i == 0 else r + (4 if r < 0 else -3), -12), q * 1.6), .36)
        for i in (2, 6): [place(tr, at + i * q, chop(note(r + k), q), .10) for k, tr in ((2, left), (4, right), (7, left))]
        for line in beat:
            for i, h in enumerate(line):
                if h != ".": place(mid if h in "kso" else right if h in "wj" else left, at + i * 8 / len(line) * q + late(i * 8 // len(line)), KIT[h], .42)
        if beat and b % 8 == 7: [place(mid, at + (4 + i) * q + late(i), KIT[h], .42) for i, h in enumerate("wowo")]
    for d, g in ((.031, .18), (.067, .14), (.109, .10), (.173, .06)): left += np.roll(right, int(d * RATE)) * g; right += np.roll(left, int(d * 1.17 * RATE)) * g * .9
    x = np.stack([left + mid, right + mid]); return np.tanh(x / np.abs(x).max() * 1.6) * .6

MUSIC = {
    "title": dict(home=60, scale=MAJOR, bpm=96, lead=box, second=marimba, beat=[], order="AB", up=0),
    "pond": dict(home=60, scale=MAJOR, bpm=112, lead=xylo, second=recorder, beat=["k...k...", "..w...w.", "hhhhhhhh"], order="AABA"),
    "town": dict(home=65, scale=MAJOR, bpm=120, lead=clarinet, second=xylo, beat=["k.s.k.s.", "hhhhhhhh", ".....o.w"], order="ABCA", up=0, low=tuba),
    "quay": dict(home=62, scale=MIXO, bpm=108, lead=recorder, second=marimba, beat=["k..k..k.", "jjjjjjjj", "..w..w.w"], order="ACAB", swing=0),
    "fair": dict(home=67, scale=LYDIAN, bpm=126, lead=recorder, second=clarinet, beat=["k.s.k.ss", "h.h.h.h."], order="ACBA", up=0, low=tuba, chop=xylo),
    "frost": dict(home=57, scale=DORIAN, bpm=104, lead=box, second=clarinet, beat=["k...k...", "jjjjjjjj"], order="ACBA", up=12),
    "rocket": dict(home=62, scale=LYDIAN, bpm=118, lead=marimba, second=recorder, beat=["k.k.s...", "hhhhhhhh", "...w..o."], order="CABA"),
    "boss": dict(home=57, scale=MINOR, bpm=138, lead=clarinet, second=xylo, beat=["k.kks.k.", "hhhhhhhh", "..o...ow"], order="ACAB", low=tuba, swing=0),
}

if __name__ == "__main__":
    OUT.mkdir(parents=True, exist_ok=True)
    for name, how in MUSIC.items():
        if sys.argv[1:] and name not in sys.argv[1:]: continue
        x = piece(**how); subprocess.run(["ffmpeg", "-v", "error", "-y", "-f", "f32le", "-ar", str(RATE), "-ac", "2", "-i", "-", "-c:a", "libvorbis", "-q:a", "1", "-map_metadata", "-1", "-fflags", "+bitexact", "-flags:a", "+bitexact", str(OUT / f"{name}.ogg")], input=x.T.astype("<f4").tobytes(), check=True)
        print(f"{name}: {x.shape[1] / RATE:.0f} s, loudness {np.sqrt((x ** 2).mean()):.2f}")
