# 나이트시드 배스천 · Nightseed Bastion

![붉은 달 아래 성벽을 오르는 전령을 베는 장면](docs/assets/img/key-wide.jpg)

밤마다 벽을 타고 오르는 적을 그어 떨어뜨리는 성벽 디펜스입니다. 낮에 벽에 짓고, 황혼에 계약하고, 일곱 밤을 버팁니다.

*They climb your wall every night. Slash them off it. Build by day, bargain at dusk, hold for seven nights.*

[소개 페이지](https://jeiel85.github.io/nightseed-bastion-android/) · [Google Play](https://play.google.com/store/apps/details?id=com.jeiel85.nightseedbastion)(비공개 테스트 중) · [개인정보처리방침](docs/privacy.html) · [바뀐 점](CHANGELOG.md)

| 밤 | 전령 | 낮 | 축복 | 황혼 |
| --- | --- | --- | --- | --- |
| <img src="docs/store-assets/screenshots/ko/phone-01.jpg" width="150" alt="적을 베는 밤"> | <img src="docs/store-assets/screenshots/ko/phone-02.jpg" width="150" alt="벽을 오르는 전령"> | <img src="docs/store-assets/screenshots/ko/phone-03.jpg" width="150" alt="낮에 짓는 화면"> | <img src="docs/store-assets/screenshots/ko/phone-04.jpg" width="150" alt="축복을 고르는 화면"> | <img src="docs/store-assets/screenshots/ko/phone-05.jpg" width="150" alt="황혼의 계약"> |

## 어떤 게임인가

- **밤**: 벽을 그으면 그 길의 적이 베입니다. 베인 적은 그은 쪽으로 떨어지면서 아래에 매달린 적을 쓸어 갑니다. 높이 오른 적일수록 많이 쓸어 가므로, 일찍 벨지 끌어들였다가 한꺼번에 떨어뜨릴지가 승부입니다. 연격이 이어지면 달이 가려지고, 다 가려지면 월식이 벽 전체를 벱니다.
- **낮**: 아홉 자리에 여섯 가지를 짓습니다. 화로의 빛 안에서는 더 크게 베이고, 가시 장벽은 적을 한곳에 모으고, 감시탑은 스스로 쏩니다.
- **황혼**: 오늘 밤 어떤 적이 어느 길로 얼마나 오는지 보고, 판이 끝날 때까지 이어지는 계약을 맺을지 정합니다.
- **새벽**: 보상을 하나 고릅니다. 일곱째 밤의 나이트시드 전령을 떨어뜨리면 이기고, 이길 때마다 다음 월상(0~10)이 열립니다.

짓기만 해서는 이기지 못하고, 베기만 해서는 거의 이기지 못합니다. 봇으로 잰 결과는 [docs/BALANCE.md](docs/BALANCE.md)에 있습니다.

광고는 추가 보상을 직접 고를 때만 나오고, 한 번 구매해 없앨 수 있습니다([docs/MONETIZATION.md](docs/MONETIZATION.md)).

## 구조

안드로이드 네이티브 앱입니다. Kotlin과 Jetpack Compose로 만들고, 3D 장면은 OpenGL ES 3.0으로 직접 그립니다(게임 엔진을 쓰지 않음). 안드로이드 7.0(API 24) 이상에서 돌아갑니다.

```text
app/src/main/java/com/jeiel85/nightseedbastion/
├── siege/    밤의 규칙. 안드로이드를 모르는 순수 Kotlin, 1초 60번, 같은 씨앗이면 같은 밤
├── game/     판의 흐름(낮→황혼→밤→새벽), 축복, 저장
├── data/     건물·적·계약의 수치, Room 표
├── world/    장면. 몸, 벽, 빛, 안개, 카메라. Gl 인터페이스에만 그린다
├── view/     장면을 기기의 GL 화면에 올리고, 기기 속도에 맞춰 세밀함을 고른다
├── ui/       장면 위에 얹는 Compose 화면, 소리, 문구
└── shop/     보상형 광고와 광고 제거 구매
```

규칙(`siege`·`game`·`data`)은 그리는 쪽(`world`·`view`·`ui`)을 모릅니다. `siege`는 일어난 일(`Happening`)을 남기고, 그리는 쪽이 그것을 읽어 장면과 소리로 옮깁니다. 그래서 밤 하나를 화면 없이 봇으로 돌리거나, 기기 없이 PC에서 그려 볼 수 있습니다.

| 도구 | 하는 일 |
| --- | --- |
| `tools/world/` | Blender로 몸·건물·벽을 깎고 빛을 구워 `app/src/main/assets/world`에 넣는다 |
| `tools/desk/desk.sh` | 앱의 장면 코드를 PC의 그래픽 칩으로 그린다. 봇 표(`bots`)와 아이콘도 여기서 만든다 |
| `tools/desk/store.sh` | 스토어와 소개 페이지의 그림을 모두 다시 만든다 |
| `tools/audio/bastion_audio.py` | 효과음과 음악을 계산으로 만든다. 가져온 음원은 없다 |
| `tools/saves/` | 1.1.1의 저장 코드로 시험용 저장 파일을 만든다 |

`project.godot`, `scenes/`, `scripts/*/`, `data/*.json`, `docs/00`~`docs/19`는 처음에 Godot로 만들려던 때의 계획입니다. 지금 앱은 이것을 쓰지 않습니다.

## 빌드

JDK 21과 안드로이드 SDK가 필요합니다.

```bash
base64 -d debug.keystore.base64 > debug.keystore   # 처음 한 번. 누구나 쓰는 디버그 키
./gradlew :app:installDebug                        # 연결된 기기에 설치
./gradlew :app:testDebugUnitTest                   # 규칙·저장·화면 시험과 봇
```

화면을 그림으로 보려면 `-Proborazzi.test.record=true`를 붙입니다. `app/build/outputs/roborazzi/`에 남습니다.

PR마다 CI가 시험을 돌리고, 릴리스 빌드를 안드로이드 8·13·16 가상 기기에서 1.1.1 위에 덮어 설치해 저장된 판을 이어 한 밤을 시작해 봅니다([.github/workflows/ci.yml](.github/workflows/ci.yml)).

### 릴리스

서명은 환경 변수 `NSB_UPLOAD_STORE_FILE`·`NSB_UPLOAD_STORE_PASSWORD`·`NSB_UPLOAD_KEY_ALIAS`·`NSB_UPLOAD_KEY_PASSWORD`가 있으면 그것을, 없으면 루트의 `keystore.properties`(커밋하지 않음)를 씁니다. 둘 다 없으면 디버그 키로 서명합니다.

새 버전은 태그 `v<x.y.z>`를 밀면 [play-release.yml](.github/workflows/play-release.yml)이 시험 → AAB 빌드 → 업로드 키 확인 → Play 비공개 테스트(alpha) 업로드까지 합니다. **승인 단계가 없으므로 태그를 미는 순간 나갑니다**(2026-11-28 사용자 결정). 프로덕션에는 올리지 않습니다.

1. `app/build.gradle.kts`의 `versionCode`를 올리고 `versionName`을 태그와 같게 맞춥니다.
2. `docs/release-notes/NightseedBastion-v<버전>-vc<versionCode>-release-notes.txt`에 `<ko-KR>`·`<en-US>` 블록(각 500자 이하)을 씁니다.
3. main에 합친 뒤 태그를 밉니다.

- Actions의 *Play release*를 손으로 돌릴 수도 있습니다. `dry_run`을 켜면 올리지 않고 빌드와 서명만 확인합니다.
- 태그를 밀었다면 같은 버전을 손으로 다시 올리지 않습니다. 같은 `versionCode`는 Play가 거부합니다.
- GitHub 릴리스에는 APK를 붙이지 않습니다.
- `tools/play-publish.ps1`은 전역 스킬 `play-publish`의 복사본입니다(리눅스용 keytool 경로만 다름). 고칠 때는 원본과 함께 맞춥니다.
- 스토어 글은 [docs/PLAY_STORE_SUBMISSION.md](docs/PLAY_STORE_SUBMISSION.md), 그림은 `docs/store-assets/`에 있습니다.

## 문서

[결정 기록](docs/20_DECISION_LOG.md) · [할 일](docs/13_BACKLOG.md) · [저장 형식](docs/11_DATA_SCHEMA.md) · [균형](docs/BALANCE.md) · [수익화](docs/MONETIZATION.md) · [다른 게임을 베끼지 않기](docs/18_IP_AND_CLONE_GUARDRAILS.md) · [작업 이력](HISTORY.md)

## 라이선스

모든 권리 보유(All rights reserved). 저장소는 개발 과정을 보여 주려고 공개한 것이며 오픈소스가 아닙니다. 자세한 내용은 [LICENSE](LICENSE)에 있습니다. © 2026 EL Studio (jeiel85).

글꼴 송명과 프리텐다드는 SIL Open Font License 1.1을 따릅니다(`app/src/main/assets/licenses/`).
