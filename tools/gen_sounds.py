#!/usr/bin/env python3
"""Synthesizes CasinoCraft's sound effects (original, procedurally generated) as .ogg files.

Needs numpy and ffmpeg with libvorbis. Run from the repository root: python3 tools/gen_sounds.py
"""
import json
import os
import subprocess
import tempfile
import wave

import numpy as np

SR = 44100
ROOT = os.path.join(os.path.dirname(__file__), '..', 'src', 'main', 'resources', 'assets', 'casinocraft')
rng = np.random.default_rng(77)


def t(sec):
    return np.arange(int(SR * sec)) / SR


def lowpass(x, alpha):
    y = np.empty_like(x)
    acc = 0.0
    for i, v in enumerate(x):
        acc += alpha * (v - acc)
        y[i] = acc
    return y


def env(n, attack, decay):
    tt = np.arange(n) / SR
    e = np.minimum(1.0, tt / max(attack, 1e-4)) * np.exp(-tt / decay)
    return e


def gunshot(body=0.5, crack=1.0, tail=0.25, pitch=70, length=0.6):
    n = int(SR * length)
    noise = rng.standard_normal(n)
    crack_part = noise * env(n, 0.0005, 0.012) * crack
    boom = lowpass(noise, 0.08) * env(n, 0.001, tail) * 3.0 * body
    thump = np.sin(2 * np.pi * pitch * t(length) * np.exp(-t(length) * 6)) * env(n, 0.001, 0.08) * body
    return crack_part + boom + thump


def click(freq=2500, length=0.05):
    n = int(SR * length)
    return (np.sin(2 * np.pi * freq * t(length)) + 0.5 * rng.standard_normal(n)) * env(n, 0.0005, 0.006)


def place(buf, clip, at):
    i = int(at * SR)
    end = min(len(buf), i + len(clip))
    buf[i:end] += clip[:end - i]


def reload_sound():
    buf = np.zeros(int(SR * 0.7))
    place(buf, click(1800), 0.02)
    place(buf, lowpass(rng.standard_normal(int(SR * 0.15)), 0.3) * env(int(SR * 0.15), 0.02, 0.05) * 0.4, 0.15)
    place(buf, click(2600) * 1.2, 0.42)
    place(buf, click(1400) * 0.9, 0.47)
    return buf


def inhale():
    n = int(SR * 1.2)
    x = lowpass(rng.standard_normal(n), 0.12)
    e = np.sin(np.pi * np.arange(n) / n) ** 2
    crackle = np.zeros(n)
    for _ in range(14):
        place(crackle, click(rng.uniform(3000, 6000), 0.01) * 0.3, rng.uniform(0.1, 1.0))
    return x * e * 0.6 + crackle


def bong():
    n = int(SR * 1.4)
    buf = lowpass(rng.standard_normal(n), 0.1) * np.sin(np.pi * np.arange(n) / n) * 0.35
    for i in range(40):
        f = rng.uniform(250, 700)
        d = rng.uniform(0.02, 0.05)
        b = np.sin(2 * np.pi * f * t(d) * (1 + t(d) * 8)) * env(int(SR * d), 0.002, d / 3)
        place(buf, b * 0.6, 0.1 + i * 0.03 + rng.uniform(0, 0.01))
    return buf


def dice():
    buf = np.zeros(int(SR * 0.8))
    at = 0.02
    for i in range(6):
        place(buf, click(rng.uniform(1200, 2200), 0.03) * (1.0 - i * 0.13), at)
        at += 0.06 + rng.uniform(0, 0.08)
    return buf


def chips():
    buf = np.zeros(int(SR * 0.6))
    at = 0.01
    for i in range(5):
        f = rng.uniform(3200, 4200)
        d = 0.08
        ring = np.sin(2 * np.pi * f * t(d)) + 0.6 * np.sin(2 * np.pi * f * 2.7 * t(d))
        place(buf, ring * env(int(SR * d), 0.0005, 0.02) * 0.5, at)
        at += rng.uniform(0.04, 0.09)
    return buf


def cough(bursts=3, pitch=1.0):
    buf = np.zeros(int(SR * (0.35 * bursts + 0.3)))
    at = 0.02
    for i in range(bursts):
        d = rng.uniform(0.16, 0.26)
        n = int(SR * d)
        noise = lowpass(rng.standard_normal(n), 0.35)
        f0 = rng.uniform(180, 260) * pitch
        voice = np.sin(2 * np.pi * f0 * t(d) * (1 - 0.3 * t(d))) * 0.5
        e = env(n, 0.005, d / 4)
        place(buf, (noise + voice) * e * (1.0 - i * 0.18), at)
        at += d + rng.uniform(0.06, 0.14)
    return buf


def exhale():
    n = int(SR * 1.6)
    x = lowpass(rng.standard_normal(n), 0.07)
    e = (1 - np.arange(n) / n) ** 1.5 * np.minimum(1, np.arange(n) / (SR * 0.08))
    return x * e * 0.7


def lighter():
    buf = np.zeros(int(SR * 0.9))
    for i in range(4):
        place(buf, click(rng.uniform(4000, 7000), 0.012) * 0.8, 0.03 + i * 0.025)
    place(buf, click(2200, 0.03), 0.02)
    n = int(SR * 0.5)
    whoosh = lowpass(rng.standard_normal(n), 0.2) * np.sin(np.pi * np.arange(n) / n) * 0.35
    place(buf, whoosh, 0.15)
    return buf


