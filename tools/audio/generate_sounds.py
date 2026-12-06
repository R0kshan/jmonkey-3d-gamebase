"""Synthesizes the game's music loop and sound effects as WAV files.

Run from the repository root with python3; it needs only the standard library:
    python3 tools/audio/generate_sounds.py
"""

import math
import random
import struct
import wave
from pathlib import Path

RATE = 22050
OUT = Path("src/main/resources/assets/Sounds")


def note(semitones_from_a4):
    return 440.0 * 2 ** (semitones_from_a4 / 12)


def write(name, samples):
    peak = max(1e-9, max(abs(s) for s in samples))
    scale = 0.9 / peak
    with wave.open(str(OUT / name), "wb") as out:
        out.setnchannels(1)
        out.setsampwidth(2)
        out.setframerate(RATE)
        out.writeframes(b"".join(struct.pack("<h", int(s * scale * 32767)) for s in samples))


def click():
    count = int(0.04 * RATE)
    return [math.sin(2 * math.pi * 1800 * i / RATE) * math.exp(-i / (0.006 * RATE))
            for i in range(count)]


def jump():
    count = int(0.2 * RATE)
    phase = 0.0
    samples = []
    for i in range(count):
        progress = i / count
        phase += 2 * math.pi * (260 + 520 * progress ** 0.6) / RATE
        tone = math.sin(phase) + 0.3 * math.sin(2 * phase)
        samples.append(tone * math.sin(math.pi * progress) ** 0.5 * (1 - progress))
    return samples


def pickup():
    samples = [0.0] * int(0.45 * RATE)
    for start, pitch in ((0.0, note(19)), (0.08, note(26))):
        offset = int(start * RATE)
        for i in range(len(samples) - offset):
            time = i / RATE
            bell = sum(math.sin(2 * math.pi * pitch * ratio * time) / ratio
                       for ratio in (1, 2.76, 5.4))
            samples[offset + i] += bell * math.exp(-time * 9)
    return samples


def music():
    random.seed(7)
    bar = 4.0
    chords = ((-12, -9, -5), (-16, -12, -9), (-21, -17, -14), (-14, -10, -7))
    samples = [0.0] * int(bar * len(chords) * RATE)
    for index, chord in enumerate(chords):
        start = int(index * bar * RATE)
        length = int(bar * RATE)
        for i in range(length):
            time = i / RATE
            swell = math.sin(math.pi * i / length) ** 2
            pad = sum(math.sin(2 * math.pi * note(tone) * time)
                      + 0.5 * math.sin(2 * math.pi * note(tone) * 1.003 * time)
                      for tone in chord)
            samples[start + i] += 0.18 * swell * pad
        for step in range(8):
            tone = chord[step % 3] + (12 if step % 4 > 1 else 24)
            onset = start + int(step * bar / 8 * RATE)
            for i in range(int(0.45 * RATE)):
                time = i / RATE
                if onset + i < len(samples):
                    pluck = math.sin(2 * math.pi * note(tone) * time) * math.exp(-time * 7)
                    samples[onset + i] += 0.35 * pluck
    return samples


if __name__ == "__main__":
    OUT.mkdir(parents=True, exist_ok=True)
    for name, generate in (("Click.wav", click), ("Jump.wav", jump), ("Pickup.wav", pickup),
                           ("Music.wav", music)):
        write(name, generate())
        print("Wrote", OUT / name)
