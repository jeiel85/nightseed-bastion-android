"""성벽의 소리와 음악을 만든다. 녹음이나 표본 없이 모두 셈으로 낸 소리다.
쓰는 법: python tools/audio/bastion_audio.py <res/raw 폴더> [이름,…]      이름이 없으면 모두. 음악은 wall, night, herald.
음악 셋은 끝과 처음이 이어지도록 고리 위에서 셈한다(잔향도 고리를 돈다)."""
import os, subprocess, sys, wave
import numpy as np
SR = 44100; rng = np.random.default_rng(11); TAU = 2 * np.pi

# ---- 재료 --------------------------------------------------------------------------------------------------------
def n_(d): return int(d * SR)
def t_(d): return np.arange(n_(d)) / SR
def hiss(d): return rng.normal(size=n_(d))
def band(x, lo, hi, soft=.35):
    m = len(x); X = np.fft.rfft(x, axis=0); f = np.fft.rfftfreq(m, 1 / SR) + 1e-6; g = 1 / (1 + (lo / f) ** (2 / soft)) / (1 + (f / hi) ** (2 / soft)); return np.fft.irfft((X.T * g).T, m, axis=0)
def env(d, a, r=None, p=1.):
    t = t_(d); r = d if r is None else r; return np.minimum(1, t / max(a, 1e-4)) * np.exp(-np.maximum(0, t - a) / r * 3.2 * p)
def glide(f0, f1, d, k=1.): u = np.linspace(0, 1, n_(d)) ** k; return f0 * (f1 / f0) ** u
def osc(f, ph=0.): return np.sin(TAU * np.cumsum(np.broadcast_to(f, np.shape(f))) / SR + ph)
def mix(d, *parts):
    """(소리, 시작, 크기) 들을 한 줄에 얹는다."""
    out = np.zeros(n_(d))
    for x, at, g in parts: i = n_(at); m = min(len(x), len(out) - i); out[i:i + m] += x[:m] * g
    return out
def modal(d, parts, hit=.0008):
    """두드리면 저마다의 높이로 울리다 사라지는 것: 돌, 나무, 뼈, 유리, 종."""
    t = t_(d); x = sum(a * np.exp(-t / q) * np.sin(TAU * f * t + rng.uniform(0, .6)) for f, q, a in parts); return x * np.minimum(1, t / hit)
def rush(d, f0, f1, width=.55, k=1., bell=(.35, 2.)):
    """바람을 가르는 소리: 띠가 f0에서 f1로 옮겨 가는 잡음."""
    x = hiss(d); u = np.linspace(0, 1, len(x)); out = np.zeros(len(x)); c = np.geomspace(120, 13000, 30); at = np.log(f0) + (np.log(f1) - np.log(f0)) * u ** k
    for f in c: out += band(x, f * .84, f * 1.19, .2) * np.exp(-((np.log(f) - at) / width) ** 2)
    p, s = bell; e = np.where(u < p, (u / p) ** 1.6, np.exp(-(u - p) / (1 - p) * 2.4 * s) * (1 - u) ** .4); return out * e
def grains(d, rate, make, dens=None):
    out = np.zeros(n_(d)); k = int(rate * d)
    for _ in range(k):
        at = rng.uniform(0, 1) if dens is None else dens(rng.uniform(0, 1)); x = make(); i = int(at * len(out)); m = min(len(x), len(out) - i); out[i:i + m] += x[:m]
    return out
def pluck(f, d, bright=.5, damp=.996):
    """뜯는 줄(카플러스-스트롱)."""
    p = SR / f; m = int(p); buf = band(rng.uniform(-1, 1, max(m, 8)), 20, 1200 + 9000 * bright); out = np.zeros(n_(d)); k = len(out); y = np.zeros(k + m + 2); y[:m] = buf; fr = p - m
    for i in range(m, k, m - 2):
        j = min(k, i + m - 2); a = y[i - m:j - m]; b = y[i - m - 1:j - m - 1] if i > m else np.concatenate([[y[m - 1]], a[:-1]]); w = .5 + .22 * fr; y[i:j] = (a * (1 - w * .5) + b * w * .5) * damp
    return y[:k] * np.minimum(1, t_(d) / .002)[:k]
def bell(f, d, k=1.): return modal(d, [(f * r, d * q, a) for r, q, a in ((.5, .42, .55), (1, .30, 1), (1.003, .30, .5), (1.19, .22, .7), (1.5, .16, .35), (2, .15, .75), (2.006, .13, .3), (2.51, .09, .32), (2.67, .08, .25), (3.01, .06, .3), (4.1, .045, .40 * k), (5.4, .03, .34 * k), (6.8, .022, .28 * k), (8.9, .012, .22 * k))], .002)
def glass(f, d, k=1.): return modal(d, [(f, d * .30, 1), (f * 2.76, d * .16, .45 * k), (f * 5.4, d * .07, .22 * k), (f * 1.004, d * .30, .5)])
def bone(f, k=1.): return modal(.16, [(f, .030, 1), (f * 1.58, .022, .8), (f * 2.74, .013, .55 * k), (f * 4.1, .007, .4 * k), (f * .41, .034, .6)], .0003) + mix(.16, (band(hiss(.02), 1500, 7000) * env(.02, .0005, .008), 0, .5 * k))
def thump(f0, f1, d, k=.5):
    """몸통이 울리는 낮은 타격. 작은 스피커에서도 들리도록 위의 배음을 함께 낸다."""
    f = glide(f0, f1, d, k); return osc(f) * env(d, .002, d * .8) + osc(f * 2.02) * env(d, .002, d * .5) * .42 + osc(f * 3.4) * env(d, .001, d * .28) * .38 + band(hiss(d), 180, 900) * env(d, .001, d * .12) * .5
