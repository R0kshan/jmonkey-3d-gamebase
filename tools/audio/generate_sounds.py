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


CHIP_BPM = 100
CHIP_SIXTEENTH = 60 / CHIP_BPM / 4
CHIP_ECHO_SIXTEENTHS = 3
CHIP_CHORDS = {
    "Em9": (-29, (-5, -2, 2, 9)), "Cmaj7": (-21, (-9, -5, -2, 2)),
    "Am9": (-24, (-12, -9, -5, 2)), "B7": (-22, (-10, -6, -3, 0)),
    "D9": (-19, (-7, -3, 0, 7)),
}
CHIP_BARS = (
    ("Em9", ((2, 3), (7, 1), (9, 2), (10, 2))),
    ("Cmaj7", ((10, 4), (7, 2), (5, 2))),
    ("Am9", ((7, 6), (3, 2))),
    ("B7", ((6, 4), (9, 2), (14, 2))),
    ("Em9", ((19, 3), (17, 1), (14, 4))),
    ("Cmaj7", ((10, 2), (12, 2), (14, 4))),
    ("D9", ((12, 3), (9, 1), (7, 4))),
    ("B7", ((9, 2), (6, 2), (2, 4))),
)
CHIP_ARPEGGIO = (0, 1, 2, 3, 2, 1, 2, 3, 0, 1, 2, 3, 4, 3, 2, 1)


def pulse(phase, duty):
    return 1.0 if phase % 1.0 < duty else -1.0


def triangle(phase):
    return 4 * abs(phase % 1.0 - 0.5) - 1


def add_tone(samples, start, seconds, pitch, wave, volume, attack=0.002, vibrato=0.0):
    count = int(seconds * RATE)
    phase = 0.0
    for i in range(min(count, len(samples) - start)):
        time = i / RATE
        wobble = vibrato * min(1.0, time / 0.3) * math.sin(2 * math.pi * 5.5 * time)
        phase += note(pitch + wobble) / RATE
        fade = min(1.0, (count - i) / (0.02 * RATE), i / (attack * RATE))
        samples[start + i] += volume * fade * wave(phase)


def add_drum(samples, start, seconds, volume, low):
    count = int(seconds * RATE)
    held = 0.0
    for i in range(min(count, len(samples) - start)):
        if i % (8 if low else 1) == 0:
            held = random.uniform(-1, 1)
        thump = math.sin(2 * math.pi * 70 * math.exp(-i / (0.04 * RATE)) * i / RATE) if low else 0
        attack = min(1.0, i / (0.002 * RATE))
        samples[start + i] += attack * volume * math.exp(-i / (0.3 * count)) * (held * 0.4 + thump)


def add_echo(samples, delay, feedback):
    echoed = list(samples)
    for i in range(delay, len(echoed)):
        echoed[i] += feedback * echoed[i - delay]
    return echoed


def chiptune():
    """An original space theme: an echoing lead and arpeggio over a slow pad, a pulsing triangle
    bass and soft half-time drums, eight bars in E minor."""
    random.seed(9)
    def at(sixteenths):
        return round(sixteenths * CHIP_SIXTEENTH * RATE)

    length = at(16 * len(CHIP_BARS))
    floating = [0.0] * length
    dry = [0.0] * length
    for bar, (chord, melody) in enumerate(CHIP_BARS):
        bar_start = bar * 16
        root, tones = CHIP_CHORDS[chord]
        slot = 0
        for pitch, eighths in melody:
            add_tone(floating, at(bar_start + slot * 2), eighths * 2 * CHIP_SIXTEENTH * 0.95,
                     pitch, lambda phase: pulse(phase, 0.5), 0.16, attack=0.01, vibrato=0.25)
            slot += eighths
        for sixteenth, index in enumerate(CHIP_ARPEGGIO):
            pitch = tones[index % 4] + (12 if index == 4 else 0) + 12
            add_tone(floating, at(bar_start + sixteenth), CHIP_SIXTEENTH * 0.7, pitch,
                     lambda phase: pulse(phase, 0.125), 0.05)
        for tone in tones[:2]:
            add_tone(dry, at(bar_start), 16 * CHIP_SIXTEENTH, tone, lambda phase: pulse(phase, 0.25),
                     0.035, attack=0.6)
        for eighth in range(8):
            add_tone(dry, at(bar_start + eighth * 2), 2 * CHIP_SIXTEENTH * 0.6,
                     root + (7 if eighth == 6 else 0), triangle, 0.32)
        add_drum(dry, at(bar_start), 0.25, 0.5, low=True)
        add_drum(dry, at(bar_start + 10), 0.2, 0.35, low=True)
        add_drum(dry, at(bar_start + 8), 0.35, 0.18, low=False)
        for eighth in range(1, 8, 2):
            add_drum(dry, at(bar_start + eighth * 2), 0.025, 0.05, low=False)
    floating = add_echo(floating, at(CHIP_ECHO_SIXTEENTHS), 0.45)
    samples = [a + b for a, b in zip(floating, dry)]
    seam = int(0.01 * RATE)
    for i in range(seam):
        samples[i] *= i / seam
        samples[-1 - i] *= i / seam
    return samples

if __name__ == "__main__":
    OUT.mkdir(parents=True, exist_ok=True)
    for name, generate in (("Click.wav", click), ("Jump.wav", jump), ("Pickup.wav", pickup),
                           ("Music.wav", music), ("Chiptune.wav", chiptune)):
        write(name, generate())
        print("Wrote", OUT / name)
