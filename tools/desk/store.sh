#!/bin/bash
# 스토어 등록정보와 소개 페이지의 그림을 모두 다시 만든다: 성벽을 그리고(desk) → 진짜 화면을 얹고(StoreShots) → 글을 넣는다(store.py).
#   bash tools/desk/store.sh [시험을 돌릴 명령]      기본은 ./gradlew. 나온 그림은 docs/store-assets 와 docs/assets/img 에 둔다.
set -e
cd "$(dirname "$0")/../.."; G=${*:-./gradlew}; T=title,build,dusk,night,bless,herald
bash tools/desk/desk.sh build
bash tools/desk/desk.sh run takes 1080x1640 $T and takes 1600x2200 $T and takes 3200x1568 key and takes 1080x1920 key
$G -Proborazzi.test.record=true :app:testDebugUnitTest --tests '*StoreShots*'
PYTHONUTF8=1 python tools/desk/store.py
