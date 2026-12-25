#!/usr/bin/env python3
"""Synthesises every sound in app/src/main/res/raw. Run it after changing a recipe: python3 tools/make_sounds.py"""
import math
import random
import struct
import wave
from pathlib import Path

RATE = 22050
OUT = Path(__file__).resolve().parent.parent / "app/src/main/res/raw"
rng = random.Random(7)


def render(seconds, sample):
    return [sample(i / RATE) for i in range(int(seconds * RATE))]


def tone(freq, t):
    return math.sin(2 * math.pi * freq * t)


def decay(t, seconds):
    return math.exp(-5 * t / seconds)


def noise(smooth):
    """Low-passed noise: a larger smooth is duller."""
    state = 0.0

    def sample():
        nonlocal state
        state += (rng.uniform(-1, 1) - state) / smooth
        return state * math.sqrt(smooth)

    return sample


def metal(freq, seconds, bright=1.0):
    """Struck metal: partials that don't line up, the high ones dying first."""
    parts = [(1, 1.0), (2.76, 0.6), (5.4, 0.35 * bright), (8.93, 0.2 * bright)]
    return lambda t: sum(a * tone(freq * k, t) * decay(t, seconds / math.sqrt(k)) for k, a in parts)


def mix(seconds, *layers):
    return render(seconds, lambda t: sum(gain * f(t) for gain, f in layers))


def noisy(smooth, seconds):
    n = noise(smooth)
    return lambda t: n() * decay(t, seconds)


def sweep(start, end, seconds):
    return lambda t: tone(start + (end - start) * t / seconds / 2, t) * decay(t, seconds * 1.5)


def notes(freqs, each, ring):
    def sample(t):
        return sum(metal(f, ring, 0.5)(t - i * each) for i, f in enumerate(freqs) if t >= i * each)
    return sample


def engine():
    """One second that loops without a click: whole numbers of cycles, and no noise at the seam."""
    return render(1.0, lambda t: 0.5 * tone(44, t) + 0.35 * tone(88, t) + 0.22 * tone(132, t) * (0.6 + 0.4 * tone(11, t)) + 0.12 * tone(220, t) * (0.5 + 0.5 * tone(22, t)))


SOUNDS = {
    "bite": lambda: mix(0.22, (0.7, metal(420, 0.18)), (0.6, noisy(3, 0.08))),
    "hurt": lambda: mix(0.32, (0.8, metal(150, 0.3)), (0.7, noisy(6, 0.12))),
    "eaten": lambda: mix(0.7, (0.6, metal(210, 0.6)), (0.8, noisy(5, 0.35)), (0.4, sweep(300, 60, 0.6))),
    "boom": lambda: mix(0.8, (1.0, noisy(16, 0.6)), (0.8, sweep(120, 30, 0.6))),
    "bolt": lambda: mix(0.14, (0.6, metal(1250, 0.12, 0.4))),
    "flip": lambda: mix(0.5, (0.6, notes([520, 780, 1040], 0.09, 0.3))),
    "chaser": lambda: render(0.42, lambda t: 0.5 * (tone(196, t) + tone(247, t) + 0.4 * tone(392, t)) * (1 if t % 0.21 < 0.15 else 0) * min(1, t * 60)),
    "mine": lambda: mix(0.16, (0.7, metal(300, 0.12)), (0.3, noisy(4, 0.05))),
    "clang": lambda: mix(0.5, (0.9, metal(330, 0.5))),
    "press_up": lambda: render(0.9, lambda t: 0.45 * tone(110 + 130 * t, t) + 0.3 * tone(220 + 260 * t, t) * (0.5 + 0.5 * tone(9, t))),
    "slam": lambda: mix(0.9, (1.0, metal(62, 0.8)), (1.0, noisy(12, 0.4))),
    "piston": lambda: mix(0.9, (0.7, metal(260, 0.7)), (0.6, noisy(2, 0.7))),
    "win": lambda: mix(1.3, (0.6, notes([392, 494, 587, 784], 0.15, 0.7))),
    "lose": lambda: mix(1.1, (0.6, notes([294, 247, 185], 0.2, 0.6)), (0.4, noisy(10, 0.6))),
    "buy": lambda: mix(0.45, (0.6, notes([660, 990], 0.1, 0.3)), (0.3, noisy(3, 0.06))),
    "boost": lambda: mix(0.6, (0.8, noisy(5, 0.6)), (0.3, sweep(90, 240, 0.6))),
    "burn": lambda: mix(0.3, (0.7, noisy(2, 0.28))),
    "splash": lambda: mix(0.6, (0.9, noisy(4, 0.5)), (0.6, sweep(200, 70, 0.4))),
    "lob": lambda: mix(0.5, (0.8, sweep(90, 45, 0.4)), (0.6, noisy(10, 0.25))),
    "steam": lambda: mix(0.8, (0.8, noisy(1.4, 0.8))),
    "horn": lambda: render(0.8, lambda t: 0.4 * (tone(311, t) + tone(370, t) + 0.5 * tone(622, t)) * min(1, t * 25, (0.8 - t) * 12)),
    "gear": lambda: mix(0.9, (0.6, notes([784, 988, 1319, 1568], 0.08, 0.5))),
    "shock": lambda: mix(0.6, (0.7, noisy(1.5, 0.4)), (0.6, sweep(900, 80, 0.4)), (0.3, sweep(1400, 200, 0.3))),
    "shield": lambda: render(0.6, lambda t: (0.5 * tone(330 + 260 * t, t) + 0.35 * tone(495 + 390 * t, t)) * min(1, t * 30, (0.6 - t) * 6)),
    "spring": lambda: render(0.5, lambda t: 0.7 * math.sin(2 * math.pi * 210 * t + 5 * math.sin(2 * math.pi * 19 * t)) * decay(t, 0.45)),
    "engine": engine,
    "zap": lambda: mix(0.35, (0.7, noisy(1.2, 0.2)), (0.6, sweep(1700, 300, 0.25)), (0.3, metal(900, 0.15))),
    "freeze": lambda: mix(0.6, (0.5, notes([1760, 2093, 2637], 0.05, 0.3)), (0.5, noisy(1.3, 0.25))),
    "saw": lambda: mix(0.7, (0.6, metal(640, 0.6)), (0.6, sweep(400, 760, 0.6)), (0.4, noisy(2, 0.4))),
    "fix": lambda: mix(0.7, (0.6, notes([440, 554, 659], 0.12, 0.25)), (0.3, noisy(3, 0.05))),
}


def write(name, samples):
    peak = max(abs(s) for s in samples)
    fade = int(0.004 * RATE) if name != "engine" else 0  # no click where a sound is cut off
    count = len(samples)
    data = bytearray()
    for i, s in enumerate(samples):
        edge = min(1, (count - i) / fade) if fade else 1
        data += struct.pack("<h", int(s / peak * 0.85 * edge * 32767))
    with wave.open(str(OUT / f"{name}.wav"), "wb") as f:
        f.setnchannels(1)
        f.setsampwidth(2)
        f.setframerate(RATE)
        f.writeframes(bytes(data))


if __name__ == "__main__":
    OUT.mkdir(parents=True, exist_ok=True)
    for name, make in SOUNDS.items():
        write(name, make())
