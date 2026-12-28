"""Composes the music into app/src/main/assets/music. Needs numpy and ffmpeg.

A lazy winter swing for celesta, clarinet, glass and plucked bass, with sleigh bells. Every place has the same tune in other clothes.
"""
import pathlib, subprocess, sys
import numpy as np

RATE = 32000
OUT = pathlib.Path(__file__).resolve().parent.parent / "app/src/main/assets/music"
rng = np.random.default_rng(11)

# Bars of eight swung quavers, in steps of a seven-note scale; "." lets the last note ring, "-" is a rest.
A = ["- 4 7 . 6 4 5 .", "4 . 2 . - - 1 2", "3 . 5 . 4 3 2 .", "1 . . . - - - -", "- 4 7 . 6 4 9 .", "8 . 7 . - - 5 6", "7 . 5 4 3 . 1 .", "0 . . . - - - -"]
B = ["9 . . 8 7 . 5 .", "7 . . . - 5 6 7", "8 . . 7 6 . 4 .", "6 . . . - - - -", "9 . . 8 7 . 11 .", "10 . 9 . 7 . 5 .", "4 . 5 6 7 . 8 .", "4 . . . - - - -"]
C = ["0 2 4 7 - 4 2 .", "1 3 5 8 - 5 3 .", "2 4 6 9 - 6 4 .", "4 . . . 7 . . .", "3 5 7 10 - 7 5 .", "2 4 7 9 - 7 4 .", "1 3 5 . 4 . 1 .", "0 . . . - - - -"]
PARTS = {"A": A, "B": B, "C": C}
CHORDS = {"A": [0, 5, 1, 4, 0, 3, 4, 0], "B": [3, 0, 4, 2, 3, 5, 1, 4], "C": [0, 1, 2, 5, 3, 0, 4, 0]}
MAJOR, DORIAN, LYDIAN, MIXO, MINOR = [0, 2, 4, 5, 7, 9, 11], [0, 2, 3, 5, 7, 9, 10], [0, 2, 4, 6, 7, 9, 11], [0, 2, 4, 5, 7, 9, 10], [0, 2, 3, 5, 7, 8, 11]

def secs(s): return np.arange(int(RATE * s)) / RATE
def ends(x, a, r): a, r = max(1, int(RATE * a)), max(1, int(RATE * r)); x[:a] *= np.linspace(0, 1, a); x[-r:] *= np.linspace(1, 0, r); return x
def sums(f, t, parts): return sum(a * np.sin(2 * np.pi * f * k * t) * np.exp(-d * t) for k, a, d in parts if f * k < 14000)
def celesta(f, s): t = secs(max(.9, s + .3)); return ends(sums(f, t, ((1, 1, 3.4), (4, .22, 7), (2, .16, 5), (9.1, .04, 22))), .002, .3) * .75
def clarinet(f, s): t = secs(s + .06); ph = 2 * np.pi * f * t + np.minimum(1, t * 3) * .05 * np.sin(2 * np.pi * 5 * t); return ends(np.sin(ph) + .42 * np.sin(3 * ph) * (f * 3 < 9000) + .16 * np.sin(5 * ph) * (f * 5 < 9000) + .05 * np.sin(2 * ph), .035, .07) * .40
def glass(f, s): t = secs(s + .35); return ends(np.sin(2 * np.pi * f * t) * (1 + .18 * np.sin(2 * np.pi * 4.4 * t)) + .12 * np.sin(4 * np.pi * f * t), .12, .3) * .5
def pizz(f, s): t = secs(.5); return ends(sums(f, t, ((1, 1, 9), (2, .5, 13), (3, .3, 18), (4, .12, 24))), .002, .1) * .8
def bass(f, s): t = secs(min(.7, s + .15)); return ends(sums(f, t, ((1, 1, 4), (2, .55, 6), (3, .2, 9), (4, .08, 14))), .004, .08)
def hiss(s, lo, hi): n = int(RATE * s); f = np.fft.rfft(rng.standard_normal(n)); k = np.fft.rfftfreq(n, 1 / RATE); f[(k < lo) | (k > hi)] = 0; x = np.fft.irfft(f, n); return x / np.abs(x).max()
KIT = {"j": ends(hiss(.11, 6500, 13000) * np.exp(-34 * secs(.11)) + .5 * sums(5200, secs(.11), ((1, 1, 30), (1.31, .8, 34), (1.73, .5, 40))), .002, .03) * .16, "b": ends(hiss(.22, 1500, 6500), .06, .12) * .17,
       "k": ends(np.sin(2 * np.pi * np.cumsum(50 + 60 * np.exp(-secs(.22) * 38)) / RATE) * np.exp(-12 * secs(.22)), .002, .05), "t": ends(np.sin(2 * np.pi * 1450 * secs(.05)) * np.exp(-80 * secs(.05)), .001, .01) * .22, "c": ends(np.sin(2 * np.pi * 900 * secs(.05)) * np.exp(-90 * secs(.05)), .001, .01) * .22}
