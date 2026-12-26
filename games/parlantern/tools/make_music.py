"""Composes the music into app/src/main/assets/music. Needs numpy and ffmpeg.

An evening waltz for a small band: a guitar, a double bass, an accordion, a vibraphone and a clarinet. It stays thin and low, because people talk over it.
Each town plays its own tune from the same few bars.
"""
import pathlib, subprocess, sys
import numpy as np

RATE = 32000
OUT = pathlib.Path(__file__).resolve().parent.parent / "app/src/main/assets/music"
rng = np.random.default_rng(21)

# Bars of six quavers in steps of a seven-note scale; "." lets the last note ring, "-" is a rest.
TUNES = {
    "A": (["4 . . . 3 2", "4 . . . . .", "5 . . . 4 3", "1 . . . . .", "3 . . . 2 1", "3 . 6 . 5 .", "4 . 2 . 1 .", "0 . . . - ."], [0, 0, 3, 3, 1, 4, 4, 0]),
    "B": (["7 . . . 6 5", "6 . 4 . . .", "5 . . . 4 3", "4 . 2 . . .", "3 4 5 . 7 .", "6 . . . 4 .", "8 . 6 . 5 4", "7 . . . - ."], [0, 2, 3, 0, 1, 4, 4, 0]),
    "C": (["- . 4 . 7 .", "9 . . . 8 .", "- . 5 . 7 .", "8 . . . . .", "- . 3 . 5 .", "7 . 6 . 5 .", "4 . 6 . 8 .", "7 . . . - ."], [5, 5, 3, 3, 1, 1, 4, 0]),
    "D": (["0 2 4 2 4 7", "6 . 4 . . .", "3 5 7 5 7 10", "9 . 7 . . .", "8 . 7 . 5 .", "4 . 5 . 7 .", "6 . 4 . 1 .", "0 . . . - ."], [0, 0, 3, 5, 1, 0, 4, 0]),
}
MAJOR, DORIAN, LYDIAN, MIXO, MINOR = [0, 2, 4, 5, 7, 9, 11], [0, 2, 3, 5, 7, 9, 10], [0, 2, 4, 6, 7, 9, 11], [0, 2, 4, 5, 7, 9, 10], [0, 2, 3, 5, 7, 8, 11]

def secs(s): return np.arange(int(RATE * s)) / RATE
def ends(x, a, r): a, r = max(1, int(RATE * a)), max(1, int(RATE * r)); x = x.copy(); x[:a] *= np.linspace(0, 1, a); x[-r:] *= np.linspace(1, 0, r); return x
def ringing(f, t, parts): return sum(a * np.sin(2 * np.pi * f * k * t) * np.exp(-d * t) for k, a, d in parts if f * k < 14000)
def guitar(f, s): t = secs(1.1); return ends(sum(np.sin(2 * np.pi * f * k * (1 + 1.5e-4 * k * k) * t) * abs(np.sin(np.pi * k * .21)) / k ** 1.1 * np.exp(-(2.4 + .9 * k) * t) for k in range(1, 12) if f * k < 13000), .002, .25)
def bass(f, s): t = secs(1.2); return ends(sum(np.sin(2 * np.pi * f * k * t) / k ** 1.6 * np.exp(-(2.6 + 1.2 * k) * t) for k in range(1, 7)), .006, .2)
def vibes(f, s): t = secs(1.9); return ends(ringing(f, t, ((1, 1, 2.2), (4, .22, 6), (10, .05, 30))) * (1 + .22 * np.sin(2 * np.pi * 4.6 * t)), .002, .4) * .8
def accordion(f, s): t = secs(s + .08); wob = 1 + .10 * np.sin(2 * np.pi * 5.2 * t) * np.minimum(1, t * 2); return ends(sum(np.sin(2 * np.pi * f * d * k * t + d * 40) * g for d in (1, 1.0045) for k, g in ((1, .6), (2, .42), (3, .30), (4, .16), (5, .12), (6, .07)) if f * k < 9000) * wob, .045, .09) * .5
def clarinet(f, s): t = secs(s + .06); ph = 2 * np.pi * f * t + np.minimum(1, t * 2) * .05 * np.sin(2 * np.pi * 5 * t); return ends(sum(np.sin(ph * k) / k ** 1.4 for k in (1, 3, 5, 7) if f * k < 9000), .035, .07) * .62
def brush(s=.22): n = int(RATE * s); f = np.fft.rfft(rng.standard_normal(n)); k = np.fft.rfftfreq(n, 1 / RATE); f[(k < 2500) | (k > 9000)] = 0; x = np.fft.irfft(f, n); return ends(x / np.abs(x).max() * np.exp(-14 * secs(s)[:n]), .012, .08)
BRUSH = [brush() for _ in range(4)]
def place(track, at, x, g): i = (np.arange(len(x)) + int(at * RATE)) % len(track); track[i] += x * g # rings on into the start, so that it loops

