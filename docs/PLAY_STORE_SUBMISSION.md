# Google Play 스토어 등록정보

Play 콘솔에 넣을 글과 그림입니다. **아래는 2.0.0에 맞춰 새로 쓴 것으로, 아직 콘솔에 넣지 않았습니다.** 콘솔에는 2026-12-28에 제출한 1.1 글과 그림이 있습니다. 2.0.0을 올릴 때 함께 바꿉니다.

## 1. 글

| 항목 | 한국어 (ko-KR) | 영어 (en-US, 기본 언어) |
|---|---|---|
| 앱 이름 | `나이트시드 배스천` | `Nightseed Bastion` |
| 간단한 설명(80자까지) | `낮에는 성벽에 짓고, 밤에는 벽을 오르는 적을 그어 떨어뜨립니다. 일곱 밤을 지키는 디펜스.` | `Build on the wall by day, slash the climbers off it by night. Hold seven nights.` |

### 자세한 설명 (ko-KR)

```text
밤마다 적이 성벽을 타고 올라옵니다. 벽을 손가락으로 그으면 그 길의 적이 베여 떨어지고, 떨어지면서 아래에 매달린 적까지 쓸어 갑니다. 일곱 밤 동안 성벽 위의 코어를 지키는 디펜스 게임입니다.

■ 그어 베는 밤
높이 오른 적일수록 떨어질 때 더 많이 쓸어 갑니다. 일찍 벨지, 끌어들였다가 한꺼번에 떨어뜨릴지 정합니다. 연격이 이어지면 달이 가려지고, 다 가려지면 월식이 벽 전체를 벱니다.

■ 벽에 짓는 낮
아홉 자리에 감시탑, 잿불 화로, 가시 장벽, 묘지 올가미, 월광 우물, 종의 성소를 짓습니다. 화로의 빛 안에 있는 적은 더 크게 베이고 더 쉽게 떨어집니다. 가시 장벽은 적을 한곳에 모읍니다.

■ 황혼의 계약
오늘 밤 어떤 적이 어느 길로 얼마나 오는지 먼저 봅니다. 계약을 맺으면 힘을 얻는 대신 판이 끝날 때까지 대가가 따릅니다.

■ 축복 17가지
싸우는 동안 축복을 셋 중 하나씩 고릅니다. 같은 축복은 겹치고, 정해진 두 축복이 모이면 혜성우, 개기월식, 산사태로 바뀝니다.

■ 벽을 오르는 적
랜턴 이터는 화로의 불을 끄고, 헥스 아처는 벽에 매달려 저주를 쏩니다. 날아오는 저주를 베면 되돌아갑니다. 일곱째 밤의 나이트시드 전령은 두 팔을 잇달아 베어야 떨어집니다.

■ 다음 판에 남는 것
씨앗재로 제련소에서 강화를 삽니다. 이길 때마다 다음 월상이 열리고, 월상 10까지 이어집니다.

■ 광고와 구매
무료 게임입니다. 광고는 추가 보상을 직접 고를 때만 나옵니다. 진 밤을 다시 치르거나, 그 판의 씨앗재를 한 번 더 받거나, 새벽 보상을 다시 뽑을 수 있습니다. '광고 제거'를 한 번 구매하면 광고 없이 같은 보상을 받습니다. 이 보상은 구매 여부와 관계없이 하루 10번까지입니다.

로그인 없이 할 수 있습니다. 한국어와 영어를 지원합니다.
```

### 자세한 설명 (en-US)

```text
They climb your wall every night. Draw a line across it and everything in its path is cut loose, and whatever falls takes down the ones hanging below. Hold the core on top of the wall for seven nights.

■ SLASH BY NIGHT
The higher a foe has climbed, the more it sweeps away when it falls. Cut early, or let them come and drop them all at once. A long streak darkens the moon, and a full eclipse strikes the whole wall.

■ BUILD BY DAY
Nine places on the wall hold Watchtowers, Ember Braziers, Thorn Walls, Grave Snares, Moonwells and Bell Shrines. Foes in the light of a brazier are cut deeper and fall more easily. Thorn walls gather them in one spot.

■ BARGAIN AT DUSK
See who is coming tonight, how many, and which way. A pact makes you stronger and asks for something in return until the run is over.

■ 17 BLESSINGS
As you fight, you choose one of three. The same blessing stacks, and certain pairs turn into Comet Rain, Total Eclipse or Landslide.

■ WHAT CLIMBS THE WALL
Lantern Eaters put out your braziers. Hex Archers hang from the stone and shoot curses; cut a curse in flight and it goes back. The Nightseed Herald of the seventh night falls only when both its arms are cut, one soon after the other.

■ WHAT YOU KEEP
Spend Seed Ash in the Forge on lasting upgrades. Every win opens the next moon tier, up to tier 10.

■ ADS AND PURCHASES
Free to play. An ad plays only when you choose one for an extra: fight a lost night again, collect the run's Seed Ash once more, or redraw a dawn reward. Buy "Remove ads" once to get the same extras without ads. Extras are limited to 10 a day with or without the purchase.

No login needed. Available in English and Korean.
```

## 2. 그림

`bash tools/desk/store.sh`가 앱의 진짜 장면과 화면으로 모두 다시 만듭니다.

| 자리 | 파일 |
|---|---|
| 앱 아이콘 512×512 | `docs/store-assets/icon-512.png` (두 언어 같음) |
| 그래픽 이미지 1024×500 | `docs/store-assets/feature-1024x500-ko.png`, `…-en.png` |
| 휴대전화 1080×1920 | `docs/store-assets/screenshots/ko/phone-01.jpg`~`06`, `en/phone-01.jpg`~`06` |
| 7인치·10인치 태블릿 1600×2560 | `docs/store-assets/screenshots/ko/tablet-01.jpg`~`06`, `en/tablet-01.jpg`~`06` |

순서: 밤, 전령, 낮, 축복, 황혼, 첫 화면.

## 3. 콘솔 답변에서 확인할 것

- **콘텐츠 등급**: 2.0.0에도 피나 잔혹한 묘사는 없습니다. 사람이 아닌 마른 몸의 적을 베어 벽에서 떨어뜨립니다. 지금 받은 등급의 답변(폭력, 디지털 구매)과 달라지지 않는지 올리기 전에 읽어 봅니다.
- **데이터 보안, 광고 ID, 광고 포함**: 1.1과 같습니다. 권한도, 쓰는 SDK도 늘지 않았습니다([MONETIZATION.md](MONETIZATION.md) 4번).
- **기기 호환**: OpenGL ES 3.0이 없는 기기는 2.0.0부터 Play에서 보이지 않습니다.
