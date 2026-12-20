#!/usr/bin/env python3
"""Synthesizes CasinoCraft's club music: original, procedurally generated loops.

  music/club1  - "Neon Nights", 124 BPM house: four-on-the-floor kick, off-beat hats, pumping chords.
  music/club2  - "High Roller", 128 BPM electro: driving bass, arpeggiated lead, claps.
  music/lounge - "Velvet Hour", 96 BPM slow groove: soft kick, finger snaps, electric piano, sub bass.

Each loop is a whole number of bars and wraps its tails around, so it repeats seamlessly. Mono,
so the game can place it in the room. Needs numpy and ffmpeg with libvorbis.
Run from the repository root: python3 tools/gen_music.py
"""
import json
import os
import subprocess
import tempfile
import wave

import numpy as np

SR = 44100
ROOT = os.path.join(os.path.dirname(__file__), '..', 'src', 'main', 'resources', 'assets', 'casinocraft')
rng = np.random.default_rng(2600)


def midi(n):
    return 440.0 * 2 ** ((n - 69) / 12)


def lowpass(x, fc, q=0.0):
    """Zero-phase low-pass in the frequency domain (whole-buffer, so it wraps like the loop)."""
    X = np.fft.rfft(x)
    f = np.fft.rfftfreq(len(x), 1 / SR)
    r = f / fc
    H = 1 / np.sqrt(1 + r ** 4)
    if q:
        H *= 1 + q * np.exp(-((r - 1) ** 2) * 8)
    return np.fft.irfft(X * H, len(x))


def highpass(x, fc):
    return x - lowpass(x, fc)


def saw(freq, n, phase=0.0):
    ph = (phase + freq * np.arange(n) / SR) % 1.0
    return 2 * ph - 1


def square(freq, n, duty=0.5):
    ph = (freq * np.arange(n) / SR) % 1.0
    return np.where(ph < duty, 1.0, -1.0)


def env(n, attack, decay):
    tt = np.arange(n) / SR
    return np.minimum(1.0, tt / max(attack, 1e-4)) * np.exp(-tt / decay)


class Track:
    def __init__(self, bpm, bars):
        self.bpm = bpm
        self.beat = 60.0 / bpm
        self.n = int(round(bars * 4 * self.beat * SR))
        self.buf = np.zeros(self.n)
        self.kicks = []

    def at(self, beat):
        return int(round(beat * self.beat * SR))

    def add(self, clip, beat, gain=1.0, layer=None):
        """Adds a clip starting at `beat`; whatever runs past the end wraps to the start."""
        target = self.buf if layer is None else layer
        i = self.at(beat) % self.n
        clip = clip * gain
        end = i + len(clip)
        if end <= self.n:
            target[i:end] += clip
        else:
            k = self.n - i
            target[i:] += clip[:k]
            rest = clip[k:]
            while len(rest):
                m = min(len(rest), self.n)
                target[:m] += rest[:m]
                rest = rest[m:]

    def pump(self, depth=0.6, release=0.16):
        """Sidechain envelope: ducks after every kick."""
        e = np.ones(self.n)
        tt = np.arange(self.n) / SR
        since = np.full(self.n, 10.0)
        for k in self.kicks:
            i = self.at(k) % self.n
            d = tt - tt[i]
            d = np.where(d < 0, d + self.n / SR, d)
            since = np.minimum(since, d)
        e -= depth * np.exp(-since / release)
        return e


# ---------------------------------------------------------------- drums

def kick(len_s=0.35, top=150, bottom=48, punch=1.0):
    n = int(SR * len_s)
    tt = np.arange(n) / SR
    f = bottom + (top - bottom) * np.exp(-tt / 0.03)
    body = np.sin(2 * np.pi * np.cumsum(f) / SR) * env(n, 0.001, 0.14)
    click = rng.standard_normal(n) * env(n, 0.0002, 0.003) * 0.3 * punch
    return body + click


def hat(open_=False):
    n = int(SR * (0.25 if open_ else 0.06))
    x = highpass(rng.standard_normal(n), 7000)
    return x * env(n, 0.0005, 0.09 if open_ else 0.015)


def clap():
    n = int(SR * 0.3)
    x = highpass(lowpass(rng.standard_normal(n), 3000), 700)
    e = np.zeros(n)
    for k, d in enumerate([0.0, 0.009, 0.018]):
        i = int(d * SR)
        e[i:] += env(n - i, 0.0005, 0.006 if k < 2 else 0.09)
    return x * e


