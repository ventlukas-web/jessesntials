import numpy as np
from scipy import signal
SR = 44100
BPM = 140
BEAT = 60 / BPM
BAR = BEAT * 4
BARS = 18
N = int(SR * (BAR * BARS + 1.5))
L = np.zeros(N); R = np.zeros(N)
rng = np.random.default_rng(7)

def t(sec): return np.arange(int(sec * SR)) / SR
def add(buf, start, x, gain=1.0):
    i = int(start * SR)
    if i >= len(buf): return
    x = x[: len(buf) - i]
    buf[i:i + len(x)] += x * gain
def both(start, x, g=1.0, pan=0.0):
    add(L, start, x, g * (1 - max(0, pan)))
    add(R, start, x, g * (1 + min(0, pan)))
def bp(x, lo, hi, order=2):
    b, a = signal.butter(order, [lo / (SR / 2), hi / (SR / 2)], 'band'); return signal.lfilter(b, a, x)
def hp(x, f, order=2):
    b, a = signal.butter(order, f / (SR / 2), 'high'); return signal.lfilter(b, a, x)
def lp(x, f, order=2):
    b, a = signal.butter(order, f / (SR / 2), 'low'); return signal.lfilter(b, a, x)
def midi(n): return 440 * 2 ** ((n - 69) / 12)

# ---------------- Instrumente ----------------
def cowbell(freq, dur=0.32):
    tt = t(dur)
    sq = signal.square(2 * np.pi * freq * tt) + 0.85 * signal.square(2 * np.pi * freq * 1.4823 * tt)
    env = np.exp(-tt * 13) * (1 - np.exp(-tt * 900))
    x = bp(sq * env, freq * 0.7, min(freq * 6, 15000))
    return np.tanh(x * 2.2) * 0.55

def kick():
    tt = t(0.45)
    f = 48 + 110 * np.exp(-tt * 38)
    ph = 2 * np.pi * np.cumsum(f) / SR
    x = np.sin(ph) * np.exp(-tt * 7.5)
    click = rng.standard_normal(len(tt)) * np.exp(-tt * 300) * 0.3
    return np.tanh((x + click) * 2.5) * 0.9

def snare():
    tt = t(0.3)
    n = bp(rng.standard_normal(len(tt)), 900, 9000) * np.exp(-tt * 16)
    tone = np.sin(2 * np.pi * 190 * tt) * np.exp(-tt * 22)
    return np.tanh((n * 1.6 + tone * 0.8) * 1.8) * 0.6

def clap():
    tt = t(0.25)
    env = np.zeros(len(tt))
    for d in (0, 0.009, 0.018, 0.027):
        i = int(d * SR); env[i:] += np.exp(-(tt[: len(tt) - i]) * 40)
    return bp(rng.standard_normal(len(tt)) * env, 1000, 7000) * 0.5

def hat(open_=False):
    tt = t(0.22 if open_ else 0.06)
    x = hp(rng.standard_normal(len(tt)), 7500) * np.exp(-tt * (14 if open_ else 70))
    return x * 0.28

def bass808(n0, n1, dur):
    tt = t(dur)
    f0, f1 = midi(n0), midi(n1)
    slide = np.clip(tt / 0.12, 0, 1)
    f = f0 + (f1 - f0) * slide if n1 != n0 else np.full(len(tt), f0)
    f = f * (1 + 0.9 * np.exp(-tt * 45))           # Attack-Punch
    ph = 2 * np.pi * np.cumsum(f) / SR
    env = np.minimum(1, tt * 200) * np.exp(-tt * 1.6)
    x = np.sin(ph) * env
    return np.tanh(x * 3.2) * 0.62                  # Saettigung = Phonk-Grit

def pad(notes, dur):
    tt = t(dur)
    x = np.zeros(len(tt))
    for n in notes:
        for det in (-0.12, 0.0, 0.11):
            f = midi(n + det)
            x += signal.sawtooth(2 * np.pi * f * tt)
    x = lp(x, 1400) / (len(notes) * 3)
    env = np.minimum(1, tt / 0.4) * np.minimum(1, (dur - tt) / 0.4)
    return x * env * 0.32

def riser(dur):
    tt = t(dur)
    n = rng.standard_normal(len(tt))
    out = np.zeros(len(tt)); seg = len(tt) // 24
    for k in range(24):
        f = 600 + 9000 * (k / 24) ** 2
        s = n[k * seg:(k + 1) * seg]
        out[k * seg:(k + 1) * seg] = bp(s, f * 0.7, min(f * 1.3, 20000))
    return out * (tt / dur) ** 2 * 0.35

def impact():
    tt = t(1.6)
    boom = np.sin(2 * np.pi * (35 + 60 * np.exp(-tt * 6)) * tt) * np.exp(-tt * 2.2)
    n = lp(rng.standard_normal(len(tt)), 2500) * np.exp(-tt * 4)
    return np.tanh((boom + n * 0.4) * 2) * 0.8

