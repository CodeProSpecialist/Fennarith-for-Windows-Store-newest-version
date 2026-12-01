"""Render a 38-second original solo jazz piano cue, with no sampled audio."""
import math
import wave
import sys
import numpy as np

RATE = 48000
LENGTH = 38
BEAT = 0.515
mix = np.zeros((RATE * LENGTH, 2), dtype=np.float64)
rng = np.random.default_rng(329)

# Rootless voicings in the middle register, with the bass voiced separately.
bars = [
    (36, [52,55,57,62]), (33, [48,52,55,59]), (38, [48,53,57,60]), (31,[47,53,56,64]),
    (36, [47,52,55,62]), (40,[47,50,55,62]), (33,[49,55,58,64]), (38,[48,53,57,64]),
    (41, [48,52,55,57]), (42,[48,51,57,60]), (43,[47,52,57,62]), (36,[46,50,52,57]),
    (41, [48,52,57,62]), (38,[48,53,57,64]), (43,[47,53,57,63]), (36,[48,52,55,57,62]),
]
# Times are in beats. An offbeat at 2/3 gives the melody a light swing.
melodies = [
    [(0.67,67), (1.67,69), (2.67,74), (3.0,72)],
    [(0.67,71), (2.0,67), (2.67,64), (3.67,67)],
    [(0.0,69), (1.67,72), (2.67,74), (3.67,76)],
    [(0.0,77), (1.67,76), (2.67,74), (3.67,68)],
    [(0.0,67), (0.67,69), (1.67,74), (3.0,72)],
    [(0.67,71), (1.67,67), (2.0,74), (3.67,76)],
    [(0.0,73), (1.67,70), (2.67,67), (3.67,64)],
    [(0.0,65), (1.0,69), (2.67,72), (3.67,76)],
    [(0.0,77), (1.67,76), (2.67,72), (3.0,69)],
    [(0.67,69), (1.67,72), (2.67,75), (3.67,72)],
    [(0.0,71), (1.67,74), (2.67,81), (3.0,79)],
    [(0.67,76), (1.67,74), (2.67,70), (3.67,69)],
    [(0.0,69), (0.67,72), (1.67,76), (3.0,77)],
    [(0.67,76), (1.67,72), (2.67,69), (3.0,65)],
    [(0.0,62), (0.67,65), (1.67,71), (2.67,75), (3.67,74)],
    [(0.0,72), (1.67,67), (2.67,74), (3.0,72)],
]


def play(start, key, hold, level):
    first = max(0, round(RATE * start))
    size = min(round((hold + 0.6) * RATE), len(mix) - first)
    if size <= 0:
        return
    t = np.arange(size) / RATE
    hz = 440 * 2 ** ((key - 69) / 12)
    signal = np.zeros(size)
    # Stiff-string overtones, paired strings and quicker decay for higher partials.
    for partial in range(1, 11):
        freq = hz * partial * math.sqrt(1 + 0.00019 * partial * partial)
        if freq >= RATE / 2:
            break
        decay = (0.25 + 0.9 * 2 ** ((58 - key) / 43)) / (partial ** 0.64)
        phase = 2 * math.pi * freq * t
        strings = 0.65 * np.sin(phase) + 0.22 * np.sin(phase * 0.9987) + 0.13 * np.sin(phase * 1.0015)
        signal += strings * np.exp(-t / decay) * (0.92 / partial ** 1.32)
    attack = 1 - np.exp(-t / 0.0028)
    release = np.exp(-np.maximum(0, t - hold) / 0.12)
    signal *= attack * release * level
    pan = np.clip((key - 42) / 54, 0.15, 0.85)
    mix[first:first+size, 0] += signal * math.sqrt(1 - pan)
    mix[first:first+size, 1] += signal * math.sqrt(pan)


bars[-1:-1] = [(38, [48,53,57,64]), (43, [47,53,57,63])]
melodies[-1:-1] = [[(0.0,69), (1.67,72), (2.67,76)], [(0.67,74), (1.67,71), (2.67,69), (3.67,67)]]
last_bar = len(bars) - 1
for i, ((bass, chord), melody) in enumerate(zip(bars, melodies)):
    start = 0.11 + i * BEAT * 4
    play(start, bass, 0.58 if i != last_bar else 1.2, 0.24)
    if i != last_bar:
        play(start + 2 * BEAT, bass + (7 if i % 2 == 0 else 12), 0.43, 0.14)
        play(start + 3.67 * BEAT, bars[i + 1][0] + (1 if i % 2 else -1), 0.14, 0.10)
    hits = [(0.02, 0.46), (1.67, 0.32), (2.67, 0.43)]
    if i == last_bar:
        hits = [(0.015, 1.25)]
    for pulse, duration in hits:
        for j, key in enumerate(chord):
            play(start + pulse * BEAT + 0.011 * j, key, duration, 0.11 * rng.uniform(0.82, 1.12))
    for j, (pulse, key) in enumerate(melody):
        next_pulse = melody[j + 1][0] if j + 1 < len(melody) else 4.1
        hold = max(0.12, (next_pulse - pulse) * BEAT * 0.82)
        if i == last_bar and j == len(melody) - 1:
            hold = 1.15
        play(start + pulse * BEAT + rng.uniform(0.0, 0.012), key, hold, 0.22 * rng.uniform(0.87, 1.13))

# Short stereo room reflections and a smooth end under the closing card.
dry = mix.copy()
for seconds, wet in [(0.023, 0.16), (0.046, 0.12), (0.071, 0.085), (0.109, 0.06), (0.163, 0.035)]:
    delay = round(seconds * RATE)
    mix[delay:] += wet * dry[:-delay, ::-1]
fade = round(0.85 * RATE)
mix[-fade:] *= np.linspace(1, 0, fade)[:, None] ** 1.3
peak = max(1e-9, np.max(np.abs(mix)))
mix *= 0.68 / peak
with wave.open(sys.argv[1], "wb") as wav:
    wav.setparams((2, 2, RATE, 0, "NONE", "not compressed"))
    wav.writeframes(np.rint(mix * 32767).astype("<i2").tobytes())