def snap():
    n = int(SR * 0.12)
    x = highpass(rng.standard_normal(n), 2000) * env(n, 0.0003, 0.02)
    return x + 0.3 * np.sin(2 * np.pi * 1800 * np.arange(n) / SR) * env(n, 0.0003, 0.01)


# ---------------------------------------------------------------- instruments

def supersaw(notes, dur, cutoff=2600):
    n = int(SR * dur)
    x = np.zeros(n)
    for m in notes:
        for det in (-0.12, 0.0, 0.11):
            x += saw(midi(m + det), n, rng.random())
    x = lowpass(x, cutoff, 0.6)
    return x * env(n, 0.004, dur * 0.45) / (3 * len(notes))


def bass_note(m, dur, cutoff=420, kind='saw'):
    n = int(SR * dur)
    f = midi(m)
    x = saw(f, n) if kind == 'saw' else square(f, n, 0.35)
    x = lowpass(x + 0.6 * np.sin(2 * np.pi * f / 2 * np.arange(n) / SR), cutoff, 1.0)
    e = env(n, 0.003, dur * 0.9)
    e[-int(0.01 * SR):] *= np.linspace(1, 0, int(0.01 * SR))
    return x * e


def pluck(m, dur=0.3):
    n = int(SR * dur)
    f = midi(m)
    x = square(f, n, 0.25) * 0.6 + saw(f * 2.0, n) * 0.25
    return lowpass(x, 3500) * env(n, 0.002, 0.09)


def epiano(notes, dur):
    n = int(SR * dur)
    tt = np.arange(n) / SR
    x = np.zeros(n)
    for m in notes:
        f = midi(m)
        x += np.sin(2 * np.pi * f * tt) + 0.25 * np.sin(2 * np.pi * 2 * f * tt) * np.exp(-tt / 0.3) \
            + 0.08 * np.sin(2 * np.pi * 7 * f * tt) * np.exp(-tt / 0.05)
    trem = 1 + 0.15 * np.sin(2 * np.pi * 4.5 * tt)
    return x * trem * env(n, 0.006, dur * 0.7) / len(notes)


def sub(m, dur):
    n = int(SR * dur)
    tt = np.arange(n) / SR
    x = np.sin(2 * np.pi * midi(m) * tt)
    e = np.minimum(1, tt / 0.02) * np.minimum(1, (dur - tt) / 0.05).clip(0)
    return x * e


# ---------------------------------------------------------------- the tracks

def club1():
    """Neon Nights: A minor, Am - F - C - G, 16 bars."""
    tr = Track(124, 16)
    drums, music = np.zeros(tr.n), np.zeros(tr.n)
    chords = [[57, 60, 64], [53, 57, 60], [55, 60, 64], [55, 59, 62]]
    roots = [45, 41, 48, 43]
    for bar in range(16):
        b0 = bar * 4
        ch = chords[bar % 4]
        for q in range(4):
            tr.add(kick(), b0 + q, 1.0, drums)
            tr.kicks.append(b0 + q)
            tr.add(hat(open_=True), b0 + q + 0.5, 0.25, drums)
            tr.add(hat(), b0 + q + 0.25, 0.12, drums)
            tr.add(hat(), b0 + q + 0.75, 0.12, drums)
        if bar >= 2:
            tr.add(clap(), b0 + 1, 0.5, drums)
            tr.add(clap(), b0 + 3, 0.5, drums)
        # off-beat chord stabs
        for q in range(4):
            tr.add(supersaw(ch, 0.28, 2200 + 900 * ((bar % 8) / 7)), b0 + q + 0.5, 0.9, music)
        # bass: off-beat octave pattern
        r = roots[bar % 4]
        for e8 in range(8):
            if e8 % 2 == 1:
                tr.add(bass_note(r + (12 if e8 in (3, 7) else 0), tr.beat * 0.45), b0 + e8 * 0.5, 0.8, music)
        # a little arp in the second half
        if bar >= 8:
            arp = [ch[0] + 12, ch[1] + 12, ch[2] + 12, ch[1] + 12]
            for s16 in range(16):
                tr.add(pluck(arp[s16 % 4], 0.25), b0 + s16 * 0.25, 0.18, music)
    out = drums + music * tr.pump(0.55, 0.15)
    return out


