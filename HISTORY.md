# HISTORY.md

## 2027-01-02 (v2.0.0 릴리스)

- 작업: PR 18을 main에 합치고 v2.0.0 (vc15)을 Play 비공개 테스트와 GitHub에 냄. 정식 출시는 하지 않음
- 스토어: 영어·한국어 글, 그래픽, 휴대전화·태블릿 스크린샷과 앱 아이콘을 2.0.0 것으로 바꿔 새 버전과 한 묶음으로 검토에 제출함
- 검증:
  - CI: main(`fac7979`)의 다섯 작업 통과, `Play release` 실행 53273367861 통과
  - Play: 비공개 테스트 트랙에서 15 (2.0.0)을 직접 조회함. Google 검토 결과는 아직 나오지 않음
  - 생략한 검증: 실기기, 실제 구매와 광고 (아래 재제작 기록과 같음)

## 2027-01-02 (2.0.0 재제작)

- 작업: 게임을 3D 성벽 디펜스로 처음부터 새로 만듦. 버전은 2.0.0 (vc15)으로 올렸고, 태그·Play 업로드는 하지 않음
- 순서: 규칙과 봇으로 재미부터 재고(`docs/BALANCE.md`) → 밤 전투 한 장면을 대표 화면으로 만들고 → 나머지 화면, 소리, 아이콘, 스토어 그림을 맞춤
- 변경 파일:
  - `siege/`(신규): 밤의 규칙. `game/Run.kt`, `game/Saves.kt`(신규): 판의 흐름과 저장. `GameViewModel.kt`는 이 둘을 잇는 일만 함
  - `world/`, `view/`(신규): OpenGL ES 3.0 장면과 기기 화면. `tools/world`(Blender로 몸과 벽 굽기), `tools/desk`(PC에서 그리기)
  - `ui/`: 화면 전부 다시 작성. `ui/battle`, `GameArt.kt`, 옛 그림 `nb_*.webp` 삭제. `tools/audio/bastion_audio.py`로 소리를 새로 합성
  - 시험: `SiegeTest`, `BalanceTest`, `RunTest`, `GameFlowTest`, `SavesTest`(1.1.1의 실제 저장 코드로 만든 파일), `ScreensTest`. 옛 화면과 옛 전투를 시험하던 파일은 그 코드와 함께 지움
  - `.github/workflows/ci.yml`, `scripts/ci/`: 릴리스 빌드를 가상 기기에서 1.1.1 위에 덮어 설치해 켜 보는 점검
  - 쓰지 않던 라이브러리(retrofit, okhttp, converter-moshi, firebase-bom, secrets 플러그인, material-icons)와 `.env.example`, 추적되던 `.build-outputs/app-debug.apk` 삭제
  - 소개 페이지, README, 스토어 글과 그림, `AGENTS.md`를 지금 앱에 맞춤
- 검증: 아래는 실제로 돌린 것만 적음
  - 로컬: 단위 시험 전체, `assembleDebug`, `assembleRelease`, PC에서 그린 장면과 화면을 눈으로 확인
  - CI: PR의 기록을 봄
  - 생략한 검증: 실기기(사용자 지시로 쓰지 않음) — 손맛, 프레임 속도, 발열, 진동, 귀로 듣는 소리, 실제 구매와 광고
- 후속 작업: `docs/13_BACKLOG.md` P2-027~P2-030

## 2026-12-27 (v1.1.1 릴리스)

