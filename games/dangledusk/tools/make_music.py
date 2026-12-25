"""Composes the music into app/src/main/assets/music. Needs numpy and ffmpeg.

A little night band behind the screen: lute, harp, bamboo flute, a bowed fiddle, gongs, bells and hand drums. Every act has its own tune, scale and time.
"""
import pathlib, subprocess, sys
import numpy as np

RATE = 32000
OUT = pathlib.Path(__file__).resolve().parent.parent / "app/src/main/assets/music"
rng = np.random.default_rng(21)

def secs(s): return np.arange(int(RATE * s)) / RATE
def ends(x, a, r): a, r = max(1, int(RATE * a)), max(1, int(RATE * r)); x[:a] *= np.linspace(0, 1, a); x[-r:] *= np.linspace(1, 0, r); return x
def string(f, s, dull, last):
    n = int(RATE * s); p = max(2, int(RATE / f)); x = np.zeros(n + p + 1); b = rng.uniform(-1, 1, p); x[1:p + 1] = b - np.roll(b, max(1, p // 5)); x[1:p + 1] -= x[1:p + 1].mean()
    for i in range(p + 1, n, p): m = min(p, n - i); x[i:i + m] = last * ((1 - dull) * x[i - p:i - p + m] + dull * x[i - p - 1:i - p - 1 + m])
    return ends(x[1:n], .002, .15)
def lute(f, s): return string(f, .9, .5, .985) * .55
def harp(f, s): return string(f, 1.8, .4, .996) * .5
def low(f, s): return string(f, 1.4, .5, .992) * .9
def bell(f, s): t = secs(1.5); return ends(sum(a * np.sin(2 * np.pi * f * k * t) * np.exp(-d * t) for k, a, d in ((1, 1, 4), (2.76, .35, 7), (5.4, .12, 14)) if f * k < 14000), .002, .2) * .45
def gong(f, s): t = secs(2.6); return ends(sum(a * np.sin(2 * np.pi * f * k * t + k) * np.exp(-d * t) for k, a, d in ((1, 1, 1.6), (1.01, .7, 1.7), (1.52, .4, 2.4), (2.3, .3, 3), (3.1, .15, 5))), .006, .4) * .45
def flute(f, s):
    t = secs(s + .08); ph = 2 * np.pi * np.cumsum(f * (1 - .03 * np.exp(-t * 30)) * (1 + np.minimum(1, t * 2.5) * .006 * np.sin(2 * np.pi * 5.2 * t))) / RATE; h = rng.standard_normal(len(t)); h = h - np.convolve(h, np.ones(6) / 6, "same")
    return ends(np.sin(ph) + .22 * np.sin(2 * ph) + .06 * np.sin(3 * ph) + h * .07, .04, .07) * .42
def fiddle(f, s): t = secs(s + .06); ph = 2 * np.pi * f * t + np.minimum(1, t * 3) * .10 * np.sin(2 * np.pi * 5.6 * t); return ends(sum(np.sin(ph * k) / k ** 1.3 * (1.5 if 900 < f * k < 1900 else 1) for k in range(1, 12) if f * k < 9000), .05, .07) * .28
def pad(f, s): t = secs(s + .3); return ends(sum(np.sin(2 * np.pi * f * k * d * t) / k ** 1.8 for k in range(1, 5) for d in (.997, 1.003)), .25, .3) * .18
def hit(f, s, slap, d): t = secs(s); x = np.sin(2 * np.pi * np.cumsum(f * (1 + .8 * np.exp(-t * 40))) / RATE) * np.exp(-t * d); n = rng.standard_normal(len(t)); return ends(x + (n - np.roll(n, 2)) * np.exp(-t * 90) * slap, .001, .04)
KIT = {"D": hit(68, .5, .12, 8) * .9, "d": hit(105, .3, .15, 13) * .55, "t": hit(330, .12, .35, 38) * .32, "k": hit(560, .07, .5, 60) * .24, "i": hit(1900, .04, .25, 110) * .20, "s": ends(np.diff(rng.standard_normal(int(RATE * .09) + 1)), .02, .06) * .07, "o": hit(760, .10, .08, 45) * .34}

PENTA, MINOR5, DORIAN, HIJAZ, LYDIAN, MINOR = [0, 2, 4, 7, 9], [0, 3, 5, 7, 10], [0, 2, 3, 5, 7, 9, 10], [0, 1, 4, 5, 7, 8, 10], [0, 2, 4, 6, 7, 9, 11], [0, 2, 3, 5, 7, 8, 11]

def piece(home, scale, bpm, lead, tunes, order, roots, chop, beat, second=None, under=low, bed=None, steps=8, up=12, answer=0):
    """Bars of [steps] quavers. In a tune a number is a step of the scale, "." lets it ring and "-" is a rest."""
    q = 30 / bpm; bars = [(bar, roots[p][i], p) for p in order for i, bar in enumerate(tunes[p])]; left, right, mid = (np.zeros(int(round(len(bars) * steps * q * RATE))) for _ in range(3)); size = len(scale)
    def note(step, octave=0): return 440 * 2 ** ((home + octave + scale[step % size] + 12 * (step // size) - 69) / 12)
    def place(track, at, x, g): np.add.at(track, np.arange(int(at * RATE), int(at * RATE) + len(x)) % len(track), x * g)
    for b, (tune, root, part) in enumerate(bars):
        line = tune.split(); assert len(line) == steps, (part, tune); at = b * steps * q; voice = lead if part == "A" or second is None else second
        for i, s in enumerate(line):
            if s in ".-": continue
            held = 1 + next((k for k, n in enumerate(line[i + 1:]) if n != "."), steps - 1 - i); x = voice(note(int(s), up), held * q * .92); w = at + i * q + rng.uniform(0, .008); place(left, w, x, .30); place(right, w + .011, x, .24)
            if answer and i % 4 == 0: place(right, w + q * 3, bell(note(int(s), up + 12), q), .05 * answer)
        place(mid, at, under(note(root, -12), q * steps * .5), .40)
        if steps != 6: place(mid, at + steps // 2 * q + (q if steps == 7 else 0), under(note(root, -12) * 1.5, q * 2), .24)
        if bed is not None: [place(tr, at, bed(note(root + k), steps * q), .30) for k, tr in ((0, left), (2, right), (4 if size == 7 else 3, mid))]
        for i, k in enumerate(chop):
            if k != ".": place((left, right)[i % 2], at + i * steps / len(chop) * q, (harp if voice is not harp else lute)(note(root + int(k), 0), q), .13)
        for line in beat:
            for i, h in enumerate(line):
                if h != ".": place(mid if h in "Dd" else (right if h in "tio" else left), at + i * steps / len(line) * q, KIT[h], .5)
    for d, g in ((.037, .20), (.079, .16), (.131, .12), (.211, .08), (.317, .05)): left += np.roll(right, int(d * RATE)) * g; right += np.roll(left, int(d * 1.13 * RATE)) * g * .9
    x = np.stack([left + mid, right + mid]); return np.tanh(x / np.quantile(np.abs(x), .998) * 1.1) * .62

MUSIC = {
    "title": dict(home=62, scale=PENTA, bpm=72, lead=flute, second=harp, bed=pad, chop="0.2.3.2.", beat=[], order="AB", up=0, answer=1,
        tunes={"A": ["4 . . 3 4 . 5 .", "7 . . . 5 . 4 .", "3 . 4 . 2 . 1 .", "2 . . . . . - -"] , "B": ["7 . 8 . 7 . 5 .", "4 . 5 . 7 . . .", "5 4 3 . 2 . 1 .", "0 . . . . . - -"]}, roots={"A": [0, 3, 1, 3], "B": [0, 4, 3, 0]}),
    "lanterns": dict(home=62, scale=PENTA, bpm=104, lead=lute, second=flute, chop="..2.3.2.", beat=["D...d...", "..t...tk", "i.i.i.i."], order="AABA", answer=1, up=12,
        tunes={"A": ["0 2 3 . 2 3 5 .", "4 3 2 . 0 . - .", "0 2 3 5 6 . 5 3", "2 . 3 . 2 . - .", "0 2 3 . 2 3 5 .", "6 5 3 . 5 . - .", "7 . 5 3 4 3 2 0", "0 . . . - . - ."], "B": ["5 . . 6 7 . . .", "6 . 5 . 3 . . .", "4 . . 5 6 . 5 4", "3 . . . . . - .", "5 . . 6 7 . 8 .", "7 . 6 . 5 . . .", "3 4 5 . 4 . 2 .", "0 . . . . . - ."]}, roots={"A": [0, 0, 3, 1, 0, 3, 4, 0], "B": [0, 3, 1, 3, 0, 3, 1, 0]}),
    "bamboo": dict(home=57, scale=MINOR5, bpm=84, lead=flute, second=lute, chop="0...2..3", beat=["o..o..o.", "....k...", "s...s..."], order="ABAC", bed=pad, up=12,
        tunes={"A": ["4 . . . 3 . 2 .", "3 . . . . . - -", "2 . 3 . 4 . 5 .", "4 . . . . . - -"], "B": ["5 4 3 . 5 4 3 .", "2 3 4 . 2 . 0 .", "5 4 3 . 5 6 7 .", "5 . . . - . - ."], "C": ["7 . 5 . 4 . 3 .", "4 . 3 . 2 . 0 .", "1 . 2 . 3 . 1 .", "0 . . . . . - -"]}, roots={"A": [0, 2, 3, 0], "B": [0, 1, 2, 3], "C": [2, 1, 3, 0]}),
    "sea": dict(home=60, scale=LYDIAN, bpm=92, lead=harp, second=fiddle, steps=6, chop="024242", beat=["d.....", "s..s.."], order="ABAC", bed=pad, answer=1, up=12,
        tunes={"A": ["4 . 2 4 . 7", "6 . . 5 . .", "4 . 3 2 . 1", "2 . . . . -", "4 . 2 4 . 7", "8 . . 9 . .", "7 . 6 5 . 3", "4 . . . . -"], "B": ["2 . . 4 . .", "3 . . 1 . .", "2 . . 5 . .", "4 . . . . .", "5 . . 7 . .", "6 . . 4 . .", "3 . 4 5 . 1", "2 . . . . ."], "C": ["7 . 8 9 . 7", "8 . 6 4 . .", "5 . 6 7 . 5", "4 . . 2 . .", "3 . 4 5 . 3", "4 . 2 1 . .", "2 . 3 1 . -1", "0 . . . . -"]}, roots={"A": [0, 1, 4, 0, 0, 1, 3, 4], "B": [0, 1, 5, 4, 5, 1, 4, 0], "C": [0, 4, 5, 0, 1, 4, 4, 0]}),
    "dunes": dict(home=62, scale=HIJAZ, bpm=112, lead=lute, second=fiddle, chop="..0..4..", beat=["D..dD.d.", ".tt..t.t", "i.iii.ii"], order="ABAC", up=0,
        tunes={"A": ["0 1 2 . 3 2 1 .", "2 . 1 . 0 . - .", "4 . 5 4 3 2 3 .", "2 . . . - . - .", "4 5 6 . 5 4 3 .", "4 . 3 2 1 . - .", "2 3 2 1 0 1 -1 .", "0 . . . - . - ."], "B": ["7 . . . 8 7 6 .", "7 . . 5 4 . . .", "5 . . 6 5 4 3 .", "4 . . . . . - ."], "C": ["7 7 8 7 6 5 6 .", "5 5 6 5 4 3 4 .", "3 4 3 2 1 2 1 .", "0 . 0 . 0 . - ."]}, roots={"A": [0, 0, 3, 0, 4, 1, 1, 0], "B": [0, 0, 3, 0], "C": [0, 3, 1, 0]}),
    "clock": dict(home=65, scale=DORIAN, bpm=116, lead=bell, second=lute, steps=7, chop="0.24.24", beat=["o.k.o.k", "D...d..", "iiiiiii"], order="AABA", up=0, answer=0,
        tunes={"A": ["4 . 3 4 . 2 .", "3 . 2 3 . 1 .", "2 . 1 2 3 4 5", "4 . . . . - .", "7 . 6 7 . 5 .", "6 . 5 6 . 4 .", "3 4 5 4 3 2 1", "0 . . . . - ."], "B": ["2 4 7 . 6 5 4", "3 5 8 . 7 6 5", "4 6 9 . 8 7 6", "7 . . 4 . . .", "9 8 7 . 5 . 4", "8 7 6 . 4 . 3", "2 3 4 3 2 1 -1", "0 . . . . - ."]}, roots={"A": [0, 3, 0, 4, 0, 3, 4, 0], "B": [0, 1, 4, 0, 5, 4, 4, 0]}),
    "storm": dict(home=57, scale=MINOR, bpm=126, lead=fiddle, second=flute, chop="0.4.2.4.", beat=["D.dd..d.", "..t.t.tt", "D......."], order="ABAC", bed=pad, up=12,
        tunes={"A": ["0 . . 2 4 . 3 2", "3 . . 1 -1 . . .", "0 . . 2 4 . 5 6", "7 . . . . . - .", "7 . . 5 4 . 3 2", "5 . . 3 2 . 1 .", "2 . 1 . 0 . -1 .", "0 . . . . . - ."], "B": ["4 . . . 7 . . .", "8 . 7 . 6 . 4 .", "5 . . . 7 . . .", "4 . . . . . - ."], "C": ["9 8 7 . 8 7 6 .", "7 6 5 . 4 . 2 .", "3 4 5 3 2 3 4 2", "1 . 4 . 0 . - ."]}, roots={"A": [0, 4, 0, 5, 0, 3, 4, 0], "B": [0, 4, 5, 4], "C": [0, 5, 3, 4]}),
    "boss": dict(home=62, scale=MINOR, bpm=144, lead=lute, second=fiddle, chop="0.0.4.0.", beat=["D.D.d.D.", "..tk..tk", "i.i.i.ii", "D......."], order="ABAC", under=gong, up=0,
        tunes={"A": ["0 0 2 0 3 0 4 .", "0 0 2 0 1 . -1 .", "0 0 2 0 3 0 5 .", "4 3 2 1 0 . - .", "4 4 5 4 7 . 4 .", "3 3 4 3 5 . 3 .", "2 3 4 2 1 2 3 1", "0 . 4 . 0 . - ."], "B": ["7 . . . 6 . 5 .", "4 . . . . . - .", "5 . . . 4 . 3 .", "4 . . . . . - ."], "C": ["7 . . 8 9 . 8 7", "8 . . 6 4 . . .", "5 6 7 5 4 5 6 4", "7 . 7 . 7 . - ."]}, roots={"A": [0, 4, 0, 4, 0, 3, 4, 0], "B": [0, 4, 3, 4], "C": [0, 4, 3, 0]}),
}

if __name__ == "__main__":
    OUT.mkdir(parents=True, exist_ok=True)
    for name, how in MUSIC.items():
        if sys.argv[1:] and name not in sys.argv[1:]: continue
        x = piece(**how); subprocess.run(["ffmpeg", "-v", "error", "-y", "-f", "f32le", "-ar", str(RATE), "-ac", "2", "-i", "-", "-c:a", "libvorbis", "-q:a", "1", "-map_metadata", "-1", "-fflags", "+bitexact", "-flags:a", "+bitexact", str(OUT / f"{name}.ogg")], input=x.T.astype("<f4").tobytes(), check=True)
        print(f"{name}: {x.shape[1] / RATE:.0f} s, loudness {np.sqrt((x ** 2).mean()):.2f}, peak {np.abs(x).max():.2f}")