def piece(home, scale, bpm, lead, second, order, up=12, strum="..x.x.", brushes=True):
    q = 30 / bpm; bars = [(TUNES[p][0][i], TUNES[p][1][i], n) for n, p in enumerate(order) for i in range(8)]
    left, mid, right = (np.zeros(int(round(len(bars) * 6 * q * RATE))) for _ in range(3))
    def note(step, octave=0): return 440 * 2 ** ((home + octave + scale[step % 7] + 12 * (step // 7) - 69) / 12)
    for b, (tune, root, n) in enumerate(bars):
        t0 = b * 6 * q; low = root if root < 4 else root - 7
        place(mid, t0, bass(note(low, -24), 1), .62)
        if b % 2: place(mid, t0 + 4 * q, bass(note(low + 4, -24), 1), .34)
        for i, hit in enumerate(strum):
            if hit == "x":
                for j, s in enumerate((0, 2, 4)): place(left, t0 + i * q + j * .012, guitar(note(low + s, -12 if low + s > 4 else 0), 1), .15 if i > 2 else .19)
        if brushes: place(right, t0 + 2 * q, BRUSH[b % 4], .05); place(right, t0 + 4 * q, BRUSH[(b + 1) % 4], .04)
        toks = tune.split(); i = 0; voice = lead if n % 2 == 0 else second
        while i < 6:
            j = i + 1
            while j < 6 and toks[j] == ".": j += 1
            if toks[i] not in "-.":
                x = voice(note(int(toks[i]), up), (j - i) * q * .94); g = .34 * (1 + .08 * (i == 0)); place(mid, t0 + i * q, x, g * .7); place(right if voice is lead else left, t0 + i * q, x, g * .45)
            i = j
        if n >= 2 and b % 2 == 0: # a long chord under the later tunes
            for s in (2, 4): place(left if s == 2 else right, t0, accordion(note(low + s, 0), 5.6 * q), .055)
    x = np.stack([left + mid * .75, right + mid * .75]); n = x.shape[1]
    # A small square with walls round it.
    wet = np.zeros_like(x)
    for d, g, c in ((.031, .20, 0), (.047, .17, 1), (.073, .13, 0), (.097, .11, 1), (.141, .07, 0), (.173, .06, 1)): wet[c] += g * np.roll(x[1 - c], int(d * RATE))
    f = np.fft.rfft(x + wet); k = np.fft.rfftfreq(n, 1 / RATE); f *= 1 / (1 + (k / 7000) ** 4) * (k > 35); x = np.fft.irfft(f, n)
    x = np.tanh(x / np.sqrt((x ** 2).mean()) * .15 * 1.25) / 1.25; return x

MUSIC = {
    "title": dict(home=60, scale=MAJOR, bpm=132, lead=accordion, second=vibes, order="AB"),
    "orchard": dict(home=62, scale=MAJOR, bpm=126, lead=guitar, second=clarinet, order="ADBA", up=12),
    "bakers": dict(home=65, scale=MAJOR, bpm=144, lead=accordion, second=clarinet, order="BACA", up=0),
    "harbour": dict(home=57, scale=DORIAN, bpm=138, lead=accordion, second=guitar, order="DACB", up=12, strum="x.x.x."),
    "menagerie": dict(home=60, scale=LYDIAN, bpm=150, lead=clarinet, second=vibes, order="DCDB", up=12, strum="..x.xx"),
    "mountain": dict(home=64, scale=MIXO, bpm=112, lead=vibes, second=clarinet, order="CABC", up=0, brushes=False),
    "lanterns": dict(home=57, scale=MINOR, bpm=120, lead=vibes, second=accordion, order="CDBA", up=12, strum="x.xxx."),
}

if __name__ == "__main__":
    OUT.mkdir(parents=True, exist_ok=True)
    for name, how in MUSIC.items():
        if sys.argv[1:] and name not in sys.argv[1:]: continue
        x = piece(**how); subprocess.run(["ffmpeg", "-v", "error", "-y", "-f", "f32le", "-ar", str(RATE), "-ac", "2", "-i", "-", "-c:a", "libvorbis", "-q:a", "1", "-map_metadata", "-1", "-fflags", "+bitexact", "-flags:a", "+bitexact", str(OUT / f"{name}.ogg")], input=x.T.astype("<f4").tobytes(), check=True)
        print(f"{name}: {x.shape[1] / RATE:.0f} s, peak {np.abs(x).max():.2f}, loudness {np.sqrt((x ** 2).mean()):.3f}")
