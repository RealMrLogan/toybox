"""Composes the music into app/src/main/assets/music. Needs numpy and ffmpeg.

Night-drive synthesisers: a pumping bass, runs of short notes, wide chords and a drum machine. Every district has its own tune, key and speed.
"""
import pathlib, subprocess, sys
import numpy as np

RATE = 32000
OUT = pathlib.Path(__file__).resolve().parent.parent / "app/src/main/assets/music"
rng = np.random.default_rng(8)
MINOR, DORIAN, MAJOR, LYDIAN, PHRYG, HARM = [0, 2, 3, 5, 7, 8, 10], [0, 2, 3, 5, 7, 9, 10], [0, 2, 4, 5, 7, 9, 11], [0, 2, 4, 6, 7, 9, 11], [0, 1, 3, 5, 7, 8, 10], [0, 2, 3, 5, 7, 8, 11]

def secs(s): return np.arange(int(RATE * s)) / RATE
def ends(x, a, r): a, r = max(1, int(RATE * a)), max(1, int(RATE * r)); x[:a] *= np.linspace(0, 1, a); x[-r:] *= np.linspace(1, 0, r); return x
def rich(f, s, bright, fall, wide=.004, shape="saw"):
    """A few saws or squares a little out of tune, whose high notes die away first."""
    t = secs(s); x = 0
    for d in (1 - wide, 1 + wide) if wide else (1,):
        for k in range(1, 26, 2 if shape == "square" else 1):
            if f * k > min(9000, RATE / 2.2): break
            x = x + np.sin(2 * np.pi * f * d * k * t + k * d) / k * np.exp(-(k * f / bright) ** 2) * np.exp(-t * fall * (1 + k * .35))
    return x
def lead(f, s): t = secs(s + .12); x = rich(f, s + .12, 2600, .9, .003) + .3 * np.sin(2 * np.pi * f * t + np.minimum(1, t * 3) * .25 * np.sin(2 * np.pi * 5.4 * t)); return ends(x, .012, .12) * .34
def flute(f, s): t = secs(s + .15); return ends(np.sin(2 * np.pi * f * t + np.minimum(1, t * 2.5) * .22 * np.sin(2 * np.pi * 5 * t)) + .18 * np.sin(4 * np.pi * f * t), .04, .15) * .46
def chip(f, s): return ends(rich(f, s * .9 + .03, 3800, 1.6, 0, "square"), .004, .03) * .34
def bell(f, s): t = secs(1.3); return ends(sum(a * np.sin(2 * np.pi * f * k * t) * np.exp(-d * t) for k, a, d in ((1, 1, 4), (2, .4, 6), (3.01, .22, 9), (5.2, .1, 14)) if f * k < 14000), .002, .2) * .46
def pluck(f, s): return ends(rich(f, .34, 2400, 9, .005), .002, .06) * .32
def bass(f, s): return ends(rich(f, s * .92, 620, 3.0, .002) + .6 * np.sin(2 * np.pi * f * secs(s * .92)), .004, .03) * .50
def pad(f, s): return ends(rich(f, s + .4, 1100, .12, .007), .35, .4) * .15
KICK = ends(np.sin(2 * np.pi * np.cumsum(48 + 130 * np.exp(-secs(.32) * 32)) / RATE) * np.exp(-secs(.32) * 9), .001, .05) * 1.0
def hiss(s, d, dull): n = rng.standard_normal(int(RATE * s)); n = n - np.convolve(n, np.ones(dull) / dull, "same"); return ends(n * np.exp(-secs(s)[:len(n)] * d), .001, .02)
SNARE = np.clip(hiss(.26, 13, 9) * .30 + np.pad(np.sin(2 * np.pi * 190 * secs(.12)) * np.exp(-secs(.12) * 22), (0, int(RATE * .26) - int(RATE * .12))) * .5, -1, 1); KIT = {"K": KICK, "S": SNARE, "h": hiss(.05, 90, 3) * .12, "o": hiss(.18, 18, 3) * .11, "c": hiss(.12, 34, 6) * .24, "t": ends(np.sin(2 * np.pi * np.cumsum(120 + 90 * np.exp(-secs(.22) * 14)) / RATE) * np.exp(-secs(.22) * 10), .001, .04) * .5}

