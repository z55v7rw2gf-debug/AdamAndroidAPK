#!/usr/bin/env python3
"""Генерирует три варианта звука азана (WAV) для уведомлений Android."""

import math
import os
import struct
import wave

SAMPLE_RATE = 22050

do4, mi_flat4, fa_sharp4 = 293.66, 311.13, 369.99
sol4, la4, si_flat4, do5 = 392.00, 440.00, 466.16, 523.25

# Вариант 1 «Хиджаз» — спокойный напев (как на iPhone).
HIJAZ = []
for _ in range(3):
    HIJAZ += [
        (fa_sharp4, 0.42, 0.05),
        (fa_sharp4, 0.38, 0.05),
        (sol4, 0.55, 0.10),
        (la4, 0.95, 0.30),
    ]
HIJAZ += [
    (sol4, 0.40, 0.05),
    (fa_sharp4, 0.40, 0.05),
    (mi_flat4, 0.45, 0.05),
    (fa_sharp4, 0.45, 0.05),
    (do4, 1.30, 0.35),
]
HIJAZ += [
    (la4, 0.45, 0.05),
    (la4, 0.45, 0.05),
    (do5, 0.60, 0.10),
    (si_flat4, 0.50, 0.05),
    (la4, 1.40, 0.10),
]
HIJAZ += [
    (fa_sharp4, 0.50, 0.05),
    (sol4, 0.50, 0.05),
    (la4, 0.60, 0.05),
    (fa_sharp4, 1.80, 0.20),
]

# Вариант 2 «Раст» — более мягкий и плавный напев.
RAST = []
for _ in range(2):
    RAST += [
        (sol4, 0.55, 0.08),
        (la4, 0.55, 0.08),
        (si_flat4, 0.70, 0.10),
        (do5, 1.00, 0.35),
    ]
RAST += [
    (si_flat4, 0.50, 0.06),
    (la4, 0.50, 0.06),
    (sol4, 0.65, 0.10),
    (la4, 1.35, 0.35),
]
RAST += [
    (do5, 0.55, 0.06),
    (si_flat4, 0.55, 0.06),
    (la4, 0.70, 0.10),
    (sol4, 1.60, 0.20),
]

# Вариант 3 «Короткий» — быстрый азан примерно на 12 секунд.
SHORT = []
for _ in range(2):
    SHORT += [
        (fa_sharp4, 0.42, 0.06),
        (fa_sharp4, 0.36, 0.06),
        (sol4, 0.50, 0.10),
        (la4, 0.90, 0.25),
    ]
SHORT += [
    (la4, 0.45, 0.06),
    (sol4, 0.45, 0.06),
    (fa_sharp4, 0.55, 0.08),
    (la4, 1.60, 0.15),
]

VARIANTS = [
    ("adhan_1.wav", HIJAZ),
    ("adhan_2.wav", RAST),
    ("adhan_3.wav", SHORT),
]


def render(notes):
    samples = []
    for frequency, duration, gap in notes:
        count = int(duration * SAMPLE_RATE)
        attack = max(int(0.07 * SAMPLE_RATE), 1)
        release = max(int(0.16 * SAMPLE_RATE), 1)
        phase = 0.0
        for i in range(count):
            t = i / SAMPLE_RATE
            vibrato = 1.0 + 0.008 * math.sin(2 * math.pi * 5.2 * t)
            phase += 2 * math.pi * frequency * vibrato / SAMPLE_RATE
            tone = (
                math.sin(phase)
                + 0.35 * math.sin(2 * phase)
                + 0.18 * math.sin(3 * phase)
                + 0.07 * math.sin(4 * phase)
            )
            envelope = 1.0
            if i < attack:
                envelope = i / attack
            elif i > count - release:
                envelope = max(count - i, 0) / release
            value = max(-1.0, min(1.0, tone * envelope * 0.16))
            samples.append(int(value * 32767))
        gap_count = int(gap * SAMPLE_RATE)
        if gap_count > 0:
            samples.extend([0] * gap_count)
    return samples


root = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
out_dir = os.path.join(root, "app", "src", "main", "res", "raw")
os.makedirs(out_dir, exist_ok=True)
for file_name, notes in VARIANTS:
    samples = render(notes)
    out_path = os.path.join(out_dir, file_name)
    with wave.open(out_path, "wb") as wav:
        wav.setnchannels(1)
        wav.setsampwidth(2)
        wav.setframerate(SAMPLE_RATE)
        wav.writeframes(b"".join(struct.pack("<h", sample) for sample in samples))
    print(file_name, os.path.getsize(out_path), "bytes,", round(len(samples) / SAMPLE_RATE, 1), "s")
