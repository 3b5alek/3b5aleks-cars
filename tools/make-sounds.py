"""
Makes the mod's sounds from nothing but maths, so no recordings are needed:

    python tools/make-sounds.py              # all of them
    python tools/make-sounds.py siren        # only those; sounds.json always lists all

Writes mono Ogg files (mono, so the game makes them quieter with distance) to
assets/cars_3b5alek/sounds/ and the matching sounds.json. Needs numpy and ffmpeg on the PATH.

The engine loops repeat seamlessly: they hold a whole number of firing pulses and their hiss is
made periodic too. The game raises their pitch as the car speeds up (CarEngineSound).
"""
import json
import subprocess
import sys
import tempfile
import wave
from pathlib import Path

import numpy as np

ROOT = Path(__file__).resolve().parent.parent
OUT = ROOT / "src/main/resources/assets/cars_3b5alek/sounds"
MOD = "cars_3b5alek"
RATE = 22050
rng = np.random.default_rng(3)


def periodic_noise(n, low, high):
    """Noise between two frequencies that repeats exactly every n samples."""
    spectrum = np.zeros(n // 2 + 1, complex)
    freqs = np.fft.rfftfreq(n, 1 / RATE)
    band = (freqs >= low) & (freqs <= high)
    spectrum[band] = np.exp(2j * np.pi * rng.random(band.sum()))
    noise = np.fft.irfft(spectrum, n)
    return noise / np.max(np.abs(noise))


def lowpass(x, cutoff):
    """Cuts everything above cutoff, treating the sound as a loop (no click at the seam)."""
    spectrum = np.fft.rfft(x)
    freqs = np.fft.rfftfreq(len(x), 1 / RATE)
    spectrum *= 1 / (1 + (freqs / cutoff) ** 4)
    return np.fft.irfft(spectrum, len(x))


def engine(fire_rate, seconds, resonances, hiss, jitter, cutoff):
    """A loop of firing pulses: each one a few ringing tones dying away, with some hiss on top."""
    n = int(RATE * seconds)
    pulses = int(round(fire_rate * seconds))
    out = np.zeros(n)
    t = np.arange(int(RATE * 0.06)) / RATE
    for k in range(pulses):
        start = int(k * n / pulses)
        strength = 1 + jitter * (rng.random() * 2 - 1)
        burst = sum(a * np.sin(2 * np.pi * f * t) * np.exp(-t / decay) for f, a, decay in resonances)
        end = min(n, start + len(t))
        out[start:end] += strength * burst[:end - start]
        out[:len(t) - (end - start)] += strength * burst[end - start:]  # wraps past the seam
    beat = np.abs(out) / np.max(np.abs(out))
    out = out / np.max(np.abs(out)) + hiss * periodic_noise(n, 300, 2400) * (0.4 + beat)
    return lowpass(out, cutoff)


def envelope(n, attack, release):
    env = np.ones(n)
    a, r = int(RATE * attack), int(RATE * release)
    env[:a] = np.linspace(0, 1, a)
    env[n - r:] *= np.linspace(1, 0, r)
    return env


def horn(notes, seconds, buzz):
    """Several notes at once, each a buzzy wave made of odd harmonics."""
    n = int(RATE * seconds)
    t = np.arange(n) / RATE
    out = np.zeros(n)
    for f in notes:
        for h in range(1, 12, 2):
            out += np.sin(2 * np.pi * f * h * t) / h ** (1 / buzz)
    return lowpass(out, 2600) * envelope(n, 0.02, 0.09)


def tick(freq, seconds=0.05):
    n = int(RATE * seconds)
    t = np.arange(n) / RATE
    click = np.sin(2 * np.pi * freq * t) * np.exp(-t / 0.006) + 0.4 * rng.standard_normal(n) * np.exp(-t / 0.002)
    return click


def beeps(freq, times, long=0.07, gap=0.06):
    """A few short clean beeps, as a car answers its key."""
    t = np.arange(int(RATE * long)) / RATE
    one = (np.sin(2 * np.pi * freq * t) + 0.3 * np.sin(4 * np.pi * freq * t)) * envelope(len(t), 0.004, 0.02)
    return np.concatenate([np.concatenate([one, np.zeros(int(RATE * gap))]) for _ in range(times)])


def siren(low, high, seconds):
    """A wail: up and down once, then round again without a seam."""
    n = int(RATE * seconds)
    sweep = low + (high - low) * (0.5 - 0.5 * np.cos(2 * np.pi * np.arange(n) / n))
    turns = np.cumsum(sweep) / RATE
    turns *= round(turns[-1]) / turns[-1]
    out = sum(np.sin(2 * np.pi * h * turns) / h ** 1.3 for h in range(1, 8))
    return lowpass(out, 3200)


def spray(seconds):
    n = int(RATE * seconds)
    hiss = periodic_noise(n, 2500, 9000)
    t = np.arange(n) / RATE
    return hiss * envelope(n, 0.05, 0.3) * (1 + 0.15 * np.sin(2 * np.pi * 9 * t))


def write_ogg(name, samples, peak=0.7):
    samples = samples / np.max(np.abs(samples)) * peak
    path = OUT / f"{name}.ogg"
    path.parent.mkdir(parents=True, exist_ok=True)
    with tempfile.TemporaryDirectory() as tmp:
        wav = Path(tmp) / "sound.wav"
        with wave.open(str(wav), "wb") as w:
            w.setnchannels(1)
            w.setsampwidth(2)
            w.setframerate(RATE)
            w.writeframes((samples * 32767).astype("<i2").tobytes())
        subprocess.run(["ffmpeg", "-y", "-loglevel", "error", "-i", str(wav), "-ac", "1", "-c:a", "libvorbis",
                        "-q:a", "4", str(path)], check=True)
    print(f"{path.relative_to(ROOT)}: {path.stat().st_size // 1024} KB")


SOUNDS = {
    # name: (subtitle or None, how to make it)
    "car/engine": (None, lambda: engine(40, 2.0, [(95, 1.0, 0.012), (190, 0.6, 0.008), (430, 0.35, 0.004)],
                                        0.10, 0.12, 1400)),
    "car/engine_diesel": (None, lambda: engine(26, 2.0, [(55, 1.0, 0.020), (120, 0.7, 0.012), (300, 0.4, 0.006)],
                                               0.22, 0.20, 1000)),
    "car/engine_small": (None, lambda: engine(55, 2.0, [(140, 1.0, 0.008), (320, 0.6, 0.005), (900, 0.3, 0.002)],
                                              0.16, 0.15, 2400)),
    "car/horn": ("horn", lambda: horn([415, 523], 0.55, 1.6)),
    "car/horn_truck": ("horn", lambda: horn([147, 185, 220], 0.95, 1.2)),
    "car/horn_bike": ("horn", lambda: horn([659], 0.35, 1.4)),
    "car/indicator": (None, lambda: tick(2600)),
    "car/key_beep": ("key_beep", lambda: beeps(2100, 2)),
    "car/siren": ("siren", lambda: siren(620, 1350, 4.0)),
    "block/spray": ("spray", lambda: spray(1.2)),
}


# Heard further off than the game's usual 16 blocks.
REACH = {"car/siren": 64}


def main():
    only, manifest = sys.argv[1:], {}
    for name, (subtitle, make) in SOUNDS.items():
        event = name.split("/")[1]
        if not only or event in only:
            write_ogg(name, make())
        sound = f"{MOD}:{name}"
        entry = {"sounds": [{"name": sound, "attenuation_distance": REACH[name]} if name in REACH else sound]}
        if subtitle:
            entry["subtitle"] = f"subtitles.{MOD}.{subtitle}"
        manifest[event] = entry
    (OUT.parent / "sounds.json").write_text(json.dumps(manifest, indent=2) + "\n", encoding="utf-8")
    print("sounds.json:", ", ".join(manifest))


if __name__ == "__main__":
    main()
