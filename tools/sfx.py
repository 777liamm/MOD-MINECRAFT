"""Sonidos de magia sintetizados (numpy + ffmpeg/libvorbis). Cuatro eventos: demon_cast/impact y holy_cast/impact."""
import subprocess
import wave
import numpy as np

SR = 44100
OUT = 'src/main/resources/assets/heavenhell/sounds/'
rng = np.random.default_rng(7)


def t_(d):
    return np.arange(int(SR * d)) / SR


def bandpass(x, lo, hi):
    f = np.fft.rfft(x)
    fr = np.fft.rfftfreq(len(x), 1 / SR)
    f[(fr < lo) | (fr > hi)] = 0
    return np.fft.irfft(f, len(x))


def env(t, a, d):
    return np.minimum(t / a, 1.0) * np.exp(-t / d)


def norm(x, peak=0.85):
    x = x / (np.max(np.abs(x)) + 1e-9)
    n = len(x)
    fade = int(SR * 0.02)
    x[-fade:] *= np.linspace(1, 0, fade)
    return x * peak


def demon_impact():
    t = t_(1.0)
    f = 38 + 90 * np.exp(-t * 9)
    body = np.sin(2 * np.pi * np.cumsum(f) / SR) * env(t, 0.004, 0.22)
    crack = bandpass(rng.standard_normal(len(t)), 300, 3500) * env(t, 0.001, 0.09)
    rumble = bandpass(rng.standard_normal(len(t)), 30, 160) * env(t, 0.01, 0.35)
    return norm(np.tanh(2.2 * (body + 0.55 * crack + 0.6 * rumble)))


def demon_cast():
    t = t_(1.1)
    swell = np.minimum(t / 0.7, 1.0) ** 2 * np.exp(-np.maximum(t - 0.75, 0) / 0.12)
    n = bandpass(rng.standard_normal(len(t)), 150, 1800) * swell
    saw = sum(((2 * ((f * t) % 1.0) - 1) * 0.3) for f in (55, 58.3, 82.4)) * swell
    whisper = bandpass(rng.standard_normal(len(t)), 2500, 6000) * swell * 0.25
    return norm(np.tanh(1.6 * (0.8 * n + saw + whisper)))


def holy_impact():
    t = t_(1.8)
    x = np.zeros_like(t)
    for fr, a, d in ((659, 1.0, 0.9), (989, 0.6, 0.7), (1318, 0.5, 0.6), (1990, 0.3, 0.4), (2637, 0.25, 0.3)):
        x += a * np.sin(2 * np.pi * fr * t + 0.3) * env(t, 0.002, d)
    spark = bandpass(rng.standard_normal(len(t)), 5000, 11000) * env(t, 0.001, 0.05) * 0.4
    return norm(x + spark)


def holy_cast():
    t = t_(1.3)
    x = np.zeros_like(t)
    for i, fr in enumerate((523, 659, 784, 1047, 1318)):
        s = 0.09 * i
        tt = np.maximum(t - s, 0)
        m = (t >= s) * env(tt, 0.01, 0.35)
        x += np.sin(2 * np.pi * fr * t) * m * 0.6 + np.sin(2 * np.pi * fr * 1.004 * t) * m * 0.4
    air = bandpass(rng.standard_normal(len(t)), 4000, 9000) * env(t, 0.3, 0.4) * 0.12
    return norm(x + air)


for name, fn in (('demon_impact', demon_impact), ('demon_cast', demon_cast), ('holy_impact', holy_impact), ('holy_cast', holy_cast)):
    x = fn()
    wav = '/tmp/' + name + '.wav'
    with wave.open(wav, 'wb') as w:
        w.setnchannels(1); w.setsampwidth(2); w.setframerate(SR)
        w.writeframes((x * 32767).astype('<i2').tobytes())
    subprocess.run(['ffmpeg', '-y', '-loglevel', 'error', '-i', wav, '-c:a', 'libvorbis', '-q:a', '4', OUT + name + '.ogg'], check=True)
    print(name, len(x) / SR)
