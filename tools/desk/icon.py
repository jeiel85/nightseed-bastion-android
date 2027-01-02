# 앱 아이콘과 스토어 아이콘을 만든다: desk.sh run icon 이 찍은 수호자(검은 바탕의 제 색, 밝은 바탕의 그림자)를 월식에 가려진 달 앞에 세운다.
# 쓰는 법: python tools/desk/icon.py           → res/ 의 런처 아이콘과 docs/icon-512.png
import sys
import numpy as np
from PIL import Image, ImageDraw, ImageFilter
N = 1024; rng = np.random.default_rng(7); yy, xx = np.mgrid[0:N, 0:N] / N

def noise(cells, seed):
    g = np.random.default_rng(seed).random((cells + 1, cells + 1)).astype('float32')
    return np.asarray(Image.fromarray(g).resize((N, N), Image.BICUBIC)).astype(float)
def octaves(first, seed, n=5): return sum(noise(first * 2 ** i, seed + i) * .5 ** i for i in range(n)) / sum(.5 ** i for i in range(n))
def smooth(a, b, v): t = np.clip((v - a) / (b - a), 0, 1); return t * t * (3 - 2 * t)
def mix(a, b, k): return a + (b - a) * np.asarray(k)[..., None]
def rgb(*c): return np.array(c, float) / 255

def night(cx=.50, cy=.425, r=.335):
    d = np.hypot(xx - cx, yy - cy); cloud = octaves(4, 30)
    sky = mix(np.broadcast_to(rgb(9, 11, 24), (N, N, 3)), rgb(30, 20, 44), smooth(.25, .85, cloud) * .8)
    sky = mix(sky, rgb(120, 16, 38), np.exp(-np.maximum(0, d - r) * 7.5) * .75)
    sky = mix(sky, rgb(5, 6, 14), smooth(.62, 1.15, yy) * .8)
    # 달: 어두운 바다 무늬, 가장자리로 갈수록 어두워지는 붉은 그림자, 왼쪽 위에 남은 흰 테두리
    seas = smooth(.42, .62, octaves(5, 50)); grain = octaves(24, 70, 4); z = np.sqrt(np.clip(1 - (d / r) ** 2, 0, 1))
    red = mix(np.broadcast_to(rgb(226, 44, 62), (N, N, 3)), rgb(146, 20, 42), seas * .75) * (.74 + .42 * z)[..., None] * (.86 + .28 * grain)[..., None]
    bone = mix(np.broadcast_to(rgb(255, 250, 238), (N, N, 3)), rgb(206, 204, 206), seas * .6)
    dark = np.hypot(xx - cx - .060, yy - cy - .050); lit = smooth(r * .985, r * 1.07, dark)
    moon = mix(red, bone, lit); edge = smooth(r + .0018, r - .0018, d)
    out = mix(sky, moon, edge); rim = np.exp(-((d - r) / .03) ** 2) * smooth(-.1, .9, (-(xx - cx) - (yy - cy)) / r) * (1 - edge)
    return mix(out, rgb(255, 226, 214), np.clip(rim * .9, 0, 1))

def warden():
    a, b = (np.asarray(Image.open(f'build/desk/icon-{q}.png').convert('RGB')).astype(float) / 255 for q in 'ab')
    alpha = np.clip((1 - (b / np.median(b[:30].reshape(-1, 3), 0)).min(2) - .05) / .85, 0, 1); glow = np.clip(a.max(2) * 1.1 - .04, 0, 1) * (1 - alpha)
    return a, alpha, glow

def curve(p0, c, p1, n=90): t = np.linspace(0, 1, n)[:, None]; p0, c, p1 = map(np.array, (p0, c, p1)); return (1 - t) ** 2 * p0 + 2 * t * (1 - t) * c + t * t * p1