- 작업: v1.1.0 출시 작업이 밸런스 봇 시험에서 멈춘 원인을 고치고 v1.1.1 (vc14)로 다시 냄. v1.1.0은 Play에 올라가지 않음
- 원인: 앱을 열 때 저장된 판을 읽는 작업이 늦으면, 그 사이 시작한 새 판의 저장을 이어할 판으로 읽어 낮 화면으로 돌아감
- 변경 파일: `GameViewModel.kt`(`startup`이 끝난 뒤 새 판 시작), `CompletenessRulesTest.kt`, `BalanceBotTest.kt`, `play-release.yml`(실패하면 시험 보고서를 남김)
- 검증: 고치기 전 코드에서 재현 시험이 실패하는 것을 CI로 확인(PR #13)

## 2026-12-27 (v1.1.0 릴리스)

- 작업: 사용자 승인에 따라 개편(PR #10)과 수익화(PR #11)를 합치고 v1.1.0 (vc13)을 비공개 테스트에 올림. 광고 ID는 시험용
- 변경 파일: `app/build.gradle.kts`, `docs/release-notes/NightseedBastion-v1.1.0-vc13-release-notes.txt`, `README.md`, `CHANGELOG.md`
- 후속 작업: 실제 광고 ID, `remove_ads` 상품 등록, 실기기 확인(`docs/MONETIZATION.md`)

## 2026-12-27 (수익화)

- 작업: 고를 수 있는 보상형 광고 세 곳과 광고 제거 1회 구매 (버전·태그는 정하지 않음, 광고 ID는 Google 시험용)
- 변경 파일:
  - `shop/Shop.kt`, `shop/Extras.kt`, `ui/screens/StoreViews.kt`(신규): 결제, 광고 동의와 보상형 광고, 하루 10번 제한, 설정의 구매 칸
  - `GameViewModel.kt`: `retryNight()`(한 판에 한 번, 진 기록과 보상을 되돌림), `doubleSeedAsh()`, `rerollDawnRewards()`. `RunPhaseSaveModel`에 `nightRetried`, `dawnRerolledNight` 추가(없으면 기본값)
  - `docs/privacy.html`, `docs/index.html`, `docs/PLAY_CONSOLE_FIRST_REGISTRATION.md`, `docs/MONETIZATION.md`(신규)
- 검증: CI 단위·화면 시험. 실제 구매는 상품 등록 전이라 확인하지 못함
- 후속 작업: `docs/13_BACKLOG.md` P2-026

## 2026-12-27

- 작업: 그래픽·전투·소리 전면 개편 (버전·태그는 정하지 않음)
- 변경 파일:
  - `app/src/main/java/com/jeiel85/nightseedbastion/game/Blessings.kt`(신규), `GameViewModel.kt`: 베기, 연격, 달빛과 축복, 예고 공격, 무리 등장, 월상 난이도. 축복과 월상은 `RunPhaseSaveModel`에 저장(Room 스키마 그대로)
  - `ui/battle/`, `ui/components/Kit.kt`, `ui/theme/`, `ui/GameArt.kt`, `ui/GameAudio.kt`, `ui/screens/*`: 화면 전부 다시 작성. `BattleSprites.kt`, `UiHelpers.kt` 삭제
  - `res/drawable-nodpi/nb_*.webp`: 그림(OpenAI 이미지 생성, 초록 배경을 투명으로 바꿔 잘라 냄), `res/raw/nb_*.ogg`: 코드로 합성한 소리
  - `ScreenGalleryTest`, `BalanceBotTest`, `BlessingsTest`, `BattleGeometryTest`(신규), `CompletenessRulesTest`: 웨이브 크기를 `GameViewModel.waveSize`로 비교
  - `.github/workflows/ci.yml`: 화면 그림과 균형 기록을 `screens` 아티팩트로 올림
- 검증:
  - CI: 단위 시험과 assembleDebug. 봇이 월상 0을 끝까지 돌려, 베는 봇 5판 중 5승·가만히 둔 봇 2판 중 0승
  - 생략한 검증: 실기기·에뮬레이터(가용 램 부족) — 손맛, 프레임 속도, 소리 크기, 실제 난이도 체감. 월상 1~10은 봇으로도 돌려 보지 않음
- 후속 작업: `docs/13_BACKLOG.md` P2-022~P2-024

## 2026-12-26

- 작업: 완성도 점검 결함 수정, 이슈 #5(새벽 보상·황혼 중 프로세스 종료) 수정, v1.0.9 (vc12) 릴리스 준비
- 변경 파일:
  - `app/src/main/java/com/jeiel85/nightseedbastion/game/GameViewModel.kt`: `hasSavedRun`·`continueRun()`, 런 단계 상태(`RunPhaseSaveModel`)를 `runLogJson`에 저장·복원, 저장 직렬화(Mutex), 등불의 맹세 스킬 비용·당일 정예, 계약 후보 걸러내기, 표식 대상(정예+보스), 올가미 전 칸 작동, 화로 레벨 효과, 강화 시 새 인스턴스, 유료 수리 제거, 승리 시 건물 회복, 새벽 보상 중복 수령 방지
  - `app/src/main/java/com/jeiel85/nightseedbastion/data/GameModels.kt`: `EnemyType.isElite`, 종 사당 최대 레벨 2 → 1, 영문 설명 상수
  - `app/src/main/java/com/jeiel85/nightseedbastion/ui/screens/MainMenuScreen.kt`: 이어하기 버튼, 새 런 확인 창, 플레이 방법 창, 세로 메뉴 스크롤, 대장간 LazyColumn → Column
  - `app/src/main/java/com/jeiel85/nightseedbastion/ui/screens/DayBuildScreen.kt`: 수리 버튼 제거
  - `app/src/main/java/com/jeiel85/nightseedbastion/ui/screens/NightBattleScreen.kt`: 스킬 비용 표시, 표식 대상 없음 표시, 떠오르는 글자 배치, 첫째 밤 이동 안내
  - `app/src/main/res/values/strings.xml`, `values-ko/strings.xml`: 문구·수치 수정, 새 문구(ko·en 같은 키)
  - `app/src/test/java/com/jeiel85/nightseedbastion/CompletenessRulesTest.kt`: 규칙 시험 26건
  - `app/build.gradle.kts`: versionName 1.0.8 → 1.0.9, versionCode 11 → 12
  - `docs/release-notes/NightseedBastion-v1.0.9-vc12-release-notes.txt`: ko-KR·en-US 출시 노트
  - `README.md`, `CHANGELOG.md`, `docs/11_DATA_SCHEMA.md`, `docs/13_BACKLOG.md`, `docs/20_DECISION_LOG.md`: v1.0.9 기록
- 검증:
  - 로컬: 가용 램 부족(약 0.4GB)으로 Gradle·에뮬레이터 미실행. 문자열 리소스는 ko·en 키 집합이 같고 XML로 읽히는지만 확인.
  - CI: PR에서 실행(단위 시험 + assembleDebug).
  - 생략한 검증: 실기기·에뮬레이터 확인 전부 — 메인 메뉴 배치·스크롤, 플레이 방법 창, 가로 화면 대장간, 떠오르는 글자 위치, 실제 프로세스 종료 뒤 복원, 바뀐 규칙의 체감 난이도.
- 후속 작업:
  - 태그 `v1.0.9` push(→ Play 비공개 테스트 alpha 업로드)는 이 작업에 포함하지 않음
  - 남긴 것은 `docs/13_BACKLOG.md` P2-018~P2-020

## 2026-12-25

- 작업: 런처 아이콘 교체, v1.0.8 (vc11) 릴리스 준비, 404 링크 수정
- 변경 파일:
  - `app/src/main/res/drawable-nodpi/ic_launcher_art.webp`, `app/src/main/res/values/ic_launcher_art.xml`: 새 적응형 아이콘 전경(432px)과 배경색 `#1A0833`
  - `app/src/main/res/drawable-nodpi/ic_launcher_mono.webp`: 테마 아이콘용 단색 레이어(432px, 알파만 쓰임). 새 그림의 성탑 윤곽에서 문·창·흉벽 아래 그림자를 파내고 문 안의 결정은 남김. 위치와 크기는 전경 레이어와 같음
  - `app/src/main/res/mipmap-anydpi-v26/ic_launcher.xml`, `ic_launcher_round.xml`: 배경·전경·`<monochrome>`을 새 리소스로 연결
  - `app/src/main/res/drawable/ic_launcher_foreground.png`: 삭제(원형으로 잘린 옛 그림. 단색 레이어로도 쓰여 테마 아이콘이 단색 원으로 보였음)
  - `app/src/main/res/mipmap-*/ic_launcher.webp`, `ic_launcher_round.webp`: 구형 런처용 비트맵 10개를 기존 크기대로 다시 그림
  - `app/src/main/res/values/colors.xml`: 쓰는 곳이 없어진 `ic_launcher_background` 색 제거
  - `art/icon-1024.png`, `art/icon-512.png`: 아이콘 원본
  - `docs/icon-512.png`: 랜딩 페이지 파비콘을 새 아이콘으로 교체(512×512 PNG)
  - `app/build.gradle.kts`: versionName 1.0.7 → 1.0.8, versionCode 10 → 11
  - `docs/release-notes/NightseedBastion-v1.0.8-vc11-release-notes.txt`: ko-KR·en-US 출시 노트
  - `README.md`, `docs/PLAY_CONSOLE_FIRST_REGISTRATION.md`: 404였던 랜딩·개인정보처리방침 주소를 현재 주소로 고침, README 버전·Play 트랙 표기 갱신
  - `CHANGELOG.md`, `docs/13_BACKLOG.md`, `docs/20_DECISION_LOG.md`: v1.0.8 기록
- 검증:
  - 로컬: 고친 주소(`jeiel85.github.io/nightseed-bastion-android/`, `…/privacy.html`)가 200인지 확인. 출시 노트 길이 ko-KR 199자·en-US 368자(500자 이하). 단색 레이어는 알파가 가장자리 픽셀 말고는 0 아니면 255이고, 중심에서 가장 먼 픽셀이 119px로 안전 영역(132px) 안인지 확인. Gradle 미실행.
  - CI: PR에서 실행.
  - 생략한 검증: 실기기·에뮬레이터에서 아이콘·테마 아이콘 확인.
- 후속 작업:
  - 태그 `v1.0.8` push(→ Play 비공개 테스트 alpha 업로드)는 이 작업에 포함하지 않음
  - `docs/store-assets/`·`store_assets/`의 스토어 등록용 아이콘·그래픽은 그대로 둠

## 2026-12-03

- 작업: 수명주기·전투 경계·세이브 복원 결함 수정, PR CI 추가
- 변경 파일:
  - `app/src/main/java/com/jeiel85/nightseedbastion/MainActivity.kt`: onStop/onStart에서 전투 일시정지 전달
  - `app/src/main/java/com/jeiel85/nightseedbastion/game/GameViewModel.kt`: 일시정지 중 전투 틱 생략, Herald 코어 피해 후 패배 판정, 건물 세이브 칸 단위 복원·경고 로그
  - `app/src/test/java/com/jeiel85/nightseedbastion/GameViewModelRegressionTest.kt`: 회귀 시험 2건
  - `.github/workflows/ci.yml`: 단위 시험 + assembleDebug
- 검증:
  - 로컬: 가용 램 부족(약 0.4GB)으로 Gradle 미실행.
  - CI: PR에서 실행.
  - 생략한 검증: 실기기·에뮬레이터 확인.

## 2026-11-27

- 작업: Play 업로드를 GitHub Actions로 옮김
- 변경 파일:
  - `.github/workflows/play-release.yml`: 태그 `v*`·수동 실행 → 시험 → AAB 빌드 → 업로드 키 지문 확인 → alpha 트랙 업로드
  - `tools/play-publish.ps1`: 전역 스킬 `play-publish` 복사본(리눅스 keytool 경로)
  - `app/build.gradle.kts`: 릴리스 서명을 환경 변수 `NSB_UPLOAD_*`로도 읽음
  - `README.md`: Play 업로드 CI 절차
- 결과: GitHub 환경 `play`(main·`v*` 태그, 승인 없음(2026-11-28 사용자 결정))에 업로드 키·서비스 계정 비밀값 등록.

## 2026-05-17 (4)

- 작업: 기초 이미지 자산 정리 및 설명 기록
- 변경 파일:
  - `assets/art/ui/*.png`: UI 프레임, 배너, Nightseed omen 아이콘 콘셉트 자산 5종 이동/이름 정리
  - `assets/art/resources/*.png`: Moonshard, Nightseed crystal 리소스 아이콘 콘셉트 자산 2종 이동/이름 정리
  - `assets/art/buildings/*.png`: Watchtower, Thorn Wall 건물 콘셉트 자산 2종 이동/이름 정리
  - `assets/art/README.md`: 자산 출처, 용도, 크기, 프로토타입 사용 주의사항 기록
  - `docs/08_ART_AUDIO_GUIDE.md`: 프로토타입 이미지 자산 인벤토리 안내 추가
  - `CHANGELOG.md`: 미출시 자산 정리 내역 기록
- 검증:
  - 로컬: 이미지 파일 9개 크기 확인 및 이동 후 대상 폴더 목록 확인.
  - CI: 미구성.
  - 생략한 검증: Godot 에디터 import, 실제 씬 적용, Android 디바이스 가독성 확인.
- 결과: `docs/assets/.temp` 임시 자산을 런타임 자산 폴더로 정리하고 설명 문서를 추가.
- 후속 작업:
  - Godot import 설정 확인
  - P0-005 맵 blockout 또는 UI mockup에 필요한 자산부터 선별 적용
  - 릴리즈 전 최종 art pass에서 원본성/픽셀 스케일 재검토

## 2026-05-17 (3)

- 작업: P0-003 RunStateMachine 수동 플로우 연결
- 변경 파일:
  - `scripts/ui/MainMenuController.gd`: New Run 버튼에서 기본 맵/영웅으로 런을 시작하고 GameRoot로 이동
  - `scripts/game/GameRootController.gd`: RunStateMachine 소유, 상태별 mock 메시지, 디버그 오버레이, 수동 진행/승리/패배 버튼 추가
  - `scenes/game/GameRoot.tscn`: 임시 GameRoot mock 화면과 상태 디버그 UI 추가
  - `docs/13_BACKLOG.md`: P0-003 완료 상태 기록
  - `docs/20_DECISION_LOG.md`: mock GameRoot로 첫 상태 흐름을 검증하는 결정 기록
  - `CHANGELOG.md`: 미출시 변경 내역 기록
- 검증:
  - 로컬: `godot --headless --path . --quit` 실행 시도. 현재 환경 PATH에 `godot` 실행 파일이 없어 실행 실패.
  - CI: 미구성.
  - 생략한 검증: Godot 에디터/헤드리스 실제 부팅, 버튼 클릭 수동 확인.
- 결과: New Run -> GameRoot -> Dawn -> Day -> Dusk -> Night -> Dawn/Win/Lose mock 흐름을 코드와 씬으로 연결.
- 후속 작업:
  - Godot 실행 파일 PATH 설정 후 부트 스모크 테스트 수행
  - P0-004 JSON 검증 결과를 부트/디버그 UI에 더 명확히 노출
  - P0-005 Moonwell Bastion 실제 blockout 구현

## 2026-05-17 (2)

- 작업: 저장소 초기 푸시 · README 강화 · GitHub Pages 사이트 · Godot 프로젝트 골격 생성
- 변경 파일:
  - `README.md`: 키 비주얼/배지/코어 루프 다이어그램 포함한 공개용 README 재작성
  - `docs/index.md`, `docs/_config.yml`, `docs/assets/img/key-visual.png`: GitHub Pages 사이트 (cayman 테마)
  - `project.godot`: Godot 4.x 세로 모바일 프로젝트 정의 + autoload 등록
  - `scripts/autoload/*.gd`: AppConfig · SceneRouter · SaveManager · DataRegistry · LocalizationService · AudioBus · InputService · RunManager 스텁
  - `scripts/core/EventBus.gd`, `scripts/core/RunStateMachine.gd`, `scripts/core/Boot.gd`
  - `scripts/game/CombatResolver.gd`, `scripts/ui/MainMenuController.gd`
  - `scenes/boot/Boot.tscn`, `scenes/menu/MainMenu.tscn`
  - `tests/manual/smoke_boot.md`: 부트 스모크 체크리스트
  - `docs/20_DECISION_LOG.md`: Pages 호스팅 · Godot 셸 도입 결정 기록
- 검증:
  - 로컬: 파일 구조 확인. Godot 헤드리스 실행은 아직 수행하지 않음.
  - CI: 미구성.
  - 생략한 검증: 실 Godot 에디터 부팅, JSON 검증 결과 시각 확인.
- 결과: P0-001 (Godot 프로젝트 셸) 및 P0-002 (오토로드 매니저) 초기 자산 마련. 푸시 후 P0-003부터 본격 구현 가능.
- 후속 작업:
  - GitHub Pages 활성화 (`main` 브랜치 `/docs` 폴더) 후 빌드 결과 확인
  - Godot 에디터로 실제 부팅하여 데이터 검증 메시지 점검
  - P0-003 RunStateMachine 디버그 오버레이 연결

## 2026-05-17

- 작업: Nightseed Bastion 전용 구현 설계 묶음 생성
- 변경 파일:
  - `README.md`: 프로젝트 개요 및 시작 경로 작성
  - `AGENTS.md`: Bastion 전용 AI 작업 규칙 작성
  - `CHANGELOG.md`: v0.1.0 초기 문서 변경 기록
  - `docs/*`: 제품, 게임, 시스템, 기술, UX, 아트, 출시, QA 문서 작성
  - `data/*.json`: 초기 구현용 샘플 데이터 작성
  - `.github/*`: 이슈 및 PR 템플릿 작성
  - `assets/concept/main_menu_concept_generated.png`: 메인화면 콘셉트 이미지 포함
- 검증:
  - ZIP 파일 구조 생성 확인
  - JSON 파일 파싱 가능 여부 확인 예정
- 결과: 설계 패키지 생성 완료
- 후속 작업:
  - GitHub 저장소 `nightseed-bastion` 생성
  - Godot 4.x 프로젝트 생성
  - P0-001부터 구현 시작