def club2():
    """High Roller: D minor, Dm - Bb - Gm - A, 16 bars."""
    tr = Track(128, 16)
    drums, music = np.zeros(tr.n), np.zeros(tr.n)
    roots = [38, 34, 43, 45]
    chords = [[62, 65, 69], [58, 62, 65], [55, 58, 62], [57, 61, 64]]
    lead = [74, 72, 69, 72, 74, 77, 76, 74]
    for bar in range(16):
        b0 = bar * 4
        for q in range(4):
            tr.add(kick(top=170, bottom=44), b0 + q, 1.0, drums)
            tr.kicks.append(b0 + q)
            for s in (0.25, 0.5, 0.75):
                tr.add(hat(open_=(s == 0.5)), b0 + q + s, 0.2 if s == 0.5 else 0.1, drums)
        tr.add(clap(), b0 + 1, 0.55, drums)
        tr.add(clap(), b0 + 3, 0.55, drums)
        if bar % 4 == 3:
            tr.add(clap(), b0 + 3.75, 0.3, drums)
        r = roots[bar % 4]
        # rolling 16th bass
        for s16 in range(16):
            if s16 % 4 != 0:
                tr.add(bass_note(r + (12 if s16 % 4 == 2 else 0), tr.beat * 0.22, 700, 'square'), b0 + s16 * 0.25, 0.6, music)
        # long pad
        tr.add(supersaw(chords[bar % 4], tr.beat * 4, 1400), b0, 0.6, music)
        # lead in bars 4-7 and 12-15
        if bar % 8 >= 4:
            for i, m in enumerate(lead):
                tr.add(pluck(m, 0.35), b0 + i * 0.5, 0.3, music)
    return drums + music * tr.pump(0.6, 0.14)


def lounge():
    """Velvet Hour: C major jazz-ish groove, Dm9 - G13 - Cmaj9 - Am7, 8 bars."""
    tr = Track(96, 8)
    drums, music = np.zeros(tr.n), np.zeros(tr.n)
    chords = [[62, 65, 69, 72, 76], [59, 64, 65, 69], [60, 64, 67, 71, 74], [57, 60, 64, 67]]
    roots = [38, 43, 36, 45]
    for bar in range(8):
        b0 = bar * 4
        tr.add(kick(0.4, 110, 45, 0.3), b0, 0.8, drums)
        tr.add(kick(0.4, 110, 45, 0.3), b0 + 2.5, 0.6, drums)
        tr.add(snap(), b0 + 1, 0.5, drums)
        tr.add(snap(), b0 + 3, 0.5, drums)
        for e8 in range(8):
            tr.add(hat(), b0 + e8 * 0.5 + (0.08 if e8 % 2 else 0), 0.06, drums)  # a lazy swing
        ch = chords[bar % 4]
        tr.add(epiano(ch, tr.beat * 2.4), b0, 1.0, music)
        tr.add(epiano(ch, tr.beat * 1.5), b0 + 2.5, 0.6, music)
        r = roots[bar % 4]
        tr.add(sub(r, tr.beat * 1.9), b0, 0.3, music)
        tr.add(sub(r + 7, tr.beat * 0.45), b0 + 2.0, 0.22, music)
        tr.add(sub(r + 12, tr.beat * 1.4), b0 + 2.5, 0.25, music)
    vinyl = lowpass(rng.standard_normal(tr.n), 4000) * 0.01
    return drums + music + vinyl


def write_ogg(name, x):
    x = x - np.mean(x)
    x = np.tanh(1.3 * x / max(1e-6, np.max(np.abs(x)))) / np.tanh(1.3) * 0.85  # gentle glue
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
    subprocess.run(['ffmpeg', '-y', '-loglevel', 'error', '-i', wav, '-c:a', 'libvorbis', '-q:a', '3', path], check=True)
    os.remove(wav)
    print('wrote', name, round(len(x) / SR, 1), 's')


def main():
    write_ogg('music/club1', club1())
    write_ogg('music/club2', club2())
    write_ogg('music/lounge', lounge())
    sj_path = os.path.join(ROOT, 'sounds.json')
    sj = json.load(open(sj_path))
    sj['music.club'] = {'sounds': [{'name': 'casinocraft:music/club1', 'stream': True, 'attenuation_distance': 36},
                                   {'name': 'casinocraft:music/club2', 'stream': True, 'attenuation_distance': 36}],
                        'subtitle': 'subtitles.casinocraft.music.club'}
    sj['music.lounge'] = {'sounds': [{'name': 'casinocraft:music/lounge', 'stream': True, 'attenuation_distance': 30}],
                          'subtitle': 'subtitles.casinocraft.music.lounge'}
    with open(sj_path, 'w') as f:
        json.dump(sj, f, indent=2)
        f.write('\n')


if __name__ == '__main__':
    main()