def vape():
    n = int(SR * 1.3)
    hiss = lowpass(rng.standard_normal(n), 0.5) * 0.25
    buzz = np.sin(2 * np.pi * 140 * t(1.3)[:n]) * 0.05
    e = np.minimum(1, np.arange(n) / (SR * 0.1)) * np.minimum(1, (n - np.arange(n)) / (SR * 0.15))
    buf = (hiss + buzz) * e
    for _ in range(6):
        place(buf, click(rng.uniform(5000, 8000), 0.006) * 0.15, rng.uniform(0.2, 1.1))
    return buf


def bottle_open():
    buf = np.zeros(int(SR * 0.6))
    place(buf, click(1800, 0.02) * 1.0, 0.01)
    n = int(SR * 0.35)
    fizz = lowpass(rng.standard_normal(n), 0.6) * env(n, 0.003, 0.12) * 0.5
    place(buf, fizz, 0.03)
    return buf


def cash():
    buf = np.zeros(int(SR * 0.5))
    at = 0.01
    for i in range(7):
        d = 0.03
        place(buf, lowpass(rng.standard_normal(int(SR * d)), 0.45) * env(int(SR * d), 0.002, 0.01) * 0.6, at)
        at += rng.uniform(0.04, 0.06)
    return buf


def siren(length=3.0):
    """A police siren: a rising and falling wail with a harsh edge."""
    tt = t(length)
    f = 900 + 380 * np.sin(2 * np.pi * tt / 1.5 - np.pi / 2)
    phase = 2 * np.pi * np.cumsum(f) / SR
    x = np.sin(phase) + 0.35 * np.sign(np.sin(phase)) + 0.15 * np.sin(3 * phase)
    fade = np.minimum(1.0, np.minimum(tt / 0.15, (length - tt) / 0.3))
    return lowpass(x, 0.35) * fade


def write_ogg(name, x):
    x = x / max(1e-6, np.max(np.abs(x))) * 0.9
    pcm = (x * 32767).astype(np.int16)
    path = os.path.join(ROOT, 'sounds', name + '.ogg')
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with tempfile.NamedTemporaryFile(suffix='.wav', delete=False) as tmp:
        wav = tmp.name
    with wave.open(wav, 'wb') as w:
        w.setnchannels(1)
        w.setsampwidth(2)
        w.setframerate(SR)
        w.writeframes(pcm.tobytes())
    subprocess.run(['ffmpeg', '-y', '-loglevel', 'error', '-i', wav, '-c:a', 'libvorbis', '-q:a', '4', path], check=True)
    os.remove(wav)


def main():
    sounds = {
        'gun/pistol': gunshot(0.6, 1.0, 0.18, 90, 0.5),
        'gun/revolver': gunshot(0.9, 1.0, 0.3, 70, 0.8),
        'gun/smg': gunshot(0.4, 1.0, 0.08, 110, 0.25),
        'gun/rifle': gunshot(0.8, 1.3, 0.25, 80, 0.7),
        'gun/shotgun': gunshot(1.4, 0.8, 0.4, 55, 1.0),
        'gun/sniper': gunshot(1.2, 1.6, 0.6, 50, 1.5),
        'gun/reload': reload_sound(),
        'gun/empty': click(1500, 0.08),
        'smoke/inhale': inhale(),
        'smoke/bong': bong(),
        'item/dice': dice(),
        'item/chips': chips(),
        'smoke/cough1': cough(2, 1.0),
        'smoke/cough2': cough(3, 0.85),
        'smoke/cough3': cough(4, 1.15),
        'smoke/exhale': exhale(),
        'smoke/lighter': lighter(),
        'smoke/vape': vape(),
        'item/bottle_open': bottle_open(),
        'item/cash': cash(),
        'misc/siren': siren(),
    }
    for name, x in sounds.items():
        write_ogg(name, x)
    subtitles = {
        'gun.pistol': 'Pistol fires', 'gun.revolver': 'Revolver fires', 'gun.smg': 'SMG fires', 'gun.rifle': 'Rifle fires',
        'gun.shotgun': 'Shotgun fires', 'gun.sniper': 'Sniper rifle fires', 'gun.reload': 'Gun reloads', 'gun.empty': 'Gun clicks empty',
        'smoke.inhale': 'Someone inhales', 'smoke.bong': 'Bong bubbles', 'item.dice': 'Dice roll', 'item.chips': 'Chips clink',
        'smoke.cough': 'Someone coughs', 'smoke.exhale': 'Someone exhales', 'smoke.lighter': 'Lighter flicks',
        'smoke.vape': 'Vape hisses', 'item.bottle_open': 'Bottle opens', 'item.cash': 'Bills shuffle',
        'misc.siren': 'Police siren wails',
    }
    variants = {'smoke.cough': ['smoke/cough1', 'smoke/cough2', 'smoke/cough3']}
    sj_path = os.path.join(ROOT, 'sounds.json')
    sj = json.load(open(sj_path)) if os.path.exists(sj_path) else {}  # keep entries other tools add (music)
    for key in subtitles:
        files = variants.get(key, [key.replace('.', '/', 1)])
        sj[key] = {'sounds': ['casinocraft:' + f for f in files], 'subtitle': 'subtitles.casinocraft.' + key}
    with open(os.path.join(ROOT, 'sounds.json'), 'w') as f:
        json.dump(sj, f, indent=2)
        f.write('\n')
    with open(os.path.join(os.path.dirname(__file__), 'subtitles.json'), 'w') as f:
        json.dump({'subtitles.casinocraft.' + k: v for k, v in subtitles.items()}, f, indent=2)
    print('wrote', len(sounds), 'sounds')


if __name__ == '__main__':
    main()
