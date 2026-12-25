"""Generates the game's sound effects, so no third-party audio is included."""
import math
import random
import struct
import wave
from pathlib import Path

RATE = 22050
out = Path(__file__).resolve().parent / "assets"
rng = random.Random(7)


def tone(freq, length, decay, volume=0.5, slide=0.0, harmonics=(1, 0.3, 0.1)):
    samples, phase = [], 0.0
    for i in range(int(RATE * length)):
        t = i / RATE
        phase += 2 * math.pi * (freq + slide * t) / RATE
        wave_value = sum(a * math.sin(phase * (n + 1)) for n, a in enumerate(harmonics))
        samples.append(volume * wave_value * math.exp(-t * decay) * min(1, t * 400))
    return samples


def knock(volume):
    pitch = rng.uniform(900, 1700)
    return [volume * math.exp(-i / RATE * 130) * (0.6 * math.sin(2 * math.pi * pitch * i / RATE)
            + 0.4 * rng.uniform(-1, 1)) for i in range(int(RATE * 0.05))]


def mix(parts):
    total = [0.0] * max(int(at * RATE) + len(s) for at, s in parts)
    for at, s in parts:
        for i, v in enumerate(s):
            total[int(at * RATE) + i] += v
    return total


def save(name, samples):
    with wave.open(str(out / f"{name}.wav"), "wb") as f:
        f.setnchannels(1)
        f.setsampwidth(2)
        f.setframerate(RATE)
        f.writeframes(b"".join(struct.pack("<h", int(32000 * max(-1, min(1, v)))) for v in samples))


save("dice", mix([(t, knock(v)) for t, v in
                  [(0, .5), (.06, .6), (.11, .4), (.18, .6), (.24, .45), (.33, .55), (.42, .4), (.5, .3)]]))
save("step", tone(620, 0.07, 55, 0.4))
save("capture", mix([(0, tone(700, 0.4, 7, 0.45, slide=-1300)), (0.02, knock(0.5))]))
save("home", mix([(i * 0.08, tone(f, 0.35, 9, 0.35)) for i, f in enumerate((659, 784, 1047))]))
save("win", mix([(i * 0.13, tone(f, 0.7, 5, 0.3)) for i, f in enumerate((523, 659, 784, 1047, 784, 1047))]))
