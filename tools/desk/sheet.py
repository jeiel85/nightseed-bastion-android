# 화면 시험이 남긴 그림을 한 장에 나란히 놓는다: python tools/desk/sheet.py <나갈 파일> <높이> <이름…>
import sys, os
from PIL import Image
d = 'app/build/outputs/roborazzi/'; h = int(sys.argv[2]); ims = [Image.open(d + n + '.png').convert('RGB') for n in sys.argv[3:] if os.path.exists(d + n + '.png')]
ims = [i.resize((int(i.width * h / i.height), h), Image.LANCZOS) for i in ims]; o = Image.new('RGB', (sum(i.width + 6 for i in ims), h)); x = 0
for i in ims: o.paste(i, (x, 0)); x += i.width + 6
o.save(sys.argv[1], quality=90)