# 낫날은 작은 그림에서 가장 먼저 보이는 선이라, 몸과 따로 매끈하게 그린다. 안쪽이 날이고 바깥이 등이다.
ROOT, TIP = (.158, .452), (.640, .045)
def blade():
    inner = curve((ROOT[0], ROOT[1] - .018), (.560, .420), TIP); outer = curve((ROOT[0], ROOT[1] + .020), (.700, .520), TIP); S = 4; im = Image.new('L', (N * S // 2, N * S // 2), 0); k = N * S // 2
    ImageDraw.Draw(im).polygon([tuple(p * k) for p in np.vstack([inner, outer[::-1]])], fill=255); alpha = np.asarray(im.resize((N, N), Image.LANCZOS)).astype(float) / 255
    pts = curve((ROOT[0], ROOT[1] - .018), (.560, .420), TIP, 260); near = np.full((N, N), 9.); ys, xs = np.where(alpha > 0); q = np.stack([xs, ys], 1) / N
    near[ys, xs] = np.min(np.hypot(q[:, None, 0] - pts[None, :, 0], q[:, None, 1] - pts[None, :, 1]), 1)
    back = curve((ROOT[0], ROOT[1] + .020), (.700, .520), TIP, 260); far = np.full((N, N), 9.); far[ys, xs] = np.min(np.hypot(q[:, None, 0] - back[None, :, 0], q[:, None, 1] - back[None, :, 1]), 1)
    t = near / np.maximum(near + far, 1e-4); colour = mix(np.broadcast_to(rgb(255, 255, 255), (N, N, 3)), rgb(126, 158, 206), smooth(.30, .95, t)); colour = mix(colour, rgb(232, 240, 255), smooth(.90, 1., t) * .8); colour *= (.93 + .10 * octaves(40, 90, 3))[..., None]
    glow = sum(np.asarray(Image.fromarray((alpha * 255).astype('uint8')).filter(ImageFilter.GaussianBlur(b))).astype(float) / 255 * k for b, k in ((9, .55), (30, .5)))
    return np.clip(colour, 0, 1), alpha, glow

def picture():
    back = night(); a, alpha, glow = warden()
    gone = smooth(.170, .182, xx) * smooth(.60, .575, yy); alpha = alpha * (1 - gone); glow = glow * (1 - smooth(.14, .19, xx) * smooth(.60, .55, yy))
    face = np.hypot((xx - .569) / .062, (yy - .778) / .094); a = a * (1 - smooth(1.16, .80, face) * .97)[..., None]
    shade = np.asarray(Image.fromarray((alpha * 255).astype('uint8')).filter(ImageFilter.GaussianBlur(26))).astype(float) / 255
    out = back * (1 - shade * .45)[..., None]; out = out * (1 - alpha)[..., None] + np.clip(a * 1.12 + .012, 0, 1) * alpha[..., None]; out += a * glow[..., None]
    steel, edge, shine = blade(); out = out + rgb(150, 190, 255) * (shine * (1 - edge) * .55)[..., None]; out = out * (1 - edge)[..., None] + steel * edge[..., None]; alpha = np.maximum(alpha, edge)
    out = mix(out, rgb(6, 7, 15), smooth(.88, 1.04, yy) * .85); return Image.fromarray((np.clip(out, 0, 1) * 255).astype('uint8')), alpha

def main():
    art, alpha = picture(); art.save('build/desk/icon.png')
    if '--look' in sys.argv: return
    res = 'app/src/main/res/'
    art.resize((512, 512), Image.LANCZOS).save('docs/icon-512.png', optimize=True)
    # 적응형: 108dp 가운데 72dp 만 보인다. 그림의 바깥은 하늘로 이어 붙인다.
    wide = Image.fromarray((np.clip(night(.5, .5 + (.425 - .5) * 72 / 108 * 1.02, .335 * 72 / 108 * 1.02), 0, 1) * 255).astype('uint8')); k = int(N * 72 / 108 * 1.02); o = (N - k) // 2
    small = art.resize((k, k), Image.LANCZOS); m = Image.new('L', (k, k), 0); ImageDraw.Draw(m).rectangle((k * .07, k * .07, k * .93, k * 1.0), fill=255); m = m.filter(ImageFilter.GaussianBlur(k * .03)); wide.paste(small, (o, o), m)
    low = np.asarray(wide).astype(float); low = mix(low, rgb(6, 7, 15) * 255, smooth(.80, .86, yy)); wide = Image.fromarray(low.astype('uint8'))
    wide.resize((432, 432), Image.LANCZOS).save(res + 'drawable-nodpi/ic_launcher_art.webp', quality=92, method=6)
    # 한 가지 색: 수호자와 낫, 그 뒤의 가는 달 테두리
    d = np.hypot(xx - .5, yy - .425); ring = smooth(.012, .007, np.abs(d - .335)) * (1 - np.asarray(Image.fromarray((alpha * 255).astype('uint8')).filter(ImageFilter.MaxFilter(25))).astype(float) / 255); body = np.maximum(alpha * smooth(.97, .90, yy), ring)
    mono = Image.new('L', (N, N), 0); k = int(N * 66 / 108); mono.paste(Image.fromarray((body * 255).astype('uint8')).resize((k, k), Image.LANCZOS), ((N - k) // 2, (N - k) // 2)); flat = Image.new('RGBA', (N, N), (255, 255, 255, 0)); flat.putalpha(mono)
    flat.resize((432, 432), Image.LANCZOS).save(res + 'drawable-nodpi/ic_launcher_mono.webp', lossless=True, method=6)
    for name, px in dict(mdpi=48, hdpi=72, xhdpi=96, xxhdpi=144, xxxhdpi=192).items():
        for kind in ('', '_round'):
            big = px * 8; pic = art.resize((big, big), Image.LANCZOS).convert('RGBA'); m = Image.new('L', (big, big), 0); q = ImageDraw.Draw(m); i = big * .03
            q.ellipse((i, i, big - i, big - i), fill=255) if kind else q.rounded_rectangle((i, i, big - i, big - i), big * .2, fill=255); pic.putalpha(m)
            pic.resize((px, px), Image.LANCZOS).save(f'{res}mipmap-{name}/ic_launcher{kind}.webp', quality=92, method=6)
main()
