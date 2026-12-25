"""Composes and plays every music loop into app/src/main/assets/music. Needs numpy, and ffmpeg with libvorbis."""
import pathlib, subprocess
import numpy as np

RATE = 32000
OUT = pathlib.Path(__file__).resolve().parent.parent / "app/src/main/assets/music"
NAMES = {"C": 0, "D": 2, "E": 4, "F": 5, "G": 7, "A": 9, "B": 11}

def pitch(name):
    """'C4' or 'F#3' as a frequency."""
    n = NAMES[name[0]] + name.count("#") - name.count("b") + 12 * (int(name[-1]) + 1)
    return 440 * 2 ** ((n - 69) / 12)

# ---- Instruments: a note of a given frequency and length in seconds

def shape(n, attack, decay):
    x = np.arange(n) / RATE
    return np.minimum(1, x / attack) * np.exp(-x / decay)
def tone(f, n, partials):
    x = np.arange(n) / RATE
    return sum(a * np.sin(2 * np.pi * f * k * x) for k, a in partials if f * k < RATE / 2)
def marimba(f, s):
    n = int(RATE * 0.9)
    return tone(f, n, [(1, 1)]) * shape(n, 0.003, 0.22) + tone(f, n, [(4, 0.25)]) * shape(n, 0.002, 0.05)
def glock(f, s):
    n = int(RATE * 1.4)
    return tone(f, n, [(1, 0.7), (2.76, 0.2)]) * shape(n, 0.002, 0.35)
def pluck(f, s):
    n = int(RATE * 0.7)
    return sum(tone(f, n, [(k, 1 / k)]) * shape(n, 0.003, 0.28 / k) for k in (1, 2, 3, 4))
def bass(f, s):
    n = int(RATE * (s + 0.12))
    e = shape(n, 0.008, 0.55) * np.minimum(1, (n - np.arange(n)) / (0.1 * RATE))
    return tone(f, n, [(1, 1), (2, 0.35), (3, 0.12)]) * e
def pad(f, s):
    n = int(RATE * (s + 1.2))
    x = np.arange(n) / RATE
    e = np.minimum(1, x / 1.0) * np.minimum(1, (n / RATE - x) / 1.2)
    return sum(tone(f * d, n, [(1, 1), (2, 0.3), (3, 0.1)]) for d in (0.997, 1.0, 1.004)) / 3 * e
def shaker(_, s, rnd=np.random.default_rng(4)):
    n = int(RATE * 0.08)
    x = rnd.standard_normal(n)
    return np.diff(x, prepend=0) * shape(n, 0.004, 0.018) * 0.5
def thump(_, s):
    n = int(RATE * 0.25)
    x = np.arange(n) / RATE
    return np.sin(2 * np.pi * (48 * x + 3.2 * (1 - np.exp(-x / 0.03)))) * shape(n, 0.002, 0.09)

class Loop:
    """Whatever rings on past the end comes round again at the start, so it repeats without a seam."""
    def __init__(self, bpm, beats):
        self.beat = 60 / bpm
        self.y = np.zeros(int(round(beats * self.beat * RATE)))

    def play(self, instrument, note, at, beats, loud):
        x = instrument(pitch(note) if note else 0, beats * self.beat) * loud
        start = int(round(at * self.beat * RATE))
        np.add.at(self.y, (start + np.arange(len(x))) % len(self.y), x)

    def line(self, instrument, notes, at, step, loud):
        """Notes split by spaces, one every [step] beats; '.' is a rest, and '-' holds the last one."""
        notes = notes.split()
        for i, n in enumerate(notes):
            if n in ".-": continue
            held = next((k for k, m in enumerate(notes[i + 1:], 1) if m != "-"), len(notes) - i)
            self.play(instrument, None if n == "x" else n, at + i * step, held * step, loud * (1 if i % 4 == 0 else 0.86))

    def room(self, seconds, amount):
        """A soft echo, itself wrapped round the loop."""
        n = len(self.y)
        x = np.arange(n) / RATE
        tail = np.random.default_rng(7).standard_normal(n) * np.exp(-x / seconds) * (x < seconds * 6)
        k = np.fft.rfftfreq(n, 1 / RATE)
        wet = np.fft.irfft(np.fft.rfft(self.y) * np.fft.rfft(tail) / (1 + (k / 2500) ** 2), n)
        self.y += amount * wet * np.abs(self.y).max() / np.abs(wet).max()
        return self

def sunny():
    """Town, city and world: a stroll in C."""
    m = Loop(108, 64)
    tune = [
        "E4 . G4 . C5 - B4 A4", "G4 . E4 . G4 - - .", "F4 . A4 . C5 - A4 F4", "G4 . B4 . D5 - - .",
        "E5 . D5 . C5 - A4 C5", "B4 . G4 . E4 - - .", "F4 . A4 . G4 . E4 D4", "C4 . E4 . C4 - - .",
        "A4 . C5 . E5 - D5 C5", "B4 . G4 . D5 - - .", "A4 . F4 . C5 - B4 A4", "G4 . E4 . G4 - - .",
        "A4 . C5 . E5 - G5 E5", "D5 . B4 . G4 - - .", "F4 . A4 . B4 . D5 B4", "C5 . G4 . C5 - - .",
    ]
    chords = "C C F G C E- F C A- G F C A- G F C".split()
    low = {"C": "C3 . G3 .", "F": "F2 . C3 .", "G": "G2 . D3 .", "E-": "E2 . B2 .", "A-": "A2 . E3 ."}
    high = {"C": "E4 G4", "F": "F4 A4", "G": "D4 G4", "E-": "E4 G4", "A-": "E4 A4"}
    for bar, (notes, chord) in enumerate(zip(tune, chords)):
        at = bar * 4
        m.line(marimba, notes, at, 0.5, 0.5)
        m.line(bass, low[chord], at, 1, 0.42)
        for off in (1, 3):
            for n in high[chord].split(): m.play(pluck, n, at + off, 0.5, 0.11)
        m.line(shaker, "x x x x x x x x", at, 0.5, 0.05)
        m.line(thump, "x . x .", at, 1, 0.3)
        if bar >= 8: m.line(glock, notes, at, 0.5, 0.1)
    return m.room(0.35, 0.18)

