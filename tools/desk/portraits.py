# 목록에 쓰는 작은 그림을 잘라 낸다: desk.sh run portrait <이름,…> 이 찍은 두 장(검은 바탕의 제 색, 회색 바탕의 그림자)에서
# 투명한 그림 하나를 만들어 res/drawable-nodpi 에 둔다.
import numpy as np
from PIL import Image
FOES = dict(HUSK=.52, RUNNER=.60, EATER=.56, BRUTE=.66, ARCHER=.56, HERALD=.60)   # 위에서부터 이만큼만: 작은 그림에서는 얼굴이 보여야 한다
WORKS = dict(BASTION_CORE='core', MOONWELL='well', WATCHTOWER='tower', EMBER_BRAZIER='brazier', THORN_WALL='thorn', GRAVE_SNARE='snare', BELL_SHRINE='bell')
for name in [*FOES, *WORKS]:
    a, b = (np.asarray(Image.open(f'build/desk/portrait-{name}-{q}.png').convert('RGB')).astype(float) / 255 for q in 'ab')
    back = np.median(b[:40].reshape(-1, 3), 0); alpha = np.clip(1 - (b / back).min(2), 0, 1); alpha = np.clip((alpha - .06) / .88, 0, 1)
    glow = a.max(2) * .9; alpha = np.maximum(alpha, np.clip(glow - .05, 0, 1)); colour = np.clip(a / np.maximum(alpha, .02)[..., None], 0, 1)
    solid = alpha > .35; ys, xs = np.where(solid); y0, y1, x0, x1 = ys.min(), ys.max(), xs.min(), xs.max()
    if name in FOES:
        y1 = y0 + int((y1 - y0) * FOES[name]); xs = np.where(solid[y0:y1].any(0))[0]; x0, x1 = xs.min(), xs.max()
    side = max(y1 - y0, x1 - x0) * 1.06; cx, cy = (x0 + x1) / 2, (y0 + y1) / 2
    im = Image.fromarray((np.dstack([colour, alpha]) * 255).astype('uint8'), 'RGBA').crop([int(v) for v in (cx - side / 2, cy - side / 2, cx + side / 2, cy + side / 2)])
    im = im.resize((216, 216), Image.LANCZOS)
    if name in FOES:   # 잘린 아래는 어둠으로 사라진다
        k = np.asarray(im).astype(float); k[..., 3] *= np.clip((216 - np.arange(216)) / 60, 0, 1)[:, None]; im = Image.fromarray(k.astype('uint8'), 'RGBA')
    im.save('app/src/main/res/drawable-nodpi/' + (f'foe_{name.lower()}' if name in FOES else f'work_{WORKS[name]}') + '.webp', quality=88, method=6)
