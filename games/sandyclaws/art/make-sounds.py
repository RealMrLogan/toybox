"""Makes the sound effects in app/src/main/res/raw from noise and sine waves. Needs numpy and ffmpeg.

    python3 art/make-sounds.py
"""
import pathlib
import subprocess

import numpy as np

RATE = 44100
OUT = pathlib.Path(__file__).parent.parent / "app/src/main/res/raw"
rng = np.random.default_rng(7)


def t(seconds):
    return np.arange(int(RATE * seconds)) / RATE


def noise(seconds, low, high):
    """Noise between two frequencies."""
    n = int(RATE * seconds)
    spectrum = np.fft.rfft(rng.standard_normal(n))
    f = np.fft.rfftfreq(n, 1 / RATE)
    spectrum *= np.exp(-((np.maximum(low - f, 0) / (low * 0.3)) ** 2) - (np.maximum(f - high, 0) / (high * 0.3)) ** 2)
    x = np.fft.irfft(spectrum, n)
    return x / np.abs(x).max()


def tone(start, end, seconds):
    """A sine gliding from one frequency to another."""
    x = t(seconds)
    f = start * (end / start) ** (x / seconds)
    return np.sin(2 * np.pi * np.cumsum(f) / RATE)


def fade(x, decay, attack=0.004):
    s = np.arange(len(x)) / RATE
    return x * np.minimum(1, s / attack) * np.exp(-s / decay) * np.minimum(1, (s[-1] - s) / 0.01)


def mix(*parts):
    """Adds (start second, samples) pairs."""
    out = np.zeros(max(int(at * RATE) + len(x) for at, x in parts))
    for at, x in parts:
        i = int(at * RATE)
        out[i:i + len(x)] += x
    return out


def bell(f, seconds=0.5):
    return fade(tone(f, f, seconds) + 0.35 * tone(2 * f, 2 * f, seconds) + 0.12 * tone(3 * f, 3 * f, seconds), 0.16)


def grains(count, seconds, low, high, decay):
    return mix(*[(at, fade(noise(0.06, low, high), decay) * g) for at, g in zip(np.sort(rng.random(count) ** 1.6 * seconds), rng.uniform(0.3, 1, count))])


SOUNDS = {
    "fling": mix((0, 0.6 * fade(tone(180, 420, 0.16), 0.07)), (0.02, 0.7 * fade(noise(0.3, 500, 2200), 0.09, 0.05))),
    "thud": mix((0, fade(tone(150, 60, 0.2), 0.06)), (0, 0.4 * fade(noise(0.1, 200, 900), 0.03))),
    "sand": grains(26, 0.28, 900, 4500, 0.02),
    "wood": mix((0, fade(tone(420, 260, 0.12), 0.03)), (0.03, 0.8 * fade(noise(0.1, 700, 2600), 0.02)), (0.08, 0.5 * fade(tone(300, 200, 0.12), 0.03))),
    "glass": mix(*[(rng.uniform(0, 0.16), 0.5 * fade(tone(f, f, 0.35), 0.07)) for f in rng.uniform(2200, 5200, 9)]),
    "splash": mix((0, fade(noise(0.5, 400, 3000), 0.13, 0.01)), (0.08, 0.4 * fade(tone(500, 1100, 0.12), 0.05)), (0.17, 0.3 * fade(tone(650, 1300, 0.1), 0.04))),
    "pop": mix((0, fade(tone(320, 950, 0.1), 0.06)), (0.1, 0.5 * fade(tone(900, 1250, 0.09), 0.04)), (0.19, 0.4 * fade(tone(1000, 1400, 0.09), 0.04))),
    "power": fade(tone(500, 1000, 0.14), 0.07),
    "star": mix((0, bell(1047)), (0.09, bell(1319)), (0.18, bell(1568))),
    "win": mix((0, bell(523)), (0.12, bell(659)), (0.24, bell(784)), (0.36, bell(1047, 0.9))),
    "again": mix((0, 0.8 * bell(440)), (0.16, 0.8 * bell(392))),
    "stone": mix((0, fade(tone(240, 110, 0.18), 0.05)), (0, 0.8 * fade(noise(0.12, 300, 1600), 0.025)), (0.07, 0.5 * grains(12, 0.25, 500, 2200, 0.03))),
    "boing": fade(tone(180, 420, 0.32) * (1 + 0.5 * np.sin(2 * np.pi * 26 * t(0.32))), 0.12),
    "toot": mix((0, sum(fade(tone(f, f * 1.04, 0.55), 0.3, 0.05) / n for n, f in enumerate((196, 392, 588, 784), 1))), (0.05, 0.5 * fade(noise(0.6, 300, 1800), 0.18, 0.1))),
    "tide": mix((0, fade(noise(1.3, 200, 1500), 0.45, 0.45)), (0.35, 0.5 * fade(noise(0.9, 1500, 5000), 0.25, 0.2))),
}

for name, x in SOUNDS.items():
    x = 0.7 * x / np.abs(x).max()
    pcm = (x * 32767).astype("<i2").tobytes()
    subprocess.run(["ffmpeg", "-v", "error", "-y", "-f", "s16le", "-ar", str(RATE), "-ac", "1", "-i", "-",
                    "-c:a", "libvorbis", "-q:a", "3", "-map_metadata", "-1", "-bitexact", str(OUT / f"{name}.ogg")], input=pcm, check=True)