def space():
    """The menu, solar system and galaxy: slow chords with stars going by."""
    m = Loop(76, 48)
    chords = [("A2", "E3 A3 C4 G4"), ("F2", "C4 F3 A3 E4"), ("C3", "G3 C4 E4 B4"), ("G2", "D4 G3 B3 A4"), ("D3", "A3 D4 F4 C5"), ("E2", "B3 E4 G4 D4")]
    for i, (low, notes) in enumerate(chords * 2):
        at = i * 4
        m.play(bass, low, at, 4, 0.34)
        m.play(pad, low, at, 4, 0.2)
        notes = notes.split()
        for n in notes: m.play(pad, n, at, 4, 0.12)
        up = [n[:-1] + str(int(n[-1]) + 1) for n in notes]
        for k, j in enumerate([0, 2, 1, 3, 2, 1, 3, 2]): m.play(glock, up[j], at + k * 0.5, 0.5, 0.1 if k % 2 else 0.15)
    m.line(marimba, "E5 - - C5 - - B4 - A4 - - - - - . . G4 - - B4 - - E5 - D5 - - - - - . .", 0, 0.5, 0.2)
    m.line(marimba, "F5 - - E5 - - C5 - B4 - - - G4 - . .", 16, 0.5, 0.2)
    m.line(marimba, "A4 - - C5 - - E5 - F5 - - E5 - - C5 - G5 - - E5 - - D5 - B4 - - - - - . .", 24, 0.5, 0.2)
    m.line(marimba, "D5 - - F5 - - E5 - B4 - - - - - . .", 40, 0.5, 0.2)
    return m.room(1.1, 0.4)

def playful():
    """The side trips: a tiptoe in G."""
    m = Loop(126, 64)
    tune = [
        "G4 B4 D5 . B4 . G4 .", "A4 C5 E5 . C5 . A4 .", "B4 D5 G5 . D5 . B4 .", "A4 . F#4 . D4 - . .",
        "G4 B4 D5 . B4 . G4 .", "A4 C5 E5 . C5 . A4 .", "D5 C5 B4 . A4 . F#4 .", "G4 . D4 . G4 - . .",
        "E5 . E5 D5 C5 . . .", "D5 . D5 C5 B4 . . .", "C5 . C5 B4 A4 . G4 .", "F#4 A4 D5 . . . . .",
        "E5 . E5 D5 C5 . G5 .", "D5 . D5 C5 B4 . G4 .", "A4 B4 C5 . A4 . F#4 .", "G4 . B4 . G4 - . .",
    ]
    chords = "G C G D G C D G C G C D C G D G".split()
    low = {"G": "G2 D3 G2 D3", "C": "C3 G2 C3 G2", "D": "D3 A2 D3 A2"}
    high = {"G": "B3 D4", "C": "C4 E4", "D": "C4 F#4"}
    for bar, (notes, chord) in enumerate(zip(tune, chords)):
        at = bar * 4
        m.line(pluck, notes, at, 0.5, 0.3)
        m.line(glock, notes if bar % 4 >= 2 else ". . . . . . . .", at, 0.5, 0.12)
        m.line(bass, low[chord], at, 1, 0.38)
        for off in (0.5, 1.5, 2.5, 3.5):
            for n in high[chord].split(): m.play(marimba, n, at + off, 0.5, 0.13)
        m.line(shaker, ". x . x . x . x", at, 0.5, 0.06)
        m.line(thump, "x . x x", at, 1, 0.26)
    return m.room(0.3, 0.15)

if __name__ == "__main__":
    OUT.mkdir(parents=True, exist_ok=True)
    for make in (sunny, space, playful):
        y = make().y
        y = y - y.mean()
        y *= 0.12 / np.sqrt((y ** 2).mean()) # the same loudness for all, with room for the sound effects
        y = np.tanh(y * 1.1) / 1.1
        path = OUT / f"{make.__name__}.ogg"
        subprocess.run(["ffmpeg", "-v", "error", "-y", "-f", "f32le", "-ar", str(RATE), "-ac", "1", "-i", "-",
                        "-c:a", "libvorbis", "-q:a", "3", "-map_metadata", "-1", "-fflags", "+bitexact", "-flags:a", "+bitexact", str(path)],
                       input=y.astype("<f4").tobytes(), check=True)
        print(f"{path.name}: {len(y) / RATE:.1f} s, peak {np.abs(y).max():.2f}, {path.stat().st_size // 1024} KB")