# ---------------- Komposition: F#-Moll (phrygisch angehaucht) ----------------
ROOT = 42  # F#2
# Cowbell-Melodie: 16tel-Raster ueber 2 Takte (None = Pause), Halbtonschritte relativ zu F#4 (66)
MEL = [0, None, 0, 3, None, 5, None, 3,  7, None, 5, None, 3, None, 1, None,
       0, None, 0, 3, None, 5, None, 7,  8, None, 7, 5, None, 3, 1, None]
BASS = [(0, 0, 3), (None, 0, 0), (0, -2, 1), (3, 3, 2), (1, 1, 2), (0, 0, 4), (-2, 0, 2), (-4, -4, 2)]  # (von, nach, Laenge in Achteln)

def bar_t(b): return b * BAR

def drums(b, full=True, fill=False):
    s = bar_t(b)
    for q in range(4):
        if q in (0,) or (full and q == 2 and b % 2 == 1):
            both(s + q * BEAT, kick(), 1.0)
        if q == 2: both(s + q * BEAT, snare(), 0.9); both(s + q * BEAT, clap(), 0.7)
    both(s + 1.5 * BEAT, kick(), 0.75)
    # Hats: 8tel, mit Triolen-Wirbel am Taktende
    for e in range(8):
        if fill and e >= 6: continue
        both(s + e * BEAT / 2, hat(e % 4 == 2), 1.0, pan=0.25 if e % 2 else -0.25)
    if fill or b % 2 == 1:
        for k in range(6):
            both(s + 3 * BEAT + k * BEAT / 6, hat(), 0.8, pan=0.3)

def melody(b0, bars, gain=1.0, octave=0):
    for b in range(bars):
        for i in range(16):
            n = MEL[((b0 + b) % 2) * 16 + i]
            if n is None: continue
            both(bar_t(b0 + b) + i * BEAT / 4, cowbell(midi(66 + n + octave)), gain, pan=-0.2 if i % 2 else 0.2)

def bassline(b0, bars):
    for b in range(bars):
        pos = 0
        for n0, n1, ln in BASS:
            if n0 is not None:
                both(bar_t(b0 + b) + pos * BEAT / 2, bass808(ROOT + n0, ROOT + n1, ln * BEAT / 2 + 0.05), 1.0)
            pos += ln
            if pos >= 8: break

# Intro (Takt 0-3): Pad + gefilterte Cowbell + Vinyl-Knistern, Riser in Takt 3
for b in range(0, 4):
    both(bar_t(b), pad([ROOT + 24, ROOT + 27, ROOT + 31], BAR + 0.3), 1.0)
melody(0, 4, gain=0.45)
for b in range(2, 4):
    for q in range(4): both(bar_t(b) + q * BEAT, hat(), 0.6)
both(bar_t(2), riser(BAR * 2), 1.0)
# Drop 1 (Takt 4-11)
both(bar_t(4), impact(), 0.9)
for b in range(4, 12):
    drums(b, full=True, fill=(b == 11))
melody(4, 8, gain=0.9)
bassline(4, 8)
# Break (Takt 12-13): nur Pad + Cowbell eine Oktave hoeher, Riser
for b in range(12, 14):
    both(bar_t(b), pad([ROOT + 24, ROOT + 28, ROOT + 31], BAR + 0.3), 1.2)
melody(12, 2, gain=0.5, octave=12)
both(bar_t(12) + BAR * 0.5, riser(BAR * 1.5), 1.2)
# Drop 2 (Takt 14-17) + Schluss-Impact
both(bar_t(14), impact(), 1.0)
for b in range(14, 18):
    drums(b, full=True, fill=(b == 17))
melody(14, 4, gain=1.0)
bassline(14, 4)
both(bar_t(18), impact(), 0.9)
both(bar_t(18), kick(), 1.0)

# Vinyl-Knistern ueber alles
crack = (rng.random(N) > 0.9993) * rng.standard_normal(N) * 0.25
L += lp(crack, 6000); R += lp(crack, 6000)

# Pumpen (Sidechain-Gefuehl) in den Drops
pump = np.ones(N)
for b in list(range(4, 12)) + list(range(14, 18)):
    for q in range(4):
        i = int((bar_t(b) + q * BEAT) * SR); ln = int(BEAT * SR)
        seg = 1 - 0.35 * np.exp(-np.arange(ln) / SR * 9)
        pump[i:i + ln] = np.minimum(pump[i:i + ln], seg[: len(pump[i:i + ln])])
L *= pump; R *= pump

st = np.stack([L, R], axis=1)
st = np.tanh(st * 1.15)
st /= np.max(np.abs(st)) / 0.89
fade = int(1.2 * SR)
st[-fade:] *= np.linspace(1, 0, fade)[:, None]
from scipy.io import wavfile
wavfile.write("trailer.wav", SR, (st * 32767).astype(np.int16))
print("Laenge", len(st) / SR, "s, Takt", BAR, "s")