def place(track, at, x, g): np.add.at(track, np.arange(int(at * RATE), int(at * RATE) + len(x)) % len(track), x * g)

def piece(home, scale, bpm, lead, second, beat, order="AABA", up=12, pad=False, swing=.62):
    """Two swung quavers to a beat, four beats to a bar."""
    beat_s = 60 / bpm; bar = 4 * beat_s; bars = [(PARTS[p][i], CHORDS[p][i], p) for p in order for i in range(8)]; left, right, mid = (np.zeros(int(round(len(bars) * bar * RATE))) for _ in range(3))
    def note(step, octave=0): return 440 * 2 ** ((home + octave + scale[step % 7] + 12 * (step // 7) - 69) / 12)
    when = lambda i: (i // 2 + (swing if i % 2 else 0)) * beat_s
    for b, (tune, root, part) in enumerate(bars):
        steps = tune.split(); at = b * bar; voice = second if part == "B" else lead; r = root - 7 if root > 3 else root
        for i, s in enumerate(steps):
            if s in ".-": continue
            held = 1 + next((k for k, n in enumerate(steps[i + 1:]) if n != "."), 7 - i); x = voice(note(int(s), up), (when(i + held) - when(i)) * .92); w = at + when(i) + rng.uniform(0, .008); place(left, w, x, .25); place(right, w + .008, x, .21)
        for i, k in enumerate((0, 4, 2, 4)): place(mid, at + i * beat_s, bass(note(r + k if i else r, -12), beat_s * .8), .34 if i % 2 == 0 else .26)
        for i, ks in ((1, (2, 4)), (3, (4, 6)), (6, (2, 6))): [place(tr, at + when(i), pizz(note(r + k), .3), .10) for k, tr in zip(ks, (left, right))]
        if pad: [place(tr, at, glass(note(r + k), bar * .96), .07) for k, tr in ((2, left), (4, right), (6, left))]
        for line in beat:
            for i, h in enumerate(line):
                if h != ".": place(mid, at + when(i), KIT[h], .42)
    for d, g in ((.031, .20), (.067, .17), (.113, .13), (.191, .10), (.293, .07)): left += np.roll(right, int(d * RATE)) * g; right += np.roll(left, int(d * 1.17 * RATE)) * g * .9
    x = np.stack([left + mid, right + mid]); return np.tanh(x / np.abs(x).max() * 1.5) * .6

MUSIC = {
    "home": dict(home=60, scale=MAJOR, bpm=84, lead=celesta, second=glass, beat=["..j...j."], order="ACBA", pad=True),
    "cottage": dict(home=62, scale=MAJOR, bpm=104, lead=clarinet, second=celesta, beat=["k...k...", "..j...j.", "j.j.j.j."], order="AABA"),
    "train": dict(home=57, scale=DORIAN, bpm=126, lead=clarinet, second=glass, beat=["k...k...", "bbbbbbbb"], order="ACAB"),
    "greenhouse": dict(home=64, scale=LYDIAN, bpm=96, lead=pizz, second=clarinet, beat=["k.....k.", "..t..t.t"], order="CABA", up=12),
    "lighthouse": dict(home=59, scale=MIXO, bpm=88, lead=glass, second=celesta, beat=["b...b...", "......j."], order="ABCA", pad=True),
    "clock": dict(home=58, scale=MAJOR, bpm=112, lead=celesta, second=clarinet, beat=["t.c.t.c.", "k.....k."], order="ACBA", swing=.5),
    "dome": dict(home=61, scale=LYDIAN, bpm=80, lead=celesta, second=glass, beat=["k.......", "....j..."], order="CBCA", pad=True),
    "dash": dict(home=60, scale=MINOR, bpm=144, lead=clarinet, second=celesta, beat=["k.k.k.k.", "jjjjjjjj", "..b...b."], order="ACAB"),
}

if __name__ == "__main__":
    OUT.mkdir(parents=True, exist_ok=True)
    for name, how in MUSIC.items():
        if sys.argv[1:] and name not in sys.argv[1:]: continue
        x = piece(**how); subprocess.run(["ffmpeg", "-v", "error", "-y", "-f", "f32le", "-ar", str(RATE), "-ac", "2", "-i", "-", "-c:a", "libvorbis", "-q:a", "1", "-map_metadata", "-1", "-fflags", "+bitexact", "-flags:a", "+bitexact", str(OUT / f"{name}.ogg")], input=x.T.astype("<f4").tobytes(), check=True)
        print(f"{name}: {x.shape[1] / RATE:.0f} s, loudness {np.sqrt((x ** 2).mean()):.2f}")