def piece(home, scale, bpm, tune, roots, voice, arp, beat, second=None, low="0.0.0.0.", soft=False, up=12):
    """Bars of eight quavers. In a tune a number is a step of the scale, "." lets it ring and "-" is a rest. The bass and the chords dip under every kick."""
    q = 30 / bpm; order = [(b, i) for part in tune for i, b in enumerate(part)]; bars = len(order); n = int(round(bars * 8 * q * RATE)); left, right, mid, drum = (np.zeros(n) for _ in range(4)); size = len(scale); under = np.zeros(n); dip = np.ones(n)
    def f(step, octave=0): return 440 * 2 ** ((home + octave + scale[step % size] + 12 * (step // size) - 69) / 12)
    def place(track, at, x, g): np.add.at(track, np.arange(int(at * RATE), int(at * RATE) + len(x)) % n, x * g)
    for b, (bar, i) in enumerate(order):
        line = bar.split(); assert len(line) == 8, bar; at = b * 8 * q; root = roots[b % len(roots)]; v = voice if second is None or b < bars / 2 else second
        for k, s in enumerate(line):
            if s in ".-": continue
            held = 1 + next((j for j, m in enumerate(line[k + 1:]) if m != "."), 7 - k); x = v(f(int(s), up), held * q * .95); place(left, at + k * q, x, .34); place(right, at + k * q + .012, x, .30); place(right, at + (k + 3) * q, x, .09); place(left, at + (k + 6) * q, x, .05)
        for k, s in enumerate(low):
            if s != ".": place(under, at + k * 8 / len(low) * q, bass(f(root + int(s), -24), q * 8 / len(low) * 1.7), .55)
        for j, tr in ((0, left), (2, right), (4, left), (7, right)): place(tr if tr is not None else mid, at, pad(f(root + j, 0), 8 * q), .5 if soft else .38)
        for k, s in enumerate(arp):
            if s != ".": place((left, right)[k % 2], at + k * 8 / len(arp) * q, pluck(f(root + int(s), 12), q), .22)
        fill = b % 8 == 7
        for line in beat:
            for k, h in enumerate(line):
                if h == ".": continue
                w = at + k * 8 / len(line) * q; place(drum, w, KIT[h], .62 if h in "KS" else .8)
                if h == "K": a = int(w * RATE); m = int(RATE * .20); idx = np.arange(a, a + m) % n; dip[idx] = np.minimum(dip[idx], np.linspace(.35, 1, m))
        if fill and beat: [place(drum, at + (6 + j * .5) * q, KIT["t"], .4 + .1 * j) for j in range(4)]
    wet = np.zeros(n)
    for d, g in ((.031, .22), (.067, .18), (.109, .14), (.173, .10), (.263, .07), (.391, .04)): wet += np.roll(left + right, int(d * RATE)) * g
    x = np.stack([(left * (.6 + .4 * dip) + under * dip + wet * .5 + drum), (right * (.6 + .4 * dip) + under * dip + np.roll(wet, 211) * .5 + drum)]); return np.tanh(x / np.quantile(np.abs(x), .998) * 1.15) * .60

FOUR = ["K...K...K...K...", "....S.......S...", "..h...h...h...h."]; HALF = ["K.....K.K.......", "........S.......", "h.h.h.h.h.h.h.o."]; BREAK = ["K..K....K.K.....", "....S.......S..S", "h.hhh.h.h.hhh.o."]
MUSIC = {
    "title": dict(home=57, scale=MINOR, bpm=84, voice=flute, second=bell, arp="0247420242474204", beat=[], soft=True, roots=[0, 5, 2, 6], low="0.......",
        tune=[["4 . . . 3 . 2 .", "4 . . . . . - .", "6 . . . 5 . 4 .", "3 . . . . . - ."], ["7 . . . 6 . 4 .", "5 . . . 4 . 2 .", "3 . 4 . 2 . 1 .", "1 . . . . . - ."]]),
    "noodle": dict(home=57, scale=MINOR, bpm=104, voice=lead, second=chip, arp="0.4.7.4.2.4.7.4.", beat=FOUR, roots=[0, 5, 2, 6, 0, 5, 3, 4], low="0.0.0.00",
        tune=[["0 . 2 4 . 4 3 2", "4 . . . 2 . . .", "2 . 4 6 . 6 5 4", "5 . 4 . 3 . 1 .", "0 . 2 4 . 4 5 6", "7 . . . 5 . 4 .", "3 . 5 . 4 . 3 .", "1 . . . . . - ."], ["7 . 7 6 . 4 . .", "5 . 5 4 . 2 . .", "4 . 4 3 . 2 3 4", "3 . . . 1 . . .", "7 . 7 6 . 4 6 7", "9 . . 8 7 . 5 .", "3 . 4 . 5 . 6 .", "4 . . . . . - ."]]),
    "arcade": dict(home=60, scale=DORIAN, bpm=126, voice=chip, second=lead, arp="02470247", beat=BREAK, roots=[0, 0, 3, 3, 6, 6, 0, 4], low="0.00.00.",
        tune=[["0 2 4 . 7 . 4 2", "0 . . 2 4 . - .", "3 5 7 . 9 . 7 5", "3 . . 5 7 . - .", "6 8 10 . 8 . 6 .", "5 6 5 4 . . - .", "4 . 2 4 7 . 4 .", "4 . 5 . 6 . - ."], ["7 7 - 7 6 . 4 .", "7 7 - 7 9 . . .", "7 7 - 7 5 . 3 .", "5 . 7 . 5 . . .", "6 6 - 6 8 . 6 .", "5 . 4 . 3 . 1 .", "2 . 4 . 7 . 9 .", "8 . . . . . - ."]]),
    "harbour": dict(home=62, scale=LYDIAN, bpm=96, voice=bell, second=flute, arp="0247974202479742", beat=HALF, roots=[0, 1, 5, 4], low="0..0..0.", soft=True,
        tune=[["4 . . 6 7 . . .", "8 . 7 . 5 . . .", "9 . . 7 5 . 4 .", "4 . . . . . - .", "4 . . 6 7 . 9 .", "8 . . 10 9 . 8 .", "7 . 5 . 4 . 2 .", "3 . . . . . - ."], ["11 . . . 9 . 7 .", "8 . . . 10 . . .", "9 . 7 . 5 . 7 .", "6 . . . . . - .", "11 . . . 12 . 11 .", "10 . 8 . 7 . 5 .", "4 . 5 . 7 . 9 .", "8 . . . . . - ."]], up=0),
    "fair": dict(home=59, scale=HARM, bpm=116, voice=chip, second=bell, arp=".4.7.4.7", beat=["K...K...K...K...", "....c.......c.c.", "..o...o...o...o."], roots=[0, 3, 4, 0, 5, 3, 4, 4], low="0...4...",
        tune=[["7 6 7 . 4 . 2 .", "3 2 3 . 5 . 7 .", "6 5 6 . 4 . 1 .", "2 . 4 . 7 . - .", "9 8 9 . 7 . 5 .", "7 6 5 . 3 . 5 .", "4 . 6 . 8 . 6 .", "4 . . . . . - ."], ["4 . 4 5 4 . 2 .", "5 . 5 6 5 . 3 .", "6 . 6 7 6 . 4 .", "7 . . . . . - .", "9 . 7 . 5 . 7 .", "10 . 9 . 7 . 5 .", "8 7 6 5 4 3 1 -1".replace("-1", "1"), "4 . . . . . - ."]]),
    "station": dict(home=55, scale=DORIAN, bpm=120, voice=lead, second=flute, arp="0.70.70.0.70.747", beat=["K.k.K.k.K.k.K.k.".replace("k", "."), "....S..S....S...", "hhhhhhhhhhhhhhoh"], roots=[0, 0, 6, 6, 3, 3, 0, 4], low="00000000",
        tune=[["4 . . 4 . . 2 .", "4 . . 5 4 . . .", "3 . . 3 . . 1 .", "3 . . 4 3 . . .", "5 . . 5 . . 3 .", "5 . 7 . 9 . 7 .", "7 . . 6 4 . . .", "4 . . . . . - ."], ["7 . 9 . 11 . . .", "9 . 7 . 4 . . .", "6 . 8 . 10 . . .", "8 . 6 . 3 . . .", "5 . 7 . 10 . 9 .", "7 . 5 . 7 . . .", "4 . 5 . 6 . 7 .", "8 . . . . . - ."]]),
    "tower": dict(home=54, scale=PHRYG, bpm=112, voice=lead, second=chip, arp="0701070207010705", beat=BREAK, roots=[0, 1, 0, 5, 0, 1, 6, 6], low="0.00..0.",
        tune=[["7 . . . 4 . 5 .", "8 . . 7 5 . . .", "7 . 4 . 2 . 4 .", "5 . . . 3 . . .", "7 . . . 9 . 7 .", "8 . 7 . 5 . 3 .", "6 . 5 . 4 . 3 .", "1 . . . . . - ."], ["0 0 7 . 0 0 5 .", "1 1 8 . 7 . 5 .", "0 0 7 . 0 0 9 .", "7 . 5 . 4 . . .", "0 0 7 . 9 . 11 .", "10 . 8 . 7 . 5 .", "6 . 8 . 10 . 8 .", "7 . . . . . - ."]]),
    "boss": dict(home=52, scale=HARM, bpm=142, voice=lead, second=lead, arp="0204070402040704", beat=["K..K..K.K..K..K.", "....S.......S.SS", "h.h.h.h.h.h.h.h."], roots=[0, 0, 5, 4, 0, 0, 3, 4], low="00000000",
        tune=[["7 . . 7 8 . 7 .", "4 . . . 2 . 4 .", "5 . . 5 7 . 5 .", "6 . 8 . 6 . 4 .", "7 . . 7 9 . 8 .", "7 . 4 . 2 . 0 .", "3 . 5 . 7 . 5 .", "6 . . . . . - ."], ["9 9 - 9 8 . 7 .", "9 . 7 . 4 . . .", "9 9 - 9 10 . 9 .", "8 . 6 . 4 . . .", "7 8 9 . 7 8 9 .", "11 . 9 . 7 . 4 .", "10 . 9 . 7 . 5 .", "6 . 8 . 11 . - ."]]),
}

def make(name):
    x = piece(**MUSIC[name]); subprocess.run(["ffmpeg", "-v", "error", "-y", "-f", "f32le", "-ar", str(RATE), "-ac", "2", "-i", "-", "-c:a", "libvorbis", "-q:a", "1", "-map_metadata", "-1", "-fflags", "+bitexact", "-flags:a", "+bitexact", str(OUT / f"{name}.ogg")], input=x.T.astype("<f4").tobytes(), check=True)
    print(f"{name}: {x.shape[1] / RATE:.0f} s, loudness {np.sqrt((x ** 2).mean()):.2f}, peak {np.abs(x).max():.2f}, {(OUT / f'{name}.ogg').stat().st_size // 1024} KB")

if __name__ == "__main__":
    OUT.mkdir(parents=True, exist_ok=True)
    [make(n) for n in MUSIC if not sys.argv[1:] or n in sys.argv[1:]]