def room(x, d=1.1, wet=.3, lo=180, hi=5200):
    """돌벽 사이의 잔향."""
    m = n_(d); t = np.arange(m) / SR; ir = band(rng.normal(size=m), lo, hi) * np.exp(-t * 6.2 / d); ir += band(rng.normal(size=m), lo, 1300) * np.exp(-t * 4.2 / d) * .7
    for a in (.011, .019, .027, .041, .058): ir[n_(a)] += rng.choice([-1, 1]) * .9 * np.sqrt((ir ** 2).sum()) * .2
    ir /= np.sqrt((ir ** 2).sum()); k = len(x) + m; y = np.fft.irfft(np.fft.rfft(x, k) * np.fft.rfft(ir, k), k); y[:len(x)] = y[:len(x)] * wet + x; y[len(x):] *= wet; return y
def warm(x, k=1.6): x = x / max(1e-9, np.abs(x).max()); return np.tanh(x * k) / np.tanh(k)

# ---- 목소리들 ----------------------------------------------------------------------------------------------------
_tables = {}
def saw(f, ph):
    """접히지 않는 톱니. 높이에 맞는 표를 만들어 두고 읽는다."""
    h = int(min(90, 15000 // max(np.max(f), 30))); h = max(3, h - h % 3)
    if h not in _tables: x = np.arange(4097) / 4096; _tables[h] = sum(np.sin(TAU * k * x) / k * np.cos(np.pi * k / 2 / (h + 1)) ** 2 for k in range(1, h + 1)) * .6
    p = (np.cumsum(f) / SR + ph) % 1 * 4096; i = p.astype(int); u = p - i; q = _tables[h]; return q[i] * (1 - u) + q[i + 1] * u
def drift(m, d=5): k = max(3, int(m / SR * 2.2) + 2); return np.interp(np.linspace(0, k - 1, m), np.arange(k), rng.normal(size=k)) * d
def cents(f, c): return f * 2 ** (np.asarray(c) / 1200)
def voices(f, d, n=5, spread=9, vib=10, rate=5.2, rise=.25):
    """여럿이 함께 내는 한 음. 왼쪽과 오른쪽이 조금씩 다르다."""
    m = n_(d); t = np.arange(m) / SR; out = np.zeros((m, 2)); up = np.minimum(1, t / rise)
    for i in range(n): c = (i - (n - 1) / 2) * spread + drift(m, 3) + vib * up * np.sin(TAU * (rate + rng.uniform(-.5, .5)) * t + rng.uniform(0, 6)); x = saw(cents(f, c), rng.uniform()); p = .5 + (i - (n - 1) / 2) / n * .9; out[:, 0] += x * np.sqrt(1 - p); out[:, 1] += x * np.sqrt(p)
    return out / np.sqrt(n)
def shape(x, a, r, hold=1.): m = len(x); t = np.arange(m) / SR; e = np.minimum(1, t / a) ** 1.3 * np.minimum(1, np.maximum(0, (m / SR - t) / r)) ** 1.2 * (hold + (1 - hold) * np.exp(-t / .35)); return (x.T * e).T
def strings(f, d, a=.28, r=.5, dark=2600): x = band(voices(f, d + r, 6, 8, 9), f * .6, dark, .6); return shape(x, a, r)
def marcato(f, d, k=1.): x = voices(f, d + .10, 4, 7, 0); y = band(x, f * .6, 1900 + 2100 * k, .6); e = np.exp(-np.arange(len(x)) / SR / (d * .55)); b = band(rng.normal(size=(len(x), 2)), 1500, 5200) * np.exp(-np.arange(len(x)) / SR / .022)[:, None] * .10; return shape((y.T * (.25 + .75 * e)).T + b, .008, .09)
def horn(f, d, a=.16, r=.4, k=1.):
    m = n_(d + r); t = np.arange(m) / SR; out = np.zeros((m, 2)); e = np.minimum(1, t / a) ** 1.5 * np.minimum(1, np.maximum(0, (m / SR - t) / r)); e = e * (.86 + .14 * np.minimum(1, t / (a * 3)))
    for s in (-1, 0, 1):
        ph = TAU * np.cumsum(cents(f, s * 5 + drift(m, 3) + 5 * np.minimum(1, t / .6) * np.sin(TAU * 4.9 * t + s) - 35 * np.exp(-t / .03))) / SR
        x = sum(np.sin(ph * h) * e ** (1 + .34 * (h - 1) / k) / h ** .75 * np.exp(-((h * f - 480) / 1500) ** 2 * .5) for h in range(1, 15) if h * f < 7000); out[:, 0] += x * (1 - .25 * s); out[:, 1] += x * (1 + .25 * s)
    return out * .42
FORMS = dict(ah=((650, 90, 1), (1080, 110, .62), (2650, 170, .26), (3400, 220, .14)), oh=((430, 80, 1), (780, 90, .55), (2500, 170, .12), (3300, 220, .07)), oo=((320, 70, 1), (640, 80, .30), (2300, 170, .05)))
def choir(f, d, vowel='ah', a=.45, r=.8):
    x = voices(f, d + r, 7, 11, 16, 5.0, .6) + rng.normal(size=(n_(d + r), 2)) * .05; X = np.fft.rfft(x, axis=0); q = np.fft.rfftfreq(len(x), 1 / SR); g = sum(k / (1 + ((q - c) / w) ** 2) for c, w, k in FORMS[vowel]) + .02 * (q < 5000); return shape(np.fft.irfft((X.T * g).T, len(x), axis=0), a, r) * 1.5
def flute(f, d, a=.07, r=.16):
    m = n_(d + r); t = np.arange(m) / SR; c = drift(m, 3) + 13 * np.clip((t - .25) / .4, 0, 1) * np.sin(TAU * 4.7 * t) - 30 * np.exp(-t / .035); ph = TAU * np.cumsum(cents(f, c)) / SR; x = np.sin(ph) + .34 * np.sin(2 * ph) + .17 * np.sin(3 * ph) + .05 * np.sin(4 * ph) + band(rng.normal(size=m), f * .9, f * 3.2) * .17; x = shape(x, a, r); return np.stack([x * .8, x], 1) * .5
def drum(f, d=.9, k=1., skin=.5): t = t_(d); x = sum(a * np.sin(TAU * np.cumsum(f * r * (1 + .55 * np.exp(-t / .018))) / SR) * np.exp(-t / (q * d)) for r, q, a in ((1, .26, 1), (1.59, .15, .42), (2.14, .11, .3), (2.65, .08, .2), (3.16, .06, .12))); x = x + band(hiss(d), 900, 5500) * np.exp(-t / .012) * skin + band(hiss(d), 90, 420) * np.exp(-t / .06) * .9; x = np.tanh(x * 1.3 * k); return np.stack([x, x], 1)
def frame(d=.35): t = t_(d); x = band(hiss(d), 320, 2600) * np.exp(-t / .045) * 1.5 + np.sin(TAU * 168 * t * (1 + .2 * np.exp(-t / .01))) * np.exp(-t / .07) * .5; return np.stack([x * .8, x * .6], 1)
def chain(d=.25): x = sum(modal(d, [(rng.uniform(3200, 8200), .03, 1)]) * (i < 9) for i in range(9)) * .2; x = np.roll(x, 0) + grains(d, 60, lambda: modal(.05, [(rng.uniform(3500, 9000), .014, .25)])); return np.stack([x * .5, x], 1)

# ---- 효과음 ------------------------------------------------------------------------------------------------------
def slash(size):
    d = (.34, .42, .62)[size]; air = rush(d, 900, 5200 - 900 * size, .6, .7, (.30, 1.5)); edge = rush(d, 3800, 9500, .32, .6, (.26, 2.2)); ring = mix(d + .5, *[(glass(f, .6, .5), .06 + i * .012, g) for i, (f, g) in enumerate(((2093, 1), (3136, .7), (4699, .35)))])
    parts = [(warm(air, 1.2), 0, .85), (warm(edge, 1.2), 0, .34), (ring, 0, (.05, .08, .13)[size])]
    if size: wet = band(hiss(.16), 260, 1900) * env(.16, .004, .09); parts += [(warm(wet, 1.3), .085, .42), (thump(190 - 40 * size, 62, .22 + .12 * size), .08, (.0, .42, .85)[size]), (warm(grains(.16, 260, lambda: bone(rng.uniform(900, 2400)) * .3), 1.), .09, .30)]
    return room(mix(d + .5, *parts), .9, .16)
def sfx():
    wood = lambda f, k=1.: modal(.3, [(f, .055, 1), (f * 2.32, .028, .55 * k), (f * 3.9, .014, .4 * k), (f * .52, .07, .5)], .0004) + mix(.3, (band(hiss(.03), 800, 5000) * env(.03, .0005, .012), 0, .5 * k))
    stone = lambda f: modal(.22, [(f, .026, 1), (f * 1.47, .02, .8), (f * 2.3, .012, .5), (f * 3.7, .006, .3)], .0003) + mix(.22, (band(hiss(.07), 500, 4200) * env(.07, .0008, .03), 0, .7))
    dirt = lambda d, lo=180, hi=2600: band(hiss(d), lo, hi) * env(d, .004, d * .7)
    yield 'slash1', slash(0), .62; yield 'slash2', slash(1), .78; yield 'slash3', slash(2), .92
    yield 'hit', room(mix(.24, (bone(620), 0, .8), (dirt(.12, 300, 2200), .002, .5), (thump(170, 80, .12), 0, .5)), .5, .12), .7
    rip = grains(.22, 700, lambda: band(hiss(.006), 900, 6000) * env(.006, .0004, .003), lambda u: u ** .6); yield 'tear', room(mix(.34, (warm(rip, 1.6), 0, .8), (osc(glide(420, 190, .2) * (1 + .05 * osc(np.full(n_(.2), 47.)))) * env(.2, .01, .12), .01, .18), (bone(480, .6), .15, .5)), .6, .18), .8
    yield 'knock', room(mix(.22, (bone(760), 0, 1), (bone(1120, .7), .007, .45), (thump(210, 110, .10), 0, .6)), .55, .16), .85
    yield 'fall', room(mix(.5, (thump(120, 48, .26), 0, .9), (dirt(.24), .004, .6), (bone(430, .5), .012, .35), (grains(.3, 50, lambda: stone(rng.uniform(900, 2600)) * .2), .05, .5)), .7, .18), .8
    yield 'fall_heavy', room(warm(mix(1.3, (thump(95, 30, .7), 0, 1.2), (dirt(.5, 90, 1600), .003, .9), (grains(.9, 46, lambda: stone(rng.uniform(420, 1900)) * rng.uniform(.1, .4), lambda u: u ** 1.8), .05, .8), (bone(300, .5), .01, .5)), 1.9), 1.2, .25), .95
    yield 'ash', room(mix(.75, (rush(.6, 2400, 700, .7, .8, (.10, 1.3)), 0, .7), (grains(.5, 90, lambda: glass(rng.uniform(3000, 7600), .12, .4) * .07, lambda u: u ** 1.4), .03, .5)), .9, .3), .55
    growl = band(saw(glide(96, 41, 1.5) * (1 + .04 * osc(np.full(n_(1.5), 23.))), 0) * (1 + .6 * osc(np.full(n_(1.5), 31.))), 60, 1300) * env(1.5, .05, 1.1); yield 'great_death', room(warm(mix(2.3, (growl, 0, 1.1), (thump(90, 26, 1.), .04, 1.2), (rush(1.5, 3200, 380, .8, .7, (.12, 1.1)), .05, .8), (grains(1.4, 60, lambda: stone(rng.uniform(300, 1500)) * .2, lambda u: u ** 1.5), .1, .8), (bell(73.4, 2., .3), .1, .35)), 1.8), 1.9, .35), .95
    yield 'burst', room(warm(mix(.7, (dirt(.35, 200, 5200), 0, .9), (thump(160, 45, .3), 0, .8), (grains(.3, 110, lambda: glass(rng.uniform(1900, 5200), .2) * .12, lambda u: u ** 2), 0, .8)), 1.6), .9, .25), .8
    chord = sum(choir(f, 2., 'ah', .05, 1.3).mean(1) * g for f, g in ((146.8, 1), (220, .8), (293.7, .7), (349.2, .5), (73.4, .8))); swell = rush(.42, 300, 5200, .8, 1.4, (.97, 2)); yield 'eclipse', room(warm(mix(4., (warm(swell, 1.), 0, .5), (bell(146.8, 3.4, 1.2), .40, 1.), (bell(73.4, 3.4, .6), .40, .5), (thump(85, 30, 1.1), .40, .8), (chord / np.abs(chord).max(), .40, .8), (dirt(.7, 300, 5200), .40, .6), (glass(2349, 1.6, .6), .42, .14)), 1.7), 2.4, .4), .98
    gl = mix(1.5, *[(glass(f, .8, .6), i * .042, .30 - i * .008) for i, f in enumerate((2349, 2093, 1760, 1568, 1397, 1175, 1047, 880, 784, 698, 587, 523, 440, 392, 349))]); yield 'sweep', room(mix(1.9, (gl, 0, .8), (warm(rush(1.1, 6800, 260, .75, .9, (.18, .9)), 1.2), 0, .7), (thump(110, 34, .8), .30, .8)), 1.7, .38), .9
    yield 'mark', room(mix(1.1, (glass(587.3, .9), 0, .5), (glass(880, .9), .09, .55), (bell(146.8, 1., .6), 0, .45), (rush(.5, 700, 4800, .5, 1., (.7, 2)), 0, .25)), 1.3, .33), .75
    yield 'bolt', room(mix(.4, (wood(520), 0, .7), (pluck(147, .3, .8, .97), .003, .7), (rush(.25, 2600, 6200, .5, .6, (.16, 1.6)), .01, .4)), .6, .14), .7
    yield 'zap', room(mix(.35, (osc(glide(3400, 900, .16)) * env(.16, .001, .07), 0, .35), (glass(2637, .3), .01, .4), (band(hiss(.1), 3000, 9000) * env(.1, .001, .04), 0, .35)), .6, .2), .5
    yield 'hex', room(mix(1., (osc(glide(233, 311, .8)) * env(.8, .3, .6), 0, .35), (osc(glide(247, 330, .8)) * env(.8, .3, .6), 0, .35), (rush(.8, 600, 2400, .4, 1., (.6, 1.4)), 0, .7)), 1.2, .35), .6
    yield 'hex_cut', room(mix(1., (grains(.35, 150, lambda: glass(rng.uniform(1700, 6400), .25) * .16, lambda u: u ** 2), 0, 1), (rush(.4, 1200, 6500, .5, .6, (.2, 1.5)), 0, .5), (glass(1174.7, .9), .02, .4), (glass(1760, .9), .05, .35)), 1.2, .3), .85
    yield 'wood', room(mix(.3, (wood(310), 0, .9), (wood(440, .6), .012, .5)), .5, .14), .7
    yield 'collapse', room(warm(mix(1.7, (grains(1.1, 30, lambda: wood(rng.uniform(150, 620)) * rng.uniform(.3, .9), lambda u: u ** 1.5), 0, .9), (dirt(1.1, 70, 1500), .03, .6), (thump(80, 32, .7), .05, 1.)), 1.7), 1.2, .25), .95
    yield 'snare', room(mix(.9, (rush(.22, 1100, 4800, .5, .7, (.4, 2)), 0, .7), (pluck(82, .6, .9, .985), .12, .9), (grains(.4, 46, lambda: bone(rng.uniform(600, 1700)) * .5, lambda u: u ** 1.4), .13, .7), (thump(150, 52, .3), .13, .8)), .9, .2), .9
    yield 'bell', room(mix(6., (bell(146.8, 6., 1.3), 0, 1), (bell(73.4, 6., .4), 0, .35), (dirt(.05, 900, 5200), 0, .35), (bell(146.8, 4., 1.2), 1.35, .45)), 2.6, .4), .95
    beat = mix(.9, (thump(78, 36, .34), 0, 1.), (thump(66, 32, .36), .19, .75)); yield 'core', room(warm(mix(1.3, (beat, 0, 1.2), (grains(.25, 60, lambda: glass(rng.uniform(1300, 3600), .3) * .18, lambda u: u ** 2), .0, .7), (dirt(.3, 120, 1300), 0, .5)), 1.8), 1.2, .25), .95
    lan = sum(strings(f, 2.1, .5, .8).mean(1) for f in (146.8, 220, 293.7, 329.6, 440)); yield 'lantern', room(mix(3.6, (lan / np.abs(lan).max(), 0, .7), (bell(293.7, 2.6), .12, .4), (rush(1.1, 300, 3600, .9, 1., (.55, 1.2)), 0, .35), (thump(70, 36, .8), .1, .7)), 2.2, .4), .92
    yield 'empty', room(mix(.14, (wood(240, .3), 0, .6), (stone(520), .0, .3)), .3, .08), .4
    low = sum(horn(f, 2.4, .5, .9, 1.5).mean(1) * g for f, g in ((36.7, 1), (73.4, 1), (77.8, .7), (110, .5), (116.5, .4))); yield 'herald', room(warm(mix(4.2, (low / np.abs(low).max(), .15, 1.1), (growl, .2, .6), (thump(62, 25, 1.4), .15, 1.1), (grains(2., 20, lambda: stone(rng.uniform(260, 900)) * .3), .3, .5)), 2.), 2.8, .42), .97
    cha = sum(horn(f, 1.1, .1, .6, 1.6).mean(1) * g for f, g in ((73.4, 1), (110, .7), (146.8, .6), (155.6, .3))); yield 'champion', room(warm(mix(2.2, (cha / np.abs(cha).max(), .05, 1), (thump(90, 36, .6), 0, 1.), (thump(90, 36, .6), .26, .7)), 1.7), 1.9, .36), .9
    yield 'blessing', room(mix(2., *[(glass(f, 1.2, .5), i * .075, .5) for i, f in enumerate((293.7, 440, 587.3, 659.3, 880, 1174.7))], *[(pluck(f, 1.2, .5), i * .075, .35) for i, f in enumerate((146.8, 220, 293.7, 329.6, 440, 587.3))]), 2., .4), .8
    yield 'choose', room(mix(1.4, (glass(587.3, 1.), 0, .5), (glass(880, 1.1), .08, .6), (pluck(293.7, 1.1, .6), 0, .5), (thump(110, 55, .3), 0, .5), (rush(.5, 900, 4200, .6, 1., (.4, 1.4)), 0, .2)), 1.6, .34), .8
    yield 'build', room(mix(.9, (stone(260), 0, .8), (thump(120, 52, .25), 0, .9), (wood(380), .15, .6), (stone(900), .152, .25), (wood(420), .30, .7), (stone(980), .302, .3), (dirt(.4, 200, 2400), .02, .3)), .8, .2), .85
    yield 'tap', room(mix(.1, (stone(1150), 0, .7), (wood(620, .4), 0, .3)), .25, .08), .4
    yield 'dusk', room(mix(3.6, (bell(146.8, 3.4, .9), .05, .7), (warm(rush(2.4, 260, 620, .7, 1., (.5, .8)), 1.), 0, .45), (bell(220, 2.6, .8), .75, .32)), 2.6, .42), .8
    dw = sum(strings(f, 2.6, .9, 1.1).mean(1) for f in (146.8, 220, 293.7, 370, 440, 587.3)); yield 'dawn', room(mix(4.4, (dw / np.abs(dw).max(), 0, .8), (bell(293.7, 2.6, .5), .5, .28), (glass(1174.7, 1.4, .4), .9, .14), (glass(1480, 1.4, .4), 1.1, .12)), 2.4, .4), .85
    def lay(all_):
        all_ = list(all_); out = np.zeros(max(map(len, all_)))
        for q in all_: out[:len(q)] += q
        return out
    def chords(seq, d):
        out = np.zeros(n_(d))
        for at, notes, l in seq: x = lay(q for f in notes for q in (horn(f, l, .10, .7, 1.2).mean(1) * .8, choir(f, l, 'ah', .2, .8).mean(1) * .5, strings(f, l, .12, .7).mean(1) * .5)); i = n_(at); m = min(len(x), len(out) - i); out[i:i + m] += x[:m]
        return out
    v = chords([(0, (146.8, 220, 293.7, 349.2), .62), (.66, (116.5, 233.1, 293.7, 349.2), .62), (1.32, (130.8, 261.6, 329.6, 392), .62), (1.98, (146.8, 220, 293.7, 370, 440, 587.3), 2.6)], 6.); yield 'victory', room(warm(mix(6., (v / np.abs(v).max(), 0, 1), (thump(80, 38, .6), 0, .6), (thump(80, 38, .6), .66, .6), (thump(80, 38, .6), 1.32, .6), (thump(80, 32, 1.), 1.98, 1.), (bell(293.7, 3.6), 1.98, .4), (bell(146.8, 3.8, .5), 1.98, .4)), 1.4), 2.8, .38), .95
    l = chords([(0, (146.8, 174.6, 220, 293.7), 1.1), (1.15, (138.6, 164.8, 220, 277.2), 1.1), (2.3, (73.4, 110, 146.8, 174.6), 2.2)], 5.6); yield 'defeat', room(warm(mix(5.8, (band(l / np.abs(l).max(), 30, 1500), 0, 1), (beat, .1, .9), (beat, 1.35, .7), (beat, 3.0, .45), (rush(2.4, 1800, 200, .8, .8, (.1, .8)), .1, .35)), 1.4), 2.8, .42), .9

# ---- 음악 --------------------------------------------------------------------------------------------------------
NOTE = {k: i for i, k in enumerate('C Db D Eb E F Gb G Ab A Bb B'.split())}
def hz(s): o = int(s[-1]); return 440 * 2 ** ((NOTE[s[:-1]] + (o + 1) * 12 - 69) / 12)
class Loop:
    """한 바퀴가 딱 떨어지는 고리. 끝을 넘긴 소리와 잔향은 처음으로 돌아온다."""
    def __init__(s, bpm, bars, beats=4): s.b = 60 / bpm; s.n = int(round(bars * beats * s.b * SR)); s.tracks = {}
    def put(s, track, x, beat, g=1.):
        out = s.tracks.setdefault(track, np.zeros((s.n, 2))); i = (int(round(beat * s.b * SR)) + np.arange(len(x))) % s.n; np.add.at(out, i, (x if x.ndim == 2 else np.stack([x, x], 1)) * g)
    def finish(s, levels, d=2.8, lo=170, hi=5200, drive=1.25, push=.74):
        m = n_(d); t = np.arange(m) / SR; dry = np.zeros((s.n, 2)); send = np.zeros((s.n, 2))
        for k, x in s.tracks.items(): r = np.sqrt((x ** 2).mean()) + 1e-9; peak = np.abs(x).max(); g, w = levels[k]; x = x / (r * .6 + peak * .12) * g; dry += x * (1 - w * .45); send += x * w
        for c in range(2):
            ir = np.zeros(s.n); q = band(rng.normal(size=m), lo, hi) * np.exp(-t * 6.4 / d) + band(rng.normal(size=m), lo, 1200) * np.exp(-t * 4.0 / d) * .8; ir[n_(.018):n_(.018) + m] = q[:s.n - n_(.018)]; ir /= np.sqrt((ir ** 2).sum()); send[:, c] = np.fft.irfft(np.fft.rfft(send[:, c]) * np.fft.rfft(ir), s.n)
        x = dry + send * 1.1; x = band(x, 28, 15500, .25); f = np.fft.rfftfreq(s.n, 1 / SR) + 1e-6; x = np.fft.irfft((np.fft.rfft(x, axis=0).T * (1 + 1.5 / (1 + (2300 / f) ** 2))).T, s.n, axis=0)
        x /= np.abs(x).max() * push; return np.tanh(x * drive) / np.tanh(drive / push)
def wall():
    """낮과 첫 화면: 뜯는 줄 하나가 벽 위에 앉아 있고, 현과 사람 목소리가 뒤에서 숨을 쉰다."""
    s = Loop(66, 16); ch = [('D2', 'A3 D4 F4'), ('Bb1', 'Bb3 D4 F4'), ('F2', 'A3 C4 F4'), ('C2', 'G3 C4 E4'), ('D2', 'A3 D4 F4'), ('G2', 'Bb3 D4 G4'), ('Bb1', 'Bb3 D4 F4'), ('A1', 'A3 D4 E4')]
    arp = {0: 'D3 A3 D4 F4 A4 F4 D4 A3', 1: 'Bb2 F3 Bb3 D4 F4 D4 Bb3 F3', 2: 'F2 C3 A3 C4 F4 C4 A3 C3', 3: 'C3 G3 C4 E4 G4 E4 C4 G3', 4: 'D3 A3 D4 F4 A4 F4 D4 A3', 5: 'G2 D3 Bb3 D4 G4 D4 Bb3 D3', 6: 'Bb2 F3 Bb3 D4 F4 D4 Bb3 F3', 7: 'A2 E3 A3 D4 E4 Db4 A3 E3'}
    for i, (b, up) in enumerate(ch):
        at = i * 8
        for f in up.split(): s.put('pad', strings(hz(f), 8 * s.b, 1.4, 1.6, 1900), at, .8)
        s.put('low', strings(hz(b), 8 * s.b, .9, 1.4, 700), at); s.put('low', strings(hz(b) * 2, 8 * s.b, .9, 1.4, 900), at, .5)
        if i >= 4: [s.put('voice', choir(hz(f), 7.4 * s.b, 'oo', 1.4, 1.8), at, .8) for f in up.split()[1:]]
        for bar in range(2):
            for k, f in enumerate(arp[i].split()):
                if bar == 1 and k in (1, 5) and i % 2: continue
                s.put('lute', pluck(hz(f), 2.6, .42 + .12 * (k == 0), .9965), at + bar * 4 + k * .5 + rng.uniform(-.012, .012), .9 if k == 0 else rng.uniform(.5, .72))
    tune = [(16, 'A4', 2), (18, 'C5', 1), (19, 'D5', 1), (20, 'E5', 3), (23, 'D5', 1), (24, 'C5', 2), (26, 'G4', 1), (27, 'A4', 1), (28, 'G4', 4), (32, 'F5', 2), (34, 'E5', 1), (35, 'D5', 1), (36, 'A4', 3), (39, 'C5', 1), (40, 'D5', 2), (42, 'Bb4', 1), (43, 'A4', 1), (44, 'G4', 3), (47, 'A4', 1), (48, 'Bb4', 2), (50, 'D5', 1), (51, 'F5', 1), (52, 'E5', 2), (54, 'D5', 2), (56, 'D5', 2), (58, 'Db5', 2), (60, 'E5', 3.6)]
    for at, f, l in tune: s.put('tune', flute(hz(f), l * s.b * .96), at)
    for at, f in ((0, 'D4'), (16, 'F4'), (32, 'D4'), (48, 'Bb3')): s.put('bell', bell(hz(f), 5., .3), at)
    for at in (0, 32): s.put('drum', drum(52, 1.4, .8, .1), at, 1.); s.put('drum', drum(52, 1.4, .6, .1), at + 30, .5)
    return s.finish(dict(pad=(.20, .5), low=(.24, .3), voice=(.15, .7), lute=(.44, .35), tune=(.26, .6), bell=(.10, .8), drum=(.15, .5)), 3.2, drive=.8, push=1.)
def night():
    """밤: 낮은 현이 달리고 북이 벽을 두드린다. 여덟 마디마다 한 겹씩 쌓인다."""
    s = Loop(116, 24); roots = ['D2', 'D2', 'Bb1', 'C2', 'D2', 'D2', 'G2', 'A1'] * 3; cell = [0, 0, 12, 0, 0, 7, 0, 3, 0, 0, 12, 0, 10, 7, 3, 2]
    for bar in range(24):
        at = bar * 4; r = hz(roots[bar]); sec = bar // 8; major = roots[bar] in ('Bb1', 'C2'); dom = roots[bar] == 'A1'
        for k, c in enumerate(cell):
            if sec == 0 and bar < 4 and k % 2: continue
            if c == 3: c = 4 if major or dom else 3
            if c == 10 and dom: c = 10
            s.put('run', marcato(r * 2 ** (c / 12) * (2 if sec < 2 else 2), .20, .35 + .25 * sec + (.35 if k % 4 == 0 else 0)), at + k * .25, 1. if k % 4 == 0 else .62 if k % 2 == 0 else .46)
        s.put('low', strings(r, 4 * s.b * .98, .05, .25, 700), at)
        for b, g in ((0, 1), (1.5, .6), (2.5, .75), (3.5, .35)):
            if sec or b in (0, 2.5): s.put('drum', drum(58, 1., 1., .35), at + b, g)
        if bar % 4 == 3: [s.put('drum', drum(74 + 6 * k, .6, .9, .5), at + 2 + k * .25, .35 + .08 * k) for k in range(8)]
        if sec: [s.put('hat', frame(), at + k * .5 + .25 * (k % 2 == 1) * 0, .9 if k in (2, 6) else .35) for k in range(8)]
        if sec == 2: [s.put('chain', chain(), at + k, .6) for k in range(4)]
    for at, f, l in [(32, 'D3', 3), (35, 'F3', 1), (36, 'E3', 2), (38, 'D3', 2), (40, 'Bb2', 3), (43, 'D3', 1), (44, 'C3', 4), (48, 'D3', 3), (51, 'A3', 1), (52, 'G3', 2), (54, 'F3', 2), (56, 'G3', 2), (58, 'Bb3', 2), (60, 'A3', 4), (64, 'D4', 3), (67, 'C4', 1), (68, 'A3', 4), (72, 'Bb3', 2), (74, 'F3', 2), (76, 'G3', 2), (78, 'C4', 2), (80, 'D4', 3), (83, 'E4', 1), (84, 'F4', 4), (88, 'G4', 2), (90, 'D4', 2), (92, 'E4', 2), (94, 'Db4', 2)]:
        s.put('horn', horn(hz(f), l * s.b * .94, .07, .25, 1.35), at); s.put('horn', horn(hz(f) / 2, l * s.b * .94, .07, .25, 1.2), at, .6 if at >= 64 else .35)
    tri = {'D2': 'D4 F4 A4', 'Bb1': 'D4 F4 Bb4', 'C2': 'C4 E4 G4', 'G2': 'D4 G4 Bb4', 'A1': 'Db4 E4 A4'}
    for bar in range(8, 24):
        if bar < 16: [s.put('pad', strings(hz(f), 4 * s.b, .5, .5, 2600), bar * 4, .8) for f in tri[roots[bar]].split()]
        else: [s.put('voice', choir(hz(f), 4 * s.b * .96, 'ah', .14, .4), bar * 4) for f in tri[roots[bar]].split()]; [s.put('pad', strings(hz(f) * 2, 4 * s.b, .2, .4, 4200), bar * 4, .5) for f in tri[roots[bar]].split()]
    for at in (0, 32, 64): s.put('bell', bell(hz('D3'), 5., .6), at)
    return s.finish(dict(run=(.38, .22), low=(.24, .15), drum=(.50, .25), hat=(.10, .35), chain=(.05, .4), horn=(.33, .5), pad=(.14, .5), voice=(.25, .6), bell=(.10, .7)), 2.2)
def herald():
    """전령: 셋, 셋, 둘로 절뚝이는 걸음. 반음이 부딪치고 목소리가 위에서 누른다."""
    s = Loop(132, 24); roots = (['D2'] * 4 + ['Eb2'] * 2 + ['D2'] * 2) * 2 + ['Bb1', 'Bb1', 'C2', 'C2', 'Eb2', 'Eb2', 'D2', 'D2']; step = [(0, 1), (.5, .5), (1., .55), (1.5, 1), (2., .5), (2.5, .55), (3., 1), (3.5, .7)]
    for bar, root in enumerate(roots):
        at = bar * 4; r = hz(root); sec = bar // 8
        for k, (b, g) in enumerate(step):
            c = (0, 12, 1 if root == 'D2' else 4, 0, 12, 7, 0, 10)[k]; s.put('run', marcato(r * 2 * 2 ** (c / 12), .26, .75 + .2 * (g == 1)), at + b, g); s.put('run', marcato(r * 2 * 2 ** (c / 12), .16, .5), at + b + .25, g * .45)
            if g == 1: s.put('stab', horn(r * 2, .30, .02, .16, 1.9), at + b, .8); s.put('stab', horn(r * 3, .30, .02, .16, 1.7), at + b, .4); s.put('drum', drum(50, 1.1, 1.25, .5), at + b, 1.)
            elif sec: s.put('drum', drum(82, .5, .9, .6), at + b, .34)
        s.put('low', strings(r, 4 * s.b, .04, .2, 800), at); [s.put('hat', frame(), at + b, g) for b, g in ((.75, .4), (1.5, .9), (2.25, .4), (3., .9), (3.75, .5))]; [s.put('chain', chain(), at + b, .7) for b in (0, 1.5, 3.)]
    for at, f, l, v in [(0, 'D4 Eb4 A4', 7.5, 'oh'), (8, 'D4 F4 A4', 7.5, 'oh'), (16, 'Eb4 G4 Bb4', 7.5, 'ah'), (24, 'D4 Gb4 A4', 7.5, 'ah'), (32, 'D4 A4 D5', 7.5, 'ah'), (40, 'D4 F4 C5', 7.5, 'ah'), (48, 'Eb4 Bb4 Eb5', 7.5, 'ah'), (56, 'D4 A4 Gb5', 7.5, 'ah'), (64, 'D4 F4 Bb4', 7.5, 'ah'), (72, 'E4 G4 C5', 7.5, 'ah'), (80, 'Eb4 G4 Bb4', 7.5, 'ah'), (88, 'D4 Gb4 A4', 7.2, 'ah')]:
        for x in f.split(): s.put('voice', choir(hz(x), l * s.b, v, .25, .5), at); s.put('pad', strings(hz(x), l * s.b, .3, .5, 3600), at, .7)
    for at, f, l in [(32, 'A3', 3), (35, 'Bb3', 1), (36, 'A3', 2), (38, 'Gb3', 2), (40, 'D3', 6), (48, 'Bb3', 3), (51, 'A3', 1), (52, 'G3', 2), (54, 'Bb3', 2), (56, 'A3', 6), (64, 'D4', 3), (67, 'C4', 1), (68, 'Bb3', 4), (72, 'C4', 3), (75, 'D4', 1), (76, 'E4', 4), (80, 'Eb4', 3), (83, 'D4', 1), (84, 'Bb3', 4), (88, 'A3', 4), (92, 'Gb3', 4)]: s.put('horn', horn(hz(f), l * s.b * .95, .06, .22, 1.7), at); s.put('horn', horn(hz(f) / 2, l * s.b * .95, .06, .22, 1.5), at, .7)
    for at in (0, 32, 64): s.put('bell', bell(hz('D3'), 5., .8), at); s.put('bell', bell(hz('Eb3'), 4., .6), at + 16, .6)
    return s.finish(dict(run=(.34, .2), stab=(.28, .35), low=(.24, .15), drum=(.52, .25), hat=(.10, .3), chain=(.05, .4), voice=(.28, .6), pad=(.13, .5), horn=(.33, .5), bell=(.12, .7)), 2.4, drive=1.4)

def save(name, x, out, peak, q):
    x = np.asarray(x); x = x if x.ndim == 2 else x[:, None]; x = x / np.abs(x).max() * peak
    if x.shape[1] == 1:   # 들리지 않는 꼬리는 자르고 끝을 재운다
        k = np.where(np.abs(x[:, 0]) > peak * .004)[0][-1]; x = x[:k + 1]; m = min(len(x), n_(.02)); x[-m:, 0] *= np.linspace(1, 0, m)
    w = os.path.join(out, name + '.wav')
    with wave.open(w, 'wb') as h: h.setnchannels(x.shape[1]); h.setsampwidth(2); h.setframerate(SR); h.writeframes((x * 32767).astype('<i2').tobytes())
    subprocess.run(['ffmpeg', '-y', '-loglevel', 'error', '-i', w, '-c:a', 'libvorbis', '-q:a', str(q), w[:-3] + 'ogg'], check=True); os.remove(w)
    X = np.abs(np.fft.rfft(x.mean(1))) ** 2; f = np.fft.rfftfreq(len(x), 1 / SR); p = [X[(f >= a) & (f < b)].sum() / X.sum() * 100 for a, b in ((0, 120), (120, 500), (500, 2000), (2000, 6000), (6000, 22050))]
    print(f'{name:16s} {len(x) / SR:5.2f}s {os.path.getsize(w[:-3] + "ogg") // 1024:4d}KB rms {20 * np.log10(np.sqrt((x ** 2).mean())):6.1f}dB  ' + ' '.join(f'{v:4.0f}' for v in p), flush=True)
if __name__ == '__main__':
    o = sys.argv[1]; only = sys.argv[2].split(',') if len(sys.argv) > 2 else None
    for n, f in (('wall', wall), ('night', night), ('herald', herald)):
        if only is None or n in only: save('mus_' + n, f(), o, .89, 3)
    if only is None or set(only) - {'wall', 'night', 'herald'}:
        for n, x, p in sfx():
            if only is None or n in only or 'sfx' in only: save('sfx_' + n, x, o, p, 4)
