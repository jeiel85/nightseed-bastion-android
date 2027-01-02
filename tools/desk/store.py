# 스토어와 소개 페이지의 그림을 만든다. tools/desk/store.sh 가 부른다.
#   화면 시험(StoreShots)이 남긴 화면 위에 한 줄 글을 얹고, 대표 그림(takes/key)을 잘라 그래픽 이미지·미리보기 그림을 만든다.
import os
import numpy as np
from PIL import Image, ImageDraw, ImageFont
FONT = 'app/src/main/res/font/title.ttf'; INK = (5, 7, 12); BONE = (241, 234, 217); SHOTS = 'app/build/outputs/roborazzi/'; OUT = 'docs/store-assets/'
CAPTIONS = dict(
    ko=['벽을 그어 적을 떨어뜨립니다', '일곱째 밤에는 전령이 올라옵니다', '낮에는 벽의 빈자리에 짓습니다', '싸우는 동안 축복을 고릅니다', '황혼에 오늘 밤 올 적을 봅니다', '일곱 밤 동안 코어를 지킵니다'],
    en=['Slash them off the wall', 'On night seven the Herald climbs', 'Build by day where the wall is bare', 'Choose blessings as you fight', 'See at dusk who comes tonight', 'Hold the core for seven nights'])
SIZES = dict(phone=(1080, 1920, 62), tablet=(1600, 2560, 92))

def font(px): return ImageFont.truetype(FONT, px)
def fade(im, box, top, bottom):  # 잉크빛이 위에서 아래로 옅어진다
    x0, y0, x1, y1 = box; k = np.linspace(top, bottom, y1 - y0)[:, None, None]; a = np.asarray(im).astype(float); a[y0:y1, x0:x1] = a[y0:y1, x0:x1] * (1 - k) + np.array(INK) * k; return Image.fromarray(a.astype('uint8'))

def shots():
    for lang, words in CAPTIONS.items():
        for kind, (w, h, px) in SIZES.items():
            d = f'{OUT}screenshots/{lang}/'; os.makedirs(d, exist_ok=True)
            for n, text in enumerate(words, 1):
                shot = Image.open(f'{SHOTS}store_{lang}_{kind}_{n}.png').convert('RGB'); shot = shot.resize((w, round(shot.height * w / shot.width)), Image.LANCZOS); y = h - shot.height
                im = Image.new('RGB', (w, h), INK); im.paste(shot, (0, y)); im = fade(im, (0, y, w, y + px // 2), 1, 0); draw = ImageDraw.Draw(im); size = px
                while draw.textlength(text, font(size)) > w * .90: size -= 1
                draw.text((w / 2, y * .56), text, BONE, font(size), anchor='mm'); im.save(f'{d}{kind}-{n:02}.jpg', quality=92, subsampling=0, optimize=True)

def words(im, lines, x, y, px, gap=1.12):
    shade = Image.new('RGBA', im.size, (0, 0, 0, 0)); q = ImageDraw.Draw(shade)
    for i, (t, k) in enumerate(lines): q.text((x, y + sum(px * kk * gap for _, kk in lines[:i])), t, BONE + (255,), font(round(px * k)), anchor='la')
    im.paste(shade, (0, 0), shade); return im
def side(im, start, full, k=.90):  # 글이 놓일 오른쪽을 어둡게
    x = np.linspace(0, 1, im.width); a = np.clip((x - start) / (full - start), 0, 1); a = (a * a * (3 - 2 * a) * k)[None, :, None]; return Image.fromarray((np.asarray(im) * (1 - a) + np.array(INK) * a).astype('uint8'))

def key():
    full = Image.open('build/desk/takes/key-3200x1568.png').convert('RGB'); k = 3200 / 1440
    def cut(x0, y0, w, size): h = w * size[1] / size[0]; return full.crop([round(v * k) for v in (x0, y0, x0 + w, y0 + h)]).resize(size, Image.LANCZOS)
    for lang, name in (('ko', ('나이트시드', '배스천')), ('en', ('Nightseed', 'Bastion'))):
        words(side(cut(392, 92, 1046, (2048, 1000)), .50, .80), [(name[0], 1), (name[1], 1)], 1250 if lang == 'ko' else 1230, 300, 168 if lang == 'ko' else 164).resize((1024, 500), Image.LANCZOS).save(f'{OUT}feature-1024x500-{lang}.png', optimize=True)
    words(side(cut(392, 72, 1046, (2400, 1260)), .50, .80), [('Nightseed Bastion', 1), ('나이트시드 배스천', .78)], 1400, 520, 112).resize((1200, 630), Image.LANCZOS).save('docs/og-image.jpg', quality=90, subsampling=0, optimize=True)
    cut(300, 20, 1140, (2400, 1400)).save('docs/assets/img/key-wide.jpg', quality=86, optimize=True, progressive=True)
    Image.open('build/desk/takes/key-1088x1920.png').convert('RGB').save('docs/assets/img/key-tall.jpg', quality=86, optimize=True, progressive=True)

if __name__ == '__main__': key(); shots()
