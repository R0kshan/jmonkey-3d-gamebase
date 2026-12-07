"""Synthesizes the game's music loops and sound effects as WAV files.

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


CHIP_BPM = 140
CHIP_EIGHTH = 60 / CHIP_BPM / 2
CHIP_CHORDS = {
    "C": (-21, (-9, -5, -2)), "Am": (-24, (-12, -9, -5)), "F": (-28, (-16, -12, -9)),
    "G": (-26, (-14, -10, -7)), "Em": (-29, (-17, -14, -10)),
}
CHIP_BARS = (
    ("C", ((7, 1), (10, 1), (15, 2), (14, 1), (10, 1), (7, 2))),
    ("Am", ((12, 1), (7, 1), (3, 1), (7, 1), (12, 2), (10, 2))),
    ("F", ((8, 1), (12, 1), (15, 1), (12, 1), (10, 1), (8, 1), (7, 2))),
    ("G", ((5, 2), (10, 1), (8, 1), (7, 1), (5, 1), (2, 2))),
    ("C", ((15, 1), (10, 1), (7, 1), (10, 1), (15, 1), (17, 1), (19, 2))),
    ("Em", ((14, 2), (10, 1), (7, 1), (10, 2), (14, 2))),
    ("F", ((12, 1), (10, 1), (8, 1), (12, 1), (15, 2), (12, 1), (8, 1))),
    ("G", ((10, 2), (5, 1), (8, 1), (7, 2), (3, 2))),
)


def pulse(phase, duty):
    return 1.0 if phase % 1.0 < duty else -1.0


def triangle(phase):
    return 4 * abs(phase % 1.0 - 0.5) - 1


def add_tone(samples, start, seconds, pitch, wave, volume):
    count = int(seconds * RATE)
    for i in range(min(count, len(samples) - start)):
        fade = min(1.0, (count - i) / (0.01 * RATE), i / (0.002 * RATE))
        samples[start + i] += volume * fade * wave(note(pitch) * i / RATE)


def add_drum(samples, start, seconds, volume, low):
    count = int(seconds * RATE)
    held = 0.0
    for i in range(min(count, len(samples) - start)):
        if i % (8 if low else 1) == 0:
            held = random.uniform(-1, 1)
        thump = math.sin(2 * math.pi * 90 * math.exp(-i / (0.03 * RATE)) * i / RATE) if low else 0
        attack = min(1.0, i / (0.002 * RATE))
        samples[start + i] += attack * volume * math.exp(-i / (0.25 * count)) * (held * 0.5 + thump)


def chiptune():
    """An original 8-bar loop: square lead, thin square arpeggio, triangle bass, noise drums."""
    random.seed(8)
    step = int(CHIP_EIGHTH * RATE)
    samples = [0.0] * (step * 8 * len(CHIP_BARS))
    for bar, (chord, melody) in enumerate(CHIP_BARS):
        bar_start = bar * 8 * step
        root, tones = CHIP_CHORDS[chord]
        slot = 0
        for pitch, eighths in melody:
            add_tone(samples, bar_start + slot * step, eighths * CHIP_EIGHTH * 0.9, pitch,
                     lambda phase: pulse(phase, 0.25), 0.22)
            slot += eighths
        for sixteenth in range(16):
            add_tone(samples, bar_start + sixteenth * step // 2, CHIP_EIGHTH / 2 * 0.8,
                     tones[sixteenth % 3] + 12, lambda phase: pulse(phase, 0.125), 0.07)
        for eighth in range(8):
            start = bar_start + eighth * step
            add_tone(samples, start, CHIP_EIGHTH * 0.85, root + (12 if eighth % 2 else 0),
                     triangle, 0.3)
            if eighth in (0, 4):
                add_drum(samples, start, 0.12, 0.45, low=True)
            elif eighth in (2, 6):
                add_drum(samples, start, 0.1, 0.25, low=False)
            else:
                add_drum(samples, start, 0.03, 0.08, low=False)
    return samples


if __name__ == "__main__":
    OUT.mkdir(parents=True, exist_ok=True)
    for name, generate in (("Click.wav", click), ("Jump.wav", jump), ("Pickup.wav", pickup),
                           ("Music.wav", music), ("Chiptune.wav", chiptune)):
        write(name, generate())
        print("Wrote", OUT / name)
